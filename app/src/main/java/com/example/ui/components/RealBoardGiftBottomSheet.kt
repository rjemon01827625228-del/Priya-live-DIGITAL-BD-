package com.example.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.storage.LocalImageStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.VipSystem

// -----------------------------------------------------------------------------
// DATA MODELS FOR REAL BOARD GIFT SYSTEM
// -----------------------------------------------------------------------------
data class RealGiftRecipient(
  val userId: String,
  val username: String,
  val avatarUri: String?,
  val frameId: String? = null,
  val frameUrl: String? = null,
  val isHost: Boolean = false,
  val seatNumber: Int? = null
)

data class RealBoardGift(
  val id: String,
  val name: String,
  val emoji: String,
  val priceDiamonds: Long,
  val formattedPrice: String,
  val category: String = "Popular",
  val webpAssetPath: String = "",
  val thumbAssetPath: String = "",
  val isVideoGift: Boolean = true,
  val videoRawResId: Int? = null,
  val videoUri: String = ""
)

val RealBoardGiftsCatalog = listOf(
  // 7 User-Uploaded Full-Screen Video Gifts ("Video" category + "All", Free for easy testing)
  RealBoardGift(
    id = "gift_video_01",
    name = "Red Saree Queen",
    emoji = "💃",
    priceDiamonds = 0L,
    formattedPrice = "Free",
    category = "Video",
    thumbAssetPath = "gifts/thumbs/gift_video_01.png",
    isVideoGift = true,
    videoRawResId = R.raw.gift_video_01
  ),
  RealBoardGift(
    id = "gift_video_02",
    name = "Grand Spotlight",
    emoji = "🎬",
    priceDiamonds = 0L,
    formattedPrice = "Free",
    category = "Video",
    thumbAssetPath = "gifts/thumbs/gift_video_02.png",
    isVideoGift = true,
    videoRawResId = R.raw.gift_video_02
  ),
  RealBoardGift(
    id = "gift_video_03",
    name = "Royal Celebration",
    emoji = "✨",
    priceDiamonds = 0L,
    formattedPrice = "Free",
    category = "Video",
    thumbAssetPath = "gifts/thumbs/gift_video_03.png",
    isVideoGift = true,
    videoRawResId = R.raw.gift_video_03
  ),
  RealBoardGift(
    id = "gift_video_04",
    name = "Galaxy Dance",
    emoji = "🌟",
    priceDiamonds = 0L,
    formattedPrice = "Free",
    category = "Video",
    thumbAssetPath = "gifts/thumbs/gift_video_04.png",
    isVideoGift = true,
    videoRawResId = R.raw.gift_video_04
  ),
  RealBoardGift(
    id = "gift_video_05",
    name = "Golden Stage",
    emoji = "🏆",
    priceDiamonds = 0L,
    formattedPrice = "Free",
    category = "Video",
    thumbAssetPath = "gifts/thumbs/gift_video_05.png",
    isVideoGift = true,
    videoRawResId = R.raw.gift_video_05
  ),
  RealBoardGift(
    id = "gift_video_06",
    name = "Starlight Show",
    emoji = "🎆",
    priceDiamonds = 0L,
    formattedPrice = "Free",
    category = "Video",
    thumbAssetPath = "gifts/thumbs/gift_video_06.png",
    isVideoGift = true,
    videoRawResId = R.raw.gift_video_06
  ),
  RealBoardGift(
    id = "gift_video_07",
    name = "Diamond Legend",
    emoji = "👑",
    priceDiamonds = 0L,
    formattedPrice = "Free",
    category = "Video",
    thumbAssetPath = "gifts/thumbs/gift_video_07.png",
    isVideoGift = true,
    videoRawResId = R.raw.gift_video_07
  ),
  // 16 User-Provided Animated WebP Gifts (1K - 5K, with Gift #3 priced at 1M)
  RealBoardGift(
    id = "gift_01",
    name = "Ocean Dolphin",
    emoji = "🐬",
    priceDiamonds = 1_000L,
    formattedPrice = VipSystem.formatCoins(1_000L),
    category = "Popular",
    webpAssetPath = "gifts/gift_01.webp",
    thumbAssetPath = "gifts/thumbs/gift_01.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_02",
    name = "Sweet Cupid",
    emoji = "💘",
    priceDiamonds = 1_500L,
    formattedPrice = VipSystem.formatCoins(1_500L),
    category = "Romantic",
    webpAssetPath = "gifts/gift_02.webp",
    thumbAssetPath = "gifts/thumbs/gift_02.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_03",
    name = "Love Supercar",
    emoji = "🚗",
    priceDiamonds = 1_000_000L,
    formattedPrice = VipSystem.formatCoins(1_000_000L),
    category = "Luxury",
    webpAssetPath = "gifts/gift_03.webp",
    thumbAssetPath = "gifts/thumbs/gift_03.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_04",
    name = "Sakura Meteor",
    emoji = "🌸",
    priceDiamonds = 2_000L,
    formattedPrice = VipSystem.formatCoins(2_000L),
    category = "Romantic",
    webpAssetPath = "gifts/gift_04.webp",
    thumbAssetPath = "gifts/thumbs/gift_04.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_05",
    name = "Sky Castle",
    emoji = "🏰",
    priceDiamonds = 2_000L,
    formattedPrice = VipSystem.formatCoins(2_000L),
    category = "Luxury",
    webpAssetPath = "gifts/gift_05.webp",
    thumbAssetPath = "gifts/thumbs/gift_05.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_06",
    name = "Crystal Heels",
    emoji = "👠",
    priceDiamonds = 2_500L,
    formattedPrice = VipSystem.formatCoins(2_500L),
    category = "Popular",
    webpAssetPath = "gifts/gift_06.webp",
    thumbAssetPath = "gifts/thumbs/gift_06.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_07",
    name = "Blue Rose Heart",
    emoji = "💙",
    priceDiamonds = 2_500L,
    formattedPrice = VipSystem.formatCoins(2_500L),
    category = "Romantic",
    webpAssetPath = "gifts/gift_07.webp",
    thumbAssetPath = "gifts/thumbs/gift_07.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_08",
    name = "Cloud Romance",
    emoji = "☁️",
    priceDiamonds = 3_000L,
    formattedPrice = VipSystem.formatCoins(3_000L),
    category = "Romantic",
    webpAssetPath = "gifts/gift_08.webp",
    thumbAssetPath = "gifts/thumbs/gift_08.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_09",
    name = "Golden Butterfly",
    emoji = "🦋",
    priceDiamonds = 3_000L,
    formattedPrice = VipSystem.formatCoins(3_000L),
    category = "Popular",
    webpAssetPath = "gifts/gift_09.webp",
    thumbAssetPath = "gifts/thumbs/gift_09.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_10",
    name = "Crescent Star",
    emoji = "🌙",
    priceDiamonds = 3_500L,
    formattedPrice = VipSystem.formatCoins(3_500L),
    category = "Popular",
    webpAssetPath = "gifts/gift_10.webp",
    thumbAssetPath = "gifts/thumbs/gift_10.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_11",
    name = "Ocean Swing",
    emoji = "🧜",
    priceDiamonds = 3_500L,
    formattedPrice = VipSystem.formatCoins(3_500L),
    category = "Popular",
    webpAssetPath = "gifts/gift_11.webp",
    thumbAssetPath = "gifts/thumbs/gift_11.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_12",
    name = "Magic Night",
    emoji = "🎃",
    priceDiamonds = 4_000L,
    formattedPrice = VipSystem.formatCoins(4_000L),
    category = "Luxury",
    webpAssetPath = "gifts/gift_12.webp",
    thumbAssetPath = "gifts/thumbs/gift_12.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_13",
    name = "Deep Sea Bubble",
    emoji = "🫧",
    priceDiamonds = 4_000L,
    formattedPrice = VipSystem.formatCoins(4_000L),
    category = "Popular",
    webpAssetPath = "gifts/gift_13.webp",
    thumbAssetPath = "gifts/thumbs/gift_13.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_14",
    name = "Heart Balloon",
    emoji = "🎈",
    priceDiamonds = 4_500L,
    formattedPrice = VipSystem.formatCoins(4_500L),
    category = "Romantic",
    webpAssetPath = "gifts/gift_14.webp",
    thumbAssetPath = "gifts/thumbs/gift_14.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_15",
    name = "Royal Carriage",
    emoji = "👑",
    priceDiamonds = 4_500L,
    formattedPrice = VipSystem.formatCoins(4_500L),
    category = "Luxury",
    webpAssetPath = "gifts/gift_15.webp",
    thumbAssetPath = "gifts/thumbs/gift_15.png",
    isVideoGift = false
  ),
  RealBoardGift(
    id = "gift_16",
    name = "Thunder Dragon",
    emoji = "🐉",
    priceDiamonds = 5_000L,
    formattedPrice = VipSystem.formatCoins(5_000L),
    category = "Luxury",
    webpAssetPath = "gifts/gift_16.webp",
    thumbAssetPath = "gifts/thumbs/gift_16.png",
    isVideoGift = false
  )
)

