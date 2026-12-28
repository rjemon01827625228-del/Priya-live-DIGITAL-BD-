package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPinkBright

// --- Custom Vector Composables matching the exact Screenshot Icons ---

/**
 * Compass icon in purple circle with 4-point star rose
 */
@Composable
fun CompassIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(18.dp)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val r = size.minDimension / 2f
    val center = Offset(size.width / 2f, size.height / 2f)

    // Outer circle
    drawCircle(
      color = Color(0xFF6B00B8),
      radius = r,
      center = center
    )
    drawCircle(
      color = Color.White.copy(alpha = 0.8f),
      radius = r,
      center = center,
      style = Stroke(width = 1.2f)
    )

    // Compass 4-point star
    val p = Path().apply {
      moveTo(center.x, center.y - r * 0.72f) // North
      lineTo(center.x + r * 0.18f, center.y - r * 0.18f)
      lineTo(center.x + r * 0.72f, center.y) // East
      lineTo(center.x + r * 0.18f, center.y + r * 0.18f)
      lineTo(center.x, center.y + r * 0.72f) // South
      lineTo(center.x - r * 0.18f, center.y + r * 0.18f)
      lineTo(center.x - r * 0.72f, center.y) // West
      lineTo(center.x - r * 0.18f, center.y - r * 0.18f)
      close()
    }
    drawPath(path = p, color = Color.White)

    // Center circle
    drawCircle(color = Color(0xFF6B00B8), radius = r * 0.22f, center = center)
    drawCircle(color = Color.White, radius = r * 0.1f, center = center)
  }
}

/**
 * Flame icon with vibrant Cyan-to-Magenta gradient
 */
@Composable
fun GradientFlameIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(18.dp)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val w = size.width
    val h = size.height

    val flamePath = Path().apply {
      moveTo(w * 0.5f, h * 0.05f)
      cubicTo(w * 0.72f, h * 0.25f, w * 0.95f, h * 0.55f, w * 0.75f, h * 0.85f)
      cubicTo(w * 0.62f, h * 1.0f, w * 0.38f, h * 1.0f, w * 0.25f, h * 0.85f)
      cubicTo(w * 0.05f, h * 0.55f, w * 0.28f, h * 0.25f, w * 0.5f, h * 0.05f)
      close()
    }
    drawPath(
      path = flamePath,
      brush = Brush.verticalGradient(
        colors = listOf(Color(0xFF00F0FF), Color(0xFF0088FF), Color(0xFFFF007F))
      )
    )

    // Inner flame tongue
    val innerPath = Path().apply {
      moveTo(w * 0.5f, h * 0.45f)
      cubicTo(w * 0.65f, h * 0.6f, w * 0.68f, h * 0.78f, w * 0.55f, h * 0.9f)
      cubicTo(w * 0.45f, h * 0.9f, w * 0.35f, h * 0.78f, w * 0.38f, h * 0.6f)
      close()
    }
    drawPath(
      path = innerPath,
      brush = Brush.verticalGradient(
        colors = listOf(Color(0xFFE0FFFF), Color(0xFF00F0FF))
      )
    )
  }
}

/**
 * PK badge with 3-pointed crown on top
 */
@Composable
fun PkCrownBadgeIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(20.dp)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val w = size.width
    val h = size.height

    // 3-point crown on top
    val crownPath = Path().apply {
      moveTo(w * 0.2f, h * 0.35f)
      lineTo(w * 0.1f, h * 0.12f) // left point
      lineTo(w * 0.35f, h * 0.24f)
      lineTo(w * 0.5f, h * 0.04f) // center tall point
      lineTo(w * 0.65f, h * 0.24f)
      lineTo(w * 0.9f, h * 0.12f) // right point
      lineTo(w * 0.8f, h * 0.35f)
      close()
    }
    drawPath(
      path = crownPath,
      color = Color.White
    )

    // Badge frame
    drawRoundRect(
      color = Color(0xFFB000FF),
      topLeft = Offset(w * 0.05f, h * 0.35f),
      size = Size(w * 0.9f, h * 0.6f),
      cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
      color = Color.White,
      topLeft = Offset(w * 0.05f, h * 0.35f),
      size = Size(w * 0.9f, h * 0.6f),
      cornerRadius = CornerRadius(4f, 4f),
      style = Stroke(width = 1.2f)
    )
  }
}

