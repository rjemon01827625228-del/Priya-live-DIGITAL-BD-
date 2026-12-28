package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.erlive.app.R
import com.example.ui.loading.PriyaErrorKind
import com.example.ui.loading.PriyaLoadError
import com.example.ui.loading.PriyaLoadingManager

private val PriyaDeepPurple = Color(0xFF1A0633)
private val PriyaDarkVoid = Color(0xFF0A021A)
private val PriyaRoyalBlue = Color(0xFF2563EB)
private val PriyaElectricViolet = Color(0xFF9333EA)
private val PriyaSoftViolet = Color(0xFFC084FC)
private val PriyaAccentBlue = Color(0xFF38BDF8)

enum class PriyaLoaderSize(val logoDp: Dp, val ringDp: Dp, val strokeDp: Dp) {
  COMPACT(logoDp = 24.dp, ringDp = 38.dp, strokeDp = 2.4.dp),
  BUTTON(logoDp = 16.dp, ringDp = 24.dp, strokeDp = 2.dp),
  SECTION(logoDp = 46.dp, ringDp = 76.dp, strokeDp = 3.2.dp),
  HERO(logoDp = 72.dp, ringDp = 114.dp, strokeDp = 4.dp)
}

/**
 * Premium Branded Loading Indicator using the official existing Priya Live logo asset
 * surrounded by two counter-rotating dark-purple / royal-blue / violet glowing rings
 * and smooth gentle breathing pulse.
 */
@Composable
fun PriyaBrandedLoader(
  modifier: Modifier = Modifier,
  loaderSize: PriyaLoaderSize = PriyaLoaderSize.SECTION,
  label: String? = "Loading...",
  showLogo: Boolean = true,
  testTag: String = "priya_branded_loader"
) {
  val infiniteTransition = rememberInfiniteTransition(label = "priya_loader_anim")

  val outerRotation by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1500, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "outer_ring_rotation"
  )

  val innerRotation by infiniteTransition.animateFloat(
    initialValue = 360f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 2200, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "inner_ring_rotation"
  )

  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.04f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "logo_pulse"
  )

  val glowAlpha by infiniteTransition.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.78f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "glow_pulse"
  )

  Column(
    modifier = modifier.testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Box(
      modifier = Modifier
        .size(loaderSize.ringDp)
        .scale(pulseScale),
      contentAlignment = Alignment.Center
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        if (size.width <= 1f || size.height <= 1f) return@Canvas
        val strokePx = loaderSize.strokeDp.toPx()
        val innerStrokePx = (strokePx * 0.72f).coerceAtLeast(1.4.dp.toPx())
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerRadius = (size.minDimension / 2f) - strokePx
        if (outerRadius <= 1f) return@Canvas

        // Subtle dark purple + violet radial glow behind logo
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(
              PriyaElectricViolet.copy(alpha = glowAlpha * 0.45f),
              PriyaRoyalBlue.copy(alpha = glowAlpha * 0.25f),
              Color.Transparent
            ),
            center = center,
            radius = (outerRadius * 1.15f).coerceAtLeast(1f)
          ),
          radius = outerRadius * 1.15f,
          center = center
        )

        // Subtle track ring
        drawCircle(
          color = PriyaSoftViolet.copy(alpha = 0.14f),
          radius = outerRadius,
          center = center,
          style = Stroke(width = strokePx * 0.65f)
        )

        // Ring 1: Outer sweeping Royal Blue -> Violet -> Dark Purple gradient ring
        rotate(degrees = outerRotation, pivot = center) {
          drawArc(
            brush = Brush.sweepGradient(
              colors = listOf(
                PriyaDeepPurple.copy(alpha = 0.05f),
                PriyaRoyalBlue,
                PriyaAccentBlue,
                PriyaElectricViolet,
                PriyaSoftViolet
              ),
              center = center
            ),
            startAngle = 0f,
            sweepAngle = 255f,
            useCenter = false,
            topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
            size = Size(outerRadius * 2f, outerRadius * 2f),
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
          )
        }

        // Ring 2: Inner counter-rotating Violet -> Royal Blue dual-arc ring
        val innerRadius = (outerRadius - strokePx * 2.1f).coerceAtLeast(outerRadius * 0.78f).coerceAtLeast(1f)
        rotate(degrees = innerRotation, pivot = center) {
          drawArc(
            brush = Brush.sweepGradient(
              colors = listOf(
                Color.Transparent,
                PriyaElectricViolet,
                PriyaRoyalBlue,
                PriyaSoftViolet
              ),
              center = center
            ),
            startAngle = 20f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
            size = Size(innerRadius * 2f, innerRadius * 2f),
            style = Stroke(width = innerStrokePx, cap = StrokeCap.Round)
          )
          drawArc(
            brush = Brush.sweepGradient(
              colors = listOf(
                Color.Transparent,
                PriyaAccentBlue,
                PriyaElectricViolet
              ),
              center = center
            ),
            startAngle = 200f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
            size = Size(innerRadius * 2f, innerRadius * 2f),
            style = Stroke(width = innerStrokePx, cap = StrokeCap.Round)
          )
        }
      }

      if (showLogo) {
        Box(
          modifier = Modifier
            .size(loaderSize.logoDp)
            .clip(CircleShape)
            .background(PriyaDeepPurple)
            .border(1.dp, PriyaSoftViolet.copy(alpha = 0.45f), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_priya_live_logo),
            contentDescription = "Priya Live Loading",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
          )
        }
      }
    }

    if (!label.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = label,
        color = Color(0xFFE9D5FF),
        fontSize = if (loaderSize == PriyaLoaderSize.HERO) 14.sp else 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp,
        textAlign = TextAlign.Center
      )
    }
  }
}

