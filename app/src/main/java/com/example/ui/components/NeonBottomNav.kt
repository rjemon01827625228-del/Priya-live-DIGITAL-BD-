package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.erlive.app.R

enum class AppNavTab(val title: String) {
  LIVE("LIVE"),
  PARTY("PARTY"),
  DISCOVER("DISCOVER"),
  CHAT("CHAT"),
  ME("ME")
}

private data class NavTabPalette(
  val orbTop: Color,
  val orbMid: Color,
  val orbBottom: Color,
  val orbRim: Color,
  val ambientGlow: Color
)

private fun paletteForTab(tab: AppNavTab): NavTabPalette = when (tab) {
  AppNavTab.LIVE -> NavTabPalette(
    orbTop = Color(0xFFFF2EE6),
    orbMid = Color(0xFF7B0EFF),
    orbBottom = Color(0xFF3E00DC),
    orbRim = Color(0xFFFF9AF8),
    ambientGlow = Color(0xFFFF00D4)
  )
  AppNavTab.PARTY -> NavTabPalette(
    orbTop = Color(0xFFFF46B8),
    orbMid = Color(0xFFA012FF),
    orbBottom = Color(0xFF5A00DC),
    orbRim = Color(0xFFFFA9E2),
    ambientGlow = Color(0xFFD62CFF)
  )
  AppNavTab.DISCOVER -> NavTabPalette(
    orbTop = Color(0xFFAD2BFF),
    orbMid = Color(0xFF472BFF),
    orbBottom = Color(0xFF007BFF),
    orbRim = Color(0xFF9BE7FF),
    ambientGlow = Color(0xFF4F5BFF)
  )
  AppNavTab.CHAT -> NavTabPalette(
    orbTop = Color(0xFFFF3688),
    orbMid = Color(0xFFBF1EFF),
    orbBottom = Color(0xFF4F14E6),
    orbRim = Color(0xFFFFA6D2),
    ambientGlow = Color(0xFFFF2E93)
  )
  AppNavTab.ME -> NavTabPalette(
    orbTop = Color(0xFF3876FF),
    orbMid = Color(0xFF0092FF),
    orbBottom = Color(0xFF00CCF5),
    orbRim = Color(0xFF9DF0FF),
    ambientGlow = Color(0xFF00D4FF)
  )
}

/**
 * Premium Frosted-Glass Bottom Navigation Bar with Sliding Color-Changing Active Orb.
 * Uses the exact 5 3D icons extracted from the user-provided design:
 * LIVE (white/purple TV), PARTY (3D popper), DISCOVER (3D planet), CHAT (3D bubble), Me (3D avatar + gold star).
 * Switching tabs smoothly slides the glossy glowing orb and transitions its color gradient & text color.
 */
