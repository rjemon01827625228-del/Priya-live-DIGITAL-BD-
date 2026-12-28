package com.example.ui.components

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.delay

enum class LiveDockSheetType {
  NONE,
  COMPACT_CHAT,
  GIFT_PANEL,
  EXPRESSIONS,
  TOOLS,
  FILTER,
  MUSIC,
  ROOM_INFO,
  INBOX,
  BEANS_BAG,
  GIFT_RECORD,
  ROOM_SKIN,
  SHARE,
  EFFECT
}

data class LiveRoomEffectSettings(
  val giftEffect: Boolean = true,
  val giftSound: Boolean = true,
  val entranceEffect: Boolean = true,
  val entranceSound: Boolean = true
)

object LiveRoomEffectPrefs {
  private const val PREFS_NAME = "live_room_effect_prefs_v1"
  private const val KEY_GIFT_EFFECT = "gift_effect"
  private const val KEY_GIFT_SOUND = "gift_sound"
  private const val KEY_ENTRANCE_EFFECT = "entrance_effect"
  private const val KEY_ENTRANCE_SOUND = "entrance_sound"
  private const val KEY_ROOM_NOTICE_PREFIX = "room_notice_"
  private const val KEY_ROOM_SKIN_PREFIX = "live_room_skin_"

  fun loadEffects(context: Context): LiveRoomEffectSettings {
    val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return LiveRoomEffectSettings(
      giftEffect = p.getBoolean(KEY_GIFT_EFFECT, true),
      giftSound = p.getBoolean(KEY_GIFT_SOUND, true),
      entranceEffect = p.getBoolean(KEY_ENTRANCE_EFFECT, true),
      entranceSound = p.getBoolean(KEY_ENTRANCE_SOUND, true)
    )
  }

  fun saveEffects(context: Context, settings: LiveRoomEffectSettings) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
      .putBoolean(KEY_GIFT_EFFECT, settings.giftEffect)
      .putBoolean(KEY_GIFT_SOUND, settings.giftSound)
      .putBoolean(KEY_ENTRANCE_EFFECT, settings.entranceEffect)
      .putBoolean(KEY_ENTRANCE_SOUND, settings.entranceSound)
      .apply()
  }

  fun getRoomNotice(context: Context, roomId: String, defaultNotice: String = "Welcome!"): String {
    if (roomId.isBlank()) return defaultNotice
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_ROOM_NOTICE_PREFIX + roomId, defaultNotice)
      .orEmpty()
      .ifBlank { defaultNotice }
  }

  fun saveRoomNotice(context: Context, roomId: String, notice: String) {
    if (roomId.isBlank()) return
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
      .putString(KEY_ROOM_NOTICE_PREFIX + roomId, notice.trim().ifBlank { "Welcome!" })
      .apply()
  }

  fun getRoomSkinId(context: Context, roomId: String): String {
    if (roomId.isBlank()) return ""
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_ROOM_SKIN_PREFIX + roomId, "")
      .orEmpty()
  }

  fun saveRoomSkinId(context: Context, roomId: String, skinId: String) {
    if (roomId.isBlank()) return
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
      .putString(KEY_ROOM_SKIN_PREFIX + roomId, skinId)
      .apply()
  }
}

private data class FloatingDockReaction(
  val id: Long,
  val emoji: String,
  val xOffsetDp: Int
)

private data class OrbPalette(
  val coreDark: Color,
  val coreMid: Color,
  val neonOuter: Color,
  val neonInner: Color,
  val glowColor: Color
)

private val ChatOrbPalette = OrbPalette(
  coreDark = Color(0xFF230347),
  coreMid = Color(0xFF690EC7),
  neonOuter = Color(0xFFB517FF),
  neonInner = Color(0xFFEA8CFF),
  glowColor = Color(0x80B517FF)
)

private val CallOrbPalette = OrbPalette(
  coreDark = Color(0xFF021642),
  coreMid = Color(0xFF064EC4),
  neonOuter = Color(0xFF00A8FF),
  neonInner = Color(0xFF6EE4FF),
  glowColor = Color(0x8000A8FF)
)

