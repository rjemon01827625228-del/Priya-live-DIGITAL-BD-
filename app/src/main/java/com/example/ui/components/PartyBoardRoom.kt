package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import com.example.ui.screens.ChatConversation
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.GlassGlowTokens
import com.example.ui.util.CropAspectRatio
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.storage.AtomicPartySeat
import com.example.ui.storage.LiveRecordStorage
import com.example.ui.storage.LocalImageStorage
import com.example.ui.storage.PartySeatEngine
import com.example.ui.storage.PartySeatFirestoreSync
import com.example.ui.storage.SavedAudioRoom
import com.example.ui.storage.SeatActionResult
import com.example.ui.storage.SeatOccupantProfile
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import com.example.ui.storage.VipSystem
import com.example.ui.loading.PriyaLoadingManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume

data class PartyRoomChatMessage(
  val messageId: String = "",
  val senderUid: String = "",
  val senderName: String = "",
  val senderAvatarUri: String? = null,
  val senderLevel: Int = 1,
  val content: String = "",
  val timestamp: Long = System.currentTimeMillis(),
  val emojiId: String? = null,
  val emojiThumbResId: Int? = null,
  val giftThumbAssetPath: String? = null,
  val giftRecipientUid: String? = null,
  val giftDiamonds: Long = 0L
)

data class PartyRoomSeatState(
  val seatNumber: Int = 1,
  val isOccupied: Boolean = false,
  val isLocked: Boolean = false,
  val userId: String? = null,
  val userName: String? = null,
  val userAvatarUri: String? = null,
  val userFrameId: String? = null,
  val userFrameUrl: String? = null,
  val userLevel: Int = 1,
  val userGender: String = "Female",
  val userCountry: String = "Bangladesh",
  val userCountryFlag: String = "🇧🇩",
  val isSpeaking: Boolean = false,
  val isMuted: Boolean = false,
  val isMutedByHost: Boolean = false,
  val sessionId: String? = null
)

data class PartyRoomStateData(
  val roomId: String = "",
  val roomTitle: String = "Party Board",
  val hostUid: String = "",
  val hostName: String = "Host",
  val hostAvatarUri: String? = null,
  val hostUserId: String = "",
  val hostPID: String = "",
  val coverUri: String? = null,
  val isLocked: Boolean = false,
  val seatCount: Int = 8,
  val viewerCount: Int = 1,
  val coinPool: Long = 0L,
  val roomSkinId: String = "skin_sunset_beach",
  val customSkinUriString: String? = null
)

/**
 * Visual Color Palettes for the Glowing Seats matching the reference image:
 * No.1: Royal Purple / Violet
 * No.2: Electric Blue / Cobalt
 * No.3: Golden Amber / Orange
 * No.4: Hot Pink / Magenta
 * No.5: Radiant Crimson / Red
 * No.6: Electric Aqua / Sky Cyan
 * No.7: Neon Violet / Purple
 * No.8: Vibrant Emerald Green
 */
data class SeatColorTheme(
  val primaryColor: Color,
  val secondaryColor: Color,
  val glowColor: Color,
  val borderBrush: Brush
)

fun getSeatTheme(seatNumber: Int): SeatColorTheme {
  return when ((seatNumber - 1) % 8) {
    0 -> SeatColorTheme(
      primaryColor = Color(0xFF9C27B0),
      secondaryColor = Color(0xFF6A1B9A),
      glowColor = Color(0xFFD500F9),
      borderBrush = Brush.sweepGradient(listOf(Color(0xFFD500F9), Color(0xFFBA68C8), Color(0xFF8E24AA), Color(0xFFD500F9)))
    )
    1 -> SeatColorTheme(
      primaryColor = Color(0xFF0070F3),
      secondaryColor = Color(0xFF0D47A1),
      glowColor = Color(0xFF00D9FF),
      borderBrush = Brush.sweepGradient(listOf(Color(0xFF00D9FF), Color(0xFF2979FF), Color(0xFF0052CC), Color(0xFF00D9FF)))
    )
    2 -> SeatColorTheme(
      primaryColor = Color(0xFFFF9100),
      secondaryColor = Color(0xFFE65100),
      glowColor = Color(0xFFFFD700),
      borderBrush = Brush.sweepGradient(listOf(Color(0xFFFFD700), Color(0xFFFF9100), Color(0xFFFF6D00), Color(0xFFFFD700)))
    )
    3 -> SeatColorTheme(
      primaryColor = Color(0xFFFF1493),
      secondaryColor = Color(0xFF880E4F),
      glowColor = Color(0xFFFF4081),
      borderBrush = Brush.sweepGradient(listOf(Color(0xFFFF4081), Color(0xFFFF007F), Color(0xFFC2185B), Color(0xFFFF4081)))
    )
    4 -> SeatColorTheme(
      primaryColor = Color(0xFFFF1744),
      secondaryColor = Color(0xFFB71C1C),
      glowColor = Color(0xFFFF5252),
      borderBrush = Brush.sweepGradient(listOf(Color(0xFFFF5252), Color(0xFFFF1744), Color(0xFFD50000), Color(0xFFFF5252)))
    )
    5 -> SeatColorTheme(
      primaryColor = Color(0xFF00E5FF),
      secondaryColor = Color(0xFF006064),
      glowColor = Color(0xFF00B0FF),
      borderBrush = Brush.sweepGradient(listOf(Color(0xFF00E5FF), Color(0xFF18FFFF), Color(0xFF0091EA), Color(0xFF00E5FF)))
    )
    6 -> SeatColorTheme(
      primaryColor = Color(0xFFA855F7),
      secondaryColor = Color(0xFF4A148C),
      glowColor = Color(0xFFC084FC),
      borderBrush = Brush.sweepGradient(listOf(Color(0xFFC084FC), Color(0xFFA855F7), Color(0xFF7C3AED), Color(0xFFC084FC)))
    )
    else -> SeatColorTheme(
      primaryColor = Color(0xFF00E676),
      secondaryColor = Color(0xFF1B5E20),
      glowColor = Color(0xFF10B981),
      borderBrush = Brush.sweepGradient(listOf(Color(0xFF10B981), Color(0xFF00E676), Color(0xFF00C853), Color(0xFF10B981)))
    )
  }
}

fun getSeatOrbDrawableRes(seatNumber: Int): Int {
  return when ((seatNumber - 1) % 8) {
    0 -> com.erlive.app.R.drawable.ic_party_seat_1
    1 -> com.erlive.app.R.drawable.ic_party_seat_2
    2 -> com.erlive.app.R.drawable.ic_party_seat_3
    3 -> com.erlive.app.R.drawable.ic_party_seat_4
    4 -> com.erlive.app.R.drawable.ic_party_seat_5
    5 -> com.erlive.app.R.drawable.ic_party_seat_6
    6 -> com.erlive.app.R.drawable.ic_party_seat_7
    else -> com.erlive.app.R.drawable.ic_party_seat_8
  }
}

/**
 * Animated Floating Gift / Reaction on Party Board
 */
data class ActiveGiftDisplay(
  val id: Long,
  val emoji: String,
  val title: String,
  val sender: String,
  val thumbAssetPath: String = ""
)

/**
 * Animated Emoji Reaction displayed centered on a User's Seat Avatar
 */
data class ActiveSeatEmojiReaction(
  val id: Long,
  val seatNumber: Int,
  val emojiId: String,
  val thumbResId: Int
)

enum class PartyEventId {
  OFFICIAL_HELPLINE,
  MEGA_MANAGER_RECRUITMENT
}

data class PartyEventSlide(
  val eventId: PartyEventId,
  val badgeEmoji: String,
  val title: String,
  val heading: String,
  val subtitle: String,
  val gradientColors: List<Color>,
  val accentColor: Color
)

/**
 * FULL-SCREEN INTERACTIVE PARTY BOARD
 * Closely follows the reference image:
 * - Scenic mountain lake twilight balcony background
 * - Top header with Host capsule, user ID, audience count, share, more, exit, and PK button
 * - Center: 8 seats initially (expandable to 12 or 16 maximum) in a 2-row layout
 * - Exact glowing circular seat designs with ||| 🎤 ||| audio wave bars inside empty state
 * - Bottom action bar with exactly 6 options:
 *   Mute | Mic | Message | Gift | Game | Menu
 * - Menu button is at extreme bottom-right, opening a floating dark/neon glassmorphism popup:
 *   ⚙️ Settings, 🎵 Music, 🔒 Room Lock, 🔐 Seat Lock, 🔓 Seat Open
 * - Local room state synchronization: no fake users, no fake chats, no fake coins, no fake games.
 */
