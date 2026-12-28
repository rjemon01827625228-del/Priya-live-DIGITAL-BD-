package com.example.ui.components

import android.content.Context
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.StoreItem
import kotlin.math.cos
import kotlin.math.sin

/**
 * Geometric aperture calibration for each frame drawable so the user's circular avatar
 * always sits strictly inside the transparent inner opening of the frame overlay
 * with zero overlap/bleed into the photo and zero clipping of outer ornaments.
 */
data class FrameApertureSpec(
  val containerScale: Float,
  val frameVerticalShiftFraction: Float = 0f,
  val innerAvatarScale: Float = 0.85f
)

fun resolveFrameApertureSpecById(frameId: String?): FrameApertureSpec? {
  return when (frameId?.lowercase()?.trim()) {
    "frame_svip_1", "frame_vip_1" -> FrameApertureSpec(1.42f, 0.018f, 0.85f)
    "frame_svip_2", "frame_vip_2" -> FrameApertureSpec(1.40f, 0.024f, 0.85f)
    "frame_svip_3", "frame_vip_3" -> FrameApertureSpec(1.40f, 0.032f, 0.85f)
    "frame_svip_4", "frame_vip_4" -> FrameApertureSpec(1.41f, 0.026f, 0.85f)
    "frame_svip_5", "frame_vip_5" -> FrameApertureSpec(1.41f, 0.028f, 0.85f)
    "frame_svip_6", "frame_vip_6" -> FrameApertureSpec(1.40f, 0.026f, 0.85f)
    "frame_svip_7", "frame_vip_7" -> FrameApertureSpec(1.45f, 0.040f, 0.85f)
    "frame_svip_8", "frame_vip_8" -> FrameApertureSpec(1.44f, 0.004f, 0.85f)
    "frame_svip_9", "frame_vip_9" -> FrameApertureSpec(1.44f, 0.034f, 0.85f)
    "frame_svip_10", "frame_vip_10" -> FrameApertureSpec(1.43f, 0.034f, 0.85f)
    "frame_royal_king" -> FrameApertureSpec(1.46f, -0.003f, 0.84f)
    "frame_couple_rose_wings" -> FrameApertureSpec(1.45f, -0.017f, 0.84f)
    "frame_cp_ruby_wings" -> FrameApertureSpec(1.44f, 0.020f, 0.86f)
    "frame_purple_diya_gold" -> FrameApertureSpec(1.43f, -0.020f, 0.88f)
    "frame_solar_flare" -> FrameApertureSpec(1.34f, -0.013f, 0.92f)
    "frame_crimson_rose_ring" -> FrameApertureSpec(1.34f, -0.007f, 0.92f)
    "frame_cs_bunny_rose" -> FrameApertureSpec(1.44f, 0.033f, 0.86f)
    "frame_agent_blue" -> FrameApertureSpec(1.44f, 0.050f, 0.84f)
    "frame_coin_seller" -> FrameApertureSpec(1.45f, 0.003f, 0.82f)
    "frame_super_admin" -> FrameApertureSpec(1.48f, -0.007f, 0.72f)
    else -> null
  }
}

fun resolveFrameApertureSpec(frameDrawableRes: Int?): FrameApertureSpec {
  return when (frameDrawableRes) {
    com.erlive.app.R.drawable.frame_svip_1 -> FrameApertureSpec(1.42f, 0.018f, 0.85f)
    com.erlive.app.R.drawable.frame_svip_2 -> FrameApertureSpec(1.40f, 0.024f, 0.85f)
    com.erlive.app.R.drawable.frame_svip_3 -> FrameApertureSpec(1.40f, 0.032f, 0.85f)
    com.erlive.app.R.drawable.frame_svip_4 -> FrameApertureSpec(1.41f, 0.026f, 0.85f)
    com.erlive.app.R.drawable.frame_svip_5 -> FrameApertureSpec(1.41f, 0.028f, 0.85f)
    com.erlive.app.R.drawable.frame_svip_6 -> FrameApertureSpec(1.40f, 0.026f, 0.85f)
    com.erlive.app.R.drawable.frame_svip_7 -> FrameApertureSpec(1.45f, 0.040f, 0.85f)
    com.erlive.app.R.drawable.frame_svip_8 -> FrameApertureSpec(1.44f, 0.004f, 0.85f)
    com.erlive.app.R.drawable.frame_svip_9 -> FrameApertureSpec(1.44f, 0.034f, 0.85f)
    com.erlive.app.R.drawable.frame_svip_10 -> FrameApertureSpec(1.43f, 0.034f, 0.85f)
    else -> FrameApertureSpec(1.40f, 0f, 0.85f)
  }
}

fun resolveInnerAvatarScale(frame: StoreItem?, frameDrawableRes: Int?): Float {
  if (frame == null) return 1.0f
  if (frameDrawableRes != null) return resolveFrameApertureSpec(frameDrawableRes).innerAvatarScale
  resolveFrameApertureSpecById(frame.id)?.let { return it.innerAvatarScale }
  return if (!frame.imageUrl.isNullOrBlank()) 0.85f else 0.94f
}

