package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.AllCountriesList
import com.example.ui.components.AvatarFrameOverlay
import com.example.ui.components.CenteredModalDialogContainer
import com.example.ui.components.getFrameDrawableRes
import com.example.ui.components.resolveInnerAvatarScale
import com.example.ui.components.ProfileCountryButton
import com.example.ui.components.ProfileGenderButton
import com.example.ui.components.ProfileLevelBadge
import com.example.ui.components.ProfileSvipAndTagsRow
import com.example.ui.components.PriyaLoadErrorBanner
import com.example.ui.components.PriyaPullToRefreshBox
import com.example.ui.loading.PriyaLoadingManager
import com.example.ui.loading.PriyaLoadingScreens
import com.example.ui.storage.LevelSystem
import com.example.ui.storage.LocalImageStorage
import com.example.ui.storage.PlatformBadge
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.StoreItem
import com.example.ui.storage.UserProfileStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * User Profile UI State representation.
 * Dynamic data loaded directly from permanent UserProfileStorage.
 */
data class UserProfileData(
  val username: String = "User",
  val userId: String = "1",
  val displayUserId: String = userId,
  val isGoldenId: Boolean = false,
  val avatarRes: Int = R.drawable.img_streamer_girl,
  val profileImageUri: String? = null,
  val backgroundImageUri: String? = null,
  val isVerified: Boolean = true,
  val levelBadge: String = "Lv.1",
  val userLevel: Int = 1,
  val vipBadge: String = "V",
  val vipLevel: Int = 0,
  val isVipEnabled: Boolean = true,
  val isVipHidden: Boolean = false,
  val totalRecharge: Long = 0L,
  val gender: String = "Male",
  val age: Int = 18,
  val genderAge: String = "♂ 18",
  val countryName: String = "Bangladesh",
  val countryText: String = "🇧🇩",
  val bio: String = "Welcome to Priya Live • Live Stream & Audio Party!",
  val friendCount: String = "0",
  val followCount: String = "0",
  val followersCount: String = "0",
  val visitorsCount: String = "0",
  val coinBalance: String = "10,000",
  val rawCoins: Long = 10_000L,
  val diamondBalance: String = "2,500",
  val equippedFrame: StoreItem? = null,
  val hostStatus: String = "inactive",
  val agencyStatus: String = "inactive",
  val isAgencyJoined: Boolean = false,
  val isAgencyOwner: Boolean = false,
  val agencyName: String? = null,
  val assignedBadges: List<PlatformBadge> = emptyList()
)

data class UserCrestBadgeData(
  val title: String,
  val color: Color,
  val icon: ImageVector,
  val badge: PlatformBadge? = null
)

data class ProfileOptionItem(
  val id: String,
  val title: String,
  val subtitle: String? = null,
  val customIcon: @Composable () -> Unit,
  val borderColor: Color,
  val onClick: () -> Unit
)

/**
 * Level Tier color configuration that dynamically changes as user levels up (1 to 50).
 */
data class LevelTierStyle(
  val tierNumber: Int,
  val tierName: String,
  val primaryColor: Color,
  val secondaryColor: Color,
  val borderColor: Color,
  val glowColor: Color,
  val gradient: Brush
)

fun getLevelTierStyle(level: Int): LevelTierStyle {
  val clamped = level.coerceIn(1, 50)
  return when {
    clamped >= 50 -> LevelTierStyle(
      tierNumber = 6,
      tierName = "Supreme Sovereign",
      primaryColor = Color(0xFFFFD700),
      secondaryColor = Color(0xFFFF6F00),
      borderColor = Color(0xFFFFF9C4),
      glowColor = Color(0xFFFFD700),
      gradient = Brush.linearGradient(listOf(Color(0xFF8E0E00), Color(0xFFFF6F00), Color(0xFFFFD700)))
    )
    clamped >= 41 -> LevelTierStyle(
      tierNumber = 5,
      tierName = "Crimson Emperor",
      primaryColor = Color(0xFFFF1744),
      secondaryColor = Color(0xFFC2185B),
      borderColor = Color(0xFFFF80AB),
      glowColor = Color(0xFFFF1744),
      gradient = Brush.linearGradient(listOf(Color(0xFF880E4F), Color(0xFFFF1744), Color(0xFFFF4081)))
    )
    clamped >= 31 -> LevelTierStyle(
      tierNumber = 4,
      tierName = "Sunset Archduke",
      primaryColor = Color(0xFFFF9100),
      secondaryColor = Color(0xFFE65100),
      borderColor = Color(0xFFFFD54F),
      glowColor = Color(0xFFFF9100),
      gradient = Brush.linearGradient(listOf(Color(0xFFBF360C), Color(0xFFFF6D00), Color(0xFFFFAB00)))
    )
    clamped >= 21 -> LevelTierStyle(
      tierNumber = 3,
      tierName = "Amethyst Overlord",
      primaryColor = Color(0xFFD500F9),
      secondaryColor = Color(0xFF7B1FA2),
      borderColor = Color(0xFFEA80FC),
      glowColor = Color(0xFFD500F9),
      gradient = Brush.linearGradient(listOf(Color(0xFF4A148C), Color(0xFF9C27B0), Color(0xFFE040FB)))
    )
    clamped >= 11 -> LevelTierStyle(
      tierNumber = 2,
      tierName = "Sapphire Knight",
      primaryColor = Color(0xFF00B0FF),
      secondaryColor = Color(0xFF1976D2),
      borderColor = Color(0xFF80D8FF),
      glowColor = Color(0xFF00B0FF),
      gradient = Brush.linearGradient(listOf(Color(0xFF0D47A1), Color(0xFF0288D1), Color(0xFF00E5FF)))
    )
    else -> LevelTierStyle(
      tierNumber = 1,
      tierName = "Emerald Pioneer",
      primaryColor = Color(0xFF00E676),
      secondaryColor = Color(0xFF00897B),
      borderColor = Color(0xFF64FFDA),
      glowColor = Color(0xFF00E676),
      gradient = Brush.linearGradient(listOf(Color(0xFF004D40), Color(0xFF00897B), Color(0xFF00E676)))
    )
  }
}

