package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.ui.storage.AgencyLeaderboardEntry
import com.example.ui.storage.CpLeaderboardEntry
import com.example.ui.storage.GifterLeaderboardEntry
import com.example.ui.storage.GifterRankFilter
import com.example.ui.storage.LiveRecordStorage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ui.components.PriyaLoadErrorBanner
import com.example.ui.components.PriyaPullToRefreshBox
import com.example.ui.loading.PriyaLoadingManager
import com.example.ui.loading.PriyaLoadingScreens
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonPink
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class RankingTab(val title: String) {
  TOP_AGENCY("Top Agency"),
  TOP_GIFTER("Top Gifter"),
  TOP_CP("Top CP")
}

private val DarkRankBg = Color(0xFF090A1A)
private val CardBg = Color(0x331E1B4B)
private val SilverColor = Color(0xFFE2E8F0)
private val BronzeColor = Color(0xFFCD7F32)

@Composable
fun RankingLeaderboardScreen(
  onBack: () -> Unit,
  onOpenUserProfile: (String) -> Unit,
  initialTab: RankingTab = RankingTab.TOP_AGENCY,
  modifier: Modifier = Modifier
) {
  BackHandler { onBack() }

  var selectedTab by remember { mutableStateOf(initialTab) }
  val context = LocalContext.current
  val updateSignal by LiveRecordStorage.updateNotifier.collectAsState()

  val coroutineScope = rememberCoroutineScope()
  val allScreenStates by PriyaLoadingManager.Global.screenStates.collectAsState()
  val screenLoadState = allScreenStates[PriyaLoadingScreens.RANKING] ?: com.example.ui.loading.ScreenLoadState()
  var refreshTick by remember { mutableStateOf(0) }

  // Real data queries - empty if no actual activity recorded yet
  val agencies = remember(updateSignal, refreshTick) { LiveRecordStorage.getTopAgenciesRanking(context) }
  var gifterFilter by remember { mutableStateOf(GifterRankFilter.ALL) }
  val gifters = remember(updateSignal, gifterFilter, refreshTick) {
    LiveRecordStorage.getTopGiftersRanking(context, gifterFilter)
  }
  val cpCouples = remember(updateSignal, refreshTick) { LiveRecordStorage.getTopCpRanking(context) }

  fun triggerRefresh(isUserRefresh: Boolean) {
    val started = PriyaLoadingManager.Global.beginScreenLoad(
      screenKey = PriyaLoadingScreens.RANKING,
      hasCachedData = agencies.isNotEmpty() || gifters.isNotEmpty() || cpCouples.isNotEmpty(),
      isRefresh = isUserRefresh
    )
    if (!started) return
    coroutineScope.launch {
      try {
        delay(240L)
        refreshTick += 1
        PriyaLoadingManager.Global.completeScreenLoad(PriyaLoadingScreens.RANKING, hasMore = false)
      } catch (t: Throwable) {
        PriyaLoadingManager.Global.failScreenLoad(PriyaLoadingScreens.RANKING, t)
      }
    }
  }

  LaunchedEffect(Unit) {
    triggerRefresh(isUserRefresh = false)
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF02000E))
  ) {
    androidx.compose.foundation.Image(
      painter = androidx.compose.ui.res.painterResource(id = com.erlive.app.R.drawable.bg_main_cyber_skin),
      contentDescription = null,
      contentScale = androidx.compose.ui.layout.ContentScale.Crop,
      modifier = Modifier.matchParentSize()
    )
    Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
      // Top Bar: Back Button & 3 Ranking Tabs
      RankingHeader(
        selectedTab = selectedTab,
        onTabSelected = { selectedTab = it },
        onBack = onBack
      )

      screenLoadState.error?.let { loadErr ->
        PriyaLoadErrorBanner(
          error = loadErr,
          onRetry = { triggerRefresh(isUserRefresh = true) }
        )
      }

      PriyaPullToRefreshBox(
        isRefreshing = screenLoadState.isRefreshing,
        onRefresh = { triggerRefresh(isUserRefresh = true) },
        modifier = Modifier.weight(1f)
      ) {
      // Tab Content with smooth transition
      AnimatedContent(
        targetState = selectedTab,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "ranking_tab_content",
        modifier = Modifier.fillMaxSize()
      ) { tab ->
        when (tab) {
          RankingTab.TOP_AGENCY -> {
            TopAgencyContent(
              agencies = agencies,
              onOpenUserProfile = onOpenUserProfile
            )
          }

          RankingTab.TOP_GIFTER -> {
            TopGifterContent(
              gifters = gifters,
              activeFilter = gifterFilter,
              onFilterSelected = { gifterFilter = it },
              onOpenUserProfile = onOpenUserProfile
            )
          }

          RankingTab.TOP_CP -> {
            TopCpContent(
              couples = cpCouples,
              onOpenUserProfile = onOpenUserProfile
            )
          }
        }
      }
      }
    }
  }
}

