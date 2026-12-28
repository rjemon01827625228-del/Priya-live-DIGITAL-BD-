package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.PriyaBrandedLoader
import com.example.ui.components.PriyaLoaderSize
import com.example.ui.storage.ActiveLiveRoom
import com.example.ui.storage.LiveRoomStorage
import com.example.ui.storage.LocalImageStorage
import com.example.ui.storage.SavedAudioRoom
import com.example.ui.storage.UserFullProfile
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPinkBright
import kotlinx.coroutines.delay

data class SearchAggregationResult(
  val liveRooms: List<ActiveLiveRoom>,
  val partyRooms: List<SavedAudioRoom>,
  val users: List<UserFullProfile>
)

object RoomAndUserSearchHelper {
  fun searchLocally(
    query: String,
    liveRooms: List<ActiveLiveRoom>,
    partyRooms: List<SavedAudioRoom>,
    users: List<UserFullProfile>
  ): SearchAggregationResult {
    val cleanQuery = query.trim().lowercase()
    val digitsOnly = query.trim().filter { it.isDigit() }

    if (cleanQuery.isEmpty()) {
      return SearchAggregationResult(
        liveRooms = liveRooms,
        partyRooms = partyRooms,
        users = users
      )
    }

    val matchedLive = liveRooms.filter { room ->
      room.roomId.lowercase().contains(cleanQuery) ||
        room.hostUserId.lowercase().contains(cleanQuery) ||
        room.hostName.lowercase().contains(cleanQuery) ||
        room.roomTitle.lowercase().contains(cleanQuery) ||
        (digitsOnly.isNotEmpty() && (room.roomId.contains(digitsOnly) || room.hostUserId.contains(digitsOnly)))
    }

    val matchedParty = partyRooms.filter { room ->
      room.id.lowercase().contains(cleanQuery) ||
        room.creatorUserId.lowercase().contains(cleanQuery) ||
        room.creatorUserName.lowercase().contains(cleanQuery) ||
        room.title.lowercase().contains(cleanQuery) ||
        (digitsOnly.isNotEmpty() && (room.id.contains(digitsOnly) || room.creatorUserId.contains(digitsOnly)))
    }

    val matchedUsers = users.filter { user ->
      user.userId.lowercase().contains(cleanQuery) ||
        user.displayUserId.lowercase().contains(cleanQuery) ||
        user.username.lowercase().contains(cleanQuery) ||
        (digitsOnly.isNotEmpty() && (user.userId.contains(digitsOnly) || user.displayUserId.contains(digitsOnly)))
    }.sortedWith(
      compareByDescending<UserFullProfile> { user ->
        user.displayUserId.equals(query.trim(), ignoreCase = true) ||
          user.userId.equals(query.trim(), ignoreCase = true) ||
          (digitsOnly.isNotEmpty() && (user.userId == digitsOnly || user.displayUserId == digitsOnly))
      }.thenByDescending { user ->
        user.username.startsWith(query.trim(), ignoreCase = true)
      }
    )

    return SearchAggregationResult(
      liveRooms = matchedLive,
      partyRooms = matchedParty,
      users = matchedUsers
    )
  }

  fun search(context: Context, query: String): SearchAggregationResult {
    val live = LiveRoomStorage.getActiveRooms(context)
    val party = UserRoomStorage.getAllActiveRooms(context)
    val users = UserProfileStorage.getSearchableUsers(context, "")
    return searchLocally(query, live, party, users)
  }
}

