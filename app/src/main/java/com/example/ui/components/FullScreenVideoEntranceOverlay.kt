package com.example.ui.components

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import java.util.concurrent.atomic.AtomicBoolean
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay

private class VideoEntrancePlaybackHolder {
  private val lock = Any()
  private var player: MediaPlayer? = null
  private var surface: Surface? = null
  @Volatile var isPrepared: Boolean = false
  @Volatile var isDisposed: Boolean = false

  fun attach(newPlayer: MediaPlayer, newSurface: Surface) {
    val prev = synchronized(lock) {
      if (isDisposed) {
        newPlayer to newSurface
      } else {
        val old = player to surface
        player = newPlayer
        surface = newSurface
        isPrepared = false
        old
      }
    }
    safeRelease(prev.first, prev.second, wasPrepared = false)
  }

  fun markPrepared(): Boolean = synchronized(lock) {
    if (isDisposed || player == null) return false
    isPrepared = true
    true
  }

  fun release(markDisposed: Boolean = false) {
    val (mp, surf, prep) = synchronized(lock) {
      if (markDisposed) isDisposed = true
      val oldMp = player
      val oldSurf = surface
      val oldPrep = isPrepared
      player = null
      surface = null
      isPrepared = false
      Triple(oldMp, oldSurf, oldPrep)
    }
    safeRelease(mp, surf, prep)
  }

  private fun safeRelease(mp: MediaPlayer?, surf: Surface?, wasPrepared: Boolean) {
    if (mp != null) {
      if (wasPrepared) {
        try { if (mp.isPlaying) mp.stop() } catch (_: Throwable) {}
      }
      try { mp.setSurface(null) } catch (_: Throwable) {}
      try { mp.release() } catch (_: Throwable) {}
    }
    try { surf?.release() } catch (_: Throwable) {}
  }
}

/**
 * Video / SVGA Entrance Animation Overlay for Live Streaming and Audio Party Rooms.
 * Bounded strictly between topClearance and bottomClearance so top header buttons
 * and bottom dock buttons remain visible, stationary, and clickable at all times.
 */
@Composable
fun FullScreenVideoEntranceOverlay(
  videoRawResId: Int? = null,
  mediaUri: String? = null,
  userName: String,
  userAvatarUri: String?,
  entranceTitle: String,
  durationSeconds: Int = 6,
  topClearance: Dp = 0.dp,
  bottomClearance: Dp = 0.dp,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val isRobolectric = remember {
    Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
  }
  val latestOnDismiss by rememberUpdatedState(onDismiss)
  val mainHandler = remember { Handler(Looper.getMainLooper()) }
  val cleanMediaUri = mediaUri?.trim().orEmpty()
  val isSvgaEntrance = remember(cleanMediaUri) { SvgaCodec.isSvgaMediaSource(cleanMediaUri) }
  val cacheKey = remember(videoRawResId, cleanMediaUri) {
    cleanMediaUri.ifBlank { videoRawResId?.toString().orEmpty() }
  }
  val hasDismissed = remember(cacheKey) { AtomicBoolean(false) }
  val playbackHolder = remember(cacheKey) { VideoEntrancePlaybackHolder() }

  fun finishEntrance() {
    if (!hasDismissed.compareAndSet(false, true)) return
    if (Looper.myLooper() == Looper.getMainLooper()) {
      try { latestOnDismiss() } catch (_: Throwable) {}
    } else {
      mainHandler.post {
        try { latestOnDismiss() } catch (_: Throwable) {}
      }
    }
  }

  // Auto-dismiss after durationSeconds (or quickly in Robolectric)
  LaunchedEffect(cacheKey, isRobolectric) {
    if (isRobolectric) {
      delay(100L)
      finishEntrance()
      return@LaunchedEffect
    }
    delay(durationSeconds.coerceAtLeast(1) * 1000L)
    finishEntrance()
  }

  val videoUri = remember(videoRawResId, cleanMediaUri) {
    when {
      cleanMediaUri.isNotBlank() -> Uri.parse(cleanMediaUri)
      videoRawResId != null -> Uri.parse("android.resource://${context.packageName}/$videoRawResId")
      else -> null
    }
  }

  if (!isRobolectric && !isSvgaEntrance) {
    DisposableEffect(cacheKey) {
      onDispose {
        playbackHolder.release(markDisposed = true)
      }
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(top = topClearance, bottom = bottomClearance)
      .clipToBounds()
      .zIndex(18f)
      .testTag("video_entrance_overlay")
  ) {
    if (isSvgaEntrance && cleanMediaUri.isNotBlank()) {
      SvgaAnimationPlayer(
        source = cleanMediaUri,
        contentDescription = entranceTitle,
        contentScale = ContentScale.Fit,
        loops = 2,
        modifier = Modifier.fillMaxSize()
      )
    } else if (!isRobolectric && videoUri != null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black)
      ) {
        AndroidView(
          factory = { ctx ->
            var currentVideoW = 0
            var currentVideoH = 0
            TextureView(ctx).apply {
              val textureView = this
              isOpaque = false
              surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                  if (playbackHolder.isDisposed || hasDismissed.get()) return
                  var surface: Surface? = null
                  var mp: MediaPlayer? = null
                  try {
                    surface = Surface(surfaceTexture)
                    mp = MediaPlayer()
                    if (cleanMediaUri.isBlank() && videoRawResId != null) {
                      val afd = ctx.resources.openRawResourceFd(videoRawResId)
                      if (afd != null) {
                        afd.use {
                          mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                        }
                      } else {
                        mp.setDataSource(ctx, videoUri)
                      }
                    } else {
                      mp.setDataSource(ctx, videoUri)
                    }
                    mp.setSurface(surface)
                    mp.isLooping = false
                    mp.setVolume(1.0f, 1.0f)
                    mp.setOnVideoSizeChangedListener { _, vw, vh ->
                      currentVideoW = vw
                      currentVideoH = vh
                      textureView.post {
                        try { applyTextureCenterCrop(textureView, vw, vh) } catch (_: Throwable) {}
                      }
                    }
                    mp.setOnPreparedListener { prepared ->
                      if (!playbackHolder.markPrepared()) return@setOnPreparedListener
                      currentVideoW = prepared.videoWidth
                      currentVideoH = prepared.videoHeight
                      textureView.post {
                        try { applyTextureCenterCrop(textureView, currentVideoW, currentVideoH) } catch (_: Throwable) {}
                      }
                      try {
                        prepared.start()
                      } catch (_: Throwable) {
                        finishEntrance()
                      }
                    }
                    mp.setOnCompletionListener {
                      finishEntrance()
                    }
                    mp.setOnErrorListener { _, _, _ ->
                      finishEntrance()
                      true
                    }
                    playbackHolder.attach(mp, surface)
                    mp.prepareAsync()
                  } catch (_: Throwable) {
                    try { mp?.release() } catch (_: Throwable) {}
                    try { surface?.release() } catch (_: Throwable) {}
                    finishEntrance()
                  }
                }

                override fun onSurfaceTextureSizeChanged(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                  if (currentVideoW > 0 && currentVideoH > 0) {
                    try { applyTextureCenterCrop(textureView, currentVideoW, currentVideoH) } catch (_: Throwable) {}
                  }
                }

                override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                  playbackHolder.release(markDisposed = false)
                  return true
                }

                override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {}
              }
            }
          },
          onRelease = { textureView ->
            textureView.surfaceTextureListener = null
            playbackHolder.release(markDisposed = true)
          },
          modifier = Modifier.fillMaxSize()
        )
      }
    }
  }
}