// ==========================================
// HEADER & TAB BAR
// ==========================================

@Composable
private fun RankingHeader(
  selectedTab: RankingTab,
  onTabSelected: (RankingTab) -> Unit,
  onBack: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 8.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically
    ) {
      // Back Button
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(Color(0x2200E5FF))
          .border(1.dp, NeonCyan.copy(alpha = 0.5f), CircleShape)
          .testTag("ranking_back_button")
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = NeonCyan,
          modifier = Modifier.size(22.dp)
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      // 3 Tabs in a clean Segmented Pill
      Row(
        modifier = Modifier
          .weight(1f)
          .height(44.dp)
          .clip(RoundedCornerShape(22.dp))
          .background(Color(0x4016143A))
          .border(1.dp, Color(0x408A2BE2), RoundedCornerShape(22.dp))
          .padding(3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        RankingTab.entries.forEach { tab ->
          val isSelected = tab == selectedTab
          val tabModifier = if (isSelected) {
            Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFF8A2BE2))))
          } else {
            Modifier.background(Color.Transparent)
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .height(38.dp)
              .clip(RoundedCornerShape(19.dp))
              .then(tabModifier)
              .clickable { onTabSelected(tab) }
              .testTag("tab_${tab.name.lowercase()}"),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = tab.title,
              color = if (isSelected) Color.White else Color(0xFF94A3B8),
              fontSize = 13.sp,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              maxLines = 1
            )
          }
        }
      }
    }
  }
}

// ==========================================
// PAGE 1: TOP AGENCY
// ==========================================

@Composable
private fun TopAgencyContent(
  agencies: List<AgencyLeaderboardEntry>,
  onOpenUserProfile: (String) -> Unit
) {
  if (agencies.isEmpty()) {
    EmptyRankingState(
      icon = Icons.Default.Apartment,
      title = "No Agency Ranking Data Available Yet",
      description = "Real registered agencies and their host performance will appear here."
    )
  } else {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
      contentPadding = PaddingValues(bottom = 24.dp)
    ) {
      item {
        Spacer(modifier = Modifier.height(8.dp))
        // Top 3 Podium
        TopAgenciesPodium(
          topAgencies = agencies.take(3),
          onOpenUserProfile = onOpenUserProfile
        )
        Spacer(modifier = Modifier.height(20.dp))

        // "Top 3 Agencies" / "All Agencies" Banner
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(4.dp, 16.dp)
              .background(NeonCyan, RoundedCornerShape(2.dp))
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Top 3 Agencies & All Rankings",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
          )
        }
        Spacer(modifier = Modifier.height(12.dp))
      }

      // Remaining agencies list
      items(agencies.drop(3)) { agency ->
        AgencyRankCard(
          agency = agency,
          onOpenUserProfile = onOpenUserProfile
        )
        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }
}