@Composable
fun RoomAndUserSearchScreen(
  initialScope: String = "ALL",
  onBack: () -> Unit,
  onOpenLiveRoom: (ActiveLiveRoom) -> Unit,
  onOpenPartyRoom: (SavedAudioRoom) -> Unit,
  onOpenUserProfile: (String) -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  BackHandler { onBack() }

  var query by remember { mutableStateOf("") }
  var selectedScope by remember(initialScope) {
    mutableStateOf(initialScope.uppercase().takeIf { it in listOf("ALL", "LIVE", "PARTY", "USERS") } ?: "ALL")
  }

  val syncedLiveRooms by LiveRoomStorage.activeRoomsFlow.collectAsStateWithLifecycle()
  val hasLiveSync by LiveRoomStorage.hasInitialSync.collectAsStateWithLifecycle()
  val syncedPartyRooms by UserRoomStorage.allActiveRoomsFlow.collectAsStateWithLifecycle()
  val hasPartySync by UserRoomStorage.hasInitialSync.collectAsStateWithLifecycle()
  val profileSignal by UserProfileStorage.profileUpdateSignal.collectAsStateWithLifecycle()

  LaunchedEffect(Unit) {
    LiveRoomStorage.startActiveLiveRoomsSync(context)
    UserRoomStorage.startActiveRoomsSync(context)
  }

  val allLiveRooms = remember(syncedLiveRooms, hasLiveSync, query) {
    if (hasLiveSync || syncedLiveRooms.isNotEmpty()) syncedLiveRooms else LiveRoomStorage.getActiveRooms(context)
  }
  val allPartyRooms = remember(syncedPartyRooms, hasPartySync, query) {
    if (hasPartySync || syncedPartyRooms.isNotEmpty()) syncedPartyRooms else UserRoomStorage.getAllActiveRooms(context)
  }
  val localUsers = remember(profileSignal, query) {
    UserProfileStorage.getSearchableUsers(context, "")
  }

  var remotePidUser by remember { mutableStateOf<UserFullProfile?>(null) }
  var remoteDirectoryUsers by remember { mutableStateOf<List<UserFullProfile>>(emptyList()) }
  var isLookingUpPid by remember { mutableStateOf(false) }

  LaunchedEffect(query) {
    val trimmed = query.trim()
    val cleanDigits = trimmed.filter { it.isDigit() }
    if (trimmed.length >= 2) {
      isLookingUpPid = true
      delay(180L)
      com.example.firebase.FirebaseServiceBridge.searchUsersInRtdb(context, trimmed, limit = 30) { hits ->
        remoteDirectoryUsers = hits
        if (cleanDigits.isEmpty() || cleanDigits != trimmed) {
          isLookingUpPid = false
        }
      }
      if (cleanDigits.isNotEmpty() && cleanDigits == trimmed) {
        UserProfileStorage.fetchUserProfileFromFirestore(context, cleanDigits) { fetched ->
          val isRealProfile = fetched.username != "User_${fetched.userId}" || fetched.authId.isNotBlank() || fetched.coinBalance > 0L
          remotePidUser = if (isRealProfile || localUsers.any { it.userId == fetched.userId }) fetched else null
          isLookingUpPid = false
        }
      } else {
        remotePidUser = null
      }
    } else {
      remotePidUser = null
      remoteDirectoryUsers = emptyList()
      isLookingUpPid = false
    }
  }

  val mergedUsers = remember(localUsers, remotePidUser, remoteDirectoryUsers) {
    val byId = LinkedHashMap<String, UserFullProfile>()
    remotePidUser?.let { byId[it.userId] = it }
    remoteDirectoryUsers.forEach { byId.putIfAbsent(it.userId, it) }
    localUsers.forEach { byId.putIfAbsent(it.userId, it) }
    byId.values.toList()
  }

  val results = remember(query, allLiveRooms, allPartyRooms, mergedUsers) {
    RoomAndUserSearchHelper.searchLocally(
      query = query,
      liveRooms = allLiveRooms,
      partyRooms = allPartyRooms,
      users = mergedUsers
    )
  }

  val visibleLiveRooms = if (selectedScope == "ALL" || selectedScope == "LIVE") results.liveRooms else emptyList()
  val visiblePartyRooms = if (selectedScope == "ALL" || selectedScope == "PARTY") results.partyRooms else emptyList()
  val visibleUsers = if (selectedScope == "ALL" || selectedScope == "USERS") results.users else emptyList()

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF02000E))
      .testTag("global_search_screen")
  ) {
    androidx.compose.foundation.Image(
      painter = androidx.compose.ui.res.painterResource(id = com.erlive.app.R.drawable.bg_main_cyber_skin),
      contentDescription = null,
      contentScale = androidx.compose.ui.layout.ContentScale.Crop,
      modifier = Modifier.matchParentSize()
    )
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
    ) {
      // Top Search Bar Header
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color(0x22FFFFFF))
            .testTag("search_back_button")
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White
          )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
          modifier = Modifier
            .weight(1f)
            .height(44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF1A0636))
            .border(
              1.4.dp,
              Brush.horizontalGradient(listOf(NeonCyan, NeonPink)),
              RoundedCornerShape(22.dp)
            )
            .padding(horizontal = 14.dp),
          contentAlignment = Alignment.CenterStart
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Filled.Search,
              contentDescription = null,
              tint = NeonCyan,
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
              BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(NeonCyan),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("global_search_input"),
                decorationBox = { inner ->
                  if (query.isEmpty()) {
                    Text(
                      text = "Search ID / PID, Room ID, or Name...",
                      color = Color.White.copy(alpha = 0.5f),
                      fontSize = 13.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  inner()
                }
              )
            }
            if (query.isNotEmpty()) {
              IconButton(
                onClick = { query = "" },
                modifier = Modifier.size(28.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Clear search",
                  tint = Color.White.copy(alpha = 0.75f),
                  modifier = Modifier.size(16.dp)
                )
              }
            }
          }
        }
      }

      // Scope Filter Pills
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        listOf(
          "ALL" to "All",
          "LIVE" to "Live Rooms",
          "PARTY" to "Party Rooms",
          "USERS" to "Users & IDs"
        ).forEach { (scopeKey, label) ->
          val selected = selectedScope == scopeKey
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(16.dp))
              .background(
                if (selected) Brush.horizontalGradient(listOf(NeonPink, Color(0xFF7C4DFF)))
                else Brush.horizontalGradient(listOf(Color(0x22FFFFFF), Color(0x16FFFFFF)))
              )
              .border(
                1.dp,
                if (selected) NeonCyan else Color(0x33FFFFFF),
                RoundedCornerShape(16.dp)
              )
              .clickable { selectedScope = scopeKey }
              .padding(horizontal = 14.dp, vertical = 7.dp)
              .testTag("search_scope_$scopeKey")
          ) {
            Text(
              text = label,
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
          }
        }
      }

      if (isLookingUpPid) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically
        ) {
          PriyaBrandedLoader(loaderSize = PriyaLoaderSize.BUTTON, label = null, showLogo = false)
          Spacer(modifier = Modifier.width(8.dp))
          Text("Looking up ID...", color = NeonCyan, fontSize = 12.sp)
        }
      }

      // Results List
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (visibleUsers.isNotEmpty()) {
          item(key = "header_users") {
            SearchSectionHeader(
              title = "Users (${visibleUsers.size})",
              accent = NeonGold
            )
          }
          items(visibleUsers, key = { "user_${it.userId}" }) { user ->
            SearchUserResultCard(
              profile = user,
              onClick = { onOpenUserProfile(user.userId) }
            )
          }
        }

        if (visibleLiveRooms.isNotEmpty()) {
          item(key = "header_live") {
            SearchSectionHeader(
              title = "Live Rooms (${visibleLiveRooms.size})",
              accent = NeonPinkBright
            )
          }
          items(visibleLiveRooms, key = { "live_${it.roomId}" }) { liveRoom ->
            SearchLiveRoomResultCard(
              room = liveRoom,
              onClick = { onOpenLiveRoom(liveRoom) }
            )
          }
        }

        if (visiblePartyRooms.isNotEmpty()) {
          item(key = "header_party") {
            SearchSectionHeader(
              title = "Party Rooms (${visiblePartyRooms.size})",
              accent = NeonCyan
            )
          }
          items(visiblePartyRooms, key = { "party_${it.id}" }) { partyRoom ->
            SearchPartyRoomResultCard(
              room = partyRoom,
              onClick = { onOpenPartyRoom(partyRoom) }
            )
          }
        }

        if (visibleUsers.isEmpty() && visibleLiveRooms.isEmpty() && visiblePartyRooms.isEmpty() && !isLookingUpPid) {
          item(key = "empty_state") {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 48.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF15032B))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(20.dp))
                .padding(24.dp),
              contentAlignment = Alignment.Center
            ) {
              Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                  imageVector = Icons.Filled.Search,
                  contentDescription = null,
                  tint = NeonCyan,
                  modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = if (query.isBlank()) "Enter a user ID, room ID, or name" else "No matching rooms or IDs found",
                  color = Color.White,
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "Search active Live rooms, Voice Party boards, and user PIDs.",
                  color = Color.White.copy(alpha = 0.65f),
                  fontSize = 12.sp
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SearchSectionHeader(title: String, accent: Color) {
  Text(
    text = title,
    color = accent,
    fontSize = 12.sp,
    fontWeight = FontWeight.ExtraBold,
    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
  )
}

@Composable
private fun SearchUserResultCard(
  profile: UserFullProfile,
  onClick: () -> Unit
) {
  val context = LocalContext.current
  val model = LocalImageStorage.resolveImageModel(
    context = context,
    candidateUri = profile.profileImageUri,
    imageType = LocalImageStorage.ImageType.PROFILE,
    entityId = profile.userId,
    defaultFallbackRes = R.drawable.img_streamer_girl
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(Color(0xFF16042E))
      .border(1.dp, Brush.horizontalGradient(listOf(NeonGold, NeonPink)), RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(12.dp)
      .testTag("search_result_user_${profile.userId}"),
    verticalAlignment = Alignment.CenterVertically
  ) {
    AsyncImage(
      model = model,
      contentDescription = profile.username,
      modifier = Modifier
        .size(46.dp)
        .clip(CircleShape)
        .border(1.5.dp, NeonGold, CircleShape),
      contentScale = ContentScale.Crop,
      error = painterResource(id = R.drawable.img_streamer_girl),
      fallback = painterResource(id = R.drawable.img_streamer_girl)
    )
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "${profile.countryFlag} ${profile.username}".trim(),
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = "ID: ${profile.displayUserId.ifBlank { profile.userId }}  •  ${profile.levelBadge}",
        color = NeonCyan,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium
      )
    }
    Icon(
      imageVector = Icons.Filled.Person,
      contentDescription = "View Profile",
      tint = NeonGold,
      modifier = Modifier.size(18.dp)
    )
  }
}