private val MicOrbPalette = OrbPalette(
  coreDark = Color(0xFF1F0245),
  coreMid = Color(0xFF5B0BC4),
  neonOuter = Color(0xFFA61AFF),
  neonInner = Color(0xFFE285FF),
  glowColor = Color(0x85A61AFF)
)

private val GiftOrbPalette = OrbPalette(
  coreDark = Color(0xFF420221),
  coreMid = Color(0xFFA80756),
  neonOuter = Color(0xFFFF1783),
  neonInner = Color(0xFFFF87C8),
  glowColor = Color(0x80FF1783)
)

private val SettingsOrbPalette = OrbPalette(
  coreDark = Color(0xFF021C47),
  coreMid = Color(0xFF0656B5),
  neonOuter = Color(0xFF00AEFF),
  neonInner = Color(0xFF75E8FF),
  glowColor = Color(0x8000AEFF)
)

/**
 * 1:1 Jetpack Compose implementation of `Glossy Neon Live Control Dock (2).html`:
 * - Exact 6 Glossy Neon-Rimmed 3D Glass Orb buttons centered at bottom
 * - Single Compact Floating Chat Input Bar toggled by Orb #1 or Tools -> Chat
 * - Floating expression cascade stage
 * - Mutually exclusive #1C1B22 bottom sheets: Gift Panel, Expressions, Tools (4x2),
 *   Room Info/Notice, Inbox, Beans bag, Gift Record, Room Skin, Share, Effect.
 */
