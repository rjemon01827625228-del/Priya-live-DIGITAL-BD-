package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AllCountriesList
import com.example.ui.components.AudioPartyActiveRoomDialog
import com.example.ui.components.CountryFilterDialog
import com.example.ui.components.CreateAudioPartyRoomDialog
import com.example.ui.components.LiveSearchDialog
import com.example.ui.components.NeonLiveBadge
import com.example.ui.components.NeonPartyPill
import com.example.ui.components.NeonWelcomeBanner
import com.example.ui.components.SlantedTopNavBar
import com.example.ui.components.SuperstarRankingDialog
import com.example.ui.components.TopNavTab
import com.example.ui.components.TopSubFilterBar
import com.example.ui.storage.SavedAudioRoom
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ui.components.PriyaBrandedAsyncImage
import com.example.ui.components.PriyaLoadErrorBanner
import com.example.ui.components.PriyaPullToRefreshBox
import com.example.ui.components.PriyaSectionLoadingState
import com.example.ui.loading.PriyaLoadingManager
import com.example.ui.loading.PriyaLoadingScreens
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPinkBright
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class DynamicAudioPartyRoom(
  val id: String,
  val title: String,
  val hostName: String,
  val hostAvatarRes: Int,
  val country: String,
  val countryCode: String,
  val flagEmoji: String,
  val onlineUserCount: Int,
  val displayCount: String,
  val category: String = "Explore",
  val tags: List<String> = listOf("Music", "Chill"),
  val boardBorderBrush: Brush,
  val headerColor: Color = Color.White,
  val isFollowed: Boolean = false,
  val isPk: Boolean = false,
  val hostAvatarUri: String? = null,
  val hostUserId: String = "",
  val hostPID: String = "",
  val seatCount: Int = 8,
  val roomSkinId: String = "skin_sunset_beach",
  val customSkinUriString: String? = null,
  val isCsOfficial: Boolean = false,
  val rid: String = "",
  val isLocked: Boolean = false
)