fun getFrameDrawableRes(frameId: String?): Int? {
  return when (frameId?.lowercase()?.trim()) {
    // Authentic User-Provided SVIP 1 to SVIP 10 Transparent Circular Frames:
    "frame_svip_1", "frame_vip_1" -> com.erlive.app.R.drawable.frame_svip_1
    "frame_svip_2", "frame_vip_2" -> com.erlive.app.R.drawable.frame_svip_2
    "frame_svip_3", "frame_vip_3" -> com.erlive.app.R.drawable.frame_svip_3
    "frame_svip_4", "frame_vip_4" -> com.erlive.app.R.drawable.frame_svip_4
    "frame_svip_5", "frame_vip_5" -> com.erlive.app.R.drawable.frame_svip_5
    "frame_svip_6", "frame_vip_6" -> com.erlive.app.R.drawable.frame_svip_6
    "frame_svip_7", "frame_vip_7" -> com.erlive.app.R.drawable.frame_svip_7
    "frame_svip_8", "frame_vip_8" -> com.erlive.app.R.drawable.frame_svip_8
    "frame_svip_9", "frame_vip_9" -> com.erlive.app.R.drawable.frame_svip_9
    "frame_svip_10", "frame_vip_10" -> com.erlive.app.R.drawable.frame_svip_10
    else -> null
  }
}

/**
 * Resolves a store item frame given a frameId and/or frameUrl
 */
fun resolveStoreFrame(context: Context, frameId: String?, frameUrl: String?): StoreItem? {
  if (frameId.isNullOrBlank() && frameUrl.isNullOrBlank()) return null

  // Check official frames first
  val official = StoreCenterStorage.officialFrames.find { it.id == frameId }
  if (official != null) return official

  val all = StoreCenterStorage.getAllItems(context)
  val found = if (!frameId.isNullOrBlank()) all.find { it.id == frameId } else null
  if (found != null) {
    return if (!frameUrl.isNullOrBlank() && found.imageUrl.isNullOrBlank()) found.copy(imageUrl = frameUrl) else found
  }
  val preset = if (!frameId.isNullOrBlank()) StoreCenterStorage.presetTemplates.find { it.id == frameId } else null
  if (preset != null) {
    return if (!frameUrl.isNullOrBlank()) preset.copy(imageUrl = frameUrl) else preset
  }
  return StoreItem(
    id = frameId ?: "custom_frame",
    category = "FRAME",
    name = "Equipped Frame",
    durationText = "PERMANENT",
    durationDays = -1,
    coinPrice = 0L,
    imageUrl = frameUrl,
    presetStyle = frameId ?: "GOLDEN_CROWN"
  )
}

