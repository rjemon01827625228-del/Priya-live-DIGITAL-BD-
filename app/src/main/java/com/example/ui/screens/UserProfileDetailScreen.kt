package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.ui.components.AllCountriesList
import com.example.ui.components.AvatarFrameOverlay
import com.example.ui.components.CountryItem
import com.example.ui.components.CpConnectionDialog
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.ProfileCountryButton
import com.example.ui.components.ProfileGenderButton
import com.example.ui.components.ProfileLevelBadge
import com.example.ui.components.ProfileSvipAndTagsRow
import com.example.ui.components.SvipCrestBadgeIcon
import com.example.ui.components.SvipProfileCardStrip
import com.example.ui.components.rememberImageCropState
import com.example.ui.components.resolveStoreFrame
import com.example.ui.storage.FeedPost
import com.example.ui.storage.LocalFeedStorage
import com.example.ui.storage.PlatformBadge
import com.example.ui.storage.PresetBadgeDrawableImage
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserFullProfile
import com.example.ui.storage.UserProfileStorage
import com.example.ui.util.CropAspectRatio
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserProfileDetailScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
  targetUserId: String? = null,
  allowEdit: Boolean = (targetUserId == null)
) {
  BackHandler(enabled = true) { onBack() }

  val context = LocalContext.current
  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }
  val resolvedUid = remember(targetUserId, activeUserId) {
    targetUserId?.trim()?.takeIf { it.isNotBlank() } ?: activeUserId
  }
  val isSelf = (targetUserId == null || resolvedUid == activeUserId)
  val canEdit = isSelf && allowEdit

  var profile by remember(resolvedUid) {
    mutableStateOf(
      if (targetUserId != null) {
        UserProfileStorage.getProfileForUser(context, resolvedUid)
      } else {
        UserProfileStorage.getProfile(context)
      }
    )
  }

  val refreshProfile = {
    profile = UserProfileStorage.getProfileForUser(context, resolvedUid)
  }

  // Real-time Firebase Firestore observer + local profile signal listener
  val profileSyncSignal by UserProfileStorage.profileUpdateSignal.collectAsState()
  val liveLevel by UserProfileStorage.userLevelFlow.collectAsState()
  val badgesUpdateSignal by UserProfileStorage.badgesUpdateNotifier.collectAsState()
  val followSignal by SocialAgencyStorage.followUpdateSignal.collectAsState()
  val isFollowingTarget = remember(activeUserId, resolvedUid, followSignal) {
    !isSelf && SocialAgencyStorage.isFollowing(context, activeUserId, resolvedUid)
  }

  LaunchedEffect(resolvedUid, profileSyncSignal, liveLevel) {
    refreshProfile()
  }

  LaunchedEffect(resolvedUid) {
    if (!isSelf && activeUserId.isNotBlank() && resolvedUid.isNotBlank()) {
      SocialAgencyStorage.recordProfileVisit(context, activeUserId, resolvedUid)
    }
    SocialAgencyStorage.refreshTargetFollowCountsFromRtdb(context, resolvedUid)
    UserProfileStorage.fetchUserProfileFromFirestore(context, resolvedUid) { fetched ->
      profile = fetched
    }
  }

  DisposableEffect(resolvedUid) {
    val registration = UserProfileStorage.observeUserProfileFromFirestore(context, resolvedUid) { updated ->
      profile = updated
    }
    onDispose {
      registration?.remove()
    }
  }

  // Dynamic social counts (combine live SocialAgencyStorage & synced profile values)
  val hasLiveSocialCounts = SocialAgencyStorage.hasFollowStateChanges(resolvedUid)
  val followCountText = remember(profile, profileSyncSignal, followSignal, hasLiveSocialCounts) {
    val live = SocialAgencyStorage.getFollowingCount(context, resolvedUid)
    val stored = profile.followCount.toIntOrNull() ?: 0
    (if (hasLiveSocialCounts) live else maxOf(live, stored)).toString()
  }
  val followersCountText = remember(profile, profileSyncSignal, followSignal, hasLiveSocialCounts) {
    val live = SocialAgencyStorage.getFollowersCount(context, resolvedUid)
    val stored = profile.followersCount.toIntOrNull() ?: 0
    (if (hasLiveSocialCounts) live else maxOf(live, stored)).toString()
  }
  val friendCountText = remember(profile, profileSyncSignal, followSignal, hasLiveSocialCounts) {
    val live = SocialAgencyStorage.getFriendsCount(context, resolvedUid)
    val stored = profile.friendCount.toIntOrNull() ?: 0
    (if (hasLiveSocialCounts) live else maxOf(live, stored)).toString()
  }
  val visitorsCountText = remember(profile, profileSyncSignal, followSignal) {
    val live = SocialAgencyStorage.getVisitorsCount(context, resolvedUid)
    val stored = profile.visitorsCount.toIntOrNull() ?: 0
    maxOf(live, stored).toString()
  }

  val equippedFrame = remember(profile.userId, profile.equippedFrameId, profileSyncSignal) {
    StoreCenterStorage.getEquippedFrame(context, profile.userId)
      ?: resolveStoreFrame(context, profile.equippedFrameId, null)
  }
  val assignedBadges = remember(profile.userId, badgesUpdateSignal, profileSyncSignal) {
    UserProfileStorage.getAssignedBadges(context, profile.userId)
  }

  var selectedTab by remember { mutableIntStateOf(0) } // 0 = Profile, 1 = Moment
  val userMoments = remember(resolvedUid, LocalFeedStorage.posts.size) {
    LocalFeedStorage.posts.filter { it.authorId == resolvedUid }
  }

  // Dialog states
  var showEditDialog by remember { mutableStateOf(false) }
  var showCpDialog by remember { mutableStateOf(false) }
  var showAgencyDialog by remember { mutableStateOf(false) }
  var showFollowersDialog by remember { mutableStateOf(false) }
  var followersInitialTab by remember { mutableIntStateOf(0) }
  var nestedTargetUserId by remember { mutableStateOf<String?>(null) }
  var selectedBadgeForDetail by remember { mutableStateOf<PlatformBadge?>(null) }

  val copyId = {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Unique User PID", profile.displayUserId)
    clipboard.setPrimaryClip(clip)
    Toast.makeText(context, "PID: ${profile.displayUserId} copied to clipboard!", Toast.LENGTH_SHORT).show()
  }

  val coroutineScope = rememberCoroutineScope()
  val allScreenStates by com.example.ui.loading.PriyaLoadingManager.Global.screenStates.collectAsState()
  val screenLoadState = allScreenStates[com.example.ui.loading.PriyaLoadingScreens.PROFILE_DETAIL]
    ?: com.example.ui.loading.ScreenLoadState()

  fun triggerRefresh(isUserRefresh: Boolean) {
    val started = com.example.ui.loading.PriyaLoadingManager.Global.beginScreenLoad(
      screenKey = com.example.ui.loading.PriyaLoadingScreens.PROFILE_DETAIL,
      hasCachedData = true,
      isRefresh = isUserRefresh
    )
    if (!started) return
    coroutineScope.launch {
      try {
        UserProfileStorage.fetchUserProfileFromFirestore(context, resolvedUid)
        kotlinx.coroutines.delay(250L)
        profile = UserProfileStorage.getProfileForUser(context, resolvedUid)
        com.example.ui.loading.PriyaLoadingManager.Global.completeScreenLoad(
          com.example.ui.loading.PriyaLoadingScreens.PROFILE_DETAIL,
          hasMore = false
        )
      } catch (t: Throwable) {
        com.example.ui.loading.PriyaLoadingManager.Global.failScreenLoad(
          com.example.ui.loading.PriyaLoadingScreens.PROFILE_DETAIL,
          t
        )
      }
    }
  }

  if (showFollowersDialog) {
    FollowersListFullScreen(
      onBack = {
        showFollowersDialog = false
        refreshProfile()
      },
      onOpenUserProfile = { tappedUid ->
        showFollowersDialog = false
        if (tappedUid != resolvedUid) {
          nestedTargetUserId = tappedUid
        }
      },
      initialTab = followersInitialTab,
      targetUserId = resolvedUid,
      onCountsChanged = { refreshProfile() }
    )
    return
  }

  nestedTargetUserId?.let { nestedUid ->
    UserProfileDetailScreen(
      targetUserId = nestedUid,
      allowEdit = false,
      onBack = {
        nestedTargetUserId = null
        refreshProfile()
      }
    )
    return
  }

  val darkBg = Color(0xFF0C0824)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(darkBg)
      .testTag("user_profile_detail_screen")
  ) {
    com.example.ui.components.PriyaPullToRefreshBox(
      isRefreshing = screenLoadState.isRefreshing,
      onRefresh = { triggerRefresh(isUserRefresh = true) },
      modifier = Modifier.fillMaxSize()
    ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .navigationBarsPadding(),
      contentPadding = PaddingValues(bottom = 48.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      screenLoadState.error?.let { loadErr ->
        item {
          com.example.ui.components.PriyaLoadErrorBanner(
            error = loadErr,
            onRetry = { triggerRefresh(isUserRefresh = true) }
          )
        }
      }
      // 1. COVER HEADER + CENTERED OVERLAPPING CIRCULAR AVATAR
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(285.dp) // 220dp cover + 65dp avatar overhang
        ) {
          // Cover Image (220.dp)
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp)
              .background(
                Brush.verticalGradient(
                  listOf(Color(0xFF281259), Color(0xFF140A36), darkBg)
                )
              )
          ) {
            if (!profile.backgroundImageUri.isNullOrBlank()) {
              AsyncImage(
                model = profile.backgroundImageUri,
                contentDescription = "Profile Cover",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
            } else {
              Image(
                painter = painterResource(id = R.drawable.img_login_bg_girls),
                contentDescription = "Profile Cover",
                modifier = Modifier
                  .fillMaxSize()
                  .alpha(0.65f),
                contentScale = ContentScale.Crop
              )
            }

            // Soft bottom fade into #0C0824
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .align(Alignment.BottomCenter)
                .background(
                  Brush.verticalGradient(
                    listOf(Color.Transparent, darkBg)
                  )
                )
            )

            // Top-left Back Button
            Box(
              modifier = Modifier
                .statusBarsPadding()
                .padding(start = 16.dp, top = 12.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0x88000000))
                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                .clickable(onClick = onBack)
                .testTag("profile_detail_back_button"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
              )
            }
          }

          // Centered Overlapping Avatar + Unclipped Outer Frame Layer
          Box(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .then(
                if (canEdit) Modifier.clickable { showEditDialog = true }
                else Modifier
              )
              .testTag("profile_detail_avatar_container"),
            contentAlignment = Alignment.Center
          ) {
            AvatarFrameOverlay(
              size = 112.dp,
              frame = equippedFrame,
              frameId = equippedFrame?.id ?: profile.equippedFrameId,
              profileImageUri = profile.profileImageUri,
              avatarRes = if (profile.gender.equals("Female", ignoreCase = true)) {
                R.drawable.img_streamer_girl
              } else {
                R.drawable.img_profile_max
              },
              showDefaultBorder = true,
              defaultBorderColor = darkBg,
              defaultBorderWidth = 3.dp
            )
          }
        }
      }

      // 2. USERNAME (+ PENCIL EDIT ICON ONLY WHEN OPENED FROM OWN PROFILE TAB) & RID
      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
          ) {
            Text(
              text = profile.username.uppercase(),
              color = Color.White,
              fontSize = 22.sp,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 0.5.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            if (canEdit) {
              Spacer(modifier = Modifier.width(8.dp))
              Box(
                modifier = Modifier
                  .size(28.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF1E1348))
                  .border(1.dp, Color(0xFF38BDF8), CircleShape)
                  .clickable { showEditDialog = true }
                  .testTag("profile_detail_edit_pencil_button"),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = Icons.Filled.Edit,
                  contentDescription = "Edit Profile",
                  tint = Color(0xFF38BDF8),
                  modifier = Modifier.size(15.dp)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(4.dp))

          // PID Row with Copy button (Golden ID highlighted when active)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .then(
                if (profile.isGoldenId) {
                  Modifier
                    .background(Color(0xFF2B1C02))
                    .border(1.dp, Color(0xFFFFD700), RoundedCornerShape(10.dp))
                } else Modifier
              )
              .clickable(onClick = copyId)
              .padding(horizontal = 10.dp, vertical = 3.dp)
              .testTag("profile_detail_rid_row")
          ) {
            if (profile.isGoldenId) {
              Text(text = "👑 ", fontSize = 13.sp)
            }
            Text(
              text = "PID: ${profile.displayUserId}",
              color = if (profile.isGoldenId) Color(0xFFFFD700) else Color(0xFFD1D5DB),
              fontSize = 14.sp,
              fontWeight = if (profile.isGoldenId) FontWeight.Black else FontWeight.SemiBold,
              letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
              imageVector = Icons.Filled.ContentCopy,
              contentDescription = "Copy PID",
              tint = if (profile.isGoldenId) Color(0xFFFFD700) else Color(0xFF9CA3AF),
              modifier = Modifier.size(14.dp)
            )
          }

          Spacer(modifier = Modifier.height(10.dp))

          // 3. BADGES ROW (Unified Level + Gender + Country exact buttons)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("profile_detail_badges_row")
          ) {
            ProfileLevelBadge(
              level = profile.userLevel,
              height = 26.dp
            )
            ProfileGenderButton(
              gender = profile.gender,
              size = 26.dp
            )
            ProfileCountryButton(
              country = profile.country,
              flagEmoji = profile.countryFlag,
              height = 26.dp
            )
          }

          if ((profile.vipLevel in 1..10 && profile.isVipEnabled && !profile.isVipHidden) || assignedBadges.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
              SvipCrestBadgeIcon(
                userId = profile.userId,
                profile = profile,
                size = 26.dp
              )
              ProfileSvipAndTagsRow(
                vipLevel = profile.vipLevel,
                isVipEnabled = profile.isVipEnabled,
                isVipHidden = profile.isVipHidden,
                assignedBadges = assignedBadges,
                onBadgeClick = { badge -> selectedBadgeForDetail = badge }
              )
            }
          }

          if (profile.vipLevel in 1..10 && profile.isVipEnabled && !profile.isVipHidden) {
            SvipProfileCardStrip(
              userId = profile.userId,
              profile = profile,
              modifier = Modifier.padding(top = 10.dp)
            )
          }

          if (profile.bio.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = profile.bio,
              color = Color(0xFFB8B5D1),
              fontSize = 12.sp,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 12.dp)
            )
          }

          if (!isSelf) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(
                  if (isFollowingTarget) {
                    Brush.horizontalGradient(listOf(Color(0xFF059669), Color(0xFF10B981)))
                  } else {
                    Brush.horizontalGradient(listOf(Color(0xFFFF007F), Color(0xFF8A1DFF)))
                  }
                )
                .border(
                  1.dp,
                  if (isFollowingTarget) Color(0xFF6EE7B7) else Color(0xFFFF79C6),
                  RoundedCornerShape(999.dp)
                )
                .clickable {
                  if (isFollowingTarget) {
                    SocialAgencyStorage.unfollowUser(context, activeUserId, resolvedUid)
                    Toast.makeText(context, "Unfollowed ${profile.username}", Toast.LENGTH_SHORT).show()
                  } else {
                    SocialAgencyStorage.followUser(context, activeUserId, resolvedUid)
                    Toast.makeText(context, "Followed ${profile.username}!", Toast.LENGTH_SHORT).show()
                  }
                }
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .testTag("profile_detail_follow_btn"),
              contentAlignment = Alignment.Center
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Icon(
                  imageVector = if (isFollowingTarget) Icons.Filled.Check else Icons.Filled.Add,
                  contentDescription = if (isFollowingTarget) "Following" else "Follow",
                  tint = Color.White,
                  modifier = Modifier.size(16.dp)
                )
                Text(
                  text = if (isFollowingTarget) "Following" else "Follow",
                  color = Color.White,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }
      }

      // 4. EXACT 4 GLOSSY NEON STAT BUTTONS (Friend, Follow, Followers, Visitors)
      item {
        Spacer(modifier = Modifier.height(16.dp))
        NeonProfileStatsRow(
          friendCount = friendCountText,
          followCount = followCountText,
          followersCount = followersCountText,
          visitorsCount = visitorsCountText,
          onTabClick = { tabIndex ->
            followersInitialTab = tabIndex
            showFollowersDialog = true
          },
          modifier = Modifier.padding(horizontal = 12.dp)
        )
      }

      // 5. ACTION TABS ROW (Profile & Moment)
      item {
        Spacer(modifier = Modifier.height(18.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
          horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
          // Tab 1: Profile (Lime gradient + Red text with dark shadow)
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .alpha(if (selectedTab == 0) 1f else 0.72f)
              .shadow(
                elevation = if (selectedTab == 0) 10.dp else 2.dp,
                shape = RoundedCornerShape(14.dp),
                spotColor = Color(0xFF84CC16)
              )
              .background(
                Brush.verticalGradient(
                  listOf(Color(0xFFD9F99D), Color(0xFF84CC16), Color(0xFF65A30D))
                )
              )
              .border(
                width = if (selectedTab == 0) 2.dp else 1.dp,
                color = Color(0xFFBEF264),
                shape = RoundedCornerShape(14.dp)
              )
              .clickable { selectedTab = 0 }
              .padding(vertical = 12.dp)
              .testTag("profile_tab_button"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "Profile",
              style = TextStyle(
                color = Color(0xFFEF4444),
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                shadow = Shadow(
                  color = Color(0xFF7F1D1D),
                  offset = Offset(1.5f, 1.5f),
                  blurRadius = 2.5f
                )
              )
            )
          }

          // Tab 2: Moment (Cyan gradient + Deep Cyan text)
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .alpha(if (selectedTab == 1) 1f else 0.72f)
              .shadow(
                elevation = if (selectedTab == 1) 10.dp else 2.dp,
                shape = RoundedCornerShape(14.dp),
                spotColor = Color(0xFF06B6D4)
              )
              .background(
                Brush.verticalGradient(
                  listOf(Color(0xFF67E8F9), Color(0xFF06B6D4))
                )
              )
              .border(
                width = if (selectedTab == 1) 2.dp else 1.dp,
                color = Color(0xFFA5F3FC),
                shape = RoundedCornerShape(14.dp)
              )
              .clickable { selectedTab = 1 }
              .padding(vertical = 12.dp)
              .testTag("moment_tab_button"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "Moment",
              color = Color(0xFF083344),
              fontSize = 18.sp,
              fontWeight = FontWeight.Black
            )
          }
        }
      }

      // 6. TAB BODY CONTENT
      if (selectedTab == 0) {
        item {
          Spacer(modifier = Modifier.height(18.dp))
          CpLuxuryBannerCard(
            profile = profile,
            onBannerClick = {
              if (canEdit || profile.isCpConnected) {
                showCpDialog = true
              } else {
                Toast.makeText(context, "${profile.username}'s CP Space", Toast.LENGTH_SHORT).show()
              }
            }
          )
        }

        if (profile.isAgencyJoined || profile.isAgencyOwner || !profile.agencyName.isNullOrBlank()) {
          item {
            Spacer(modifier = Modifier.height(14.dp))
            AgencyAffiliationStrip(
              profile = profile,
              canEdit = canEdit,
              onClick = { if (canEdit) showAgencyDialog = true }
            )
          }
        }
      } else {
        if (userMoments.isEmpty()) {
          item {
            Spacer(modifier = Modifier.height(22.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF171136))
                .border(1.dp, Color(0xFF4338CA), RoundedCornerShape(18.dp))
                .padding(vertical = 36.dp, horizontal = 20.dp),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Filled.Image,
                  contentDescription = null,
                  tint = Color(0xFF67E8F9),
                  modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = "No Moments Yet",
                  color = Color.White,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "${profile.username} hasn't shared any moments yet.",
                  color = Color(0xFF9CA3AF),
                  fontSize = 12.sp,
                  textAlign = TextAlign.Center
                )
              }
            }
          }
        } else {
          items(userMoments, key = { it.postId }) { post ->
            Spacer(modifier = Modifier.height(14.dp))
            DetailMomentPostCard(
              post = post,
              activeUserId = activeUserId,
              onToggleLike = { LocalFeedStorage.toggleLikePost(post.postId, activeUserId) }
            )
          }
        }
      }
    }
    }
  }

  // ---------------------------------------------------------------------------
  // INTERACTIVE DIALOGS (Edit only accessible when opened from own Profile tab)
  // ---------------------------------------------------------------------------
  if (showEditDialog && canEdit) {
    EditProfileFullDialog(
      profile = profile,
      onDismiss = { showEditDialog = false },
      onSave = { updatedUsername, updatedGender, updatedAge, updatedCountry, updatedFlag, updatedBio, profileUri, bgUri ->
        UserProfileStorage.updateBasicInfo(
          context = context,
          username = updatedUsername,
          gender = updatedGender,
          age = updatedAge,
          country = updatedCountry,
          countryFlag = updatedFlag,
          bio = updatedBio
        )
        if (profileUri != null) {
          UserProfileStorage.updateProfileImage(context, profileUri)
        }
        if (bgUri != null) {
          UserProfileStorage.updateBackgroundImage(context, bgUri)
        }
        refreshProfile()
        showEditDialog = false
        Toast.makeText(context, "Profile updated and synced!", Toast.LENGTH_SHORT).show()
      }
    )
  }

  if (showCpDialog) {
    if (profile.isCpConnected) {
      CpConnectedDetailsDialog(
        profile = profile,
        onDismiss = { showCpDialog = false },
        onDisconnect = {
          if (canEdit) {
            UserProfileStorage.disconnectCp(context, profile.userId)
            refreshProfile()
            showCpDialog = false
            Toast.makeText(context, "CP Connection unlinked.", Toast.LENGTH_SHORT).show()
          }
        }
      )
    } else if (canEdit) {
      CpConnectionDialog(
        currentUserId = profile.userId,
        onDismiss = { showCpDialog = false },
        onInviteSent = {
          refreshProfile()
          showCpDialog = false
        }
      )
    }
  }

  if (showAgencyDialog && canEdit) {
    AgencyManageDialog(
      profile = profile,
      onDismiss = { showAgencyDialog = false },
      onUpdateAgency = { isJoined, isOwner, name, logoUri, level ->
        UserProfileStorage.updateAgency(context, isJoined, isOwner, name, logoUri, level)
        refreshProfile()
        showAgencyDialog = false
        Toast.makeText(context, "Agency details updated!", Toast.LENGTH_SHORT).show()
      }
    )
  }

  selectedBadgeForDetail?.let { detailBadge ->
    BadgeDetailDialog(
      badge = detailBadge,
      onDismiss = { selectedBadgeForDetail = null }
    )
  }

}

