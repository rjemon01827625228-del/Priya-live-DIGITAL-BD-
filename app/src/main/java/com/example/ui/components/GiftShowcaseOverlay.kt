package com.example.ui.components

import android.graphics.SurfaceTexture
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import android.widget.ImageView
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

const val TOP_GIFT_BANNER_THRESHOLD_DIAMONDS = 2000L

private val giftShowcaseIdSequence = AtomicLong(1L)

fun nextGiftShowcaseId(): Long = giftShowcaseIdSequence.getAndIncrement()

private class VideoShowcasePlaybackHolder {
  private val lock = Any()
  private var player: MediaPlayer? = null
  private var surface: Surface? = null
  @Volatile var isPrepared: Boolean = false
  @Volatile var isReleased: Boolean = false
  @Volatile var isDisposed: Boolean = false

  fun attach(newPlayer: MediaPlayer, newSurface: Surface) {
    val previousToRelease: Pair<MediaPlayer?, Surface?>?
    synchronized(lock) {
      if (isDisposed) {
        previousToRelease = newPlayer to newSurface
      } else {
        previousToRelease = player to surface
        player = newPlayer
        surface = newSurface
        isPrepared = false
        isReleased = false
      }
    }
    previousToRelease?.let { (oldMp, oldSurface) ->
      safeReleaseMediaPlayer(oldMp, wasPrepared = false)
      try { oldSurface?.release() } catch (_: Throwable) {}
    }
  }

  fun markPrepared(): Boolean = synchronized(lock) {
    if (isDisposed || isReleased || player == null) return false
    isPrepared = true
    true
  }

  fun release(markDisposed: Boolean = false) {
    val mpToRelease: MediaPlayer?
    val surfaceToRelease: Surface?
    val wasPrepared: Boolean
    synchronized(lock) {
      if (markDisposed) isDisposed = true
      if (isReleased && player == null && surface == null) return
      isReleased = true
      wasPrepared = isPrepared
      isPrepared = false
      mpToRelease = player
      surfaceToRelease = surface
      player = null
      surface = null
    }
    safeReleaseMediaPlayer(mpToRelease, wasPrepared = wasPrepared)
    try {
      surfaceToRelease?.release()
    } catch (_: Throwable) {}
  }

  private fun safeReleaseMediaPlayer(mp: MediaPlayer?, wasPrepared: Boolean) {
    if (mp == null) return
    if (wasPrepared) {
      try {
        if (mp.isPlaying) mp.stop()
      } catch (_: Throwable) {}
    }
    try {
      mp.setSurface(null)
    } catch (_: Throwable) {}
    try {
      mp.release()
    } catch (_: Throwable) {}
  }
}

fun shouldShowTopGiftBanner(totalDiamonds: Long): Boolean {
  return totalDiamonds >= TOP_GIFT_BANNER_THRESHOLD_DIAMONDS
}

data class TopGiftBannerData(
  val id: Long,
  val senderName: String,
  val recipientName: String,
  val giftName: String,
  val quantity: Int,
  val totalDiamonds: Long,
  val thumbAssetPath: String = "",
  val emoji: String = "🎁"
)

fun resolveBoardGiftById(
  context: android.content.Context,
  giftId: String,
  fallbackName: String,
  fallbackEmoji: String,
  fallbackThumb: String,
  fallbackVideoUri: String,
  unitPrice: Long
): RealBoardGift {
  val builtin = RealBoardGiftsCatalog.firstOrNull { it.id == giftId }
  if (builtin != null) return builtin
  val dynamic = com.example.ui.storage.DynamicGiftStorage.getGifts(context)
    .firstOrNull { it.giftId == giftId }
  if (dynamic != null) {
    val safePrice = dynamic.priceDiamonds.coerceAtLeast(1L)
    return RealBoardGift(
      id = dynamic.giftId,
      name = dynamic.name,
      emoji = dynamic.emoji.ifBlank { "🎁" },
      priceDiamonds = safePrice,
      formattedPrice = com.example.ui.storage.VipSystem.formatCoins(safePrice),
      category = dynamic.category.ifBlank { "Popular" },
      webpAssetPath = dynamic.imageUri,
      thumbAssetPath = dynamic.imageUri,
      isVideoGift = dynamic.videoUri.isNotBlank(),
      videoUri = dynamic.videoUri
    )
  }
  val safeUnitPrice = unitPrice.coerceAtLeast(1L)
  return RealBoardGift(
    id = giftId.ifBlank { "gift_remote" },
    name = fallbackName.ifBlank { "Luxury Gift" },
    emoji = fallbackEmoji.ifBlank { "🎁" },
    priceDiamonds = safeUnitPrice,
    formattedPrice = com.example.ui.storage.VipSystem.formatCoins(safeUnitPrice),
    category = "Luxury",
    webpAssetPath = fallbackThumb,
    thumbAssetPath = fallbackThumb,
    isVideoGift = fallbackVideoUri.isNotBlank(),
    videoUri = fallbackVideoUri
  )
}

