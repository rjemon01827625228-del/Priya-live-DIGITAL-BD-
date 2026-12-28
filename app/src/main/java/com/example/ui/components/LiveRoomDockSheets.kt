package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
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
import com.example.ui.storage.DynamicGiftStorage
import com.example.ui.storage.LevelSystem
import com.example.ui.storage.LiveRecordStorage
import com.example.ui.storage.LocalImageStorage
import com.example.ui.storage.PurchaseResult
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.StoreItem
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.VipSystem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SheetDarkBg = Color(0xFF1C1B22)
private val SheetDividerBorder = Color.White.copy(alpha = 0.08f)
private val PinkCyanGradient = Brush.horizontalGradient(listOf(Color(0xFFE856D9), Color(0xFF54B9F7)))
private val CyanAccent = Color(0xFF38BDF8)

internal data class RoomSkinPreset(
  val id: String,
  val name: String,
  val priceDiamonds: Long,
  val colors: List<Color>
)

internal val LiveRoomSkinPresets = listOf(
  RoomSkinPreset(
    id = "live_skin_neon_violet",
    name = "Cyber Violet",
    priceDiamonds = 0L,
    colors = listOf(Color(0x664C1D95), Color(0x11000000), Color(0xCC0D0020))
  ),
  RoomSkinPreset(
    id = "live_skin_ocean_aurora",
    name = "Ocean Aurora",
    priceDiamonds = 2_000L,
    colors = listOf(Color(0x770284C7), Color(0x220F172A), Color(0xCC041B2D))
  ),
  RoomSkinPreset(
    id = "live_skin_rose_velvet",
    name = "Rose Velvet",
    priceDiamonds = 5_000L,
    colors = listOf(Color(0x77BE185D), Color(0x2226051E), Color(0xCC1C0417))
  ),
  RoomSkinPreset(
    id = "live_skin_royal_gold",
    name = "Royal Gold",
    priceDiamonds = 10_000L,
    colors = listOf(Color(0x66B45309), Color(0x221A1002), Color(0xCC160C02))
  )
)

fun resolveLiveRoomBackdropColors(skinId: String): List<Color> {
  val preset = LiveRoomSkinPresets.firstOrNull { it.id == skinId }
  if (preset != null) return preset.colors
  return when (skinId) {
    "skin_aurora_night" -> listOf(Color(0x770F766E), Color(0x180B132B), Color(0xCC04091A))
    "skin_crimson_palace" -> listOf(Color(0x779F1239), Color(0x181A0410), Color(0xCC14020B))
    else -> listOf(
      Color(0x99080016),
      Color(0x22000000),
      Color(0x10000000),
      Color(0xCC060014)
    )
  }
}

@Composable
fun LiveDockSheetsHost(
  activeSheet: LiveDockSheetType,
  roomId: String,
  roomTitle: String,
  roomTag: String,
  roomNotice: String,
  hostUserId: String,
  hostName: String,
  activeUserId: String,
  activeUsername: String,
  isOwner: Boolean,
  userDiamonds: Long,
  userBeans: Long,
  userGiftingExp: Long,
  realRecipients: List<RealGiftRecipient>,
  inboxNotices: List<LiveChatMessageItem>,
  activeRoomSkinId: String,
  effectSettings: LiveRoomEffectSettings,
  preselectedRecipientId: String?,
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
  onNavigateSheet: (LiveDockSheetType) -> Unit,
  onClose: () -> Unit,
  onSendGift: (recipient: RealGiftRecipient, gift: RealBoardGift, quantity: Int, totalCost: Long) -> Unit,
  onOpenRecharge: () -> Unit,
  onSaveRoomInfo: (newTitle: String, newNotice: String) -> Unit,
  onSendBeansBag: (beansAmount: Long, qty: Int, extraDuration: Boolean, crossRoomBroadcast: Boolean) -> Unit,
  onSelectRoomSkin: (skinId: String) -> Unit,
  onUpdateEffectSettings: (LiveRoomEffectSettings) -> Unit,
  onTriggerExpression: (String) -> Unit
) {
  val isGiftPanel = activeSheet == LiveDockSheetType.GIFT_PANEL
  val isToolsPanel = activeSheet == LiveDockSheetType.TOOLS
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .pointerInput(Unit) { detectTapGestures { } }
      .testTag("live_dock_sheet_surface"),
    color = when {
      isGiftPanel -> Color(0xFF04021E)
      isToolsPanel -> Color.Transparent
      else -> SheetDarkBg
    },
    shape = if (isToolsPanel) {
      RoundedCornerShape(0.dp)
    } else {
      RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 24.dp,
        bottomStart = 0.dp,
        bottomEnd = 0.dp
      )
    },
    border = if (isGiftPanel || isToolsPanel) null else BorderStroke(1.dp, SheetDividerBorder),
    shadowElevation = if (isGiftPanel || isToolsPanel) 0.dp else 18.dp
  ) {
    val usesOwnLazyList = activeSheet == LiveDockSheetType.GIFT_PANEL ||
      activeSheet == LiveDockSheetType.GIFT_RECORD ||
      activeSheet == LiveDockSheetType.EXPRESSIONS ||
      isToolsPanel
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = if (isGiftPanel) 576.dp else 536.dp)
        .then(if (usesOwnLazyList) Modifier else Modifier.verticalScroll(rememberScrollState()))
        .then(if (isGiftPanel) Modifier else Modifier.navigationBarsPadding())
    ) {
      if (!isGiftPanel && !isToolsPanel) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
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
      }
      when (activeSheet) {
        LiveDockSheetType.GIFT_PANEL -> GiftPanelDockSheet(
          activeUserId = activeUserId,
          userDiamonds = userDiamonds,
          userGiftingExp = userGiftingExp,
          realRecipients = realRecipients,
          preselectedRecipientId = preselectedRecipientId,
          onOpenGiftRecord = { onNavigateSheet(LiveDockSheetType.GIFT_RECORD) },
          onOpenRecharge = onOpenRecharge,
          onSendGift = onSendGift,
          onClose = onClose
        )

        LiveDockSheetType.EXPRESSIONS -> ExpressionsDockSheet(
          onSelectExpression = { emoji ->
            onTriggerExpression(emoji)
          }
        )

        LiveDockSheetType.TOOLS -> ToolsDockSheet(
          isOwner = isOwner,
          isBeautyEnabled = isBeautyEnabled,
          isCameraEnabled = isCameraEnabled,
          isFrontCamera = isFrontCamera,
          onToggleBeauty = onToggleBeauty,
          onToggleCamera = onToggleCamera,
          onSwitchCamera = onSwitchCamera,
          onOpenPkBattle = onOpenPkBattle,
          onSelectTool = { toolSheet -> onNavigateSheet(toolSheet) }
        )

        LiveDockSheetType.FILTER -> FilterDockSheet(
          isBeautyEnabled = isBeautyEnabled,
          beautyIntensity = beautyIntensity,
          onToggleBeauty = onToggleBeauty,
          onBeautyIntensityChange = onBeautyIntensityChange,
          onBack = { onNavigateSheet(LiveDockSheetType.TOOLS) }
        )

        LiveDockSheetType.MUSIC -> MusicDockSheet(
          currentMusicTitle = currentMusicTitle,
          isMusicPlaying = isMusicPlaying,
          musicVolume = musicVolume,
          onSelectMusicTrack = onSelectMusicTrack,
          onToggleMusicPlayPause = onToggleMusicPlayPause,
          onStopMusic = onStopMusic,
          onMusicVolumeChange = onMusicVolumeChange,
          onBack = { onNavigateSheet(LiveDockSheetType.TOOLS) }
        )

        LiveDockSheetType.ROOM_INFO -> RoomInfoDockSheet(
          roomId = roomId,
          roomTitle = roomTitle,
          roomTag = roomTag,
          roomNotice = roomNotice,
          isOwner = isOwner,
          onSave = onSaveRoomInfo,
          onClose = onClose
        )

        LiveDockSheetType.INBOX -> InboxDockSheet(
          notices = inboxNotices,
          onClose = onClose
        )

        LiveDockSheetType.BEANS_BAG -> BeansBagDockSheet(
          userBeans = userBeans,
          onSend = onSendBeansBag,
          onClose = onClose
        )

        LiveDockSheetType.GIFT_RECORD -> GiftRecordDockSheet(
          hostUserId = hostUserId
        )

        LiveDockSheetType.SHARE -> ShareDockSheet(
          roomId = roomId,
          roomTitle = roomTitle,
          hostName = hostName,
          onClose = onClose
        )

        LiveDockSheetType.EFFECT -> EffectDockSheet(
          settings = effectSettings,
          onUpdate = onUpdateEffectSettings
        )

        else -> {}
      }
    }
  }
}

