package com.example.admin.repository

import android.content.Context
import com.example.admin.model.*
import com.example.admin.security.AdminSecurity
import com.example.ui.storage.LiveRoomStorage
import com.example.ui.storage.PlatformBadge
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

interface AdminRepository {
    val systemMetrics: StateFlow<SystemMetrics>
    val staffMembers: StateFlow<List<AdminStaffMember>>
    val users: StateFlow<List<UserProfileData>>
    val storeItems: StateFlow<List<StoreItem>>
    val giftItems: StateFlow<List<VirtualGiftItem>>
    val badges: StateFlow<List<BadgeItem>>
    val vipTiers: StateFlow<List<VipTierRule>>
    val banners: StateFlow<List<BannerItem>>
    val events: StateFlow<List<PlatformEventItem>>
    val agencies: StateFlow<List<AgencyData>>
    val hosts: StateFlow<List<HostRecord>>
    val voiceRooms: StateFlow<List<VoiceRoomData>>
    val diamondSellers: StateFlow<List<SellerAccount>>
    val coinSellers: StateFlow<List<SellerAccount>>
    val sellerTransactions: StateFlow<List<SellerTransaction>>
    val payments: StateFlow<List<PaymentRecord>>
    val salaryPolicy: StateFlow<SalaryPolicyConfig>
    val hostSalaries: StateFlow<List<HostSalaryRecord>>
    val commissionConfig: StateFlow<CommissionConfig>
    val commissionRecords: StateFlow<List<CommissionRecord>>
    val transactionLogs: StateFlow<List<TransactionLog>>
    val gameConfigs: StateFlow<List<GameConfig>>
    val supportTickets: StateFlow<List<SupportTicket>>
    val notifications: StateFlow<List<AdminNotificationItem>>
    val auditLogs: StateFlow<List<AuditLogEntry>>
    val appSettings: StateFlow<AppGlobalSettings>
    val accessFrames: StateFlow<List<AccessFrameItem>>
    val giveawayGrants: StateFlow<List<GiveawayGrantRecord>>

    fun startRealtimeSync()
    fun stopRealtimeSync()
    fun refreshMetrics(countryFilter: String = "ALL")