@Composable
fun PartyBoardRoom(
  room: SavedAudioRoom,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  KeepScreenOnEffect(enabled = true)
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  // ---------------------------------------------------------------------------
  // AUTHENTICATED REAL USER DATA (From Profile Storage — Reactively Observed)
  // ---------------------------------------------------------------------------
  val currentUserId = remember { UserProfileStorage.getActiveUserId(context) }
  val profileSyncSignal by UserProfileStorage.profileUpdateSignal.collectAsState()
  val liveUserLevel by UserProfileStorage.userLevelFlow.collectAsState()
  val userProfile = remember(profileSyncSignal, liveUserLevel, currentUserId) {
    UserProfileStorage.getProfileForUser(context, currentUserId)
  }
  val roomUpdateSignal by LiveRecordStorage.updateNotifier.collectAsState()
  var userWalletDiamonds by remember(profileSyncSignal, roomUpdateSignal, currentUserId) {
    mutableLongStateOf(UserProfileStorage.getDiamondBalance(context, currentUserId))
  }
  val parsedUserLevel = remember(userProfile.levelBadge, userProfile.userLevel, liveUserLevel) {
    UserProfileStorage.getUserLevel(context, currentUserId).coerceAtLeast(1)
  }

  // Video / SVGA entrance animation state
  val equippedVehicleId = remember {
    StoreCenterStorage.getEquippedItemId(context, "VEHICLE", currentUserId)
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
      equippedVehicleId in listOf("entry_celestial_goddess", "entry_cloud_fairy") ||
        !customVehicleMediaUri.isNullOrBlank()
    )
  }
  var showSvipEntranceBanner by remember { mutableStateOf(true) }

  // Room Identifier
  val roomId = remember(room.id, room.title, room.creatorUserId) {
    if (room.id.isNotBlank()) {
      room.id
    } else if (room.creatorUserId.isNotBlank()) {
      "party_room_${room.creatorUserId}"
    } else {
      "party_${currentUserId}_${room.title.hashCode().toString().replace("-", "")}"
    }
  }

  val roomSessionId = remember(roomId, currentUserId) {
    PartySeatFirestoreSync.newSessionId(currentUserId)
  }

  // Determine if current user is owner (ONLY the host who created/opened this room!)
  val isOwner = remember(room.creatorUserId, currentUserId) {
    if (room.creatorUserId.isNotBlank()) {
      room.creatorUserId == currentUserId
    } else {
      true
    }
  }

  // ---------------------------------------------------------------------------
  // ROOM STATE (Synchronized in real time with UserRoomStorage & Firestore)
  // ---------------------------------------------------------------------------
  val initialSeatCount = remember(roomId, room.seatCount) {
    UserRoomStorage.getRoomSeatCount(context, roomId, room.seatCount)
  }

  var roomData by remember(roomId) {
    val cleanInitialTitle = room.title.replace("👑", "").replace("🎧", "").trim().ifBlank { "Cyber Sound Lounge" }
    val hostUid = if (room.creatorUserId.isNotBlank()) room.creatorUserId else currentUserId
    val resolvedHostName = room.creatorUserName.ifBlank {
      if (room.creatorUserId.isNotBlank()) {
        UserProfileStorage.getUserProfile(context, room.creatorUserId).username
      } else {
        userProfile.username.ifBlank { "Host" }
      }
    }
    mutableStateOf(
      PartyRoomStateData(
        roomId = roomId,
        roomTitle = cleanInitialTitle,
        hostUid = hostUid,
        hostName = resolvedHostName,
        hostAvatarUri = room.coverUriString ?: userProfile.profileImageUri,
        hostUserId = hostUid,
        coverUri = room.coverUriString,
        isLocked = room.isLocked,
        seatCount = initialSeatCount,
        viewerCount = 1,
        coinPool = 0L,
        roomSkinId = room.roomSkinId.ifBlank { "skin_sunset_beach" },
        customSkinUriString = room.customSkinUriString
      )
    )
  }

  val seatEngine = remember(roomId, roomData.hostUid) {
    PartySeatEngine(
      roomId = roomId,
      hostUid = roomData.hostUid,
      seatCount = initialSeatCount,
      isRoomLocked = room.isLocked
    )
  }

  fun engineSeatsToUiMap(engineMap: Map<Int, AtomicPartySeat>): Map<Int, PartyRoomSeatState> {
    return engineMap.mapValues { (_, s) ->
      PartyRoomSeatState(
        seatNumber = s.seatNumber,
        isOccupied = s.isOccupied,
        isLocked = s.isLocked,
        userId = s.userId,
        userName = s.userName,
        userAvatarUri = s.userAvatarUri,
        userFrameId = s.userFrameId,
        userFrameUrl = s.userFrameUrl,
        userLevel = s.userLevel,
        userGender = s.userGender,
        userCountry = s.userCountry,
        userCountryFlag = s.userCountryFlag,
        isSpeaking = s.isSpeaking,
        isMuted = s.isMuted,
        isMutedByHost = s.isMutedByHost,
        sessionId = s.sessionId
      )
    }
  }

  // Active seats map (seatNumber -> PartyRoomSeatState) initialized for all 1..16 supported seats
  var seatsState by remember(roomId) {
    mutableStateOf(engineSeatsToUiMap(seatEngine.snapshotSeats()))
  }

  // Real-time local/in-process synchronization of seatCount across room entry and connected observers
  val syncedSeatCountsMap by UserRoomStorage.roomSeatCounts.collectAsState()
  LaunchedEffect(syncedSeatCountsMap, roomId) {
    val syncedCount = syncedSeatCountsMap[roomId]
    if (syncedCount != null) {
      val validCount = UserRoomStorage.normalizeSeatCount(syncedCount)
      if (roomData.seatCount != validCount) {
        roomData = roomData.copy(seatCount = validCount)
        seatEngine.updateRoomConfig(validCount, roomData.isLocked)
        seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
      }
    }
  }

  // Real-time sync of active user's avatar, username & equipped Store/Bag frame to occupied seat & Firestore
  LaunchedEffect(profileSyncSignal, currentUserId, roomId) {
    val latestProfile = UserProfileStorage.getProfileForUser(context, currentUserId)
    val equippedFrame = StoreCenterStorage.getEquippedFrame(context, currentUserId)
    val updatedSeatNum = seatEngine.updateOccupantCosmetics(
      userId = currentUserId,
      username = latestProfile.username,
      avatarUri = latestProfile.profileImageUri,
      frameId = equippedFrame?.id,
      frameUrl = equippedFrame?.imageUrl
    )
    if (updatedSeatNum != null) {
      seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
      PartySeatFirestoreSync.syncSeatCosmetics(
        roomId = roomId,
        seatNumber = updatedSeatNum,
        userId = currentUserId,
        username = latestProfile.username,
        avatarUri = latestProfile.profileImageUri,
        frameId = equippedFrame?.id,
        frameUrl = equippedFrame?.imageUrl
      )
    }
  }

  // Chat, Gifts & Emoji Reactions (Avatar-centered only; no duplicate board-level overlay)
  val chatMessages = remember(roomId) {
    mutableStateListOf<PartyRoomChatMessage>().apply {
      val savedCaption = LiveRoomEffectPrefs.getRoomNotice(context, roomId, "").trim()
      if (savedCaption.isNotEmpty()) {
        add(
          PartyRoomChatMessage(
            messageId = "room_caption_$roomId",
            senderUid = roomData.hostUserId.ifBlank { "system" },
            senderName = roomData.hostName.ifBlank { "Room Notice" },
            senderAvatarUri = roomData.hostAvatarUri,
            senderLevel = 1,
            content = savedCaption
          )
        )
      }
    }
  }
  var activeTopGiftBanner by remember { mutableStateOf<TopGiftBannerData?>(null) }
  val handledGiftEventIds = remember(roomId) { mutableSetOf<String>() }
  val activeGiftShowcases = remember { mutableStateListOf<ActiveGiftShowcase>() }
  val userGiftBeansTotals = remember(roomId) { mutableStateMapOf<String, Long>() }
  var giftArrivalPulseUserId by remember { mutableStateOf<String?>(null) }
  var rootWindowOrigin by remember { mutableStateOf(Offset.Zero) }
  var rootWindowSize by remember { mutableStateOf(IntSize.Zero) }
  var hostHeaderAvatarCenter by remember { mutableStateOf<Offset?>(null) }
  val seatAvatarCenters = remember { mutableStateMapOf<Int, Offset>() }
  var preselectedGiftRecipientId by remember { mutableStateOf<String?>(null) }
  var seatEmojiReactions by remember { mutableStateOf<Map<Int, ActiveSeatEmojiReaction>>(emptyMap()) }
  var kickedUserIdsList by remember(roomId) { mutableStateOf<List<String>>(emptyList()) }

  // User mic & mute state
  var isLocalMuted by remember { mutableStateOf(true) } // Mic Voice Mute (starts muted until seated + mic permission)
  var isLocalMicActive by remember { mutableStateOf(false) } // Microphone On/Off
  var isRoomPlaybackMuted by remember { mutableStateOf(false) } // Room Speaker Mute (Listening)
  val isLocalSpeaking = isLocalMicActive && !isLocalMuted

  // Music Player state
  var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
  var isMusicPlaying by remember { mutableStateOf(false) }
  var currentMusicTitle by remember { mutableStateOf<String?>(null) }
  var musicVolume by remember { mutableFloatStateOf(0.85f) }

  // Floating Popups & Dialogs
  var showMenuPanel by remember { mutableStateOf(false) }
  var showEmojiPanel by remember { mutableStateOf(false) }
  var showSettingsDialog by remember { mutableStateOf(false) }
  var showMusicDialog by remember { mutableStateOf(false) }
  var showSeatLockDialog by remember { mutableStateOf(false) }
  var showSeatOpenDialog by remember { mutableStateOf(false) }
  var showChatDialog by remember { mutableStateOf(false) }
  var showGiftDialog by remember { mutableStateOf(false) }
  var showRechargeDialog by remember { mutableStateOf(false) }
  var showGameDialog by remember { mutableStateOf(false) }
  var selectedEventForFullScreen by remember { mutableStateOf<PartyEventSlide?>(null) }
  var showExitConfirmDialog by remember { mutableStateOf(false) }
  var isRoomClosedByExit by remember { mutableStateOf(false) }
  var selectedParticipantProfile by remember { mutableStateOf<PartyParticipant?>(null) }
  var fullProfileTargetUserId by remember { mutableStateOf<String?>(null) }
  var directChatConversation by remember { mutableStateOf<ChatConversation?>(null) }

  // Find user's occupied seat number & switch guards
  var myCurrentSeatNumber by remember { mutableStateOf<Int?>(null) }
  var isSeatSwitchInFlight by remember { mutableStateOf(false) }
  var inFlightTargetSeat by remember { mutableStateOf<Int?>(null) }
  var seatSyncJob by remember { mutableStateOf<Job?>(null) }
  var lastJoinedOrSwitchedSeatNum by remember { mutableStateOf<Int?>(null) }
  var lastSeatTransitionAtMs by remember { mutableLongStateOf(0L) }
  val myOccupiedSeat = remember(seatsState, currentUserId, myCurrentSeatNumber) {
    seatsState.values.find { it.isOccupied && it.userId == currentUserId }
      ?: myCurrentSeatNumber?.let { num -> seatsState[num]?.takeIf { it.isOccupied && it.userId == currentUserId } }
  }
  val isSeated = myOccupiedSeat != null

  val agora = remember { com.example.agora.AgoraRtcManager.getInstance(context) }
  val isAgoraJoined by agora.isJoined.collectAsState()
  val agoraSpeakingUsers by agora.speakingUsers.collectAsState()

  fun syncSeatStateToBackend(seatState: PartyRoomSeatState) {
    if (isSeatSwitchInFlight || !seatState.isOccupied) return
    PartySeatFirestoreSync.syncSeatAudioState(
      roomId = roomId,
      seatNumber = seatState.seatNumber,
      isMuted = seatState.isMuted,
      isSpeaking = seatState.isSpeaking
    )
    com.example.firebase.FirebaseServiceBridge.syncPartySeatStateToRtdb(
      context = context,
      roomId = roomId,
      seat = AtomicPartySeat(
        seatNumber = seatState.seatNumber,
        isOccupied = seatState.isOccupied,
        isLocked = seatState.isLocked,
        userId = seatState.userId,
        userName = seatState.userName,
        userAvatarUri = seatState.userAvatarUri,
        userLevel = seatState.userLevel,
        isMuted = seatState.isMuted,
        isMutedByHost = seatState.isMutedByHost,
        isSpeaking = seatState.isSpeaking,
        sessionId = roomSessionId
      ),
      isLocalUserSeat = (seatState.userId == currentUserId)
    )
  }

  // ---------------------------------------------------------------------------
  // PERMISSION LAUNCHERS
  // ---------------------------------------------------------------------------
  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    val seatedNow = seatsState.values.find { it.isOccupied && it.userId == currentUserId }
    if (isGranted && seatedNow != null) {
      if (seatedNow.isMutedByHost) {
        isLocalMicActive = false
        isLocalMuted = true
        agora.muteLocalAudio(true)
        Toast.makeText(context, "Your mic is muted by the room host", Toast.LENGTH_SHORT).show()
      } else {
        isLocalMicActive = true
        isLocalMuted = false
        agora.enableRealMicrophone(muted = false)
        seatEngine.toggleSelfMute(seatedNow.seatNumber, currentUserId, requestedMute = false)
        val updatedSeat = seatedNow.copy(isOccupied = true, isMuted = false, isSpeaking = true)
        val updatedMap = seatsState.toMutableMap()
        updatedMap[seatedNow.seatNumber] = updatedSeat
        seatsState = updatedMap
        syncSeatStateToBackend(updatedSeat)
      }
    } else {
      isLocalMicActive = false
      isLocalMuted = true
      agora.muteLocalAudio(true)
      if (!isGranted) {
        Toast.makeText(context, "Microphone permission is required to speak on seat", Toast.LENGTH_SHORT).show()
      }
    }
  }

  val audioPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.GetContent()
  ) { uri: Uri? ->
    uri?.let { selectedUri ->
      try {
        mediaPlayer?.stop()
        mediaPlayer?.release()

        var displayName = "Local Audio Track"
        context.contentResolver.query(selectedUri, null, null, null, null)?.use { cursor ->
          val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (nameIndex != -1 && cursor.moveToFirst()) {
            displayName = cursor.getString(nameIndex) ?: "Local Audio Track"
          }
        }
        currentMusicTitle = displayName

        val player = MediaPlayer().apply {
          setDataSource(context, selectedUri)
          prepare()
          val vol = if (isRoomPlaybackMuted) 0f else musicVolume
          setVolume(vol, vol)
          isLooping = true
          start()
        }
        mediaPlayer = player
        isMusicPlaying = true
        showMusicDialog = true

        Toast.makeText(context, "Playing: $displayName", Toast.LENGTH_SHORT).show()
      } catch (e: Exception) {
        Toast.makeText(context, "Could not load audio file: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
      }
    }
  }

  val cropState = rememberImageCropState()

  val boardWallpaperPicker = rememberLauncherForActivityResult(
    contract = PickVisualMedia()
  ) { uri: Uri? ->
    uri?.let { pickedUri ->
      cropState.launchCrop(
        uri = pickedUri,
        aspectRatio = CropAspectRatio.WALLPAPER_9_16,
        isCircleOverlay = false,
        cropTitle = "Crop Room Wallpaper"
      ) { croppedUri ->
        coroutineScope.launch {
          val uploadUid = com.example.firebase.FirebaseServiceBridge.resolveUploadScopeUid(context)
          val resolvedSkinUri = com.example.firebase.FirebaseServiceBridge.uploadImageWithCompactFallback(
            context = context,
            sourceUri = croppedUri,
            storagePath = "room_covers/$uploadUid/${roomId}_${System.currentTimeMillis()}.jpg",
            maxDim = 360
          )
          roomData = roomData.copy(
            roomSkinId = "skin_custom",
            customSkinUriString = resolvedSkinUri,
            coverUri = roomData.coverUri ?: resolvedSkinUri
          )
          UserRoomStorage.updateRoomTheme(context, roomId, "skin_custom", resolvedSkinUri)
          try {
            context.getSharedPreferences("room_prefs", Context.MODE_PRIVATE).edit().putString("cover_$roomId", resolvedSkinUri).apply()
          } catch (_: Exception) {}
          Toast.makeText(context, "Room wallpaper synced across room!", Toast.LENGTH_SHORT).show()
        }
      }
    }
  }

  val isGuestSoloPreview = remember(currentUserId) { UserProfileStorage.isGuestUser(context, currentUserId) }

  fun broadcastChatMessage(msg: PartyRoomChatMessage) {
    if (chatMessages.none { it.messageId == msg.messageId }) {
      chatMessages.add(msg)
      chatMessages.sortBy { it.timestamp }
    }
    if (msg.senderUid == currentUserId && msg.content.isNotBlank()) {
      agora.sendInRoomDataMessage("${msg.senderName}: ${msg.content}")
    }
    if (isGuestSoloPreview) return
    try {
      val map = hashMapOf<String, Any?>(
        "messageId" to msg.messageId,
        "id" to msg.messageId,
        "senderUid" to msg.senderUid,
        "senderName" to msg.senderName,
        "senderAvatarUri" to msg.senderAvatarUri,
        "senderLevel" to msg.senderLevel,
        "content" to msg.content,
        "timestamp" to msg.timestamp,
        "giftThumbAssetPath" to msg.giftThumbAssetPath,
        "giftRecipientUid" to msg.giftRecipientUid,
        "giftDiamonds" to msg.giftDiamonds
      )
      com.example.firebase.FirebaseServiceBridge.pushPartyMessageToRtdb(context, roomId, map)
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context) ?: return
      db.collection("party_rooms").document(roomId)
        .collection("messages").document(msg.messageId)
        .set(map)
    } catch (e: Throwable) {
      Log.w("PartyBoardRoom", "Error broadcasting message to Firestore: ${e.message}")
    }
  }

  val partySessionStartMs = remember(roomId) { System.currentTimeMillis() }

  LaunchedEffect(roomId, isOwner, isGuestSoloPreview) {
    if (isOwner && !isGuestSoloPreview) {
      while (true) {
        LiveRecordStorage.syncActiveLiveProgress(
          context = context,
          hostUserId = currentUserId,
          sessionId = roomId,
          startTimeMs = partySessionStartMs,
          sessionType = "PARTY"
        )
        kotlinx.coroutines.delay(30_000L)
      }
    }
  }

  LaunchedEffect(roomId, isGuestSoloPreview, roomData.isLocked, isOwner) {
    if (!isGuestSoloPreview) {
      val fbUser = try {
        com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)?.currentUser
      } catch (_: Throwable) {
        null
      }
      val fbUid = fbUser?.uid
      val idToken = if (fbUser != null) {
        kotlinx.coroutines.withTimeoutOrNull(3_000L) {
          kotlinx.coroutines.suspendCancellableCoroutine<String?> { cont ->
            fbUser.getIdToken(false)
              .addOnSuccessListener { res -> if (cont.isActive) cont.resume(res.token) }
              .addOnFailureListener { if (cont.isActive) cont.resume(null) }
          }
        }
      } else null
      val numericUid = com.example.agora.AgoraRtcUidMapper.resolveLocalRtcUid(context, currentUserId, fbUid)
      val agoraChannel = com.example.agora.AgoraRtcUidMapper.partyChannelName(roomId)
      agora.joinAudioChannelAuthorized(
        channelId = agoraChannel,
        uid = numericUid,
        firebaseUid = fbUid,
        appUserId = currentUserId,
        firebaseIdToken = idToken,
        isBroadcaster = isSeated,
        isProtectedRoom = roomData.isLocked && !isOwner
      )
    }
  }

  DisposableEffect(roomId, isGuestSoloPreview) {
    PriyaLoadingManager.Global.markSessionActive(true)
    var roomDocRegistration: com.google.firebase.firestore.ListenerRegistration? = null
    var seatsRegistration: com.google.firebase.firestore.ListenerRegistration? = null
    var msgRegistration: com.google.firebase.firestore.ListenerRegistration? = null
    var hostProfileRegistration: com.google.firebase.firestore.ListenerRegistration? = null
    var rtdbRoomDetailUnsub: (() -> Unit)? = null
    var rtdbSeatsUnsub: (() -> Unit)? = null
    var rtdbMsgsUnsub: (() -> Unit)? = null
    var rtdbEmojisUnsub: (() -> Unit)? = null
    var rtdbGiftEventsUnsub: (() -> Unit)? = null

    if (!isGuestSoloPreview) {
      if (isOwner) {
        LiveRecordStorage.startActiveLiveSession(
          context = context,
          hostUserId = currentUserId,
          sessionId = roomId,
          startTimeMs = partySessionStartMs,
          sessionType = "PARTY"
        )
      }
      com.example.firebase.FirebaseServiceBridge.updatePresenceRoom(context, currentUserId, roomId)

      hostProfileRegistration = UserProfileStorage.observeUserProfileFromFirestore(
        context,
        roomData.hostUserId.ifBlank { currentUserId }
      ) { updatedHost ->
        roomData = roomData.copy(
          hostName = updatedHost.username.ifBlank { roomData.hostName },
          hostAvatarUri = roomData.coverUri ?: updatedHost.profileImageUri ?: roomData.hostAvatarUri
        )
      }

      PartySeatFirestoreSync.init(context)

      rtdbRoomDetailUnsub = com.example.firebase.FirebaseServiceBridge.observePartyRoomDetailInRtdb(
        context = context,
        roomId = roomId
      ) { map ->
        try {
          val rTitle = (map["roomTitle"] as? String)?.takeIf { it.isNotBlank() } ?: roomData.roomTitle
          val rLocked = map["isLocked"] as? Boolean ?: roomData.isLocked
          val rSeatCount = UserRoomStorage.normalizeSeatCount(
            (map["seatCount"] as? Number)?.toInt() ?: roomData.seatCount
          )
          val rSkinId = (map["roomSkinId"] as? String)?.takeIf { it.isNotBlank() } ?: roomData.roomSkinId
          val rCustomSkin = map["customSkinUriString"] as? String
          @Suppress("UNCHECKED_CAST")
          val kicked = (map["kickedUserIds"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
          if (kicked.isNotEmpty() || kickedUserIdsList.isNotEmpty()) {
            kickedUserIdsList = kicked
          }
          roomData = roomData.copy(
            roomTitle = rTitle,
            isLocked = rLocked,
            seatCount = rSeatCount,
            roomSkinId = rSkinId,
            customSkinUriString = rCustomSkin
          )
          seatEngine.updateRoomConfig(rSeatCount, rLocked)
          seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
          if (!isOwner && currentUserId in kicked) {
            Toast.makeText(context, "You have been removed from this room by the host", Toast.LENGTH_SHORT).show()
            seatEngine.releaseAllForUser(currentUserId, roomSessionId)
            myCurrentSeatNumber = null
            isLocalMicActive = false
            isLocalMuted = true
            PartySeatFirestoreSync.releaseSessionSeatsBestEffort(roomId, currentUserId, roomSessionId)
            agora.setBroadcasterRole(false)
            agora.leaveChannel()
            onDismiss()
          }
        } catch (_: Throwable) {}
      }

      rtdbSeatsUnsub = com.example.firebase.FirebaseServiceBridge.observePartyRoomSeatsInRtdb(
        context = context,
        roomId = roomId
      ) { rtdbSeatMap ->
        if (isSeatSwitchInFlight) return@observePartyRoomSeatsInRtdb
        val fullRemote = mutableMapOf<Int, AtomicPartySeat>()
        for (n in 1..PartySeatEngine.MAX_PARTY_SEATS) {
          fullRemote[n] = rtdbSeatMap[n] ?: AtomicPartySeat(seatNumber = n)
        }
        val preferredSeats = myCurrentSeatNumber?.let { mapOf(currentUserId to it) } ?: emptyMap()
        seatEngine.applyRemoteSnapshot(fullRemote, preferredSeats)
        val syncedUi = engineSeatsToUiMap(seatEngine.snapshotSeats())
        seatsState = syncedUi
        val mySeatFromCloud = syncedUi.values.find { it.isOccupied && it.userId == currentUserId }
        val withinTransitionGrace =
          (android.os.SystemClock.elapsedRealtime() - lastSeatTransitionAtMs) < 2500L &&
            lastJoinedOrSwitchedSeatNum != null
        if (mySeatFromCloud == null) {
          if (!withinTransitionGrace) {
            myCurrentSeatNumber = null
            isLocalMicActive = false
            isLocalMuted = true
          }
        } else {
          myCurrentSeatNumber = mySeatFromCloud.seatNumber
          if (mySeatFromCloud.isMutedByHost) {
            isLocalMicActive = false
            isLocalMuted = true
          }
        }
        val occupiedCount = syncedUi.values.count { it.isOccupied && !it.isLocked && it.seatNumber in 1..roomData.seatCount }
        UserRoomStorage.updateSeatsOccupied(context, roomId, occupiedCount)
      }

      rtdbMsgsUnsub = com.example.firebase.FirebaseServiceBridge.observePartyMessagesInRtdb(
        context = context,
        roomId = roomId
      ) { list ->
        var addedAny = false
        list.forEach { m ->
          val mId = m["messageId"]?.toString()?.takeIf { it.isNotBlank() }
            ?: m["id"]?.toString()?.takeIf { it.isNotBlank() }
            ?: return@forEach
          if (chatMessages.none { it.messageId == mId }) {
            addedAny = true
            val giftRecipientUid = m["giftRecipientUid"]?.toString()
            val giftDiamonds = (m["giftDiamonds"] as? Number)?.toLong() ?: 0L
            if (!giftRecipientUid.isNullOrBlank() && giftDiamonds > 0L) {
              userGiftBeansTotals[giftRecipientUid] =
                (userGiftBeansTotals[giftRecipientUid] ?: 0L) + giftDiamonds
            }
            chatMessages.add(
              PartyRoomChatMessage(
                messageId = mId,
                senderUid = m["senderUid"]?.toString().orEmpty(),
                senderName = m["senderName"]?.toString() ?: "User",
                senderAvatarUri = m["senderAvatarUri"]?.toString(),
                senderLevel = (m["senderLevel"] as? Number)?.toInt() ?: 1,
                content = m["content"]?.toString().orEmpty(),
                timestamp = (m["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                giftThumbAssetPath = m["giftThumbAssetPath"]?.toString(),
                giftRecipientUid = giftRecipientUid,
                giftDiamonds = giftDiamonds
              )
            )
          }
        }
        if (addedAny) {
          chatMessages.sortBy { it.timestamp }
        }
      }

      val seenSeatEmojis = mutableMapOf<Int, Pair<String, Long>>()
      val emojiStartMs = System.currentTimeMillis()
      rtdbEmojisUnsub = com.example.firebase.FirebaseServiceBridge.observePartySeatEmojisInRtdb(
        context = context,
        roomId = roomId
      ) { emojisMap ->
        val now = System.currentTimeMillis()
        emojisMap.forEach { (seatNum, pair) ->
          val (emojiId, ts) = pair
          val isFreshWindow = ts >= emojiStartMs - 180_000L && kotlin.math.abs(now - ts) <= 300_000L
          if (isFreshWindow && seenSeatEmojis[seatNum] != (emojiId to ts)) {
            val item = PARTY_VIDEO_EMOJIS.firstOrNull { it.id == emojiId }
            if (item != null) {
              seenSeatEmojis[seatNum] = emojiId to ts
              seatEmojiReactions = seatEmojiReactions + (seatNum to ActiveSeatEmojiReaction(
                id = ts,
                seatNumber = seatNum,
                emojiId = item.id,
                thumbResId = item.thumbResId
              ))
              coroutineScope.launch {
                delay(3200L)
                if (seatEmojiReactions[seatNum]?.id == ts) {
                  seatEmojiReactions = seatEmojiReactions - seatNum
                }
              }
            }
          }
        }
      }

      rtdbGiftEventsUnsub = com.example.firebase.FirebaseServiceBridge.observeRoomGiftEventsInRtdb(
        context = context,
        isPartyRoom = true,
        roomId = roomId
      ) { ev ->
        val evId = ev["eventId"]?.toString()?.takeIf { it.isNotBlank() } ?: return@observeRoomGiftEventsInRtdb
        if (!handledGiftEventIds.add(evId)) return@observeRoomGiftEventsInRtdb
        val createdAtMs = (ev["createdAtMs"] as? Number)?.toLong() ?: 0L
        if (System.currentTimeMillis() - createdAtMs > 25_000L) return@observeRoomGiftEventsInRtdb
        val senderId = ev["senderId"]?.toString().orEmpty()
        if (senderId == currentUserId) return@observeRoomGiftEventsInRtdb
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

        if (recipientId.isNotBlank()) {
          userGiftBeansTotals[recipientId] = (userGiftBeansTotals[recipientId] ?: 0L) + totalDiamonds
        }
        roomData = roomData.copy(coinPool = roomData.coinPool + totalDiamonds)

        val resolvedGift = resolveBoardGiftById(
          context = context,
          giftId = giftId,
          fallbackName = giftName,
          fallbackEmoji = emoji,
          fallbackThumb = thumbPath,
          fallbackVideoUri = videoUri,
          unitPrice = (totalDiamonds / qty).coerceAtLeast(1L)
        )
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
    try {
      val db = if (isGuestSoloPreview) null else com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      val helper = com.example.admin.repository.AdminFirestoreHelper
      val hasRtdb = com.example.firebase.FirebaseServiceBridge.resolveRealtimeDatabase(context) != null &&
        com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)
      if (db != null && !hasRtdb) {
        roomDocRegistration = db.collection("party_rooms").document(roomId)
        .addSnapshotListener { doc, error ->
          try {
            if (error != null || doc == null || !doc.exists()) return@addSnapshotListener
            val rTitle = helper.safeStr(doc, "roomTitle") ?: roomData.roomTitle
            val rLocked = helper.safeBool(doc, "isLocked", false) ?: false
            val rSeatCount = UserRoomStorage.normalizeSeatCount(helper.safeInt(doc, "seatCount", roomData.seatCount) ?: roomData.seatCount)
            val rSkinId = helper.safeStr(doc, "roomSkinId") ?: roomData.roomSkinId
            val rCustomSkin = helper.safeStr(doc, "customSkinUriString")
            val kicked = helper.safeStringList(doc, "kickedUserIds")
            kickedUserIdsList = kicked

            roomData = roomData.copy(
              roomTitle = rTitle,
              isLocked = rLocked,
              seatCount = rSeatCount,
              roomSkinId = rSkinId,
              customSkinUriString = rCustomSkin
            )
            seatEngine.updateRoomConfig(rSeatCount, rLocked)
            seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())

            if (!isOwner && currentUserId in kicked) {
              Toast.makeText(context, "You have been removed from this room by the host", Toast.LENGTH_SHORT).show()
              seatEngine.releaseAllForUser(currentUserId, roomSessionId)
              myCurrentSeatNumber = null
              isLocalMicActive = false
              isLocalMuted = true
              PartySeatFirestoreSync.releaseSessionSeatsBestEffort(roomId, currentUserId, roomSessionId)
              agora.setBroadcasterRole(false)
              agora.leaveChannel()
              onDismiss()
            }
          } catch (t: Throwable) {
            Log.w("PartyBoardRoom", "Room doc snapshot notice: ${t.message}")
          }
        }

      seatsRegistration = db.collection("party_rooms").document(roomId).collection("seats")
        .addSnapshotListener { snapshot, error ->
          try {
            if (error == null && snapshot != null && !isSeatSwitchInFlight) {
              val remoteMap = mutableMapOf<Int, AtomicPartySeat>()
              for (n in 1..PartySeatEngine.MAX_PARTY_SEATS) {
                remoteMap[n] = AtomicPartySeat(seatNumber = n)
              }
              for (doc in snapshot.documents) {
                try {
                  val sNum = helper.safeInt(doc, "seatNumber") ?: doc.id.toIntOrNull() ?: continue
                  if (sNum !in 1..PartySeatEngine.MAX_PARTY_SEATS) continue
                  val isOcc = helper.safeBool(doc, "isOccupied", false) ?: false
                  val isLock = helper.safeBool(doc, "isLocked", false) ?: false
                  val uId = if (isOcc) helper.safeStr(doc, "userId") else null
                  val mutedByHost = if (isOcc) (helper.safeBool(doc, "isMutedByHost", false) ?: false) else false
                  val muted = if (isOcc) ((helper.safeBool(doc, "isMuted", false) ?: false) || mutedByHost) else false
                  val updatedMs = helper.safeTimestampMs(doc, "updatedAt", 0L)

                  remoteMap[sNum] = AtomicPartySeat(
                    seatNumber = sNum,
                    isOccupied = isOcc && !uId.isNullOrBlank(),
                    isLocked = isLock,
                    userId = uId,
                    userName = if (isOcc) helper.safeStr(doc, "userName") else null,
                    userAvatarUri = if (isOcc) helper.safeStr(doc, "userAvatarUri") else null,
                    userFrameId = if (isOcc) helper.safeStr(doc, "userFrameId") else null,
                    userFrameUrl = if (isOcc) helper.safeStr(doc, "userFrameUrl") else null,
                    userLevel = if (isOcc) (helper.safeInt(doc, "userLevel", 1) ?: 1) else 1,
                    userGender = if (isOcc) (helper.safeStr(doc, "userGender") ?: "Male") else "Male",
                    userCountry = if (isOcc) (helper.safeStr(doc, "userCountry") ?: "Bangladesh") else "Bangladesh",
                    userCountryFlag = if (isOcc) (helper.safeStr(doc, "userCountryFlag") ?: "🇧🇩") else "🇧🇩",
                    isMuted = muted,
                    isMutedByHost = mutedByHost,
                    isSpeaking = if (isOcc) (helper.safeBool(doc, "isSpeaking", false) ?: false) else false,
                    sessionId = if (isOcc) helper.safeStr(doc, "sessionId") else null,
                    updatedAtMs = updatedMs
                  )
                } catch (_: Throwable) {}
              }
              val preferredSeats = myCurrentSeatNumber?.let { mapOf(currentUserId to it) } ?: emptyMap()
              seatEngine.applyRemoteSnapshot(remoteMap, preferredSeats)
              val syncedUi = engineSeatsToUiMap(seatEngine.snapshotSeats())
              seatsState = syncedUi

              val mySeatFromCloud = syncedUi.values.find { it.isOccupied && it.userId == currentUserId }
              if (mySeatFromCloud == null) {
                myCurrentSeatNumber = null
                isLocalMicActive = false
                isLocalMuted = true
              } else {
                myCurrentSeatNumber = mySeatFromCloud.seatNumber
                if (mySeatFromCloud.isMutedByHost) {
                  isLocalMicActive = false
                  isLocalMuted = true
                }
              }
              val occupiedCount = syncedUi.values.count { it.isOccupied && !it.isLocked && it.seatNumber in 1..roomData.seatCount }
              UserRoomStorage.updateSeatsOccupied(context, roomId, occupiedCount)
            }
          } catch (t: Throwable) {
            Log.w("PartyBoardRoom", "Seats snapshot notice: ${t.message}")
          }
        }

      msgRegistration = db.collection("party_rooms").document(roomId).collection("messages")
        .addSnapshotListener { snapshot, error ->
          try {
            if (error == null && snapshot != null) {
              for (change in snapshot.documentChanges) {
                if (change.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                  try {
                    val doc = change.document
                    val mId = helper.safeStr(doc, "messageId") ?: doc.id
                    if (chatMessages.none { it.messageId == mId }) {
                      val giftRecipientUid = helper.safeStr(doc, "giftRecipientUid")
                      val giftDiamonds = helper.safeLong(doc, "giftDiamonds", 0L) ?: 0L
                      if (!giftRecipientUid.isNullOrBlank() && giftDiamonds > 0L) {
                        userGiftBeansTotals[giftRecipientUid] =
                          (userGiftBeansTotals[giftRecipientUid] ?: 0L) + giftDiamonds
                      }
                      chatMessages.add(
                        PartyRoomChatMessage(
                          messageId = mId,
                          senderUid = helper.safeStr(doc, "senderUid") ?: "",
                          senderName = helper.safeStr(doc, "senderName") ?: "User",
                          senderAvatarUri = helper.safeStr(doc, "senderAvatarUri"),
                          senderLevel = helper.safeInt(doc, "senderLevel", 1) ?: 1,
                          content = helper.safeStr(doc, "content") ?: "",
                          timestamp = helper.safeLong(doc, "timestamp", System.currentTimeMillis()) ?: System.currentTimeMillis(),
                          giftThumbAssetPath = helper.safeStr(doc, "giftThumbAssetPath"),
                          giftRecipientUid = giftRecipientUid,
                          giftDiamonds = giftDiamonds
                        )
                      )
                    }
                  } catch (_: Throwable) {}
                }
              }
            }
          } catch (t: Throwable) {
            Log.w("PartyBoardRoom", "Messages snapshot notice: ${t.message}")
          }
        }
      }
    } catch (e: Throwable) {
      Log.w("PartyBoardRoom", "Firestore listener notice: ${e.message}")
    }

    onDispose {
      val seatedNumOnExit = seatEngine.seatForUser(currentUserId) ?: myCurrentSeatNumber ?: 0
      rtdbRoomDetailUnsub?.invoke()
      rtdbSeatsUnsub?.invoke()
      rtdbMsgsUnsub?.invoke()
      rtdbEmojisUnsub?.invoke()
      rtdbGiftEventsUnsub?.invoke()
      roomDocRegistration?.remove()
      seatsRegistration?.remove()
      msgRegistration?.remove()
      hostProfileRegistration?.remove()
      seatEngine.releaseAllForUser(currentUserId, roomSessionId)
      if (!isGuestSoloPreview) {
        if (isOwner) {
          LiveRecordStorage.recordLiveSession(
            context = context,
            hostUserId = currentUserId,
            sessionId = roomId,
            startTimeMs = partySessionStartMs,
            endTimeMs = System.currentTimeMillis(),
            sessionType = "PARTY"
          )
        }
        if (!isRoomClosedByExit && !UserRoomStorage.isRoomClosing(roomId)) {
          PartySeatFirestoreSync.releaseSessionSeatsBestEffort(roomId, currentUserId, roomSessionId)
          com.example.firebase.FirebaseServiceBridge.removePartySeatPresence(context, roomId, seatedNumOnExit, currentUserId)
        }
        com.example.firebase.FirebaseServiceBridge.updatePresenceRoom(context, currentUserId, null)
        agora.setBroadcasterRole(false)
        agora.muteLocalAudio(true)
        agora.leaveChannel()
      }
      mediaPlayer?.stop()
      mediaPlayer?.release()
      mediaPlayer = null
      PriyaLoadingManager.Global.markSessionActive(false)
    }
  }

  fun openParticipantProfileForUser(
    targetUid: String,
    fallbackName: String = "",
    fallbackAvatar: String? = null,
    fallbackFrameId: String? = null,
    fallbackFrameUrl: String? = null,
    fallbackLevel: Int = 0,
    fallbackGender: String = "",
    fallbackCountry: String = "",
    fallbackCountryFlag: String = ""
  ) {
    val cleanUid = targetUid.ifBlank { currentUserId }
    UserProfileStorage.fetchUserProfileFromFirestore(context, cleanUid) { fetched ->
      val currentSelected = selectedParticipantProfile
      if (currentSelected != null && currentSelected.userId == cleanUid) {
        val fetchedHasName = fetched.username.isNotBlank() && fetched.username != "User_$cleanUid"
        selectedParticipantProfile = currentSelected.copy(
          username = if (fetchedHasName) fetched.username else currentSelected.username,
          avatarUri = fetched.profileImageUri?.ifBlank { null } ?: currentSelected.avatarUri,
          frameId = currentSelected.frameId ?: fetched.equippedFrameId,
          level = maxOf(fetched.userLevel, currentSelected.level).coerceAtLeast(1),
          vipLevel = maxOf(fetched.vipLevel, currentSelected.vipLevel),
          isVipEnabled = fetched.isVipEnabled,
          isVipHidden = fetched.isVipHidden,
          gender = fetched.gender.ifBlank { currentSelected.gender },
          country = fetched.country.ifBlank { currentSelected.country },
          countryFlag = fetched.countryFlag.ifBlank { currentSelected.countryFlag }
        )
      }
    }
    val fullProf = UserProfileStorage.getProfileForUser(context, cleanUid)
    val hasSyncedProfile = fullProf.username.isNotBlank() && fullProf.username != "User_$cleanUid"
    val occupiedSeat = seatsState.values.find {
      it.isOccupied && it.userId == cleanUid && it.seatNumber in 1..roomData.seatCount
    }
    val isTargetHost = cleanUid == roomData.hostUid ||
      cleanUid == roomData.hostUserId ||
      (room.creatorUserId.isNotBlank() && cleanUid == room.creatorUserId)

    val resolvedName = when {
      hasSyncedProfile -> fullProf.username
      !occupiedSeat?.userName.isNullOrBlank() -> occupiedSeat?.userName.orEmpty()
      fallbackName.isNotBlank() -> fallbackName
      cleanUid == currentUserId && userProfile.username.isNotBlank() -> userProfile.username
      else -> "User_$cleanUid"
    }
    val resolvedAvatar = fullProf.profileImageUri?.ifBlank { null }
      ?: occupiedSeat?.userAvatarUri?.ifBlank { null }
      ?: fallbackAvatar?.ifBlank { null }
      ?: if (cleanUid == currentUserId) userProfile.profileImageUri else null
    val resolvedLevel = when {
      hasSyncedProfile && fullProf.userLevel > 0 -> fullProf.userLevel
      cleanUid == currentUserId && parsedUserLevel > 0 -> parsedUserLevel
      occupiedSeat != null && occupiedSeat.userLevel > 0 -> occupiedSeat.userLevel
      fallbackLevel > 0 -> fallbackLevel
      else -> 1
    }
    val resolvedGender = when {
      hasSyncedProfile && fullProf.gender.isNotBlank() -> fullProf.gender
      cleanUid == currentUserId && userProfile.gender.isNotBlank() -> userProfile.gender
      !occupiedSeat?.userGender.isNullOrBlank() -> occupiedSeat?.userGender.orEmpty()
      fallbackGender.isNotBlank() -> fallbackGender
      else -> "Male"
    }
    val resolvedCountry = when {
      hasSyncedProfile && fullProf.country.isNotBlank() -> fullProf.country
      cleanUid == currentUserId && userProfile.country.isNotBlank() -> userProfile.country
      !occupiedSeat?.userCountry.isNullOrBlank() -> occupiedSeat?.userCountry.orEmpty()
      fallbackCountry.isNotBlank() -> fallbackCountry
      else -> "Bangladesh"
    }
    val resolvedCountryFlag = when {
      hasSyncedProfile && fullProf.countryFlag.isNotBlank() -> fullProf.countryFlag
      cleanUid == currentUserId && userProfile.countryFlag.isNotBlank() -> userProfile.countryFlag
      !occupiedSeat?.userCountryFlag.isNullOrBlank() -> occupiedSeat?.userCountryFlag.orEmpty()
      fallbackCountryFlag.isNotBlank() -> fallbackCountryFlag
      else -> "🇧🇩"
    }

    selectedParticipantProfile = PartyParticipant(
      userId = cleanUid,
      username = resolvedName,
      avatarUri = resolvedAvatar,
      frameId = occupiedSeat?.userFrameId ?: fallbackFrameId ?: fullProf.equippedFrameId,
      frameUrl = occupiedSeat?.userFrameUrl ?: fallbackFrameUrl,
      level = resolvedLevel,
      vipLevel = fullProf.vipLevel,
      isVipEnabled = fullProf.isVipEnabled,
      isVipHidden = fullProf.isVipHidden,
      gender = resolvedGender,
      country = resolvedCountry,
      countryFlag = resolvedCountryFlag,
      isHost = isTargetHost,
      isOnline = true,
      isMutedOnSeat = occupiedSeat?.isMuted == true,
      seatNumber = occupiedSeat?.seatNumber
    )
  }

  // ---------------------------------------------------------------------------
  // SEAT INTERACTION (STRICT One User = One Seat + Atomic Firestore Transaction)
  // ---------------------------------------------------------------------------
  fun releaseMySeatAtomically(seatNumber: Int) {
    seatSyncJob?.cancel()
    seatSyncJob = null
    isSeatSwitchInFlight = false
    inFlightTargetSeat = null
    seatEngine.leaveSeat(seatNumber, currentUserId, isOwner)
    seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
    seatEmojiReactions = seatEmojiReactions - seatNumber
    myCurrentSeatNumber = null
    isLocalMicActive = false
    isLocalMuted = true
    val occupiedCount = seatsState.values.count { it.isOccupied && !it.isLocked && it.seatNumber in 1..roomData.seatCount }
    UserRoomStorage.updateSeatsOccupied(context, roomId, occupiedCount)
    com.example.firebase.FirebaseServiceBridge.removePartySeatPresence(context, roomId, seatNumber, currentUserId)
    coroutineScope.launch {
      PartySeatFirestoreSync.atomicLeaveSeat(roomId, seatNumber, currentUserId, isOwner)
    }
  }

  fun handleSeatClick(seatNumber: Int) {
    val seat = seatsState[seatNumber] ?: PartyRoomSeatState(seatNumber = seatNumber)

    if (seat.isLocked) {
      Toast.makeText(context, "Seat No.$seatNumber is currently locked", Toast.LENGTH_SHORT).show()
      return
    }

    val isMyCurrentSeat = seat.isOccupied && seat.userId == currentUserId

    if (isMyCurrentSeat) {
      // Tapping own occupied seat intentionally opens user's own profile card with Leave Seat option
      openParticipantProfileForUser(
        targetUid = currentUserId,
        fallbackName = userProfile.username.ifBlank { "User" },
        fallbackAvatar = userProfile.profileImageUri,
        fallbackFrameId = seat.userFrameId,
        fallbackFrameUrl = seat.userFrameUrl,
        fallbackLevel = parsedUserLevel,
        fallbackGender = userProfile.gender,
        fallbackCountry = userProfile.country,
        fallbackCountryFlag = userProfile.countryFlag
      )
      return
    }

    if (seat.isOccupied) {
      // Tapping another participant's occupied seat: opens that user's profile card
      val uid = seat.userId ?: currentUserId
      openParticipantProfileForUser(
        targetUid = uid,
        fallbackName = seat.userName ?: "",
        fallbackAvatar = seat.userAvatarUri,
        fallbackFrameId = seat.userFrameId,
        fallbackFrameUrl = seat.userFrameUrl,
        fallbackLevel = seat.userLevel,
        fallbackGender = seat.userGender,
        fallbackCountry = seat.userCountry,
        fallbackCountryFlag = seat.userCountryFlag
      )
      return
    }

    if (isSeatSwitchInFlight && inFlightTargetSeat == seatNumber) return
    seatSyncJob?.cancel()

    // Target seat is EMPTY: enforce strict room lock + one-user-one-seat rule
    if (roomData.isLocked && !isOwner) {
      Toast.makeText(context, "The room is currently locked by the host", Toast.LENGTH_SHORT).show()
      return
    }

    // Never leave an old profile popup open while switching/claiming an empty seat
    selectedParticipantProfile = null

    val existingSeatNumber = seatEngine.seatForUser(currentUserId)
      ?: seatsState.values.firstOrNull { it.isOccupied && it.userId == currentUserId }?.seatNumber

    val equippedFrame = StoreCenterStorage.getEquippedFrame(context, currentUserId)
    val occupantProfile = SeatOccupantProfile(
      userId = currentUserId,
      username = userProfile.username.ifBlank { "User" },
      avatarUri = userProfile.profileImageUri,
      frameId = equippedFrame?.id,
      frameUrl = equippedFrame?.imageUrl,
      level = parsedUserLevel,
      gender = userProfile.gender.ifBlank { "Male" },
      country = userProfile.country.ifBlank { "Bangladesh" },
      countryFlag = userProfile.countryFlag.ifBlank { "🇧🇩" }
    )

    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    // Seamless 1-user-1-seat switch: vacate old seat & join new empty seat without any popup
    if (existingSeatNumber != null && existingSeatNumber != seatNumber) {
      val keepMuted = if (!hasMic) true else isLocalMuted
      val localSwitch = seatEngine.leaveThenJoinSeat(
        fromSeatNumber = existingSeatNumber,
        toSeatNumber = seatNumber,
        profile = occupantProfile,
        sessionId = roomSessionId,
        isOwner = isOwner
      )
      if (localSwitch !is SeatActionResult.Joined) {
        val msg = when (localSwitch) {
          is SeatActionResult.SeatLocked -> "Seat No.${localSwitch.seatNumber} is currently locked"
          is SeatActionResult.SeatOccupiedByOther -> "Seat No.$seatNumber is already occupied"
          is SeatActionResult.RoomLocked -> "The room is currently locked by the host"
          else -> "Could not move to Seat No.$seatNumber"
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        return
      }
      if (keepMuted) {
        seatEngine.toggleSelfMute(seatNumber, currentUserId, requestedMute = true)
      }
      seatEmojiReactions = seatEmojiReactions - existingSeatNumber
      lastJoinedOrSwitchedSeatNum = seatNumber
      lastSeatTransitionAtMs = android.os.SystemClock.elapsedRealtime()
      seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
      myCurrentSeatNumber = seatNumber
      if (hasMic) {
        if (!isLocalMicActive && !keepMuted) {
          isLocalMicActive = true
        }
        agora.enableRealMicrophone(muted = keepMuted)
      } else {
        isLocalMicActive = false
        isLocalMuted = true
        try {
          micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } catch (e: Exception) {
          Log.w("PartyBoardRoom", "Mic launcher notice: ${e.message}")
        }
      }

      isSeatSwitchInFlight = true
      inFlightTargetSeat = seatNumber
      seatSyncJob = coroutineScope.launch {
        try {
          val hasRtdb = com.example.firebase.FirebaseServiceBridge.resolveRealtimeDatabase(context) != null &&
            com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)
          if (hasRtdb) {
            val rtdbRes = withTimeoutOrNull(4500L) {
              suspendCancellableCoroutine<Pair<Boolean, String?>> { cont ->
                com.example.firebase.FirebaseServiceBridge.atomicSwitchPartySeatInRtdb(
                  context = context,
                  roomId = roomId,
                  fromSeatNumber = existingSeatNumber,
                  toSeatNumber = seatNumber,
                  userId = occupantProfile.userId,
                  userName = occupantProfile.username,
                  userAvatarUri = occupantProfile.avatarUri,
                  userLevel = occupantProfile.level,
                  frameStyle = occupantProfile.frameId,
                  frameUrl = occupantProfile.frameUrl,
                  bubbleStyle = null,
                  sessionId = roomSessionId,
                  isHostBypassLock = isOwner,
                  userGender = occupantProfile.gender,
                  userCountry = occupantProfile.country,
                  userCountryFlag = occupantProfile.countryFlag
                ) { ok, err ->
                  if (cont.isActive) cont.resume(ok to err)
                }
              }
            }
            if (rtdbRes?.first == false) {
              seatEngine.leaveThenJoinSeat(seatNumber, existingSeatNumber, occupantProfile, roomSessionId, isOwner)
              if (keepMuted) seatEngine.toggleSelfMute(existingSeatNumber, currentUserId, requestedMute = true)
              seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
              myCurrentSeatNumber = existingSeatNumber
              Toast.makeText(context, rtdbRes.second ?: "Could not move to Seat No.$seatNumber", Toast.LENGTH_SHORT).show()
            } else {
              val occupiedCount = seatsState.values.count { it.isOccupied && !it.isLocked && it.seatNumber in 1..roomData.seatCount }
              UserRoomStorage.updateSeatsOccupied(context, roomId, occupiedCount)
              com.example.firebase.FirebaseServiceBridge.removePartySeatPresence(context, roomId, existingSeatNumber, "")
              seatsState[seatNumber]?.let { syncSeatStateToBackend(it) }
            }
          } else {
            val cloudResult = withTimeoutOrNull(4500L) {
              PartySeatFirestoreSync.atomicSwitchSeat(
                roomId = roomId,
                fromSeatNumber = existingSeatNumber,
                toSeatNumber = seatNumber,
                profile = occupantProfile,
                sessionId = roomSessionId,
                isOwner = isOwner,
                preserveMuted = keepMuted
              )
            }
            when (cloudResult) {
              is SeatActionResult.Joined -> {
                val occupiedCount = seatsState.values.count { it.isOccupied && !it.isLocked && it.seatNumber in 1..roomData.seatCount }
                UserRoomStorage.updateSeatsOccupied(context, roomId, occupiedCount)
                com.example.firebase.FirebaseServiceBridge.removePartySeatPresence(context, roomId, existingSeatNumber, currentUserId)
                seatsState[seatNumber]?.let { syncSeatStateToBackend(it) }
              }
              is SeatActionResult.SeatOccupiedByOther,
              is SeatActionResult.SeatLocked,
              is SeatActionResult.RoomLocked -> {
                seatEngine.leaveThenJoinSeat(seatNumber, existingSeatNumber, occupantProfile, roomSessionId, isOwner)
                if (keepMuted) seatEngine.toggleSelfMute(existingSeatNumber, currentUserId, requestedMute = true)
                seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
                myCurrentSeatNumber = existingSeatNumber
                Toast.makeText(context, "Could not move to Seat No.$seatNumber", Toast.LENGTH_SHORT).show()
              }
              else -> {
                val occupiedCount = seatsState.values.count { it.isOccupied && !it.isLocked && it.seatNumber in 1..roomData.seatCount }
                UserRoomStorage.updateSeatsOccupied(context, roomId, occupiedCount)
              }
            }
          }
        } finally {
          if (inFlightTargetSeat == seatNumber) {
            isSeatSwitchInFlight = false
            inFlightTargetSeat = null
          }
        }
      }
      return
    }

    val localResult = seatEngine.joinSeat(seatNumber, occupantProfile, roomSessionId, isOwner)
    if (localResult !is SeatActionResult.Joined) {
      val msg = when (localResult) {
        is SeatActionResult.SeatLocked -> "Seat No.${localResult.seatNumber} is currently locked"
        is SeatActionResult.SeatOccupiedByOther -> "Seat No.$seatNumber is already occupied"
        is SeatActionResult.RoomLocked -> "The room is currently locked by the host"
        else -> "Could not join Seat No.$seatNumber"
      }
      Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
      return
    }

    // Update optimistic UI immediately for zero-lag seat feedback
    lastJoinedOrSwitchedSeatNum = seatNumber
    lastSeatTransitionAtMs = android.os.SystemClock.elapsedRealtime()
    seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
    myCurrentSeatNumber = seatNumber

    if (hasMic) {
      isLocalMicActive = true
      isLocalMuted = false
      agora.enableRealMicrophone(muted = false)
    } else {
      isLocalMicActive = false
      isLocalMuted = true
      try {
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
      } catch (e: Exception) {
        Log.w("PartyBoardRoom", "Mic launcher notice: ${e.message}")
      }
    }

    isSeatSwitchInFlight = true
    inFlightTargetSeat = seatNumber
    seatSyncJob = coroutineScope.launch {
      try {
        val hasRtdb = com.example.firebase.FirebaseServiceBridge.resolveRealtimeDatabase(context) != null &&
          com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)
        if (hasRtdb) {
          val rtdbRes = withTimeoutOrNull(4500L) {
            suspendCancellableCoroutine<Pair<Boolean, String?>> { cont ->
              com.example.firebase.FirebaseServiceBridge.atomicJoinPartySeatInRtdb(
                context = context,
                roomId = roomId,
                seatNumber = seatNumber,
                userId = occupantProfile.userId,
                userName = occupantProfile.username,
                userAvatarUri = occupantProfile.avatarUri,
                userLevel = occupantProfile.level,
                frameStyle = occupantProfile.frameId,
                frameUrl = occupantProfile.frameUrl,
                bubbleStyle = null,
                sessionId = roomSessionId,
                isHostBypassLock = isOwner,
                userGender = occupantProfile.gender,
                userCountry = occupantProfile.country,
                userCountryFlag = occupantProfile.countryFlag
              ) { ok, err ->
                if (cont.isActive) cont.resume(ok to err)
              }
            }
          }
          if (rtdbRes?.first == false && rtdbRes.second != "RTDB_UNAVAILABLE") {
            seatEngine.leaveSeat(seatNumber, currentUserId, isOwner)
            seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
            myCurrentSeatNumber = null
            isLocalMicActive = false
            isLocalMuted = true
            Toast.makeText(context, rtdbRes.second ?: "Seat No.$seatNumber is unavailable", Toast.LENGTH_SHORT).show()
          } else {
            val occupiedCount = seatsState.values.count { it.isOccupied && !it.isLocked && it.seatNumber in 1..roomData.seatCount }
            UserRoomStorage.updateSeatsOccupied(context, roomId, occupiedCount)
            seatsState[seatNumber]?.let { syncSeatStateToBackend(it) }
          }
        } else {
          val cloudResult = withTimeoutOrNull(4500L) {
            PartySeatFirestoreSync.atomicJoinSeat(
              roomId = roomId,
              seatNumber = seatNumber,
              profile = occupantProfile,
              sessionId = roomSessionId,
              isOwner = isOwner
            )
          }
          when (cloudResult) {
            is SeatActionResult.Joined -> {
              val occupiedCount = seatsState.values.count { it.isOccupied && !it.isLocked && it.seatNumber in 1..roomData.seatCount }
              UserRoomStorage.updateSeatsOccupied(context, roomId, occupiedCount)
              seatsState[seatNumber]?.let { syncSeatStateToBackend(it) }
            }
            is SeatActionResult.AlreadySeated -> {
              withTimeoutOrNull(4500L) {
                PartySeatFirestoreSync.atomicSwitchSeat(
                  roomId = roomId,
                  fromSeatNumber = cloudResult.currentSeatNumber,
                  toSeatNumber = seatNumber,
                  profile = occupantProfile,
                  sessionId = roomSessionId,
                  isOwner = isOwner,
                  preserveMuted = isLocalMuted
                )
              }
            }
            is SeatActionResult.SeatOccupiedByOther -> {
              seatEngine.leaveSeat(seatNumber, currentUserId, isOwner)
              seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
              myCurrentSeatNumber = null
              isLocalMicActive = false
              isLocalMuted = true
              Toast.makeText(context, "Seat No.$seatNumber was just taken by another user", Toast.LENGTH_SHORT).show()
            }
            is SeatActionResult.SeatLocked -> {
              seatEngine.leaveSeat(seatNumber, currentUserId, isOwner)
              seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
              myCurrentSeatNumber = null
              isLocalMicActive = false
              isLocalMuted = true
              Toast.makeText(context, "Seat No.$seatNumber is locked", Toast.LENGTH_SHORT).show()
            }
            is SeatActionResult.RoomLocked -> {
              seatEngine.leaveSeat(seatNumber, currentUserId, isOwner)
              seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
              myCurrentSeatNumber = null
              isLocalMicActive = false
              isLocalMuted = true
              Toast.makeText(context, "Room is locked by host", Toast.LENGTH_SHORT).show()
            }
            else -> {
              val occupiedCount = seatsState.values.count { it.isOccupied && !it.isLocked && it.seatNumber in 1..roomData.seatCount }
              UserRoomStorage.updateSeatsOccupied(context, roomId, occupiedCount)
            }
          }
        }
      } finally {
        if (inFlightTargetSeat == seatNumber) {
          isSeatSwitchInFlight = false
          inFlightTargetSeat = null
        }
      }
    }
  }

  // Keep microphone muted state and Agora role in sync with seat occupancy, Agora join state, & mic toggles
  LaunchedEffect(isAgoraJoined, isLocalMicActive, isLocalMuted, isSeated, myOccupiedSeat?.seatNumber, myOccupiedSeat?.isMutedByHost) {
    if (isSeated) {
      val hostMuted = myOccupiedSeat?.isMutedByHost == true
      val hasMicPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
      val shouldMute = hostMuted || !hasMicPerm || !isLocalMicActive || isLocalMuted
      agora.enableRealMicrophone(muted = shouldMute)
      val seatNum = myOccupiedSeat?.seatNumber
      if (seatNum != null) {
        val currentSeat = seatsState[seatNum]
        if (currentSeat != null && currentSeat.isOccupied) {
          val updatedSeat = currentSeat.copy(
            isOccupied = true,
            isMuted = shouldMute,
            isSpeaking = !shouldMute
          )
          if (currentSeat.isMuted != updatedSeat.isMuted || currentSeat.isSpeaking != updatedSeat.isSpeaking) {
            val updatedMap = seatsState.toMutableMap()
            updatedMap[seatNum] = updatedSeat
            seatsState = updatedMap
            syncSeatStateToBackend(updatedSeat)
          }
        }
      }
    } else {
      agora.setBroadcasterRole(false)
      agora.muteLocalAudio(true)
    }
  }

  // ---------------------------------------------------------------------------
  // MAIN FULL-SCREEN LAYOUT
  // ---------------------------------------------------------------------------
  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF080014))
      .onGloballyPositioned { coords ->
        rootWindowOrigin = coords.positionInWindow()
        rootWindowSize = coords.size
      }
      .pointerInput(Unit) { detectTapGestures { } }
      .testTag("party_board_room_root")
  ) {
    // 1. FULLSCREEN ROOM BACKGROUND SKIN (Custom Uploaded Skin or Premade Theme Skin)
    val fallbackSkinDrawable = R.drawable.bg_party_scenic
    val customSkinCandidate = if (roomData.roomSkinId == "skin_custom" && !roomData.customSkinUriString.isNullOrBlank()) {
      roomData.customSkinUriString
    } else {
      null
    }
    if (customSkinCandidate != null) {
      val wallpaperModel = LocalImageStorage.resolveImageModel(
        context = context,
        candidateUri = customSkinCandidate,
        imageType = LocalImageStorage.ImageType.ROOM_COVER,
        entityId = "party_custom_skin_${roomData.hostUserId.ifBlank { currentUserId }}",
        defaultFallbackRes = fallbackSkinDrawable
      )
      AsyncImage(
        model = wallpaperModel,
        contentDescription = "Party Board Wallpaper",
        modifier = Modifier
          .fillMaxSize()
          .testTag("party_board_bg_skin_custom"),
        contentScale = ContentScale.Crop,
        error = painterResource(id = fallbackSkinDrawable),
        fallback = painterResource(id = fallbackSkinDrawable)
      )
    } else if (roomData.roomSkinId == "skin_sunset_beach" || roomData.roomSkinId.isBlank()) {
      Image(
        painter = painterResource(id = fallbackSkinDrawable),
        contentDescription = "Party Board Wallpaper",
        modifier = Modifier
          .fillMaxSize()
          .testTag("party_board_bg_${roomData.roomSkinId.ifBlank { "skin_sunset_beach" }}"),
        contentScale = ContentScale.Crop
      )
    } else {
      val selectedTheme = PARTY_BOARD_THEME_OPTIONS.firstOrNull { it.skinId == roomData.roomSkinId }
      if (selectedTheme != null) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(selectedTheme.backdropGradient))
            .testTag("party_board_bg_${roomData.roomSkinId}")
        )
      } else {
        Image(
          painter = painterResource(id = fallbackSkinDrawable),
          contentDescription = "Party Board Wallpaper",
          modifier = Modifier
            .fillMaxSize()
            .testTag("party_board_bg_${roomData.roomSkinId}"),
          contentScale = ContentScale.Crop
        )
      }
    }

    // Atmospheric dark gradient overlay for neon contrast (tinted by premade skin)
    val skinOverlayColors = when (roomData.roomSkinId) {
      "skin_neon_stage" -> listOf(
        Color(0x66080224),
        Color(0x3300E5FF),
        Color(0x337C4DFF),
        Color(0x7712002B),
        Color(0xCC050014)
      )
      "skin_cosmic_aurora" -> listOf(
        Color(0x66040018),
        Color(0x3300E676),
        Color(0x337C4DFF),
        Color(0x77090020),
        Color(0xCC050014)
      )
      "skin_royal_velvet" -> listOf(
        Color(0x661C0018),
        Color(0x33FF1744),
        Color(0x33FFD700),
        Color(0x77200018),
        Color(0xCC0C0010)
      )
      "skin_ocean_breeze" -> listOf(
        Color(0x66001528),
        Color(0x3300E5FF),
        Color(0x331565C0),
        Color(0x77001B36),
        Color(0xCC020B18)
      )
      else -> listOf(
        Color(0x80040010),
        Color(0x22000000),
        Color(0x11000000),
        Color(0x66000000),
        Color(0xEE050014)
      )
    }
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(skinOverlayColors)
        )
    )

    // MAIN CONTENT COLUMN (Starts immediately below status bar padding without inner card margins)
    val density = LocalDensity.current
    val topSafePadding = rememberResponsiveTopBarPadding(extraTopSpacing = 2.dp)
    val bottomSafeOverlayPadding = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 6.dp)
    var measuredHeaderHeightPx by remember { mutableIntStateOf(0) }
    var measuredBottomBarHeightPx by remember { mutableIntStateOf(0) }
    val overlayTopClearance = remember(topSafePadding, measuredHeaderHeightPx, density) {
      val headerDp = if (measuredHeaderHeightPx > 0) {
        with(density) { measuredHeaderHeightPx.toDp() }
      } else {
        76.dp
      }
      topSafePadding + headerDp + 4.dp
    }
    val overlayBottomClearance = remember(bottomSafeOverlayPadding, measuredBottomBarHeightPx, density) {
      val bottomDp = if (measuredBottomBarHeightPx > 0) {
        with(density) { measuredBottomBarHeightPx.toDp() }
      } else {
        bottomSafeOverlayPadding + 66.dp
      }
      bottomDp + 8.dp
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(top = topSafePadding, bottom = 6.dp, start = 12.dp, end = 12.dp)
    ) {
      // -----------------------------------------------------------------------
      // TOP HEADER: Board Profile Capsule (Left) and Circular Actions + PX (Right)
      // Strictly follows the layout & styling from the reference image
      // -----------------------------------------------------------------------
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .onSizeChanged { measuredHeaderHeightPx = it.height },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
      ) {
        // TOP-LEFT: BOARD PROFILE CAPSULE (Requirements 3, 7, 8, 26)
        // Square Board Picture + Board Name + Room ID Number
        val hostUid = roomData.hostUserId.ifBlank { currentUserId }
        val hostProf = remember(hostUid, profileSyncSignal) { UserProfileStorage.getProfileForUser(context, hostUid) }
        val hostParticipant = PartyParticipant(
          userId = hostUid,
          username = roomData.hostName.ifBlank { hostProf.username },
          avatarUri = roomData.hostAvatarUri ?: hostProf.profileImageUri,
          level = if (hostUid == currentUserId) parsedUserLevel else hostProf.userLevel.coerceAtLeast(1),
          gender = hostProf.gender,
          country = hostProf.country,
          countryFlag = hostProf.countryFlag,
          isHost = true
        )

        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xD90E0024))
            .border(
              width = 1.4.dp,
              brush = Brush.horizontalGradient(
                listOf(Color(0xFF00E5FF), Color(0xFF7C4DFF), Color(0xFFFF007F))
              ),
              shape = RoundedCornerShape(16.dp)
            )
            .clickable {
              openParticipantProfileForUser(
                targetUid = hostUid,
                fallbackName = roomData.hostName.ifBlank { hostProf.username },
                fallbackAvatar = roomData.hostAvatarUri ?: hostProf.profileImageUri,
                fallbackLevel = if (hostUid == currentUserId) parsedUserLevel else hostProf.userLevel.coerceAtLeast(1),
                fallbackGender = hostProf.gender,
                fallbackCountry = hostProf.country,
                fallbackCountryFlag = hostProf.countryFlag
              )
            }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("board_profile_header")
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            // Square Board Profile Picture (Must ALWAYS be Square with slight corner rounding, NEVER circular!)
            Box(
              modifier = Modifier
                .size(44.dp)
                .aspectRatio(1f)
                .onGloballyPositioned { coords ->
                  val pos = coords.positionInWindow()
                  hostHeaderAvatarCenter = Offset(
                    pos.x + coords.size.width / 2f,
                    pos.y + coords.size.height / 2f
                  )
                }
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF260447))
                .border(1.2.dp, Color(0xFF00E5FF), RoundedCornerShape(8.dp)),
              contentAlignment = Alignment.Center
            ) {
              val boardPictureCandidate = roomData.coverUri?.ifBlank { null } ?: roomData.hostAvatarUri
              val boardPicModel = LocalImageStorage.resolveImageModel(
                context = context,
                candidateUri = boardPictureCandidate,
                imageType = LocalImageStorage.ImageType.ROOM_COVER,
                entityId = roomId,
                defaultFallbackRes = R.drawable.img_profile_max
              )
              AsyncImage(
                model = boardPicModel,
                contentDescription = "Board Profile Picture",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                error = painterResource(id = R.drawable.img_profile_max),
                fallback = painterResource(id = R.drawable.img_profile_max)
              )
              GiftArrivalPulseHalo(
                visible = giftArrivalPulseUserId == hostUid &&
                  seatsState.values.none { it.isOccupied && it.userId == hostUid },
                size = 44.dp,
                cornerRadius = 8.dp
              )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.widthIn(max = 155.dp)) {
              // Real Board Name + Active Room Tag Pill
              val cleanRoomTitle = roomData.roomTitle
                .replace("👑", "")
                .replace("🎧", "")
                .trim()
                .ifBlank { "Chat Party Room" }
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
              ) {
                AlwaysScrollingMarqueeName(
                  text = cleanRoomTitle,
                  color = Color.White,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(min = 68.dp, max = 140.dp)
                )
                if (room.roomTag.isNotBlank()) {
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(50))
                      .background(
                        Brush.horizontalGradient(
                          listOf(Color(0xFF28185E), Color(0xFF4A1564))
                        )
                      )
                      .border(
                        0.8.dp,
                        Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFFF00A0))),
                        RoundedCornerShape(50)
                      )
                      .padding(horizontal = 6.dp, vertical = 1.dp)
                  ) {
                    Text(
                      text = room.roomTag,
                      color = Color.White,
                      fontSize = 8.5.sp,
                      fontWeight = FontWeight.SemiBold,
                      maxLines = 1
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.height(2.dp))

              // Real Room / Board PID Number & Online Count
              Text(
                text = "PID: ${roomData.hostPID.ifBlank { roomData.hostUserId.ifBlank { roomId.takeLast(6) } }} • ${roomData.viewerCount} Online",
                color = Color(0xFF80D8FF),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        }

        // TOP-RIGHT: Circular Glass Actions (< , ··· , ⏻) and Diamond PX Pill Button
        Column(horizontalAlignment = Alignment.End) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            // Share Button
            HeaderCircularButton(
              icon = Icons.Filled.Share,
              contentDesc = "Share Room",
              onClick = {
                Toast.makeText(context, "Share link for ${roomData.roomTitle} copied!", Toast.LENGTH_SHORT).show()
              }
            )

            // More Options Button
            HeaderCircularButton(
              icon = Icons.Filled.MoreHoriz,
              contentDesc = "More Options",
              onClick = { showMenuPanel = !showMenuPanel }
            )

            // Top-Right X / Exit Button (Triggers Exit Confirm Dialog with Keep vs Exit options)
            HeaderCircularButton(
              icon = Icons.Filled.Close,
              contentDesc = "Exit Room",
              glowColor = Color(0xFFFF1744),
              onClick = { showExitConfirmDialog = true }
            )
          }

          Spacer(modifier = Modifier.height(4.dp))

          // Diamond PX Currency Pill (Matching reference image)
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(16.dp))
              .background(
                Brush.horizontalGradient(
                  listOf(Color(0xFF6A1B9A), Color(0xFFAB47BC))
                )
              )
              .border(
                1.4.dp,
                Brush.horizontalGradient(listOf(Color(0xFFE040FB), Color(0xFFFFD54F))),
                RoundedCornerShape(16.dp)
              )
              .clickable {
                showGiftDialog = true
              }
              .padding(horizontal = 9.dp, vertical = 4.dp)
              .testTag("diamond_px_pill")
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(text = "💎", fontSize = 11.sp)
              Spacer(modifier = Modifier.width(3.dp))
              Text(
                text = VipSystem.formatCoins(userWalletDiamonds),
                color = Color.White,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
              )
            }
          }
        }
      }

      // Room Locked Notification banner if locked
      if (roomData.isLocked) {
        Spacer(modifier = Modifier.height(6.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xCCB71C1C))
            .padding(horizontal = 10.dp, vertical = 3.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = "🔒 Room is currently locked by the Host",
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }

      val currentSeatCount = UserRoomStorage.normalizeSeatCount(roomData.seatCount)
      Spacer(
        modifier = Modifier.height(
          when (currentSeatCount) {
            16 -> 2.dp
            12 -> 4.dp
            else -> 6.dp
          }
        )
      )

      // -----------------------------------------------------------------------
      // RESPONSIVE CENTER SEAT SYSTEM (8, 12, or 16 Seats)
      // Automatically calculates available Party Board width & height,
      // seat diameter, horizontal/vertical spacing, and balanced rows (4 per row)
      // so every Seat is 100% visible inside the Party Board on all screen sizes.
      // -----------------------------------------------------------------------
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .testTag("party_board_seat_area"),
        contentAlignment = Alignment.TopCenter
      ) {
        val activeSeatTotal = UserRoomStorage.normalizeSeatCount(roomData.seatCount)
        val currentSeatsMap = seatsState
        val currentReactionsMap = seatEmojiReactions
        val activeMic = isLocalMicActive
        val activeSpeaking = activeMic && !isLocalMuted

        val seatsList = remember(activeSeatTotal, currentSeatsMap) {
          (1..activeSeatTotal).map { seatNum ->
            currentSeatsMap[seatNum] ?: PartyRoomSeatState(seatNumber = seatNum)
          }
        }
        val metrics = remember(maxWidth, maxHeight, activeSeatTotal) {
          calculateResponsiveSeatBoardMetrics(
            availableWidth = maxWidth,
            availableHeight = maxHeight,
            selectedSeatCount = activeSeatTotal
          )
        }
        val seatRows = remember(seatsList, metrics.columns) {
          seatsList.chunked(metrics.columns)
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = metrics.topOffset),
          verticalArrangement = Arrangement.spacedBy(metrics.verticalSpacing),
          horizontalAlignment = Alignment.CenterHorizontally
        ) {
          seatRows.forEachIndexed { rowIndex, rowSeats ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(metrics.seatTotalHeight)
                .padding(horizontal = metrics.sideMargin)
                .testTag("party_seat_row_${rowIndex + 1}"),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically
            ) {
              rowSeats.forEach { seat ->
                val remoteNumUid = com.example.agora.AgoraRtcUidMapper.resolveParticipantRtcUid(context, seat.userId)
                val remoteAudioSpeaking = seat.isOccupied && !seat.isMuted && remoteNumUid != null && (remoteNumUid in agoraSpeakingUsers)
                ReferencePartySeat(
                  seat = seat.copy(isSpeaking = seat.isSpeaking || remoteAudioSpeaking),
                  isCurrentUsersSeat = seat.isOccupied && seat.userId == currentUserId,
                  isLocalSpeaking = activeSpeaking,
                  isLocalMicActive = activeMic,
                  activeEmojiReaction = if (seat.isOccupied && !seat.isLocked) currentReactionsMap[seat.seatNumber] else null,
                  isGiftArriving = seat.isOccupied && !seat.userId.isNullOrBlank() && giftArrivalPulseUserId == seat.userId,
                  seatGiftBeans = if (seat.isOccupied && !seat.userId.isNullOrBlank()) (userGiftBeansTotals[seat.userId] ?: 0L) else 0L,
                  onAvatarPositioned = { center ->
                    seatAvatarCenters[seat.seatNumber] = center
                  },
                  seatOrbSize = metrics.seatOrbSize,
                  seatItemWidth = metrics.seatItemWidth,
                  labelTopGap = metrics.labelTopGap,
                  labelPillHeight = metrics.labelPillHeight,
                  counterHeight = metrics.counterHeight,
                  onClick = { handleSeatClick(seat.seatNumber) }
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(2.dp))

      // -----------------------------------------------------------------------
      // LOWER REAL-TIME MESSAGE AREA (Requirement 5)
      // Separate fixed section at bottom of Party Board. Leaves right-hand space
      // for the floating Games button and Event Box on the right side of the room.
      // -----------------------------------------------------------------------
      val responsiveBottomPadding = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 6.dp)
      val partyImeBottomDp = with(LocalDensity.current) { WindowInsets.ime.getBottom(this).toDp() }
      val messageAreaImeClearance = if (showChatDialog && partyImeBottomDp > 0.dp) {
        (partyImeBottomDp + 64.dp - (responsiveBottomPadding + 72.dp)).coerceAtLeast(0.dp)
      } else {
        0.dp
      }
      val messageAreaHeight = when (currentSeatCount) {
        16 -> 64.dp
        12 -> 80.dp
        else -> 92.dp
      }
      PartyBoardMessageArea(
        messages = chatMessages.toList(),
        onOpenMessageInput = { showChatDialog = true },
        onOpenSenderProfile = { msg ->
          openParticipantProfileForUser(
            targetUid = msg.senderUid,
            fallbackName = msg.senderName,
            fallbackAvatar = msg.senderAvatarUri,
            fallbackLevel = msg.senderLevel
          )
        },
        modifier = Modifier
          .fillMaxWidth(0.70f)
          .height(messageAreaHeight)
          .padding(horizontal = 4.dp, vertical = 2.dp)
      )

      Spacer(modifier = Modifier.height(4.dp + messageAreaImeClearance))

      // -----------------------------------------------------------------------
      // BOTTOM ACTION BAR:
      // 1. Speaker (Mute) | 2. Microphone (Mic) | 3. Chat (Message) | 4. Gift | 5. Emoji | 6. Menu
      // Container has strictly fixed height (68.dp) so seats NEVER move!
      // -----------------------------------------------------------------------
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .onSizeChanged { measuredBottomBarHeightPx = it.height }
          .padding(bottom = responsiveBottomPadding),
        contentAlignment = Alignment.Center
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 480.dp)
            .height(66.dp)
            .clip(RoundedCornerShape(34.dp))
            .testTag("bottom_action_bar")
        ) {
          Image(
            painter = painterResource(id = com.erlive.app.R.drawable.bg_party_bottom_capsule),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
          )
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (isSeated) {
              val isHostMutedMe = myOccupiedSeat?.isMutedByHost == true
              // 1. ROOM SPEAKER / PLAYBACK MUTE (Independent of User Seat Mic — only mutes listening audio)
              BottomBarItem(
                drawableRes = com.erlive.app.R.drawable.ic_party_bottom_speaker,
                label = "Mute",
                isMutedOverlay = isRoomPlaybackMuted,
                isHighlighted = isRoomPlaybackMuted,
                onClick = {
                  val newPlaybackMuted = !isRoomPlaybackMuted
                  isRoomPlaybackMuted = newPlaybackMuted
                  agora.muteAllRemoteAudio(newPlaybackMuted)
                  val vol = if (newPlaybackMuted) 0f else musicVolume
                  mediaPlayer?.setVolume(vol, vol)
                  Toast.makeText(
                    context,
                    if (newPlaybackMuted) "Room Audio Muted" else "Room Audio Unmuted",
                    Toast.LENGTH_SHORT
                  ).show()
                },
                modifier = Modifier.weight(1f)
              )

              // 2. USER MICROPHONE (Independent of Room Speaker Mute — only controls own mic on seat)
              val isMicEffectivelyMuted = !isLocalMicActive || isLocalMuted || isHostMutedMe
              BottomBarItem(
                drawableRes = com.erlive.app.R.drawable.ic_party_bottom_mic,
                label = "Mic",
                isMutedOverlay = isMicEffectivelyMuted,
                onClick = {
                  if (isHostMutedMe) {
                    Toast.makeText(context, "Host muted your microphone", Toast.LENGTH_SHORT).show()
                    return@BottomBarItem
                  }
                  val seatNum = myOccupiedSeat?.seatNumber
                  if (isLocalMicActive && !isLocalMuted) {
                    isLocalMicActive = false
                    isLocalMuted = true
                    agora.muteLocalAudio(true)
                    if (seatNum != null) {
                      seatEngine.toggleSelfMute(seatNum, currentUserId, requestedMute = true)
                      val cur = seatsState[seatNum]
                      if (cur != null && cur.isOccupied) {
                        val updatedSeat = cur.copy(isOccupied = true, isMuted = true, isSpeaking = false)
                        val updatedMap = seatsState.toMutableMap()
                        updatedMap[seatNum] = updatedSeat
                        seatsState = updatedMap
                        syncSeatStateToBackend(updatedSeat)
                      }
                    }
                  } else {
                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (hasMic) {
                      isLocalMicActive = true
                      isLocalMuted = false
                      agora.enableRealMicrophone(muted = false)
                      if (seatNum != null) {
                        seatEngine.toggleSelfMute(seatNum, currentUserId, requestedMute = false)
                        val cur = seatsState[seatNum]
                        if (cur != null && cur.isOccupied) {
                          val updatedSeat = cur.copy(isOccupied = true, isMuted = false)
                          val updatedMap = seatsState.toMutableMap()
                          updatedMap[seatNum] = updatedSeat
                          seatsState = updatedMap
                          syncSeatStateToBackend(updatedSeat)
                        }
                      }
                    } else {
                      micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                  }
                },
                modifier = Modifier.weight(1f)
              )
            }

            // 3. CHAT (Message)
            BottomBarItem(
              drawableRes = com.erlive.app.R.drawable.ic_party_bottom_message,
              label = "Message",
              onClick = { showChatDialog = true },
              modifier = Modifier.weight(1f)
            )

            // 4. GIFT
            BottomBarItem(
              drawableRes = com.erlive.app.R.drawable.ic_party_bottom_gift,
              label = "Gift",
              onClick = { showGiftDialog = true },
              modifier = Modifier.weight(1f)
            )

            // 5. EMOJI
            BottomBarItem(
              drawableRes = com.erlive.app.R.drawable.ic_party_bottom_emoji,
              label = "Emoji",
              isHighlighted = showEmojiPanel,
              onClick = {
                showMenuPanel = false
                showEmojiPanel = !showEmojiPanel
              },
              modifier = Modifier.weight(1f)
            )

            // 6. MENU (Extreme bottom-right)
            BottomBarItem(
              drawableRes = com.erlive.app.R.drawable.ic_party_bottom_menu,
              label = "Menu",
              isHighlighted = showMenuPanel,
              onClick = {
                showEmojiPanel = false
                showMenuPanel = !showMenuPanel
              },
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
    }

    // -------------------------------------------------------------------------
    // RIGHT-SIDE FLOATING AREA: EVENT BOX ABOVE FLOATING GAMES BUTTON
    // - Top: Compact, almost-square Event Box rotating every 3 seconds between
    //        Event A (OFFICIAL HELPLINE) and Event B (PRIYA LIVE GLOBAL MEGA MANAGER RECRUITMENT).
    // - Bottom: Floating Games icon button (without "Games" text label underneath,
    //           and with no unwanted poster-like card beneath it).
    // -------------------------------------------------------------------------
    val floatingRightBottomOffset = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 92.dp)
    Column(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .padding(end = 12.dp, bottom = floatingRightBottomOffset)
        .testTag("party_right_floating_area"),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      // 1. COMPACT EVENT BOX DIRECTLY ABOVE GAMES BUTTON
      FloatingPartyEventBox(
        onClick = { tappedSlide ->
          selectedEventForFullScreen = tappedSlide
        }
      )

      // 2. FLOATING GAMES ICON BUTTON (No "Games" text label underneath, no poster card below)
      FloatingPartyGamesButton(
        onClick = { showGameDialog = true }
      )
    }

    // -------------------------------------------------------------------------
    // PARTY ROOM EMOJI PICKER — BOTTOM-SHEET INTERFACE
    // Opens from the bottom of the screen (~half-screen height), vertically scrollable
    // grid, supports close control and Android Back, renders reaction ONLY over
    // the sender's seat avatar.
    // -------------------------------------------------------------------------
    if (showEmojiPanel) {
      BackHandler { showEmojiPanel = false }

      Box(
        modifier = Modifier
          .fillMaxSize()
          .zIndex(35f)
          .background(Color(0x66000000))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { showEmojiPanel = false }
      )

      PartyEmojiReactionSheet(
        isSeated = isSeated,
        activeSeatNumber = myOccupiedSeat?.seatNumber,
        onSelectEmoji = { emojiItem ->
          showEmojiPanel = false
          val reactionId = System.currentTimeMillis()
          val occupiedSeatNum = myOccupiedSeat?.seatNumber

          // When SEATED: Trigger single animated video emoji reaction matching the user's seat avatar circle.
          // When NOT seated: Integrate with the bottom message area independent of any seat positioning.
          if (isSeated && occupiedSeatNum != null) {
            val seatReaction = ActiveSeatEmojiReaction(
              id = reactionId,
              seatNumber = occupiedSeatNum,
              emojiId = emojiItem.id,
              thumbResId = emojiItem.thumbResId
            )
            seatEmojiReactions = seatEmojiReactions + (occupiedSeatNum to seatReaction)
            com.example.firebase.FirebaseServiceBridge.syncPartySeatEmojiToRtdb(
              context = context,
              roomId = roomId,
              seatNumber = occupiedSeatNum,
              emoji = emojiItem.id,
              timestampMs = reactionId
            )
            coroutineScope.launch {
              delay(3200)
              if (seatEmojiReactions[occupiedSeatNum]?.id == reactionId) {
                seatEmojiReactions = seatEmojiReactions - occupiedSeatNum
              }
            }
          } else {
            broadcastChatMessage(
              PartyRoomChatMessage(
                messageId = "emoji_$reactionId",
                senderUid = currentUserId,
                senderName = userProfile.username.ifBlank { "User" },
                senderAvatarUri = userProfile.profileImageUri,
                senderLevel = parsedUserLevel,
                content = "",
                emojiId = emojiItem.id,
                emojiThumbResId = emojiItem.thumbResId
              )
            )
          }
        },
        onSendMessageWithEmoji = { customText ->
          if (customText.isNotBlank()) {
            showEmojiPanel = false
            broadcastChatMessage(
              PartyRoomChatMessage(
                messageId = "msg_${System.currentTimeMillis()}",
                senderUid = currentUserId,
                senderName = userProfile.username.ifBlank { "User" },
                senderAvatarUri = userProfile.profileImageUri,
                senderLevel = parsedUserLevel,
                content = customText.trim()
              )
            )
          }
        },
        onDismiss = { showEmojiPanel = false },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .zIndex(36f)
      )
    }

    // -------------------------------------------------------------------------
    // FLOATING MENU PANEL (Exact user-provided neon capsule menu image)
    // -------------------------------------------------------------------------
    if (showMenuPanel) {
      BackHandler { showMenuPanel = false }

      // Backdrop click catcher to dismiss
      Box(
        modifier = Modifier
          .fillMaxSize()
          .zIndex(35f)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { showMenuPanel = false }
      )

      val menuResponsiveBottom = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 80.dp)
      val menuOpenAnim = remember { Animatable(0f) }
      LaunchedEffect(Unit) {
        menuOpenAnim.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
        )
      }
      val menuProgress = menuOpenAnim.value
      val menuScale = 0.90f + 0.10f * menuProgress
      val menuAlpha = 0.85f + 0.15f * menuProgress
      val menuOffsetY = (1f - menuProgress) * 14f

      fun onMenuRowSettings() {
        showMenuPanel = false
        if (isOwner) {
          showSettingsDialog = true
        } else {
          Toast.makeText(context, "Only the room owner can open Settings.", Toast.LENGTH_SHORT).show()
        }
      }

      fun onMenuRowMusic() {
        showMenuPanel = false
        showMusicDialog = true
      }

      fun onMenuRowRoomLock() {
        showMenuPanel = false
        if (isOwner) {
          val newLockState = !roomData.isLocked
          roomData = roomData.copy(isLocked = newLockState)
          seatEngine.setRoomLocked(newLockState, isOwner)
          UserRoomStorage.updateRoomLock(context, roomId, newLockState)
          Toast.makeText(
            context,
            if (newLockState) "Room Locked" else "Room Unlocked",
            Toast.LENGTH_SHORT
          ).show()
        } else {
          Toast.makeText(context, "Only the room owner can lock the room.", Toast.LENGTH_SHORT).show()
        }
      }

      fun onMenuRowSeatLock() {
        showMenuPanel = false
        if (isOwner) {
          showSeatLockDialog = true
        } else {
          Toast.makeText(context, "Only the room owner can lock seats.", Toast.LENGTH_SHORT).show()
        }
      }

      fun onMenuRowSeatOpen() {
        showMenuPanel = false
        if (isOwner) {
          showSeatOpenDialog = true
        } else {
          Toast.makeText(context, "Only the room owner can unlock seats.", Toast.LENGTH_SHORT).show()
        }
      }

      fun onMenuRowMuteAudio() {
        showMenuPanel = false
        val newPlaybackMuted = !isRoomPlaybackMuted
        isRoomPlaybackMuted = newPlaybackMuted
        agora.muteAllRemoteAudio(newPlaybackMuted)
        val vol = if (newPlaybackMuted) 0f else musicVolume
        mediaPlayer?.setVolume(vol, vol)
        Toast.makeText(
          context,
          if (newPlaybackMuted) "Room Audio Muted" else "Room Audio Unmuted",
          Toast.LENGTH_SHORT
        ).show()
      }

      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .zIndex(36f)
          .padding(end = 10.dp, bottom = menuResponsiveBottom)
          .graphicsLayer {
            scaleX = menuScale
            scaleY = menuScale
            alpha = menuAlpha
            translationY = menuOffsetY
          }
          .width(214.dp)
          .aspectRatio(749f / 1245f)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { /* Consume taps inside panel frame */ }
          .testTag("floating_menu_panel")
      ) {
        Image(
          painter = painterResource(id = com.erlive.app.R.drawable.bg_party_menu_panel),
          contentDescription = "Party Room Menu",
          contentScale = ContentScale.FillBounds,
          modifier = Modifier.fillMaxSize()
        )

        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 14.dp),
          verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .semantics { contentDescription = "Settings" }
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = ::onMenuRowSettings
              )
              .testTag("party_menu_settings")
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .semantics { contentDescription = "Music" }
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = ::onMenuRowMusic
              )
              .testTag("party_menu_music")
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .semantics { contentDescription = "Room Lock" }
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = ::onMenuRowRoomLock
              )
              .testTag("party_menu_room_lock")
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .semantics { contentDescription = "Seat Lock" }
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = ::onMenuRowSeatLock
              )
              .testTag("party_menu_seat_lock")
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .semantics { contentDescription = "Seat Open" }
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = ::onMenuRowSeatOpen
              )
              .testTag("party_menu_seat_open")
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxWidth()
              .semantics { contentDescription = "Mute Audio" }
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = ::onMenuRowMuteAudio
              )
              .testTag("party_menu_mute_audio")
          )
        }
      }
    }

    // -------------------------------------------------------------------------
    // DIALOGS & PANELS
    // -------------------------------------------------------------------------

    // 1. SETTINGS DIALOG (Room Name, Room Picture, Background Theme, Seat Count: 8 -> 12 -> 16)
    if (showSettingsDialog) {
      PartySettingsDialog(
        currentTitle = roomData.roomTitle,
        currentSeatCount = roomData.seatCount,
        currentSkinId = roomData.roomSkinId,
        isOwner = isOwner,
        onDismiss = { showSettingsDialog = false },
        onChangeTitle = { newTitle ->
          roomData = roomData.copy(roomTitle = newTitle)
          UserRoomStorage.updateRoom(context, newTitle, null)
          Toast.makeText(context, "Room name updated!", Toast.LENGTH_SHORT).show()
        },
        onPickPicture = {
          boardWallpaperPicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
        },
        onChangeSkin = { newSkinId ->
          roomData = roomData.copy(
            roomSkinId = newSkinId,
            customSkinUriString = if (newSkinId == "skin_custom") roomData.customSkinUriString else null
          )
          UserRoomStorage.updateRoomTheme(context, roomId, newSkinId)
          Toast.makeText(context, "Room theme updated!", Toast.LENGTH_SHORT).show()
        },
        onChangeSeatCount = { count ->
          val validCount = UserRoomStorage.normalizeSeatCount(count)
          roomData = roomData.copy(seatCount = validCount)
          UserRoomStorage.updateSeatCount(context, roomId, validCount)
          seatEngine.updateRoomConfig(validCount, roomData.isLocked)
          val updatedUiMap = engineSeatsToUiMap(seatEngine.snapshotSeats())
          seatsState = updatedUiMap
          if ((myCurrentSeatNumber ?: 0) > validCount) {
            myCurrentSeatNumber = null
          }
          val occupiedCount = updatedUiMap.values.count { it.isOccupied && !it.isLocked && it.seatNumber in 1..validCount }
          UserRoomStorage.updateSeatsOccupied(context, roomId, occupiedCount)
          Toast.makeText(context, "Seats updated to $validCount seats!", Toast.LENGTH_SHORT).show()
        }
      )
    }

    // 2. REAL PHONE MUSIC DIALOG
    if (showMusicDialog) {
      PartyMusicDialog(
        currentTrackTitle = currentMusicTitle,
        isPlaying = isMusicPlaying,
        volume = musicVolume,
        onDismiss = { showMusicDialog = false },
        onSelectTrack = {
          audioPickerLauncher.launch("audio/*")
        },
        onTogglePlayPause = {
          if (mediaPlayer == null) {
            audioPickerLauncher.launch("audio/*")
          } else {
            if (isMusicPlaying) {
              mediaPlayer?.pause()
              isMusicPlaying = false
            } else {
              mediaPlayer?.start()
              isMusicPlaying = true
            }
          }
        },
        onStop = {
          mediaPlayer?.stop()
          mediaPlayer?.prepare()
          isMusicPlaying = false
        },
        onVolumeChange = { vol ->
          musicVolume = vol
          if (!isRoomPlaybackMuted) {
            mediaPlayer?.setVolume(vol, vol)
          }
        }
      )
    }

    // 3. SEAT LOCK DIALOG
    if (showSeatLockDialog) {
      SeatLockPickerModal(
        seats = (1..roomData.seatCount).map { seatsState[it] ?: PartyRoomSeatState(seatNumber = it) },
        title = "Lock a Seat",
        actionText = "Lock",
        onDismiss = { showSeatLockDialog = false },
        onSelectSeat = { seatNum ->
          val cur = seatsState[seatNum] ?: PartyRoomSeatState(seatNumber = seatNum)
          if (cur.userId == currentUserId || myCurrentSeatNumber == seatNum) {
            myCurrentSeatNumber = null
            isLocalMicActive = false
            isLocalMuted = true
          }
          seatEmojiReactions = seatEmojiReactions - seatNum
          seatEngine.setSeatLocked(seatNum, true, isOwner)
          seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
          cur.userId?.takeIf { it.isNotBlank() }?.let { occupantUid ->
            com.example.firebase.FirebaseServiceBridge.removePartySeatPresence(context, roomId, seatNum, occupantUid)
          }
          com.example.firebase.FirebaseServiceBridge.setPartySeatLockedInRtdb(context, roomId, seatNum, true)
          PartySeatFirestoreSync.setSeatLockedInFirestore(roomId, seatNum, true, cur.userId)
          Toast.makeText(context, "Seat No.$seatNum is now locked", Toast.LENGTH_SHORT).show()
          showSeatLockDialog = false
        }
      )
    }

    // 4. SEAT OPEN DIALOG
    if (showSeatOpenDialog) {
      SeatLockPickerModal(
        seats = (1..roomData.seatCount).map { seatsState[it] ?: PartyRoomSeatState(seatNumber = it) }.filter { it.isLocked },
        title = "Unlock a Seat",
        actionText = "Open",
        emptyMessage = "No seats are currently locked",
        onDismiss = { showSeatOpenDialog = false },
        onSelectSeat = { seatNum ->
          seatEngine.setSeatLocked(seatNum, false, isOwner)
          seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
          com.example.firebase.FirebaseServiceBridge.setPartySeatLockedInRtdb(context, roomId, seatNum, false)
          PartySeatFirestoreSync.setSeatLockedInFirestore(roomId, seatNum, false, null)
          Toast.makeText(context, "Seat No.$seatNum is now open", Toast.LENGTH_SHORT).show()
          showSeatOpenDialog = false
        }
      )
    }

    // 5. COMPACT FLOATING CHAT INPUT BAR (Matches Live Room Message Bar)
    val partyBottomInset = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 6.dp)
    val partyChatImeDp = with(LocalDensity.current) { WindowInsets.ime.getBottom(this).toDp() }
    val chatInputBottomMargin = if (partyChatImeDp > 0.dp) {
      maxOf(partyChatImeDp + 10.dp, partyBottomInset + 76.dp)
    } else {
      partyBottomInset + 76.dp
    }
    if (showChatDialog) {
      BackHandler { showChatDialog = false }
      var partyChatDraft by remember { mutableStateOf("") }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { showChatDialog = false }
          .testTag("party_compact_chat_backdrop")
      )
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .padding(horizontal = 12.dp)
          .padding(bottom = chatInputBottomMargin),
        contentAlignment = Alignment.Center
      ) {
        CompactLiveChatInputBar(
          value = partyChatDraft,
          onValueChange = { if (it.length <= 180) partyChatDraft = it },
          placeholderText = "Say something...",
          onSend = {
            val trimmed = partyChatDraft.trim()
            if (trimmed.isNotEmpty()) {
              broadcastChatMessage(
                PartyRoomChatMessage(
                  messageId = "msg_${System.currentTimeMillis()}",
                  senderUid = currentUserId,
                  senderName = userProfile.username.ifBlank { "User" },
                  senderAvatarUri = userProfile.profileImageUri,
                  senderLevel = parsedUserLevel,
                  content = trimmed
                )
              )
              partyChatDraft = ""
              showChatDialog = false
            }
          },
          onClose = { showChatDialog = false },
          modifier = Modifier.widthIn(max = 460.dp)
        )
      }
    }

    // 6. REAL GIFT BOTTOM SHEET (Half-Screen, Real Board Users Only)
    if (showGiftDialog) {
      val realRecipients = remember(roomData, seatsState, currentUserId) {
        val list = mutableListOf<RealGiftRecipient>()
        // 1. Room owner / primary profile
        if (roomData.hostUserId.isNotBlank()) {
          val hostProf = UserProfileStorage.getProfileForUser(context, roomData.hostUserId)
          list.add(
            RealGiftRecipient(
              userId = roomData.hostUserId,
              username = roomData.hostName.ifBlank { hostProf.username.ifBlank { roomData.roomTitle.ifBlank { "Room Owner" } } },
              avatarUri = roomData.hostAvatarUri ?: roomData.coverUri ?: hostProf.profileImageUri,
              isHost = true
            )
          )
        }
        // 2. Real seated users (excluding yourself if seated)
        seatsState.values
          .filter { it.isOccupied && !it.userId.isNullOrBlank() && it.userId != currentUserId && it.userId != roomData.hostUserId }
          .forEach { seat ->
            val seatUid = seat.userId?.takeIf { it.isNotBlank() } ?: return@forEach
            list.add(
              RealGiftRecipient(
                userId = seatUid,
                username = seat.userName?.ifBlank { "Seat ${seat.seatNumber}" } ?: "Seat ${seat.seatNumber}",
                avatarUri = seat.userAvatarUri,
                frameId = seat.userFrameId,
                frameUrl = seat.userFrameUrl,
                isHost = false,
                seatNumber = seat.seatNumber
              )
            )
          }
        list
      }

      PartyUnifiedGiftBottomSheet(
        hostUserId = roomData.hostUserId,
        activeUserId = currentUserId,
        userDiamonds = userWalletDiamonds,
        userGiftingExp = UserProfileStorage.getGiftingExp(context, currentUserId),
        realRecipients = realRecipients,
        preselectedRecipientId = preselectedGiftRecipientId,
        onDismiss = {
          showGiftDialog = false
          preselectedGiftRecipientId = null
        },
        onOpenRecharge = {
          showGiftDialog = false
          showRechargeDialog = true
        },
        onSendGift = { recipient, gift, quantity, totalCost ->
          val isFreeTestGift = UserProfileStorage.isGuestUser(context, currentUserId) ||
            gift.isVideoGift ||
            gift.videoRawResId != null ||
            gift.videoUri.isNotBlank() ||
            totalCost <= 0L
          val effectiveCost = if (isFreeTestGift) 0L else totalCost
          if (effectiveCost > 0L && !UserProfileStorage.deductDiamonds(context, effectiveCost, currentUserId)) {
            Toast.makeText(context, "Insufficient diamonds. Please recharge first.", Toast.LENGTH_SHORT).show()
            return@PartyUnifiedGiftBottomSheet
          }
          userWalletDiamonds = UserProfileStorage.getDiamondBalance(context, currentUserId)

          // Increment recipient's live seat bean/diamond counter immediately
          if (effectiveCost > 0L) {
            userGiftBeansTotals[recipient.userId] = (userGiftBeansTotals[recipient.userId] ?: 0L) + effectiveCost
            roomData = roomData.copy(coinPool = roomData.coinPool + effectiveCost)
          }

          val showcaseId = nextGiftShowcaseId()
          val eventId = "gev_${showcaseId}_${System.currentTimeMillis()}_$currentUserId"
          handledGiftEventIds.add(eventId)

          // Record real gift once (credits 2x Beans to recipient + 1x Gifting EXP to sender)
          try {
            LiveRecordStorage.recordGiftReceived(
              context = context,
              recipientUserId = recipient.userId,
              senderUserId = currentUserId,
              giftId = gift.id,
              giftName = gift.name,
              quantity = quantity,
              coinCost = effectiveCost,
              customEventId = eventId
            )
          } catch (t: Throwable) {
            android.util.Log.w("PartyBoardRoom", "recordGiftReceived fallback: ${t.message}")
          }

          try {
            com.example.firebase.FirebaseServiceBridge.pushRoomGiftEventToRtdb(
              context = context,
              isPartyRoom = true,
              roomId = roomId,
              eventMap = mapOf(
                "eventId" to eventId,
                "senderId" to currentUserId,
                "senderName" to userProfile.username.ifBlank { "User" },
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
                  roomId = roomId,
                  isPartyRoom = true,
                  senderUserId = currentUserId,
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

          val showcase = ActiveGiftShowcase(
            id = showcaseId,
            gift = gift,
            recipientUserId = recipient.userId,
            recipientName = recipient.username,
            senderName = userProfile.username.ifBlank { "User" },
            quantity = quantity
          )
          if (activeGiftShowcases.size >= 3) {
            activeGiftShowcases.removeAt(0)
          }
          activeGiftShowcases.add(showcase)

          if (shouldShowTopGiftBanner(effectiveCost)) {
            val bannerData = TopGiftBannerData(
              id = showcase.id,
              senderName = userProfile.username.ifBlank { "User" },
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

          broadcastChatMessage(
            PartyRoomChatMessage(
              messageId = "gift_${showcase.id}_${System.currentTimeMillis()}",
              senderUid = currentUserId,
              senderName = userProfile.username.ifBlank { "User" },
              senderAvatarUri = userProfile.profileImageUri,
              senderLevel = parsedUserLevel,
              content = "",
              giftThumbAssetPath = gift.thumbAssetPath,
              giftRecipientUid = recipient.userId,
              giftDiamonds = effectiveCost
            )
          )

          showGiftDialog = false
          preselectedGiftRecipientId = null
        }
      )
    }

    // 7. REAL GAME DIALOG (Clean Empty State)
    if (showGameDialog) {
      PartyGameDialog(
        onDismiss = { showGameDialog = false }
      )
    }

    // 7B. DEDICATED FULL-SCREEN EVENT PAGE (Official Helpline or Global Mega Manager Recruitment)
    selectedEventForFullScreen?.let { activeEvent ->
      PartyEventFullScreenDialog(
        eventSlide = activeEvent,
        onDismiss = { selectedEventForFullScreen = null }
      )
    }

    // Intercept back button to show Keep vs Exit dialog
    BackHandler { showExitConfirmDialog = true }

    // 8. EXIT CONFIRMATION DIALOG (Keep vs Exit matching reference design)
    if (showExitConfirmDialog) {
      RoomKeepExitDialog(
        onKeep = {
          showExitConfirmDialog = false
        },
        onExit = {
          showExitConfirmDialog = false
          val mySeatToExit = myOccupiedSeat?.seatNumber
          val closingOwnRoom = isOwner && !UserRoomStorage.isPermanentOfficialRoom(roomId)
          if (closingOwnRoom) {
            isRoomClosedByExit = true
            UserRoomStorage.markRoomClosing(roomId)
          }
          if (!closingOwnRoom && mySeatToExit != null) {
            releaseMySeatAtomically(mySeatToExit)
          }
          agora.setBroadcasterRole(false)
          agora.muteLocalAudio(true)
          agora.leaveChannel()
          if (closingOwnRoom) {
            UserRoomStorage.closeRoom(context, roomId)
          }
          onDismiss()
        },
        onDismiss = { showExitConfirmDialog = false }
      )
    }

    // 9. USER PROFILE DIALOG (Shows real user ID, Level, Gender, Country and Leave Seat button)
    selectedParticipantProfile?.let { participant ->
      PartyUserProfileDialog(
        targetUser = participant,
        currentUserId = currentUserId,
        isViewerOwner = isOwner,
        viewerAdminPermissions = null,
        onDismiss = { selectedParticipantProfile = null },
        onSendMessage = { p ->
          selectedParticipantProfile = null
          directChatConversation = ChatConversation(
            id = p.userId,
            name = p.username.ifBlank { "User ${p.userId}" },
            avatarUri = p.avatarUri,
            avatarRes = com.erlive.app.R.drawable.img_profile_max
          )
        },
        onSendGift = { target ->
          selectedParticipantProfile = null
          preselectedGiftRecipientId = target.userId
          showGiftDialog = true
        },
        onRemoveFromSeat = { p ->
          val seatNumToRelease = p.seatNumber ?: seatsState.values.find { it.isOccupied && it.userId == p.userId }?.seatNumber
          seatNumToRelease?.let { seatNum ->
            val currentSeat = seatsState[seatNum]
            if (currentSeat != null && currentSeat.isOccupied && (currentSeat.userId == p.userId || p.userId == currentUserId)) {
              seatEngine.leaveSeat(seatNum, p.userId, isOwner || p.userId == currentUserId)
              seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
              seatEmojiReactions = seatEmojiReactions - seatNum
              if (p.userId == currentUserId) {
                myCurrentSeatNumber = null
                isLocalMicActive = false
                isLocalMuted = true
              }
              val occupiedCount = seatsState.values.count { it.isOccupied && !it.isLocked && it.seatNumber in 1..roomData.seatCount }
              UserRoomStorage.updateSeatsOccupied(context, roomId, occupiedCount)
              com.example.firebase.FirebaseServiceBridge.atomicLeavePartySeatInRtdb(
                context = context,
                roomId = roomId,
                seatNumber = seatNum,
                userId = p.userId,
                isHostKick = isOwner || p.userId == currentUserId
              ) {}
              coroutineScope.launch {
                PartySeatFirestoreSync.atomicLeaveSeat(roomId, seatNum, p.userId, isOwner || p.userId == currentUserId)
              }
            }
          }
          selectedParticipantProfile = null
        },
        onMuteParticipant = { p, newMuteState ->
          p.seatNumber?.let { seatNum ->
            seatEngine.setHostMute(seatNum, newMuteState, isOwner)
            val syncedUi = engineSeatsToUiMap(seatEngine.snapshotSeats())
            seatsState = syncedUi
            syncedUi[seatNum]?.let { updatedSeat ->
              syncSeatStateToBackend(updatedSeat)
            }
          }
        },
        onKickParticipant = { p ->
          p.seatNumber?.let { seatNum ->
            seatEngine.leaveSeat(seatNum, p.userId, isOwner)
            seatsState = engineSeatsToUiMap(seatEngine.snapshotSeats())
            com.example.firebase.FirebaseServiceBridge.atomicLeavePartySeatInRtdb(
              context = context,
              roomId = roomId,
              seatNumber = seatNum,
              userId = p.userId,
              isHostKick = isOwner
            ) {}
            coroutineScope.launch {
              PartySeatFirestoreSync.atomicLeaveSeat(roomId, seatNum, p.userId, isOwner)
            }
          }
          val updatedKicks = (kickedUserIdsList + p.userId).distinct()
          kickedUserIdsList = updatedKicks
          com.example.firebase.FirebaseServiceBridge.syncPartyRoomKicksToRtdb(context, roomId, updatedKicks)
          PartySeatFirestoreSync.updateKickListInFirestore(roomId, updatedKicks)
          selectedParticipantProfile = null
          Toast.makeText(context, "${p.username} removed from room", Toast.LENGTH_SHORT).show()
        },
        onOpenFullProfile = { p ->
          selectedParticipantProfile = null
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
            userWalletDiamonds = UserProfileStorage.getDiamondBalance(context, currentUserId)
          }
        )
      }
    }

    // -------------------------------------------------------------------------
    // FULL SCREEN VIDEO / SVGA ENTRANCE OVERLAY (Bounded cleanly between header & dock)
    // -------------------------------------------------------------------------
    if (showEntranceVideo && equippedVehicleId != null) {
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
        userName = userProfile.username,
        userAvatarUri = userProfile.profileImageUri,
        entranceTitle = title,
        durationSeconds = 6,
        topClearance = overlayTopClearance,
        bottomClearance = overlayBottomClearance,
        onDismiss = { showEntranceVideo = false }
      )
    }

    SvipRoomEntranceBannerOverlay(
      visible = !showEntranceVideo && showSvipEntranceBanner,
      userId = currentUserId,
      username = userProfile.username,
      avatarUri = userProfile.profileImageUri,
      avatarRes = com.erlive.app.R.drawable.img_profile_max,
      onDismiss = { showSvipEntranceBanner = false },
      modifier = Modifier
        .align(Alignment.TopCenter)
        .statusBarsPadding()
        .padding(top = 74.dp, start = 16.dp, end = 16.dp)
    )

    TopGiftAnnouncementBanner(
      banner = activeTopGiftBanner,
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 6.dp)
    )

    // -------------------------------------------------------------------------
    // FULL-SCREEN ANIMATED GIFT SHOWCASE (Respects top/bottom bar clearances)
    // -------------------------------------------------------------------------
    GiftShowcaseOverlay(
      activeShowcases = activeGiftShowcases,
      rootCenterProvider = {
        Offset(
          x = rootWindowOrigin.x + rootWindowSize.width / 2f,
          y = rootWindowOrigin.y + rootWindowSize.height / 2f
        )
      },
      targetCenterProvider = { targetUid ->
        val seatNum = seatsState.values.firstOrNull {
          it.isOccupied && it.userId == targetUid
        }?.seatNumber
        if (seatNum != null) {
          seatAvatarCenters[seatNum] ?: hostHeaderAvatarCenter
        } else {
          hostHeaderAvatarCenter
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
      topClearance = overlayTopClearance,
      bottomClearance = overlayBottomClearance
    )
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

  // Direct 1-on-1 Chat Detail Dialog from User Profile Modal
  directChatConversation?.let { chat ->
    ChatDetailDialog(
      chat = chat,
      onDismiss = { directChatConversation = null }
    )
  }
}

// =============================================================================
// RESPONSIVE SEAT BOARD METRICS & CALCULATOR
// Calculates Seat diameter, horizontal spacing, vertical spacing, rows, and
// columns from available board width, available board height, and seat count.
// =============================================================================
data class ResponsiveSeatBoardMetrics(
  val seatCount: Int,
  val columns: Int,
  val rows: Int,
  val seatOrbSize: Dp,
  val seatItemWidth: Dp,
  val labelTopGap: Dp,
  val labelPillHeight: Dp,
  val counterHeight: Dp,
  val seatTotalHeight: Dp,
  val sideMargin: Dp,
  val horizontalSpacing: Dp,
  val verticalSpacing: Dp,
  val boardContentHeight: Dp,
  val topOffset: Dp
)

fun calculateResponsiveSeatBoardMetrics(
  availableWidth: Dp,
  availableHeight: Dp,
  selectedSeatCount: Int
): ResponsiveSeatBoardMetrics {
  val normalizedSeatCount = UserRoomStorage.normalizeSeatCount(selectedSeatCount)
  val columns = 4
  val rows = normalizedSeatCount / columns // 2 for 8 seats, 3 for 12 seats, 4 for 16 seats

  val safeWidth = availableWidth.coerceAtLeast(180.dp)
  val safeHeight = availableHeight.coerceAtLeast(140.dp)

  val baseLabelTopGap = when (normalizedSeatCount) {
    8 -> 4.dp
    12 -> 3.dp
    else -> 2.dp
  }
  val baseLabelPillHeight = when (normalizedSeatCount) {
    8 -> 17.dp
    12 -> 15.dp
    else -> 14.dp
  }
  val baseCounterHeight = when (normalizedSeatCount) {
    8 -> 13.dp
    12 -> 12.dp
    else -> 11.dp
  }

  val verticalPadding = 2.dp
  val rawVerticalSpacing = when (normalizedSeatCount) {
    8 -> (safeHeight * 0.052f).coerceIn(6.dp, 16.dp)
    12 -> (safeHeight * 0.030f).coerceIn(4.dp, 10.dp)
    else -> (safeHeight * 0.018f).coerceIn(3.dp, 7.dp)
  }

  val totalVerticalGaps = rawVerticalSpacing * (rows - 1) + (verticalPadding * 2)
  val maxRowHeight = (safeHeight - totalVerticalGaps) / rows

  val labelTopGap = if (maxRowHeight < 52.dp) 1.5.dp else baseLabelTopGap
  val labelPillHeight = if (maxRowHeight < 52.dp) 11.dp else baseLabelPillHeight
  val counterHeight = if (maxRowHeight < 52.dp) 8.dp else baseCounterHeight
  val maxOrbByHeight = (maxRowHeight - labelTopGap - labelPillHeight - counterHeight).coerceAtLeast(20.dp)

  // Reduced outer side margins so outer left/right seats use horizontal board width efficiently
  val sideMargin = when (normalizedSeatCount) {
    8 -> 6.dp
    12 -> 4.dp
    else -> 2.dp
  }
  val minInterSeatGap = when (normalizedSeatCount) {
    8 -> 8.dp
    12 -> 6.dp
    else -> 5.dp
  }
  val usableWidth = (safeWidth - (sideMargin * 2)).coerceAtLeast(160.dp)
  val maxSlotWidth = ((usableWidth - minInterSeatGap * (columns - 1)) / columns).coerceAtLeast(36.dp)
  val maxOrbByWidth = (maxSlotWidth - 4.dp).coerceAtLeast(22.dp)

  // Responsive target circular diameter that scales with board width while keeping 8 > 12 > 16
  val preferredOrbSize = when (normalizedSeatCount) {
    8 -> (usableWidth * 0.182f).coerceIn(58.dp, 68.dp)
    12 -> (usableWidth * 0.168f).coerceIn(53.dp, 62.dp)
    else -> (usableWidth * 0.156f).coerceIn(49.dp, 58.dp)
  }

  val seatOrbSize = minOf(preferredOrbSize, maxOrbByHeight, maxOrbByWidth)
  val seatTotalHeight = seatOrbSize + labelTopGap + labelPillHeight + counterHeight
  val itemHorizontalAllowance = when (normalizedSeatCount) {
    8 -> 14.dp
    12 -> 10.dp
    else -> 8.dp
  }
  val seatItemWidth = minOf(maxSlotWidth, seatOrbSize + itemHorizontalAllowance).coerceAtLeast(seatOrbSize + 4.dp)

  val totalRowItemsWidth = seatItemWidth * columns
  val horizontalSpacing = ((usableWidth - totalRowItemsWidth) / (columns - 1)).coerceAtLeast(2.dp)

  val boardContentHeight = seatTotalHeight * rows + rawVerticalSpacing * (rows - 1)
  val remainingHeight = (safeHeight - boardContentHeight).coerceAtLeast(0.dp)
  val topOffset = (remainingHeight * 0.04f).coerceAtMost(4.dp).coerceAtLeast(0.dp)

  return ResponsiveSeatBoardMetrics(
    seatCount = normalizedSeatCount,
    columns = columns,
    rows = rows,
    seatOrbSize = seatOrbSize,
    seatItemWidth = seatItemWidth,
    labelTopGap = labelTopGap,
    labelPillHeight = labelPillHeight,
    counterHeight = counterHeight,
    seatTotalHeight = seatTotalHeight,
    sideMargin = sideMargin,
    horizontalSpacing = horizontalSpacing,
    verticalSpacing = rawVerticalSpacing,
    boardContentHeight = boardContentHeight,
    topOffset = topOffset
  )
}

// =============================================================================
// SEAT COMPOSABLE: CLASSIC BEAUTIFUL PARTY SEAT
// Circular seat ring with real user avatar & frame when occupied,
// glowing speaking pulse, mute/unmute indicator badge, clean boxless name, and bean count.
// =============================================================================
@Composable
private fun ReferencePartySeat(
  seat: PartyRoomSeatState,
  isCurrentUsersSeat: Boolean,
  isLocalSpeaking: Boolean = false,
  isLocalMicActive: Boolean = false,
  activeEmojiReaction: ActiveSeatEmojiReaction? = null,
  isGiftArriving: Boolean = false,
  seatGiftBeans: Long = 0L,
  onAvatarPositioned: (Offset) -> Unit = {},
  seatOrbSize: Dp = 60.dp,
  seatItemWidth: Dp = 78.dp,
  labelTopGap: Dp = 4.dp,
  labelPillHeight: Dp = 17.dp,
  counterHeight: Dp = 13.dp,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val theme = getSeatTheme(seat.seatNumber)
  val infiniteTransition = rememberInfiniteTransition(label = "seat_pulse")

  val isActuallySpeaking = seat.isSpeaking || (isCurrentUsersSeat && isLocalSpeaking && isLocalMicActive && !seat.isMuted)

  val context = LocalContext.current
  val scaleFactor = (seatOrbSize / 60.dp).coerceIn(0.58f, 1.12f)
  val innerCircleSize = seatOrbSize * 0.92f
  val hasSeatFrame = !seat.userFrameId.isNullOrBlank() || !seat.userFrameUrl.isNullOrBlank()
  val seatFrameItem = remember(seat.userFrameId, seat.userFrameUrl, hasSeatFrame) {
    if (hasSeatFrame) resolveStoreFrame(context, seat.userFrameId, seat.userFrameUrl) else null
  }
  val seatFrameRes = remember(seatFrameItem?.id) {
    getFrameDrawableRes(seatFrameItem?.id)
  }
  val innerScale = resolveInnerAvatarScale(seatFrameItem, seatFrameRes).coerceIn(0.60f, 1.0f)
  val avatarSize = if (hasSeatFrame) (innerCircleSize / innerScale) else innerCircleSize
  val profileCoverSize = innerCircleSize
  val micBadgeSize = (seatOrbSize * 0.283f).coerceIn(12.dp, 18.dp)
  val micBadgeIconSize = (micBadgeSize * 0.58f).coerceIn(7.5.dp, 11.dp)
  val lockIconSize = (seatOrbSize * 0.33f).coerceIn(13.dp, 21.dp)
  val labelFontSize = (9f * scaleFactor.coerceIn(0.84f, 1.0f)).sp
  val totalSeatHeight = seatOrbSize + labelTopGap + labelPillHeight + counterHeight

  // Glowing pulse border when speaking
  val blueGlowAlpha by infiniteTransition.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(
      animation = tween(650, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "blue_glow_alpha"
  )

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Top,
    modifier = modifier
      .width(seatItemWidth)
      .height(totalSeatHeight)
      .clickable { onClick() }
      .testTag("party_seat_${seat.seatNumber}")
  ) {
    // -------------------------------------------------------------------------
    // CIRCULAR SEAT ORB (Responsive calculated diameter: seatOrbSize)
    // -------------------------------------------------------------------------
    Box(
      modifier = Modifier.size(seatOrbSize),
      contentAlignment = Alignment.Center
    ) {
      if (seat.isLocked) {
        // Locked Seat
        Box(
          modifier = Modifier
            .size(innerCircleSize)
            .clip(CircleShape)
            .background(Color(0x882A0808))
            .border(1.5.dp, Color(0xFFFF5252), CircleShape),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = "Seat Locked",
            tint = Color(0xFFFF5252),
            modifier = Modifier.size(lockIconSize)
          )
        }
      } else if (seat.isOccupied) {
        // Occupied Seat: Exact innerCircleSize parity with empty seat + Outer Frame Overlay + Unclipped Microphone Status Badge
        Box(
          modifier = Modifier
            .size(seatOrbSize)
            .onGloballyPositioned { coords ->
              val pos = coords.positionInWindow()
              onAvatarPositioned(
                Offset(
                  pos.x + coords.size.width / 2f,
                  pos.y + coords.size.height / 2f
                )
              )
            }
            .testTag("party_seat_avatar_${seat.seatNumber}"),
          contentAlignment = Alignment.Center
        ) {
          AvatarFrameOverlay(
            size = innerCircleSize,
            fitWithinSize = if (hasSeatFrame) seatOrbSize * 1.10f else null,
            frame = seatFrameItem,
            frameId = seat.userFrameId,
            frameUrl = seat.userFrameUrl,
            profileImageUri = seat.userAvatarUri,
            showDefaultBorder = !hasSeatFrame
          )

          GiftArrivalPulseHalo(
            visible = isGiftArriving,
            size = if (hasSeatFrame) innerCircleSize * 0.68f else innerCircleSize
          )

          // Mute / Speaking Status Badge on bottom-right edge of avatar (unclipped & above frame)
          Box(
            modifier = Modifier
              .size(micBadgeSize)
              .align(Alignment.BottomEnd)
              .zIndex(2f)
              .clip(CircleShape)
              .background(
                if (seat.isMuted) Color(0xFFD50000) else Color(0xFF00C853)
              )
              .border(1.1.dp, Color.White, CircleShape)
              .testTag("party_seat_mic_badge_${seat.seatNumber}"),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = if (seat.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
              contentDescription = if (seat.isMuted) "Mic Muted" else "Mic On",
              tint = Color.White,
              modifier = Modifier.size(micBadgeIconSize)
            )
          }
        }
      } else {
        // Empty Seat: Exact User-Provided Circular Neon Sofa Seat PNG
        Image(
          painter = painterResource(id = getSeatOrbDrawableRes(seat.seatNumber)),
          contentDescription = "Empty Seat No.${seat.seatNumber}",
          contentScale = ContentScale.Fit,
          modifier = Modifier
            .size(seatOrbSize)
            .testTag("party_seat_orb_${seat.seatNumber}")
        )
      }

      // Animated On-Seat Video Emoji Reaction Overlay (Strictly sized to cover seat profile circle 1:1)
      if (seat.isOccupied && !seat.isLocked && activeEmojiReaction != null) {
        key(activeEmojiReaction.id) {
          SeatEmojiReactionOverlay(
            reaction = activeEmojiReaction,
            seatNumber = seat.seatNumber,
            coverSize = profileCoverSize
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(labelTopGap))

    // -------------------------------------------------------------------------
    // NAME + GIFT BEANS COUNT (Clean boxless name & diamond/bean counter below)
    // -------------------------------------------------------------------------
    if (seat.isOccupied) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(min = (seatItemWidth * 0.65f), max = seatItemWidth)
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(labelPillHeight)
            .testTag("party_seat_label_${seat.seatNumber}")
            .padding(horizontal = 3.dp),
          contentAlignment = Alignment.Center
        ) {
          AlwaysScrollingMarqueeName(
            text = seat.userName?.ifBlank { "User_${seat.userId?.takeLast(4) ?: "00"}" } ?: "User",
            color = if (isCurrentUsersSeat) Color(0xFF00E5FF) else Color.White,
            fontSize = labelFontSize,
            lineHeight = labelFontSize,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier
            .height(counterHeight)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x66060014))
            .padding(horizontal = 5.dp)
            .testTag("party_seat_gift_count_${seat.seatNumber}")
        ) {
          Box(
            modifier = Modifier
              .size((6.5.dp * scaleFactor).coerceIn(5.dp, 7.dp))
              .clip(CircleShape)
              .background(
                Brush.radialGradient(
                  listOf(Color(0xFFFFF59D), Color(0xFFFFB300), Color(0xFFE65100))
                )
              )
          )
          Spacer(modifier = Modifier.width(3.dp))
          Text(
            text = VipSystem.formatCoins(seatGiftBeans),
            color = Color(0xFFFFD700),
            fontSize = (8f * scaleFactor.coerceIn(0.82f, 1.0f)).sp,
            lineHeight = (8.5f * scaleFactor.coerceIn(0.82f, 1.0f)).sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
          )
        }
      }
    } else {
      Box(
        modifier = Modifier
          .height(labelPillHeight)
          .clip(RoundedCornerShape(10.dp))
          .background(Color(0xCC0D0022))
          .border(
            width = 1.dp,
            brush = if (seat.isLocked) Brush.linearGradient(listOf(Color(0xFFFF5252), Color(0xFFB71C1C))) else theme.borderBrush,
            shape = RoundedCornerShape(10.dp)
          )
          .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = if (seat.isLocked) "Locked" else "No.${seat.seatNumber}",
          color = if (seat.isLocked) Color(0xFFFF5252) else Color.White,
          fontSize = labelFontSize,
          lineHeight = labelFontSize,
          fontWeight = FontWeight.Bold,
          maxLines = 1
        )
      }
    }
  }
}

