package com.example.admin.ui.tabs

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.admin.model.AccessFrameItem
import com.example.admin.model.AdminRole
import com.example.admin.model.AdminStaffMember
import com.example.admin.model.GiveawayDuration
import com.example.admin.model.GiveawayGrantRecord
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminFilterChipColors
import com.example.admin.ui.adminOutlinedTextFieldColors
import com.example.admin.viewmodel.AdminViewModel
import com.example.ui.storage.OwnerBadgeImage
import com.example.ui.storage.PresetBadgeDef
import com.example.ui.storage.PresetOwnerBadges

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GiveawayTab(viewModel: AdminViewModel) {
    val authSession by viewModel.authSession.collectAsStateWithLifecycle()
    val staffMembers by viewModel.staffMembers.collectAsStateWithLifecycle()
    val accessFrames by viewModel.accessFrames.collectAsStateWithLifecycle()
    val giveawayGrants by viewModel.giveawayGrants.collectAsStateWithLifecycle()

    val role = authSession.role
    if (role == AdminRole.OWNER) {
        OwnerGiveawaySection(
            staffMembers = staffMembers,
            accessFrames = accessFrames,
            giveawayGrants = giveawayGrants,
            viewModel = viewModel
        )
    } else if (role == AdminRole.MANAGER && authSession.canGiveFrames) {
        val allowedFrames = remember(accessFrames, authSession.grantedAccessFrameIds) {
            accessFrames.filter { authSession.grantedAccessFrameIds.contains(it.frameId) }
        }
        ManagerFrameGiveawaySection(
            allowedFrames = allowedFrames,
            viewModel = viewModel
        )
    } else {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp).testTag("giveaway_no_access"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AdminColors.SurfaceCard,
                border = BorderStroke(1.dp, AdminColors.CoralRed.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = "Access Restricted",
                        tint = AdminColors.CoralRed,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        "Giveaway Access Disabled",
                        color = AdminColors.TextPrimary,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp
                    )
                    Text(
                        "Ask Owner to grant Access Frames from the Giveaway section.",
                        color = AdminColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerGiveawaySection(
    staffMembers: List<AdminStaffMember>,
    accessFrames: List<AccessFrameItem>,
    giveawayGrants: List<GiveawayGrantRecord>,
    viewModel: AdminViewModel
) {
    // 0: User Badge, 1: User Frame, 2: Manager Badge, 3: Access Frame
    var selectedSubTab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("giveaway_owner_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(
                "GIVEAWAY • গিভওয়ে",
                color = AdminColors.Gold,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )
            Text(
                "Select built-in Badges, enter a custom Badge directly, or upload Frames to Users, Managers & Staff",
                color = AdminColors.TextSecondary,
                fontSize = 11.5.sp
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val tabs = listOf(
                "user_badge" to "User Badge",
                "user_frame" to "User Frame",
                "manager_badge" to "Manager Badge",
                "access_frame" to "Access Frame"
            )
            tabs.forEachIndexed { index, (tagKey, label) ->
                FilterChip(
                    selected = selectedSubTab == index,
                    onClick = { selectedSubTab = index },
                    colors = adminFilterChipColors(),
                    label = { Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("giveaway_subtab_$tagKey")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedSubTab) {
                0 -> item { UserRewardGiveawayCard(isFrame = false, viewModel = viewModel) }
                1 -> item { UserRewardGiveawayCard(isFrame = true, viewModel = viewModel) }
                2 -> item { ManagerStaffBadgeCard(staffMembers = staffMembers, viewModel = viewModel) }
                3 -> item {
                    OwnerAccessFrameCard(
                        staffMembers = staffMembers,
                        accessFrames = accessFrames,
                        viewModel = viewModel
                    )
                }
            }

            item {
                Text(
                    "RECENT GIVEAWAY GRANTS (${giveawayGrants.size})",
                    color = AdminColors.Cyan,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
            }

            if (giveawayGrants.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AdminColors.SurfaceCard,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No giveaways dispatched yet.",
                            color = AdminColors.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(giveawayGrants, key = { it.grantId }) { grant ->
                    GiveawayGrantHistoryCard(
                        grant = grant,
                        onRevoke = { viewModel.revokeGiveawayGrant(grant.grantId) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetBadgeSelectorGrid(
    selectedBadgeUri: String,
    testTagPrefix: String,
    onSelectBadge: (PresetBadgeDef) -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        PresetOwnerBadges.allBadges.forEach { badge ->
            val isSelected = selectedBadgeUri == badge.uriKey || selectedBadgeUri == badge.id
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) AdminColors.GoldBright.copy(alpha = 0.14f) else Color.White,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) AdminColors.Gold else AdminColors.SurfaceBorder
                ),
                modifier = Modifier
                    .width(96.dp)
                    .clickable { onSelectBadge(badge) }
                    .testTag("${testTagPrefix}_${badge.id}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OwnerBadgeImage(
                        uriOrKey = badge.uriKey,
                        contentDescription = badge.title,
                        modifier = Modifier.height(34.dp).fillMaxWidth(),
                        contentScale = ContentScale.Fit
                    )
                    Text(
                        text = badge.title,
                        color = if (isSelected) AdminColors.Gold else AdminColors.TextPrimary,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserRewardGiveawayCard(
    isFrame: Boolean,
    viewModel: AdminViewModel
) {
    val defaultBadge = PresetOwnerBadges.allBadges.first()
    var targetUserId by remember(isFrame) { mutableStateOf("") }
    var title by remember(isFrame) { mutableStateOf(if (isFrame) "" else defaultBadge.title) }
    var lastAutoBadgeTitle by remember(isFrame) { mutableStateOf(if (isFrame) "" else defaultBadge.title) }
    var selectedUri by remember(isFrame) { mutableStateOf(if (isFrame) "" else defaultBadge.uriKey) }
    var selectedDuration by remember(isFrame) { mutableStateOf(GiveawayDuration.DAYS_7) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedUri = uri.toString()
        }
    }

    val tagPrefix = if (isFrame) "giveaway_user_frame" else "giveaway_user_badge"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AdminColors.SurfaceCard,
        border = BorderStroke(1.dp, AdminColors.Gold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                if (isFrame) "Give Profile Frame to User" else "Give Badge to User",
                color = AdminColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )

            if (isFrame) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AdminColors.SurfaceElevated,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.size(64.dp)
                    ) {
                        if (selectedUri.isNotBlank()) {
                            AsyncImage(
                                model = selectedUri,
                                contentDescription = "Selected Frame",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = "Preview",
                                    tint = AdminColors.Gold
                                )
                            }
                        }
                    }
                    Button(
                        onClick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Purple, contentColor = Color.White),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("${tagPrefix}_pick_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Frame Photo", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            } else {
                Text(
                    "Direct Custom Badge Input (Gallery / URI / Embedded)",
                    color = AdminColors.Purple,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdminColors.SurfaceElevated,
                    border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, AdminColors.Gold.copy(alpha = 0.5f)),
                            modifier = Modifier.size(56.dp)
                        ) {
                            if (selectedUri.isNotBlank()) {
                                OwnerBadgeImage(
                                    uriOrKey = selectedUri,
                                    contentDescription = "Selected Badge Preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Icon(Icons.Default.Verified, contentDescription = "Badge Preview", tint = AdminColors.Gold)
                                }
                            }
                        }
                        Button(
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Purple, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("${tagPrefix}_pick_btn")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Badge Photo", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                        if (selectedUri.isNotBlank()) {
                            OutlinedButton(
                                onClick = { selectedUri = "" },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("${tagPrefix}_clear_uri_btn")
                            ) {
                                Text("Clear", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextSecondary)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = selectedUri,
                    onValueChange = { selectedUri = it },
                    label = { Text("Direct Badge Image URI / Key (Optional)") },
                    placeholder = { Text("e.g. content://..., https://..., or res://badge_custom_gamer", fontSize = 11.sp) },
                    singleLine = true,
                    colors = adminOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_uri_input")
                )
                Text(
                    "Or pick from ${PresetOwnerBadges.allBadges.size} Embedded Badges:",
                    color = AdminColors.TextSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                PresetBadgeSelectorGrid(
                    selectedBadgeUri = selectedUri,
                    testTagPrefix = "preset_badge_option",
                    onSelectBadge = { badge ->
                        selectedUri = badge.uriKey
                        if (title.isBlank() || title == lastAutoBadgeTitle) {
                            title = badge.title
                        }
                        lastAutoBadgeTitle = badge.title
                    }
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (isFrame) "Frame Name" else "Badge Title (Direct Input)") },
                singleLine = true,
                colors = adminOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_title_input")
            )

            OutlinedTextField(
                value = targetUserId,
                onValueChange = { targetUserId = it },
                label = { Text("Target User ID") },
                singleLine = true,
                colors = adminOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("${tagPrefix}_uid_input")
            )

            Text("Validity Duration", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GiveawayDuration.entries.forEach { dur ->
                    FilterChip(
                        selected = selectedDuration == dur,
                        onClick = { selectedDuration = dur },
                        colors = adminFilterChipColors(),
                        label = { Text(dur.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("giveaway_duration_${dur.name.lowercase()}")
                    )
                }
            }

            Button(
                onClick = {
                    if (isFrame) {
                        viewModel.giveUserFrame(
                            targetUserId = targetUserId,
                            title = title,
                            imageUri = selectedUri,
                            duration = selectedDuration
                        )
                    } else {
                        viewModel.giveUserBadge(
                            targetUserId = targetUserId,
                            title = title,
                            imageUri = selectedUri,
                            duration = selectedDuration
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("${tagPrefix}_send_btn")
            ) {
                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isFrame) "Send Frame to User" else "Send Badge to User",
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun ManagerStaffBadgeCard(
    staffMembers: List<AdminStaffMember>,
    viewModel: AdminViewModel
) {
    val defaultBadge = PresetOwnerBadges.allBadges.first()
    var selectedStaffUid by remember { mutableStateOf("") }
    var badgeTitle by remember { mutableStateOf(defaultBadge.title) }
    var lastAutoBadgeTitle by remember { mutableStateOf(defaultBadge.title) }
    var badgeUri by remember { mutableStateOf(defaultBadge.uriKey) }

    val staffBadgePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            badgeUri = uri.toString()
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AdminColors.SurfaceCard,
        border = BorderStroke(1.dp, AdminColors.Cyan.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Assign Manager / Staff Badge", color = AdminColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black)
            Text(
                "Enter a custom badge directly, pick a gallery image, or select any of the ${PresetOwnerBadges.allBadges.size} embedded badges for Manager, Admin, BD, CS, or Portal.",
                color = AdminColors.TextSecondary,
                fontSize = 11.5.sp
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AdminColors.SurfaceElevated,
                border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AdminColors.Gold.copy(alpha = 0.5f)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        if (badgeUri.isNotBlank()) {
                            OwnerBadgeImage(
                                uriOrKey = badgeUri,
                                contentDescription = "Staff Badge Preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(4.dp)
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                Icon(Icons.Default.Verified, contentDescription = "Staff Badge Preview", tint = AdminColors.Gold)
                            }
                        }
                    }
                    Button(
                        onClick = {
                            staffBadgePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Purple, contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("giveaway_staff_badge_pick_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Badge Photo", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                    }
                    if (badgeUri.isNotBlank()) {
                        OutlinedButton(
                            onClick = { badgeUri = "" },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Clear", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = AdminColors.TextSecondary)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = badgeUri,
                onValueChange = { badgeUri = it },
                label = { Text("Direct Badge Image URI / Key (Optional)") },
                singleLine = true,
                colors = adminOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("giveaway_staff_badge_uri_input")
            )

            PresetBadgeSelectorGrid(
                selectedBadgeUri = badgeUri,
                testTagPrefix = "staff_preset_badge_option",
                onSelectBadge = { badge ->
                    badgeUri = badge.uriKey
                    if (badgeTitle.isBlank() || badgeTitle == lastAutoBadgeTitle) {
                        badgeTitle = badge.title
                    }
                    lastAutoBadgeTitle = badge.title
                }
            )

            OutlinedTextField(
                value = badgeTitle,
                onValueChange = { badgeTitle = it },
                label = { Text("Staff Badge Title (Direct Input)") },
                singleLine = true,
                colors = adminOutlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("giveaway_staff_badge_title_input")
            )

            Text("Select Staff / Portal Member", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            if (staffMembers.isEmpty()) {
                Text("No staff members registered yet. Add staff in Roles & Staff.", color = AdminColors.TextMuted, fontSize = 11.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    staffMembers.forEach { member ->
                        val isSelected = selectedStaffUid == member.uid
                        val avatarUri = viewModel.resolveUserAvatar(member.uid)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) AdminColors.Purple.copy(alpha = 0.10f) else Color.White,
                            border = BorderStroke(1.dp, if (isSelected) AdminColors.Purple else AdminColors.SurfaceBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedStaffUid = member.uid }
                                .testTag("staff_badge_target_${member.uid}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (!avatarUri.isNullOrBlank()) {
                                    AsyncImage(
                                        model = avatarUri,
                                        contentDescription = member.displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(36.dp).clip(CircleShape)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(AdminColors.Purple.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = (member.displayName.firstOrNull() ?: 'S').uppercase(),
                                            color = AdminColors.Purple,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${member.displayName} (${member.role.displayName})",
                                        color = AdminColors.TextPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "ID: ${member.uid} • ${member.email}",
                                        color = AdminColors.TextSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!member.staffBadgeUri.isNullOrBlank()) {
                                    OwnerBadgeImage(
                                        uriOrKey = member.staffBadgeUri,
                                        contentDescription = member.staffBadgeTitle,
                                        modifier = Modifier.height(22.dp).widthIn(min = 24.dp, max = 56.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { selectedStaffUid = member.uid }
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.assignStaffBadge(
                        staffUid = selectedStaffUid,
                        badgeTitle = badgeTitle,
                        badgeUri = badgeUri
                    )
                },
                enabled = selectedStaffUid.isNotBlank() && (badgeUri.isNotBlank() || badgeTitle.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("giveaway_staff_badge_send_btn")
            ) {
                Text("Assign Badge to Staff", fontWeight = FontWeight.Black, fontSize = 13.sp)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerAccessFrameCard(
    staffMembers: List<AdminStaffMember>,
    accessFrames: List<AccessFrameItem>,
    viewModel: AdminViewModel
) {
    var frameTitle by remember { mutableStateOf("") }
    var pendingFrameUri by remember { mutableStateOf("") }
    var selectedFrameIds by remember(accessFrames) {
        mutableStateOf(accessFrames.map { it.frameId }.toSet())
    }

    val managers = remember(staffMembers) {
        staffMembers.filter { it.role == AdminRole.MANAGER && it.status.equals("ACTIVE", ignoreCase = true) }
    }

    var checkedManagers by remember(managers) {
        mutableStateOf(managers.filter { it.canGiveFrames }.map { it.uid }.toSet())
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pendingFrameUri = uri.toString()
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AdminColors.SurfaceCard,
        border = BorderStroke(1.dp, AdminColors.Gold.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().testTag("access_frame_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Access Frame • এক্সেস ফ্রেম",
                color = AdminColors.Gold,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                "Upload Frame images from Gallery and grant/revoke Manager permission with Checkbox.",
                color = AdminColors.TextSecondary,
                fontSize = 11.sp
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AdminColors.SurfaceElevated,
                    border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                    modifier = Modifier.size(56.dp)
                ) {
                    if (pendingFrameUri.isNotBlank()) {
                        AsyncImage(
                            model = pendingFrameUri,
                            contentDescription = "Access Frame Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(Icons.Default.FilterFrames, contentDescription = null, tint = AdminColors.Gold)
                        }
                    }
                }
                Button(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Purple, contentColor = Color.White),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("giveaway_access_frame_pick_btn")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Access Frame", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = frameTitle,
                    onValueChange = { frameTitle = it },
                    label = { Text("Access Frame Title") },
                    singleLine = true,
                    colors = adminOutlinedTextFieldColors(),
                    modifier = Modifier.weight(1f).testTag("giveaway_access_frame_title_input")
                )
                Button(
                    onClick = {
                        viewModel.addAccessFrame(frameTitle, pendingFrameUri)
                        frameTitle = ""
                        pendingFrameUri = ""
                    },
                    enabled = pendingFrameUri.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Emerald, contentColor = Color.White),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("giveaway_access_frame_add_btn")
                ) {
                    Text("Add", fontWeight = FontWeight.Black)
                }
            }

            if (accessFrames.isNotEmpty()) {
                Text("Available Access Frames (${accessFrames.size})", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    accessFrames.forEach { frame ->
                        val isPicked = selectedFrameIds.contains(frame.frameId)
                        FilterChip(
                            selected = isPicked,
                            onClick = {
                                selectedFrameIds = if (isPicked) selectedFrameIds - frame.frameId else selectedFrameIds + frame.frameId
                            },
                            colors = adminFilterChipColors(),
                            leadingIcon = {
                                AsyncImage(
                                    model = frame.imageUri,
                                    contentDescription = frame.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(22.dp).clip(RoundedCornerShape(4.dp))
                                )
                            },
                            label = { Text(frame.title, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("access_frame_chip_${frame.frameId}")
                        )
                    }
                }
            }

            HorizontalDivider(color = AdminColors.Divider)
            Text("Authorized Managers", color = AdminColors.Cyan, fontSize = 12.5.sp, fontWeight = FontWeight.Black)

            if (managers.isEmpty()) {
                Text(
                    "No active Managers found. Create a Manager in Rules & Staff first.",
                    color = AdminColors.TextMuted,
                    fontSize = 11.5.sp
                )
            } else {
                managers.forEach { mgr ->
                    val isChecked = checkedManagers.contains(mgr.uid)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(
                            1.dp,
                            if (mgr.canGiveFrames) AdminColors.Emerald.copy(alpha = 0.7f) else AdminColors.SurfaceBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        checkedManagers = checkedManagers + mgr.uid
                                    } else {
                                        checkedManagers = checkedManagers - mgr.uid
                                        viewModel.setManagerFrameAccess(mgr.uid, false, emptyList())
                                    }
                                },
                                modifier = Modifier.testTag("manager_access_checkbox_${mgr.uid}")
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mgr.displayName, color = AdminColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(mgr.email, color = AdminColors.TextSecondary, fontSize = 11.sp)
                                if (mgr.canGiveFrames) {
                                    Text(
                                        "Active • ${mgr.grantedAccessFrameIds.size} frame(s) unlocked",
                                        color = AdminColors.Emerald,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val idsToGrant = selectedFrameIds.toList().ifEmpty { accessFrames.map { it.frameId } }
                        managers.forEach { mgr ->
                            val grant = checkedManagers.contains(mgr.uid)
                            viewModel.setManagerFrameAccess(
                                managerUid = mgr.uid,
                                canGiveFrames = grant,
                                accessFrameIds = if (grant) idsToGrant else emptyList()
                            )
                        }
                    },
                    enabled = accessFrames.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("giveaway_access_send_btn")
                ) {
                    Text("Send Access Frames", fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManagerFrameGiveawaySection(
    allowedFrames: List<AccessFrameItem>,
    viewModel: AdminViewModel
) {
    var selectedFrameId by remember(allowedFrames) {
        mutableStateOf(allowedFrames.firstOrNull()?.frameId.orEmpty())
    }
    var targetUserId by remember { mutableStateOf("") }
    var selectedDuration by remember { mutableStateOf(GiveawayDuration.DAYS_7) }

    val selectedFrame = allowedFrames.firstOrNull { it.frameId == selectedFrameId } ?: allowedFrames.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("manager_giveaway_frames_view"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("GIVEAWAY FRAMES", color = AdminColors.Gold, fontSize = 15.sp, fontWeight = FontWeight.Black)
            Text(
                "Send Owner-approved Access Frames to verified User IDs.",
                color = AdminColors.TextSecondary,
                fontSize = 11.5.sp
            )
        }

        if (allowedFrames.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "No frames are currently assigned to your Manager account.",
                        color = AdminColors.TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(allowedFrames, key = { it.frameId }) { frame ->
                val isSelected = selectedFrame?.frameId == frame.frameId
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) AdminColors.Purple.copy(alpha = 0.10f) else AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, if (isSelected) AdminColors.Purple else AdminColors.SurfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedFrameId = frame.frameId }
                        .testTag("manager_frame_option_${frame.frameId}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = frame.imageUri,
                            contentDescription = frame.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Text(frame.title, color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                        RadioButton(selected = isSelected, onClick = { selectedFrameId = frame.frameId })
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.Cyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = targetUserId,
                            onValueChange = { targetUserId = it },
                            label = { Text("Target User ID") },
                            singleLine = true,
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("manager_giveaway_uid_input")
                        )
                        Text("Validity Duration", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GiveawayDuration.entries.forEach { dur ->
                                FilterChip(
                                    selected = selectedDuration == dur,
                                    onClick = { selectedDuration = dur },
                                    colors = adminFilterChipColors(),
                                    label = { Text(dur.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    modifier = Modifier.testTag("manager_duration_${dur.name.lowercase()}")
                                )
                            }
                        }
                        Button(
                            onClick = {
                                val chosen = selectedFrame ?: return@Button
                                viewModel.giveUserFrame(
                                    targetUserId = targetUserId,
                                    title = chosen.title,
                                    imageUri = chosen.imageUri,
                                    duration = selectedDuration,
                                    accessFrameId = chosen.frameId
                                )
                            },
                            enabled = selectedFrame != null && targetUserId.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("manager_giveaway_send_btn")
                        ) {
                            Text("Send Frame to User", fontWeight = FontWeight.Black, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GiveawayGrantHistoryCard(
    grant: GiveawayGrantRecord,
    onRevoke: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AdminColors.SurfaceCard,
        border = BorderStroke(
            1.dp,
            if (grant.isRevoked) AdminColors.CoralRed.copy(alpha = 0.4f) else AdminColors.SurfaceBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OwnerBadgeImage(
                uriOrKey = grant.imageUri,
                contentDescription = grant.title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(48.dp, 36.dp).clip(RoundedCornerShape(8.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "${grant.title} (${grant.targetType.name.replace('_', ' ')})",
                    color = AdminColors.TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "User ID: ${grant.targetUserId} • ${grant.durationLabel}",
                    color = AdminColors.Cyan,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!grant.isRevoked) {
                OutlinedButton(
                    onClick = onRevoke,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("giveaway_revoke_${grant.grantId}")
                ) {
                    Text("Revoke", color = AdminColors.CoralRed, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Text("REVOKED", color = AdminColors.CoralRed, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