@Composable
private fun ProfileHtmlStatCard(
  icon: ImageVector,
  count: String,
  label: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(Color(0xB3171136))
      .border(1.dp, Color(0xFF4338CA), RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 10.dp, horizontal = 4.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color(0xFFA5B4FC),
          modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = count,
          color = Color.White,
          fontSize = 15.sp,
          fontWeight = FontWeight.Bold
        )
      }
      Spacer(modifier = Modifier.height(3.dp))
      Text(
        text = label,
        color = Color(0xFFCBD5E1),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        maxLines = 1
      )
    }
  }
}

@Composable
private fun CpLuxuryBannerCard(
  profile: UserFullProfile,
  onBannerClick: () -> Unit
) {
  BoxWithConstraints(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp)
      .aspectRatio(360f / 212f)
      .clickable(onClick = onBannerClick)
      .testTag("cp_luxury_banner_card")
  ) {
    val circleDiameter = maxWidth * (94f / 360f)
    val circleRadius = circleDiameter / 2f
    val leftCenterX = maxWidth * (89f / 360f)
    val rightCenterX = maxWidth * (269f / 360f)
    val centerY = maxHeight * (89f / 212f)

    // Left Avatar tucked cleanly inside the left golden ring opening
    Box(
      modifier = Modifier
        .offset(x = leftCenterX - circleRadius, y = centerY - circleRadius)
        .size(circleDiameter)
        .clip(CircleShape)
        .background(Color(0xFF1A1142))
        .testTag("cp_box_user_avatar"),
      contentAlignment = Alignment.Center
    ) {
      if (!profile.profileImageUri.isNullOrBlank()) {
        AsyncImage(
          model = profile.profileImageUri,
          contentDescription = profile.username,
          modifier = Modifier.fillMaxSize().clip(CircleShape),
          contentScale = ContentScale.Crop
        )
      } else {
        Image(
          painter = painterResource(
            id = if (profile.gender.equals("Female", ignoreCase = true)) {
              R.drawable.img_streamer_girl
            } else {
              R.drawable.img_profile_max
            }
          ),
          contentDescription = profile.username,
          modifier = Modifier.fillMaxSize().clip(CircleShape),
          contentScale = ContentScale.Crop
        )
      }
    }

    // Right Partner Slot (+ Add Icon or Partner Avatar) inside the right golden ring opening
    Box(
      modifier = Modifier
        .offset(x = rightCenterX - circleRadius, y = centerY - circleRadius)
        .size(circleDiameter)
        .clip(CircleShape)
        .background(Color(0xFF231347))
        .testTag("cp_box_partner_slot"),
      contentAlignment = Alignment.Center
    ) {
      if (profile.isCpConnected && !profile.cpPartnerAvatarUri.isNullOrBlank()) {
        AsyncImage(
          model = profile.cpPartnerAvatarUri,
          contentDescription = profile.cpPartnerName ?: "CP Partner",
          modifier = Modifier.fillMaxSize().clip(CircleShape),
          contentScale = ContentScale.Crop
        )
      } else if (profile.isCpConnected) {
        Image(
          painter = painterResource(id = R.drawable.img_guitarist),
          contentDescription = profile.cpPartnerName ?: "CP Partner",
          modifier = Modifier.fillMaxSize().clip(CircleShape),
          contentScale = ContentScale.Crop
        )
      } else {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = "Add CP Partner",
          tint = Color(0xFF38BDF8),
          modifier = Modifier.size(circleDiameter * 0.45f)
        )
      }
    }

    // Authentic animated golden CP Couple Box artwork layered cleanly at natural 360:212 aspect ratio
    com.example.ui.components.AssetWebpImage(
      assetPath = "cp/cp_couple_box.webp",
      contentDescription = "CP Couple Box",
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.FillBounds
    )
  }
}