@Composable
fun LiveRoomOrbDockHost(
  roomId: String,
  roomTitle: String,
  roomTag: String,
  roomNotice: String,
  hostUserId: String,
  hostName: String,
  activeUserId: String,
  activeUsername: String,
  isOwner: Boolean,
  isInCall: Boolean = false,
  isCallAudioConnected: Boolean,
  incomingCallBadgeCount: Int,
  isMicMuted: Boolean,
  allowComments: Boolean,
  allowGifts: Boolean,
  userDiamonds: Long,
  userBeans: Long,
  userGiftingExp: Long,
  realRecipients: List<RealGiftRecipient>,
  inboxNotices: List<LiveChatMessageItem>,
  activeRoomSkinId: String,
  effectSettings: LiveRoomEffectSettings,
  activeSheet: LiveDockSheetType,
  preselectedRecipientId: String?,
  onActiveSheetChange: (LiveDockSheetType) -> Unit,
  onSendMessage: (String) -> Unit,
  onCallOrbClick: () -> Unit,
  onMicOrbClick: () -> Unit,
  onTriggerExpression: (String) -> Unit,
  onSendGift: (recipient: RealGiftRecipient, gift: RealBoardGift, quantity: Int, totalCost: Long) -> Unit,
  onOpenRecharge: () -> Unit,
  onSaveRoomInfo: (newTitle: String, newNotice: String) -> Unit,
  onSendBeansBag: (beansAmount: Long, qty: Int, extraDuration: Boolean, crossRoomBroadcast: Boolean) -> Unit,
  onSelectRoomSkin: (skinId: String) -> Unit,
  onUpdateEffectSettings: (LiveRoomEffectSettings) -> Unit,
  isBeautyEnabled: Boolean = false,
  beautyIntensity: Float = 0.55f,
  onToggleBeauty: (Boolean) -> Unit = {},
  onBeautyIntensityChange: (Float) -> Unit = {},
  isCameraEnabled: Boolean = true,
  isFrontCamera: Boolean = true,
  onToggleCamera: (Boolean) -> Unit = {},
  onSwitchCamera: () -> Unit = {},
  currentMusicTitle: String? = null,
  isMusicPlaying: Boolean = false,
  musicVolume: Float = 0.7f,
  onSelectMusicTrack: () -> Unit = {},
  onToggleMusicPlayPause: () -> Unit = {},
  onStopMusic: () -> Unit = {},
  onMusicVolumeChange: (Float) -> Unit = {},
  onOpenHostControls: () -> Unit = {},
  onOpenPkBattle: () -> Unit = {},
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  var chatDraft by remember { mutableStateOf("") }
  val floatingExpressions = remember { mutableStateListOf<FloatingDockReaction>() }

  fun openSheet(target: LiveDockSheetType) {
    if (activeSheet == target) {
      onActiveSheetChange(LiveDockSheetType.NONE)
    } else {
      onActiveSheetChange(target)
    }
  }

  fun closeAllOverlays() {
    onActiveSheetChange(LiveDockSheetType.NONE)
  }

  fun launchFloatingExpression(symbol: String) {
    val id = System.currentTimeMillis() + (0..999).random()
    val xShift = (-70..70).random()
    floatingExpressions.add(FloatingDockReaction(id = id, emoji = symbol, xOffsetDp = xShift))
    onTriggerExpression(symbol)
  }

  Box(modifier = modifier.fillMaxSize()) {
    // Floating Expression Reaction Stage
    floatingExpressions.forEach { reaction ->
      val progress = remember(reaction.id) { Animatable(0f) }
      LaunchedEffect(reaction.id) {
        progress.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 1700, easing = FastOutSlowInEasing)
        )
        floatingExpressions.removeAll { it.id == reaction.id }
      }
      val p = progress.value
      val translateY = -250f * p
      val scale = if (p < 0.2f) 0.6f + (0.45f * (p / 0.2f)) else 1.05f - (0.10f * ((p - 0.2f) / 0.8f))
      val alpha = when {
        p < 0.2f -> (p / 0.2f).coerceIn(0f, 1f)
        p < 0.72f -> 1f
        else -> (1f - ((p - 0.72f) / 0.28f)).coerceIn(0f, 1f)
      }
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 110.dp)
          .offset(x = reaction.xOffsetDp.dp, y = translateY.dp)
          .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
          }
      ) {
        Text(text = reaction.emoji, fontSize = 36.sp)
      }
    }

    // Unified Half-Screen Gift Bottom Sheet (exact same bottom sheet used in Party Room)
    if (activeSheet == LiveDockSheetType.GIFT_PANEL) {
      PartyUnifiedGiftBottomSheet(
        hostUserId = hostUserId,
        activeUserId = activeUserId,
        userDiamonds = userDiamonds,
        userGiftingExp = userGiftingExp,
        realRecipients = realRecipients,
        preselectedRecipientId = preselectedRecipientId,
        onDismiss = { closeAllOverlays() },
        onOpenRecharge = {
          closeAllOverlays()
          onOpenRecharge()
        },
        onSendGift = onSendGift
      )
    }

    // Dismiss compact chat bar cleanly on outside tap or hardware back
    if (activeSheet == LiveDockSheetType.COMPACT_CHAT) {
      BackHandler { closeAllOverlays() }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .zIndex(24f)
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { closeAllOverlays() }
          .testTag("live_compact_chat_backdrop")
      )
    }

    // Backdrop for non-gift bottom sheets
    val hasOpenNonGiftSheet = activeSheet != LiveDockSheetType.NONE &&
      activeSheet != LiveDockSheetType.COMPACT_CHAT &&
      activeSheet != LiveDockSheetType.GIFT_PANEL
    if (hasOpenNonGiftSheet) {
      BackHandler { closeAllOverlays() }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .zIndex(25f)
          .background(Color.Black.copy(alpha = 0.50f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
          ) { closeAllOverlays() }
          .testTag("live_dock_sheet_backdrop")
      )
    }

    val density = LocalDensity.current
    val imeBottomDp = with(density) { WindowInsets.ime.getBottom(this).toDp() }
    val navBottomDp = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 0.dp)
    val dockBottomPadding = maxOf(navBottomDp, imeBottomDp)

    // Bottom Dock Stack (Compact Floating Chat Bar + Glossy Neon Orbs evenly across dock width)
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .zIndex(24.5f)
        .fillMaxWidth()
        .padding(bottom = dockBottomPadding),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Single Compact Floating Chat Bar
      AnimatedVisibility(
        visible = activeSheet == LiveDockSheetType.COMPACT_CHAT,
        enter = fadeIn(tween(150)) + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut(tween(120)) + slideOutVertically(targetOffsetY = { it / 2 })
      ) {
        CompactLiveChatInputBar(
          value = chatDraft,
          onValueChange = { if (it.length <= 180) chatDraft = it },
          placeholderText = if (allowComments) "Say something..." else "Comments turned off by host",
          onSend = {
            val trimmed = chatDraft.trim()
            if (trimmed.isNotEmpty()) {
              onSendMessage(trimmed)
              chatDraft = ""
              closeAllOverlays()
            }
          },
          onClose = { closeAllOverlays() },
          modifier = Modifier
            .widthIn(max = 460.dp)
            .padding(horizontal = 12.dp)
            .padding(bottom = 10.dp)
        )
      }

      // Glossy Neon-Rimmed 3D Glass Orb Buttons evenly distributed across full dock width
      // Role-based visibility:
      // - Host (isOwner): Message, Call, Mic, Gift, Settings (5 orbs)
      // - Viewer BEFORE call acceptance (!isInCall): Message, Call, Gift (3 orbs — NO Mic, NO Settings)
      // - Viewer AFTER call acceptance (isInCall): Message, Call, Mic, Gift (4 orbs — NO Settings)
      val showMicOrb = isOwner || isInCall
      val showSettingsOrb = isOwner
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 10.dp)
          .testTag("live_orb_dock_bar"),
        contentAlignment = Alignment.Center
      ) {
        val isWide = maxWidth >= 400.dp
        val standardSize = if (isWide) 56.dp else 52.dp
        val micSize = if (isWide) 64.dp else 60.dp

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceEvenly,
          verticalAlignment = Alignment.CenterVertically
        ) {
          // 1. Chat / Message Orb (Purple)
          GlossyNeonOrbButton(
            size = standardSize,
            palette = ChatOrbPalette,
            contentDescription = "Chat",
            onClick = {
              if (!allowComments) {
                android.widget.Toast.makeText(
                  context,
                  "Comments are currently disabled by the room owner.",
                  android.widget.Toast.LENGTH_SHORT
                ).show()
              } else {
                openSheet(LiveDockSheetType.COMPACT_CHAT)
              }
            },
            modifier = Modifier.testTag("live_chat_orb_button")
          ) {
            DrawChatBubbleOrbIcon()
          }

          // 2. Call / Audio Orb (Electric Blue)
          GlossyNeonOrbButton(
            size = standardSize,
            palette = CallOrbPalette,
            contentDescription = "Audio Connection",
            isMuted = !isCallAudioConnected,
            badgeCount = if (isOwner) incomingCallBadgeCount else 0,
            onClick = {
              closeAllOverlays()
              onCallOrbClick()
            },
            modifier = Modifier.testTag("live_call_button")
          ) {
            DrawCallOrbIcon(showSlash = !isCallAudioConnected)
          }

          // 3. Microphone Orb (Host always; Viewer only AFTER call accepted)
          if (showMicOrb) {
            GlossyNeonOrbButton(
              size = micSize,
              palette = MicOrbPalette,
              contentDescription = "Microphone",
              isMuted = isMicMuted,
              iconSize = 30.dp,
              onClick = {
                closeAllOverlays()
                onMicOrbClick()
              },
              modifier = Modifier.testTag("live_mic_button")
            ) {
              DrawMicrophoneOrbIcon(isMuted = isMicMuted)
            }
          }

          // 4. Gift Orb (Hot-Pink) -> Unified Half-Screen Gift Bottom Sheet
          GlossyNeonOrbButton(
            size = standardSize,
            palette = GiftOrbPalette,
            contentDescription = "Gifts",
            onClick = {
              if (allowGifts) {
                openSheet(LiveDockSheetType.GIFT_PANEL)
              } else {
                android.widget.Toast.makeText(
                  context,
                  "Gift sending is disabled in this room.",
                  android.widget.Toast.LENGTH_SHORT
                ).show()
              }
            },
            modifier = Modifier.testTag("live_gift_button")
          ) {
            DrawGiftOrbIcon()
          }

          // 5. Settings Gear Orb (Electric Cyan) -> Host Only Tools Menu
          if (showSettingsOrb) {
            GlossyNeonOrbButton(
              size = standardSize,
              palette = SettingsOrbPalette,
              contentDescription = "Tools Menu",
              onClick = { openSheet(LiveDockSheetType.TOOLS) },
              modifier = Modifier.testTag("live_settings_button")
            ) {
              DrawGearOrbIcon()
            }
          }
        }
      }
    }

    // Flush Bottom Half-Screen Sheets (Tools, Filter, Music, Expressions, Room Info, Inbox, Beans Bag, Effect)
    AnimatedVisibility(
      visible = hasOpenNonGiftSheet,
      enter = fadeIn(tween(180)) + slideInVertically(initialOffsetY = { it }),
      exit = fadeOut(tween(130)) + slideOutVertically(targetOffsetY = { it }),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .zIndex(30f)
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 560.dp)
      ) {
        LiveDockSheetsHost(
          activeSheet = activeSheet,
          roomId = roomId,
          roomTitle = roomTitle,
          roomTag = roomTag,
          roomNotice = roomNotice,
          hostUserId = hostUserId,
          hostName = hostName,
          activeUserId = activeUserId,
          activeUsername = activeUsername,
          isOwner = isOwner,
          userDiamonds = userDiamonds,
          userBeans = userBeans,
          userGiftingExp = userGiftingExp,
          realRecipients = realRecipients,
          inboxNotices = inboxNotices,
          activeRoomSkinId = activeRoomSkinId,
          effectSettings = effectSettings,
          preselectedRecipientId = preselectedRecipientId,
          isBeautyEnabled = isBeautyEnabled,
          beautyIntensity = beautyIntensity,
          onToggleBeauty = onToggleBeauty,
          onBeautyIntensityChange = onBeautyIntensityChange,
          isCameraEnabled = isCameraEnabled,
          isFrontCamera = isFrontCamera,
          onToggleCamera = onToggleCamera,
          onSwitchCamera = onSwitchCamera,
          currentMusicTitle = currentMusicTitle,
          isMusicPlaying = isMusicPlaying,
          musicVolume = musicVolume,
          onSelectMusicTrack = onSelectMusicTrack,
          onToggleMusicPlayPause = onToggleMusicPlayPause,
          onStopMusic = onStopMusic,
          onMusicVolumeChange = onMusicVolumeChange,
          onOpenHostControls = {
            closeAllOverlays()
            onOpenHostControls()
          },
          onOpenPkBattle = {
            closeAllOverlays()
            onOpenPkBattle()
          },
          onNavigateSheet = { target ->
            if (target == LiveDockSheetType.COMPACT_CHAT && !allowComments) {
              android.widget.Toast.makeText(
                context,
                "Comments are currently disabled by the room owner.",
                android.widget.Toast.LENGTH_SHORT
              ).show()
              closeAllOverlays()
            } else {
              onActiveSheetChange(target)
            }
          },
          onClose = { closeAllOverlays() },
          onSendGift = onSendGift,
          onOpenRecharge = {
            closeAllOverlays()
            onOpenRecharge()
          },
          onTriggerExpression = { symbol ->
            launchFloatingExpression(symbol)
          },
          onSaveRoomInfo = onSaveRoomInfo,
          onSendBeansBag = onSendBeansBag,
          onSelectRoomSkin = onSelectRoomSkin,
          onUpdateEffectSettings = onUpdateEffectSettings
        )
      }
    }
  }
}

