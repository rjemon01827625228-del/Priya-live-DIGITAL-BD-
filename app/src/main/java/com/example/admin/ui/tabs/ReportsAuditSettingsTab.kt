package com.example.admin.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.admin.model.AdminPermission
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminOutlinedTextFieldColors
import com.example.admin.ui.adminSwitchColors
import com.example.admin.viewmodel.AdminViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ReportsAuditSettingsTab(viewModel: AdminViewModel) {
    val metrics by viewModel.systemMetrics.collectAsStateWithLifecycle()
    val hostSalaries by viewModel.hostSalaries.collectAsStateWithLifecycle()
    val commissionRecords by viewModel.commissionRecords.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val sellerTxns by viewModel.sellerTransactions.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val settings by viewModel.appSettings.collectAsStateWithLifecycle()

    val canViewReports = viewModel.hasPermission(AdminPermission.VIEW_REPORTS)
    val canViewAudit = viewModel.hasPermission(AdminPermission.VIEW_AUDIT_LOGS)
    val canManageSettings = viewModel.hasPermission(AdminPermission.MANAGE_SETTINGS)

    var subTab by remember { mutableIntStateOf(0) } // 0=Reports, 1=Audit Logs, 2=App Settings
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).testTag("reports_audit_settings_tab")) {
        TabRow(selectedTabIndex = subTab, containerColor = Color.White, contentColor = AdminColors.Purple) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Reports") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Audit Logs (${auditLogs.size})") })
            Tab(selected = subTab == 2, onClick = { subTab = 2 }, text = { Text("App Settings") })
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (subTab) {
            0 -> {
                if (!canViewReports) {
                    Text("You do not have permission to view operational reports.", color = AdminColors.CoralRed)
                } else {
                    val reportRows = listOf(
                        "1. Country Activity Summary" to "${metrics.activeCountryFilter} • ${metrics.totalUsers} users",
                        "2. Diamond Seller Supply & Sales" to "${nf.format(metrics.diamondSupply)} diamonds • ${sellerTxns.count { it.currency.name == "DIAMOND" }} txns",
                        "3. Coin Seller Supply & Sales" to "${nf.format(metrics.coinSupply)} coins • ${sellerTxns.count { it.currency.name == "COIN" }} txns",
                        "4. Payment Records" to "${payments.size} recorded ledger entries",
                        "5. Host Salary Reports" to "${hostSalaries.size} records • Total ${hostSalaries.sumOf { it.payoutTaka }} Taka",
                        "6. Agency Performance" to "${metrics.totalAgencies} agencies • ${metrics.totalHosts} hosts",
                        "7. Commission Payout Reports" to "${commissionRecords.size} settled payouts",
                        "8. Live & Party Activity" to "${metrics.activeLiveStreams} Live • ${metrics.activeVoiceRooms} Party",
                        "9. VIP / Store Revenue" to "Synced from real StoreCenter ledger",
                        "10. Gift Economy Ledger" to "${metrics.totalTransactions} verified transactions",
                        "11. Staff Governance Count" to "${metrics.activeStaffCount} active staff roles",
                        "12. 24h Platform Revenue" to String.format(Locale.US, "%.2f", metrics.dailyRevenue)
                    )
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(reportRows) { (title, summary) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(title, color = AdminColors.Gold, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    Text(summary, color = AdminColors.TextPrimary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (!canViewAudit) {
                    Text("Audit logs require elevated security permissions.", color = AdminColors.CoralRed)
                } else if (auditLogs.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AdminColors.SurfaceCard,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("No immutable audit events logged yet.", color = AdminColors.TextSecondary, fontSize = 12.sp, modifier = Modifier.padding(16.dp))
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(auditLogs, key = { it.logId }) { log ->
                            val timeStr = remember(log.timestamp) { SimpleDateFormat("dd MMM HH:mm:ss", Locale.US).format(Date(log.timestamp)) }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${log.action} • ${log.targetEntity}", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text(timeStr, color = AdminColors.TextMuted, fontSize = 10.sp)
                                    }
                                    Text("${log.adminRole.displayName} (${log.adminUid}) • ${log.details}", color = AdminColors.TextSecondary, fontSize = 11.sp)
                                    Text("Sig: ${log.signatureHash} • Country: ${log.country}", color = AdminColors.Cyan, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                if (!canManageSettings) {
                    Text("Only Owner can modify global platform settings.", color = AdminColors.CoralRed)
                } else {
                    var maintenance by remember(settings) { mutableStateOf(settings.maintenanceMode) }
                    var announcement by remember(settings) { mutableStateOf(settings.announcementText) }
                    var countries by remember(settings) { mutableStateOf(settings.availableCountries) }
                    var videoEnabled by remember(settings) { mutableStateOf(settings.videoLiveEnabled) }
                    var audioEnabled by remember(settings) { mutableStateOf(settings.audioPartyEnabled) }
                    var supportPhone by remember(settings) { mutableStateOf(settings.supportWhatsApp) }

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Maintenance Mode", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold)
                                        Switch(checked = maintenance, onCheckedChange = { maintenance = it }, colors = adminSwitchColors())
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Live Video Streaming", color = AdminColors.TextPrimary)
                                        Switch(checked = videoEnabled, onCheckedChange = { videoEnabled = it }, colors = adminSwitchColors())
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("Audio Party Rooms", color = AdminColors.TextPrimary)
                                        Switch(checked = audioEnabled, onCheckedChange = { audioEnabled = it }, colors = adminSwitchColors())
                                    }
                                    OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Global Announcement Notice") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = countries, onValueChange = { countries = it }, label = { Text("Active Countries") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.fillMaxWidth())
                                    OutlinedTextField(value = supportPhone, onValueChange = { supportPhone = it }, label = { Text("Official WhatsApp Support") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.fillMaxWidth())
                                    Button(
                                        onClick = {
                                            viewModel.updateAppSettings(
                                                settings.copy(
                                                    maintenanceMode = maintenance,
                                                    announcementText = announcement.trim(),
                                                    availableCountries = countries.trim(),
                                                    videoLiveEnabled = videoEnabled,
                                                    audioPartyEnabled = audioEnabled,
                                                    supportWhatsApp = supportPhone.trim(),
                                                    updatedAtMs = System.currentTimeMillis()
                                                )
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                                        modifier = Modifier.fillMaxWidth().testTag("save_app_settings_btn")
                                    ) {
                                        Text("Save Global Settings", color = Color.Black, fontWeight = FontWeight.Black)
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