// -----------------------------------------------------------------------------
// PURE STATIC DIAMOND GLASS SURFACE MODIFIER (NO BLINKING / NO JILIK)
// Implements authentic crystal bevel reflections, frosted glass gradients, and neon borders
// -----------------------------------------------------------------------------
fun Modifier.diamondGlassSurface(
  glowColor: Color = Color.White,
  shape: Shape = RoundedCornerShape(22.dp)
): Modifier {
  return this
    .clip(shape)
    .drawWithContent {
      drawContent()
      val w = size.width
      val h = size.height
      if (w <= 1f || h <= 1f) return@drawWithContent

      // 1. Full Glass Lustre / Frosted Sheen (smooth thick glass layer without harsh slashes)
      drawRoundRect(
        brush = Brush.verticalGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.18f),
            Color.White.copy(alpha = 0.04f),
            Color.Transparent
          ),
          startY = 0f,
          endY = h * 0.65f
        ),
        size = size
      )

      // 2. High-Gloss Top Rim Highlight (Permanent specular reflection along top edge)
      drawRoundRect(
        brush = Brush.verticalGradient(
          colors = listOf(
            Color.White.copy(alpha = 0.28f),
            glowColor.copy(alpha = 0.12f),
            Color.Transparent
          ),
          startY = 0f,
          endY = h * 0.22f
        ),
        size = size
      )
    }
}