@Composable
fun VoicePartyScreen(
  onRoomClick: (DynamicAudioPartyRoom) -> Unit,
  partySetupTrigger: Int = 0,
  onOpenRanking: (() -> Unit)? = null,
  onOpenSearch: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current

  // Top 4 Navigation Tab state (Explore, New, PK, Follow)
  var selectedTopTab by remember { mutableStateOf(TopNavTab.EXPLORE) }

  // Secondary Filter states (All, Popular, All Countries)
  var selectedSubTab by remember { mutableStateOf("All") }
  var selectedCountry by remember {
    mutableStateOf(AllCountriesList.firstOrNull { it.code == "ALL" } ?: AllCountriesList.first())
  }

  // Dialog states for Search, Country Picker, and Superstar Ranking
  var showCountryDialog by remember { mutableStateOf(false) }
  var showSearchDialog by remember { mutableStateOf(false) }
  var showRankingDialog by remember { mutableStateOf(false) }

  // Party Room Creation & Active Room Dialogs
  var showCreatePartyRoomDialog by remember(partySetupTrigger) { mutableStateOf(false) }
  var activeUserRoom by remember { mutableStateOf<SavedAudioRoom?>(null) }
  var showActiveRoomDialog by remember { mutableStateOf(false) }

  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }
  val activeUserProfile = remember { UserProfileStorage.getProfileForUser(context, activeUserId) }
  var isAudioRoomCreated by remember { mutableStateOf(UserRoomStorage.isRoomCreated(context)) }
  val syncedPartyRooms by UserRoomStorage.allActiveRoomsFlow.collectAsStateWithLifecycle()
  val hasPartySync by UserRoomStorage.hasInitialSync.collectAsStateWithLifecycle()
  var localPartyRooms by remember(syncedPartyRooms, hasPartySync) {
    mutableStateOf(
      if (hasPartySync || syncedPartyRooms.isNotEmpty()) syncedPartyRooms
      else UserRoomStorage.getAllActiveRooms(context)
    )
  }

  val coroutineScope = rememberCoroutineScope()
  val allScreenStates by PriyaLoadingManager.Global.screenStates.collectAsStateWithLifecycle()
  val screenLoadState = allScreenStates[PriyaLoadingScreens.HOME_PARTY] ?: com.example.ui.loading.ScreenLoadState()

  fun triggerRefresh(isUserRefresh: Boolean) {
    val started = PriyaLoadingManager.Global.beginScreenLoad(
      screenKey = PriyaLoadingScreens.HOME_PARTY,
      hasCachedData = localPartyRooms.isNotEmpty(),
      isRefresh = isUserRefresh
    )
    if (!started) return
    coroutineScope.launch {
      try {
        UserRoomStorage.startActiveRoomsSync(context, forceRestart = isUserRefresh)
        delay(280L)
        localPartyRooms = if (UserRoomStorage.hasInitialSync.value || syncedPartyRooms.isNotEmpty()) {
          UserRoomStorage.allActiveRoomsFlow.value
        } else {
          UserRoomStorage.getAllActiveRooms(context)
        }
        PriyaLoadingManager.Global.completeScreenLoad(PriyaLoadingScreens.HOME_PARTY, hasMore = false)
      } catch (t: Throwable) {
        PriyaLoadingManager.Global.failScreenLoad(PriyaLoadingScreens.HOME_PARTY, t)
      }
    }
  }

  LaunchedEffect(Unit) {
    triggerRefresh(isUserRefresh = false)
  }

  DisposableEffect(isAudioRoomCreated, showActiveRoomDialog, showCreatePartyRoomDialog, syncedPartyRooms, hasPartySync) {
    localPartyRooms = if (hasPartySync || syncedPartyRooms.isNotEmpty()) {
      syncedPartyRooms
    } else {
      UserRoomStorage.getAllActiveRooms(context)
    }
    onDispose { }
  }

  val occupiedCountsMap by UserRoomStorage.roomOccupiedCounts.collectAsStateWithLifecycle()

  // Dynamic Party Boards from local active rooms
  val allPartyBoards = remember(localPartyRooms, isAudioRoomCreated, occupiedCountsMap) {
    val boards = mutableListOf<DynamicAudioPartyRoom>()

    for (room in localPartyRooms) {
      val hostProfile = if (room.country.isBlank() && room.creatorUserId.isNotBlank()) {
        UserProfileStorage.getUserProfile(context, room.creatorUserId)
      } else null
      val resolvedCountry = com.example.ui.components.resolveCountryItem(
        countryOrCode = room.country.ifBlank { hostProfile?.country.orEmpty() },
        flagFallback = room.flagEmoji.ifBlank { hostProfile?.countryFlag }
      )
      val cCode = resolvedCountry.code
      val flag = resolvedCountry.flagEmoji
      val count = (occupiedCountsMap[room.id] ?: UserRoomStorage.getRoomOccupiedCount(context, room.id)).coerceAtLeast(1)
      val cleanTitle = room.title.replace("👑", "").replace("🎧", "").trim().ifBlank { "Chat Party Room" }

      val hostUsername = room.creatorUserName.ifBlank {
        if (room.creatorUserId.isNotBlank()) {
          UserProfileStorage.getUserProfile(context, room.creatorUserId).username
        } else {
          activeUserProfile.username.ifBlank { "Host" }
        }
      }

      boards.add(
        DynamicAudioPartyRoom(
          id = room.id,
          title = cleanTitle,
          hostName = hostUsername,
          hostAvatarRes = R.drawable.img_profile_max,
          country = room.country.ifBlank { resolvedCountry.name },
          countryCode = cCode,
          flagEmoji = flag,
          onlineUserCount = count,
          displayCount = "$count",
          category = "Explore",
          tags = listOf(room.roomTag.ifBlank { "Chat" }, "Party").distinct(),
          boardBorderBrush = Brush.horizontalGradient(
            listOf(Color(0xFF00E676), Color(0xFF00B0FF), Color(0xFFBD00FF))
          ),
          headerColor = Color(0xFF69F0AE),
          isFollowed = com.example.ui.storage.SocialAgencyStorage.isFollowing(context, activeUserId, room.creatorUserId),
          hostAvatarUri = room.coverUriString ?: activeUserProfile.profileImageUri,
          hostUserId = room.creatorUserId,
          hostPID = room.creatorUserId,
          seatCount = room.seatCount,
          roomSkinId = room.roomSkinId,
          customSkinUriString = room.customSkinUriString,
          isLocked = room.isLocked
        )
      )
    }

    boards
  }

  // Filter party boards by top navigation tab and country
  val displayedBoards = remember(selectedTopTab, selectedSubTab, selectedCountry, allPartyBoards) {
    val countryFiltered = if (selectedCountry.code != "ALL") {
      allPartyBoards.filter { it.countryCode.equals(selectedCountry.code, ignoreCase = true) }
    } else {
      allPartyBoards
    }

    var list = when (selectedTopTab) {
      TopNavTab.EXPLORE -> countryFiltered.filter { it.category == "Explore" || it.category == "New" }
      TopNavTab.NEW -> countryFiltered.filter { it.category == "New" }
      TopNavTab.PK -> countryFiltered.filter { it.isPk }
      TopNavTab.FOLLOW -> countryFiltered.filter { it.isFollowed }
    }

    if (selectedSubTab == "Popular") {
      list = list.sortedByDescending { it.onlineUserCount }
    }

    list
  }

  val scrollState = rememberScrollState()
  val topSafePadding = com.example.ui.components.rememberResponsiveTopBarPadding(extraTopSpacing = 2.dp)

  Box(
    modifier = modifier.fillMaxSize()
  ) {
    PriyaPullToRefreshBox(
      isRefreshing = screenLoadState.isRefreshing,
      onRefresh = { triggerRefresh(isUserRefresh = true) },
      modifier = Modifier.fillMaxSize()
    ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(start = 8.dp, end = 8.dp, top = topSafePadding, bottom = 4.dp)
    ) {
    Spacer(modifier = Modifier.height(2.dp))
    screenLoadState.error?.let { loadErr ->
      PriyaLoadErrorBanner(
        error = loadErr,
        onRetry = { triggerRefresh(isUserRefresh = true) }
      )
    }

    // 1. TOP NAVIGATION TABS: Exact SlantedTopNavBar (Explore, New, PK, Follow)
    SlantedTopNavBar(
      selectedTab = selectedTopTab,
      onTabSelected = { tab ->
        selectedTopTab = tab
      },
      modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(6.dp))

    // 2. SECONDARY FILTERS ROW: Exact user-provided buttons (All, Popular, All Country, Search, Trophy)
    TopSubFilterBar(
      isAllSelected = selectedSubTab == "All" && selectedCountry.code == "ALL",
      isPopularSelected = selectedSubTab == "Popular",
      selectedCountry = selectedCountry,
      onAllClick = {
        selectedSubTab = "All"
        selectedCountry = AllCountriesList.firstOrNull { it.code == "ALL" } ?: AllCountriesList.first()
      },
      onPopularClick = {
        selectedSubTab = "Popular"
      },
      onCountryClick = {
        showCountryDialog = true
      },
      onSearchClick = {
        if (onOpenSearch != null) {
          onOpenSearch()
        } else {
          showSearchDialog = true
        }
      },
      onRankingClick = {
        if (onOpenRanking != null) {
          onOpenRanking()
        } else {
          showRankingDialog = true
        }
      },
      searchTag = "party_search_button",
      medalTag = "party_medal_button",
      searchContentDescription = "Search Party Rooms",
      medalContentDescription = "Superstar Rankings",
      modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(8.dp))

    // 3. ANIMATED PARTY BOARDS CONTENT
    AnimatedContent(
      targetState = selectedTopTab,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "party_tab_transition"
    ) { currentTab ->
      Column(modifier = Modifier.fillMaxWidth()) {
        // High-End Banner Presentation ALWAYS on top, above all boards, even if empty
        NeonWelcomeBanner(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("party_welcome_banner"),
          selectedCountryCode = selectedCountry.code
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (screenLoadState.isInitialLoading && displayedBoards.isEmpty()) {
          PriyaSectionLoadingState(label = "Loading voice party rooms...")
        } else if (displayedBoards.isNotEmpty()) {
          // Display all active boards below the banner
          displayedBoards.forEachIndexed { index, board ->
            DynamicAudioRoomCard(
              room = board,
              index = index,
              onClick = {
                showCountryDialog = false
                if (UserProfileStorage.isGuestUser(context, activeUserId) && board.hostUserId != activeUserId) {
                  android.widget.Toast.makeText(
                    context,
                    "Guest ID cannot join online boards. Tap Party to preview your own solo board or link Gmail in Settings.",
                    android.widget.Toast.LENGTH_LONG
                  ).show()
                } else if (board.isLocked && board.hostUserId.isNotBlank() && board.hostUserId != activeUserId) {
                  android.widget.Toast.makeText(
                    context,
                    "🔒 This room is locked by the host",
                    android.widget.Toast.LENGTH_SHORT
                  ).show()
                } else {
                  onRoomClick(board)
                }
              }
            )
            Spacer(modifier = Modifier.height(10.dp))
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(110.dp))
    }
    }

    // FLOATING PARTY ACTION BUTTON (Positioned cleanly above bottom navigation bar)
    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 14.dp, bottom = 120.dp)
    ) {
      NeonPartyPill(
        onClick = { showCreatePartyRoomDialog = true },
        modifier = Modifier.testTag("party_floating_action_btn")
      )
    }
  }

  // DIALOGS:
  // 1. Country Filter Dialog
  if (showCountryDialog) {
    CountryFilterDialog(
      selectedCountryCode = selectedCountry.code,
      onCountrySelected = { chosenCountry ->
        selectedCountry = chosenCountry
        showCountryDialog = false
      },
      onDismiss = { showCountryDialog = false }
    )
  }

  // 2. Search Dialog
  if (showSearchDialog) {
    LiveSearchDialog(
      availableStreams = emptyList(),
      availablePartyRooms = localPartyRooms,
      onPartyRoomSelected = { chosenRoom ->
        showSearchDialog = false
        val matchedBoard = allPartyBoards.firstOrNull { it.id == chosenRoom.id }
        if (matchedBoard != null) {
          onRoomClick(matchedBoard)
        } else {
          val resolvedCountry = com.example.ui.components.resolveCountryItem(chosenRoom.country, chosenRoom.flagEmoji)
          val count = (occupiedCountsMap[chosenRoom.id] ?: UserRoomStorage.getRoomOccupiedCount(context, chosenRoom.id)).coerceAtLeast(1)
          onRoomClick(
            DynamicAudioPartyRoom(
              id = chosenRoom.id,
              title = chosenRoom.title.ifBlank { "Chat Party Room" },
              hostName = chosenRoom.creatorUserName.ifBlank { "Host" },
              hostAvatarRes = R.drawable.img_profile_max,
              country = chosenRoom.country.ifBlank { resolvedCountry.name },
              countryCode = resolvedCountry.code,
              flagEmoji = resolvedCountry.flagEmoji,
              onlineUserCount = count,
              displayCount = "$count",
              category = "Explore",
              tags = listOf(chosenRoom.roomTag.ifBlank { "Chat" }, "Party").distinct(),
              boardBorderBrush = Brush.horizontalGradient(
                listOf(Color(0xFF00E676), Color(0xFF00B0FF), Color(0xFFBD00FF))
              ),
              headerColor = Color(0xFF69F0AE),
              isFollowed = com.example.ui.storage.SocialAgencyStorage.isFollowing(context, activeUserId, chosenRoom.creatorUserId),
              hostAvatarUri = chosenRoom.coverUriString ?: activeUserProfile.profileImageUri,
              hostUserId = chosenRoom.creatorUserId,
              hostPID = chosenRoom.creatorUserId,
              seatCount = chosenRoom.seatCount,
              roomSkinId = chosenRoom.roomSkinId,
              customSkinUriString = chosenRoom.customSkinUriString,
              isLocked = chosenRoom.isLocked
            )
          )
        }
      },
      onStreamSelected = { _ ->
        showSearchDialog = false
      },
      onDismiss = { showSearchDialog = false }
    )
  }

  // 3. Superstar Ranking Dialog
  if (showRankingDialog) {
    SuperstarRankingDialog(
      onDismiss = { showRankingDialog = false }
    )
  }

  // Create Audio Party Room Dialog (Chat Party Setup Page)
  if (showCreatePartyRoomDialog) {
    CreateAudioPartyRoomDialog(
      onDismiss = { showCreatePartyRoomDialog = false },
      onCreateRoom = { title, coverUri, backgroundUri, country, flag ->
        val cleanTitle = title.replace("👑", "").replace("🎧", "").trim().ifBlank { "Chat Party Room" }
        val stored = UserRoomStorage.getSavedRoom(context)
        val savedRoom = stored.copy(
          title = cleanTitle,
          coverUriString = coverUri?.toString() ?: stored.coverUriString,
          country = country,
          flagEmoji = flag,
          creatorUserId = activeUserId,
          creatorUserName = activeUserProfile.username,
          roomSkinId = if (backgroundUri != null) "skin_custom" else stored.roomSkinId,
          customSkinUriString = backgroundUri?.toString() ?: stored.customSkinUriString
        )
        activeUserRoom = savedRoom
        isAudioRoomCreated = true
        val resolvedCountry = com.example.ui.components.resolveCountryItem(country, savedRoom.flagEmoji)
        onRoomClick(
          DynamicAudioPartyRoom(
            id = savedRoom.id,
            title = cleanTitle,
            hostName = activeUserProfile.username.ifBlank { "Host" },
            hostAvatarRes = R.drawable.img_profile_max,
            country = savedRoom.country.ifBlank { resolvedCountry.name },
            countryCode = resolvedCountry.code,
            flagEmoji = resolvedCountry.flagEmoji,
            onlineUserCount = 1,
            displayCount = "1",
            category = "Explore",
            tags = listOf(savedRoom.roomTag.ifBlank { "Chat" }, "Party").distinct(),
            boardBorderBrush = Brush.horizontalGradient(
              listOf(Color(0xFF00E676), Color(0xFF00B0FF), Color(0xFFBD00FF))
            ),
            headerColor = Color(0xFF69F0AE),
            isFollowed = true,
            hostAvatarUri = savedRoom.coverUriString ?: activeUserProfile.profileImageUri,
            hostUserId = savedRoom.creatorUserId,
            hostPID = savedRoom.creatorUserId,
            seatCount = savedRoom.seatCount,
            roomSkinId = savedRoom.roomSkinId,
            customSkinUriString = savedRoom.customSkinUriString
          )
        )
      }
    )
  }

  // Active User Audio Party Room (with ⚙️ Settings Option to change cover & title!)
  if (showActiveRoomDialog) {
    activeUserRoom?.let { activeRoom ->
      AudioPartyActiveRoomDialog(
        room = activeRoom,
        onDismiss = { showActiveRoomDialog = false }
      )
    }
  }
}

