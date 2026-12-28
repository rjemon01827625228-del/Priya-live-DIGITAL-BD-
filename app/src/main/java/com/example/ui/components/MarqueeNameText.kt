package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Continuously scrolling horizontal marquee text for Party Room and Live Room nameplates.
 * Moves smoothly at all times regardless of text length so room & participant names stay dynamic.
 */
@Composable
fun AlwaysScrollingMarqueeName(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = Color.White,
  fontSize: TextUnit = 13.sp,
  lineHeight: TextUnit = TextUnit.Unspecified,
  fontWeight: FontWeight = FontWeight.Bold,
  speedDpPerSec: Float = 28f,
  minGap: Dp = 28.dp
) {
  val safeText = text.ifBlank { "User" }
  val density = LocalDensity.current
  val minGapPx = with(density) { minGap.roundToPx() }
  val extraTrailingGapPx = with(density) { 18.dp.roundToPx() }

  var measuredCyclePx by remember(safeText) { mutableIntStateOf(240) }
  val cycleDp = with(density) { measuredCyclePx.toDp().value }.coerceAtLeast(60f)
  val durationMs = ((cycleDp / speedDpPerSec.coerceAtLeast(12f)) * 1000f)
    .roundToInt()
    .coerceIn(2800, 9500)

  val infiniteTransition = rememberInfiniteTransition(label = "always_scrolling_marquee")
  val shiftFraction by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = durationMs, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "marquee_shift_fraction"
  )

  val baseStyle: TextStyle = LocalTextStyle.current.copy(
    color = color,
    fontSize = fontSize,
    fontWeight = fontWeight,
    lineHeight = lineHeight
  )

  Box(modifier = modifier.clipToBounds()) {
    SubcomposeLayout { constraints ->
      val infiniteWidthConstraints = Constraints(
        minWidth = 0,
        maxWidth = Constraints.Infinity,
        minHeight = 0,
        maxHeight = constraints.maxHeight
      )

      val primaryPlaceable = subcompose("primary_$safeText") {
        Text(
          text = safeText,
          style = baseStyle,
          maxLines = 1,
          softWrap = false
        )
      }.first().measure(infiniteWidthConstraints)

      val clonePlaceable = subcompose("clone_$safeText") {
        Text(
          text = safeText,
          style = baseStyle,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.clearAndSetSemantics {}
        )
      }.first().measure(infiniteWidthConstraints)

      val textWidthPx = primaryPlaceable.width.coerceAtLeast(1)
      val layoutWidthPx = if (constraints.hasBoundedWidth && constraints.maxWidth > 0) {
        constraints.maxWidth
      } else {
        textWidthPx
      }
      val layoutHeightPx = maxOf(constraints.minHeight, primaryPlaceable.height)

      val dynamicGapPx = maxOf(
        minGapPx,
        (layoutWidthPx - textWidthPx) + extraTrailingGapPx
      )
      val cyclePx = (textWidthPx + dynamicGapPx).coerceAtLeast(1)
      if (measuredCyclePx != cyclePx) {
        measuredCyclePx = cyclePx
      }

      val shiftPx = (shiftFraction * cyclePx).roundToInt()
      val xPrimary = -shiftPx
      val xClone = xPrimary + cyclePx
      val yOffset = ((layoutHeightPx - primaryPlaceable.height) / 2).coerceAtLeast(0)

      layout(layoutWidthPx, layoutHeightPx) {
        primaryPlaceable.placeRelative(xPrimary, yOffset)
        clonePlaceable.placeRelative(xClone, yOffset)
      }
    }
  }
}