@Composable
internal fun GiftPanelDockSheet(
  activeUserId: String,
  userDiamonds: Long,
  userGiftingExp: Long,
  realRecipients: List<RealGiftRecipient>,
  preselectedRecipientId: String?,
  onOpenGiftRecord: () -> Unit,
  onOpenRecharge: () -> Unit,
  onSendGift: (recipient: RealGiftRecipient, gift: RealBoardGift, quantity: Int, totalCost: Long) -> Unit,
  onClose: (() -> Unit)? = null
) {
  val context = LocalContext.current
  val dynamicGifts by DynamicGiftStorage.giftsFlow.collectAsState()
  val dynamicCategories by DynamicGiftStorage.categoriesFlow.collectAsState()
  val hiddenBuiltinIds by DynamicGiftStorage.hiddenBuiltinGiftIdsFlow.collectAsState()
  LaunchedEffect(Unit) {
    DynamicGiftStorage.getGifts(context)
    DynamicGiftStorage.getCategories(context)
    DynamicGiftStorage.getHiddenBuiltinGiftIds(context)
  }

  val allCatalogGifts = remember(dynamicGifts, hiddenBuiltinIds) {
    val visibleBuiltIns = RealBoardGiftsCatalog.filterNot { it.id in hiddenBuiltinIds }
    val extra = dynamicGifts.filter { it.isEnabled }.map { vg ->
      RealBoardGift(
        id = vg.giftId,
        name = vg.name,
        emoji = vg.emoji,
        priceDiamonds = vg.priceDiamonds,
        formattedPrice = VipSystem.formatCoins(vg.priceDiamonds),
        category = vg.category,
        webpAssetPath = "",
        thumbAssetPath = vg.imageUri,
        isVideoGift = vg.videoUri.isNotBlank() || vg.category.equals("Video", ignoreCase = true),
        videoUri = vg.videoUri
      )
    }
    visibleBuiltIns + extra
  }

  val tabs = remember(dynamicCategories) {
    val customNames = dynamicCategories.map { it.name }.filter { it.isNotBlank() && !it.equals("All", ignoreCase = true) }
    (listOf("All", "Events", "Video", "3D", "Popular", "Luxury", "Privilege") + customNames + listOf("Backp"))
      .distinctBy { it.lowercase() }
  }
  var selectedTab by remember { mutableStateOf("All") }
  var selectedGiftId by remember { mutableStateOf(allCatalogGifts.firstOrNull()?.id ?: "") }
  var quantity by remember { mutableIntStateOf(1) }
  var selectedRecipientId by remember(realRecipients, preselectedRecipientId) {
    mutableStateOf(
      preselectedRecipientId?.takeIf { id -> realRecipients.any { it.userId == id } }
        ?: realRecipients.firstOrNull()?.userId.orEmpty()
    )
  }

  val profileVersion by UserProfileStorage.profileUpdateSignal.collectAsState()
  val isGuestUser = remember(activeUserId, profileVersion) {
    UserProfileStorage.isGuestUser(context, activeUserId)
  }
  fun isGiftFreeForSender(gift: RealBoardGift): Boolean {
    return isGuestUser ||
      gift.isVideoGift ||
      gift.videoRawResId != null ||
      gift.videoUri.isNotBlank() ||
      gift.priceDiamonds <= 0L
  }
  val effectiveGiftingExp = remember(activeUserId, userGiftingExp, profileVersion) {
    maxOf(userGiftingExp, UserProfileStorage.getGiftingExp(context, activeUserId))
  }
  val levelInfo = remember(effectiveGiftingExp) {
    LevelSystem.getProgressInfo(effectiveGiftingExp)
  }

  val ownedBackpackItems = remember(activeUserId, selectedTab) {
    if (selectedTab == "Backp") {
      StoreCenterStorage.getOwnedItems(context, activeUserId).filter { !it.isExpired }
    } else emptyList()
  }

  val tabGifts = remember(selectedTab, allCatalogGifts) {
    when (selectedTab) {
      "All" -> allCatalogGifts
      "Events" -> allCatalogGifts.filter {
        it.isVideoGift || it.videoUri.isNotBlank() || it.category.equals("Video", true) || it.category.equals("Events", true) || it.category.equals("Festival", true)
      }
      "Video" -> allCatalogGifts.filter {
        it.isVideoGift || it.videoRawResId != null || it.videoUri.isNotBlank() || it.category.equals("Video", true)
      }
      "3D" -> allCatalogGifts.filter {
        it.webpAssetPath.isNotBlank() || it.category.equals("3D", true)
      }
      "Popular" -> allCatalogGifts.filter {
        it.category.equals("Popular", true) || it.category.equals("Romantic", true)
      }
      "Luxury" -> allCatalogGifts.filter { it.category.equals("Luxury", true) }
      "Privilege" -> allCatalogGifts.filter {
        it.category.equals("Privilege", true) || it.priceDiamonds >= 4_000L
      }
      else -> emptyList()
    }
  }

  LaunchedEffect(selectedTab, tabGifts) {
    if (tabGifts.none { it.id == selectedGiftId }) {
      selectedGiftId = tabGifts.firstOrNull()?.id.orEmpty()
    }
  }

  val selectedGift = tabGifts.firstOrNull { it.id == selectedGiftId } ?: tabGifts.firstOrNull()
  val selectedRecipient = realRecipients.firstOrNull { it.userId == selectedRecipientId } ?: realRecipients.firstOrNull()

  val panelShape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(panelShape)
      .background(Color(0xFF04021E))
      .testTag("gift_panel_sheet")
  ) {
    Image(
      painter = painterResource(id = R.drawable.bg_gift_panel_frame),
      contentDescription = null,
      contentScale = ContentScale.FillBounds,
      modifier = Modifier.matchParentSize()
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
      // 1. Authentic Level Progress Header Row (real LevelSystem + official level icon badges)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("gift_level_progress_row"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        ProfileLevelBadge(
          level = levelInfo.currentLevel,
          height = 25.dp
        )

        BoxWithConstraints(
          modifier = Modifier
            .weight(1f)
            .height(14.dp)
            .testTag("gift_level_progress_bar"),
          contentAlignment = Alignment.CenterStart
        ) {
          val ratio = levelInfo.progressRatio.coerceIn(0f, 1f)
          val knobSize = 13.dp
          val knobOffset = ((maxWidth - knobSize) * ratio).coerceIn(0.dp, (maxWidth - knobSize).coerceAtLeast(0.dp))

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(9.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(Color(0xCC160D38))
              .border(1.dp, Color(0xFF6B4FE0), RoundedCornerShape(999.dp))
          ) {
            if (ratio > 0f) {
              Box(
                modifier = Modifier
                  .fillMaxHeight()
                  .fillMaxWidth(ratio.coerceAtLeast(0.03f))
                  .clip(RoundedCornerShape(999.dp))
                  .background(
                    Brush.horizontalGradient(
                      listOf(Color(0xFF00E5FF), Color(0xFFA855F7), Color(0xFFFF0099))
                    )
                  )
              )
            }
          }

          // Glowing orb indicator at current progress point
          Box(
            modifier = Modifier
              .offset(x = knobOffset)
              .size(knobSize)
              .clip(CircleShape)
              .background(
                Brush.radialGradient(
                  listOf(Color.White, Color(0xFFFF2AD4), Color(0xFF7C3AED))
                )
              )
              .border(1.dp, Color.White.copy(alpha = 0.85f), CircleShape)
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xCC120B36))
            .border(1.dp, Color(0x997C4DFF), RoundedCornerShape(999.dp))
            .padding(start = 4.dp, end = 6.dp, top = 2.dp, bottom = 2.dp)
        ) {
          ProfileLevelBadge(
            level = levelInfo.nextLevel,
            height = 22.dp
          )
          Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.88f),
            modifier = Modifier.size(14.dp)
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // 2. Recipient Row ("To:" + glowing circular avatars, no names) + Gift Record & Close
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        if (realRecipients.isNotEmpty()) {
          LazyRow(
            modifier = Modifier
              .weight(1f)
              .testTag("gift_recipient_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            item {
              Text(
                text = "To:",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
              )
            }
            items(realRecipients, key = { it.userId }) { recipient ->
              val isSel = recipient.userId == selectedRecipient?.userId
              Box(
                modifier = Modifier
                  .size(38.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF0A2463))
                  .border(
                    width = if (isSel) 2.2.dp else 1.2.dp,
                    brush = Brush.linearGradient(
                      if (isSel) listOf(Color(0xFF00E5FF), Color(0xFFFF0099))
                      else listOf(Color(0x8838BDF8), Color(0x88A855F7))
                    ),
                    shape = CircleShape
                  )
                  .smoothNeonClick(pressedScale = 0.90f) { selectedRecipientId = recipient.userId }
                  .testTag("gift_recipient_${recipient.userId}"),
                contentAlignment = Alignment.Center
              ) {
                AsyncImage(
                  model = LocalImageStorage.resolveImageModel(
                    context = context,
                    candidateUri = recipient.avatarUri,
                    imageType = LocalImageStorage.ImageType.PROFILE,
                    entityId = recipient.userId,
                    defaultFallbackRes = R.drawable.img_profile_max
                  ),
                  contentDescription = recipient.username,
                  modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                  contentScale = ContentScale.Crop
                )
              }
            }
          }
        } else {
          Spacer(modifier = Modifier.weight(1f))
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(Color(0x99120B36))
              .border(0.8.dp, Color(0x6638BDF8), RoundedCornerShape(999.dp))
              .smoothNeonClick { onOpenGiftRecord() }
              .padding(horizontal = 8.dp, vertical = 4.dp)
              .testTag("gift_record_link")
          ) {
            Text(
              text = "Gift Record",
              color = Color.White.copy(alpha = 0.92f),
              fontSize = 11.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1
            )
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = Color.White.copy(alpha = 0.92f),
              modifier = Modifier.size(14.dp)
            )
          }
          if (onClose != null) {
            Box(
              modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Color(0x99120B36))
                .smoothNeonClick(pressedScale = 0.88f) { onClose() }
                .testTag("gift_panel_close_btn"),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close Gifts",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp)
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // 3. Glossy Neon Category Filter Pills
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        tabs.forEach { tab ->
          val isActive = selectedTab == tab
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(
                brush = if (isActive) {
                  Brush.horizontalGradient(listOf(Color(0xFFD500F9), Color(0xFF7C4DFF)))
                } else {
                  SolidColor(Color(0xCC0D0A2E))
                }
              )
              .border(
                width = if (isActive) 1.2.dp else 1.dp,
                color = if (isActive) Color.White.copy(alpha = 0.85f) else Color(0x8838BDF8),
                shape = RoundedCornerShape(999.dp)
              )
              .smoothNeonClick { selectedTab = tab }
              .padding(horizontal = 9.dp, vertical = 5.dp)
              .testTag("gift_cat_tab_${tab.lowercase(Locale.US)}")
          ) {
            when (tab) {
              "Luxury" -> Image(
                painter = painterResource(id = R.drawable.ic_gift_panel_diamond),
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                contentScale = ContentScale.Fit
              )
              else -> {
                val (icon, tint) = when (tab) {
                  "All" -> Icons.Filled.Apps to Color(0xFF00E5FF)
                  "Events" -> Icons.Filled.EmojiEvents to Color(0xFFFFD15C)
                  "Video" -> Icons.Filled.Videocam to Color.White
                  "3D" -> Icons.Filled.ViewInAr to Color(0xFF38BDF8)
                  "Popular" -> Icons.Filled.LocalFireDepartment to Color(0xFFFF8A00)
                  "Privilege" -> Icons.Filled.Star to Color(0xFFFFD700)
                  else -> Icons.Filled.ShoppingBag to Color(0xFFC4B5FD)
                }
                Icon(
                  imageVector = icon,
                  contentDescription = null,
                  tint = tint,
                  modifier = Modifier.size(13.dp)
                )
              }
            }
            Text(
              text = tab,
              color = Color.White,
              fontSize = 11.sp,
              fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
              maxLines = 1,
              softWrap = false
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))

      // 4. 4-Column Gift Grid / Backpack Content
      if (selectedTab == "Backp") {
        if (ownedBackpackItems.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(210.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Icon(
                imageVector = Icons.Filled.ShoppingBag,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.45f),
                modifier = Modifier.size(34.dp)
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "No backpack items yet",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.5.sp
              )
            }
          }
        } else {
          LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier
              .fillMaxWidth()
              .height(210.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
          ) {
            items(ownedBackpackItems, key = { it.itemId }) { item ->
              val storeItem = StoreCenterStorage.getAllItems(context).firstOrNull { it.id == item.itemId }
              Column(
                modifier = Modifier
                  .clip(RoundedCornerShape(14.dp))
                  .background(Color(0xBB0A0836))
                  .border(1.dp, Color(0x8838BDF8), RoundedCornerShape(14.dp))
                  .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                Text("🎒", fontSize = 24.sp)
                Text(
                  text = storeItem?.name ?: item.itemId,
                  color = Color.White,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
                Text(
                  text = item.remainingTimeText,
                  color = CyanAccent,
                  fontSize = 9.sp
                )
              }
            }
          }
        }
      } else {
        LazyVerticalGrid(
          columns = GridCells.Fixed(4),
          modifier = Modifier
            .fillMaxWidth()
            .height(236.dp)
            .testTag("gift_grid_container"),
          contentPadding = PaddingValues(bottom = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(7.dp),
          verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
          itemsIndexed(tabGifts, key = { _, gift -> gift.id }) { index, gift ->
            val isSelected = selectedGift?.id == gift.id
            val isVideo = gift.isVideoGift || gift.videoRawResId != null || gift.videoUri.isNotBlank()
            val isFreeGift = isGiftFreeForSender(gift)
            val displayPrice = if (isFreeGift) {
              "Free"
            } else {
              gift.formattedPrice.ifBlank { VipSystem.formatCoins(gift.priceDiamonds) }
            }
            val isBlueAccent = ((index / 4) + (index % 4)) % 2 == 0
            val cardBorderColor = if (isBlueAccent) Color(0xFF00E5FF) else Color(0xFFFF1A9B)

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                  if (isSelected) {
                    Brush.verticalGradient(
                      listOf(Color(0xFF2B1268), Color(0xFF53096B))
                    )
                  } else if (isBlueAccent) {
                    Brush.verticalGradient(
                      listOf(Color(0xEE08184D), Color(0xEE0A2768))
                    )
                  } else {
                    Brush.verticalGradient(
                      listOf(Color(0xEE2C064A), Color(0xEE4A085F))
                    )
                  }
                )
                .border(
                  width = if (isSelected) 2.dp else 1.2.dp,
                  brush = if (isSelected) {
                    Brush.linearGradient(listOf(Color.White, Color(0xFF00E5FF), Color(0xFFFF0099)))
                  } else {
                    SolidColor(cardBorderColor)
                  },
                  shape = RoundedCornerShape(14.dp)
                )
                .smoothNeonClick(pressedScale = 0.93f) { selectedGiftId = gift.id }
                .padding(horizontal = 4.dp, vertical = 5.dp)
                .testTag("gift_item_${gift.id}"),
              contentAlignment = Alignment.Center
            ) {
              Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
              ) {
                Box(
                  modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                      Brush.radialGradient(
                        colors = listOf(
                          cardBorderColor.copy(alpha = if (isSelected) 0.42f else 0.22f),
                          Color.Transparent
                        )
                      )
                    ),
                  contentAlignment = Alignment.Center
                ) {
                  if (gift.thumbAssetPath.isNotBlank()) {
                    val model = if (gift.thumbAssetPath.startsWith("gifts/") || gift.thumbAssetPath.startsWith("svip/")) {
                      "file:///android_asset/${gift.thumbAssetPath}"
                    } else {
                      gift.thumbAssetPath
                    }
                    val useCrop = isVideo ||
                      gift.thumbAssetPath.startsWith("file://") ||
                      gift.thumbAssetPath.startsWith("content://") ||
                      gift.thumbAssetPath.startsWith("http")
                    AsyncImage(
                      model = model,
                      contentDescription = gift.name,
                      modifier = Modifier
                        .fillMaxSize(0.92f)
                        .clip(RoundedCornerShape(10.dp)),
                      contentScale = if (useCrop) ContentScale.Crop else ContentScale.Fit
                    )
                  } else {
                    Text(text = gift.emoji, fontSize = 24.sp)
                  }
                }
                Text(
                  text = gift.name,
                  color = Color.White,
                  fontSize = 10.sp,
                  lineHeight = 12.sp,
                  style = TextStyle(
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                  ),
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  textAlign = TextAlign.Center
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                  modifier = Modifier.testTag("gift_price_${gift.id}")
                ) {
                  Image(
                    painter = painterResource(id = R.drawable.ic_gift_panel_diamond),
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                    contentScale = ContentScale.Fit
                  )
                  Text(
                    text = displayPrice,
                    color = if (isFreeGift) Color(0xFF00E5FF) else Color(0xFFFFD15C),
                    fontSize = 10.5.sp,
                    lineHeight = 12.sp,
                    style = TextStyle(
                      platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                    ),
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // 5. Bottom Action Row: Neon Balance Capsule + Quantity Pills (x1, x10, x66) + Send Button
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xCC0B0C38))
            .border(1.2.dp, Color(0xFF00E5FF), RoundedCornerShape(999.dp))
            .smoothNeonClick { onOpenRecharge() }
            .padding(start = 8.dp, end = 5.dp)
            .testTag("gift_balance_recharge_btn")
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_gift_panel_diamond),
            contentDescription = "Diamonds",
            modifier = Modifier.size(18.dp),
            contentScale = ContentScale.Fit
          )
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = VipSystem.formatCoins(userDiamonds),
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
          )
          Spacer(modifier = Modifier.width(7.dp))
          Box(
            modifier = Modifier
              .size(22.dp)
              .clip(CircleShape)
              .background(
                Brush.linearGradient(listOf(Color(0xFFFF0099), Color(0xFF9333EA)))
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = "Recharge",
              tint = Color.White,
              modifier = Modifier.size(14.dp)
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
          listOf(1, 10, 66).forEach { q ->
            val activeQ = quantity == q
            Box(
              modifier = Modifier
                .height(32.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (activeQ) Color(0xFF0A2E5C) else Color(0xCC160B3B))
                .border(
                  width = if (activeQ) 1.4.dp else 1.dp,
                  color = if (activeQ) Color(0xFF00E5FF) else Color(0x887C4DFF),
                  shape = RoundedCornerShape(999.dp)
                )
                .smoothNeonClick { quantity = q }
                .padding(horizontal = 10.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = "x$q",
                color = if (activeQ) Color(0xFF00E5FF) else Color.White.copy(alpha = 0.88f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            modifier = Modifier
              .height(34.dp)
              .clip(RoundedCornerShape(999.dp))
              .background(
                Brush.horizontalGradient(listOf(Color(0xFFFF1A8C), Color(0xFFD500F9)))
              )
              .border(1.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(999.dp))
              .smoothNeonClick {
                val gift = selectedGift
                val recipient = selectedRecipient
                if (gift == null || recipient == null) {
                  Toast.makeText(context, "Select a gift and recipient first.", Toast.LENGTH_SHORT).show()
                } else {
                  val totalCost = if (isGiftFreeForSender(gift)) 0L else gift.priceDiamonds * quantity
                  onSendGift(recipient, gift, quantity, totalCost)
                }
              }
              .padding(horizontal = 14.dp)
              .testTag("gift_send_confirm_btn")
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(14.dp)
            )
            Text(
              text = "Send",
              color = Color.White,
              fontSize = 12.5.sp,
              fontWeight = FontWeight.ExtraBold,
              maxLines = 1
            )
          }
        }
      }
    }
  }
}

