package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.ui.storage.LevelSystem
import com.example.ui.storage.PlatformBadge
import com.example.ui.storage.PresetBadgeDrawableImage

/**
 * Canonical resolver mapping gender and the 49 user-provided country button drawables
 * to their exact pre-cropped transparent PNG resources in res/drawable/.
 */
object ProfileBadgeAssets {

  @DrawableRes
  fun getGenderDrawableRes(gender: String): Int {
    val clean = gender.trim().lowercase()
    return if (clean == "female" || clean == "f" || clean.contains("♀")) {
      R.drawable.btn_gender_female
    } else {
      R.drawable.btn_gender_male
    }
  }

  private val COUNTRY_RESOURCE_MAP: Map<String, Int> = mapOf(
    "afghanistan" to R.drawable.btn_country_afghanistan,
    "af" to R.drawable.btn_country_afghanistan,
    "🇦🇫" to R.drawable.btn_country_afghanistan,

    "armenia" to R.drawable.btn_country_armenia,
    "am" to R.drawable.btn_country_armenia,
    "🇦🇲" to R.drawable.btn_country_armenia,

    "azerbaijan" to R.drawable.btn_country_azerbaijan,
    "az" to R.drawable.btn_country_azerbaijan,
    "🇦🇿" to R.drawable.btn_country_azerbaijan,

    "bahrain" to R.drawable.btn_country_bahrain,
    "bh" to R.drawable.btn_country_bahrain,
    "🇧🇭" to R.drawable.btn_country_bahrain,

    "bangladesh" to R.drawable.btn_country_bangladesh,
    "bd" to R.drawable.btn_country_bangladesh,
    "🇧🇩" to R.drawable.btn_country_bangladesh,

    "bhutan" to R.drawable.btn_country_bhutan,
    "bt" to R.drawable.btn_country_bhutan,
    "🇧🇹" to R.drawable.btn_country_bhutan,

    "brunei" to R.drawable.btn_country_brunei,
    "bn" to R.drawable.btn_country_brunei,
    "🇧🇳" to R.drawable.btn_country_brunei,

    "cambodia" to R.drawable.btn_country_cambodia,
    "kh" to R.drawable.btn_country_cambodia,
    "🇰🇭" to R.drawable.btn_country_cambodia,

    "china" to R.drawable.btn_country_china,
    "cn" to R.drawable.btn_country_china,
    "🇨🇳" to R.drawable.btn_country_china,

    "cyprus" to R.drawable.btn_country_cyprus,
    "cy" to R.drawable.btn_country_cyprus,
    "🇨🇾" to R.drawable.btn_country_cyprus,

    "east timor" to R.drawable.btn_country_east_timor,
    "east_timor" to R.drawable.btn_country_east_timor,

    "georgia" to R.drawable.btn_country_georgia,
    "ge" to R.drawable.btn_country_georgia,
    "🇬🇪" to R.drawable.btn_country_georgia,

    "india" to R.drawable.btn_country_india,
    "in" to R.drawable.btn_country_india,
    "🇮🇳" to R.drawable.btn_country_india,

    "indonesia" to R.drawable.btn_country_indonesia,
    "id" to R.drawable.btn_country_indonesia,
    "🇮🇩" to R.drawable.btn_country_indonesia,

    "iran" to R.drawable.btn_country_iran,
    "ir" to R.drawable.btn_country_iran,
    "🇮🇷" to R.drawable.btn_country_iran,

    "iraq" to R.drawable.btn_country_iraq,
    "iq" to R.drawable.btn_country_iraq,
    "🇮🇶" to R.drawable.btn_country_iraq,

    "israel" to R.drawable.btn_country_israel,
    "il" to R.drawable.btn_country_israel,
    "🇮🇱" to R.drawable.btn_country_israel,

    "japan" to R.drawable.btn_country_japan,
    "jp" to R.drawable.btn_country_japan,
    "🇯🇵" to R.drawable.btn_country_japan,

    "jordan" to R.drawable.btn_country_jordan,
    "jo" to R.drawable.btn_country_jordan,
    "🇯🇴" to R.drawable.btn_country_jordan,

    "kazakhstan" to R.drawable.btn_country_kazakhstan,
    "kz" to R.drawable.btn_country_kazakhstan,
    "🇰🇿" to R.drawable.btn_country_kazakhstan,

    "kuwait" to R.drawable.btn_country_kuwait,
    "kw" to R.drawable.btn_country_kuwait,
    "🇰🇼" to R.drawable.btn_country_kuwait,

    "kyrgyzstan" to R.drawable.btn_country_kyrgyzstan,
    "kg" to R.drawable.btn_country_kyrgyzstan,
    "🇰🇬" to R.drawable.btn_country_kyrgyzstan,

    "laos" to R.drawable.btn_country_laos,
    "la" to R.drawable.btn_country_laos,
    "🇱🇦" to R.drawable.btn_country_laos,

    "malaysia" to R.drawable.btn_country_malaysia,
    "my" to R.drawable.btn_country_malaysia,
    "🇲🇾" to R.drawable.btn_country_malaysia,

    "maldives" to R.drawable.btn_country_maldives,
    "mv" to R.drawable.btn_country_maldives,
    "🇲🇻" to R.drawable.btn_country_maldives,

    "mongolia" to R.drawable.btn_country_mongolia,
    "mn" to R.drawable.btn_country_mongolia,
    "🇲🇳" to R.drawable.btn_country_mongolia,

    "myanmar" to R.drawable.btn_country_myanmar,
    "mm" to R.drawable.btn_country_myanmar,
    "🇲🇲" to R.drawable.btn_country_myanmar,

    "nepal" to R.drawable.btn_country_nepal,
    "np" to R.drawable.btn_country_nepal,
    "🇳🇵" to R.drawable.btn_country_nepal,

    "north korea" to R.drawable.btn_country_north_korea,
    "north_korea" to R.drawable.btn_country_north_korea,
    "kp" to R.drawable.btn_country_north_korea,
    "🇰🇵" to R.drawable.btn_country_north_korea,

    "oman" to R.drawable.btn_country_oman,
    "om" to R.drawable.btn_country_oman,
    "🇴🇲" to R.drawable.btn_country_oman,

    "pakistan" to R.drawable.btn_country_pakistan,
    "pk" to R.drawable.btn_country_pakistan,
    "🇵🇰" to R.drawable.btn_country_pakistan,

    "palestine" to R.drawable.btn_country_palestine,
    "ps" to R.drawable.btn_country_palestine,
    "🇵🇸" to R.drawable.btn_country_palestine,

    "philippines" to R.drawable.btn_country_philippines,
    "ph" to R.drawable.btn_country_philippines,
    "🇵🇭" to R.drawable.btn_country_philippines,

    "qatar" to R.drawable.btn_country_qatar,
    "qa" to R.drawable.btn_country_qatar,
    "🇶🇦" to R.drawable.btn_country_qatar,

    "russia" to R.drawable.btn_country_russia,
    "ru" to R.drawable.btn_country_russia,
    "🇷🇺" to R.drawable.btn_country_russia,

    "saudi arabia" to R.drawable.btn_country_saudi_arabia,
    "saudi_arabia" to R.drawable.btn_country_saudi_arabia,
    "saudi" to R.drawable.btn_country_saudi_arabia,
    "sa" to R.drawable.btn_country_saudi_arabia,
    "ksa" to R.drawable.btn_country_saudi_arabia,
    "🇸🇦" to R.drawable.btn_country_saudi_arabia,

    "singapore" to R.drawable.btn_country_singapore,
    "sg" to R.drawable.btn_country_singapore,
    "🇸🇬" to R.drawable.btn_country_singapore,

    "south korea" to R.drawable.btn_country_south_korea,
    "south_korea" to R.drawable.btn_country_south_korea,
    "korea" to R.drawable.btn_country_south_korea,
    "kr" to R.drawable.btn_country_south_korea,
    "🇰🇷" to R.drawable.btn_country_south_korea,

    "sri lanka" to R.drawable.btn_country_sri_lanka,
    "sri_lanka" to R.drawable.btn_country_sri_lanka,
    "lk" to R.drawable.btn_country_sri_lanka,
    "🇱🇰" to R.drawable.btn_country_sri_lanka,

    "syria" to R.drawable.btn_country_syria,
    "sy" to R.drawable.btn_country_syria,
    "🇸🇾" to R.drawable.btn_country_syria,

    "tajikistan" to R.drawable.btn_country_tajikistan,
    "tj" to R.drawable.btn_country_tajikistan,
    "🇹🇯" to R.drawable.btn_country_tajikistan,

    "thailand" to R.drawable.btn_country_thailand,
    "th" to R.drawable.btn_country_thailand,
    "🇹🇭" to R.drawable.btn_country_thailand,

    "timor-leste" to R.drawable.btn_country_timor_leste,
    "timor leste" to R.drawable.btn_country_timor_leste,
    "timor_leste" to R.drawable.btn_country_timor_leste,
    "tl" to R.drawable.btn_country_timor_leste,
    "🇹🇱" to R.drawable.btn_country_timor_leste,

    "turkey" to R.drawable.btn_country_turkey,
    "tr" to R.drawable.btn_country_turkey,
    "🇹🇷" to R.drawable.btn_country_turkey,

    "turkmenistan" to R.drawable.btn_country_turkmenistan,
    "tm" to R.drawable.btn_country_turkmenistan,
    "🇹🇲" to R.drawable.btn_country_turkmenistan,

    "uae" to R.drawable.btn_country_uae,
    "united arab emirates" to R.drawable.btn_country_uae,
    "ae" to R.drawable.btn_country_uae,
    "🇦🇪" to R.drawable.btn_country_uae,

    "uzbekistan" to R.drawable.btn_country_uzbekistan,
    "uz" to R.drawable.btn_country_uzbekistan,
    "🇺🇿" to R.drawable.btn_country_uzbekistan,

    "vietnam" to R.drawable.btn_country_vietnam,
    "vn" to R.drawable.btn_country_vietnam,
    "🇻🇳" to R.drawable.btn_country_vietnam,

    "yemen" to R.drawable.btn_country_yemen,
    "ye" to R.drawable.btn_country_yemen,
    "🇾🇪" to R.drawable.btn_country_yemen
  )