// =============================================================================
// BOTTOM BAR ITEM COMPOSABLE (Uses User-Provided Glossy Button Artwork)
// =============================================================================
@Composable
private fun BottomBarItem(
  @androidx.annotation.DrawableRes drawableRes: Int,
  label: String,
  onClick: () -> Unit,
  isHighlighted: Boolean = false,
  isMutedOverlay: Boolean = false,
  modifier: Modifier = Modifier
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = when {
      isPressed -> 0.88f
      isHighlighted -> 1.05f
      else -> 1f
    },
    label = "press_scale"
  )

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier
      .fillMaxHeight()
      .scale(scale)
      .clickable(
        interactionSource = interactionSource,
        indication = null
      ) { onClick() }
      .testTag("bottom_bar_${label.lowercase()}")
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .fillMaxHeight()
        .widthIn(max = 56.dp)
        .aspectRatio(312f / 293f, matchHeightConstraintsFirst = true)
    ) {
      Image(
        painter = painterResource(id = drawableRes),
        contentDescription = label,
        contentScale = ContentScale.Fit,
        alpha = if (isMutedOverlay) 0.56f else 1f,
        modifier = Modifier.fillMaxSize()
      )
      if (isMutedOverlay) {
        Canvas(modifier = Modifier.fillMaxSize().padding(11.dp)) {
          drawLine(
            color = Color(0xFFFF3B5C),
            start = Offset(0f, size.height),
            end = Offset(size.width, 0f),
            strokeWidth = 3.2.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round
          )
          drawLine(
            color = Color.White,
            start = Offset(0f, size.height),
            end = Offset(size.width, 0f),
            strokeWidth = 1.6.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round
          )
        }
      }
      if (isHighlighted) {
        Box(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 2.dp)
            .width(16.dp)
            .height(2.5.dp)
            .clip(CircleShape)
            .background(Color.White)
        )
      }
    }
  }
}