@Composable
fun AvatarFrameOverlay(
  size: Dp = 76.dp,
  fitWithinSize: Dp? = null,
  frame: StoreItem? = null,
  frameId: String? = null,
  frameUrl: String? = null,
  profileImageUri: String? = null,
  avatarRes: Int = 0,
  contentScale: ContentScale = ContentScale.Crop,
  showDefaultBorder: Boolean = false,
  defaultBorderColor: Color = Color.White.copy(alpha = 0.85f),
  defaultBorderWidth: Dp = 2.dp,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val activeFrame = remember(frame, frameId, frameUrl) {
    frame ?: resolveStoreFrame(context, frameId, frameUrl)
  }

  val frameDrawable = remember(activeFrame?.id) {
    getFrameDrawableRes(activeFrame?.id)
  }

  val apertureSpec = remember(activeFrame, frameDrawable) {
    when {
      activeFrame == null -> FrameApertureSpec(1.0f, 0f)
      frameDrawable != null -> resolveFrameApertureSpec(frameDrawable)
      else -> resolveFrameApertureSpecById(activeFrame.id)
        ?: if (!activeFrame.imageUrl.isNullOrBlank()) FrameApertureSpec(1.40f, 0f) else FrameApertureSpec(1.34f, 0f)
    }
  }

  val hasRealAvatarRes = remember(avatarRes) {
    if (avatarRes <= 0 || avatarRes == R.drawable.img_streamer_girl) {
      false
    } else {
      try {
        context.resources.getResourceName(avatarRes)
        true
      } catch (e: Throwable) {
        false
      }
    }
  }

  val innerAvatarScale = resolveInnerAvatarScale(activeFrame, frameDrawable)
  val effectiveBaseSize = if (fitWithinSize != null && activeFrame != null) {
    val divisor = when {
      frameDrawable != null || !activeFrame.imageUrl.isNullOrBlank() ->
        apertureSpec.containerScale.coerceAtLeast(1f)
      else -> 1.38f
    }
    fitWithinSize / divisor
  } else {
    size
  }
  val innerAvatarSize = effectiveBaseSize * innerAvatarScale
  val frameContainerSize = if (fitWithinSize != null && activeFrame != null) {
    fitWithinSize
  } else {
    effectiveBaseSize * apertureSpec.containerScale
  }
  val frameShiftY = frameContainerSize * apertureSpec.frameVerticalShiftFraction

  Box(
    modifier = modifier.then(
      if (fitWithinSize != null && activeFrame != null) Modifier.requiredSize(frameContainerSize)
      else Modifier.size(frameContainerSize)
    ),
    contentAlignment = Alignment.Center
  ) {
    // 1. BASE AVATAR LAYER (Strictly centered inside transparent inner opening; never clipped by frame)
    val baseBorderModifier = if (activeFrame == null && showDefaultBorder) {
      Modifier.border(defaultBorderWidth, defaultBorderColor, CircleShape)
    } else {
      Modifier
    }
    Box(
      modifier = Modifier
        .size(innerAvatarSize)
        .clip(CircleShape)
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF1F0838), Color(0xFF0F0022))
          )
        )
        .then(baseBorderModifier),
      contentAlignment = Alignment.Center
    ) {
      val resolvedModel = com.example.ui.storage.LocalImageStorage.resolveImageModel(
        context = context,
        candidateUri = profileImageUri,
        imageType = com.example.ui.storage.LocalImageStorage.ImageType.PROFILE,
        defaultFallbackRes = if (hasRealAvatarRes) avatarRes else com.erlive.app.R.drawable.img_profile_max
      )
      AsyncImage(
        model = resolvedModel,
        contentDescription = "Avatar",
        modifier = Modifier.fillMaxSize(),
        contentScale = contentScale,
        error = painterResource(id = if (hasRealAvatarRes) avatarRes else com.erlive.app.R.drawable.img_profile_max),
        fallback = painterResource(id = if (hasRealAvatarRes) avatarRes else com.erlive.app.R.drawable.img_profile_max)
      )
    }

    // 2. OUTER FRAME OVERLAY LAYER (Strictly surrounds base avatar on outside; never overlaps portrait)
    if (activeFrame != null) {
      if (frameDrawable != null) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .offset(y = frameShiftY),
          contentAlignment = Alignment.Center
        ) {
          AnimatedResourceFrameImage(
            frameDrawableRes = frameDrawable,
            contentDescription = activeFrame.name,
            alpha = 1f,
            modifier = Modifier.fillMaxSize()
          )
        }
      } else if (!activeFrame.imageUrl.isNullOrBlank()) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .offset(y = frameShiftY),
          contentAlignment = Alignment.Center
        ) {
          AnimatedCustomFrameImage(
            imageUrl = activeFrame.imageUrl,
            contentDescription = activeFrame.name,
            alpha = 1f,
            modifier = Modifier.fillMaxSize()
          )
        }
      } else {
        // Procedural vector frame
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center
        ) {
          RenderPresetFrame(preset = activeFrame.presetStyle, avatarSize = effectiveBaseSize)
        }
      }
    }
  }
}

@Composable
private fun AnimatedCustomFrameImage(
  imageUrl: String,
  contentDescription: String,
  alpha: Float,
  modifier: Modifier = Modifier
) {
  if (SvgaCodec.isSvgaMediaSource(imageUrl)) {
    SvgaAnimationPlayer(
      source = imageUrl,
      contentDescription = contentDescription,
      contentScale = ContentScale.Fit,
      modifier = modifier.graphicsLayer { this.alpha = alpha }
    )
    return
  }
  val context = LocalContext.current
  val isRobolectric = remember {
    android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
  }
  val animatedDrawable = remember(imageUrl, isRobolectric) {
    if (isRobolectric || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P) {
      null
    } else {
      try {
        val source = when {
          imageUrl.startsWith("file:///android_asset/") -> {
            val assetPath = imageUrl.removePrefix("file:///android_asset/")
            android.graphics.ImageDecoder.createSource(context.assets, assetPath)
          }
          imageUrl.startsWith("file://") -> {
            val file = java.io.File(android.net.Uri.parse(imageUrl).path ?: imageUrl.removePrefix("file://"))
            if (file.exists()) android.graphics.ImageDecoder.createSource(file) else null
          }
          imageUrl.startsWith("/") -> {
            val file = java.io.File(imageUrl)
            if (file.exists()) android.graphics.ImageDecoder.createSource(file) else null
          }
          imageUrl.startsWith("content://") -> {
            android.graphics.ImageDecoder.createSource(context.contentResolver, android.net.Uri.parse(imageUrl))
          }
          else -> null
        }
        val decoded = source?.let { android.graphics.ImageDecoder.decodeDrawable(it) }
        if (decoded is android.graphics.drawable.AnimatedImageDrawable) decoded else null
      } catch (_: Throwable) {
        null
      }
    }
  }

  if (animatedDrawable != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
    androidx.compose.runtime.DisposableEffect(animatedDrawable) {
      try {
        animatedDrawable.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
        animatedDrawable.start()
      } catch (_: Throwable) {}
      onDispose {
        try {
          animatedDrawable.stop()
        } catch (_: Throwable) {}
      }
    }
    androidx.compose.ui.viewinterop.AndroidView(
      modifier = modifier.graphicsLayer { this.alpha = alpha },
      factory = { ctx ->
        android.widget.ImageView(ctx).apply {
          scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
          try {
            setImageDrawable(animatedDrawable)
            if (!animatedDrawable.isRunning) {
              animatedDrawable.start()
            }
          } catch (_: Throwable) {}
        }
      },
      update = { imageView ->
        try {
          if (imageView.drawable !== animatedDrawable) {
            imageView.setImageDrawable(animatedDrawable)
          }
          if (!animatedDrawable.isRunning) {
            animatedDrawable.start()
          }
        } catch (_: Throwable) {}
      },
      onRelease = { imageView ->
        try {
          (imageView.drawable as? android.graphics.drawable.AnimatedImageDrawable)?.stop()
          imageView.setImageDrawable(null)
        } catch (_: Throwable) {}
      }
    )
  } else {
    AsyncImage(
      model = imageUrl,
      contentDescription = contentDescription,
      modifier = modifier.graphicsLayer { this.alpha = alpha },
      contentScale = ContentScale.Fit
    )
  }
}