@Composable
fun ProfileMiScreen(
  onSettingsItemClick: (String) -> Unit,
  onCoinsClick: () -> Unit,
  onLogout: (() -> Unit)? = null,
  onBack: (() -> Unit)? = null,
  onNavigateToSubPage: ((com.example.navigation.AppRoute) -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current

  // Dedicated Screen Navigation States
  var showEditProfilePage by remember { mutableStateOf(false) }
  var showDetailProfileScreen by remember { mutableStateOf(false) }
  var showAgencyCentreScreen by remember { mutableStateOf(false) }
  var showStoreCenterScreen by remember { mutableStateOf(false) }
  var showVipCenterScreen by remember { mutableStateOf(false) }
  var showFollowersDialog by remember { mutableStateOf(false) }
  var followersInitialTab by remember { mutableIntStateOf(0) }
  var selectedSocialUserId by remember { mutableStateOf<String?>(null) }
  var showAccountSwitchDialog by remember { mutableStateOf(false) }

  // Interactive Feature Dialog States
  var showMyBagScreen by remember { mutableStateOf(false) }
  var showCoinDialog by remember { mutableStateOf(false) }
  var showHostCenterDialog by remember { mutableStateOf(false) }
  var showSettingsDialog by remember { mutableStateOf(false) }
  var showCpDialog by remember { mutableStateOf(false) }
  var showLevelDialog by remember { mutableStateOf(false) }
  var showQrDialog by remember { mutableStateOf(false) }
  var showHelpDialog by remember { mutableStateOf(false) }
  var showAboutDialog by remember { mutableStateOf(false) }
  var showLiveHistoryDialog by remember { mutableStateOf(false) }
  var showParallelBoxDialog by remember { mutableStateOf(false) }

  // Load from permanent storage with dynamic live social stats & level formula
  fun loadProfileFromStorage(): UserProfileData {
    val full = UserProfileStorage.getProfile(context)
    val activeId = full.userId
    val genderSymbol = if (full.gender.equals("Female", ignoreCase = true)) "♀" else "♂"
    val followCount = SocialAgencyStorage.getFollowingCount(context, activeId).toString()
    val followersCount = SocialAgencyStorage.getFollowersCount(context, activeId).toString()
    val friendsCount = SocialAgencyStorage.getFriendsCount(context, activeId).toString()
    val liveVisitorsCount = maxOf(
      SocialAgencyStorage.getVisitorsCount(context, activeId),
      full.visitorsCount.toIntOrNull() ?: 0
    ).toString()

    val rawCoins = UserProfileStorage.getCoinBalance(context, activeId)
    val rawDiamonds = UserProfileStorage.getDiamondBalance(context, activeId)
    val totalRecharge = UserProfileStorage.getTotalRecharge(context, activeId)
    val calculatedLevel = UserProfileStorage.getUserLevel(context, activeId)
    val dynamicLevelBadge = "Lv.$calculatedLevel"
    val equippedFrame = StoreCenterStorage.getEquippedFrame(context, activeId)
    val assignedBadges = UserProfileStorage.getAssignedBadges(context, activeId)

    return UserProfileData(
      username = full.username,
      userId = full.userId,
      displayUserId = full.displayUserId,
      isGoldenId = full.isGoldenId,
      avatarRes = R.drawable.img_streamer_girl,
      profileImageUri = full.profileImageUri,
      backgroundImageUri = full.backgroundImageUri,
      isVerified = true,
      levelBadge = dynamicLevelBadge,
      userLevel = calculatedLevel,
      vipBadge = full.vipBadge,
      vipLevel = full.vipLevel,
      isVipEnabled = full.isVipEnabled,
      isVipHidden = full.isVipHidden,
      totalRecharge = full.totalRecharge,
      gender = full.gender,
      age = full.age,
      genderAge = "$genderSymbol ${full.age}",
      countryName = full.country.ifBlank { "Bangladesh" },
      countryText = full.countryFlag.ifBlank { "🇧🇩" },
      bio = full.bio,
      friendCount = friendsCount,
      followCount = followCount,
      followersCount = followersCount,
      visitorsCount = liveVisitorsCount,
      coinBalance = LevelSystem.formatCoins(rawCoins),
      rawCoins = rawCoins,
      diamondBalance = LevelSystem.formatCoins(rawDiamonds),
      equippedFrame = equippedFrame,
      hostStatus = full.hostStatus,
      agencyStatus = full.agencyStatus,
      isAgencyJoined = full.isAgencyJoined,
      isAgencyOwner = full.isAgencyOwner,
      agencyName = full.agencyName,
      assignedBadges = assignedBadges
    )
  }

  var userProfile by remember { mutableStateOf(loadProfileFromStorage()) }

  // Reactive listener: automatically updates profile header and badge whenever level, badges, or Firestore profile changes anywhere in the app
  val liveUserLevel by UserProfileStorage.userLevelFlow.collectAsState()
  val profileSyncSignal by UserProfileStorage.profileUpdateSignal.collectAsState()
  val badgesUpdateSignal by UserProfileStorage.badgesUpdateNotifier.collectAsState()
  LaunchedEffect(liveUserLevel, profileSyncSignal, badgesUpdateSignal) {
    userProfile = loadProfileFromStorage()
  }

  // Auto-refresh profile whenever user returns to the screen after recharge or leveling up
  val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
      if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        userProfile = loadProfileFromStorage()
        UserProfileStorage.fetchUserProfileFromFirestore(context, UserProfileStorage.getActiveUserId(context))
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
  val allScreenStates by PriyaLoadingManager.Global.screenStates.collectAsState()
  val screenLoadState = allScreenStates[PriyaLoadingScreens.PROFILE_MI] ?: com.example.ui.loading.ScreenLoadState()

  fun triggerRefresh(isUserRefresh: Boolean) {
    val started = PriyaLoadingManager.Global.beginScreenLoad(
      screenKey = PriyaLoadingScreens.PROFILE_MI,
      hasCachedData = true,
      isRefresh = isUserRefresh
    )
    if (!started) return
    coroutineScope.launch {
      try {
        UserProfileStorage.fetchUserProfileFromFirestore(context, UserProfileStorage.getActiveUserId(context))
        delay(260L)
        userProfile = loadProfileFromStorage()
        PriyaLoadingManager.Global.completeScreenLoad(PriyaLoadingScreens.PROFILE_MI, hasMore = false)
      } catch (t: Throwable) {
        PriyaLoadingManager.Global.failScreenLoad(PriyaLoadingScreens.PROFILE_MI, t)
      }
    }
  }

  LaunchedEffect(Unit) {
    userProfile = loadProfileFromStorage()
    triggerRefresh(isUserRefresh = false)
  }

  // Helper to copy user PID to clipboard
  val copyIdToClipboard = {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("User PID", userProfile.displayUserId)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "PID: ${userProfile.displayUserId} copied to clipboard!", Toast.LENGTH_SHORT).show()
  }

  // ---------------------------------------------------------------------------
  // Full-Screen Profile Edit Page Navigation
  // ---------------------------------------------------------------------------
  if (showEditProfilePage) {
    ProfileEditFullScreen(
      currentProfile = userProfile,
      onSave = { newName, newCountry, newFlag, newBio, newImageUri, newBgUri, newGender, newAge ->
        UserProfileStorage.updateBasicInfo(
          context = context,
          username = newName,
          gender = newGender,
          age = newAge,
          country = newCountry,
          countryFlag = newFlag,
          bio = newBio
        )
        if (newImageUri != null) {
          UserProfileStorage.updateProfileImage(context, newImageUri)
        }
        if (newBgUri != null) {
          UserProfileStorage.updateBackgroundImage(context, newBgUri)
        }
        userProfile = loadProfileFromStorage()
        showEditProfilePage = false
        Toast.makeText(context, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
      },
      onBack = {
        showEditProfilePage = false
      }
    )
    return
  }

  if (showDetailProfileScreen) {
    UserProfileDetailScreen(
      targetUserId = null,
      allowEdit = true,
      onBack = {
        showDetailProfileScreen = false
        userProfile = loadProfileFromStorage()
      },
      modifier = modifier
    )
    return
  }

  selectedSocialUserId?.let { targetUid ->
    UserProfileDetailScreen(
      targetUserId = targetUid,
      allowEdit = false,
      onBack = {
        selectedSocialUserId = null
        userProfile = loadProfileFromStorage()
      },
      modifier = modifier
    )
    return
  }

  if (showFollowersDialog) {
    FollowersListFullScreen(
      onBack = {
        showFollowersDialog = false
        userProfile = loadProfileFromStorage()
      },
      onOpenUserProfile = { targetUid ->
        showFollowersDialog = false
        if (targetUid == userProfile.userId) {
          showDetailProfileScreen = true
        } else {
          selectedSocialUserId = targetUid
        }
      },
      initialTab = followersInitialTab,
      targetUserId = SocialAgencyStorage.getActiveUserId(context),
      onCountsChanged = { userProfile = loadProfileFromStorage() }
    )
    return
  }

  // If user opened the VIP Center screen
  if (showVipCenterScreen) {
    VipCenterScreen(
      onBack = {
        showVipCenterScreen = false
        userProfile = loadProfileFromStorage()
      },
      modifier = modifier
    )
    return
  }


  // If user opened the Store Center screen
  if (showStoreCenterScreen) {
    StoreCenterScreen(
      onBack = {
        showStoreCenterScreen = false
        userProfile = loadProfileFromStorage()
      },
      modifier = modifier
    )
    return
  }

  // If user opened the My Bag screen
  if (showMyBagScreen) {
    MyBagScreen(
      onBack = {
        showMyBagScreen = false
        userProfile = loadProfileFromStorage()
      },
      onOpenStore = {
        showMyBagScreen = false
        showStoreCenterScreen = true
      },
      modifier = modifier
    )
    return
  }

  // If user opened the Agency Centre screen
  if (showAgencyCentreScreen) {
    AgencyCentreScreen(
      userProfile = UserProfileStorage.getProfile(context),
      onBack = {
        showAgencyCentreScreen = false
        userProfile = loadProfileFromStorage()
      }
    )
    return
  }

  // ---------------------------------------------------------------------------
  // MAIN PROFILE SCREEN LAYOUT (transparent so app's CyberBackground skin shows seamlessly)
  // ---------------------------------------------------------------------------
  // Pre-calculate real assigned badges to ensure strict zero-space when empty
  // ONLY displays badges legitimately assigned to the user from the web panel / admin.
  // NO auto-generated mock badges.
  val realBadges = remember(userProfile.assignedBadges) {
    val list = mutableListOf<UserCrestBadgeData>()
    for (b in userProfile.assignedBadges) {
      val parsedColor = try {
        Color(android.graphics.Color.parseColor(b.glowColorHex))
      } catch (_: Exception) {
        Color(0xFFFFD700)
      }
      list.add(
        UserCrestBadgeData(
          title = b.title.take(10).uppercase(),
          color = parsedColor,
          icon = Icons.Filled.MilitaryTech,
          badge = b
        )
      )
    }
    list.take(10) // Maximum 10 badges in row
  }

  PriyaPullToRefreshBox(
    isRefreshing = screenLoadState.isRefreshing,
    onRefresh = { triggerRefresh(isUserRefresh = true) },
    modifier = modifier.fillMaxSize()
  ) {
  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Transparent)
      .testTag("profile_mi_screen"),
    contentPadding = PaddingValues(bottom = 100.dp)
  ) {
    screenLoadState.error?.let { loadErr ->
      item {
        PriyaLoadErrorBanner(
          error = loadErr,
          onRetry = { triggerRefresh(isUserRefresh = true) }
        )
      }
    }
    item {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // 1. COVER BANNER WITH GRADIENT OVERLAY & 2. PROFILE HEADER & USER DETAILS
        ProfileHeaderSection(
          userProfile = userProfile,
          onCopyId = copyIdToClipboard,
          onEditClick = {
            if (onNavigateToSubPage != null) {
              onNavigateToSubPage(com.example.navigation.AppRoute.EditProfile)
            } else {
              showEditProfilePage = true
            }
          },
          onSettingsClick = {
            if (onNavigateToSubPage != null) {
              onNavigateToSubPage(com.example.navigation.AppRoute.Settings)
            } else {
              showSettingsDialog = true
            }
          },
          onAvatarClick = {
            if (onNavigateToSubPage != null) {
              onNavigateToSubPage(com.example.navigation.AppRoute.ProfileDetail(targetUserId = null, allowEdit = true))
            } else {
              showDetailProfileScreen = true
            }
          },
          onLevelClick = {
            if (onNavigateToSubPage != null) {
              onNavigateToSubPage(com.example.navigation.AppRoute.LevelDetails)
            } else {
              showLevelDialog = true
            }
          }
        )

        // Inner content container with clean balanced side margins
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
        ) {
          // 3. DEDICATED SECOND ROW: SVIP Badge + Real Assigned Tags (zero extra space when empty)
          val showSvipOrTags = (userProfile.vipLevel in 1..10 && userProfile.isVipEnabled && !userProfile.isVipHidden) ||
            userProfile.assignedBadges.isNotEmpty()
          if (showSvipOrTags) {
            Spacer(modifier = Modifier.height(8.dp))
            ProfileSvipAndTagsRow(
              vipLevel = userProfile.vipLevel,
              isVipEnabled = userProfile.isVipEnabled,
              isVipHidden = userProfile.isVipHidden,
              assignedBadges = userProfile.assignedBadges,
              onBadgeClick = { badge ->
                Toast.makeText(context, "${badge.title} Badge", Toast.LENGTH_SHORT).show()
              }
            )
          }

          // 4. EXACT 4 GLOSSY NEON STAT BUTTONS (Friend, Follow, Followers, Visitors)
          Spacer(modifier = Modifier.height(10.dp))
          NeonProfileStatsRow(
            friendCount = userProfile.friendCount,
            followCount = userProfile.followCount,
            followersCount = userProfile.followersCount,
            visitorsCount = userProfile.visitorsCount,
            onTabClick = { tabIndex ->
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.FollowersList(initialTab = tabIndex))
              } else {
                followersInitialTab = tabIndex
                showFollowersDialog = true
              }
            }
          )

          // 5. EXACT 12 USER-PROVIDED PROFILE BUTTONS (6 rows x 2 columns, clean tight spacing)
          Spacer(modifier = Modifier.height(10.dp))
          val canAccessPanel = remember(userProfile.userId, profileSyncSignal) {
            UserProfileStorage.canUserAccessPanel(context, userProfile.userId)
          }
          ExactProfileButtonsGrid(
            onSvipClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.VipCentre)
              } else {
                showVipCenterScreen = true
              }
            },
            onPartnerClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.CpSpace)
              } else {
                showCpDialog = true
              }
            },
            onMyBagClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.MyBag)
              } else {
                showMyBagScreen = true
              }
            },
            onDiamondClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.CoinTopUp)
              } else {
                showCoinDialog = true
              }
            },
            onAgencyClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.AgencyCentre)
              } else {
                showAgencyCentreScreen = true
              }
            },
            onStoreClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.Store)
              } else {
                showStoreCenterScreen = true
              }
            },
            onHostClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.HostCentre)
              } else {
                showHostCenterDialog = true
              }
            },
            onSettingsClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.Settings)
              } else {
                showSettingsDialog = true
              }
            },
            onLevelClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.LevelDetails)
              } else {
                showLevelDialog = true
              }
            },
            onQrClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.MyQrCode)
              } else {
                showQrDialog = true
              }
            },
            onHelpClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.HelpCenter)
              } else {
                showHelpDialog = true
              }
            },
            onLiveHistoryClick = {
              if (!UserProfileStorage.isAgencyHostEligibleForLiveHistory(context, userProfile.userId)) {
                Toast.makeText(
                  context,
                  "Live History is only available for Agency Hosts and Joined Agency Members.",
                  Toast.LENGTH_SHORT
                ).show()
              } else if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.LiveHistory)
              } else {
                showLiveHistoryDialog = true
              }
            },
            showPanelButton = canAccessPanel,
            onPanelClick = {
              if (onNavigateToSubPage != null) {
                onNavigateToSubPage(com.example.navigation.AppRoute.ParallelBox)
              } else {
                showParallelBoxDialog = true
              }
            }
          )
        }
      }
    }
  }
  }

  // ---------------------------------------------------------------------------
  // INTERACTIVE FEATURE DIALOGS (Vector Icons, No Emojis, No Stickers)
  // ---------------------------------------------------------------------------

  // 1. Full 50-Level System Dialog (Read-only info — direct self-coin minting removed)
  if (showLevelDialog) {
    LevelSystemDialog(
      currentCoins = userProfile.rawCoins,
      onAddCoins = {
        Toast.makeText(
          context,
          "Direct self top-up is disabled. Level increases through authorized gifts and rewards.",
          Toast.LENGTH_SHORT
        ).show()
      },
      onDismiss = { showLevelDialog = false }
    )
  }

  // 2. Diamond Support, Exchange & History Dialog
  if (showCoinDialog) {
    Dialog(
      onDismissRequest = { showCoinDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
      DiamondTopUpAndVipMallScreen(onBack = {
        showCoinDialog = false
        userProfile = loadProfileFromStorage()
      })
    }
  }

  // 3. Control Panel Fullscreen Dialog Fallback
  if (showParallelBoxDialog) {
    Dialog(
      onDismissRequest = { showParallelBoxDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
      com.example.admin.ui.AdminControlPanelScreen(
        onBack = { showParallelBoxDialog = false }
      )
    }
  }

  // 4. Host Center Dialog (My Bag opens as full-screen MyBagScreen above)
  if (showHostCenterDialog) {
    ProfileInfoDialog(
      title = "Host Center",
      icon = Icons.Filled.Mic,
      glowColor = Color(0xFFFFB300),
      details = listOf(
        "Broadcasting Level: Host Lv.1",
        "Monthly Live Hours: 0h 0m",
        "Target Beans: 0 / 100,000",
        "Host Task: Go live for 30 minutes today for +500 Diamonds"
      ),
      actionButtonText = "Start Streaming",
      onAction = {
        onSettingsItemClick("Go Live")
        showHostCenterDialog = false
      },
      onDismiss = { showHostCenterDialog = false }
    )
  }

  // 6. Settings Full Screen Dialog (With all audio, video, notifications, diagnostics, and logout features)
  if (showSettingsDialog) {
    Dialog(
      onDismissRequest = { showSettingsDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
      SettingsFullScreen(
        onBack = { showSettingsDialog = false },
        onLogout = {
          showSettingsDialog = false
          onLogout?.invoke()
        }
      )
    }
  }

  // 7. CP Couple Space Dialog
  if (showCpDialog) {
    ProfileInfoDialog(
      title = "CP Couple Space",
      icon = Icons.Filled.Favorite,
      glowColor = Color(0xFFFF4081),
      details = listOf(
        "CP Partner: None (Single)",
        "Send a CP Ring to your favorite partner",
        "Unlock Shared CP Room Banner & Profile Badge",
        "Weekly CP Ranking Rewards & Exclusive Effects"
      ),
      actionButtonText = "Invite Partner",
      onAction = {
        Toast.makeText(context, "Search user by ID or Name to propose CP!", Toast.LENGTH_SHORT).show()
      },
      onDismiss = { showCpDialog = false }
    )
  }

  // 8. QR Code Dialog
  if (showQrDialog) {
    QrCodeDialog(
      username = userProfile.username,
      userId = userProfile.displayUserId,
      avatarRes = userProfile.avatarRes,
      onDismiss = { showQrDialog = false }
    )
  }

  // 9. 24/7 Help Dialog
  if (showHelpDialog) {
    ProfileInfoDialog(
      title = "Official Help Center",
      icon = Icons.Filled.HeadsetMic,
      glowColor = Color(0xFF00E5FF),
      details = listOf(
        "Official WhatsApp Support: +8801818022519",
        "Official Email: support@erlive.com",
        "Live Room Troubleshooter",
        "Recharge & Refund Dispute Assistance"
      ),
      actionButtonText = "Contact Support",
      onAction = {
        Toast.makeText(context, "Opening Helpline Chat...", Toast.LENGTH_SHORT).show()
      },
      onDismiss = { showHelpDialog = false }
    )
  }

  // 10. About Us Dialog
  if (showAboutDialog) {
    ProfileInfoDialog(
      title = "About Priya Live",
      icon = Icons.Filled.Info,
      glowColor = Color(0xFF00B0FF),
      details = listOf(
        "App: Priya Live HD Streaming & Audio Party",
        "Build: 2026.11 Official Stable",
        "Terms of Service & Community Guidelines",
        "Privacy Policy & Content Protection",
        "Copyright © 2026 Priya Live Global. All Rights Reserved."
      ),
      actionButtonText = "Community Guidelines",
      onAction = {
        Toast.makeText(context, "Community safety rules loaded.", Toast.LENGTH_SHORT).show()
      },
      onDismiss = { showAboutDialog = false }
    )
  }

  // 11. Live Record Dialog (Agency Hosts / Joined Members Only)
  if (showLiveHistoryDialog && UserProfileStorage.isAgencyHostEligibleForLiveHistory(context, userProfile.userId)) {
    Dialog(
      onDismissRequest = { showLiveHistoryDialog = false },
      properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
      LiveRecordScreen(onBack = { showLiveHistoryDialog = false })
    }
  }

  // 12. Account Switch Dialog (Friends/Follow/Followers/Visitors now opens full-screen page above)
  if (showAccountSwitchDialog) {
    AccountSwitchDialog(
      currentActiveId = SocialAgencyStorage.getActiveUserId(context),
      onDismiss = { showAccountSwitchDialog = false },
      onAccountSwitched = { _ ->
        userProfile = loadProfileFromStorage()
      }
    )
  }
}

// -----------------------------------------------------------------------------
// 1. PROFILE HEADER SECTION (Matching HTML Blueprint)
// -----------------------------------------------------------------------------
@Composable
private fun ProfileHeaderSection(
  userProfile: UserProfileData,
  onCopyId: () -> Unit,
  onEditClick: () -> Unit,
  onSettingsClick: () -> Unit = {},
  onAvatarClick: () -> Unit,
  onLevelClick: () -> Unit
) {
  val context = LocalContext.current

  Column(
    modifier = Modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // 1. COVER BANNER WITH GRADIENT OVERLAY & OVERLAPPING AVATAR (-mt-16)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(232.dp)
    ) {
      // Cover Photo Banner (h-44 = 176dp in Tailwind)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(176.dp)
          .align(Alignment.TopCenter)
      ) {
        val resolvedCoverModel = LocalImageStorage.resolveImageModel(
          context = context,
          candidateUri = userProfile.backgroundImageUri,
          imageType = LocalImageStorage.ImageType.ROOM_COVER,
          entityId = "bg_${userProfile.userId}",
          defaultFallbackRes = R.drawable.bg_party_scenic
        )
        AsyncImage(
          model = resolvedCoverModel,
          contentDescription = "Cover Image",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
          error = painterResource(id = R.drawable.bg_party_scenic),
          fallback = painterResource(id = R.drawable.bg_party_scenic)
        )

        // Gradient overlay: bg-gradient-to-b from-black/50 via-transparent to-[#0b0d17]
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(
                  Color.Black.copy(alpha = 0.50f),
                  Color.Transparent,
                  Color(0xFF040118).copy(alpha = 0.72f)
                )
              )
            )
        )

      }

      // 2. Avatar with Separate Outer Frame Layer (never clips outer frame ornaments)
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .clickable(onClick = onAvatarClick)
          .testTag("profile_avatar_container"),
        contentAlignment = Alignment.Center
      ) {
        AvatarFrameOverlay(
          size = 84.dp,
          frame = userProfile.equippedFrame,
          profileImageUri = userProfile.profileImageUri,
          avatarRes = userProfile.avatarRes
        )

        // Online green status dot anchored neatly to the inner avatar circle
        val innerAvatarDotBoxSize = 84.dp * resolveInnerAvatarScale(
          userProfile.equippedFrame,
          getFrameDrawableRes(userProfile.equippedFrame?.id)
        )
        Box(
          modifier = Modifier
            .size(innerAvatarDotBoxSize)
            .align(Alignment.Center)
        ) {
          Box(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .offset(x = (-2).dp, y = (-2).dp)
              .size(16.dp)
              .clip(CircleShape)
              .background(Color(0xFF22C55E))
              .border(2.dp, Color(0xFF040118), CircleShape)
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    // User Name centered cleanly without pencil edit icon on main Profile tab
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .testTag("profile_username_row")
    ) {
      Text(
        text = userProfile.username,
        color = Color.White,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier.testTag("profile_username_text")
      )
    }

    Spacer(modifier = Modifier.height(2.dp))

    // PID with Copy (Golden ID highlighted when granted by Owner/Admin)
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier
        .then(
          if (userProfile.isGoldenId) {
            Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(Color(0xFF2B1C02))
              .border(1.dp, Color(0xFFFFD700), RoundedCornerShape(10.dp))
              .padding(horizontal = 10.dp, vertical = 3.dp)
          } else Modifier
        )
        .clickable(onClick = onCopyId)
        .testTag("profile_pid_row")
    ) {
      if (userProfile.isGoldenId) {
        Text(
          text = "👑 ",
          fontSize = 12.sp
        )
      }
      Text(
        text = "PID: ${userProfile.displayUserId}",
        color = if (userProfile.isGoldenId) Color(0xFFFFD700) else Color(0xFFD8B4FE).copy(alpha = 0.85f),
        fontSize = 12.sp,
        fontWeight = if (userProfile.isGoldenId) FontWeight.Black else FontWeight.Normal,
        fontFamily = FontFamily.Monospace,
        letterSpacing = 0.5.sp
      )
      Spacer(modifier = Modifier.width(6.dp))
      Icon(
        imageVector = Icons.Filled.ContentCopy,
        contentDescription = "Copy PID",
        tint = if (userProfile.isGoldenId) Color(0xFFFFD700) else Color(0xFFD8B4FE),
        modifier = Modifier.size(13.dp)
      )
    }

    Spacer(modifier = Modifier.height(12.dp))

    // Level, Gender & Country (Strictly pure Row 1 across the entire app)
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.testTag("profile_mi_badges_row")
    ) {
      ProfileLevelBadge(
        level = userProfile.userLevel,
        height = 26.dp,
        onClick = onLevelClick,
        modifier = Modifier.testTag("profile_level_badge_btn")
      )

      ProfileGenderButton(
        gender = userProfile.gender,
        size = 26.dp
      )

      ProfileCountryButton(
        country = userProfile.countryName,
        flagEmoji = userProfile.countryText,
        height = 26.dp
      )
    }
  }
}