@Composable
private fun Modifier.smoothNeonClick(
  pressedScale: Float = 0.94f,
  onClick: () -> Unit
): Modifier {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val animScale by animateFloatAsState(
    targetValue = if (isPressed) pressedScale else 1f,
    label = "neon_press_scale"
  )
  return this
    .graphicsLayer {
      scaleX = animScale
      scaleY = animScale
    }
    .clickable(
      interactionSource = interactionSource,
      indication = null,
      onClick = onClick
    )
}

@Composable
internal fun PartyUnifiedGiftBottomSheet(
  hostUserId: String,
  activeUserId: String,
  userDiamonds: Long,
  userGiftingExp: Long,
  realRecipients: List<RealGiftRecipient>,
  preselectedRecipientId: String?,
  onDismiss: () -> Unit,
  onOpenRecharge: () -> Unit,
  onSendGift: (recipient: RealGiftRecipient, gift: RealBoardGift, quantity: Int, totalCost: Long) -> Unit
) {
  var showGiftRecord by remember { mutableStateOf(false) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
      dismissOnClickOutside = true
    )
  ) {
    BottomSheetModalDialogContainer(onDismiss = onDismiss) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .then(if (showGiftRecord) Modifier.heightIn(min = 390.dp, max = 536.dp) else Modifier)
          .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 0.dp, bottomEnd = 0.dp))
          .pointerInput(Unit) { detectTapGestures { } }
          .testTag("gift_bottom_sheet"),
        color = if (showGiftRecord) SheetDarkBg else Color(0xFF04021E),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
        border = if (showGiftRecord) BorderStroke(1.dp, SheetDividerBorder) else null,
        shadowElevation = if (showGiftRecord) 18.dp else 0.dp
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .then(if (showGiftRecord) Modifier.navigationBarsPadding() else Modifier)
        ) {
          if (showGiftRecord) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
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
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { showGiftRecord = false }
                  .padding(horizontal = 4.dp, vertical = 2.dp)
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                  contentDescription = "Back to Gifts",
                  tint = Color.White,
                  modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Back to Gifts", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
              }
              Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Close",
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier
                  .size(20.dp)
                  .clickable { onDismiss() }
              )
            }
            GiftRecordDockSheet(hostUserId = hostUserId)
          } else {
            GiftPanelDockSheet(
              activeUserId = activeUserId,
              userDiamonds = userDiamonds,
              userGiftingExp = userGiftingExp,
              realRecipients = realRecipients,
              preselectedRecipientId = preselectedRecipientId,
              onOpenGiftRecord = { showGiftRecord = true },
              onOpenRecharge = onOpenRecharge,
              onSendGift = onSendGift,
              onClose = onDismiss
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ExpressionsDockSheet(
  onSelectExpression: (String) -> Unit
) {
  val expressions = remember {
    listOf("🧐", "🤭", "😍", "🤔", "🙄", "😮", "😂", "🥺", "🥰", "😎", "🤩", "😭", "😡", "🤯", "🥳")
  }
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 18.dp, vertical = 18.dp)
      .testTag("expressions_sheet")
  ) {
    Text(
      text = "Expressions",
      color = Color.White,
      fontSize = 14.sp,
      fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(14.dp))
    LazyVerticalGrid(
      columns = GridCells.Fixed(5),
      modifier = Modifier
        .fillMaxWidth()
        .height(190.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      items(expressions) { emoji ->
        Box(
          modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable { onSelectExpression(emoji) }
            .testTag("expression_btn_$emoji"),
          contentAlignment = Alignment.Center
        ) {
          Text(text = emoji, fontSize = 24.sp)
        }
      }
    }
  }
}

@Composable
private fun ToolsDockSheet(
  isOwner: Boolean,
  isBeautyEnabled: Boolean,
  isCameraEnabled: Boolean,
  isFrontCamera: Boolean,
  onToggleBeauty: (Boolean) -> Unit,
  onToggleCamera: (Boolean) -> Unit,
  onSwitchCamera: () -> Unit,
  onOpenPkBattle: () -> Unit,
  onSelectTool: (LiveDockSheetType) -> Unit
) {
  val context = LocalContext.current
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .aspectRatio(1468f / 755f)
      .testTag("tools_sheet")
  ) {
    Image(
      painter = painterResource(id = R.drawable.bg_live_tools_panel),
      contentDescription = "Settings and Tools Panel",
      contentScale = ContentScale.FillBounds,
      modifier = Modifier.fillMaxSize()
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 8.dp, vertical = 10.dp)
    ) {
      // Row 1: Filter | Back Cam | Camera | Music
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
      ) {
        ToolsPanelTileHitbox(
          label = "Filter",
          testTag = "tool_filter",
          modifier = Modifier.weight(1f),
          onClick = {
            if (!isBeautyEnabled) {
              onToggleBeauty(true)
            }
            onSelectTool(LiveDockSheetType.FILTER)
          }
        )
        ToolsPanelTileHitbox(
          label = if (isFrontCamera) "Back Cam" else "Front Cam",
          testTag = "tool_switch_camera",
          modifier = Modifier.weight(1f),
          onClick = {
            if (isOwner) {
              onSwitchCamera()
            } else {
              Toast.makeText(context, "Only the room owner can switch camera.", Toast.LENGTH_SHORT).show()
            }
          }
        )
        ToolsPanelTileHitbox(
          label = if (isCameraEnabled) "Camera" else "Camera OFF",
          testTag = "tool_camera_toggle",
          modifier = Modifier.weight(1f),
          onClick = {
            if (isOwner) {
              onToggleCamera(!isCameraEnabled)
            } else {
              Toast.makeText(context, "Only the room owner can toggle camera.", Toast.LENGTH_SHORT).show()
            }
          }
        )
        ToolsPanelTileHitbox(
          label = "Music",
          testTag = "tool_music",
          modifier = Modifier.weight(1f),
          onClick = {
            onSelectTool(LiveDockSheetType.MUSIC)
          }
        )
      }

      // Row 2: Rooms | Inbox | PK | Share
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
      ) {
        ToolsPanelTileHitbox(
          label = "Rooms",
          testTag = "tool_room_notice",
          modifier = Modifier.weight(1f),
          onClick = {
            onSelectTool(LiveDockSheetType.ROOM_INFO)
          }
        )
        ToolsPanelTileHitbox(
          label = "Inbox",
          testTag = "tool_inbox",
          modifier = Modifier.weight(1f),
          onClick = {
            onSelectTool(LiveDockSheetType.INBOX)
          }
        )
        ToolsPanelTileHitbox(
          label = "PK",
          testTag = "tool_pk",
          modifier = Modifier.weight(1f),
          onClick = {
            if (isOwner) {
              onOpenPkBattle()
            } else {
              Toast.makeText(context, "Only the room owner can start PK Battle.", Toast.LENGTH_SHORT).show()
            }
          }
        )
        ToolsPanelTileHitbox(
          label = "Share",
          testTag = "tool_share",
          modifier = Modifier.weight(1f),
          onClick = {
            onSelectTool(LiveDockSheetType.SHARE)
          }
        )
      }
    }
  }
}