@Composable
private fun AnimatedResourceFrameImage(
  frameDrawableRes: Int,
  contentDescription: String,
  alpha: Float,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val isRobolectric = remember {
    android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
  }
  val decodedDrawable = remember(frameDrawableRes, isRobolectric) {
    if (isRobolectric || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.P) {
      null
    } else {
      try {
        val source = android.graphics.ImageDecoder.createSource(context.resources, frameDrawableRes)
        android.graphics.ImageDecoder.decodeDrawable(source)
      } catch (_: Throwable) {
        null
      }
    }
  }
  val animatedDrawable = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
    decodedDrawable as? android.graphics.drawable.AnimatedImageDrawable
  } else {
    null
  }

  if (animatedDrawable != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
    androidx.compose.runtime.DisposableEffect(animatedDrawable) {
      try {
        animatedDrawable.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
        animatedDrawable.start()
      } catch (_: Throwable) {}
      onDispose {
        try {
          animatedDrawable.stop()
        } catch (_: Throwable) {}
      }
    }
  }

  if (decodedDrawable != null) {
    androidx.compose.ui.viewinterop.AndroidView(
      modifier = modifier.graphicsLayer { this.alpha = alpha },
      factory = { ctx ->
        android.widget.ImageView(ctx).apply {
          scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
          try {
            setImageDrawable(decodedDrawable)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P &&
              decodedDrawable is android.graphics.drawable.AnimatedImageDrawable &&
              !decodedDrawable.isRunning
            ) {
              decodedDrawable.start()
            }
          } catch (_: Throwable) {}
        }
      },
      update = { imageView ->
        try {
          if (imageView.drawable !== decodedDrawable) {
            imageView.setImageDrawable(decodedDrawable)
          }
          if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P &&
            decodedDrawable is android.graphics.drawable.AnimatedImageDrawable &&
            !decodedDrawable.isRunning
          ) {
            decodedDrawable.start()
          }
        } catch (_: Throwable) {}
      },
      onRelease = { imageView ->
        try {
          if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            (imageView.drawable as? android.graphics.drawable.AnimatedImageDrawable)?.stop()
          }
          imageView.setImageDrawable(null)
        } catch (_: Throwable) {}
      }
    )
  } else {
    val fallbackBitmap = remember(frameDrawableRes) {
      try {
        android.graphics.BitmapFactory.decodeResource(context.resources, frameDrawableRes)?.asImageBitmap()
      } catch (_: Throwable) {
        null
      }
    }
    if (fallbackBitmap != null) {
      Image(
        bitmap = fallbackBitmap,
        contentDescription = contentDescription,
        modifier = modifier.graphicsLayer { this.alpha = alpha },
        contentScale = ContentScale.Fit
      )
    } else {
      AsyncImage(
        model = frameDrawableRes,
        contentDescription = contentDescription,
        modifier = modifier.graphicsLayer { this.alpha = alpha },
        contentScale = ContentScale.Fit
      )
    }
  }
}

/**
 * Dedicated renderer for procedural animated/vector avatar frames
 */
@Composable
fun RenderPresetFrame(
  preset: String,
  avatarSize: Dp
) {
  val upper = preset.uppercase()
  when {
    upper.startsWith("VIP_") || upper == "VIP_FRAME" -> VipRoyalFrame(preset = upper, avatarSize = avatarSize)
    upper == "GOLDEN_CROWN" -> GoldenCrownFrame(avatarSize = avatarSize)
    upper == "ANGEL_WINGS" -> AngelWingsFrame(avatarSize = avatarSize)
    upper == "SPRING_BLOSSOM" -> SpringBlossomFrame(avatarSize = avatarSize)
    upper == "STARRY_MOON" -> StarryMoonFrame(avatarSize = avatarSize)
    upper == "RUBY_ROSES" -> RubyRosesFrame(avatarSize = avatarSize)
    upper == "ICE_LOTUS" -> IceLotusFrame(avatarSize = avatarSize)
    upper == "HEART_TIARA" -> HeartTiaraFrame(avatarSize = avatarSize)
    upper == "CYBER_MATRIX" -> CyberMatrixFrame(avatarSize = avatarSize)
    else -> GoldenCrownFrame(avatarSize = avatarSize)
  }
}