@Composable
fun CompactLiveChatInputBar(
  value: String,
  onValueChange: (String) -> Unit,
  onSend: () -> Unit,
  onClose: () -> Unit,
  placeholderText: String = "Say something...",
  modifier: Modifier = Modifier
) {
  val focusRequester = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current

  LaunchedEffect(Unit) {
    focusRequester.requestFocus()
    keyboardController?.show()
  }

  DisposableEffect(Unit) {
    onDispose {
      keyboardController?.hide()
    }
  }

  Row(
    modifier = modifier
      .fillMaxWidth()
      .heightIn(min = 44.dp)
      .shadow(16.dp, RoundedCornerShape(999.dp))
      .clip(RoundedCornerShape(999.dp))
      .background(Color(0xFF1C1B22))
      .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(999.dp))
      .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
      .testTag("live_compact_chat_bar"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      singleLine = true,
      textStyle = TextStyle(
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
      ),
      cursorBrush = SolidColor(Color(0xFF54B9F7)),
      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
      keyboardActions = KeyboardActions(onSend = { onSend() }),
      modifier = Modifier
        .weight(1f)
        .focusRequester(focusRequester)
        .testTag("live_compact_chat_input"),
      decorationBox = { inner ->
        if (value.isEmpty()) {
          Text(
            text = placeholderText,
            color = Color.White.copy(alpha = 0.48f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        inner()
      }
    )

    Box(
      modifier = Modifier
        .size(30.dp)
        .clip(CircleShape)
        .background(Color.White.copy(alpha = 0.10f))
        .clickable {
          keyboardController?.hide()
          onClose()
        }
        .testTag("live_compact_chat_close"),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "×",
        color = Color.White.copy(alpha = 0.78f),
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold
      )
    }

    Box(
      modifier = Modifier
        .defaultMinSize(minWidth = 62.dp, minHeight = 34.dp)
        .clip(RoundedCornerShape(999.dp))
        .background(
          Brush.horizontalGradient(listOf(Color(0xFFE856D9), Color(0xFF54B9F7)))
        )
        .clickable { onSend() }
        .padding(horizontal = 14.dp, vertical = 6.dp)
        .testTag("live_compact_chat_send"),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = "Send",
        color = Color.White,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
private fun GlossyNeonOrbButton(
  size: Dp,
  palette: OrbPalette,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  isMuted: Boolean = false,
  badgeCount: Int = 0,
  iconSize: Dp = 26.dp,
  iconDraw: DrawScope.() -> Unit
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.96f else 1f,
    animationSpec = tween(110),
    label = "orb_press_scale"
  )

  Box(
    modifier = modifier
      .size(size)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .semantics { this.contentDescription = contentDescription }
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        role = Role.Button,
        onClick = onClick
      ),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val radius = this.size.minDimension / 2f
      val center = Offset(this.size.width / 2f, this.size.height / 2f)

      // Outer subtle glow halo
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(palette.glowColor, Color.Transparent),
          center = center,
          radius = radius * 1.15f
        ),
        radius = radius * 1.15f,
        center = center
      )

      // 3D Glass Core Radial Gradient
      drawCircle(
        brush = Brush.radialGradient(
          colorStops = arrayOf(
            0.0f to palette.coreMid,
            0.75f to palette.coreDark,
            1.0f to Color(0xFF070112)
          ),
          center = Offset(this.size.width * 0.50f, this.size.height * 0.62f),
          radius = radius
        ),
        radius = radius - 1.dp.toPx(),
        center = center
      )

      // Outer 2dp neon rim
      drawCircle(
        color = palette.neonOuter,
        radius = radius - 1.dp.toPx(),
        center = center,
        style = Stroke(width = 2.dp.toPx())
      )

      // Inner 1.8dp glowing neon rim inset ~2.8dp
      drawCircle(
        color = palette.neonInner.copy(alpha = 0.94f),
        radius = radius - 3.6.dp.toPx(),
        center = center,
        style = Stroke(width = 1.6.dp.toPx())
      )

      // Bottom inner neon reflection ellipse
      drawOval(
        brush = Brush.radialGradient(
          colors = listOf(palette.neonInner.copy(alpha = 0.65f), Color.Transparent),
          center = Offset(center.x, this.size.height - 6.dp.toPx()),
          radius = this.size.width * 0.30f
        ),
        topLeft = Offset(this.size.width * 0.22f, this.size.height * 0.80f),
        size = Size(this.size.width * 0.56f, this.size.height * 0.12f)
      )

      // Upper-left rotated specular glass crescent highlight
      rotate(degrees = -16f, pivot = Offset(this.size.width * 0.47f, this.size.height * 0.25f)) {
        drawOval(
          brush = Brush.verticalGradient(
            colorStops = arrayOf(
              0.0f to Color.White.copy(alpha = 0.86f),
              0.54f to Color.White.copy(alpha = 0.26f),
              1.0f to Color.Transparent
            ),
            startY = 3.5.dp.toPx(),
            endY = this.size.height * 0.44f
          ),
          topLeft = Offset(this.size.width * 0.11f, 3.5.dp.toPx()),
          size = Size(this.size.width * 0.72f, this.size.height * 0.42f)
        )
      }
    }

    // Inner SVG-matched crisp vector icon
    Canvas(
      modifier = Modifier
        .size(iconSize)
        .alpha(if (isMuted) 0.78f else 1f)
    ) {
      iconDraw()
    }

    if (badgeCount > 0) {
      Box(
        modifier = Modifier
          .align(Alignment.TopEnd)
          .offset(x = (-1).dp, y = (-1).dp)
          .size(16.dp)
          .clip(CircleShape)
          .background(Color(0xFFFF1744))
          .border(1.dp, Color.White, CircleShape)
          .testTag("live_call_badge"),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = badgeCount.toString(),
          color = Color.White,
          fontSize = 9.sp,
          fontWeight = FontWeight.Black
        )
      }
    }
  }
}