/**
 * User icon with small + badge
 */
@Composable
fun FollowUserPlusIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(18.dp)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val w = size.width
    val h = size.height

    // Head
    drawCircle(
      color = Color.White,
      radius = w * 0.22f,
      center = Offset(w * 0.4f, h * 0.3f)
    )

    // Shoulders
    val bodyPath = Path().apply {
      moveTo(w * 0.1f, h * 0.9f)
      cubicTo(w * 0.1f, h * 0.62f, w * 0.7f, h * 0.62f, w * 0.7f, h * 0.9f)
      close()
    }
    drawPath(path = bodyPath, color = Color.White)

    // Plus sign on the right
    val plusCx = w * 0.78f
    val plusCy = h * 0.65f
    val s = w * 0.16f
    drawLine(
      color = Color(0xFF00F0FF),
      start = Offset(plusCx - s, plusCy),
      end = Offset(plusCx + s, plusCy),
      strokeWidth = 2.5f,
      cap = StrokeCap.Round
    )
    drawLine(
      color = Color(0xFF00F0FF),
      start = Offset(plusCx, plusCy - s),
      end = Offset(plusCx, plusCy + s),
      strokeWidth = 2.5f,
      cap = StrokeCap.Round
    )
  }
}

/**
 * 4 rounded square tiles (Grid view)
 */
@Composable
fun GridTilesIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(16.dp)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val s = size.width * 0.42f
    val gap = size.width * 0.16f
    val r = 2.5f

    // Top-left
    drawRoundRect(
      color = Color.White,
      topLeft = Offset(0f, 0f),
      size = Size(s, s),
      cornerRadius = CornerRadius(r, r)
    )
    // Top-right
    drawRoundRect(
      color = Color.White,
      topLeft = Offset(s + gap, 0f),
      size = Size(s, s),
      cornerRadius = CornerRadius(r, r)
    )
    // Bottom-left
    drawRoundRect(
      color = Color.White,
      topLeft = Offset(0f, s + gap),
      size = Size(s, s),
      cornerRadius = CornerRadius(r, r)
    )
    // Bottom-right
    drawRoundRect(
      color = Color.White,
      topLeft = Offset(s + gap, s + gap),
      size = Size(s, s),
      cornerRadius = CornerRadius(r, r)
    )
  }
}

/**
 * 5-pointed star icon
 */
@Composable
fun StarIcon(
  modifier: Modifier = Modifier,
  tint: Color = Color(0xFFFF4081)
) {
  Canvas(modifier = modifier.size(15.dp)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val rOut = size.minDimension / 2f
    val rIn = rOut * 0.45f
    val cx = size.width / 2f
    val cy = size.height / 2f

    val starPath = Path()
    for (i in 0 until 10) {
      val r = if (i % 2 == 0) rOut else rIn
      val angle = Math.toRadians((i * 36 - 90).toDouble())
      val x = cx + (r * Math.cos(angle)).toFloat()
      val y = cy + (r * Math.sin(angle)).toFloat()
      if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
    }
    starPath.close()
    drawPath(path = starPath, color = tint)
  }
}

/**
 * Wireframe Globe with latitude & longitude lines
 */
@Composable
fun GlobeWireframeIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(16.dp)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val r = size.minDimension / 2f
    val center = Offset(size.width / 2f, size.height / 2f)

    // Outer circle
    drawCircle(
      color = Color.White,
      radius = r - 1f,
      center = center,
      style = Stroke(width = 1.4f)
    )

    // Equator line
    drawLine(
      color = Color.White,
      start = Offset(center.x - r + 1f, center.y),
      end = Offset(center.x + r - 1f, center.y),
      strokeWidth = 1.2f
    )

    // Central meridian line
    drawLine(
      color = Color.White,
      start = Offset(center.x, center.y - r + 1f),
      end = Offset(center.x, center.y + r - 1f),
      strokeWidth = 1.2f
    )

    // Elliptical longitude loop
    drawOval(
      color = Color.White,
      topLeft = Offset(center.x - r * 0.5f, center.y - r + 1f),
      size = Size(r, (r - 1f) * 2f),
      style = Stroke(width = 1.2f)
    )
  }
}

// --- Bottom Navigation Vector Icons ---

/**
 * TV / Play Monitor Icon for LIVE tab
 */
