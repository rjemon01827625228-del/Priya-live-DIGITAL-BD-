package com.example.ui.components

import android.content.Context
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.SvipRewardItem
import com.example.ui.storage.SvipRewardType
import com.example.ui.storage.UserFullProfile
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.VipSystem
import kotlinx.coroutines.delay

internal fun resolveEquippedSvipReward(
  context: Context,
  userId: String,
  type: SvipRewardType,
  profile: UserFullProfile? = null
): SvipRewardItem? {
  if (userId.isBlank()) return null
  val prof = profile ?: UserProfileStorage.getProfileForUser(context, userId)
  if (prof.vipLevel !in 1..10 || !prof.isVipEnabled || prof.isVipHidden) return null

  val equippedId = when (type) {
    SvipRewardType.AVATAR_FRAME -> StoreCenterStorage.getEquippedFrame(context, userId)?.id
    SvipRewardType.ENTRY_BANNER -> StoreCenterStorage.getEquippedEntryBannerId(context, userId)
    SvipRewardType.NAMEPLATE -> StoreCenterStorage.getEquippedNameplateId(context, userId)
    SvipRewardType.PROFILE_CARD -> StoreCenterStorage.getEquippedProfileCardId(context, userId)
    SvipRewardType.CREST_BADGE -> StoreCenterStorage.getEquippedCrestBadgeId(context, userId)
  } ?: return null

  val tier = StoreCenterStorage.parseSvipTierFromRewardId(equippedId)
    ?: if (equippedId.startsWith("frame_svip_")) {
      equippedId.removePrefix("frame_svip_").toIntOrNull()
    } else null

  if (tier == null || tier !in 1..prof.vipLevel) return null
  return VipSystem.getRewardsForTier(context, tier).firstOrNull { it.type == type }
}

fun svipTierAccentColors(tierLevel: Int): List<Color> = when {
  tierLevel >= 9 -> listOf(Color(0xFFFFD700), Color(0xFFFF1744), Color(0xFF7C4DFF))
  tierLevel >= 7 -> listOf(Color(0xFFE040FB), Color(0xFF00E5FF))
  tierLevel >= 5 -> listOf(Color(0xFFAA00FF), Color(0xFFFF4081))
  tierLevel >= 3 -> listOf(Color(0xFF00B0FF), Color(0xFF7C4DFF))
  else -> listOf(Color(0xFFFFD54F), Color(0xFFFF8F00))
}

/**
 * Renders the user's equipped SVIP Crest Badge if unlocked, equipped, and VIP visibility is enabled.
 */
@Composable
fun SvipCrestBadgeIcon(
  userId: String,
  profile: UserFullProfile? = null,
  size: Dp = 24.dp,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val reward = remember(userId, profile?.vipLevel, profile?.isVipEnabled, profile?.isVipHidden) {
    resolveEquippedSvipReward(context, userId, SvipRewardType.CREST_BADGE, profile)
  } ?: return

  val assetPath = reward.primaryAssetPath ?: return
  Box(
    modifier = modifier
      .size(size)
      .clip(CircleShape)
      .border(1.dp, Brush.linearGradient(svipTierAccentColors(reward.tierLevel)), CircleShape)
      .testTag("svip_crest_badge_${reward.tierLevel}"),
    contentAlignment = Alignment.Center
  ) {
    AssetWebpImage(
      assetPath = assetPath,
      contentDescription = reward.name,
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Fit
    )
  }
}

/**
 * Renders the user's equipped SVIP Profile Card / Stage Card strip on Profile Detail views.
 */
@Composable
fun SvipProfileCardStrip(
  userId: String,
  profile: UserFullProfile,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val reward = remember(userId, profile.vipLevel, profile.isVipEnabled, profile.isVipHidden) {
    resolveEquippedSvipReward(context, userId, SvipRewardType.PROFILE_CARD, profile)
  } ?: return

  val accentColors = remember(reward.tierLevel) { svipTierAccentColors(reward.tierLevel) }
  val infiniteTransition = rememberInfiniteTransition(label = "svip_card_halo")
  val haloRotation by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(
      animation = tween(9000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart
    ),
    label = "svip_card_halo_rot"
  )

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .height(64.dp)
      .testTag("svip_profile_card_strip_${reward.tierLevel}"),
    shape = RoundedCornerShape(16.dp),
    color = Color(0xFF170B33),
    border = BorderStroke(1.2.dp, Brush.horizontalGradient(accentColors))
  ) {
    Box(modifier = Modifier.fillMaxSize()) {
      reward.primaryAssetPath?.let { bgAsset ->
        AssetWebpImage(
          assetPath = bgAsset,
          contentDescription = reward.name,
          modifier = Modifier
            .fillMaxSize()
            .alpha(0.38f),
          contentScale = ContentScale.Crop
        )
      }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              listOf(
                Color(0xDD14082C),
                Color(0x8814082C),
                Color(0xBB1E0A3C)
              )
            )
          )
      )
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f)
        ) {
          Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
          ) {
            reward.haloAssetPath?.let { haloPath ->
              AssetWebpImage(
                assetPath = haloPath,
                contentDescription = null,
                modifier = Modifier
                  .size(44.dp)
                  .graphicsLayer { rotationZ = haloRotation },
                contentScale = ContentScale.Fit
              )
            }
            reward.primaryAssetPath?.let { cardAsset ->
              AssetWebpImage(
                assetPath = cardAsset,
                contentDescription = reward.name,
                modifier = Modifier
                  .size(34.dp)
                  .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Fit
              )
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = reward.name,
              color = Color.White,
              fontWeight = FontWeight.Black,
              fontSize = 12.5.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Text(
              text = "Unlocked Royalty Stage Card • SVIP ${reward.tierLevel}",
              color = Color(0xFFFFE082),
              fontWeight = FontWeight.SemiBold,
              fontSize = 10.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
        ProfileSvipBadgePill(vipLevel = reward.tierLevel)
      }
    }
  }
}

