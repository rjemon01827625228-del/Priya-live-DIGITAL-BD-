package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.storage.AgencyInviteMessage
import com.example.ui.storage.CpConnectionStorage
import com.example.ui.storage.CpInviteItem
import com.example.ui.storage.LocalChatStorage
import com.example.ui.storage.LocalConversationSummary
import com.example.ui.storage.LocalImageStorage
import com.example.ui.storage.SocialAgencyStorage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.PriyaLoadErrorBanner
import com.example.ui.components.PriyaPullToRefreshBox
import com.example.ui.components.PriyaSectionLoadingState
import com.example.ui.loading.PriyaLoadingManager
import com.example.ui.loading.PriyaLoadingScreens
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPinkBright
import com.example.ui.theme.TextMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class ChatConversation(
  val id: String,
  val name: String,
  val avatarRes: Int = R.drawable.img_profile_max,
  val avatarUri: String? = null,
  val flagEmoji: String = "🇧🇩",
  val isItalic: Boolean = false,
  val lastMessage: String = "",
  val unreadCount: Int = 0
)

@Composable
fun MessageInboxScreen(
  onChatClick: (ChatConversation) -> Unit,
  onHelplineClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val activeId = SocialAgencyStorage.getActiveUserId(context)
  var pendingInvites by remember {
    mutableStateOf(SocialAgencyStorage.getPendingInvitesForUser(context, activeId))
  }
  var pendingCpInvites by remember {
    mutableStateOf(CpConnectionStorage.getPendingInvitesForUser(context, activeId))
  }
  var selectedFilter by remember { mutableStateOf("All") }
  val chatTick by LocalChatStorage.chatUpdateNotifier.collectAsStateWithLifecycle()
  var realConversations by remember(activeId, chatTick) {
    mutableStateOf<List<LocalConversationSummary>>(
      LocalChatStorage.getConversationSummaries(context, activeId)
    )
  }
  var onlineUsers by remember { mutableStateOf<List<com.example.ui.storage.UserFullProfile>>(emptyList()) }
  var showNewChatDialog by remember { mutableStateOf(false) }
  val userNotifications by SocialAgencyStorage.userNotifications.collectAsStateWithLifecycle()

  val coroutineScope = rememberCoroutineScope()
  val allScreenStates by PriyaLoadingManager.Global.screenStates.collectAsStateWithLifecycle()
  val screenLoadState = allScreenStates[PriyaLoadingScreens.MESSAGES] ?: com.example.ui.loading.ScreenLoadState()

  fun triggerRefresh(isUserRefresh: Boolean) {
    val started = PriyaLoadingManager.Global.beginScreenLoad(
      screenKey = PriyaLoadingScreens.MESSAGES,
      hasCachedData = realConversations.isNotEmpty() || pendingInvites.isNotEmpty() || pendingCpInvites.isNotEmpty(),
      isRefresh = isUserRefresh
    )
    if (!started) return
    coroutineScope.launch {
      try {
        delay(240L)
        realConversations = LocalChatStorage.getConversationSummaries(context, activeId)
        pendingInvites = SocialAgencyStorage.getPendingInvitesForUser(context, activeId)
        pendingCpInvites = CpConnectionStorage.getPendingInvitesForUser(context, activeId)
        PriyaLoadingManager.Global.completeScreenLoad(PriyaLoadingScreens.MESSAGES, hasMore = false)
      } catch (t: Throwable) {
        PriyaLoadingManager.Global.failScreenLoad(PriyaLoadingScreens.MESSAGES, t)
      }
    }
  }

  LaunchedEffect(activeId) {
    LocalChatStorage.startRtdbInboxSync(context, activeId)
    triggerRefresh(isUserRefresh = false)
  }

  DisposableEffect(activeId) {
    realConversations = LocalChatStorage.getConversationSummaries(context, activeId)
    pendingInvites = SocialAgencyStorage.getPendingInvitesForUser(context, activeId)
    pendingCpInvites = CpConnectionStorage.getPendingInvitesForUser(context, activeId)
    val stopOnline = com.example.firebase.FirebaseServiceBridge.observeOnlineUsersInRtdb(context, activeId) { remoteOnline ->
      onlineUsers = remoteOnline
    }
    onDispose {
      stopOnline()
    }
  }

  val displayChats = remember(realConversations, onlineUsers, selectedFilter, activeId) {
    when (selectedFilter) {
      "Unread" -> realConversations.filter { it.unreadCount > 0 }.map { summary ->
        ChatConversation(
          id = summary.peerUserId,
          name = summary.peerName.ifBlank { "User_${summary.peerUserId}" },
          avatarUri = summary.peerAvatarUri,
          flagEmoji = summary.peerFlag.ifBlank { "🇧🇩" },
          lastMessage = summary.lastMessage,
          unreadCount = summary.unreadCount
        )
      }
      "Online" -> {
        val localKnown = com.example.ui.storage.UserProfileStorage.getSearchableUsers(context)
          .filter { it.userId != activeId && !com.example.ui.storage.UserProfileStorage.isGuestUser(context, it.userId) }
        val mergedOnline = (onlineUsers + localKnown).distinctBy { it.userId }
        mergedOnline.map { u ->
          val existing = realConversations.firstOrNull { it.peerUserId == u.userId }
          ChatConversation(
            id = u.userId,
            name = u.username.ifBlank { "User_${u.userId}" },
            avatarUri = u.profileImageUri,
            flagEmoji = u.countryFlag.ifBlank { "🇧🇩" },
            lastMessage = existing?.lastMessage?.takeIf { it.isNotBlank() } ?: "Tap to start chatting • ID: ${u.displayUserId}",
            unreadCount = existing?.unreadCount ?: 0
          )
        }
      }
      else -> realConversations.map { summary ->
        ChatConversation(
          id = summary.peerUserId,
          name = summary.peerName.ifBlank { "User_${summary.peerUserId}" },
          avatarUri = summary.peerAvatarUri,
          flagEmoji = summary.peerFlag.ifBlank { "🇧🇩" },
          lastMessage = summary.lastMessage,
          unreadCount = summary.unreadCount
        )
      }
    }
  }

  val topSafePadding = com.example.ui.components.rememberResponsiveTopBarPadding(extraTopSpacing = 12.dp)

  PriyaPullToRefreshBox(
    isRefreshing = screenLoadState.isRefreshing,
    onRefresh = { triggerRefresh(isUserRefresh = true) },
    modifier = modifier.fillMaxSize()
  ) {
  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topSafePadding, bottom = 90.dp)
  ) {
    // 1. Exact "Message" Title Logo + New Chat by PID
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Image(
          painter = painterResource(id = R.drawable.header_message_title),
          contentDescription = "Message",
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .weight(1f, fill = false)
            .heightIn(max = 52.dp)
            .aspectRatio(4.1615f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
          onClick = { showNewChatDialog = true },
          shape = RoundedCornerShape(18.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("new_chat_by_pid_btn")
        ) {
          Text("New Chat", color = NeonCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
      }
    }

    // 2. Exact Status Filter Buttons: [All], [Online], [Unread]
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        ExactMessageFilterButton(
          resId = R.drawable.btn_msg_filter_all,
          contentDescription = "All",
          aspect = 2.3605f,
          isSelected = selectedFilter == "All",
          tag = "msg_filter_all",
          onClick = { selectedFilter = "All" },
          modifier = Modifier.weight(1f)
        )

        ExactMessageFilterButton(
          resId = R.drawable.btn_msg_filter_online,
          contentDescription = "Online",
          aspect = 2.3099f,
          isSelected = selectedFilter == "Online",
          tag = "msg_filter_online",
          onClick = { selectedFilter = "Online" },
          modifier = Modifier.weight(1f)
        )

        ExactMessageFilterButton(
          resId = R.drawable.btn_msg_filter_unread,
          contentDescription = "Unread",
          aspect = 2.3158f,
          isSelected = selectedFilter == "Unread",
          tag = "msg_filter_unread",
          onClick = { selectedFilter = "Unread" },
          modifier = Modifier.weight(1f)
        )
      }
    }

    // 3. Exact Top Pinned Banner Button: "OFFICIAL HELPLINE"
    item {
      ExactOfficialHelplineBanner(
        onClick = onHelplineClick
      )
      Spacer(modifier = Modifier.height(14.dp))
    }

    // CP Invitations (if any pending for active user)
    if (pendingCpInvites.isNotEmpty()) {
      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "CP PROPOSALS & INVITATIONS (${pendingCpInvites.size})",
            color = Color(0xFFFF4081),
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
          )

          pendingCpInvites.forEach { cpInvite ->
            CpInviteCard(
              invite = cpInvite,
              onAccept = {
                val ok = CpConnectionStorage.respondToCpInvite(context, cpInvite.inviteId, true)
                pendingCpInvites = CpConnectionStorage.getPendingInvitesForUser(context, activeId)
                if (ok) {
                  Toast.makeText(context, "CP Proposal accepted! You and ${cpInvite.senderName} are now CP Partners! 💖", Toast.LENGTH_LONG).show()
                }
              },
              onReject = {
                CpConnectionStorage.respondToCpInvite(context, cpInvite.inviteId, false)
                pendingCpInvites = CpConnectionStorage.getPendingInvitesForUser(context, activeId)
                Toast.makeText(context, "CP Proposal declined.", Toast.LENGTH_SHORT).show()
              }
            )
          }
        }
      }
    }

    // Agency Invitations (if any pending for active user)
    if (pendingInvites.isNotEmpty()) {
      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "AGENCY INVITATIONS (${pendingInvites.size})",
            color = Color(0xFFFFD700),
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
          )

          pendingInvites.forEach { invite ->
            AgencyInviteCard(
              invite = invite,
              onAccept = {
                SocialAgencyStorage.respondToInvitation(context, invite.inviteId, true)
                pendingInvites = SocialAgencyStorage.getPendingInvitesForUser(context, activeId)
                Toast.makeText(context, "Joined ${invite.agencyName} as Official Host!", Toast.LENGTH_SHORT).show()
              },
              onReject = {
                SocialAgencyStorage.respondToInvitation(context, invite.inviteId, false)
                pendingInvites = SocialAgencyStorage.getPendingInvitesForUser(context, activeId)
                Toast.makeText(context, "Invitation declined", Toast.LENGTH_SHORT).show()
              }
            )
          }
        }
      }
    }

    // Recent Real-Time Notifications (Follows, Rewards, Alerts)
    if (userNotifications.isNotEmpty()) {
      item {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = "NOTIFICATIONS (${userNotifications.size})",
            color = Color(0xFF00E5FF),
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
          )
          userNotifications.take(5).forEach { notif ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color(0xFF1A0736).copy(alpha = 0.88f),
              border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.35f)),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("inbox_notification_item_${notif.notificationId}")
            ) {
              Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                  text = notif.title,
                  color = Color(0xFF00E5FF),
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold
                )
                if (notif.message.isNotBlank()) {
                  Text(
                    text = notif.message,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
        }
      }
    }

    screenLoadState.error?.let { loadErr ->
      item {
        PriyaLoadErrorBanner(
          error = loadErr,
          onRetry = { triggerRefresh(isUserRefresh = true) }
        )
      }
    }

    // 4. Real-time Chats (Clean empty area when no messages exist)
    if (screenLoadState.isInitialLoading && displayChats.isEmpty()) {
      item {
        PriyaSectionLoadingState(label = "Loading messages...")
      }
    } else if (displayChats.isNotEmpty()) {
      items(displayChats, key = { it.id }) { chat ->
        ChatRowCard(
          chat = chat,
          onClick = { onChatClick(chat) },
          modifier = Modifier.testTag("chat_row_${chat.id}")
        )
        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }
  }

  if (showNewChatDialog) {
    var targetPidInput by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    androidx.compose.material3.AlertDialog(
      onDismissRequest = { if (!searching) showNewChatDialog = false },
      containerColor = Color(0xFF16042E),
      title = { Text("Start Direct Message", color = Color.White, fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Enter User PID to start chatting:", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
          androidx.compose.material3.OutlinedTextField(
            value = targetPidInput,
            onValueChange = { targetPidInput = it },
            label = { Text("User PID / ID") },
            singleLine = true,
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
              focusedBorderColor = NeonCyan,
              unfocusedBorderColor = NeonPink,
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White
            )
          )
        }
      },
      confirmButton = {
        Button(
          enabled = !searching && targetPidInput.trim().isNotBlank(),
          onClick = {
            val cleanTarget = com.example.ui.storage.UserProfileStorage.resolveUidByAnyId(context, targetPidInput.trim())
            if (cleanTarget.isBlank() || cleanTarget == activeId) {
              Toast.makeText(context, "Enter a valid recipient PID.", Toast.LENGTH_SHORT).show()
              return@Button
            }
            searching = true
            coroutineScope.launch {
              val remote = com.example.firebase.FirebaseServiceBridge.fetchUserProfileSnapshotInRtdb(context, cleanTarget)
              val local = com.example.ui.storage.UserProfileStorage.getProfileForUser(context, cleanTarget)
              val resolvedName = (remote?.get("username") as? String)?.takeIf { it.isNotBlank() }
                ?: local.username.takeIf { it.isNotBlank() && it != "User_$cleanTarget" }
                ?: "User_$cleanTarget"
              val resolvedAvatar = (remote?.get("profileImageUri") as? String)?.takeIf { it.isNotBlank() }
                ?: local.profileImageUri
              val resolvedFlag = (remote?.get("countryFlag") as? String)?.takeIf { it.isNotBlank() }
                ?: local.countryFlag.ifBlank { "🇧🇩" }
              searching = false
              showNewChatDialog = false
              onChatClick(
                ChatConversation(
                  id = cleanTarget,
                  name = resolvedName,
                  avatarUri = resolvedAvatar,
                  flagEmoji = resolvedFlag
                )
              )
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
        ) {
          Text(if (searching) "Finding..." else "Open Chat", color = Color.Black, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        OutlinedButton(onClick = { showNewChatDialog = false }) {
          Text("Cancel", color = Color.White)
        }
      }
    )
  }
}

@Composable
private fun ExactMessageFilterButton(
  resId: Int,
  contentDescription: String,
  aspect: Float,
  isSelected: Boolean,
  tag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = when {
      isPressed -> 0.93f
      isSelected -> 1.02f
      else -> 0.96f
    },
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "msg_filter_scale_$tag"
  )
  val alpha by animateFloatAsState(
    targetValue = if (isSelected) 1f else 0.72f,
    label = "msg_filter_alpha_$tag"
  )

  Box(
    modifier = modifier
      .heightIn(min = 48.dp)
      .aspectRatio(aspect)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
      }
      .semantics {
        this.contentDescription = contentDescription
        this.role = Role.Button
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
    if (isSelected) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 2.dp)
          .fillMaxWidth(0.55f)
          .height(2.5.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(
            Brush.horizontalGradient(
              listOf(Color.Transparent, NeonCyan, Color.Transparent)
            )
          )
      )
    }
  }
}