// -----------------------------------------------------------------------------
// 1. ROYAL GOLDEN CROWN FRAME
// -----------------------------------------------------------------------------
@Composable
private fun GoldenCrownFrame(avatarSize: Dp) {
  Box(
    modifier = Modifier.size(avatarSize * 1.35f),
    contentAlignment = Alignment.Center
  ) {
    // Outer Ring Canvas
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = (avatarSize.toPx() / 2f) + 3.dp.toPx()
      if (radius <= 1f) return@Canvas

      // Golden metallic glow rim
      drawCircle(
        brush = Brush.sweepGradient(
          listOf(
            Color(0xFFFFD700),
            Color(0xFFFFA000),
            Color(0xFFFFF8E1),
            Color(0xFFFFB300),
            Color(0xFFFFD700)
          )
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 3.5.dp.toPx())
      )

      // Inner thin rim
      drawCircle(
        color = Color(0xFFFFECB3),
        radius = radius - 4.dp.toPx(),
        center = center,
        style = Stroke(width = 1.2.dp.toPx())
      )

      // Sparkling diamonds on corners
      val dotCount = 8
      for (i in 0 until dotCount) {
        val angle = (i * (360f / dotCount)) * (Math.PI.toFloat() / 180f)
        val dotX = center.x + (radius + 2.dp.toPx()) * cos(angle)
        val dotY = center.y + (radius + 2.dp.toPx()) * sin(angle)
        drawCircle(
          color = if (i % 2 == 0) Color(0xFFFFD700) else Color.White,
          radius = 2.dp.toPx(),
          center = Offset(dotX, dotY)
        )
      }
    }

    // Top Crown Ornament (Vector Canvas)
    Canvas(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .offset(y = (-4).dp)
        .size((avatarSize.value * 0.36f).dp)
    ) {
      val w = size.width
      val h = size.height
      if (w <= 1f || h <= 1f) return@Canvas
      val path = Path().apply {
        moveTo(w * 0.05f, h * 0.88f)
        lineTo(w * 0.95f, h * 0.88f)
        lineTo(w * 0.90f, h * 0.28f)
        lineTo(w * 0.65f, h * 0.58f)
        lineTo(w * 0.50f, h * 0.08f)
        lineTo(w * 0.35f, h * 0.58f)
        lineTo(w * 0.10f, h * 0.28f)
        close()
      }
      drawPath(path, Brush.verticalGradient(listOf(Color(0xFFFFE082), Color(0xFFFFB300), Color(0xFFFF8F00))))
      drawCircle(Color(0xFFFF1744), radius = w * 0.07f, center = Offset(w * 0.5f, h * 0.08f))
      drawCircle(Color(0xFF00E5FF), radius = w * 0.05f, center = Offset(w * 0.10f, h * 0.28f))
      drawCircle(Color(0xFF00E5FF), radius = w * 0.05f, center = Offset(w * 0.90f, h * 0.28f))
    }

    // Bottom Laurel / Ribbon Ornament (Vector Gold Emblem)
    Canvas(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .offset(y = 2.dp)
        .size((avatarSize.value * 0.26f).dp)
    ) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val cx = size.width / 2f
      val cy = size.height / 2f
      val r = size.width / 2f
      drawCircle(Color(0xFFFFD700), radius = r * 0.5f, center = Offset(cx, cy))
      drawCircle(Color(0xFFFFA000), radius = r * 0.3f, center = Offset(cx, cy))
    }
  }
}

// -----------------------------------------------------------------------------
// 2. ANGEL WINGS FRAME
// -----------------------------------------------------------------------------
@Composable
private fun AngelWingsFrame(avatarSize: Dp) {
  Box(
    modifier = Modifier.size(avatarSize * 1.38f),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = (avatarSize.toPx() / 2f) + 3.dp.toPx()
      if (radius <= 1f) return@Canvas

      // Gradient Pink-Cyan Ring
      drawCircle(
        brush = Brush.sweepGradient(
          listOf(
            Color(0xFF00E5FF),
            Color(0xFFFF007F),
            Color(0xFFB026FF),
            Color(0xFF00E5FF)
          )
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 3.5.dp.toPx())
      )

      // Halo ring above
      val haloCenter = Offset(center.x, center.y - radius - 6.dp.toPx())
      drawOval(
        brush = Brush.linearGradient(listOf(Color(0xFFFFD700), Color(0xFFFFF176))),
        topLeft = Offset(haloCenter.x - 16.dp.toPx(), haloCenter.y - 4.dp.toPx()),
        size = Size(32.dp.toPx(), 8.dp.toPx()),
        style = Stroke(width = 2.dp.toPx())
      )
    }

    // Left Wing
    Box(
      modifier = Modifier
        .align(Alignment.CenterStart)
        .offset(x = (-6).dp)
    ) {
      Text(
        text = "🪽",
        fontSize = (avatarSize.value * 0.38f).sp
      )
    }

    // Right Wing
    Box(
      modifier = Modifier
        .align(Alignment.CenterEnd)
        .offset(x = 6.dp)
        .scale(scaleX = -1f, scaleY = 1f) // Mirrored wing
    ) {
      Text(
        text = "🪽",
        fontSize = (avatarSize.value * 0.38f).sp
      )
    }
  }
}