  @DrawableRes
  fun getCountryDrawableRes(country: String, flagEmoji: String = ""): Int? {
    val cleanCountry = country.trim().lowercase().replace(Regex("\\s+"), " ")
    COUNTRY_RESOURCE_MAP[cleanCountry]?.let { return it }

    val cleanFlag = flagEmoji.trim().lowercase()
    if (cleanFlag.isNotEmpty()) {
      COUNTRY_RESOURCE_MAP[cleanFlag]?.let { return it }
    }

    return null
  }
}

/**
 * Unified Level Badge used identically across Me Tab, Profile Detail Screen, and Room Modals.
 * Renders the exact official asset from LevelSystem.getLevelBadgeDrawableRes(level).
 */
@Composable
fun ProfileLevelBadge(
  level: Int,
  height: Dp = 26.dp,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val clampedLevel = level.coerceIn(1, 50)
  val badgeRes = LevelSystem.getLevelBadgeDrawableRes(clampedLevel)
  val baseModifier = modifier
    .height(height)
    .clip(RoundedCornerShape(13.dp))
  val interactiveModifier = if (onClick != null) {
    baseModifier.clickable(onClick = onClick)
  } else {
    baseModifier
  }

  Image(
    painter = painterResource(id = badgeRes),
    contentDescription = "Level $clampedLevel",
    contentScale = ContentScale.Fit,
    modifier = interactiveModifier.testTag("profile_level_badge_$clampedLevel")
  )
}