@Composable
fun NeonBottomNav(
  currentTab: AppNavTab,
  onTabSelected: (AppNavTab) -> Unit,
  modifier: Modifier = Modifier
) {
  val responsiveBottomPadding = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 6.dp)
  val targetPalette = paletteForTab(currentTab)

  val orbTop by animateColorAsState(
    targetValue = targetPalette.orbTop,
    animationSpec = tween(durationMillis = 320),
    label = "nav_orb_top"
  )
  val orbMid by animateColorAsState(
    targetValue = targetPalette.orbMid,
    animationSpec = tween(durationMillis = 320),
    label = "nav_orb_mid"
  )
  val orbBottom by animateColorAsState(
    targetValue = targetPalette.orbBottom,
    animationSpec = tween(durationMillis = 320),
    label = "nav_orb_bottom"
  )
  val orbRim by animateColorAsState(
    targetValue = targetPalette.orbRim,
    animationSpec = tween(durationMillis = 320),
    label = "nav_orb_rim"
  )
  val ambientGlow by animateColorAsState(
    targetValue = targetPalette.ambientGlow,
    animationSpec = tween(durationMillis = 320),
    label = "nav_ambient_glow"
  )

  val tabs = remember {
    listOf(
      AppNavTab.LIVE,
      AppNavTab.PARTY,
      AppNavTab.DISCOVER,
      AppNavTab.CHAT,
      AppNavTab.ME
    )
  }
  val activeIndex = tabs.indexOf(currentTab).coerceAtLeast(0)

  Column(
    modifier = modifier
      .fillMaxWidth()
      .testTag("neon_bottom_nav_bar")
      .padding(start = 8.dp, end = 8.dp, bottom = responsiveBottomPadding),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 560.dp)
        .height(74.dp),
      contentAlignment = Alignment.Center
    ) {
      val capsuleW = maxWidth
      val capsuleH = maxHeight
      val borderInset = 3.5.dp
      val innerW = (capsuleW - borderInset * 2).coerceAtLeast(0.dp)
      val innerH = (capsuleH - borderInset * 2).coerceAtLeast(0.dp)
      val tabW = innerW / tabs.size
      val isCompact = capsuleW < 340.dp

      // Outer gradient neon capsule bar
      Box(
        modifier = Modifier
          .fillMaxSize()
          .shadow(
            elevation = 12.dp,
            shape = RoundedCornerShape(percent = 50),
            ambientColor = ambientGlow,
            spotColor = ambientGlow
          )
          .clip(RoundedCornerShape(percent = 50))
          .border(
            width = 3.2.dp,
            brush = Brush.horizontalGradient(
              colors = listOf(
                Color(0xFFFF00DC),
                Color(0xFFAA00FF),
                Color(0xFF4A28FF),
                Color(0xFF0091FF),
                Color(0xFF00E5FF)
              )
            ),
            shape = RoundedCornerShape(percent = 50)
          )
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                Color(0xFFFCF3FF),
                Color(0xFFF3EEFF),
                Color(0xFFEDF2FF),
                Color(0xFFE9F4FF),
                Color(0xFFE0F6FF)
              )
            )
          )
          .testTag("neon_bottom_nav_capsule")
      ) {
        // Subtle glossy vertical frosted sheen over capsule interior
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(
                  Color.White.copy(alpha = 0.72f),
                  Color.White.copy(alpha = 0.14f),
                  Color(0xFFC9D5FF).copy(alpha = 0.30f)
                )
              )
            )
        )

        if (innerW > 2.dp && innerH > 2.dp) {
          val indicatorOffsetX by animateDpAsState(
            targetValue = borderInset + tabW * activeIndex,
            animationSpec = spring(
              dampingRatio = 0.76f,
              stiffness = Spring.StiffnessMediumLow
            ),
            label = "nav_sliding_orb_x"
          )

          // Sliding 3D Glossy Active Orb Capsule
          val orbVisualW = (tabW + 4.dp).coerceAtMost(innerW)
          val orbVisualX = (indicatorOffsetX - 2.dp).coerceIn(borderInset, borderInset + innerW - orbVisualW)
          Box(
            modifier = Modifier
              .offset(x = orbVisualX, y = borderInset)
              .width(orbVisualW)
              .height(innerH)
              .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(percent = 50),
                ambientColor = ambientGlow,
                spotColor = ambientGlow
              )
              .clip(RoundedCornerShape(percent = 50))
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val w = size.width
              val h = size.height
              if (w <= 2f || h <= 2f) return@Canvas
              val cr = CornerRadius(h / 2f, h / 2f)

              // Rich vertical 3D gradient orb body
              drawRoundRect(
                brush = Brush.verticalGradient(
                  colors = listOf(orbTop, orbMid, orbBottom)
                ),
                size = Size(w, h),
                cornerRadius = cr
              )

              // Inner top glossy arc sheen (3D glass dome highlight)
              drawRoundRect(
                brush = Brush.verticalGradient(
                  colors = listOf(
                    Color.White.copy(alpha = 0.45f),
                    Color.White.copy(alpha = 0.06f),
                    Color.Transparent
                  ),
                  startY = h * 0.04f,
                  endY = h * 0.54f
                ),
                topLeft = Offset(w * 0.08f, h * 0.05f),
                size = Size(w * 0.84f, h * 0.48f),
                cornerRadius = CornerRadius(h * 0.45f, h * 0.45f)
              )

              // Crisp bright luminous rim stroke
              drawRoundRect(
                brush = Brush.verticalGradient(
                  colors = listOf(
                    orbRim.copy(alpha = 0.95f),
                    Color.White.copy(alpha = 0.25f),
                    orbTop.copy(alpha = 0.70f)
                  )
                ),
                topLeft = Offset(1.5f, 1.5f),
                size = Size((w - 3f).coerceAtLeast(1f), (h - 3f).coerceAtLeast(1f)),
                cornerRadius = CornerRadius(h / 2f, h / 2f),
                style = Stroke(width = 2.6f)
              )
            }
          }

          // Vertical thin lavender dividers between inactive adjacent tabs
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = borderInset),
            verticalAlignment = Alignment.CenterVertically
          ) {
            for (i in 0 until tabs.size - 1) {
              Spacer(modifier = Modifier.weight(1f))
              val hideDivider = (i == activeIndex || i + 1 == activeIndex)
              val divAlpha by animateFloatAsState(
                targetValue = if (hideDivider) 0f else 0.58f,
                animationSpec = tween(durationMillis = 200),
                label = "nav_div_alpha_$i"
              )
              Box(
                modifier = Modifier
                  .width(1.6.dp)
                  .height(32.dp)
                  .graphicsLayer { alpha = divAlpha }
                  .clip(RoundedCornerShape(999.dp))
                  .background(
                    Brush.verticalGradient(
                      colors = listOf(
                        Color(0xFF9EA2FF).copy(alpha = 0.25f),
                        Color(0xFF7B8BFF),
                        Color(0xFF9EA2FF).copy(alpha = 0.25f)
                      )
                    )
                  )
              )
            }
            Spacer(modifier = Modifier.weight(1f))
          }
        }

        // 5 Interactive Navigation Tabs
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = borderInset, vertical = borderInset),
          verticalAlignment = Alignment.CenterVertically
        ) {
          NavTabCell(
            label = "LIVE",
            tag = "nav_tab_live",
            isSelected = currentTab == AppNavTab.LIVE,
            isCompact = isCompact,
            onClick = { onTabSelected(AppNavTab.LIVE) },
            modifier = Modifier.weight(1f)
          ) { selected ->
            val tvTint by animateColorAsState(
              targetValue = if (selected) Color.White else Color(0xFF4214B8),
              animationSpec = tween(durationMillis = 260),
              label = "live_tv_tint"
            )
            Image(
              painter = painterResource(id = R.drawable.ic_nav_live_tv),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              colorFilter = ColorFilter.tint(tvTint),
              modifier = Modifier.size(if (isCompact) 26.dp else 30.dp)
            )
          }

          NavTabCell(
            label = "PARTY",
            tag = "nav_tab_party",
            isSelected = currentTab == AppNavTab.PARTY,
            isCompact = isCompact,
            onClick = { onTabSelected(AppNavTab.PARTY) },
            modifier = Modifier.weight(1f)
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_nav_party_3d),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              modifier = Modifier.size(if (isCompact) 28.dp else 33.dp)
            )
          }

          NavTabCell(
            label = "DISCOVER",
            tag = "nav_tab_discover",
            isSelected = currentTab == AppNavTab.DISCOVER,
            isCompact = isCompact,
            onClick = { onTabSelected(AppNavTab.DISCOVER) },
            modifier = Modifier.weight(1f)
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_nav_discover_3d),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              modifier = Modifier.size(if (isCompact) 30.dp else 36.dp)
            )
          }

          NavTabCell(
            label = "CHAT",
            tag = "nav_tab_chat",
            isSelected = currentTab == AppNavTab.CHAT,
            isCompact = isCompact,
            onClick = { onTabSelected(AppNavTab.CHAT) },
            modifier = Modifier.weight(1f)
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_nav_chat_3d),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              modifier = Modifier.size(if (isCompact) 26.dp else 31.dp)
            )
          }

          NavTabCell(
            label = "Me",
            tag = "nav_tab_me",
            isSelected = currentTab == AppNavTab.ME,
            isCompact = isCompact,
            onClick = { onTabSelected(AppNavTab.ME) },
            modifier = Modifier.weight(1f)
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_nav_me_3d),
              contentDescription = null,
              contentScale = ContentScale.Fit,
              modifier = Modifier.size(if (isCompact) 27.dp else 32.dp)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NavTabCell(
  label: String,
  tag: String,
  isSelected: Boolean,
  isCompact: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  icon: @Composable (Boolean) -> Unit
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val fontScale = LocalDensity.current.fontScale

  val scale by animateFloatAsState(
    targetValue = when {
      isPressed -> 0.88f
      isSelected -> 1.05f
      else -> 0.96f
    },
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "nav_cell_scale_$tag"
  )

  val textColor by animateColorAsState(
    targetValue = if (isSelected) Color.White else Color(0xFF0E0C2E),
    animationSpec = tween(durationMillis = 260),
    label = "nav_cell_text_$tag"
  )

  val labelSp = when {
    isCompact && fontScale > 1.25f -> 7.5.sp
    isCompact && label.length >= 8 -> 8.5.sp
    isCompact -> 9.5.sp
    fontScale > 1.25f -> 9.sp
    label.length >= 8 -> 10.sp
    else -> 11.sp
  }

  Column(
    modifier = modifier
      .fillMaxHeight()
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .semantics {
        contentDescription = label
        role = Role.Tab
        selected = isSelected
      }
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      )
      .padding(horizontal = 2.dp, vertical = 3.dp)
      .testTag(tag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center
  ) {
    Box(
      modifier = Modifier.height(if (isCompact) 30.dp else 35.dp),
      contentAlignment = Alignment.Center
    ) {
      icon(isSelected)
    }
    Spacer(modifier = Modifier.height(1.dp))
    Text(
      text = label,
      color = textColor,
      fontSize = labelSp,
      fontWeight = FontWeight.Black,
      letterSpacing = if (isCompact) 0.sp else 0.15.sp,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis
    )
  }
}