private fun DrawScope.sx(v: Float): Float = (v / 48f) * size.width
private fun DrawScope.sy(v: Float): Float = (v / 48f) * size.height

private fun DrawScope.DrawChatBubbleOrbIcon() {
  val bubblePath = Path().apply {
    moveTo(sx(13.5f), sy(12f))
    lineTo(sx(34.5f), sy(12f))
    cubicTo(sx(38.64f), sy(12f), sx(42f), sy(15.36f), sx(42f), sy(19.5f))
    lineTo(sx(42f), sy(27.5f))
    cubicTo(sx(42f), sy(31.64f), sx(38.64f), sy(35f), sx(34.5f), sy(35f))
    lineTo(sx(21.8f), sy(35f))
    lineTo(sx(13.8f), sy(41.2f))
    cubicTo(sx(12.75f), sy(42f), sx(11.2f), sy(41.25f), sx(11.2f), sy(39.9f))
    lineTo(sx(11.2f), sy(34.8f))
    cubicTo(sx(8.15f), sy(33.95f), sx(6f), sy(31.05f), sx(6f), sy(27.5f))
    lineTo(sx(6f), sy(19.5f))
    cubicTo(sx(6f), sy(15.36f), sx(9.36f), sy(12f), sx(13.5f), sy(12f))
    close()
  }
  drawPath(path = bubblePath, color = Color.White)
  val dotColor = Color(0xFF46098A)
  val r = sx(2.4f)
  drawCircle(dotColor, radius = r, center = Offset(sx(17.2f), sy(23.5f)))
  drawCircle(dotColor, radius = r, center = Offset(sx(24f), sy(23.5f)))
  drawCircle(dotColor, radius = r, center = Offset(sx(30.8f), sy(23.5f)))
}