@Composable
private fun AgencyAffiliationStrip(
  profile: UserFullProfile,
  canEdit: Boolean,
  onClick: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(Color(0xFF171136))
      .border(1.dp, Color(0xFF4338CA), RoundedCornerShape(16.dp))
      .clickable(enabled = canEdit, onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(36.dp)
        .clip(CircleShape)
        .background(Color(0xFF28195A)),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.Filled.Shield,
        contentDescription = null,
        tint = Color(0xFFFFD700),
        modifier = Modifier.size(18.dp)
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = profile.agencyName?.takeIf { it.isNotBlank() } ?: "Official Agency",
        color = Color.White,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = if (profile.isAgencyOwner) "Agency Owner" else profile.agencyLevel.ifBlank { "Member" },
        color = Color(0xFF67E8F9),
        fontSize = 11.sp
      )
    }
  }
}

@Composable
private fun DetailMomentPostCard(
  post: FeedPost,
  activeUserId: String,
  onToggleLike: () -> Unit
) {
  val dateStr = remember(post.timestamp) {
    SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()).format(Date(post.timestamp))
  }
  val isLiked = post.likedUsers[activeUserId] == true

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp)
      .clip(RoundedCornerShape(18.dp))
      .background(Color(0xFF171136))
      .border(1.dp, Color(0xFF4338CA), RoundedCornerShape(18.dp))
      .padding(14.dp)
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (!post.authorAvatarUri.isNullOrBlank()) {
        AsyncImage(
          model = post.authorAvatarUri,
          contentDescription = post.authorName,
          modifier = Modifier.size(36.dp).clip(CircleShape),
          contentScale = ContentScale.Crop
        )
      } else {
        Image(
          painter = painterResource(id = R.drawable.img_profile_max),
          contentDescription = post.authorName,
          modifier = Modifier.size(36.dp).clip(CircleShape),
          contentScale = ContentScale.Crop
        )
      }
      Spacer(modifier = Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(post.authorName, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(dateStr, color = Color(0xFF9CA3AF), fontSize = 11.sp)
      }
    }

    if (post.caption.isNotBlank()) {
      Spacer(modifier = Modifier.height(10.dp))
      Text(post.caption, color = Color(0xFFE5E7EB), fontSize = 13.sp, lineHeight = 18.sp)
    }

    if (!post.mediaUri.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(10.dp))
      AsyncImage(
        model = post.mediaUri,
        contentDescription = "Moment Media",
        modifier = Modifier
          .fillMaxWidth()
          .height(190.dp)
          .clip(RoundedCornerShape(12.dp)),
        contentScale = ContentScale.Crop
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onToggleLike)
        .padding(vertical = 4.dp, horizontal = 6.dp)
    ) {
      Icon(
        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
        contentDescription = "Like",
        tint = if (isLiked) Color(0xFFEC4899) else Color(0xFF9CA3AF),
        modifier = Modifier.size(16.dp)
      )
      Spacer(modifier = Modifier.width(5.dp))
      Text(
        text = "${post.likeCount}",
        color = Color(0xFFCBD5E1),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold
      )
    }
  }
}