@Composable
private fun TopAgenciesPodium(
  topAgencies: List<AgencyLeaderboardEntry>,
  onOpenUserProfile: (String) -> Unit
) {
  val first = topAgencies.firstOrNull()
  val second = topAgencies.getOrNull(1)
  val third = topAgencies.getOrNull(2)

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 12.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.Bottom
  ) {
    // 2nd Place (Silver)
    second?.let {
      AgencyPodiumItem(
        agency = it,
        rank = 2,
        accentColor = SilverColor,
        avatarSize = 64.dp,
        elevationHeight = 110.dp,
        onOpenUserProfile = onOpenUserProfile,
        modifier = Modifier.weight(1f)
      )
    } ?: Spacer(modifier = Modifier.weight(1f))

    // 1st Place (Gold - Elevated)
    first?.let {
      AgencyPodiumItem(
        agency = it,
        rank = 1,
        accentColor = NeonGold,
        avatarSize = 78.dp,
        elevationHeight = 135.dp,
        onOpenUserProfile = onOpenUserProfile,
        modifier = Modifier.weight(1.1f)
      )
    } ?: Spacer(modifier = Modifier.weight(1.1f))

    // 3rd Place (Bronze)
    third?.let {
      AgencyPodiumItem(
        agency = it,
        rank = 3,
        accentColor = BronzeColor,
        avatarSize = 60.dp,
        elevationHeight = 95.dp,
        onOpenUserProfile = onOpenUserProfile,
        modifier = Modifier.weight(1f)
      )
    } ?: Spacer(modifier = Modifier.weight(1f))
  }
}

@Composable
private fun AgencyPodiumItem(
  agency: AgencyLeaderboardEntry,
  rank: Int,
  accentColor: Color,
  avatarSize: androidx.compose.ui.unit.Dp,
  elevationHeight: androidx.compose.ui.unit.Dp,
  onOpenUserProfile: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.padding(horizontal = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // Crown graphic for #1, #2, #3
    CrownGraphic(
      color = accentColor,
      modifier = Modifier.size(24.dp)
    )
    Spacer(modifier = Modifier.height(2.dp))

    // Agency Logo / Avatar
    Box(
      modifier = Modifier
        .size(avatarSize)
        .clip(CircleShape)
        .border(2.dp, accentColor, CircleShape)
        .clickable { onOpenUserProfile(agency.ownerPid) }
        .testTag("agency_podium_${rank}_avatar"),
      contentAlignment = Alignment.Center
    ) {
      if (!agency.logoUrl.isNullOrBlank()) {
        AsyncImage(
          model = agency.logoUrl,
          contentDescription = agency.agencyName,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
      } else {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1E1B4B)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Apartment,
            contentDescription = agency.agencyName,
            tint = accentColor,
            modifier = Modifier.size(avatarSize / 2)
          )
        }
      }

      // Rank Badge on Avatar
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .offset(y = 6.dp)
          .size(20.dp)
          .clip(CircleShape)
          .background(accentColor),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "$rank",
          color = Color.Black,
          fontSize = 11.sp,
          fontWeight = FontWeight.Black
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Agency Name
    Text(
      text = agency.agencyName,
      color = Color.White,
      fontSize = 13.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
      modifier = Modifier.clickable { onOpenUserProfile(agency.ownerPid) }
    )

    // Agency ID
    Text(
      text = "ID: ${agency.agencyId}",
      color = NeonCyan,
      fontSize = 11.sp,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.clickable { onOpenUserProfile(agency.ownerPid) }
    )

    // Host Count
    Text(
      text = "${agency.hostCount} Hosts",
      color = Color(0xFF94A3B8),
      fontSize = 10.sp
    )

    Spacer(modifier = Modifier.height(6.dp))

    // Podium Base Box
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(elevationHeight)
        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
        .background(
          Brush.verticalGradient(
            colors = listOf(
              accentColor.copy(alpha = 0.35f),
              CardBg
            )
          )
        )
        .border(
          1.dp,
          accentColor.copy(alpha = 0.6f),
          RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
        ),
      contentAlignment = Alignment.Center
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "#$rank",
          color = accentColor,
          fontSize = 20.sp,
          fontWeight = FontWeight.Black
        )
        Text(
          text = "${agency.totalPoints} pts",
          color = Color.White.copy(alpha = 0.9f),
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}