@Composable
fun TvPlayIcon(
  modifier: Modifier = Modifier,
  tint: Color = Color.White
) {
  Canvas(modifier = modifier.size(24.dp)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val w = size.width
    val h = size.height

    // TV Rounded Screen
    val screenTop = h * 0.12f
    val screenHeight = h * 0.72f
    drawRoundRect(
      color = tint,
      topLeft = Offset(w * 0.1f, screenTop),
      size = Size(w * 0.8f, screenHeight),
      cornerRadius = CornerRadius(5f, 5f),
      style = Stroke(width = 2.2f)
    )

    // Play triangle in the center
    val triPath = Path().apply {
      moveTo(w * 0.42f, screenTop + screenHeight * 0.28f)
      lineTo(w * 0.65f, screenTop + screenHeight * 0.5f)
      lineTo(w * 0.42f, screenTop + screenHeight * 0.72f)
      close()
    }
    drawPath(path = triPath, color = tint)

    // Antenna legs on top
    drawLine(
      color = tint,
      start = Offset(w * 0.5f, screenTop),
      end = Offset(w * 0.32f, 0f),
      strokeWidth = 1.8f,
      cap = StrokeCap.Round
    )
    drawLine(
      color = tint,
      start = Offset(w * 0.5f, screenTop),
      end = Offset(w * 0.68f, 0f),
      strokeWidth = 1.8f,
      cap = StrokeCap.Round
    )
  }
}

/**
 * Festive Party Popper Cone with colorful confetti explosion
 */
@Composable
fun PartyPopperIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(24.dp)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val w = size.width
    val h = size.height

    // Party horn cone pointing upper-right
    val conePath = Path().apply {
      moveTo(w * 0.15f, h * 0.85f) // tip at bottom left
      lineTo(w * 0.55f, h * 0.55f)
      lineTo(w * 0.35f, h * 0.35f)
      close()
    }
    drawPath(
      path = conePath,
      brush = Brush.linearGradient(
        colors = listOf(Color(0xFFFFB300), Color(0xFFFF1744))
      )
    )

    // Confetti ribbons bursting out
    val ribbon1 = Path().apply {
      moveTo(w * 0.48f, h * 0.45f)
      cubicTo(w * 0.6f, h * 0.28f, w * 0.75f, h * 0.4f, w * 0.85f, h * 0.2f)
    }
    drawPath(path = ribbon1, color = Color(0xFF00E5FF), style = Stroke(width = 2.4f, cap = StrokeCap.Round))

    val ribbon2 = Path().apply {
      moveTo(w * 0.4f, h * 0.38f)
      cubicTo(w * 0.48f, h * 0.18f, w * 0.65f, h * 0.18f, w * 0.65f, h * 0.05f)
    }
    drawPath(path = ribbon2, color = Color(0xFFFF4081), style = Stroke(width = 2.2f, cap = StrokeCap.Round))

    // Sparkle dots
    drawCircle(color = Color(0xFFFFD600), radius = 2f, center = Offset(w * 0.78f, h * 0.35f))
    drawCircle(color = Color(0xFF00E676), radius = 1.8f, center = Offset(w * 0.88f, h * 0.12f))
    drawCircle(color = Color(0xFFFF3D00), radius = 2.2f, center = Offset(w * 0.52f, h * 0.12f))
  }
}

/**
 * Saturn-like ringed planet for DISCOVER tab
 */
@Composable
fun DiscoverPlanetIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(24.dp)) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return@Canvas
    val center = Offset(w * 0.5f, h * 0.5f)

    // Planet sphere
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0xFF40C4FF), Color(0xFF0288D1), Color(0xFF01579B)),
        center = Offset(center.x - w * 0.1f, center.y - h * 0.1f),
        radius = w * 0.35f
      ),
      radius = w * 0.28f,
      center = center
    )

    // Tilted ring looping around
    val ringPath = Path().apply {
      addOval(
        androidx.compose.ui.geometry.Rect(
          center.x - w * 0.46f,
          center.y - h * 0.18f,
          center.x + w * 0.46f,
          center.y + h * 0.18f
        )
      )
    }
    drawOval(
      brush = Brush.horizontalGradient(
        colors = listOf(Color(0xFF00E5FF), Color(0xFFE1F5FE), Color(0xFF00E5FF))
      ),
      topLeft = Offset(center.x - w * 0.46f, center.y - h * 0.16f),
      size = Size(w * 0.92f, h * 0.32f),
      style = Stroke(width = 2.2f)
    )

    // Star sparkles
    drawCircle(color = Color(0xFF00E5FF), radius = 1.6f, center = Offset(w * 0.18f, h * 0.28f))
    drawCircle(color = Color(0xFF00E5FF), radius = 1.6f, center = Offset(w * 0.85f, h * 0.72f))
  }
}

