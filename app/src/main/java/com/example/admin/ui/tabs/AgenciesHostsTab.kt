package com.example.admin.ui.tabs

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.admin.model.AGENCY_COMMISSION_MIN_TARGET
import com.example.admin.model.AdminPermission
import com.example.admin.model.AdminRole
import com.example.admin.model.AgencyData
import com.example.admin.model.calculateQualifiedCommission
import com.example.admin.model.normalizePNumber
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminFilterChipColors
import com.example.admin.ui.adminOutlinedTextFieldColors
import com.example.admin.viewmodel.AdminViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun AgenciesHostsTab(viewModel: AdminViewModel) {
    val authSession by viewModel.authSession.collectAsStateWithLifecycle()
    val agencies by viewModel.agencies.collectAsStateWithLifecycle()
    val hosts by viewModel.hosts.collectAsStateWithLifecycle()
    val canManageAgencies = viewModel.hasPermission(AdminPermission.MANAGE_AGENCIES)
    val canManageHosts = viewModel.hasPermission(AdminPermission.MANAGE_HOSTS)
    val isOwner = authSession.role == AdminRole.OWNER
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    var subTab by remember { mutableIntStateOf(0) }
    var showCreateAgency by remember { mutableStateOf(false) }
    var showMonthlyResetDialog by remember { mutableStateOf(false) }
    var editingAgency by remember { mutableStateOf<AgencyData?>(null) }
    var showAddHost by remember { mutableStateOf(false) }

    var pickedAgencyLogoUri by remember { mutableStateOf<String?>(null) }
    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedAgencyLogoUri = uri.toString()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).testTag("agencies_hosts_tab")) {
        TabRow(selectedTabIndex = subTab, containerColor = Color.White, contentColor = AdminColors.Purple) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Agencies (${agencies.size})") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Hosts (${hosts.size})") })
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (subTab == 0) {
            if (canManageAgencies) {
                Button(
                    onClick = {
                        pickedAgencyLogoUri = null
                        showCreateAgency = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("create_agency_btn")
                ) {
                    Text("+ Create Agency & Activate Portal", color = Color.Black, fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (isOwner) {
                OutlinedButton(
                    onClick = { showMonthlyResetDialog = true },
                    border = BorderStroke(1.2.dp, AdminColors.Purple),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("monthly_country_reset_btn")
                ) {
                    Text("Monthly Reset & Country Action", color = AdminColors.Purple, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (agencies.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("No agencies registered in your scope.", color = AdminColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(16.dp))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(agencies, key = { it.agencyId }) { ag ->
                        val targetVal = maxOf(ag.monthlyTargetDiamonds, ag.totalDiamondsEarned)
                        val qualified = targetVal >= AGENCY_COMMISSION_MIN_TARGET
                        val earnedComm = calculateQualifiedCommission(targetVal, ag.commissionRate)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${ag.agencyName} (${ag.agencyId})", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(
                                            "Owner: ${ag.ownerUid} • ${ag.country} • Hosts: ${ag.hostCount}${if (ag.parentOfficialPNumber.isNotBlank()) " • Official: ${ag.parentOfficialPNumber}" else ""}",
                                            color = AdminColors.TextSecondary,
                                            fontSize = 11.sp
                                        )
                                        Text(
                                            "Target: ${formatter.format(targetVal)} (${if (qualified) "Qualified 30L+" else "< 30L"}) • Comm: ${formatter.format(earnedComm)}",
                                            color = if (qualified) AdminColors.Emerald else AdminColors.Purple,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Text(
                                        ag.status,
                                        color = if (ag.status == "ACTIVE") AdminColors.Emerald else AdminColors.WarningAmber,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp
                                    )
                                }
                                if (canManageAgencies) {
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(onClick = { viewModel.updateAgencyStatus(ag, "ACTIVE") }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                            Text("Approve", color = AdminColors.Emerald, fontSize = 11.sp)
                                        }
                                        OutlinedButton(onClick = { viewModel.updateAgencyStatus(ag, "SUSPENDED") }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                            Text("Suspend", color = AdminColors.CoralRed, fontSize = 11.sp)
                                        }
                                        OutlinedButton(onClick = { editingAgency = ag }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                            Text("Edit Owner/Name", color = AdminColors.TextPrimary, fontSize = 11.sp)
                                        }
                                        if (isOwner) {
                                            OutlinedButton(
                                                onClick = { viewModel.resetAgencyMonthlyTarget(ag.agencyId) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("reset_agency_target_${ag.agencyId}")
                                            ) {
                                                Text("Reset Target (0)", color = AdminColors.Purple, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (canManageHosts) {
                Button(
                    onClick = { showAddHost = true },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Cyan),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_host_btn")
                ) {
                    Text("+ Add / Invite Host to Agency", color = Color.White, fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (hosts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("No hosts added yet.", color = AdminColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(16.dp))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(hosts, key = { it.hostUid }) { host ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${host.hostName} (PID ${host.hostPid}) • ${host.liveType}", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold)
                                Text("Agency: ${host.agencyName} • Days: ${host.qualifiedDays} • Hours: ${host.monthlyHours} • 💎 ${host.diamondsEarned}", color = AdminColors.TextSecondary, fontSize = 11.sp)
                                if (canManageHosts) {
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(onClick = { viewModel.updateHostStatus(host.hostUid, "SUSPENDED") }) { Text("Suspend", color = AdminColors.WarningAmber, fontSize = 11.sp) }
                                        OutlinedButton(onClick = { viewModel.updateHostStatus(host.hostUid, "ACTIVE") }) { Text("Reactivate", color = AdminColors.Emerald, fontSize = 11.sp) }
                                        OutlinedButton(onClick = { viewModel.updateHostStatus(host.hostUid, "REMOVED") }) { Text("Remove", color = AdminColors.CoralRed, fontSize = 11.sp) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateAgency) {
        var ownerUid by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var country by remember { mutableStateOf("Bangladesh") }
        var parentPNumber by remember { mutableStateOf(if (!isOwner) authSession.pNumber else "") }
        AlertDialog(
            onDismissRequest = { showCreateAgency = false },
            containerColor = Color.White,
            title = { Text("Create Agency Portal", color = AdminColors.Gold, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ownerUid,
                        onValueChange = { ownerUid = it },
                        label = { Text("User ID") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("agency_uid_input")
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Agency Name") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("agency_name_input")
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text("Country") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = parentPNumber,
                        onValueChange = { parentPNumber = it },
                        label = { Text("Official P Number (Optional, e.g. P2)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("agency_p_number_input")
                    )
                    OutlinedButton(
                        onClick = {
                            logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().testTag("agency_pick_logo_btn")
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = AdminColors.Cyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (pickedAgencyLogoUri == null) "Pick Agency Logo from Gallery" else "Change Selected Logo", color = AdminColors.Cyan)
                    }
                    if (pickedAgencyLogoUri != null) {
                        AsyncImage(
                            model = pickedAgencyLogoUri,
                            contentDescription = "Agency Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).align(Alignment.CenterHorizontally)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && ownerUid.isNotBlank()) {
                            viewModel.grantAgencyWithLogo(
                                targetUserId = ownerUid,
                                agencyName = name,
                                logoUri = pickedAgencyLogoUri,
                                country = country,
                                parentOfficialPNumber = parentPNumber
                            )
                            showCreateAgency = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                    modifier = Modifier.testTag("agency_confirm_btn")
                ) { Text("Confirm", color = Color.Black, fontWeight = FontWeight.Black) }
            },
            dismissButton = { TextButton(onClick = { showCreateAgency = false }) { Text("Cancel") } }
        )
    }

    editingAgency?.let { ag ->
        var newName by remember { mutableStateOf(ag.agencyName) }
        var newOwner by remember { mutableStateOf(ag.ownerUid) }
        var newPNumber by remember { mutableStateOf(ag.parentOfficialPNumber) }
        AlertDialog(
            onDismissRequest = { editingAgency = null },
            containerColor = Color.White,
            title = { Text("Edit ${ag.agencyId}", color = AdminColors.Gold, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Agency Name") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = newOwner, onValueChange = { newOwner = it }, label = { Text("Owner UID") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(
                        value = newPNumber,
                        onValueChange = { newPNumber = it },
                        label = { Text("Official P Number (e.g. P2)") },
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.testTag("edit_agency_p_number_input")
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateAgencyDetails(
                        ag.copy(
                            agencyName = newName,
                            ownerUid = newOwner,
                            parentOfficialPNumber = normalizePNumber(newPNumber)
                        )
                    )
                    editingAgency = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingAgency = null }) { Text("Cancel") } }
        )
    }

    if (showMonthlyResetDialog && isOwner) {
        var selectedCountry by remember { mutableStateOf("ALL") }
        var resetAgencies by remember { mutableStateOf(true) }
        var resetHosts by remember { mutableStateOf(true) }
        var isDeductCoins by remember { mutableStateOf(false) }
        var coinAmountStr by remember { mutableStateOf("0") }
        var reason by remember { mutableStateOf("Monthly cycle reset & country action") }
        val countryChoices = listOf("ALL", "Bangladesh", "India", "Pakistan", "Nepal", "UAE", "Saudi Arabia")

        AlertDialog(
            onDismissRequest = { showMonthlyResetDialog = false },
            containerColor = Color.White,
            title = { Text("Monthly Reset & Country Action", color = AdminColors.Purple, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Country Scope", color = AdminColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        countryChoices.forEach { c ->
                            FilterChip(
                                selected = selectedCountry == c,
                                onClick = { selectedCountry = c },
                                colors = adminFilterChipColors(),
                                label = { Text(c, fontSize = 10.5.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Reset Agency Monthly Targets to 0", fontSize = 12.sp, color = AdminColors.TextPrimary)
                        Switch(checked = resetAgencies, onCheckedChange = { resetAgencies = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Reset Host Monthly Rewards", fontSize = 12.sp, color = AdminColors.TextPrimary)
                        Switch(checked = resetHosts, onCheckedChange = { resetHosts = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !isDeductCoins,
                            onClick = { isDeductCoins = false },
                            colors = adminFilterChipColors(),
                            label = { Text("+ Add Coins", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = isDeductCoins,
                            onClick = { isDeductCoins = true },
                            colors = adminFilterChipColors(),
                            label = { Text("- Deduct Coins", fontSize = 11.sp) }
                        )
                    }
                    OutlinedTextField(
                        value = coinAmountStr,
                        onValueChange = { coinAmountStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Batch Coin Amount per User (0 = Skip)") },
                        singleLine = true,
                        colors = adminOutlinedTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("bulk_coin_amount_input")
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
                        val mag = coinAmountStr.toLongOrNull() ?: 0L
                        val delta = if (isDeductCoins) -mag else mag
                        viewModel.executeMonthlyCountryBulkAction(
                            countryScope = selectedCountry,
                            resetAgencyTargets = resetAgencies,
                            resetHostRewards = resetHosts,
                            coinDelta = delta,
                            reason = reason
                        )
                        showMonthlyResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Purple),
                    modifier = Modifier.testTag("confirm_monthly_country_action_btn")
                ) { Text("Run Action", color = Color.White, fontWeight = FontWeight.Black) }
            },
            dismissButton = { TextButton(onClick = { showMonthlyResetDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddHost) {
        var hostUid by remember { mutableStateOf("") }
        var hostName by remember { mutableStateOf("") }
        var agencyId by remember { mutableStateOf(agencies.firstOrNull()?.agencyId ?: "") }
        var country by remember { mutableStateOf("Bangladesh") }
        var liveType by remember { mutableStateOf("VIDEO") }
        AlertDialog(
            onDismissRequest = { showAddHost = false },
            containerColor = Color.White,
            title = { Text("Add Host to Agency", color = AdminColors.Cyan, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = hostUid, onValueChange = { hostUid = it }, label = { Text("Host User ID") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = hostName, onValueChange = { hostName = it }, label = { Text("Host Display Name") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = agencyId, onValueChange = { agencyId = it }, label = { Text("Agency ID") }, colors = adminOutlinedTextFieldColors())
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, colors = adminOutlinedTextFieldColors())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = liveType == "VIDEO", onClick = { liveType = "VIDEO" }, colors = adminFilterChipColors(), label = { Text("VIDEO") })
                        FilterChip(selected = liveType == "AUDIO", onClick = { liveType = "AUDIO" }, colors = adminFilterChipColors(), label = { Text("AUDIO") })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (hostUid.isNotBlank()) viewModel.addHostToAgency(hostUid, hostName.ifBlank { hostUid }, agencyId, country, liveType)
                    showAddHost = false
                }) { Text("Add Host") }
            },
            dismissButton = { TextButton(onClick = { showAddHost = false }) { Text("Cancel") } }
        )
    }
}
