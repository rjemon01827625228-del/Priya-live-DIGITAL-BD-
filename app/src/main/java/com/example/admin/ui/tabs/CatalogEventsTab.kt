package com.example.admin.ui.tabs

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.admin.model.*
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminFilterChipColors
import com.example.admin.ui.adminOutlinedTextFieldColors
import com.example.admin.ui.adminSwitchColors
import com.example.admin.viewmodel.AdminViewModel
import com.example.ui.components.OfficialBannersData
import com.example.ui.components.RealBoardGiftsCatalog
import com.example.ui.components.SvgaAnimationPlayer
import com.example.ui.components.SvgaCodec
import com.example.ui.storage.BannerSlot
import com.example.ui.storage.DynamicBannerStorage
import com.example.ui.storage.DynamicGiftStorage
import com.example.ui.storage.DynamicReactionStorage
import com.example.ui.storage.LocalImageStorage
import com.example.ui.storage.OwnerBadgeImage
import com.example.ui.storage.PresetOwnerBadges
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.SvipRewardType
import com.example.ui.storage.VipSystem
import java.text.NumberFormat
import java.util.*

private enum class GalleryPickTarget { STORE, SVIP, BANNER, GIFT, BADGE }
private enum class SvgaPickTarget { STORE, SVIP, GIFT }

private data class StoreDurationOption(val label: String, val days: Int, val badgeText: String)

private val STORE_DURATION_PRESETS = listOf(
    StoreDurationOption("24 Hours", 1, "24 HOURS"),
    StoreDurationOption("7 Days", 7, "7 DAYS"),
    StoreDurationOption("15 Days", 15, "15 DAYS"),
    StoreDurationOption("1 Month", 30, "1 MONTH")
)