// =============================================================================
// TOP HEADER CIRCULAR ACTION BUTTON
// =============================================================================
@Composable
private fun HeaderCircularButton(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDesc: String,
  glowColor: Color = Color(0x66FFFFFF),
  onClick: () -> Unit
) {
  Box(
    modifier = Modifier
      .size(34.dp)
      .clip(CircleShape)
      .background(Color(0x66000000))
      .border(1.2.dp, glowColor, CircleShape)
      .clickable { onClick() },
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDesc,
      tint = Color.White,
      modifier = Modifier.size(18.dp)
    )
  }
}



// =============================================================================
// BOARD BACKGROUND THEME OPTIONS & SETTINGS DIALOG
// =============================================================================
internal data class PartyBoardThemeOption(
  val skinId: String,
  val label: String,
  val previewColors: List<Color>,
  val backdropGradient: List<Color>
)

internal val PARTY_BOARD_THEME_OPTIONS = listOf(
  PartyBoardThemeOption(
    skinId = "skin_sunset_beach",
    label = "Twilight Scenic",
    previewColors = listOf(Color(0xFF4A148C), Color(0xFF880E4F), Color(0xFF1A0033)),
    backdropGradient = listOf(Color(0xFF1A0033), Color(0xFF3B0054), Color(0xFF0A0016))
  ),
  PartyBoardThemeOption(
    skinId = "skin_neon_stage",
    label = "Neon Cyber",
    previewColors = listOf(Color(0xFF00E5FF), Color(0xFF7C4DFF)),
    backdropGradient = listOf(Color(0xFF041436), Color(0xFF1A064E), Color(0xFF08001A))
  ),
  PartyBoardThemeOption(
    skinId = "skin_cosmic_aurora",
    label = "Cosmic Aurora",
    previewColors = listOf(Color(0xFF00E676), Color(0xFF651FFF)),
    backdropGradient = listOf(Color(0xFF021E24), Color(0xFF102A43), Color(0xFF0A001E))
  ),
  PartyBoardThemeOption(
    skinId = "skin_royal_velvet",
    label = "Royal Velvet",
    previewColors = listOf(Color(0xFFFF1744), Color(0xFFFFD700)),
    backdropGradient = listOf(Color(0xFF2B0018), Color(0xFF4E0828), Color(0xFF12000E))
  ),
  PartyBoardThemeOption(
    skinId = "skin_ocean_breeze",
    label = "Midnight Ocean",
    previewColors = listOf(Color(0xFF00B0FF), Color(0xFF1DE9B6)),
    backdropGradient = listOf(Color(0xFF001B36), Color(0xFF003B5C), Color(0xFF020B18))
  )
)