/**
 * Full-screen branded overlay for app startup, initial route blocking loads, or modal waits.
 * Strictly guards active Live / Party Room sessions so broadcasts/seats/mic/chat are never covered.
 */
@Composable
fun PriyaFullScreenLoadingOverlay(
  visible: Boolean,
  label: String = "Loading...",
  allowOverActiveRoom: Boolean = false,
  modifier: Modifier = Modifier
) {
  val canShow = visible && PriyaLoadingManager.Global.canShowFullScreenOverlay(allowOverActiveRoom)
  AnimatedVisibility(
    visible = canShow,
    enter = fadeIn(tween(180)),
    exit = fadeOut(tween(220))
  ) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              PriyaDarkVoid.copy(alpha = 0.94f),
              PriyaDeepPurple.copy(alpha = 0.96f),
              PriyaDarkVoid.copy(alpha = 0.94f)
            )
          )
        )
        .testTag("priya_fullscreen_loading_overlay"),
      contentAlignment = Alignment.Center
    ) {
      PriyaBrandedLoader(
        loaderSize = PriyaLoaderSize.HERO,
        label = label
      )
    }
  }
}

/**
 * Centered section / initial-page branded loader.
 */
@Composable
fun PriyaSectionLoadingState(
  label: String = "Loading...",
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 36.dp)
      .testTag("priya_section_loading"),
    contentAlignment = Alignment.Center
  ) {
    PriyaBrandedLoader(
      loaderSize = PriyaLoaderSize.SECTION,
      label = label
    )
  }
}

/**
 * Consistent Pull-To-Refresh wrapper using Material 3 PullToRefreshBox paired with a compact
 * Priya Live dual-ring branded indicator pill. Single-flight refresh guards prevent duplicate calls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriyaPullToRefreshBox(
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit
) {
  val pullState = rememberPullToRefreshState()

  PullToRefreshBox(
    isRefreshing = isRefreshing,
    onRefresh = {
      if (!isRefreshing) {
        onRefresh()
      }
    },
    state = pullState,
    modifier = modifier.testTag("priya_pull_to_refresh"),
    indicator = {
      val fraction = pullState.distanceFraction.coerceIn(0f, 1.2f)
      if (isRefreshing || fraction > 0.08f) {
        Box(
          modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 12.dp)
            .alpha(if (isRefreshing) 1f else (fraction * 1.15f).coerceIn(0f, 1f))
            .scale(if (isRefreshing) 1f else (0.72f + 0.28f * fraction).coerceIn(0.72f, 1.05f))
            .clip(CircleShape)
            .background(PriyaDeepPurple.copy(alpha = 0.95f))
            .border(1.2.dp, PriyaElectricViolet.copy(alpha = 0.7f), CircleShape)
            .padding(6.dp),
          contentAlignment = Alignment.Center
        ) {
          PriyaBrandedLoader(
            loaderSize = PriyaLoaderSize.COMPACT,
            label = null,
            testTag = "priya_pull_refresh_indicator"
          )
        }
      }
    }
  ) {
    content()
  }
}

/**
 * Compact dual-ring button spinner paired cleanly with button label to prevent double-submits.
 */
