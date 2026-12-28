package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.ui.components.AssetWebpImage
import com.example.ui.components.AvatarFrameOverlay
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.StoreItem
import com.example.ui.storage.SvipRewardItem
import com.example.ui.storage.SvipRewardType
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.VipSystem
import com.example.ui.storage.VipTier

/**
 * SVIP CENTER SCREEN
 *
 * Implements the SVIP specifications:
 * - Top Header: Back button, Title "SVIP", Help (?), Settings (⚙)
 * - Thin Banners: "Welcome to Party" & "Welcome to Live"
 * - Horizontal SVIP level tabs (VIP+, SVIP1 - SVIP10) with diamond indicator
 * - Grand Golden Medallion Showcase with SVIP ribbon and live avatar preview
 * - Dynamic Admin Items: Strictly dynamic only (No fake frame/tag/bubble/emoji).
 *   If no items added from admin panel: shows clean "No SVIP items available yet."
 * - 5 Exclusive Privileges list with professional vector icons
 * - Fixed Bottom Wealth Card: Avatar, status, wealth value, gradient progress bar,
 *   required amount, SVIP badge, and golden "Recharge" button
 * - Verified recharge modal (100K - 51.2M) with instant VIP level unlock
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VipCenterScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }
  val profileSyncSignal by UserProfileStorage.profileUpdateSignal.collectAsState()
  val userProfile = remember(activeUserId, profileSyncSignal) {
    UserProfileStorage.getProfileForUser(context, activeUserId)
  }

  var totalRecharge by remember {
    mutableLongStateOf(UserProfileStorage.getTotalRecharge(context, activeUserId))
  }
  var currentVipLevel by remember {
    mutableIntStateOf(VipSystem.calculateVIPLevel(totalRecharge))
  }

  // Selected level: 0 = VIP+ (overview), 1..10 = SVIP1..SVIP10
  var selectedVipLevel by remember {
    mutableIntStateOf(if (currentVipLevel > 0) currentVipLevel else 1)
  }

  var equippedFrameId by remember {
    mutableStateOf(StoreCenterStorage.getEquippedFrame(context, activeUserId)?.id)
  }

  var showHelpDialog by remember { mutableStateOf(false) }
  var showSettingsDialog by remember { mutableStateOf(false) }
  var celebrationVipTier by remember { mutableStateOf<VipTier?>(null) }
  var previewingReward by remember { mutableStateOf<SvipRewardItem?>(null) }

  var isVipEnabled by remember {
    mutableStateOf(UserProfileStorage.isVipEnabled(context, activeUserId))
  }
  var isVipHidden by remember {
    mutableStateOf(UserProfileStorage.isVipHidden(context, activeUserId))
  }
  var showEntranceEffect by remember {
    mutableStateOf(UserProfileStorage.isVipEntranceEffectEnabled(context, activeUserId))
  }
  var showVipBadgeInChat by remember {
    mutableStateOf(UserProfileStorage.isVipChatBadgeEnabled(context, activeUserId))
  }

  val svipSyncSignal by VipSystem.svipUpdateSignal.collectAsState()
  val storeSyncItems by StoreCenterStorage.itemsFlow.collectAsState()

  var adminItemsList by remember {
    mutableStateOf(listOf<StoreItem>())
  }

  fun reloadData() {
    val updatedRecharge = UserProfileStorage.getTotalRecharge(context, activeUserId)
    totalRecharge = updatedRecharge
    isVipEnabled = UserProfileStorage.isVipEnabled(context, activeUserId)
    isVipHidden = UserProfileStorage.isVipHidden(context, activeUserId)
    showEntranceEffect = UserProfileStorage.isVipEntranceEffectEnabled(context, activeUserId)
    showVipBadgeInChat = UserProfileStorage.isVipChatBadgeEnabled(context, activeUserId)
    val rawVip = VipSystem.calculateVIPLevel(updatedRecharge)
    currentVipLevel = if (!isVipEnabled) 0 else rawVip
    equippedFrameId = StoreCenterStorage.getEquippedFrame(context, activeUserId)?.id

    val allCatalog = StoreCenterStorage.getAllItems(context)
    val activeTierNum = if (selectedVipLevel == 0) 1 else selectedVipLevel
    adminItemsList = allCatalog.filter { item ->
      item.isActive &&
        (item.presetStyle.equals("SVIP_$activeTierNum", ignoreCase = true) ||
          (item.category.equals("SVIP", ignoreCase = true) &&
            item.presetStyle.equals("SVIP_$activeTierNum", ignoreCase = true)))
    }
  }

  DisposableEffect(activeUserId) {
    val registration = UserProfileStorage.observeUserProfileFromFirestore(context, activeUserId) {
      reloadData()
    }
    UserProfileStorage.fetchUserProfileFromFirestore(context, activeUserId) {
      reloadData()
    }
    onDispose {
      registration?.remove()
    }
  }

  LaunchedEffect(activeUserId, selectedVipLevel, profileSyncSignal, svipSyncSignal, storeSyncItems) {
    reloadData()
  }

  val effectiveLevel = if (selectedVipLevel == 0) 1 else selectedVipLevel
  val selectedTier = remember(effectiveLevel) {
    VipSystem.getTier(effectiveLevel) ?: VipSystem.VIP_LEVELS.first()
  }

  val isUnlocked = currentVipLevel >= effectiveLevel
  val isCurrentEquipped = equippedFrameId == selectedTier.frameId
  val topSafePadding = com.example.ui.components.rememberResponsiveTopBarPadding(extraTopSpacing = 0.dp)
  val bottomSafePadding = com.example.ui.components.rememberResponsiveNavigationBarPadding(extraBottomSpacing = 0.dp)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFF0A0318), Color(0xFF060112), Color(0xFF02000A))
        )
      )
      .testTag("vip_center_screen")
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(top = topSafePadding, bottom = bottomSafePadding)
    ) {
      // 1. TOP HEADER: [‹] SVIP [?][⚙]
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        // Back button
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0x2EFFFFFF))
            .border(1.dp, Color(0x3DFFFFFF), CircleShape)
            .clickable(onClick = onBack)
            .testTag("svip_back_button"),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White,
            modifier = Modifier.size(20.dp)
          )
        }

        // Center Title: VIP
        Text(
          text = "VIP",
          color = Color(0xFFFFD45C),
          fontSize = 22.sp,
          fontWeight = FontWeight.Black,
          letterSpacing = 2.sp
        )

        // Right actions: [?] [⚙]
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(Color(0x2EFFFFFF))
              .border(1.dp, Color(0x3DFFFFFF), CircleShape)
              .clickable { showHelpDialog = true }
              .testTag("svip_help_button"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.HelpOutline,
              contentDescription = "Help",
              tint = Color.White,
              modifier = Modifier.size(18.dp)
            )
          }

          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(Color(0x2EFFFFFF))
              .border(1.dp, Color(0x3DFFFFFF), CircleShape)
              .clickable { showSettingsDialog = true }
              .testTag("svip_settings_button"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.Settings,
              contentDescription = "Settings",
              tint = Color.White,
              modifier = Modifier.size(18.dp)
            )
          }
        }
      }

      // 2. THIN BANNERS: "Welcome to Party" & "Welcome to Live"
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        // Party thin banner
        Box(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0xB8140A23))
            .border(1.dp, Color(0x8CB450FF), RoundedCornerShape(15.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.VolumeUp,
              contentDescription = null,
              tint = Color(0xFFD580FF),
              modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Welcome to Party",
              color = Color(0xFFE8C8FF),
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }

        // Live thin banner
        Box(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0xB8140A23))
            .border(1.dp, Color(0x8CB450FF), RoundedCornerShape(15.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.Filled.Star,
              contentDescription = null,
              tint = Color(0xFFFF80DF),
              modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Welcome to Live",
              color = Color(0xFFFFD4F0),
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }

      // 3. HORIZONTAL SVIP LEVELS TRACK (VIP+, SVIP1 - SVIP10)
      val tabScrollState = rememberScrollState()
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(tabScrollState)
          .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Tab 0: VIP+
        val isVipPlusActive = selectedVipLevel == 0
        SvipLevelTabItem(
          label = "VIP+",
          isActive = isVipPlusActive,
          isUnlocked = currentVipLevel > 0,
          onClick = { selectedVipLevel = 0 }
        )

        // Tabs 1..10: SVIP1..SVIP10
        for (lvl in 1..10) {
          val isActive = selectedVipLevel == lvl
          val isTabUnlocked = currentVipLevel >= lvl
          SvipLevelTabItem(
            label = "SVIP$lvl",
            isActive = isActive,
            isUnlocked = isTabUnlocked,
            onClick = { selectedVipLevel = lvl }
          )
        }
      }

      // 4. MAIN SCROLLABLE BODY
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp)
      ) {
        // A. GRAND MEDALLION SHOWCASE (Live Avatar + Authentic SVIP Frame for selected tier)
        item {
          val svipFrameForPreview = if (effectiveLevel in 1..10) {
            StoreItem(
              id = "frame_svip_$effectiveLevel",
              category = "FRAME",
              name = "SVIP $effectiveLevel Frame",
              durationText = "PERMANENT",
              durationDays = -1,
              coinPrice = 0L,
              isActive = true
            )
          } else {
            StoreCenterStorage.getEquippedFrame(context, activeUserId)
          }

          SvipMedallionShowcase(
            vipLevel = effectiveLevel,
            levelLabel = if (!isVipEnabled) "VIP OFF" else if (selectedVipLevel == 0) "VIP+" else "SVIP$effectiveLevel",
            isVipEnabled = isVipEnabled,
            userProfilePhotoUri = userProfile.profileImageUri,
            userAvatarRes = R.drawable.img_streamer_girl,
            equippedFrame = svipFrameForPreview
          )
        }

        // B. DYNAMIC ADMIN & EXCLUSIVE SVIP ITEMS SECTION
        item {
          val tierRewards = remember(effectiveLevel, svipSyncSignal) {
            VipSystem.getRewardsForTier(context, effectiveLevel)
          }
          val equippedByCategory = remember(profileSyncSignal, selectedVipLevel, equippedFrameId) {
            mapOf(
              "FRAME" to StoreCenterStorage.getEquippedItemId(context, "FRAME", activeUserId),
              "ENTRY_BANNER" to StoreCenterStorage.getEquippedEntryBannerId(context, activeUserId),
              "NAMEPLATE" to StoreCenterStorage.getEquippedNameplateId(context, activeUserId),
              "PROFILE_CARD" to StoreCenterStorage.getEquippedProfileCardId(context, activeUserId),
              "CREST_BADGE" to StoreCenterStorage.getEquippedCrestBadgeId(context, activeUserId)
            )
          }
          SvipDynamicItemsSection(
            tier = selectedTier,
            rewards = tierRewards,
            items = adminItemsList,
            isTierUnlocked = isUnlocked,
            currentVipLevel = currentVipLevel,
            equippedByCategory = equippedByCategory,
            onPreviewReward = { reward -> previewingReward = reward },
            onEquipReward = { reward ->
              if (reward.id.startsWith("frame_svip_") && reward.id != "frame_svip_$currentVipLevel") {
                Toast.makeText(
                  context,
                  "Previous SVIP frames are replaced when you upgrade to SVIP $currentVipLevel.",
                  Toast.LENGTH_SHORT
                ).show()
                return@SvipDynamicItemsSection
              }
              val cat = reward.type.storeCategory
              val isCurrentlyEquipped = StoreCenterStorage.getEquippedItemId(context, cat, activeUserId) == reward.id
              if (isCurrentlyEquipped) {
                StoreCenterStorage.unequipItem(context, cat, activeUserId)
                Toast.makeText(context, "${reward.name} Unequipped", Toast.LENGTH_SHORT).show()
              } else {
                StoreCenterStorage.equipItem(context, cat, reward.id, activeUserId)
                Toast.makeText(context, "${reward.name} Equipped!", Toast.LENGTH_SHORT).show()
              }
              reloadData()
            },
            onItemAction = { item ->
              if (item.id.startsWith("frame_svip_") && item.id != "frame_svip_$currentVipLevel") {
                Toast.makeText(
                  context,
                  "Previous SVIP frames are replaced when you upgrade to SVIP $currentVipLevel.",
                  Toast.LENGTH_SHORT
                ).show()
                return@SvipDynamicItemsSection
              }
              if (!item.id.startsWith("frame_svip_")) {
                StoreCenterStorage.grantPermanentItem(context, item.id, item.category, activeUserId)
              }
              StoreCenterStorage.equipItem(context, item.category, item.id, activeUserId)
              reloadData()
              Toast.makeText(context, "${item.name} Equipped to Profile!", Toast.LENGTH_SHORT).show()
            }
          )
        }
      }
    }

    // 5. PINNED BOTTOM WEALTH STATUS CARD (Unlocks via Main Diamond Top-Up)
    SvipBottomWealthCard(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .navigationBarsPadding()
        .padding(horizontal = 14.dp, vertical = 10.dp),
      tier = selectedTier,
      levelLabel = if (!isVipEnabled) "VIP OFF" else if (selectedVipLevel == 0) "VIP+" else "SVIP$effectiveLevel",
      totalRecharge = totalRecharge,
      currentVip = currentVipLevel,
      userProfilePhotoUri = userProfile.profileImageUri,
      userAvatarRes = R.drawable.img_streamer_girl
    )

    // 6. HELP & RULES DIALOG (?)
    if (showHelpDialog) {
      SvipHelpDialog(onDismiss = { showHelpDialog = false })
    }

    // 7. ANIMATED REWARD PREVIEW MODAL
    previewingReward?.let { reward ->
      val rewardCat = reward.type.storeCategory
      val isRewardEquipped = StoreCenterStorage.getEquippedItemId(context, rewardCat, activeUserId) == reward.id
      val isSupersededFrame = reward.id.startsWith("frame_svip_") &&
        currentVipLevel in 1..10 &&
        reward.id != "frame_svip_$currentVipLevel" &&
        reward.tierLevel < currentVipLevel
      val canEquipReward = currentVipLevel >= reward.tierLevel && !isSupersededFrame

      SvipAnimatedPreviewDialog(
        reward = reward,
        userName = userProfile.username,
        userAvatarUri = userProfile.profileImageUri,
        isUnlocked = currentVipLevel >= reward.tierLevel,
        isSuperseded = isSupersededFrame,
        isEquipped = isRewardEquipped,
        onToggleEquip = {
          if (!canEquipReward) return@SvipAnimatedPreviewDialog
          if (isRewardEquipped) {
            StoreCenterStorage.unequipItem(context, rewardCat, activeUserId)
            Toast.makeText(context, "${reward.name} Unequipped", Toast.LENGTH_SHORT).show()
          } else {
            StoreCenterStorage.equipItem(context, rewardCat, reward.id, activeUserId)
            Toast.makeText(context, "${reward.name} Equipped!", Toast.LENGTH_SHORT).show()
          }
          reloadData()
          previewingReward = null
        },
        onDismiss = { previewingReward = null }
      )
    }

    // 8. SETTINGS & ADMIN DIALOG (⚙)
    if (showSettingsDialog) {
      SvipSettingsDialog(
        isVipEnabled = isVipEnabled,
        onToggleVipEnabled = { enabled ->
          UserProfileStorage.setVipEnabled(context, activeUserId, enabled)
          reloadData()
          val msg = if (enabled) "VIP Status Activated" else "VIP Status Turned Off"
          Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        },
        isVipHidden = isVipHidden,
        onToggleVipHidden = { hidden ->
          UserProfileStorage.setVipHidden(context, activeUserId, hidden)
          reloadData()
          val msg = if (hidden) "VIP Status Hidden from profile & chat" else "VIP Status Visible"
          Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        },
        showEntranceEffect = showEntranceEffect,
        onToggleEntranceEffect = { enabled ->
          UserProfileStorage.setVipEntranceEffectEnabled(context, activeUserId, enabled)
          showEntranceEffect = enabled
          reloadData()
        },
        showVipBadgeInChat = showVipBadgeInChat,
        onToggleVipBadgeInChat = { enabled ->
          UserProfileStorage.setVipChatBadgeEnabled(context, activeUserId, enabled)
          showVipBadgeInChat = enabled
          reloadData()
        },
        onDismiss = { showSettingsDialog = false }
      )
    }

    // 9. LEVEL UP CELEBRATION MODAL
    celebrationVipTier?.let { unlockedTier ->
      SvipCelebrationDialog(
        tier = unlockedTier,
        onEquipNow = {
          StoreCenterStorage.equipItem(context, "FRAME", unlockedTier.frameId, activeUserId)
          reloadData()
          celebrationVipTier = null
          Toast.makeText(context, "${unlockedTier.frameName} Equipped!", Toast.LENGTH_SHORT).show()
        },
        onDismiss = { celebrationVipTier = null }
      )
    }
  }
}

// -----------------------------------------------------------------------------
// SVIP LEVEL TAB ITEM
// -----------------------------------------------------------------------------
@Composable
private fun SvipLevelTabItem(
  label: String,
  isActive: Boolean,
  isUnlocked: Boolean,
  onClick: () -> Unit
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.clickable(onClick = onClick)
  ) {
    // Diamond Indicator above active tab
    Box(
      modifier = Modifier
        .size(10.dp)
        .padding(bottom = 2.dp),
      contentAlignment = Alignment.Center
    ) {
      if (isActive) {
        Icon(
          imageVector = Icons.Filled.Diamond,
          contentDescription = null,
          tint = Color(0xFFFFD45C),
          modifier = Modifier.size(9.dp)
        )
      }
    }

    val tabBackground = if (isActive) {
      Brush.linearGradient(
        listOf(
          Color(0xFFFFB300),
          Color(0xFFFF4FD8),
          Color(0xFF7047FF)
        )
      )
    } else {
      Brush.linearGradient(
        listOf(
          Color(0x1AFFFFFF),
          Color(0x10FFFFFF)
        )
      )
    }

    val borderColor = if (isActive) Color(0xFFFFD45C) else Color(0x2EFFFFFF)

    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(18.dp))
        .background(tabBackground)
        .border(
          width = if (isActive) 1.6.dp else 1.dp,
          color = borderColor,
          shape = RoundedCornerShape(18.dp)
        )
        .padding(horizontal = 14.dp, vertical = 8.dp)
        .testTag("svip_tab_$label"),
      contentAlignment = Alignment.Center
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (!isUnlocked && label != "VIP+") {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = if (isActive) Color.White.copy(alpha = 0.8f) else Color(0xFF8E8E93),
            modifier = Modifier.size(11.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
          text = label,
          color = if (isActive) Color.White else if (isUnlocked) Color(0xFFFFD45C) else Color(0xFFAAAAAA),
          fontSize = 12.5.sp,
          fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold
        )
      }
    }
  }
}

// -----------------------------------------------------------------------------
// SVIP MEDALLION SHOWCASE (Grand Royal Medallion & Live Avatar)
// -----------------------------------------------------------------------------
@Composable
private fun SvipMedallionShowcase(
  vipLevel: Int,
  levelLabel: String,
  isVipEnabled: Boolean,
  userProfilePhotoUri: String?,
  userAvatarRes: Int,
  equippedFrame: StoreItem?
) {
  val context = LocalContext.current
  val infiniteTransition = rememberInfiniteTransition(label = "pulse")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 0.985f,
    targetValue = 1.015f,
    animationSpec = infiniteRepeatable(
      animation = tween(2000, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "pulseScale"
  )

  val safeTier = vipLevel.coerceIn(1, 10)
  val stageAsset = remember(safeTier) {
    val stagePath = "svip/svip_$safeTier/stage.webp"
    val bannerPath = "svip/svip_$safeTier/banner.webp"
    when {
      com.example.ui.components.hasAssetFile(context, stagePath) -> stagePath
      com.example.ui.components.hasAssetFile(context, bannerPath) -> bannerPath
      else -> null
    }
  }
  val circleAsset = remember(safeTier) {
    val p = "svip/svip_$safeTier/circle.webp"
    if (com.example.ui.components.hasAssetFile(context, p)) p else null
  }
  val stripAsset = remember(safeTier) {
    val p = "svip/svip_$safeTier/strip.webp"
    if (com.example.ui.components.hasAssetFile(context, p)) p else null
  }
  val haloAsset = remember(safeTier) {
    val candidate = when {
      safeTier >= 8 -> "svip/halo/halo_cyan_flame.webp"
      safeTier >= 5 -> "svip/halo/halo_pink_purple.webp"
      safeTier >= 3 -> "svip/halo/halo_violet_ring.webp"
      else -> "svip/halo/halo_neon_aura.webp"
    }
    if (com.example.ui.components.hasAssetFile(context, candidate)) candidate else null
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(26.dp))
      .background(
        Brush.radialGradient(
          colors = listOf(
            Color(0x35FFB43C),
            Color(0x18140822),
            Color(0x00000000)
          )
        )
      )
      .border(1.dp, Color(0x44FFD45C), RoundedCornerShape(26.dp)),
    contentAlignment = Alignment.Center
  ) {
    if (stageAsset != null) {
      com.example.ui.components.AssetWebpImage(
        assetPath = stageAsset,
        contentDescription = "SVIP $safeTier Stage",
        modifier = Modifier
          .matchParentSize()
          .clip(RoundedCornerShape(26.dp)),
        contentScale = androidx.compose.ui.layout.ContentScale.Crop
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.verticalGradient(
              listOf(
                Color(0x88120520),
                Color(0x5510041C),
                Color(0xAA0C0316)
              )
            )
          )
      )
    }

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 14.dp)
    ) {
      // Large Royal Medallion Emblem with concentric glowing rings + SVIP halo/circle assets
      Box(
        modifier = Modifier
          .size(190.dp)
          .scale(pulseScale),
        contentAlignment = Alignment.Center
      ) {
        if (haloAsset != null && isVipEnabled) {
          com.example.ui.components.AssetWebpImage(
            assetPath = haloAsset,
            contentDescription = null,
            modifier = Modifier.size(182.dp),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit
          )
        }
        if (circleAsset != null && isVipEnabled && equippedFrame == null) {
          com.example.ui.components.AssetWebpImage(
            assetPath = circleAsset,
            contentDescription = null,
            modifier = Modifier.size(154.dp),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit
          )
        }

        // Outer subtle ambient glow (skip outer stroke circle when an SVIP frame is active to avoid double-frame rings)
        Canvas(modifier = Modifier.fillMaxSize()) {
          val center = Offset(size.width / 2f, size.height / 2f)
          val radius = size.minDimension / 2f - 12f

          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                if (isVipEnabled) Color(0x44FFD700) else Color(0x33BDBDBD),
                Color(0x00000000)
              ),
              center = center,
              radius = radius + 10f
            ),
            radius = radius + 10f,
            center = center
          )

          if (equippedFrame == null) {
            drawCircle(
              brush = Brush.sweepGradient(
                colors = if (isVipEnabled) listOf(
                  Color(0xFFFFE082),
                  Color(0xFFFFB300),
                  Color(0xFFFF8F00),
                  Color(0xFFFFE082)
                ) else listOf(
                  Color(0xFF9E9E9E),
                  Color(0xFF616161),
                  Color(0xFF757575),
                  Color(0xFF9E9E9E)
                ),
                center = center
              ),
              radius = radius,
              center = center,
              style = Stroke(width = 3.5f)
            )
          }
        }

        // Center Live Avatar with user's equipped frame (single crisp frame)
        Box(
          contentAlignment = Alignment.Center
        ) {
          AvatarFrameOverlay(
            size = 86.dp,
            frame = equippedFrame,
            profileImageUri = userProfilePhotoUri,
            avatarRes = userAvatarRes
          )
        }

        // Curved Ribbon Banner displaying "SVIP 1" / levelLabel / "VIP OFF" at the bottom
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .offset(y = (-6).dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
              Brush.horizontalGradient(
                if (isVipEnabled) listOf(
                  Color(0xFF5D3800),
                  Color(0xFFFFB300),
                  Color(0xFFFFE082),
                  Color(0xFFFFB300),
                  Color(0xFF5D3800)
                ) else listOf(
                  Color(0xFF37474F),
                  Color(0xFF546E7A),
                  Color(0xFF78909C),
                  Color(0xFF546E7A),
                  Color(0xFF37474F)
                )
              )
            )
            .border(
              1.2.dp,
              if (isVipEnabled) Color(0xFFFFF176) else Color(0xFFB0BEC5),
              RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 22.dp, vertical = 5.dp)
        ) {
          Text(
            text = levelLabel,
            color = if (isVipEnabled) Color(0xFF261300) else Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp
          )
        }
      }

      if (stripAsset != null) {
        com.example.ui.components.AssetWebpImage(
          assetPath = stripAsset,
          contentDescription = "SVIP $safeTier Strip",
          modifier = Modifier
            .fillMaxWidth(0.84f)
            .height(26.dp)
            .clip(RoundedCornerShape(12.dp)),
          contentScale = androidx.compose.ui.layout.ContentScale.Crop
        )
      }
    }
  }
}

// -----------------------------------------------------------------------------
// DYNAMIC ADMIN ITEMS SECTION + CLICKABLE ANIMATED SVIP REWARDS
// -----------------------------------------------------------------------------
@Composable
private fun SvipDynamicItemsSection(
  tier: VipTier,
  rewards: List<SvipRewardItem>,
  items: List<StoreItem>,
  isTierUnlocked: Boolean,
  currentVipLevel: Int,
  equippedByCategory: Map<String, String?>,
  onPreviewReward: (SvipRewardItem) -> Unit,
  onEquipReward: (SvipRewardItem) -> Unit,
  onItemAction: (StoreItem) -> Unit
) {
  val context = LocalContext.current
  val tierShowcaseAssets = remember(tier.level) {
    listOf("banner.webp", "header.webp", "card.webp", "square.webp", "poster.webp")
      .map { "svip/svip_${tier.level}/$it" }
      .filter { com.example.ui.components.hasAssetFile(context, it) }
  }
  val entryBannerReward = remember(rewards) {
    rewards.firstOrNull { it.type == SvipRewardType.ENTRY_BANNER } ?: rewards.firstOrNull()
  }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp)
  ) {
    if (tierShowcaseAssets.isNotEmpty()) {
      val bannerAsset = tierShowcaseAssets.firstOrNull { it.endsWith("banner.webp") || it.endsWith("header.webp") }
      if (bannerAsset != null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(82.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, Color(0x55FFD45C), RoundedCornerShape(16.dp))
            .clickable { entryBannerReward?.let(onPreviewReward) }
            .testTag("svip_showcase_banner_${tier.level}")
        ) {
          AssetWebpImage(
            assetPath = bannerAsset,
            contentDescription = "SVIP ${tier.level} Banner",
            modifier = Modifier.fillMaxSize(),
            contentScale = androidx.compose.ui.layout.ContentScale.Crop
          )
          Box(
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(8.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(Color(0x99000000))
              .padding(horizontal = 8.dp, vertical = 2.dp)
          ) {
            Text(
              text = "SVIP ${tier.level} • Tap to Preview",
              color = Color(0xFFFFD45C),
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      val galleryAssets = tierShowcaseAssets.filterNot { it == bannerAsset }
      if (galleryAssets.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          galleryAssets.forEach { assetPath ->
            val mappedReward = when {
              assetPath.endsWith("card.webp") || assetPath.endsWith("poster.webp") || assetPath.endsWith("square.webp") ->
                rewards.firstOrNull { it.type == SvipRewardType.PROFILE_CARD }
              assetPath.endsWith("header.webp") ->
                rewards.firstOrNull { it.type == SvipRewardType.NAMEPLATE }
              else -> entryBannerReward
            } ?: entryBannerReward
            Box(
              modifier = Modifier
                .size(width = 110.dp, height = 74.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF1E0A30))
                .border(1.dp, Color(0x40FFD45C), RoundedCornerShape(12.dp))
                .clickable { mappedReward?.let(onPreviewReward) }
            ) {
              AssetWebpImage(
                assetPath = assetPath,
                contentDescription = "SVIP ${tier.level} Privilege Asset",
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
              )
            }
          }
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "SVIP ${tier.level} EXCLUSIVE REWARDS",
        color = Color(0xFFFFD45C),
        fontSize = 12.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.sp
      )
      Text(
        text = "${rewards.size} Animated Items",
        color = Color(0xFFCE93D8),
        fontSize = 11.sp
      )
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      rewards.chunked(2).forEach { rowRewards ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          rowRewards.forEach { reward ->
            val isEquipped = equippedByCategory[reward.type.storeCategory] == reward.id
            val isSupersededSvip = reward.id.startsWith("frame_svip_") &&
              currentVipLevel in 1..10 &&
              reward.id != "frame_svip_$currentVipLevel" &&
              tier.level < currentVipLevel

            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1E0A30))
                .border(
                  width = if (isEquipped) 1.5.dp else 1.dp,
                  color = if (isEquipped) Color(0xFF00E676) else Color(0x40FFD45C),
                  shape = RoundedCornerShape(14.dp)
                )
                .clickable { onPreviewReward(reward) }
                .padding(12.dp)
                .testTag("svip_reward_card_${reward.id}")
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
              ) {
                Box(
                  modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x22FFFFFF)),
                  contentAlignment = Alignment.Center
                ) {
                  if (reward.type == SvipRewardType.AVATAR_FRAME) {
                    AvatarFrameOverlay(
                      size = 46.dp,
                      frameId = reward.id
                    )
                  } else if (!reward.primaryAssetPath.isNullOrBlank()) {
                    AssetWebpImage(
                      assetPath = reward.primaryAssetPath,
                      contentDescription = reward.name,
                      modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp)),
                      contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                  } else {
                    Icon(
                      imageVector = Icons.Filled.WorkspacePremium,
                      contentDescription = reward.name,
                      tint = Color(0xFFFFD45C),
                      modifier = Modifier.size(28.dp)
                    )
                  }
                  Box(
                    modifier = Modifier
                      .align(Alignment.TopEnd)
                      .padding(4.dp)
                      .clip(RoundedCornerShape(6.dp))
                      .background(Color(0xAA000000))
                      .padding(horizontal = 5.dp, vertical = 1.dp)
                  ) {
                    Text(
                      text = "LIVE",
                      color = Color(0xFFFFD45C),
                      fontSize = 8.sp,
                      fontWeight = FontWeight.Black
                    )
                  }
                }

                Text(
                  text = reward.name,
                  color = Color.White,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )

                Text(
                  text = reward.type.label,
                  color = Color(0xFFCE93D8),
                  fontSize = 10.sp
                )

                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .background(Color(0x26FFFFFF))
                      .clickable { onPreviewReward(reward) }
                      .padding(horizontal = 8.dp, vertical = 4.dp)
                  ) {
                    Text(
                      text = "PREVIEW",
                      color = Color.White,
                      fontSize = 9.5.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }

                  if (isEquipped) {
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF00C853))
                        .clickable { onEquipReward(reward) }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                      Text(
                        text = "EQUIPPED",
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black
                      )
                    }
                  } else if (isSupersededSvip) {
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x33FFFFFF))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                      Text(
                        text = "REPLACED",
                        color = Color(0xFFB0BEC5),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                      )
                    }
                  } else if (isTierUnlocked) {
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFB300))
                        .clickable { onEquipReward(reward) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                      Text(
                        text = "EQUIP",
                        color = Color.Black,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black
                      )
                    }
                  } else {
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x33FFFFFF))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                      Text(
                        text = "LOCKED",
                        color = Color(0xFFB0BEC5),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                      )
                    }
                  }
                }
              }
            }
          }
          if (rowRewards.size == 1) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }

    val customAdminItems = items.filter { it.isActive && !it.id.startsWith("frame_svip_") }
    if (customAdminItems.isNotEmpty()) {
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "ADDITIONAL SVIP ITEMS",
        color = Color(0xFFFFD45C),
        fontSize = 11.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.8.sp
      )
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        customAdminItems.chunked(2).forEach { rowItems ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            rowItems.forEach { item ->
              val normCat = StoreCenterStorage.normalizeBagCategory(item.category)
              val isEquipped = equippedByCategory[normCat] == item.id || equippedByCategory["FRAME"] == item.id
              val mappedType = when (normCat) {
                "ENTRY_BANNER" -> SvipRewardType.ENTRY_BANNER
                "NAMEPLATE" -> SvipRewardType.NAMEPLATE
                "CREST_BADGE" -> SvipRewardType.CREST_BADGE
                "PROFILE_CARD" -> SvipRewardType.PROFILE_CARD
                else -> SvipRewardType.AVATAR_FRAME
              }
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .background(Color(0xFF1E0A30))
                  .border(1.dp, if (isEquipped) Color(0xFF00E676) else Color(0x40FFD45C), RoundedCornerShape(14.dp))
                  .clickable {
                    onPreviewReward(
                      SvipRewardItem(
                        id = item.id,
                        tierLevel = tier.level,
                        type = mappedType,
                        name = item.name,
                        description = item.description.ifBlank { "Custom SVIP reward item." },
                        primaryAssetPath = item.imageUrl,
                        haloAssetPath = VipSystem.resolveTierHaloAsset(tier.level)
                      )
                    )
                  }
                  .padding(12.dp)
              ) {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Box(
                    modifier = Modifier
                      .size(72.dp)
                      .clip(RoundedCornerShape(14.dp))
                      .background(Color(0x22FFFFFF)),
                    contentAlignment = Alignment.Center
                  ) {
                    if (normCat == "FRAME" || (!item.imageUrl.isNullOrBlank() && item.id.startsWith("frame_"))) {
                      AvatarFrameOverlay(size = 42.dp, frame = item)
                    } else if (!item.imageUrl.isNullOrBlank()) {
                      AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.name,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp))
                      )
                    } else {
                      Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = Color(0xFFFFD45C), modifier = Modifier.size(28.dp))
                    }
                  }
                  Text(item.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(item.durationText, color = Color(0xFFCE93D8), fontSize = 10.sp)
                  if (isEquipped) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF00C853)).padding(horizontal = 10.dp, vertical = 4.dp)) {
                      Text("EQUIPPED", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                  } else if (isTierUnlocked) {
                    Box(
                      modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFB300))
                        .clickable { onItemAction(item) }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                      Text("EQUIP", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                  } else {
                    Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x33FFFFFF)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                      Text("LOCKED", color = Color(0xFFB0BEC5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }
            if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
          }
        }
      }
    }
  }
}

@Composable
private fun SvipAnimatedPreviewDialog(
  reward: SvipRewardItem,
  userName: String,
  userAvatarUri: String?,
  isUnlocked: Boolean,
  isSuperseded: Boolean,
  isEquipped: Boolean,
  onToggleEquip: () -> Unit,
  onDismiss: () -> Unit
) {
  val infinite = rememberInfiniteTransition(label = "svip_preview_motion")
  val pulse by infinite.animateFloat(
    initialValue = 0.96f,
    targetValue = 1.04f,
    animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "pulse"
  )
  val floatOffset by infinite.animateFloat(
    initialValue = -5f,
    targetValue = 5f,
    animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "floatY"
  )
  val sweepOffset by infinite.animateFloat(
    initialValue = -1.2f,
    targetValue = 1.8f,
    animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing), RepeatMode.Restart),
    label = "sweep"
  )
  val haloRot by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 360f,
    animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
    label = "haloRot"
  )

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
  ) {
    com.example.ui.components.CenteredModalDialogContainer(onDismiss = onDismiss) {
      Surface(
        modifier = Modifier
          .fillMaxWidth(0.92f)
          .clip(RoundedCornerShape(24.dp))
          .border(1.5.dp, Color(0xFFFFD45C), RoundedCornerShape(24.dp))
          .testTag("svip_animated_preview_dialog"),
        color = Color(0xFF140822)
      ) {
        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = reward.type.label.uppercase(),
                color = Color(0xFFFFD45C),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
              )
              Text(
                text = reward.name,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(30.dp)) {
              Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
            }
          }

          // Animated Moving Stage Box
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp)
              .clip(RoundedCornerShape(18.dp))
              .background(
                Brush.radialGradient(
                  listOf(Color(0xFF3E1966), Color(0xFF17082B), Color(0xFF0A0314))
                )
              )
              .border(1.dp, Color(0x66FFD45C), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
          ) {
            if (!reward.haloAssetPath.isNullOrBlank()) {
              AssetWebpImage(
                assetPath = reward.haloAssetPath,
                contentDescription = null,
                modifier = Modifier
                  .size(210.dp)
                  .graphicsLayer { rotationZ = haloRot },
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
              )
            }

            when (reward.type) {
              SvipRewardType.AVATAR_FRAME -> {
                AvatarFrameOverlay(
                  size = 104.dp,
                  frameId = reward.id,
                  profileImageUri = userAvatarUri,
                  avatarRes = R.drawable.img_streamer_girl,
                  modifier = Modifier.graphicsLayer {
                    translationY = floatOffset
                    scaleX = pulse
                    scaleY = pulse
                  }
                )
              }

              SvipRewardType.ENTRY_BANNER -> {
                Box(
                  modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(100.dp)
                    .graphicsLayer { translationY = floatOffset; scaleX = pulse; scaleY = pulse }
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, Color(0xFFFFD45C), RoundedCornerShape(16.dp)),
                  contentAlignment = Alignment.Center
                ) {
                  val asset = reward.primaryAssetPath
                  if (!asset.isNullOrBlank()) {
                    if (asset.startsWith("file://") || asset.startsWith("content://") || asset.startsWith("http")) {
                      AsyncImage(
                        model = asset,
                        contentDescription = reward.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                      )
                    } else {
                      AssetWebpImage(
                        assetPath = asset,
                        contentDescription = reward.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                      )
                    }
                  }
                  Row(
                    modifier = Modifier
                      .fillMaxSize()
                      .background(Color(0x55000000))
                      .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    AvatarFrameOverlay(
                      size = 46.dp,
                      frameId = "frame_svip_${reward.tierLevel}",
                      profileImageUri = userAvatarUri,
                      avatarRes = R.drawable.img_streamer_girl
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                      Text("SVIP ${reward.tierLevel} ENTRY", color = Color(0xFFFFD45C), fontSize = 10.sp, fontWeight = FontWeight.Black)
                      Text(
                        text = "$userName joined the room!",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                }
              }

              SvipRewardType.NAMEPLATE -> {
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                  modifier = Modifier.graphicsLayer { translationY = floatOffset }
                ) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth(0.88f)
                      .height(48.dp)
                      .clip(RoundedCornerShape(24.dp))
                      .border(1.2.dp, Color(0xFFFFD45C), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                  ) {
                    val asset = reward.primaryAssetPath
                    if (!asset.isNullOrBlank()) {
                      if (asset.startsWith("file://") || asset.startsWith("content://") || asset.startsWith("http")) {
                        AsyncImage(
                          model = asset,
                          contentDescription = reward.name,
                          modifier = Modifier.fillMaxSize(),
                          contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                      } else {
                        AssetWebpImage(
                          assetPath = asset,
                          contentDescription = reward.name,
                          modifier = Modifier.fillMaxSize(),
                          contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                      }
                    }
                    Row(
                      modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x66000000))
                        .padding(horizontal = 14.dp),
                      verticalAlignment = Alignment.CenterVertically
                    ) {
                      Text(
                        text = "SVIP ${reward.tierLevel}",
                        color = Color(0xFFFFD45C),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                      )
                      Spacer(modifier = Modifier.width(8.dp))
                      Text(
                        text = "$userName: Hello everyone!",
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                  Text("Live Room Bullet Chat Style", color = Color(0xFFCE93D8), fontSize = 11.sp)
                }
              }

              SvipRewardType.PROFILE_CARD -> {
                Box(
                  modifier = Modifier
                    .size(width = 210.dp, height = 160.dp)
                    .scale(pulse)
                    .graphicsLayer { translationY = floatOffset }
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, Color(0xFFFFD45C), RoundedCornerShape(16.dp)),
                  contentAlignment = Alignment.Center
                ) {
                  val asset = reward.primaryAssetPath
                  if (!asset.isNullOrBlank()) {
                    if (asset.startsWith("file://") || asset.startsWith("content://") || asset.startsWith("http")) {
                      AsyncImage(
                        model = asset,
                        contentDescription = reward.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                      )
                    } else {
                      AssetWebpImage(
                        assetPath = asset,
                        contentDescription = reward.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                      )
                    }
                  }
                }
              }

              SvipRewardType.CREST_BADGE -> {
                Box(
                  modifier = Modifier
                    .size(144.dp)
                    .scale(pulse)
                    .graphicsLayer { translationY = floatOffset },
                  contentAlignment = Alignment.Center
                ) {
                  val asset = reward.primaryAssetPath
                  if (!asset.isNullOrBlank()) {
                    if (asset.startsWith("file://") || asset.startsWith("content://") || asset.startsWith("http")) {
                      AsyncImage(
                        model = asset,
                        contentDescription = reward.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                      )
                    } else {
                      AssetWebpImage(
                        assetPath = asset,
                        contentDescription = reward.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Fit
                      )
                    }
                  } else {
                    Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = Color(0xFFFFD45C), modifier = Modifier.size(64.dp))
                  }
                }
              }
            }

            // Sweeping highlight shimmer
            Canvas(modifier = Modifier.fillMaxSize()) {
              val x = size.width * sweepOffset
              drawRect(
                brush = Brush.linearGradient(
                  colors = listOf(Color.Transparent, Color(0x28FFFFFF), Color.Transparent),
                  start = Offset(x - 120f, 0f),
                  end = Offset(x + 120f, size.height)
                )
              )
            }
          }

          Text(
            text = reward.description,
            color = Color(0xFFDCD0EB),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp
          )

          val reqCoins = VipSystem.formatCoins(VipSystem.getTierThreshold(reward.tierLevel))
          Surface(
            color = if (isUnlocked) Color(0x2200E676) else Color(0x22FFB300),
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, if (isUnlocked) Color(0xFF00E676) else Color(0xFFFFD45C))
          ) {
            Text(
              text = when {
                isSuperseded -> "Replaced by higher SVIP ${reward.tierLevel}+ tier"
                isUnlocked -> "Unlocked • SVIP ${reward.tierLevel} Permanent Privilege"
                else -> "Requires SVIP ${reward.tierLevel} ($reqCoins Diamond / Coin Top-Up)"
              },
              color = if (isUnlocked) Color(0xFF80FFB3) else Color(0xFFFFD45C),
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            OutlinedButton(
              onClick = onDismiss,
              modifier = Modifier.weight(1f).height(44.dp),
              shape = RoundedCornerShape(14.dp),
              border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x55FFFFFF))
            ) {
              Text("CLOSE", color = Color.White, fontWeight = FontWeight.Bold)
            }
            if (isUnlocked && !isSuperseded) {
              Button(
                onClick = onToggleEquip,
                modifier = Modifier.weight(1.3f).height(44.dp),
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (isEquipped) Color(0xFFD81B60) else Color(0xFFFFD45C)
                ),
                shape = RoundedCornerShape(14.dp)
              ) {
                Text(
                  text = if (isEquipped) "UNEQUIP" else "EQUIP NOW",
                  color = if (isEquipped) Color.White else Color(0xFF301800),
                  fontWeight = FontWeight.Black
                )
              }
            }
          }
        }
      }
    }
  }
}


// -----------------------------------------------------------------------------
// PINNED BOTTOM WEALTH CARD (Unlocks via Main Diamond Top-Up)
// -----------------------------------------------------------------------------
@Composable
private fun SvipBottomWealthCard(
  modifier: Modifier = Modifier,
  tier: VipTier,
  levelLabel: String,
  totalRecharge: Long,
  currentVip: Int,
  userProfilePhotoUri: String?,
  userAvatarRes: Int
) {
  val isUnlocked = currentVip >= tier.level
  val progress = if (tier.requiredRecharge > 0) {
    (totalRecharge.toFloat() / tier.requiredRecharge.toFloat()).coerceIn(0f, 1f)
  } else 1f

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
      .background(Color(0xFF140822).copy(alpha = 0.96f))
      .border(1.2.dp, Color(0x55FFD45C), RoundedCornerShape(22.dp))
      .padding(14.dp)
      .testTag("svip_wealth_card")
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      // Header Row: Avatar + Status + Wealth Value
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // User Avatar with Gold Rim
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .border(1.5.dp, Color(0xFFFFD45C), CircleShape)
        ) {
          if (!userProfilePhotoUri.isNullOrBlank()) {
            AsyncImage(
              model = userProfilePhotoUri,
              contentDescription = "User Avatar",
              modifier = Modifier.fillMaxSize()
            )
          } else {
            androidx.compose.foundation.Image(
              painter = androidx.compose.ui.res.painterResource(id = userAvatarRes),
              contentDescription = "User Avatar",
              modifier = Modifier.fillMaxSize()
            )
          }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isUnlocked) "$levelLabel Activated" else "You don't have SVIP",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Current Wealth Value: ${VipSystem.formatCoins(totalRecharge)}",
            color = Color(0xFFD1C4E9),
            fontSize = 11.sp
          )
        }

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x33FFB300))
            .border(1.dp, Color(0x66FFD45C), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
          Text(
            text = if (isUnlocked) "UNLOCKED" else "TOP-UP",
            color = Color(0xFFFFD45C),
            fontSize = 10.sp,
            fontWeight = FontWeight.Black
          )
        }
      }

      // Smooth Custom Gradient Progress Bar
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(7.dp)
          .clip(RoundedCornerShape(4.dp))
          .background(Color(0xFF2B1440))
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth(progress)
            .height(7.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(
              Brush.horizontalGradient(
                listOf(Color(0xFFFFB300), Color(0xFFFF4FCF))
              )
            )
        )
      }

      // Wealth Footer: Required Amount & SVIP Badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = "Required: ${VipSystem.formatCoins(tier.requiredRecharge)} (via Diamond Top-Up)",
          color = Color(0xFFCE93D8),
          fontSize = 11.sp
        )

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x33FFB300))
            .border(1.dp, Color(0x66FFD45C), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
          Text(
            text = levelLabel,
            color = Color(0xFFFFD45C),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }
  }
}

// -----------------------------------------------------------------------------
// HELP & RULES DIALOG (?)
// -----------------------------------------------------------------------------
@Composable
private fun SvipHelpDialog(onDismiss: () -> Unit) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    com.example.ui.components.CenteredModalDialogContainer(onDismiss = onDismiss) {
      Surface(
        modifier = Modifier
          .fillMaxWidth(0.90f)
          .clip(RoundedCornerShape(22.dp))
          .border(1.5.dp, Color(0xFFFFD45C), RoundedCornerShape(22.dp)),
        color = Color(0xFF140822)
      ) {
        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "SVIP RULES & GUIDE",
            color = Color(0xFFFFD45C),
            fontSize = 16.sp,
            fontWeight = FontWeight.Black
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
          }
        }

        Text(
          text = "• SVIP is automatically unlocked based on your cumulative recharge wealth value.\n" +
              "• SVIP 1: 100K Diamonds\n" +
              "• SVIP 2: 200K Diamonds\n" +
              "• SVIP 3: 400K Diamonds\n" +
              "• SVIP 4: 800K Diamonds\n" +
              "• SVIP 5: 1.6M Diamonds\n" +
              "• SVIP 6: 3.2M Diamonds\n" +
              "• SVIP 7: 6.4M Diamonds\n" +
              "• SVIP 8: 12.8M Diamonds\n" +
              "• SVIP 9: 25.6M Diamonds\n" +
              "• SVIP 10: 51.2M Diamonds\n\n" +
              "• Real items added by administrators appear instantly in your SVIP rewards catalog.",
          color = Color(0xFFE0E0E0),
          fontSize = 12.sp,
          lineHeight = 18.sp
        )

        Button(
          onClick = onDismiss,
          modifier = Modifier
            .fillMaxWidth()
            .height(42.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD45C)),
          shape = RoundedCornerShape(14.dp)
        ) {
          Text("UNDERSTOOD", color = Color(0xFF301800), fontWeight = FontWeight.Bold)
        }
      }
      }
    }
  }
}

// -----------------------------------------------------------------------------
// SETTINGS DIALOG (⚙)
// -----------------------------------------------------------------------------
@Composable
private fun SvipSettingsDialog(
  isVipEnabled: Boolean,
  onToggleVipEnabled: (Boolean) -> Unit,
  isVipHidden: Boolean,
  onToggleVipHidden: (Boolean) -> Unit,
  showEntranceEffect: Boolean,
  onToggleEntranceEffect: (Boolean) -> Unit,
  showVipBadgeInChat: Boolean,
  onToggleVipBadgeInChat: (Boolean) -> Unit,
  onDismiss: () -> Unit
) {

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    com.example.ui.components.CenteredModalDialogContainer(onDismiss = onDismiss) {
      Surface(
        modifier = Modifier
          .fillMaxWidth(0.90f)
          .clip(RoundedCornerShape(22.dp))
          .border(1.5.dp, Color(0xFFFFD45C), RoundedCornerShape(22.dp)),
        color = Color(0xFF140822)
      ) {
        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "SVIP SETTINGS",
            color = Color(0xFFFFD45C),
            fontSize = 16.sp,
            fontWeight = FontWeight.Black
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
          }
        }

        // 1. VIP Active Status (চালু / বন্ধ)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
              text = "VIP Status (চালু / বন্ধ)",
              color = Color.White,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = if (isVipEnabled) "ভিআইপি বর্তমানে চালু আছে" else "ভিআইপি বর্তমানে বন্ধ (Inactive)",
              color = if (isVipEnabled) Color(0xFFFFD45C) else Color(0xFFEF9A9A),
              fontSize = 11.sp
            )
          }
          Switch(
            checked = isVipEnabled,
            onCheckedChange = onToggleVipEnabled,
            colors = SwitchDefaults.colors(
              checkedThumbColor = Color(0xFFFFD45C),
              checkedTrackColor = Color(0xFF5D3800),
              uncheckedThumbColor = Color(0xFF888888),
              uncheckedTrackColor = Color(0xFF333333)
            )
          )
        }

        HorizontalDivider(color = Color(0x22FFFFFF), thickness = 0.8.dp)

        // 2. Hide VIP (ভিআইপি হাইড)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
              text = "Hide VIP (ভিআইপি হাইড)",
              color = Color.White,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = if (isVipHidden) "প্রোফাইল ও চ্যাটে ভিআইপি ব্যাজ হাইড থাকবে" else "ভিআইপি ব্যাজ সবার কাছে দৃশ্যমান",
              color = if (isVipHidden) Color(0xFFFFD45C) else Color(0xFFCE93D8),
              fontSize = 11.sp
            )
          }
          Switch(
            checked = isVipHidden,
            onCheckedChange = onToggleVipHidden,
            colors = SwitchDefaults.colors(
              checkedThumbColor = Color(0xFFFFD45C),
              checkedTrackColor = Color(0xFF5D3800),
              uncheckedThumbColor = Color(0xFF888888),
              uncheckedTrackColor = Color(0xFF333333)
            )
          )
        }

        HorizontalDivider(color = Color(0x22FFFFFF), thickness = 0.8.dp)

        // 3. Room Entrance Banner
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text("Show Room Entrance Banner", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("Displays grand entry in live/party rooms", color = Color(0xFFCE93D8), fontSize = 11.sp)
          }
          Switch(
            checked = showEntranceEffect,
            onCheckedChange = onToggleEntranceEffect,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFFFD45C))
          )
        }

        // 4. Show SVIP Badge in Chat
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text("Show SVIP Badge in Chat", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("Displays your SVIP status badge beside your name", color = Color(0xFFCE93D8), fontSize = 11.sp)
          }
          Switch(
            checked = showVipBadgeInChat,
            onCheckedChange = onToggleVipBadgeInChat,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFFFD45C))
          )
        }

        Spacer(modifier = Modifier.height(4.dp))

      }
      }
    }
  }
}

// -----------------------------------------------------------------------------
// SVIP LEVEL UP CELEBRATION MODAL
// -----------------------------------------------------------------------------
@Composable
private fun SvipCelebrationDialog(
  tier: VipTier,
  onEquipNow: () -> Unit,
  onDismiss: () -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    com.example.ui.components.CenteredModalDialogContainer(onDismiss = onDismiss) {
      Surface(
        modifier = Modifier
          .fillMaxWidth(0.90f)
          .clip(RoundedCornerShape(26.dp))
          .border(2.dp, Color(0xFFFFD45C), RoundedCornerShape(26.dp)),
        color = Color(0xFF140822)
      ) {
        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFFFFD45C), Color(0xFFFF9D00))))
            .border(2.dp, Color(0xFFFFE082), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.WorkspacePremium,
            contentDescription = null,
            tint = Color(0xFF261300),
            modifier = Modifier.size(40.dp)
          )
        }

        Text(
          text = "SVIP UNLOCKED!",
          color = Color(0xFFFFD45C),
          fontSize = 20.sp,
          fontWeight = FontWeight.Black,
          letterSpacing = 1.2.sp
        )

        Text(
          text = "You have unlocked SVIP ${tier.level} (${tier.title})!",
          color = Color.White,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          textAlign = TextAlign.Center
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF220A38))
            .border(1.dp, Color(0x66FFD45C), RoundedCornerShape(14.dp))
            .padding(12.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF00E676),
            modifier = Modifier.size(24.dp)
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = tier.frameName,
              color = Color.White,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold
            )
            Text(
              text = "Permanent Frame Added to Backpack",
              color = Color(0xFFFFD45C),
              fontSize = 11.sp
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier
              .weight(1f)
              .height(44.dp),
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x66FFFFFF))
          ) {
            Text("DONE", color = Color.White, fontWeight = FontWeight.Bold)
          }

          Button(
            onClick = onEquipNow,
            modifier = Modifier
              .weight(1.3f)
              .height(44.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFD45C)),
            shape = RoundedCornerShape(14.dp)
          ) {
            Text("EQUIP NOW", color = Color(0xFF301800), fontWeight = FontWeight.Black)
          }
        }
      }
      }
    }
  }
}