// -----------------------------------------------------------------------------
// 3. SPRING BLOSSOM FRAME
// -----------------------------------------------------------------------------
@Composable
private fun SpringBlossomFrame(avatarSize: Dp) {
  Box(
    modifier = Modifier.size(avatarSize * 1.35f),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = (avatarSize.toPx() / 2f) + 3.dp.toPx()
      if (radius <= 1f) return@Canvas

      // Pastel Pink & Emerald Flora Ring
      drawCircle(
        brush = Brush.sweepGradient(
          listOf(
            Color(0xFFFF80AB),
            Color(0xFF69F0AE),
            Color(0xFFFF4081),
            Color(0xFFB9F6CA),
            Color(0xFFFF80AB)
          )
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 3.dp.toPx())
      )
    }

    // Top Blossom Cluster
    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .offset(y = (-6).dp)
    ) {
      Text(
        text = "🌸",
        fontSize = (avatarSize.value * 0.32f).sp
      )
    }

    // Bottom Leaves & Flower
    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .offset(x = (-2).dp, y = 2.dp)
    ) {
      Text(
        text = "🌺",
        fontSize = (avatarSize.value * 0.26f).sp
      )
    }

    Box(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .offset(x = 2.dp, y = 2.dp)
    ) {
      Text(
        text = "🌿",
        fontSize = (avatarSize.value * 0.24f).sp
      )
    }
  }
}

// -----------------------------------------------------------------------------
// 4. STARRY MOON FRAME
// -----------------------------------------------------------------------------
@Composable
private fun StarryMoonFrame(avatarSize: Dp) {
  Box(
    modifier = Modifier.size(avatarSize * 1.35f),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = (avatarSize.toPx() / 2f) + 3.dp.toPx()
      if (radius <= 1f) return@Canvas

      drawCircle(
        brush = Brush.sweepGradient(
          listOf(
            Color(0xFFB388FF),
            Color(0xFFFFD700),
            Color(0xFF7C4DFF),
            Color(0xFFB388FF)
          )
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 3.dp.toPx())
      )
    }

    // Crescent Moon on Top Right
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .offset(x = 2.dp, y = (-4).dp)
    ) {
      Text(
        text = "🌙",
        fontSize = (avatarSize.value * 0.32f).sp
      )
    }

    // Hanging Stars
    Box(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .offset(x = 2.dp, y = 2.dp)
    ) {
      Text(
        text = "⭐",
        fontSize = (avatarSize.value * 0.24f).sp
      )
    }
  }
}

// -----------------------------------------------------------------------------
// 5. IMPERIAL RUBY ROSES FRAME
// -----------------------------------------------------------------------------
@Composable
private fun RubyRosesFrame(avatarSize: Dp) {
  Box(
    modifier = Modifier.size(avatarSize * 1.35f),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = (avatarSize.toPx() / 2f) + 3.dp.toPx()
      if (radius <= 1f) return@Canvas

      drawCircle(
        brush = Brush.sweepGradient(
          listOf(
            Color(0xFFFF1744),
            Color(0xFFFFD700),
            Color(0xFFD50000),
            Color(0xFFFF8A80),
            Color(0xFFFF1744)
          )
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 3.5.dp.toPx())
      )
    }

    // Rose on Top Left
    Box(
      modifier = Modifier
        .align(Alignment.TopStart)
        .offset(x = (-2).dp, y = (-4).dp)
    ) {
      Text(
        text = "🌹",
        fontSize = (avatarSize.value * 0.30f).sp
      )
    }

    // Rose on Bottom Right
    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .offset(x = 2.dp, y = 2.dp)
    ) {
      Text(
        text = "🌹",
        fontSize = (avatarSize.value * 0.30f).sp
      )
    }

    // Ruby Gem in Bottom Center
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .offset(y = 2.dp)
    ) {
      Text(
        text = "💎",
        fontSize = (avatarSize.value * 0.20f).sp
      )
    }
  }
}

// -----------------------------------------------------------------------------
// 6. ICE CRYSTAL LOTUS FRAME
// -----------------------------------------------------------------------------
@Composable
private fun IceLotusFrame(avatarSize: Dp) {
  Box(
    modifier = Modifier.size(avatarSize * 1.35f),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = (avatarSize.toPx() / 2f) + 3.dp.toPx()
      if (radius <= 1f) return@Canvas

      drawCircle(
        brush = Brush.sweepGradient(
          listOf(
            Color(0xFF00E5FF),
            Color(0xFF80D8FF),
            Color(0xFFE0F7FA),
            Color(0xFF00B0FF),
            Color(0xFF00E5FF)
          )
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 3.5.dp.toPx())
      )
    }

    // Lotus Flower on Top
    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .offset(y = (-6).dp)
    ) {
      Text(
        text = "🪷",
        fontSize = (avatarSize.value * 0.34f).sp
      )
    }

    // Snowflake at Bottom
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .offset(y = 4.dp)
    ) {
      Text(
        text = "❄️",
        fontSize = (avatarSize.value * 0.24f).sp
      )
    }
  }
}