/**
 * Exact glossy circular Male/Female button supplied by the user.
 */
@Composable
fun ProfileGenderButton(
  gender: String,
  size: Dp = 26.dp,
  modifier: Modifier = Modifier
) {
  val isFemale = gender.trim().lowercase().let { it == "female" || it == "f" || it.contains("♀") }
  val resId = ProfileBadgeAssets.getGenderDrawableRes(gender)
  Image(
    painter = painterResource(id = resId),
    contentDescription = if (isFemale) "Female" else "Male",
    contentScale = ContentScale.Fit,
    modifier = modifier
      .size(size)
      .testTag("profile_gender_button_${if (isFemale) "female" else "male"}")
  )
}

/**
 * Exact glossy pill country button supplied by the user (49 supported countries).
 * Never invents custom graphic buttons when a country is outside the provided set.
 */
@Composable
fun ProfileCountryButton(
  country: String,
  flagEmoji: String = "",
  height: Dp = 26.dp,
  modifier: Modifier = Modifier
) {
  val resId = ProfileBadgeAssets.getCountryDrawableRes(country, flagEmoji)
  val tagKey = country.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").ifBlank { "country" }

  if (resId != null) {
    Image(
      painter = painterResource(id = resId),
      contentDescription = country.ifBlank { "Country" },
      contentScale = ContentScale.Fit,
      modifier = modifier
        .height(height)
        .testTag("profile_country_button_$tagKey")
    )
  } else {
    val label = country.trim().ifBlank { flagEmoji.trim() }.ifBlank { "Global" }
    Box(
      modifier = modifier
        .height(height)
        .clip(RoundedCornerShape(50))
        .background(Color(0xFF1A1638))
        .border(1.dp, Color(0x55FFFFFF), RoundedCornerShape(50))
        .padding(horizontal = 10.dp),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = label,
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
      )
    }
  }
}