@Composable
private fun PartySettingsDialog(
  currentTitle: String,
  currentSeatCount: Int,
  currentSkinId: String,
  isOwner: Boolean,
  onDismiss: () -> Unit,
  onChangeTitle: (String) -> Unit,
  onPickPicture: () -> Unit,
  onChangeSkin: (String) -> Unit,
  onChangeSeatCount: (Int) -> Unit
) {
  var titleText by remember(currentTitle) { mutableStateOf(currentTitle) }
  var selectedSeats by remember(currentSeatCount) { mutableIntStateOf(currentSeatCount) }
  var selectedSkinId by remember(currentSkinId) { mutableStateOf(currentSkinId.ifBlank { "skin_sunset_beach" }) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    CenteredModalDialogContainer(onDismiss = onDismiss) {
      Box(
        modifier = Modifier
          .fillMaxWidth(0.94f)
          .clip(RoundedCornerShape(24.dp))
          .background(
            Brush.verticalGradient(listOf(Color(0xFF1B0033), Color(0xFF0C001C)))
          )
          .border(
            1.6.dp,
            Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFE040FB))),
            RoundedCornerShape(24.dp)
          )
          .padding(18.dp)
      ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = null,
                tint = Color(0xFF00E5FF),
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Room Settings",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
              )
            }
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
              Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          if (!isOwner) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x33FF5252))
                .padding(8.dp)
            ) {
              Text(
                text = "Only the room owner or admin can edit room settings.",
                color = Color(0xFFFF8A80),
                fontSize = 11.sp
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
          }

          // 1. Room Name
          Text(text = "Room Name", color = Color(0xFFE0F7FA), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          Spacer(modifier = Modifier.height(4.dp))
          OutlinedTextField(
            value = titleText,
            onValueChange = { if (isOwner) titleText = it },
            enabled = isOwner,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
              focusedBorderColor = Color(0xFF00E5FF),
              unfocusedBorderColor = Color(0x66FFFFFF)
            )
          )

          Spacer(modifier = Modifier.height(12.dp))

          // 2. Room Picture
          Text(text = "Room Wallpaper / Picture", color = Color(0xFFE0F7FA), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          Spacer(modifier = Modifier.height(4.dp))
          Button(
            onClick = { if (isOwner) onPickPicture() },
            enabled = isOwner,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0x3300E5FF)),
            border = BorderStroke(1.dp, Color(0xFF00E5FF)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = Color(0xFF00E5FF))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Select Picture from Phone", color = Color.White, fontSize = 12.sp)
          }

          Spacer(modifier = Modifier.height(14.dp))

          // 3. Board Background Theme Picker
          Text(text = "Board Background Theme", color = Color(0xFFE0F7FA), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            PARTY_BOARD_THEME_OPTIONS.forEach { option ->
              val isSelected = selectedSkinId == option.skinId
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                  .width(76.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (isSelected) Color(0x447C4DFF) else Color(0x1EFFFFFF))
                  .border(
                    width = if (isSelected) 1.6.dp else 1.dp,
                    color = if (isSelected) Color(0xFF00E5FF) else Color(0x44FFFFFF),
                    shape = RoundedCornerShape(12.dp)
                  )
                  .clickable(enabled = isOwner) {
                    selectedSkinId = option.skinId
                  }
                  .padding(vertical = 8.dp, horizontal = 4.dp)
                  .testTag("theme_option_${option.skinId}")
              ) {
                Box(
                  modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(option.previewColors))
                    .border(
                      width = if (isSelected) 1.5.dp else 0.8.dp,
                      color = Color.White,
                      shape = CircleShape
                    )
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                  text = option.label,
                  color = if (isSelected) Color(0xFF00E5FF) else Color.White,
                  fontSize = 9.5.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  textAlign = TextAlign.Center
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))

          // 4. Seat Count (8 -> 12 -> 16)
          Text(text = "Number of Seats", color = Color(0xFFE0F7FA), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
          Spacer(modifier = Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(8, 12, 16).forEach { count ->
              val isSelected = selectedSeats == count
              Box(
                modifier = Modifier
                  .weight(1f)
                  .clip(RoundedCornerShape(12.dp))
                  .background(if (isSelected) Color(0xFF7C4DFF) else Color(0x22FFFFFF))
                  .border(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) Color(0xFFE040FB) else Color(0x44FFFFFF),
                    shape = RoundedCornerShape(12.dp)
                  )
                  .clickable(enabled = isOwner) {
                    selectedSeats = count
                  }
                  .padding(vertical = 10.dp)
                  .testTag("seat_count_option_$count"),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "$count Seats",
                  color = Color.White,
                  fontSize = 12.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(18.dp))

          // Save Button
          if (isOwner) {
            Button(
              onClick = {
                if (titleText.isNotBlank()) onChangeTitle(titleText.trim())
                if (selectedSkinId != currentSkinId) onChangeSkin(selectedSkinId)
                if (selectedSeats != currentSeatCount) onChangeSeatCount(selectedSeats)
                onDismiss()
              },
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE040FB)),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("btn_save_party_settings")
            ) {
              Text("Save Changes", color = Color.White, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}

// =============================================================================
// REAL PHONE MUSIC DIALOG (Plays real audio file from device, volume, controls)
// =============================================================================
@Composable
private fun PartyMusicDialog(
  currentTrackTitle: String?,
  isPlaying: Boolean,
  volume: Float,
  onDismiss: () -> Unit,
  onSelectTrack: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onStop: () -> Unit,
  onVolumeChange: (Float) -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    CenteredModalDialogContainer(onDismiss = onDismiss) {
      Box(
        modifier = Modifier
          .fillMaxWidth(0.94f)
          .clip(RoundedCornerShape(24.dp))
          .background(
            Brush.verticalGradient(listOf(Color(0xFF1B0033), Color(0xFF0C001C)))
          )
          .border(
            1.6.dp,
            Brush.horizontalGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF6F00))),
            RoundedCornerShape(24.dp)
          )
          .padding(18.dp)
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.MusicNote,
              contentDescription = null,
              tint = Color(0xFFFFD54F),
              modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Room Music", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
          }
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Display real selected music track
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x33FFFFFF))
            .padding(12.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = currentTrackTitle ?: "No audio track selected yet",
            color = Color(0xFFFFD54F),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Button to pick real audio file from phone
        Button(
          onClick = onSelectTrack,
          colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFB300)),
          border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB300)),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color(0xFFFFD54F))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Select Audio File from Phone", color = Color.White, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Play, Pause, Stop Controls
        Row(
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Play / Pause
          IconButton(
            onClick = onTogglePlayPause,
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(Color(0xFFFFB300))
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
              contentDescription = if (isPlaying) "Pause" else "Play",
              tint = Color.Black,
              modifier = Modifier.size(28.dp)
            )
          }

          // Stop
          IconButton(
            onClick = onStop,
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(Color(0x33FFFFFF))
              .border(1.dp, Color(0x66FFFFFF), CircleShape)
          ) {
            Icon(Icons.Filled.Stop, contentDescription = "Stop", tint = Color.White, modifier = Modifier.size(24.dp))
          }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Volume Slider
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume", tint = Color(0xFFFFD54F), modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Slider(
            value = volume,
            onValueChange = onVolumeChange,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
              thumbColor = Color(0xFFFFD54F),
              activeTrackColor = Color(0xFFFFD54F),
              inactiveTrackColor = Color(0x44FFFFFF)
            )
          )
        }
      }
    }
    }
  }
}