/**
 * HALF-SCREEN BOTTOM SHEET GIFT INTERFACE (Party Board & Live Stream Board)
 *
 * Rules:
 * - Half-screen height from bottom (~58% height). Current Board remains visible above.
 * - Top participant area shows ONLY real users present on the board (without Host badge).
 * - Includes Video category alongside All, Popular, Luxury, Romantic.
 * - Real sender balance check & real deduction.
 * - Multiplier combo support (x1, x10, x66, x99, x520, x1314).
 */
@Composable
fun RealBoardGiftBottomSheet(
  realRecipients: List<RealGiftRecipient>,
  currentUserBalance: Long,
  onDismiss: () -> Unit,
  onSendGift: (recipient: RealGiftRecipient, gift: RealBoardGift, quantity: Int, totalCost: Long) -> Unit,
  onOpenRecharge: () -> Unit = {},
  initialRecipientUserId: String? = null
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
      val hasSvgaThumb = SvgaCodec.isSvgaMediaSource(vg.imageUri)
      val hasVideoOrSvga = vg.videoUri.isNotBlank() || vg.category.equals("Video", ignoreCase = true) || hasSvgaThumb
      RealBoardGift(
        id = vg.giftId,
        name = vg.name,
        emoji = vg.emoji,
        priceDiamonds = vg.priceDiamonds,
        formattedPrice = VipSystem.formatCoins(vg.priceDiamonds),
        category = vg.category,
        webpAssetPath = if (hasSvgaThumb && vg.videoUri.isBlank()) vg.imageUri else "",
        thumbAssetPath = vg.imageUri,
        isVideoGift = hasVideoOrSvga,
        videoUri = vg.videoUri
      )
    }
    visibleBuiltIns + extra
  }

  var selectedRecipientId by remember(realRecipients, initialRecipientUserId) {
    mutableStateOf(
      initialRecipientUserId?.takeIf { targetId -> realRecipients.any { it.userId == targetId } }
        ?: realRecipients.firstOrNull()?.userId
        ?: ""
    )
  }
  var selectedGiftId by remember { mutableStateOf(allCatalogGifts.firstOrNull()?.id ?: "") }
  var selectedCategory by remember { mutableStateOf("All") }
  var comboQuantity by remember { mutableIntStateOf(1) }
  var showComboDropdown by remember { mutableStateOf(false) }

  val comboOptions = listOf(1, 10, 66, 99, 520, 1314)
  val categories = remember(dynamicCategories) {
    val customOrdered = dynamicCategories.map { it.name }.filter { it.isNotBlank() && !it.equals("All", ignoreCase = true) }
    val defaults = listOf("Video", "Popular", "Luxury", "Romantic")
    (listOf("All", "Video") + customOrdered + defaults).distinctBy { it.lowercase() }
  }

  val filteredGifts = remember(selectedCategory, allCatalogGifts) {
    when (selectedCategory) {
      "All" -> allCatalogGifts
      "Video" -> allCatalogGifts.filter { it.videoRawResId != null || it.videoUri.isNotBlank() || it.isVideoGift }
      else -> allCatalogGifts.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }
  }

  LaunchedEffect(selectedCategory, filteredGifts) {
    if (filteredGifts.none { it.id == selectedGiftId }) {
      selectedGiftId = filteredGifts.firstOrNull()?.id ?: ""
    }
  }

  val selectedGift: RealBoardGift? = remember(selectedGiftId, filteredGifts) {
    filteredGifts.find { it.id == selectedGiftId } ?: filteredGifts.firstOrNull()
  }

  val selectedRecipient = remember(selectedRecipientId, realRecipients) {
    realRecipients.find { it.userId == selectedRecipientId } ?: realRecipients.firstOrNull()
  }

  val profileVersion by UserProfileStorage.profileUpdateSignal.collectAsState()
  val isGuestAccount = remember(profileVersion) {
    UserProfileStorage.isGuestUser(context)
  }
  fun isFreeGift(gift: RealBoardGift?): Boolean {
    if (gift == null) return false
    return isGuestAccount || gift.isVideoGift || gift.videoRawResId != null || gift.videoUri.isNotBlank() || gift.priceDiamonds <= 0L
  }
  val totalCost = if (isFreeGift(selectedGift)) 0L else (selectedGift?.priceDiamonds ?: 0L) * comboQuantity
  val activeGiftingExp = remember(profileVersion) {
    UserProfileStorage.getGiftingExp(context)
  }
  val levelInfo = remember(activeGiftingExp) {
    LevelSystem.getProgressInfo(activeGiftingExp)
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
      dismissOnClickOutside = true
    )
  ) {
    BottomSheetModalDialogContainer(onDismiss = onDismiss) {
      val responsiveBottomPadding = rememberResponsiveNavigationBarPadding(extraBottomSpacing = 8.dp)
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 380.dp)
          .fillMaxHeight(0.66f)
          .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 0.dp, bottomEnd = 0.dp))
          .testTag("gift_bottom_sheet"),
        color = Color(0xFF04021E),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 0.dp, bottomEnd = 0.dp),
        shadowElevation = 0.dp
      ) {
        Box(modifier = Modifier.fillMaxSize()) {
          Image(
            painter = painterResource(id = R.drawable.bg_gift_panel_frame),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize()
          )

          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = responsiveBottomPadding)
          ) {
            // 1. REAL APP LEVEL HEADER ROW + CLOSE BUTTON
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
              ProfileLevelBadge(
                level = levelInfo.currentLevel,
                height = 24.dp
              )

              BoxWithConstraints(
                modifier = Modifier
                  .weight(1f)
                  .height(14.dp),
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
                  height = 20.dp
                )
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = null,
                  tint = Color.White.copy(alpha = 0.88f),
                  modifier = Modifier.size(13.dp)
                )
              }

              IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp)
              ) {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Close Gifts",
                  tint = Color.White.copy(alpha = 0.85f),
                  modifier = Modifier.size(16.dp)
                )
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // -------------------------------------------------------------------
            // 2. TOP PARTICIPANT AREA: REAL BOARD USERS ONLY (No Host text badge)
            // -------------------------------------------------------------------
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = "To:",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
              )
              Spacer(modifier = Modifier.width(8.dp))

              if (realRecipients.isEmpty()) {
                Text(
                  text = "No other users on board",
                  color = Color(0x99FFFFFF),
                  fontSize = 11.sp
                )
              } else {
                LazyRow(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  items(realRecipients, key = { it.userId }) { recipient ->
                    val isSelected = recipient.userId == selectedRecipientId
                    Column(
                      horizontalAlignment = Alignment.CenterHorizontally,
                      modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { selectedRecipientId = recipient.userId }
                        .padding(horizontal = 3.dp, vertical = 2.dp)
                        .testTag("gift_recipient_${recipient.userId}")
                    ) {
                      Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center
                      ) {
                        Box(
                          modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A2463))
                            .border(
                              width = if (isSelected) 2.2.dp else 1.2.dp,
                              brush = Brush.linearGradient(
                                if (isSelected) listOf(Color(0xFF00E5FF), Color(0xFFFF0099))
                                else listOf(Color(0x8838BDF8), Color(0x88A855F7))
                              ),
                              shape = CircleShape
                            ),
                          contentAlignment = Alignment.Center
                        ) {
                          if (!recipient.avatarUri.isNullOrBlank()) {
                            val resolvedAvatar = LocalImageStorage.resolveImageModel(
                              context = context,
                              candidateUri = recipient.avatarUri,
                              imageType = LocalImageStorage.ImageType.PROFILE,
                              entityId = recipient.userId,
                              defaultFallbackRes = com.erlive.app.R.drawable.img_profile_max
                            )
                            AsyncImage(
                              model = resolvedAvatar,
                              contentDescription = recipient.username,
                              contentScale = ContentScale.Crop,
                              modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                            )
                          } else {
                            Text(
                              text = recipient.username.take(1).uppercase(),
                              color = Color.White,
                              fontSize = 13.sp,
                              fontWeight = FontWeight.Bold
                            )
                          }
                        }

                        if (!recipient.isHost && recipient.seatNumber != null) {
                          Box(
                            modifier = Modifier
                              .align(Alignment.BottomCenter)
                              .clip(RoundedCornerShape(6.dp))
                              .background(Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFF0091EA))))
                              .padding(horizontal = 4.dp, vertical = 0.5.dp)
                          ) {
                            Text(
                              text = "No.${recipient.seatNumber}",
                              color = Color.Black,
                              fontSize = 7.5.sp,
                              fontWeight = FontWeight.Black
                            )
                          }
                        }
                      }

                      Spacer(modifier = Modifier.height(2.dp))
                      Text(
                        text = recipient.username,
                        color = if (isSelected) Color(0xFF00E5FF) else Color(0xCCFFFFFF),
                        fontSize = 9.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                      )
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // -------------------------------------------------------------------
            // 3. CATEGORY TABS & REAL SENDER BALANCE PILL
            // -------------------------------------------------------------------
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically
            ) {
              LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                items(categories, key = { it }) { cat ->
                  val isCatSelected = selectedCategory == cat
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(999.dp))
                      .background(
                        brush = if (isCatSelected) {
                          Brush.horizontalGradient(listOf(Color(0xFFD500F9), Color(0xFF7C4DFF)))
                        } else {
                          SolidColor(Color(0xCC0D0A2E))
                        }
                      )
                      .border(
                        width = if (isCatSelected) 1.2.dp else 1.dp,
                        color = if (isCatSelected) Color.White.copy(alpha = 0.85f) else Color(0x8838BDF8),
                        shape = RoundedCornerShape(999.dp)
                      )
                      .clickable { selectedCategory = cat }
                      .padding(horizontal = 10.dp, vertical = 4.dp)
                      .testTag("gift_category_$cat")
                  ) {
                    Text(
                      text = cat,
                      color = Color.White,
                      fontSize = 10.5.sp,
                      fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.SemiBold,
                      maxLines = 1
                    )
                  }
                }
              }

              Spacer(modifier = Modifier.width(8.dp))

              // Real User Balance Pill with Recharge '+' Button
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .background(Color(0xCC0B0C38))
                  .border(1.2.dp, Color(0xFF00E5FF), RoundedCornerShape(999.dp))
                  .clickable { onOpenRecharge() }
                  .padding(horizontal = 7.dp, vertical = 3.dp)
              ) {
                Image(
                  painter = painterResource(id = R.drawable.ic_gift_panel_diamond),
                  contentDescription = "Diamonds",
                  modifier = Modifier.size(14.dp),
                  contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = VipSystem.formatCoins(currentUserBalance),
                  color = Color.White,
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(5.dp))
                Box(
                  modifier = Modifier
                    .size(17.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFFFF0099), Color(0xFF9333EA)))),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Recharge",
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // -------------------------------------------------------------------
            // 4. GIFTS GRID (Smooth 4-column grid matching alternating neon cards)
            // -------------------------------------------------------------------
            if (filteredGifts.isEmpty()) {
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .weight(1f)
                  .testTag("gift_empty_state"),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = "No gifts available",
                  color = Color(0x99FFFFFF),
                  fontSize = 13.sp,
                  fontWeight = FontWeight.Medium
                )
              }
            } else {
              LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("gift_grid")
              ) {
                itemsIndexed(filteredGifts, key = { _, gift -> gift.id }) { index, gift ->
                  val isSelected = gift.id == selectedGift?.id
                  val giftIsFree = isFreeGift(gift)
                  val canAfford = giftIsFree || currentUserBalance >= gift.priceDiamonds
                  val isBlueAccent = ((index / 4) + (index % 4)) % 2 == 0
                  val cardBorderColor = if (isBlueAccent) Color(0xFF00E5FF) else Color(0xFFFF1A9B)

                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(14.dp))
                      .background(
                        if (isSelected) {
                          Brush.verticalGradient(listOf(Color(0xFF2B1268), Color(0xFF53096B)))
                        } else if (isBlueAccent) {
                          Brush.verticalGradient(listOf(Color(0xEE08184D), Color(0xEE0A2768)))
                        } else {
                          Brush.verticalGradient(listOf(Color(0xEE2C064A), Color(0xEE4A085F)))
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
                      .clickable { selectedGiftId = gift.id }
                      .padding(vertical = 6.dp, horizontal = 4.dp)
                      .testTag("gift_card_${gift.id}"),
                    contentAlignment = Alignment.Center
                  ) {
                    Column(
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center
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
                        val cardSvgaSource = when {
                          SvgaCodec.isSvgaMediaSource(gift.thumbAssetPath) -> gift.thumbAssetPath
                          gift.thumbAssetPath.isBlank() && SvgaCodec.isSvgaMediaSource(gift.videoUri) -> gift.videoUri
                          else -> null
                        }
                        if (cardSvgaSource != null) {
                          SvgaAnimationPlayer(
                            source = cardSvgaSource,
                            contentDescription = gift.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(0.92f).clip(RoundedCornerShape(10.dp))
                          )
                        } else if (gift.thumbAssetPath.isNotBlank()) {
                          val thumbModel = if (
                            gift.thumbAssetPath.startsWith("gifts/") ||
                            gift.thumbAssetPath.startsWith("svip/")
                          ) {
                            "file:///android_asset/${gift.thumbAssetPath}"
                          } else {
                            gift.thumbAssetPath
                          }
                          val useCrop = gift.videoRawResId != null ||
                            gift.videoUri.isNotBlank() ||
                            gift.thumbAssetPath.startsWith("file://") ||
                            gift.thumbAssetPath.startsWith("content://") ||
                            gift.thumbAssetPath.startsWith("http")
                          AsyncImage(
                            model = thumbModel,
                            contentDescription = gift.name,
                            contentScale = if (useCrop) ContentScale.Crop else ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(0.92f).clip(RoundedCornerShape(10.dp))
                          )
                        } else {
                          Text(
                            text = gift.emoji,
                            fontSize = 24.sp
                          )
                        }
                      }

                      Spacer(modifier = Modifier.height(3.dp))
                      Text(
                        text = gift.name,
                        color = Color.White,
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        style = androidx.compose.ui.text.TextStyle(
                          platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                        ),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                      )
                      Spacer(modifier = Modifier.height(2.dp))
                      val displayPrice = if (giftIsFree) {
                        "Free"
                      } else {
                        gift.formattedPrice.ifBlank { VipSystem.formatCoins(gift.priceDiamonds) }
                      }
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                        modifier = Modifier.testTag("gift_price_${gift.id}")
                      ) {
                        Image(
                          painter = painterResource(id = R.drawable.ic_gift_panel_diamond),
                          contentDescription = null,
                          modifier = Modifier.size(11.dp),
                          contentScale = ContentScale.Fit
                        )
                        Text(
                          text = displayPrice,
                          color = if (giftIsFree) Color(0xFF00E5FF) else if (canAfford) Color(0xFFFFD15C) else Color(0xBBFFD15C),
                          fontSize = 9.5.sp,
                          lineHeight = 11.sp,
                          style = androidx.compose.ui.text.TextStyle(
                            platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                          ),
                          fontWeight = FontWeight.Black,
                          maxLines = 1,
                          softWrap = false
                        )
                      }
                    }
                  }
                }
              }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // -------------------------------------------------------------------
            // 5. BOTTOM ACTION ROW: TOTAL COST, COMBO SELECTOR & SEND BUTTON
            // -------------------------------------------------------------------
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Text(
                  text = "Total: ",
                  color = Color(0xCCFFFFFF),
                  fontSize = 11.sp,
                  maxLines = 1,
                  softWrap = false
                )
                Image(
                  painter = painterResource(id = R.drawable.ic_gift_panel_diamond),
                  contentDescription = null,
                  modifier = Modifier.size(14.dp),
                  contentScale = ContentScale.Fit
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = VipSystem.formatCoins(totalCost),
                  color = if (currentUserBalance >= totalCost) Color(0xFFFFD15C) else Color(0xFFFF5252),
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Black,
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis
                )
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Box {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                      .clip(RoundedCornerShape(999.dp))
                      .background(Color(0xFF0A2E5C))
                      .border(1.2.dp, Color(0xFF00E5FF), RoundedCornerShape(999.dp))
                      .clickable { showComboDropdown = true }
                      .padding(horizontal = 10.dp, vertical = 6.dp)
                  ) {
                    Text(
                      text = "x$comboQuantity",
                      color = Color(0xFF00E5FF),
                      fontSize = 12.sp,
                      fontWeight = FontWeight.Black,
                      maxLines = 1,
                      softWrap = false
                    )
                    Icon(
                      imageVector = Icons.Filled.ArrowDropDown,
                      contentDescription = "Combo",
                      tint = Color(0xFF00E5FF),
                      modifier = Modifier.size(16.dp)
                    )
                  }

                  DropdownMenu(
                    expanded = showComboDropdown,
                    onDismissRequest = { showComboDropdown = false }
                  ) {
                    val activeUnitPrice = selectedGift?.priceDiamonds ?: 0L
                    comboOptions.forEach { qty ->
                      DropdownMenuItem(
                        text = { Text("x$qty (${VipSystem.formatCoins(activeUnitPrice * qty)} Diamonds)") },
                        onClick = {
                          comboQuantity = qty
                          showComboDropdown = false
                        }
                      )
                    }
                  }
                }

                val giftToSend = selectedGift
                val canSend = giftToSend != null && currentUserBalance >= totalCost && selectedRecipient != null
                Button(
                  onClick = {
                    if (giftToSend == null) {
                      Toast.makeText(context, "No gifts available", Toast.LENGTH_SHORT).show()
                      return@Button
                    }
                    val recipient = selectedRecipient
                    if (recipient == null) {
                      Toast.makeText(context, "Please select a recipient on the board!", Toast.LENGTH_SHORT).show()
                      return@Button
                    }

                    if (currentUserBalance < totalCost) {
                      val need = totalCost - currentUserBalance
                      Toast.makeText(context, "Insufficient diamonds! Need ${VipSystem.formatCoins(need)} more.", Toast.LENGTH_SHORT).show()
                      return@Button
                    }

                    onSendGift(recipient, giftToSend, comboQuantity, totalCost)
                  },
                  enabled = giftToSend != null,
                  modifier = Modifier
                    .heightIn(min = 38.dp)
                    .widthIn(min = 90.dp)
                    .testTag("gift_send_button"),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent
                  ),
                  contentPadding = PaddingValues(0.dp)
                ) {
                  Row(
                    modifier = Modifier
                      .defaultMinSize(minWidth = 90.dp, minHeight = 38.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .background(
                        if (canSend) Brush.horizontalGradient(listOf(Color(0xFFFF1A8C), Color(0xFFD500F9)))
                        else Brush.horizontalGradient(listOf(Color(0xFF4A148C), Color(0xFF311B92)))
                      )
                      .border(1.dp, Color.White.copy(alpha = if (canSend) 0.72f else 0.25f), RoundedCornerShape(999.dp))
                      .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                  ) {
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.Send,
                      contentDescription = null,
                      tint = if (giftToSend != null) Color.White else Color.White.copy(alpha = 0.45f),
                      modifier = Modifier.size(14.dp)
                    )
                    Text(
                      text = "SEND",
                      color = if (giftToSend != null) Color.White else Color.White.copy(alpha = 0.45f),
                      fontSize = 12.5.sp,
                      fontWeight = FontWeight.ExtraBold,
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
      }
    }
  }
}
