package com.example.admin.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.admin.model.UserProfileData
import com.example.admin.ui.AdminColors
import com.example.admin.ui.adminFilterChipColors
import com.example.admin.viewmodel.AdminViewModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

enum class OwnerQuickFilter(
    val label: String,
    val icon: ImageVector,
    val accent: Color
) {
    RULES("Rules", Icons.Default.AdminPanelSettings, AdminColors.Gold),
    GAME("Game", Icons.Default.SportsEsports, AdminColors.Purple),
    BANNER("Banner", Icons.Default.Campaign, AdminColors.Cyan),
    STORE("Store", Icons.Default.Storefront, AdminColors.Pink),
    SVIP("SVIP", Icons.Default.WorkspacePremium, AdminColors.Gold),
    DIAMOND("Diamond", Icons.Default.Diamond, AdminColors.Cyan),
    BAN("Ban", Icons.Default.Block, AdminColors.CoralRed),
    AGENCY("Agency", Icons.Default.Business, AdminColors.Emerald),
    GIVEAWAY("Giveaway", Icons.Default.CardGiftcard, AdminColors.Gold)
}

@Composable
fun DashboardTab(
    viewModel: AdminViewModel,
    onQuickFilterSelected: (OwnerQuickFilter) -> Unit = {}
) {
    val metrics by viewModel.systemMetrics.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val role by viewModel.currentRole.collectAsStateWithLifecycle()
    val countryFilter by viewModel.selectedCountryFilter.collectAsStateWithLifecycle()
    val storeItems by viewModel.storeItems.collectAsStateWithLifecycle()
    val gifts by viewModel.giftItems.collectAsStateWithLifecycle()
    val managedBanners by viewModel.managedBanners.collectAsStateWithLifecycle()
    val badges by viewModel.badges.collectAsStateWithLifecycle()
    val accessFrames by viewModel.accessFrames.collectAsStateWithLifecycle()
    val nf = remember { NumberFormat.getNumberInstance(Locale.US) }

    // 0 = Today's Logged-in Users, 1 = Previous Users
    var userListTab by remember { mutableIntStateOf(0) }

    val startOfTodayMs = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val todayUsers = remember(allUsers, startOfTodayMs) {
        allUsers.filter { it.lastLoginMs >= startOfTodayMs }
            .sortedByDescending { it.lastLoginMs }
    }
    val previousUsers = remember(allUsers, startOfTodayMs) {
        allUsers.filter { it.lastLoginMs < startOfTodayMs }
            .sortedByDescending { it.lastLoginMs }
    }
    val displayedUsers = if (userListTab == 0) todayUsers else previousUsers

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_dashboard_tab")
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, AdminColors.Purple.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        AdminColors.Purple.copy(alpha = 0.08f),
                                        AdminColors.Cyan.copy(alpha = 0.06f),
                                        AdminColors.GoldBright.copy(alpha = 0.08f)
                                    )
                                )
                            )
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (role.isCountryScoped) "${countryFilter.uppercase()} OPERATIONS" else "OWNER REAL-TIME OVERVIEW",
                                color = AdminColors.Gold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(AdminColors.Emerald)
                                )
                                Text(metrics.serverHealthStatus, color = AdminColors.Emerald, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        Button(
                            onClick = { viewModel.refreshMetrics() },
                            colors = ButtonDefaults.buttonColors(containerColor = AdminColors.Purple),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("dashboard_refresh_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync", tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sync", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Primary Real KPI Cards
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            label = "Total Users",
                            value = nf.format(metrics.totalUsers),
                            icon = Icons.Default.People,
                            accent = AdminColors.Cyan,
                            modifier = Modifier.weight(1f).testTag("kpi_total_users")
                        )
                        KpiCard(
                            label = "Total Agencies",
                            value = nf.format(metrics.totalAgencies),
                            icon = Icons.Default.Business,
                            accent = AdminColors.Gold,
                            modifier = Modifier.weight(1f).testTag("kpi_total_agencies")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            label = "Online / Offline",
                            value = "${metrics.onlineUsers} / ${metrics.offlineUsers}",
                            icon = Icons.Default.Wifi,
                            accent = AdminColors.Emerald,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Diamond Supply",
                            value = nf.format(metrics.diamondSupply),
                            icon = Icons.Default.Diamond,
                            accent = AdminColors.Cyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard(
                            label = "Seller Balances",
                            value = nf.format(metrics.sellerBalancesTotal),
                            icon = Icons.Default.Storefront,
                            accent = AdminColors.Purple,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            label = "Active Staff",
                            value = nf.format(metrics.activeStaffCount),
                            icon = Icons.Default.AdminPanelSettings,
                            accent = AdminColors.Gold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Live Catalog Inventory Summary Strip
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("dashboard_catalog_summary")
                ) {
                    Text(
                        text = "CATALOG & LIVE INVENTORY",
                        color = AdminColors.Purple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CatalogSummaryChip(
                            title = "Store Items",
                            count = "${storeItems.size}",
                            icon = Icons.Default.Storefront,
                            accent = AdminColors.Pink,
                            onClick = { onQuickFilterSelected(OwnerQuickFilter.STORE) }
                        )
                        CatalogSummaryChip(
                            title = "SVIP Tiers",
                            count = "10",
                            icon = Icons.Default.WorkspacePremium,
                            accent = AdminColors.Gold,
                            onClick = { onQuickFilterSelected(OwnerQuickFilter.SVIP) }
                        )
                        CatalogSummaryChip(
                            title = "Banners",
                            count = "${managedBanners.size}",
                            icon = Icons.Default.Campaign,
                            accent = AdminColors.Cyan,
                            onClick = { onQuickFilterSelected(OwnerQuickFilter.BANNER) }
                        )
                        CatalogSummaryChip(
                            title = "Virtual Gifts",
                            count = "${gifts.size}",
                            icon = Icons.Default.CardGiftcard,
                            accent = AdminColors.Purple,
                            onClick = { onQuickFilterSelected(OwnerQuickFilter.STORE) }
                        )
                        CatalogSummaryChip(
                            title = "Badges & Frames",
                            count = "${badges.size + accessFrames.size}",
                            icon = Icons.Default.Verified,
                            accent = AdminColors.Emerald,
                            onClick = { onQuickFilterSelected(OwnerQuickFilter.GIVEAWAY) }
                        )
                    }
                }
            }

            // Real Login Lists: Today's Logged-in Users vs Previous Users
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "USER LOGIN ACTIVITY",
                        color = AdminColors.Gold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = userListTab == 0,
                            onClick = { userListTab = 0 },
                            colors = adminFilterChipColors(),
                            label = {
                                Text(
                                    "Today Logged In (${todayUsers.size})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("tab_today_users")
                        )
                        FilterChip(
                            selected = userListTab == 1,
                            onClick = { userListTab = 1 },
                            colors = adminFilterChipColors(),
                            label = {
                                Text(
                                    "Previous Users (${previousUsers.size})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("tab_previous_users")
                        )
                    }
                }
            }

            if (displayedUsers.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AdminColors.SurfaceCard,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (userListTab == 0) {
                                "No users logged in today yet."
                            } else {
                                "No previous login records yet."
                            },
                            color = AdminColors.TextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(displayedUsers, key = { it.uid }) { user ->
                    UserLoginRowCard(user = user, nf = nf)
                }
            }
        }

        // Bottom 8-Filter Action Banner Strip (Rules, Game, Banner, Store, SVIP, Diamond, Ban, Agency)
        Surface(
            color = Color.White,
            border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("owner_filter_strip")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OwnerQuickFilter.entries.take(8).chunked(4).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { filter ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = filter.accent.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, filter.accent.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clickable { onQuickFilterSelected(filter) }
                                    .testTag("quick_filter_${filter.name.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = filter.icon,
                                        contentDescription = filter.label,
                                        tint = filter.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = filter.label,
                                        color = AdminColors.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                val giveawayFilter = OwnerQuickFilter.GIVEAWAY
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AdminColors.GoldBright.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, giveawayFilter.accent.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onQuickFilterSelected(giveawayFilter) }
                        .testTag("quick_filter_giveaway")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = giveawayFilter.icon,
                            contentDescription = giveawayFilter.label,
                            tint = giveawayFilter.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Giveaway • গিভওয়ে",
                            color = AdminColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogSummaryChip(
    title: String,
    count: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(16.dp))
            }
            Column {
                Text(count, color = AdminColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Black)
                Text(title, color = AdminColors.TextSecondary, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun UserLoginRowCard(user: UserProfileData, nf: NumberFormat) {
    val timeStr = remember(user.lastLoginMs) {
        SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date(user.lastLoginMs))
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, if (user.isBanned) AdminColors.CoralRed else AdminColors.SurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${user.displayName} (ID: ${user.pid})",
                    color = AdminColors.TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${user.countryFlag} ${user.country} • Last Login: $timeStr",
                    color = AdminColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("💎 ${nf.format(user.diamondBalance)}", color = AdminColors.Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = if (user.isBanned) "BANNED" else if (user.isOnline) "ONLINE" else "OFFLINE",
                    color = if (user.isBanned) AdminColors.CoralRed else if (user.isOnline) AdminColors.Emerald else AdminColors.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, color = AdminColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Text(value, color = AdminColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
