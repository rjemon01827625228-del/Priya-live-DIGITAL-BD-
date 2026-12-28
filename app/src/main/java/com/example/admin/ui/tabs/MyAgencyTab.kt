package com.example.admin.ui.tabs

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.admin.model.AGENCY_COMMISSION_MIN_TARGET
import com.example.admin.model.AdminRole
import com.example.admin.model.calculateQualifiedCommission
import com.example.admin.ui.AdminColors
import com.example.admin.viewmodel.AdminViewModel
import java.text.NumberFormat
import java.util.Locale

@Composable
fun MyAgencyTab(viewModel: AdminViewModel) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val authSession by viewModel.authSession.collectAsStateWithLifecycle()
    val myAgencies by viewModel.myManagedAgencies.collectAsStateWithLifecycle()
    val commissionConfig by viewModel.commissionConfig.collectAsStateWithLifecycle()

    val myPNumber = authSession.pNumber.ifBlank {
        if (authSession.role == AdminRole.OWNER) "P1" else "Unassigned"
    }
    val effectiveRate = when {
        authSession.customCommissionRate >= 0.0 -> authSession.customCommissionRate
        authSession.role == AdminRole.BD_MANAGER || authSession.role == AdminRole.OFFICIAL_BD -> commissionConfig.bdRate
        authSession.role == AdminRole.SUPER_ADMIN -> commissionConfig.countrySuperAdminRate
        authSession.role == AdminRole.COUNTRY_MANAGER || authSession.role == AdminRole.MANAGER -> commissionConfig.countryManagerRate
        else -> commissionConfig.agencyRate
    }
    val ratePctText = remember(effectiveRate) {
        val pct = effectiveRate * 100.0
        if (pct % 1.0 == 0.0) "${pct.toInt()}%" else String.format(Locale.US, "%.1f%%", pct)
    }

    val totalTarget = myAgencies.sumOf { maxOf(it.monthlyTargetDiamonds, it.totalDiamondsEarned) }
    val qualifiedCount = myAgencies.count { maxOf(it.monthlyTargetDiamonds, it.totalDiamondsEarned) >= AGENCY_COMMISSION_MIN_TARGET }
    val totalEarnedCommission = myAgencies.sumOf { ag ->
        val t = maxOf(ag.monthlyTargetDiamonds, ag.totalDiamondsEarned)
        calculateQualifiedCommission(t, if (effectiveRate > 0.0) effectiveRate else ag.commissionRate)
    }
    val formatter = remember { NumberFormat.getNumberInstance(Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("my_agency_tab"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.5.dp, AdminColors.Purple.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    AdminColors.Purple.copy(alpha = 0.08f),
                                    AdminColors.Cyan.copy(alpha = 0.06f)
                                )
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "My Official Agency Tree",
                                color = AdminColors.Purple,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "${authSession.displayName} • ${authSession.role?.displayName ?: "Official"}",
                                color = AdminColors.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AdminColors.GoldBright.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, AdminColors.Gold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = myPNumber,
                                    color = AdminColors.Gold,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                    modifier = Modifier.testTag("my_agency_p_number_text")
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(myPNumber))
                                        Toast.makeText(context, "Copied $myPNumber", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(24.dp).testTag("copy_my_p_number_btn")
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy P Number", tint = AdminColors.Gold, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MyAgencyMetricBox(
                            label = "Agencies",
                            value = "${myAgencies.size}",
                            accent = AdminColors.Cyan,
                            modifier = Modifier.weight(1f)
                        )
                        MyAgencyMetricBox(
                            label = "Total Target",
                            value = formatter.format(totalTarget),
                            accent = AdminColors.Purple,
                            modifier = Modifier.weight(1f)
                        )
                        MyAgencyMetricBox(
                            label = "Commission ($ratePctText)",
                            value = formatter.format(totalEarnedCommission),
                            accent = AdminColors.Emerald,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFF8E1),
                        border = BorderStroke(1.dp, AdminColors.Gold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "30 Lakh Commission Rule: Each agency must reach at least 3,000,000 monthly target to unlock commission ($qualifiedCount/${myAgencies.size} qualified).",
                            color = AdminColors.TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        if (myAgencies.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null, tint = AdminColors.TextMuted, modifier = Modifier.size(34.dp))
                        Text("No agencies opened under $myPNumber yet.", color = AdminColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            "When an agency is created with Official P Number '$myPNumber', it will automatically appear here.",
                            color = AdminColors.TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        } else {
            items(myAgencies, key = { it.agencyId }) { ag ->
                val target = maxOf(ag.monthlyTargetDiamonds, ag.totalDiamondsEarned)
                val qualified = target >= AGENCY_COMMISSION_MIN_TARGET
                val earned = calculateQualifiedCommission(target, if (effectiveRate > 0.0) effectiveRate else ag.commissionRate)
                val progress = (target.toFloat() / AGENCY_COMMISSION_MIN_TARGET.toFloat()).coerceIn(0f, 1f)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, if (qualified) AdminColors.Emerald.copy(alpha = 0.5f) else AdminColors.SurfaceBorder),
                    modifier = Modifier.fillMaxWidth().testTag("my_agency_card_${ag.agencyId}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!ag.logoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ag.logoUrl,
                                    contentDescription = ag.agencyName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp).clip(CircleShape)
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = AdminColors.Purple.copy(alpha = 0.14f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = (ag.agencyName.firstOrNull() ?: 'A').uppercase(),
                                            color = AdminColors.Purple,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 16.sp
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ag.agencyName} (${ag.agencyId})",
                                    color = AdminColors.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ag.country} • Hosts: ${ag.hostCount} • P: ${ag.parentOfficialPNumber.ifBlank { myPNumber }}",
                                    color = AdminColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (qualified) AdminColors.Emerald.copy(alpha = 0.14f) else AdminColors.WarningAmber.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (qualified) "30L QUALIFIED" else "BELOW 30L",
                                    color = if (qualified) AdminColors.Emerald else AdminColors.WarningAmber,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            color = if (qualified) AdminColors.Emerald else AdminColors.Cyan,
                            trackColor = AdminColors.SurfaceElevated,
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Monthly Target: ${formatter.format(target)} / 3,000,000",
                                color = AdminColors.TextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Commission: ${formatter.format(earned)}",
                                color = if (earned > 0L) AdminColors.Emerald else AdminColors.TextMuted,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyAgencyMetricBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(label, color = AdminColors.TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, color = accent, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