private fun DrawScope.DrawCallOrbIcon(showSlash: Boolean) {
  val phoneColor = Color(0xFFEAF8FF)
  val phonePath = Path().apply {
    moveTo(sx(17f), sy(11.2f))
    cubicTo(sx(18.1f), sy(10.1f), sx(19.9f), sy(10.2f), sx(20.9f), sy(11.4f))
    lineTo(sx(24.1f), sy(15.3f))
    cubicTo(sx(24.9f), sy(16.3f), sx(24.8f), sy(17.8f), sx(23.9f), sy(18.7f))
    lineTo(sx(21.3f), sy(21.3f))
    cubicTo(sx(22.6f), sy(23.9f), sx(24.7f), sy(26f), sx(27.3f), sy(27.3f))
    lineTo(sx(29.9f), sy(24.7f))
    cubicTo(sx(30.8f), sy(23.8f), sx(32.3f), sy(23.7f), sx(33.3f), sy(24.5f))
    lineTo(sx(37.2f), sy(27.7f))
    cubicTo(sx(38.4f), sy(28.7f), sx(38.5f), sy(30.5f), sx(37.4f), sy(31.6f))
    lineTo(sx(34.8f), sy(34.2f))
    cubicTo(sx(33.4f), sy(35.6f), sx(31.3f), sy(36.1f), sx(29.4f), sy(35.5f))
    cubicTo(sx(24.4f), sy(33.9f), sx(14.7f), sy(24.2f), sx(13.1f), sy(19.2f))
    cubicTo(sx(12.5f), sy(17.3f), sx(13f), sy(15.2f), sx(14.4f), sy(13.8f))
    close()
  }
  drawPath(phonePath, color = phoneColor)
  if (showSlash) {
    drawLine(
      color = Color.White,
      start = Offset(sx(11f), sy(11f)),
      end = Offset(sx(37f), sy(37f)),
      strokeWidth = sx(3.4f),
      cap = StrokeCap.Round
    )
  }
}

