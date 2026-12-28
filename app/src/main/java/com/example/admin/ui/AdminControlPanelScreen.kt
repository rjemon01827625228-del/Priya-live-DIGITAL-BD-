package com.example.admin.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.admin.model.AdminPermission
import com.example.admin.model.AdminRole
import com.example.admin.ui.tabs.*
import com.example.admin.viewmodel.AdminViewModel
import com.example.ui.storage.OwnerBadgeImage
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class AdminNavigationSection(
    val title: String,
    val icon: ImageVector,
    val requiredPermission: AdminPermission? = null
) {
    DASHBOARD("Overview & BD", Icons.Default.Dashboard, AdminPermission.VIEW_DASHBOARD),
    STAFF("Roles & Staff", Icons.Default.AdminPanelSettings, AdminPermission.MANAGE_STAFF),
    USERS("Users", Icons.Default.People, AdminPermission.VIEW_USERS),
    AGENCIES("Agencies & Hosts", Icons.Default.Business, AdminPermission.VIEW_AGENCIES),
    MY_AGENCY("My Agency", Icons.Default.Storefront, null),
    SELLERS("Diamonds & Sellers", Icons.Default.Diamond, null),
    SALARIES("Salary & Commission", Icons.Default.AccountBalanceWallet, null),
    CATALOG("Catalog & Events", Icons.Default.ShoppingBag, null),
    GIVEAWAY("Giveaway • গিভওয়ে", Icons.Default.CardGiftcard, null),
    GAME("Game • গেম", Icons.Default.SportsEsports, AdminPermission.MANAGE_GAMES),
    ROOMS("Rooms & Live", Icons.Default.LiveTv, null),
    SUPPORT("Support & Push", Icons.Default.SupportAgent, null),
    REPORTS("Reports, Audit & App", Icons.Default.Assessment, null);

    fun isAccessibleFor(
        hasPerm: (AdminPermission) -> Boolean,
        role: AdminRole? = null,
        canGiveFrames: Boolean = false,
        pNumber: String = ""
    ): Boolean {
        return when (this) {
            DASHBOARD -> hasPerm(AdminPermission.VIEW_DASHBOARD)
            STAFF -> hasPerm(AdminPermission.MANAGE_STAFF)
            USERS -> hasPerm(AdminPermission.VIEW_USERS) || hasPerm(AdminPermission.MANAGE_USERS)
            AGENCIES -> hasPerm(AdminPermission.VIEW_AGENCIES) || hasPerm(AdminPermission.VIEW_HOSTS) ||
                hasPerm(AdminPermission.MANAGE_AGENCIES)
            MY_AGENCY -> role == AdminRole.OWNER ||
                pNumber.isNotBlank() ||
                hasPerm(AdminPermission.VIEW_AGENCIES) ||
                hasPerm(AdminPermission.MANAGE_AGENCIES)
            SELLERS -> hasPerm(AdminPermission.VIEW_DIAMOND_SELLERS) ||
                hasPerm(AdminPermission.VIEW_COIN_SELLERS) ||
                hasPerm(AdminPermission.MANAGE_DIAMOND_SELLERS) ||
                hasPerm(AdminPermission.MANAGE_COIN_SELLERS) ||
                hasPerm(AdminPermission.MANAGE_DIAMONDS) ||
                hasPerm(AdminPermission.VIEW_PAYMENTS) ||
                hasPerm(AdminPermission.MANAGE_COINS)
            SALARIES -> hasPerm(AdminPermission.VIEW_SALARIES) ||
                hasPerm(AdminPermission.MANAGE_SALARIES) ||
                hasPerm(AdminPermission.VIEW_COMMISSIONS) ||
                hasPerm(AdminPermission.MANAGE_COMMISSIONS)
            CATALOG -> hasPerm(AdminPermission.MANAGE_STORE) ||
                hasPerm(AdminPermission.MANAGE_GIFTS) ||
                hasPerm(AdminPermission.MANAGE_BADGES) ||
                hasPerm(AdminPermission.MANAGE_BANNERS) ||
                hasPerm(AdminPermission.MANAGE_EVENTS) ||
                hasPerm(AdminPermission.MANAGE_SVIP) ||
                hasPerm(AdminPermission.MANAGE_VIP)
            GIVEAWAY -> role == AdminRole.OWNER || (role == AdminRole.MANAGER && canGiveFrames)
            GAME -> hasPerm(AdminPermission.MANAGE_GAMES)
            ROOMS -> hasPerm(AdminPermission.MANAGE_LIVE_ROOMS) ||
                hasPerm(AdminPermission.MANAGE_PARTY_ROOMS) ||
                hasPerm(AdminPermission.MANAGE_OFFICIAL_ROOMS) ||
                hasPerm(AdminPermission.MANAGE_CS_OFFICIAL_ROOMS) ||
                hasPerm(AdminPermission.MANAGE_GAMES)
            SUPPORT -> hasPerm(AdminPermission.VIEW_SUPPORT) ||
                hasPerm(AdminPermission.MANAGE_SUPPORT) ||
                hasPerm(AdminPermission.SEND_NOTIFICATIONS)
            REPORTS -> hasPerm(AdminPermission.VIEW_REPORTS) ||
                hasPerm(AdminPermission.VIEW_AUDIT_LOGS) ||
                hasPerm(AdminPermission.MANAGE_SETTINGS)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminControlPanelScreen(
    onBack: () -> Unit,
    viewModel: AdminViewModel = viewModel()
) {
    BackHandler { onBack() }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val authSession by viewModel.authSession.collectAsStateWithLifecycle()
    val isAuthLoading by viewModel.isAuthLoading.collectAsStateWithLifecycle()
    val isOwnerConfigured by viewModel.isOwnerConfigured.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.actionFeedback.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (!authSession.isAuthorized || authSession.role == null) {
        Box(modifier = Modifier.fillMaxSize()) {
            AdminLoginScreen(
                authSession = authSession,
                isLoading = isAuthLoading,
                isOwnerConfigured = isOwnerConfigured,
                onBack = onBack,
                onLoginWithEmailPassword = { email, pwd -> viewModel.loginWithEmailPassword(email, pwd) },
                onSendPasswordReset = { email -> viewModel.sendPasswordReset(email) },
                onSetupOwnerAccount = { email, pwd, name -> viewModel.setupOwnerAccount(email, pwd, name) }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
            )
        }
        return
    }

    val activeRole = authSession.role ?: return

    AdminPanelTheme {
        // Dedicated streamlined portal for Diamond & Coin Sellers (Remaining Stock + Sell popup)
        if (activeRole == AdminRole.DIAMOND_SELLER || activeRole == AdminRole.COIN_SELLER) {
            val isDiamondSeller = activeRole == AdminRole.DIAMOND_SELLER
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = AdminColors.Background,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Surface(color = Color.White, border = BorderStroke(1.dp, AdminColors.SurfaceBorder)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onBack, modifier = Modifier.testTag("panel_back_btn")) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AdminColors.TextPrimary)
                                }
                                Column {
                                    Text(
                                        if (isDiamondSeller) "Diamond Seller Portal" else "Coin Seller Portal",
                                        color = AdminColors.TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(authSession.displayName, color = AdminColors.Cyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            IconButton(onClick = { viewModel.signOut() }, modifier = Modifier.testTag("panel_signout_btn")) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = AdminColors.CoralRed)
                            }
                        }
                    }
                }
            ) { innerPadding ->
                if (isDiamondSeller) {
                    DiamondSellerPortalBody(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                } else {
                    CoinSellerPortalBody(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
            return@AdminPanelTheme
        }

        val visibleSections = remember(activeRole, authSession.customPermissions, authSession.canGiveFrames, authSession.pNumber) {
            AdminNavigationSection.entries.filter {
                it.isAccessibleFor(
                    hasPerm = { perm -> viewModel.hasPermission(perm) },
                    role = activeRole,
                    canGiveFrames = authSession.canGiveFrames,
                    pNumber = authSession.pNumber
                )
            }
        }
        var selectedSection by remember(activeRole, authSession.customPermissions) {
            mutableStateOf(visibleSections.firstOrNull() ?: AdminNavigationSection.DASHBOARD)
        }
        LaunchedEffect(visibleSections) {
            if (visibleSections.isNotEmpty() && selectedSection !in visibleSections) {
                selectedSection = visibleSections.first()
            }
        }
        var catalogInitialSubTab by remember { mutableIntStateOf(0) }
        var roomsInitialSubTab by remember { mutableIntStateOf(0) }

        val navigateFromQuickFilter: (OwnerQuickFilter) -> Unit = { filter ->
            val target = when (filter) {
                OwnerQuickFilter.RULES -> AdminNavigationSection.STAFF
                OwnerQuickFilter.GAME -> AdminNavigationSection.GAME
                OwnerQuickFilter.BANNER -> {
                    catalogInitialSubTab = 2
                    AdminNavigationSection.CATALOG
                }
                OwnerQuickFilter.STORE -> {
                    catalogInitialSubTab = 0
                    AdminNavigationSection.CATALOG
                }
                OwnerQuickFilter.SVIP -> {
                    catalogInitialSubTab = 1
                    AdminNavigationSection.CATALOG
                }
                OwnerQuickFilter.DIAMOND -> AdminNavigationSection.SELLERS
                OwnerQuickFilter.BAN -> AdminNavigationSection.USERS
                OwnerQuickFilter.AGENCY -> AdminNavigationSection.AGENCIES
                OwnerQuickFilter.GIVEAWAY -> AdminNavigationSection.GIVEAWAY
            }
            if (visibleSections.contains(target)) {
                selectedSection = target
            }
        }

        val drawerState = rememberDrawerState(DrawerValue.Closed)

        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(AdminColors.Background)) {
            val isWideScreen = maxWidth >= 720.dp

            val resolvedPNumber = authSession.pNumber.ifBlank {
                if (activeRole == AdminRole.OWNER) "P1" else ""
            }
            val sidebarContent: @Composable () -> Unit = {
                AdminSidebarMenu(
                    sections = visibleSections,
                    selectedSection = selectedSection,
                    role = activeRole,
                    displayName = authSession.displayName,
                    countryScope = authSession.assignedCountry,
                    pNumber = resolvedPNumber,
                    staffBadgeTitle = authSession.staffBadgeTitle,
                    staffBadgeUri = authSession.staffBadgeUri,
                    onSelectSection = { section ->
                        if (section == AdminNavigationSection.CATALOG) catalogInitialSubTab = 0
                        if (section == AdminNavigationSection.ROOMS) roomsInitialSubTab = 0
                        selectedSection = section
                        if (!isWideScreen) scope.launch { drawerState.close() }
                    },
                    onSignOut = { viewModel.signOut() }
                )
            }

            if (isWideScreen) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        color = Color.White,
                        border = BorderStroke(1.dp, AdminColors.SurfaceBorder),
                        modifier = Modifier.width(240.dp).fillMaxHeight()
                    ) {
                        sidebarContent()
                    }
                    AdminScaffoldBody(
                        selectedSection = selectedSection,
                        activeRole = activeRole,
                        countryScope = authSession.assignedCountry,
                        pNumber = resolvedPNumber,
                        catalogInitialSubTab = catalogInitialSubTab,
                        roomsInitialSubTab = roomsInitialSubTab,
                        showMenuButton = false,
                        onMenuClick = {},
                        onQuickFilterSelected = navigateFromQuickFilter,
                        onBack = onBack,
                        onSignOut = { viewModel.signOut() },
                        snackbarHostState = snackbarHostState,
                        viewModel = viewModel,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = Color.White,
                            modifier = Modifier.width(268.dp)
                        ) {
                            sidebarContent()
                        }
                    }
                ) {
                    AdminScaffoldBody(
                        selectedSection = selectedSection,
                        activeRole = activeRole,
                        countryScope = authSession.assignedCountry,
                        pNumber = resolvedPNumber,
                        catalogInitialSubTab = catalogInitialSubTab,
                        roomsInitialSubTab = roomsInitialSubTab,
                        showMenuButton = true,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onQuickFilterSelected = navigateFromQuickFilter,
                        onBack = onBack,
                        onSignOut = { viewModel.signOut() },
                        snackbarHostState = snackbarHostState,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminSidebarMenu(
    sections: List<AdminNavigationSection>,
    selectedSection: AdminNavigationSection,
    role: AdminRole,
    displayName: String,
    countryScope: String,
    pNumber: String = "",
    staffBadgeTitle: String = "",
    staffBadgeUri: String? = null,
    onSelectSection: (AdminNavigationSection) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val roleTint = AdminColors.readableRoleColor(role.badgeColorHex)
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .background(Color.White)
            .statusBarsPadding()
            .padding(14.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("PRIYA LIVE PANEL", color = AdminColors.Gold, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
        Text(displayName, color = AdminColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = roleTint.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, roleTint.copy(alpha = 0.4f))
            ) {
                Text(
                    role.displayName,
                    color = roleTint,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Surface(shape = RoundedCornerShape(6.dp), color = AdminColors.SurfaceElevated) {
                Text(countryScope, color = AdminColors.Cyan, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
            }
        }
        if (pNumber.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AdminColors.Purple.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, AdminColors.Purple.copy(alpha = 0.4f)),
                modifier = Modifier
                    .clickable {
                        clipboard.setText(AnnotatedString(pNumber))
                        android.widget.Toast.makeText(context, "Copied Official ID $pNumber", android.widget.Toast.LENGTH_SHORT).show()
                    }
                    .testTag("sidebar_p_number_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Official ID: $pNumber",
                        color = AdminColors.Purple,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy P Number", tint = AdminColors.Purple, modifier = Modifier.size(12.dp))
                }
            }
        }
        if (!staffBadgeUri.isNullOrBlank() || staffBadgeTitle.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = AdminColors.GoldBright.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AdminColors.Gold.copy(alpha = 0.45f)),
                modifier = Modifier.testTag("sidebar_staff_badge_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!staffBadgeUri.isNullOrBlank()) {
                        OwnerBadgeImage(
                            uriOrKey = staffBadgeUri,
                            contentDescription = staffBadgeTitle.ifBlank { "Staff Badge" },
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.height(20.dp).widthIn(min = 24.dp, max = 52.dp)
                        )
                    }
                    Text(
                        text = staffBadgeTitle.ifBlank { "Staff Badge" },
                        color = AdminColors.Gold,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = AdminColors.Divider)
        Spacer(modifier = Modifier.height(4.dp))

        sections.forEach { section ->
            val selected = section == selectedSection
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) AdminColors.Purple.copy(alpha = 0.12f) else Color.Transparent,
                border = if (selected) BorderStroke(1.dp, AdminColors.Purple.copy(alpha = 0.45f)) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectSection(section) }
                    .testTag("sidebar_item_${section.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        section.icon,
                        contentDescription = section.title,
                        tint = if (selected) AdminColors.Purple else AdminColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        section.title,
                        color = if (selected) AdminColors.Purple else AdminColors.TextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        HorizontalDivider(color = AdminColors.Divider)
        OutlinedButton(
            onClick = onSignOut,
            border = BorderStroke(1.dp, AdminColors.CoralRed.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth().testTag("panel_signout_btn")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = AdminColors.CoralRed, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sign Out", color = AdminColors.CoralRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
private fun AdminScaffoldBody(
    selectedSection: AdminNavigationSection,
    activeRole: AdminRole,
    countryScope: String,
    pNumber: String = "",
    catalogInitialSubTab: Int,
    roomsInitialSubTab: Int,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    onQuickFilterSelected: (OwnerQuickFilter) -> Unit,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    snackbarHostState: SnackbarHostState,
    viewModel: AdminViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    Scaffold(
        modifier = modifier,
        containerColor = AdminColors.Background,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(color = Color.White, border = BorderStroke(1.dp, AdminColors.SurfaceBorder)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        if (showMenuButton) {
                            IconButton(onClick = onMenuClick, modifier = Modifier.testTag("panel_menu_drawer_btn")) {
                                Icon(Icons.Default.Menu, contentDescription = "Open Menu", tint = AdminColors.Purple)
                            }
                        }
                        IconButton(onClick = onBack, modifier = Modifier.testTag("panel_back_btn")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = AdminColors.TextPrimary)
                        }
                        Column {
                            Text(selectedSection.title, color = AdminColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Black)
                            Text("${activeRole.displayName} • Scope: $countryScope", color = AdminColors.TextSecondary, fontSize = 11.sp)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (pNumber.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AdminColors.GoldBright.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AdminColors.Gold),
                                modifier = Modifier
                                    .clickable {
                                        clipboard.setText(AnnotatedString(pNumber))
                                        android.widget.Toast.makeText(context, "Copied $pNumber", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                    .testTag("official_p_number_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(pNumber, color = AdminColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy $pNumber", tint = AdminColors.Gold, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                        IconButton(onClick = onSignOut) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out", tint = AdminColors.CoralRed)
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedSection) {
                AdminNavigationSection.DASHBOARD -> DashboardTab(
                    viewModel = viewModel,
                    onQuickFilterSelected = onQuickFilterSelected
                )
                AdminNavigationSection.STAFF -> StaffRolesTab(viewModel)
                AdminNavigationSection.USERS -> UsersTab(viewModel)
                AdminNavigationSection.AGENCIES -> AgenciesHostsTab(viewModel)
                AdminNavigationSection.MY_AGENCY -> MyAgencyTab(viewModel)
                AdminNavigationSection.SELLERS -> EconomySellersTab(viewModel)
                AdminNavigationSection.SALARIES -> SalaryCommissionTab(viewModel)
                AdminNavigationSection.CATALOG -> CatalogEventsTab(
                    viewModel = viewModel,
                    initialSubTab = catalogInitialSubTab
                )
                AdminNavigationSection.GIVEAWAY -> GiveawayTab(viewModel)
                AdminNavigationSection.GAME -> GamesManagementTab(viewModel = viewModel)
                AdminNavigationSection.ROOMS -> RoomsGamesTab(
                    viewModel = viewModel,
                    initialSubTab = roomsInitialSubTab
                )
                AdminNavigationSection.SUPPORT -> SupportCommsTab(viewModel)
                AdminNavigationSection.REPORTS -> ReportsAuditSettingsTab(viewModel)
            }
        }
    }
}
