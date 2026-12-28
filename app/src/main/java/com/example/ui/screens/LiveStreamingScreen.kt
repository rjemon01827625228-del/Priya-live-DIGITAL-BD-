package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.ui.components.AllCountriesList
import com.example.ui.components.CountryFilterDialog
import com.example.ui.components.CountryItem
import com.example.ui.components.LiveRankFrameOverlay
import com.example.ui.components.LiveSearchDialog
import com.example.ui.components.NeonGoLivePill
import com.example.ui.components.NeonWelcomeBanner
import com.example.ui.components.SlantedTopNavBar
import com.example.ui.components.SuperstarRankingDialog
import com.example.ui.components.TopNavTab
import com.example.ui.components.TopSubFilterBar
import com.example.ui.storage.ActiveLiveRoom
import com.example.ui.storage.LiveRoomStorage
import com.example.ui.storage.UserProfileStorage
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

data class LiveStreamItem(
  val id: String,
  val streamerName: String,
  val heartCount: String,
  val imageRes: Int,
  val isLive: Boolean = true,
  val countryCode: String = "BD",
  val countryFlag: String = "🇧🇩",
  val category: String = "Explore",
  val heartScoreNum: Long = 0L,
  val isPk: Boolean = false,
  val pkOpponentName: String? = null,
  val pkOpponentRes: Int? = null,
  val pkScoreLeft: String = "0",
  val pkScoreRight: String = "0",
  val isFollowed: Boolean = false,
  val rawRoom: ActiveLiveRoom? = null,
  val coverUri: String? = null,
  val isCsOfficial: Boolean = false,
  val rid: String = "",
  val viewerCount: Int = 1
)