// =============================================================================
// SEAT LOCK / SEAT OPEN PICKER MODAL
// =============================================================================
@Composable
private fun SeatLockPickerModal(
  seats: List<PartyRoomSeatState>,
  title: String,
  actionText: String,
  emptyMessage: String = "No available seats",
  onDismiss: () -> Unit,
  onSelectSeat: (Int) -> Unit
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    CenteredModalDialogContainer(onDismiss = onDismiss) {
      Box(
        modifier = Modifier
          .fillMaxWidth(0.94f)
          .clip(RoundedCornerShape(24.dp))
          .background(
            Brush.verticalGradient(listOf(Color(0xFF1B0033), Color(0xFF0C001C)))
          )
          .border(
            1.6.dp,
            Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFFF007F))),
            RoundedCornerShape(24.dp)
          )
          .padding(18.dp)
      ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(text = title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
          IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (seats.isEmpty()) {
          Text(
            text = emptyMessage,
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 12.sp,
            modifier = Modifier.padding(vertical = 12.dp)
          )
        } else {
          val chunked = seats.chunked(4)
          chunked.forEach { rowSeats ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              rowSeats.forEach { seat ->
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x33FFFFFF))
                    .border(
                      1.dp,
                      if (seat.isLocked) Color(0xFFFF5252) else Color(0xFF00E5FF),
                      RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectSeat(seat.seatNumber) }
                    .padding(vertical = 10.dp),
                  contentAlignment = Alignment.Center
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                      text = "No.${seat.seatNumber}",
                      color = Color.White,
                      fontSize = 11.sp,
                      fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                      text = actionText,
                      color = if (actionText == "Lock") Color(0xFFFF5252) else Color(0xFF00E676),
                      fontSize = 9.sp,
                      fontWeight = FontWeight.Bold
                    )
                  }
                }
              }
              if (rowSeats.size < 4) {
                repeat(4 - rowSeats.size) {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
          }
        }
      }
    }
    }
  }
}