// Shared Level, Gender, and Country badges live in ProfileBadgesRow.kt

// -----------------------------------------------------------------------------
// PROFILE BADGE EMBLEM (Authentic, compact badge matching reference dimensions)
// -----------------------------------------------------------------------------

@Composable
fun ProfileBadgeEmblem(
  badge: PlatformBadge,
  modifier: Modifier = Modifier,
  onClick: () -> Unit = {}
) {
  val badgeGlow = remember(badge.glowColorHex) {
    try {
      Color(android.graphics.Color.parseColor(badge.glowColorHex))
    } catch (_: Exception) {
      Color(0xFFFFD700)
    }
  }

  val isPresetArtwork = badge.iconUrl.isNullOrBlank() && badge.drawableRes != null
  Box(
    modifier = modifier
      .size(
        width = if (isPresetArtwork) 64.dp else 46.dp,
        height = if (isPresetArtwork) 36.dp else 48.dp
      )
      .clickable(onClick = onClick)
      .testTag("badge_emblem_${badge.id}"),
    contentAlignment = Alignment.Center
  ) {
    if (!badge.iconUrl.isNullOrBlank()) {
      AsyncImage(
        model = badge.iconUrl,
        contentDescription = badge.title,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit
      )
    } else if (badge.drawableRes != null) {
      // Authentic high-resolution badge matching reference image (e.g. MANAGER crest)
      PresetBadgeDrawableImage(
        drawableRes = badge.drawableRes,
        contentDescription = badge.title,
        modifier = Modifier.fillMaxSize(),
        contentScale = ContentScale.Fit
      )
    } else {
      // Dynamic vector crest badge with wings, crown, shield & ribbon
      DynamicVectorBadgeEmblem(
        badge = badge,
        glowColor = badgeGlow
      )
    }
  }
}

