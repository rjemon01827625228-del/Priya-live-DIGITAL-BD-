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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.admin.model.AdminRole
import com.example.admin.model.AdminStaffMember
import com.example.admin.security.AdminSecurity
import com.example.admin.security.GranularPower
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminFilterChipColors
import com.example.admin.ui.adminOutlinedTextFieldColors
import com.example.admin.viewmodel.AdminViewModel
import com.example.ui.storage.OwnerBadgeImage
import com.example.ui.storage.PresetOwnerBadges

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StaffRolesTab(viewModel: AdminViewModel) {
    val staff by viewModel.staffMembers.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<AdminStaffMember?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).testTag("staff_roles_tab")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("RULES & ACCESS", color = AdminColors.Gold, fontSize = 14.sp, fontWeight = FontWeight.Black)
                Text("Assign Official, Manager, Super Admin, BD, CS & granular powers (${staff.size})", color = AdminColors.TextSecondary, fontSize = 11.sp)
            }
            FilledIconButton(
                onClick = { showCreateDialog = true },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                modifier = Modifier.size(48.dp).testTag("rules_add_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Role")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (staff.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AdminColors.SurfaceCard,
                border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "No rules assigned yet. Tap '+' at top-right to add Official, Manager, Super Admin, BD, or CS.",
                    color = AdminColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(staff, key = { it.uid }) { member ->
                    val roleColor = AdminColors.readableRoleColor(member.role.badgeColorHex)
                    val effectivePerms = member.customPermissions ?: AdminSecurity.getPermissionsForRole(member.role)
                    val activePowers = GranularPower.extractSelectedPowers(effectivePerms)
                    val avatarUri = remember(member.uid, allUsers) {
                        viewModel.resolveUserAvatar(member.uid)
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AdminColors.SurfaceCard,
                        border = BorderStroke(1.dp, roleColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StaffCircularAvatar(
                                    avatarUri = avatarUri,
                                    displayName = member.displayName,
                                    accentColor = roleColor,
                                    modifier = Modifier.size(44.dp).testTag("staff_avatar_${member.uid}")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "${member.displayName} (ID: ${member.uid})",
                                            color = AdminColors.TextPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (member.pNumber.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = AdminColors.Purple.copy(alpha = 0.12f),
                                                border = BorderStroke(1.dp, AdminColors.Purple.copy(alpha = 0.4f)),
                                                modifier = Modifier.testTag("staff_p_number_${member.uid}")
                                            ) {
                                                Text(
                                                    text = member.pNumber,
                                                    color = AdminColors.Purple,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (member.customCommissionRate >= 0.0) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = AdminColors.Emerald.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = "${(member.customCommissionRate * 100.0).toInt()}% Comm",
                                                    color = AdminColors.Emerald,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { editingMember = member },
                                            modifier = Modifier.size(32.dp).testTag("edit_powers_${member.uid}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit Portal & Powers", tint = AdminColors.Gold, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text("${member.email} • ${member.assignedCountry}", color = AdminColors.TextSecondary, fontSize = 11.sp)
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = roleColor.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, roleColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = AdminSecurity.displayRoleForRules(member.role),
                                        color = roleColor,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            if (!member.staffBadgeUri.isNullOrBlank() || member.staffBadgeTitle.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = AdminColors.GoldBright.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, AdminColors.Gold.copy(alpha = 0.45f)),
                                    modifier = Modifier.testTag("staff_badge_pill_${member.uid}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!member.staffBadgeUri.isNullOrBlank()) {
                                            OwnerBadgeImage(
                                                uriOrKey = member.staffBadgeUri,
                                                contentDescription = member.staffBadgeTitle.ifBlank { "Staff Badge" },
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.height(22.dp).widthIn(min = 24.dp, max = 56.dp)
                                            )
                                        }
                                        Text(
                                            text = member.staffBadgeTitle.ifBlank { "Staff Badge" },
                                            color = AdminColors.Gold,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Active Powers summary under the card
                            if (activePowers.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    activePowers.forEach { power ->
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AdminColors.SurfaceElevated,
                                            border = BorderStroke(1.dp, AdminColors.SurfaceBorder)
                                        ) {
                                            Text(
                                                power.label,
                                                color = AdminColors.Cyan,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text("Powers: View Only", color = AdminColors.TextMuted, fontSize = 10.5.sp)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Status: ${member.status}",
                                    color = if (member.status == "ACTIVE") AdminColors.Emerald else AdminColors.CoralRed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        val next = if (member.status == "ACTIVE") "SUSPENDED" else "ACTIVE"
                                        viewModel.updateStaffStatus(member.uid, next)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(
                                        if (member.status == "ACTIVE") "Suspend" else "Activate",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AdminColors.TextPrimary,
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = { viewModel.updateStaffStatus(member.uid, "REVOKED") },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(
                                        "Revoke",
                                        color = AdminColors.CoralRed,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var targetUid by remember { mutableStateOf("") }
        var displayName by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var showPwd by remember { mutableStateOf(false) }
        var country by remember { mutableStateOf("Bangladesh") }
        var commissionPctInput by remember { mutableStateOf("") }
        var selectedRole by remember { mutableStateOf(AdminRole.MANAGER) }
        var selectedPowers by remember {
            mutableStateOf(
                setOf(GranularPower.BAN_USERS, GranularPower.MANAGE_AGENCY)
            )
        }
        var selectedBadgeUri by remember { mutableStateOf<String?>(null) }
        var selectedBadgeTitle by remember { mutableStateOf("") }

        val createBadgePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                selectedBadgeUri = uri.toString()
            }
        }

        val previewAvatar = remember(targetUid, allUsers) {
            if (targetUid.isBlank()) null else viewModel.resolveUserAvatar(targetUid)
        }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = Color.White,
            title = { Text("Create Rule & Powers", color = AdminColors.Gold, fontWeight = FontWeight.Black) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Select Role", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AdminSecurity.rulesRoleOptions.forEach { (roleEnum, roleLabel) ->
                            FilterChip(
                                selected = selectedRole == roleEnum,
                                onClick = { selectedRole = roleEnum },
                                colors = adminFilterChipColors(),
                                label = { Text(roleLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StaffCircularAvatar(
                            avatarUri = previewAvatar,
                            displayName = displayName.ifBlank { targetUid },
                            accentColor = AdminColors.Purple,
                            modifier = Modifier.size(44.dp)
                        )
                        OutlinedTextField(
                            value = targetUid,
                            onValueChange = { targetUid = it },
                            label = { Text("User ID") },
                            singleLine = true,
                            colors = adminOutlinedTextFieldColors(),
                            modifier = Modifier.weight(1f).testTag("rules_uid_input")
                        )
                    }
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Name (auto-filled if blank)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (for Panel Login)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("rules_email_input")
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (showPwd) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPwd = !showPwd }) {
                                Icon(
                                    if (showPwd) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password",
                                    tint = AdminColors.TextSecondary
                                )
                            }
                        },
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("rules_password_input")
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("Country / GLOBAL") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = commissionPctInput,
                        onValueChange = { commissionPctInput = it },
                        label = { Text("Custom Commission % (Optional, e.g. 6)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("rules_commission_input")
                    )

                    HorizontalDivider(color = AdminColors.Divider)
                    Text("Assign Custom Badge (Direct Input / Photo / Preset)", color = AdminColors.Purple, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!selectedBadgeUri.isNullOrBlank()) {
                            OwnerBadgeImage(
                                uriOrKey = selectedBadgeUri,
                                contentDescription = selectedBadgeTitle.ifBlank { "Custom Badge Preview" },
                                modifier = Modifier.height(28.dp).widthIn(min = 28.dp, max = 56.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                createBadgePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("create_portal_badge_pick_btn")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = AdminColors.Purple)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Badge Photo", color = AdminColors.Purple, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedTextField(
                        value = selectedBadgeTitle,
                        onValueChange = { selectedBadgeTitle = it },
                        label = { Text("Custom Badge Title (Optional)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("create_portal_badge_title_input")
                    )
                    OutlinedTextField(
                        value = selectedBadgeUri.orEmpty(),
                        onValueChange = { selectedBadgeUri = it.ifBlank { null } },
                        label = { Text("Direct Badge Image URI / Key (Optional)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("create_portal_badge_uri_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedBadgeUri.isNullOrBlank() && selectedBadgeTitle.isBlank(),
                            onClick = {
                                selectedBadgeUri = null
                                selectedBadgeTitle = ""
                            },
                            colors = adminFilterChipColors(),
                            label = { Text("No Badge", fontSize = 10.5.sp) }
                        )
                        PresetOwnerBadges.allBadges.forEach { badge ->
                            val picked = selectedBadgeUri == badge.uriKey
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (picked) AdminColors.GoldBright.copy(alpha = 0.16f) else Color.White,
                                border = BorderStroke(if (picked) 1.5.dp else 1.dp, if (picked) AdminColors.Gold else AdminColors.SurfaceBorder),
                                modifier = Modifier
                                    .clickable {
                                        selectedBadgeUri = badge.uriKey
                                        selectedBadgeTitle = badge.title
                                    }
                                    .testTag("create_portal_badge_${badge.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    OwnerBadgeImage(
                                        uriOrKey = badge.uriKey,
                                        contentDescription = badge.title,
                                        modifier = Modifier.height(20.dp).widthIn(min = 24.dp, max = 44.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                    Text(badge.title, color = AdminColors.TextPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = AdminColors.Divider)
                    Text("Select Powers", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)

                    GranularPower.entries.forEach { power ->
                        val checked = selectedPowers.contains(power)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedPowers = if (checked) selectedPowers - power else selectedPowers + power
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    selectedPowers = if (on) selectedPowers + power else selectedPowers - power
                                }
                            )
                            Text(power.label, color = AdminColors.TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedRate = commissionPctInput.trim().toDoubleOrNull()?.let { (it / 100.0).coerceIn(0.0, 1.0) } ?: -1.0
                        viewModel.assignStaffWithCustomPowers(
                            targetUid = targetUid,
                            email = email,
                            password = password,
                            displayName = displayName,
                            role = selectedRole,
                            country = country,
                            selectedPowers = selectedPowers,
                            staffBadgeTitle = selectedBadgeTitle,
                            staffBadgeUri = selectedBadgeUri,
                            customCommissionRate = parsedRate
                        )
                        showCreateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                    modifier = Modifier.testTag("rules_submit_btn")
                ) { Text("Send", color = Color.Black, fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel", color = AdminColors.TextSecondary) }
            }
        )
    }

    editingMember?.let { member ->
        val initialSet = member.customPermissions ?: AdminSecurity.getPermissionsForRole(member.role)
        var editRole by remember(member.uid) { mutableStateOf(member.role) }
        var editEmail by remember(member.uid) { mutableStateOf(member.email) }
        var editCountry by remember(member.uid) { mutableStateOf(member.assignedCountry) }
        var editCommissionPct by remember(member.uid) {
            mutableStateOf(
                if (member.customCommissionRate >= 0.0) {
                    val pct = member.customCommissionRate * 100.0
                    if (pct % 1.0 == 0.0) pct.toInt().toString() else pct.toString()
                } else ""
            )
        }
        var editPowers by remember(member.uid) {
            mutableStateOf(GranularPower.extractSelectedPowers(initialSet))
        }
        var editBadgeUri by remember(member.uid) { mutableStateOf(member.staffBadgeUri) }
        var editBadgeTitle by remember(member.uid) { mutableStateOf(member.staffBadgeTitle) }
        val editBadgePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                editBadgeUri = uri.toString()
            }
        }
        val roleChoices = remember(member.role) {
            val base = AdminSecurity.rulesRoleOptions
            if (base.any { it.first == member.role }) base
            else listOf(member.role to member.role.displayName) + base
        }
        val avatarUri = remember(member.uid, allUsers) {
            viewModel.resolveUserAvatar(member.uid)
        }

        AlertDialog(
            onDismissRequest = { editingMember = null },
            containerColor = Color.White,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StaffCircularAvatar(
                        avatarUri = avatarUri,
                        displayName = member.displayName,
                        accentColor = AdminColors.Purple,
                        modifier = Modifier.size(36.dp)
                    )
                    Column {
                        Text(
                            "Edit Portal • ${member.displayName}",
                            color = AdminColors.TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            "ID: ${member.uid}",
                            color = AdminColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Role", color = AdminColors.Purple, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        roleChoices.forEach { (roleEnum, roleLabel) ->
                            FilterChip(
                                selected = editRole == roleEnum,
                                onClick = { editRole = roleEnum },
                                colors = adminFilterChipColors(),
                                label = { Text(roleLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.testTag("edit_portal_role_${roleEnum.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it },
                        label = { Text("Email") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_portal_email_input")
                    )
                    OutlinedTextField(
                        value = editCountry,
                        onValueChange = { editCountry = it },
                        label = { Text("Country / GLOBAL") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_portal_country_input")
                    )
                    OutlinedTextField(
                        value = editCommissionPct,
                        onValueChange = { editCommissionPct = it },
                        label = { Text("Custom Commission % (Blank = Role Default)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_portal_commission_input")
                    )

                    HorizontalDivider(color = AdminColors.Divider)
                    Text("Portal Custom Badge (Direct Input / Photo / Preset)", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (!editBadgeUri.isNullOrBlank()) {
                            OwnerBadgeImage(
                                uriOrKey = editBadgeUri,
                                contentDescription = editBadgeTitle.ifBlank { "Portal Badge Preview" },
                                modifier = Modifier.height(28.dp).widthIn(min = 28.dp, max = 56.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                editBadgePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("edit_portal_badge_pick_btn")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp), tint = AdminColors.Purple)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Badge Photo", color = AdminColors.Purple, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedTextField(
                        value = editBadgeTitle,
                        onValueChange = { editBadgeTitle = it },
                        label = { Text("Custom Badge Title (Direct Input)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_portal_badge_title_input")
                    )
                    OutlinedTextField(
                        value = editBadgeUri.orEmpty(),
                        onValueChange = { editBadgeUri = it.ifBlank { null } },
                        label = { Text("Direct Badge Image URI / Key (Optional)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("edit_portal_badge_uri_input")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = editBadgeUri.isNullOrBlank() && editBadgeTitle.isBlank(),
                            onClick = {
                                editBadgeUri = null
                                editBadgeTitle = ""
                            },
                            colors = adminFilterChipColors(),
                            label = { Text("Clear Badge", fontSize = 10.5.sp) },
                            modifier = Modifier.testTag("edit_portal_badge_clear")
                        )
                        PresetOwnerBadges.allBadges.forEach { badge ->
                            val picked = editBadgeUri == badge.uriKey || editBadgeUri == badge.id
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (picked) AdminColors.GoldBright.copy(alpha = 0.16f) else Color.White,
                                border = BorderStroke(if (picked) 1.5.dp else 1.dp, if (picked) AdminColors.Gold else AdminColors.SurfaceBorder),
                                modifier = Modifier
                                    .clickable {
                                        editBadgeUri = badge.uriKey
                                        editBadgeTitle = badge.title
                                    }
                                    .testTag("edit_portal_badge_${badge.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    OwnerBadgeImage(
                                        uriOrKey = badge.uriKey,
                                        contentDescription = badge.title,
                                        modifier = Modifier.height(20.dp).widthIn(min = 24.dp, max = 44.dp),
                                        contentScale = ContentScale.Fit
                                    )
                                    Text(badge.title, color = AdminColors.TextPrimary, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = AdminColors.Divider)
                    Text("Granular Powers", color = AdminColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Black)
                    GranularPower.entries.forEach { power ->
                        val checked = editPowers.contains(power)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editPowers = if (checked) editPowers - power else editPowers + power
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { on ->
                                    editPowers = if (on) editPowers + power else editPowers - power
                                }
                            )
                            Text(power.label, color = AdminColors.TextPrimary, fontSize = 12.5.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedEditRate = if (editCommissionPct.isBlank()) -1.0
                            else (editCommissionPct.trim().toDoubleOrNull()?.let { (it / 100.0).coerceIn(0.0, 1.0) } ?: member.customCommissionRate)
                        viewModel.updateStaffMemberFull(
                            targetUid = member.uid,
                            role = editRole,
                            email = editEmail,
                            assignedCountry = editCountry,
                            selectedPowers = editPowers,
                            staffBadgeTitle = editBadgeTitle,
                            staffBadgeUri = editBadgeUri,
                            customCommissionRate = parsedEditRate
                        )
                        editingMember = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright, contentColor = Color.Black),
                    modifier = Modifier.testTag("save_portal_edit_btn")
                ) { Text("Save Changes", color = Color.Black, fontWeight = FontWeight.Black) }
            },
            dismissButton = {
                TextButton(onClick = { editingMember = null }) { Text("Cancel", color = AdminColors.TextSecondary) }
            }
        )
    }
}

@Composable
private fun StaffCircularAvatar(
    avatarUri: String?,
    displayName: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    if (!avatarUri.isNullOrBlank()) {
        AsyncImage(
            model = avatarUri,
            contentDescription = displayName,
            contentScale = ContentScale.Crop,
            modifier = modifier.clip(CircleShape)
        )
    } else {
        Surface(
            shape = CircleShape,
            color = accentColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            modifier = modifier
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(
                    text = (displayName.trim().firstOrNull() ?: 'S').uppercase(),
                    color = accentColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
            }
        }
    }
}