    // Role & Staff Management
    fun assignStaffRole(
        targetUid: String,
        email: String,
        displayName: String,
        role: AdminRole,
        assignedCountry: String,
        assignedAgencyId: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<AdminStaffMember>
    fun assignStaffWithPowers(
        targetUid: String,
        email: String,
        passwordHash: String,
        displayName: String,
        role: AdminRole,
        assignedCountry: String,
        assignedAgencyId: String,
        customPermissions: Set<AdminPermission>?,
        actorUid: String,
        actorRole: AdminRole,
        staffBadgeTitle: String = "",
        staffBadgeUri: String? = null,
        customCommissionRate: Double = -1.0
    ): Result<AdminStaffMember>
    fun updateStaffPermissions(
        targetUid: String,
        customPermissions: Set<AdminPermission>,
        actorUid: String,
        actorRole: AdminRole
    ): Result<AdminStaffMember>
    fun updateStaffMemberDetails(
        targetUid: String,
        role: AdminRole,
        email: String,
        assignedCountry: String,
        customPermissions: Set<AdminPermission>?,
        staffBadgeTitle: String,
        staffBadgeUri: String?,
        actorUid: String,
        actorRole: AdminRole,
        customCommissionRate: Double? = null
    ): Result<AdminStaffMember>
    fun updateStaffStatus(targetUid: String, newStatus: String, actorUid: String, actorRole: AdminRole): Result<Unit>

    // User Management
    fun findUserByIdOrName(query: String): UserProfileData?
    fun updateUser(updated: UserProfileData, adminUid: String, adminRole: AdminRole)
    fun toggleUserBan(uid: String, reason: String, adminUid: String, adminRole: AdminRole): Boolean
    fun banUserWithDuration(
        targetUid: String,
        durationLabel: String,
        durationMs: Long,
        deviceBanId: String,
        reason: String,
        adminUid: String,
        adminRole: AdminRole
    ): Boolean
    fun unbanUser(uid: String, adminUid: String, adminRole: AdminRole): Boolean
    fun toggleUserRestrict(uid: String, reason: String, adminUid: String, adminRole: AdminRole): Boolean
    fun adjustUserBalances(
        uid: String,
        coinDelta: Long,
        diamondDelta: Long,
        reason: String,
        adminUid: String,
        adminRole: AdminRole
    ): Boolean
    fun ownerSendDiamondsToUser(
        targetUid: String,
        amount: Long,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<SellerTransaction>
    fun updateUserDisplayIdAndGolden(
        targetId: String,
        newDisplayId: String,
        isGoldenId: Boolean,
        actorUid: String,
        actorRole: AdminRole
    ): Result<UserProfileData>
    fun setUserMaxPartySeats(
        targetId: String,
        maxSeats: Int,
        actorUid: String,
        actorRole: AdminRole
    ): Result<UserProfileData>
    fun setUserPanelAccess(
        targetId: String,
        enabled: Boolean,
        actorUid: String,
        actorRole: AdminRole
    ): Result<UserProfileData>

    // Agencies & Hosts
    fun createAgency(agency: AgencyData, adminUid: String, adminRole: AdminRole)
    fun grantAgencyWithLogo(
        targetUid: String,
        agencyName: String,
        logoUri: String?,
        country: String,
        adminUid: String,
        adminRole: AdminRole,
        parentOfficialPNumber: String = ""
    ): AgencyData
    fun updateAgency(agency: AgencyData, adminUid: String, adminRole: AdminRole)
    fun resetAgencyMonthlyTarget(agencyId: String, actorUid: String, actorRole: AdminRole): Result<AgencyData>
    fun executeMonthlyCountryBulkAction(
        countryScope: String,
        resetAgencyTargets: Boolean,
        resetHostRewards: Boolean,
        coinDelta: Long,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String>
    fun addHostToAgency(host: HostRecord, adminUid: String, adminRole: AdminRole)
    fun updateHostStatus(hostUid: String, newStatus: String, newAgencyId: String?, adminUid: String, adminRole: AdminRole)

    // Strictly Separate Sellers & Atomic Transfers
    fun registerSeller(
        sellerUid: String,
        sellerPid: String,
        displayName: String,
        currency: SellerCurrency,
        country: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<SellerAccount>
    fun allocateSellerStock(
        sellerUid: String,
        currency: SellerCurrency,
        amount: Long,
        requestId: String,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<SellerTransaction>
    fun transferFromSellerToUser(
        sellerUid: String,
        targetUserUid: String,
        currency: SellerCurrency,
        amount: Long,
        requestId: String,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<SellerTransaction>
    fun reversePaymentRecord(paymentId: String, reason: String, actorUid: String, actorRole: AdminRole): Result<PaymentRecord>

    // Salaries & Commissions
    fun calculateHostSalaryTaka(
        streamType: String,
        diamondsEarned: Long,
        qualifiedDays: Int,
        totalHours: Double,
        policy: SalaryPolicyConfig = salaryPolicy.value
    ): Int
    fun updateSalaryPolicy(config: SalaryPolicyConfig, actorUid: String, actorRole: AdminRole): Result<Unit>
    fun settleHostSalary(hostUid: String, periodKey: String, actorUid: String, actorRole: AdminRole): Result<HostSalaryRecord>
    fun updateCommissionConfig(config: CommissionConfig, actorUid: String, actorRole: AdminRole): Result<Unit>
    fun settleCommission(
        periodKey: String,
        country: String,
        agencyId: String,
        recipientUid: String,
        recipientRole: String,
        baseDiamonds: Long,
        rate: Double,
        actorUid: String,
        actorRole: AdminRole,
        enforceThirtyLakhRule: Boolean = false
    ): Result<CommissionRecord>

    // Catalog, Badges, Banners, Events
    fun addStoreItem(item: StoreItem, adminUid: String, adminRole: AdminRole)
    fun addStoreItemFromGallery(
        category: String,
        name: String,
        priceDiamonds: Long,
        durationDays: Int,
        durationLabel: String,
        imageUri: String?,
        presetStyle: String,
        adminUid: String,
        adminRole: AdminRole
    ): com.example.ui.storage.StoreItem
    fun updateStoreItem(item: StoreItem, adminUid: String, adminRole: AdminRole)
    fun deleteStoreItem(itemId: String, adminUid: String, adminRole: AdminRole)
    fun toggleSvipReward(rewardId: String, isEnabled: Boolean, adminUid: String, adminRole: AdminRole)
    fun deleteSvipReward(rewardId: String, adminUid: String, adminRole: AdminRole)
    fun saveGiftItem(gift: VirtualGiftItem, adminUid: String, adminRole: AdminRole)
    fun deleteGiftItem(giftId: String, adminUid: String, adminRole: AdminRole)
    fun saveBadge(badge: BadgeItem, adminUid: String, adminRole: AdminRole)
    fun deleteBadge(badgeId: String, adminUid: String, adminRole: AdminRole)
    fun saveBanner(banner: BannerItem, adminUid: String, adminRole: AdminRole)
    fun saveManagedBanner(entry: com.example.ui.storage.ManagedBannerEntry, adminUid: String, adminRole: AdminRole)
    fun removeManagedBanner(bannerId: String, adminUid: String, adminRole: AdminRole)
    fun saveEvent(event: PlatformEventItem, adminUid: String, adminRole: AdminRole)

    // Rooms & Games
    fun createOfficialOrCsRoom(room: VoiceRoomData, adminUid: String, adminRole: AdminRole)
    fun toggleRoomLock(roomId: String, adminUid: String, adminRole: AdminRole)
    fun terminateRoom(roomId: String, reason: String, adminUid: String, adminRole: AdminRole)
    fun updateRoomSeats(roomId: String, newSeatCount: Int, adminUid: String, adminRole: AdminRole)
    fun toggleRoomSeatMute(roomId: String, seatNumber: Int, adminUid: String, adminRole: AdminRole)
    fun updateGameConfig(config: GameConfig, adminUid: String, adminRole: AdminRole)
    fun deleteGameConfig(gameId: String, adminUid: String, adminRole: AdminRole)

    // Support, Notifications, Settings, Audit
    fun resolveSupportTicket(ticketId: String, reply: String, status: String, adminUid: String, adminRole: AdminRole)
    fun sendNotification(notif: AdminNotificationItem, adminUid: String, adminRole: AdminRole)
    fun updateAppSettings(settings: AppGlobalSettings, adminUid: String, adminRole: AdminRole)
    fun appendAuditLog(entry: AuditLogEntry)

    // Giveaway System (Badges, Frames, Staff Badges & Manager Access Frames)
    fun giveUserBadge(
        targetUserId: String,
        title: String,
        imageUri: String,
        duration: GiveawayDuration,
        actorUid: String,
        actorRole: AdminRole
    ): Result<GiveawayGrantRecord>
    fun giveUserFrame(
        targetUserId: String,
        title: String,
        imageUri: String,
        duration: GiveawayDuration,
        accessFrameId: String? = null,
        actorUid: String,
        actorRole: AdminRole
    ): Result<GiveawayGrantRecord>
    fun revokeGiveawayGrant(grantId: String, actorUid: String, actorRole: AdminRole): Result<Unit>
    fun assignStaffBadge(
        staffUid: String,
        badgeTitle: String,
        badgeUri: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<AdminStaffMember>
    fun addAccessFrame(
        title: String,
        imageUri: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<AccessFrameItem>
    fun setManagerFrameAccess(
        managerUid: String,
        canGiveFrames: Boolean,
        accessFrameIds: List<String>,
        actorUid: String,
        actorRole: AdminRole
    ): Result<AdminStaffMember>
}

class AdminRepositoryImpl internal constructor(
    private val context: Context,
    private val db: FirebaseFirestore?
) : AdminRepository {

    private val sync = AdminRepositorySync(context, db)
    private val processedRequestIds = mutableSetOf<String>()
    private val settledSalaryKeys = mutableSetOf<String>()
    private val settledCommissionKeys = mutableSetOf<String>()

    private val _staffMembers = MutableStateFlow(
        com.example.admin.auth.AdminAuthService.loadLocalStaffMembers(context)
    )
    override val staffMembers: StateFlow<List<AdminStaffMember>> = _staffMembers.asStateFlow()

    private val _users = MutableStateFlow(sync.collectLocalUsersSnapshot())
    override val users: StateFlow<List<UserProfileData>> = _users.asStateFlow()

    private val _storeItems = MutableStateFlow(sync.collectLocalStoreItems())
    override val storeItems: StateFlow<List<StoreItem>> = _storeItems.asStateFlow()

    private val _giftItems = MutableStateFlow(com.example.ui.storage.DynamicGiftStorage.getGifts(context))
    override val giftItems: StateFlow<List<VirtualGiftItem>> = _giftItems.asStateFlow()

    private val _badges = MutableStateFlow(
        UserProfileStorage.availablePlatformBadges.map {
            BadgeItem(it.id, it.title, it.category, it.description, it.glowColorHex, true)
        }
    )
    override val badges: StateFlow<List<BadgeItem>> = _badges.asStateFlow()

    private val _vipTiers = MutableStateFlow(
        listOf(
            VipTierRule("VIP", 1, 100_000L, "VIP Crest", "Entry Bubble + Priority Chat"),
            VipTierRule("BIP", 5, 500_000L, "BIP Sapphire Wings", "Custom Entry Car + Exclusive Frame"),
            VipTierRule("BAP", 10, 2_000_000L, "BAP Imperial Dragon", "Global Broadcast + Crown Aura")
        )
    )
    override val vipTiers: StateFlow<List<VipTierRule>> = _vipTiers.asStateFlow()

    private val _banners = MutableStateFlow<List<BannerItem>>(emptyList())
    override val banners: StateFlow<List<BannerItem>> = _banners.asStateFlow()

    private val _events = MutableStateFlow<List<PlatformEventItem>>(emptyList())
    override val events: StateFlow<List<PlatformEventItem>> = _events.asStateFlow()

    private val _agencies = MutableStateFlow(sync.collectLocalAgenciesSnapshot())
    override val agencies: StateFlow<List<AgencyData>> = _agencies.asStateFlow()

    private val _hosts = MutableStateFlow<List<HostRecord>>(emptyList())
    override val hosts: StateFlow<List<HostRecord>> = _hosts.asStateFlow()

    private val _voiceRooms = MutableStateFlow(sync.collectLocalRoomsSnapshot())
    override val voiceRooms: StateFlow<List<VoiceRoomData>> = _voiceRooms.asStateFlow()

    private val _diamondSellers = MutableStateFlow(loadLocalSellers(SellerCurrency.DIAMOND))
    override val diamondSellers: StateFlow<List<SellerAccount>> = _diamondSellers.asStateFlow()

    private val _coinSellers = MutableStateFlow(loadLocalSellers(SellerCurrency.COIN))
    override val coinSellers: StateFlow<List<SellerAccount>> = _coinSellers.asStateFlow()

    private val _sellerTransactions = MutableStateFlow<List<SellerTransaction>>(emptyList())
    override val sellerTransactions: StateFlow<List<SellerTransaction>> = _sellerTransactions.asStateFlow()

    private val _payments = MutableStateFlow<List<PaymentRecord>>(emptyList())
    override val payments: StateFlow<List<PaymentRecord>> = _payments.asStateFlow()

    private val _salaryPolicy = MutableStateFlow(SalaryPolicyConfig())
    override val salaryPolicy: StateFlow<SalaryPolicyConfig> = _salaryPolicy.asStateFlow()

    private val _hostSalaries = MutableStateFlow<List<HostSalaryRecord>>(emptyList())
    override val hostSalaries: StateFlow<List<HostSalaryRecord>> = _hostSalaries.asStateFlow()

    private val _commissionConfig = MutableStateFlow(CommissionConfig())
    override val commissionConfig: StateFlow<CommissionConfig> = _commissionConfig.asStateFlow()

    private val _commissionRecords = MutableStateFlow<List<CommissionRecord>>(emptyList())
    override val commissionRecords: StateFlow<List<CommissionRecord>> = _commissionRecords.asStateFlow()

    private val _transactionLogs = MutableStateFlow<List<TransactionLog>>(emptyList())
    override val transactionLogs: StateFlow<List<TransactionLog>> = _transactionLogs.asStateFlow()

    private val _gameConfigs = MutableStateFlow(com.example.ui.storage.DynamicGameStorage.getGames(context))
    override val gameConfigs: StateFlow<List<GameConfig>> = _gameConfigs.asStateFlow()

    private val _supportTickets = MutableStateFlow<List<SupportTicket>>(emptyList())
    override val supportTickets: StateFlow<List<SupportTicket>> = _supportTickets.asStateFlow()

    private val _notifications = MutableStateFlow<List<AdminNotificationItem>>(emptyList())
    override val notifications: StateFlow<List<AdminNotificationItem>> = _notifications.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AuditLogEntry>>(emptyList())
    override val auditLogs: StateFlow<List<AuditLogEntry>> = _auditLogs.asStateFlow()

    private val _appSettings = MutableStateFlow(AppGlobalSettings())
    override val appSettings: StateFlow<AppGlobalSettings> = _appSettings.asStateFlow()

    private val _accessFrames = MutableStateFlow(com.example.ui.storage.GiveawayStorage.getAccessFrames(context))
    override val accessFrames: StateFlow<List<AccessFrameItem>> = _accessFrames.asStateFlow()

    private val _giveawayGrants = MutableStateFlow(com.example.ui.storage.GiveawayStorage.getGiveawayGrants(context))
    override val giveawayGrants: StateFlow<List<GiveawayGrantRecord>> = _giveawayGrants.asStateFlow()

    private val _systemMetrics = MutableStateFlow(computeRealMetrics("ALL"))
    override val systemMetrics: StateFlow<SystemMetrics> = _systemMetrics.asStateFlow()

    override fun startRealtimeSync() {
        sync.startListeners(
            onUsers = { _users.value = it; _systemMetrics.value = computeRealMetrics() },
            onStaff = { _staffMembers.value = it; _systemMetrics.value = computeRealMetrics() },
            onAgencies = { _agencies.value = it; _systemMetrics.value = computeRealMetrics() },
            onDiamondSellers = { remote ->
                val merged = (remote + loadLocalSellers(SellerCurrency.DIAMOND)).distinctBy { it.sellerUid }
                _diamondSellers.value = merged
                saveLocalSellers(SellerCurrency.DIAMOND, merged)
                _systemMetrics.value = computeRealMetrics()
            },
            onCoinSellers = { remote ->
                val merged = (remote + loadLocalSellers(SellerCurrency.COIN)).distinctBy { it.sellerUid }
                _coinSellers.value = merged
                saveLocalSellers(SellerCurrency.COIN, merged)
                _systemMetrics.value = computeRealMetrics()
            },
            onDiamondTxns = { mergeSellerTxns(it) },
            onCoinTxns = { mergeSellerTxns(it) },
            onPayments = { _payments.value = it; _systemMetrics.value = computeRealMetrics() },
            onTickets = { _supportTickets.value = it },
            onAuditLogs = { _auditLogs.value = it },
            onSyncError = { /* logged cleanly by AdminFirestoreHelper */ },
            onStoreItems = { _storeItems.value = it },
            onGiftItems = { _giftItems.value = it },
            onBadges = { _badges.value = it },
            onBanners = { _banners.value = it },
            onEvents = { _events.value = it },
            onGiveawayGrants = { _giveawayGrants.value = it },
            onAccessFrames = { _accessFrames.value = it },
            onGameConfigs = { _gameConfigs.value = it }
        )
    }

    override fun stopRealtimeSync() {
        sync.stopListeners()
    }

    private fun mergeSellerTxns(incoming: List<SellerTransaction>) {
        val merged = (incoming + _sellerTransactions.value)
            .distinctBy { it.transactionId }
            .sortedByDescending { it.timestamp }
        _sellerTransactions.value = merged
        _systemMetrics.value = computeRealMetrics()
    }

    override fun refreshMetrics(countryFilter: String) {
        _users.value = (_users.value + sync.collectLocalUsersSnapshot()).distinctBy { it.uid }
        _agencies.value = (_agencies.value + sync.collectLocalAgenciesSnapshot()).distinctBy { it.agencyId }
        _voiceRooms.value = (_voiceRooms.value + sync.collectLocalRoomsSnapshot()).distinctBy { it.roomId }
        _systemMetrics.value = computeRealMetrics(countryFilter)
    }

    private fun computeRealMetrics(countryFilter: String = _systemMetrics.value.activeCountryFilter): SystemMetrics {
        val scopedUsers = _users.value.filter { countryFilter == "ALL" || countryFilter == "GLOBAL" || it.country.equals(countryFilter, true) }
        val scopedAgencies = _agencies.value.filter { countryFilter == "ALL" || countryFilter == "GLOBAL" || it.country.equals(countryFilter, true) }
        val scopedHosts = _hosts.value.filter { countryFilter == "ALL" || countryFilter == "GLOBAL" || it.country.equals(countryFilter, true) }
        val scopedRooms = _voiceRooms.value.filter { countryFilter == "ALL" || countryFilter == "GLOBAL" || it.country.equals(countryFilter, true) }
        val scopedDSellers = _diamondSellers.value.filter { countryFilter == "ALL" || countryFilter == "GLOBAL" || it.country.equals(countryFilter, true) }
        val scopedCSellers = _coinSellers.value.filter { countryFilter == "ALL" || countryFilter == "GLOBAL" || it.country.equals(countryFilter, true) }

        val dayAgo = System.currentTimeMillis() - 86_400_000L
        val online = scopedUsers.count { it.isOnline }.toLong()
        val totalU = scopedUsers.size.toLong()
        return SystemMetrics(
            totalUsers = totalU,
            onlineUsers = online,
            offlineUsers = (totalU - online).coerceAtLeast(0L),
            newUsersToday = scopedUsers.count { it.registrationDateMs >= dayAgo }.toLong(),
            totalAgencies = scopedAgencies.size,
            totalHosts = scopedHosts.size,
            activeLiveStreams = scopedRooms.count { it.roomKind == "LIVE_VIDEO" },
            activeVoiceRooms = scopedRooms.count { it.roomKind != "LIVE_VIDEO" },
            diamondSupply = scopedUsers.sumOf { it.diamondBalance } + scopedDSellers.sumOf { it.remainingBalance },
            coinSupply = scopedUsers.sumOf { it.coinBalance } + scopedCSellers.sumOf { it.remainingBalance },
            sellerBalancesTotal = scopedDSellers.sumOf { it.remainingBalance } + scopedCSellers.sumOf { it.remainingBalance },
            totalTransactions = (_transactionLogs.value.size + _sellerTransactions.value.size).toLong(),
            activeStaffCount = _staffMembers.value.count { it.status == "ACTIVE" },
            dailyRevenue = _payments.value.filter { it.status == "SUCCESSFUL" && it.timestamp >= dayAgo }.sumOf { it.amount },
            serverHealthStatus = if (db != null) "CONNECTED (Firestore Named DB)" else "LOCAL STORAGE MODE",
            activeCountryFilter = countryFilter
        )
    }

    override fun assignStaffRole(
        targetUid: String,
        email: String,
        displayName: String,
        role: AdminRole,
        assignedCountry: String,
        assignedAgencyId: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<AdminStaffMember> {
        return assignStaffWithPowers(
            targetUid = targetUid,
            email = email,
            passwordHash = "",
            displayName = displayName,
            role = role,
            assignedCountry = assignedCountry,
            assignedAgencyId = assignedAgencyId,
            customPermissions = null,
            actorUid = actorUid,
            actorRole = actorRole
        )
    }

    override fun assignStaffWithPowers(
        targetUid: String,
        email: String,
        passwordHash: String,
        displayName: String,
        role: AdminRole,
        assignedCountry: String,
        assignedAgencyId: String,
        customPermissions: Set<AdminPermission>?,
        actorUid: String,
        actorRole: AdminRole,
        staffBadgeTitle: String,
        staffBadgeUri: String?,
        customCommissionRate: Double
    ): Result<AdminStaffMember> {
        if (!AdminSecurity.canModifyTargetStaff(actorUid, actorRole, targetUid, role)) {
            return Result.failure(SecurityException("Privilege escalation blocked: ${actorRole.displayName} cannot assign ${role.displayName}."))
        }
        val cleanUid = targetUid.trim()
        if (cleanUid.isBlank()) return Result.failure(IllegalArgumentException("User ID is required."))

        val existing = _staffMembers.value.firstOrNull { it.uid == cleanUid }
        val finalHash = if (passwordHash.isNotBlank()) passwordHash else existing?.passwordHash.orEmpty()
        val persistedBadgeUri = if (!staffBadgeUri.isNullOrBlank()) {
            com.example.ui.storage.GiveawayStorage.persistImageUri(
                context,
                staffBadgeUri,
                "staff_badge_$cleanUid"
            )
        } else {
            existing?.staffBadgeUri
        }
        val finalBadgeTitle = when {
            staffBadgeTitle.isNotBlank() -> staffBadgeTitle.trim()
            !staffBadgeUri.isNullOrBlank() ->
                com.example.ui.storage.PresetOwnerBadges.findByUriOrId(staffBadgeUri)?.title
                    ?: "Official ${role.displayName}"
            else -> existing?.staffBadgeTitle.orEmpty()
        }
        val assignedPNumber = existing?.pNumber?.takeIf { it.isNotBlank() }
            ?: com.example.admin.auth.AdminAuthService.allocateNextPNumber(context, _staffMembers.value)
        val effectiveCustomRate = if (customCommissionRate >= 0.0) customCommissionRate
            else (existing?.customCommissionRate ?: -1.0)
        val now = System.currentTimeMillis()
        val member = AdminStaffMember(
            uid = cleanUid,
            email = email.trim().lowercase(),
            userPid = cleanUid,
            displayName = displayName.ifBlank { cleanUid },
            role = role,
            assignedCountry = assignedCountry.ifBlank { "Bangladesh" },
            assignedAgencyId = assignedAgencyId.trim(),
            status = "ACTIVE",
            assignedByUid = actorUid,
            updatedAtMs = now,
            customPermissions = customPermissions,
            passwordHash = finalHash,
            staffBadgeTitle = finalBadgeTitle,
            staffBadgeUri = persistedBadgeUri,
            canGiveFrames = existing?.canGiveFrames ?: false,
            grantedAccessFrameIds = existing?.grantedAccessFrameIds ?: emptyList(),
            pNumber = assignedPNumber,
            customCommissionRate = effectiveCustomRate
        )
        _staffMembers.value = (_staffMembers.value.filterNot { it.uid == cleanUid }) + member
        com.example.admin.auth.AdminAuthService.updateLocalStaffRecord(context, member)
        com.example.firebase.FirebaseServiceBridge.writeAdminStaffToRtdb(context, member)
        val resolvedTargetUid = UserProfileStorage.resolveUidByAnyId(context, cleanUid)
        UserProfileStorage.setPanelAuthorized(context, resolvedTargetUid, true)
        _users.value = _users.value.map { u ->
            if (u.uid == resolvedTargetUid || u.uid == cleanUid) u.copy(isPanelAuthorized = true) else u
        }

        val payload = mutableMapOf<String, Any?>(
            "adminUid" to cleanUid,
            "email" to member.email,
            "userPid" to member.userPid,
            "displayName" to member.displayName,
            "role" to member.role.name,
            "assignedCountry" to member.assignedCountry,
            "assignedAgencyId" to member.assignedAgencyId,
            "status" to member.status,
            "assignedByUid" to actorUid,
            "updatedAt" to now,
            "passwordHash" to member.passwordHash,
            "staffBadgeTitle" to member.staffBadgeTitle,
            "staffBadgeUri" to (member.staffBadgeUri ?: ""),
            "canGiveFrames" to member.canGiveFrames,
            "grantedAccessFrameIds" to member.grantedAccessFrameIds,
            "pNumber" to member.pNumber,
            "customCommissionRate" to member.customCommissionRate
        )
        if (customPermissions != null) {
            payload["customPermissions"] = customPermissions.map { it.name }
        }
        sync.writeDoc("admin_staff", cleanUid, payload)
        logAction(actorRole, actorUid, "ASSIGN_ROLE", cleanUid, "Assigned ${role.name} [$assignedPNumber] (${member.assignedCountry})")
        _systemMetrics.value = computeRealMetrics()
        return Result.success(member)
    }

    override fun updateStaffPermissions(
        targetUid: String,
        customPermissions: Set<AdminPermission>,
        actorUid: String,
        actorRole: AdminRole
    ): Result<AdminStaffMember> {
        val target = _staffMembers.value.firstOrNull { it.uid == targetUid }
            ?: return Result.failure(IllegalArgumentException("Staff member not found."))
        if (!AdminSecurity.canModifyTargetStaff(actorUid, actorRole, targetUid, target.role)) {
            return Result.failure(SecurityException("Cannot modify permissions for ${target.role.displayName}."))
        }
        val now = System.currentTimeMillis()
        val updated = target.copy(customPermissions = customPermissions, updatedAtMs = now)
        _staffMembers.value = _staffMembers.value.map { if (it.uid == targetUid) updated else it }
        com.example.admin.auth.AdminAuthService.updateLocalStaffRecord(context, updated)
        sync.writeDoc(
            "admin_staff",
            targetUid,
            mapOf("customPermissions" to customPermissions.map { it.name }, "updatedAt" to now)
        )
        logAction(actorRole, actorUid, "EDIT_STAFF_POWERS", targetUid, "Updated ${customPermissions.size} permissions")
        return Result.success(updated)
    }

    override fun updateStaffMemberDetails(
        targetUid: String,
        role: AdminRole,
        email: String,
        assignedCountry: String,
        customPermissions: Set<AdminPermission>?,
        staffBadgeTitle: String,
        staffBadgeUri: String?,
        actorUid: String,
        actorRole: AdminRole,
        customCommissionRate: Double?
    ): Result<AdminStaffMember> {
        val target = _staffMembers.value.firstOrNull { it.uid == targetUid || it.userPid == targetUid }
            ?: return Result.failure(IllegalArgumentException("Staff member not found."))
        if (!AdminSecurity.canModifyTargetStaff(actorUid, actorRole, target.uid, role)) {
            return Result.failure(SecurityException("Cannot modify portal for ${role.displayName}."))
        }
        val now = System.currentTimeMillis()
        val finalBadgeUri = if (staffBadgeUri.isNullOrBlank()) {
            null
        } else {
            com.example.ui.storage.GiveawayStorage.persistImageUri(
                context,
                staffBadgeUri,
                "staff_badge_${target.uid}"
            )
        }
        val finalBadgeTitle = when {
            staffBadgeTitle.isNotBlank() -> staffBadgeTitle.trim()
            !finalBadgeUri.isNullOrBlank() ->
                com.example.ui.storage.PresetOwnerBadges.findByUriOrId(finalBadgeUri)?.title
                    ?: "Official ${role.displayName}"
            else -> ""
        }
        val cleanEmail = email.trim().lowercase().ifBlank { target.email }
        val cleanCountry = assignedCountry.trim().ifBlank { target.assignedCountry }
        val ensuredPNumber = target.pNumber.takeIf { it.isNotBlank() }
            ?: com.example.admin.auth.AdminAuthService.allocateNextPNumber(context, _staffMembers.value)
        val updatedRate = customCommissionRate ?: target.customCommissionRate
        val updated = target.copy(
            role = role,
            email = cleanEmail,
            assignedCountry = cleanCountry,
            customPermissions = customPermissions,
            staffBadgeTitle = finalBadgeTitle,
            staffBadgeUri = finalBadgeUri,
            pNumber = ensuredPNumber,
            customCommissionRate = updatedRate,
            updatedAtMs = now
        )
        _staffMembers.value = _staffMembers.value.map { if (it.uid == target.uid) updated else it }
        com.example.admin.auth.AdminAuthService.updateLocalStaffRecord(context, updated)
        com.example.firebase.FirebaseServiceBridge.writeAdminStaffToRtdb(context, updated)
        val payload = mutableMapOf<String, Any?>(
            "role" to updated.role.name,
            "email" to updated.email,
            "assignedCountry" to updated.assignedCountry,
            "staffBadgeTitle" to updated.staffBadgeTitle,
            "staffBadgeUri" to (updated.staffBadgeUri ?: ""),
            "pNumber" to updated.pNumber,
            "customCommissionRate" to updated.customCommissionRate,
            "updatedAt" to now
        )
        if (customPermissions != null) {
            payload["customPermissions"] = customPermissions.map { it.name }
        }
        sync.writeDoc("admin_staff", target.uid, payload)
        logAction(
            actorRole,
            actorUid,
            "EDIT_STAFF_PORTAL",
            target.uid,
            "Role=${role.name}, P=$ensuredPNumber, Badge=${updated.staffBadgeTitle.ifBlank { "None" }}"
        )
        return Result.success(updated)
    }

    override fun updateStaffStatus(targetUid: String, newStatus: String, actorUid: String, actorRole: AdminRole): Result<Unit> {
        val target = _staffMembers.value.firstOrNull { it.uid == targetUid }
            ?: return Result.failure(IllegalArgumentException("Staff member not found."))
        if (!AdminSecurity.canModifyTargetStaff(actorUid, actorRole, targetUid, target.role)) {
            return Result.failure(SecurityException("Cannot modify staff member with role ${target.role.displayName}."))
        }
        val now = System.currentTimeMillis()
        val updated = target.copy(status = newStatus, updatedAtMs = now)
        _staffMembers.value = _staffMembers.value.map {
            if (it.uid == targetUid) updated else it
        }
        com.example.admin.auth.AdminAuthService.updateLocalStaffRecord(context, updated)
        val resolvedStaffUid = UserProfileStorage.resolveUidByAnyId(context, targetUid)
        val panelActive = newStatus.equals("ACTIVE", ignoreCase = true)
        UserProfileStorage.setPanelAuthorized(context, resolvedStaffUid, panelActive)
        _users.value = _users.value.map { u ->
            if (u.uid == resolvedStaffUid || u.uid == targetUid) u.copy(isPanelAuthorized = panelActive) else u
        }
        sync.writeDoc("admin_staff", targetUid, mapOf("status" to newStatus, "updatedAt" to now))
        logAction(actorRole, actorUid, "UPDATE_STAFF_STATUS", targetUid, "Status changed to $newStatus")
        _systemMetrics.value = computeRealMetrics()
        return Result.success(Unit)
    }

    override fun findUserByIdOrName(query: String): UserProfileData? {
        val q = query.trim()
        if (q.isBlank()) return null
        val resolvedUid = UserProfileStorage.resolveUidByAnyId(context, q)
        fun search(list: List<UserProfileData>): UserProfileData? =
            list.firstOrNull { it.uid.equals(q, ignoreCase = true) }
                ?: list.firstOrNull { it.uid.equals(resolvedUid, ignoreCase = true) }
                ?: list.firstOrNull { it.pid.equals(q, ignoreCase = true) }
                ?: list.firstOrNull { it.username.equals(q, ignoreCase = true) }

        search(_users.value)?.let { return it }

        val localSnapshot = sync.collectLocalUsersSnapshot()
        if (localSnapshot.isNotEmpty()) {
            val merged = (_users.value + localSnapshot).distinctBy { it.uid }
            _users.value = merged
            return search(merged)
        }
        return null
    }

    override fun updateUser(updated: UserProfileData, adminUid: String, adminRole: AdminRole) {
        _users.value = _users.value.map { if (it.uid == updated.uid) updated else it }
        sync.writeDoc(
            "users",
            updated.uid,
            mapOf(
                "userLevel" to updated.level,
                "vipLevel" to updated.vipLevel,
                "svipLevel" to updated.svipLevel,
                "country" to updated.country,
                "displayUserId" to updated.pid,
                "pid" to updated.pid,
                "isGoldenId" to updated.isGoldenId,
                "maxPartySeats" to updated.maxPartySeats
            )
        )
        logAction(adminRole, adminUid, "UPDATE_USER", updated.uid, "Updated level=${updated.level}, vip=${updated.vipLevel}")
        _systemMetrics.value = computeRealMetrics()
    }

    override fun updateUserDisplayIdAndGolden(
        targetId: String,
        newDisplayId: String,
        isGoldenId: Boolean,
        actorUid: String,
        actorRole: AdminRole
    ): Result<UserProfileData> {
        val rawTarget = targetId.trim()
        if (rawTarget.isBlank()) {
            return Result.failure(IllegalArgumentException("Target User ID is required."))
        }
        val matched = findUserByIdOrName(rawTarget)
        val resolvedUid = (matched?.uid ?: UserProfileStorage.resolveUidByAnyId(context, rawTarget)).trim()
        if (resolvedUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Valid User ID is required."))
        }
        val cleanDisplayId = newDisplayId.trim().ifBlank { resolvedUid }
        UserProfileStorage.setDisplayUserId(context, resolvedUid, cleanDisplayId)
        UserProfileStorage.setGoldenId(context, resolvedUid, isGoldenId)
        val effectivePid = UserProfileStorage.getDisplayUserId(context, resolvedUid)

        val baseProfile = matched ?: _users.value.firstOrNull { it.uid == resolvedUid } ?: run {
            val local = UserProfileStorage.getProfileForUser(context, resolvedUid)
            UserProfileData(
                uid = resolvedUid,
                pid = effectivePid,
                displayName = local.username,
                username = local.username.lowercase().replace(" ", "_"),
                email = local.authId.ifBlank { "$resolvedUid@priyalive.app" },
                country = local.country.ifBlank { "Bangladesh" },
                countryFlag = local.countryFlag.ifBlank { "🇧🇩" },
                avatarUri = local.profileImageUri,
                level = local.userLevel,
                vipLevel = local.vipLevel,
                svipLevel = local.vipLevel,
                coinBalance = local.coinBalance,
                diamondBalance = local.diamondBalance,
                beansBalance = local.beansBalance,
                agencyId = local.agencyId.ifBlank { null }
            )
        }

        val updated = baseProfile.copy(
            pid = effectivePid,
            isGoldenId = isGoldenId
        )
        _users.value = (_users.value.filterNot { it.uid == resolvedUid } + updated)
            .sortedByDescending { it.isOnline }
        sync.writeDoc(
            "users",
            resolvedUid,
            mapOf(
                "displayUserId" to effectivePid,
                "pid" to effectivePid,
                "isGoldenId" to isGoldenId
            )
        )
        logAction(
            actorRole,
            actorUid,
            "UPDATE_USER_ID_GOLDEN",
            resolvedUid,
            "DisplayID=$effectivePid, GoldenID=$isGoldenId"
        )
        return Result.success(updated)
    }

    override fun setUserMaxPartySeats(
        targetId: String,
        maxSeats: Int,
        actorUid: String,
        actorRole: AdminRole
    ): Result<UserProfileData> {
        val rawTarget = targetId.trim()
        if (rawTarget.isBlank()) {
            return Result.failure(IllegalArgumentException("Target User ID is required."))
        }
        val matched = findUserByIdOrName(rawTarget)
        val resolvedUid = (matched?.uid ?: UserProfileStorage.resolveUidByAnyId(context, rawTarget)).trim()
        if (resolvedUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Valid User ID is required."))
        }
        val normalizedSeats = if (maxSeats >= 32) 32 else 16
        UserProfileStorage.setMaxPartySeats(context, resolvedUid, normalizedSeats)

        val userRoomId = "party_room_$resolvedUid"
        val currentRoomSeatCount = UserRoomStorage.getRoomSeatCount(context, userRoomId, 16)
        if (normalizedSeats >= 32) {
            UserRoomStorage.updateSeatCount(context, userRoomId, 32)
            _voiceRooms.value = _voiceRooms.value.map {
                if (it.roomId == userRoomId) it.copy(seatGridCount = 32) else it
            }
        } else if (currentRoomSeatCount > 16) {
            UserRoomStorage.updateSeatCount(context, userRoomId, 16)
            _voiceRooms.value = _voiceRooms.value.map {
                if (it.roomId == userRoomId) it.copy(seatGridCount = 16) else it
            }
        }

        val effectivePid = UserProfileStorage.getDisplayUserId(context, resolvedUid)
        val baseProfile = matched ?: _users.value.firstOrNull { it.uid == resolvedUid } ?: run {
            val local = UserProfileStorage.getProfileForUser(context, resolvedUid)
            UserProfileData(
                uid = resolvedUid,
                pid = effectivePid,
                displayName = local.username,
                username = local.username.lowercase().replace(" ", "_"),
                email = local.authId.ifBlank { "$resolvedUid@priyalive.app" },
                country = local.country.ifBlank { "Bangladesh" },
                countryFlag = local.countryFlag.ifBlank { "🇧🇩" },
                avatarUri = local.profileImageUri,
                level = local.userLevel,
                vipLevel = local.vipLevel,
                svipLevel = local.vipLevel,
                coinBalance = local.coinBalance,
                diamondBalance = local.diamondBalance,
                beansBalance = local.beansBalance,
                agencyId = local.agencyId.ifBlank { null },
                isGoldenId = local.isGoldenId
            )
        }
        val updated = baseProfile.copy(maxPartySeats = normalizedSeats)
        _users.value = (_users.value.filterNot { it.uid == resolvedUid } + updated)
            .sortedByDescending { it.isOnline }
        sync.writeDoc(
            "users",
            resolvedUid,
            mapOf("maxPartySeats" to normalizedSeats)
        )
        logAction(
            actorRole,
            actorUid,
            "SET_MAX_PARTY_SEATS",
            resolvedUid,
            "MaxPartySeats=$normalizedSeats"
        )
        return Result.success(updated)
    }

    override fun setUserPanelAccess(
        targetId: String,
        enabled: Boolean,
        actorUid: String,
        actorRole: AdminRole
    ): Result<UserProfileData> {
        val canManagePanelAccess = actorRole == AdminRole.OWNER ||
            AdminSecurity.getPermissionsForRole(actorRole).contains(AdminPermission.MANAGE_STAFF)
        if (!canManagePanelAccess) {
            return Result.failure(SecurityException("Only the Owner or Staff Managers can grant or revoke Panel Access."))
        }
        val rawTarget = targetId.trim()
        if (rawTarget.isBlank()) {
            return Result.failure(IllegalArgumentException("Target User ID is required."))
        }
        val matched = findUserByIdOrName(rawTarget)
        val resolvedUid = (matched?.uid ?: UserProfileStorage.resolveUidByAnyId(context, rawTarget)).trim()
        if (resolvedUid.isBlank()) {
            return Result.failure(IllegalArgumentException("Valid User ID is required."))
        }
        UserProfileStorage.setPanelAuthorized(context, resolvedUid, enabled)

        val effectivePid = UserProfileStorage.getDisplayUserId(context, resolvedUid)
        val baseProfile = matched ?: _users.value.firstOrNull { it.uid == resolvedUid } ?: run {
            val local = UserProfileStorage.getProfileForUser(context, resolvedUid)
            UserProfileData(
                uid = resolvedUid,
                pid = effectivePid,
                displayName = local.username,
                username = local.username.lowercase().replace(" ", "_"),
                email = local.authId.ifBlank { "$resolvedUid@priyalive.app" },
                country = local.country.ifBlank { "Bangladesh" },
                countryFlag = local.countryFlag.ifBlank { "🇧🇩" },
                avatarUri = local.profileImageUri,
                level = local.userLevel,
                vipLevel = local.vipLevel,
                svipLevel = local.vipLevel,
                coinBalance = local.coinBalance,
                diamondBalance = local.diamondBalance,
                beansBalance = local.beansBalance,
                agencyId = local.agencyId.ifBlank { null },
                isGoldenId = local.isGoldenId,
                maxPartySeats = local.maxPartySeats
            )
        }
        val updated = baseProfile.copy(isPanelAuthorized = enabled)
        _users.value = (_users.value.filterNot { it.uid == resolvedUid } + updated)
            .sortedByDescending { it.isOnline }
        sync.writeDoc(
            "users",
            resolvedUid,
            mapOf("isPanelAuthorized" to enabled)
        )
        logAction(
            actorRole,
            actorUid,
            "SET_PANEL_ACCESS",
            resolvedUid,
            "PanelAccess=${if (enabled) "ENABLED" else "DISABLED"}"
        )
        return Result.success(updated)
    }

    override fun toggleUserBan(uid: String, reason: String, adminUid: String, adminRole: AdminRole): Boolean {
        val existing = _users.value.firstOrNull { it.uid == uid } ?: return false
        val newBanState = !existing.isBanned
        return if (newBanState) {
            banUserWithDuration(uid, "Permanent", -1L, "", reason, adminUid, adminRole)
        } else {
            unbanUser(uid, adminUid, adminRole)
        }
    }

    override fun banUserWithDuration(
        targetUid: String,
        durationLabel: String,
        durationMs: Long,
        deviceBanId: String,
        reason: String,
        adminUid: String,
        adminRole: AdminRole
    ): Boolean {
        val uid = targetUid.trim()
        if (uid.isBlank() && deviceBanId.isBlank()) return false
        val now = System.currentTimeMillis()
        val expiresAt = if (durationMs > 0L) now + durationMs else -1L
        val effectiveUid = uid.ifBlank { "DEV_${deviceBanId.trim()}" }
        UserProfileStorage.setUserBanDetails(
            context = context,
            targetUserId = effectiveUid,
            isBanned = true,
            durationLabel = durationLabel,
            expiresAtMs = expiresAt,
            deviceBanId = deviceBanId.trim(),
            reason = reason.ifBlank { durationLabel }
        )
        val existing = _users.value.firstOrNull { it.uid == effectiveUid || it.pid == effectiveUid }
        if (existing != null) {
            _users.value = _users.value.map {
                if (it.uid == existing.uid) {
                    it.copy(
                        isBanned = true,
                        banReason = "$durationLabel${if (reason.isNotBlank()) " • $reason" else ""}",
                        deviceId = deviceBanId.trim(),
                        banDurationLabel = durationLabel,
                        banExpiresAtMs = expiresAt
                    )
                } else it
            }
        }
        sync.writeDoc(
            "users",
            effectiveUid,
            mapOf(
                "isBanned" to true,
                "banReason" to reason.ifBlank { durationLabel },
                "banDurationLabel" to durationLabel,
                "banExpiresAtMs" to expiresAt,
                "deviceId" to deviceBanId.trim()
            )
        )
        logAction(adminRole, adminUid, "BAN_USER", effectiveUid, "$durationLabel Device=$deviceBanId $reason")
        return true
    }

    override fun unbanUser(uid: String, adminUid: String, adminRole: AdminRole): Boolean {
        val clean = uid.trim()
        if (clean.isBlank()) return false
        UserProfileStorage.setUserBanDetails(context, clean, false, "", -1L, "", "")
        _users.value = _users.value.map {
            if (it.uid == clean || it.pid == clean) {
                it.copy(isBanned = false, banReason = "", banDurationLabel = "", banExpiresAtMs = -1L)
            } else it
        }
        sync.writeDoc("users", clean, mapOf("isBanned" to false, "banReason" to "", "banDurationLabel" to "", "banExpiresAtMs" to -1L))
        logAction(adminRole, adminUid, "UNBAN_USER", clean, "Unbanned")
        return true
    }

    override fun toggleUserRestrict(uid: String, reason: String, adminUid: String, adminRole: AdminRole): Boolean {
        val existing = _users.value.firstOrNull { it.uid == uid } ?: return false
        val next = !existing.isRestricted
        _users.value = _users.value.map { if (it.uid == uid) it.copy(isRestricted = next) else it }
        sync.writeDoc("users", uid, mapOf("isRestricted" to next))
        logAction(adminRole, adminUid, if (next) "RESTRICT_USER" else "UNRESTRICT_USER", uid, "Reason: $reason")
        return true
    }

    override fun adjustUserBalances(
        uid: String,
        coinDelta: Long,
        diamondDelta: Long,
        reason: String,
        adminUid: String,
        adminRole: AdminRole
    ): Boolean {
        if (adminRole != AdminRole.OWNER && adminRole != AdminRole.SUPER_ADMIN) {
            return false
        }
        val resolvedTarget = findUserByIdOrName(uid)
        val targetUid = (resolvedTarget?.uid ?: UserProfileStorage.resolveUidByAnyId(context, uid)).ifBlank { uid.trim() }
        if (targetUid.isBlank()) return false
        val currentStored = UserProfileStorage.getProfileForUser(context, targetUid)
        if (resolvedTarget == null && currentStored.username.isBlank() && currentStored.authId.isBlank()) {
            return false
        }
        val baseCoins = resolvedTarget?.coinBalance ?: currentStored.coinBalance
        val baseDiamonds = resolvedTarget?.diamondBalance ?: currentStored.diamondBalance
        val nextCoins = baseCoins + coinDelta
        val nextDiamonds = baseDiamonds + diamondDelta
        if (nextCoins < 0L || nextDiamonds < 0L) {
            return false
        }
        if (diamondDelta != 0L) UserProfileStorage.addDiamonds(context, diamondDelta, targetUid)
        if (coinDelta != 0L) UserProfileStorage.addCoins(context, coinDelta, targetUid)
        val positiveRecharge = diamondDelta.coerceAtLeast(0L) + coinDelta.coerceAtLeast(0L)
        if (positiveRecharge > 0L) {
            UserProfileStorage.recordVerifiedRecharge(context, positiveRecharge, targetUid, creditCoins = false)
        }
        val refreshedProfile = UserProfileStorage.getProfileForUser(context, targetUid)
        if (resolvedTarget != null) {
            _users.value = _users.value.map {
                if (it.uid == targetUid) {
                    it.copy(
                        coinBalance = nextCoins,
                        diamondBalance = nextDiamonds,
                        vipLevel = refreshedProfile.vipLevel,
                        svipLevel = refreshedProfile.vipLevel
                    )
                } else it
            }
        } else {
            _users.value = _users.value + UserProfileData(
                uid = targetUid,
                pid = refreshedProfile.displayUserId.ifBlank { targetUid },
                displayName = refreshedProfile.username.ifBlank { "User_$targetUid" },
                username = refreshedProfile.username.ifBlank { "user_$targetUid" },
                email = refreshedProfile.authId.ifBlank { "$targetUid@priyalive.app" },
                coinBalance = nextCoins,
                diamondBalance = nextDiamonds,
                vipLevel = refreshedProfile.vipLevel,
                svipLevel = refreshedProfile.vipLevel
            )
        }
        sync.writeDoc(
            "users",
            targetUid,
            mapOf(
                "coins" to nextCoins,
                "diamonds" to nextDiamonds,
                "totalRecharge" to refreshedProfile.totalRecharge,
                "vipLevel" to refreshedProfile.vipLevel,
                "svipLevel" to refreshedProfile.vipLevel,
                "vipBadge" to refreshedProfile.vipBadge,
                "isVipEnabled" to refreshedProfile.isVipEnabled,
                "equippedFrameId" to (refreshedProfile.equippedFrameId ?: "NONE")
            )
        )
        val now = System.currentTimeMillis()
        if (coinDelta != 0L || diamondDelta != 0L) {
            val adjAmt = (kotlin.math.abs(diamondDelta) + kotlin.math.abs(coinDelta)).coerceAtLeast(1L)
            val logId = "TXN_${now}_${targetUid.take(4)}"
            _transactionLogs.value = listOf(
                TransactionLog(logId, targetUid, adjAmt, WalletTransactionTypes.OWNER_ADJUSTMENT, now)
            ) + _transactionLogs.value
            val adjTxn = SellerTransaction(
                transactionId = logId,
                requestId = logId,
                sellerUid = adminUid,
                sellerName = adminRole.displayName,
                receiverUid = targetUid,
                receiverPid = refreshedProfile.displayUserId.ifBlank { targetUid },
                receiverName = refreshedProfile.username.ifBlank { "User_$targetUid" },
                currency = if (diamondDelta != 0L) SellerCurrency.DIAMOND else SellerCurrency.COIN,
                amount = adjAmt,
                type = WalletTransactionTypes.OWNER_ADJUSTMENT,
                reason = reason.ifBlank { "Owner balance adjustment" },
                timestamp = now
            )
            sync.writeDoc(
                if (diamondDelta != 0L) "diamond_transactions" else "coin_transactions",
                logId,
                txnToMap(adjTxn)
            )
            sync.writeDoc("wallet_idempotency", logId, mapOf("requestId" to logId, "txnId" to logId, "createdAt" to now))
        }
        logAction(adminRole, adminUid, "MANUAL_BALANCE_ADJUST", targetUid, "coinDelta=$coinDelta diamondDelta=$diamondDelta reason=$reason")
        _systemMetrics.value = computeRealMetrics()
        return true
    }

    override fun ownerSendDiamondsToUser(
        targetUid: String,
        amount: Long,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<SellerTransaction> {
        if (actorRole != AdminRole.OWNER && actorRole != AdminRole.SUPER_ADMIN) {
            return Result.failure(SecurityException("Only Owner/Super Admin can send direct diamonds."))
        }
        val cleanInput = targetUid.trim()
        if (cleanInput.isBlank()) return Result.failure(IllegalArgumentException("User ID is required."))
        if (amount <= 0L) return Result.failure(IllegalArgumentException("Diamond amount must be greater than 0."))

        val matched = findUserByIdOrName(cleanInput)
        val resolvedUid = (matched?.uid ?: UserProfileStorage.resolveUidByAnyId(context, cleanInput)).ifBlank { cleanInput }

        UserProfileStorage.addDiamonds(context, amount, resolvedUid)
        UserProfileStorage.recordVerifiedRecharge(context, amount, resolvedUid, creditCoins = false)
        val updatedProfile = UserProfileStorage.getProfileForUser(context, resolvedUid)
        val newBalance = updatedProfile.diamondBalance.coerceAtLeast(0L)

        if (matched != null) {
            _users.value = _users.value.map {
                if (it.uid == matched.uid) {
                    it.copy(
                        diamondBalance = newBalance,
                        vipLevel = updatedProfile.vipLevel,
                        svipLevel = updatedProfile.vipLevel
                    )
                } else it
            }
        } else {
            _users.value = _users.value + UserProfileData(
                uid = resolvedUid,
                pid = updatedProfile.displayUserId.ifBlank { resolvedUid },
                displayName = updatedProfile.username.ifBlank { "User_$resolvedUid" },
                username = updatedProfile.username.ifBlank { "user_$resolvedUid" },
                email = updatedProfile.authId.ifBlank { "$resolvedUid@priyalive.app" },
                diamondBalance = newBalance,
                vipLevel = updatedProfile.vipLevel,
                svipLevel = updatedProfile.vipLevel
            )
        }
        val txnId = "OWN_DIA_${UUID.randomUUID().toString().take(8).uppercase()}"
        val txn = SellerTransaction(
            transactionId = txnId,
            requestId = txnId,
            sellerUid = actorUid,
            sellerName = if (actorRole == AdminRole.OWNER) "Owner Direct" else actorRole.displayName,
            receiverUid = resolvedUid,
            receiverPid = matched?.pid ?: updatedProfile.displayUserId.ifBlank { cleanInput },
            receiverName = matched?.displayName ?: updatedProfile.username.ifBlank { "User_$resolvedUid" },
            currency = SellerCurrency.DIAMOND,
            amount = amount,
            type = WalletTransactionTypes.OWNER_ADJUSTMENT,
            reason = reason.ifBlank { "Official Diamond Credit" }
        )
        _sellerTransactions.value = listOf(txn) + _sellerTransactions.value
        sync.writeDoc(
            "users",
            resolvedUid,
            mapOf(
                "diamonds" to newBalance,
                "totalRecharge" to updatedProfile.totalRecharge,
                "vipLevel" to updatedProfile.vipLevel,
                "svipLevel" to updatedProfile.vipLevel,
                "vipBadge" to updatedProfile.vipBadge,
                "isVipEnabled" to updatedProfile.isVipEnabled,
                "equippedFrameId" to (updatedProfile.equippedFrameId ?: "NONE")
            )
        )
        sync.writeDoc("diamond_transactions", txnId, txnToMap(txn))
        sync.writeDoc("wallet_idempotency", txnId, mapOf("requestId" to txnId, "txnId" to txnId, "createdAt" to txn.timestamp))
        logAction(actorRole, actorUid, "OWNER_SEND_DIAMONDS", resolvedUid, "Sent $amount Diamonds (SVIP ${updatedProfile.vipLevel})")
        _systemMetrics.value = computeRealMetrics()
        return Result.success(txn)
    }

    private fun enrichAgencyParent(agency: AgencyData): AgencyData {
        val normP = normalizePNumber(agency.parentOfficialPNumber)
        val parentStaff = if (normP.isNotBlank()) {
            _staffMembers.value.firstOrNull { normalizePNumber(it.pNumber) == normP }
        } else null
        return agency.copy(
            parentOfficialPNumber = normP,
            parentOfficialUid = agency.parentOfficialUid.ifBlank { parentStaff?.uid.orEmpty() }
        )
    }

    override fun createAgency(agency: AgencyData, adminUid: String, adminRole: AdminRole) {
        val normalized = enrichAgencyParent(agency)
        _agencies.value = listOf(normalized) + _agencies.value.filterNot { it.agencyId == normalized.agencyId }
        com.example.ui.storage.SocialAgencyStorage.createOrUpdateAgency(
            context = context,
            agencyId = normalized.agencyId,
            agencyName = normalized.agencyName,
            ownerUid = normalized.ownerUid,
            ownerPid = normalized.ownerUid,
            ownerName = normalized.ownerName.ifBlank { normalized.ownerUid },
            country = normalized.country,
            countryFlag = when {
                normalized.country.equals("India", true) -> "🇮🇳"
                normalized.country.equals("Pakistan", true) -> "🇵🇰"
                normalized.country.equals("Nepal", true) -> "🇳🇵"
                normalized.country.equals("Saudi Arabia", true) -> "🇸🇦"
                normalized.country.equals("UAE", true) -> "🇦🇪"
                else -> "🇧🇩"
            },
            logoUrl = normalized.logoUrl,
            parentOfficialPNumber = normalized.parentOfficialPNumber.ifBlank { null },
            monthlyTargetDiamonds = normalized.monthlyTargetDiamonds,
            monthlyTargetBeans = normalized.monthlyTargetBeans,
            commissionRate = normalized.commissionRate,
            status = normalized.status
        )
        sync.writeDoc(
            "agencies",
            normalized.agencyId,
            mapOf(
                "agencyId" to normalized.agencyId,
                "agencyName" to normalized.agencyName,
                "ownerUid" to normalized.ownerUid,
                "ownerName" to normalized.ownerName,
                "country" to normalized.country,
                "commissionRate" to normalized.commissionRate,
                "status" to normalized.status,
                "hostCount" to normalized.hostCount,
                "parentOfficialPNumber" to normalized.parentOfficialPNumber,
                "parentOfficialUid" to normalized.parentOfficialUid,
                "monthlyTargetDiamonds" to normalized.monthlyTargetDiamonds,
                "monthlyTargetBeans" to normalized.monthlyTargetBeans,
                "totalDiamondsEarned" to normalized.totalDiamondsEarned,
                "logoUrl" to (normalized.logoUrl ?: "")
            )
        )
        logAction(
            adminRole,
            adminUid,
            "CREATE_AGENCY",
            normalized.agencyId,
            "Created ${normalized.agencyName} (${normalized.country}) Parent=${normalized.parentOfficialPNumber}"
        )
        _systemMetrics.value = computeRealMetrics()
    }

    override fun grantAgencyWithLogo(
        targetUid: String,
        agencyName: String,
        logoUri: String?,
        country: String,
        adminUid: String,
        adminRole: AdminRole,
        parentOfficialPNumber: String
    ): AgencyData {
        val cleanUid = targetUid.trim()
        val cleanName = agencyName.trim()
        val normP = normalizePNumber(parentOfficialPNumber)
        UserProfileStorage.grantAgencyPortalForUser(
            context = context,
            targetUserId = cleanUid,
            agencyName = cleanName,
            logoUri = logoUri,
            country = country,
            parentOfficialPNumber = normP
        )
        val persistedLogo = UserProfileStorage.getProfileForUser(context, cleanUid).agencyLogoUri ?: logoUri
        val parentStaff = if (normP.isNotBlank()) {
            _staffMembers.value.firstOrNull { normalizePNumber(it.pNumber) == normP }
        } else null
        val ag = AgencyData(
            agencyId = cleanUid,
            agencyName = cleanName,
            ownerUid = cleanUid,
            ownerName = findUserByIdOrName(cleanUid)?.displayName ?: cleanUid,
            country = country.ifBlank { "Bangladesh" },
            commissionRate = 0.18,
            status = "ACTIVE",
            hostCount = 0,
            parentOfficialPNumber = normP,
            parentOfficialUid = parentStaff?.uid.orEmpty(),
            logoUrl = persistedLogo
        )
        createAgency(ag, adminUid, adminRole)
        sync.writeDoc(
            "users",
            cleanUid,
            mapOf(
                "hasAgencyPermission" to true,
                "isAgencyOwner" to true,
                "isAgencyJoined" to true,
                "agencyStatus" to "active",
                "agencyId" to cleanUid,
                "agencyName" to cleanName,
                "agencyLogoUri" to (persistedLogo ?: "")
            )
        )
        return ag
    }

    override fun updateAgency(agency: AgencyData, adminUid: String, adminRole: AdminRole) {
        val normalized = enrichAgencyParent(agency)
        _agencies.value = _agencies.value.map { if (it.agencyId == normalized.agencyId) normalized else it }
        com.example.ui.storage.SocialAgencyStorage.createOrUpdateAgency(
            context = context,
            agencyId = normalized.agencyId,
            agencyName = normalized.agencyName,
            ownerUid = normalized.ownerUid,
            ownerPid = normalized.ownerUid,
            ownerName = normalized.ownerName.ifBlank { normalized.ownerUid },
            country = normalized.country,
            countryFlag = when {
                normalized.country.equals("India", true) -> "🇮🇳"
                normalized.country.equals("Pakistan", true) -> "🇵🇰"
                normalized.country.equals("Nepal", true) -> "🇳🇵"
                normalized.country.equals("Saudi Arabia", true) -> "🇸🇦"
                normalized.country.equals("UAE", true) -> "🇦🇪"
                else -> "🇧🇩"
            },
            logoUrl = normalized.logoUrl,
            parentOfficialPNumber = normalized.parentOfficialPNumber,
            monthlyTargetDiamonds = normalized.monthlyTargetDiamonds,
            monthlyTargetBeans = normalized.monthlyTargetBeans,
            commissionRate = normalized.commissionRate,
            status = normalized.status
        )
        sync.writeDoc(
            "agencies",
            normalized.agencyId,
            mapOf(
                "agencyName" to normalized.agencyName,
                "ownerUid" to normalized.ownerUid,
                "country" to normalized.country,
                "commissionRate" to normalized.commissionRate,
                "status" to normalized.status,
                "parentOfficialPNumber" to normalized.parentOfficialPNumber,
                "parentOfficialUid" to normalized.parentOfficialUid,
                "monthlyTargetDiamonds" to normalized.monthlyTargetDiamonds,
                "monthlyTargetBeans" to normalized.monthlyTargetBeans,
                "totalDiamondsEarned" to normalized.totalDiamondsEarned,
                "logoUrl" to (normalized.logoUrl ?: "")
            )
        )
        logAction(adminRole, adminUid, "UPDATE_AGENCY", normalized.agencyId, "Status=${normalized.status}, Name=${normalized.agencyName}, P=${normalized.parentOfficialPNumber}")
        _systemMetrics.value = computeRealMetrics()
    }

    override fun resetAgencyMonthlyTarget(agencyId: String, actorUid: String, actorRole: AdminRole): Result<AgencyData> {
        if (actorRole != AdminRole.OWNER) {
            return Result.failure(SecurityException("Only the Platform Owner can reset monthly agency targets."))
        }
        val cleanId = agencyId.trim()
        val existing = _agencies.value.firstOrNull { it.agencyId == cleanId }
            ?: return Result.failure(IllegalArgumentException("Agency $cleanId not found."))
        val updated = existing.copy(
            monthlyTargetDiamonds = 0L,
            monthlyTargetBeans = 0L,
            totalDiamondsEarned = 0L
        )
        _agencies.value = _agencies.value.map { if (it.agencyId == cleanId) updated else it }
        com.example.ui.storage.SocialAgencyStorage.resetAgencyTarget(context, cleanId)
        sync.writeDoc(
            "agencies",
            cleanId,
            mapOf(
                "monthlyTargetDiamonds" to 0L,
                "monthlyTargetBeans" to 0L,
                "totalDiamondsEarned" to 0L
            )
        )
        logAction(actorRole, actorUid, "RESET_AGENCY_TARGET", cleanId, "Monthly target reset to 0 for ${existing.agencyName}")
        _systemMetrics.value = computeRealMetrics()
        return Result.success(updated)
    }

    override fun executeMonthlyCountryBulkAction(
        countryScope: String,
        resetAgencyTargets: Boolean,
        resetHostRewards: Boolean,
        coinDelta: Long,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<String> {
        if (actorRole != AdminRole.OWNER) {
            return Result.failure(SecurityException("Only the Platform Owner can run Monthly Reset & Country Bulk Actions."))
        }
        val cleanScope = countryScope.trim().ifBlank { "ALL" }
        val isAll = cleanScope.equals("ALL", ignoreCase = true) || cleanScope.equals("GLOBAL", ignoreCase = true)
        var agenciesReset = 0
        if (resetAgencyTargets) {
            agenciesReset = com.example.ui.storage.SocialAgencyStorage.resetAllMonthlyAgencyTargets(context, cleanScope)
            val nextList = _agencies.value.map { ag ->
                if (isAll || ag.country.equals(cleanScope, ignoreCase = true)) {
                    sync.writeDoc(
                        "agencies",
                        ag.agencyId,
                        mapOf(
                            "monthlyTargetDiamonds" to 0L,
                            "monthlyTargetBeans" to 0L,
                            "totalDiamondsEarned" to 0L
                        )
                    )
                    ag.copy(monthlyTargetDiamonds = 0L, monthlyTargetBeans = 0L, totalDiamondsEarned = 0L)
                } else ag
            }
            _agencies.value = nextList
        }
        if (resetHostRewards) {
            val currentMonth = com.example.ui.storage.LiveRecordStorage.currentDhakaMonthKey()
            com.example.ui.storage.LiveRecordStorage.resetAllMonthlyHostRewardsForMonth(context, currentMonth)
            _hosts.value = _hosts.value.map { h ->
                if (isAll || h.country.equals(cleanScope, ignoreCase = true)) {
                    h.copy(qualifiedDays = 0, monthlyHours = 0.0, beansEarned = 0L, diamondsEarned = 0L)
                } else h
            }
        }
        var usersAdjusted = 0
        if (coinDelta != 0L) {
            val scopedUsers = _users.value.filter { isAll || it.country.equals(cleanScope, ignoreCase = true) }
            scopedUsers.forEach { u ->
                val ok = adjustUserBalances(
                    uid = u.uid,
                    coinDelta = coinDelta,
                    diamondDelta = 0L,
                    reason = reason.ifBlank { "Monthly country coin action ($cleanScope)" },
                    adminUid = actorUid,
                    adminRole = actorRole
                )
                if (ok) usersAdjusted++
            }
        }
        val summary = buildString {
            append("Country [$cleanScope]: ")
            if (resetAgencyTargets) append("$agenciesReset agency targets reset; ")
            if (resetHostRewards) append("host monthly rewards reset; ")
            if (coinDelta != 0L) append("coin ${if (coinDelta > 0) "+$coinDelta" else "$coinDelta"} applied to $usersAdjusted users")
        }.trim().removeSuffix(";")
        logAction(actorRole, actorUid, "MONTHLY_COUNTRY_ACTION", cleanScope, summary)
        _systemMetrics.value = computeRealMetrics()
        return Result.success(summary)
    }

    override fun addHostToAgency(host: HostRecord, adminUid: String, adminRole: AdminRole) {
        _hosts.value = listOf(host) + _hosts.value.filterNot { it.hostUid == host.hostUid }
        sync.writeDoc(
            "hosts",
            host.hostUid,
            mapOf(
                "hostUid" to host.hostUid,
                "hostPid" to host.hostPid,
                "hostName" to host.hostName,
                "agencyId" to host.agencyId,
                "agencyName" to host.agencyName,
                "country" to host.country,
                "liveType" to host.liveType,
                "status" to host.status
            )
        )
        logAction(adminRole, adminUid, "ADD_HOST", host.hostUid, "Added to ${host.agencyId}")
        _systemMetrics.value = computeRealMetrics()
    }

    override fun updateHostStatus(hostUid: String, newStatus: String, newAgencyId: String?, adminUid: String, adminRole: AdminRole) {
        _hosts.value = _hosts.value.map { h ->
            if (h.hostUid == hostUid) {
                h.copy(status = newStatus, agencyId = newAgencyId ?: h.agencyId)
            } else h
        }
        sync.writeDoc("hosts", hostUid, mapOf("status" to newStatus, "agencyId" to (newAgencyId ?: "")))
        logAction(adminRole, adminUid, "UPDATE_HOST", hostUid, "status=$newStatus agency=${newAgencyId ?: "unchanged"}")
    }

    override fun registerSeller(
        sellerUid: String,
        sellerPid: String,
        displayName: String,
        currency: SellerCurrency,
        country: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<SellerAccount> {
        if (actorRole != AdminRole.OWNER && actorRole != AdminRole.SUPER_ADMIN) {
            return Result.failure(SecurityException("Only Owner/Super Admin can register sellers."))
        }
        val account = SellerAccount(
            sellerUid = sellerUid.trim(),
            sellerPid = sellerPid.ifBlank { sellerUid.trim() },
            displayName = displayName.ifBlank { sellerUid.trim() },
            currency = currency,
            country = country.ifBlank { "Bangladesh" },
            status = "ACTIVE"
        )
        if (currency == SellerCurrency.DIAMOND) {
            _diamondSellers.value = (_diamondSellers.value.filterNot { it.sellerUid == account.sellerUid }) + account
            saveLocalSellers(SellerCurrency.DIAMOND, _diamondSellers.value)
            sync.writeDoc("diamond_sellers", account.sellerUid, sellerToMap(account))
        } else {
            _coinSellers.value = (_coinSellers.value.filterNot { it.sellerUid == account.sellerUid }) + account
            saveLocalSellers(SellerCurrency.COIN, _coinSellers.value)
            sync.writeDoc("coin_sellers", account.sellerUid, sellerToMap(account))
        }
        logAction(actorRole, actorUid, "REGISTER_${currency.name}_SELLER", account.sellerUid, "Country=${account.country}")
        return Result.success(account)
    }

    override fun allocateSellerStock(
        sellerUid: String,
        currency: SellerCurrency,
        amount: Long,
        requestId: String,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<SellerTransaction> {
        if (amount <= 0L) return Result.failure(IllegalArgumentException("Amount must be positive."))
        if (!processedRequestIds.add("ALLOC_${currency.name}_$requestId")) {
            return Result.failure(IllegalStateException("Duplicate allocation requestId blocked."))
        }
        if (actorRole != AdminRole.OWNER) {
            return Result.failure(SecurityException("Only Owner can mint/allocate seller stock."))
        }

        val listFlow = if (currency == SellerCurrency.DIAMOND) _diamondSellers else _coinSellers
        val seller = listFlow.value.firstOrNull { it.sellerUid == sellerUid }
            ?: return Result.failure(IllegalArgumentException("${currency.name} Seller $sellerUid not found."))
        val updatedSeller = seller.copy(
            receivedTotal = seller.receivedTotal + amount,
            remainingBalance = seller.remainingBalance + amount,
            updatedAtMs = System.currentTimeMillis()
        )
        listFlow.value = listFlow.value.map { if (it.sellerUid == sellerUid) updatedSeller else it }
        saveLocalSellers(currency, listFlow.value)

        val txnId = "STX_${currency.name}_${UUID.randomUUID().toString().take(8).uppercase()}"
        val txn = SellerTransaction(
            transactionId = txnId,
            requestId = requestId,
            sellerUid = sellerUid,
            sellerName = seller.displayName,
            receiverUid = sellerUid,
            receiverPid = seller.sellerPid,
            receiverName = seller.displayName,
            currency = currency,
            amount = amount,
            type = WalletTransactionTypes.OWNER_ALLOCATION,
            reason = reason.ifBlank { "Owner stock allocation" }
        )
        _sellerTransactions.value = listOf(txn) + _sellerTransactions.value

        val collection = if (currency == SellerCurrency.DIAMOND) "diamond_sellers" else "coin_sellers"
        val txnCol = if (currency == SellerCurrency.DIAMOND) "diamond_transactions" else "coin_transactions"
        sync.writeDoc(collection, sellerUid, sellerToMap(updatedSeller))
        sync.writeDoc(txnCol, txnId, txnToMap(txn))
        sync.writeDoc("wallet_idempotency", requestId, mapOf("requestId" to requestId, "txnId" to txnId, "createdAt" to txn.timestamp))
        val pay = PaymentRecord("PAY_$txnId", sellerUid, seller.displayName, amount.toDouble(), currency.name, "Owner Allocation", "SUCCESSFUL", reason)
        _payments.value = listOf(pay) + _payments.value
        sync.writeDoc("payments", pay.paymentId, mapOf(
            "paymentId" to pay.paymentId, "targetUid" to pay.targetUid, "targetName" to pay.targetName,
            "amount" to pay.amount, "currency" to pay.currency, "method" to pay.method,
            "status" to pay.status, "reason" to pay.reason, "timestamp" to pay.timestamp
        ))

        logAction(actorRole, actorUid, "ALLOCATE_${currency.name}_STOCK", sellerUid, "Allocated +$amount ($reason)")
        _systemMetrics.value = computeRealMetrics()
        return Result.success(txn)
    }

    override fun transferFromSellerToUser(
        sellerUid: String,
        targetUserUid: String,
        currency: SellerCurrency,
        amount: Long,
        requestId: String,
        reason: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<SellerTransaction> {
        if (amount <= 0L) return Result.failure(IllegalArgumentException("Transfer amount must be positive."))
        if (!processedRequestIds.add("XFER_${currency.name}_$requestId")) {
            return Result.failure(IllegalStateException("Duplicate transfer request prevented."))
        }
        // Strict currency separation: Coin Seller cannot send Diamonds, Diamond Seller cannot send Coins
        if (actorRole == AdminRole.DIAMOND_SELLER && currency != SellerCurrency.DIAMOND) {
            return Result.failure(SecurityException("Diamond Seller can only transfer Diamonds."))
        }
        if (actorRole == AdminRole.COIN_SELLER && currency != SellerCurrency.COIN) {
            return Result.failure(SecurityException("Coin Seller can only transfer Coins."))
        }

        val listFlow = if (currency == SellerCurrency.DIAMOND) _diamondSellers else _coinSellers
        val seller = listFlow.value.firstOrNull { it.sellerUid == sellerUid }
            ?: return Result.failure(IllegalArgumentException("${currency.name} Seller account not found."))
        if (seller.status != "ACTIVE") {
            return Result.failure(IllegalStateException("Seller account is ${seller.status}."))
        }
        if (seller.remainingBalance < amount) {
            return Result.failure(IllegalStateException("Insufficient ${currency.name} balance (${seller.remainingBalance} available)."))
        }

        val targetUser = findUserByIdOrName(targetUserUid)
            ?: return Result.failure(IllegalArgumentException("Verified recipient User ID '$targetUserUid' not found."))

        val updatedSeller = seller.copy(
            remainingBalance = seller.remainingBalance - amount,
            distributedTotal = seller.distributedTotal + amount,
            updatedAtMs = System.currentTimeMillis()
        )
        listFlow.value = listFlow.value.map { if (it.sellerUid == sellerUid) updatedSeller else it }
        saveLocalSellers(currency, listFlow.value)

        if (currency == SellerCurrency.DIAMOND) {
            UserProfileStorage.addDiamonds(context, amount, targetUser.uid)
        } else {
            UserProfileStorage.addCoins(context, amount, targetUser.uid)
        }
        UserProfileStorage.recordVerifiedRecharge(context, amount, targetUser.uid, creditCoins = false)
        val updatedProfile = UserProfileStorage.getProfileForUser(context, targetUser.uid)

        val updatedUser = if (currency == SellerCurrency.DIAMOND) {
            targetUser.copy(
                diamondBalance = updatedProfile.diamondBalance,
                vipLevel = updatedProfile.vipLevel,
                svipLevel = updatedProfile.vipLevel
            )
        } else {
            targetUser.copy(
                coinBalance = updatedProfile.coinBalance,
                vipLevel = updatedProfile.vipLevel,
                svipLevel = updatedProfile.vipLevel
            )
        }
        _users.value = _users.value.map { if (it.uid == targetUser.uid) updatedUser else it }

        val txnId = "XFER_${currency.name}_${UUID.randomUUID().toString().take(8).uppercase()}"
        val txn = SellerTransaction(
            transactionId = txnId,
            requestId = requestId,
            sellerUid = sellerUid,
            sellerName = seller.displayName,
            receiverUid = targetUser.uid,
            receiverPid = targetUser.pid,
            receiverName = targetUser.displayName,
            currency = currency,
            amount = amount,
            type = WalletTransactionTypes.SELLER_DISTRIBUTION,
            reason = reason.ifBlank { "Seller transfer" }
        )
        _sellerTransactions.value = listOf(txn) + _sellerTransactions.value

        executeAtomicSellerFirestoreTransaction(updatedSeller, updatedUser, updatedProfile, txn, currency)
        logAction(actorRole, actorUid, "SELLER_SEND_${currency.name}", targetUser.uid, "$amount from ${seller.displayName} (SVIP ${updatedProfile.vipLevel})")
        _systemMetrics.value = computeRealMetrics()
        return Result.success(txn)
    }

    private fun executeAtomicSellerFirestoreTransaction(
        updatedSeller: SellerAccount,
        updatedUser: UserProfileData,
        updatedProfile: com.example.ui.storage.UserFullProfile,
        txn: SellerTransaction,
        currency: SellerCurrency
    ) {
        val sellerCol = if (currency == SellerCurrency.DIAMOND) "diamond_sellers" else "coin_sellers"
        val txnCol = if (currency == SellerCurrency.DIAMOND) "diamond_transactions" else "coin_transactions"
        val fieldKey = if (currency == SellerCurrency.DIAMOND) "diamonds" else "coins"

        com.example.firebase.FirebaseServiceBridge.executeAtomicWalletTransactionInRtdb(
            context = context,
            sellerNode = sellerCol,
            sellerUid = updatedSeller.sellerUid,
            targetUserUid = updatedUser.uid,
            targetCurrencyField = fieldKey,
            amount = txn.amount,
            requestId = txn.requestId,
            txnCollection = txnCol,
            txnId = txn.transactionId,
            txnRecord = txnToMap(txn)
        ) { ok, err ->
            if (!ok && err != null) {
                android.util.Log.w("AdminRepository", "RTDB atomic wallet notice: $err")
            }
        }
        com.example.firebase.FirebaseServiceBridge.syncUserProfileToRtdb(
            context = context,
            profile = updatedProfile,
            firebaseUid = AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
        )
        val firestore = db ?: return

        val sellerRef = firestore.collection(sellerCol).document(updatedSeller.sellerUid)
        val userRef = firestore.collection("users").document(updatedUser.uid)
        val txnRef = firestore.collection(txnCol).document(txn.transactionId)

        val userUpdateMap = mapOf(
            fieldKey to if (currency == SellerCurrency.DIAMOND) updatedUser.diamondBalance else updatedUser.coinBalance,
            "totalRecharge" to updatedProfile.totalRecharge,
            "vipLevel" to updatedProfile.vipLevel,
            "svipLevel" to updatedProfile.vipLevel,
            "vipBadge" to updatedProfile.vipBadge,
            "isVipEnabled" to updatedProfile.isVipEnabled,
            "equippedFrameId" to (updatedProfile.equippedFrameId ?: "NONE")
        )

        firestore.runTransaction { tr ->
            val sellerSnap = tr.get(sellerRef)
            val currentRem = sellerSnap.getLong("remainingBalance") ?: updatedSeller.remainingBalance + txn.amount
            if (currentRem < txn.amount) throw IllegalStateException("Insufficient remote seller balance")
            tr.set(sellerRef, sellerToMap(updatedSeller), SetOptions.merge())
            tr.set(userRef, userUpdateMap, SetOptions.merge())
            tr.set(txnRef, txnToMap(txn))
            null
        }.addOnFailureListener { e ->
            AdminFirestoreHelper.handleFirestoreError(e, "runTransaction", "$sellerCol/${updatedSeller.sellerUid}")
        }
    }

    override fun reversePaymentRecord(paymentId: String, reason: String, actorUid: String, actorRole: AdminRole): Result<PaymentRecord> {
        if (actorRole != AdminRole.OWNER) {
            return Result.failure(SecurityException("Only Owner can issue payment reversal entries."))
        }
        val orig = _payments.value.firstOrNull { it.paymentId == paymentId }
            ?: return Result.failure(IllegalArgumentException("Payment $paymentId not found."))
        val reversal = PaymentRecord(
            paymentId = "REV_${orig.paymentId}",
            targetUid = orig.targetUid,
            targetName = orig.targetName,
            amount = -orig.amount,
            currency = orig.currency,
            method = orig.method,
            status = "REVERSED",
            reason = "Reversal of $paymentId: $reason"
        )
        _payments.value = listOf(reversal) + _payments.value
        sync.writeDoc("payments", reversal.paymentId, mapOf(
            "paymentId" to reversal.paymentId, "targetUid" to reversal.targetUid,
            "targetName" to reversal.targetName, "amount" to reversal.amount,
            "currency" to reversal.currency, "method" to reversal.method,
            "status" to reversal.status, "reason" to reversal.reason, "timestamp" to reversal.timestamp
        ))
        val revAmt = kotlin.math.abs(orig.amount.toLong()).coerceAtLeast(1L)
        val revCur = if (orig.currency.equals("COIN", ignoreCase = true)) SellerCurrency.COIN else SellerCurrency.DIAMOND
        val revTxn = SellerTransaction(
            transactionId = reversal.paymentId,
            requestId = reversal.paymentId,
            sellerUid = actorUid,
            sellerName = actorRole.displayName,
            receiverUid = orig.targetUid,
            receiverPid = orig.targetUid,
            receiverName = orig.targetName,
            currency = revCur,
            amount = revAmt,
            type = WalletTransactionTypes.AUTHORIZED_REVERSAL,
            reason = reversal.reason,
            timestamp = reversal.timestamp
        )
        _sellerTransactions.value = listOf(revTxn) + _sellerTransactions.value
        sync.writeDoc(
            if (revCur == SellerCurrency.COIN) "coin_transactions" else "diamond_transactions",
            revTxn.transactionId,
            txnToMap(revTxn)
        )
        sync.writeDoc("wallet_idempotency", revTxn.requestId, mapOf("requestId" to revTxn.requestId, "txnId" to revTxn.transactionId, "createdAt" to revTxn.timestamp))
        logAction(actorRole, actorUid, "REVERSE_PAYMENT", paymentId, reason)
        return Result.success(reversal)
    }

    override fun calculateHostSalaryTaka(
        streamType: String,
        diamondsEarned: Long,
        qualifiedDays: Int,
        totalHours: Double,
        policy: SalaryPolicyConfig
    ): Int {
        if (qualifiedDays < policy.requiredDays || totalHours < policy.requiredHours) return 0
        val tiers = if (streamType.equals("AUDIO", ignoreCase = true)) policy.audioTiers else policy.videoTiers
        return tiers.filter { diamondsEarned >= it.targetDiamonds }.maxOfOrNull { it.payoutTaka } ?: 0
    }

    override fun updateSalaryPolicy(config: SalaryPolicyConfig, actorUid: String, actorRole: AdminRole): Result<Unit> {
        if (actorRole != AdminRole.OWNER && actorRole != AdminRole.SUPER_ADMIN) {
            return Result.failure(SecurityException("Only Owner/Super Admin can edit salary rules."))
        }
        _salaryPolicy.value = config.copy(updatedByUid = actorUid)
        sync.writeDoc("salary_policies", config.policyId, mapOf(
            "policyId" to config.policyId,
            "country" to config.country,
            "requiredDays" to config.requiredDays,
            "requiredHours" to config.requiredHours,
            "dailyMinHours" to config.dailyMinHours,
            "dailyRewardDiamonds" to config.dailyRewardDiamonds,
            "effectiveFromMs" to config.effectiveFromMs
        ))
        logAction(actorRole, actorUid, "UPDATE_SALARY_POLICY", config.country, "Days=${config.requiredDays} Hours=${config.requiredHours}")
        return Result.success(Unit)
    }

    override fun settleHostSalary(hostUid: String, periodKey: String, actorUid: String, actorRole: AdminRole): Result<HostSalaryRecord> {
        val dupKey = "${hostUid}_$periodKey"
        if (!settledSalaryKeys.add(dupKey)) {
            return Result.failure(IllegalStateException("Salary already settled for $hostUid ($periodKey)."))
        }
        val host = _hosts.value.firstOrNull { it.hostUid == hostUid }
            ?: return Result.failure(IllegalArgumentException("Host $hostUid not found."))
        val taka = calculateHostSalaryTaka(host.liveType, host.diamondsEarned, host.qualifiedDays, host.monthlyHours)
        val record = HostSalaryRecord(
            salaryId = "SAL_${dupKey}",
            hostUid = host.hostUid,
            hostName = host.hostName,
            country = host.country,
            periodKey = periodKey,
            streamType = host.liveType,
            qualifiedDays = host.qualifiedDays,
            totalHours = host.monthlyHours,
            diamondsEarned = host.diamondsEarned,
            payoutTaka = taka,
            status = if (taka > 0) "APPROVED" else "REJECTED"
        )
        _hostSalaries.value = listOf(record) + _hostSalaries.value
        sync.writeDoc("host_salaries", record.salaryId, mapOf(
            "salaryId" to record.salaryId, "hostUid" to record.hostUid, "periodKey" to periodKey,
            "payoutTaka" to taka, "status" to record.status
        ))
        logAction(actorRole, actorUid, "SETTLE_HOST_SALARY", hostUid, "$periodKey -> $taka Taka (${record.status})")
        return Result.success(record)
    }

    override fun updateCommissionConfig(config: CommissionConfig, actorUid: String, actorRole: AdminRole): Result<Unit> {
        if (actorRole != AdminRole.OWNER && actorRole != AdminRole.SUPER_ADMIN) {
            return Result.failure(SecurityException("Only Owner/Super Admin can edit commission rates."))
        }
        _commissionConfig.value = config
        sync.writeDoc("commission_configs", config.configId, mapOf(
            "configId" to config.configId, "country" to config.country,
            "agencyRate" to config.agencyRate, "bdRate" to config.bdRate,
            "countrySuperAdminRate" to config.countrySuperAdminRate,
            "countryManagerRate" to config.countryManagerRate,
            "effectiveFromMs" to config.effectiveFromMs
        ))
        logAction(actorRole, actorUid, "UPDATE_COMMISSION_RATES", config.country, "Agency=${(config.agencyRate * 100).toInt()}% BD=${(config.bdRate * 100).toInt()}%")
        return Result.success(Unit)
    }

    override fun settleCommission(
        periodKey: String,
        country: String,
        agencyId: String,
        recipientUid: String,
        recipientRole: String,
        baseDiamonds: Long,
        rate: Double,
        actorUid: String,
        actorRole: AdminRole,
        enforceThirtyLakhRule: Boolean
    ): Result<CommissionRecord> {
        if (enforceThirtyLakhRule && baseDiamonds < AGENCY_COMMISSION_MIN_TARGET) {
            return Result.failure(IllegalStateException("Minimum 30 Lakh (3,000,000) monthly target required for commission."))
        }
        val dupKey = "${periodKey}_${agencyId}_${recipientRole}"
        if (!settledCommissionKeys.add(dupKey)) {
            return Result.failure(IllegalStateException("Commission already settled for $dupKey."))
        }
        val amount = if (enforceThirtyLakhRule) {
            calculateQualifiedCommission(baseDiamonds, rate).toDouble()
        } else {
            baseDiamonds * rate
        }
        val rec = CommissionRecord(
            recordId = "COM_$dupKey",
            periodKey = periodKey,
            country = country,
            recipientUid = recipientUid,
            recipientRole = recipientRole,
            baseDiamonds = baseDiamonds,
            rate = rate,
            commissionAmount = amount,
            status = "SETTLED"
        )
        _commissionRecords.value = listOf(rec) + _commissionRecords.value
        sync.writeDoc("commission_records", rec.recordId, mapOf(
            "recordId" to rec.recordId, "periodKey" to periodKey, "country" to country,
            "recipientUid" to recipientUid, "commissionAmount" to rec.commissionAmount, "status" to "SETTLED"
        ))
        logAction(actorRole, actorUid, "SETTLE_COMMISSION", recipientUid, "$periodKey ($recipientRole) amount=${rec.commissionAmount}")
        return Result.success(rec)
    }

    override fun addStoreItem(item: StoreItem, adminUid: String, adminRole: AdminRole) {
        _storeItems.value = listOf(item) + _storeItems.value
        sync.writeDoc("store_items", item.itemId, mapOf("itemId" to item.itemId, "name" to item.name, "priceCoins" to item.priceCoins, "isActive" to item.isActive))
        logAction(adminRole, adminUid, "CREATE_STORE_ITEM", item.itemId, "Added ${item.name}")
    }

    override fun addStoreItemFromGallery(
        category: String,
        name: String,
        priceDiamonds: Long,
        durationDays: Int,
        durationLabel: String,
        imageUri: String?,
        presetStyle: String,
        adminUid: String,
        adminRole: AdminRole
    ): com.example.ui.storage.StoreItem {
        val created = StoreCenterStorage.addCustomAdminItem(
            context = context,
            category = category,
            name = name,
            priceDiamonds = priceDiamonds,
            durationDays = durationDays,
            durationLabel = durationLabel,
            sourceImageUri = imageUri,
            presetStyle = presetStyle
        )
        _storeItems.value = sync.collectLocalStoreItems()
        sync.writeDoc(
            "store_items",
            created.id,
            mapOf(
                "itemId" to created.id,
                "category" to created.category,
                "name" to created.name,
                "priceCoins" to created.diamondPrice,
                "durationDays" to created.durationDays,
                "durationText" to created.durationText,
                "imageUrl" to (created.imageUrl ?: ""),
                "assetUrl" to (created.imageUrl ?: created.presetStyle),
                "presetStyle" to created.presetStyle,
                "description" to created.description,
                "isActive" to created.isActive
            )
        )
        logAction(adminRole, adminUid, "CREATE_STORE_ITEM", created.id, "Added ${created.name} (${created.durationText})")
        return created
    }

    override fun updateStoreItem(item: StoreItem, adminUid: String, adminRole: AdminRole) {
        val localMatch = StoreCenterStorage.getAllItems(context).firstOrNull { it.id == item.itemId }
        if (localMatch != null) {
            StoreCenterStorage.updateItem(
                context,
                localMatch.copy(
                    name = item.name,
                    coinPrice = item.priceCoins,
                    diamondPrice = item.priceCoins,
                    durationDays = item.durationDays,
                    isActive = item.isActive
                )
            )
            _storeItems.value = sync.collectLocalStoreItems()
        } else {
            _storeItems.value = _storeItems.value.map { if (it.itemId == item.itemId) item else it }
        }
        sync.writeDoc(
            "store_items",
            item.itemId,
            mapOf(
                "itemId" to item.itemId,
                "category" to item.category.name,
                "name" to item.name,
                "durationDays" to item.durationDays,
                "durationText" to (localMatch?.durationText ?: if (item.durationDays <= 0) "PERMANENT" else "${item.durationDays} DAYS"),
                "priceCoins" to item.priceCoins,
                "imageUrl" to (localMatch?.imageUrl ?: item.assetUrl),
                "assetUrl" to (localMatch?.imageUrl ?: item.assetUrl),
                "presetStyle" to (localMatch?.presetStyle ?: "CUSTOM_${item.category.name}"),
                "isActive" to item.isActive
            )
        )
        logAction(adminRole, adminUid, "UPDATE_STORE_ITEM", item.itemId, "Active=${item.isActive}")
    }

    override fun deleteStoreItem(itemId: String, adminUid: String, adminRole: AdminRole) {
        StoreCenterStorage.deleteItem(context, itemId)
        sync.writeDoc(
            "deleted_store_ids",
            itemId,
            mapOf("itemId" to itemId, "deletedAt" to System.currentTimeMillis(), "deletedBy" to adminUid)
        )
        sync.deleteDoc("store_items", itemId)
        _storeItems.value = sync.collectLocalStoreItems().filterNot { it.itemId == itemId }
        logAction(adminRole, adminUid, "DELETE_STORE_ITEM", itemId, "Removed item")
    }

    override fun toggleSvipReward(rewardId: String, isEnabled: Boolean, adminUid: String, adminRole: AdminRole) {
        com.example.ui.storage.VipSystem.setRewardEnabled(context, rewardId, isEnabled)
        sync.writeDoc(
            "svip_configs",
            rewardId,
            mapOf(
                "rewardId" to rewardId,
                "isEnabled" to isEnabled,
                "isDeleted" to false,
                "updatedAt" to System.currentTimeMillis(),
                "updatedBy" to adminUid
            )
        )
        logAction(adminRole, adminUid, "TOGGLE_SVIP_REWARD", rewardId, "Enabled=$isEnabled")
    }

    override fun deleteSvipReward(rewardId: String, adminUid: String, adminRole: AdminRole) {
        com.example.ui.storage.VipSystem.deleteReward(context, rewardId)
        sync.writeDoc(
            "svip_configs",
            rewardId,
            mapOf(
                "rewardId" to rewardId,
                "isEnabled" to false,
                "isDeleted" to true,
                "deletedAt" to System.currentTimeMillis(),
                "deletedBy" to adminUid
            )
        )
        logAction(adminRole, adminUid, "DELETE_SVIP_REWARD", rewardId, "Removed SVIP reward")
    }

    override fun saveGiftItem(gift: VirtualGiftItem, adminUid: String, adminRole: AdminRole) {
        val updated = com.example.ui.storage.DynamicGiftStorage.saveGift(context, gift)
        _giftItems.value = updated
        val saved = updated.firstOrNull { it.giftId == gift.giftId } ?: gift
        sync.writeDoc(
            "virtual_gifts",
            saved.giftId,
            mapOf(
                "giftId" to saved.giftId,
                "name" to saved.name,
                "category" to saved.category,
                "priceDiamonds" to saved.priceDiamonds,
                "effectLabel" to saved.effectLabel,
                "isEnabled" to saved.isEnabled,
                "emoji" to saved.emoji,
                "imageUri" to saved.imageUri,
                "videoUri" to saved.videoUri
            )
        )
        logAction(adminRole, adminUid, "SAVE_GIFT", saved.giftId, "${saved.name} = ${saved.priceDiamonds}💎")
    }

    override fun deleteGiftItem(giftId: String, adminUid: String, adminRole: AdminRole) {
        _giftItems.value = com.example.ui.storage.DynamicGiftStorage.deleteGift(context, giftId)
        sync.deleteDoc("virtual_gifts", giftId)
        logAction(adminRole, adminUid, "DELETE_GIFT", giftId, "Removed gift")
    }

    override fun saveBadge(badge: BadgeItem, adminUid: String, adminRole: AdminRole) {
        _badges.value = listOf(badge) + _badges.value.filterNot { it.badgeId == badge.badgeId }
        UserProfileStorage.registerWebPanelBadges(
            _badges.value.filter { it.isEnabled }.map {
                PlatformBadge(id = it.badgeId, title = it.title, category = it.category, description = it.description, glowColorHex = it.glowHex)
            }
        )
        sync.writeDoc(
            "badges",
            badge.badgeId,
            mapOf(
                "badgeId" to badge.badgeId,
                "title" to badge.title,
                "category" to badge.category,
                "description" to badge.description,
                "glowHex" to badge.glowHex,
                "isEnabled" to badge.isEnabled
            )
        )
        logAction(adminRole, adminUid, "SAVE_BADGE", badge.badgeId, badge.title)
    }

    override fun deleteBadge(badgeId: String, adminUid: String, adminRole: AdminRole) {
        _badges.value = _badges.value.filterNot { it.badgeId == badgeId }
        UserProfileStorage.unregisterWebPanelBadge(badgeId)
        sync.deleteDoc("badges", badgeId)
        logAction(adminRole, adminUid, "DELETE_BADGE", badgeId, "Removed badge")
    }

    override fun saveBanner(banner: BannerItem, adminUid: String, adminRole: AdminRole) {
        _banners.value = listOf(banner) + _banners.value.filterNot { it.bannerId == banner.bannerId }
        sync.writeDoc(
            "banners",
            banner.bannerId,
            mapOf(
                "bannerId" to banner.bannerId,
                "title" to banner.title,
                "countryScope" to banner.countryScope,
                "targetRoute" to banner.targetRoute,
                "imageUrl" to banner.imageUrl,
                "priority" to banner.priority,
                "isActive" to banner.isActive
            )
        )
        logAction(adminRole, adminUid, "SAVE_BANNER", banner.bannerId, "${banner.title} (${banner.countryScope})")
    }

    override fun saveManagedBanner(entry: com.example.ui.storage.ManagedBannerEntry, adminUid: String, adminRole: AdminRole) {
        val banner = BannerItem(
            bannerId = entry.id,
            title = entry.title,
            countryScope = entry.countryScope,
            targetRoute = entry.slot.name,
            imageUrl = entry.imageUri,
            priority = 1,
            isActive = true
        )
        _banners.value = listOf(banner) + _banners.value.filterNot { it.bannerId == entry.id }
        sync.deleteDoc("deleted_banner_ids", entry.id)
        sync.writeDoc(
            "banners",
            entry.id,
            mapOf(
                "bannerId" to entry.id,
                "title" to entry.title,
                "slot" to entry.slot.name,
                "targetRoute" to entry.slot.name,
                "imageUrl" to entry.imageUri,
                "countryScope" to entry.countryScope,
                "createdAtMs" to entry.createdAtMs,
                "isActive" to true
            )
        )
        logAction(adminRole, adminUid, "PUBLISH_BANNER", entry.id, "${entry.title} (${entry.slot.label})")
    }

    override fun removeManagedBanner(bannerId: String, adminUid: String, adminRole: AdminRole) {
        _banners.value = _banners.value.filterNot { it.bannerId == bannerId }
        com.example.ui.storage.DynamicBannerStorage.removeBanner(context, bannerId)
        sync.writeDoc(
            "deleted_banner_ids",
            bannerId,
            mapOf("bannerId" to bannerId, "deletedAt" to System.currentTimeMillis(), "deletedBy" to adminUid)
        )
        sync.deleteDoc("banners", bannerId)
        logAction(adminRole, adminUid, "DELETE_BANNER", bannerId, "Removed banner")
    }

    override fun saveEvent(event: PlatformEventItem, adminUid: String, adminRole: AdminRole) {
        _events.value = listOf(event) + _events.value.filterNot { it.eventId == event.eventId }
        sync.writeDoc("events", event.eventId, mapOf("eventId" to event.eventId, "title" to event.title, "countryScope" to event.countryScope, "isActive" to event.isActive))
        logAction(adminRole, adminUid, "SAVE_EVENT", event.eventId, event.title)
    }

    override fun giveUserBadge(
        targetUserId: String,
        title: String,
        imageUri: String,
        duration: GiveawayDuration,
        actorUid: String,
        actorRole: AdminRole
    ): Result<GiveawayGrantRecord> {
        val cleanUid = targetUserId.trim()
        if (cleanUid.isBlank()) return Result.failure(IllegalArgumentException("Target User ID is required."))
        if (imageUri.isBlank() && title.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a badge title or select a badge image."))
        }

        val now = System.currentTimeMillis()
        val expiresAt = if (duration.durationMs <= 0L) -1L else now + duration.durationMs
        val grantId = "GBADGE_${now}_${UUID.randomUUID().toString().take(6).uppercase()}"
        val draft = GiveawayGrantRecord(
            grantId = grantId,
            targetType = GiveawayTargetType.USER_BADGE,
            targetUserId = cleanUid,
            title = title.trim().ifBlank { "Exclusive Badge" },
            imageUri = imageUri,
            durationLabel = duration.label,
            expiresAtMs = expiresAt,
            grantedByUid = actorUid,
            grantedByRole = actorRole.name,
            createdAtMs = now
        )
        val saved = com.example.ui.storage.GiveawayStorage.saveGiveawayGrant(context, draft)
        _giveawayGrants.value = com.example.ui.storage.GiveawayStorage.getGiveawayGrants(context)
        UserProfileStorage.notifyBadgesUpdated()
        UserProfileStorage.notifyProfileUpdated()
        sync.writeDoc("giveaways", saved.grantId, grantToMap(saved))
        com.example.firebase.FirebaseServiceBridge.syncUserGiveawayToRtdb(context, saved)
        logAction(actorRole, actorUid, "GIVEAWAY_USER_BADGE", cleanUid, "${saved.title} (${duration.label})")
        return Result.success(saved)
    }

    override fun giveUserFrame(
        targetUserId: String,
        title: String,
        imageUri: String,
        duration: GiveawayDuration,
        accessFrameId: String?,
        actorUid: String,
        actorRole: AdminRole
    ): Result<GiveawayGrantRecord> {
        val cleanUid = targetUserId.trim()
        if (cleanUid.isBlank()) return Result.failure(IllegalArgumentException("Target User ID is required."))
        if (imageUri.isBlank()) return Result.failure(IllegalArgumentException("Please select a frame image."))

        val now = System.currentTimeMillis()
        val expiresAt = if (duration.durationMs <= 0L) -1L else now + duration.durationMs
        val grantId = "GFRAME_${now}_${UUID.randomUUID().toString().take(6).uppercase()}"
        val draft = GiveawayGrantRecord(
            grantId = grantId,
            targetType = GiveawayTargetType.USER_FRAME,
            targetUserId = cleanUid,
            title = title.trim().ifBlank { "Special Frame" },
            imageUri = imageUri,
            durationLabel = duration.label,
            expiresAtMs = expiresAt,
            grantedByUid = actorUid,
            grantedByRole = actorRole.name,
            sourceAccessFrameId = accessFrameId,
            createdAtMs = now
        )
        val saved = com.example.ui.storage.GiveawayStorage.saveGiveawayGrant(context, draft)
        StoreCenterStorage.grantGiveawayFrameToUser(
            context = context,
            targetUserId = cleanUid,
            grantId = saved.grantId,
            title = saved.title,
            imageUri = saved.imageUri,
            durationMs = duration.durationMs,
            durationLabel = duration.label,
            explicitExpiryMs = saved.expiresAtMs
        )
        _giveawayGrants.value = com.example.ui.storage.GiveawayStorage.getGiveawayGrants(context)
        sync.writeDoc("giveaways", saved.grantId, grantToMap(saved))
        com.example.firebase.FirebaseServiceBridge.syncUserGiveawayToRtdb(context, saved)
        logAction(actorRole, actorUid, "GIVEAWAY_USER_FRAME", cleanUid, "${saved.title} (${duration.label})")
        return Result.success(saved)
    }

    override fun revokeGiveawayGrant(grantId: String, actorUid: String, actorRole: AdminRole): Result<Unit> {
        val target = _giveawayGrants.value.firstOrNull { it.grantId == grantId }
            ?: return Result.failure(IllegalArgumentException("Giveaway record not found."))
        com.example.ui.storage.GiveawayStorage.revokeGrant(context, grantId)
        _giveawayGrants.value = com.example.ui.storage.GiveawayStorage.getGiveawayGrants(context)
        if (target.targetType == GiveawayTargetType.USER_FRAME) {
            StoreCenterStorage.revokeGiveawayFrameForUser(context, target.targetUserId, grantId)
        } else {
            UserProfileStorage.notifyBadgesUpdated()
            UserProfileStorage.notifyProfileUpdated()
        }
        sync.writeDoc("giveaways", grantId, mapOf("isRevoked" to true))
        com.example.firebase.FirebaseServiceBridge.syncUserGiveawayToRtdb(context, target.copy(isRevoked = true))
        logAction(actorRole, actorUid, "REVOKE_GIVEAWAY", target.targetUserId, target.title)
        return Result.success(Unit)
    }

    override fun assignStaffBadge(
        staffUid: String,
        badgeTitle: String,
        badgeUri: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<AdminStaffMember> {
        if (actorRole != AdminRole.OWNER) {
            return Result.failure(SecurityException("Only Owner can assign Manager/Staff badges."))
        }
        if (badgeUri.isBlank() && badgeTitle.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter a badge title or select a badge image."))
        }
        val target = _staffMembers.value.firstOrNull { it.uid == staffUid || it.userPid == staffUid }
            ?: return Result.failure(IllegalArgumentException("Staff member $staffUid not found."))
        val persistedUri = if (badgeUri.isBlank()) {
            null
        } else {
            com.example.ui.storage.GiveawayStorage.persistImageUri(
                context,
                badgeUri,
                "staff_badge_${target.uid}"
            )
        }
        val now = System.currentTimeMillis()
        val updated = target.copy(
            staffBadgeTitle = badgeTitle.trim().ifBlank { "Official ${target.role.displayName}" },
            staffBadgeUri = persistedUri,
            updatedAtMs = now
        )
        _staffMembers.value = _staffMembers.value.map { if (it.uid == target.uid) updated else it }
        com.example.admin.auth.AdminAuthService.updateLocalStaffRecord(context, updated)
        sync.writeDoc(
            "admin_staff",
            target.uid,
            mapOf(
                "staffBadgeTitle" to updated.staffBadgeTitle,
                "staffBadgeUri" to (updated.staffBadgeUri ?: ""),
                "updatedAt" to now
            )
        )
        logAction(actorRole, actorUid, "ASSIGN_STAFF_BADGE", target.uid, updated.staffBadgeTitle)
        return Result.success(updated)
    }

    override fun addAccessFrame(
        title: String,
        imageUri: String,
        actorUid: String,
        actorRole: AdminRole
    ): Result<AccessFrameItem> {
        if (actorRole != AdminRole.OWNER) {
            return Result.failure(SecurityException("Only Owner can add Access Frames."))
        }
        if (imageUri.isBlank()) {
            return Result.failure(IllegalArgumentException("Please select a frame image."))
        }
        val now = System.currentTimeMillis()
        val frameId = "AFRAME_${now}_${UUID.randomUUID().toString().take(6).uppercase()}"
        val saved = com.example.ui.storage.GiveawayStorage.saveAccessFrame(
            context,
            AccessFrameItem(
                frameId = frameId,
                title = title.trim().ifBlank { "Manager Frame #${_accessFrames.value.size + 1}" },
                imageUri = imageUri,
                createdByUid = actorUid,
                createdAtMs = now
            )
        )
        _accessFrames.value = com.example.ui.storage.GiveawayStorage.getAccessFrames(context)
        sync.writeDoc(
            "access_frames",
            saved.frameId,
            mapOf(
                "frameId" to saved.frameId,
                "title" to saved.title,
                "imageUri" to saved.imageUri,
                "createdByUid" to saved.createdByUid,
                "createdAtMs" to saved.createdAtMs
            )
        )
        logAction(actorRole, actorUid, "ADD_ACCESS_FRAME", saved.frameId, saved.title)
        return Result.success(saved)
    }

    override fun setManagerFrameAccess(
        managerUid: String,
        canGiveFrames: Boolean,
        accessFrameIds: List<String>,
        actorUid: String,
        actorRole: AdminRole
    ): Result<AdminStaffMember> {
        if (actorRole != AdminRole.OWNER) {
            return Result.failure(SecurityException("Only Owner can grant or revoke Manager frame access."))
        }
        val target = _staffMembers.value.firstOrNull { it.uid == managerUid || it.userPid == managerUid }
            ?: return Result.failure(IllegalArgumentException("Manager $managerUid not found."))
        val finalIds = if (canGiveFrames) accessFrameIds.distinct() else emptyList()
        val now = System.currentTimeMillis()
        val updated = target.copy(
            canGiveFrames = canGiveFrames,
            grantedAccessFrameIds = finalIds,
            updatedAtMs = now
        )
        _staffMembers.value = _staffMembers.value.map { if (it.uid == target.uid) updated else it }
        com.example.admin.auth.AdminAuthService.updateLocalStaffRecord(context, updated)
        sync.writeDoc(
            "admin_staff",
            target.uid,
            mapOf(
                "canGiveFrames" to updated.canGiveFrames,
                "grantedAccessFrameIds" to updated.grantedAccessFrameIds,
                "updatedAt" to now
            )
        )
        logAction(
            actorRole,
            actorUid,
            if (canGiveFrames) "GRANT_FRAME_ACCESS" else "REVOKE_FRAME_ACCESS",
            target.uid,
            "canGiveFrames=$canGiveFrames frames=${finalIds.size}"
        )
        return Result.success(updated)
    }

    private fun grantToMap(g: GiveawayGrantRecord) = mapOf(
        "grantId" to g.grantId,
        "targetType" to g.targetType.name,
        "targetUserId" to g.targetUserId,
        "title" to g.title,
        "imageUri" to g.imageUri,
        "durationLabel" to g.durationLabel,
        "expiresAtMs" to g.expiresAtMs,
        "grantedByUid" to g.grantedByUid,
        "grantedByRole" to g.grantedByRole,
        "sourceAccessFrameId" to (g.sourceAccessFrameId ?: ""),
        "createdAtMs" to g.createdAtMs,
        "isRevoked" to g.isRevoked
    )

    private fun saveLocalSellers(currency: SellerCurrency, list: List<SellerAccount>) {
        try {
            val arr = org.json.JSONArray()
            list.forEach { s ->
                arr.put(
                    org.json.JSONObject().apply {
                        put("sellerUid", s.sellerUid)
                        put("sellerPid", s.sellerPid)
                        put("displayName", s.displayName)
                        put("currency", s.currency.name)
                        put("country", s.country)
                        put("receivedTotal", s.receivedTotal)
                        put("distributedTotal", s.distributedTotal)
                        put("remainingBalance", s.remainingBalance)
                        put("status", s.status)
                        put("updatedAtMs", s.updatedAtMs)
                    }
                )
            }
            context.getSharedPreferences("priya_panel_sellers_cache", Context.MODE_PRIVATE)
                .edit()
                .putString("sellers_${currency.name}", arr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun loadLocalSellers(currency: SellerCurrency): List<SellerAccount> {
        return try {
            val raw = context.getSharedPreferences("priya_panel_sellers_cache", Context.MODE_PRIVATE)
                .getString("sellers_${currency.name}", "[]") ?: "[]"
            val arr = org.json.JSONArray(raw)
            val list = mutableListOf<SellerAccount>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    SellerAccount(
                        sellerUid = o.optString("sellerUid"),
                        sellerPid = o.optString("sellerPid"),
                        displayName = o.optString("displayName"),
                        currency = currency,
                        country = o.optString("country", "Bangladesh"),
                        receivedTotal = o.optLong("receivedTotal"),
                        distributedTotal = o.optLong("distributedTotal"),
                        remainingBalance = o.optLong("remainingBalance"),
                        status = o.optString("status", "ACTIVE"),
                        updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    override fun createOfficialOrCsRoom(room: VoiceRoomData, adminUid: String, adminRole: AdminRole) {
        _voiceRooms.value = listOf(room) + _voiceRooms.value.filterNot { it.roomId == room.roomId }
        val col = if (room.roomKind == "CS_OFFICIAL_ROOM") "cs_official_rooms" else "official_rooms"
        sync.writeDoc(col, room.roomId, mapOf("roomId" to room.roomId, "roomTitle" to room.roomTitle, "hostUid" to room.hostUid, "country" to room.country))
        logAction(adminRole, adminUid, "CREATE_${room.roomKind}", room.roomId, room.roomTitle)
        _systemMetrics.value = computeRealMetrics()
    }

    override fun toggleRoomLock(roomId: String, adminUid: String, adminRole: AdminRole) {
        var lockedState = false
        _voiceRooms.value = _voiceRooms.value.map { r ->
            if (r.roomId == roomId) {
                lockedState = !r.isLocked
                r.copy(isLocked = lockedState)
            } else r
        }
        UserRoomStorage.updateRoomLock(context, roomId, lockedState)
        sync.writeDoc("party_rooms", roomId, mapOf("isLocked" to lockedState))
        logAction(adminRole, adminUid, if (lockedState) "LOCK_ROOM" else "UNLOCK_ROOM", roomId, "Locked=$lockedState")
    }

    override fun terminateRoom(roomId: String, reason: String, adminUid: String, adminRole: AdminRole) {
        _voiceRooms.value = _voiceRooms.value.filter { it.roomId != roomId }
        LiveRoomStorage.removeRoom(context, roomId)
        logAction(adminRole, adminUid, "TERMINATE_ROOM", roomId, "Reason: $reason")
        _systemMetrics.value = computeRealMetrics()
    }

    override fun updateRoomSeats(roomId: String, newSeatCount: Int, adminUid: String, adminRole: AdminRole) {
        _voiceRooms.value = _voiceRooms.value.map { if (it.roomId == roomId) it.copy(seatGridCount = newSeatCount) else it }
        UserRoomStorage.updateSeatCount(context, roomId, newSeatCount)
        logAction(adminRole, adminUid, "RECONFIGURE_ROOM_SEATS", roomId, "Seats=$newSeatCount")
    }

    override fun toggleRoomSeatMute(roomId: String, seatNumber: Int, adminUid: String, adminRole: AdminRole) {
        _voiceRooms.value = _voiceRooms.value.map { r ->
            if (r.roomId == roomId) {
                val updatedMuted = if (r.mutedSeats.contains(seatNumber)) r.mutedSeats - seatNumber else r.mutedSeats + seatNumber
                r.copy(mutedSeats = updatedMuted)
            } else r
        }
        logAction(adminRole, adminUid, "TOGGLE_SEAT_MUTE", roomId, "Seat #$seatNumber muted state toggled")
    }

    override fun updateGameConfig(config: GameConfig, adminUid: String, adminRole: AdminRole) {
        val updatedList = com.example.ui.storage.DynamicGameStorage.saveGame(context, config)
        _gameConfigs.value = updatedList
        val saved = updatedList.firstOrNull { it.gameId == config.gameId } ?: config
        sync.writeDoc(
            "game_configs",
            saved.gameId,
            mapOf(
                "gameId" to saved.gameId,
                "title" to saved.title,
                "isEnabled" to saved.isEnabled,
                "houseRtpPercent" to saved.houseRtpPercent,
                "minBet" to saved.minBet,
                "maxBet" to saved.maxBet,
                "iconUrl" to saved.iconUrl,
                "gameUrl" to saved.gameUrl,
                "screenHeightFraction" to saved.screenHeightFraction.toDouble(),
                "isCustom" to saved.isCustom
            )
        )
        logAction(
            adminRole,
            adminUid,
            "CONFIG_GAME_RTP",
            saved.gameId,
            "Title=${saved.title}, Enabled=${saved.isEnabled}, Win%=${saved.houseRtpPercent}%, Size=${(saved.screenHeightFraction * 100).toInt()}%"
        )
    }

    override fun deleteGameConfig(gameId: String, adminUid: String, adminRole: AdminRole) {
        _gameConfigs.value = com.example.ui.storage.DynamicGameStorage.deleteGame(context, gameId)
        sync.deleteDoc("game_configs", gameId)
        logAction(adminRole, adminUid, "DELETE_GAME", gameId, "Removed game configuration")
    }

    override fun resolveSupportTicket(ticketId: String, reply: String, status: String, adminUid: String, adminRole: AdminRole) {
        val now = System.currentTimeMillis()
        _supportTickets.value = _supportTickets.value.map {
            if (it.ticketId == ticketId) it.copy(reply = reply, status = status, assignedToUid = adminUid, updatedAtMs = now) else it
        }
        sync.writeDoc("support_tickets", ticketId, mapOf("reply" to reply, "status" to status, "assignedToUid" to adminUid, "updatedAt" to now))
        logAction(adminRole, adminUid, "UPDATE_TICKET", ticketId, "status=$status")
    }

    override fun sendNotification(notif: AdminNotificationItem, adminUid: String, adminRole: AdminRole) {
        _notifications.value = listOf(notif) + _notifications.value
        sync.writeDoc("admin_notifications", notif.notifId, mapOf(
            "notifId" to notif.notifId, "title" to notif.title, "body" to notif.body,
            "targetAudience" to notif.targetAudience, "countryScope" to notif.countryScope,
            "sentByUid" to adminUid, "timestamp" to notif.timestamp
        ))
        logAction(adminRole, adminUid, "SEND_NOTIFICATION", notif.targetAudience, notif.title)
    }

    override fun updateAppSettings(settings: AppGlobalSettings, adminUid: String, adminRole: AdminRole) {
        _appSettings.value = settings.copy(updatedAtMs = System.currentTimeMillis())
        sync.writeDoc("app_config", "global_settings", mapOf(
            "maintenanceMode" to settings.maintenanceMode,
            "announcementText" to settings.announcementText,
            "availableCountries" to settings.availableCountries,
            "videoLiveEnabled" to settings.videoLiveEnabled,
            "audioPartyEnabled" to settings.audioPartyEnabled,
            "supportWhatsApp" to settings.supportWhatsApp
        ))
        logAction(adminRole, adminUid, "UPDATE_APP_SETTINGS", "global_settings", "maintenance=${settings.maintenanceMode}")
    }

    override fun appendAuditLog(entry: AuditLogEntry) {
        _auditLogs.value = listOf(entry) + _auditLogs.value
        sync.writeDoc("audit_logs", entry.logId, mapOf(
            "logId" to entry.logId,
            "adminRole" to entry.adminRole.name,
            "adminUid" to entry.adminUid,
            "action" to entry.action,
            "targetEntity" to entry.targetEntity,
            "details" to entry.details,
            "country" to entry.country,
            "result" to entry.result,
            "timestamp" to entry.timestamp,
            "signatureHash" to entry.signatureHash
        ))
    }

    private fun logAction(role: AdminRole, uid: String, action: String, target: String, details: String) {
        val now = System.currentTimeMillis()
        appendAuditLog(
            AuditLogEntry(
                logId = "LOG-${UUID.randomUUID().toString().take(8).uppercase()}",
                adminRole = role,
                adminUid = uid,
                action = action,
                targetEntity = target,
                details = details,
                timestamp = now,
                signatureHash = AdminSecurity.signAuditAction(uid, action, target, now)
            )
        )
    }

    private fun sellerToMap(s: SellerAccount) = mapOf(
        "sellerUid" to s.sellerUid,
        "sellerPid" to s.sellerPid,
        "displayName" to s.displayName,
        "currency" to s.currency.name,
        "country" to s.country,
        "receivedTotal" to s.receivedTotal,
        "distributedTotal" to s.distributedTotal,
        "remainingBalance" to s.remainingBalance,
        "status" to s.status,
        "updatedAt" to s.updatedAtMs
    )

    private fun txnToMap(t: SellerTransaction) = mapOf(
        "transactionId" to t.transactionId,
        "requestId" to t.requestId,
        "sellerUid" to t.sellerUid,
        "sellerName" to t.sellerName,
        "receiverUid" to t.receiverUid,
        "receiverPid" to t.receiverPid,
        "receiverName" to t.receiverName,
        "currency" to t.currency.name,
        "amount" to t.amount,
        "type" to t.type,
        "reason" to t.reason,
        "timestamp" to t.timestamp
    )

    companion object {
        @Volatile
        private var instance: AdminRepositoryImpl? = null

        fun getInstance(context: Context, db: FirebaseFirestore? = AdminFirestoreHelper.openNamedFirestore(context)): AdminRepositoryImpl {
            val appCtx = context.applicationContext ?: context
            val existing = instance
            if (existing != null && existing.context === appCtx) {
                return existing
            }
            return synchronized(this) {
                val again = instance
                if (again != null && again.context === appCtx) {
                    again
                } else {
                    AdminRepositoryImpl(appCtx, db).also { instance = it }
                }
            }
        }
    }
}