private val GIFT_CATEGORIES = listOf("Popular", "Luxury", "Romantic", "Video", "VIP", "Event")
private val GIFT_EMOJI_PRESETS = listOf("🌹", "👑", "🏎️", "🏰", "💎", "🚀", "🦋", "🎁")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogEventsTab(
    viewModel: AdminViewModel,
    initialSubTab: Int = 0
) {
    val context = LocalContext.current
    val allStoreItems by viewModel.storeItems.collectAsStateWithLifecycle()
    val storeItems by viewModel.filteredStoreItems.collectAsStateWithLifecycle()
    val liveUiStoreItems by StoreCenterStorage.itemsFlow.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedStoreCategory.collectAsStateWithLifecycle()
    val managedBanners by viewModel.managedBanners.collectAsStateWithLifecycle()
    val deletedBannerIds by DynamicBannerStorage.deletedBannerIdsFlow.collectAsStateWithLifecycle()
    val activeBuiltInBanners = remember(deletedBannerIds) {
        OfficialBannersData.banners.filter { it.id !in deletedBannerIds }
    }
    val totalBannerCount = managedBanners.size + activeBuiltInBanners.size
    val gifts by viewModel.giftItems.collectAsStateWithLifecycle()
    val customCategories by DynamicGiftStorage.categoriesFlow.collectAsStateWithLifecycle()
    val hiddenBuiltinGiftIds by DynamicGiftStorage.hiddenBuiltinGiftIdsFlow.collectAsStateWithLifecycle()
    val customReactions by DynamicReactionStorage.reactionsFlow.collectAsStateWithLifecycle()
    val badges by viewModel.badges.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()

    val svipSyncSignal by VipSystem.svipUpdateSignal.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        StoreCenterStorage.getAllItems(context)
        DynamicBannerStorage.getDeletedBannerIds(context)
        DynamicGiftStorage.getCategories(context)
        DynamicGiftStorage.getHiddenBuiltinGiftIds(context)
        DynamicReactionStorage.getReactions(context)
    }

    val availableGiftCategoryNames = remember(customCategories) {
        val fromStorage = customCategories.map { it.name }.filter { it.isNotBlank() }
        (fromStorage + GIFT_CATEGORIES).distinctBy { it.lowercase() }
    }

    val svipCustomItemsAll = remember(liveUiStoreItems, allStoreItems) {
        StoreCenterStorage.getAllItems(context).filter {
            it.presetStyle.startsWith("SVIP_", ignoreCase = true)
        }
    }

    val canManageStore = viewModel.hasPermission(AdminPermission.MANAGE_STORE)
    val canManageSvip = viewModel.hasPermission(AdminPermission.MANAGE_SVIP)
    val canManageBanners = viewModel.hasPermission(AdminPermission.MANAGE_BANNERS)
    val canManageGifts = viewModel.hasPermission(AdminPermission.MANAGE_GIFTS)
    val canManageBadges = viewModel.hasPermission(AdminPermission.MANAGE_BADGES)
    val canManageEvents = viewModel.hasPermission(AdminPermission.MANAGE_EVENTS)

    var subTab by remember { mutableIntStateOf(initialSubTab) } // 0=Store, 1=SVIP 1-10, 2=Banner, 3=Gifts, 4=Badges/Events
    LaunchedEffect(initialSubTab) {
        subTab = initialSubTab
    }

    var selectedSvipTier by remember { mutableIntStateOf(1) }

    var showAddStoreDialog by remember { mutableStateOf(false) }
    var showAddSvipDialog by remember { mutableStateOf(false) }
    var showAddBannerDialog by remember { mutableStateOf(false) }
    var showAddGiftDialog by remember { mutableStateOf(false) }
    var showAddMultiGiftDialog by remember { mutableStateOf(false) }
    var showNewGiftMenu by remember { mutableStateOf(false) }
    var showAddBadgeDialog by remember { mutableStateOf(false) }
    var showAddEventDialog by remember { mutableStateOf(false) }

    // Top-level Gallery Photo & SVGA Picker URIs & target state
    var pendingPickTarget by remember { mutableStateOf(GalleryPickTarget.STORE) }
    var pendingSvgaTarget by remember { mutableStateOf(SvgaPickTarget.STORE) }
    var pickedStoreImageUri by remember { mutableStateOf<String?>(null) }
    var pickedSvipImageUri by remember { mutableStateOf<String?>(null) }
    var pickedBannerImageUri by remember { mutableStateOf<String?>(null) }
    var pickedGiftImageUri by remember { mutableStateOf<String?>(null) }
    var pickedGiftVideoUri by remember { mutableStateOf<String?>(null) }
    var pickedBadgeImageUri by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            when (pendingPickTarget) {
                GalleryPickTarget.STORE -> pickedStoreImageUri = uri.toString()
                GalleryPickTarget.SVIP -> pickedSvipImageUri = uri.toString()
                GalleryPickTarget.BANNER -> pickedBannerImageUri = uri.toString()
                GalleryPickTarget.GIFT -> pickedGiftImageUri = uri.toString()
                GalleryPickTarget.BADGE -> pickedBadgeImageUri = uri.toString()
            }
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedGiftVideoUri = uri.toString()
        }
    }

    val svgaFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            if (!LocalImageStorage.isSvgaContentUri(context, uri)) {
                android.widget.Toast.makeText(
                    context,
                    "Please pick a valid .svga animation file",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
                return@rememberLauncherForActivityResult
            }
            val copiedUri = DynamicBannerStorage.copyUriToInternalStorage(context, uri.toString(), "picked_svga")
                .ifBlank { uri.toString() }
            when (pendingSvgaTarget) {
                SvgaPickTarget.STORE -> pickedStoreImageUri = copiedUri
                SvgaPickTarget.SVIP -> pickedSvipImageUri = copiedUri
                SvgaPickTarget.GIFT -> pickedGiftVideoUri = copiedUri
            }
        }
    }

    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).testTag("catalog_events_tab")) {
        ScrollableTabRow(
            selectedTabIndex = subTab,
            containerColor = AdminColors.SurfaceCard,
            contentColor = AdminColors.Purple,
            edgePadding = 4.dp
        ) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Store (${allStoreItems.size})", color = if (subTab == 0) AdminColors.Purple else AdminColors.TextSecondary) })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("SVIP 1–10 (${10 + svipCustomItemsAll.size})", color = if (subTab == 1) AdminColors.Purple else AdminColors.TextSecondary) })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("Banner ($totalBannerCount)", color = if (subTab == 2) AdminColors.Purple else AdminColors.TextSecondary) })
            Tab(selected = subTab == 3, onClick = { subTab = 3 }, text = { Text("Category (${customCategories.size})", color = if (subTab == 3) AdminColors.Purple else AdminColors.TextSecondary) })
            Tab(selected = subTab == 4, onClick = { subTab = 4 }, text = { Text("Gifts (${gifts.size + RealBoardGiftsCatalog.count { it.id !in hiddenBuiltinGiftIds }})", color = if (subTab == 4) AdminColors.Purple else AdminColors.TextSecondary) })
            Tab(selected = subTab == 5, onClick = { subTab = 5 }, text = { Text("Reactions (${customReactions.size})", color = if (subTab == 5) AdminColors.Purple else AdminColors.TextSecondary) })
            Tab(selected = subTab == 6, onClick = { subTab = 6 }, text = { Text("Badges (${badges.size}) & Events (${events.size})", color = if (subTab == 6) AdminColors.Purple else AdminColors.TextSecondary) })
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (subTab) {
            // 0 = STORE (All Categories via FlowRow + Gallery upload + 24h / 7d / 15d / 1 Month / Custom)
            0 -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StoreCategory.entries.forEach { cat ->
                        val catCount = allStoreItems.count { it.category == cat }
                        val catLabel = when (cat) {
                            StoreCategory.VEHICLE -> "Cars ($catCount)"
                            StoreCategory.PROFILE -> "Profile ($catCount)"
                            StoreCategory.FRAME -> "Frame ($catCount)"
                            StoreCategory.THEME -> "Theme ($catCount)"
                            StoreCategory.BUBBLE -> "Bubble ($catCount)"
                            StoreCategory.LUCKY_ID -> "Lucky ID ($catCount)"
                        }
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { viewModel.setStoreCategory(cat) },
                            colors = adminFilterChipColors(),
                            label = { Text(catLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("store_cat_${cat.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (canManageStore) {
                    val selectedCatLabel = when (selectedCategory) {
                        StoreCategory.VEHICLE -> "Cars"
                        StoreCategory.PROFILE -> "Profile"
                        StoreCategory.FRAME -> "Frame"
                        StoreCategory.THEME -> "Theme"
                        StoreCategory.BUBBLE -> "Bubble"
                        StoreCategory.LUCKY_ID -> "Lucky ID"
                    }
                    Button(
                        onClick = {
                            pickedStoreImageUri = null
                            showAddStoreDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_store_item_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add $selectedCatLabel from Gallery", color = Color.Black, fontWeight = FontWeight.Black)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (storeItems.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AdminColors.SurfaceCard,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No items in ${selectedCategory.name} yet. Tap the button above to publish a new item.",
                            color = AdminColors.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(storeItems, key = { it.itemId }) { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AdminColors.SurfaceCard,
                                border = BorderStroke(1.dp, if (item.isActive) AdminColors.SurfaceBorder else AdminColors.CoralRed.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (SvgaCodec.isSvgaMediaSource(item.assetUrl) || item.assetUrl.startsWith("file://") || item.assetUrl.startsWith("content://") || item.assetUrl.startsWith("http") || item.assetUrl.startsWith("data:image")) {
                                        CatalogMediaPreview(
                                            uri = item.assetUrl,
                                            contentDescription = item.name,
                                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = AdminColors.Purple.copy(alpha = 0.1f),
                                            modifier = Modifier.size(46.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = item.name, tint = AdminColors.Purple, modifier = Modifier.size(22.dp))
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        val stateLabel = if (item.isActive) "Active" else "Hidden"
                                        Text("${item.category.name} • 💎 ${nf.format(item.priceCoins)} • ${item.durationDays}d • $stateLabel", color = AdminColors.TextSecondary, fontSize = 11.sp)
                                    }
                                    if (canManageStore) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Switch(
                                                checked = item.isActive,
                                                onCheckedChange = { viewModel.toggleStoreItemActive(item) },
                                                colors = adminSwitchColors()
                                            )
                                            IconButton(
                                                onClick = { viewModel.deleteStoreItem(item.itemId) },
                                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("delete_store_item_${item.itemId}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = AdminColors.CoralRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1 = SVIP 1..10 MANAGEMENT
            1 -> {
                val tierSpec = remember(selectedSvipTier) {
                    VipSystem.VIP_LEVELS.firstOrNull { it.level == selectedSvipTier }
                }
                val tierBuiltinRewards = remember(selectedSvipTier, svipSyncSignal) {
                    VipSystem.getAllRewardsForTierAdmin(context, selectedSvipTier)
                }
                val tierCustomItems = remember(svipCustomItemsAll, selectedSvipTier) {
                    svipCustomItemsAll.filter {
                        it.presetStyle.equals("SVIP_$selectedSvipTier", ignoreCase = true)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("SELECT SVIP TIER (1 TO 10)", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items((1..10).toList()) { tier ->
                            val builtinCount = remember(tier, svipSyncSignal) {
                                VipSystem.getAllRewardsForTierAdmin(context, tier).size
                            }
                            val customCount = svipCustomItemsAll.count { it.presetStyle.equals("SVIP_$tier", ignoreCase = true) }
                            val totalCount = builtinCount + customCount
                            val tierChipLabel = "SVIP $tier ($totalCount)"
                            FilterChip(
                                selected = selectedSvipTier == tier,
                                onClick = { selectedSvipTier = tier },
                                colors = adminFilterChipColors(),
                                label = { Text(tierChipLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("admin_svip_tier_$tier")
                            )
                        }
                    }

                    if (tierSpec != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AdminColors.GoldBright.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, AdminColors.Gold.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth().testTag("svip_tier_overview_$selectedSvipTier")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${tierSpec.title} • Unlock: ${VipSystem.formatCoins(tierSpec.requiredRecharge)} Diamonds", color = AdminColors.Gold, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
                                Text("Built-in Frame: ${tierSpec.frameName}", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(tierSpec.benefits.joinToString(" • "), color = AdminColors.TextSecondary, fontSize = 11.sp)
                            }
                        }
                    }

                    if (canManageSvip) {
                        Button(
                            onClick = {
                                pickedSvipImageUri = null
                                showAddSvipDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_svip_reward_btn")
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add SVIP $selectedSvipTier Item (Gallery)", color = Color.Black, fontWeight = FontWeight.Black)
                        }
                    }

                    Text(
                        "SVIP $selectedSvipTier REWARDS (${tierBuiltinRewards.size + tierCustomItems.size})",
                        color = AdminColors.Cyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (tierBuiltinRewards.isNotEmpty()) {
                            items(tierBuiltinRewards, key = { "builtin_${it.id}" }) { reward ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AdminColors.SurfaceCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (reward.isEnabled) AdminColors.Gold.copy(alpha = 0.45f)
                                        else AdminColors.CoralRed.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("svip_builtin_card_${reward.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val assetModel = reward.primaryAssetPath?.let { "file:///android_asset/$it" }
                                        if (assetModel != null) {
                                            AsyncImage(
                                                model = assetModel,
                                                contentDescription = reward.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp))
                                            )
                                        } else {
                                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = AdminColors.Gold, modifier = Modifier.size(34.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(reward.name, color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                            Text(
                                                "${reward.type.label} • Built-in SVIP $selectedSvipTier • ${if (reward.isEnabled) "Active" else "Hidden"}",
                                                color = AdminColors.TextSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                        if (canManageSvip) {
                                            Switch(
                                                checked = reward.isEnabled,
                                                onCheckedChange = { viewModel.toggleSvipReward(reward.id, it) },
                                                colors = adminSwitchColors(),
                                                modifier = Modifier.testTag("toggle_svip_builtin_${reward.id}")
                                            )
                                            IconButton(
                                                onClick = { viewModel.deleteSvipReward(reward.id) },
                                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("delete_svip_builtin_${reward.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete SVIP Built-in Item", tint = AdminColors.CoralRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (tierCustomItems.isEmpty() && tierBuiltinRewards.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AdminColors.SurfaceCard,
                                    border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "No active items in SVIP $selectedSvipTier. Tap 'Add SVIP $selectedSvipTier Item' above to add one.",
                                        color = AdminColors.TextSecondary,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else if (tierCustomItems.isNotEmpty()) {
                            items(tierCustomItems, key = { it.id }) { item ->
                                val adminMapped = allStoreItems.firstOrNull { it.itemId == item.id } ?: StoreItem(
                                    itemId = item.id,
                                    category = StoreCategory.FRAME,
                                    name = item.name,
                                    assetUrl = item.imageUrl ?: item.presetStyle,
                                    durationDays = item.durationDays,
                                    priceCoins = item.diamondPrice,
                                    isActive = item.isActive
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AdminColors.SurfaceCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (item.isActive) AdminColors.Cyan.copy(alpha = 0.45f)
                                        else AdminColors.CoralRed.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!item.imageUrl.isNullOrBlank()) {
                                            CatalogMediaPreview(
                                                uri = item.imageUrl,
                                                contentDescription = item.name,
                                                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(8.dp))
                                            )
                                        } else {
                                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = AdminColors.Gold, modifier = Modifier.size(34.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.name, color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                            Text("Tier: SVIP $selectedSvipTier • ${item.category} • 💎 ${nf.format(item.diamondPrice)} • ${if (item.isActive) "Active" else "Hidden"}", color = AdminColors.TextSecondary, fontSize = 11.sp)
                                        }
                                        if (canManageSvip) {
                                            Switch(
                                                checked = item.isActive,
                                                onCheckedChange = { viewModel.toggleStoreItemActive(adminMapped) },
                                                colors = adminSwitchColors()
                                            )
                                            IconButton(
                                                onClick = { viewModel.deleteStoreItem(item.id) },
                                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("delete_svip_item_${item.id}")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete SVIP Item", tint = AdminColors.CoralRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2 = BANNERS (Live/Party Top, Medal/Gifter, App Entry Poster)
            2 -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageBanners) {
                        item {
                            Button(
                                onClick = {
                                    pickedBannerImageUri = null
                                    showAddBannerDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Cyan, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_banner_btn")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upload Banner from Gallery", color = Color.White, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    item {
                        Text("ACTIVE APP BANNERS ($totalBannerCount)", color = AdminColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }

                    if (totalBannerCount == 0) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AdminColors.SurfaceCard,
                                border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "No active banners. Upload custom banners for Live & Party Top, Medal Ranking, or App Entry Poster.",
                                    color = AdminColors.TextSecondary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(managedBanners, key = { it.id }) { banner ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AdminColors.SurfaceCard,
                                border = BorderStroke(1.dp, AdminColors.Cyan.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (banner.imageUri.isNotBlank()) {
                                        AsyncImage(
                                            model = com.example.ui.storage.LocalImageStorage.resolveImageModel(
                                                context = context,
                                                candidateUri = banner.imageUri,
                                                defaultFallbackRes = com.erlive.app.R.drawable.banner_promo_priya_life
                                            ),
                                            contentDescription = banner.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(72.dp, 46.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(banner.title, color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text("Slot: ${banner.slot.label}", color = AdminColors.Cyan, fontSize = 11.sp)
                                    }
                                    if (canManageBanners) {
                                        IconButton(
                                            onClick = { viewModel.removeManagedBanner(banner.id) },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("delete_banner_${banner.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Banner", tint = AdminColors.CoralRed)
                                        }
                                    }
                                }
                            }
                        }

                        items(activeBuiltInBanners, key = { it.id }) { builtIn ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AdminColors.SurfaceCard,
                                border = BorderStroke(1.dp, AdminColors.Gold.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (builtIn.drawableRes != null) {
                                        AsyncImage(
                                            model = builtIn.drawableRes,
                                            contentDescription = builtIn.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(72.dp, 46.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(builtIn.title, color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2)
                                        Text("Slot: Live & Party Top Banner • Built-in", color = AdminColors.Gold, fontSize = 11.sp)
                                    }
                                    if (canManageBanners) {
                                        IconButton(
                                            onClick = { viewModel.removeManagedBanner(builtIn.id) },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("delete_banner_${builtIn.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Banner", tint = AdminColors.CoralRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3 = GIFT CATEGORIES MANAGER
            3 -> {
                GiftCategoriesAdminSection(
                    allGifts = gifts,
                    canManage = canManageGifts
                )
            }

            // 4 = GIFTS (New SVGA / Image,GIF dropdown + custom gifts + removable built-in gifts)
            4 -> {
                if (canManageGifts) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            Button(
                                onClick = { showNewGiftMenu = true },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Pink, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("add_gift_btn")
                            ) {
                                Text("New", fontWeight = FontWeight.Black)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                            DropdownMenu(
                                expanded = showNewGiftMenu,
                                onDismissRequest = { showNewGiftMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("SVGA", fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AdminColors.Purple) },
                                    onClick = {
                                        showNewGiftMenu = false
                                        pickedGiftImageUri = null
                                        pickedGiftVideoUri = null
                                        showAddGiftDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Image, GIF", fontWeight = FontWeight.Bold) },
                                    leadingIcon = { Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = AdminColors.Pink) },
                                    onClick = {
                                        showNewGiftMenu = false
                                        showAddMultiGiftDialog = true
                                    }
                                )
                            }
                        }
                        Text(
                            "Existing gifts remain active; remove any item anytime.",
                            color = AdminColors.TextSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (gifts.isNotEmpty()) {
                        item {
                            Text("CUSTOM UPLOADED GIFTS (${gifts.size})", color = AdminColors.Pink, fontSize = 11.5.sp, fontWeight = FontWeight.Black)
                        }
                        items(gifts, key = { it.giftId }) { gift ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = AdminColors.SurfaceCard,
                                border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val giftPreviewUri = gift.imageUri.ifBlank {
                                        gift.videoUri.takeIf { SvgaCodec.isSvgaMediaSource(it) }.orEmpty()
                                    }
                                    if (giftPreviewUri.isNotBlank()) {
                                        CatalogMediaPreview(
                                            uri = giftPreviewUri,
                                            contentDescription = gift.name,
                                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Text(gift.emoji.ifBlank { "🎁" }, fontSize = 26.sp)
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${gift.name} (${gift.category})", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        val mediaKind = when {
                                            SvgaCodec.isSvgaMediaSource(gift.videoUri) || SvgaCodec.isSvgaMediaSource(gift.imageUri) -> " • SVGA Gift"
                                            gift.videoUri.isNotBlank() -> " • Video Gift"
                                            gift.imageUri.isNotBlank() -> " • Image/GIF"
                                            else -> ""
                                        }
                                        val vipTag = if (gift.vipOnly) " • VIP Only" else ""
                                        Text("${nf.format(gift.priceDiamonds)} Diamonds • ${gift.effectLabel}$mediaKind$vipTag", color = AdminColors.Cyan, fontSize = 11.sp)
                                    }
                                    if (canManageGifts) {
                                        Switch(
                                            checked = gift.isEnabled,
                                            onCheckedChange = { viewModel.saveGiftItem(gift.copy(isEnabled = it)) },
                                            colors = adminSwitchColors()
                                        )
                                        IconButton(
                                            onClick = { viewModel.deleteGiftItem(gift.giftId) },
                                            modifier = Modifier.size(48.dp).testTag("delete_gift_${gift.giftId}")
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Gift", tint = AdminColors.CoralRed)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "BUILT-IN APP GIFTS (${RealBoardGiftsCatalog.count { it.id !in hiddenBuiltinGiftIds }} / ${RealBoardGiftsCatalog.size})",
                            color = AdminColors.Purple,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    items(RealBoardGiftsCatalog, key = { "builtin_${it.id}" }) { bg ->
                        val isHidden = bg.id in hiddenBuiltinGiftIds
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AdminColors.SurfaceCard,
                            border = BorderStroke(
                                1.dp,
                                if (isHidden) AdminColors.CoralRed.copy(alpha = 0.35f) else AdminColors.SurfaceBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(bg.emoji.ifBlank { "🎁" }, fontSize = 24.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${bg.name} (${bg.category})",
                                        color = if (isHidden) AdminColors.TextSecondary else AdminColors.TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                    Text(
                                        "${bg.formattedPrice} • ${if (isHidden) "Removed from app" else "Visible in Gift Panel"}",
                                        color = if (isHidden) AdminColors.CoralRed else AdminColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                if (canManageGifts) {
                                    if (isHidden) {
                                        TextButton(
                                            onClick = { DynamicGiftStorage.restoreBuiltinGift(context, bg.id) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Restore", color = AdminColors.Cyan, fontWeight = FontWeight.Bold)
                                        }
                                    } else {
                                        IconButton(
                                            onClick = { DynamicGiftStorage.hideBuiltinGift(context, bg.id) },
                                            modifier = Modifier.size(48.dp).testTag("remove_builtin_gift_${bg.id}")
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove Gift", tint = AdminColors.CoralRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5 = REACTIONS / EMOJIS MANAGER
            5 -> {
                ReactionsAdminSection(canManage = canManageGifts)
            }

            // 6 = BADGES & EVENTS
            else -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (canManageBadges) {
                        item {
                            Button(
                                onClick = {
                                    pickedBadgeImageUri = null
                                    showAddBadgeDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("add_badge_btn")
                            ) {
                                Text("+ Create & Sync Platform Badge", color = Color.Black, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    item {
                        Text("PLATFORM BADGES (${badges.size})", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    }
                    items(badges, key = { it.badgeId }) { b ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AdminColors.SurfaceCard,
                            border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (b.imageUri.isNotBlank()) {
                                    OwnerBadgeImage(
                                        uriOrKey = b.imageUri,
                                        contentDescription = b.title,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(44.dp, 32.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${b.title} [${b.category}]", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(b.description, color = AdminColors.TextSecondary, fontSize = 11.sp)
                                }
                                if (canManageBadges) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Switch(
                                            checked = b.isEnabled,
                                            onCheckedChange = { viewModel.saveBadge(b.copy(isEnabled = it)) },
                                            colors = adminSwitchColors()
                                        )
                                        IconButton(
                                            onClick = { viewModel.deleteBadge(b.badgeId) },
                                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("delete_badge_${b.badgeId}")
                                        ) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Badge", tint = AdminColors.CoralRed)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (canManageEvents) {
                        item {
                            Button(
                                onClick = { showAddEventDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Cyan, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("add_event_btn")
                            ) {
                                Text("+ Launch Platform Event", color = Color.White, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                    items(events, key = { it.eventId }) { ev ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AdminColors.SurfaceCard,
                            border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ev.title, color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("${ev.description} • Rewards: ${ev.rewardSummary}", color = AdminColors.TextSecondary, fontSize = 11.sp)
                                }
                                if (canManageEvents) {
                                    Switch(
                                        checked = ev.isActive,
                                        onCheckedChange = { viewModel.saveEvent(ev.copy(isActive = it)) },
                                        colors = adminSwitchColors()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Store Dialog (Gallery + Duration Presets: 24h / 7d / 15d / 1 Month / Custom)
    if (showAddStoreDialog) {
        var name by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("5000") }
        var selectedPreset by remember { mutableStateOf<StoreDurationOption?>(STORE_DURATION_PRESETS[1]) }
        var customDaysStr by remember { mutableStateOf("7") }
        var mallFilter by remember { mutableStateOf("Other") }
        var vipOnlyStore by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddStoreDialog = false },
            containerColor = Color.White,
            title = { Text("Add ${selectedCategory.name} from Gallery", color = AdminColors.Gold, fontWeight = FontWeight.Black) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            pendingPickTarget = GalleryPickTarget.STORE
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("store_pick_gallery_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = AdminColors.Cyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (pickedStoreImageUri == null) "Choose Photo from Gallery" else "Change Selected Photo", color = AdminColors.Cyan)
                    }
                    OutlinedButton(
                        onClick = {
                            pendingSvgaTarget = SvgaPickTarget.STORE
                            svgaFilePickerLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("store_pick_svga_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AdminColors.Purple)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (SvgaCodec.isSvgaMediaSource(pickedStoreImageUri)) "SVGA Selected ✓ (Tap to Change)" else "Choose SVGA File (.svga)",
                            color = AdminColors.Purple
                        )
                    }
                    if (pickedStoreImageUri != null) {
                        CatalogMediaPreview(
                            uri = pickedStoreImageUri,
                            contentDescription = "Preview",
                            modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)).align(Alignment.CenterHorizontally)
                        )
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Item Name") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter { c -> c.isDigit() } },
                        label = { Text("Price (Diamonds)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Validity Duration", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        STORE_DURATION_PRESETS.forEach { opt ->
                            FilterChip(
                                selected = selectedPreset == opt,
                                onClick = { selectedPreset = opt },
                                colors = adminFilterChipColors(),
                                label = { Text(opt.label, fontSize = 11.sp) }
                            )
                        }
                        FilterChip(
                            selected = selectedPreset == null,
                            onClick = { selectedPreset = null },
                            colors = adminFilterChipColors(),
                            label = { Text("Custom", fontSize = 11.sp) }
                        )
                    }
                    if (selectedPreset == null) {
                        var validityUnit by remember { mutableStateOf("Day") }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Day", "Month", "Permanent").forEach { unit ->
                                FilterChip(
                                    selected = validityUnit == unit,
                                    onClick = {
                                        validityUnit = unit
                                        if (unit == "Permanent") customDaysStr = "3650"
                                        else if (unit == "Month") customDaysStr = "30"
                                        else if (customDaysStr == "3650") customDaysStr = "7"
                                    },
                                    colors = adminFilterChipColors(),
                                    label = { Text(unit, fontSize = 11.sp) }
                                )
                            }
                        }
                        if (validityUnit != "Permanent") {
                            OutlinedTextField(
                                value = customDaysStr,
                                onValueChange = { customDaysStr = it.filter { c -> c.isDigit() } },
                                label = { Text("Custom Days") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = adminOutlinedTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                    Text("Mall Filter", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("All", "Activity", "Other").forEach { filter ->
                            FilterChip(
                                selected = mallFilter == filter,
                                onClick = { mallFilter = filter },
                                colors = adminFilterChipColors(),
                                label = { Text(filter, fontSize = 11.sp) }
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { vipOnlyStore = !vipOnlyStore }
                    ) {
                        Checkbox(checked = vipOnlyStore, onCheckedChange = { vipOnlyStore = it })
                        Text(
                            "VIP only — hidden from Store; granted by VIP tiers",
                            color = AdminColors.TextPrimary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val days = selectedPreset?.days ?: (customDaysStr.toIntOrNull()?.coerceAtLeast(1) ?: 7)
                            val durLabel = selectedPreset?.badgeText ?: if (days >= 3650) "PERMANENT" else "$days DAYS"
                            if (vipOnlyStore) {
                                viewModel.addSvipRewardFromGallery(
                                    svipLevel = 1,
                                    name = name.trim(),
                                    priceDiamonds = price.toLongOrNull() ?: 0L,
                                    imageUri = pickedStoreImageUri,
                                    category = selectedCategory.name
                                )
                            } else {
                                viewModel.addStoreItemFromGallery(
                                    category = selectedCategory.name,
                                    name = name.trim(),
                                    priceDiamonds = price.toLongOrNull() ?: 5000L,
                                    durationDays = days,
                                    durationLabel = if (mallFilter == "Activity") "$durLabel • ACTIVITY" else durLabel,
                                    imageUri = pickedStoreImageUri
                                )
                            }
                            showAddStoreDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                    modifier = Modifier.testTag("store_dialog_save_btn")
                ) { Text("Publish to Store", color = Color.Black, fontWeight = FontWeight.Black) }
            },
            dismissButton = { TextButton(onClick = { showAddStoreDialog = false }) { Text("Cancel", color = AdminColors.TextSecondary) } }
        )
    }

    // SVIP Dialog (Gallery Item for exact tier 1..10 across all reward types)
    if (showAddSvipDialog) {
        var name by remember { mutableStateOf("SVIP $selectedSvipTier Crown Frame") }
        var price by remember { mutableStateOf("0") }
        var selectedRewardType by remember { mutableStateOf(SvipRewardType.AVATAR_FRAME) }
        AlertDialog(
            onDismissRequest = { showAddSvipDialog = false },
            containerColor = Color.White,
            title = { Text("Add Item to SVIP $selectedSvipTier", color = AdminColors.Gold, fontWeight = FontWeight.Black) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Reward Type", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SvipRewardType.entries.forEach { rewardType ->
                            FilterChip(
                                selected = selectedRewardType == rewardType,
                                onClick = { selectedRewardType = rewardType },
                                colors = adminFilterChipColors(),
                                label = { Text(rewardType.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            pendingPickTarget = GalleryPickTarget.SVIP
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = AdminColors.Gold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (pickedSvipImageUri == null) "Pick Photo from Gallery" else "Change Selected Photo", color = AdminColors.Gold)
                    }
                    OutlinedButton(
                        onClick = {
                            pendingSvgaTarget = SvgaPickTarget.SVIP
                            svgaFilePickerLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("svip_pick_svga_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AdminColors.Purple)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (SvgaCodec.isSvgaMediaSource(pickedSvipImageUri)) "SVGA Selected ✓ (Tap to Change)" else "Pick SVGA File (.svga)",
                            color = AdminColors.Purple
                        )
                    }
                    if (pickedSvipImageUri != null) {
                        CatalogMediaPreview(
                            uri = pickedSvipImageUri,
                            contentDescription = "SVIP Preview",
                            modifier = Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)).align(Alignment.CenterHorizontally)
                        )
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Item / Reward Name") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors()
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter { c -> c.isDigit() } },
                        label = { Text("Price (0 = Included in SVIP $selectedSvipTier)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminOutlinedTextFieldColors()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addSvipRewardFromGallery(
                            svipLevel = selectedSvipTier,
                            name = name,
                            priceDiamonds = price.toLongOrNull() ?: 0L,
                            imageUri = pickedSvipImageUri,
                            category = selectedRewardType.storeCategory
                        )
                        showAddSvipDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black)
                ) { Text("Add to SVIP $selectedSvipTier", color = Color.Black, fontWeight = FontWeight.Black) }
            },
            dismissButton = { TextButton(onClick = { showAddSvipDialog = false }) { Text("Cancel", color = AdminColors.TextSecondary) } }
        )
    }

    // Banner Dialog (Pick Slot: Live/Party Top, Medal Ranking, Entry Poster + Gallery Photo)
    if (showAddBannerDialog) {
        var title by remember { mutableStateOf("") }
        var selectedSlot by remember { mutableStateOf(BannerSlot.LIVE_PARTY_TOP) }
        AlertDialog(
            onDismissRequest = { showAddBannerDialog = false },
            containerColor = Color.White,
            title = { Text("Upload Banner from Gallery", color = AdminColors.Cyan, fontWeight = FontWeight.Black) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Target Location", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    BannerSlot.entries.forEach { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            colors = adminFilterChipColors(),
                            label = { Text(slot.label, fontSize = 11.5.sp) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            pendingPickTarget = GalleryPickTarget.BANNER
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("banner_pick_gallery_btn")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = AdminColors.Cyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (pickedBannerImageUri == null) "Select Banner Photo from Gallery" else "Change Banner Photo", color = AdminColors.Cyan)
                    }
                    if (pickedBannerImageUri != null) {
                        AsyncImage(
                            model = pickedBannerImageUri,
                            contentDescription = "Banner Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2048f / 590f)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Banner Title (Optional)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("banner_title_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addManagedBanner(
                            title = title,
                            slot = selectedSlot,
                            imageUri = pickedBannerImageUri.orEmpty()
                        )
                        showAddBannerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Cyan, contentColor = Color.White),
                    modifier = Modifier.testTag("banner_publish_btn")
                ) { Text("Publish Banner", color = Color.White, fontWeight = FontWeight.Black) }
            },
            dismissButton = { TextButton(onClick = { showAddBannerDialog = false }) { Text("Cancel", color = AdminColors.TextSecondary) } }
        )
    }

    // Virtual Gift Dialog (syncs to Party Board & Live Board Gift Panels)
    if (showAddGiftDialog) {
        var name by remember { mutableStateOf("") }
        var selectedCategoryChoice by remember { mutableStateOf("Popular") }
        var customCategoryText by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("99") }
        var effect by remember { mutableStateOf("Animated Pop") }
        var selectedEmoji by remember { mutableStateOf("🎁") }
        var vipOnlyGift by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddGiftDialog = false },
            containerColor = Color.White,
            title = { Text("Add Virtual Gift", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Category", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        availableGiftCategoryNames.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryChoice == cat && customCategoryText.isBlank(),
                                onClick = {
                                    selectedCategoryChoice = cat
                                    customCategoryText = ""
                                },
                                colors = adminFilterChipColors(),
                                label = { Text(cat, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("admin_gift_cat_${cat.lowercase()}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customCategoryText,
                        onValueChange = { customCategoryText = it },
                        label = { Text("Custom Category (Optional)") },
                        placeholder = { Text("e.g. Royal, Eid, Lucky", fontSize = 11.sp) },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("gift_custom_category_input")
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { vipOnlyGift = !vipOnlyGift }
                    ) {
                        Checkbox(checked = vipOnlyGift, onCheckedChange = { vipOnlyGift = it })
                        Text(
                            "VIP-only gift (Privileged Gifts)",
                            color = AdminColors.TextPrimary,
                            fontSize = 12.sp
                        )
                    }

                    Text("Gift Icon / Emoji", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        GIFT_EMOJI_PRESETS.forEach { emoji ->
                            val isSelected = selectedEmoji == emoji && pickedGiftImageUri == null
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) AdminColors.Pink.copy(alpha = 0.14f) else Color.White,
                                border = BorderStroke(1.dp, if (isSelected) AdminColors.Pink else AdminColors.SurfaceBorder),
                                modifier = Modifier.clickable {
                                    selectedEmoji = emoji
                                    pickedGiftImageUri = null
                                }
                            ) {
                                Text(emoji, fontSize = 20.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            pendingPickTarget = GalleryPickTarget.GIFT
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("gift_pick_gallery_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = AdminColors.Pink)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (pickedGiftImageUri == null) "Pick Gift Photo / Thumbnail" else "Change Gift Photo", color = AdminColors.Pink)
                    }
                    if (pickedGiftImageUri != null) {
                        CatalogMediaPreview(
                            uri = pickedGiftImageUri,
                            contentDescription = "Gift Preview",
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).align(Alignment.CenterHorizontally)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("gift_pick_video_btn")
                    ) {
                        Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = AdminColors.Cyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (pickedGiftVideoUri != null && !SvgaCodec.isSvgaMediaSource(pickedGiftVideoUri)) "Change Gift Video (Selected ✓)" else "Pick Gift Video (MP4, Optional)",
                            color = AdminColors.Cyan
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            pendingSvgaTarget = SvgaPickTarget.GIFT
                            svgaFilePickerLauncher.launch(arrayOf("application/octet-stream", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("gift_pick_svga_btn")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AdminColors.Purple)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (SvgaCodec.isSvgaMediaSource(pickedGiftVideoUri)) "SVGA Animation Selected ✓" else "Pick SVGA Animation (.svga)",
                            color = AdminColors.Purple
                        )
                    }
                    if (pickedGiftVideoUri != null) {
                        val isPickedSvga = SvgaCodec.isSvgaMediaSource(pickedGiftVideoUri)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = (if (isPickedSvga) AdminColors.Purple else AdminColors.Cyan).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, (if (isPickedSvga) AdminColors.Purple else AdminColors.Cyan).copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (isPickedSvga) {
                                    SvgaAnimationPlayer(
                                        source = pickedGiftVideoUri.orEmpty(),
                                        contentDescription = "SVGA Preview",
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    if (isPickedSvga) "SVGA animation attached for transparent overlay playback" else "Video file attached for full-screen playback",
                                    color = if (isPickedSvga) AdminColors.Purple else AdminColors.Cyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { pickedGiftVideoUri = null },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text("Remove", color = AdminColors.CoralRed, fontSize = 10.5.sp)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Gift Name") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("gift_name_input")
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Price (Diamonds)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("gift_price_input")
                    )
                    OutlinedTextField(
                        value = effect,
                        onValueChange = { effect = it },
                        label = { Text("Effect Label") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val resolvedCategory = when {
                                customCategoryText.isNotBlank() -> customCategoryText.trim()
                                pickedGiftVideoUri != null && selectedCategoryChoice == "Popular" -> "Video"
                                else -> selectedCategoryChoice
                            }
                            viewModel.saveGiftItem(
                                VirtualGiftItem(
                                    giftId = "gift_${System.currentTimeMillis()}",
                                    name = name.trim(),
                                    category = resolvedCategory,
                                    priceDiamonds = price.toLongOrNull() ?: 99L,
                                    effectLabel = effect.trim().ifBlank {
                                    when {
                                        SvgaCodec.isSvgaMediaSource(pickedGiftVideoUri) -> "SVGA Animation"
                                        pickedGiftVideoUri != null -> "Full-Screen Video"
                                        else -> "Animated Gift"
                                    }
                                },
                                    isEnabled = true,
                                    emoji = selectedEmoji,
                                    imageUri = pickedGiftImageUri.orEmpty(),
                                    videoUri = pickedGiftVideoUri.orEmpty(),
                                    vipOnly = vipOnlyGift
                                )
                            )
                            pickedGiftImageUri = null
                            pickedGiftVideoUri = null
                            showAddGiftDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Pink, contentColor = Color.White),
                    modifier = Modifier.testTag("gift_save_btn")
                ) { Text("Save Gift", color = Color.White, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddGiftDialog = false }) { Text("Cancel", color = AdminColors.TextSecondary) } }
        )
    }

    // Multi Image / GIF Gift Dialog (batch upload + custom Category dropdown + VIP-only)
    if (showAddMultiGiftDialog) {
        MultiImageGiftDialog(
            categories = availableGiftCategoryNames,
            onDismiss = { showAddMultiGiftDialog = false },
            onSaveMultiple = { newItems ->
                newItems.forEach { item ->
                    viewModel.saveGiftItem(item)
                }
                showAddMultiGiftDialog = false
            }
        )
    }

    if (showAddBadgeDialog) {
        var title by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("OFFICIAL") }
        var desc by remember { mutableStateOf("") }
        var customBadgeUri by remember(pickedBadgeImageUri) { mutableStateOf(pickedBadgeImageUri.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showAddBadgeDialog = false },
            containerColor = Color.White,
            title = { Text("Create Platform Badge", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            pendingPickTarget = GalleryPickTarget.BADGE
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("badge_pick_photo_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = AdminColors.Purple)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (customBadgeUri.isBlank()) "Pick Badge Image from Gallery" else "Change Badge Image", color = AdminColors.Purple)
                    }
                    if (customBadgeUri.isNotBlank()) {
                        OwnerBadgeImage(
                            uriOrKey = customBadgeUri,
                            contentDescription = "Badge Preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(44.dp).widthIn(min = 44.dp, max = 120.dp).align(Alignment.CenterHorizontally)
                        )
                    }
                    Text("Quick Embedded Presets (Optional):", color = AdminColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PresetOwnerBadges.allBadges.take(6).forEach { preset ->
                            FilterChip(
                                selected = customBadgeUri == preset.uriKey,
                                onClick = {
                                    customBadgeUri = preset.uriKey
                                    if (title.isBlank()) title = preset.title
                                },
                                colors = adminFilterChipColors(),
                                label = { Text(preset.title, fontSize = 10.5.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customBadgeUri,
                        onValueChange = {
                            customBadgeUri = it
                            pickedBadgeImageUri = it
                        },
                        label = { Text("Direct Badge Image URI / Key (Optional)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("badge_uri_input")
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Badge Title") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("badge_title_input")
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category (OFFICIAL/AGENCY/TOP)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("badge_category_input")
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description") },
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("badge_desc_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.saveBadge(
                                BadgeItem(
                                    badgeId = "badge_${System.currentTimeMillis()}",
                                    title = title.trim(),
                                    category = category.trim().uppercase(),
                                    description = desc.trim(),
                                    glowHex = "#FFD700",
                                    isEnabled = true,
                                    imageUri = customBadgeUri.trim()
                                )
                            )
                            pickedBadgeImageUri = null
                            showAddBadgeDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("badge_save_btn")
                ) { Text("Sync Badge", color = Color.Black, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddBadgeDialog = false }) { Text("Cancel", color = AdminColors.TextSecondary) } }
        )
    }

    if (showAddEventDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var reward by remember { mutableStateOf("50,000 Diamonds + Frame") }
        AlertDialog(
            onDismissRequest = { showAddEventDialog = false },
            containerColor = Color.White,
            title = { Text("Launch Platform Event", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Rules & Description") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = reward, onValueChange = { reward = it }, label = { Text("Reward Summary") }, colors = adminOutlinedTextFieldColors())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            viewModel.saveEvent(
                                PlatformEventItem(
                                    eventId = "evt_${System.currentTimeMillis()}",
                                    title = title.trim(),
                                    description = desc.trim(),
                                    rewardSummary = reward.trim(),
                                    isActive = true
                                )
                            )
                            showAddEventDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black)
                ) { Text("Launch", color = Color.Black, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showAddEventDialog = false }) { Text("Cancel", color = AdminColors.TextSecondary) } }
        )
    }
}

@Composable
private fun CatalogMediaPreview(
    uri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val clean = uri?.trim().orEmpty()
    val context = LocalContext.current
    if (SvgaCodec.isSvgaMediaSource(clean)) {
        SvgaAnimationPlayer(
            source = clean,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier
        )
    } else {
        AsyncImage(
            model = LocalImageStorage.resolveImageModel(
                context = context,
                candidateUri = clean,
                defaultFallbackRes = com.erlive.app.R.drawable.img_priya_live_logo
            ),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}