// -----------------------------------------------------------------------------
// 3. STATS COUNTER ROW (Shared NeonProfileStatsRow in FollowersListDialog.kt)
// -----------------------------------------------------------------------------

// -----------------------------------------------------------------------------
// 4. EXACT 12 USER-PROVIDED PROFILE BUTTONS (6 rows x 2 columns)
// -----------------------------------------------------------------------------
@Composable
private fun ExactProfileButtonsGrid(
  onSvipClick: () -> Unit,
  onPartnerClick: () -> Unit,
  onMyBagClick: () -> Unit,
  onDiamondClick: () -> Unit,
  onAgencyClick: () -> Unit,
  onStoreClick: () -> Unit,
  onHostClick: () -> Unit,
  onSettingsClick: () -> Unit,
  onLevelClick: () -> Unit,
  onQrClick: () -> Unit,
  onHelpClick: () -> Unit,
  onLiveHistoryClick: () -> Unit,
  showPanelButton: Boolean,
  onPanelClick: () -> Unit
) {
  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(7.dp)
  ) {
    // Row 1: VIP & CP
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_svip,
        contentDescription = "VIP",
        aspect = 2.346f,
        tag = "profile_svip_button",
        onClick = onSvipClick,
        modifier = Modifier.weight(1f)
      )
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_partner,
        contentDescription = "CP",
        aspect = 2.346f,
        tag = "profile_partner_button",
        onClick = onPartnerClick,
        modifier = Modifier.weight(1f)
      )
    }

    // Row 2: My Bag & Diamond
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_my_bag,
        contentDescription = "My Bag",
        aspect = 2.525f,
        tag = "profile_my_bag_button",
        onClick = onMyBagClick,
        modifier = Modifier.weight(1f)
      )
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_diamond,
        contentDescription = "Diamond",
        aspect = 2.525f,
        tag = "profile_diamond_button",
        onClick = onDiamondClick,
        modifier = Modifier.weight(1f)
      )
    }

    // Row 3: Agency & Store
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_agency,
        contentDescription = "Agency",
        aspect = 2.508f,
        tag = "profile_agency_button",
        onClick = onAgencyClick,
        modifier = Modifier.weight(1f)
      )
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_store,
        contentDescription = "Store",
        aspect = 2.508f,
        tag = "profile_store_button",
        onClick = onStoreClick,
        modifier = Modifier.weight(1f)
      )
    }

    // Row 4: Host & Settings
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_host,
        contentDescription = "Host",
        aspect = 2.502f,
        tag = "profile_host_button",
        onClick = onHostClick,
        modifier = Modifier.weight(1f)
      )
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_settings,
        contentDescription = "Settings",
        aspect = 2.502f,
        tag = "profile_settings_button",
        onClick = onSettingsClick,
        modifier = Modifier.weight(1f)
      )
    }

    // Row 5: Level & My QR Code
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_level,
        contentDescription = "Level",
        aspect = 2.525f,
        tag = "profile_level_button",
        onClick = onLevelClick,
        modifier = Modifier.weight(1f)
      )
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_qr,
        contentDescription = "My QR Code",
        aspect = 2.525f,
        tag = "profile_qr_button",
        onClick = onQrClick,
        modifier = Modifier.weight(1f)
      )
    }

    // Row 6: Help & Live History
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_help,
        contentDescription = "Help",
        aspect = 2.613f,
        tag = "profile_help_button",
        onClick = onHelpClick,
        modifier = Modifier.weight(1f)
      )
      ExactProfileImageButton(
        resId = R.drawable.btn_profile_live_history,
        contentDescription = "Live History",
        aspect = 2.613f,
        tag = "profile_live_history_button",
        onClick = onLiveHistoryClick,
        modifier = Modifier.weight(1f)
      )
    }

    // Owner/Admin-only Panel access (hidden for regular users)
    if (showPanelButton) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(
            Brush.horizontalGradient(
              listOf(Color(0xFF0A1B38), Color(0xFF1A0938))
            )
          )
          .border(
            width = 1.5.dp,
            brush = Brush.horizontalGradient(
              listOf(Color(0xFF00E5FF), Color(0xFF9C27FF))
            ),
            shape = RoundedCornerShape(18.dp)
          )
          .clickable(onClick = onPanelClick)
          .padding(horizontal = 16.dp)
          .testTag("profile_option_parallel"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_profile_services),
            contentDescription = "Control Panel",
            modifier = Modifier.size(28.dp)
          )
          Text(
            text = "Panel Control",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
          contentDescription = null,
          tint = Color(0xFF00E5FF),
          modifier = Modifier.size(20.dp)
        )
      }
    }
  }
}

