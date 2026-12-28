package com.example.admin.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.admin.model.AGENCY_COMMISSION_MIN_TARGET
import com.example.admin.model.AdminPermission
import com.example.admin.model.calculateQualifiedCommission
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminOutlinedTextFieldColors
import com.example.admin.viewmodel.AdminViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SalaryCommissionTab(viewModel: AdminViewModel) {
    val policy by viewModel.salaryPolicy.collectAsStateWithLifecycle()
    val hostSalaries by viewModel.hostSalaries.collectAsStateWithLifecycle()
    val commissionConfig by viewModel.commissionConfig.collectAsStateWithLifecycle()
    val commissionRecords by viewModel.commissionRecords.collectAsStateWithLifecycle()
    val hosts by viewModel.hosts.collectAsStateWithLifecycle()
    val agencies by viewModel.agencies.collectAsStateWithLifecycle()
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    val canEditSalaries = viewModel.hasPermission(AdminPermission.MANAGE_SALARIES)
    val canEditCommissions = viewModel.hasPermission(AdminPermission.MANAGE_COMMISSIONS)

    var subTab by remember { mutableIntStateOf(0) }
    var reqDays by remember(policy) { mutableStateOf(policy.requiredDays.toString()) }
    var reqHours by remember(policy) { mutableStateOf(policy.requiredHours.toString()) }
    var dailyMinHours by remember(policy) { mutableStateOf(policy.dailyMinHours.toString()) }
    var dailyDiamonds by remember(policy) { mutableStateOf(policy.dailyRewardDiamonds.toString()) }

    var agRatePct by remember(commissionConfig) { mutableStateOf((commissionConfig.agencyRate * 100).toInt().toString()) }
    var bdRatePct by remember(commissionConfig) { mutableStateOf((commissionConfig.bdRate * 100).toInt().toString()) }
    var csaRatePct by remember(commissionConfig) { mutableStateOf((commissionConfig.countrySuperAdminRate * 100).toInt().toString()) }
    var cmRatePct by remember(commissionConfig) { mutableStateOf((commissionConfig.countryManagerRate * 100).toInt().toString()) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).testTag("salary_commission_tab")) {
        TabRow(selectedTabIndex = subTab, containerColor = Color.White, contentColor = AdminColors.Purple) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Host Salary (BD)") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Commissions") })
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (subTab == 0) {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AdminColors.Gold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("BANGLADESH DEFAULT HOST SALARY TIERS", color = AdminColors.Gold, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            Text("Video Live: 100k = 900৳ • 200k = 1,800৳ • 250k = 2,250৳ • 500k = 4,500৳", color = AdminColors.TextPrimary, fontSize = 12.sp)
                            Text("Audio Live: 100k = 810৳", color = AdminColors.Cyan, fontSize = 12.sp)
                            Text("Daily Policy: ${policy.requiredDays} Days | ${policy.requiredHours} Hours | ${policy.dailyMinHours} hr/day | ${policy.dailyRewardDiamonds} 💎 daily reward", color = AdminColors.Emerald, fontSize = 11.5.sp)
                        }
                    }
                }

                if (canEditSalaries) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("CONFIGURE VIDEO/AUDIO POLICY", color = AdminColors.Cyan, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = reqDays, onValueChange = { reqDays = it }, label = { Text("Req Days") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = reqHours, onValueChange = { reqHours = it }, label = { Text("Req Hours") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.weight(1f))
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = dailyMinHours, onValueChange = { dailyMinHours = it }, label = { Text("Daily Min Hr") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = dailyDiamonds, onValueChange = { dailyDiamonds = it }, label = { Text("Daily 💎") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.weight(1f))
                                }
                                Button(
                                    onClick = {
                                        viewModel.updateSalaryPolicy(
                                            policy.copy(
                                                requiredDays = reqDays.toIntOrNull() ?: 15,
                                                requiredHours = reqHours.toIntOrNull() ?: 30,
                                                dailyMinHours = dailyMinHours.toIntOrNull() ?: 1,
                                                dailyRewardDiamonds = dailyDiamonds.toLongOrNull() ?: 5_000L,
                                                effectiveFromMs = System.currentTimeMillis() + 86_400_000L
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Save Future Salary Policy", color = Color.Black, fontWeight = FontWeight.Black) }
                            }
                        }
                    }
                }

                items(hosts, key = { it.hostUid }) { host ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${host.hostName} (${host.liveType})", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold)
                                Text("Days: ${host.qualifiedDays} • Hrs: ${host.monthlyHours} • 💎 ${host.diamondsEarned}", color = AdminColors.TextSecondary, fontSize = 11.sp)
                            }
                            if (canEditSalaries) {
                                OutlinedButton(onClick = { viewModel.settleHostSalary(host.hostUid, "2026-11") }) {
                                    Text("Approve Payout", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                items(hostSalaries, key = { it.salaryId }) { rec ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AdminColors.SurfaceElevated,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${rec.hostName} (${rec.periodKey}): ${rec.payoutTaka} Taka — ${rec.status}", color = AdminColors.TextPrimary, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("COMMISSION SHARES (DEFAULT: AGENCY 18%, BD 4%, SA 2%, MGR 4%)", color = AdminColors.Gold, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = agRatePct, onValueChange = { agRatePct = it }, label = { Text("Agency %") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = bdRatePct, onValueChange = { bdRatePct = it }, label = { Text("BD %") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = csaRatePct, onValueChange = { csaRatePct = it }, label = { Text("Country SA %") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.weight(1f))
                                OutlinedTextField(value = cmRatePct, onValueChange = { cmRatePct = it }, label = { Text("Country Mgr %") }, colors = adminOutlinedTextFieldColors(), modifier = Modifier.weight(1f))
                            }
                            if (canEditCommissions) {
                                Button(
                                    onClick = {
                                        viewModel.updateCommissionConfig(
                                            commissionConfig.copy(
                                                agencyRate = (agRatePct.toDoubleOrNull() ?: 18.0) / 100.0,
                                                bdRate = (bdRatePct.toDoubleOrNull() ?: 4.0) / 100.0,
                                                countrySuperAdminRate = (csaRatePct.toDoubleOrNull() ?: 2.0) / 100.0,
                                                countryManagerRate = (cmRatePct.toDoubleOrNull() ?: 4.0) / 100.0
                                            )
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AdminColors.GoldBright),
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Update Commission Tiers", color = Color.Black, fontWeight = FontWeight.Black) }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF8E1),
                        border = BorderStroke(1.dp, AdminColors.Gold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("30 LAKH MINIMUM TARGET RULE", color = AdminColors.Gold, fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                            Text(
                                "Agency & Official commissions unlock only when an agency reaches at least 3,000,000 monthly target. Below 30 Lakh = 0 Commission.",
                                color = AdminColors.TextPrimary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                items(agencies, key = { it.agencyId }) { ag ->
                    val target = maxOf(ag.monthlyTargetDiamonds, ag.totalDiamondsEarned)
                    val qualified = target >= AGENCY_COMMISSION_MIN_TARGET
                    val commAmt = calculateQualifiedCommission(target, ag.commissionRate)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, if (qualified) AdminColors.Emerald.copy(alpha = 0.45f) else AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${ag.agencyName} • ${ag.country}${if (ag.parentOfficialPNumber.isNotBlank()) " • Official ${ag.parentOfficialPNumber}" else ""}", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Text(
                                "Target: ${formatter.format(target)} / 3,000,000 • Commission: ${formatter.format(commAmt)} (${if (qualified) "QUALIFIED" else "0 — Below 30L"})",
                                color = if (qualified) AdminColors.Emerald else AdminColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                items(commissionRecords, key = { it.recordId }) { c ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${c.periodKey} • ${c.recipientRole} (${c.country}): ${c.commissionAmount.toLong()} (${c.status})", color = AdminColors.TextPrimary, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                    }
                }
            }
        }
    }
}