@Composable
private fun ToolsPanelTileHitbox(
  label: String,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.94f else 1f,
    label = "tool_tile_scale"
  )
  Box(
    modifier = modifier
      .fillMaxHeight()
      .padding(3.dp)
      .graphicsLayer {
        scaleX = scale
        scaleY = scale
      }
      .clip(RoundedCornerShape(14.dp))
      .background(if (isPressed) Color.White.copy(alpha = 0.08f) else Color.Transparent)
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        onClick = onClick
      )
      .semantics {
        contentDescription = label
        role = Role.Button
      }
      .testTag(testTag)
  )
}

@Composable
internal fun LipstickFilterIcon(
  isActive: Boolean,
  modifier: Modifier = Modifier
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas

    val lipstickColor = if (isActive) Color(0xFFFF2E7E) else Color(0xFFFF4D8D)
    val lipstickHighlight = Color(0xFFFF9EC3)
    val collarColor = if (isActive) Color(0xFFFDE68A) else Color(0xFFD1D5DB)
    val caseColor = Color(0xFFE5E7EB)

    // Angled lipstick tip
    val tipPath = Path().apply {
      moveTo(w * 0.36f, h * 0.44f)
      lineTo(w * 0.36f, h * 0.22f)
      cubicTo(w * 0.36f, h * 0.14f, w * 0.64f, h * 0.08f, w * 0.64f, h * 0.18f)
      lineTo(w * 0.64f, h * 0.44f)
      close()
    }
    drawPath(tipPath, color = lipstickColor)

    // Specular highlight stripe on tip
    drawLine(
      color = lipstickHighlight,
      start = Offset(w * 0.43f, h * 0.22f),
      end = Offset(w * 0.43f, h * 0.40f),
      strokeWidth = w * 0.06f
    )

    // Metallic middle collar
    drawRoundRect(
      color = collarColor,
      topLeft = Offset(w * 0.31f, h * 0.44f),
      size = androidx.compose.ui.geometry.Size(w * 0.38f, h * 0.13f),
      cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.05f, w * 0.05f)
    )

    // Sleek lower tube base
    drawRoundRect(
      color = caseColor,
      topLeft = Offset(w * 0.27f, h * 0.58f),
      size = androidx.compose.ui.geometry.Size(w * 0.46f, h * 0.32f),
      cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.08f, w * 0.08f)
    )
  }
}

