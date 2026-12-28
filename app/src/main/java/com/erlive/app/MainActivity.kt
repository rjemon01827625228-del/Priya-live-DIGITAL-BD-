package com.erlive.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.navigation.AppRoute
import com.example.ui.components.AppNavTab
import com.example.ui.components.AudioPartyActiveRoomDialog
import com.example.ui.components.ChatDetailDialog
import com.example.ui.components.CyberBackground
import com.example.ui.components.LiveInteractiveDialog
import com.example.ui.components.LiveRoomDialog
import com.example.ui.components.NeonBottomNav
import com.example.ui.components.PostCreateDialog
import com.example.ui.screens.AboutUsFullScreen
import com.example.ui.screens.AccountSwitchFullScreen
import com.example.ui.screens.AgencyCentreScreen
import com.example.ui.screens.AgencyInviteDetailFullScreen
import com.example.ui.screens.AgencyInviteFullScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatConversation
import com.example.ui.screens.CoinTopUpFullScreen
import com.example.ui.screens.DiamondSupportFullScreen
import com.example.ui.screens.CommissionFullScreen
import com.example.ui.screens.CpSpaceFullScreen
import com.example.ui.screens.DynamicAudioPartyRoom
import com.example.ui.screens.EditProfileFullScreen
import com.example.ui.screens.FollowersListFullScreen
import com.example.ui.screens.GoLiveDualModeFullScreen
import com.example.ui.screens.HelpCenterFullScreen
import com.example.ui.screens.HostCenterFullScreen
import com.example.ui.screens.HostRequestFullScreen
import com.example.ui.screens.LevelDetailsFullScreen
import com.example.ui.screens.LiveHistoryFullScreen
import com.example.ui.screens.LiveStreamItem
import com.example.ui.screens.LiveStreamingScreen
import com.example.ui.screens.MessageInboxScreen
import com.example.ui.screens.MyBagScreen
import com.example.ui.screens.MyQrCodeFullScreen
import com.example.ui.screens.ParallelBoxFullScreen
import com.example.ui.screens.ProfileMiScreen
import com.example.ui.screens.SettingsFullScreen
import com.example.ui.screens.SquareFeedScreen
import com.example.ui.screens.StoreCenterScreen
import com.example.ui.screens.UserProfileDetailScreen
import com.example.ui.screens.VipCenterScreen
import com.example.ui.screens.VoicePartyScreen
import com.example.ui.storage.ActiveLiveRoom
import com.example.ui.storage.LiveRoomStorage
import com.example.ui.storage.SavedAudioRoom
import com.example.ui.storage.UserProfileStorage
import com.example.ui.components.PriyaFullScreenLoadingOverlay
import com.example.ui.components.PriyaLoadErrorBanner
import com.example.ui.loading.PriyaLoadingManager
import com.example.ui.loading.StartupLoadState
import com.example.ui.theme.MyApplicationTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    try {
      configureAppCheck(this, intent)
    } catch (t: Throwable) {
      android.util.Log.w("MainActivity", "AppCheck setup skipped: ${t.message}")
    }
    try {
      com.example.firebase.FirebaseServiceBridge.registerCurrentFcmToken(this)
    } catch (t: Throwable) {
      android.util.Log.w("MainActivity", "FCM registration skipped: ${t.message}")
    }
    try {
      com.example.ui.components.configureEdgeToEdgeWindow(window)
    } catch (t: Throwable) {
      android.util.Log.w("MainActivity", "Window edge-to-edge fallback: ${t.message}")
    }
    setContent {
      MyApplicationTheme {
        CyberPartyApp()
      }
    }
  }
}