// =============================================================================
// LOWER REAL-TIME MESSAGE AREA
// =============================================================================
@Composable
private fun PartyBoardMessageArea(
  messages: List<PartyRoomChatMessage>,
  onOpenMessageInput: () -> Unit,
  onOpenSenderProfile: ((PartyRoomChatMessage) -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val scrollState = rememberScrollState()

  LaunchedEffect(messages.size, scrollState.maxValue) {
    if (messages.isNotEmpty() && scrollState.maxValue > 0) {
      scrollState.animateScrollTo(scrollState.maxValue)
    }
  }

  Box(
    modifier = modifier
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null
      ) { onOpenMessageInput() }
      .testTag("party_board_message_area"),
    contentAlignment = Alignment.BottomStart
  ) {
    if (messages.isEmpty()) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0x6609001D))
          .border(0.8.dp, Color(0x3300E5FF), RoundedCornerShape(12.dp))
          .padding(horizontal = 10.dp, vertical = 5.dp)
      ) {
        Text(
          text = "💬 Room messages appear here in real time. Tap to chat!",
          color = Color(0xAAFFFFFF),
          fontSize = 11.sp,
          fontWeight = FontWeight.Medium,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }
    } else {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        messages.forEach { msg ->
          key(msg.messageId.ifBlank { "${msg.timestamp}_${msg.content}" }) {
            val svipDeco = rememberSvipChatDecoration(msg.senderUid)
            val bubbleBorderBrush = if (svipDeco != null) {
              Brush.horizontalGradient(svipTierAccentColors(svipDeco.vipLevel))
            } else {
              Brush.horizontalGradient(listOf(Color(0x3300E5FF), Color(0x3300E5FF)))
            }
            val bubbleBg = if (svipDeco?.nameplate != null) Color(0xBB230E3D) else Color(0x880E0024)
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(bubbleBg)
                .border(0.9.dp, bubbleBorderBrush, RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
              // 1. Small circular profile avatar
              Box(
                modifier = Modifier
                  .size(20.dp)
                  .clip(CircleShape)
                  .border(1.dp, Color(0xFF00E5FF), CircleShape)
                  .clickable { onOpenSenderProfile?.invoke(msg) }
                  .testTag("party_chat_sender_avatar_${msg.senderUid}")
              ) {
                if (!msg.senderAvatarUri.isNullOrBlank()) {
                  AsyncImage(
                    model = msg.senderAvatarUri,
                    contentDescription = msg.senderName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                  )
                } else {
                  Image(
                    painter = painterResource(id = R.drawable.img_profile_max),
                    contentDescription = msg.senderName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                  )
                }
              }
              Spacer(modifier = Modifier.width(5.dp))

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
                text = msg.senderName.ifBlank { "User" },
                color = if (svipDeco != null) Color(0xFFFFE082) else Color(0xFF00E5FF),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                  .widthIn(max = 88.dp)
                  .clickable { onOpenSenderProfile?.invoke(msg) }
                  .testTag("party_chat_sender_name_${msg.senderUid}")
              )
              Spacer(modifier = Modifier.width(5.dp))

              // 3. Official Profile Level Badge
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

              // 4. Gift / Emoji / Message Text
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
                      .size(30.dp)
                      .clip(RoundedCornerShape(6.dp))
                      .testTag("party_chat_gift_${msg.messageId}")
                  )
                } else {
                  AsyncImage(
                    model = giftModel,
                    contentDescription = "Gift",
                    modifier = Modifier
                      .size(30.dp)
                      .clip(RoundedCornerShape(6.dp))
                      .testTag("party_chat_gift_${msg.messageId}"),
                    contentScale = ContentScale.Fit
                  )
                }
              }
              if (msg.emojiThumbResId != null) {
                if (!msg.giftThumbAssetPath.isNullOrBlank()) {
                  Spacer(modifier = Modifier.width(4.dp))
                }
                AnimatedPartyEmoji(
                  emojiId = msg.emojiId.orEmpty(),
                  fallbackThumbResId = msg.emojiThumbResId,
                  contentDescription = msg.emojiId ?: "Emoji",
                  modifier = Modifier
                    .size(28.dp)
                    .testTag("party_chat_emoji_${msg.emojiId ?: "item"}"),
                  contentScale = ContentScale.Fit
                )
              }
              val showChatText = msg.content.isNotBlank() &&
                !(!msg.giftThumbAssetPath.isNullOrBlank() && msg.content.startsWith("Sent "))
              if (showChatText) {
                if (msg.emojiThumbResId != null || !msg.giftThumbAssetPath.isNullOrBlank()) {
                  Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                  text = msg.content,
                  color = Color.White,
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Medium,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.testTag("party_chat_message_content")
                )
              }
            }
          }
        }
      }
    }
  }
}

// =============================================================================
// REAL CHAT DIALOG (Message)
// =============================================================================
@Composable
private fun PartyChatDialog(
  messages: List<PartyRoomChatMessage>,
  onDismiss: () -> Unit,
  onOpenSenderProfile: ((PartyRoomChatMessage) -> Unit)? = null,
  onSendMessage: (String) -> Unit
) {
  var inputText by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    CenteredModalDialogContainer(onDismiss = onDismiss) {
      Box(
        modifier = Modifier
          .fillMaxWidth(0.92f)
          .heightIn(min = 260.dp, max = 420.dp)
          .clip(RoundedCornerShape(24.dp))
          .background(
            Brush.verticalGradient(listOf(Color(0xFF140026), Color(0xFF0A0014)))
          )
          .border(
            1.5.dp,
            Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFE040FB))),
            RoundedCornerShape(24.dp)
          )
          .padding(14.dp)
      ) {
      Column(modifier = Modifier.fillMaxSize()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(text = "💬 Room Chat", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
          IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
            Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Messages list
        LazyColumn(
          state = listState,
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          if (messages.isEmpty()) {
            item {
              Text(
                text = "No messages yet. Say hello to everyone!",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 16.dp)
              )
            }
          }
          items(messages) { msg ->
            Row(verticalAlignment = Alignment.Top) {
              Box(
                modifier = Modifier
                  .size(24.dp)
                  .clip(CircleShape)
                  .border(1.dp, Color(0xFF00E5FF), CircleShape)
                  .clickable { onOpenSenderProfile?.invoke(msg) }
              ) {
                if (msg.senderAvatarUri != null) {
                  AsyncImage(
                    model = msg.senderAvatarUri,
                    contentDescription = msg.senderName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                  )
                } else {
                  Image(
                    painter = painterResource(id = R.drawable.img_profile_max),
                    contentDescription = msg.senderName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                  )
                }
              }

              Spacer(modifier = Modifier.width(6.dp))

              val dialogSvipDeco = rememberSvipChatDecoration(msg.senderUid)
              Column {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.clickable { onOpenSenderProfile?.invoke(msg) }
                ) {
                  dialogSvipDeco?.crest?.primaryAssetPath?.let { crestPath ->
                    AssetWebpImage(
                      assetPath = crestPath,
                      contentDescription = dialogSvipDeco.crest.name,
                      modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape),
                      contentScale = ContentScale.Fit
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                  }
                  Text(
                    text = msg.senderName.ifBlank { "User" },
                    color = if (dialogSvipDeco != null) Color(0xFFFFE082) else Color(0xFF80D8FF),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                  )
                  Spacer(modifier = Modifier.width(5.dp))
                  ProfileLevelBadge(
                    level = msg.senderLevel.coerceAtLeast(1),
                    height = 14.dp
                  )
                  if (dialogSvipDeco != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                      text = "SVIP${dialogSvipDeco.vipLevel}",
                      color = Color(0xFFFFD700),
                      fontSize = 9.sp,
                      fontWeight = FontWeight.Black
                    )
                  }
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x33FFFFFF))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                  ) {
                    if (!msg.giftThumbAssetPath.isNullOrBlank()) {
                      val giftModel = if (
                        msg.giftThumbAssetPath.startsWith("gifts/") ||
                        msg.giftThumbAssetPath.startsWith("svip/")
                      ) {
                        "file:///android_asset/${msg.giftThumbAssetPath}"
                      } else {
                        msg.giftThumbAssetPath
                      }
                      AsyncImage(
                        model = giftModel,
                        contentDescription = "Gift",
                        modifier = Modifier
                          .size(32.dp)
                          .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Fit
                      )
                    }
                    if (msg.emojiThumbResId != null) {
                      Image(
                        painter = painterResource(id = msg.emojiThumbResId),
                        contentDescription = msg.emojiId ?: "Emoji",
                        modifier = Modifier
                          .size(34.dp)
                          .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                      )
                    }
                    val showDialogText = msg.content.isNotBlank() &&
                      !(!msg.giftThumbAssetPath.isNullOrBlank() && msg.content.startsWith("Sent "))
                    if (showDialogText) {
                      Text(text = msg.content, color = Color.White, fontSize = 11.sp)
                    }
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Input Field
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(40.dp)
              .clip(RoundedCornerShape(20.dp))
              .background(Color(0x33FFFFFF))
              .border(1.dp, Color(0x6600E5FF), RoundedCornerShape(20.dp))
              .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart
          ) {
            BasicTextField(
              value = inputText,
              onValueChange = { inputText = it },
              textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
              cursorBrush = SolidColor(Color(0xFF00E5FF)),
              modifier = Modifier.fillMaxWidth(),
              decorationBox = { inner ->
                if (inputText.isEmpty()) {
                  Text("Say something...", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                }
                inner()
              }
            )
          }

          Spacer(modifier = Modifier.width(6.dp))

          IconButton(
            onClick = {
              if (inputText.isNotBlank()) {
                onSendMessage(inputText.trim())
                inputText = ""
              }
            },
            modifier = Modifier
              .size(40.dp)
              .clip(CircleShape)
              .background(Color(0xFF00E5FF))
          ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.Black, modifier = Modifier.size(18.dp))
          }
        }
      }
    }
    }
  }
}


// PartyGameDialog moved to PartyGamesSheet.kt (3-column icon-only grid + live balance sync + URL/Native games)

// =============================================================================
// RIGHT-SIDE FLOATING GAMES BUTTON & COMPACT PARTY EVENT BOX
// =============================================================================
@Composable
internal fun FloatingPartyGamesButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(if (isPressed) 0.90f else 1f, label = "games_press_scale")

  val infiniteTransition = rememberInfiniteTransition(label = "games_glow")
  val glowAlpha by infiniteTransition.animateFloat(
    initialValue = 0.65f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(900, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse
    ),
    label = "games_glow_alpha"
  )

  Box(
    modifier = modifier
      .scale(scale)
      .size(50.dp)
      .shadow(
        elevation = 10.dp,
        shape = RoundedCornerShape(16.dp),
        ambientColor = Color(0x6000E5FF),
        spotColor = Color(0xFF00E5FF)
      )
      .clip(RoundedCornerShape(16.dp))
      .drawBehind {
        // Specular inner sheen line on top edge
        drawLine(
          brush = Brush.horizontalGradient(
            listOf(
              Color.Transparent,
              Color.White.copy(alpha = 0.65f),
              Color.Transparent
            )
          ),
          start = Offset(x = size.width * 0.15f, y = 1.dp.toPx()),
          end = Offset(x = size.width * 0.85f, y = 1.dp.toPx()),
          strokeWidth = 1.5.dp.toPx()
        )
      }
      .background(
        Brush.verticalGradient(
          listOf(Color(0xFF0A2244), Color(0xFF041124), Color(0xFF06031A))
        )
      )
      .border(
        width = 1.5.dp,
        brush = Brush.verticalGradient(
          listOf(
            Color(0xFF00E5FF).copy(alpha = glowAlpha),
            Color(0xFF00B0FF).copy(alpha = glowAlpha * 0.6f)
          )
        ),
        shape = RoundedCornerShape(16.dp)
      )
      .clickable(
        interactionSource = interactionSource,
        indication = null
      ) { onClick() }
      .testTag("floating_games_button"),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = Icons.Filled.SportsEsports,
      contentDescription = "Games",
      tint = Color.White,
      modifier = Modifier.size(26.dp)
    )
  }
}