// -----------------------------------------------------------------------------
// 7. GOLDEN HEART TIARA FRAME
// -----------------------------------------------------------------------------
@Composable
private fun HeartTiaraFrame(avatarSize: Dp) {
  Box(
    modifier = Modifier.size(avatarSize * 1.35f),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = (avatarSize.toPx() / 2f) + 3.dp.toPx()
      if (radius <= 1f) return@Canvas

      drawCircle(
        brush = Brush.sweepGradient(
          listOf(
            Color(0xFFFF4081),
            Color(0xFFFFD700),
            Color(0xFFFF80AB),
            Color(0xFFFFB300),
            Color(0xFFFF4081)
          )
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 3.dp.toPx())
      )
    }

    // Tiara + Heart at Top
    Box(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .offset(y = (-6).dp)
    ) {
      Text(
        text = "💖",
        fontSize = (avatarSize.value * 0.32f).sp
      )
    }
  }
}

// -----------------------------------------------------------------------------
// 8. CYBER MATRIX FRAME
// -----------------------------------------------------------------------------
@Composable
private fun CyberMatrixFrame(avatarSize: Dp) {
  Box(
    modifier = Modifier.size(avatarSize * 1.35f),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = (avatarSize.toPx() / 2f) + 4.dp.toPx()
      if (radius <= 1f) return@Canvas

      // High-tech segmented arcs
      drawArc(
        brush = Brush.sweepGradient(listOf(Color(0xFF00E5FF), Color(0xFF76FF03), Color(0xFF00E5FF))),
        startAngle = 45f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2, radius * 2),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
      )

      drawArc(
        brush = Brush.sweepGradient(listOf(Color(0xFFFF007F), Color(0xFFB026FF), Color(0xFFFF007F))),
        startAngle = 225f,
        sweepAngle = 90f,
        useCenter = false,
        topLeft = Offset(center.x - radius, center.y - radius),
        size = Size(radius * 2, radius * 2),
        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
      )
    }

    // Cyber HUD Accents
    Box(
      modifier = Modifier
        .align(Alignment.TopEnd)
        .offset(x = 2.dp, y = (-2).dp)
    ) {
      Text(
        text = "⚡",
        fontSize = (avatarSize.value * 0.26f).sp
      )
    }

    Box(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .offset(x = (-2).dp, y = 2.dp)
    ) {
      Text(
        text = "💠",
        fontSize = (avatarSize.value * 0.22f).sp
      )
    }
  }
}