@Composable
private fun ExactProfileImageButton(
  resId: Int,
  contentDescription: String,
  aspect: Float,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.94f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "profile_btn_scale_$tag"
  )

  Box(
    modifier = modifier
      .aspectRatio(aspect)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .semantics {
        this.contentDescription = contentDescription
        this.role = androidx.compose.ui.semantics.Role.Button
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
      modifier = Modifier.fillMaxSize()
    )
  }
}

// -----------------------------------------------------------------------------
// DIALOGS: QR CODE & GENERAL FEATURE DIALOG (Vector Icons, No Emojis, No Stickers)
// -----------------------------------------------------------------------------

@Composable
private fun QrCodeDialog(
  username: String,
  userId: String,
  avatarRes: Int,
  onDismiss: () -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
  ) {
    CenteredModalDialogContainer(onDismiss = onDismiss) {
      Surface(
        modifier = Modifier
          .fillMaxWidth(0.85f)
          .diamondGlassSurface(glowColor = Color(0xFF00E5FF), shape = RoundedCornerShape(22.dp))
          .border(
            width = 2.dp,
            brush = Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFFF007F))),
            shape = RoundedCornerShape(22.dp)
          ),
        color = Color(0xFF140026)
      ) {
        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Text(
            text = "MY PROFILE QR CODE",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black
          )

          Spacer(modifier = Modifier.height(14.dp))

          // Avatar + Name Header
          Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
              painter = painterResource(id = avatarRes),
              contentDescription = null,
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .border(1.5.dp, Color.White, CircleShape),
              contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(text = username, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
              Text(text = "PID: $userId", color = Color(0xFF00E5FF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
          }

          Spacer(modifier = Modifier.height(16.dp))

          // QR Canvas Box
          Box(
            modifier = Modifier
              .size(190.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(Color.White)
              .padding(12.dp),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.QrCode2,
              contentDescription = "QR Code",
              tint = Color.Black,
              modifier = Modifier.fillMaxSize()
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Text(
            text = "Scan this QR code in Priya Live to follow instantly",
            color = Color(0xFFB39DDB),
            fontSize = 11.sp,
            textAlign = TextAlign.Center
          )

          Spacer(modifier = Modifier.height(16.dp))

          Button(
            onClick = onDismiss,
            modifier = Modifier
              .fillMaxWidth()
              .height(42.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C4DFF))
          ) {
            Text("Done", color = Color.White, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

@Composable
private fun ProfileInfoDialog(
  title: String,
  icon: ImageVector,
  glowColor: Color,
  details: List<String>,
  actionButtonText: String,
  onAction: () -> Unit,
  onDismiss: () -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
  ) {
    CenteredModalDialogContainer(onDismiss = onDismiss) {
      Surface(
        modifier = Modifier
          .fillMaxWidth(0.9f)
          .diamondGlassSurface(glowColor = glowColor, shape = RoundedCornerShape(22.dp))
          .border(
            width = 1.6.dp,
            brush = Brush.horizontalGradient(listOf(glowColor, Color(0xFF00E5FF))),
            shape = RoundedCornerShape(22.dp)
          ),
        color = Color(0xFF140028)
      ) {
        Column(
          modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          // Vector Icon Header (Clean, professional, NO emojis)
          Box(
            modifier = Modifier
              .size(52.dp)
              .clip(CircleShape)
              .background(glowColor.copy(alpha = 0.2f))
              .border(1.5.dp, glowColor, CircleShape),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = icon,
              contentDescription = title,
              tint = glowColor,
              modifier = Modifier.size(26.dp)
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          Text(
            text = title,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Black
          )

          Spacer(modifier = Modifier.height(12.dp))

          // Details list
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFF22033D))
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            details.forEach { line ->
              Text(
                text = line,
                color = Color(0xFFEDE7F6),
                fontSize = 12.sp,
                lineHeight = 16.sp
              )
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          // Action CTA
          Button(
            onClick = onAction,
            modifier = Modifier
              .fillMaxWidth()
              .height(44.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp)
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(
                  Brush.horizontalGradient(listOf(glowColor, Color(0xFF00E5FF)))
                ),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = actionButtonText,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Button(
            onClick = onDismiss,
            modifier = Modifier
              .fillMaxWidth()
              .height(38.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF))
          ) {
            Text("Close", color = Color.White, fontSize = 12.sp)
          }
        }
      }
    }
  }
}