@Composable
private fun AgencyRankCard(
  agency: AgencyLeaderboardEntry,
  onOpenUserProfile: (String) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(CardBg)
      .border(1.dp, Color(0x3300E5FF), RoundedCornerShape(16.dp))
      .padding(12.dp)
      .clickable { onOpenUserProfile(agency.ownerPid) }
      .testTag("agency_card_${agency.rank}"),
    verticalAlignment = Alignment.CenterVertically
  ) {
    // Rank Number
    Text(
      text = "#${agency.rank}",
      color = Color(0xFF94A3B8),
      fontSize = 16.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.width(36.dp),
      textAlign = TextAlign.Center
    )

    // Logo / Avatar
    Box(
      modifier = Modifier
        .size(46.dp)
        .clip(CircleShape)
        .border(1.dp, NeonCyan.copy(alpha = 0.7f), CircleShape),
      contentAlignment = Alignment.Center
    ) {
      if (!agency.logoUrl.isNullOrBlank()) {
        AsyncImage(
          model = agency.logoUrl,
          contentDescription = agency.agencyName,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
      } else {
        Icon(
          imageVector = Icons.Default.Apartment,
          contentDescription = agency.agencyName,
          tint = NeonCyan,
          modifier = Modifier.size(24.dp)
        )
      }
    }

    Spacer(modifier = Modifier.width(12.dp))

    // Agency Info
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = agency.agencyName,
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "ID: ${agency.agencyId}",
          color = NeonCyan,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "• ${agency.hostCount} Hosts",
          color = Color(0xFF94A3B8),
          fontSize = 11.sp
        )
      }
      Text(
        text = "Owner: ${agency.ownerName}",
        color = Color(0xFFCBD5E1),
        fontSize = 10.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }

    // Points
    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = "${agency.totalPoints}",
        color = NeonGold,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = "Points",
        color = Color(0xFF94A3B8),
        fontSize = 10.sp
      )
    }
  }
}

// ==========================================
// PAGE 2: TOP GIFTER
// ==========================================

@Composable
private fun TopGifterContent(
  gifters: List<GifterLeaderboardEntry>,
  activeFilter: GifterRankFilter,
  onFilterSelected: (GifterRankFilter) -> Unit,
  onOpenUserProfile: (String) -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp)
  ) {
    Spacer(modifier = Modifier.height(4.dp))

    // Top Gifter Banner: "Top Gifter", "Biggest Hearts & Biggest Support"
    TopGifterBanner()

    Spacer(modifier = Modifier.height(12.dp))

    // Filter Chips: "Top 1–3", "Top 4–10", "Top 11–20"
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      GifterFilterChip(
        label = "Top 1–3",
        isSelected = activeFilter == GifterRankFilter.TOP_1_3,
        onClick = {
          onFilterSelected(
            if (activeFilter == GifterRankFilter.TOP_1_3) GifterRankFilter.ALL else GifterRankFilter.TOP_1_3
          )
        },
        modifier = Modifier.weight(1f)
      )
      GifterFilterChip(
        label = "Top 4–10",
        isSelected = activeFilter == GifterRankFilter.TOP_4_10,
        onClick = {
          onFilterSelected(
            if (activeFilter == GifterRankFilter.TOP_4_10) GifterRankFilter.ALL else GifterRankFilter.TOP_4_10
          )
        },
        modifier = Modifier.weight(1f)
      )
      GifterFilterChip(
        label = "Top 11–20",
        isSelected = activeFilter == GifterRankFilter.TOP_11_20,
        onClick = {
          onFilterSelected(
            if (activeFilter == GifterRankFilter.TOP_11_20) GifterRankFilter.ALL else GifterRankFilter.TOP_11_20
          )
        },
        modifier = Modifier.weight(1f)
      )
    }

    Spacer(modifier = Modifier.height(12.dp))

    if (gifters.isEmpty()) {
      EmptyRankingState(
        icon = Icons.Default.CardGiftcard,
        title = "No Gift Data Available Yet",
        description = "Live stream supporters and top gifters will be ranked here when gifts are sent."
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
      ) {
        // If showing Top 1-3 or ALL, display podium first
        if (activeFilter == GifterRankFilter.ALL || activeFilter == GifterRankFilter.TOP_1_3) {
          val top3 = gifters.filter { it.rank in 1..3 }
          if (top3.isNotEmpty()) {
            item {
              TopGiftersPodium(
                topGifters = top3,
                onOpenUserProfile = onOpenUserProfile
              )
              Spacer(modifier = Modifier.height(16.dp))
            }
          }
        }

        // List remaining or filtered gifters
        val listItems = if (activeFilter == GifterRankFilter.TOP_1_3) {
          gifters
        } else if (activeFilter == GifterRankFilter.ALL) {
          gifters.drop(3)
        } else {
          gifters
        }

        items(listItems) { gifter ->
          GifterRankCard(
            gifter = gifter,
            onOpenUserProfile = onOpenUserProfile
          )
          Spacer(modifier = Modifier.height(10.dp))
        }
      }
    }
  }
}