@Composable
fun PriyaButtonLoadingContent(
  isLoading: Boolean,
  text: String,
  loadingText: String = "Processing...",
  textColor: Color = Color.White,
  fontSize: Int = 13,
  fontWeight: FontWeight = FontWeight.Bold
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center
  ) {
    if (isLoading) {
      PriyaBrandedLoader(
        loaderSize = PriyaLoaderSize.BUTTON,
        label = null,
        showLogo = false,
        testTag = "priya_button_spinner"
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = loadingText,
        color = textColor,
        fontSize = fontSize.sp,
        fontWeight = fontWeight
      )
    } else {
      Text(
        text = text,
        color = textColor,
        fontSize = fontSize.sp,
        fontWeight = fontWeight
      )
    }
  }
}

/**
 * Clean non-blocking error card with offline / timeout / permission-denied recovery & Retry button.
 */
@Composable
fun PriyaLoadErrorBanner(
  error: PriyaLoadError,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier
) {
  val icon = when (error.kind) {
    PriyaErrorKind.OFFLINE -> Icons.Filled.WifiOff
    PriyaErrorKind.TIMEOUT -> Icons.Filled.CloudOff
    PriyaErrorKind.PERMISSION_DENIED, PriyaErrorKind.AUTH_EXPIRED -> Icons.Filled.Lock
    PriyaErrorKind.UNKNOWN -> Icons.Filled.CloudOff
  }

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .testTag("priya_error_banner"),
    shape = RoundedCornerShape(16.dp),
    color = Color(0xE61F083A),
    border = BorderStroke(1.dp, PriyaElectricViolet.copy(alpha = 0.6f))
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f)
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = PriyaAccentBlue,
          modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = error.message,
          color = Color(0xFFE9D5FF),
          fontSize = 12.sp,
          fontWeight = FontWeight.Medium
        )
      }

      Spacer(modifier = Modifier.width(10.dp))

      Button(
        onClick = onRetry,
        colors = ButtonDefaults.buttonColors(
          containerColor = PriyaRoyalBlue,
          contentColor = Color.White
        ),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        modifier = Modifier
          .height(34.dp)
          .testTag("priya_retry_button")
      ) {
        Icon(
          imageVector = Icons.Filled.Refresh,
          contentDescription = "Retry",
          modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text("Retry", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
      }
    }
  }
}

/**
 * Scroll-to-bottom pagination loader footer.
 */
@Composable
fun PriyaPaginationFooter(
  isLoadingMore: Boolean,
  hasMore: Boolean,
  onLoadMore: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  if (!isLoadingMore && !hasMore) return

  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 14.dp)
      .testTag("priya_pagination_footer"),
    contentAlignment = Alignment.Center
  ) {
    if (isLoadingMore) {
      PriyaBrandedLoader(
        loaderSize = PriyaLoaderSize.COMPACT,
        label = "Loading more..."
      )
    } else if (hasMore && onLoadMore != null) {
      Button(
        onClick = onLoadMore,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF28104B)),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, PriyaElectricViolet.copy(alpha = 0.5f))
      ) {
        Text("Load More", color = Color(0xFFE9D5FF), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

/**
 * Branded async media/avatar image loader with compact Priya dual-ring placeholder during load
 * and graceful fallback on failure.
 */
@Composable
fun PriyaBrandedAsyncImage(
  model: Any?,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop,
  fallbackRes: Int = R.drawable.img_profile_max
) {
  SubcomposeAsyncImage(
    model = model,
    contentDescription = contentDescription,
    modifier = modifier,
    contentScale = contentScale,
    loading = {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(PriyaDeepPurple),
        contentAlignment = Alignment.Center
      ) {
        PriyaBrandedLoader(
          loaderSize = PriyaLoaderSize.COMPACT,
          label = null,
          showLogo = false
        )
      }
    },
    error = {
      Image(
        painter = painterResource(id = fallbackRes),
        contentDescription = contentDescription,
        modifier = Modifier.fillMaxSize(),
        contentScale = contentScale
      )
    }
  )
}