// -----------------------------------------------------------------------------
// 9. VIP ROYAL LAUREL & JEWELED FRAME (Matches Reference Image 20260915_103914)
// -----------------------------------------------------------------------------
@Composable
private fun VipRoyalFrame(preset: String, avatarSize: Dp) {
  // Extract level (e.g. VIP_3_MAJESTIC -> 3, VIP_1_IMPERIAL -> 1)
  val level = remember(preset) {
    val regex = "VIP_(\\d+)".toRegex()
    regex.find(preset)?.groupValues?.get(1)?.toIntOrNull() ?: 1
  }

  val gemColor = when (level) {
    1 -> Color(0xFFFFD700) // Imperial Gold
    2 -> Color(0xFF00E5FF) // Royal Cyan Diamond
    3 -> Color(0xFFFF0055) // Majestic Ruby
    4 -> Color(0xFF9D00FF) // Sovereign Amethyst
    5 -> Color(0xFF00FF88) // Monarch Emerald
    6 -> Color(0xFFFF3D00) // Celestial Solar Flame
    7 -> Color(0xFFFF00A0) // Overlord Magenta
    8 -> Color(0xFFFFEA00) // Emperor Gold
    9 -> Color(0xFF00F0FF) // Supreme Cosmic
    else -> Color(0xFFFF1744) // Godlike Crimson
  }

  Box(
    modifier = Modifier.size(avatarSize * 1.35f),
    contentAlignment = Alignment.Center
  ) {
    // Outer Laurel Wreath Ring & Medallion Glow Canvas
    Canvas(modifier = Modifier.fillMaxSize()) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val center = Offset(size.width / 2f, size.height / 2f)
      val radius = (avatarSize.toPx() / 2f) + 3.dp.toPx()
      if (radius <= 1f) return@Canvas

      // 1. Radiant outer aura
      drawCircle(
        brush = Brush.radialGradient(
          listOf(gemColor.copy(alpha = 0.35f), Color.Transparent),
          center = center,
          radius = radius * 1.25f
        ),
        radius = radius * 1.25f,
        center = center
      )

      // 2. Thick Golden Laurel Rim
      drawCircle(
        brush = Brush.sweepGradient(
          listOf(
            Color(0xFFFFD700),
            Color(0xFFFFA000),
            Color(0xFFFFF8E1),
            Color(0xFFFFB300),
            Color(0xFFFF8F00),
            Color(0xFFFFD700)
          )
        ),
        radius = radius,
        center = center,
        style = Stroke(width = 4.dp.toPx())
      )

      // 3. Inner polished accent ring
      drawCircle(
        color = Color(0xFFFFECB3),
        radius = radius - 3.5.dp.toPx(),
        center = center,
        style = Stroke(width = 1.2.dp.toPx())
      )

      // 4. Laurel leaf pairs along left and right flanks
      val leafPairs = 7
      for (i in 1..leafPairs) {
        // Left side leaves (from 110 deg to 250 deg)
        val angleDegLeft = 110f + (i * (140f / (leafPairs + 1)))
        val angleRadLeft = angleDegLeft * (Math.PI.toFloat() / 180f)
        val lx = center.x + (radius + 2.5.dp.toPx()) * cos(angleRadLeft)
        val ly = center.y + (radius + 2.5.dp.toPx()) * sin(angleRadLeft)
        drawCircle(
          brush = Brush.radialGradient(listOf(Color(0xFFFFE082), Color(0xFFFFB300))),
          radius = 3.dp.toPx(),
          center = Offset(lx, ly)
        )

        // Right side leaves (from 70 deg to -70 deg)
        val angleDegRight = 70f - (i * (140f / (leafPairs + 1)))
        val angleRadRight = angleDegRight * (Math.PI.toFloat() / 180f)
        val rx = center.x + (radius + 2.5.dp.toPx()) * cos(angleRadRight)
        val ry = center.y + (radius + 2.5.dp.toPx()) * sin(angleRadRight)
        drawCircle(
          brush = Brush.radialGradient(listOf(Color(0xFFFFE082), Color(0xFFFFB300))),
          radius = 3.dp.toPx(),
          center = Offset(rx, ry)
        )
      }
    }

    // Top Imperial Crown with Ruby/Gem Apex (Vector Canvas)
    Canvas(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .offset(y = (-4).dp)
        .size((avatarSize.value * 0.38f).dp)
    ) {
      val w = size.width
      val h = size.height
      if (w <= 1f || h <= 1f) return@Canvas
      val crownPath = Path().apply {
        moveTo(w * 0.05f, h * 0.88f)
        lineTo(w * 0.95f, h * 0.88f)
        lineTo(w * 0.90f, h * 0.28f)
        lineTo(w * 0.65f, h * 0.58f)
        lineTo(w * 0.50f, h * 0.06f)
        lineTo(w * 0.35f, h * 0.58f)
        lineTo(w * 0.10f, h * 0.28f)
        close()
      }
      drawPath(
        crownPath,
        Brush.verticalGradient(
          listOf(Color(0xFFFFE082), Color(0xFFFFD700), Color(0xFFFF8F00))
        )
      )
      // Imperial Jewels
      drawCircle(Color(0xFFFF1744), radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.06f))
      drawCircle(Color(0xFF00E5FF), radius = w * 0.05f, center = Offset(w * 0.10f, h * 0.28f))
      drawCircle(Color(0xFF00E5FF), radius = w * 0.05f, center = Offset(w * 0.90f, h * 0.28f))
    }

    // Bottom-Left Royal Star Crest Medallion (Vector Canvas, No Emoji)
    Canvas(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .offset(x = (-1).dp, y = (-2).dp)
        .size((avatarSize.value * 0.34f).dp)
    ) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val cx = size.width / 2f
      val cy = size.height / 2f
      val r = size.width / 2f
      if (r <= 1f) return@Canvas

      // Outer gold rim
      drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFFD700), Color(0xFFFFA000), Color(0xFF8D6E63))),
        radius = r,
        center = Offset(cx, cy)
      )
      // Inner royal metallic disc
      drawCircle(
        Brush.radialGradient(listOf(Color(0xFF4A0072), Color(0xFF1F0038))),
        radius = r * 0.76f,
        center = Offset(cx, cy)
      )
      // 5-Pointed Star
      val starPath = Path().apply {
        val points = 5
        val outerR = r * 0.60f
        val innerR = r * 0.28f
        for (step in 0 until points * 2) {
          val radiusVal = if (step % 2 == 0) outerR else innerR
          val angle = (step * (360f / (points * 2)) - 90f) * (Math.PI.toFloat() / 180f)
          val px = cx + radiusVal * kotlin.math.cos(angle)
          val py = cy + radiusVal * kotlin.math.sin(angle)
          if (step == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
      }
      drawPath(starPath, Brush.linearGradient(listOf(Color(0xFFFFE082), Color(0xFFFFD700))))
    }

    // Bottom Ornate "VIP X" Ribbon Banner
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .offset(y = 6.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(
          Brush.horizontalGradient(
            listOf(Color(0xFF880E4F), Color(0xFFC2185B), Color(0xFF880E4F))
          )
        )
        .border(1.2.dp, Brush.horizontalGradient(listOf(Color(0xFFFFD700), Color(0xFFFFA000))), RoundedCornerShape(8.dp))
        .padding(horizontal = 6.dp, vertical = 1.dp),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "VIP $level",
        color = Color(0xFFFFD700),
        fontSize = (avatarSize.value * 0.14f).coerceAtLeast(8f).sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.5.sp
      )
    }
  }
}