@Composable
private fun DynamicVectorBadgeEmblem(
  badge: PlatformBadge,
  glowColor: Color,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height

      // Wing Left
      val leftWing = Path().apply {
        moveTo(w * 0.35f, h * 0.35f)
        cubicTo(w * 0.05f, h * 0.20f, w * 0.0f, h * 0.45f, w * 0.30f, h * 0.65f)
        close()
      }
      drawPath(
        path = leftWing,
        brush = Brush.linearGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF8F00)))
      )

      // Wing Right
      val rightWing = Path().apply {
        moveTo(w * 0.65f, h * 0.35f)
        cubicTo(w * 0.95f, h * 0.20f, w * 1.0f, h * 0.45f, w * 0.70f, h * 0.65f)
        close()
      }
      drawPath(
        path = rightWing,
        brush = Brush.linearGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF8F00)))
      )

      // Center Shield / Crest
      val shield = Path().apply {
        moveTo(w * 0.28f, h * 0.22f)
        lineTo(w * 0.72f, h * 0.22f)
        lineTo(w * 0.72f, h * 0.58f)
        cubicTo(w * 0.72f, h * 0.76f, w * 0.50f, h * 0.86f, w * 0.50f, h * 0.86f)
        cubicTo(w * 0.50f, h * 0.86f, w * 0.28f, h * 0.76f, w * 0.28f, h * 0.58f)
        close()
      }
      drawPath(
        path = shield,
        brush = Brush.verticalGradient(listOf(Color(0xFF0D47A1), Color(0xFF001970)))
      )
      drawPath(
        path = shield,
        color = glowColor,
        style = Stroke(width = 1.8f)
      )

      // Top Crown
      val crown = Path().apply {
        moveTo(w * 0.36f, h * 0.22f)
        lineTo(w * 0.30f, h * 0.12f)
        lineTo(w * 0.43f, h * 0.16f)
        lineTo(w * 0.50f, h * 0.08f)
        lineTo(w * 0.57f, h * 0.16f)
        lineTo(w * 0.70f, h * 0.12f)
        lineTo(w * 0.64f, h * 0.22f)
        close()
      }
      drawPath(
        path = crown,
        brush = Brush.verticalGradient(listOf(Color(0xFFFFEE58), Color(0xFFFF8F00)))
      )

      // Bottom Ribbon Banner
      val ribbon = Path().apply {
        moveTo(w * 0.18f, h * 0.70f)
        lineTo(w * 0.82f, h * 0.70f)
        lineTo(w * 0.78f, h * 0.88f)
        lineTo(w * 0.50f, h * 0.85f)
        lineTo(w * 0.22f, h * 0.88f)
        close()
      }
      drawPath(
        path = ribbon,
        brush = Brush.verticalGradient(listOf(Color(0xFF0F1B40), Color(0xFF050B20)))
      )
      drawPath(
        path = ribbon,
        color = Color(0xFFFFD54F),
        style = Stroke(width = 1.5f)
      )
    }

    // Centered emoji / icon on shield
    Text(
      text = badge.iconEmoji,
      fontSize = 13.sp,
      modifier = Modifier
        .align(Alignment.Center)
        .offset(y = (-4).dp)
    )

    // Ribbon text at bottom
    Text(
      text = badge.title.split(" ").last().uppercase().take(7),
      color = Color(0xFFFFD54F),
      fontSize = 6.5.sp,
      fontWeight = FontWeight.Black,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .offset(y = (-4).dp)
    )
  }
}

// -----------------------------------------------------------------------------
// EDIT PROFILE FULL DIALOG (Gallery photo pickers, name, gender, age, country)
// -----------------------------------------------------------------------------