/**
 * Enhanced Dynamic Audio Party Card
 * Features:
 * - Distinct country flag & country pill
 * - Distinct styling & custom title for each board
 * - Dynamic online user count outside/inside with live indicator
 * - Animated soundwave visualizer
 */
@Composable
fun DynamicAudioRoomCard(
  room: DynamicAudioPartyRoom,
  modifier: Modifier = Modifier,
  index: Int = 0,
  onClick: () -> Unit
) {
  val isLightCard = index >= 2
  val cardBackgroundBrush = remember(index) {
    when (index) {
      0 -> Brush.linearGradient(
        listOf(
          Color(0xFFD50032),
          Color(0xFFFF176B),
          Color(0xFFFF5299)
        )
      )
      1 -> Brush.linearGradient(
        listOf(
          Color(0xFF1565C0),
          Color(0xFF6A1B9A),
          Color(0xFFD50032)
        )
      )
      else -> Brush.linearGradient(
        listOf(
          Color(0xFFFFFFFF),
          Color(0xFFFFE6F1),
          Color(0xFFFFA8CC)
        )
      )
    }
  }
  val cardBorderBrush = remember(index) {
    when (index) {
      0 -> Brush.horizontalGradient(listOf(Color(0xFFFF80AB), Color(0xFFFF5252), Color(0xFFFFD54F)))
      1 -> Brush.horizontalGradient(listOf(Color(0xFF40C4FF), Color(0xFFAB47BC), Color(0xFFFF5252)))
      else -> Brush.horizontalGradient(listOf(Color(0xFFFF4081), Color(0xFFF48FB1), Color(0xFFEC407A)))
    }
  }
  val titleColor = if (isLightCard) Color(0xFF4A0033) else Color.White
  val hostTextColor = if (isLightCard) Color(0xFF3E1138) else Color(0xFFFFF5FA)
  val seatTextColor = if (isLightCard) Color(0xFFB0005A) else Color(0xFFFFE082)
  val lockTintColor = if (isLightCard) Color(0xFFC2185B) else NeonGold
  val countryBgColor = if (isLightCard) Color(0x26880E4F) else Color(0x55120024)
  val countryBorderColor = if (isLightCard) Color(0x55880E4F) else Color(0x88FFFFFF)
  val countryTextColor = if (isLightCard) Color(0xFF3A0029) else Color.White
  val tagBgColor = if (isLightCard) Color(0x26C2185B) else Color(0x440E001C)
  val tagBorderColor = if (isLightCard) Color(0x55C2185B) else Color(0x77FFFFFF)
  val tagTextColor = if (isLightCard) Color(0xFF5A0038) else Color.White
  val soundBgColor = if (isLightCard) Color(0x26880E4F) else Color(0x550E0024)
  val soundBorderColor = if (isLightCard) Color(0x55880E4F) else Color(0x88FFFFFF)
  val soundWaveColor = if (isLightCard) Color(0xFF9C004E) else Color(0xFF80F8FF)
  val soundTextColor = if (isLightCard) Color(0xFF3A0029) else Color.White

  Box(
    modifier = modifier
      .fillMaxWidth()
      .shadow(elevation = 8.dp, shape = RoundedCornerShape(18.dp), ambientColor = Color(0x33FF4081))
      .clip(RoundedCornerShape(18.dp))
      .background(cardBackgroundBrush)
      .border(
        width = 1.8.dp,
        brush = cardBorderBrush,
        shape = RoundedCornerShape(18.dp)
      )
      .clickable(onClick = onClick)
      .padding(10.dp)
      .testTag("audio_card_${room.id}")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Left: Board Picture with clean LIVE badge on top & eye + user count at bottom-right
      Box(
        modifier = Modifier
          .size(84.dp)
          .aspectRatio(1f)
          .clip(RoundedCornerShape(12.dp))
          .background(if (isLightCard) Color(0xFFFFD8E8) else Color(0xFF2B0A3D))
          .border(
            width = 1.5.dp,
            brush = cardBorderBrush,
            shape = RoundedCornerShape(12.dp)
          )
          .testTag("room_avatar_${room.id}"),
        contentAlignment = Alignment.Center
      ) {
        if (!room.hostAvatarUri.isNullOrBlank()) {
          PriyaBrandedAsyncImage(
            model = room.hostAvatarUri,
            contentDescription = "Board Picture",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            fallbackRes = if (room.hostAvatarRes != 0) room.hostAvatarRes else com.erlive.app.R.drawable.img_profile_max
          )
        } else if (room.hostAvatarRes != 0) {
          Image(
            painter = painterResource(id = room.hostAvatarRes),
            contentDescription = "Board Picture",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
          )
        } else {
          Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = "Board Icon",
            tint = Color(0xFF00E5FF),
            modifier = Modifier.size(32.dp)
          )
        }

        // Bottom-right eye icon + user count inside board picture
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .background(
              Brush.verticalGradient(
                listOf(Color.Transparent, Color(0xCC060012))
              )
            )
            .padding(horizontal = 5.dp, vertical = 3.dp)
        ) {
          Row(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .testTag("party_card_viewer_count_${room.id}"),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Filled.Visibility,
              contentDescription = "Live Viewers",
              tint = Color.White,
              modifier = Modifier.size(11.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
              text = "${room.onlineUserCount}",
              color = Color.White,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      // Right: Party Board Metadata (Title, Host & Seats, Bottom Row with Compact Country Flag + Tags + Soundwave)
      val resolvedCountry = remember(room.flagEmoji, room.countryCode, room.country) {
        com.example.ui.components.resolveCountryItem(
          countryOrCode = room.country.ifBlank { room.countryCode },
          flagFallback = room.flagEmoji
        )
      }
      val displayCountryFlag = resolvedCountry.flagEmoji

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(5.dp)
      ) {
        // Row 1: Room Title + Lock
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          Text(
            text = room.title,
            color = titleColor,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f, fill = false)
              .testTag("party_card_title_${room.id}")
          )
          if (room.isLocked) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "Room Locked",
              tint = lockTintColor,
              modifier = Modifier.size(13.dp)
            )
          }
        }

        // Row 2: Host Name + Seat Capacity
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Text(
            text = "Host: ${room.hostName.ifBlank { "Host" }}",
            color = hostTextColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f, fill = false)
              .testTag("party_card_host_${room.id}")
          )
          Text(
            text = "• ${room.seatCount} Seats",
            color = seatTextColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
          )
        }

        // Row 3 (Bottom): Compact Country Flag Pill + Tags Pills + Animated Soundwave Visualizer
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween
        ) {
          Row(
            modifier = Modifier.weight(1f).padding(end = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(countryBgColor)
                .border(0.8.dp, countryBorderColor, RoundedCornerShape(8.dp))
                .padding(horizontal = 5.dp, vertical = 2.dp)
                .testTag("party_card_country_${room.id}")
            ) {
              Text(
                text = "$displayCountryFlag ${resolvedCountry.code}",
                color = countryTextColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
              )
            }
            if (room.isCsOfficial) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(Brush.horizontalGradient(listOf(Color(0xFFFFD700), Color(0xFFFF6D00))))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  text = "OFFICIAL",
                  color = Color.Black,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Black,
                  maxLines = 1
                )
              }
            }
            if (room.isPk) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(6.dp))
                  .background(Color(0xCCFF0055))
                  .padding(horizontal = 6.dp, vertical = 2.dp)
              ) {
                Text(
                  text = "PK",
                  color = Color.White,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Black,
                  maxLines = 1
                )
              }
            }
            room.tags.take(2).forEach { tag ->
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(tagBgColor)
                  .border(0.8.dp, tagBorderColor, RoundedCornerShape(8.dp))
                  .padding(horizontal = 7.dp, vertical = 2.dp)
              ) {
                Text(
                  text = tag,
                  color = tagTextColor,
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1
                )
              }
            }
          }

          // Right-side Animated Soundwave Visualizer + Online User Count
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .clip(RoundedCornerShape(10.dp))
              .background(soundBgColor)
              .border(0.8.dp, soundBorderColor, RoundedCornerShape(10.dp))
              .padding(horizontal = 7.dp, vertical = 3.dp)
              .testTag("party_card_soundwave_${room.id}")
          ) {
            PartyCardSoundWaveVisualizer(barColor = soundWaveColor)
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = room.displayCount.ifBlank { "${room.onlineUserCount}" },
              color = soundTextColor,
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PartyCardSoundWaveVisualizer(
  barColor: Color = NeonCyan
) {
  val transition = rememberInfiniteTransition(label = "party_card_wave")
  val b1 by transition.animateFloat(
    initialValue = 0.35f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "wave_1"
  )
  val b2 by transition.animateFloat(
    initialValue = 1.0f,
    targetValue = 0.3f,
    animationSpec = infiniteRepeatable(tween(360, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "wave_2"
  )
  val b3 by transition.animateFloat(
    initialValue = 0.45f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(tween(480, easing = FastOutSlowInEasing), RepeatMode.Reverse),
    label = "wave_3"
  )

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(2.dp)
  ) {
    listOf(b1, b2, b3).forEach { fraction ->
      Box(
        modifier = Modifier
          .width(2.2.dp)
          .height((11f * fraction).coerceAtLeast(3f).dp)
          .clip(RoundedCornerShape(1.5.dp))
          .background(barColor)
      )
    }
  }
}