@Composable
fun CyberPartyApp() {
  val context = LocalContext.current

  val startupState by PriyaLoadingManager.Global.startupState.collectAsStateWithLifecycle()
  var startupAttempt by remember { mutableStateOf(0) }

  // Initialize startup state and start RTDB listeners only when logged in
  LaunchedEffect(startupAttempt) {
    PriyaLoadingManager.Global.beginStartup()
    try {
      withTimeoutOrNull(4000L) {
        if (UserProfileStorage.isLoggedIn(context) &&
          com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)
        ) {
          kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.example.ui.storage.UserRoomStorage.startActiveRoomsSync(context)
            com.example.ui.storage.LiveRoomStorage.startActiveLiveRoomsSync(context)
          }
        }
        delay(220L)
      }
      PriyaLoadingManager.Global.completeStartup()
    } catch (t: Throwable) {
      android.util.Log.w("MainActivity", "Non-fatal startup sync notice: ${t.message}")
      PriyaLoadingManager.Global.completeStartup()
    }
  }

  // Authentic session state: Must have completed login and valid non-expired session in storage
  var isLoggedIn by remember {
    val logged = UserProfileStorage.isLoggedIn(context)
    val initUid = UserProfileStorage.getActiveUserId(context)
    val expiredGuest = logged && (
      initUid.isBlank() ||
        (UserProfileStorage.isGuestUser(context, initUid) && UserProfileStorage.isGuestExpired(context, initUid))
      )
    if (expiredGuest) {
      UserProfileStorage.setLoggedIn(context, false)
    }
    mutableStateOf(logged && !expiredGuest)
  }

  // First app launch & unauthenticated guard: Must authenticate before entering Main App
  if (!isLoggedIn) {
    Box(modifier = Modifier.fillMaxSize()) {
      AuthScreen(
        onLoginSuccess = {
          UserProfileStorage.setLoggedIn(context, true)
          UserProfileStorage.recordUserLoginEvent(context, UserProfileStorage.getActiveUserId(context))
          com.example.ui.storage.StoreCenterStorage.checkAndGrantWelcomeFrame(context)
          isLoggedIn = true
        }
      )
      PriyaFullScreenLoadingOverlay(
        visible = startupState is StartupLoadState.Loading,
        label = "Loading Priya Live..."
      )
    }
    return
  }

  val activeUid = remember(isLoggedIn) { com.example.ui.storage.UserProfileStorage.getActiveUserId(context) }

  fun startAuthenticatedRtdbSync(uid: String, fbUid: String?, forceRestartRooms: Boolean) {
    if (UserProfileStorage.isGuestUser(context, uid) || fbUid.isNullOrBlank()) {
      return
    }
    com.example.agora.AgoraRtcUidMapper.bindFirebaseUid(context, uid, fbUid)
    val rtcUid = com.example.agora.AgoraRtcUidMapper.resolveLocalRtcUid(context, uid, fbUid)
    com.example.firebase.FirebaseServiceBridge.startConnectionMonitor(context)
    com.example.firebase.FirebaseServiceBridge.startUserPresence(context, uid, fbUid, rtcUid)
    com.example.firebase.FirebaseServiceBridge.syncUserProfileToRtdb(
      context,
      UserProfileStorage.getProfileForUser(context, uid),
      fbUid,
      rtcUid
    )
    com.example.ui.storage.UserRoomStorage.startActiveRoomsSync(context, forceRestart = forceRestartRooms)
    com.example.ui.storage.LiveRoomStorage.startActiveLiveRoomsSync(context, forceRestart = forceRestartRooms)
    com.example.firebase.FirebaseServiceBridge.startPublicCatalogSync(context)
    com.example.ui.storage.LocalChatStorage.startRtdbInboxSync(context, uid)
    com.example.ui.storage.SocialAgencyStorage.syncFollowStateFromRtdb(context, uid)
    com.example.ui.storage.StoreCenterStorage.syncInventoryFromRtdb(context, uid)
    com.example.ui.storage.GiveawayStorage.syncUserGiveawaysFromRtdb(context, uid)
  }

  LaunchedEffect(activeUid) {
    if (!UserProfileStorage.isGuestUser(context, activeUid)) {
      UserProfileStorage.recordUserLoginEvent(context, activeUid)
    }
    val fbUid = try {
      com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
    } catch (_: Throwable) {
      null
    }
    startAuthenticatedRtdbSync(activeUid, fbUid, forceRestartRooms = true)
  }

  androidx.compose.runtime.DisposableEffect(activeUid) {
    val profileReg = UserProfileStorage.observeUserProfileFromFirestore(context, activeUid) { }
    val fbAuth = try {
      com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)
    } catch (_: Throwable) {
      null
    }
    val authListener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { auth ->
      val currentFbUid = auth.currentUser?.uid
      if (!currentFbUid.isNullOrBlank()) {
        startAuthenticatedRtdbSync(activeUid, currentFbUid, forceRestartRooms = true)
      }
    }
    fbAuth?.addAuthStateListener(authListener)
    onDispose {
      try { profileReg?.remove() } catch (_: Throwable) {}
      try { fbAuth?.removeAuthStateListener(authListener) } catch (_: Throwable) {}
    }
  }

  var showEntryPoster by remember {
    mutableStateOf(
      com.example.ui.storage.DynamicBannerStorage
        .getBannersForSlot(context, com.example.ui.storage.BannerSlot.ENTRY_POSTER)
        .isNotEmpty()
    )
  }
  if (showEntryPoster) {
    com.example.ui.screens.SplashEntryScreen(onAnimationFinished = { showEntryPoster = false })
    return
  }

  val isBanned = remember(activeUid) { UserProfileStorage.isUserCurrentlyBanned(context, activeUid) }
  if (isBanned) {
    val summary = remember(activeUid) { UserProfileStorage.getUserBanSummary(context, activeUid) }
    androidx.compose.material3.Surface(
      modifier = Modifier.fillMaxSize(),
      color = Color(0xFF10061F)
    ) {
      androidx.compose.foundation.layout.Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
      ) {
        androidx.compose.material3.Text(
          "ACCOUNT SUSPENDED",
          color = Color(0xFFFF5252),
          style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 12.dp))
        androidx.compose.material3.Text(
          "User ID: $activeUid\nDuration / Reason: ${summary.ifBlank { "Banned by Administration" }}",
          color = Color.White
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(top = 20.dp))
        androidx.compose.material3.Button(
          onClick = {
            com.example.firebase.FirebaseServiceBridge.clearLocalFirebaseState(context)
            UserProfileStorage.setLoggedIn(context, false)
            isLoggedIn = false
          },
          colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFFB026FF))
        ) {
          androidx.compose.material3.Text("Sign Out & Switch Account", color = Color.White)
        }
      }
    }
    return
  }

  var currentTab by remember { mutableStateOf(AppNavTab.LIVE) }
  val backStack = remember { mutableStateListOf<AppRoute>() }
  val isTopLevelRoute = backStack.isEmpty()

  // Hardware and system back button handler
  BackHandler(enabled = backStack.isNotEmpty()) {
    backStack.removeAt(backStack.lastIndex)
  }

  var showPostDialog by remember { mutableStateOf(false) }

  // Dialog states for rich interactivity
  var selectedStreamItem by remember { mutableStateOf<LiveStreamItem?>(null) }
  var isLiveRoomMinimized by remember { mutableStateOf(false) }
  var selectedPartyRoom by remember { mutableStateOf<DynamicAudioPartyRoom?>(null) }
  var selectedChat by remember { mutableStateOf<ChatConversation?>(null) }

  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()

  CyberBackground {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (isTopLevelRoute) {
          NeonBottomNav(
            currentTab = currentTab,
            onTabSelected = { tab ->
              currentTab = tab
            }
          )
        }
      }
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
      ) {
        if (backStack.isNotEmpty()) {
          when (val currentRoute = backStack.last()) {
            is AppRoute.Store -> StoreCenterScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.MyBag -> MyBagScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) },
              onOpenStore = { backStack.add(AppRoute.Store) }
            )
            is AppRoute.AgencyCentre -> AgencyCentreScreen(
              userProfile = UserProfileStorage.getProfile(context),
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.VipCentre -> VipCenterScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.EditProfile -> {
              val fullProfile = UserProfileStorage.getProfile(context)
              val genderSymbol = if (fullProfile.gender.equals("Female", ignoreCase = true)) "♀" else "♂"
              com.example.ui.screens.ProfileEditFullScreen(
                currentProfile = com.example.ui.screens.UserProfileData(
                  username = fullProfile.username,
                  userId = fullProfile.userId,
                  avatarRes = com.example.R.drawable.img_streamer_girl,
                  profileImageUri = fullProfile.profileImageUri,
                  backgroundImageUri = fullProfile.backgroundImageUri,
                  gender = fullProfile.gender,
                  age = fullProfile.age,
                  genderAge = "$genderSymbol ${fullProfile.age}",
                  countryText = fullProfile.countryFlag.ifBlank { "🇧🇩" },
                  bio = fullProfile.bio
                ),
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
                  if (newImageUri != null) UserProfileStorage.updateProfileImage(context, newImageUri)
                  if (newBgUri != null) UserProfileStorage.updateBackgroundImage(context, newBgUri)
                  if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex)
                  Toast.makeText(context, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                },
                onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
              )
            }
            is AppRoute.ProfileDetail -> UserProfileDetailScreen(
              targetUserId = currentRoute.targetUserId,
              allowEdit = currentRoute.allowEdit,
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.Ranking -> com.example.ui.screens.RankingLeaderboardScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) },
              onOpenUserProfile = { userId ->
                backStack.add(AppRoute.ProfileDetail(targetUserId = userId, allowEdit = false))
              }
            )
            is AppRoute.Settings -> SettingsFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) },
              onLogout = {
                backStack.clear()
                com.example.agora.AgoraRtcManager.getInstance(context).leaveChannel()
                LiveRoomStorage.stopActiveLiveRoomsSync()
                com.example.ui.storage.UserRoomStorage.stopActiveRoomsSync()
                com.example.admin.auth.AdminAuthService.signOut(context)
                com.example.admin.repository.AdminRepositoryImpl.getInstance(context).stopRealtimeSync()
                com.example.firebase.FirebaseServiceBridge.stopUserPresence(context, activeUid)
                com.example.firebase.FirebaseServiceBridge.clearLocalFirebaseState(context)
                UserProfileStorage.setLoggedIn(context, false)
                isLoggedIn = false
              }
            )
            is AppRoute.HostCentre -> HostCenterFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) },
              onStartStream = {
                backStack.clear()
                currentTab = AppNavTab.LIVE
              }
            )
            is AppRoute.HostRequest -> HostRequestFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.LevelDetails -> LevelDetailsFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) },
              onTopUp = { backStack.add(AppRoute.CoinTopUp) }
            )
            is AppRoute.MyQrCode -> MyQrCodeFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.HelpCenter -> HelpCenterFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.AboutUs -> AboutUsFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.LiveHistory -> LiveHistoryFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.ParallelBox -> ParallelBoxFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.CommissionRecord -> CommissionFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.CoinTopUp -> CoinTopUpFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.CpSpace -> CpSpaceFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.FollowersList -> FollowersListFullScreen(
              initialTab = currentRoute.initialTab,
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) },
              onOpenUserProfile = { targetUid ->
                backStack.add(
                  AppRoute.ProfileDetail(
                    targetUserId = targetUid,
                    allowEdit = (targetUid == activeUid)
                  )
                )
              }
            )
            is AppRoute.AccountSwitch -> AccountSwitchFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.GoLiveSetup -> GoLiveDualModeFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) },
              onGoLiveSingle = { streamItem ->
                isLiveRoomMinimized = false
                selectedStreamItem = streamItem
                backStack.removeAt(backStack.lastIndex)
              },
              onGoLiveParty = { partyRoom ->
                selectedPartyRoom = partyRoom
                backStack.removeAt(backStack.lastIndex)
              }
            )
            is AppRoute.AgencyInvite -> AgencyInviteFullScreen(
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.AgencyInviteDetail -> AgencyInviteDetailFullScreen(
              inviteId = currentRoute.inviteId,
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) }
            )
            is AppRoute.Search -> com.example.ui.screens.RoomAndUserSearchScreen(
              initialScope = currentRoute.initialScope,
              onBack = { if (backStack.isNotEmpty()) backStack.removeAt(backStack.lastIndex) },
              onOpenLiveRoom = { liveRoom ->
                if (UserProfileStorage.isGuestUser(context, activeUid) && liveRoom.hostUserId != activeUid) {
                  Toast.makeText(
                    context,
                    "Guest ID is for 1-day solo preview only. Transfer to Gmail in Settings to join online boards.",
                    Toast.LENGTH_LONG
                  ).show()
                } else {
                  isLiveRoomMinimized = false
                  selectedStreamItem = LiveStreamItem(
                    id = liveRoom.roomId,
                    streamerName = liveRoom.hostName,
                    heartCount = "${liveRoom.heartScore}",
                    imageRes = liveRoom.hostAvatarRes,
                    isLive = true,
                    countryCode = liveRoom.countryCode,
                    countryFlag = liveRoom.flagEmoji,
                    category = liveRoom.category,
                    heartScoreNum = liveRoom.heartScore,
                    rawRoom = liveRoom,
                    coverUri = liveRoom.coverUri
                  )
                }
              },
              onOpenPartyRoom = { savedRoom ->
                if (UserProfileStorage.isGuestUser(context, activeUid) && savedRoom.creatorUserId != activeUid) {
                  Toast.makeText(
                    context,
                    "Guest ID is for 1-day solo preview only. Transfer to Gmail in Settings to join others' boards.",
                    Toast.LENGTH_LONG
                  ).show()
                } else {
                  val resolvedCountry = com.example.ui.components.resolveCountryItem(
                    savedRoom.country,
                    savedRoom.flagEmoji
                  )
                  selectedPartyRoom = DynamicAudioPartyRoom(
                    id = savedRoom.id,
                    title = savedRoom.title.ifBlank { "Chat Party Room" },
                    hostName = savedRoom.creatorUserName.ifBlank { "Host" },
                    hostAvatarRes = com.example.R.drawable.img_profile_max,
                    country = savedRoom.country.ifBlank { resolvedCountry.name },
                    countryCode = resolvedCountry.code,
                    flagEmoji = resolvedCountry.flagEmoji,
                    onlineUserCount = 1,
                    displayCount = "1",
                    boardBorderBrush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                      listOf(Color(0xFF00E676), Color(0xFF00B0FF), Color(0xFFBD00FF))
                    ),
                    hostAvatarUri = savedRoom.coverUriString,
                    hostUserId = savedRoom.creatorUserId,
                    hostPID = savedRoom.creatorUserId,
                    seatCount = savedRoom.seatCount,
                    roomSkinId = savedRoom.roomSkinId,
                    customSkinUriString = savedRoom.customSkinUriString,
                    isLocked = savedRoom.isLocked
                  )
                }
              },
              onOpenUserProfile = { targetUid ->
                backStack.add(
                  AppRoute.ProfileDetail(
                    targetUserId = targetUid,
                    allowEdit = (targetUid == activeUid)
                  )
                )
              }
            )
          }
        } else {
          AnimatedContent(
            targetState = currentTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "screen_transition"
          ) { tab ->
            when (tab) {
              AppNavTab.LIVE -> {
                LiveStreamingScreen(
                  onStreamClick = { item ->
                    val targetHostId = item.rawRoom?.hostUserId
                      ?: if (item.id == "user_live" || item.id == "host" || item.id.startsWith("live_${activeUid}_")) activeUid else "streamer_${item.id}"
                    if (UserProfileStorage.isGuestUser(context, activeUid) && targetHostId != activeUid) {
                      Toast.makeText(
                        context,
                        "Guest ID is for 1-day solo preview only. Open your own board or transfer to Gmail in Settings.",
                        Toast.LENGTH_LONG
                      ).show()
                    } else {
                      isLiveRoomMinimized = false
                      selectedStreamItem = item
                    }
                  },
                  onGoLiveClick = { backStack.add(AppRoute.GoLiveSetup) },
                  onOpenRanking = {
                    backStack.add(AppRoute.Ranking)
                  },
                  onOpenSearch = {
                    backStack.add(AppRoute.Search("LIVE"))
                  }
                )
              }

              AppNavTab.PARTY -> {
                VoicePartyScreen(
                  onRoomClick = { room ->
                    if (UserProfileStorage.isGuestUser(context, activeUid) && room.hostUserId != activeUid) {
                      Toast.makeText(
                        context,
                        "Guest ID is for 1-day solo preview only. Open your own board or transfer to Gmail in Settings.",
                        Toast.LENGTH_LONG
                      ).show()
                    } else {
                      selectedPartyRoom = room
                    }
                  },
                  onOpenRanking = {
                    backStack.add(AppRoute.Ranking)
                  },
                  onOpenSearch = {
                    backStack.add(AppRoute.Search("PARTY"))
                  }
                )
              }

              AppNavTab.DISCOVER -> {
                SquareFeedScreen(
                  onAddNewPost = { showPostDialog = true }
                )
              }

              AppNavTab.CHAT -> {
                MessageInboxScreen(
                  onChatClick = { chat -> selectedChat = chat },
                  onHelplineClick = {
                    selectedChat = ChatConversation(
                      id = "official",
                      name = "OFFICIAL HELPLINE",
                      avatarRes = R.drawable.img_streamer_girl,
                      flagEmoji = "🎧"
                    )
                  }
                )
              }

              AppNavTab.ME -> {
                ProfileMiScreen(
                  onSettingsItemClick = { item ->
                    if (item == "Go Live") {
                      backStack.add(AppRoute.GoLiveSetup)
                    } else {
                      coroutineScope.launch {
                        snackbarHostState.showSnackbar("Navigating to $item")
                      }
                    }
                  },
                  onCoinsClick = {
                    backStack.add(AppRoute.CoinTopUp)
                  },
                  onLogout = {
                    com.example.agora.AgoraRtcManager.getInstance(context).leaveChannel()
                    LiveRoomStorage.stopActiveLiveRoomsSync()
                    com.example.ui.storage.UserRoomStorage.stopActiveRoomsSync()
                    com.example.admin.auth.AdminAuthService.signOut(context)
                    com.example.admin.repository.AdminRepositoryImpl.getInstance(context).stopRealtimeSync()
                    com.example.firebase.FirebaseServiceBridge.stopUserPresence(context, activeUid)
                    com.example.firebase.FirebaseServiceBridge.clearLocalFirebaseState(context)
                    UserProfileStorage.setLoggedIn(context, false)
                    isLoggedIn = false
                  },
                  onBack = {
                    currentTab = AppNavTab.LIVE
                  },
                  onNavigateToSubPage = { subRoute ->
                    backStack.add(subRoute)
                  }
                )
              }
            }
          }
        }
      }
    }

    // Interactive Modals
    if (showPostDialog) {
      PostCreateDialog(
        onDismiss = { showPostDialog = false },
        onActionComplete = { msg ->
          coroutineScope.launch {
            snackbarHostState.showSnackbar(msg)
          }
        }
      )
    }

    selectedStreamItem?.let { stream ->
      val activeUserId = remember { com.example.ui.storage.UserProfileStorage.getActiveUserId(context) }
      val liveRoom = stream.rawRoom ?: LiveRoomStorage.getRoomById(context, stream.id) ?: ActiveLiveRoom(
        roomId = stream.id,
        hostUserId = if (stream.id == "user_live" || stream.id == "host") activeUserId else "streamer_${stream.id}",
        hostName = stream.streamerName,
        hostAvatarUri = stream.coverUri,
        hostAvatarRes = stream.imageRes,
        roomTitle = "${stream.streamerName}'s Live Room",
        coverUri = stream.coverUri,
        countryCode = stream.countryCode,
        countryName = "Bangladesh",
        flagEmoji = stream.countryFlag,
        category = stream.category,
        startTimeMs = System.currentTimeMillis(),
        viewerCount = stream.viewerCount.coerceAtLeast(1),
        heartScore = stream.heartScoreNum
      )

      LiveRoomDialog(
        room = liveRoom,
        isHost = (liveRoom.hostUserId == activeUserId),
        onExitRoom = {
          isLiveRoomMinimized = false
          selectedStreamItem = null
        },
        onEscapeRoom = { isLiveRoomMinimized = true },
        onOpenUserProfile = { targetUid ->
          isLiveRoomMinimized = true
          backStack.add(
            AppRoute.ProfileDetail(
              targetUserId = targetUid,
              allowEdit = (targetUid == activeUserId)
            )
          )
        },
        isMinimized = isLiveRoomMinimized
      )
      if (isLiveRoomMinimized) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(end = 14.dp, bottom = 94.dp),
          contentAlignment = Alignment.BottomEnd
        ) {
          androidx.compose.material3.Surface(
            onClick = { isLiveRoomMinimized = false },
            color = Color(0xFFE91E63),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
            shadowElevation = 8.dp
          ) {
            androidx.compose.material3.Text(
              text = "🔴 LIVE • Return",
              color = Color.White,
              fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
          }
        }
      }
    }

    selectedPartyRoom?.let { room ->
      val currentUid = remember { com.example.ui.storage.UserProfileStorage.getActiveUserId(context) }
      if (room.isLocked && room.hostUserId.isNotBlank() && room.hostUserId != currentUid) {
        LaunchedEffect(room.id) {
          android.widget.Toast.makeText(
            context,
            "🔒 This room is locked by the host",
            android.widget.Toast.LENGTH_SHORT
          ).show()
          selectedPartyRoom = null
        }
      } else {
        AudioPartyActiveRoomDialog(
          room = SavedAudioRoom(
            id = room.id,
            title = room.title,
            coverUriString = room.hostAvatarUri,
            country = room.country,
            flagEmoji = room.flagEmoji,
            creatorUserId = room.hostUserId,
            creatorUserName = room.hostName,
            seatCount = com.example.ui.storage.UserRoomStorage.getRoomSeatCount(context, room.id, room.seatCount),
            roomSkinId = room.roomSkinId,
            customSkinUriString = room.customSkinUriString,
            isLocked = room.isLocked
          ),
          onDismiss = { selectedPartyRoom = null }
        )
      }
    }

    selectedChat?.let { chat ->
      ChatDetailDialog(
        chat = chat,
        onDismiss = { selectedChat = null }
      )
    }

    (startupState as? StartupLoadState.Error)?.let { errState ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(top = 44.dp),
        contentAlignment = Alignment.TopCenter
      ) {
        PriyaLoadErrorBanner(
          error = errState.error,
          onRetry = { startupAttempt += 1 }
        )
      }
    }

    PriyaFullScreenLoadingOverlay(
      visible = startupState is StartupLoadState.Loading,
      label = "Loading Priya Live..."
    )
  }
}