/**
 * Dedicated SVIP Badge Pill rendered in Row 2 (below Level + Gender + Country)
 * across Profile Mi, Profile Details, and Live/Party Room Profile Popups.
 */
@Composable
fun ProfileSvipBadgePill(
  vipLevel: Int,
  modifier: Modifier = Modifier
) {
  if (vipLevel !in 1..10) return
  val context = LocalContext.current
  val badgeAssetPath = "svip/svip_$vipLevel/badge.webp"
  val hasBadgeAsset = remember(badgeAssetPath) {
    vipLevel in setOf(1, 2, 3, 5, 6, 7, 9) && hasAssetFile(context, badgeAssetPath)
  }

  if (hasBadgeAsset) {
    Box(
      modifier = modifier.height(26.dp),
      contentAlignment = Alignment.Center
    ) {
      AssetWebpImage(
        assetPath = badgeAssetPath,
        contentDescription = "SVIP $vipLevel",
        modifier = Modifier
          .height(26.dp)
          .widthIn(min = 52.dp, max = 90.dp),
        contentScale = ContentScale.Fit
      )
    }
    return
  }

  val svipGradient = when (vipLevel) {
    1 -> listOf(Color(0xFFFFD700), Color(0xFFFFA000))
    2 -> listOf(Color(0xFF00E676), Color(0xFF00B0FF))
    3 -> listOf(Color(0xFF2979FF), Color(0xFF651FFF))
    4 -> listOf(Color(0xFFFF1744), Color(0xFFD50000))
    5 -> listOf(Color(0xFFAA00FF), Color(0xFF6200EA))
    6 -> listOf(Color(0xFF00E5FF), Color(0xFF0091EA))
    7 -> listOf(Color(0xFF9C27B0), Color(0xFF4A148C))
    8 -> listOf(Color(0xFFFF6D00), Color(0xFFDD2C00))
    9 -> listOf(Color(0xFFFFAB00), Color(0xFFFF6D00))
    else -> listOf(Color(0xFFFFD700), Color(0xFFFF1744))
  }
  Box(
    modifier = modifier
      .height(26.dp)
      .clip(RoundedCornerShape(13.dp))
      .background(Brush.horizontalGradient(svipGradient))
      .border(1.dp, Color(0xFFFFD700), RoundedCornerShape(13.dp))
      .padding(horizontal = 10.dp),
    contentAlignment = Alignment.Center
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
      Text("👑", fontSize = 11.sp)
      Text(
        text = "SVIP $vipLevel",
        fontSize = 11.sp,
        fontWeight = FontWeight.Black,
        color = Color.White,
        maxLines = 1
      )
    }
  }
}

