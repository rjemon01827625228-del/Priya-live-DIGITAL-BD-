package com.example.ui.components

import android.content.Context
import android.graphics.Matrix
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.TextureView
import android.widget.ImageView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Checks safely whether an asset path exists under src/main/assets.
 */
fun hasAssetFile(context: Context, assetPath: String): Boolean {
  val cleanPath = assetPath.trim().removePrefix("/")
  if (cleanPath.isBlank()) return false
  return try {
    context.assets.open(cleanPath).use { true }
  } catch (_: Throwable) {
    false
  }
}

/**
 * Computes a Matrix transform that scales video frames to fill [textureView] edge-to-edge
 * (CENTER_CROP) without distorting the source aspect ratio.
 */
fun applyTextureCenterCrop(
  textureView: TextureView,
  videoWidth: Int,
  videoHeight: Int
) {
  val viewW = textureView.width.toFloat()
  val viewH = textureView.height.toFloat()
  if (viewW <= 0f || viewH <= 0f || videoWidth <= 0 || videoHeight <= 0) return

  val vw = videoWidth.toFloat()
  val vh = videoHeight.toFloat()
  val scale = maxOf(viewW / vw, viewH / vh)
  val scaledW = vw * scale
  val scaledH = vh * scale
  val scaleX = scaledW / viewW
  val scaleY = scaledH / viewH

  val matrix = Matrix().apply {
    setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
  }
  textureView.setTransform(matrix)
}

/**
 * Renders static or animated WebP assets from app/src/main/assets safely across
 * real Android devices (ImageDecoder + AnimatedImageDrawable on API 28+), pre-P APIs,
 * and JVM Robolectric test environments.
 */
@Composable
fun AssetWebpImage(
  assetPath: String,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Fit,
  loopCount: Int = -1,
  fallback: (@Composable () -> Unit)? = null
) {
  val context = LocalContext.current
  val cleanPath = remember(assetPath) { assetPath.trim().removePrefix("/") }
  val isRobolectric = remember {
    Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
  }
  val assetExists = remember(cleanPath) { hasAssetFile(context, cleanPath) }

  if (!assetExists) {
    if (fallback != null) {
      Box(modifier = modifier, contentAlignment = Alignment.Center) {
        fallback()
      }
    }
    return
  }

  var decodedDrawable by remember(cleanPath, isRobolectric) { mutableStateOf<Drawable?>(null) }

  LaunchedEffect(cleanPath, isRobolectric) {
    if (!isRobolectric && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      decodedDrawable = withContext(Dispatchers.IO) {
        try {
          val source = android.graphics.ImageDecoder.createSource(context.assets, cleanPath)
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
    }
  }

  val activeDrawable = decodedDrawable
  if (!isRobolectric && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && activeDrawable != null) {
    val targetRepeatCount = if (loopCount < 0) {
      AnimatedImageDrawable.REPEAT_INFINITE
    } else {
      loopCount
    }

    val androidScaleType = remember(contentScale) {
      when (contentScale) {
        ContentScale.Crop -> ImageView.ScaleType.CENTER_CROP
        ContentScale.FillBounds -> ImageView.ScaleType.FIT_XY
        else -> ImageView.ScaleType.FIT_CENTER
      }
    }

    AndroidView(
      modifier = modifier,
      factory = { ctx ->
        ImageView(ctx).apply {
          setBackgroundColor(android.graphics.Color.TRANSPARENT)
          scaleType = androidScaleType
          contentDescription?.let { this.contentDescription = it }
          try {
            setImageDrawable(activeDrawable)
            if (activeDrawable is AnimatedImageDrawable) {
              activeDrawable.repeatCount = targetRepeatCount
              activeDrawable.start()
            }
          } catch (_: Throwable) {}
        }
      },
      update = { imageView ->
        try {
          if (imageView.scaleType != androidScaleType) {
            imageView.scaleType = androidScaleType
          }
          if (imageView.drawable !== activeDrawable) {
            (imageView.drawable as? AnimatedImageDrawable)?.stop()
            imageView.setImageDrawable(activeDrawable)
          }
          if (activeDrawable is AnimatedImageDrawable) {
            activeDrawable.repeatCount = targetRepeatCount
            if (!activeDrawable.isRunning) {
              activeDrawable.start()
            }
          }
        } catch (_: Throwable) {}
      },
      onRelease = { imageView ->
        try {
          (imageView.drawable as? AnimatedImageDrawable)?.stop()
          imageView.setImageDrawable(null)
        } catch (_: Throwable) {}
      }
    )
  } else {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
      AsyncImage(
        model = "file:///android_asset/$cleanPath",
        contentDescription = contentDescription,
        modifier = Modifier.fillMaxSize(),
        contentScale = contentScale
      )
    }
  }
}