@Composable
private fun FilterDockSheet(
  isBeautyEnabled: Boolean,
  beautyIntensity: Float,
  onToggleBeauty: (Boolean) -> Unit,
  onBeautyIntensityChange: (Float) -> Unit,
  onBack: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 18.dp, vertical = 18.dp)
      .testTag("filter_sheet")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      IconButton(onClick = onBack, modifier = Modifier.size(28.dp)) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = Color.White,
          modifier = Modifier.size(18.dp)
        )
      }
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        LipstickFilterIcon(isActive = isBeautyEnabled, modifier = Modifier.size(22.dp))
        Text(
          text = "Beauty Filter",
          color = Color.White,
          fontSize = 16.sp,
          fontWeight = FontWeight.Bold
        )
      }
      Spacer(modifier = Modifier.size(28.dp))
    }

    Spacer(modifier = Modifier.height(14.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column {
        Text(
          text = "Filter Mode",
          color = Color.White,
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold
        )
        Text(
          text = if (isBeautyEnabled) "Beauty filter is active" else "Beauty filter is off",
          color = Color.White.copy(alpha = 0.55f),
          fontSize = 11.5.sp
        )
      }
      Switch(
        checked = isBeautyEnabled,
        onCheckedChange = onToggleBeauty,
        modifier = Modifier.testTag("filter_mode_switch"),
        colors = SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = Color(0xFFFF2E7E),
          uncheckedThumbColor = Color.White,
          uncheckedTrackColor = Color(0xFF363540)
        )
      )
    }

    Spacer(modifier = Modifier.height(12.dp))

    Text(
      text = "Filter Intensity: ${(beautyIntensity * 100).toInt()}%",
      color = Color.White.copy(alpha = 0.85f),
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium
    )
    Slider(
      value = beautyIntensity,
      onValueChange = { v ->
        if (!isBeautyEnabled) onToggleBeauty(true)
        onBeautyIntensityChange(v)
      },
      valueRange = 0.1f..1.0f,
      colors = SliderDefaults.colors(
        thumbColor = Color(0xFFFF2E7E),
        activeTrackColor = Color(0xFFFF2E7E),
        inactiveTrackColor = Color.White.copy(alpha = 0.16f)
      )
    )

    Spacer(modifier = Modifier.height(6.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
      listOf("Soft" to 0.35f, "Natural" to 0.55f, "Studio" to 0.80f, "Glam" to 1.0f).forEach { (presetName, level) ->
        val selected = isBeautyEnabled && kotlin.math.abs(beautyIntensity - level) < 0.08f
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Color(0x38FF2E7E) else Color.White.copy(alpha = 0.06f))
            .border(
              1.dp,
              if (selected) Color(0xFFFF2E7E) else Color.White.copy(alpha = 0.14f),
              RoundedCornerShape(999.dp)
            )
            .clickable {
              onToggleBeauty(true)
              onBeautyIntensityChange(level)
            }
            .padding(vertical = 7.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = presetName,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    }
  }
}