@Composable
private fun TopGifterBanner() {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(
        Brush.horizontalGradient(
          colors = listOf(
            Color(0xFF2E0854),
            Color(0xFF1E1B4B),
            Color(0xFF0D1B2A)
          )
        )
      )
      .border(1.dp, Color(0x66FF2A85), RoundedCornerShape(18.dp))
      .padding(16.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Top Gifter",
          color = Color.White,
          fontSize = 20.sp,
          fontWeight = FontWeight.Black
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "Biggest Hearts • Biggest Support",
          color = NeonPink,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold
        )
        Text(
          text = "Honoring our most generous live champions",
          color = Color(0xFF94A3B8),
          fontSize = 11.sp
        )
      }

      // Gift Box Vector Graphic
      Box(
        modifier = Modifier
          .size(54.dp)
          .clip(CircleShape)
          .background(Color(0x33FF2A85))
          .border(1.5.dp, NeonPink, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.CardGiftcard,
          contentDescription = "Gift Icon",
          tint = NeonPink,
          modifier = Modifier.size(30.dp)
        )
      }
    }
  }
}

@Composable
private fun GifterFilterChip(
  label: String,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val chipBgModifier = if (isSelected) {
    Modifier.background(Brush.horizontalGradient(listOf(Color(0xFFFF2A85), Color(0xFF8A2BE2))))
  } else {
    Modifier.background(Color(0x331E1B4B))
  }
  Box(
    modifier = modifier
      .height(36.dp)
      .clip(RoundedCornerShape(18.dp))
      .then(chipBgModifier)
      .border(
        1.dp,
        if (isSelected) NeonPink else Color(0x338A2BE2),
        RoundedCornerShape(18.dp)
      )
      .clickable { onClick() }
      .testTag("filter_$label"),
    contentAlignment = Alignment.Center
  ) {
    Text(
      text = label,
      color = if (isSelected) Color.White else Color(0xFF94A3B8),
      fontSize = 12.sp,
      fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
    )
  }
}

