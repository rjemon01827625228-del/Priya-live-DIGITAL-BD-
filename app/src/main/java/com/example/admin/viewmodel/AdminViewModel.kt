package com.example.admin.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.admin.auth.AdminAuthService
import com.example.admin.model.*
import com.example.admin.repository.AdminFirestoreHelper
import com.example.admin.repository.AdminRepository
import com.example.admin.repository.AdminRepositoryImpl
import com.example.admin.security.AdminSecurity
import com.example.admin.security.GranularPower
import com.example.ui.storage.BannerSlot
import com.example.ui.storage.DynamicBannerStorage
import com.example.ui.storage.ManagedBannerEntry
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserProfileStorage
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AdminViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: AdminRepository = AdminRepositoryImpl.getInstance(application),
    private val firestoreDb: FirebaseFirestore? = AdminFirestoreHelper.openNamedFirestore(application)
) : AndroidViewModel(application) {

    private val _authSession = MutableStateFlow(AdminAuthSession())
    val authSession: StateFlow<AdminAuthSession> = _authSession.asStateFlow()

    private val _isAuthLoading = MutableStateFlow(false)
    val isAuthLoading: StateFlow<Boolean> = _isAuthLoading.asStateFlow()

    private val _isOwnerConfigured = MutableStateFlow(AdminSecurity.isOwnerConfigured(application))
    val isOwnerConfigured: StateFlow<Boolean> = _isOwnerConfigured.asStateFlow()

    val currentRole: StateFlow<AdminRole> = _authSession
        .map { it.role ?: AdminRole.CS }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AdminRole.CS)

    val adminUid: StateFlow<String> = _authSession
        .map { it.firebaseUid }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val assignedCountry: StateFlow<String> = _authSession
        .map { it.assignedCountry }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "Bangladesh")

    val sessionToken: StateFlow<String> = _authSession
        .map { it.sessionToken }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    private val _actionFeedback = MutableSharedFlow<String>()
    val actionFeedback: SharedFlow<String> = _actionFeedback.asSharedFlow()

    // Search and Filters
    private val _userSearchQuery = MutableStateFlow("")
    val userSearchQuery: StateFlow<String> = _userSearchQuery.asStateFlow()

    private val _userFilterBannedOnly = MutableStateFlow(false)
    val userFilterBannedOnly: StateFlow<Boolean> = _userFilterBannedOnly.asStateFlow()

    private val _selectedCountryFilter = MutableStateFlow("ALL")
    val selectedCountryFilter: StateFlow<String> = _selectedCountryFilter.asStateFlow()

    private val _selectedStoreCategory = MutableStateFlow(StoreCategory.FRAME)
    val selectedStoreCategory: StateFlow<StoreCategory> = _selectedStoreCategory.asStateFlow()

    // Repository Flows
    val systemMetrics: StateFlow<SystemMetrics> = repository.systemMetrics
    val staffMembers: StateFlow<List<AdminStaffMember>> = repository.staffMembers
    val allUsers: StateFlow<List<UserProfileData>> = repository.users

    val filteredUsers: StateFlow<List<UserProfileData>> = combine(
        repository.users,
        _userSearchQuery,
        _userFilterBannedOnly,
        _authSession,
        _selectedCountryFilter
    ) { users, query, bannedOnly, session, countryFilter ->
        val role = session.role ?: return@combine emptyList()
        users.filter { user ->
            val scopeOk = AdminSecurity.isWithinCountryScope(role, session.assignedCountry, user.country) &&
                (countryFilter == "ALL" || user.country.equals(countryFilter, true))
            val matchesQuery = query.isBlank() ||
                user.uid.contains(query, true) ||
                user.pid.contains(query, true) ||
                user.displayName.contains(query, true) ||
                user.username.contains(query, true) ||
                user.email.contains(query, true)
            val matchesBanned = !bannedOnly || user.isBanned
            scopeOk && matchesQuery && matchesBanned
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storeItems: StateFlow<List<StoreItem>> = repository.storeItems

    val filteredStoreItems: StateFlow<List<StoreItem>> = combine(
        repository.storeItems,
        _selectedStoreCategory
    ) { items, cat -> items.filter { it.category == cat } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val agencies: StateFlow<List<AgencyData>> = combine(
        repository.agencies,
        _authSession
    ) { list, session ->
        val role = session.role ?: return@combine emptyList()
        list.filter { ag ->
            when {
                role == AdminRole.AGENCY_ADMIN && session.assignedAgencyId.isNotBlank() ->
                    ag.agencyId == session.assignedAgencyId
                else -> AdminSecurity.isWithinCountryScope(role, session.assignedCountry, ag.country)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val myManagedAgencies: StateFlow<List<AgencyData>> = combine(
        repository.agencies,
        _authSession,
        repository.staffMembers
    ) { list, session, staff ->
        val role = session.role ?: return@combine emptyList()
        val myP = normalizePNumber(
            session.pNumber.ifBlank {
                staff.firstOrNull { it.uid == session.firebaseUid }?.pNumber.orEmpty()
            }
        )
        when {
            role == AdminRole.OWNER -> list
            myP.isNotBlank() -> list.filter {
                normalizePNumber(it.parentOfficialPNumber) == myP ||
                    it.parentOfficialUid == session.firebaseUid
            }
            else -> emptyList()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hosts: StateFlow<List<HostRecord>> = combine(
        repository.hosts,
        _authSession
    ) { list, session ->
        val role = session.role ?: return@combine emptyList()
        list.filter { h ->
            when {
                role == AdminRole.AGENCY_ADMIN && session.assignedAgencyId.isNotBlank() ->
                    h.agencyId == session.assignedAgencyId
                else -> AdminSecurity.isWithinCountryScope(role, session.assignedCountry, h.country)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val giftItems: StateFlow<List<VirtualGiftItem>> = repository.giftItems
    val badges: StateFlow<List<BadgeItem>> = repository.badges
    val vipTiers: StateFlow<List<VipTierRule>> = repository.vipTiers
    val banners: StateFlow<List<BannerItem>> = repository.banners
    val events: StateFlow<List<PlatformEventItem>> = repository.events
    val voiceRooms: StateFlow<List<VoiceRoomData>> = repository.voiceRooms
    val diamondSellers: StateFlow<List<SellerAccount>> = repository.diamondSellers
    val coinSellers: StateFlow<List<SellerAccount>> = repository.coinSellers
    val sellerTransactions: StateFlow<List<SellerTransaction>> = repository.sellerTransactions
    val payments: StateFlow<List<PaymentRecord>> = repository.payments
    val salaryPolicy: StateFlow<SalaryPolicyConfig> = repository.salaryPolicy
    val hostSalaries: StateFlow<List<HostSalaryRecord>> = repository.hostSalaries
    val commissionConfig: StateFlow<CommissionConfig> = repository.commissionConfig
    val commissionRecords: StateFlow<List<CommissionRecord>> = repository.commissionRecords
    val transactionLogs: StateFlow<List<TransactionLog>> = repository.transactionLogs
    val gameConfigs: StateFlow<List<GameConfig>> = repository.gameConfigs
    val supportTickets: StateFlow<List<SupportTicket>> = repository.supportTickets
    val notifications: StateFlow<List<AdminNotificationItem>> = repository.notifications
    val auditLogs: StateFlow<List<AuditLogEntry>> = repository.auditLogs
    val appSettings: StateFlow<AppGlobalSettings> = repository.appSettings
    val managedBanners: StateFlow<List<ManagedBannerEntry>> = DynamicBannerStorage.bannersFlow
    val accessFrames: StateFlow<List<AccessFrameItem>> = repository.accessFrames
    val giveawayGrants: StateFlow<List<GiveawayGrantRecord>> = repository.giveawayGrants

    init {
        DynamicBannerStorage.getBanners(getApplication())
        checkExistingAuthSession()
        observeStaffSessionReactivity()
    }

    private fun observeStaffSessionReactivity() {
        viewModelScope.launch {
            repository.staffMembers.collect { staffList ->
                val cur = _authSession.value
                if (!cur.isAuthorized || cur.role == null || cur.role == AdminRole.OWNER) return@collect
                val matched = staffList.firstOrNull {
                    it.uid == cur.firebaseUid ||
                        (cur.email.isNotBlank() && it.email.equals(cur.email, ignoreCase = true))
                } ?: return@collect

                if (!matched.status.equals("ACTIVE", ignoreCase = true)) {
                    repository.stopRealtimeSync()
                    AdminAuthService.signOut(getApplication())
                    _authSession.value = AdminAuthSession(
                        errorMessage = "Session revoked: account status is ${matched.status}."
                    )
                    emitFeedback("Access revoked: account status changed to ${matched.status}.")
                } else if (
                    cur.canGiveFrames != matched.canGiveFrames ||
                    cur.grantedAccessFrameIds != matched.grantedAccessFrameIds ||
                    cur.staffBadgeTitle != matched.staffBadgeTitle ||
                    cur.staffBadgeUri != matched.staffBadgeUri ||
                    cur.customPermissions != matched.customPermissions ||
                    cur.pNumber != matched.pNumber ||
                    cur.customCommissionRate != matched.customCommissionRate
                ) {
                    _authSession.value = cur.copy(
                        canGiveFrames = matched.canGiveFrames,
                        grantedAccessFrameIds = matched.grantedAccessFrameIds,
                        staffBadgeTitle = matched.staffBadgeTitle,
                        staffBadgeUri = matched.staffBadgeUri,
                        customPermissions = matched.customPermissions,
                        pNumber = matched.pNumber,
                        customCommissionRate = matched.customCommissionRate
                    )
                }
            }
        }
    }

    override fun onCleared() {
        repository.stopRealtimeSync()
        super.onCleared()
    }

    fun checkExistingAuthSession() {
        viewModelScope.launch {
            _isAuthLoading.value = true
            val existing = AdminAuthService.checkExistingSession(getApplication(), firestoreDb)
            if (existing != null && existing.isAuthorized) {
                onAuthorizedSession(existing)
            } else if (existing != null && !existing.errorMessage.isNullOrBlank()) {
                _authSession.value = existing
            }
            _isAuthLoading.value = false
        }
    }

    fun loginWithEmailPassword(email: String, password: String) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            val session = AdminAuthService.loginWithEmailPassword(getApplication(), firestoreDb, email, password)
            if (session.isAuthorized) {
                onAuthorizedSession(session)
            } else {
                _authSession.value = session
                session.errorMessage?.let { emitFeedback(it) }
            }
            _isAuthLoading.value = false
        }
    }

    fun setupOwnerAccount(email: String, password: String, displayName: String) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            val session = AdminAuthService.setupOwnerAccount(
                context = getApplication(),
                db = firestoreDb,
                emailInput = email,
                passwordInput = password,
                displayNameInput = displayName
            )
            _isOwnerConfigured.value = AdminSecurity.isOwnerConfigured(getApplication())
            if (session.isAuthorized) {
                onAuthorizedSession(session)
                emitFeedback("New Owner account registered & signed in.")
            } else {
                _authSession.value = session
                session.errorMessage?.let { emitFeedback(it) }
            }
            _isAuthLoading.value = false
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _isAuthLoading.value = true
            val res = AdminAuthService.sendPasswordReset(email)
            emitFeedback(res.getOrElse { it.message ?: "Failed to send password reset email." })
            _isAuthLoading.value = false
        }
    }

    fun signOut() {
        repository.stopRealtimeSync()
        AdminAuthService.signOut(getApplication())
        _authSession.value = AdminAuthSession()
        emitFeedback("Signed out of Priya Live Panel")
    }

    /**
     * Enables test harnesses to inject a verified role session in JVM unit/Robolectric tests.
     */
    internal fun setAuthorizedSessionForTesting(session: AdminAuthSession) {
        if (session.isAuthorized) {
            onAuthorizedSession(session)
        } else {
            _authSession.value = session
        }
    }

    private fun onAuthorizedSession(session: AdminAuthSession) {
        val reconciled = if (session.role != AdminRole.OWNER) {
            val matched = repository.staffMembers.value.firstOrNull {
                it.uid == session.firebaseUid ||
                    (session.email.isNotBlank() && it.email.equals(session.email, ignoreCase = true))
            }
            if (matched != null && matched.status.equals("ACTIVE", ignoreCase = true)) {
                session.copy(
                    canGiveFrames = matched.canGiveFrames,
                    grantedAccessFrameIds = matched.grantedAccessFrameIds,
                    staffBadgeTitle = matched.staffBadgeTitle.ifBlank { session.staffBadgeTitle },
                    staffBadgeUri = matched.staffBadgeUri ?: session.staffBadgeUri,
                    customPermissions = matched.customPermissions ?: session.customPermissions,
                    pNumber = matched.pNumber.ifBlank { session.pNumber },
                    customCommissionRate = if (matched.customCommissionRate >= 0.0) matched.customCommissionRate else session.customCommissionRate
                )
            } else session
        } else session

        _authSession.value = reconciled
        val defaultCountry = if (reconciled.role?.isCountryScoped == true) reconciled.assignedCountry else "ALL"
        _selectedCountryFilter.value = defaultCountry
        repository.startRealtimeSync()
        repository.refreshMetrics(defaultCountry)
    }

    fun hasPermission(permission: AdminPermission): Boolean {
        val session = _authSession.value
        val role = session.role ?: return false
        return session.isAuthorized && AdminSecurity.hasEffectivePermission(role, session.customPermissions, permission)
    }

    private fun checkPermissionOrEmit(permission: AdminPermission): Boolean {
        val session = _authSession.value
        if (!session.isAuthorized || session.role == null) {
            emitFeedback("Authentication required.")
            return false
        }
        val role = session.role
        if (!AdminSecurity.hasEffectivePermission(role, session.customPermissions, permission)) {
            emitFeedback("PERMISSION DENIED: ${role.displayName} cannot ${permission.label}")
            return false
        }
        return true
    }

    private fun activeUid(): String = _authSession.value.firebaseUid
    private fun activeRole(): AdminRole = _authSession.value.role ?: AdminRole.CS

    fun setUserSearchQuery(query: String) { _userSearchQuery.value = query }
    fun toggleBannedFilter() { _userFilterBannedOnly.value = !_userFilterBannedOnly.value }
    fun setStoreCategory(category: StoreCategory) { _selectedStoreCategory.value = category }
    fun setCountryFilter(country: String) {
        val role = activeRole()
        val target = if (role.isCountryScoped && _authSession.value.assignedCountry != "GLOBAL") {
            _authSession.value.assignedCountry
        } else country
        _selectedCountryFilter.value = target
        repository.refreshMetrics(target)
    }

    fun refreshMetrics() {
        if (!checkPermissionOrEmit(AdminPermission.VIEW_DASHBOARD)) return
        repository.refreshMetrics(_selectedCountryFilter.value)
        emitFeedback("Real-time telemetry synced")
    }

    fun assignStaffRole(
        targetUid: String,
        email: String,
        displayName: String,
        role: AdminRole,
        country: String,
        agencyId: String
    ) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_STAFF)) return
        val res = repository.assignStaffRole(targetUid, email, displayName, role, country, agencyId, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Assigned ${it.role.displayName} to ${it.displayName} ($country)" },
            onFailure = { it.message ?: "Role assignment failed" }
        ))
    }

    fun resolveUserAvatar(uidOrPid: String): String? {
        val clean = uidOrPid.trim()
        if (clean.isBlank()) return null
        val matched = repository.users.value.firstOrNull {
            it.uid.equals(clean, ignoreCase = true) || it.pid.equals(clean, ignoreCase = true)
        }
        if (!matched?.avatarUri.isNullOrBlank()) return matched?.avatarUri
        return UserProfileStorage.getUserProfile(getApplication(), clean).profileImageUri?.takeIf { it.isNotBlank() }
    }

    fun assignStaffWithCustomPowers(
        targetUid: String,
        email: String,
        password: String,
        displayName: String,
        role: AdminRole,
        country: String,
        selectedPowers: Set<GranularPower>,
        staffBadgeTitle: String = "",
        staffBadgeUri: String? = null,
        customCommissionRate: Double = -1.0
    ) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_STAFF)) return
        val cleanUid = targetUid.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanUid.isBlank() || cleanEmail.isBlank() || password.isBlank()) {
            emitFeedback("User ID, Email, and Password are required.")
            return
        }
        val resolvedName = displayName.trim().ifBlank {
            repository.users.value.firstOrNull {
                it.uid.equals(cleanUid, ignoreCase = true) || it.pid.equals(cleanUid, ignoreCase = true)
            }?.displayName?.takeIf { it.isNotBlank() } ?: cleanUid
        }
        viewModelScope.launch {
            val perms = GranularPower.buildPermissionSet(selectedPowers)
            val draft = AdminStaffMember(
                uid = cleanUid,
                email = cleanEmail,
                userPid = cleanUid,
                displayName = resolvedName,
                role = role,
                assignedCountry = country.ifBlank { "Bangladesh" },
                customPermissions = perms,
                staffBadgeTitle = staffBadgeTitle,
                staffBadgeUri = staffBadgeUri,
                customCommissionRate = customCommissionRate
            )
            val registered = AdminAuthService.registerPanelAccountCredentials(getApplication(), draft, password)
            val res = repository.assignStaffWithPowers(
                targetUid = cleanUid,
                email = registered.email,
                passwordHash = registered.passwordHash,
                displayName = registered.displayName,
                role = role,
                assignedCountry = registered.assignedCountry,
                assignedAgencyId = "",
                customPermissions = perms,
                actorUid = activeUid(),
                actorRole = activeRole(),
                staffBadgeTitle = staffBadgeTitle,
                staffBadgeUri = staffBadgeUri,
                customCommissionRate = customCommissionRate
            )
            emitFeedback(res.fold(
                onSuccess = { "${AdminSecurity.displayRoleForRules(role)} created for ${it.displayName} (${it.pNumber})" },
                onFailure = { it.message ?: "Failed to create role" }
            ))
        }
    }

    fun updateStaffCustomPowers(targetUid: String, selectedPowers: Set<GranularPower>) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_STAFF)) return
        val perms = GranularPower.buildPermissionSet(selectedPowers)
        val res = repository.updateStaffPermissions(targetUid, perms, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Updated permissions for ${it.displayName}" },
            onFailure = { it.message ?: "Failed to update permissions" }
        ))
    }

    fun updateStaffMemberFull(
        targetUid: String,
        role: AdminRole,
        email: String,
        assignedCountry: String,
        selectedPowers: Set<GranularPower>,
        staffBadgeTitle: String,
        staffBadgeUri: String?,
        customCommissionRate: Double? = null
    ) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_STAFF)) return
        val perms = GranularPower.buildPermissionSet(selectedPowers)
        val res = repository.updateStaffMemberDetails(
            targetUid = targetUid,
            role = role,
            email = email,
            assignedCountry = assignedCountry,
            customPermissions = perms,
            staffBadgeTitle = staffBadgeTitle,
            staffBadgeUri = staffBadgeUri,
            actorUid = activeUid(),
            actorRole = activeRole(),
            customCommissionRate = customCommissionRate
        )
        res.onSuccess { updated ->
            val cur = _authSession.value
            if (cur.isAuthorized && cur.firebaseUid == updated.uid) {
                _authSession.value = cur.copy(
                    role = updated.role,
                    email = updated.email,
                    assignedCountry = updated.assignedCountry,
                    customPermissions = updated.customPermissions,
                    staffBadgeTitle = updated.staffBadgeTitle,
                    staffBadgeUri = updated.staffBadgeUri,
                    pNumber = updated.pNumber,
                    customCommissionRate = updated.customCommissionRate
                )
            }
        }
        emitFeedback(res.fold(
            onSuccess = { "Updated portal for ${it.displayName}" },
            onFailure = { it.message ?: "Failed to update portal" }
        ))
    }

    fun updateStaffStatus(targetUid: String, newStatus: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_STAFF)) return
        val res = repository.updateStaffStatus(targetUid, newStatus, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Staff status updated to $newStatus" },
            onFailure = { it.message ?: "Failed to update staff" }
        ))
    }

    fun toggleUserBan(uid: String, reason: String = "Policy enforcement by admin") {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_USERS)) return
        if (repository.toggleUserBan(uid, reason, activeUid(), activeRole())) {
            emitFeedback("User ban status updated")
        }
    }

    fun banUserWithDuration(
        targetUid: String,
        durationLabel: String,
        durationMs: Long,
        deviceBanId: String,
        reason: String
    ) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_USERS)) return
        if (repository.banUserWithDuration(targetUid, durationLabel, durationMs, deviceBanId, reason, activeUid(), activeRole())) {
            emitFeedback("Applied $durationLabel ban to ${targetUid.ifBlank { deviceBanId }}")
        } else {
            emitFeedback("Enter a valid User ID or Device ID.")
        }
    }

    fun unbanUser(targetUid: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_USERS)) return
        if (repository.unbanUser(targetUid, activeUid(), activeRole())) {
            emitFeedback("User $targetUid unbanned")
        }
    }

    fun toggleUserRestrict(uid: String, reason: String = "Stream/chat restriction") {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_USERS)) return
        if (repository.toggleUserRestrict(uid, reason, activeUid(), activeRole())) {
            emitFeedback("User restriction status updated")
        }
    }

    fun adjustUserEconomy(uid: String, coinDelta: Long, diamondDelta: Long, reason: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_COINS)) return
        if (repository.adjustUserBalances(uid, coinDelta, diamondDelta, reason, activeUid(), activeRole())) {
            emitFeedback("User wallet adjusted and logged")
        } else {
            emitFeedback("Adjustment failed: insufficient balance or user not found.")
        }
    }

    fun updateUserProfile(user: UserProfileData) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_USERS)) return
        repository.updateUser(user, activeUid(), activeRole())
        emitFeedback("User ${user.displayName} updated")
    }

    fun updateUserDisplayIdAndGolden(targetId: String, newDisplayId: String, isGoldenId: Boolean) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_USERS)) return
        val res = repository.updateUserDisplayIdAndGolden(targetId, newDisplayId, isGoldenId, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { u ->
                val goldenLabel = if (u.isGoldenId) " • Golden ID ON" else ""
                "Updated ID to ${u.pid}$goldenLabel for ${u.displayName}"
            },
            onFailure = { it.message ?: "Failed to update user ID" }
        ))
    }

    fun setUserMaxPartySeats(targetId: String, maxSeats: Int) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_USERS)) return
        val res = repository.setUserMaxPartySeats(targetId, maxSeats, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { u ->
                if (u.maxPartySeats >= 32) {
                    "Granted 32 Party Room Seats to ${u.displayName} (${u.pid})"
                } else {
                    "Reset Party Room Seats to 16 for ${u.displayName} (${u.pid})"
                }
            },
            onFailure = { it.message ?: "Failed to update Party Room seat limit" }
        ))
    }

    fun setUserPanelAccess(targetId: String, enabled: Boolean) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_STAFF)) return
        val res = repository.setUserPanelAccess(targetId, enabled, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { u ->
                if (u.isPanelAuthorized) {
                    "Panel Access enabled for ${u.displayName} (${u.pid})"
                } else {
                    "Panel Access disabled for ${u.displayName} (${u.pid})"
                }
            },
            onFailure = { it.message ?: "Failed to update Panel Access" }
        ))
    }

    fun registerSeller(uid: String, pid: String, name: String, currency: SellerCurrency, country: String) {
        val perm = if (currency == SellerCurrency.DIAMOND) AdminPermission.MANAGE_DIAMOND_SELLERS else AdminPermission.MANAGE_COIN_SELLERS
        if (!checkPermissionOrEmit(perm)) return
        val res = repository.registerSeller(uid, pid, name, currency, country, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Registered ${currency.name} Seller: ${it.displayName}" },
            onFailure = { it.message ?: "Failed to register seller" }
        ))
    }

    fun createDiamondSellerWithCredentials(
        sellerUid: String,
        name: String,
        email: String,
        password: String,
        country: String = "Bangladesh",
        initialStock: Long = 0L
    ) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_DIAMOND_SELLERS)) return
        val cleanUid = sellerUid.trim()
        val cleanEmail = email.trim().lowercase()
        if (cleanUid.isBlank() || name.isBlank() || cleanEmail.isBlank() || password.isBlank()) {
            emitFeedback("User ID, Name, Email & Password are required for Diamond Seller.")
            return
        }
        val regRes = repository.registerSeller(cleanUid, cleanUid, name.trim(), SellerCurrency.DIAMOND, country, activeUid(), activeRole())
        if (regRes.isFailure) {
            emitFeedback(regRes.exceptionOrNull()?.message ?: "Seller creation failed")
            return
        }
        if (initialStock > 0L && activeRole() == AdminRole.OWNER) {
            repository.allocateSellerStock(
                cleanUid,
                SellerCurrency.DIAMOND,
                initialStock,
                "INIT_${System.currentTimeMillis()}",
                "Initial Seller Stock",
                activeUid(),
                activeRole()
            )
        }
        viewModelScope.launch {
            val draft = AdminStaffMember(
                uid = cleanUid,
                email = cleanEmail,
                userPid = cleanUid,
                displayName = name.trim(),
                role = AdminRole.DIAMOND_SELLER,
                assignedCountry = country,
                customPermissions = AdminSecurity.getPermissionsForRole(AdminRole.DIAMOND_SELLER)
            )
            val saved = AdminAuthService.registerPanelAccountCredentials(getApplication(), draft, password)
            repository.assignStaffWithPowers(
                targetUid = cleanUid,
                email = saved.email,
                passwordHash = saved.passwordHash,
                displayName = saved.displayName,
                role = AdminRole.DIAMOND_SELLER,
                assignedCountry = country,
                assignedAgencyId = "",
                customPermissions = saved.customPermissions,
                actorUid = activeUid(),
                actorRole = activeRole()
            )
            emitFeedback("Diamond Seller ${name.trim()} created (ID: $cleanUid). Seller Portal enabled!")
        }
    }

    fun ownerSendDiamondsToUser(targetUserId: String, amount: Long, reason: String = "Official Diamond Transfer") {
        if (!hasPermission(AdminPermission.MANAGE_DIAMONDS) &&
            !hasPermission(AdminPermission.MANAGE_DIAMOND_SELLERS)
        ) {
            emitFeedback("PERMISSION DENIED: You cannot send diamonds directly.")
            return
        }
        val res = repository.ownerSendDiamondsToUser(targetUserId, amount, reason, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Sent ${it.amount} Diamonds to User ID ${it.receiverPid}" },
            onFailure = { it.message ?: "Failed to send diamonds" }
        ))
    }

    fun allocateSellerStock(sellerUid: String, currency: SellerCurrency, amount: Long, reason: String) {
        val perm = if (currency == SellerCurrency.DIAMOND) AdminPermission.MANAGE_DIAMOND_SELLERS else AdminPermission.MANAGE_COIN_SELLERS
        if (!checkPermissionOrEmit(perm)) return
        val reqId = "REQ_${System.currentTimeMillis()}_${sellerUid.take(6)}"
        val res = repository.allocateSellerStock(sellerUid, currency, amount, reqId, reason, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Allocated +$amount ${currency.name}S to ${it.sellerName}" },
            onFailure = { it.message ?: "Allocation failed" }
        ))
    }

    fun transferSellerToUser(sellerUid: String, targetUserUid: String, currency: SellerCurrency, amount: Long, reason: String) {
        val perm = if (currency == SellerCurrency.DIAMOND) AdminPermission.VIEW_DIAMOND_SELLERS else AdminPermission.VIEW_COIN_SELLERS
        if (!checkPermissionOrEmit(perm)) return
        val reqId = "XFER_${System.currentTimeMillis()}_${targetUserUid.take(6)}"
        val res = repository.transferFromSellerToUser(sellerUid, targetUserUid, currency, amount, reqId, reason, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Sent $amount ${currency.name}S to ${it.receiverName} (${it.receiverPid})" },
            onFailure = { it.message ?: "Transfer failed" }
        ))
    }

    fun reversePayment(paymentId: String, reason: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_PAYMENTS)) return
        val res = repository.reversePaymentRecord(paymentId, reason, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Created reversal ledger entry ${it.paymentId}" },
            onFailure = { it.message ?: "Reversal failed" }
        ))
    }

    fun updateSalaryPolicy(config: SalaryPolicyConfig) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_SALARIES)) return
        val res = repository.updateSalaryPolicy(config, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Salary policy updated for ${config.country}" },
            onFailure = { it.message ?: "Failed to update policy" }
        ))
    }

    fun settleHostSalary(hostUid: String, periodKey: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_SALARIES)) return
        val res = repository.settleHostSalary(hostUid, periodKey, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Salary ${it.status}: ${it.payoutTaka} Taka for ${it.hostName}" },
            onFailure = { it.message ?: "Salary settlement failed" }
        ))
    }

    fun updateCommissionConfig(config: CommissionConfig) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_COMMISSIONS)) return
        val res = repository.updateCommissionConfig(config, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Commission configuration updated" },
            onFailure = { it.message ?: "Failed to update commission rates" }
        ))
    }

    fun settleCommission(periodKey: String, country: String, agencyId: String, recipientUid: String, roleName: String, baseDiamonds: Long, rate: Double) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_COMMISSIONS)) return
        val res = repository.settleCommission(periodKey, country, agencyId, recipientUid, roleName, baseDiamonds, rate, activeUid(), activeRole(), enforceThirtyLakhRule = true)
        emitFeedback(res.fold(
            onSuccess = { "Commission settled: ${it.commissionAmount.toLong()}" },
            onFailure = { it.message ?: "Commission settlement failed" }
        ))
    }

    fun createAgency(name: String, ownerUid: String, country: String, rate: Double, parentOfficialPNumber: String = "") {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_AGENCIES)) return
        val id = "AG-" + name.replace(" ", "-").uppercase().take(10) + "-" + (100..999).random()
        repository.createAgency(
            AgencyData(
                agencyId = id,
                agencyName = name,
                ownerUid = ownerUid,
                ownerName = ownerUid,
                country = country,
                commissionRate = rate,
                status = "ACTIVE",
                parentOfficialPNumber = normalizePNumber(parentOfficialPNumber)
            ),
            activeUid(),
            activeRole()
        )
        emitFeedback("Created agency $name ($country)")
    }

    fun grantAgencyWithLogo(
        targetUserId: String,
        agencyName: String,
        logoUri: String?,
        country: String = "Bangladesh",
        parentOfficialPNumber: String = ""
    ) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_AGENCIES)) return
        if (targetUserId.isBlank() || agencyName.isBlank()) {
            emitFeedback("User ID and Agency Name are required.")
            return
        }
        val effectiveP = parentOfficialPNumber.ifBlank {
            if (activeRole() != AdminRole.OWNER) _authSession.value.pNumber else ""
        }
        val ag = repository.grantAgencyWithLogo(
            targetUid = targetUserId,
            agencyName = agencyName,
            logoUri = logoUri,
            country = country,
            adminUid = activeUid(),
            adminRole = activeRole(),
            parentOfficialPNumber = effectiveP
        )
        emitFeedback("Agency '${ag.agencyName}' activated for User ID ${ag.ownerUid}")
    }

    fun updateAgencyStatus(agency: AgencyData, newStatus: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_AGENCIES)) return
        repository.updateAgency(agency.copy(status = newStatus), activeUid(), activeRole())
        emitFeedback("Agency ${agency.agencyName} -> $newStatus")
    }

    fun updateAgencyDetails(agency: AgencyData) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_AGENCIES)) return
        repository.updateAgency(agency, activeUid(), activeRole())
        emitFeedback("Updated ${agency.agencyName}")
    }

    fun resetAgencyMonthlyTarget(agencyId: String) {
        if (activeRole() != AdminRole.OWNER) {
            emitFeedback("Only the Platform Owner can reset agency targets.")
            return
        }
        val res = repository.resetAgencyMonthlyTarget(agencyId, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Reset monthly target to 0 for ${it.agencyName}" },
            onFailure = { it.message ?: "Failed to reset target" }
        ))
    }

    fun executeMonthlyCountryBulkAction(
        countryScope: String,
        resetAgencyTargets: Boolean,
        resetHostRewards: Boolean,
        coinDelta: Long,
        reason: String
    ) {
        if (activeRole() != AdminRole.OWNER) {
            emitFeedback("Only the Platform Owner can execute Monthly Reset & Country Bulk Actions.")
            return
        }
        val res = repository.executeMonthlyCountryBulkAction(
            countryScope = countryScope,
            resetAgencyTargets = resetAgencyTargets,
            resetHostRewards = resetHostRewards,
            coinDelta = coinDelta,
            reason = reason,
            actorUid = activeUid(),
            actorRole = activeRole()
        )
        emitFeedback(res.fold(
            onSuccess = { it },
            onFailure = { it.message ?: "Monthly bulk action failed" }
        ))
    }

    fun addHostToAgency(hostUid: String, hostName: String, agencyId: String, country: String, liveType: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_HOSTS)) return
        val agencyName = agencies.value.firstOrNull { it.agencyId == agencyId }?.agencyName ?: agencyId
        repository.addHostToAgency(
            HostRecord(hostUid, hostUid, hostName, agencyId, agencyName, country, liveType),
            activeUid(),
            activeRole()
        )
        emitFeedback("Host $hostName assigned to $agencyName")
    }

    fun updateHostStatus(hostUid: String, status: String, newAgencyId: String? = null) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_HOSTS)) return
        repository.updateHostStatus(hostUid, status, newAgencyId, activeUid(), activeRole())
        emitFeedback("Host updated ($status)")
    }

    fun addStoreItem(item: StoreItem) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_STORE)) return
        repository.addStoreItem(item, activeUid(), activeRole())
        emitFeedback("Added ${item.name}")
    }

    private suspend fun resolveCrossDeviceMediaUri(
        rawUri: String?,
        folderPrefix: String,
        maxDim: Int = 420
    ): String? {
        val clean = rawUri?.trim().orEmpty()
        if (clean.isBlank()) return null
        if (clean.startsWith("https://", ignoreCase = true) ||
            clean.startsWith("http://", ignoreCase = true) ||
            clean.startsWith("data:image", ignoreCase = true) ||
            clean.startsWith("data:application/svga", ignoreCase = true)
        ) {
            return clean
        }
        val appCtx = getApplication<Application>()
        val uploadUid = com.example.firebase.FirebaseServiceBridge.resolveUploadScopeUid(appCtx)
        return com.example.firebase.FirebaseServiceBridge.uploadCatalogAssetWithFallback(
            context = appCtx,
            sourceUri = android.net.Uri.parse(clean),
            storageBasePath = "room_covers/$uploadUid/${folderPrefix}_${System.currentTimeMillis()}",
            maxDim = maxDim
        )
    }

    fun addStoreItemFromGallery(
        category: String,
        name: String,
        priceDiamonds: Long,
        durationDays: Int,
        durationLabel: String,
        imageUri: String?
    ) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_STORE)) return
        if (name.isBlank()) {
            emitFeedback("Item Name is required.")
            return
        }
        val cleanUri = imageUri?.trim().orEmpty()
        val needsUpload = cleanUri.startsWith("content://") || cleanUri.startsWith("file://")
        if (!needsUpload) {
            val created = repository.addStoreItemFromGallery(
                category = category,
                name = name.trim(),
                priceDiamonds = priceDiamonds,
                durationDays = durationDays,
                durationLabel = durationLabel,
                imageUri = cleanUri.ifBlank { null },
                presetStyle = "CUSTOM_${category.uppercase()}",
                adminUid = activeUid(),
                adminRole = activeRole()
            )
            emitFeedback("Added ${created.name} (${created.durationText}) to Store")
            return
        }
        viewModelScope.launch {
            val uploaded = resolveCrossDeviceMediaUri(cleanUri, "store_${category.lowercase()}", maxDim = 360)
            val created = repository.addStoreItemFromGallery(
                category = category,
                name = name.trim(),
                priceDiamonds = priceDiamonds,
                durationDays = durationDays,
                durationLabel = durationLabel,
                imageUri = uploaded,
                presetStyle = "CUSTOM_${category.uppercase()}",
                adminUid = activeUid(),
                adminRole = activeRole()
            )
            emitFeedback("Added ${created.name} (${created.durationText}) to Store")
        }
    }

    fun addSvipRewardFromGallery(
        svipLevel: Int,
        name: String,
        priceDiamonds: Long,
        imageUri: String?,
        category: String = "FRAME"
    ) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_SVIP)) return
        val safeLevel = svipLevel.coerceIn(1, 10)
        val normalizedCategory = when (category.trim().uppercase()) {
            "ENTRY_BANNER", "NAMEPLATE", "PROFILE_CARD", "CREST_BADGE", "FRAME" -> category.trim().uppercase()
            else -> "FRAME"
        }
        val cleanUri = imageUri?.trim().orEmpty()
        val needsUpload = cleanUri.startsWith("content://") || cleanUri.startsWith("file://")
        if (!needsUpload) {
            val created = repository.addStoreItemFromGallery(
                category = normalizedCategory,
                name = name.ifBlank { "SVIP $safeLevel Exclusive Item" },
                priceDiamonds = priceDiamonds,
                durationDays = 30,
                durationLabel = "SVIP $safeLevel",
                imageUri = cleanUri.ifBlank { null },
                presetStyle = "SVIP_$safeLevel",
                adminUid = activeUid(),
                adminRole = activeRole()
            )
            emitFeedback("Added ${created.name} to SVIP $safeLevel")
            return
        }
        viewModelScope.launch {
            val uploaded = resolveCrossDeviceMediaUri(cleanUri, "svip_$safeLevel", maxDim = 360)
            val created = repository.addStoreItemFromGallery(
                category = normalizedCategory,
                name = name.ifBlank { "SVIP $safeLevel Exclusive Item" },
                priceDiamonds = priceDiamonds,
                durationDays = 30,
                durationLabel = "SVIP $safeLevel",
                imageUri = uploaded,
                presetStyle = "SVIP_$safeLevel",
                adminUid = activeUid(),
                adminRole = activeRole()
            )
            emitFeedback("Added ${created.name} to SVIP $safeLevel")
        }
    }

    fun toggleSvipReward(rewardId: String, isEnabled: Boolean) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_SVIP)) return
        repository.toggleSvipReward(rewardId, isEnabled, activeUid(), activeRole())
        emitFeedback(if (isEnabled) "SVIP reward enabled" else "SVIP reward hidden")
    }

    fun deleteSvipReward(rewardId: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_SVIP)) return
        repository.deleteSvipReward(rewardId, activeUid(), activeRole())
        emitFeedback("SVIP item removed")
    }

    fun addManagedBanner(
        title: String,
        slot: BannerSlot,
        imageUri: String
    ) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_BANNERS)) return
        if (imageUri.isBlank()) {
            emitFeedback("Please choose a banner photo from Gallery.")
            return
        }
        val cleanUri = imageUri.trim()
        val needsUpload = cleanUri.startsWith("content://") || cleanUri.startsWith("file://")
        if (!needsUpload) {
            val added = DynamicBannerStorage.addBanner(
                context = getApplication(),
                title = title.ifBlank { slot.label },
                slot = slot,
                sourceUri = cleanUri
            )
            repository.saveManagedBanner(added, activeUid(), activeRole())
            emitFeedback("Published ${added.slot.label} Banner")
            return
        }
        viewModelScope.launch {
            val uploaded = resolveCrossDeviceMediaUri(cleanUri, "banner_${slot.name.lowercase()}", maxDim = 720)
                ?: cleanUri
            val added = DynamicBannerStorage.addBanner(
                context = getApplication(),
                title = title.ifBlank { slot.label },
                slot = slot,
                sourceUri = uploaded
            )
            repository.saveManagedBanner(added, activeUid(), activeRole())
            emitFeedback("Published ${added.slot.label} Banner")
        }
    }

    fun removeManagedBanner(bannerId: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_BANNERS)) return
        DynamicBannerStorage.removeBanner(getApplication(), bannerId)
        repository.removeManagedBanner(bannerId, activeUid(), activeRole())
        emitFeedback("Banner removed")
    }

    fun toggleStoreItemActive(item: StoreItem) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_STORE)) return
        repository.updateStoreItem(item.copy(isActive = !item.isActive), activeUid(), activeRole())
    }

    fun deleteStoreItem(itemId: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_STORE)) return
        repository.deleteStoreItem(itemId, activeUid(), activeRole())
        emitFeedback("Store item removed")
    }

    fun saveGiftItem(gift: VirtualGiftItem) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_GIFTS)) return
        val cleanImage = gift.imageUri.trim()
        val cleanVideo = gift.videoUri.trim()
        val needsImageUpload = cleanImage.startsWith("content://") || cleanImage.startsWith("file://")
        val needsVideoUpload = cleanVideo.startsWith("content://") || cleanVideo.startsWith("file://")
        if (!needsImageUpload && !needsVideoUpload) {
            repository.saveGiftItem(gift, activeUid(), activeRole())
            emitFeedback("Saved gift ${gift.name}")
            return
        }
        viewModelScope.launch {
            val uploadedImage = if (needsImageUpload) {
                resolveCrossDeviceMediaUri(cleanImage, "gift_${gift.giftId}", maxDim = 320) ?: cleanImage
            } else cleanImage
            val uploadedVideo = if (needsVideoUpload) {
                resolveCrossDeviceMediaUri(cleanVideo, "gift_fx_${gift.giftId}", maxDim = 480) ?: cleanVideo
            } else cleanVideo
            repository.saveGiftItem(
                gift.copy(imageUri = uploadedImage, videoUri = uploadedVideo),
                activeUid(),
                activeRole()
            )
            emitFeedback("Saved gift ${gift.name}")
        }
    }

    fun deleteGiftItem(giftId: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_GIFTS)) return
        repository.deleteGiftItem(giftId, activeUid(), activeRole())
        emitFeedback("Gift removed")
    }

    fun saveBadge(badge: BadgeItem) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_BADGES)) return
        repository.saveBadge(badge, activeUid(), activeRole())
        emitFeedback("Synced badge ${badge.title}")
    }

    fun deleteBadge(badgeId: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_BADGES)) return
        repository.deleteBadge(badgeId, activeUid(), activeRole())
        emitFeedback("Badge removed")
    }

    fun saveBanner(banner: BannerItem) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_BANNERS)) return
        repository.saveBanner(banner, activeUid(), activeRole())
        emitFeedback("Published banner ${banner.title}")
    }

    fun saveEvent(event: PlatformEventItem) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_EVENTS)) return
        repository.saveEvent(event, activeUid(), activeRole())
        emitFeedback("Saved event ${event.title}")
    }

    fun createOfficialOrCsRoom(roomTitle: String, hostUid: String, country: String, isCsRoom: Boolean) {
        val perm = if (isCsRoom) AdminPermission.MANAGE_CS_OFFICIAL_ROOMS else AdminPermission.MANAGE_OFFICIAL_ROOMS
        if (!checkPermissionOrEmit(perm)) return
        val id = (if (isCsRoom) "cs_room_" else "official_") + (1000..9999).random()
        repository.createOfficialOrCsRoom(
            VoiceRoomData(
                roomId = id,
                hostUid = hostUid,
                hostName = hostUid,
                roomTitle = roomTitle,
                country = country,
                roomKind = if (isCsRoom) "CS_OFFICIAL_ROOM" else "OFFICIAL_ROOM",
                seatGridCount = 12,
                isLocked = false
            ),
            activeUid(),
            activeRole()
        )
        emitFeedback("Created ${if (isCsRoom) "CS Official" else "Official"} Room")
    }

    fun toggleRoomLock(roomId: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_LIVE_ROOMS) &&
            !checkPermissionOrEmit(AdminPermission.MANAGE_PARTY_ROOMS)) return
        repository.toggleRoomLock(roomId, activeUid(), activeRole())
        emitFeedback("Room lock updated")
    }

    fun terminateRoom(roomId: String, reason: String = "Moderator force close") {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_LIVE_ROOMS)) return
        repository.terminateRoom(roomId, reason, activeUid(), activeRole())
        emitFeedback("Room closed")
    }

    fun updateRoomSeats(roomId: String, newSeats: Int) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_PARTY_ROOMS)) return
        repository.updateRoomSeats(roomId, newSeats, activeUid(), activeRole())
        emitFeedback("Updated seats to $newSeats")
    }

    fun toggleSeatMute(roomId: String, seatNumber: Int) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_PARTY_ROOMS)) return
        repository.toggleRoomSeatMute(roomId, seatNumber, activeUid(), activeRole())
        emitFeedback("Toggled mute on seat #$seatNumber")
    }

    fun updateGameConfig(game: GameConfig, isEnabled: Boolean, rtpPercent: Double, minBet: Long, maxBet: Long) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_GAMES)) return
        repository.updateGameConfig(
            game.copy(isEnabled = isEnabled, houseRtpPercent = rtpPercent, minBet = minBet, maxBet = maxBet),
            activeUid(),
            activeRole()
        )
        emitFeedback("Updated ${game.title}")
    }

    fun saveGameConfig(config: GameConfig) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_GAMES)) return
        repository.updateGameConfig(config, activeUid(), activeRole())
        emitFeedback("Saved ${config.title}")
    }

    fun deleteGameConfig(gameId: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_GAMES)) return
        repository.deleteGameConfig(gameId, activeUid(), activeRole())
        emitFeedback("Game removed")
    }

    fun resolveSupportTicket(ticketId: String, reply: String, status: String) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_SUPPORT)) return
        repository.resolveSupportTicket(ticketId, reply, status, activeUid(), activeRole())
        emitFeedback("Ticket $ticketId updated ($status)")
    }

    fun sendNotification(title: String, body: String, audience: String, country: String) {
        if (!checkPermissionOrEmit(AdminPermission.SEND_NOTIFICATIONS)) return
        repository.sendNotification(
            AdminNotificationItem("NOTIF_${System.currentTimeMillis()}", title, body, audience, country, activeUid()),
            activeUid(),
            activeRole()
        )
        emitFeedback("Notification broadcast queued")
    }

    fun updateAppSettings(settings: AppGlobalSettings) {
        if (!checkPermissionOrEmit(AdminPermission.MANAGE_SETTINGS)) return
        repository.updateAppSettings(settings, activeUid(), activeRole())
        emitFeedback("Global app settings updated")
    }

    // --- GIVEAWAY SYSTEM ACTIONS ---

    fun giveUserBadge(
        targetUserId: String,
        title: String,
        imageUri: String,
        duration: GiveawayDuration
    ) {
        val role = activeRole()
        if (role != AdminRole.OWNER && role != AdminRole.SUPER_ADMIN) {
            emitFeedback("PERMISSION DENIED: Only Owner can send User Badge Giveaways.")
            return
        }
        val res = repository.giveUserBadge(targetUserId, title, imageUri, duration, activeUid(), role)
        emitFeedback(res.fold(
            onSuccess = { "Badge '${it.title}' sent to ID ${it.targetUserId} (${it.durationLabel})" },
            onFailure = { it.message ?: "Failed to send badge giveaway" }
        ))
    }

    fun giveUserFrame(
        targetUserId: String,
        title: String,
        imageUri: String,
        duration: GiveawayDuration,
        accessFrameId: String? = null
    ) {
        val session = _authSession.value
        val role = session.role
        if (!session.isAuthorized || role == null) {
            emitFeedback("Authentication required.")
            return
        }
        val canOwner = role == AdminRole.OWNER
        val canManager = role == AdminRole.MANAGER &&
            session.canGiveFrames &&
            accessFrameId != null &&
            session.grantedAccessFrameIds.contains(accessFrameId)
        if (!canOwner && !canManager) {
            emitFeedback("Access Denied: Frame Giveaway permission is disabled or revoked by Owner.")
            return
        }
        val res = repository.giveUserFrame(
            targetUserId = targetUserId,
            title = title,
            imageUri = imageUri,
            duration = duration,
            accessFrameId = accessFrameId,
            actorUid = session.firebaseUid,
            actorRole = role
        )
        emitFeedback(res.fold(
            onSuccess = { "Frame '${it.title}' equipped for ID ${it.targetUserId} (${it.durationLabel})" },
            onFailure = { it.message ?: "Failed to send frame giveaway" }
        ))
    }

    fun revokeGiveawayGrant(grantId: String) {
        if (activeRole() != AdminRole.OWNER) {
            emitFeedback("PERMISSION DENIED: Only Owner can revoke giveaways.")
            return
        }
        val res = repository.revokeGiveawayGrant(grantId, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Giveaway revoked" },
            onFailure = { it.message ?: "Failed to revoke giveaway" }
        ))
    }

    fun assignStaffBadge(staffUid: String, badgeTitle: String, badgeUri: String) {
        if (activeRole() != AdminRole.OWNER) {
            emitFeedback("PERMISSION DENIED: Only Owner can assign Manager/Staff badges.")
            return
        }
        val res = repository.assignStaffBadge(staffUid, badgeTitle, badgeUri, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Assigned badge '${it.staffBadgeTitle}' to ${it.displayName}" },
            onFailure = { it.message ?: "Failed to assign staff badge" }
        ))
    }

    fun addAccessFrame(title: String, imageUri: String) {
        if (activeRole() != AdminRole.OWNER) {
            emitFeedback("PERMISSION DENIED: Only Owner can upload Access Frames.")
            return
        }
        val res = repository.addAccessFrame(title, imageUri, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = { "Added Access Frame '${it.title}'" },
            onFailure = { it.message ?: "Failed to upload Access Frame" }
        ))
    }

    fun setManagerFrameAccess(managerUid: String, canGiveFrames: Boolean, accessFrameIds: List<String>) {
        if (activeRole() != AdminRole.OWNER) {
            emitFeedback("PERMISSION DENIED: Only Owner can manage Manager frame access.")
            return
        }
        val res = repository.setManagerFrameAccess(managerUid, canGiveFrames, accessFrameIds, activeUid(), activeRole())
        emitFeedback(res.fold(
            onSuccess = {
                if (it.canGiveFrames) "Granted ${it.grantedAccessFrameIds.size} Access Frame(s) to ${it.displayName}"
                else "Revoked Frame Giveaway access for ${it.displayName}"
            },
            onFailure = { it.message ?: "Failed to update Manager access" }
        ))
    }

    private fun emitFeedback(msg: String) {
        viewModelScope.launch { _actionFeedback.emit(msg) }
    }
}
