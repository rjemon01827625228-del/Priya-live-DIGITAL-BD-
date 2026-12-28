package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Official Level Badge component conforming strictly to PRIYA LIVE design guidelines:
 * - Shows ONLY the level (e.g. LV.1, LV.10, LV.20, LV.35, LV.50)
 * - Automatic professional color tier styling (Tiers 1-5 and Level 50 Premium Gold)
 * - Professional vector-aligned aesthetics (no stickers, no emojis, no random icons)
 */
@Composable
fun OfficialLevelBadge(
  level: Int,
  modifier: Modifier = Modifier,
  fontSize: TextUnit = 10.sp
) {
  val clampedLevel = level.coerceIn(1, 50)
  val badgeRes = com.example.ui.storage.LevelSystem.getLevelBadgeDrawableRes(clampedLevel)
  val calculatedHeight = (fontSize.value * 2.2f).coerceIn(18f, 36f).dp

  androidx.compose.foundation.Image(
    painter = androidx.compose.ui.res.painterResource(id = badgeRes),
    contentDescription = "Level $clampedLevel",
    contentScale = androidx.compose.ui.layout.ContentScale.Fit,
    modifier = modifier
      .height(calculatedHeight)
      .testTag("official_level_badge_$clampedLevel")
  )
}
