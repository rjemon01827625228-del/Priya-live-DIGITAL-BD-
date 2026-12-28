package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.view.TextureView
import android.widget.Toast
import com.example.ui.screens.ChatConversation
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SentimentSatisfied
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.GlassGlowTokens
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.storage.ActiveLiveRoom
import com.example.ui.storage.CallGuestInfo
import com.example.ui.storage.LiveRecordStorage
import com.example.ui.storage.LiveRoomStorage
import com.example.ui.storage.LocalFeatureStorage
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.ViewerThumbnail
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonPink
import com.example.ui.theme.NeonPinkBright
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class LiveChatMessageItem(
  val id: String,
  val senderId: String,
  val senderName: String,
  val senderLevel: Int,
  val senderAvatarUri: String?,
  val senderAvatarRes: Int,
  val message: String,
  val isSystemNotice: Boolean = false,
  val giftThumbAssetPath: String? = null,
  val timestampMs: Long = System.currentTimeMillis()
)

data class FloatingReactionData(
  val id: Long,
  val emoji: String,
  val xOffsetFraction: Float
)

/**
 * COMPLETE PRODUCTION-GRADE LIVE ROOM UI & FUNCTIONAL SYSTEM
 * 1:1 aligned with the reference HTML/CSS and specification:
 *
 * 1. Open in full-screen mode.
 * 2. Camera ON after permission with real-time video stream (CameraX).
 * 3. Top-left: Host profile picture, verified checkmark, host name, LIVE badge, viewer count, Top 1 rank pill.
 * 4. Center-top: Live duration timer updating in real time every second.
 * 5. Top-right: Viewer thumbnails with store frames, viewer count pill, close button.
 * 6. Under top-right: Beauty filter toggle pill (Beauty ON).
 * 7. Floating Call Window on right margin:
 *    - Sound waves equalizer animation flanking avatar.
 *    - Incoming Call (for Host) with Accept/Reject.
 *    - Connected Call with End Call & Mute.
 *    - Calling Host (for Viewer) with Cancel Call.
 * 8. Floating 3D Gift Box trigger on right side.
 * 9. Floating Emoji reaction particles rising up.
 * 10. Real-time chat messages with level badges and avatars.
 * 11. Quick input capsule: [💬 Say something... 😊] + active text field.
 * 12. Emoji reaction dock with quick reaction emojis.
 * 13. BOTTOM CONTROL BAR:
 *     - Message
 *     - Emoji
 *     - Mute / Unmute
 *     - Gift
 *     - For VIEWER: Call button (phone icon).
 *     - For HOST (Room Owner ONLY): Settings button (gear icon).
 * 14. Full Room Owner Settings dialog:
 *     - Room name, theme cover, room permissions (comments, gifts, calls, lock),
 *       approved guest/call permissions, user moderation (admin, mute, kick), end live.
 */
