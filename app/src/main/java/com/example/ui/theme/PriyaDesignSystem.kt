package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared design tokens and responsive text/pill primitives for PRIYA LIVE.
 * Keeps visual styling cohesive across Profile, Gift Box, User Info, VIP,
 * Room, Store, Agency, Wallet, and Navigation without clipping on narrow
 * viewports or scaled system fonts.
 */
object PriyaUiTokens {
  val MinTouchTarget: Dp = 48.dp
  val MinButtonHeight: Dp = 40.dp
  val MinPillHeight: Dp = 32.dp
  val ScreenHorizontalPadding: Dp = 14.dp
  val CompactHorizontalPadding: Dp = 10.dp
  val CardCornerRadius: Dp = 16.dp
  val PillCornerRadius: Dp = 999.dp

  val PrimaryAccentBrush: Brush = Brush.horizontalGradient(
    colors = listOf(Color(0xFFFF007F), Color(0xFF9C27B0), Color(0xFF00E5FF))
  )

  val GlassSurfaceGradient: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF210742), Color(0xFF120026))
  )
}

@Composable
fun PriyaResponsiveText(
  text: String,
  modifier: Modifier = Modifier,
  style: TextStyle = MaterialTheme.typography.bodyMedium,
  color: Color = Color.White,
  fontWeight: FontWeight? = null,
  maxLines: Int = 1,
  softWrap: Boolean = maxLines > 1,
  textAlign: TextAlign? = null,
  overflow: TextOverflow = TextOverflow.Ellipsis
) {
  Text(
    text = text,
    modifier = modifier,
    style = if (fontWeight != null) style.copy(fontWeight = fontWeight) else style,
    color = color,
    maxLines = maxLines,
    softWrap = softWrap,
    textAlign = textAlign,
    overflow = overflow
  )
}