@Composable
fun LiveStreamingScreen(
  onStreamClick: (LiveStreamItem) -> Unit,
  onGoLiveClick: () -> Unit,
  onOpenRanking: (() -> Unit)? = null,
  onOpenSearch: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  // Top 4 Options state (Explore, New, PK, Follow)
  var selectedTopTab by remember { mutableStateOf(TopNavTab.EXPLORE) }

  // Second row options state (All, Popular, All Countries)
  var selectedSubTab by remember { mutableStateOf("All") }
  var selectedCountry by remember {
    mutableStateOf(AllCountriesList.firstOrNull { it.code == "ALL" } ?: AllCountriesList.first())
  }

  // Dialog states for Search, Country picker (45+ countries), and Superstar Ranking (Medal icon)
  var showCountryDialog by remember { mutableStateOf(false) }
  var showSearchDialog by remember { mutableStateOf(false) }
  var showRankingDialog by remember { mutableStateOf(false) }

  val context = LocalContext.current
  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }
  val activeUserProfile = remember { UserProfileStorage.getProfileForUser(context, activeUserId) }
  val userCountryItem = remember(activeUserProfile.country, activeUserProfile.countryFlag) {
    com.example.ui.components.resolveCountryItem(activeUserProfile.country, activeUserProfile.countryFlag)
  }
  val userCountryCode = userCountryItem.code

  // Active Live Rooms from RTDB / local storage, country prioritized reactively
  val syncedLiveRooms by LiveRoomStorage.activeRoomsFlow.collectAsStateWithLifecycle()
  val hasLiveSync by LiveRoomStorage.hasInitialSync.collectAsStateWithLifecycle()
  val liveRoomsList = remember(syncedLiveRooms, hasLiveSync, userCountryCode) {
    val all = if (hasLiveSync || syncedLiveRooms.isNotEmpty()) {
      syncedLiveRooms
    } else {
      LiveRoomStorage.getCountryPrioritizedRooms(context, userCountryCode)
    }
    val sameCountry = all.filter { it.countryCode.equals(userCountryCode, ignoreCase = true) }
    val otherCountries = all.filter { !it.countryCode.equals(userCountryCode, ignoreCase = true) }
    sameCountry + otherCountries
  }

  val coroutineScope = rememberCoroutineScope()
  val allScreenStates by PriyaLoadingManager.Global.screenStates.collectAsStateWithLifecycle()
  val screenLoadState = allScreenStates[PriyaLoadingScreens.HOME_LIVE] ?: com.example.ui.loading.ScreenLoadState()

  fun triggerRefresh(isUserRefresh: Boolean) {
    val started = PriyaLoadingManager.Global.beginScreenLoad(
      screenKey = PriyaLoadingScreens.HOME_LIVE,
      hasCachedData = liveRoomsList.isNotEmpty(),
      isRefresh = isUserRefresh
    )
    if (!started) return
    coroutineScope.launch {
      try {
        LiveRoomStorage.startActiveLiveRoomsSync(context, forceRestart = isUserRefresh)
        delay(280L)
        PriyaLoadingManager.Global.completeScreenLoad(PriyaLoadingScreens.HOME_LIVE, hasMore = false)
      } catch (t: Throwable) {
        PriyaLoadingManager.Global.failScreenLoad(PriyaLoadingScreens.HOME_LIVE, t)
      }
    }
  }

  LaunchedEffect(Unit) {
    LiveRoomStorage.startActiveLiveRoomsSync(context)
    triggerRefresh(isUserRefresh = false)
  }

  val allLiveStreams = remember(liveRoomsList) {
    liveRoomsList
      .distinctBy { it.roomId }
      .map { room ->
        val resolvedViewerCount = room.viewerCount.coerceAtLeast(room.viewers.size).coerceAtLeast(1)
        val hostProfile = if (room.countryName.isBlank() || room.countryCode.isBlank()) {
          UserProfileStorage.getUserProfile(context, room.hostUserId)
        } else null
        val countryInput = room.countryName.ifBlank {
          room.countryCode.ifBlank { hostProfile?.country.orEmpty() }
        }
        val resolvedCountry = com.example.ui.components.resolveCountryItem(
          countryOrCode = countryInput,
          flagFallback = room.flagEmoji.ifBlank { hostProfile?.countryFlag }
        )
        LiveStreamItem(
          id = room.roomId,
          streamerName = room.hostName,
          heartCount = if (room.heartScore > 0) "${room.heartScore}" else "0",
          imageRes = room.hostAvatarRes,
          isLive = true,
          countryCode = resolvedCountry.code,
          countryFlag = resolvedCountry.flagEmoji,
          category = room.category,
          heartScoreNum = room.heartScore,
          rawRoom = room,
          coverUri = room.coverUri,
          viewerCount = resolvedViewerCount
        )
      }
  }

  // Filter streams based on selectedTopTab, selectedSubTab, and selectedCountry
  val displayedStreams = remember(allLiveStreams, selectedTopTab, selectedSubTab, selectedCountry) {
    var list = when (selectedTopTab) {
      TopNavTab.EXPLORE -> allLiveStreams.filter { it.category == "Explore" || it.category == "New" }
      TopNavTab.NEW -> allLiveStreams.filter { it.category == "New" }
      TopNavTab.PK -> allLiveStreams.filter { it.isPk }
      TopNavTab.FOLLOW -> allLiveStreams.filter { it.isFollowed }
    }

    // Country filter (if specific country selected)
    if (selectedCountry.code != "ALL") {
      val countryMatches = list.filter { it.countryCode.equals(selectedCountry.code, ignoreCase = true) }
      if (countryMatches.isNotEmpty()) {
        list = countryMatches
      }
    }

    // Sub-tab filter (All vs Popular)
    if (selectedSubTab == "Popular") {
      list = list.sortedByDescending { it.heartScoreNum }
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

    // 1. TOP NAVIGATION & FILTERS: 4 Slanted Glowing Pills (Explore, New, PK, Follow)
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
      searchTag = "live_search_button",
      medalTag = "live_medal_button",
      searchContentDescription = "Search Hosts and IDs",
      medalContentDescription = "Superstar Rankings and Rewards",
      modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(8.dp))

    // Animated view switcher based on TopNavTab
    AnimatedContent(
      targetState = selectedTopTab,
      transitionSpec = { fadeIn() togetherWith fadeOut() },
      label = "tab_content_transition"
    ) { currentTab ->
      Column(modifier = Modifier.fillMaxWidth()) {
        // High-End Banner Presentation ALWAYS on top, above all streams/boards, even if empty
        NeonWelcomeBanner(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("live_welcome_banner"),
          selectedCountryCode = selectedCountry.code
        )

        Spacer(modifier = Modifier.height(12.dp))

        when (currentTab) {
          TopNavTab.PK -> {
            // PK Battles View (Split screen vs cards)
            displayedStreams.forEach { pkItem ->
              PkBattleCard(
                item = pkItem,
                onClick = { onStreamClick(pkItem) }
              )
              Spacer(modifier = Modifier.height(12.dp))
            }
          }

          else -> {
            // Standard 2-Column Grid (Explore, New, Follow) — clean empty area when 0 live rooms
            if (screenLoadState.isInitialLoading && displayedStreams.isEmpty()) {
              PriyaSectionLoadingState(label = "Loading live rooms...")
            } else if (displayedStreams.isNotEmpty()) {
              val rankedStreams = displayedStreams.mapIndexed { idx, stream ->
                val boardRank = idx + 1
                Pair(stream, if (boardRank in 1..2) boardRank else null)
              }
              rankedStreams.chunked(2).forEach { rowPairs ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  rowPairs.forEach { (stream, boardRank) ->
                    LiveStreamCard(
                      item = stream,
                      rank = boardRank,
                      modifier = Modifier.weight(1f),
                      onClick = { onStreamClick(stream) }
                    )
                  }
                  if (rowPairs.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
                Spacer(modifier = Modifier.height(10.dp))
              }
            }
          }
        }
      }
    }

    // Bottom padding to clear floating navigation bar & button
    Spacer(modifier = Modifier.height(110.dp))
    }
    }

    // FLOATING GO LIVE ACTION BUTTON (Positioned cleanly above bottom navigation bar)
    Box(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 14.dp, bottom = 120.dp)
    ) {
      NeonGoLivePill(
        onClick = onGoLiveClick,
        modifier = Modifier.testTag("live_floating_action_btn")
      )
    }
  }

  // -------------------------------------------------------------------------
  // INTERACTIVE DIALOGS (45+ Countries, Search, Rankings)
  // -------------------------------------------------------------------------


  if (showCountryDialog) {
    CountryFilterDialog(
      selectedCountryCode = selectedCountry.code,
      onCountrySelected = { country ->
        selectedCountry = country
        showCountryDialog = false
      },
      onDismiss = { showCountryDialog = false }
    )
  }

  if (showSearchDialog) {
    LiveSearchDialog(
      availableStreams = allLiveStreams,
      onStreamSelected = { stream ->
        onStreamClick(stream)
        showSearchDialog = false
      },
      onDismiss = { showSearchDialog = false }
    )
  }

  if (showRankingDialog) {
    SuperstarRankingDialog(
      onDismiss = { showRankingDialog = false }
    )
  }
}