@Composable
private fun TopGiftersPodium(
  topGifters: List<GifterLeaderboardEntry>,
  onOpenUserProfile: (String) -> Unit
) {
  val first = topGifters.firstOrNull { it.rank == 1 }
  val second = topGifters.firstOrNull { it.rank == 2 }
  val third = topGifters.firstOrNull { it.rank == 3 }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 12.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.Bottom
  ) {
    // 2nd Place
    second?.let {
      GifterPodiumItem(
        gifter = it,
        rank = 2,
        accentColor = SilverColor,
        avatarSize = 64.dp,
        elevationHeight = 100.dp,
        onOpenUserProfile = onOpenUserProfile,
        modifier = Modifier.weight(1f)
      )
    } ?: Spacer(modifier = Modifier.weight(1f))

    // 1st Place (Center - Elevated)
    first?.let {
      GifterPodiumItem(
        gifter = it,
        rank = 1,
        accentColor = NeonGold,
        avatarSize = 78.dp,
        elevationHeight = 125.dp,
        onOpenUserProfile = onOpenUserProfile,
        modifier = Modifier.weight(1.1f)
      )
    } ?: Spacer(modifier = Modifier.weight(1.1f))

    // 3rd Place
    third?.let {
      GifterPodiumItem(
        gifter = it,
        rank = 3,
        accentColor = BronzeColor,
        avatarSize = 60.dp,
        elevationHeight = 85.dp,
        onOpenUserProfile = onOpenUserProfile,
        modifier = Modifier.weight(1f)
      )
    } ?: Spacer(modifier = Modifier.weight(1f))
  }
}

@Composable
private fun GifterPodiumItem(
  gifter: GifterLeaderboardEntry,
  rank: Int,
  accentColor: Color,
  avatarSize: androidx.compose.ui.unit.Dp,
  elevationHeight: androidx.compose.ui.unit.Dp,
  onOpenUserProfile: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier.padding(horizontal = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    CrownGraphic(
      color = accentColor,
      modifier = Modifier.size(24.dp)
    )
    Spacer(modifier = Modifier.height(2.dp))

    // User Avatar
    Box(
      modifier = Modifier
        .size(avatarSize)
        .clip(CircleShape)
        .border(2.dp, accentColor, CircleShape)
        .clickable { onOpenUserProfile(gifter.userId) }
        .testTag("gifter_podium_${rank}_avatar"),
      contentAlignment = Alignment.Center
    ) {
      if (!gifter.avatarUri.isNullOrBlank()) {
        AsyncImage(
          model = gifter.avatarUri,
          contentDescription = gifter.displayName,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
      } else {
        androidx.compose.foundation.Image(
          painter = painterResource(id = gifter.avatarRes),
          contentDescription = gifter.displayName,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
      }

      // Rank Badge
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .offset(y = 6.dp)
          .size(20.dp)
          .clip(CircleShape)
          .background(accentColor),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "$rank",
          color = Color.Black,
          fontSize = 11.sp,
          fontWeight = FontWeight.Black
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))

    Text(
      text = gifter.displayName,
      color = Color.White,
      fontSize = 13.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      textAlign = TextAlign.Center,
      modifier = Modifier.clickable { onOpenUserProfile(gifter.userId) }
    )

    Text(
      text = "ID: ${gifter.userPid}",
      color = NeonCyan,
      fontSize = 11.sp,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier.clickable { onOpenUserProfile(gifter.userId) }
    )

    Spacer(modifier = Modifier.height(6.dp))

    // Podium Base
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(elevationHeight)
        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
        .background(
          Brush.verticalGradient(
            colors = listOf(
              accentColor.copy(alpha = 0.35f),
              CardBg
            )
          )
        )
        .border(
          1.dp,
          accentColor.copy(alpha = 0.6f),
          RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
        ),
      contentAlignment = Alignment.Center
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "#$rank",
          color = accentColor,
          fontSize = 20.sp,
          fontWeight = FontWeight.Black
        )
        Text(
          text = "${gifter.totalGiftsSent} Gifts",
          color = Color.White.copy(alpha = 0.9f),
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}

@Composable
private fun GifterRankCard(
  gifter: GifterLeaderboardEntry,
  onOpenUserProfile: (String) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(CardBg)
      .border(1.dp, Color(0x33FF2A85), RoundedCornerShape(16.dp))
      .padding(12.dp)
      .clickable { onOpenUserProfile(gifter.userId) }
      .testTag("gifter_card_${gifter.rank}"),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = "#${gifter.rank}",
      color = Color(0xFF94A3B8),
      fontSize = 16.sp,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.width(36.dp),
      textAlign = TextAlign.Center
    )

    // Avatar
    Box(
      modifier = Modifier
        .size(46.dp)
        .clip(CircleShape)
        .border(1.dp, NeonPink.copy(alpha = 0.7f), CircleShape),
      contentAlignment = Alignment.Center
    ) {
      if (!gifter.avatarUri.isNullOrBlank()) {
        AsyncImage(
          model = gifter.avatarUri,
          contentDescription = gifter.displayName,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
      } else {
        androidx.compose.foundation.Image(
          painter = painterResource(id = gifter.avatarRes),
          contentDescription = gifter.displayName,
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
      }
    }

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = gifter.displayName,
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "ID: ${gifter.userPid}",
          color = NeonCyan,
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = gifter.levelBadge,
          color = NeonGold,
          fontSize = 10.sp,
          fontWeight = FontWeight.Bold
        )
      }
    }

    // Gift Total
    Column(horizontalAlignment = Alignment.End) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.CardGiftcard,
          contentDescription = null,
          tint = NeonPink,
          modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "${gifter.totalGiftsSent}",
          color = Color.White,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold
        )
      }
      Text(
        text = "${gifter.totalCoinCost} Coins",
        color = Color(0xFF94A3B8),
        fontSize = 10.sp
      )
    }
  }
}