private fun DrawScope.DrawMicrophoneOrbIcon(isMuted: Boolean) {
  drawRoundRect(
    color = Color.White,
    topLeft = Offset(sx(18.8f), sy(10f)),
    size = Size(sx(10.4f), sy(18f)),
    cornerRadius = CornerRadius(sx(5.2f), sy(5.2f))
  )
  drawArc(
    color = Color.White,
    startAngle = 0f,
    sweepAngle = 180f,
    useCenter = false,
    topLeft = Offset(sx(13.2f), sy(12.7f)),
    size = Size(sx(21.6f), sy(21.6f)),
    style = Stroke(width = sx(3.4f), cap = StrokeCap.Round)
  )
  drawLine(
    color = Color.White,
    start = Offset(sx(24f), sy(34.3f)),
    end = Offset(sx(24f), sy(40f)),
    strokeWidth = sx(3.4f),
    cap = StrokeCap.Round
  )
  drawLine(
    color = Color.White,
    start = Offset(sx(18f), sy(40f)),
    end = Offset(sx(30f), sy(40f)),
    strokeWidth = sx(3.4f),
    cap = StrokeCap.Round
  )
  if (isMuted) {
    drawLine(
      color = Color.White,
      start = Offset(sx(11f), sy(11f)),
      end = Offset(sx(37f), sy(37f)),
      strokeWidth = sx(3.6f),
      cap = StrokeCap.Round
    )
  }
}

