package com.example.admin.ui.tabs

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.example.admin.model.VirtualGiftItem
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminFilterChipColors
import com.example.admin.ui.adminOutlinedTextFieldColors
import com.example.ui.components.RealBoardGiftsCatalog
import com.example.ui.components.SvgaAnimationPlayer
import com.example.ui.components.SvgaCodec
import com.example.ui.storage.CustomReactionItem
import com.example.ui.storage.DynamicBannerStorage
import com.example.ui.storage.DynamicGiftStorage
import com.example.ui.storage.DynamicReactionStorage
import com.example.ui.storage.GiftCategoryItem
import com.example.ui.storage.LocalImageStorage

// =============================================================================
// 1. GIFT CATEGORY MANAGER (Create, Edit, Sort Order, Rules, Image, Delete)
// =============================================================================
@Composable
fun GiftCategoriesAdminSection(
    allGifts: List<VirtualGiftItem>,
    canManage: Boolean
) {
    val context = LocalContext.current
    val categories by DynamicGiftStorage.categoriesFlow.collectAsStateWithLifecycle()
    val hiddenBuiltinIds by DynamicGiftStorage.hiddenBuiltinGiftIdsFlow.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        DynamicGiftStorage.getCategories(context)
        DynamicGiftStorage.getHiddenBuiltinGiftIds(context)
    }

    var showDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<GiftCategoryItem?>(null) }
    var pickedImageUri by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedImageUri = uri.toString()
        }
    }

    val activeBuiltIns = remember(hiddenBuiltinIds) {
        RealBoardGiftsCatalog.filterNot { it.id in hiddenBuiltinIds }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Category",
                    color = AdminColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "Manage custom gift tabs synced to Live & Party gift panels",
                    color = AdminColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
            if (canManage) {
                Button(
                    onClick = {
                        editingCategory = null
                        pickedImageUri = null
                        showDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Pink, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_add_category_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (categories.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AdminColors.SurfaceCard,
                border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "No categories yet. Tap '+ New' to create your first gift category.",
                    color = AdminColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(categories, key = { it.categoryId }) { cat ->
                    val count = allGifts.count { it.category.equals(cat.name, ignoreCase = true) } +
                        activeBuiltIns.count { it.category.equals(cat.name, ignoreCase = true) }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AdminColors.SurfaceCard,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(AdminColors.Purple.copy(alpha = 0.08f))
                                    .border(1.5.dp, AdminColors.Pink.copy(alpha = 0.45f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (cat.imageUri.isNotBlank()) {
                                    AsyncImage(
                                        model = LocalImageStorage.resolveImageModel(
                                            context = context,
                                            candidateUri = cat.imageUri,
                                            defaultFallbackRes = com.erlive.app.R.drawable.img_priya_live_logo
                                        ),
                                        contentDescription = cat.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.Category,
                                        contentDescription = cat.name,
                                        tint = AdminColors.Purple,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.name, color = AdminColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 15.sp)
                                Text("$count Gifts", color = AdminColors.TextPrimary.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("Sort: ${cat.sortOrder}", color = AdminColors.TextSecondary, fontSize = 11.sp)
                                if (cat.rules.isNotBlank()) {
                                    Text(cat.rules, color = AdminColors.Purple, fontSize = 10.5.sp, maxLines = 1)
                                }
                            }

                            if (canManage) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = {
                                            editingCategory = cat
                                            pickedImageUri = cat.imageUri.ifBlank { null }
                                            showDialog = true
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AdminColors.Purple.copy(alpha = 0.12f))
                                            .testTag("edit_cat_${cat.categoryId}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit Category", tint = AdminColors.Purple)
                                    }
                                    IconButton(
                                        onClick = {
                                            DynamicGiftStorage.deleteCategory(context, cat.categoryId)
                                            Toast.makeText(context, "Category '${cat.name}' removed", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(AdminColors.CoralRed.copy(alpha = 0.12f))
                                            .testTag("delete_cat_${cat.categoryId}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Category", tint = AdminColors.CoralRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember(editingCategory) { mutableStateOf(editingCategory?.name.orEmpty()) }
        var sortText by remember(editingCategory) { mutableStateOf((editingCategory?.sortOrder ?: 1000).toString()) }
        var rules by remember(editingCategory) { mutableStateOf(editingCategory?.rules.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    if (editingCategory == null) "Category" else "Edit Category",
                    color = AdminColors.Pink,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        placeholder = { Text("e.g. Magic, Love, Royal") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("category_name_input")
                    )
                    OutlinedTextField(
                        value = sortText,
                        onValueChange = { sortText = it.filter { c -> c.isDigit() } },
                        label = { Text("Sort order") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Lower number shows first in gift tabs.",
                        color = AdminColors.TextSecondary,
                        fontSize = 11.sp
                    )
                    OutlinedTextField(
                        value = rules,
                        onValueChange = { rules = it },
                        label = { Text("Rules (optional)") },
                        placeholder = { Text("How these gifts work (optional)") },
                        minLines = 2,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = AdminColors.Purple)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (pickedImageUri.isNullOrBlank()) "Choose Category Image" else "Change Category Image",
                            color = AdminColors.Purple
                        )
                    }
                    if (!pickedImageUri.isNullOrBlank()) {
                        AsyncImage(
                            model = LocalImageStorage.resolveImageModel(
                                context = context,
                                candidateUri = pickedImageUri,
                                defaultFallbackRes = com.erlive.app.R.drawable.img_priya_live_logo
                            ),
                            contentDescription = "Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(CircleShape).align(Alignment.CenterHorizontally)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            DynamicGiftStorage.saveCategory(
                                context,
                                GiftCategoryItem(
                                    categoryId = editingCategory?.categoryId.orEmpty(),
                                    name = name.trim(),
                                    sortOrder = sortText.toIntOrNull() ?: 1000,
                                    rules = rules.trim(),
                                    imageUri = pickedImageUri.orEmpty()
                                )
                            )
                            Toast.makeText(context, "Category '${name.trim()}' saved!", Toast.LENGTH_SHORT).show()
                            showDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Pink, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("category_submit_btn")
                ) {
                    Text("Submit", fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", color = AdminColors.TextSecondary)
                }
            }
        )
    }
}

// =============================================================================
// 2. REACTIONS / EMOJIS MANAGER (Add Image/GIF/SVGA Reactions, Delete)
// =============================================================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReactionsAdminSection(canManage: Boolean) {
    val context = LocalContext.current
    val reactions by DynamicReactionStorage.reactionsFlow.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        DynamicReactionStorage.getReactions(context)
    }

    var showDialog by remember { mutableStateOf(false) }
    var pickedUri by remember { mutableStateOf<String?>(null) }
    var pickedIsSvga by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri.toString()
            pickedIsSvga = false
        }
    }

    val svgaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            if (!LocalImageStorage.isSvgaContentUri(context, uri)) {
                Toast.makeText(context, "Please select a valid .svga file", Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }
            val copied = DynamicBannerStorage.copyUriToInternalStorage(context, uri.toString(), "reactions_svga")
                .ifBlank { uri.toString() }
            pickedUri = copied
            pickedIsSvga = true
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Reactions",
                    color = AdminColors.TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "Upload custom emojis/reactions (Image, GIF, SVGA) synced to Party Room",
                    color = AdminColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
            if (canManage) {
                Button(
                    onClick = {
                        pickedUri = null
                        pickedIsSvga = false
                        showDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Pink, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("admin_add_reaction_btn")
                ) {
                    Text("New", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (reactions.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AdminColors.SurfaceCard,
                border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "No custom reactions yet. Built-in 20 party emojis remain active. Tap 'New' to add Image, GIF, or SVGA reactions.",
                    color = AdminColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(reactions, key = { it.id }) { rx ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AdminColors.SurfaceCard,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AdminColors.Purple.copy(alpha = 0.06f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (rx.isSvga || SvgaCodec.isSvgaMediaSource(rx.imageUri)) {
                                    SvgaAnimationPlayer(
                                        source = rx.imageUri,
                                        contentDescription = rx.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    AsyncImage(
                                        model = LocalImageStorage.resolveImageModel(
                                            context = context,
                                            candidateUri = rx.imageUri,
                                            defaultFallbackRes = com.erlive.app.R.drawable.thumb_party_emoji_01
                                        ),
                                        contentDescription = rx.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(rx.name, color = AdminColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                val kind = if (rx.isSvga) "SVGA" else "Image/GIF"
                                Text("Tab: ${rx.category} • $kind", color = AdminColors.Purple, fontSize = 11.5.sp)
                            }

                            if (canManage) {
                                IconButton(
                                    onClick = {
                                        DynamicReactionStorage.deleteReaction(context, rx.id)
                                        Toast.makeText(context, "Reaction removed", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(AdminColors.Pink.copy(alpha = 0.14f))
                                        .testTag("delete_reaction_${rx.id}")
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Reaction", tint = AdminColors.Pink)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("All") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = Color.White,
            title = { Text("Reaction", color = AdminColors.Pink, fontWeight = FontWeight.Black) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        placeholder = { Text("Enter Name") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("reaction_name_input")
                    )

                    Text("Category Tab", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        DynamicReactionStorage.REACTION_CATEGORIES.forEach { tab ->
                            FilterChip(
                                selected = category == tab,
                                onClick = { category = tab },
                                colors = adminFilterChipColors(),
                                label = { Text(tab, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = AdminColors.Cyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (pickedUri != null && !pickedIsSvga) "Image / GIF Selected ✓" else "Choose Image / GIF File",
                            color = AdminColors.Cyan
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            svgaPicker.launch(arrayOf("application/octet-stream", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = AdminColors.Purple)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (pickedIsSvga) "SVGA Selected ✓" else "Choose SVGA File (.svga)",
                            color = AdminColors.Purple
                        )
                    }

                    if (!pickedUri.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .align(Alignment.CenterHorizontally)
                                .background(AdminColors.Purple.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (pickedIsSvga) {
                                SvgaAnimationPlayer(
                                    source = pickedUri.orEmpty(),
                                    contentDescription = "SVGA Preview",
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = pickedUri,
                                    contentDescription = "Preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pickedUri.isNullOrBlank()) {
                            Toast.makeText(context, "Please choose an image, GIF, or SVGA file", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        DynamicReactionStorage.saveReaction(
                            context,
                            CustomReactionItem(
                                id = "rx_${System.currentTimeMillis()}",
                                name = name.trim().ifBlank { "Reaction" },
                                category = category,
                                imageUri = pickedUri.orEmpty(),
                                isSvga = pickedIsSvga
                            )
                        )
                        Toast.makeText(context, "Reaction added to Party Room!", Toast.LENGTH_SHORT).show()
                        showDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Pink, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("reaction_submit_btn")
                ) {
                    Text("Submit", fontWeight = FontWeight.Black)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Close", color = AdminColors.TextSecondary)
                }
            }
        )
    }
}

// =============================================================================
// 3. MULTI IMAGE / GIF GIFT DIALOG (Supports batch upload + Category dropdown + VIP-only)
// =============================================================================
@Composable
fun MultiImageGiftDialog(
    categories: List<String>,
    onDismiss: () -> Unit,
    onSaveMultiple: (List<VirtualGiftItem>) -> Unit
) {
    val context = LocalContext.current
    var coinText by remember { mutableStateOf("20") }
    var displayName by remember { mutableStateOf("") }
    var vipOnly by remember { mutableStateOf(false) }
    var selectedCategory by remember(categories) { mutableStateOf(categories.firstOrNull() ?: "Popular") }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var pickedUris by remember { mutableStateOf<List<String>>(emptyList()) }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pickedUris = uris.map { it.toString() }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("Gift Dialog (Image / GIF)", color = AdminColors.Pink, fontWeight = FontWeight.Black) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = coinText,
                    onValueChange = { coinText = it.filter { c -> c.isDigit() } },
                    label = { Text("Coin / Diamonds") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = adminOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Gift display name") },
                    placeholder = { Text("Promise ring") },
                    singleLine = true,
                    colors = adminOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { vipOnly = !vipOnly }
                ) {
                    Checkbox(checked = vipOnly, onCheckedChange = { vipOnly = it })
                    Text(
                        "VIP-only gift (Privileged Gifts)",
                        color = AdminColors.TextPrimary,
                        fontSize = 12.sp
                    )
                }

                Text("Category", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { categoryMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text(selectedCategory, color = AdminColors.TextPrimary, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = AdminColors.TextPrimary)
                    }
                    DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    selectedCategory = cat
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Text("Select (Multiple) Image or GIF", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AdminColors.Purple.copy(alpha = 0.05f),
                    border = BorderStroke(1.5.dp, AdminColors.Purple.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 96.dp)
                        .clickable {
                            multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("gift_multi_pick_btn")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                        if (pickedUris.isEmpty()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Add, contentDescription = "Pick Images", tint = AdminColors.TextPrimary, modifier = Modifier.size(36.dp))
                                Text("Tap to select 1 or more images / GIFs", color = AdminColors.TextSecondary, fontSize = 11.sp)
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                pickedUris.take(4).forEach { uri ->
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                if (pickedUris.size > 4) {
                                    Text("+${pickedUris.size - 4}", color = AdminColors.Purple, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (pickedUris.isEmpty()) {
                        Toast.makeText(context, "Select at least one Image or GIF", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    val price = coinText.toLongOrNull() ?: 20L
                    val base = System.currentTimeMillis()
                    val items = pickedUris.mapIndexed { idx, uri ->
                        val itemName = when {
                            displayName.isNotBlank() && pickedUris.size == 1 -> displayName.trim()
                            displayName.isNotBlank() -> "${displayName.trim()} ${idx + 1}"
                            else -> "Gift ${idx + 1}"
                        }
                        VirtualGiftItem(
                            giftId = "gift_${base}_$idx",
                            name = itemName,
                            category = selectedCategory,
                            priceDiamonds = price,
                            effectLabel = "Animated Gift",
                            isEnabled = true,
                            emoji = "🎁",
                            imageUri = uri,
                            videoUri = "",
                            vipOnly = vipOnly
                        )
                    }
                    onSaveMultiple(items)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Pink, contentColor = Color.White),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Submit", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Close", color = AdminColors.TextSecondary)
            }
        }
    )
}