/**
 * 2-Column Live Stream Card component.
 * Top 1 & Top 2 Live boards display the user's custom animated WebP frames sized cleanly
 * around the streamer photo with no clipping on the crown or corner ornaments.
 */
@Composable
fun LiveStreamCard(
  item: LiveStreamItem,
  rank: Int? = null,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  val hasRankFrame = rank != null && rank in 1..2

  BoxWithConstraints(
    modifier = modifier
      .aspectRatio(1f)
      .then(
        if (hasRankFrame) {
          Modifier
            .clickable(onClick = onClick)
            .testTag("card_stream_${item.id}")
        } else {
          Modifier
            .shadow(
              elevation = 10.dp,
              shape = RoundedCornerShape(14.dp),
              ambientColor = NeonCyan,
              spotColor = NeonPink
            )
            .clip(RoundedCornerShape(14.dp))
            .border(
              width = 1.8.dp,
              brush = Brush.linearGradient(
                listOf(
                  NeonPinkBright,
                  Color(0xFF8A00D4),
                  NeonCyan,
                  NeonPinkBright
                )
              ),
              shape = RoundedCornerShape(14.dp)
            )
            .background(Color(0xFF0F001E))
            .clickable(onClick = onClick)
            .testTag("card_stream_${item.id}")
        }
      )
  ) {
    val boardW = maxWidth
    val boardH = maxHeight
    val photoModifier = if (hasRankFrame) {
      // Sized accurately inside the transparent aperture of Top 1 & Top 2 frames (rails at ~6.4% L/R, ~8.4% T, ~8.0% B)
      Modifier
        .fillMaxSize()
        .padding(
          start = boardW * 0.064f,
          end = boardW * 0.064f,
          top = boardH * 0.084f,
          bottom = boardH * 0.080f
        )
        .clip(RoundedCornerShape(8.dp))
        .background(Color(0xFF0F001E))
    } else {
      Modifier.fillMaxSize()
    }

    // Streamer photo box + clean LIVE label and bottom name + viewer count
    Box(modifier = photoModifier) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              listOf(Color(0xFF28183E), Color(0xFF180A2E))
            )
          )
      )

      if (!item.coverUri.isNullOrBlank()) {
        PriyaBrandedAsyncImage(
          model = item.coverUri,
          contentDescription = item.streamerName,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
          fallbackRes = item.imageRes
        )
      } else if (!item.rawRoom?.hostAvatarUri.isNullOrBlank()) {
        PriyaBrandedAsyncImage(
          model = item.rawRoom?.hostAvatarUri,
          contentDescription = item.streamerName,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
          fallbackRes = item.imageRes
        )
      } else {
        Image(
          painter = painterResource(id = item.imageRes),
          contentDescription = item.streamerName,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
      }

      val resolvedStreamCountry = remember(item.countryCode, item.countryFlag, item.rawRoom?.countryName) {
        com.example.ui.components.resolveCountryItem(
          countryOrCode = item.rawRoom?.countryName?.ifBlank { null } ?: item.countryCode,
          flagFallback = item.countryFlag
        )
      }
      // Bottom streamer banner: compact country flag + clean name on bottom-left + eye icon & user count on bottom-right
      Row(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .background(
            Brush.verticalGradient(
              listOf(Color.Transparent, Color(0xCC080016), Color(0xF005000F))
            )
          )
          .padding(
            start = 8.dp,
            end = 8.dp,
            top = 8.dp,
            bottom = if (hasRankFrame) 10.dp else 7.dp
          ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .padding(end = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(Color(0xAA1B0738))
              .border(0.7.dp, Color(0x6600E5FF), RoundedCornerShape(6.dp))
              .padding(horizontal = 4.dp, vertical = 1.dp)
              .testTag("card_stream_country_${item.id}")
          ) {
            Text(
              text = resolvedStreamCountry.flagEmoji,
              fontSize = if (hasRankFrame) 10.sp else 11.sp,
              maxLines = 1
            )
          }

          Text(
            text = item.streamerName,
            color = Color.White,
            fontSize = if (hasRankFrame) 11.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f, fill = false)
              .testTag("card_stream_name_${item.id}")
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.testTag("card_stream_viewer_count_${item.id}")
        ) {
          Icon(
            imageVector = Icons.Filled.Visibility,
            contentDescription = "Live Viewers",
            tint = Color.White,
            modifier = Modifier.size(if (hasRankFrame) 12.dp else 13.dp)
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = "${item.viewerCount}",
            color = Color.White,
            fontSize = if (hasRankFrame) 10.5.sp else 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    }

    // Top 1 & Top 2 animated decorative board frame drawn around the picture
    if (rank != null && rank in 1..2) {
      LiveRankFrameOverlay(
        rank = rank,
        modifier = Modifier.fillMaxSize()
      )
    }
  }
}

/**
 * Split PK Battle Card for the "PK" Tab
 * Shows 2 streamers facing off with PK scores, VS badge, and battle timer
 */
@Composable
fun PkBattleCard(
  item: LiveStreamItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(175.dp)
      .shadow(elevation = 12.dp, shape = RoundedCornerShape(18.dp), ambientColor = NeonPink)
      .clip(RoundedCornerShape(18.dp))
      .border(
        width = 2.dp,
        brush = Brush.horizontalGradient(
          listOf(Color(0xFFFF0055), Color(0xFF9D00FF), Color(0xFF00E5FF))
        ),
        shape = RoundedCornerShape(18.dp)
      )
      .background(Color(0xFF0A0017))
      .clickable(onClick = onClick)
      .testTag("pk_battle_card_${item.id}")
  ) {
    // 2 Streamers Split Screen
    Row(modifier = Modifier.fillMaxSize()) {
      // Left Streamer
      Box(modifier = Modifier.weight(1f).fillMaxSize()) {
        Image(
          painter = painterResource(id = item.imageRes),
          contentDescription = item.streamerName,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
        // Left name tag
        Box(
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(8.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xCCFF0055))
            .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
          Text(
            text = "${item.streamerName} (${item.pkScoreLeft})",
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black
          )
        }
      }

      // Right Streamer
      Box(modifier = Modifier.weight(1f).fillMaxSize()) {
        Image(
          painter = painterResource(id = item.pkOpponentRes ?: item.imageRes),
          contentDescription = item.pkOpponentName ?: "Opponent",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
        // Right name tag
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(8.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xCC0091EA))
            .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
          Text(
            text = "${item.pkOpponentName ?: "Max"} (${item.pkScoreRight})",
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black
          )
        }
      }
    }

    // Top Center PK Battle Timer Badge
    Row(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 8.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(Color(0xEE0D0022))
        .border(1.dp, NeonGold, RoundedCornerShape(12.dp))
        .padding(horizontal = 10.dp, vertical = 3.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "⚡ PK BATTLE  03:42",
        color = NeonGold,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black
      )
    }

    val resolvedPkCountry = remember(item.countryCode, item.countryFlag, item.rawRoom?.countryName) {
      com.example.ui.components.resolveCountryItem(
        countryOrCode = item.rawRoom?.countryName?.ifBlank { null } ?: item.countryCode,
        flagFallback = item.countryFlag
      )
    }

    // Center Glowing "VS" Badge
    Box(
      modifier = Modifier
        .align(Alignment.Center)
        .size(46.dp)
        .shadow(12.dp, CircleShape, ambientColor = NeonPink)
        .clip(CircleShape)
        .background(
          Brush.linearGradient(listOf(Color(0xFFFF007F), Color(0xFF6A00FF)))
        )
        .border(2.dp, Color.White, CircleShape),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "VS",
        color = Color.White,
        fontSize = 17.sp,
        fontWeight = FontWeight.Black
      )
    }

    // Bottom Center Compact Country Flag Pill
    Box(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 8.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(Color(0xCC0D0022))
        .border(0.8.dp, Color(0x8800E5FF), RoundedCornerShape(8.dp))
        .padding(horizontal = 7.dp, vertical = 2.dp)
        .testTag("pk_card_country_${item.id}")
    ) {
      Text(
        text = "${resolvedPkCountry.flagEmoji} ${resolvedPkCountry.code}",
        color = Color.White,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1
      )
    }
  }
}