@Composable
private fun ExactOfficialHelplineBanner(
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.96f else 1f,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium
    ),
    label = "official_helpline_scale"
  )

  Box(
    modifier = modifier
      .fillMaxWidth()
      .aspectRatio(4.5746f)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .semantics {
        this.contentDescription = "OFFICIAL HELPLINE"
        this.role = Role.Button
      }
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      )
      .testTag("official_helpline_card"),
    contentAlignment = Alignment.Center
  ) {
    Image(
      painter = painterResource(id = R.drawable.btn_msg_official_helpline),
      contentDescription = null,
      contentScale = ContentScale.Fit,
      modifier = Modifier.fillMaxSize()
    )
  }
}

@Composable
fun ChatRowCard(
  chat: ChatConversation,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  val context = LocalContext.current
  val resolvedAvatar = remember(chat.avatarUri, chat.id) {
    LocalImageStorage.resolveImageModel(
      context = context,
      candidateUri = chat.avatarUri,
      imageType = LocalImageStorage.ImageType.PROFILE,
      entityId = chat.id,
      defaultFallbackRes = R.drawable.img_profile_max
    )
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(28.dp))
      .border(
        width = 1.6.dp,
        brush = Brush.horizontalGradient(
          listOf(
            NeonCyan.copy(alpha = 0.8f),
            Color(0xFF8A00D4),
            NeonPink.copy(alpha = 0.8f)
          )
        ),
        shape = RoundedCornerShape(28.dp)
      )
      .background(
        Brush.horizontalGradient(
          listOf(
            Color(0xFF16012B),
            Color(0xFF260144),
            Color(0xFF140024)
          )
        )
      )
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 8.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      // Left avatar
      AsyncImage(
        model = resolvedAvatar,
        contentDescription = chat.name,
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .border(1.5.dp, NeonPink, CircleShape),
        contentScale = ContentScale.Crop,
        error = painterResource(id = R.drawable.img_profile_max),
        fallback = painterResource(id = R.drawable.img_profile_max)
      )

      Spacer(modifier = Modifier.width(14.dp))

      // Center: Name & Last message
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = chat.name,
          color = Color.White,
          fontSize = 16.sp,
          fontWeight = FontWeight.Black,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        if (chat.lastMessage.isNotBlank()) {
          Text(
            text = chat.lastMessage,
            color = TextMuted,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // Unread Badge or Flag
      if (chat.unreadCount > 0) {
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(NeonPink)
            .padding(horizontal = 7.dp, vertical = 2.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "${chat.unreadCount}",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black
          )
        }
      } else {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF120022))
            .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
          Text(
            text = chat.flagEmoji,
            fontSize = 22.sp
          )
        }
      }
    }
  }
}