/**
 * Magenta Smiling Chat Bubble for CHAT tab
 */
@Composable
fun SmileyChatIcon(
  modifier: Modifier = Modifier,
  hasNotification: Boolean = false
) {
  Canvas(modifier = modifier.size(24.dp)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val w = size.width
    val h = size.height

    // Rounded square chat body
    drawRoundRect(
      brush = Brush.linearGradient(
        colors = listOf(Color(0xFFFF1493), Color(0xFFFF007F))
      ),
      topLeft = Offset(w * 0.1f, h * 0.1f),
      size = Size(w * 0.8f, h * 0.8f),
      cornerRadius = CornerRadius(10f, 10f)
    )

    // Smiley eyes
    drawCircle(color = Color.White, radius = 1.6f, center = Offset(w * 0.38f, h * 0.42f))
    drawCircle(color = Color.White, radius = 1.6f, center = Offset(w * 0.62f, h * 0.42f))

    // Smiling mouth arc
    val smilePath = Path().apply {
      moveTo(w * 0.34f, h * 0.58f)
      cubicTo(w * 0.42f, h * 0.72f, w * 0.58f, h * 0.72f, w * 0.66f, h * 0.58f)
    }
    drawPath(
      path = smilePath,
      color = Color.White,
      style = Stroke(width = 1.8f, cap = StrokeCap.Round)
    )

    // Red notification dot
    if (hasNotification) {
      drawCircle(
        color = Color(0xFFFF1744),
        radius = 3.5f,
        center = Offset(w * 0.86f, h * 0.16f)
      )
      drawCircle(
        color = Color.White,
        radius = 3.5f,
        center = Offset(w * 0.86f, h * 0.16f),
        style = Stroke(width = 1f)
      )
    }
  }
}

/**
 * User Silhouette Avatar for ME tab
 */
@Composable
fun ProfileMeIcon(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.size(24.dp)) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    val w = size.width
    val h = size.height

    // Head circle
    drawCircle(
      brush = Brush.verticalGradient(
        colors = listOf(Color(0xFF2979FF), Color(0xFF1565C0))
      ),
      radius = w * 0.22f,
      center = Offset(w * 0.5f, h * 0.34f)
    )

    // Shoulders
    val bodyPath = Path().apply {
      moveTo(w * 0.18f, h * 0.9f)
      cubicTo(w * 0.22f, h * 0.64f, w * 0.78f, h * 0.64f, w * 0.82f, h * 0.9f)
      close()
    }
    drawPath(
      path = bodyPath,
      brush = Brush.verticalGradient(
        colors = listOf(Color(0xFF2979FF), Color(0xFF1565C0))
      )
    )
  }
}

// --- Top Navigation & Filter Bar Components ---

/**
 * Top-left "LIVE" pill badge inside live/party board card
 */
@Composable
fun NeonLiveBadge(
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(6.dp))
      .background(Color(0xCCFF0055))
      .padding(horizontal = 6.dp, vertical = 2.dp),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = "LIVE",
      color = Color.White,
      fontSize = 9.5.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.4.sp,
      maxLines = 1
    )
  }
}

/**
 * Neon Banner Card:
 * Exact Match to reference screenshot (IMG-20261022-WA0005_62409040.jpg):
 * - Cyan glowing neon border with rounded corners (16.dp)
 * - "GLOBAL TALENT & AGENCY HUB" top pill
 * - "Welcome everybody for Priya Live" bold heading
 * - 2-row grid of 20 country flags in a sleek inner container
 * - "MEGA MANAGER RECRUITMENT" neon golden pill button
 * - Highly compact, low vertical padding, perfectly responsive
 */
@Composable
fun NeonWelcomeBanner(
  modifier: Modifier = Modifier,
  welcomeText: String = "Welcome everybody for Priya Live",
  selectedCountryCode: String? = null
) {
  OfficialPromoBannerCarousel(
    modifier = modifier,
    selectedCountryCode = selectedCountryCode
  )
}