@Composable
fun LiveRoomDialog(
  room: ActiveLiveRoom,
  isHost: Boolean,
  onExitRoom: () -> Unit,
  onEscapeRoom: () -> Unit,
  onOpenUserProfile: (userId: String) -> Unit = {},
  initialFrontCamera: Boolean = true,
  initialCameraEnabled: Boolean = true,
  initialMicMuted: Boolean = false,
  initialBeautyEnabled: Boolean = true,
  isMinimized: Boolean = false
) {
  KeepScreenOnEffect(enabled = !isMinimized)
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  val activeUserId = remember { UserProfileStorage.getActiveUserId(context) }
  val profileSyncSignal by UserProfileStorage.profileUpdateSignal.collectAsState()
  val liveUserLevel by UserProfileStorage.userLevelFlow.collectAsState()
  val activeUserProfile = remember(profileSyncSignal, liveUserLevel, activeUserId) {
    UserProfileStorage.getProfileForUser(context, activeUserId)
  }

  // Dock, Skin, Notice & Effect state (persisted)
  var activeDockSheet by remember { mutableStateOf(LiveDockSheetType.NONE) }
  var roomNotice by remember(room.roomId) {
    mutableStateOf(LiveRoomEffectPrefs.getRoomNotice(context, room.roomId, "Welcome!"))
  }
  var activeRoomSkinId by remember(room.roomId) {
    mutableStateOf(LiveRoomEffectPrefs.getRoomSkinId(context, room.roomId))
  }
  var effectSettings by remember {
    mutableStateOf(LiveRoomEffectPrefs.loadEffects(context))
  }
  var showSvipEntranceBanner by remember { mutableStateOf(true) }

  // Video / SVGA entrance animation state
  val equippedVehicleId = remember {
    StoreCenterStorage.getEquippedItemId(context, "VEHICLE", activeUserId)
  }
  val equippedVehicleItem = remember(equippedVehicleId) {
    equippedVehicleId?.let { id ->
      StoreCenterStorage.getAllItems(context).firstOrNull { it.id == id }
    }
  }
  val customVehicleMediaUri = equippedVehicleItem?.imageUrl?.takeIf {
    SvgaCodec.isSvgaMediaSource(it) || it.substringBefore('?').endsWith(".mp4", ignoreCase = true)
  }
  var showEntranceVideo by remember {
    mutableStateOf(
      effectSettings.entranceEffect &&
        (equippedVehicleId in listOf("entry_celestial_goddess", "entry_cloud_fairy") ||
          !customVehicleMediaUri.isNullOrBlank())
    )
  }

  // Room state
  var currentRoom by remember { mutableStateOf(room) }
  var roomTitle by remember { mutableStateOf(room.roomTitle) }
  var isRoomLocked by remember { mutableStateOf(room.isLocked) }
  var roomCoinsScore by remember { mutableLongStateOf(room.heartScore) }
  var liveHostRtcUid by remember(room.roomId) { mutableIntStateOf(room.hostRtcUid) }

  // Permissions state
  val isOwner = isHost || currentRoom.hostUserId == activeUserId
  var adminList by remember { mutableStateOf(currentRoom.adminUserIds.toMutableList()) }
  val isAdmin = isOwner || adminList.contains(activeUserId)
  var mutedList by remember { mutableStateOf(currentRoom.mutedUserIds.toMutableList()) }
  var kickedList by remember { mutableStateOf(currentRoom.kickedUserIds.toMutableList()) }

  // Additional room moderation permissions
  var allowComments by remember { mutableStateOf(true) }
  var allowGifts by remember { mutableStateOf(true) }
  var allowCallRequests by remember { mutableStateOf(true) }
  var autoApproveVipCalls by remember { mutableStateOf(false) }

  // UI state
  var showExitConfirmDialog by remember { mutableStateOf(false) }
  var isMicMuted by remember { mutableStateOf(initialMicMuted) }
  var isBeautyFilterEnabled by remember { mutableStateOf(initialBeautyEnabled) }
  var beautyIntensity by remember { mutableFloatStateOf(0.7f) }
  var isFrontCamera by remember { mutableStateOf(initialFrontCamera) }
  var isCameraEnabled by remember { mutableStateOf(initialCameraEnabled) }

  // Room Music Player state
  var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
  var isMusicPlaying by remember { mutableStateOf(false) }
  var currentMusicTitle by remember { mutableStateOf<String?>(null) }
  var musicVolume by remember { mutableFloatStateOf(0.8f) }

  val audioPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    uri?.let { selectedUri ->
      try {
        try {
          mediaPlayer?.stop()
        } catch (_: Throwable) {}
        try {
          mediaPlayer?.release()
        } catch (_: Throwable) {}

        var displayName = "Room Music Track"
        context.contentResolver.query(selectedUri, null, null, null, null)?.use { cursor ->
          val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (nameIdx != -1 && cursor.moveToFirst()) {
            displayName = cursor.getString(nameIdx) ?: displayName
          }
        }
        currentMusicTitle = displayName

        val player = MediaPlayer().apply {
          setAudioAttributes(
            AudioAttributes.Builder()
              .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .build()
          )
          setDataSource(context, selectedUri)
          prepare()
          setVolume(musicVolume, musicVolume)
          isLooping = true
          start()
        }
        mediaPlayer = player
        isMusicPlaying = true
        Toast.makeText(context, "Playing: $displayName", Toast.LENGTH_SHORT).show()
      } catch (e: Exception) {
        Toast.makeText(context, "Could not play audio: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
      }
    }
  }

  // Live PK Battle state
  var isPkActive by remember { mutableStateOf(false) }
  var pkOpponentId by remember { mutableStateOf("pk_opponent_1") }
  var pkOpponentName by remember { mutableStateOf("PK Challenger") }
  var pkHostScore by remember { mutableLongStateOf(0L) }
  var pkOpponentScore by remember { mutableLongStateOf(0L) }
  var pkSecondsRemaining by remember { mutableIntStateOf(180) }
  var pkResultBanner by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(isPkActive) {
    if (!isPkActive) return@LaunchedEffect
    while (isPkActive && pkSecondsRemaining > 0) {
      delay(1000L)
      pkSecondsRemaining -= 1
      if (pkSecondsRemaining % 5 == 0) {
        com.example.firebase.FirebaseServiceBridge.syncLivePkState(
          context = context,
          roomId = currentRoom.roomId,
          isPkActive = true,
          hostName = currentRoom.hostName,
          hostScore = pkHostScore,
          opponentId = pkOpponentId,
          opponentName = pkOpponentName,
          opponentScore = pkOpponentScore,
          secondsRemaining = pkSecondsRemaining
        )
      }
    }
    if (isPkActive && pkSecondsRemaining <= 0) {
      isPkActive = false
      pkResultBanner = when {
        pkHostScore > pkOpponentScore -> "PK VICTORY: ${currentRoom.hostName} Wins!"
        pkOpponentScore > pkHostScore -> "PK WINNER: $pkOpponentName!"
        else -> "PK DRAW MATCH!"
      }
      com.example.firebase.FirebaseServiceBridge.syncLivePkState(
        context = context,
        roomId = currentRoom.roomId,
        isPkActive = false,
        hostName = currentRoom.hostName,
        hostScore = pkHostScore,
        opponentId = pkOpponentId,
        opponentName = pkOpponentName,
        opponentScore = pkOpponentScore,
        secondsRemaining = 0
      )
      delay(5000L)
      pkResultBanner = null
    }
  }

  // Local Voice channel state
  val agora = remember { com.example.agora.AgoraRtcManager.getInstance(context) }
  val agoraRemoteUsers by agora.remoteUsers.collectAsState()
  val isLocalSpeaking = !isMicMuted && (isOwner || currentRoom.activeCallGuest?.userId == activeUserId)
  val speakingUsers by agora.speakingUsers.collectAsState()

  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    if (isGranted) {
      if (isOwner || currentRoom.activeCallGuest?.userId == activeUserId) {
        agora.enableRealMicrophone(muted = isMicMuted)
        Toast.makeText(context, "Microphone enabled & broadcasting", Toast.LENGTH_SHORT).show()
      }
    } else {
      if (isOwner || currentRoom.activeCallGuest?.userId == activeUserId) {
        Toast.makeText(context, "Microphone permission is required for live audio", Toast.LENGTH_SHORT).show()
      }
    }
  }

  // Automatically request and acquire Runtime Microphone Permissions (RECORD_AUDIO) before joining a voice channel
  LaunchedEffect(Unit) {
    val hasMicPerm = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
    if (!hasMicPerm) {
      micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    } else if (isOwner) {
      agora.enableRealMicrophone(muted = isMicMuted)
    }
  }

  // Timer: real-time duration updates every second
  var elapsedSeconds by remember {
    val initial = ((System.currentTimeMillis() - room.startTimeMs) / 1000).coerceAtLeast(0L)
    mutableLongStateOf(initial)
  }

  LaunchedEffect(room.startTimeMs, isOwner) {
    var accumulatedSeconds = 0L
    while (true) {
      delay(1000L)
      elapsedSeconds++
      if (isOwner) {
        accumulatedSeconds++
        if (accumulatedSeconds >= 10L) {
          LocalFeatureStorage.recordEligibleLiveStreamingTime(context, activeUserId, accumulatedSeconds)
          accumulatedSeconds = 0L
        }
      }
    }
  }

  val formattedDuration = remember(elapsedSeconds) {
    val hrs = elapsedSeconds / 3600
    val mins = (elapsedSeconds % 3600) / 60
    val secs = elapsedSeconds % 60
    if (hrs > 0) {
      String.format(java.util.Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
      String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
    }
  }

  // Real-time Chat (Only authentic user/room messages; no auto-injected yellow welcome notice)
  val chatMessages = remember {
    mutableStateListOf<LiveChatMessageItem>()
  }
  val chatListState = rememberLazyListState()
  LaunchedEffect(chatMessages.size) {
    if (chatMessages.isNotEmpty()) {
      chatListState.animateScrollToItem((chatMessages.size - 1).coerceAtLeast(0))
    }
  }

  // Gift, Beans & Game states
  var showRechargeDialog by remember { mutableStateOf(false) }
  var showGameDialog by remember { mutableStateOf(false) }
  val recordUpdateSignal by LiveRecordStorage.updateNotifier.collectAsState()
  var userDiamonds by remember(profileSyncSignal, recordUpdateSignal, activeUserId) {
    mutableLongStateOf(UserProfileStorage.getDiamondBalance(context, activeUserId))
  }
  var userBeans by remember(profileSyncSignal, recordUpdateSignal, activeUserId) {
    mutableLongStateOf(UserProfileStorage.getBeansBalance(context, activeUserId))
  }
  var userGiftingExp by remember(profileSyncSignal, recordUpdateSignal, activeUserId) {
    mutableLongStateOf(UserProfileStorage.getGiftingExp(context, activeUserId))
  }
  var activeTopGiftBanner by remember { mutableStateOf<TopGiftBannerData?>(null) }
  val handledGiftEventIds = remember(currentRoom.roomId) { mutableSetOf<String>() }
  val activeGiftShowcases = remember { mutableStateListOf<ActiveGiftShowcase>() }
  var giftArrivalPulseUserId by remember { mutableStateOf<String?>(null) }
  var rootWindowOrigin by remember { mutableStateOf(Offset.Zero) }
  var rootWindowSize by remember { mutableStateOf(IntSize.Zero) }
  var hostAvatarCenter by remember { mutableStateOf<Offset?>(null) }
  var guestAvatarCenter by remember { mutableStateOf<Offset?>(null) }
  var audiencePillCenter by remember { mutableStateOf<Offset?>(null) }
  var preselectedGiftRecipientId by remember { mutableStateOf<String?>(null) }

  // Settings Dialog (Host only)
  var showHostSettingsDialog by remember { mutableStateOf(false) }
  var showPkBattleDialog by remember { mutableStateOf(false) }

  // Profile Preview dialog
  var selectedUserForProfile by remember {
    mutableStateOf<Triple<String, String, String?>?>(null)
  }
  var fullProfileTargetUserId by remember { mutableStateOf<String?>(null) }
  var directChatConversation by remember {
    mutableStateOf<ChatConversation?>(null)
  }

  // Call System states
  var activeCallGuest by remember { mutableStateOf(currentRoom.activeCallGuest) }
  var incomingCallRequest by remember { mutableStateOf(currentRoom.incomingCallRequester) }
  var isCallRequestPending by remember { mutableStateOf(false) }
  var isCallGuestMuted by remember { mutableStateOf(false) }
  var showCallRequestsSheet by remember { mutableStateOf(false) }
  var showViewersListSheet by remember { mutableStateOf(false) }

  // Viewers list
  val roomViewers = remember {
    mutableStateListOf<ViewerThumbnail>().apply {
      addAll(room.viewers)
      if (!isHost && none { it.userId == activeUserId }) {
        add(
          ViewerThumbnail(
            userId = activeUserId,
            username = activeUserProfile.username,
            avatarUri = activeUserProfile.profileImageUri,
            avatarRes = R.drawable.img_streamer_girl,
            level = activeUserProfile.userLevel
          )
        )
      }
    }
  }

  val displayViewers = remember(roomViewers.toList(), currentRoom.hostUserId) {
    roomViewers
      .distinctBy { it.userId }
      .filter { it.userId.isNotBlank() && it.userId != currentRoom.hostUserId }
  }

  val effectiveViewerCount = if (LiveRoomStorage.isShowcaseDemoRoomId(currentRoom.roomId)) {
    currentRoom.viewerCount.coerceAtLeast(displayViewers.size)
  } else {
    displayViewers.size
  }

  LaunchedEffect(displayViewers.size, currentRoom.roomId) {
    if (!LiveRoomStorage.isShowcaseDemoRoomId(currentRoom.roomId)) {
      LiveRoomStorage.updateViewerCount(context, currentRoom.roomId, displayViewers.size)
    }
  }

  // Floating emoji reaction items
  val floatingReactions = remember { mutableStateListOf<FloatingReactionData>() }
  val centerFloatingEmojis = remember { mutableStateListOf<FloatingReactionData>() }

  fun broadcastLiveMessage(msg: LiveChatMessageItem) {
    if (chatMessages.none { it.id == msg.id }) {
      chatMessages.add(msg)
      chatMessages.sortBy { it.timestampMs }
    }
    if (msg.senderId == activeUserId && msg.message.isNotBlank()) {
      agora.sendInRoomDataMessage("${msg.senderName}: ${msg.message}")
    }
    try {
      val rtdbMap = hashMapOf<String, Any?>(
        "id" to msg.id,
        "senderId" to msg.senderId,
        "senderName" to msg.senderName,
        "senderLevel" to msg.senderLevel,
        "senderAvatarUri" to msg.senderAvatarUri,
        "message" to msg.message,
        "isSystemNotice" to msg.isSystemNotice,
        "giftThumbAssetPath" to msg.giftThumbAssetPath,
        "timestampMs" to System.currentTimeMillis()
      )
      com.example.firebase.FirebaseServiceBridge.pushLiveRoomMessageToRtdb(context, currentRoom.roomId, rtdbMap)
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      val fsMap = hashMapOf<String, Any?>(
        "id" to msg.id,
        "senderId" to msg.senderId,
        "senderName" to msg.senderName,
        "senderLevel" to msg.senderLevel,
        "senderAvatarUri" to msg.senderAvatarUri,
        "message" to msg.message,
        "isSystemNotice" to msg.isSystemNotice,
        "giftThumbAssetPath" to msg.giftThumbAssetPath,
        "timestamp" to com.google.firebase.Timestamp.now()
      )
      db?.collection("live_rooms")?.document(currentRoom.roomId)
        ?.collection("messages")?.document(msg.id)
        ?.set(fsMap)
    } catch (e: Exception) {
      Log.w("LiveRoomDialog", "Error broadcasting live message: ${e.message}")
    }
  }

  fun showFloatingEmoji(emoji: String) {
    val id = System.currentTimeMillis() + (0..1000).random()
    centerFloatingEmojis.add(FloatingReactionData(id, emoji, 0.5f))
    // Also broadcast to live room chat stream
    broadcastLiveMessage(
      LiveChatMessageItem(
        id = "rx_$id",
        senderId = activeUserId,
        senderName = activeUserProfile.username,
        senderLevel = activeUserProfile.userLevel,
        senderAvatarUri = activeUserProfile.profileImageUri,
        senderAvatarRes = R.drawable.img_streamer_girl,
        message = "Reacted $emoji"
      )
    )
    coroutineScope.launch {
      chatListState.animateScrollToItem((chatMessages.size - 1).coerceAtLeast(0))
      delay(1300L)
      centerFloatingEmojis.removeAll { it.id == id }
    }
  }

  fun triggerReaction(emoji: String) {
    showFloatingEmoji(emoji)
  }

  // Keep Agora microphone & camera mute state in sync with live controls
  LaunchedEffect(isMicMuted) {
    if (!isMicMuted && (isOwner || currentRoom.activeCallGuest?.userId == activeUserId)) {
      agora.enableRealMicrophone(muted = false)
    } else {
      agora.muteLocalAudio(isMicMuted)
    }
  }

  LaunchedEffect(isCameraEnabled) {
    if (isHost) {
      val hasCam = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
      if (hasCam) {
        agora.enableRealCamera(isCameraEnabled)
      } else {
        agora.muteLocalVideo(!isCameraEnabled)
      }
    }
  }

  val isGuestSoloPreview = remember(activeUserId) { UserProfileStorage.isGuestUser(context, activeUserId) }

  // Real-time Agora video/audio and Firestore room synchronization lifecycle
  LaunchedEffect(currentRoom.roomId, isOwner, isGuestSoloPreview) {
    if (isOwner && !isGuestSoloPreview) {
      while (true) {
        LiveRecordStorage.syncActiveLiveProgress(
          context = context,
          hostUserId = activeUserId,
          sessionId = currentRoom.roomId,
          startTimeMs = currentRoom.startTimeMs,
          sessionType = "VIDEO"
        )
        kotlinx.coroutines.delay(30_000L)
      }
    }
  }

  LaunchedEffect(currentRoom.roomId, isGuestSoloPreview, isHost, isOwner) {
    if (!isGuestSoloPreview) {
      val fbUser = try {
        com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)?.currentUser
      } catch (_: Throwable) {
        null
      }
      val fbUid = fbUser?.uid
      val idToken = if (fbUser != null) {
        withTimeoutOrNull(3_000L) {
          suspendCancellableCoroutine<String?> { cont ->
            fbUser.getIdToken(false)
              .addOnSuccessListener { res -> if (cont.isActive) cont.resume(res.token) }
              .addOnFailureListener { if (cont.isActive) cont.resume(null) }
          }
        }
      } else null
      val numericUid = com.example.agora.AgoraRtcUidMapper.resolveLocalRtcUid(context, activeUserId, fbUid)
      val agoraChannel = com.example.agora.AgoraRtcUidMapper.liveChannelName(currentRoom.roomId)
      agora.joinVideoChannelAuthorized(
        channelId = agoraChannel,
        uid = numericUid,
        firebaseUid = fbUid,
        appUserId = activeUserId,
        firebaseIdToken = idToken,
        isBroadcaster = isHost || isOwner,
        isProtectedRoom = false
      )
    }
  }

  DisposableEffect(currentRoom.roomId, isGuestSoloPreview) {
    com.example.ui.loading.PriyaLoadingManager.Global.markSessionActive(true)
    if (!isGuestSoloPreview) {
      LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
      if (isOwner) {
        LiveRecordStorage.startActiveLiveSession(
          context = context,
          hostUserId = activeUserId,
          sessionId = currentRoom.roomId,
          startTimeMs = currentRoom.startTimeMs,
          sessionType = "VIDEO"
        )
      }

      val fbUid = try {
        com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
      } catch (_: Throwable) {
        null
      }
      val numericUid = com.example.agora.AgoraRtcUidMapper.resolveLocalRtcUid(context, activeUserId, fbUid)
      com.example.firebase.FirebaseServiceBridge.syncLiveRoomState(context, currentRoom, isLocalHost = isOwner)
      com.example.firebase.FirebaseServiceBridge.updatePresenceRoom(context, activeUserId, currentRoom.roomId)
      if (!isHost) {
        com.example.firebase.FirebaseServiceBridge.attachLiveRoomViewerPresence(
          context = context,
          roomId = currentRoom.roomId,
          userId = activeUserId,
          username = activeUserProfile.username,
          avatarUri = activeUserProfile.profileImageUri,
          level = activeUserProfile.userLevel,
          rtcUid = numericUid,
          displayUserId = activeUserProfile.displayUserId
        )
      }
    }

    var liveMsgReg: com.google.firebase.firestore.ListenerRegistration? = null
    var liveViewersReg: com.google.firebase.firestore.ListenerRegistration? = null
    var liveRoomDocReg: com.google.firebase.firestore.ListenerRegistration? = null
    var rtdbDetailUnsub: (() -> Unit)? = null
    var rtdbMsgsUnsub: (() -> Unit)? = null
    var rtdbViewersUnsub: (() -> Unit)? = null
    var rtdbGiftEventsUnsub: (() -> Unit)? = null

    if (!isGuestSoloPreview) {
      rtdbDetailUnsub = com.example.firebase.FirebaseServiceBridge.observeLiveRoomDetailInRtdb(
        context = context,
        roomId = currentRoom.roomId
      ) { map ->
        try {
          (map["roomTitle"] as? String)?.takeIf { it.isNotBlank() }?.let { roomTitle = it }
          (map["isLocked"] as? Boolean)?.let { isRoomLocked = it }
          (map["heartScore"] as? Number)?.toLong()?.let { score ->
            if (score > roomCoinsScore) roomCoinsScore = score
          }
          (map["hostRtcUid"] as? Number)?.toInt()
            ?.takeIf { com.example.agora.AgoraRtcUidMapper.isValidRtcUid(it) }
            ?.let { syncedUid ->
              liveHostRtcUid = syncedUid
              com.example.agora.AgoraRtcUidMapper.registerRemoteMapping(context, currentRoom.hostUserId, syncedUid)
            }
          @Suppress("UNCHECKED_CAST")
          val guestMap = map["call_guest"] as? Map<String, Any?>
          val syncedGuest = guestMap?.let { g ->
            val gId = g["userId"]?.toString()?.takeIf { it.isNotBlank() } ?: return@let null
            CallGuestInfo(
              userId = gId,
              username = g["username"]?.toString() ?: "Guest",
              avatarUri = g["avatarUri"]?.toString(),
              avatarRes = R.drawable.img_streamer_girl,
              isMuted = g["isMuted"] as? Boolean ?: false,
              joinedTimestamp = (g["joinedTimestamp"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
          }
          if (syncedGuest != null || activeCallGuest != null) {
            activeCallGuest = syncedGuest
          }
          @Suppress("UNCHECKED_CAST")
          val reqMap = map["incoming_call_requester"] as? Map<String, Any?>
          val syncedReq = reqMap?.let { r ->
            val rId = r["userId"]?.toString()?.takeIf { it.isNotBlank() } ?: return@let null
            ViewerThumbnail(
              userId = rId,
              username = r["username"]?.toString() ?: "Viewer",
              avatarUri = r["avatarUri"]?.toString(),
              avatarRes = R.drawable.img_streamer_girl,
              level = (r["level"] as? Number)?.toInt() ?: 1
            )
          }
          if (syncedReq != null || incomingCallRequest != null) {
            incomingCallRequest = syncedReq
          }
          @Suppress("UNCHECKED_CAST")
          val pkMap = map["pk"] as? Map<String, Any?>
          if (!isOwner && pkMap != null) {
            isPkActive = pkMap["isPkActive"] as? Boolean ?: false
            (pkMap["opponentId"] as? String)?.takeIf { it.isNotBlank() }?.let { pkOpponentId = it }
            (pkMap["opponentName"] as? String)?.takeIf { it.isNotBlank() }?.let { pkOpponentName = it }
            (pkMap["hostScore"] as? Number)?.toLong()?.let { pkHostScore = it }
            (pkMap["opponentScore"] as? Number)?.toLong()?.let { pkOpponentScore = it }
            (pkMap["secondsRemaining"] as? Number)?.toInt()?.let { pkSecondsRemaining = it }
          }
        } catch (_: Throwable) {}
      }

      rtdbMsgsUnsub = com.example.firebase.FirebaseServiceBridge.observeLiveRoomMessagesInRtdb(
        context = context,
        roomId = currentRoom.roomId
      ) { list ->
        var addedAny = false
        list.forEach { m ->
          val mId = m["id"]?.toString()?.takeIf { it.isNotBlank() } ?: return@forEach
          if (chatMessages.none { it.id == mId }) {
            addedAny = true
            chatMessages.add(
              LiveChatMessageItem(
                id = mId,
                senderId = m["senderId"]?.toString().orEmpty(),
                senderName = m["senderName"]?.toString() ?: "Viewer",
                senderLevel = (m["senderLevel"] as? Number)?.toInt() ?: 1,
                senderAvatarUri = m["senderAvatarUri"]?.toString(),
                senderAvatarRes = R.drawable.img_streamer_girl,
                message = m["message"]?.toString().orEmpty(),
                isSystemNotice = m["isSystemNotice"] as? Boolean ?: false,
                giftThumbAssetPath = m["giftThumbAssetPath"]?.toString(),
                timestampMs = (m["timestampMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
              )
            )
          }
        }
        if (addedAny) {
          chatMessages.sortBy { it.timestampMs }
        }
      }

      rtdbViewersUnsub = com.example.firebase.FirebaseServiceBridge.observeLiveRoomViewersInRtdb(
        context = context,
        roomId = currentRoom.roomId
      ) { list ->
        val viewersList = list.mapNotNull { v ->
          val uId = v["userId"]?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
          ViewerThumbnail(
            userId = uId,
            displayUserId = v["displayUserId"]?.toString().orEmpty(),
            username = v["username"]?.toString() ?: "Viewer",
            avatarUri = v["avatarUri"]?.toString(),
            avatarRes = R.drawable.img_streamer_girl,
            level = (v["level"] as? Number)?.toInt() ?: 1
          )
        }
        if (!LiveRoomStorage.isShowcaseDemoRoomId(currentRoom.roomId) || viewersList.isNotEmpty()) {
          val localViewer = if (!isHost) {
            roomViewers.filter { it.userId == activeUserId }
          } else {
            emptyList()
          }
          val merged = (viewersList + localViewer).distinctBy { it.userId }
          roomViewers.clear()
          roomViewers.addAll(merged)
        }
      }

      rtdbGiftEventsUnsub = com.example.firebase.FirebaseServiceBridge.observeRoomGiftEventsInRtdb(
        context = context,
        isPartyRoom = false,
        roomId = currentRoom.roomId
      ) { ev ->
        val evId = ev["eventId"]?.toString()?.takeIf { it.isNotBlank() } ?: return@observeRoomGiftEventsInRtdb
        if (!handledGiftEventIds.add(evId)) return@observeRoomGiftEventsInRtdb
        val createdAtMs = (ev["createdAtMs"] as? Number)?.toLong() ?: 0L
        if (System.currentTimeMillis() - createdAtMs > 25_000L) return@observeRoomGiftEventsInRtdb
        val senderId = ev["senderId"]?.toString().orEmpty()
        if (senderId == activeUserId) return@observeRoomGiftEventsInRtdb
        val recipientId = ev["recipientId"]?.toString().orEmpty()
        val recipientName = ev["recipientName"]?.toString() ?: "Host"
        val senderName = ev["senderName"]?.toString() ?: "User"
        val giftId = ev["giftId"]?.toString().orEmpty()
        val giftName = ev["giftName"]?.toString() ?: "Gift"
        val emoji = ev["emoji"]?.toString() ?: "🎁"
        val thumbPath = ev["thumbAssetPath"]?.toString().orEmpty()
        val videoUri = ev["videoUri"]?.toString().orEmpty()
        val qty = (ev["quantity"] as? Number)?.toInt()?.coerceAtLeast(1) ?: 1
        val totalDiamonds = (ev["totalDiamonds"] as? Number)?.toLong()?.coerceAtLeast(1L) ?: 1L

        val resolvedGift = resolveBoardGiftById(
          context = context,
          giftId = giftId,
          fallbackName = giftName,
          fallbackEmoji = emoji,
          fallbackThumb = thumbPath,
          fallbackVideoUri = videoUri,
          unitPrice = (totalDiamonds / qty).coerceAtLeast(1L)
        )
        if (effectSettings.giftEffect) {
          val showcase = ActiveGiftShowcase(
            id = nextGiftShowcaseId(),
            gift = resolvedGift,
            recipientUserId = recipientId,
            recipientName = recipientName,
            senderName = senderName,
            quantity = qty
          )
          if (activeGiftShowcases.size >= 3) activeGiftShowcases.removeAt(0)
          activeGiftShowcases.add(showcase)
          if (shouldShowTopGiftBanner(totalDiamonds)) {
            val bannerData = TopGiftBannerData(
              id = showcase.id,
              senderName = senderName,
              recipientName = recipientName,
              giftName = giftName,
              quantity = qty,
              totalDiamonds = totalDiamonds,
              thumbAssetPath = resolvedGift.thumbAssetPath,
              emoji = resolvedGift.emoji
            )
            activeTopGiftBanner = bannerData
            coroutineScope.launch {
              delay(3800L)
              if (activeTopGiftBanner?.id == bannerData.id) {
                activeTopGiftBanner = null
              }
            }
          }
        }
      }
    }

    try {
      val db = if (isGuestSoloPreview) null else com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      if (!isHost && db != null) {
        val viewerMap = hashMapOf<String, Any?>(
          "userId" to activeUserId,
          "username" to activeUserProfile.username,
          "avatarUri" to activeUserProfile.profileImageUri,
          "level" to activeUserProfile.userLevel,
          "joinedAt" to com.google.firebase.Timestamp.now()
        )
        db.collection("live_rooms").document(currentRoom.roomId)
          .collection("viewers").document(activeUserId)
          .set(viewerMap)
      }

      val hasRtdb = com.example.firebase.FirebaseServiceBridge.resolveRealtimeDatabase(context) != null
      if (db != null && !hasRtdb) {
        liveRoomDocReg = db.collection("live_rooms").document(currentRoom.roomId)
          .addSnapshotListener { docSnap, docErr ->
            try {
              if (docErr == null && docSnap != null && docSnap.exists()) {
                val helper = com.example.admin.repository.AdminFirestoreHelper
                helper.safeStr(docSnap, "roomTitle")?.let { roomTitle = it }
                helper.safeBool(docSnap, "isLocked")?.let { isRoomLocked = it }
                helper.safeLong(docSnap, "heartScore")?.let { roomCoinsScore = it }

                @Suppress("UNCHECKED_CAST")
                val guestMap = docSnap.get("activeCallGuest") as? Map<String, Any?>
                val syncedGuest = guestMap?.let { g ->
                  val gId = g["userId"]?.toString()?.takeIf { it.isNotBlank() } ?: return@let null
                  CallGuestInfo(
                    userId = gId,
                    username = g["username"]?.toString() ?: "Guest",
                    avatarUri = g["avatarUri"]?.toString(),
                    avatarRes = com.erlive.app.R.drawable.img_streamer_girl,
                    isMuted = g["isMuted"] as? Boolean ?: false,
                    joinedTimestamp = (g["joinedTimestamp"] as? Number)?.toLong() ?: System.currentTimeMillis()
                  )
                }
                activeCallGuest = syncedGuest

                @Suppress("UNCHECKED_CAST")
                val reqMap = docSnap.get("incomingCallRequester") as? Map<String, Any?>
                val syncedReq = reqMap?.let { r ->
                  val rId = r["userId"]?.toString()?.takeIf { it.isNotBlank() } ?: return@let null
                  ViewerThumbnail(
                    userId = rId,
                    username = r["username"]?.toString() ?: "Viewer",
                    avatarUri = r["avatarUri"]?.toString(),
                    avatarRes = com.erlive.app.R.drawable.img_streamer_girl,
                    level = (r["level"] as? Number)?.toInt() ?: 1
                  )
                }
                incomingCallRequest = syncedReq
                if (!isOwner && syncedGuest?.userId == activeUserId) {
                  isCallRequestPending = false
                }

                @Suppress("UNCHECKED_CAST")
                val pkMap = docSnap.get("pk") as? Map<String, Any?>
                if (!isOwner && pkMap != null) {
                  isPkActive = pkMap["isPkActive"] as? Boolean ?: false
                  (pkMap["opponentId"] as? String)?.takeIf { it.isNotBlank() }?.let { pkOpponentId = it }
                  (pkMap["opponentName"] as? String)?.takeIf { it.isNotBlank() }?.let { pkOpponentName = it }
                  (pkMap["hostScore"] as? Number)?.toLong()?.let { pkHostScore = it }
                  (pkMap["opponentScore"] as? Number)?.toLong()?.let { pkOpponentScore = it }
                  (pkMap["secondsRemaining"] as? Number)?.toInt()?.let { pkSecondsRemaining = it }
                }
              }
            } catch (t: Throwable) {
              Log.w("LiveRoomDialog", "Live room doc snapshot notice: ${t.message}")
            }
          }
      }

      if (db != null && !hasRtdb) {
        liveMsgReg = db.collection("live_rooms").document(currentRoom.roomId).collection("messages")
          .addSnapshotListener { snapshot, error ->
            try {
              if (error == null && snapshot != null) {
                val helper = com.example.admin.repository.AdminFirestoreHelper
                var addedAny = false
                for (change in snapshot.documentChanges) {
                  if (change.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                    try {
                      val doc = change.document
                      val mId = helper.safeStr(doc, "id") ?: doc.id
                      if (chatMessages.none { it.id == mId }) {
                        addedAny = true
                        chatMessages.add(
                          LiveChatMessageItem(
                            id = mId,
                            senderId = helper.safeStr(doc, "senderId") ?: "",
                            senderName = helper.safeStr(doc, "senderName") ?: "Viewer",
                            senderLevel = helper.safeInt(doc, "senderLevel", 1) ?: 1,
                            senderAvatarUri = helper.safeStr(doc, "senderAvatarUri"),
                            senderAvatarRes = R.drawable.img_streamer_girl,
                            message = helper.safeStr(doc, "message") ?: "",
                            isSystemNotice = helper.safeBool(doc, "isSystemNotice", false) ?: false,
                            giftThumbAssetPath = helper.safeStr(doc, "giftThumbAssetPath"),
                            timestampMs = doc.getTimestamp("timestamp")?.toDate()?.time ?: System.currentTimeMillis()
                          )
                        )
                      }
                    } catch (_: Throwable) {}
                  }
                }
                if (addedAny) {
                  chatMessages.sortBy { it.timestampMs }
                }
              }
            } catch (t: Throwable) {
              Log.w("LiveRoomDialog", "Live message snapshot notice: ${t.message}")
            }
          }

        liveViewersReg = db.collection("live_rooms").document(currentRoom.roomId).collection("viewers")
          .addSnapshotListener { snapshot, error ->
            try {
              if (error == null && snapshot != null) {
                val helper = com.example.admin.repository.AdminFirestoreHelper
                val viewersList = snapshot.documents.mapNotNull { doc ->
                  try {
                    val uId = helper.safeStr(doc, "userId") ?: doc.id
                    val uName = helper.safeStr(doc, "username") ?: "Viewer"
                    val uAvatar = helper.safeStr(doc, "avatarUri")
                    val uLevel = helper.safeInt(doc, "level", 1) ?: 1
                    ViewerThumbnail(
                      userId = uId,
                      username = uName,
                      avatarUri = uAvatar,
                      avatarRes = R.drawable.img_streamer_girl,
                      level = uLevel
                    )
                  } catch (_: Throwable) {
                    null
                  }
                }
                if (!LiveRoomStorage.isShowcaseDemoRoomId(currentRoom.roomId) || viewersList.isNotEmpty()) {
                  val localViewer = if (!isHost) {
                    roomViewers.filter { it.userId == activeUserId }
                  } else {
                    emptyList()
                  }
                  val merged = (viewersList + localViewer).distinctBy { it.userId }
                  roomViewers.clear()
                  roomViewers.addAll(merged)
                }
              }
            } catch (t: Throwable) {
              Log.w("LiveRoomDialog", "Live viewers snapshot notice: ${t.message}")
            }
          }
      }
    } catch (e: Throwable) {
      Log.w("LiveRoomDialog", "Firestore live room listener error: ${e.message}")
    }

    onDispose {
      try {
        mediaPlayer?.stop()
      } catch (_: Throwable) {}
      try {
        mediaPlayer?.release()
      } catch (_: Throwable) {}
      mediaPlayer = null
      isMusicPlaying = false

      rtdbDetailUnsub?.invoke()
      rtdbMsgsUnsub?.invoke()
      rtdbViewersUnsub?.invoke()
      rtdbGiftEventsUnsub?.invoke()
      liveRoomDocReg?.remove()
      liveMsgReg?.remove()
      liveViewersReg?.remove()
      if (!isGuestSoloPreview) {
        if (!isHost) {
          com.example.firebase.FirebaseServiceBridge.detachLiveRoomViewerPresence(context, currentRoom.roomId, activeUserId)
          try {
            com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
              ?.collection("live_rooms")?.document(currentRoom.roomId)
              ?.collection("viewers")?.document(activeUserId)
              ?.delete()
          } catch (_: Exception) {}
        }
        com.example.firebase.FirebaseServiceBridge.updatePresenceRoom(context, activeUserId, null)
        agora.leaveChannel()
        if (isOwner) {
          LiveRoomStorage.removeRoom(context, currentRoom.roomId)
          LiveRecordStorage.recordLiveSession(
            context = context,
            hostUserId = activeUserId,
            sessionId = currentRoom.roomId,
            startTimeMs = currentRoom.startTimeMs,
            endTimeMs = System.currentTimeMillis()
          )
        }
      }
      com.example.ui.loading.PriyaLoadingManager.Global.markSessionActive(false)
    }
  }

  // Equipped store frames
  val hostEquippedFrame = remember(currentRoom.hostUserId) {
    StoreCenterStorage.getEquippedFrame(context, currentRoom.hostUserId)
  }

  // Check if current user is kicked
  if (kickedList.contains(activeUserId)) {
    Toast.makeText(context, "You have been removed from this live room.", Toast.LENGTH_SHORT).show()
    onExitRoom()
    return
  }

  if (!isMinimized) {
  BackHandler { showExitConfirmDialog = true }

  val liveDensity = LocalDensity.current
  val topSafePadding = rememberResponsiveTopBarPadding(extraTopSpacing = 2.dp)
  val liveBottomSafePadding = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 0.dp)
  var measuredLiveTopHeaderHeightPx by remember { mutableIntStateOf(0) }
  val liveOverlayTopClearance = remember(topSafePadding, measuredLiveTopHeaderHeightPx, liveDensity) {
    if (measuredLiveTopHeaderHeightPx > 0) {
      with(liveDensity) { measuredLiveTopHeaderHeightPx.toDp() } + 4.dp
    } else {
      topSafePadding + 84.dp
    }
  }
  val liveOverlayBottomClearance = remember(liveBottomSafePadding) {
    liveBottomSafePadding + 88.dp
  }
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF060012))
      .onGloballyPositioned { coords ->
        rootWindowOrigin = coords.positionInWindow()
        rootWindowSize = coords.size
      }
      .pointerInput(Unit) {
        detectTapGestures { /* Consume background touches */ }
      }
  ) {
      // 1. REAL-TIME CAMERA / STREAM VIDEO FEED (Split-Screen when PK Active, else Fullscreen)
      if (isPkActive) {
        Row(modifier = Modifier.fillMaxSize()) {
          CameraLivePreview(
            isHost = isHost,
            fallbackAvatarRes = currentRoom.hostAvatarRes,
            fallbackAvatarUri = currentRoom.hostAvatarUri,
            isEnhancementEnabled = isBeautyFilterEnabled,
            beautyIntensity = beautyIntensity,
            onToggleEnhancement = {
              isBeautyFilterEnabled = !isBeautyFilterEnabled
              Toast.makeText(
                context,
                if (isBeautyFilterEnabled) "Beauty Enhancement ON" else "Beauty Enhancement OFF",
                Toast.LENGTH_SHORT
              ).show()
            },
            isFrontCamera = isFrontCamera,
            isCameraEnabled = isCameraEnabled,
            agora = agora,
            preferredRemoteUid = liveHostRtcUid.takeIf { it > 0 }
              ?: com.example.agora.AgoraRtcUidMapper.resolveParticipantRtcUid(context, currentRoom.hostUserId)
              ?: 0,
            onPermissionsResult = { camGranted, audioGranted ->
              if (camGranted && isHost) {
                agora.enableRealCamera(isCameraEnabled)
              }
              if (audioGranted && (isOwner || currentRoom.activeCallGuest?.userId == activeUserId)) {
                agora.enableRealMicrophone(muted = isMicMuted)
              }
            },
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
          )

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight()
              .background(
                Brush.verticalGradient(
                  listOf(Color(0xFF0A122E), Color(0xFF190A35), Color(0xFF080014))
                )
              )
              .border(width = 1.dp, color = NeonCyan.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
          ) {
            val opponentRemoteUid = agoraRemoteUsers.firstOrNull()
            if (opponentRemoteUid != null) {
              val oppTexture = remember(opponentRemoteUid) { TextureView(context) }
              DisposableEffect(opponentRemoteUid, agora) {
                agora.setupRemoteVideo(oppTexture, opponentRemoteUid)
                onDispose {}
              }
              AndroidView(
                factory = { oppTexture },
                modifier = Modifier.fillMaxSize()
              )
            } else {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(12.dp)
              ) {
                Box(
                  modifier = Modifier
                    .size(66.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF16204A))
                    .border(2.dp, NeonCyan, CircleShape),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Filled.FlashOn,
                    contentDescription = "PK Opponent",
                    tint = NeonCyan,
                    modifier = Modifier.size(32.dp)
                  )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = pkOpponentName,
                  color = Color.White,
                  fontWeight = FontWeight.Black,
                  fontSize = 13.sp,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = "PK Rival Stage",
                  color = NeonCyan.copy(alpha = 0.85f),
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }
      } else {
        CameraLivePreview(
          isHost = isHost,
          fallbackAvatarRes = currentRoom.hostAvatarRes,
          fallbackAvatarUri = currentRoom.hostAvatarUri,
          isEnhancementEnabled = isBeautyFilterEnabled,
          beautyIntensity = beautyIntensity,
          onToggleEnhancement = {
            isBeautyFilterEnabled = !isBeautyFilterEnabled
            Toast.makeText(
              context,
              if (isBeautyFilterEnabled) "Beauty Enhancement ON" else "Beauty Enhancement OFF",
              Toast.LENGTH_SHORT
            ).show()
          },
          isFrontCamera = isFrontCamera,
          isCameraEnabled = isCameraEnabled,
          agora = agora,
          preferredRemoteUid = liveHostRtcUid.takeIf { it > 0 }
            ?: com.example.agora.AgoraRtcUidMapper.resolveParticipantRtcUid(context, currentRoom.hostUserId)
            ?: 0,
          onPermissionsResult = { camGranted, audioGranted ->
            if (camGranted && isHost) {
              agora.enableRealCamera(isCameraEnabled)
            }
            if (audioGranted && (isOwner || currentRoom.activeCallGuest?.userId == activeUserId)) {
              agora.enableRealMicrophone(muted = isMicMuted)
            }
          },
          modifier = Modifier.fillMaxSize()
        )
      }

      // Cyber ambient gradient overlay (reflects selected Room Skin)
      val roomSkinColors = remember(activeRoomSkinId) {
        resolveLiveRoomBackdropColors(activeRoomSkinId)
      }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(colors = roomSkinColors)
          )
      )

      // 3. TOP-LEFT: HOST PROFILE CARD & TOP-RIGHT: AUDIENCE, CLOSE, BEAUTY, CAMERA SWITCH
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .zIndex(25f)
          .onSizeChanged { measuredLiveTopHeaderHeightPx = it.height }
          .padding(top = topSafePadding, bottom = 4.dp, start = 12.dp, end = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        // TOP-LEFT: HOST CARD + (TOP 1 & DURATION TIMER ROW)
        val isHostSpeaking = if (isOwner) {
          isLocalSpeaking && !isMicMuted
        } else {
          speakingUsers.isNotEmpty()
        }

        Column {
          // Profile Card (Exact match to Reference Image 1)
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(30.dp))
              .background(Color(0xDD0D0026))
              .drawBehind {
                drawRect(
                  brush = Brush.verticalGradient(
                    colors = listOf(Color(0x28FFFFFF), Color.Transparent),
                    startY = 0f,
                    endY = size.height * 0.45f
                  )
                )
              }
              .border(
                width = 1.6.dp,
                brush = if (isHostSpeaking) Brush.horizontalGradient(listOf(Color(0xFF00E676), Color(0xFF00B0FF)))
                else Brush.horizontalGradient(
                  listOf(Color(0xFF00E5FF), Color(0xFF00B0FF), Color(0xFF7C4DFF), Color(0xFFBD00FF))
                ),
                shape = RoundedCornerShape(30.dp)
              )
              .clickable {
                selectedUserForProfile = Triple(
                  currentRoom.hostUserId,
                  currentRoom.hostName,
                  currentRoom.hostAvatarUri
                )
              }
              .padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            // Host Avatar with verified checkmark
            Box(
              contentAlignment = Alignment.BottomEnd,
              modifier = Modifier.onGloballyPositioned { coords ->
                val pos = coords.positionInWindow()
                hostAvatarCenter = Offset(
                  pos.x + coords.size.width / 2f,
                  pos.y + coords.size.height / 2f
                )
              }
            ) {
              AvatarFrameOverlay(
                size = 38.dp,
                frame = hostEquippedFrame,
                profileImageUri = currentRoom.hostAvatarUri,
                avatarRes = currentRoom.hostAvatarRes
              )
              GiftArrivalPulseHalo(
                visible = giftArrivalPulseUserId == currentRoom.hostUserId,
                size = 38.dp,
                modifier = Modifier.align(Alignment.Center)
              )
              // Blue verified check badge
              Box(
                modifier = Modifier
                  .size(14.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF00B0FF))
                  .border(0.8.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  Icons.Filled.Check,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(9.dp)
                )
              }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Column(verticalArrangement = Arrangement.Center) {
              AlwaysScrollingMarqueeName(
                text = currentRoom.hostName,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(96.dp)
              )
            }

            // Follow button for viewers (real persisted follow toggle)
            if (!isOwner) {
              val followSignal by SocialAgencyStorage.followUpdateSignal.collectAsState()
              val isFollowingHost = remember(activeUserId, currentRoom.hostUserId, followSignal) {
                SocialAgencyStorage.isFollowing(context, activeUserId, currentRoom.hostUserId)
              }
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .size(24.dp)
                  .clip(CircleShape)
                  .background(if (isFollowingHost) Color(0xFF10B981) else NeonPink)
                  .clickable {
                    if (isFollowingHost) {
                      SocialAgencyStorage.unfollowUser(context, activeUserId, currentRoom.hostUserId)
                      Toast.makeText(context, "Unfollowed ${currentRoom.hostName}", Toast.LENGTH_SHORT).show()
                    } else {
                      SocialAgencyStorage.followUser(context, activeUserId, currentRoom.hostUserId)
                      Toast.makeText(context, "Followed ${currentRoom.hostName}!", Toast.LENGTH_SHORT).show()
                    }
                  }
                  .testTag("live_host_follow_btn"),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = if (isFollowingHost) Icons.Filled.Check else Icons.Filled.Add,
                  contentDescription = if (isFollowingHost) "Following" else "Follow",
                  tint = Color.White,
                  modifier = Modifier.size(14.dp)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(6.dp))

          // ROW UNDER PROFILE: Top 1 Ranking Pill + LIVE DURATION TIMER (Matching Reference Image 1 exactly)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            // Top 1 Ranking Pill
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xCC0D0022))
                .border(1.dp, NeonGold, RoundedCornerShape(14.dp))
                .clickable {
                  Toast.makeText(context, "Hourly Superstar Ranking: Top 1 🔥", Toast.LENGTH_SHORT).show()
                }
                .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🔥 Top 1 ›", color = NeonGold, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
              }
            }

            // LIVE DURATION TIMER PILL (Right next to Top 1, exactly as in Reference Image 1)
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xCC0D0022))
                .border(1.dp, Color(0x667C4DFF), RoundedCornerShape(14.dp))
                .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                  modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF1744))
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = formattedDuration,
                  color = Color.White,
                  fontSize = 10.5.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }
          }
        }

        // TOP-RIGHT: MINI VIEWER AVATARS + EYE COUNT PILL + EXIT BUTTON (X)
        Column(
          horizontalAlignment = Alignment.End,
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
          ) {
            if (displayViewers.isNotEmpty()) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy((-6).dp),
                modifier = Modifier
                  .clickable { showViewersListSheet = true }
                  .testTag("live_viewer_mini_avatars")
              ) {
                displayViewers.take(3).forEach { viewer ->
                  val vProfile = UserProfileStorage.getProfileForUser(context, viewer.userId)
                  Box(
                    modifier = Modifier
                      .size(24.dp)
                      .clip(CircleShape)
                      .background(Color(0xFF210046))
                      .border(1.2.dp, NeonCyan.copy(alpha = 0.9f), CircleShape)
                      .testTag("live_viewer_mini_avatar_${viewer.userId}")
                  ) {
                    PriyaBrandedAsyncImage(
                      model = viewer.avatarUri ?: vProfile.profileImageUri,
                      contentDescription = viewer.username.ifBlank { vProfile.username },
                      modifier = Modifier.fillMaxSize(),
                      contentScale = ContentScale.Crop,
                      fallbackRes = if (viewer.avatarRes != 0) viewer.avatarRes else R.drawable.img_streamer_girl
                    )
                  }
                }
              }
            }

            // EYE ICON + EXACT LIVE VIEWER COUNT PILL
            Box(
              modifier = Modifier
                .onGloballyPositioned { coords ->
                  val pos = coords.positionInWindow()
                  audiencePillCenter = Offset(
                    pos.x + coords.size.width / 2f,
                    pos.y + coords.size.height / 2f
                  )
                }
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xCC0D0024))
                .border(1.dp, Color(0x887C4DFF), RoundedCornerShape(20.dp))
                .clickable { showViewersListSheet = true }
                .padding(horizontal = 9.dp, vertical = 5.dp)
                .testTag("live_audience_pill")
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Visibility,
                  contentDescription = "Live Viewers",
                  tint = NeonCyan,
                  modifier = Modifier.size(14.dp)
                )
                Text(
                  text = "$effectiveViewerCount",
                  color = Color.White,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold
                )
              }
            }

            // CLOSE / EXIT BUTTON (X)
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color(0xCC1A0038))
                .border(1.dp, Color(0x807C4DFF), CircleShape)
                .clickable { showExitConfirmDialog = true },
              contentAlignment = Alignment.Center
            ) {
              Icon(
                Icons.Filled.Close,
                contentDescription = "Exit Room",
                tint = Color.White,
                modifier = Modifier.size(17.dp)
              )
            }
          }
        }
      }

      // 3A. SVIP ROOM ENTRANCE BANNER OVERLAY (honors VIP & Effect settings)
      SvipRoomEntranceBannerOverlay(
        visible = !showEntranceVideo && showSvipEntranceBanner && effectSettings.entranceEffect,
        userId = activeUserId,
        username = activeUserProfile.username,
        avatarUri = activeUserProfile.profileImageUri,
        avatarRes = R.drawable.img_streamer_girl,
        onDismiss = { showSvipEntranceBanner = false },
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = topSafePadding + 78.dp, start = 16.dp, end = 16.dp)
      )

      // 3B. LIVE PK SCORE PROGRESS BAR & COUNTDOWN TIMER
      AnimatedVisibility(
        visible = isPkActive || pkResultBanner != null,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = topSafePadding + 78.dp, start = 12.dp, end = 12.dp)
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.fillMaxWidth()
        ) {
          if (isPkActive) {
            val totalPk = (pkHostScore + pkOpponentScore).coerceAtLeast(1L)
            val leftWeight = (pkHostScore.toFloat() / totalPk.toFloat()).coerceIn(0.15f, 0.85f)
            val rightWeight = 1f - leftWeight
            val mins = pkSecondsRemaining / 60
            val secs = pkSecondsRemaining % 60
            val timerLabel = String.format(java.util.Locale.US, "%02d:%02d", mins, secs)

            Surface(
              color = Color(0xD90E0024),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(NeonPink, NeonGold, NeonCyan))),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("live_pk_bar")
            ) {
              Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Text(
                    text = "${currentRoom.hostName}: ${com.example.ui.storage.VipSystem.formatCoins(pkHostScore)}",
                    color = NeonPinkBright,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                  )
                  Surface(
                    color = Color(0xFF240046),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, NeonGold)
                  ) {
                    Text(
                      text = "VS • $timerLabel",
                      color = NeonGold,
                      fontSize = 10.sp,
                      fontWeight = FontWeight.Black,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                  }
                  Text(
                    text = "${com.example.ui.storage.VipSystem.formatCoins(pkOpponentScore)} :$pkOpponentName",
                    color = NeonCyan,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                  )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                ) {
                  Box(
                    modifier = Modifier
                      .weight(if (pkHostScore == 0L && pkOpponentScore == 0L) 0.5f else leftWeight)
                      .fillMaxHeight()
                      .background(Brush.horizontalGradient(listOf(NeonPink, Color(0xFFFF6D00))))
                  )
                  Box(
                    modifier = Modifier
                      .weight(if (pkHostScore == 0L && pkOpponentScore == 0L) 0.5f else rightWeight)
                      .fillMaxHeight()
                      .background(Brush.horizontalGradient(listOf(Color(0xFF00B0FF), NeonCyan)))
                  )
                }
              }
            }
          }

          pkResultBanner?.let { banner ->
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
              color = Color(0xEE1B0036),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.2.dp, NeonGold)
            ) {
              Text(
                text = banner,
                color = NeonGold,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
              )
            }
          }
        }
      }

      // 4. CONNECTED LIVE CALL TILE (Upper-Right)
      if (activeCallGuest != null) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = topSafePadding + 118.dp, end = 10.dp)
            .width(168.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xF212002A))
            .border(
              1.2.dp,
              Brush.verticalGradient(listOf(NeonCyan, NeonPink)),
              RoundedCornerShape(18.dp)
            )
            .padding(10.dp)
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  Icons.Filled.PhoneInTalk,
                  contentDescription = null,
                  tint = NeonCyan,
                  modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "Live Call",
                  color = Color.White,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Black
                )
              }
              Box(
                modifier = Modifier
                  .size(8.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF00E676))
              )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.fillMaxWidth()
            ) {
              AudioEqualizerWaves(color = NeonCyan)
              Spacer(modifier = Modifier.width(6.dp))
              Box(
                modifier = Modifier
                  .onGloballyPositioned { coords ->
                    val pos = coords.positionInWindow()
                    guestAvatarCenter = Offset(
                      pos.x + coords.size.width / 2f,
                      pos.y + coords.size.height / 2f
                    )
                  }
                  .clickable {
                    activeCallGuest?.let { guest ->
                      selectedUserForProfile = Triple(guest.userId, guest.username, guest.avatarUri)
                    }
                  },
                contentAlignment = Alignment.Center
              ) {
                val guestFrame = activeCallGuest?.userId?.let { StoreCenterStorage.getEquippedFrame(context, it) }
                AvatarFrameOverlay(
                  size = 38.dp,
                  frame = guestFrame,
                  profileImageUri = activeCallGuest?.avatarUri,
                  avatarRes = activeCallGuest?.avatarRes ?: R.drawable.img_streamer_girl,
                  showDefaultBorder = true
                )
                GiftArrivalPulseHalo(
                  visible = activeCallGuest?.userId != null && giftArrivalPulseUserId == activeCallGuest?.userId,
                  size = 38.dp
                )
              }
              Spacer(modifier = Modifier.width(6.dp))
              AudioEqualizerWaves(color = NeonPink)
            }

            Spacer(modifier = Modifier.height(4.dp))

            AlwaysScrollingMarqueeName(
              text = activeCallGuest?.username ?: "Guest",
              color = Color.White,
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier
                .widthIn(min = 72.dp, max = 144.dp)
                .clickable {
                  activeCallGuest?.let { guest ->
                    selectedUserForProfile = Triple(guest.userId, guest.username, guest.avatarUri)
                  }
                }
            )

            val canControlConnectedCall = isOwner || activeCallGuest?.userId == activeUserId
            if (canControlConnectedCall) {
              Spacer(modifier = Modifier.height(6.dp))

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
              ) {
                Button(
                  onClick = {
                    if (isOwner) {
                      isCallGuestMuted = !isCallGuestMuted
                      Toast.makeText(
                        context,
                        if (isCallGuestMuted) "Guest audio muted" else "Guest audio unmuted",
                        Toast.LENGTH_SHORT
                      ).show()
                    } else {
                      isMicMuted = !isMicMuted
                      agora.muteLocalAudio(isMicMuted)
                      Toast.makeText(
                        context,
                        if (isMicMuted) "Microphone Muted" else "Microphone Active",
                        Toast.LENGTH_SHORT
                      ).show()
                    }
                  },
                  modifier = Modifier.weight(1f),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (if (isOwner) isCallGuestMuted else isMicMuted) Color(0xFF550011) else Color(0xFF220044)
                  ),
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                ) {
                  val mutedState = if (isOwner) isCallGuestMuted else isMicMuted
                  Text(if (mutedState) "Unmute" else "Mute", color = Color.White, fontSize = 10.sp)
                }

                Button(
                  onClick = {
                    activeCallGuest = null
                    currentRoom = currentRoom.copy(activeCallGuest = null)
                    LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                    Toast.makeText(context, "Call ended.", Toast.LENGTH_SHORT).show()
                  },
                  modifier = Modifier.weight(1f),
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744)),
                  shape = RoundedCornerShape(8.dp),
                  contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp)
                ) {
                  Text("End", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
              }
            }
          }
        }
      } else if (!isOwner && isCallRequestPending) {
        // Viewer Calling Host Pill
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = topSafePadding + 118.dp, end = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xEE12002A))
            .border(1.dp, NeonGold, RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.PhoneInTalk, contentDescription = null, tint = NeonGold, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Calling Host...", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              "Cancel",
              color = Color(0xFFFF5252),
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.clickable {
                isCallRequestPending = false
                incomingCallRequest = null
                currentRoom = currentRoom.copy(incomingCallRequester = null)
                LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                Toast.makeText(context, "Call request canceled.", Toast.LENGTH_SHORT).show()
              }
            )
          }
        }
      }

      // 5. CENTER FLOATING EMOJI ANIMATION (Exact match to prompt JS: center 50%, 55%, 65px font, rises -180px, scale .7 -> 1.2 -> 1, opacity 0 -> 1 -> 0, 1200ms)
      centerFloatingEmojis.forEach { item ->
        val animProgress = remember(item.id) { Animatable(0f) }
        LaunchedEffect(item.id) {
          animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
          )
        }

        val progress = animProgress.value
        val translateY = if (progress <= 0.35f) {
          -80f * (progress / 0.35f)
        } else {
          -80f - 100f * ((progress - 0.35f) / 0.65f)
        }
        val scale = if (progress <= 0.35f) {
          0.7f + 0.5f * (progress / 0.35f)
        } else {
          1.2f - 0.2f * ((progress - 0.35f) / 0.65f)
        }
        val alpha = if (progress <= 0.25f) {
          (progress / 0.25f).coerceIn(0f, 1f)
        } else if (progress <= 0.65f) {
          1f
        } else {
          (1f - (progress - 0.65f) / 0.35f).coerceIn(0f, 1f)
        }

        Box(
          modifier = Modifier
            .align(Alignment.Center)
            .offset(y = (20 + translateY).dp)
            .graphicsLayer {
              scaleX = scale
              scaleY = scale
              this.alpha = alpha
            }
        ) {
          Text(text = item.emoji, fontSize = 65.sp)
        }
      }

      // 6. FLOATING EMOJI REACTIONS CASCADE
      floatingReactions.forEach { item ->
        val progress = remember { Animatable(1f) }
        LaunchedEffect(item.id) {
          progress.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
          )
        }
        val yOffset = 500.dp * progress.value
        val alphaVal = progress.value.coerceIn(0f, 1f)

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomStart)
            .padding(bottom = 80.dp)
            .offset(x = (280 * item.xOffsetFraction).dp, y = -yOffset)
            .alpha(alphaVal)
        ) {
          Text(text = item.emoji, fontSize = 28.sp)
        }
      }

      // 7. TOP GIFT ANNOUNCEMENT BANNER (Shown ONLY at TOP for luxury gifts >= 2000 diamonds)
      if (effectSettings.giftEffect) {
        TopGiftAnnouncementBanner(
          banner = activeTopGiftBanner,
          modifier = Modifier
            .align(Alignment.TopCenter)
            .padding(top = 6.dp)
        )
      }

      // 8. BOTTOM AREA: CHAT STREAM + INCOMING CALL REQUEST PANEL (Positioned cleanly above the Neon Orbs & IME)
      val responsiveBottomPadding = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 6.dp)
      val imeBottomDp = with(LocalDensity.current) { WindowInsets.ime.getBottom(this).toDp() }
      val chatStreamBottomPadding = maxOf(responsiveBottomPadding + 84.dp, imeBottomDp + 132.dp)
      Column(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(bottom = chatStreamBottomPadding, start = 12.dp, end = 12.dp)
      ) {
        // Real-Time Chat Stream (Displays live messages + SVIP nameplate & crest badge)
        LazyColumn(
          state = chatListState,
          modifier = Modifier
            .fillMaxWidth(0.82f)
            .height(170.dp),
          verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          items(
            items = chatMessages,
            key = { msg -> msg.id.ifBlank { "${msg.timestampMs}_${msg.senderId}_${msg.message.hashCode()}" } }
          ) { msg ->
            val svipDeco = if (msg.isSystemNotice) null else rememberSvipChatDecoration(msg.senderId)
            val msgBorderBrush = if (svipDeco != null) {
              Brush.horizontalGradient(svipTierAccentColors(svipDeco.vipLevel))
            } else {
              Brush.horizontalGradient(listOf(Color(0x997C4DFF), Color(0x6600E5FF)))
            }
            val msgBgColor = if (svipDeco?.nameplate != null) Color(0xD9240E3F) else Color(0xCC0E0026)

            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(msgBgColor)
                .border(0.9.dp, msgBorderBrush, RoundedCornerShape(16.dp))
                .clickable {
                  if (!msg.isSystemNotice) {
                    selectedUserForProfile = Triple(msg.senderId, msg.senderName, msg.senderAvatarUri)
                  }
                }
                .padding(horizontal = 10.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              if (msg.isSystemNotice) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(NeonGold)
                    .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                  Text("NOTICE", color = Color.Black, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = msg.message,
                  color = NeonGold,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Medium
                )
              } else {
                // 1. User circular avatar thumbnail in chat
                val userFrame = StoreCenterStorage.getEquippedFrame(context, msg.senderId)
                AvatarFrameOverlay(
                  size = 20.dp,
                  frame = userFrame,
                  profileImageUri = msg.senderAvatarUri,
                  avatarRes = msg.senderAvatarRes
                )
                Spacer(modifier = Modifier.width(6.dp))

                // 1B. Equipped SVIP Crest Badge
                svipDeco?.crest?.primaryAssetPath?.let { crestPath ->
                  AssetWebpImage(
                    assetPath = crestPath,
                    contentDescription = svipDeco.crest.name,
                    modifier = Modifier
                      .size(16.dp)
                      .clip(CircleShape),
                    contentScale = ContentScale.Fit
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                }

                // 2. Sender Name
                Text(
                  text = msg.senderName,
                  color = if (svipDeco != null) Color(0xFFFFE082) else Color(0xFF00E5FF),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(5.dp))

                // 3. Official Profile Level Badge + SVIP tag
                ProfileLevelBadge(
                  level = msg.senderLevel.coerceAtLeast(1),
                  height = 16.dp
                )
                if (svipDeco != null) {
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "SVIP${svipDeco.vipLevel}",
                    color = Color(0xFFFFD700),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                  )
                }
                Spacer(modifier = Modifier.width(5.dp))

                // 4. Optional Gift Visual (no gift name/text) + Message Text
                if (!msg.giftThumbAssetPath.isNullOrBlank()) {
                  val giftModel = if (
                    msg.giftThumbAssetPath.startsWith("gifts/") ||
                    msg.giftThumbAssetPath.startsWith("svip/")
                  ) {
                    "file:///android_asset/${msg.giftThumbAssetPath}"
                  } else {
                    msg.giftThumbAssetPath
                  }
                  if (SvgaCodec.isSvgaMediaSource(giftModel)) {
                    SvgaAnimationPlayer(
                      source = giftModel,
                      contentDescription = "Gift",
                      modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .testTag("live_chat_gift_${msg.id}")
                    )
                  } else {
                    AsyncImage(
                      model = giftModel,
                      contentDescription = "Gift",
                      contentScale = ContentScale.Fit,
                      modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .testTag("live_chat_gift_${msg.id}")
                    )
                  }
                }
                val showChatText = msg.message.isNotBlank() &&
                  !(!msg.giftThumbAssetPath.isNullOrBlank() && msg.message.startsWith("Sent "))
                if (showChatText) {
                  if (!msg.giftThumbAssetPath.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(4.dp))
                  }
                  Text(
                    text = msg.message,
                    color = Color.White,
                    fontSize = 12.sp
                  )
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // CALL REQUEST PANEL (Owner Only - when incoming call request is pending)
        AnimatedVisibility(
          visible = isOwner && incomingCallRequest != null,
          enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
          exit = fadeOut() + slideOutVertically(targetOffsetY = { it })
        ) {
          val requester = incomingCallRequest
          if (requester != null) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                  Brush.linearGradient(
                    listOf(Color(0xFA0A1437), Color(0xFA190A41))
                  )
                )
                .border(1.dp, Color(0xA628BEFF), RoundedCornerShape(22.dp))
                .shadow(25.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x731E96FF), spotColor = Color(0x731E96FF))
                .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.weight(1f).padding(end = 8.dp)
                ) {
                  val requesterFrame = StoreCenterStorage.getEquippedFrame(context, requester.userId)
                  AvatarFrameOverlay(
                    size = 42.dp,
                    frame = requesterFrame,
                    profileImageUri = requester.avatarUri,
                    avatarRes = requester.avatarRes,
                    showDefaultBorder = true,
                    defaultBorderColor = Color.White,
                    defaultBorderWidth = 2.dp
                  )

                  Spacer(modifier = Modifier.width(10.dp))

                  Column {
                    Text(
                      text = requester.username,
                      color = Color.White,
                      fontWeight = FontWeight.Bold,
                      fontSize = 13.5.sp,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = "Incoming Call",
                      color = Color.White.copy(alpha = 0.7f),
                      fontSize = 11.sp
                    )
                  }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Button(
                    onClick = {
                      val acceptedGuest = CallGuestInfo(
                        userId = requester.userId,
                        username = requester.username,
                        avatarUri = requester.avatarUri,
                        avatarRes = requester.avatarRes
                      )
                      activeCallGuest = acceptedGuest
                      incomingCallRequest = null
                      currentRoom = currentRoom.copy(
                        activeCallGuest = acceptedGuest,
                        incomingCallRequester = null
                      )
                      LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                      com.example.firebase.FirebaseServiceBridge.syncLiveRoomCallStateToRtdb(
                        context = context,
                        roomId = currentRoom.roomId,
                        guestMap = mapOf(
                          "userId" to acceptedGuest.userId,
                          "username" to acceptedGuest.username,
                          "avatarUri" to acceptedGuest.avatarUri,
                          "isMuted" to acceptedGuest.isMuted,
                          "joinedTimestamp" to acceptedGuest.joinedTimestamp
                        ),
                        incomingRequesterMap = null
                      )
                      Toast.makeText(context, "${requester.username} joined the call!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF20B86B)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp)
                  ) {
                    Text("OK", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                  }

                  Button(
                    onClick = {
                      val name = requester.username
                      incomingCallRequest = null
                      currentRoom = currentRoom.copy(incomingCallRequester = null)
                      LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                      com.example.firebase.FirebaseServiceBridge.syncLiveRoomCallStateToRtdb(
                        context = context,
                        roomId = currentRoom.roomId,
                        guestMap = activeCallGuest?.let { g ->
                          mapOf(
                            "userId" to g.userId,
                            "username" to g.username,
                            "avatarUri" to g.avatarUri,
                            "isMuted" to g.isMuted,
                            "joinedTimestamp" to g.joinedTimestamp
                          )
                        },
                        incomingRequesterMap = null
                      )
                      Toast.makeText(context, "Call request from $name cancelled.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93668)),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp)
                  ) {
                    Text("Cancel", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }
        }
      }

      // 8B. RIGHT-SIDE FLOATING GAMES BUTTON ON LIVE BOARD (Right above bottom orb dock)
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .zIndex(24f)
          .padding(end = 12.dp, bottom = responsiveBottomPadding + 92.dp)
          .testTag("live_board_games_button_container")
      ) {
        FloatingPartyGamesButton(
          onClick = { showGameDialog = true }
        )
      }

      // 9. GLOSSY NEON 6-ORB BOTTOM CONTROL DOCK + COMPACT CHAT BAR + #1C1B22 SHEETS
      val realLiveRecipients = remember(currentRoom, roomViewers.toList(), activeUserId) {
        val list = mutableListOf<RealGiftRecipient>()
        if (currentRoom.hostUserId.isNotBlank()) {
          val hostProf = UserProfileStorage.getProfileForUser(context, currentRoom.hostUserId)
          list.add(
            RealGiftRecipient(
              userId = currentRoom.hostUserId,
              username = currentRoom.hostName.ifBlank { hostProf.username.ifBlank { roomTitle.ifBlank { "Room Owner" } } },
              avatarUri = currentRoom.hostAvatarUri ?: hostProf.profileImageUri,
              isHost = true
            )
          )
        }
        currentRoom.activeCallGuest?.let { guest ->
          if (guest.userId != activeUserId && guest.userId != currentRoom.hostUserId) {
            list.add(
              RealGiftRecipient(
                userId = guest.userId,
                username = guest.username,
                avatarUri = guest.avatarUri,
                isHost = false
              )
            )
          }
        }
        roomViewers
          .filter { it.userId.isNotBlank() && it.userId != activeUserId && it.userId != currentRoom.hostUserId }
          .forEach { v ->
            if (list.none { it.userId == v.userId }) {
              list.add(
                RealGiftRecipient(
                  userId = v.userId,
                  username = v.username,
                  avatarUri = v.avatarUri,
                  isHost = false
                )
              )
            }
          }
        list
      }

      val isInCall = !isOwner && activeCallGuest?.userId == activeUserId
      val hostCallBadgeCount = if (isOwner && incomingCallRequest != null) 1 else 0

      LiveRoomOrbDockHost(
        roomId = currentRoom.roomId,
        roomTitle = roomTitle,
        roomTag = currentRoom.category.ifBlank { "Chat" },
        roomNotice = roomNotice,
        hostUserId = currentRoom.hostUserId,
        hostName = currentRoom.hostName,
        activeUserId = activeUserId,
        activeUsername = activeUserProfile.username,
        isOwner = isOwner,
        isInCall = isInCall,
        isCallAudioConnected = if (isOwner) !(activeCallGuest != null && isCallGuestMuted) else isInCall,
        incomingCallBadgeCount = hostCallBadgeCount,
        isMicMuted = isMicMuted,
        allowComments = allowComments,
        allowGifts = allowGifts,
        userDiamonds = userDiamonds,
        userBeans = userBeans,
        userGiftingExp = userGiftingExp,
        realRecipients = realLiveRecipients,
        inboxNotices = chatMessages.filter { it.isSystemNotice || it.senderId != activeUserId },
        activeRoomSkinId = activeRoomSkinId,
        effectSettings = effectSettings,
        activeSheet = activeDockSheet,
        preselectedRecipientId = preselectedGiftRecipientId,
        onActiveSheetChange = { activeDockSheet = it },
        onSendMessage = { rawText ->
          if (!allowComments) {
            Toast.makeText(context, "Comments are currently disabled by the room owner.", Toast.LENGTH_SHORT).show()
          } else if (mutedList.contains(activeUserId)) {
            Toast.makeText(context, "You are muted in this room.", Toast.LENGTH_SHORT).show()
          } else {
            val trimmed = rawText.trim()
            if (trimmed.isNotEmpty()) {
              broadcastLiveMessage(
                LiveChatMessageItem(
                  id = "msg_${System.currentTimeMillis()}",
                  senderId = activeUserId,
                  senderName = activeUserProfile.username,
                  senderLevel = activeUserProfile.userLevel,
                  senderAvatarUri = activeUserProfile.profileImageUri,
                  senderAvatarRes = R.drawable.img_streamer_girl,
                  message = trimmed
                )
              )
              coroutineScope.launch {
                chatListState.animateScrollToItem((chatMessages.size - 1).coerceAtLeast(0))
              }
            }
          }
        },
        onCallOrbClick = {
          if (isOwner) {
            showCallRequestsSheet = true
          } else if (isInCall) {
            activeCallGuest = null
            currentRoom = currentRoom.copy(activeCallGuest = null)
            LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
            com.example.firebase.FirebaseServiceBridge.syncLiveRoomCallStateToRtdb(
              context = context,
              roomId = currentRoom.roomId,
              guestMap = null,
              incomingRequesterMap = incomingCallRequest?.let { r ->
                mapOf("userId" to r.userId, "username" to r.username, "avatarUri" to r.avatarUri, "level" to r.level)
              }
            )
            Toast.makeText(context, "You left the call.", Toast.LENGTH_SHORT).show()
          } else if (isCallRequestPending) {
            isCallRequestPending = false
            incomingCallRequest = null
            currentRoom = currentRoom.copy(incomingCallRequester = null)
            LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
            com.example.firebase.FirebaseServiceBridge.syncLiveRoomCallStateToRtdb(
              context = context,
              roomId = currentRoom.roomId,
              guestMap = activeCallGuest?.let { g ->
                mapOf("userId" to g.userId, "username" to g.username, "avatarUri" to g.avatarUri, "isMuted" to g.isMuted, "joinedTimestamp" to g.joinedTimestamp)
              },
              incomingRequesterMap = null
            )
            Toast.makeText(context, "Call request cancelled.", Toast.LENGTH_SHORT).show()
          } else if (!allowCallRequests) {
            Toast.makeText(context, "Call requests are disabled by the host.", Toast.LENGTH_SHORT).show()
          } else {
            isCallRequestPending = true
            val req = ViewerThumbnail(
              userId = activeUserId,
              username = activeUserProfile.username,
              avatarUri = activeUserProfile.profileImageUri,
              avatarRes = R.drawable.img_streamer_girl,
              level = activeUserProfile.userLevel
            )
            incomingCallRequest = req
            currentRoom = currentRoom.copy(incomingCallRequester = req)
            LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
            com.example.firebase.FirebaseServiceBridge.syncLiveRoomCallStateToRtdb(
              context = context,
              roomId = currentRoom.roomId,
              guestMap = activeCallGuest?.let { g ->
                mapOf("userId" to g.userId, "username" to g.username, "avatarUri" to g.avatarUri, "isMuted" to g.isMuted, "joinedTimestamp" to g.joinedTimestamp)
              },
              incomingRequesterMap = mapOf(
                "userId" to req.userId,
                "username" to req.username,
                "avatarUri" to req.avatarUri,
                "level" to req.level
              )
            )
            Toast.makeText(context, "Call request sent to live owner.", Toast.LENGTH_SHORT).show()
          }
        },
        onMicOrbClick = {
          if (!isOwner && !isInCall) {
            Toast.makeText(context, "Join the call first to enable your microphone.", Toast.LENGTH_SHORT).show()
          } else {
            val willMute = !isMicMuted
            isMicMuted = willMute
            val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            if (!hasMic && !willMute) {
              micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            } else if (willMute) {
              Toast.makeText(context, "Microphone Muted", Toast.LENGTH_SHORT).show()
            } else {
              Toast.makeText(context, "Microphone Active & Streaming", Toast.LENGTH_SHORT).show()
            }
          }
        },
        onTriggerExpression = { emoji ->
          val rxId = System.currentTimeMillis() + (0..1000).random()
          broadcastLiveMessage(
            LiveChatMessageItem(
              id = "rx_$rxId",
              senderId = activeUserId,
              senderName = activeUserProfile.username,
              senderLevel = activeUserProfile.userLevel,
              senderAvatarUri = activeUserProfile.profileImageUri,
              senderAvatarRes = R.drawable.img_streamer_girl,
              message = "Reacted $emoji"
            )
          )
          coroutineScope.launch {
            chatListState.animateScrollToItem((chatMessages.size - 1).coerceAtLeast(0))
          }
        },
        onSendGift = { recipient, gift, quantity, totalCost ->
          val isFreeTestGift = UserProfileStorage.isGuestUser(context, activeUserId) ||
            gift.isVideoGift ||
            gift.videoRawResId != null ||
            gift.videoUri.isNotBlank() ||
            totalCost <= 0L
          val effectiveCost = if (isFreeTestGift) 0L else totalCost
          if (effectiveCost > 0L && !UserProfileStorage.deductDiamonds(context, effectiveCost, activeUserId)) {
            Toast.makeText(context, "Insufficient diamonds. Please recharge first.", Toast.LENGTH_SHORT).show()
          } else {
            userDiamonds = UserProfileStorage.getDiamondBalance(context, activeUserId)
            if (effectiveCost > 0L) {
              roomCoinsScore += effectiveCost
              currentRoom = currentRoom.copy(heartScore = roomCoinsScore)
            }

            val showcaseId = nextGiftShowcaseId()
            val eventId = "gev_${showcaseId}_${System.currentTimeMillis()}_${activeUserId}"
            handledGiftEventIds.add(eventId)

            // Record real gift once (credits 2x Beans to recipient + 1x Gifting EXP to sender)
            try {
              LiveRecordStorage.recordGiftReceived(
                context = context,
                recipientUserId = recipient.userId,
                senderUserId = activeUserId,
                giftId = gift.id,
                giftName = gift.name,
                quantity = quantity,
                coinCost = effectiveCost,
                customEventId = eventId
              )
            } catch (_: Throwable) {}
            userGiftingExp = UserProfileStorage.getGiftingExp(context, activeUserId)

            try {
              LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
              com.example.firebase.FirebaseServiceBridge.syncLiveRoomHeartScoreToRtdb(
                context = context,
                roomId = currentRoom.roomId,
                heartScore = roomCoinsScore
              )

              if (isPkActive && effectiveCost > 0L) {
                val isForOpponent = recipient.userId == pkOpponentId ||
                  (currentRoom.activeCallGuest != null && recipient.userId == currentRoom.activeCallGuest?.userId)
                if (isForOpponent) {
                  pkOpponentScore += effectiveCost
                } else {
                  pkHostScore += effectiveCost
                }
                com.example.firebase.FirebaseServiceBridge.syncLivePkState(
                  context = context,
                  roomId = currentRoom.roomId,
                  isPkActive = true,
                  hostName = currentRoom.hostName,
                  hostScore = pkHostScore,
                  opponentId = pkOpponentId,
                  opponentName = pkOpponentName,
                  opponentScore = pkOpponentScore,
                  secondsRemaining = pkSecondsRemaining
                )
              }

              com.example.firebase.FirebaseServiceBridge.pushRoomGiftEventToRtdb(
                context = context,
                isPartyRoom = false,
                roomId = currentRoom.roomId,
                eventMap = mapOf(
                  "eventId" to eventId,
                  "senderId" to activeUserId,
                  "senderName" to activeUserProfile.username,
                  "recipientId" to recipient.userId,
                  "recipientName" to recipient.username,
                  "giftId" to gift.id,
                  "giftName" to gift.name,
                  "emoji" to gift.emoji,
                  "thumbAssetPath" to gift.thumbAssetPath,
                  "videoUri" to gift.videoUri,
                  "quantity" to quantity,
                  "totalDiamonds" to effectiveCost,
                  "createdAtMs" to System.currentTimeMillis()
                )
              )
              if (com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)) {
                coroutineScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                  com.example.firebase.FirebaseCloudFunctionsClient.sendRoomGift(
                    context = context.applicationContext ?: context,
                    requestId = eventId,
                    roomId = currentRoom.roomId,
                    isPartyRoom = false,
                    senderUserId = activeUserId,
                    recipientId = recipient.userId,
                    giftId = gift.id,
                    giftName = gift.name,
                    emoji = gift.emoji,
                    thumbAssetPath = gift.thumbAssetPath,
                    videoUri = gift.videoUri,
                    quantity = quantity,
                    totalDiamonds = effectiveCost
                  )
                }
              }
            } catch (_: Throwable) {}

            if (effectSettings.giftEffect) {
              val showcase = ActiveGiftShowcase(
                id = showcaseId,
                gift = gift,
                recipientUserId = recipient.userId,
                recipientName = recipient.username,
                senderName = activeUserProfile.username,
                quantity = quantity
              )
              if (activeGiftShowcases.size >= 3) {
                activeGiftShowcases.removeAt(0)
              }
              activeGiftShowcases.add(showcase)
              if (shouldShowTopGiftBanner(effectiveCost)) {
                val bannerData = TopGiftBannerData(
                  id = showcase.id,
                  senderName = activeUserProfile.username,
                  recipientName = recipient.username,
                  giftName = gift.name,
                  quantity = quantity,
                  totalDiamonds = effectiveCost,
                  thumbAssetPath = gift.thumbAssetPath,
                  emoji = gift.emoji
                )
                activeTopGiftBanner = bannerData
                coroutineScope.launch {
                  delay(3800L)
                  if (activeTopGiftBanner?.id == bannerData.id) {
                    activeTopGiftBanner = null
                  }
                }
              }
            }
            activeDockSheet = LiveDockSheetType.NONE
            preselectedGiftRecipientId = null

            broadcastLiveMessage(
              LiveChatMessageItem(
                id = "gift_${showcaseId}_${System.currentTimeMillis()}",
                senderId = activeUserId,
                senderName = activeUserProfile.username,
                senderLevel = activeUserProfile.userLevel,
                senderAvatarUri = activeUserProfile.profileImageUri,
                senderAvatarRes = R.drawable.img_streamer_girl,
                message = "",
                giftThumbAssetPath = gift.thumbAssetPath
              )
            )
            coroutineScope.launch {
              runCatching {
                val targetIndex = (chatMessages.size - 1).coerceAtLeast(0)
                chatListState.animateScrollToItem(targetIndex)
              }
            }
          }
        },
        onOpenRecharge = {
          activeDockSheet = LiveDockSheetType.NONE
          showRechargeDialog = true
        },
        onSaveRoomInfo = { newTitle, newNotice ->
          roomTitle = newTitle
          roomNotice = newNotice
          currentRoom = currentRoom.copy(roomTitle = newTitle)
          LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
          LiveRoomEffectPrefs.saveRoomNotice(context, currentRoom.roomId, newNotice)
          Toast.makeText(context, "Room info updated!", Toast.LENGTH_SHORT).show()
        },
        onSendBeansBag = { beansAmount, qty, extraDuration, crossRoomBroadcast ->
          if (UserProfileStorage.deductBeans(context, beansAmount, activeUserId)) {
            userBeans = UserProfileStorage.getBeansBalance(context, activeUserId)
            val durationNote = if (extraDuration) " (1 min)" else ""
            val crossNote = if (crossRoomBroadcast) " [All Rooms]" else ""
            broadcastLiveMessage(
              LiveChatMessageItem(
                id = "beans_${System.currentTimeMillis()}",
                senderId = "system",
                senderName = "SYSTEM",
                senderLevel = 99,
                senderAvatarUri = null,
                senderAvatarRes = R.drawable.img_profile_max,
                message = "${activeUserProfile.username} dropped a ${com.example.ui.storage.VipSystem.formatCoins(beansAmount)} Beans bag for $qty users$durationNote$crossNote!",
                isSystemNotice = true
              )
            )
            Toast.makeText(context, "Beans bag dropped!", Toast.LENGTH_SHORT).show()
          } else {
            Toast.makeText(context, "Insufficient Beans balance.", Toast.LENGTH_SHORT).show()
          }
        },
        onSelectRoomSkin = { skinId ->
          activeRoomSkinId = skinId
          LiveRoomEffectPrefs.saveRoomSkinId(context, currentRoom.roomId, skinId)
          Toast.makeText(
            context,
            if (skinId.isBlank()) "Default Room Skin applied" else "Room Skin updated",
            Toast.LENGTH_SHORT
          ).show()
        },
        onUpdateEffectSettings = { updated ->
          effectSettings = updated
          LiveRoomEffectPrefs.saveEffects(context, updated)
        },
        isBeautyEnabled = isBeautyFilterEnabled,
        beautyIntensity = beautyIntensity,
        onToggleBeauty = { enabled ->
          isBeautyFilterEnabled = enabled
          Toast.makeText(
            context,
            if (enabled) "Beauty Filter Active" else "Beauty Filter Disabled",
            Toast.LENGTH_SHORT
          ).show()
        },
        onBeautyIntensityChange = { intensity ->
          beautyIntensity = intensity
        },
        isCameraEnabled = isCameraEnabled,
        isFrontCamera = isFrontCamera,
        onToggleCamera = { enabled ->
          isCameraEnabled = enabled
          agora.enableRealCamera(enabled)
          Toast.makeText(
            context,
            if (enabled) "Camera ON" else "Camera OFF",
            Toast.LENGTH_SHORT
          ).show()
        },
        onSwitchCamera = {
          isFrontCamera = !isFrontCamera
          agora.switchCamera()
          Toast.makeText(
            context,
            if (isFrontCamera) "Switched to Front Camera" else "Switched to Back Camera",
            Toast.LENGTH_SHORT
          ).show()
        },
        currentMusicTitle = currentMusicTitle,
        isMusicPlaying = isMusicPlaying,
        musicVolume = musicVolume,
        onSelectMusicTrack = { audioPickerLauncher.launch(arrayOf("audio/*")) },
        onToggleMusicPlayPause = {
          val player = mediaPlayer
          if (player == null) {
            audioPickerLauncher.launch(arrayOf("audio/*"))
          } else if (isMusicPlaying) {
            try { player.pause() } catch (_: Throwable) {}
            isMusicPlaying = false
          } else {
            try { player.start() } catch (_: Throwable) {}
            isMusicPlaying = true
          }
        },
        onStopMusic = {
          try { mediaPlayer?.stop() } catch (_: Throwable) {}
          try { mediaPlayer?.release() } catch (_: Throwable) {}
          mediaPlayer = null
          isMusicPlaying = false
          currentMusicTitle = null
        },
        onMusicVolumeChange = { v ->
          musicVolume = v
          try { mediaPlayer?.setVolume(v, v) } catch (_: Throwable) {}
        },
        onOpenHostControls = {
          activeDockSheet = LiveDockSheetType.NONE
          showHostSettingsDialog = true
        },
        onOpenPkBattle = {
          activeDockSheet = LiveDockSheetType.NONE
          showPkBattleDialog = true
        },
        modifier = Modifier.fillMaxSize().zIndex(30f)
      )

      // -----------------------------------------------------------------------
      // MINI-GAMES DIALOG (Reused from Party Room)
      // -----------------------------------------------------------------------
      if (showGameDialog) {
        PartyGameDialog(
          onDismiss = { showGameDialog = false }
        )
      }

      // -----------------------------------------------------------------------
      // HOST CALL REQUESTS HALF-SCREEN SHEET
      // -----------------------------------------------------------------------
      if (showCallRequestsSheet && isOwner) {
        @OptIn(ExperimentalMaterial3Api::class)
        ModalBottomSheet(
          onDismissRequest = { showCallRequestsSheet = false },
          sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
          containerColor = Color(0xFF13002B),
          contentColor = Color.White,
          shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
          modifier = Modifier.testTag("live_call_requests_sheet")
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 12.dp)
              .navigationBarsPadding()
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.PhoneInTalk, contentDescription = null, tint = NeonCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Call Requests",
                  color = Color.White,
                  fontWeight = FontWeight.Black,
                  fontSize = 17.sp
                )
              }
              IconButton(onClick = { showCallRequestsSheet = false }) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val pendingReq = incomingCallRequest
            if (pendingReq != null) {
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1F0042)),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(16.dp)
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                  ) {
                    AvatarFrameOverlay(
                      size = 44.dp,
                      profileImageUri = pendingReq.avatarUri,
                      avatarRes = pendingReq.avatarRes,
                      showDefaultBorder = true
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                      Text(
                        text = pendingReq.username,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                      Text(
                        text = "Wants to join live voice/video call",
                        color = NeonCyan,
                        fontSize = 11.sp
                      )
                    }
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                      onClick = {
                        val accepted = CallGuestInfo(
                          userId = pendingReq.userId,
                          username = pendingReq.username,
                          avatarUri = pendingReq.avatarUri,
                          avatarRes = pendingReq.avatarRes
                        )
                        activeCallGuest = accepted
                        incomingCallRequest = null
                        currentRoom = currentRoom.copy(
                          activeCallGuest = accepted,
                          incomingCallRequester = null
                        )
                        LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                        com.example.firebase.FirebaseServiceBridge.syncLiveRoomCallStateToRtdb(
                          context = context,
                          roomId = currentRoom.roomId,
                          guestMap = mapOf(
                            "userId" to accepted.userId,
                            "username" to accepted.username,
                            "avatarUri" to accepted.avatarUri,
                            "isMuted" to accepted.isMuted,
                            "joinedTimestamp" to accepted.joinedTimestamp
                          ),
                          incomingRequesterMap = null
                        )
                        showCallRequestsSheet = false
                        Toast.makeText(context, "${pendingReq.username} joined the call!", Toast.LENGTH_SHORT).show()
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF20B86B)),
                      shape = RoundedCornerShape(10.dp),
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                      modifier = Modifier.testTag("call_sheet_accept_btn")
                    ) {
                      Text("OK", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                      onClick = {
                        val name = pendingReq.username
                        incomingCallRequest = null
                        currentRoom = currentRoom.copy(incomingCallRequester = null)
                        LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                        com.example.firebase.FirebaseServiceBridge.syncLiveRoomCallStateToRtdb(
                          context = context,
                          roomId = currentRoom.roomId,
                          guestMap = activeCallGuest?.let { g ->
                            mapOf("userId" to g.userId, "username" to g.username, "avatarUri" to g.avatarUri, "isMuted" to g.isMuted, "joinedTimestamp" to g.joinedTimestamp)
                          },
                          incomingRequesterMap = null
                        )
                        Toast.makeText(context, "Call request from $name cancelled.", Toast.LENGTH_SHORT).show()
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93668)),
                      shape = RoundedCornerShape(10.dp),
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                      modifier = Modifier.testTag("call_sheet_reject_btn")
                    ) {
                      Text("Cancel", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
              Spacer(modifier = Modifier.height(10.dp))
            }

            val connectedGuest = activeCallGuest
            if (connectedGuest != null) {
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1A0038)),
                border = BorderStroke(1.dp, NeonPink.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(16.dp)
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    AvatarFrameOverlay(
                      size = 42.dp,
                      profileImageUri = connectedGuest.avatarUri,
                      avatarRes = connectedGuest.avatarRes,
                      showDefaultBorder = true
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                      Text(connectedGuest.username, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                      Text("Currently in live call", color = Color(0xFF00E676), fontSize = 11.sp)
                    }
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                      onClick = { isCallGuestMuted = !isCallGuestMuted },
                      colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCallGuestMuted) Color(0xFF550011) else Color(0xFF2D005A)
                      ),
                      shape = RoundedCornerShape(10.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                      Text(if (isCallGuestMuted) "Unmute" else "Mute", color = Color.White, fontSize = 11.sp)
                    }
                    Button(
                      onClick = {
                        activeCallGuest = null
                        currentRoom = currentRoom.copy(activeCallGuest = null)
                        LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                        com.example.firebase.FirebaseServiceBridge.syncLiveRoomCallStateToRtdb(
                          context = context,
                          roomId = currentRoom.roomId,
                          guestMap = null,
                          incomingRequesterMap = incomingCallRequest?.let { r ->
                            mapOf("userId" to r.userId, "username" to r.username, "avatarUri" to r.avatarUri, "level" to r.level)
                          }
                        )
                        Toast.makeText(context, "Call ended.", Toast.LENGTH_SHORT).show()
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744)),
                      shape = RoundedCornerShape(10.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                      Text("End Call", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
              Spacer(modifier = Modifier.height(10.dp))
            }

            if (pendingReq == null && connectedGuest == null) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(Color(0xFF1A0038))
                  .padding(20.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "No incoming call requests right now.",
                  color = Color.White.copy(alpha = 0.7f),
                  fontSize = 13.sp
                )
              }
            }
            Spacer(modifier = Modifier.height(14.dp))
          }
        }
      }

      // -----------------------------------------------------------------------
      // EXIT CONFIRMATION DIALOG (Keep vs Exit)
      // -----------------------------------------------------------------------
      if (showExitConfirmDialog) {
        RoomKeepExitDialog(
          onKeep = {
            showExitConfirmDialog = false
            Toast.makeText(context, "Live room kept running in background", Toast.LENGTH_SHORT).show()
            onEscapeRoom()
          },
          onExit = {
            showExitConfirmDialog = false
            if (isHost) {
              LiveRoomStorage.removeRoom(context, currentRoom.roomId)
              LiveRecordStorage.recordLiveSession(
                context = context,
                hostUserId = activeUserId,
                sessionId = currentRoom.roomId,
                startTimeMs = currentRoom.startTimeMs,
                endTimeMs = System.currentTimeMillis(),
                sessionType = "VIDEO"
              )
            }
            Toast.makeText(context, "Left live room", Toast.LENGTH_SHORT).show()
            onExitRoom()
          },
          onDismiss = { showExitConfirmDialog = false }
        )
      }



      // -----------------------------------------------------------------------
      // ROOM OWNER SETTINGS DIALOG (Only available to Host/Creator)
      // -----------------------------------------------------------------------
      if (showPkBattleDialog && isOwner) {
        Dialog(onDismissRequest = { showPkBattleDialog = false }) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .border(
                1.5.dp,
                Brush.horizontalGradient(listOf(Color(0xFFFF00A0), Color(0xFF00E5FF))),
                RoundedCornerShape(20.dp)
              )
              .testTag("pk_battle_dialog"),
            color = Color(0xFF14052B),
            shape = RoundedCornerShape(20.dp)
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "PK Battle",
                  color = NeonGold,
                  fontWeight = FontWeight.Black,
                  fontSize = 17.sp
                )
                IconButton(onClick = { showPkBattleDialog = false }) {
                  Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              var pkOpponentDraft by remember(pkOpponentName) { mutableStateOf(pkOpponentName) }
              OutlinedTextField(
                value = pkOpponentDraft,
                onValueChange = { pkOpponentDraft = it },
                label = { Text("PK Opponent Name", color = NeonCyan) },
                colors = OutlinedTextFieldDefaults.colors(
                  focusedTextColor = Color.White,
                  unfocusedTextColor = Color.White,
                  focusedBorderColor = NeonCyan,
                  unfocusedBorderColor = Color(0xFF6B00B6)
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("pk_opponent_input"),
                shape = RoundedCornerShape(12.dp)
              )
              Spacer(modifier = Modifier.height(12.dp))
              Button(
                onClick = {
                  if (!isPkActive) {
                    pkOpponentName = pkOpponentDraft.trim().ifBlank { "PK Challenger" }
                    pkHostScore = 0L
                    pkOpponentScore = 0L
                    pkSecondsRemaining = 180
                    pkResultBanner = null
                    isPkActive = true
                    com.example.firebase.FirebaseServiceBridge.syncLivePkState(
                      context = context,
                      roomId = currentRoom.roomId,
                      isPkActive = true,
                      hostName = currentRoom.hostName,
                      hostScore = 0L,
                      opponentId = pkOpponentId,
                      opponentName = pkOpponentName,
                      opponentScore = 0L,
                      secondsRemaining = 180
                    )
                    Toast.makeText(context, "PK Battle started vs $pkOpponentName!", Toast.LENGTH_SHORT).show()
                  } else {
                    isPkActive = false
                    pkResultBanner = when {
                      pkHostScore > pkOpponentScore -> "PK ENDED: ${currentRoom.hostName} Wins!"
                      pkOpponentScore > pkHostScore -> "PK ENDED: $pkOpponentName Wins!"
                      else -> "PK ENDED: Draw!"
                    }
                    com.example.firebase.FirebaseServiceBridge.syncLivePkState(
                      context = context,
                      roomId = currentRoom.roomId,
                      isPkActive = false,
                      hostName = currentRoom.hostName,
                      hostScore = pkHostScore,
                      opponentId = pkOpponentId,
                      opponentName = pkOpponentName,
                      opponentScore = pkOpponentScore,
                      secondsRemaining = 0
                    )
                  }
                  showPkBattleDialog = false
                },
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("btn_toggle_pk_battle"),
                colors = ButtonDefaults.buttonColors(
                  containerColor = if (isPkActive) Color(0xFFFF1744) else NeonPink
                ),
                shape = RoundedCornerShape(12.dp)
              ) {
                Text(
                  text = if (isPkActive) "End PK Battle" else "Start 3:00 PK Battle",
                  color = Color.White,
                  fontWeight = FontWeight.Black
                )
              }
            }
          }
        }
      }

      if (showHostSettingsDialog && isOwner) {
        Dialog(
          onDismissRequest = { showHostSettingsDialog = false },
          properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnClickOutside = true
          )
        ) {
          BottomSheetModalDialogContainer(onDismiss = { showHostSettingsDialog = false }) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.60f)
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .testTag("live_host_settings_sheet"),
              color = Color(0xFF1C1B22)
            ) {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .navigationBarsPadding()
              ) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Box(
                    modifier = Modifier
                      .width(36.dp)
                      .height(4.dp)
                      .clip(RoundedCornerShape(2.dp))
                      .background(Color.White.copy(alpha = 0.28f))
                  )
                }
                LazyColumn(
                  modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
              item {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      Icons.Filled.Security,
                      contentDescription = null,
                      tint = NeonCyan
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                      "HOST & ROOM POWERS",
                      color = Color.White,
                      fontWeight = FontWeight.Black,
                      fontSize = 16.sp
                    )
                  }
                  IconButton(onClick = { showHostSettingsDialog = false }) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                  }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // SECTION 1: CHANGE ROOM / BOOT NAME (বুটের নাম)
                var editTitleText by remember { mutableStateOf(roomTitle) }
                OutlinedTextField(
                  value = editTitleText,
                  onValueChange = { editTitleText = it },
                  label = { Text("Room / Boot Name (বুটের নাম)", color = NeonCyan) },
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = Color(0xFF6B00B6)
                  ),
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                  onClick = {
                    roomTitle = editTitleText.trim().ifBlank { "Live Stream" }
                    currentRoom = currentRoom.copy(roomTitle = roomTitle)
                    LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                    Toast.makeText(context, "Room name updated!", Toast.LENGTH_SHORT).show()
                  },
                  modifier = Modifier.fillMaxWidth(),
                  colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                  shape = RoundedCornerShape(10.dp)
                ) {
                  Text("Save Room / Boot Name", color = Color.Black, fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(color = Color(0xFF2C0054), modifier = Modifier.padding(vertical = 12.dp))

                // SECTION 1B: CAMERA, BEAUTY FILTER, MUSIC & PK BATTLE
                Text("Camera & Beauty Filter", color = NeonGold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      if (isCameraEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                      contentDescription = null,
                      tint = NeonCyan,
                      modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                      Text("Camera ON / OFF", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                      Text(if (isCameraEnabled) "Camera video active" else "Camera video paused", color = Color.White.copy(alpha = 0.6f), fontSize = 10.5.sp)
                    }
                  }
                  Switch(
                    checked = isCameraEnabled,
                    onCheckedChange = {
                      isCameraEnabled = it
                      agora.enableRealCamera(it)
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NeonCyan)
                  )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                  onClick = {
                    isFrontCamera = !isFrontCamera
                    agora.switchCamera()
                    Toast.makeText(
                      context,
                      if (isFrontCamera) "Switched to Front Camera" else "Switched to Back Camera",
                      Toast.LENGTH_SHORT
                    ).show()
                  },
                  modifier = Modifier.fillMaxWidth(),
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2B0054)),
                  shape = RoundedCornerShape(10.dp)
                ) {
                  Icon(Icons.Filled.FlipCameraAndroid, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = if (isFrontCamera) "Switch to Back Camera" else "Switch to Front Camera",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                  )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column {
                    Text("Beauty Filter", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text("Soft skin & studio lighting enhancement", color = Color.White.copy(alpha = 0.6f), fontSize = 10.5.sp)
                  }
                  Switch(
                    checked = isBeautyFilterEnabled,
                    onCheckedChange = { isBeautyFilterEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NeonPink)
                  )
                }

                if (isBeautyFilterEnabled) {
                  Text(
                    text = "Filter Intensity: ${(beautyIntensity * 100).toInt()}%",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp
                  )
                  Slider(
                    value = beautyIntensity,
                    onValueChange = { beautyIntensity = it },
                    valueRange = 0.1f..1.0f,
                    colors = SliderDefaults.colors(thumbColor = NeonPink, activeTrackColor = NeonPink)
                  )
                }

                HorizontalDivider(color = Color(0xFF2C0054), modifier = Modifier.padding(vertical = 12.dp))

                // SECTION 1C: ROOM MUSIC PLAYER
                Text("Live Room Music", color = NeonGold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                  text = currentMusicTitle ?: "No music track selected",
                  color = if (currentMusicTitle != null) NeonCyan else Color.White.copy(alpha = 0.65f),
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Button(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2C0059)),
                    shape = RoundedCornerShape(10.dp)
                  ) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = NeonPink, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Select Music", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                  }
                  IconButton(
                    onClick = {
                      val player = mediaPlayer
                      if (player == null) {
                        audioPickerLauncher.launch(arrayOf("audio/*"))
                      } else if (isMusicPlaying) {
                        try { player.pause() } catch (_: Throwable) {}
                        isMusicPlaying = false
                      } else {
                        try { player.start() } catch (_: Throwable) {}
                        isMusicPlaying = true
                      }
                    }
                  ) {
                    Icon(
                      if (isMusicPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                      contentDescription = "Play or Pause Music",
                      tint = NeonCyan
                    )
                  }
                  IconButton(
                    onClick = {
                      try { mediaPlayer?.stop() } catch (_: Throwable) {}
                      try { mediaPlayer?.release() } catch (_: Throwable) {}
                      mediaPlayer = null
                      isMusicPlaying = false
                      currentMusicTitle = null
                    }
                  ) {
                    Icon(Icons.Filled.Stop, contentDescription = "Stop Music", tint = Color(0xFFFF5252))
                  }
                }

                Slider(
                  value = musicVolume,
                  onValueChange = { v ->
                    musicVolume = v
                    try { mediaPlayer?.setVolume(v, v) } catch (_: Throwable) {}
                  },
                  valueRange = 0f..1f,
                  colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                )

                HorizontalDivider(color = Color(0xFF2C0054), modifier = Modifier.padding(vertical = 12.dp))

                // SECTION 1D: PK BATTLE MATCH CONTROL
                Text("PK Battle Control", color = NeonGold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(6.dp))
                var pkOpponentDraft by remember(pkOpponentName) { mutableStateOf(pkOpponentName) }
                OutlinedTextField(
                  value = pkOpponentDraft,
                  onValueChange = { pkOpponentDraft = it },
                  label = { Text("PK Opponent Name", color = NeonCyan) },
                  colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = NeonCyan,
                    unfocusedBorderColor = Color(0xFF6B00B6)
                  ),
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                  onClick = {
                    if (!isPkActive) {
                      pkOpponentName = pkOpponentDraft.trim().ifBlank { "PK Challenger" }
                      pkHostScore = 0L
                      pkOpponentScore = 0L
                      pkSecondsRemaining = 180
                      pkResultBanner = null
                      isPkActive = true
                      com.example.firebase.FirebaseServiceBridge.syncLivePkState(
                        context = context,
                        roomId = currentRoom.roomId,
                        isPkActive = true,
                        hostName = currentRoom.hostName,
                        hostScore = 0L,
                        opponentId = pkOpponentId,
                        opponentName = pkOpponentName,
                        opponentScore = 0L,
                        secondsRemaining = 180
                      )
                      Toast.makeText(context, "PK Battle started vs $pkOpponentName!", Toast.LENGTH_SHORT).show()
                      showHostSettingsDialog = false
                    } else {
                      isPkActive = false
                      pkResultBanner = when {
                        pkHostScore > pkOpponentScore -> "PK ENDED: ${currentRoom.hostName} Wins!"
                        pkOpponentScore > pkHostScore -> "PK ENDED: $pkOpponentName Wins!"
                        else -> "PK ENDED: Draw!"
                      }
                      com.example.firebase.FirebaseServiceBridge.syncLivePkState(
                        context = context,
                        roomId = currentRoom.roomId,
                        isPkActive = false,
                        hostName = currentRoom.hostName,
                        hostScore = pkHostScore,
                        opponentId = pkOpponentId,
                        opponentName = pkOpponentName,
                        opponentScore = pkOpponentScore,
                        secondsRemaining = 0
                      )
                    }
                  },
                  modifier = Modifier.fillMaxWidth(),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPkActive) Color(0xFFFF1744) else NeonPink
                  ),
                  shape = RoundedCornerShape(10.dp)
                ) {
                  Text(
                    text = if (isPkActive) "End PK Battle" else "Start 3:00 PK Battle",
                    color = Color.White,
                    fontWeight = FontWeight.Black
                  )
                }

                HorizontalDivider(color = Color(0xFF2C0054), modifier = Modifier.padding(vertical = 12.dp))

                // SECTION 2: ROOM PERMISSIONS
                Text("Room Permissions", color = NeonGold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(6.dp))

                // 2a. Allow Comments
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column {
                    Text("Allow Comments", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text("Enable audience real-time chat messages", color = Color.White.copy(alpha = 0.6f), fontSize = 10.5.sp)
                  }
                  Switch(
                    checked = allowComments,
                    onCheckedChange = { allowComments = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NeonPink)
                  )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2b. Allow Gifts
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column {
                    Text("Allow Gifts", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text("Accept virtual gifts and tips from viewers", color = Color.White.copy(alpha = 0.6f), fontSize = 10.5.sp)
                  }
                  Switch(
                    checked = allowGifts,
                    onCheckedChange = { allowGifts = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NeonGold)
                  )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2c. Allow Call Requests
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column {
                    Text("Allow Audio Calls", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text("Viewers can send call requests to join live", color = Color.White.copy(alpha = 0.6f), fontSize = 10.5.sp)
                  }
                  Switch(
                    checked = allowCallRequests,
                    onCheckedChange = { allowCallRequests = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NeonCyan)
                  )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 2d. Lock Room (Private)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column {
                    Text("Lock Room (Private)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text("Prevent unauthorized users from entering", color = Color.White.copy(alpha = 0.6f), fontSize = 10.5.sp)
                  }
                  Switch(
                    checked = isRoomLocked,
                    onCheckedChange = {
                      isRoomLocked = it
                      currentRoom = currentRoom.copy(isLocked = isRoomLocked)
                      LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFFFF1744))
                  )
                }

                HorizontalDivider(color = Color(0xFF2C0054), modifier = Modifier.padding(vertical = 12.dp))

                // SECTION 3: APPROVED GUEST & CALL POWERS
                Text("Approved Guest & Call Permissions", color = NeonGold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column {
                    Text("Auto-Approve VIP Callers", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text("Automatically connect verified/VIP guests", color = Color.White.copy(alpha = 0.6f), fontSize = 10.5.sp)
                  }
                  Switch(
                    checked = autoApproveVipCalls,
                    onCheckedChange = { autoApproveVipCalls = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Color(0xFF00E676))
                  )
                }

                if (activeCallGuest != null) {
                  Spacer(modifier = Modifier.height(6.dp))
                  Button(
                    onClick = {
                      activeCallGuest = null
                      currentRoom = currentRoom.copy(activeCallGuest = null)
                      LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                      Toast.makeText(context, "Active guest disconnected.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF1744)),
                    shape = RoundedCornerShape(10.dp)
                  ) {
                    Text("Disconnect Active Guest (${activeCallGuest?.username})", color = Color.White, fontWeight = FontWeight.Bold)
                  }
                }

                HorizontalDivider(color = Color(0xFF2C0054), modifier = Modifier.padding(vertical = 12.dp))

                // SECTION 4: USER MANAGEMENT (Viewers List + Moderation)
                Text("Manage Users in Room", color = NeonGold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
              }

              // List current room viewers
              items(roomViewers.filter { it.userId != activeUserId }, key = { it.userId }) { viewer ->
                LaunchedEffect(viewer.userId) {
                  UserProfileStorage.fetchUserProfileFromFirestore(context, viewer.userId)
                }
                val vProfile = remember(viewer.userId, profileSyncSignal) {
                  UserProfileStorage.getProfileForUser(context, viewer.userId)
                }
                val resolvedViewerId = vProfile.displayUserId.ifBlank {
                  viewer.displayUserId.ifBlank { viewer.userId }
                }
                val isTargetAdmin = adminList.contains(viewer.userId)
                val isTargetMuted = mutedList.contains(viewer.userId)

                Card(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                  colors = CardDefaults.cardColors(containerColor = Color(0xFF1E0038)),
                  border = BorderStroke(0.8.dp, Color(0xFF4A0082))
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      val viewerFrame = StoreCenterStorage.getEquippedFrame(context, viewer.userId)
                      AvatarFrameOverlay(
                        size = 30.dp,
                        frame = viewerFrame,
                        profileImageUri = viewer.avatarUri ?: vProfile.profileImageUri,
                        avatarRes = viewer.avatarRes
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Column {
                        Text(viewer.username.ifBlank { vProfile.username }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text("ID: $resolvedViewerId", color = NeonCyan, fontSize = 9.sp)
                      }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                      // Admin toggle
                      Button(
                        onClick = {
                          if (isTargetAdmin) {
                            adminList.remove(viewer.userId)
                            Toast.makeText(context, "Revoked admin from ${viewer.username}", Toast.LENGTH_SHORT).show()
                          } else {
                            adminList.add(viewer.userId)
                            Toast.makeText(context, "Granted admin to ${viewer.username}", Toast.LENGTH_SHORT).show()
                          }
                          currentRoom = currentRoom.copy(adminUserIds = adminList)
                          LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                        },
                        colors = ButtonDefaults.buttonColors(
                          containerColor = if (isTargetAdmin) Color(0xFF880E4F) else Color(0xFF00B0FF)
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                      ) {
                        Text(if (isTargetAdmin) "Revoke" else "Admin", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                      }

                      // Mute toggle
                      Button(
                        onClick = {
                          if (isTargetMuted) {
                            mutedList.remove(viewer.userId)
                            Toast.makeText(context, "Unmuted ${viewer.username}", Toast.LENGTH_SHORT).show()
                          } else {
                            mutedList.add(viewer.userId)
                            Toast.makeText(context, "Muted ${viewer.username}", Toast.LENGTH_SHORT).show()
                          }
                          currentRoom = currentRoom.copy(mutedUserIds = mutedList)
                          LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF424242)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                      ) {
                        Text(if (isTargetMuted) "Unmute" else "Mute", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                      }

                      // Kick
                      Button(
                        onClick = {
                          kickedList.add(viewer.userId)
                          roomViewers.removeAll { it.userId == viewer.userId }
                          currentRoom = currentRoom.copy(kickedUserIds = kickedList)
                          LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
                          Toast.makeText(context, "${viewer.username} was kicked.", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                      ) {
                        Text("Kick", fontSize = 9.sp, fontWeight = FontWeight.Black)
                      }
                    }
                  }
                }
              }

              item {
                HorizontalDivider(color = Color(0xFF2C0054), modifier = Modifier.padding(vertical = 12.dp))

                // SECTION 5: END LIVE STREAM BUTTON
                Button(
                  onClick = {
                    showHostSettingsDialog = false
                    LiveRoomStorage.removeRoom(context, currentRoom.roomId)
                    onExitRoom()
                  },
                  modifier = Modifier.fillMaxWidth(),
                  colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD50000)),
                  shape = RoundedCornerShape(12.dp)
                ) {
                  Text("End Live Stream", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
              }
            }
          }
        }
      }
    }
  }

      // -----------------------------------------------------------------------
      // USER PROFILE PREVIEW DIALOG (Real User Info, CP & Agency, Social Actions, Leave Seat)
      // -----------------------------------------------------------------------
      selectedUserForProfile?.let { (uId, uName, uAvatarUri) ->
        val profileData = UserProfileStorage.getProfileForUser(context, uId)
        val isTargetAdmin = adminList.contains(uId)
        val isTargetMuted = mutedList.contains(uId)
        val isTargetOnSeat = activeCallGuest?.userId == uId

        PartyUserProfileDialog(
          targetUser = PartyParticipant(
            userId = uId,
            username = uName.ifBlank { profileData.username },
            avatarUri = uAvatarUri ?: profileData.profileImageUri,
            avatarRes = R.drawable.img_streamer_girl,
            frameId = profileData.equippedFrameId ?: com.example.ui.storage.StoreCenterStorage.getEquippedFrame(context, uId)?.id,
            level = profileData.userLevel.coerceAtLeast(1),
            vipLevel = profileData.vipLevel,
            isVipEnabled = profileData.isVipEnabled,
            isVipHidden = profileData.isVipHidden,
            gender = profileData.gender,
            country = profileData.country,
            countryFlag = profileData.countryFlag,
            isHost = uId == currentRoom.hostUserId,
            isAdmin = isTargetAdmin,
            isOnline = true,
            isMutedOnSeat = isTargetMuted || (isTargetOnSeat && isCallGuestMuted),
            seatNumber = if (isTargetOnSeat) 1 else null
          ),
          currentUserId = activeUserId,
          isViewerOwner = isOwner,
          viewerAdminPermissions = if (isAdmin) AdminPermissions() else null,
          onDismiss = { selectedUserForProfile = null },
          onSendMessage = { p ->
            selectedUserForProfile = null
            directChatConversation = ChatConversation(
              id = p.userId,
              name = p.username.ifBlank { "User ${p.userId}" },
              avatarUri = p.avatarUri,
              avatarRes = com.erlive.app.R.drawable.img_streamer_girl
            )
          },
          onSendGift = { target ->
            selectedUserForProfile = null
            preselectedGiftRecipientId = target.userId
            activeDockSheet = LiveDockSheetType.GIFT_PANEL
          },
          onMuteParticipant = { p, newMuteState ->
            if (activeCallGuest?.userId == p.userId) {
              isCallGuestMuted = newMuteState
            }
            if (newMuteState) {
              if (!mutedList.contains(p.userId)) mutedList.add(p.userId)
            } else {
              mutedList.remove(p.userId)
            }
            currentRoom = currentRoom.copy(mutedUserIds = mutedList)
            LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
          },
          onRemoveFromSeat = { p ->
            if (activeCallGuest?.userId == p.userId) {
              activeCallGuest = null
              currentRoom = currentRoom.copy(activeCallGuest = null)
              LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
            }
            selectedUserForProfile = null
          },
          onKickParticipant = { p ->
            kickedList.add(p.userId)
            roomViewers.removeAll { it.userId == p.userId }
            if (activeCallGuest?.userId == p.userId) {
              activeCallGuest = null
            }
            currentRoom = currentRoom.copy(kickedUserIds = kickedList, activeCallGuest = activeCallGuest)
            LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
            selectedUserForProfile = null
          },
          onToggleAdmin = { p ->
            if (adminList.contains(p.userId)) {
              adminList.remove(p.userId)
            } else {
              adminList.add(p.userId)
            }
            currentRoom = currentRoom.copy(adminUserIds = adminList)
            LiveRoomStorage.saveOrUpdateRoom(context, currentRoom)
          },
          onOpenFullProfile = { p ->
            selectedUserForProfile = null
            fullProfileTargetUserId = p.userId
          }
        )
      }

      fullProfileTargetUserId?.let { targetUid ->
        com.example.ui.screens.UserProfileDetailScreen(
          targetUserId = targetUid,
          allowEdit = false,
          onBack = { fullProfileTargetUserId = null }
        )
      }

      if (showRechargeDialog) {
        Dialog(
          onDismissRequest = { showRechargeDialog = false },
          properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
          com.example.ui.screens.DiamondTopUpAndVipMallScreen(
            onBack = {
              showRechargeDialog = false
              userDiamonds = UserProfileStorage.getDiamondBalance(context, activeUserId)
            }
          )
        }
      }

      if (showViewersListSheet) {
        @OptIn(ExperimentalMaterial3Api::class)
        ModalBottomSheet(
          onDismissRequest = { showViewersListSheet = false },
          sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
          containerColor = Color(0xFF13002B),
          contentColor = Color.White,
          shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
          modifier = Modifier.testTag("live_viewers_list_sheet")
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 12.dp)
              .navigationBarsPadding()
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Visibility, contentDescription = null, tint = NeonCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Viewers (${effectiveViewerCount})",
                  color = Color.White,
                  fontWeight = FontWeight.Black,
                  fontSize = 17.sp
                )
              }
              IconButton(onClick = { showViewersListSheet = false }) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
              }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (displayViewers.isEmpty()) {
              Text(
                text = "No viewers currently listed.",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 18.dp)
              )
            } else {
              LazyColumn(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                items(displayViewers, key = { it.userId }) { viewer ->
                  LaunchedEffect(viewer.userId) {
                    UserProfileStorage.fetchUserProfileFromFirestore(context, viewer.userId)
                  }
                  val vProfile = remember(viewer.userId, profileSyncSignal) {
                    UserProfileStorage.getProfileForUser(context, viewer.userId)
                  }
                  val vFrame = remember(viewer.userId, profileSyncSignal) {
                    StoreCenterStorage.getEquippedFrame(context, viewer.userId)
                  }
                  val resolvedViewerId = vProfile.displayUserId.ifBlank {
                    viewer.displayUserId.ifBlank { viewer.userId }
                  }
                  Card(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clickable {
                        showViewersListSheet = false
                        selectedUserForProfile = Triple(
                          viewer.userId,
                          viewer.username.ifBlank { vProfile.username },
                          viewer.avatarUri ?: vProfile.profileImageUri
                        )
                      }
                      .testTag("live_viewer_row_${viewer.userId}"),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1F0042)),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(14.dp)
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                      ) {
                        AvatarFrameOverlay(
                          size = 40.dp,
                          fitWithinSize = if (vFrame != null) 46.dp else null,
                          frame = vFrame,
                          profileImageUri = viewer.avatarUri ?: vProfile.profileImageUri,
                          avatarRes = viewer.avatarRes,
                          showDefaultBorder = vFrame == null
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                          Text(
                            text = viewer.username.ifBlank { vProfile.username },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                          )
                          Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                          ) {
                            Text(
                              text = "ID: $resolvedViewerId",
                              color = NeonCyan,
                              fontSize = 11.sp,
                              fontWeight = FontWeight.Medium
                            )
                            Text(
                              text = "Lv.${maxOf(viewer.level, vProfile.userLevel).coerceAtLeast(1)}",
                              color = Color(0xFFFFE082),
                              fontSize = 11.sp,
                              fontWeight = FontWeight.Bold
                            )
                            if (vProfile.vipLevel > 0 && vProfile.isVipEnabled && !vProfile.isVipHidden) {
                              SvipCrestBadgeIcon(
                                userId = viewer.userId,
                                profile = vProfile,
                                size = 18.dp
                              )
                              Text(
                                text = "SVIP ${vProfile.vipLevel}",
                                color = Color(0xFFFFD700),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                              )
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // -----------------------------------------------------------------------
      // FULL SCREEN VIDEO / SVGA ENTRANCE OVERLAY (Bounded cleanly between header & dock)
      // -----------------------------------------------------------------------
      if (effectSettings.entranceEffect && showEntranceVideo && equippedVehicleId != null) {
        val rawRes = when (equippedVehicleId) {
          "entry_celestial_goddess" -> com.erlive.app.R.raw.entry_celestial_goddess
          "entry_cloud_fairy" -> com.erlive.app.R.raw.entry_cloud_fairy
          else -> null
        }
        val title = when (equippedVehicleId) {
          "entry_celestial_goddess" -> "Celestial Lotus Goddess"
          "entry_cloud_fairy" -> "Cloud Palace Fairy"
          else -> equippedVehicleItem?.name ?: "VIP Entrance"
        }
        FullScreenVideoEntranceOverlay(
          videoRawResId = rawRes,
          mediaUri = customVehicleMediaUri,
          userName = activeUserProfile.username,
          userAvatarUri = activeUserProfile.profileImageUri,
          entranceTitle = title,
          durationSeconds = 6,
          topClearance = liveOverlayTopClearance,
          bottomClearance = liveOverlayBottomClearance,
          onDismiss = { showEntranceVideo = false }
        )
      }

      // Direct 1-on-1 Chat Detail Dialog from User Profile Modal
      directChatConversation?.let { chat ->
        ChatDetailDialog(
          chat = chat,
          onDismiss = { directChatConversation = null }
        )
      }

      // -----------------------------------------------------------------------
      // FULL-SCREEN ANIMATED GIFT SHOWCASE (Respects top/bottom bar clearances)
      // -----------------------------------------------------------------------
      if (effectSettings.giftEffect) {
        GiftShowcaseOverlay(
          activeShowcases = activeGiftShowcases,
          rootCenterProvider = {
            Offset(
              x = rootWindowOrigin.x + rootWindowSize.width / 2f,
              y = rootWindowOrigin.y + rootWindowSize.height / 2f
            )
          },
          targetCenterProvider = { targetUid ->
            when (targetUid) {
              currentRoom.hostUserId -> hostAvatarCenter
              activeCallGuest?.userId -> guestAvatarCenter ?: audiencePillCenter ?: hostAvatarCenter
              else -> audiencePillCenter ?: hostAvatarCenter
            }
          },
          onArrivedAtProfile = { targetUid ->
            giftArrivalPulseUserId = targetUid
            coroutineScope.launch {
              delay(560L)
              if (giftArrivalPulseUserId == targetUid) {
                giftArrivalPulseUserId = null
              }
            }
          },
          onShowcaseFinished = { finished ->
            activeGiftShowcases.removeAll { it.id == finished.id }
          },
          topClearance = liveOverlayTopClearance,
          bottomClearance = liveOverlayBottomClearance
        )
      }
  }
  }
}

/**
 * Animated sound waves equalizer bars.
 * Flanks caller avatar to create live audio stream effect matching reference HTML & image.
 */
@Composable
fun AudioEqualizerWaves(
  modifier: Modifier = Modifier,
  color: Color = NeonCyan
) {
  val infiniteTransition = rememberInfiniteTransition(label = "audio_waves")
  val h1 by infiniteTransition.animateFloat(
    initialValue = 6f,
    targetValue = 22f,
    animationSpec = infiniteRepeatable(
      animation = tween(400, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "h1"
  )
  val h2 by infiniteTransition.animateFloat(
    initialValue = 18f,
    targetValue = 7f,
    animationSpec = infiniteRepeatable(
      animation = tween(340, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "h2"
  )
  val h3 by infiniteTransition.animateFloat(
    initialValue = 10f,
    targetValue = 26f,
    animationSpec = infiniteRepeatable(
      animation = tween(460, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "h3"
  )

  Row(
    modifier = modifier,
    horizontalArrangement = Arrangement.spacedBy(2.5.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .width(3.dp)
        .height(h1.dp)
        .clip(RoundedCornerShape(2.dp))
        .background(color)
    )
    Box(
      modifier = Modifier
        .width(3.dp)
        .height(h3.dp)
        .clip(RoundedCornerShape(2.dp))
        .background(color)
    )
    Box(
      modifier = Modifier
        .width(3.dp)
        .height(h2.dp)
        .clip(RoundedCornerShape(2.dp))
        .background(color)
    )
  }
}