@Composable
private fun EditProfileFullDialog(
  profile: UserFullProfile,
  onDismiss: () -> Unit,
  onSave: (
    username: String,
    gender: String,
    age: Int,
    country: String,
    flag: String,
    bio: String,
    profileUri: String?,
    bgUri: String?
  ) -> Unit
) {
  var name by remember { mutableStateOf(profile.username) }
  var gender by remember { mutableStateOf(profile.gender) }
  var ageText by remember { mutableStateOf(profile.age.toString()) }
  var selectedCountry by remember { mutableStateOf(profile.country) }
  var selectedFlag by remember { mutableStateOf(profile.countryFlag) }
  var bio by remember { mutableStateOf(profile.bio) }

  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  var isSaving by remember { mutableStateOf(false) }
  var pickedProfileUri by remember { mutableStateOf<Uri?>(null) }
  var pickedBgUri by remember { mutableStateOf<Uri?>(null) }
  val cropState = rememberImageCropState()

  // Photo Pickers using Android standard zero-permission Photo Picker with zoom & crop
  val profilePhotoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      cropState.launchCrop(
        uri = uri,
        aspectRatio = CropAspectRatio.SQUARE,
        isCircleOverlay = true,
        cropTitle = "Crop Profile Avatar"
      ) { croppedUri ->
        pickedProfileUri = croppedUri
      }
    }
  }

  val backgroundPhotoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      cropState.launchCrop(
        uri = uri,
        aspectRatio = CropAspectRatio.WALLPAPER_9_16,
        isCircleOverlay = false,
        cropTitle = "Crop Profile Background"
      ) { croppedUri ->
        pickedBgUri = croppedUri
      }
    }
  }

  // Country Selection state
  var showCountryPicker by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false)
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.94f)
        .clip(RoundedCornerShape(24.dp))
        .border(
          width = 1.8.dp,
          brush = Brush.horizontalGradient(
            listOf(Color(0xFF00E5FF), Color(0xFFFF007F), Color(0xFF7C4DFF))
          ),
          shape = RoundedCornerShape(24.dp)
        ),
      color = Color(0xFF140028)
    ) {
      LazyColumn(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = "EDIT PROFILE (প্রোফাইল এডিট)",
              color = Color.White,
              fontSize = 16.sp,
              fontWeight = FontWeight.Black
            )
            IconButton(onClick = onDismiss) {
              Icon(imageVector = Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
            }
          }
        }

        // 1. Photos Section: Profile Avatar & Background Cover from Gallery
        item {
          Text(
            text = "Photos from Phone Gallery (গ্যালারি থেকে ছবি)",
            color = Color(0xFF00E5FF),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
          )

          Spacer(modifier = Modifier.height(6.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            // Pick Profile Photo Button
            Button(
              onClick = {
                profilePhotoPicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier.weight(1f),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26004C)),
              border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF)),
              shape = RoundedCornerShape(12.dp)
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Filled.AddAPhoto,
                  contentDescription = null,
                  tint = Color(0xFF00E5FF),
                  modifier = Modifier.size(20.dp)
                )
                Text(
                  text = if (pickedProfileUri != null) "✓ Profile Set" else "Change Profile",
                  fontSize = 11.sp,
                  color = Color.White
                )
              }
            }

            // Pick Background Banner Button
            Button(
              onClick = {
                backgroundPhotoPicker.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier.weight(1f),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF26004C)),
              border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF007F)),
              shape = RoundedCornerShape(12.dp)
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Filled.Image,
                  contentDescription = null,
                  tint = Color(0xFFFF007F),
                  modifier = Modifier.size(20.dp)
                )
                Text(
                  text = if (pickedBgUri != null) "✓ Banner Set" else "Change Banner",
                  fontSize = 11.sp,
                  color = Color.White
                )
              }
            }
          }
        }

        // 2. Display Name (Max 20 Unicode characters with real-time counter)
        item {
          val currentCodePoints = remember(name) {
            if (name.isEmpty()) 0 else name.codePointCount(0, name.length)
          }
          var nameLimitWarning by remember { mutableStateOf(false) }

          OutlinedTextField(
            value = name,
            onValueChange = { input ->
              val count = if (input.isEmpty()) 0 else input.codePointCount(0, input.length)
              if (count <= 20) {
                name = input
                nameLimitWarning = false
              } else {
                nameLimitWarning = true
                val endOffset = input.offsetByCodePoints(0, 20)
                name = input.substring(0, endOffset)
              }
            },
            label = { Text("Display Name (নাম - সর্বোচ্চ ২০ অক্ষর)", color = Color(0xFFCE93D8)) },
            supportingText = {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                if (nameLimitWarning || currentCodePoints >= 20) {
                  Text(
                    text = "সর্বোচ্চ ২০ ক্যারেক্টার অনুমোদিত (Max 20 chars)",
                    color = Color(0xFFFF5252),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                  )
                } else {
                  Spacer(modifier = Modifier.weight(1f))
                }
                Text(
                  text = "$currentCodePoints/20",
                  color = if (currentCodePoints >= 20) Color(0xFFFF5252) else Color(0xFF00E5FF),
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
              focusedBorderColor = if (currentCodePoints >= 20) Color(0xFFFF5252) else Color(0xFF00E5FF),
              unfocusedBorderColor = Color(0xFF7C4DFF)
            )
          )
        }

        // 3. Gender (ছেলে/মেয়ে) Selector
        item {
          Text(
            text = "Gender (জেন্ডার নির্বাচন)",
            color = Color(0xFFCE93D8),
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth()
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            val isMale = gender == "Male"
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isMale) Color(0xFF0091EA) else Color(0xFF22003B))
                .border(1.dp, if (isMale) Color(0xFF80D8FF) else Color(0x55FFFFFF), RoundedCornerShape(12.dp))
                .clickable { gender = "Male" }
                .padding(vertical = 10.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "♂ Male (ছেলে)",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
              )
            }

            val isFemale = gender == "Female"
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isFemale) Color(0xFFD81B60) else Color(0xFF22003B))
                .border(1.dp, if (isFemale) Color(0xFFFF80AB) else Color(0x55FFFFFF), RoundedCornerShape(12.dp))
                .clickable { gender = "Female" }
                .padding(vertical = 10.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "♀ Female (মেয়ে)",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
              )
            }
          }
        }

        // 4. Age Input
        item {
          OutlinedTextField(
            value = ageText,
            onValueChange = { if (it.all { char -> char.isDigit() } && it.length <= 2) ageText = it },
            label = { Text("Age (বয়স)", color = Color(0xFFCE93D8)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
              focusedBorderColor = Color(0xFF00E5FF),
              unfocusedBorderColor = Color(0xFF7C4DFF)
            )
          )
        }

        // 5. Country Selector
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFF22003B))
              .border(1.dp, Color(0xFF7C4DFF), RoundedCornerShape(12.dp))
              .clickable { showCountryPicker = !showCountryPicker }
              .padding(14.dp)
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = selectedFlag, fontSize = 22.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Country: $selectedCountry",
                  color = Color.White,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Bold
                )
              }
              Text(text = "Change ▼", color = Color(0xFF00E5FF), fontSize = 11.sp)
            }
          }

          AnimatedVisibility(visible = showCountryPicker) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1B0033))
                .padding(6.dp)
            ) {
              LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(AllCountriesList.filter { it.code != "ALL" }) { c ->
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable {
                        selectedCountry = c.name
                        selectedFlag = c.flagEmoji
                        showCountryPicker = false
                      }
                      .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(text = c.flagEmoji, fontSize = 18.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = c.name, color = Color.White, fontSize = 12.5.sp)
                  }
                }
              }
            }
          }
        }

        // 6. Non-Editable Permanent Unique ID Notice
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Color(0xFF0D001C))
              .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(12.dp))
              .padding(10.dp)
          ) {
            Column {
              Text(
                text = "Display PID: ${profile.displayUserId}${if (profile.isGoldenId) " 👑 GOLDEN ID" else ""} (UID: ${profile.userId})",
                color = Color(0xFFFFD700),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
              )
              Text(
                text = "ইউনিক পিআইডি (PID) স্বয়ংক্রিয়ভাবে সংরক্ষিত এবং পরিবর্তনযোগ্য নয়।",
                color = Color(0xFFB39DDB),
                fontSize = 9.5.sp
              )
            }
          }
        }

        // 7. Save CTA Button
        item {
          Spacer(modifier = Modifier.height(8.dp))
          Button(
            enabled = !isSaving,
            onClick = {
              val finalAge = ageText.toIntOrNull() ?: 18
              coroutineScope.launch {
                isSaving = true
                try {
                  val uploadUid = com.example.firebase.FirebaseServiceBridge.resolveUploadScopeUid(context)
                  val resolvedProfile = pickedProfileUri?.let { uri ->
                    com.example.firebase.FirebaseServiceBridge.uploadImageWithCompactFallback(
                      context = context,
                      sourceUri = uri,
                      storagePath = "avatars/$uploadUid/${profile.userId}_${System.currentTimeMillis()}.jpg",
                      maxDim = 320
                    )
                  }
                  val resolvedBg = pickedBgUri?.let { uri ->
                    com.example.firebase.FirebaseServiceBridge.uploadImageWithCompactFallback(
                      context = context,
                      sourceUri = uri,
                      storagePath = "covers/$uploadUid/${profile.userId}_${System.currentTimeMillis()}.jpg",
                      maxDim = 360
                    )
                  }
                  onSave(
                    name.ifBlank { "MR MAX" },
                    gender,
                    finalAge,
                    selectedCountry,
                    selectedFlag,
                    bio,
                    resolvedProfile,
                    resolvedBg
                  )
                } finally {
                  isSaving = false
                }
              }
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp)
          ) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(
                  Brush.horizontalGradient(
                    listOf(Color(0xFFFF007F), Color(0xFF00E5FF))
                  )
                ),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "SAVE PERMANENTLY (সেভ করুন)",
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Black
              )
            }
          }
        }
      }
    }
  }

  if (cropState.isVisible) {
    cropState.pendingUri?.let { uri ->
      ImageCropDialog(
        sourceUri = uri,
        initialAspectRatio = cropState.currentAspectRatio,
        isCircleOverlay = cropState.isCircleGuide,
        title = cropState.title,
        onDismiss = { cropState.dismiss() },
        onCropSuccess = { croppedUri ->
          val cb = cropState.onCroppedCallback
          cropState.dismiss()
          cb?.invoke(croppedUri)
        }
      )
    }
  }
}

