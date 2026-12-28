package com.example.ui.components

import android.graphics.BitmapFactory
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import android.widget.ImageView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.erlive.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Resolves the user-provided Live Section Top 1 & Top 2 animated WebP board frame drawables.
 * Strictly used on Live section Top 1 and Top 2 boards only.
 */
fun getLiveRankFrameDrawableRes(rank: Int?): Int? {
  return when (rank) {
    1 -> R.drawable.frame_live_rank_1
    2 -> R.drawable.frame_live_rank_2
    else -> null
  }
}

/**
 * Renders the user-provided animated WebP frame for Live Section Top 1 and Top 2 boards.
 * Plays smoothly via AnimatedImageDrawable on Android 9+ (API 28+) without ever calling
 * Compose's painterResource (which throws ResourceResolutionException on animated WebP files).
 */
@Composable
fun LiveRankFrameOverlay(
  rank: Int,
  modifier: Modifier = Modifier
) {
  val frameRes = remember(rank) { getLiveRankFrameDrawableRes(rank) } ?: return
  val context = LocalContext.current
  val isRobolectric = remember {
    Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
  }

  var decodedDrawable by remember(frameRes, isRobolectric) {
    mutableStateOf<Drawable?>(null)
  }
  var decodeCompleted by remember(frameRes, isRobolectric) {
    mutableStateOf(false)
  }

  LaunchedEffect(frameRes, isRobolectric) {
    if (!isRobolectric && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val result = withContext(Dispatchers.IO) {
        try {
          val source = android.graphics.ImageDecoder.createSource(context.resources, frameRes)
          android.graphics.ImageDecoder.decodeDrawable(source)
        } catch (_: Throwable) {
          null
        }
      }
      decodedDrawable = result
    }
    decodeCompleted = true
  }

  val animDrawable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
    decodedDrawable as? AnimatedImageDrawable
  } else {
    null
  }

  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && animDrawable != null) {
    DisposableEffect(animDrawable) {
      try {
        animDrawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
        animDrawable.start()
      } catch (_: Throwable) {}
      onDispose {
        try {
          animDrawable.stop()
        } catch (_: Throwable) {}
      }
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .testTag("live_rank_frame_$rank")
  ) {
    val activeDrawable = decodedDrawable
    if (activeDrawable != null) {
      AndroidView(
        factory = { ctx ->
          ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.FIT_XY
            isClickable = false
            isFocusable = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            try {
              setImageDrawable(activeDrawable)
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
                activeDrawable is AnimatedImageDrawable &&
                !activeDrawable.isRunning
              ) {
                activeDrawable.start()
              }
            } catch (_: Throwable) {}
          }
        },
        update = { imageView ->
          try {
            if (imageView.drawable !== activeDrawable) {
              imageView.setImageDrawable(activeDrawable)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
              activeDrawable is AnimatedImageDrawable &&
              !activeDrawable.isRunning
            ) {
              activeDrawable.start()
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
        },
        modifier = Modifier.fillMaxSize()
      )
    } else if (decodeCompleted) {
      val fallbackBitmap = remember(frameRes) {
        try {
          BitmapFactory.decodeResource(context.resources, frameRes)?.asImageBitmap()
        } catch (_: Throwable) {
          null
        }
      }
      if (fallbackBitmap != null) {
        Image(
          bitmap = fallbackBitmap,
          contentDescription = "Live Top $rank Frame",
          contentScale = ContentScale.FillBounds,
          modifier = Modifier.fillMaxSize()
        )
      } else {
        AsyncImage(
          model = frameRes,
          contentDescription = "Live Top $rank Frame",
          contentScale = ContentScale.FillBounds,
          modifier = Modifier.fillMaxSize()
        )
      }
    }
  }
}