@Composable
private fun AgencyInviteCard(
  invite: AgencyInviteMessage,
  onAccept: () -> Unit,
  onReject: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .border(
        width = 1.6.dp,
        brush = Brush.horizontalGradient(
          listOf(Color(0xFFFFD700), Color(0xFFFF8800), Color(0xFFFF3366))
        ),
        shape = RoundedCornerShape(18.dp)
      )
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFF2E1500), Color(0xFF150824))
        )
      )
      .padding(14.dp)
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0xFFFFD700).copy(alpha = 0.2f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.WorkspacePremium,
            contentDescription = "Agency Invitation",
            tint = Color(0xFFFFD700),
            modifier = Modifier.size(24.dp)
          )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = invite.agencyName,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Invited by Agency Owner • ID: ${invite.agencyId}",
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 11.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedButton(
          onClick = onReject,
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(16.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
        ) {
          Text("Decline", fontSize = 12.sp)
        }

        Button(
          onClick = onAccept,
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF8800))
        ) {
          Text("Accept", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
      }
    }
  }
}

@Composable
private fun CpInviteCard(
  invite: CpInviteItem,
  onAccept: () -> Unit,
  onReject: () -> Unit
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .border(
        width = 1.6.dp,
        brush = Brush.horizontalGradient(
          listOf(Color(0xFFFF4081), Color(0xFFE040FB), Color(0xFF00E5FF))
        ),
        shape = RoundedCornerShape(18.dp)
      )
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFF2C0A38), Color(0xFF140520))
        )
      )
      .padding(14.dp)
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .border(2.dp, Color(0xFFFFD700), CircleShape)
        ) {
          if (!invite.senderAvatarUri.isNullOrBlank()) {
            AsyncImage(
              model = invite.senderAvatarUri,
              contentDescription = invite.senderName,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop
            )
          } else {
            Image(
              painter = painterResource(id = invite.senderAvatarRes),
              contentDescription = invite.senderName,
              modifier = Modifier.fillMaxSize(),
              contentScale = ContentScale.Crop
            )
          }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            Text(
              text = invite.senderName,
              color = Color.White,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold
            )
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = Color(0xFFFF4081).copy(alpha = 0.25f)
            ) {
              Text(
                text = "CP Proposal 💕",
                color = Color(0xFFFF80AB),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
              )
            }
          }
          Text(
            text = "PID: ${invite.senderPid} • Sent with 100,000 💎",
            color = Color(0xFFD1C4E9),
            fontSize = 11.sp
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        OutlinedButton(
          onClick = onReject,
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(16.dp),
          border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
        ) {
          Text("Decline", fontSize = 12.sp)
        }

        Button(
          onClick = onAccept,
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4081))
        ) {
          Text("Accept CP 💖", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
      }
    }
  }
}
