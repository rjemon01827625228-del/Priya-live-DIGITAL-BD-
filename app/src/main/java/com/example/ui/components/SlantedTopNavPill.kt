package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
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

enum class TopNavTab(val title: String) {
  EXPLORE("Explore"),
  NEW("New"),
  PK("PK"),
  FOLLOW("Follow")
}

private const val ASPECT_NAV_EXPLORE = 414f / 180f
private const val ASPECT_NAV_NEW = 373f / 179f
private const val ASPECT_NAV_PK = 377f / 182f
private const val ASPECT_NAV_FOLLOW = 394f / 182f

private const val ASPECT_FILTER_ALL = 355f / 165f
private const val ASPECT_FILTER_POPULAR = 371f / 165f
private const val ASPECT_FILTER_COUNTRY = 411f / 166f
private const val ASPECT_FILTER_SEARCH = 202f / 168f
private const val ASPECT_FILTER_TROPHY = 210f / 205f

/**
 * Top Navigation Bar with the 4 exact user-provided neon buttons:
 * Explore, New, PK, Follow.
 * All buttons keep their exact original artwork and natural aspect ratios.
 */
@Composable
fun SlantedTopNavBar(
  selectedTab: TopNavTab,
  onTabSelected: (TopNavTab) -> Unit,
  modifier: Modifier = Modifier
) {
  BoxWithConstraints(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .padding(horizontal = 2.dp, vertical = 2.dp),
      horizontalArrangement = Arrangement.spacedBy(3.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      ExactImageNavButton(
        resId = R.drawable.btn_nav_explore,
        label = TopNavTab.EXPLORE.title,
        naturalAspect = ASPECT_NAV_EXPLORE,
        isSelected = selectedTab == TopNavTab.EXPLORE,
        isSelectable = true,
        tag = "top_tab_explore",
        roleType = Role.Tab,
        onClick = { onTabSelected(TopNavTab.EXPLORE) },
        modifier = Modifier.weight(ASPECT_NAV_EXPLORE)
      )

      ExactImageNavButton(
        resId = R.drawable.btn_nav_new,
        label = TopNavTab.NEW.title,
        naturalAspect = ASPECT_NAV_NEW,
        isSelected = selectedTab == TopNavTab.NEW,
        isSelectable = true,
        tag = "top_tab_new",
        roleType = Role.Tab,
        onClick = { onTabSelected(TopNavTab.NEW) },
        modifier = Modifier.weight(ASPECT_NAV_NEW)
      )

      ExactImageNavButton(
        resId = R.drawable.btn_nav_pk,
        label = TopNavTab.PK.title,
        naturalAspect = ASPECT_NAV_PK,
        isSelected = selectedTab == TopNavTab.PK,
        isSelectable = true,
        tag = "top_tab_pk",
        roleType = Role.Tab,
        onClick = { onTabSelected(TopNavTab.PK) },
        modifier = Modifier.weight(ASPECT_NAV_PK)
      )

      ExactImageNavButton(
        resId = R.drawable.btn_nav_follow,
        label = TopNavTab.FOLLOW.title,
        naturalAspect = ASPECT_NAV_FOLLOW,
        isSelected = selectedTab == TopNavTab.FOLLOW,
        isSelectable = true,
        tag = "top_tab_follow",
        roleType = Role.Tab,
        onClick = { onTabSelected(TopNavTab.FOLLOW) },
        modifier = Modifier.weight(ASPECT_NAV_FOLLOW)
      )
    }
  }
}

/**
 * Secondary Top Filter Bar with the 5 exact user-provided neon buttons:
 * All, Popular, All Country, Search, and Trophy Ranking.
 * Sized proportionally so all 5 fit cleanly on a single row with zero clipping.
 */