// -----------------------------------------------------------------------------
// CP CONNECTED DETAILS DIALOG
// -----------------------------------------------------------------------------

@Composable
private fun CpConnectedDetailsDialog(
  profile: UserFullProfile,
  onDismiss: () -> Unit,
  onDisconnect: () -> Unit
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .border(1.5.dp, Color(0xFFFF4081), RoundedCornerShape(22.dp)),
      color = Color(0xFF1D002C)
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "CP COUPLE SPACE 💖",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black
          )
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.7f))
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
              modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .border(2.dp, Color(0xFFFFD700), CircleShape)
            ) {
              if (!profile.profileImageUri.isNullOrBlank()) {
                AsyncImage(
                  model = profile.profileImageUri,
                  contentDescription = "You",
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
              } else {
                Image(
                  painter = painterResource(id = R.drawable.img_profile_max),
                  contentDescription = "You",
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
              }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("You", color = Color(0xFFDFC288), fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }

          Icon(
            imageVector = Icons.Filled.Favorite,
            contentDescription = "Connected",
            tint = Color(0xFFFF4081),
            modifier = Modifier.size(28.dp)
          )

          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
              modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .border(2.dp, Color(0xFFFFD700), CircleShape)
            ) {
              if (!profile.cpPartnerAvatarUri.isNullOrBlank()) {
                AsyncImage(
                  model = profile.cpPartnerAvatarUri,
                  contentDescription = "Partner",
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
              } else {
                Image(
                  painter = painterResource(id = R.drawable.img_streamer_girl),
                  contentDescription = "Partner",
                  modifier = Modifier.fillMaxSize(),
                  contentScale = ContentScale.Crop
                )
              }
            }
            Spacer(modifier = Modifier.height(4.dp))
            val partnerName = profile.cpPartnerName?.takeIf { it.isNotBlank() } ?: "Partner"
            Text(partnerName.take(10), color = Color(0xFFDFC288), fontSize = 11.sp, fontWeight = FontWeight.Bold)
          }
        }

        Surface(
          shape = RoundedCornerShape(10.dp),
          color = Color(0xFF2E093D),
          border = BorderStroke(1.dp, Color(0xFFFF4081).copy(alpha = 0.5f))
        ) {
          Text(
            text = "Active CP Connection with ${profile.cpPartnerName ?: "Partner"}",
            color = Color(0xFFFF80AB),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            textAlign = TextAlign.Center
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Button(
            onClick = onDisconnect,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A1020)),
            border = BorderStroke(1.dp, Color(0xFFFF5252))
          ) {
            Text("Disconnect CP", color = Color(0xFFFF5252), fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }

          Button(
            onClick = onDismiss,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4081))
          ) {
            Text("Done", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}

// -----------------------------------------------------------------------------
// CP PARTNER MANAGE DIALOG
// -----------------------------------------------------------------------------

@Composable
private fun CpPartnerManageDialog(
  profile: UserFullProfile,
  onDismiss: () -> Unit,
  onUpdateCp: (isConnected: Boolean, partnerName: String?, partnerAvatarUri: String?) -> Unit
) {
  var partnerName by remember { mutableStateOf(profile.cpPartnerName ?: "") }
  var isConnected by remember { mutableStateOf(profile.isCpConnected) }
  var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }
  val cropState = rememberImageCropState()

  val partnerPhotoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      cropState.launchCrop(
        uri = uri,
        aspectRatio = CropAspectRatio.SQUARE,
        isCircleOverlay = true,
        cropTitle = "Crop Partner Avatar"
      ) { croppedUri ->
        pickedAvatarUri = croppedUri
      }
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .border(1.5.dp, Color(0xFFFF4081), RoundedCornerShape(22.dp)),
      color = Color(0xFF1D002C)
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = "CP COUPLE SPACE (সিপি স্পেস)",
          color = Color.White,
          fontSize = 16.sp,
          fontWeight = FontWeight.Black
        )

        Text(
          text = "সিপি বক্সে পার্টনার কানেক্ট করতে পার্টনারের নাম ও ছবি যোগ করুন।",
          color = Color(0xFFFF80AB),
          fontSize = 11.sp,
          textAlign = TextAlign.Center
        )

        Button(
          onClick = {
            partnerPhotoPicker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B004F)),
          border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF4081))
        ) {
          Icon(imageVector = Icons.Filled.AddAPhoto, contentDescription = null, tint = Color(0xFFFF4081))
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = if (pickedAvatarUri != null) "✓ Photo Selected" else "Partner Photo from Gallery", fontSize = 11.sp)
        }

        OutlinedTextField(
          value = partnerName,
          onValueChange = { partnerName = it },
          label = { Text("Partner Name / ID", color = Color(0xFFCE93D8)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Color(0xFFFF4081),
            unfocusedBorderColor = Color(0xFF7C4DFF)
          )
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Button(
            onClick = {
              onUpdateCp(
                true,
                partnerName.ifBlank { "My Partner" },
                pickedAvatarUri?.toString() ?: profile.cpPartnerAvatarUri
              )
            },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF007F))
          ) {
            Text("Bind CP Partner", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
          }

          if (profile.isCpConnected) {
            Button(
              onClick = { onUpdateCp(false, null, null) },
              modifier = Modifier.weight(1f),
              colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF))
            ) {
              Text("Unbind", color = Color.White, fontSize = 11.sp)
            }
          }
        }
      }
    }
  }

  if (cropState.isVisible) {
    cropState.pendingUri?.let { uri ->
      ImageCropDialog(
        sourceUri = uri,
        initialAspectRatio = cropState.currentAspectRatio,
        isCircleOverlay = cropState.isCircleGuide,
        title = cropState.title,
        onDismiss = { cropState.dismiss() },
        onCropSuccess = { croppedUri ->
          val cb = cropState.onCroppedCallback
          cropState.dismiss()
          cb?.invoke(croppedUri)
        }
      )
    }
  }
}