/**
 * Unified Row 2 rendered directly beneath the clean Level + Gender + Country row.
 * Shows SVIP badge (if active & visible) alongside any assigned platform badges/tags.
 * Renders nothing (zero extra height) when neither SVIP nor assigned badges exist.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSvipAndTagsRow(
  vipLevel: Int,
  isVipEnabled: Boolean = true,
  isVipHidden: Boolean = false,
  assignedBadges: List<PlatformBadge> = emptyList(),
  onBadgeClick: ((PlatformBadge) -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val showSvip = vipLevel in 1..10 && isVipEnabled && !isVipHidden
  val visibleBadges = assignedBadges.take(10)
  if (!showSvip && visibleBadges.isEmpty()) return

  FlowRow(
    modifier = modifier
      .fillMaxWidth()
      .testTag("profile_svip_and_badges_row"),
    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    verticalArrangement = Arrangement.spacedBy(6.dp)
  ) {
    if (showSvip) {
      ProfileSvipBadgePill(
        vipLevel = vipLevel,
        modifier = Modifier.testTag("profile_svip_badge_$vipLevel")
      )
    }
    visibleBadges.forEach { badge ->
      val presetDrawableRes = badge.drawableRes
      val isPresetArtwork = badge.iconUrl.isNullOrBlank() && presetDrawableRes != null
      if (isPresetArtwork && presetDrawableRes != null) {
        Box(
          modifier = Modifier
            .height(26.dp)
            .then(
              if (onBadgeClick != null) Modifier.clickable { onBadgeClick(badge) } else Modifier
            )
            .testTag("profile_tag_badge_${badge.id}"),
          contentAlignment = Alignment.Center
        ) {
          PresetBadgeDrawableImage(
            drawableRes = presetDrawableRes,
            contentDescription = badge.title,
            modifier = Modifier
              .height(24.dp)
              .widthIn(min = 44.dp, max = 72.dp),
            contentScale = ContentScale.Fit
          )
        }
      } else {
        val parsedColor = try {
          Color(android.graphics.Color.parseColor(badge.glowColorHex))
        } catch (_: Exception) {
          Color(0xFFFFD700)
        }
        Box(
          modifier = Modifier
            .height(26.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
              Brush.horizontalGradient(
                listOf(parsedColor.copy(alpha = 0.85f), parsedColor.copy(alpha = 0.45f))
              )
            )
            .border(1.dp, parsedColor.copy(alpha = 0.85f), RoundedCornerShape(13.dp))
            .then(
              if (onBadgeClick != null) Modifier.clickable { onBadgeClick(badge) } else Modifier
            )
            .padding(horizontal = 8.dp)
            .testTag("profile_tag_badge_${badge.id}"),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            if (!badge.iconUrl.isNullOrBlank()) {
              AsyncImage(
                model = badge.iconUrl,
                contentDescription = badge.title,
                modifier = Modifier.size(16.dp),
                contentScale = ContentScale.Fit
              )
            } else {
              Icon(
                imageVector = Icons.Filled.MilitaryTech,
                contentDescription = badge.title,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
              )
            }
            Text(
              text = badge.title.take(14),
              color = Color.White,
              fontSize = 10.5.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1
            )
          }
        }
      }
    }
  }
}