private fun DrawScope.DrawGiftOrbIcon() {
  val lidPink = Color(0xFFFFC2E5)
  val boxPink = Color(0xFFFFACE0)
  val ribbon = Color(0xFF7D0644)

  val bowPath = Path().apply {
    moveTo(sx(24f), sy(15.4f))
    cubicTo(sx(22.4f), sy(12f), sx(18.1f), sy(10.4f), sx(15.6f), sy(12.5f))
    cubicTo(sx(13.6f), sy(14.2f), sx(14.3f), sy(17.2f), sx(17.7f), sy(18f))
    lineTo(sx(24f), sy(18f))
    moveTo(sx(24f), sy(15.4f))
    cubicTo(sx(25.6f), sy(12f), sx(29.9f), sy(10.4f), sx(32.4f), sy(12.5f))
    cubicTo(sx(34.4f), sy(14.2f), sx(33.7f), sy(17.2f), sx(30.3f), sy(18f))
    lineTo(sx(24f), sy(18f))
  }
  drawPath(
    path = bowPath,
    color = lidPink,
    style = Stroke(width = sx(2.7f), cap = StrokeCap.Round, join = StrokeJoin.Round)
  )
  drawRoundRect(
    color = lidPink,
    topLeft = Offset(sx(11f), sy(18f)),
    size = Size(sx(26f), sy(5.8f)),
    cornerRadius = CornerRadius(sx(2f), sy(2f))
  )
  drawRoundRect(
    color = boxPink,
    topLeft = Offset(sx(13f), sy(23.8f)),
    size = Size(sx(22f), sy(14.7f)),
    cornerRadius = CornerRadius(sx(2.5f), sy(2.5f))
  )
  drawRect(
    color = ribbon.copy(alpha = 0.45f),
    topLeft = Offset(sx(22.2f), sy(18f)),
    size = Size(sx(3.6f), sy(20.5f))
  )
  drawRect(
    color = ribbon.copy(alpha = 0.35f),
    topLeft = Offset(sx(13f), sy(23.8f)),
    size = Size(sx(22f), sy(2.6f))
  )
}

private fun DrawScope.DrawGearOrbIcon() {
  val gearColor = Color(0xFFE3F8FF)
  val cx = sx(24f)
  val cy = sy(24f)
  val center = Offset(cx, cy)
  // Crisp 8-tooth gear outer ring + teeth + hollow center matching SVG
  for (i in 0 until 8) {
    rotate(degrees = i * 45f, pivot = center) {
      drawRoundRect(
        color = gearColor,
        topLeft = Offset(cx - sx(3.1f), sy(8.2f)),
        size = Size(sx(6.2f), sy(7.5f)),
        cornerRadius = CornerRadius(sx(2.2f), sy(2.2f))
      )
    }
  }
  drawCircle(
    color = gearColor,
    radius = sx(9.2f),
    center = center,
    style = Stroke(width = sx(4.8f))
  )
}
