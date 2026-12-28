package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.erlive.app.R
import com.example.ui.storage.BannerSlot
import com.example.ui.storage.DynamicBannerStorage
import com.example.ui.storage.LocalImageStorage
import kotlinx.coroutines.delay

data class OfficialPromoBanner(
  val id: String,
  val title: String,
  val drawableRes: Int? = null,
  val imageUri: String? = null,
  val countryCode: String = "ALL"
)

object OfficialBannersData {
  const val AUTO_ROTATE_INTERVAL_MS = 3000L

  val banners = listOf(
    OfficialPromoBanner(
      id = "banner_promo_priya_life",
      title = "Welcome Priya Life - Three Lakh Recharge 30% Back or Extra Reward",
      drawableRes = R.drawable.banner_promo_priya_life,
      countryCode = "ALL"
    ),
    OfficialPromoBanner(
      id = "banner_promo_manager_recruitment",
      title = "Manager Recruitment - Supervisor / Official Team - Join Our Asian Countries Team",
      drawableRes = R.drawable.banner_promo_manager_recruitment,
      countryCode = "ALL"
    )
  )
}

/**
 * Official Banner Presentation (Live & Party Top):
 * - Fixed locked box aspectRatio(2048f / 590f) with ContentScale.Crop so banners
 *   never break layout or expand container height.
 * - Combines non-deleted official banners with real-time Owner-uploaded LIVE_PARTY_TOP banners.
 * - No WhatsApp links or external redirects attached to Live & Party top banners.
 */
@Composable
fun OfficialPromoBannerCarousel(
  modifier: Modifier = Modifier,
  selectedCountryCode: String? = null
) {
  val context = LocalContext.current
  LaunchedEffect(Unit) {
    DynamicBannerStorage.getBanners(context)
    DynamicBannerStorage.getDeletedBannerIds(context)
  }

  val managedBanners by DynamicBannerStorage.bannersFlow.collectAsStateWithLifecycle()
  val deletedBannerIds by DynamicBannerStorage.deletedBannerIdsFlow.collectAsStateWithLifecycle()

  val banners = remember(managedBanners, deletedBannerIds, selectedCountryCode) {
    val normalizedCountry = selectedCountryCode?.trim()?.uppercase().orEmpty()
    val remoteTopBanners = managedBanners
      .filter {
        it.slot == BannerSlot.LIVE_PARTY_TOP &&
          it.id !in deletedBannerIds &&
          it.imageUri.isNotBlank() &&
          (normalizedCountry.isBlank() || normalizedCountry == "ALL" ||
            it.countryScope.equals("ALL", ignoreCase = true) ||
            it.countryScope.equals(normalizedCountry, ignoreCase = true))
      }
      .map { entry ->
        OfficialPromoBanner(
          id = entry.id,
          title = entry.title,
          drawableRes = null,
          imageUri = entry.imageUri,
          countryCode = entry.countryScope
        )
      }
    val builtInBanners = OfficialBannersData.banners.filter {
      it.id !in deletedBannerIds &&
        (normalizedCountry.isBlank() || normalizedCountry == "ALL" ||
          it.countryCode.equals("ALL", ignoreCase = true) ||
          it.countryCode.equals(normalizedCountry, ignoreCase = true))
    }
    remoteTopBanners + builtInBanners
  }

  if (banners.isEmpty()) return

  val pagerState = rememberPagerState(initialPage = 0, pageCount = { banners.size })

  LaunchedEffect(pagerState, banners.size) {
    if (banners.size <= 1) return@LaunchedEffect
    while (true) {
      delay(OfficialBannersData.AUTO_ROTATE_INTERVAL_MS)
      if (!pagerState.isScrollInProgress) {
        val nextPage = (pagerState.currentPage + 1) % banners.size
        pagerState.animateScrollToPage(nextPage)
      }
    }
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .aspectRatio(2048f / 590f)
      .shadow(
        elevation = 10.dp,
        shape = RoundedCornerShape(14.dp),
        ambientColor = Color(0xFF00E5FF).copy(alpha = 0.40f),
        spotColor = Color(0xFFFF007F).copy(alpha = 0.40f)
      )
      .clip(RoundedCornerShape(14.dp))
      .border(
        width = 1.2.dp,
        brush = Brush.horizontalGradient(
          listOf(
            Color(0xFF00E5FF),
            Color(0xFFFF007F),
            Color(0xFFFFD700),
            Color(0xFF00E5FF)
          )
        ),
        shape = RoundedCornerShape(14.dp)
      )
      .background(Color(0xFF060012))
      .testTag("official_promo_banner_carousel")
  ) {
    HorizontalPager(
      state = pagerState,
      beyondViewportPageCount = 1,
      modifier = Modifier
        .fillMaxSize()
        .testTag("official_promo_banner_pager")
    ) { page ->
      val pageBanner = banners[page]
      val tag = if (page == pagerState.currentPage) {
        "priya_live_welcome_banner_image"
      } else {
        "priya_live_banner_page_$page"
      }
      val uri = pageBanner.imageUri
      if (!uri.isNullOrBlank()) {
        val resolvedModel = remember(uri) {
          LocalImageStorage.resolveImageModel(
            context = context,
            candidateUri = uri,
            defaultFallbackRes = R.drawable.banner_promo_priya_life
          )
        }
        PriyaBrandedAsyncImage(
          model = resolvedModel,
          contentDescription = pageBanner.title,
          modifier = Modifier
            .fillMaxSize()
            .testTag(tag),
          contentScale = ContentScale.Crop,
          fallbackRes = R.drawable.banner_promo_priya_life
        )
      } else {
        Image(
          painter = painterResource(id = pageBanner.drawableRes ?: R.drawable.banner_promo_priya_life),
          contentDescription = pageBanner.title,
          modifier = Modifier
            .fillMaxSize()
            .testTag(tag),
          contentScale = ContentScale.Crop
        )
      }
    }

    if (banners.size > 1) {
      Row(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 5.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(Color(0x66060012))
          .padding(horizontal = 7.dp, vertical = 3.dp)
          .testTag("official_promo_banner_indicators"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        banners.forEachIndexed { index, banner ->
          val isSelected = index == pagerState.currentPage
          Box(
            modifier = Modifier
              .size(width = if (isSelected) 14.dp else 6.dp, height = 5.dp)
              .clip(CircleShape)
              .background(if (isSelected) Color(0xFFFFD700) else Color(0x88FFFFFF))
              .testTag("official_promo_banner_dot_${banner.id}")
          )
        }
      }
    }
  }
}