// ==========================================
// PAGE 3: TOP CP
// ==========================================

@Composable
private fun TopCpContent(
  couples: List<CpLeaderboardEntry>,
  onOpenUserProfile: (String) -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp)
  ) {
    Spacer(modifier = Modifier.height(4.dp))

    // Top CP Banner: "Top CP", "Best Couples & True Love Connection"
    TopCpBanner()

    Spacer(modifier = Modifier.height(14.dp))

    if (couples.isEmpty()) {
      EmptyRankingState(
        icon = Icons.Default.Favorite,
        title = "No CP Couple Data Available Yet",
        description = "Couples who connect in CP Space will be featured here."
      )
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
      ) {
        // Top 3 Podium Cards
        item {
          Text(
            text = "Sweetest Couples",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
          )
          Spacer(modifier = Modifier.height(8.dp))
        }

        items(couples) { couple ->
          CpRankCard(
            couple = couple,
            onOpenUserProfile = onOpenUserProfile
          )
          Spacer(modifier = Modifier.height(12.dp))
        }
      }
    }
  }
}

@Composable
private fun TopCpBanner() {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .background(
        Brush.horizontalGradient(
          colors = listOf(
            Color(0xFF4A0033),
            Color(0xFF2E0854),
            Color(0xFF160E36)
          )
        )
      )
      .border(1.dp, Color(0x66FF2A85), RoundedCornerShape(18.dp))
      .padding(16.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Top CP",
          color = Color.White,
          fontSize = 20.sp,
          fontWeight = FontWeight.Black
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "Best Couples • True Love Connection",
          color = NeonPink,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold
        )
        Text(
          text = "Celebrating the most devoted bonds in Priya Live",
          color = Color(0xFF94A3B8),
          fontSize = 11.sp
        )
      }

      // Winged Heart Icon Box
      Box(
        modifier = Modifier
          .size(54.dp)
          .clip(CircleShape)
          .background(Color(0x33FF2A85))
          .border(1.5.dp, NeonPink, CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Favorite,
          contentDescription = "CP Heart",
          tint = NeonPink,
          modifier = Modifier.size(30.dp)
        )
      }
    }
  }
}