@Composable
private fun SearchLiveRoomResultCard(
  room: ActiveLiveRoom,
  onClick: () -> Unit
) {
  val context = LocalContext.current
  val model = LocalImageStorage.resolveImageModel(
    context = context,
    candidateUri = room.coverUri ?: room.hostAvatarUri,
    imageType = LocalImageStorage.ImageType.ROOM_COVER,
    entityId = room.roomId,
    defaultFallbackRes = room.hostAvatarRes
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(Color(0xFF1A0533))
      .border(1.dp, Brush.horizontalGradient(listOf(NeonPinkBright, NeonCyan)), RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(12.dp)
      .testTag("search_result_live_${room.roomId}"),
    verticalAlignment = Alignment.CenterVertically
  ) {
    AsyncImage(
      model = model,
      contentDescription = room.roomTitle,
      modifier = Modifier
        .size(48.dp)
        .clip(RoundedCornerShape(12.dp))
        .border(1.5.dp, NeonPinkBright, RoundedCornerShape(12.dp)),
      contentScale = ContentScale.Crop,
      error = painterResource(id = room.hostAvatarRes),
      fallback = painterResource(id = room.hostAvatarRes)
    )
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = room.roomTitle.ifBlank { "${room.hostName}'s Live" },
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Text(
        text = "Host: ${room.hostName} • Room ID: ${room.roomId} • Host ID: ${room.hostUserId}",
        color = Color.White.copy(alpha = 0.72f),
        fontSize = 11.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(8.dp))
        .background(Color(0xFFFF1744))
        .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.LiveTv, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text("LIVE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
      }
    }
  }
}