@Composable
private fun MusicDockSheet(
  currentMusicTitle: String?,
  isMusicPlaying: Boolean,
  musicVolume: Float,
  onSelectMusicTrack: () -> Unit,
  onToggleMusicPlayPause: () -> Unit,
  onStopMusic: () -> Unit,
  onMusicVolumeChange: (Float) -> Unit,
  onBack: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 18.dp, vertical = 18.dp)
      .testTag("music_sheet")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      IconButton(onClick = onBack, modifier = Modifier.size(28.dp)) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = Color.White,
          modifier = Modifier.size(18.dp)
        )
      }
      Text(
        text = "Live Room Music",
        color = Color.White,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold
      )
      Spacer(modifier = Modifier.size(28.dp))
    }

    Spacer(modifier = Modifier.height(12.dp))

    Text(
      text = currentMusicTitle ?: "No music track selected",
      color = if (currentMusicTitle != null) CyanAccent else Color.White.copy(alpha = 0.6f),
      fontSize = 12.5.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )

    Spacer(modifier = Modifier.height(12.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Button(
        onClick = onSelectMusicTrack,
        modifier = Modifier.weight(1f),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D2546)),
        shape = RoundedCornerShape(999.dp)
      ) {
        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color(0xFFE856D9), modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text("Select Music", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
      }
      IconButton(onClick = onToggleMusicPlayPause) {
        Icon(
          imageVector = if (isMusicPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
          contentDescription = "Play or Pause Music",
          tint = CyanAccent
        )
      }
      IconButton(onClick = onStopMusic) {
        Icon(
          imageVector = Icons.Filled.Stop,
          contentDescription = "Stop Music",
          tint = Color(0xFFFF5252)
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = "Volume: ${(musicVolume * 100).toInt()}%",
      color = Color.White.copy(alpha = 0.78f),
      fontSize = 11.5.sp
    )
    Slider(
      value = musicVolume,
      onValueChange = onMusicVolumeChange,
      valueRange = 0f..1f,
      colors = SliderDefaults.colors(
        thumbColor = CyanAccent,
        activeTrackColor = CyanAccent,
        inactiveTrackColor = Color.White.copy(alpha = 0.16f)
      )
    )
  }
}

@Composable
private fun RoomInfoDockSheet(
  roomId: String,
  roomTitle: String,
  roomTag: String,
  roomNotice: String,
  isOwner: Boolean,
  onSave: (newTitle: String, newNotice: String) -> Unit,
  onClose: () -> Unit
) {
  var isEditing by remember { mutableStateOf(false) }
  var titleDraft by remember(roomTitle) { mutableStateOf(roomTitle) }
  var noticeDraft by remember(roomNotice) { mutableStateOf(roomNotice) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 18.dp, vertical = 18.dp)
      .testTag("room_info_sheet"),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .border(0.5.dp, Color.White.copy(alpha = 0.07f))
        .padding(bottom = 12.dp)
    ) {
      Text("Room ID", color = Color.White.copy(alpha = 0.50f), fontSize = 12.sp)
      Spacer(modifier = Modifier.height(4.dp))
      Text(roomId, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .border(0.5.dp, Color.White.copy(alpha = 0.07f))
        .padding(bottom = 12.dp)
    ) {
      Text("Room Title", color = Color.White.copy(alpha = 0.50f), fontSize = 12.sp)
      Spacer(modifier = Modifier.height(4.dp))
      if (isEditing && isOwner) {
        BasicTextField(
          value = titleDraft,
          onValueChange = { titleDraft = it },
          textStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
          cursorBrush = SolidColor(CyanAccent),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
        )
      } else {
        Text(roomTitle, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .border(0.5.dp, Color.White.copy(alpha = 0.07f))
        .padding(bottom = 12.dp)
    ) {
      Text("Room Tag", color = Color.White.copy(alpha = 0.50f), fontSize = 12.sp)
      Spacer(modifier = Modifier.height(6.dp))
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(999.dp))
          .background(Color(0xFF10B981))
          .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
      ) {
        Icon(
          imageVector = Icons.Filled.ChatBubble,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(12.dp)
        )
        Text(
          text = roomTag.ifBlank { "Chat" },
          color = Color.White,
          fontSize = 12.sp,
          fontWeight = FontWeight.Bold
        )
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .border(0.5.dp, Color.White.copy(alpha = 0.07f))
        .padding(bottom = 12.dp)
    ) {
      Text("Room Notice", color = Color.White.copy(alpha = 0.50f), fontSize = 12.sp)
      Spacer(modifier = Modifier.height(4.dp))
      if (isEditing && isOwner) {
        BasicTextField(
          value = noticeDraft,
          onValueChange = { noticeDraft = it },
          textStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium),
          cursorBrush = SolidColor(CyanAccent),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
        )
      } else {
        Text(roomNotice, color = Color.White, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      if (isOwner) {
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFF2B2A33))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(999.dp))
            .clickable {
              if (isEditing) {
                titleDraft = roomTitle
                noticeDraft = roomNotice
              }
              isEditing = !isEditing
            }
            .padding(vertical = 11.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = if (isEditing) "Cancel" else "Edit",
            color = Color.White,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(999.dp))
          .background(PinkCyanGradient)
          .clickable {
            if (isEditing && isOwner) {
              onSave(titleDraft.trim().ifBlank { roomTitle }, noticeDraft.trim().ifBlank { roomNotice })
              isEditing = false
            }
            onClose()
          }
          .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "OK",
          color = Color.White,
          fontSize = 14.5.sp,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}

@Composable
private fun InboxDockSheet(
  notices: List<LiveChatMessageItem>,
  onClose: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 18.dp, vertical = 18.dp)
      .heightIn(min = 210.dp, max = 330.dp)
      .testTag("room_inbox_sheet")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "Room Inbox",
        color = Color.White,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold
      )
      Icon(
        imageVector = Icons.Filled.Close,
        contentDescription = "Close",
        tint = Color.White.copy(alpha = 0.72f),
        modifier = Modifier
          .size(22.dp)
          .clickable { onClose() }
      )
    }
    Spacer(modifier = Modifier.height(12.dp))

    if (notices.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(150.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "No new room inbox messages",
          color = Color.White.copy(alpha = 0.55f),
          fontSize = 13.sp
        )
      }
    } else {
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(notices.reversed(), key = { it.id }) { item ->
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Color.White.copy(alpha = 0.06f))
              .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text(
              text = if (item.isSystemNotice) "📢" else "💬",
              fontSize = 16.sp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
              Text(
                text = if (item.isSystemNotice) "System Notice" else item.senderName,
                color = CyanAccent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
              )
              Text(
                text = item.message,
                color = Color.White,
                fontSize = 12.5.sp
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BeansBagDockSheet(
  userBeans: Long,
  onSend: (beansAmount: Long, qty: Int, extraDuration: Boolean, crossRoomBroadcast: Boolean) -> Unit,
  onClose: () -> Unit
) {
  val context = LocalContext.current
  var selectedBeansAmount by remember { mutableLongStateOf(1_000L) }
  var selectedQty by remember { mutableIntStateOf(5) }
  var increaseGrabTime by remember { mutableStateOf(false) }
  var crossRoomGrab by remember { mutableStateOf(false) }
  var showRulesTip by remember { mutableStateOf(false) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 18.dp, vertical = 18.dp)
      .testTag("beans_bag_sheet")
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Box(
        modifier = Modifier
          .size(24.dp)
          .clip(CircleShape)
          .border(1.dp, Color.White.copy(alpha = 0.40f), CircleShape)
          .clickable { showRulesTip = !showRulesTip },
        contentAlignment = Alignment.Center
      ) {
        Text("?", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "Beans bag",
          color = Color.White,
          fontSize = 16.5.sp,
          fontWeight = FontWeight.Bold
        )
        Text(
          text = "Balance: ${VipSystem.formatCoins(userBeans)} Beans",
          color = Color(0xFFF59E0B),
          fontSize = 11.sp,
          fontWeight = FontWeight.SemiBold
        )
      }
      Icon(
        imageVector = Icons.Filled.Close,
        contentDescription = "Close",
        tint = Color.White.copy(alpha = 0.72f),
        modifier = Modifier
          .size(22.dp)
          .clickable { onClose() }
      )
    }

    if (showRulesTip) {
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "Beans bag deducts real Beans from your balance and broadcasts an interactive reward bag to viewers in the room.",
        color = CyanAccent,
        fontSize = 11.sp
      )
    }

    Spacer(modifier = Modifier.height(14.dp))
    Text("Beans", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
    Text("How much beans do you want to send", color = Color.White.copy(alpha = 0.50f), fontSize = 11.sp)
    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      listOf(1_000L to "1K", 10_000L to "10K", 100_000L to "100K").forEach { (amt, label) ->
        val selected = selectedBeansAmount == amt
        Row(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(999.dp))
            .border(
              1.dp,
              if (selected) CyanAccent else Color.White.copy(alpha = 0.20f),
              RoundedCornerShape(999.dp)
            )
            .clickable { selectedBeansAmount = amt }
            .padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text("🫘", fontSize = 12.sp)
          Spacer(modifier = Modifier.width(5.dp))
          Text(
            text = label,
            color = if (selected) CyanAccent else Color.White.copy(alpha = 0.80f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))
    Text("Quantity", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
    Text("How many users can get this bag", color = Color.White.copy(alpha = 0.50f), fontSize = 11.sp)
    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
      listOf(5, 10, 20).forEach { q ->
        val selected = selectedQty == q
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(999.dp))
            .border(
              1.dp,
              if (selected) CyanAccent else Color.White.copy(alpha = 0.20f),
              RoundedCornerShape(999.dp)
            )
            .clickable { selectedQty = q }
            .padding(vertical = 8.dp),
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = q.toString(),
            color = if (selected) CyanAccent else Color.White.copy(alpha = 0.80f),
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
        Text("Increase grab time", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        Text(
          text = "This option increases duration of beans bag to 1 minute(s) (give users more chance to grab)",
          color = Color.White.copy(alpha = 0.50f),
          fontSize = 10.5.sp,
          lineHeight = 14.sp
        )
      }
      Switch(
        checked = increaseGrabTime,
        onCheckedChange = { increaseGrabTime = it },
        colors = SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = CyanAccent,
          uncheckedThumbColor = Color.White,
          uncheckedTrackColor = Color(0xFF363540)
        )
      )
    }

    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable { crossRoomGrab = false },
      verticalAlignment = Alignment.CenterVertically
    ) {
      RadioButton(
        selected = !crossRoomGrab,
        onClick = { crossRoomGrab = false },
        colors = RadioButtonDefaults.colors(selectedColor = CyanAccent, unselectedColor = Color.White.copy(alpha = 0.55f))
      )
      Text(
        text = "Only this room users can grab beans",
        color = if (!crossRoomGrab) CyanAccent else Color.White.copy(alpha = 0.75f),
        fontSize = 12.5.sp
      )
    }
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable { crossRoomGrab = true },
      verticalAlignment = Alignment.CenterVertically
    ) {
      RadioButton(
        selected = crossRoomGrab,
        onClick = { crossRoomGrab = true },
        colors = RadioButtonDefaults.colors(selectedColor = CyanAccent, unselectedColor = Color.White.copy(alpha = 0.55f))
      )
      Text(
        text = "Grab fans from other rooms for 10,000 beans",
        color = if (crossRoomGrab) CyanAccent else Color.White.copy(alpha = 0.75f),
        fontSize = 12.5.sp
      )
    }

    Spacer(modifier = Modifier.height(14.dp))
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(999.dp))
        .background(PinkCyanGradient)
        .clickable {
          val totalCost = selectedBeansAmount + if (crossRoomGrab) 10_000L else 0L
          if (userBeans < totalCost) {
            Toast.makeText(
              context,
              "Insufficient beans (Need ${VipSystem.formatCoins(totalCost)}, Have ${VipSystem.formatCoins(userBeans)})",
              Toast.LENGTH_SHORT
            ).show()
          } else {
            onSend(totalCost, selectedQty, increaseGrabTime, crossRoomGrab)
            onClose()
          }
        }
        .padding(vertical = 12.dp)
        .testTag("beans_bag_send_btn"),
      contentAlignment = Alignment.Center
    ) {
      Text("Send", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
    }
  }
}