@Composable
private fun CpRankCard(
  couple: CpLeaderboardEntry,
  onOpenUserProfile: (String) -> Unit
) {
  val borderColor = when (couple.rank) {
    1 -> NeonGold
    2 -> SilverColor
    3 -> BronzeColor
    else -> Color(0x408A2BE2)
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(CardBg)
      .border(1.dp, borderColor, RoundedCornerShape(20.dp))
      .padding(14.dp)
      .testTag("cp_card_${couple.rank}")
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Header: Rank Badge + CP Level
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier
              .size(24.dp)
              .clip(CircleShape)
              .background(borderColor),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "${couple.rank}",
              color = Color.Black,
              fontSize = 12.sp,
              fontWeight = FontWeight.Black
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Rank #${couple.rank}",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
          )
        }

        // CP Level Pill
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x33FF2A85))
            .border(1.dp, NeonPink, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
          Text(
            text = "Lv.${couple.cpLevel} CP",
            color = NeonPink,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Center: Interlocking Avatars & Names
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        // User 1
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .weight(1f)
            .clickable { onOpenUserProfile(couple.user1Id) }
        ) {
          Box(
            modifier = Modifier
              .size(54.dp)
              .clip(CircleShape)
              .border(2.dp, NeonCyan, CircleShape),
            contentAlignment = Alignment.Center
          ) {
            if (!couple.user1AvatarUri.isNullOrBlank()) {
              AsyncImage(
                model = couple.user1AvatarUri,
                contentDescription = couple.user1Name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
            } else {
              androidx.compose.foundation.Image(
                painter = painterResource(id = couple.user1AvatarRes),
                contentDescription = couple.user1Name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = couple.user1Name,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "ID: ${couple.user1Id}",
            color = NeonCyan,
            fontSize = 10.sp
          )
        }

        // Interlocking Heart in Center
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color(0x40FF2A85))
            .border(1.dp, NeonPink, CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = "Love",
            tint = NeonPink,
            modifier = Modifier.size(20.dp)
          )
        }

        // User 2
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .weight(1f)
            .clickable { onOpenUserProfile(couple.user2Id) }
        ) {
          Box(
            modifier = Modifier
              .size(54.dp)
              .clip(CircleShape)
              .border(2.dp, NeonPink, CircleShape),
            contentAlignment = Alignment.Center
          ) {
            if (!couple.user2AvatarUri.isNullOrBlank()) {
              AsyncImage(
                model = couple.user2AvatarUri,
                contentDescription = couple.user2Name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
            } else {
              androidx.compose.foundation.Image(
                painter = painterResource(id = couple.user2AvatarRes),
                contentDescription = couple.user2Name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
              )
            }
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = couple.user2Name,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = "ID: ${couple.user2Id}",
            color = NeonPink,
            fontSize = 10.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Bottom Row: CP Score & Days Together
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0x221E1B4B))
          .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = NeonGold,
            modifier = Modifier.size(14.dp)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${couple.cpScore} Love Points",
            color = NeonGold,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
        }

        Text(
          text = "${couple.daysTogether} Days Together",
          color = Color(0xFF94A3B8),
          fontSize = 11.sp
        )
      }
    }
  }
}

// ==========================================
// SHARED COMPONENTS
// ==========================================

@Composable
private fun CrownGraphic(
  color: Color,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier) {
    val path = Path().apply {
      moveTo(0f, size.height)
      lineTo(size.width, size.height)
      lineTo(size.width, size.height * 0.35f)
      lineTo(size.width * 0.75f, size.height * 0.6f)
      lineTo(size.width * 0.5f, 0f)
      lineTo(size.width * 0.25f, size.height * 0.6f)
      lineTo(0f, size.height * 0.35f)
      close()
    }
    drawPath(path = path, color = color, style = Fill)
  }
}

@Composable
private fun EmptyRankingState(
  icon: ImageVector,
  title: String,
  description: String
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(Color(0x221E1B4B))
        .border(1.dp, Color(0x3300E5FF), RoundedCornerShape(24.dp))
        .padding(32.dp)
    ) {
      Box(
        modifier = Modifier
          .size(72.dp)
          .clip(CircleShape)
          .background(Color(0x2200E5FF))
          .border(1.5.dp, NeonCyan.copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = NeonCyan,
          modifier = Modifier.size(36.dp)
        )
      }

      Spacer(modifier = Modifier.height(16.dp))

      Text(
        text = title,
        color = Color.White,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = description,
        color = Color(0xFF94A3B8),
        fontSize = 12.sp,
        textAlign = TextAlign.Center,
        lineHeight = 18.sp
      )
    }
  }
}
