package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * ER LIVE — Complete App Premium Glow & Glassmorphism Design Tokens & Components
 *
 * Implements the authoritative visual language from Reference Image 1:
 * - Refined translucent glass surfaces with soft specular reflection highlights
 * - Controlled vibrant neon glow borders (Cyan, Violet, Magenta/Pink, Gold, Electric Blue)
 * - Layered depth that stands out beautifully over video live streams & dark party backgrounds
 */
object GlassGlowTokens {
  // Vibrant Neon Glow Colors
  val NeonCyan = Color(0xFF00E5FF)
  val NeonCyanDeep = Color(0xFF0097A7)
  val NeonViolet = Color(0xFFBD00FF)
  val NeonPurple = Color(0xFF7C4DFF)
  val NeonPurpleDeep = Color(0xFF651FFF)
  val NeonPink = Color(0xFFFF007F)
  val NeonPinkBright = Color(0xFFFF4081)
  val NeonGold = Color(0xFFFFD700)
  val NeonAmber = Color(0xFFFFB300)
  val NeonBlue = Color(0xFF2979FF)
  val NeonBlueBright = Color(0xFF448AFF)

  // Glass Surface Tints
  val DarkGlassSurface = Color(0xCC0D0022)
  val DeepGlassBackground = Color(0xE6080018)
  val FrostedGlassWhite = Color(0x18FFFFFF)
  val FrostedGlassHighlight = Color(0x33FFFFFF)

  // Button Glass Backgrounds (matching 5 buttons in Reference Image 1)
  val CallButtonGlass = listOf(Color(0xE60D4755), Color(0xF203262E))
  val EmojiButtonGlass = listOf(Color(0xE64A3410), Color(0xF2281C06))
  val MuteButtonGlass = listOf(Color(0xE6381463), Color(0xF21E0738))
  val GiftButtonGlass = listOf(Color(0xE64D0D2E), Color(0xF22B0418))
  val SettingsButtonGlass = listOf(Color(0xE6122C6B), Color(0xF2091638))

  val CyanButtonGlass = CallButtonGlass
  val GoldButtonGlass = EmojiButtonGlass
  val PurpleButtonGlass = MuteButtonGlass
  val PinkButtonGlass = GiftButtonGlass
  val BlueButtonGlass = SettingsButtonGlass

  // Neon Border Gradients
  val ProfileBorderGradient = Brush.horizontalGradient(
    listOf(NeonCyan, Color(0xFF00B0FF), NeonPurple, NeonViolet)
  )

  val BottomBarBorderGradient = Brush.horizontalGradient(
    listOf(NeonCyan, NeonPurple, NeonPink, NeonBlue)
  )

  val CallBorderGradient = Brush.verticalGradient(
    listOf(NeonCyan, NeonCyanDeep)
  )

  val EmojiBorderGradient = Brush.verticalGradient(
    listOf(NeonGold, NeonAmber)
  )

  val MuteBorderGradient = Brush.verticalGradient(
    listOf(Color(0xFFE040FB), NeonPurpleDeep)
  )

  val GiftBorderGradient = Brush.verticalGradient(
    listOf(NeonPinkBright, Color(0xFFC51162))
  )

  val SettingsBorderGradient = Brush.verticalGradient(
    listOf(NeonBlueBright, Color(0xFF2962FF))
  )

  val CyanGlowBorder = CallBorderGradient
  val GoldGlowBorder = EmojiBorderGradient
  val PurpleGlowBorder = MuteBorderGradient
  val PinkGlowBorder = GiftBorderGradient
  val BlueGlowBorder = SettingsBorderGradient
}

/**
 * Reusable Glassmorphism Surface Container with subtle inner sheen reflection
 */
@Composable
fun GlassmorphicCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(22.dp),
  backgroundColor: Color = GlassGlowTokens.DarkGlassSurface,
  borderBrush: Brush? = null,
  borderColor: Color = Color.Transparent,
  borderWidth: Dp = 1.2.dp,
  glowColor: Color = Color.Transparent,
  glowElevation: Dp = 0.dp,
  content: @Composable BoxScope.() -> Unit
) {
  val borderModifier = when {
    borderBrush != null -> Modifier.border(borderWidth, borderBrush, shape)
    borderColor != Color.Transparent -> Modifier.border(borderWidth, borderColor, shape)
    else -> Modifier
  }

  val shadowModifier = if (glowElevation > 0.dp && glowColor != Color.Transparent) {
    Modifier.shadow(
      elevation = glowElevation,
      shape = shape,
      ambientColor = glowColor,
      spotColor = glowColor
    )
  } else {
    Modifier
  }

  Box(
    modifier = modifier
      .then(shadowModifier)
      .clip(shape)
      .background(backgroundColor)
      // Inner soft specular sheen on top half
      .drawBehind {
        if (size.width <= 1f || size.height <= 1f) return@drawBehind
        drawRect(
          brush = Brush.verticalGradient(
            colors = listOf(
              Color(0x24FFFFFF),
              Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.45f
          )
        )
      }
      .then(borderModifier),
    contentAlignment = Alignment.Center,
    content = content
  )
}