// -----------------------------------------------------------------------------
// AGENCY MANAGE DIALOG
// -----------------------------------------------------------------------------

@Composable
private fun AgencyManageDialog(
  profile: UserFullProfile,
  onDismiss: () -> Unit,
  onUpdateAgency: (isJoined: Boolean, isOwner: Boolean, name: String?, logoUri: String?, level: String?) -> Unit
) {
  var agencyName by remember { mutableStateOf(profile.agencyName ?: "Neon Star Agency") }
  var isOwner by remember { mutableStateOf(profile.isAgencyOwner) }
  var pickedLogoUri by remember { mutableStateOf<Uri?>(null) }
  val cropState = rememberImageCropState()

  val agencyLogoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      cropState.launchCrop(
        uri = uri,
        aspectRatio = CropAspectRatio.SQUARE,
        isCircleOverlay = false,
        cropTitle = "Crop Agency Logo"
      ) { croppedUri ->
        pickedLogoUri = croppedUri
      }
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(22.dp))
        .border(1.5.dp, Color(0xFF00E5FF), RoundedCornerShape(22.dp)),
      color = Color(0xFF140026)
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = "AGENCY CENTER (এজেন্সি সেটিংস)",
          color = Color.White,
          fontSize = 16.sp,
          fontWeight = FontWeight.Black
        )

        Text(
          text = "আপনি হোস্ট হিসেবে যুক্ত থাকলে এজেন্সির পিকচার শো করবে, আবার নিজের এজেন্সির ওনার হলে তা শো করবে।",
          color = Color(0xFFB39DDB),
          fontSize = 11.sp,
          textAlign = TextAlign.Center
        )

        // Upload Agency Logo from Gallery
        Button(
          onClick = {
            agencyLogoPicker.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22003B)),
          border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF))
        ) {
          Icon(imageVector = Icons.Filled.AddAPhoto, contentDescription = null, tint = Color(0xFF00E5FF))
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = if (pickedLogoUri != null) "✓ Logo Selected" else "Agency Logo from Gallery", fontSize = 11.sp)
        }

        OutlinedTextField(
          value = agencyName,
          onValueChange = { agencyName = it },
          label = { Text("Agency Name (এজেন্সির নাম)", color = Color(0xFFCE93D8)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
          colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = Color(0xFF00E5FF),
            unfocusedBorderColor = Color(0xFF7C4DFF)
          )
        )

        // Toggle Owner vs Host role
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Button(
            onClick = { isOwner = false },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (!isOwner) Color(0xFF7C4DFF) else Color(0x33FFFFFF)
            )
          ) {
            Text("Joined Host", fontSize = 11.sp)
          }

          Button(
            onClick = { isOwner = true },
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isOwner) Color(0xFFFFD700) else Color(0x33FFFFFF)
            )
          ) {
            Text("Agency Owner", color = if (isOwner) Color.Black else Color.White, fontSize = 11.sp)
          }
        }

        Button(
          onClick = {
            onUpdateAgency(
              true,
              isOwner,
              agencyName.ifBlank { "Neon Star Agency" },
              pickedLogoUri?.toString() ?: profile.agencyLogoUri,
              "Diamond Agency"
            )
          },
          modifier = Modifier.fillMaxWidth(),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
        ) {
          Text("Save Agency Settings", color = Color.Black, fontWeight = FontWeight.Black)
        }
      }
    }
  }

  if (cropState.isVisible) {
    cropState.pendingUri?.let { uri ->
      ImageCropDialog(
        sourceUri = uri,
        initialAspectRatio = cropState.currentAspectRatio,
        isCircleOverlay = cropState.isCircleGuide,
        title = cropState.title,
        onDismiss = { cropState.dismiss() },
        onCropSuccess = { croppedUri ->
          val cb = cropState.onCroppedCallback
          cropState.dismiss()
          cb?.invoke(croppedUri)
        }
      )
    }
  }
}

// -----------------------------------------------------------------------------
// BADGE DETAIL DIALOG
// -----------------------------------------------------------------------------

@Composable
private fun BadgeDetailDialog(
  badge: PlatformBadge,
  onDismiss: () -> Unit
) {
  val badgeColor = remember(badge.glowColorHex) {
    try {
      Color(android.graphics.Color.parseColor(badge.glowColorHex))
    } catch (e: Exception) {
      Color(0xFFFFD700)
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth(0.85f)
        .clip(RoundedCornerShape(20.dp))
        .border(1.6.dp, badgeColor, RoundedCornerShape(20.dp)),
      color = Color(0xFF1A0033)
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (badge.drawableRes != null) {
          PresetBadgeDrawableImage(
            drawableRes = badge.drawableRes,
            contentDescription = badge.title,
            modifier = Modifier.size(68.dp),
            contentScale = ContentScale.Fit
          )
        } else {
          Text(text = badge.iconEmoji, fontSize = 48.sp)
        }
        Text(text = badge.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
        Text(text = "${badge.category} • ${badge.level}", color = badgeColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(text = badge.description, color = Color(0xFFEDE7F6), fontSize = 11.5.sp, textAlign = TextAlign.Center)

        Spacer(modifier = Modifier.height(8.dp))
        Button(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth(),
          colors = ButtonDefaults.buttonColors(containerColor = badgeColor)
        ) {
          Text("Close", color = Color.Black, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