@Composable
fun TopSubFilterBar(
  isAllSelected: Boolean,
  isPopularSelected: Boolean,
  selectedCountry: CountryItem,
  onAllClick: () -> Unit,
  onPopularClick: () -> Unit,
  onCountryClick: () -> Unit,
  onSearchClick: () -> Unit,
  onRankingClick: () -> Unit,
  searchTag: String,
  medalTag: String,
  searchContentDescription: String,
  medalContentDescription: String,
  modifier: Modifier = Modifier
) {
  val isSpecificCountry = selectedCountry.code != "ALL"
  // Weight trophy slightly higher so the inner golden trophy visually matches the pill heights
  val trophyRowWeight = ASPECT_FILTER_TROPHY * 1.16f

  BoxWithConstraints(
    modifier = modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp)
        .padding(horizontal = 2.dp, vertical = 2.dp),
      horizontalArrangement = Arrangement.spacedBy(3.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      ExactImageNavButton(
        resId = R.drawable.btn_filter_all,
        label = "All",
        naturalAspect = ASPECT_FILTER_ALL,
        isSelected = isAllSelected,
        isSelectable = true,
        tag = "filter_all_button",
        roleType = Role.Tab,
        onClick = onAllClick,
        modifier = Modifier.weight(ASPECT_FILTER_ALL)
      )

      ExactImageNavButton(
        resId = R.drawable.btn_filter_popular,
        label = "Popular",
        naturalAspect = ASPECT_FILTER_POPULAR,
        isSelected = isPopularSelected,
        isSelectable = true,
        tag = "filter_popular_button",
        roleType = Role.Tab,
        onClick = onPopularClick,
        modifier = Modifier.weight(ASPECT_FILTER_POPULAR)
      )

      ExactImageNavButton(
        resId = R.drawable.btn_filter_all_country,
        label = if (isSpecificCountry) "${selectedCountry.flagEmoji} ${selectedCountry.name}" else "All Country",
        naturalAspect = ASPECT_FILTER_COUNTRY,
        isSelected = isSpecificCountry,
        isSelectable = true,
        tag = "filter_country_button",
        roleType = Role.Button,
        onClick = onCountryClick,
        modifier = Modifier.weight(ASPECT_FILTER_COUNTRY),
        overlay = if (isSpecificCountry) {
          {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
              val w = maxWidth
              val h = maxHeight
              Box(
                modifier = Modifier
                  .offset(x = w * 0.415f, y = h * 0.24f)
                  .width(w * 0.495f)
                  .height(h * 0.52f)
                  .clip(RoundedCornerShape(8.dp))
                  .background(
                    Brush.horizontalGradient(
                      listOf(Color(0xFF28057D), Color(0xFF0A1D8E))
                    )
                  ),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "${selectedCountry.flagEmoji} ${selectedCountry.name.take(7)}",
                  color = Color.White,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 2.dp)
                )
              }
            }
          }
        } else {
          null
        }
      )

      ExactImageNavButton(
        resId = R.drawable.btn_filter_search,
        label = searchContentDescription,
        naturalAspect = ASPECT_FILTER_SEARCH,
        isSelected = true,
        isSelectable = false,
        tag = searchTag,
        roleType = Role.Button,
        onClick = onSearchClick,
        modifier = Modifier.weight(ASPECT_FILTER_SEARCH)
      )

      ExactImageNavButton(
        resId = R.drawable.btn_filter_trophy,
        label = medalContentDescription,
        naturalAspect = ASPECT_FILTER_TROPHY,
        isSelected = true,
        isSelectable = false,
        tag = medalTag,
        roleType = Role.Button,
        onClick = onRankingClick,
        modifier = Modifier.weight(trophyRowWeight)
      )
    }
  }
}

@Composable
private fun ExactImageNavButton(
  resId: Int,
  label: String,
  naturalAspect: Float,
  isSelected: Boolean,
  isSelectable: Boolean,
  tag: String,
  roleType: Role,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  overlay: (@Composable () -> Unit)? = null
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val targetScale = when {
    isPressed -> 0.92f
    isSelectable && isSelected -> 1.03f
    isSelectable -> 0.97f
    else -> 1f
  }
  val animScale by animateFloatAsState(
    targetValue = targetScale,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "nav_btn_scale_$tag"
  )
  val targetAlpha = when {
    isPressed -> 0.92f
    isSelectable && !isSelected -> 0.80f
    else -> 1f
  }
  val animAlpha by animateFloatAsState(
    targetValue = targetAlpha,
    animationSpec = spring(stiffness = Spring.StiffnessMedium),
    label = "nav_btn_alpha_$tag"
  )

  Box(
    modifier = modifier
      .aspectRatio(naturalAspect)
      .graphicsLayer {
        scaleX = animScale
        scaleY = animScale
        alpha = animAlpha
      }
      .semantics {
        contentDescription = label
        role = roleType
        if (isSelectable) {
          selected = isSelected
        }
      }
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      )
      .testTag(tag),
    contentAlignment = Alignment.Center
  ) {
    Image(
      painter = painterResource(id = resId),
      contentDescription = null,
      contentScale = ContentScale.Fit,
      modifier = Modifier
        .fillMaxWidth()
        .fillMaxHeight()
    )
    overlay?.invoke()
  }
}