@Composable
internal fun GiftRecordDockSheet(
  hostUserId: String
) {
  val context = LocalContext.current
  val updateSignal by LiveRecordStorage.updateNotifier.collectAsState()
  val records = remember(hostUserId, updateSignal) {
    LiveRecordStorage.getAllGifts(context, hostUserId).sortedByDescending { it.timestamp }
  }
  val sdf = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 250.dp, max = 360.dp)
      .padding(horizontal = 18.dp, vertical = 20.dp)
      .testTag("gift_record_sheet"),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    if (records.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(220.dp),
        contentAlignment = Alignment.Center
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Canvas(modifier = Modifier.size(64.dp)) {
            val w = size.width
            val h = size.height
            drawRoundRect(
              color = Color(0xFFFACC15),
              topLeft = Offset(w * 0.22f, h * 0.40f),
              size = androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.38f),
              cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
            )
            val lid = Path().apply {
              moveTo(w * 0.22f, h * 0.40f)
              lineTo(w * 0.50f, h * 0.53f)
              lineTo(w * 0.78f, h * 0.40f)
              lineTo(w * 0.50f, h * 0.28f)
              close()
            }
            drawPath(lid, color = Color(0xFFFEF08A))
            drawCircle(Color.White, radius = w * 0.05f, center = Offset(w * 0.50f, h * 0.16f))
          }
          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = "No gifts yet",
            color = Color.White,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "No rush! The fans love you",
            color = Color.White.copy(alpha = 0.50f),
            fontSize = 12.sp
          )
        }
      }
    } else {
      Text(
        text = "Gift Record (${records.size})",
        color = Color.White,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
          .fillMaxWidth()
          .padding(bottom = 10.dp)
      )
      LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(records, key = { it.giftEventId }) { rec ->
          val senderName = remember(rec.senderUserId) {
            UserProfileStorage.getProfileForUser(context, rec.senderUserId).username.ifBlank { rec.senderUserId }
          }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(Color.White.copy(alpha = 0.06f))
              .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "$senderName → ${rec.giftName} x${rec.quantity}",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Text(
                text = sdf.format(Date(rec.timestamp)),
                color = Color.White.copy(alpha = 0.50f),
                fontSize = 10.5.sp
              )
            }
            Text(
              text = "💎 ${VipSystem.formatCoins(rec.coinCost)}",
              color = Color(0xFFFBBF24),
              fontSize = 12.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RoomSkinDockSheet(
  activeUserId: String,
  activeRoomSkinId: String,
  onSelectRoomSkin: (skinId: String) -> Unit
) {
  val context = LocalContext.current
  var selectedTab by remember { mutableStateOf("mine") }
  val storeThemes = remember {
    StoreCenterStorage.getActiveItemsByCategory(context, "THEME")
  }
  val ownedThemes = remember(activeUserId, selectedTab) {
    StoreCenterStorage.getOwnedItems(context, activeUserId)
      .filter { !it.isExpired && it.category.equals("THEME", true) }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .height(320.dp)
      .padding(horizontal = 16.dp, vertical = 14.dp)
      .testTag("room_skin_sheet")
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .border(0.5.dp, Color.White.copy(alpha = 0.06f))
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .clickable { selectedTab = "mine" }
          .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(
          text = "Mine",
          color = if (selectedTab == "mine") CyanAccent else Color.White.copy(alpha = 0.60f),
          fontSize = 14.sp,
          fontWeight = if (selectedTab == "mine") FontWeight.Bold else FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
          modifier = Modifier
            .width(20.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selectedTab == "mine") CyanAccent else Color.Transparent)
        )
      }
      Column(
        modifier = Modifier
          .weight(1f)
          .clickable { selectedTab = "store" }
          .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Text(
          text = "Store",
          color = if (selectedTab == "store") CyanAccent else Color.White.copy(alpha = 0.60f),
          fontSize = 14.sp,
          fontWeight = if (selectedTab == "store") FontWeight.Bold else FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
          modifier = Modifier
            .width(20.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (selectedTab == "store") CyanAccent else Color.Transparent)
        )
      }
    }

    if (selectedTab == "mine") {
      if (ownedThemes.isEmpty() && activeRoomSkinId.isBlank()) {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(top = 48.dp, bottom = 6.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween
        ) {
          Text(
            text = "Insufficient skins available",
            color = Color.White.copy(alpha = 0.60f),
            fontSize = 13.5.sp
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .border(0.5.dp, Color.White.copy(alpha = 0.06f))
              .clickable { selectedTab = "store" }
              .padding(top = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Text("See more", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Icon(
              imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp)
            )
          }
        }
      } else {
        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          modifier = Modifier.fillMaxSize().padding(top = 12.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          item {
            val isDefault = activeRoomSkinId.isBlank() || activeRoomSkinId == "live_skin_neon_violet"
            Box(
              modifier = Modifier
                .height(82.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(LiveRoomSkinPresets.first().colors))
                .border(1.dp, if (isDefault) CyanAccent else Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                .clickable { onSelectRoomSkin("") }
                .padding(10.dp),
              contentAlignment = Alignment.BottomStart
            ) {
              Text("Default Neon", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
          }
          items(ownedThemes, key = { it.itemId }) { owned ->
            val storeItem = storeThemes.firstOrNull { it.id == owned.itemId }
            val isApplied = activeRoomSkinId == owned.itemId
            Box(
              modifier = Modifier
                .height(82.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF282040))
                .border(1.dp, if (isApplied) CyanAccent else Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                .clickable { onSelectRoomSkin(owned.itemId) }
                .padding(10.dp),
              contentAlignment = Alignment.BottomStart
            ) {
              Text(
                text = storeItem?.name ?: owned.itemId,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
              )
            }
          }
        }
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().padding(top = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        items(LiveRoomSkinPresets, key = { it.id }) { preset ->
          val isOwned = preset.priceDiamonds == 0L || StoreCenterStorage.hasItem(context, preset.id, activeUserId)
          val isActive = activeRoomSkinId == preset.id
          Box(
            modifier = Modifier
              .height(92.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(Brush.verticalGradient(preset.colors))
              .border(
                1.2.dp,
                if (isActive) CyanAccent else Color.White.copy(alpha = 0.18f),
                RoundedCornerShape(14.dp)
              )
              .clickable {
                if (isOwned) {
                  onSelectRoomSkin(preset.id)
                } else {
                  val syntheticItem = StoreItem(
                    id = preset.id,
                    category = "THEME",
                    name = preset.name,
                    durationText = "7 DAY",
                    durationDays = 7,
                    coinPrice = preset.priceDiamonds,
                    diamondPrice = preset.priceDiamonds
                  )
                  when (val res = StoreCenterStorage.purchaseItem(context, syntheticItem, activeUserId)) {
                    is PurchaseResult.Success -> {
                      onSelectRoomSkin(preset.id)
                      Toast.makeText(context, "${preset.name} applied!", Toast.LENGTH_SHORT).show()
                    }
                    is PurchaseResult.InsufficientCoins -> {
                      Toast.makeText(
                        context,
                        "Need ${VipSystem.formatCoins(res.price)} Diamonds for ${preset.name}",
                        Toast.LENGTH_SHORT
                      ).show()
                    }
                    is PurchaseResult.Error -> {
                      Toast.makeText(context, res.message, Toast.LENGTH_SHORT).show()
                    }
                  }
                }
              }
              .padding(10.dp)
          ) {
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.SpaceBetween
            ) {
              Text(preset.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
              Text(
                text = when {
                  isActive -> "Active"
                  isOwned -> "Apply"
                  else -> "💎 ${VipSystem.formatCoins(preset.priceDiamonds)}"
                },
                color = if (isActive) CyanAccent else Color(0xFFFBBF24),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
        items(storeThemes, key = { it.id }) { themeItem ->
          val isOwned = StoreCenterStorage.hasItem(context, themeItem.id, activeUserId)
          Box(
            modifier = Modifier
              .height(92.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(Color(0xFF282040))
              .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
              .clickable {
                if (isOwned) {
                  onSelectRoomSkin(themeItem.id)
                } else {
                  when (StoreCenterStorage.purchaseItem(context, themeItem, activeUserId)) {
                    is PurchaseResult.Success -> onSelectRoomSkin(themeItem.id)
                    is PurchaseResult.InsufficientCoins ->
                      Toast.makeText(context, "Insufficient Diamonds", Toast.LENGTH_SHORT).show()
                    is PurchaseResult.Error -> {}
                  }
                }
              }
              .padding(10.dp)
          ) {
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.SpaceBetween
            ) {
              Text(themeItem.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
              Text(
                text = if (isOwned) "Apply" else "💎 ${VipSystem.formatCoins(themeItem.diamondPrice)}",
                color = Color(0xFFFBBF24),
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

@Composable
private fun ShareDockSheet(
  roomId: String,
  roomTitle: String,
  hostName: String,
  onClose: () -> Unit
) {
  val context = LocalContext.current
  val shareMessage = "Join $hostName's Live Room \"$roomTitle\" (Room ID: $roomId)!"

  fun launchShareIntent(targetPackage: String? = null) {
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, roomTitle)
      putExtra(Intent.EXTRA_TEXT, shareMessage)
      if (!targetPackage.isNullOrBlank()) {
        setPackage(targetPackage)
      }
    }
    try {
      context.startActivity(
        if (targetPackage == null) Intent.createChooser(intent, "Share Live Room") else intent
      )
      onClose()
    } catch (_: Throwable) {
      try {
        context.startActivity(
          Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_TEXT, shareMessage)
            },
            "Share Live Room"
          )
        )
        onClose()
      } catch (_: Throwable) {
        Toast.makeText(context, "Share unavailable on this device.", Toast.LENGTH_SHORT).show()
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 18.dp)
      .testTag("share_sheet")
  ) {
    Text(
      text = "Share to",
      color = Color.White,
      fontSize = 16.sp,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(18.dp))

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
      ShareCircleTile("WhatsApp", Color(0xFF22C55E), Icons.Filled.ChatBubble, Modifier.weight(1f)) {
        launchShareIntent("com.whatsapp")
      }
      ShareCircleTile("SK Friends", Color(0xFF8B5CF6), Icons.Filled.Person, Modifier.weight(1f)) {
        launchShareIntent(null)
      }
      ShareCircleTile("SK Squad", Color(0xFFC084FC), Icons.Filled.People, Modifier.weight(1f)) {
        launchShareIntent(null)
      }
      ShareCircleTile("Facebook", Color(0xFF2563EB), Icons.Filled.Share, Modifier.weight(1f)) {
        launchShareIntent("com.facebook.katana")
      }
    }
    Spacer(modifier = Modifier.height(18.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
      ShareCircleTile("Instagram", Color(0xFFEC4899), Icons.Filled.Share, Modifier.weight(1f)) {
        launchShareIntent("com.instagram.android")
      }
      ShareCircleTile("Messenger", Color(0xFF0EA5E9), Icons.Filled.Forum, Modifier.weight(1f)) {
        launchShareIntent("com.facebook.orca")
      }
      ShareCircleTile("Copy link", Color(0xFF9CA3AF), Icons.Filled.ContentCopy, Modifier.weight(1f)) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Live Room Link", shareMessage))
        Toast.makeText(context, "Copied: $roomId", Toast.LENGTH_SHORT).show()
        onClose()
      }
      ShareCircleTile("More", Color(0xFF9CA3AF), Icons.Filled.MoreHoriz, Modifier.weight(1f)) {
        launchShareIntent(null)
      }
    }
  }
}

@Composable
private fun ShareCircleTile(
  label: String,
  bgColor: Color,
  icon: ImageVector,
  modifier: Modifier = Modifier,
  onClick: () -> Unit
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) {
    Box(
      modifier = Modifier
        .size(48.dp)
        .clip(CircleShape)
        .background(bgColor),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = Color.White,
        modifier = Modifier.size(22.dp)
      )
    }
    Text(
      text = label,
      color = Color.White.copy(alpha = 0.85f),
      fontSize = 11.sp,
      fontWeight = FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
private fun EffectDockSheet(
  settings: LiveRoomEffectSettings,
  onUpdate: (LiveRoomEffectSettings) -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 18.dp, vertical = 18.dp)
      .testTag("effect_sheet")
  ) {
    Text(
      text = "Effect",
      color = Color.White,
      fontSize = 16.sp,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
      modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(16.dp))

    EffectToggleRow("Gift Effect", settings.giftEffect) {
      onUpdate(settings.copy(giftEffect = it))
    }
    EffectToggleRow("Gift Sound", settings.giftSound) {
      onUpdate(settings.copy(giftSound = it))
    }
    EffectToggleRow("Entrance Effect", settings.entranceEffect) {
      onUpdate(settings.copy(entranceEffect = it))
    }
    EffectToggleRow("Entrance Sound", settings.entranceSound) {
      onUpdate(settings.copy(entranceSound = it))
    }

    Spacer(modifier = Modifier.height(12.dp))
    Text(
      text = "Note: Above special effects will not appear in the app after being turned off. Using these special effects results in better user experience",
      color = Color.White.copy(alpha = 0.45f),
      fontSize = 11.sp,
      lineHeight = 15.sp
    )
  }
}

@Composable
private fun EffectToggleRow(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = label,
      color = Color.White,
      fontSize = 14.sp,
      fontWeight = FontWeight.Medium
    )
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = CyanAccent,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = Color(0xFF363540)
      )
    )
  }
}
