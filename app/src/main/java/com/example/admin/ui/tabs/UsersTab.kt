package com.example.admin.ui.tabs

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.erlive.app.R
import com.example.admin.model.AdminPermission
import com.example.admin.model.UserProfileData
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminFilterChipColors
import com.example.admin.ui.adminOutlinedTextFieldColors
import com.example.admin.viewmodel.AdminViewModel
import com.example.ui.storage.LocalImageStorage
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

private data class BanDurationOption(
    val label: String,
    val durationMs: Long,
    val isDeviceBan: Boolean = false
)

private val BAN_DURATION_OPTIONS = listOf(
    BanDurationOption("1 Hour", 3_600_000L),
    BanDurationOption("12 Hours", 43_200_000L),
    BanDurationOption("24 Hours", 86_400_000L),
    BanDurationOption("3 Days", 259_200_000L),
    BanDurationOption("7 Days", 604_800_000L),
    BanDurationOption("30 Days", 2_592_000_000L),
    BanDurationOption("1 Year", 31_536_000_000L),
    BanDurationOption("Permanent", -1L),
    BanDurationOption("Device Ban", -1L, isDeviceBan = true)
)

@Composable
fun UsersTab(viewModel: AdminViewModel) {
    val context = LocalContext.current
    val users by viewModel.filteredUsers.collectAsStateWithLifecycle()
    val query by viewModel.userSearchQuery.collectAsStateWithLifecycle()
    val bannedOnly by viewModel.userFilterBannedOnly.collectAsStateWithLifecycle()
    val canManage = viewModel.hasPermission(AdminPermission.MANAGE_USERS)
    val canAdjustEconomy = viewModel.hasPermission(AdminPermission.MANAGE_COINS)
    val canGrantPanelAccess = viewModel.hasPermission(AdminPermission.MANAGE_STAFF)

    var inspectingUser by remember { mutableStateOf<UserProfileData?>(null) }
    var economyUser by remember { mutableStateOf<UserProfileData?>(null) }
    var idSeatsTargetUser by remember { mutableStateOf<UserProfileData?>(null) }

    // Direct ID & Device Ban state
    var quickBanUid by remember { mutableStateOf("") }
    var quickBanDeviceId by remember { mutableStateOf("") }
    var showBanDurationDialog by remember { mutableStateOf(false) }

    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).testTag("admin_users_tab")) {
        if (canManage) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AdminColors.SurfaceCard,
                border = BorderStroke(1.dp, AdminColors.CoralRed.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ID & DEVICE BAN / QUICK PERKS", color = AdminColors.CoralRed, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = quickBanUid,
                            onValueChange = { quickBanUid = it },
                            label = { Text("User ID", fontSize = 11.sp) },
                            singleLine = true,
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.weight(1f).testTag("ban_user_id_input")
                        )
                        OutlinedTextField(
                            value = quickBanDeviceId,
                            onValueChange = { quickBanDeviceId = it },
                            label = { Text("Device ID (Opt.)", fontSize = 11.sp) },
                            singleLine = true,
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.weight(1f).testTag("ban_device_id_input")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { showBanDurationDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = AdminColors.CoralRed),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(46.dp).testTag("quick_ban_btn")
                        ) {
                            Icon(Icons.Default.Block, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ban User", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                        OutlinedButton(
                            onClick = {
                                val target = quickBanUid.trim().ifBlank { query.trim() }
                                val matched = users.firstOrNull {
                                    it.uid.equals(target, ignoreCase = true) ||
                                        it.pid.equals(target, ignoreCase = true) ||
                                        it.username.equals(target, ignoreCase = true)
                                }
                                idSeatsTargetUser = matched ?: UserProfileData(
                                    uid = target.ifBlank { "" },
                                    pid = target.ifBlank { "" },
                                    displayName = if (target.isBlank()) "Target User" else "User $target",
                                    username = target,
                                    email = ""
                                )
                            },
                            border = BorderStroke(1.2.dp, AdminColors.Gold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(46.dp).testTag("quick_id_seats_btn")
                        ) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = AdminColors.Gold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ID / 32 Seats", color = AdminColors.Gold, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.setUserSearchQuery(it) },
                placeholder = { Text("Search PID, UID, or username...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AdminColors.Cyan) },
                singleLine = true,
                colors = adminOutlinedTextFieldColors(),
                modifier = Modifier.weight(1f).testTag("users_search_input")
            )
            FilterChip(
                selected = bannedOnly,
                onClick = { viewModel.toggleBannedFilter() },
                colors = adminFilterChipColors(),
                label = { Text("Banned", fontSize = 11.sp) }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("Users (${users.size}) — Passwords & private credentials hidden", color = AdminColors.TextSecondary, fontSize = 11.sp)
        Spacer(modifier = Modifier.height(8.dp))

        if (users.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AdminColors.SurfaceCard,
                border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("No matching users in current scope.", color = AdminColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(16.dp))
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(users, key = { it.uid }) { user ->
                    val borderColor = when {
                        user.isBanned -> AdminColors.CoralRed
                        user.isGoldenId -> Color(0xFFFFB300)
                        else -> AdminColors.SurfaceBorder
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(if (user.isGoldenId) 1.5.dp else 1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // User Avatar Circle
                                val avatarModel = remember(user.uid, user.avatarUri) {
                                    LocalImageStorage.resolveImageModel(
                                        context = context,
                                        candidateUri = user.avatarUri,
                                        imageType = LocalImageStorage.ImageType.PROFILE,
                                        entityId = user.uid,
                                        defaultFallbackRes = R.drawable.img_streamer_girl
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                if (user.isGoldenId) listOf(Color(0xFFFFD700), Color(0xFFFF8F00))
                                                else listOf(Color(0xFFE0E7FF), Color(0xFFF3E8FF))
                                            )
                                        )
                                        .border(
                                            width = if (user.isGoldenId) 2.dp else 1.dp,
                                            color = if (user.isGoldenId) Color(0xFFFFB300) else AdminColors.SurfaceBorder,
                                            shape = CircleShape
                                        )
                                        .testTag("users_avatar_${user.uid}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = avatarModel,
                                        contentDescription = "${user.displayName} avatar",
                                        contentScale = ContentScale.Crop,
                                        error = painterResource(id = R.drawable.img_streamer_girl),
                                        fallback = painterResource(id = R.drawable.img_streamer_girl),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            user.displayName,
                                            color = AdminColors.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        if (user.isGoldenId) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0xFFFFF8E1),
                                                border = BorderStroke(1.dp, Color(0xFFFFB300))
                                            ) {
                                                Text(
                                                    "👑 GOLDEN ID",
                                                    color = Color(0xFFB45309),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "ID: ${user.pid}${if (user.pid != user.uid) " (UID: ${user.uid})" else ""} • ${user.countryFlag} ${user.country}",
                                        color = if (user.isGoldenId) Color(0xFFB45309) else AdminColors.TextSecondary,
                                        fontWeight = if (user.isGoldenId) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 11.sp
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "Lv.${user.level}${if (user.vipLevel > 0) " • VIP ${user.vipLevel}" else ""} • ${if (user.isOnline) "ONLINE" else "OFFLINE"}",
                                            color = AdminColors.TextSecondary,
                                            fontSize = 10.5.sp
                                        )
                                        if (user.maxPartySeats >= 32) {
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = AdminColors.Cyan.copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    "32 SEATS",
                                                    color = AdminColors.Cyan,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        if (user.isPanelAuthorized) {
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = AdminColors.Emerald.copy(alpha = 0.15f)
                                            ) {
                                                Text(
                                                    "PANEL",
                                                    color = AdminColors.Emerald,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (user.isBanned) {
                                        Text("BANNED: ${user.banReason}", color = AdminColors.CoralRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text("💎 ${nf.format(user.diamondBalance)}", color = AdminColors.Cyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("🪙 ${nf.format(user.coinBalance)}", color = AdminColors.Gold, fontSize = 11.sp)
                                }
                            }
                            @OptIn(ExperimentalLayoutApi::class)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { inspectingUser = user },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) { Text("Details", color = AdminColors.TextPrimary, fontSize = 11.sp) }

                                if (canManage) {
                                    OutlinedButton(
                                        onClick = { idSeatsTargetUser = user },
                                        border = BorderStroke(1.dp, Color(0xFFFFB300)),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("btn_edit_user_id_seats_${user.uid}")
                                    ) {
                                        Text("ID / 32-Seat", color = Color(0xFFB45309), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            if (user.isBanned) {
                                                viewModel.unbanUser(user.uid)
                                            } else {
                                                quickBanUid = user.uid
                                                quickBanDeviceId = user.deviceId
                                                showBanDurationDialog = true
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            if (user.isBanned) "Unban" else "Ban",
                                            color = if (user.isBanned) AdminColors.Emerald else AdminColors.CoralRed,
                                            fontSize = 11.sp
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.toggleUserRestrict(user.uid) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (user.isRestricted) "Unrestrict" else "Restrict", fontSize = 11.sp)
                                    }
                                }

                                if (canAdjustEconomy) {
                                    OutlinedButton(
                                        onClick = { economyUser = user },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) { Text("Wallet", color = AdminColors.Gold, fontSize = 11.sp) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBanDurationDialog) {
        var selectedOption by remember { mutableStateOf(BAN_DURATION_OPTIONS[2]) } // default 24 Hours
        var reason by remember { mutableStateOf("") }
        var dialogDeviceId by remember { mutableStateOf(quickBanDeviceId) }

        AlertDialog(
            onDismissRequest = { showBanDurationDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    "Ban Duration • ${quickBanUid.ifBlank { dialogDeviceId.ifBlank { "Target" } }}",
                    color = AdminColors.CoralRed,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Select Ban Duration (English):", color = AdminColors.TextSecondary, fontSize = 12.sp)
                    BAN_DURATION_OPTIONS.forEach { opt ->
                        val selected = selectedOption.label == opt.label
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) AdminColors.CoralRed.copy(alpha = 0.12f) else AdminColors.SurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) AdminColors.CoralRed else AdminColors.SurfaceBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedOption = opt }
                                .testTag("ban_option_${opt.label.lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(opt.label, color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                RadioButton(selected = selected, onClick = { selectedOption = opt })
                            }
                        }
                    }
                    if (selectedOption.isDeviceBan) {
                        OutlinedTextField(
                            value = dialogDeviceId,
                            onValueChange = { dialogDeviceId = it },
                            label = { Text("Device ID to Block") },
                            singleLine = true,
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason (Optional)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.banUserWithDuration(
                            targetUid = quickBanUid,
                            durationLabel = selectedOption.label,
                            durationMs = selectedOption.durationMs,
                            deviceBanId = dialogDeviceId,
                            reason = reason
                        )
                        showBanDurationDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.CoralRed),
                    modifier = Modifier.testTag("confirm_ban_dialog_btn")
                ) { Text("Ban", color = Color.White, fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { showBanDurationDialog = false }) { Text("Cancel") }
            }
        )
    }

    inspectingUser?.let { u ->
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        AlertDialog(
            onDismissRequest = { inspectingUser = null },
            containerColor = Color.White,
            title = {
                Text(
                    "${u.displayName} (ID ${u.pid}${if (u.isGoldenId) " • GOLDEN" else ""})",
                    color = AdminColors.Gold,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("UID: ${u.uid}", color = AdminColors.TextPrimary, fontSize = 12.sp)
                    Text("Display ID: ${u.pid}", color = AdminColors.TextPrimary, fontSize = 12.sp)
                    Text("Golden ID: ${if (u.isGoldenId) "Active 👑" else "Off"}", color = AdminColors.Gold, fontSize = 12.sp)
                    Text("Party Room Seat Limit: ${u.maxPartySeats} Seats", color = AdminColors.Cyan, fontSize = 12.sp)
                    Text("Panel Access: ${if (u.isPanelAuthorized) "Enabled" else "Off"}", color = if (u.isPanelAuthorized) AdminColors.Emerald else AdminColors.TextSecondary, fontSize = 12.sp)
                    Text("Country: ${u.country}", color = AdminColors.TextSecondary, fontSize = 12.sp)
                    Text("Status: ${if (u.isBanned) "BANNED (${u.banReason})" else if (u.isRestricted) "RESTRICTED" else "ACTIVE"}", color = AdminColors.TextSecondary, fontSize = 12.sp)
                    Text("Registered: ${fmt.format(Date(u.registrationDateMs))}", color = AdminColors.TextSecondary, fontSize = 12.sp)
                    Text("Last Login: ${fmt.format(Date(u.lastLoginMs))}", color = AdminColors.TextSecondary, fontSize = 12.sp)
                    Text("Level: Lv.${u.level} | VIP ${u.vipLevel} | SVIP ${u.svipLevel}", color = AdminColors.Cyan, fontSize = 12.sp)
                    Text("Agency: ${u.agencyId ?: "Independent"}", color = AdminColors.TextSecondary, fontSize = 12.sp)
                }
            },
            confirmButton = {
                Button(onClick = { inspectingUser = null }) { Text("Close") }
            }
        )
    }

    idSeatsTargetUser?.let { target ->
        var targetIdInput by remember(target) { mutableStateOf(target.uid) }
        var newDisplayId by remember(target) { mutableStateOf(target.pid) }
        var isGolden by remember(target) { mutableStateOf(target.isGoldenId) }
        var enable32Seats by remember(target) { mutableStateOf(target.maxPartySeats >= 32) }
        var enablePanelAccess by remember(target) { mutableStateOf(target.isPanelAuthorized) }

        AlertDialog(
            onDismissRequest = { idSeatsTargetUser = null },
            containerColor = Color.White,
            title = {
                Text(
                    "Manage ID, Golden ID & 32 Seats",
                    color = AdminColors.Gold,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = targetIdInput,
                        onValueChange = { targetIdInput = it },
                        label = { Text("Target User UID / Current ID") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("target_user_id_input")
                    )
                    OutlinedTextField(
                        value = newDisplayId,
                        onValueChange = { newDisplayId = it },
                        label = { Text("Custom Display ID / VIP Number") },
                        placeholder = { Text("e.g. 7777 or 100001") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_display_id_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isGolden) Color(0xFFFFF8E1) else AdminColors.SurfaceElevated,
                        border = BorderStroke(1.dp, if (isGolden) Color(0xFFFFB300) else AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("👑 Golden ID Badge", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Highlights user ID in Gold across rooms & profile", color = AdminColors.TextSecondary, fontSize = 10.5.sp)
                            }
                            Switch(
                                checked = isGolden,
                                onCheckedChange = { isGolden = it },
                                modifier = Modifier.testTag("toggle_golden_id_switch")
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (enable32Seats) AdminColors.Cyan.copy(alpha = 0.08f) else AdminColors.SurfaceElevated,
                        border = BorderStroke(1.dp, if (enable32Seats) AdminColors.Cyan else AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("🎙️ Unlock 32 Party Room Seats", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Grants 32-seat grid mode (default limit is 16 seats)", color = AdminColors.TextSecondary, fontSize = 10.5.sp)
                            }
                            Switch(
                                checked = enable32Seats,
                                onCheckedChange = { enable32Seats = it },
                                modifier = Modifier.testTag("toggle_32_seats_switch")
                            )
                        }
                    }
                    if (canGrantPanelAccess) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (enablePanelAccess) AdminColors.Emerald.copy(alpha = 0.09f) else AdminColors.SurfaceElevated,
                            border = BorderStroke(1.dp, if (enablePanelAccess) AdminColors.Emerald else AdminColors.SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Panel Access", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text("Shows Panel button on this user's profile", color = AdminColors.TextSecondary, fontSize = 10.5.sp)
                                }
                                Switch(
                                    checked = enablePanelAccess,
                                    onCheckedChange = { enablePanelAccess = it },
                                    modifier = Modifier.testTag("toggle_panel_access_switch")
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val effectiveTarget = targetIdInput.trim()
                        if (effectiveTarget.isNotBlank()) {
                            viewModel.updateUserDisplayIdAndGolden(
                                targetId = effectiveTarget,
                                newDisplayId = newDisplayId.trim().ifBlank { effectiveTarget },
                                isGoldenId = isGolden
                            )
                            viewModel.setUserMaxPartySeats(
                                targetId = effectiveTarget,
                                maxSeats = if (enable32Seats) 32 else 16
                            )
                            if (canGrantPanelAccess) {
                                viewModel.setUserPanelAccess(
                                    targetId = effectiveTarget,
                                    enabled = enablePanelAccess
                                )
                            }
                        }
                        idSeatsTargetUser = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Gold),
                    modifier = Modifier.testTag("confirm_id_seats_btn")
                ) { Text("Save Changes", color = Color.Black, fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { idSeatsTargetUser = null }) { Text("Cancel") }
            }
        )
    }

    economyUser?.let { u ->
        var isDeductMode by remember(u.uid) { mutableStateOf(false) }
        var diamondStr by remember(u.uid) { mutableStateOf("0") }
        var coinStr by remember(u.uid) { mutableStateOf("0") }
        var reason by remember(u.uid) { mutableStateOf("Owner wallet adjustment") }
        AlertDialog(
            onDismissRequest = { economyUser = null },
            containerColor = Color.White,
            modifier = Modifier.testTag("wallet_adjust_dialog"),
            title = { Text("Adjust Wallet: ${u.displayName}", color = AdminColors.Gold, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Current: 🪙 ${u.coinBalance} Coins • 💎 ${u.diamondBalance} Diamonds",
                        color = AdminColors.TextSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isDeductMode,
                            onClick = { isDeductMode = false },
                            colors = adminFilterChipColors(),
                            label = { Text("+ Add", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("wallet_mode_add")
                        )
                        FilterChip(
                            selected = isDeductMode,
                            onClick = { isDeductMode = true },
                            colors = adminFilterChipColors(),
                            label = { Text("- Deduct", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.testTag("wallet_mode_deduct")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1_000L to "1K", 10_000L to "10K", 100_000L to "100K").forEach { (presetVal, label) ->
                            AssistChip(
                                onClick = { coinStr = presetVal.toString() },
                                label = { Text("${if (isDeductMode) "-" else "+"}$label 🪙", fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = coinStr,
                        onValueChange = { coinStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Coin Amount (${if (isDeductMode) "Deduct" else "Add"})") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("wallet_coin_input")
                    )
                    OutlinedTextField(
                        value = diamondStr,
                        onValueChange = { diamondStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Diamond Amount (${if (isDeductMode) "Deduct" else "Add"})") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("wallet_diamond_input")
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Audit Reason") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cAmt = coinStr.toLongOrNull() ?: 0L
                        val dAmt = diamondStr.toLongOrNull() ?: 0L
                        val signedCoin = if (isDeductMode) -cAmt else cAmt
                        val signedDia = if (isDeductMode) -dAmt else dAmt
                        viewModel.adjustUserEconomy(u.uid, signedCoin, signedDia, reason)
                        economyUser = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDeductMode) AdminColors.CoralRed else AdminColors.Emerald
                    ),
                    modifier = Modifier.testTag("wallet_apply_btn")
                ) { Text(if (isDeductMode) "Deduct" else "Add", color = Color.White, fontWeight = FontWeight.Black) }
            },
            dismissButton = { TextButton(onClick = { economyUser = null }) { Text("Cancel") } }
        )
    }
}