@Composable
fun TopGiftAnnouncementBanner(
  banner: TopGiftBannerData?,
  modifier: Modifier = Modifier
) {
  if (banner == null || !shouldShowTopGiftBanner(banner.totalDiamonds)) return

  val context = LocalContext.current
  var remoteBannerUrl by remember { mutableStateOf<String?>(null) }
  DisposableEffect(Unit) {
    val unsub = com.example.firebase.FirebaseServiceBridge.observeAppConfigGiftBannerUrlInRtdb(context) { url ->
      remoteBannerUrl = url
    }
    onDispose { unsub() }
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .height(66.dp)
      .zIndex(60f)
      .testTag("top_gift_announcement_banner"),
    contentAlignment = Alignment.Center
  ) {
    val bannerUrl = remoteBannerUrl
    if (!bannerUrl.isNullOrBlank()) {
      AsyncImage(
        model = bannerUrl,
        placeholder = painterResource(id = com.erlive.app.R.drawable.banner_gift_top),
        error = painterResource(id = com.erlive.app.R.drawable.banner_gift_top),
        contentDescription = "${banner.senderName} sent ${banner.giftName}",
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.fillMaxSize()
      )
    } else {
      Image(
        painter = painterResource(id = com.erlive.app.R.drawable.banner_gift_top),
        contentDescription = "${banner.senderName} sent ${banner.giftName}",
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.fillMaxSize()
      )
    }
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(start = 24.dp, end = 24.dp, top = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center
    ) {
      val thumb = banner.thumbAssetPath
      if (thumb.isNotBlank()) {
        val model = if (thumb.startsWith("gifts/") || thumb.startsWith("svip/")) {
          "file:///android_asset/$thumb"
        } else {
          thumb
        }
        if (SvgaCodec.isSvgaMediaSource(model)) {
          SvgaAnimationPlayer(
            source = model,
            contentDescription = banner.giftName,
            modifier = Modifier.size(30.dp)
          )
        } else {
          AsyncImage(
            model = model,
            contentDescription = banner.giftName,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(30.dp)
          )
        }
      } else {
        Text(text = banner.emoji.ifBlank { "🎁" }, fontSize = 20.sp)
      }
      Spacer(modifier = Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f, fill = false)) {
        Text(
          text = "${banner.senderName} → ${banner.recipientName}",
          color = Color.White,
          fontSize = 11.5.sp,
          fontWeight = FontWeight.Black,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = "${banner.giftName} x${banner.quantity} (${banner.totalDiamonds} 💎)",
          color = Color(0xFFFFF8DC),
          fontSize = 10.5.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

/**
 * Represents a live animated WebP or full-screen MP4 video gift currently playing
 * on screen and triggering arrival feedback on the target recipient's avatar.
 */
data class ActiveGiftShowcase(
  val id: Long,
  val gift: RealBoardGift,
  val recipientUserId: String,
  val recipientName: String,
  val senderName: String,
  val quantity: Int
)

/**
 * Non-blocking showcase overlay that renders either:
 * - Portrait-fitted MP4 / SVGA video gifts bounded between [topClearance] and [bottomClearance]
 *   so room header & bottom dock buttons stay completely visible, stationary, and clickable
 * - Animated WebP / SVGA gifts flying smoothly into the recipient's avatar
 */
@Composable
fun GiftShowcaseOverlay(
  activeShowcases: List<ActiveGiftShowcase>,
  rootCenterProvider: () -> Offset,
  targetCenterProvider: (String) -> Offset?,
  onArrivedAtProfile: (String) -> Unit,
  onShowcaseFinished: (ActiveGiftShowcase) -> Unit,
  topClearance: Dp = 0.dp,
  bottomClearance: Dp = 0.dp,
  modifier: Modifier = Modifier
) {
  if (activeShowcases.isEmpty()) return

  Box(
    modifier = modifier
      .fillMaxSize()
      .clipToBounds()
      .zIndex(18f)
      .testTag("gift_showcase_overlay"),
    contentAlignment = Alignment.Center
  ) {
    activeShowcases.forEach { showcase ->
      androidx.compose.runtime.key(showcase.id) {
        val videoResId = showcase.gift.videoRawResId
        val customVideoUri = showcase.gift.videoUri
        if (videoResId != null || customVideoUri.isNotBlank()) {
          FullScreenVideoGiftShowcaseItem(
            showcase = showcase,
            videoRawResId = videoResId,
            videoUri = customVideoUri,
            topClearance = topClearance,
            bottomClearance = bottomClearance,
            onArrivedAtProfile = onArrivedAtProfile,
            onFinished = { onShowcaseFinished(showcase) }
          )
        } else {
          AnimatedGiftShowcaseItem(
            showcase = showcase,
            rootCenterProvider = rootCenterProvider,
            targetCenterProvider = targetCenterProvider,
            onArrivedAtProfile = onArrivedAtProfile,
            onFinished = { onShowcaseFinished(showcase) }
          )
        }
      }
    }
  }
}

@Composable
private fun FullScreenVideoGiftShowcaseItem(
  showcase: ActiveGiftShowcase,
  videoRawResId: Int?,
  videoUri: String,
  topClearance: Dp,
  bottomClearance: Dp,
  onArrivedAtProfile: (String) -> Unit,
  onFinished: () -> Unit
) {
  val context = LocalContext.current
  val isRobolectric = remember {
    Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
  }
  val latestOnArrived by rememberUpdatedState(onArrivedAtProfile)
  val latestOnFinished by rememberUpdatedState(onFinished)
  val mainHandler = remember { Handler(Looper.getMainLooper()) }
  val hasCompleted = remember(showcase.id) { AtomicBoolean(false) }
  val playbackHolder = remember(showcase.id) { VideoShowcasePlaybackHolder() }
  val isSvgaGift = remember(videoRawResId, videoUri) {
    videoRawResId == null && SvgaCodec.isSvgaMediaSource(videoUri)
  }

  fun finishVideoPlayback() {
    if (!hasCompleted.compareAndSet(false, true)) return
    val finishAction = Runnable {
      try {
        latestOnArrived(showcase.recipientUserId)
      } catch (_: Throwable) {}
      try {
        latestOnFinished()
      } catch (_: Throwable) {}
    }
    if (Looper.myLooper() == Looper.getMainLooper()) {
      finishAction.run()
    } else {
      mainHandler.post(finishAction)
    }
  }

  val videoCacheKey = videoRawResId?.toString() ?: videoUri
  var durationMs by remember(videoCacheKey) { mutableStateOf(10_500L) }

  LaunchedEffect(videoCacheKey, isRobolectric, isSvgaGift) {
    if (isRobolectric) {
      delay(120L)
      finishVideoPlayback()
      return@LaunchedEffect
    }
    if (isSvgaGift) {
      withContext(Dispatchers.IO) {
        val movie = SvgaCodec.loadMovie(context, videoUri)
        if (movie != null && movie.frames > 0) {
          val svgaDur = (movie.frames * 1000L / movie.fps.coerceIn(1, 60)).coerceIn(2_500L, 20_000L)
          durationMs = svgaDur
        }
      }
      return@LaunchedEffect
    }
    withContext(Dispatchers.IO) {
      val retriever = MediaMetadataRetriever()
      try {
        if (videoRawResId != null) {
          val afd = context.resources.openRawResourceFd(videoRawResId)
          afd.use {
            retriever.setDataSource(it.fileDescriptor, it.startOffset, it.length)
          }
        } else if (videoUri.startsWith("http://", true) || videoUri.startsWith("https://", true)) {
          retriever.setDataSource(videoUri, emptyMap())
        } else {
          retriever.setDataSource(context, Uri.parse(videoUri))
        }
        val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 10_500L
        durationMs = dur.coerceIn(3_000L, 20_000L)
      } catch (_: Throwable) {
      } finally {
        try {
          retriever.release()
        } catch (_: Throwable) {}
      }
    }
  }

  // Safety timeout slightly past playback length in case callback drops
  LaunchedEffect(showcase.id, durationMs, isRobolectric) {
    if (!isRobolectric) {
      delay(durationMs + 1_200L)
      finishVideoPlayback()
    }
  }

  if (!isRobolectric && !isSvgaGift) {
    DisposableEffect(showcase.id) {
      onDispose {
        playbackHolder.release(markDisposed = true)
      }
    }
  }

  // Bounded strictly between top header bar and bottom action dock so buttons never disappear, shift, rotate, or get blocked.
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(top = topClearance, bottom = bottomClearance)
      .clipToBounds()
      .then(if (isSvgaGift) Modifier else Modifier.background(Color.Black))
      .testTag("gift_video_showcase_${showcase.gift.id}"),
    contentAlignment = Alignment.Center
  ) {
    if (isSvgaGift) {
      SvgaAnimationPlayer(
        source = videoUri,
        contentDescription = showcase.gift.name,
        contentScale = ContentScale.Fit,
        loops = 1,
        onFinished = { finishVideoPlayback() },
        modifier = Modifier.fillMaxSize()
      )
    } else if (!isRobolectric) {
      AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
          var currentVideoW = 0
          var currentVideoH = 0
          TextureView(ctx).apply {
            val textureView = this
            isOpaque = false
            surfaceTextureListener = object : TextureView.SurfaceTextureListener {
              override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                if (playbackHolder.isDisposed || hasCompleted.get()) return
                var surface: Surface? = null
                var mp: MediaPlayer? = null
                try {
                  surface = Surface(surfaceTexture)
                  mp = MediaPlayer()
                  if (videoRawResId != null) {
                    val afd = ctx.resources.openRawResourceFd(videoRawResId)
                    if (afd != null) {
                      afd.use {
                        mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                      }
                    } else {
                      mp.setDataSource(ctx, Uri.parse("android.resource://${ctx.packageName}/$videoRawResId"))
                    }
                  } else {
                    mp.setDataSource(ctx, Uri.parse(videoUri))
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
                      finishVideoPlayback()
                    }
                  }
                  mp.setOnCompletionListener {
                    finishVideoPlayback()
                  }
                  mp.setOnErrorListener { _, _, _ ->
                    finishVideoPlayback()
                    true
                  }
                  playbackHolder.attach(mp, surface)
                  mp.prepareAsync()
                } catch (_: Throwable) {
                  try { mp?.release() } catch (_: Throwable) {}
                  try { surface?.release() } catch (_: Throwable) {}
                  finishVideoPlayback()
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
        }
      )
    }
  }
}

@Composable
private fun AnimatedGiftShowcaseItem(
  showcase: ActiveGiftShowcase,
  rootCenterProvider: () -> Offset,
  targetCenterProvider: (String) -> Offset?,
  onArrivedAtProfile: (String) -> Unit,
  onFinished: () -> Unit
) {
  val context = LocalContext.current
  val isRobolectric = remember {
    Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
  }

  var decodedDrawable by remember(showcase.id, showcase.gift.webpAssetPath) {
    mutableStateOf<Drawable?>(null)
  }
  var decodeCompleted by remember(showcase.id) { mutableStateOf(false) }

  val svgaFlyingSource = remember(showcase.gift.webpAssetPath, showcase.gift.thumbAssetPath) {
    when {
      SvgaCodec.isSvgaMediaSource(showcase.gift.webpAssetPath) -> showcase.gift.webpAssetPath
      SvgaCodec.isSvgaMediaSource(showcase.gift.thumbAssetPath) -> showcase.gift.thumbAssetPath
      else -> null
    }
  }

  LaunchedEffect(showcase.id, showcase.gift.webpAssetPath, svgaFlyingSource, isRobolectric) {
    if (svgaFlyingSource == null && !isRobolectric && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && showcase.gift.webpAssetPath.isNotBlank()) {
      val cleanAsset = showcase.gift.webpAssetPath.trim().removePrefix("/")
      val isLocalAsset = !cleanAsset.startsWith("http://", true) &&
        !cleanAsset.startsWith("https://", true) &&
        !cleanAsset.startsWith("file://", true) &&
        !cleanAsset.startsWith("content://", true)
      if (isLocalAsset) {
        val result = withContext(Dispatchers.IO) {
          try {
            val source = android.graphics.ImageDecoder.createSource(context.assets, cleanAsset)
            android.graphics.ImageDecoder.decodeDrawable(source) { decoder, info, _ ->
              val maxDim = 720
              val w = info.size.width
              val h = info.size.height
              if (w > maxDim || h > maxDim) {
                val scale = minOf(maxDim.toFloat() / w.coerceAtLeast(1), maxDim.toFloat() / h.coerceAtLeast(1))
                decoder.setTargetSize(
                  (w * scale).toInt().coerceAtLeast(1),
                  (h * scale).toInt().coerceAtLeast(1)
                )
              }
            }
          } catch (_: Throwable) {
            null
          }
        }
        decodedDrawable = result
      }
    }
    decodeCompleted = true
  }

  val entranceProgress = remember(showcase.id) { Animatable(0f) }
  val flyProgress = remember(showcase.id) { Animatable(0f) }

  LaunchedEffect(showcase.id, decodeCompleted) {
    if (!decodeCompleted) return@LaunchedEffect

    // Phase 1: Smooth entrance onto center screen
    entranceProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
    )

    // Phase 2: Play the gift prominently across the screen
    delay(2850L)

    // Phase 3: Shrink down small and fly directly into the recipient's profile
    flyProgress.animateTo(
      targetValue = 1f,
      animationSpec = tween(
        durationMillis = 760,
        easing = CubicBezierEasing(0.32f, 0f, 0.25f, 1f)
      )
    )

    onArrivedAtProfile(showcase.recipientUserId)
    onFinished()
  }

  val ep = entranceProgress.value
  val fp = flyProgress.value

  val rootCenter = rootCenterProvider()
  val targetCenter = targetCenterProvider(showcase.recipientUserId) ?: rootCenter
  val deltaX = (targetCenter.x - rootCenter.x) * fp
  val deltaY = (targetCenter.y - rootCenter.y) * fp

  val scale = if (fp <= 0f) {
    lerp(0.72f, 1f, ep)
  } else {
    lerp(1f, 0.06f, fp)
  }

  val alpha = when {
    fp <= 0f -> ep.coerceIn(0f, 1f)
    fp < 0.72f -> 1f
    else -> (1f - ((fp - 0.72f) / 0.28f)).coerceIn(0f, 1f)
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
        translationX = deltaX
        translationY = deltaY
        this.alpha = alpha
      }
      .testTag("gift_showcase_item_${showcase.gift.id}"),
    contentAlignment = Alignment.Center
  ) {
    val activeDrawable = decodedDrawable
    if (svgaFlyingSource != null) {
      SvgaAnimationPlayer(
        source = svgaFlyingSource,
        contentDescription = showcase.gift.name,
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize()
      )
    } else if (activeDrawable != null) {
      AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
          ImageView(ctx).apply {
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            scaleType = ImageView.ScaleType.FIT_CENTER
            try {
              setImageDrawable(activeDrawable)
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && activeDrawable is AnimatedImageDrawable) {
                activeDrawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                activeDrawable.start()
              }
            } catch (_: Throwable) {}
          }
        },
        update = { imageView ->
          try {
            if (imageView.drawable !== activeDrawable) {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                (imageView.drawable as? AnimatedImageDrawable)?.stop()
              }
              imageView.setImageDrawable(activeDrawable)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && activeDrawable is AnimatedImageDrawable) {
              activeDrawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
              if (!activeDrawable.isRunning) {
                activeDrawable.start()
              }
            }
          } catch (_: Throwable) {}
        },
        onRelease = { imageView ->
          try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
              (imageView.drawable as? AnimatedImageDrawable)?.stop()
            }
            imageView.setImageDrawable(null)
          } catch (_: Throwable) {}
        }
      )
    } else if (showcase.gift.thumbAssetPath.isNotBlank()) {
      val fallbackModel = if (
        showcase.gift.thumbAssetPath.startsWith("gifts/") ||
        showcase.gift.thumbAssetPath.startsWith("svip/")
      ) {
        "file:///android_asset/${showcase.gift.thumbAssetPath}"
      } else {
        showcase.gift.thumbAssetPath
      }
      AsyncImage(
        model = fallbackModel,
        contentDescription = showcase.gift.name,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit
      )
    } else {
      Text(
        text = showcase.gift.emoji.ifBlank { "🎁" },
        fontSize = 96.sp
      )
    }
  }
}

/**
 * Brief golden-pink halo ring shown on a profile avatar right when a gift
 * finishes shrinking and merges into that profile.
 */
@Composable
fun GiftArrivalPulseHalo(
  visible: Boolean,
  size: Dp,
  cornerRadius: Dp? = null,
  modifier: Modifier = Modifier
) {
  if (!visible) return

  val progress = remember { Animatable(0f) }
  LaunchedEffect(Unit) {
    progress.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
    )
  }

  val p = progress.value
  val haloScale = lerp(0.88f, 1.32f, p)
  val haloAlpha = (1f - p).coerceIn(0f, 1f)
  val shape = if (cornerRadius != null) RoundedCornerShape(cornerRadius) else CircleShape

  Box(
    modifier = modifier
      .size(size)
      .graphicsLayer {
        scaleX = haloScale
        scaleY = haloScale
        alpha = haloAlpha
      }
      .clip(shape)
      .border(
        width = 2.5.dp,
        brush = Brush.sweepGradient(
          listOf(Color(0xFFFFD700), Color(0xFFFF007F), Color(0xFF00E5FF), Color(0xFFFFD700))
        ),
        shape = shape
      )
  )
}