internal val PARTY_EVENT_SLIDES = listOf(
  PartyEventSlide(
    eventId = PartyEventId.OFFICIAL_HELPLINE,
    badgeEmoji = "🎧",
    title = "OFFICIAL HELPLINE",
    heading = "OFFICIAL HELPLINE",
    subtitle = "Get Support Anytime",
    gradientColors = listOf(Color(0xFF004D61), Color(0xFF00838F), Color(0xFF0A192F)),
    accentColor = Color(0xFF00E5FF)
  ),
  PartyEventSlide(
    eventId = PartyEventId.MEGA_MANAGER_RECRUITMENT,
    badgeEmoji = "🌐",
    title = "PRIYA LIVE",
    heading = "GLOBAL MEGA MANAGER RECRUITMENT",
    subtitle = "Recruiting Mega Managers Across All Countries",
    gradientColors = listOf(Color(0xFF4A148C), Color(0xFF880E4F), Color(0xFF1A0033)),
    accentColor = Color(0xFFFFD54F)
  )
)

@Composable
private fun FloatingPartyEventBox(
  onClick: (PartyEventSlide) -> Unit,
  modifier: Modifier = Modifier
) {
  var currentSlideIndex by remember { mutableIntStateOf(0) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(3000L)
      currentSlideIndex = (currentSlideIndex + 1) % PARTY_EVENT_SLIDES.size
    }
  }

  val slide = PARTY_EVENT_SLIDES[currentSlideIndex]

  Box(
    modifier = modifier
      .size(width = 64.dp, height = 60.dp)
      .shadow(9.dp, RoundedCornerShape(14.dp), spotColor = slide.accentColor)
      .clip(RoundedCornerShape(14.dp))
      .background(Brush.linearGradient(slide.gradientColors))
      .border(
        width = 1.6.dp,
        brush = Brush.horizontalGradient(listOf(slide.accentColor, Color.White.copy(alpha = 0.75f))),
        shape = RoundedCornerShape(14.dp)
      )
      .clickable { onClick(slide) }
      .padding(horizontal = 5.dp, vertical = 4.dp)
      .testTag("floating_event_box"),
    contentAlignment = Alignment.Center
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
      modifier = Modifier.fillMaxSize()
    ) {
      AnimatedContent(
        targetState = slide,
        transitionSpec = {
          fadeIn(animationSpec = tween(260)) togetherWith fadeOut(animationSpec = tween(260))
        },
        label = "event_box_slide_transition",
        modifier = Modifier.weight(1f)
      ) { currentSlide ->
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
          modifier = Modifier.fillMaxSize()
        ) {
          Text(
            text = currentSlide.title,
            color = Color.White,
            fontSize = 7.5.sp,
            lineHeight = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
          Spacer(modifier = Modifier.height(1.5.dp))
          Text(
            text = if (currentSlide.eventId == PartyEventId.MEGA_MANAGER_RECRUITMENT) {
              currentSlide.heading
            } else {
              currentSlide.subtitle
            },
            color = currentSlide.accentColor,
            fontSize = 6.5.sp,
            lineHeight = 7.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
          )
        }
      }

      // 2-event rotation indicator dots
      Row(
        horizontalArrangement = Arrangement.spacedBy(3.5.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        PARTY_EVENT_SLIDES.forEachIndexed { idx, _ ->
          Box(
            modifier = Modifier
              .size(if (idx == currentSlideIndex) 5.dp else 3.5.dp)
              .clip(CircleShape)
              .background(
                if (idx == currentSlideIndex) slide.accentColor else Color.White.copy(alpha = 0.4f)
              )
          )
        }
      }
    }
  }
}

@Composable
private fun PartyEventFullScreenDialog(
  eventSlide: PartyEventSlide,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val adminPrefs = remember(context) {
    context.getSharedPreferences("admin_event_config", Context.MODE_PRIVATE)
  }
  val helplineSupportDetails = remember(adminPrefs) {
    adminPrefs.getString("official_helpline_contact", null)?.trim()?.takeIf { it.isNotEmpty() }
  }
  val recruitmentDestination = remember(adminPrefs) {
    adminPrefs.getString("mega_manager_recruitment_destination", null)?.trim()?.takeIf { it.isNotEmpty() }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false
    )
  ) {
    ConfigureFullScreenDialogWindow()
    BackHandler { onDismiss() }

    val topSafePadding = rememberResponsiveTopBarPadding(extraTopSpacing = 8.dp)
    val bottomSafePadding = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 16.dp)

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF140028), Color(0xFF090016), Color(0xFF05000E))
          )
        )
        .padding(top = topSafePadding, bottom = bottomSafePadding, start = 18.dp, end = 18.dp)
        .testTag(
          if (eventSlide.eventId == PartyEventId.OFFICIAL_HELPLINE) {
            "official_helpline_fullscreen_page"
          } else {
            "mega_manager_recruitment_fullscreen_page"
          }
        )
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Top Header Bar
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = eventSlide.title,
            color = eventSlide.accentColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
          )
          IconButton(
            onClick = onDismiss,
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(Color(0x22FFFFFF))
              .testTag("close_event_fullscreen_page")
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Close",
              tint = Color.White,
              modifier = Modifier.size(18.dp)
            )
          }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (eventSlide.eventId == PartyEventId.OFFICIAL_HELPLINE) {
          // EVENT A — OFFICIAL HELPLINE FULL-SCREEN PAGE
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(24.dp))
              .background(Brush.verticalGradient(eventSlide.gradientColors))
              .border(1.5.dp, eventSlide.accentColor.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
              .padding(24.dp)
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "OFFICIAL HELPLINE",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Get Support Anytime",
                color = eventSlide.accentColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
              )
              Spacer(modifier = Modifier.height(20.dp))
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(Color(0x55000000))
                  .border(1.dp, Color(0x4400E5FF), RoundedCornerShape(16.dp))
                  .padding(18.dp),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = helplineSupportDetails ?: "Contact details not available.",
                  color = Color.White,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Medium,
                  textAlign = TextAlign.Center
                )
              }
            }
          }
        } else {
          // EVENT B — PRIYA LIVE GLOBAL MEGA MANAGER RECRUITMENT FULL-SCREEN PAGE
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(24.dp))
              .background(Brush.verticalGradient(eventSlide.gradientColors))
              .border(1.5.dp, eventSlide.accentColor.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
              .padding(24.dp)
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
              Text(
                text = "PRIYA LIVE",
                color = eventSlide.accentColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                textAlign = TextAlign.Center
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "GLOBAL MEGA MANAGER RECRUITMENT",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
              )
              Spacer(modifier = Modifier.height(8.dp))
              Text(
                text = "Recruiting Mega Managers Across All Countries",
                color = Color(0xFFE0F7FA),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
              )
              Spacer(modifier = Modifier.height(18.dp))
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .background(Color(0x55000000))
                  .border(1.dp, Color(0x44FFD54F), RoundedCornerShape(16.dp))
                  .padding(18.dp)
              ) {
                Text(
                  text = "Recruitment is open across Asian countries and other eligible countries worldwide. " +
                    "Qualified agency leaders and regional community builders can partner with Priya Live as Mega Managers.",
                  color = Color.White.copy(alpha = 0.92f),
                  fontSize = 13.sp,
                  lineHeight = 19.sp,
                  textAlign = TextAlign.Center
                )
              }

              if (recruitmentDestination != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                  onClick = {
                    Toast.makeText(context, recruitmentDestination, Toast.LENGTH_SHORT).show()
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = eventSlide.accentColor),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth()
                ) {
                  Text(
                    text = "Apply / Contact",
                    color = Color.Black,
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
}

// =============================================================================
// PARTY ROOM EMOJI SYSTEM (20 User-Provided Video Emojis, 4/Row, No Labels)
// =============================================================================
data class PartyVideoEmojiItem(
  val id: String,
  val thumbResId: Int,
  val customImageUri: String = "",
  val customIsSvga: Boolean = false
)

internal val PARTY_VIDEO_EMOJIS = listOf(
  PartyVideoEmojiItem("emoji_01", com.erlive.app.R.drawable.thumb_party_emoji_01),
  PartyVideoEmojiItem("emoji_02", com.erlive.app.R.drawable.thumb_party_emoji_02),
  PartyVideoEmojiItem("emoji_03", com.erlive.app.R.drawable.thumb_party_emoji_03),
  PartyVideoEmojiItem("emoji_04", com.erlive.app.R.drawable.thumb_party_emoji_04),
  PartyVideoEmojiItem("emoji_05", com.erlive.app.R.drawable.thumb_party_emoji_05),
  PartyVideoEmojiItem("emoji_06", com.erlive.app.R.drawable.thumb_party_emoji_06),
  PartyVideoEmojiItem("emoji_07", com.erlive.app.R.drawable.thumb_party_emoji_07),
  PartyVideoEmojiItem("emoji_08", com.erlive.app.R.drawable.thumb_party_emoji_08),
  PartyVideoEmojiItem("emoji_09", com.erlive.app.R.drawable.thumb_party_emoji_09),
  PartyVideoEmojiItem("emoji_10", com.erlive.app.R.drawable.thumb_party_emoji_10),
  PartyVideoEmojiItem("emoji_11", com.erlive.app.R.drawable.thumb_party_emoji_11),
  PartyVideoEmojiItem("emoji_12", com.erlive.app.R.drawable.thumb_party_emoji_12),
  PartyVideoEmojiItem("emoji_13", com.erlive.app.R.drawable.thumb_party_emoji_13),
  PartyVideoEmojiItem("emoji_14", com.erlive.app.R.drawable.thumb_party_emoji_14),
  PartyVideoEmojiItem("emoji_15", com.erlive.app.R.drawable.thumb_party_emoji_15),
  PartyVideoEmojiItem("emoji_16", com.erlive.app.R.drawable.thumb_party_emoji_16),
  PartyVideoEmojiItem("emoji_17", com.erlive.app.R.drawable.thumb_party_emoji_17),
  PartyVideoEmojiItem("emoji_18", com.erlive.app.R.drawable.thumb_party_emoji_18),
  PartyVideoEmojiItem("emoji_19", com.erlive.app.R.drawable.thumb_party_emoji_19),
  PartyVideoEmojiItem("emoji_20", com.erlive.app.R.drawable.thumb_party_emoji_20)
)

private enum class PartyEmojiCategoryTab(val label: String, val iconResId: Int) {
  ALL("All", com.erlive.app.R.drawable.ic_emoji_tab_all),
  LOVE("Love", com.erlive.app.R.drawable.ic_emoji_tab_love),
  FUN("Fun", com.erlive.app.R.drawable.ic_emoji_tab_fun),
  CP("CP", com.erlive.app.R.drawable.ic_emoji_tab_cp),
  SVIP("SVIP", com.erlive.app.R.drawable.ic_emoji_tab_svip)
}

@Composable
private fun PartyEmojiReactionSheet(
  isSeated: Boolean,
  activeSeatNumber: Int?,
  onSelectEmoji: (PartyVideoEmojiItem) -> Unit,
  onSendMessageWithEmoji: (String) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier
) {
  var messageDraft by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(PartyEmojiCategoryTab.ALL) }

  val context = LocalContext.current
  val customReactions by com.example.ui.storage.DynamicReactionStorage.reactionsFlow.collectAsState()
  LaunchedEffect(Unit) {
    com.example.ui.storage.DynamicReactionStorage.getReactions(context)
  }

  val filteredEmojis = remember(selectedCategory, customReactions) {
    val matchingCustom = customReactions.filter { rx ->
      selectedCategory == PartyEmojiCategoryTab.ALL ||
        rx.category.equals("All", ignoreCase = true) ||
        rx.category.equals(selectedCategory.label, ignoreCase = true)
    }.map { rx ->
      PartyVideoEmojiItem(
        id = rx.id,
        thumbResId = com.erlive.app.R.drawable.thumb_party_emoji_01,
        customImageUri = rx.imageUri,
        customIsSvga = rx.isSvga
      )
    }
    when (selectedCategory) {
      PartyEmojiCategoryTab.ALL -> PARTY_VIDEO_EMOJIS + matchingCustom
      PartyEmojiCategoryTab.LOVE,
      PartyEmojiCategoryTab.FUN,
      PartyEmojiCategoryTab.CP,
      PartyEmojiCategoryTab.SVIP -> matchingCustom
    }
  }

  val openAnim = remember { Animatable(0f) }
  LaunchedEffect(Unit) {
    openAnim.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
    )
  }
  val sheetAlpha = 0.88f + 0.12f * openAnim.value
  val sheetOffsetY = (1f - openAnim.value) * 240f
  val panelShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 0.dp, bottomEnd = 0.dp)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 390.dp, max = 490.dp)
      .fillMaxHeight(0.54f)
      .graphicsLayer {
        alpha = sheetAlpha
        translationY = sheetOffsetY
      }
      .clip(panelShape)
      .background(Color(0xFF010121))
      .pointerInput(Unit) {
        detectTapGestures { /* Consume taps inside sheet without merging child semantics */ }
      }
      .testTag("party_emoji_panel")
  ) {
    // Exact user-provided neon emoji panel outer frame (zero AI regeneration)
    Image(
      painter = painterResource(id = com.erlive.app.R.drawable.bg_emoji_panel_frame),
      contentDescription = null,
      contentScale = ContentScale.FillBounds,
      modifier = Modifier.matchParentSize()
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .navigationBarsPadding()
        .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 10.dp)
    ) {
      // Top Category Pill Row from User Panel (All, Love, Fun, CP, SVIP)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("party_emoji_category_row"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        PartyEmojiCategoryTab.entries.forEach { tab ->
          val isSelected = selectedCategory == tab
          val tabInteraction = remember { MutableInteractionSource() }
          val isTabPressed by tabInteraction.collectIsPressedAsState()
          val tabScale by animateFloatAsState(
            targetValue = if (isTabPressed) 0.93f else 1f,
            label = "emoji_tab_press_scale"
          )
          Box(
            modifier = Modifier
              .weight(1f)
              .height(38.dp)
              .graphicsLayer {
                scaleX = tabScale
                scaleY = tabScale
              }
              .clip(RoundedCornerShape(999.dp))
              .clickable(
                interactionSource = tabInteraction,
                indication = null
              ) { selectedCategory = tab }
              .testTag("party_emoji_tab_${tab.name.lowercase(java.util.Locale.US)}"),
            contentAlignment = Alignment.Center
          ) {
            Image(
              painter = painterResource(
                id = if (isSelected) com.erlive.app.R.drawable.bg_emoji_tab_active
                else com.erlive.app.R.drawable.bg_emoji_tab_inactive
              ),
              contentDescription = null,
              contentScale = ContentScale.FillBounds,
              modifier = Modifier.matchParentSize()
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
              modifier = Modifier.padding(horizontal = 4.dp)
            ) {
              Image(
                painter = painterResource(id = tab.iconResId),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(18.dp)
              )
              Text(
                text = tab.label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(6.dp))

      // 4-Column Vertically Scrollable Neon Card Grid using exact sliced card artwork + existing emojis
      LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(top = 2.dp, bottom = 8.dp),
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .testTag("party_emoji_scroll_grid")
      ) {
        itemsIndexed(filteredEmojis, key = { _, item -> item.id }) { index, item ->
          val isPurpleCard = ((index / 4) + (index % 4)) % 2 == 0
          val cardInteraction = remember { MutableInteractionSource() }
          val isCardPressed by cardInteraction.collectIsPressedAsState()
          val cardScale by animateFloatAsState(
            targetValue = if (isCardPressed) 0.91f else 1f,
            label = "emoji_card_press_scale"
          )
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(1.13f)
              .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
              }
              .clip(RoundedCornerShape(18.dp))
              .clickable(
                interactionSource = cardInteraction,
                indication = null
              ) { onSelectEmoji(item) }
              .testTag("party_emoji_item_${item.id}")
          ) {
            Image(
              painter = painterResource(
                id = if (isPurpleCard) com.erlive.app.R.drawable.bg_emoji_card_purple
                else com.erlive.app.R.drawable.bg_emoji_card_blue
              ),
              contentDescription = null,
              contentScale = ContentScale.FillBounds,
              modifier = Modifier.matchParentSize()
            )
            if (item.customImageUri.isNotBlank()) {
              if (item.customIsSvga || SvgaCodec.isSvgaMediaSource(item.customImageUri)) {
                SvgaAnimationPlayer(
                  source = item.customImageUri,
                  contentDescription = item.id,
                  contentScale = ContentScale.Fit,
                  modifier = Modifier.fillMaxSize(0.76f)
                )
              } else {
                coil.compose.AsyncImage(
                  model = LocalImageStorage.resolveImageModel(
                    context = context,
                    candidateUri = item.customImageUri,
                    defaultFallbackRes = item.thumbResId
                  ),
                  contentDescription = item.id,
                  contentScale = ContentScale.Fit,
                  modifier = Modifier.fillMaxSize(0.76f)
                )
              }
            } else {
              AnimatedPartyEmoji(
                emojiId = item.id,
                fallbackThumbResId = item.thumbResId,
                contentDescription = item.id,
                modifier = Modifier.fillMaxSize(0.72f),
                contentScale = ContentScale.Fit
              )
            }
          }
        }
      }

      // When NOT seated: Integrated bottom message input bar aligned with the room's message area
      if (!isSeated) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("party_emoji_message_input_row"),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(34.dp)
              .clip(RoundedCornerShape(17.dp))
              .background(Color(0xCC0B0830))
              .border(1.dp, Color(0x8800E5FF), RoundedCornerShape(17.dp))
              .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart
          ) {
            BasicTextField(
              value = messageDraft,
              onValueChange = { messageDraft = it },
              textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
              cursorBrush = SolidColor(Color(0xFF00E5FF)),
              modifier = Modifier.fillMaxWidth(),
              decorationBox = { inner ->
                if (messageDraft.isEmpty()) {
                  Text(
                    text = "Tap an emoji above or type a message...",
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp
                  )
                }
                inner()
              }
            )
          }

          Spacer(modifier = Modifier.width(8.dp))

          val sendInteraction = remember { MutableInteractionSource() }
          val isSendPressed by sendInteraction.collectIsPressedAsState()
          val sendScale by animateFloatAsState(
            targetValue = if (isSendPressed) 0.88f else 1f,
            label = "emoji_send_press_scale"
          )
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(34.dp)
              .graphicsLayer {
                scaleX = sendScale
                scaleY = sendScale
              }
              .clip(CircleShape)
              .background(Color(0xFF00E5FF))
              .clickable(
                interactionSource = sendInteraction,
                indication = null
              ) {
                if (messageDraft.isNotBlank()) {
                  onSendMessageWithEmoji(messageDraft)
                  messageDraft = ""
                }
              }
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = "Send Message",
              tint = Color.Black,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      }
    }
  }
}

private const val PARTY_EMOJI_CACHE_VERSION = "v20_"
private val partyEmojiFramesCache = ConcurrentHashMap<String, List<ImageBitmap>>()

internal fun clearPartyEmojiFramesCache() {
  partyEmojiFramesCache.clear()
}

private suspend fun loadPartyEmojiFrames(
  context: Context,
  emojiId: String
): List<ImageBitmap> {
  if (emojiId.isBlank()) return emptyList()
  val cacheKey = "$PARTY_EMOJI_CACHE_VERSION$emojiId"
  partyEmojiFramesCache[cacheKey]?.let { cached ->
    if (cached.isNotEmpty()) return cached
  }
  return withContext(Dispatchers.IO) {
    val decoded = mutableListOf<ImageBitmap>()
    try {
      val assetDir = "party_emojis/$emojiId"
      val files = context.assets.list(assetDir)
        ?.filter { it.endsWith(".webp", ignoreCase = true) }
        ?.sorted()
        ?: emptyList()
      for (fileName in files) {
        try {
          context.assets.open("$assetDir/$fileName").use { stream ->
            BitmapFactory.decodeStream(stream)?.let { bmp ->
              decoded.add(bmp.asImageBitmap())
            }
          }
        } catch (_: Throwable) {}
      }
      if (decoded.isNotEmpty()) {
        partyEmojiFramesCache[cacheKey] = decoded
      }
    } catch (_: Throwable) {}
    decoded
  }
}

@Composable
private fun AnimatedPartyEmoji(
  emojiId: String,
  fallbackThumbResId: Int,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Fit
) {
  val context = LocalContext.current
  val isRobolectric = remember {
    Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
  }
  val cacheKey = "$PARTY_EMOJI_CACHE_VERSION$emojiId"
  var frames by remember(emojiId, isRobolectric) {
    mutableStateOf(
      if (isRobolectric || emojiId.isBlank()) emptyList()
      else partyEmojiFramesCache[cacheKey].orEmpty()
    )
  }
  var frameIndex by remember(emojiId) { mutableIntStateOf(0) }

  LaunchedEffect(emojiId, isRobolectric) {
    if (!isRobolectric && emojiId.isNotBlank() && frames.isEmpty()) {
      val loaded = loadPartyEmojiFrames(context, emojiId)
      if (loaded.isNotEmpty()) {
        frames = loaded
      }
    }
  }

  LaunchedEffect(emojiId, frames) {
    if (frames.size > 1) {
      frameIndex = 0
      while (true) {
        delay(90L)
        frameIndex = (frameIndex + 1) % frames.size
      }
    }
  }

  val activeBitmap = frames.getOrNull(frameIndex)
  if (activeBitmap != null) {
    Image(
      bitmap = activeBitmap,
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = contentScale
    )
  } else {
    Image(
      painter = painterResource(id = fallbackThumbResId),
      contentDescription = contentDescription,
      modifier = modifier,
      contentScale = contentScale
    )
  }
}

@Composable
private fun SeatEmojiReactionOverlay(
  reaction: ActiveSeatEmojiReaction,
  seatNumber: Int,
  coverSize: Dp
) {
  Box(
    modifier = Modifier
      .size(coverSize)
      .zIndex(3f)
      .clip(CircleShape)
      .semantics(mergeDescendants = true) {}
      .testTag("seat_emoji_reaction_overlay_$seatNumber"),
    contentAlignment = Alignment.Center
  ) {
    AnimatedPartyEmoji(
      emojiId = reaction.emojiId,
      fallbackThumbResId = reaction.thumbResId,
      contentDescription = reaction.emojiId,
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Crop
    )
  }
}