@Composable
private fun SearchPartyRoomResultCard(
  room: SavedAudioRoom,
  onClick: () -> Unit
) {
  val context = LocalContext.current
  val model = LocalImageStorage.resolveImageModel(
    context = context,
    candidateUri = room.coverUriString,
    imageType = LocalImageStorage.ImageType.ROOM_COVER,
    entityId = room.id,
    defaultFallbackRes = R.drawable.img_profile_max
  )

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .background(Color(0xFF10072E))
      .border(1.dp, Brush.horizontalGradient(listOf(NeonCyan, Color(0xFF7C4DFF))), RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(12.dp)
      .testTag("search_result_party_${room.id}"),
    verticalAlignment = Alignment.CenterVertically
  ) {
    AsyncImage(
      model = model,
      contentDescription = room.title,
      modifier = Modifier
        .size(48.dp)
        .clip(RoundedCornerShape(12.dp))
        .border(1.5.dp, NeonCyan, RoundedCornerShape(12.dp)),
      contentScale = ContentScale.Crop,
      error = painterResource(id = R.drawable.img_profile_max),
      fallback = painterResource(id = R.drawable.img_profile_max)
    )
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = room.title.ifBlank { "Chat Party Room" },
          color = Color.White,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f, fill = false)
        )
        if (room.isLocked) {
          Spacer(modifier = Modifier.width(6.dp))
          Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = NeonGold, modifier = Modifier.size(13.dp))
        }
      }
      Text(
        text = "Host: ${room.creatorUserName.ifBlank { "Host" }} • Room ID: ${room.id} • Host ID: ${room.creatorUserId}",
        color = Color.White.copy(alpha = 0.72f),
        fontSize = 11.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(8.dp))
        .background(Color(0x3300E5FF))
        .border(1.dp, NeonCyan, RoundedCornerShape(8.dp))
        .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Mic, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(12.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text("PARTY", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Black)
      }
    }
  }
}