/**
 * Animated room entrance banner overlay when a user with an equipped SVIP Entry Banner
 * joins a Live Room or Party Room (honors VIP visibility & entrance effect toggles).
 */
@Composable
fun SvipRoomEntranceBannerOverlay(
  visible: Boolean,
  userId: String,
  username: String,
  avatarUri: String?,
  avatarRes: Int = R.drawable.img_streamer_girl,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val profile = remember(userId) { UserProfileStorage.getProfileForUser(context, userId) }
  val entranceEnabled = remember(userId) {
    UserProfileStorage.isVipEntranceEffectEnabled(context, userId)
  }
  val reward = remember(userId, profile.vipLevel, profile.isVipEnabled, profile.isVipHidden, entranceEnabled) {
    if (!entranceEnabled) null
    else resolveEquippedSvipReward(context, userId, SvipRewardType.ENTRY_BANNER, profile)
  }

  LaunchedEffect(visible, reward?.id) {
    if (visible && reward != null) {
      delay(3600L)
      onDismiss()
    }
  }

  AnimatedVisibility(
    visible = visible && reward != null,
    enter = fadeIn(tween(260)) + slideInHorizontally(initialOffsetX = { -it }, animationSpec = tween(360, easing = FastOutSlowInEasing)),
    exit = fadeOut(tween(260)) + slideOutHorizontally(targetOffsetX = { it }, animationSpec = tween(300)),
    modifier = modifier
  ) {
    reward?.let { banner ->
      val accentColors = remember(banner.tierLevel) { svipTierAccentColors(banner.tierLevel) }
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(60.dp)
          .clip(RoundedCornerShape(30.dp))
          .background(Color(0xEE180838))
          .border(1.5.dp, Brush.horizontalGradient(accentColors), RoundedCornerShape(30.dp))
          .testTag("svip_room_entrance_banner_${banner.tierLevel}")
      ) {
        banner.primaryAssetPath?.let { path ->
          AssetWebpImage(
            assetPath = path,
            contentDescription = banner.name,
            modifier = Modifier
              .fillMaxSize()
              .alpha(0.55f),
            contentScale = ContentScale.Crop
          )
        }
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.horizontalGradient(
                listOf(Color(0xCC12062B), Color(0x6612062B), Color(0xBB12062B))
              )
            )
        )
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .border(1.5.dp, Color(0xFFFFD700), CircleShape)
          ) {
            if (!avatarUri.isNullOrBlank()) {
              AsyncImage(
                model = avatarUri,
                contentDescription = username,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
            } else {
              Image(
                painter = painterResource(id = avatarRes),
                contentDescription = username,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
            }
          }
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              ProfileSvipBadgePill(vipLevel = banner.tierLevel)
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = username.ifBlank { profile.username },
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            Text(
              text = "✨ Entered with ${banner.name}!",
              color = Color(0xFFFFE082),
              fontSize = 10.5.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}

/**
 * Compact SVIP chat decoration helpers for Live & Party chat bubbles (honors VIP chat toggle).
 */
data class SvipChatDecoration(
  val vipLevel: Int,
  val nameplate: SvipRewardItem?,
  val crest: SvipRewardItem?
)

@Composable
fun rememberSvipChatDecoration(senderUserId: String): SvipChatDecoration? {
  val context = LocalContext.current
  return remember(senderUserId) {
    if (senderUserId.isBlank() || senderUserId == "system") return@remember null
    val profile = UserProfileStorage.getProfileForUser(context, senderUserId)
    val chatBadgeOn = UserProfileStorage.isVipChatBadgeEnabled(context, senderUserId)
    if (profile.vipLevel !in 1..10 || !profile.isVipEnabled || profile.isVipHidden || !chatBadgeOn) {
      return@remember null
    }
    val nameplate = resolveEquippedSvipReward(context, senderUserId, SvipRewardType.NAMEPLATE, profile)
    val crest = resolveEquippedSvipReward(context, senderUserId, SvipRewardType.CREST_BADGE, profile)
    SvipChatDecoration(
      vipLevel = profile.vipLevel,
      nameplate = nameplate,
      crest = crest
    )
  }
}
