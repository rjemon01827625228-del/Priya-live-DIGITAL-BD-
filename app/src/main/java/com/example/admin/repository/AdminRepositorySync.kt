package com.example.admin.repository

import android.content.Context
import com.example.admin.model.*
import com.example.firebase.FirebaseServiceBridge
import com.example.ui.storage.*
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions

internal class AdminRepositorySync(
    private val context: Context,
    private val db: FirebaseFirestore?
) {
    private val registrations = mutableListOf<ListenerRegistration>()
    private val rtdbUnsubscribers = mutableListOf<() -> Unit>()

    fun collectLocalUsersSnapshot(): List<UserProfileData> {
        val result = mutableListOf<UserProfileData>()
        val activeUid = UserProfileStorage.getActiveUserId(context)
        val p = UserProfileStorage.getProfile(context)
        if (p.userId.isNotBlank()) {
            val (firstSeen, lastSeen) = UserProfileStorage.getUserLoginTimestamps(context, p.userId)
            val banned = UserProfileStorage.isUserCurrentlyBanned(context, p.userId)
            val banDesc = UserProfileStorage.getUserBanSummary(context, p.userId)
            result.add(
                UserProfileData(
                    uid = p.userId,
                    pid = UserProfileStorage.getDisplayUserId(context, p.userId),
                    displayName = p.username,
                    username = p.username.lowercase().replace(" ", "_"),
                    email = p.authId.ifBlank { "${p.userId}@priyalive.app" },
                    country = p.country.ifBlank { "Bangladesh" },
                    countryFlag = p.countryFlag.ifBlank { "🇧🇩" },
                    avatarUri = p.profileImageUri,
                    registrationDateMs = firstSeen,
                    lastLoginMs = lastSeen,
                    isOnline = true,
                    level = p.userLevel,
                    vipLevel = p.vipLevel,
                    svipLevel = p.vipLevel,
                    coinBalance = p.coinBalance,
                    diamondBalance = p.diamondBalance,
                    beansBalance = p.beansBalance,
                    agencyId = p.agencyId.ifBlank { null },
                    isBanned = banned,
                    banReason = banDesc,
                    isGoldenId = UserProfileStorage.isGoldenId(context, p.userId),
                    maxPartySeats = UserProfileStorage.getMaxPartySeats(context, p.userId),
                    isPanelAuthorized = UserProfileStorage.canUserAccessPanel(context, p.userId)
                )
            )
        }
        UserProfileStorage.getSearchableUsers(context)
            .filter { it.userId != activeUid }
            .forEach { su ->
                val (firstSeen, lastSeen) = UserProfileStorage.getUserLoginTimestamps(context, su.userId)
                val banned = UserProfileStorage.isUserCurrentlyBanned(context, su.userId)
                val banDesc = UserProfileStorage.getUserBanSummary(context, su.userId)
                result.add(
                    UserProfileData(
                        uid = su.userId,
                        pid = UserProfileStorage.getDisplayUserId(context, su.userId),
                        displayName = su.username,
                        username = su.username.lowercase().replace(" ", "_"),
                        email = su.authId.ifBlank { "${su.userId}@priyalive.app" },
                        country = su.country.ifBlank { "Bangladesh" },
                        countryFlag = su.countryFlag.ifBlank { "🇧🇩" },
                        avatarUri = su.profileImageUri,
                        registrationDateMs = firstSeen,
                        lastLoginMs = lastSeen,
                        isOnline = false,
                        level = su.userLevel,
                        vipLevel = su.vipLevel,
                        svipLevel = su.vipLevel,
                        coinBalance = UserProfileStorage.getCoinBalance(context, su.userId),
                        diamondBalance = UserProfileStorage.getDiamondBalance(context, su.userId),
                        beansBalance = UserProfileStorage.getBeansBalance(context, su.userId),
                        agencyId = su.agencyId.ifBlank { null },
                        isBanned = banned,
                        banReason = banDesc,
                        isGoldenId = UserProfileStorage.isGoldenId(context, su.userId),
                        maxPartySeats = UserProfileStorage.getMaxPartySeats(context, su.userId),
                        isPanelAuthorized = UserProfileStorage.canUserAccessPanel(context, su.userId)
                    )
                )
            }
        return result.distinctBy { it.uid }
    }

    fun collectLocalAgenciesSnapshot(): List<AgencyData> {
        val out = mutableListOf<AgencyData>()
        SocialAgencyStorage.getAllLocalAgencies(context).forEach { la ->
            out.add(
                AgencyData(
                    agencyId = la.agencyId,
                    agencyName = la.agencyName,
                    ownerUid = la.ownerUid.ifBlank { la.ownerPid },
                    ownerName = la.ownerName,
                    country = la.country,
                    commissionRate = la.commissionRate,
                    status = la.status,
                    hostCount = la.hostCount,
                    totalDiamondsEarned = la.monthlyTargetDiamonds,
                    parentOfficialPNumber = la.parentOfficialPNumber,
                    monthlyTargetDiamonds = la.monthlyTargetDiamonds,
                    monthlyTargetBeans = la.monthlyTargetBeans,
                    logoUrl = la.logoUrl
                )
            )
        }
        return out.distinctBy { it.agencyId }
    }

    fun collectLocalRoomsSnapshot(): List<VoiceRoomData> {
        val rooms = mutableListOf<VoiceRoomData>()
        LiveRoomStorage.getActiveRooms(context).forEach { live ->
            rooms.add(
                VoiceRoomData(
                    roomId = live.roomId,
                    hostUid = live.hostUserId,
                    hostName = live.hostName,
                    roomTitle = live.roomTitle,
                    country = live.countryName,
                    roomKind = "LIVE_VIDEO",
                    viewerCount = live.viewerCount,
                    seatGridCount = 8,
                    isLocked = live.isLocked
                )
            )
        }
        UserRoomStorage.allActiveRoomsFlow.value.forEach { party ->
            val kind = when (party.id) {
                UserRoomStorage.OFFICIAL_ROOM_CS_BD_ID -> "CS_OFFICIAL_ROOM"
                UserRoomStorage.OFFICIAL_ROOM_BD_CS_ID -> "OFFICIAL_ROOM"
                else -> when {
                    party.roomTag.equals("CS Official", ignoreCase = true) -> "CS_OFFICIAL_ROOM"
                    party.roomTag.equals("Official", ignoreCase = true) -> "OFFICIAL_ROOM"
                    else -> "PARTY"
                }
            }
            rooms.add(
                VoiceRoomData(
                    roomId = party.id.ifBlank { "party_${party.creatorUserId}" },
                    hostUid = party.creatorUserId,
                    hostName = party.creatorUserName,
                    roomTitle = party.title,
                    country = party.country,
                    roomKind = kind,
                    viewerCount = 0,
                    seatGridCount = party.seatCount,
                    isLocked = party.isLocked
                )
            )
        }
        return rooms.distinctBy { it.roomId }
    }

    fun collectLocalStoreItems(): List<com.example.admin.model.StoreItem> {
        return StoreCenterStorage.getAllItems(context)
            .filterNot { it.presetStyle.startsWith("SVIP_", ignoreCase = true) }
            .map { item ->
                val cat = when (item.category.uppercase()) {
                    "VEHICLE", "CARS", "CAR" -> StoreCategory.VEHICLE
                    "PROFILE" -> StoreCategory.PROFILE
                    "THEME" -> StoreCategory.THEME
                    "BUBBLE" -> StoreCategory.BUBBLE
                    "LUCKY_ID", "LUCKYID" -> StoreCategory.LUCKY_ID
                    else -> StoreCategory.FRAME
                }
                com.example.admin.model.StoreItem(
                    itemId = item.id,
                    category = cat,
                    name = item.name,
                    assetUrl = item.imageUrl ?: item.presetStyle,
                    durationDays = item.durationDays,
                    priceCoins = item.diamondPrice,
                    isActive = item.isActive
                )
            }
    }

    private fun mapStr(m: Map<String, Any?>, key: String, default: String? = null): String? {
        return when (val raw = m[key]) {
            null -> default
            is String -> raw
            is Number, is Boolean -> raw.toString()
            else -> default
        }
    }

    private fun mapLong(m: Map<String, Any?>, key: String, default: Long? = null): Long? {
        return when (val raw = m[key]) {
            null -> default
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull() ?: raw.trim().toDoubleOrNull()?.toLong() ?: default
            else -> default
        }
    }

    private fun mapInt(m: Map<String, Any?>, key: String, default: Int? = null): Int? {
        return mapLong(m, key)?.toInt() ?: default
    }

    private fun mapDouble(m: Map<String, Any?>, key: String, default: Double? = null): Double? {
        return when (val raw = m[key]) {
            null -> default
            is Number -> raw.toDouble()
            is String -> raw.trim().toDoubleOrNull() ?: default
            else -> default
        }
    }

    private fun mapBool(m: Map<String, Any?>, key: String, default: Boolean? = null): Boolean? {
        return when (val raw = m[key]) {
            null -> default
            is Boolean -> raw
            is Number -> raw.toLong() != 0L
            is String -> when (raw.trim().lowercase()) {
                "true", "1", "yes" -> true
                "false", "0", "no" -> false
                else -> default
            }
            else -> default
        }
    }

    private fun mapStringList(m: Map<String, Any?>, key: String): List<String> {
        val raw = m[key] as? List<*> ?: (m[key] as? Map<*, *>)?.values?.toList() ?: return emptyList()
        return raw.mapNotNull { it?.toString()?.takeIf { s -> s.isNotBlank() } }
    }

    private fun normalizeTxnType(rawType: String?): String {
        val clean = rawType?.trim()?.uppercase().orEmpty()
        if (clean in WalletTransactionTypes.ALLOWED_SET) return clean
        return when (clean) {
            "OWNER_ALLOCATE" -> WalletTransactionTypes.OWNER_ALLOCATION
            "ADMIN_ADJUST", "OWNER_ADJUST" -> WalletTransactionTypes.OWNER_ADJUSTMENT
            "USER_SEND", "SELLER_ADD", "SELLER_TRANSFER" -> WalletTransactionTypes.SELLER_DISTRIBUTION
            "REVERSAL" -> WalletTransactionTypes.AUTHORIZED_REVERSAL
            else -> WalletTransactionTypes.SELLER_DISTRIBUTION
        }
    }

    fun startListeners(
        onUsers: (List<UserProfileData>) -> Unit,
        onStaff: (List<AdminStaffMember>) -> Unit,
        onAgencies: (List<AgencyData>) -> Unit,
        onDiamondSellers: (List<SellerAccount>) -> Unit,
        onCoinSellers: (List<SellerAccount>) -> Unit,
        onDiamondTxns: (List<SellerTransaction>) -> Unit,
        onCoinTxns: (List<SellerTransaction>) -> Unit,
        onPayments: (List<PaymentRecord>) -> Unit,
        onTickets: (List<SupportTicket>) -> Unit,
        onAuditLogs: (List<AuditLogEntry>) -> Unit,
        onSyncError: (String) -> Unit,
        onStoreItems: (List<com.example.admin.model.StoreItem>) -> Unit = {},
        onGiftItems: (List<VirtualGiftItem>) -> Unit = {},
        onBadges: (List<BadgeItem>) -> Unit = {},
        onBanners: (List<BannerItem>) -> Unit = {},
        onEvents: (List<PlatformEventItem>) -> Unit = {},
        onGiveawayGrants: (List<GiveawayGrantRecord>) -> Unit = {},
        onAccessFrames: (List<AccessFrameItem>) -> Unit = {},
        onGameConfigs: (List<GameConfig>) -> Unit = {}
    ) {
        stopListeners()

        // 1. Primary RTDB Listeners (Singapore asia-southeast1)
        if (FirebaseServiceBridge.resolveRealtimeDatabase(context) != null) {
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "users", { children ->
                val remote = children.mapNotNull { (id, m) ->
                    val uid = mapStr(m, "userId") ?: id
                    val name = mapStr(m, "username") ?: return@mapNotNull null
                    val remotePid = mapStr(m, "displayUserId")?.takeIf { it.isNotBlank() }
                        ?: mapStr(m, "pid")?.takeIf { it.isNotBlank() }
                        ?: UserProfileStorage.getDisplayUserId(context, uid)
                    UserProfileData(
                        uid = uid,
                        pid = remotePid,
                        displayName = mapStr(m, "displayName") ?: name,
                        username = name,
                        email = mapStr(m, "email") ?: mapStr(m, "authId") ?: "",
                        country = mapStr(m, "country") ?: "Bangladesh",
                        countryFlag = mapStr(m, "countryFlag") ?: "🇧🇩",
                        avatarUri = mapStr(m, "avatarUrl") ?: mapStr(m, "profileImageUri"),
                        isOnline = mapBool(m, "isOnline", false) ?: false,
                        level = mapInt(m, "userLevel", 1) ?: 1,
                        vipLevel = mapInt(m, "vipLevel", 0) ?: 0,
                        svipLevel = mapInt(m, "svipLevel", 0) ?: 0,
                        coinBalance = mapLong(m, "coins", 0L) ?: 0L,
                        diamondBalance = mapLong(m, "diamonds", 0L) ?: 0L,
                        beansBalance = mapLong(m, "beans", 0L) ?: 0L,
                        agencyId = mapStr(m, "agencyId"),
                        isBanned = mapBool(m, "isBanned", false) ?: false,
                        isRestricted = mapBool(m, "isRestricted", false) ?: false,
                        isGoldenId = mapBool(m, "isGoldenId", UserProfileStorage.isGoldenId(context, uid))
                            ?: UserProfileStorage.isGoldenId(context, uid),
                        maxPartySeats = mapInt(m, "maxPartySeats", UserProfileStorage.getMaxPartySeats(context, uid))
                            ?: UserProfileStorage.getMaxPartySeats(context, uid),
                        isPanelAuthorized = mapBool(m, "isPanelAuthorized", false) ?: false
                    )
                }
                if (remote.isNotEmpty()) {
                    onUsers((remote + collectLocalUsersSnapshot()).distinctBy { it.uid })
                }
            }, onSyncError)

            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "admin_staff", { children ->
                val staff = children.mapNotNull { (id, m) ->
                    val role = AdminRole.fromStringOrNull(mapStr(m, "role")) ?: return@mapNotNull null
                    val rawPerms = mapStringList(m, "customPermissions")
                    val customPerms = if (m.containsKey("customPermissions")) {
                        rawPerms.mapNotNull { p -> AdminPermission.entries.firstOrNull { it.name == p } }.toSet()
                    } else null
                    val parsed = AdminStaffMember(
                        uid = mapStr(m, "adminUid") ?: mapStr(m, "uid") ?: id,
                        email = mapStr(m, "email") ?: "",
                        userPid = mapStr(m, "userPid") ?: "",
                        displayName = mapStr(m, "displayName") ?: id,
                        role = role,
                        assignedCountry = mapStr(m, "assignedCountry") ?: "Bangladesh",
                        assignedAgencyId = mapStr(m, "assignedAgencyId") ?: "",
                        status = mapStr(m, "status") ?: "ACTIVE",
                        assignedByUid = mapStr(m, "assignedByUid") ?: "",
                        updatedAtMs = mapLong(m, "updatedAt", System.currentTimeMillis()) ?: System.currentTimeMillis(),
                        customPermissions = customPerms,
                        passwordHash = mapStr(m, "passwordHash") ?: "",
                        staffBadgeTitle = mapStr(m, "staffBadgeTitle") ?: "",
                        staffBadgeUri = mapStr(m, "staffBadgeUri")?.ifBlank { null },
                        canGiveFrames = mapBool(m, "canGiveFrames", false) ?: false,
                        grantedAccessFrameIds = mapStringList(m, "grantedAccessFrameIds"),
                        pNumber = normalizePNumber(mapStr(m, "pNumber").orEmpty()),
                        customCommissionRate = mapDouble(m, "customCommissionRate", -1.0) ?: -1.0
                    )
                    com.example.admin.auth.AdminAuthService.updateLocalStaffRecord(context, parsed)
                    parsed
                }
                onStaff((staff + com.example.admin.auth.AdminAuthService.loadLocalStaffMembers(context)).distinctBy { it.uid })
            })

            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "agencies", { children ->
                val list = children.mapNotNull { (id, m) ->
                    val monthlyDia = mapLong(m, "monthlyTargetDiamonds", 0L)
                        ?: mapLong(m, "totalDiamondsEarned", 0L)
                        ?: 0L
                    AgencyData(
                        agencyId = mapStr(m, "agencyId") ?: id,
                        agencyName = mapStr(m, "agencyName") ?: id,
                        ownerUid = mapStr(m, "ownerUid") ?: "",
                        ownerName = mapStr(m, "ownerName") ?: "",
                        country = mapStr(m, "country") ?: "Bangladesh",
                        commissionRate = mapDouble(m, "commissionRate", 0.18) ?: 0.18,
                        status = mapStr(m, "status") ?: "ACTIVE",
                        hostCount = mapInt(m, "hostCount", 0) ?: 0,
                        totalDiamondsEarned = monthlyDia,
                        parentOfficialPNumber = normalizePNumber(mapStr(m, "parentOfficialPNumber").orEmpty()),
                        parentOfficialUid = mapStr(m, "parentOfficialUid") ?: "",
                        monthlyTargetDiamonds = monthlyDia,
                        monthlyTargetBeans = mapLong(m, "monthlyTargetBeans", 0L) ?: 0L,
                        logoUrl = mapStr(m, "logoUrl")?.ifBlank { null }
                    )
                }
                if (list.isNotEmpty()) onAgencies((list + collectLocalAgenciesSnapshot()).distinctBy { it.agencyId })
            })

            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "diamond_sellers", { children ->
                onDiamondSellers(children.mapNotNull { (id, m) -> parseRtdbSeller(id, m, SellerCurrency.DIAMOND) })
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "coin_sellers", { children ->
                onCoinSellers(children.mapNotNull { (id, m) -> parseRtdbSeller(id, m, SellerCurrency.COIN) })
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "diamond_transactions", { children ->
                onDiamondTxns(children.mapNotNull { (id, m) -> parseRtdbSellerTxn(id, m, SellerCurrency.DIAMOND) })
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "coin_transactions", { children ->
                onCoinTxns(children.mapNotNull { (id, m) -> parseRtdbSellerTxn(id, m, SellerCurrency.COIN) })
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "payments", { children ->
                val list = children.mapNotNull { (id, m) ->
                    PaymentRecord(
                        paymentId = mapStr(m, "paymentId") ?: id,
                        targetUid = mapStr(m, "targetUid") ?: "",
                        targetName = mapStr(m, "targetName") ?: "",
                        amount = mapDouble(m, "amount", 0.0) ?: 0.0,
                        currency = mapStr(m, "currency") ?: "BDT",
                        method = mapStr(m, "method") ?: "Official Transfer",
                        status = mapStr(m, "status") ?: "SUCCESSFUL",
                        reason = mapStr(m, "reason") ?: "",
                        timestamp = mapLong(m, "timestamp", System.currentTimeMillis()) ?: System.currentTimeMillis()
                    )
                }.sortedByDescending { it.timestamp }
                onPayments(list)
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "support_tickets", { children ->
                val list = children.mapNotNull { (id, m) ->
                    SupportTicket(
                        ticketId = mapStr(m, "ticketId") ?: id,
                        userUid = mapStr(m, "userUid") ?: "",
                        userName = mapStr(m, "userName") ?: "",
                        country = mapStr(m, "country") ?: "Bangladesh",
                        subject = mapStr(m, "subject") ?: "",
                        message = mapStr(m, "message") ?: "",
                        reply = mapStr(m, "reply") ?: "",
                        assignedToUid = mapStr(m, "assignedToUid") ?: "",
                        status = mapStr(m, "status") ?: "OPEN",
                        updatedAtMs = mapLong(m, "updatedAt", System.currentTimeMillis()) ?: System.currentTimeMillis()
                    )
                }.sortedByDescending { it.updatedAtMs }
                onTickets(list)
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "audit_logs", { children ->
                val list = children.mapNotNull { (id, m) ->
                    val role = AdminRole.fromStringOrNull(mapStr(m, "adminRole")) ?: AdminRole.OWNER
                    AuditLogEntry(
                        logId = mapStr(m, "logId") ?: id,
                        adminRole = role,
                        adminUid = mapStr(m, "adminUid") ?: "",
                        action = mapStr(m, "action") ?: "",
                        targetEntity = mapStr(m, "targetEntity") ?: "",
                        details = mapStr(m, "details") ?: "",
                        country = mapStr(m, "country") ?: "GLOBAL",
                        result = mapStr(m, "result") ?: "SUCCESS",
                        timestamp = mapLong(m, "timestamp", System.currentTimeMillis()) ?: System.currentTimeMillis(),
                        signatureHash = mapStr(m, "signatureHash") ?: ""
                    )
                }.sortedByDescending { it.timestamp }
                onAuditLogs(list)
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "deleted_store_ids", { children ->
                StoreCenterStorage.replaceDeletedIdsFromRemote(context, children.keys)
                onStoreItems(collectLocalStoreItems())
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "svip_configs", { children ->
                VipSystem.applyRemoteSvipConfigs(context, children)
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "store_items", { children ->
                val remoteUiItems = children.mapNotNull { (id, m) ->
                    val name = mapStr(m, "name") ?: return@mapNotNull null
                    val catRaw = (mapStr(m, "category") ?: "FRAME").uppercase()
                    val durationDays = mapInt(m, "durationDays", 7) ?: 7
                    val price = mapLong(m, "priceCoins", 0L) ?: 0L
                    com.example.ui.storage.StoreItem(
                        id = mapStr(m, "itemId") ?: id,
                        category = catRaw,
                        name = name,
                        durationText = mapStr(m, "durationText") ?: if (durationDays <= 0) "PERMANENT" else "$durationDays DAYS",
                        durationDays = durationDays,
                        coinPrice = price,
                        diamondPrice = price,
                        imageUrl = mapStr(m, "imageUrl")?.ifBlank { null } ?: mapStr(m, "assetUrl")?.ifBlank { null },
                        presetStyle = mapStr(m, "presetStyle") ?: "CUSTOM_FRAME",
                        isActive = mapBool(m, "isActive", true) ?: true,
                        description = mapStr(m, "description") ?: ""
                    )
                }
                StoreCenterStorage.replaceDynamicItemsFromRemote(context, remoteUiItems)
                onStoreItems(collectLocalStoreItems())
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "virtual_gifts", { children ->
                val gifts = children.mapNotNull { (id, m) ->
                    VirtualGiftItem(
                        giftId = mapStr(m, "giftId") ?: id,
                        name = mapStr(m, "name") ?: return@mapNotNull null,
                        category = mapStr(m, "category") ?: "Popular",
                        priceDiamonds = mapLong(m, "priceDiamonds", 99L) ?: 99L,
                        effectLabel = mapStr(m, "effectLabel") ?: "Animated Gift",
                        isEnabled = mapBool(m, "isEnabled", true) ?: true,
                        emoji = mapStr(m, "emoji") ?: "🎁",
                        imageUri = mapStr(m, "imageUri") ?: "",
                        videoUri = mapStr(m, "videoUri") ?: ""
                    )
                }
                DynamicGiftStorage.replaceFromRemote(context, gifts)
                onGiftItems(gifts)
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "badges", { children ->
                val remoteBadges = children.mapNotNull { (id, m) ->
                    BadgeItem(
                        badgeId = mapStr(m, "badgeId") ?: id,
                        title = mapStr(m, "title") ?: return@mapNotNull null,
                        category = mapStr(m, "category") ?: "Official",
                        description = mapStr(m, "description") ?: "",
                        glowHex = mapStr(m, "glowHex") ?: "#FFD700",
                        isEnabled = mapBool(m, "isEnabled", true) ?: true
                    )
                }
                val defaults = UserProfileStorage.availablePlatformBadges.map {
                    BadgeItem(it.id, it.title, it.category, it.description, it.glowColorHex, true)
                }
                val mergedBadges = (remoteBadges + defaults).distinctBy { it.badgeId }
                UserProfileStorage.registerWebPanelBadges(
                    mergedBadges.filter { it.isEnabled }.map {
                        PlatformBadge(it.badgeId, it.title, it.category, it.description, it.glowHex)
                    }
                )
                onBadges(mergedBadges)
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "deleted_banner_ids", { children ->
                DynamicBannerStorage.replaceDeletedBannerIdsFromRemote(context, children.keys)
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "banners", { children ->
                val bannerItems = mutableListOf<BannerItem>()
                val managedEntries = mutableListOf<ManagedBannerEntry>()
                children.forEach { (id, m) ->
                    val bId = mapStr(m, "bannerId") ?: id
                    val title = mapStr(m, "title") ?: ""
                    val scope = mapStr(m, "countryScope") ?: "ALL"
                    val img = mapStr(m, "imageUrl")?.ifBlank { null } ?: mapStr(m, "imageUri") ?: ""
                    val active = mapBool(m, "isActive", true) ?: true
                    val slotName = mapStr(m, "slot") ?: mapStr(m, "targetRoute") ?: "LIVE_PARTY_TOP"
                    bannerItems.add(
                        BannerItem(
                            bannerId = bId,
                            title = title,
                            countryScope = scope,
                            targetRoute = slotName,
                            imageUrl = img,
                            priority = mapInt(m, "priority", 1) ?: 1,
                            isActive = active
                        )
                    )
                    if (active) {
                        val slot = BannerSlot.entries.firstOrNull { it.name == slotName } ?: BannerSlot.LIVE_PARTY_TOP
                        managedEntries.add(
                            ManagedBannerEntry(
                                id = bId,
                                title = title.ifBlank { slot.label },
                                slot = slot,
                                imageUri = img,
                                countryScope = scope,
                                createdAtMs = mapLong(m, "createdAtMs", System.currentTimeMillis()) ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
                DynamicBannerStorage.replaceFromRemote(context, managedEntries)
                onBanners(bannerItems)
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "events", { children ->
                onEvents(children.mapNotNull { (id, m) ->
                    PlatformEventItem(
                        eventId = mapStr(m, "eventId") ?: id,
                        title = mapStr(m, "title") ?: "",
                        description = mapStr(m, "description") ?: "",
                        countryScope = mapStr(m, "countryScope") ?: "ALL",
                        rewardSummary = mapStr(m, "rewardSummary") ?: "",
                        startMs = mapLong(m, "startMs", System.currentTimeMillis()) ?: System.currentTimeMillis(),
                        endMs = mapLong(m, "endMs", System.currentTimeMillis() + 7L * 86_400_000L) ?: (System.currentTimeMillis() + 7L * 86_400_000L),
                        isActive = mapBool(m, "isActive", true) ?: true
                    )
                })
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "giveaways", { children ->
                val grants = children.mapNotNull { (id, m) ->
                    val type = GiveawayTargetType.entries.firstOrNull { it.name == mapStr(m, "targetType") }
                        ?: GiveawayTargetType.USER_BADGE
                    GiveawayGrantRecord(
                        grantId = mapStr(m, "grantId") ?: id,
                        targetType = type,
                        targetUserId = mapStr(m, "targetUserId") ?: return@mapNotNull null,
                        title = mapStr(m, "title") ?: "Special Reward",
                        imageUri = mapStr(m, "imageUri") ?: "",
                        durationLabel = mapStr(m, "durationLabel") ?: "Unlimited",
                        expiresAtMs = mapLong(m, "expiresAtMs", -1L) ?: -1L,
                        grantedByUid = mapStr(m, "grantedByUid") ?: "",
                        grantedByRole = mapStr(m, "grantedByRole") ?: "",
                        sourceAccessFrameId = mapStr(m, "sourceAccessFrameId")?.ifBlank { null },
                        createdAtMs = mapLong(m, "createdAtMs", System.currentTimeMillis()) ?: System.currentTimeMillis(),
                        isRevoked = mapBool(m, "isRevoked", false) ?: false
                    )
                }.sortedByDescending { it.createdAtMs }
                GiveawayStorage.replaceGrantsFromRemote(context, grants)
                onGiveawayGrants(GiveawayStorage.getGiveawayGrants(context))
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "access_frames", { children ->
                val frames = children.mapNotNull { (id, m) ->
                    AccessFrameItem(
                        frameId = mapStr(m, "frameId") ?: id,
                        title = mapStr(m, "title") ?: "Access Frame",
                        imageUri = mapStr(m, "imageUri") ?: return@mapNotNull null,
                        createdByUid = mapStr(m, "createdByUid") ?: "",
                        createdAtMs = mapLong(m, "createdAtMs", System.currentTimeMillis()) ?: System.currentTimeMillis()
                    )
                }.sortedByDescending { it.createdAtMs }
                GiveawayStorage.replaceAccessFramesFromRemote(context, frames)
                onAccessFrames(GiveawayStorage.getAccessFrames(context))
            })
            rtdbUnsubscribers += FirebaseServiceBridge.observeRtdbChildren(context, "game_configs", { children ->
                val remoteGames = children.mapNotNull { (id, m) ->
                    val gid = mapStr(m, "gameId") ?: id
                    val title = mapStr(m, "title") ?: return@mapNotNull null
                    GameConfig(
                        gameId = gid,
                        title = title,
                        isEnabled = mapBool(m, "isEnabled", true) ?: true,
                        houseRtpPercent = mapDouble(m, "houseRtpPercent", 65.0) ?: 65.0,
                        minBet = mapLong(m, "minBet", 20L) ?: 20L,
                        maxBet = mapLong(m, "maxBet", 100_000L) ?: 100_000L,
                        iconUrl = mapStr(m, "iconUrl") ?: "",
                        gameUrl = mapStr(m, "gameUrl") ?: "",
                        screenHeightFraction = (mapDouble(m, "screenHeightFraction", 0.78) ?: 0.78).toFloat(),
                        isCustom = mapBool(m, "isCustom", false) ?: false
                    )
                }
                if (remoteGames.isNotEmpty()) {
                    onGameConfigs(DynamicGameStorage.replaceFromRemote(context, remoteGames))
                }
            })
        }

        // 2. Secondary Firestore fallback/mirror listeners
        if (db == null) return

        registrations += db.collection("users").addSnapshotListener { snap, err ->
            if (err != null) {
                onSyncError(AdminFirestoreHelper.handleFirestoreError(err, "list", "users"))
                return@addSnapshotListener
            }
            try {
                if (snap != null && !snap.isEmpty) {
                    val remote = snap.documents.mapNotNull { d ->
                        try {
                            val uid = AdminFirestoreHelper.safeStr(d, "userId") ?: d.id
                            val name = AdminFirestoreHelper.safeStr(d, "username") ?: return@mapNotNull null
                            val remotePid = AdminFirestoreHelper.safeStr(d, "displayUserId")?.takeIf { it.isNotBlank() }
                                ?: AdminFirestoreHelper.safeStr(d, "pid")?.takeIf { it.isNotBlank() }
                                ?: UserProfileStorage.getDisplayUserId(context, uid)
                            UserProfileData(
                                uid = uid,
                                pid = remotePid,
                                displayName = AdminFirestoreHelper.safeStr(d, "displayName") ?: name,
                                username = name,
                                email = AdminFirestoreHelper.safeStr(d, "email") ?: "",
                                country = AdminFirestoreHelper.safeStr(d, "country") ?: "Bangladesh",
                                countryFlag = AdminFirestoreHelper.safeStr(d, "countryFlag") ?: "🇧🇩",
                                avatarUri = AdminFirestoreHelper.safeStr(d, "avatarUrl") ?: AdminFirestoreHelper.safeStr(d, "profileImageUri"),
                                isOnline = AdminFirestoreHelper.safeBool(d, "isOnline", false) ?: false,
                                level = AdminFirestoreHelper.safeInt(d, "userLevel", 1) ?: 1,
                                vipLevel = AdminFirestoreHelper.safeInt(d, "vipLevel", 0) ?: 0,
                                svipLevel = AdminFirestoreHelper.safeInt(d, "svipLevel", 0) ?: 0,
                                coinBalance = AdminFirestoreHelper.safeLong(d, "coins", 0L) ?: 0L,
                                diamondBalance = AdminFirestoreHelper.safeLong(d, "diamonds", 0L) ?: 0L,
                                beansBalance = AdminFirestoreHelper.safeLong(d, "beans", 0L) ?: 0L,
                                agencyId = AdminFirestoreHelper.safeStr(d, "agencyId"),
                                isBanned = AdminFirestoreHelper.safeBool(d, "isBanned", false) ?: false,
                                isRestricted = AdminFirestoreHelper.safeBool(d, "isRestricted", false) ?: false,
                                isGoldenId = AdminFirestoreHelper.safeBool(d, "isGoldenId", UserProfileStorage.isGoldenId(context, uid))
                                    ?: UserProfileStorage.isGoldenId(context, uid),
                                maxPartySeats = AdminFirestoreHelper.safeInt(d, "maxPartySeats", UserProfileStorage.getMaxPartySeats(context, uid))
                                    ?: UserProfileStorage.getMaxPartySeats(context, uid)
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    onUsers((remote + collectLocalUsersSnapshot()).distinctBy { it.uid })
                }
            } catch (_: Throwable) {
            }
        }

        registrations += db.collection("admin_staff").addSnapshotListener { snap, err ->
            if (err != null) {
                AdminFirestoreHelper.handleFirestoreError(err, "list", "admin_staff")
                return@addSnapshotListener
            }
            try {
                if (snap != null) {
                    val staff = snap.documents.mapNotNull { d ->
                        try {
                            val role = AdminRole.fromStringOrNull(AdminFirestoreHelper.safeStr(d, "role")) ?: return@mapNotNull null
                            val rawPerms = AdminFirestoreHelper.safeStringList(d, "customPermissions")
                            val customPerms = rawPerms.takeIf { d.contains("customPermissions") }?.mapNotNull { name ->
                                AdminPermission.entries.firstOrNull { it.name == name }
                            }?.toSet()
                            val grantedFrames = AdminFirestoreHelper.safeStringList(d, "grantedAccessFrameIds")
                            val parsed = AdminStaffMember(
                                uid = AdminFirestoreHelper.safeStr(d, "adminUid") ?: d.id,
                                email = AdminFirestoreHelper.safeStr(d, "email") ?: "",
                                userPid = AdminFirestoreHelper.safeStr(d, "userPid") ?: "",
                                displayName = AdminFirestoreHelper.safeStr(d, "displayName") ?: d.id,
                                role = role,
                                assignedCountry = AdminFirestoreHelper.safeStr(d, "assignedCountry") ?: "Bangladesh",
                                assignedAgencyId = AdminFirestoreHelper.safeStr(d, "assignedAgencyId") ?: "",
                                status = AdminFirestoreHelper.safeStr(d, "status") ?: "ACTIVE",
                                assignedByUid = AdminFirestoreHelper.safeStr(d, "assignedByUid") ?: "",
                                updatedAtMs = AdminFirestoreHelper.safeLong(d, "updatedAt", System.currentTimeMillis()) ?: System.currentTimeMillis(),
                                customPermissions = customPerms,
                                passwordHash = AdminFirestoreHelper.safeStr(d, "passwordHash") ?: "",
                                staffBadgeTitle = AdminFirestoreHelper.safeStr(d, "staffBadgeTitle") ?: "",
                                staffBadgeUri = AdminFirestoreHelper.safeStr(d, "staffBadgeUri")?.ifBlank { null },
                                canGiveFrames = AdminFirestoreHelper.safeBool(d, "canGiveFrames", false) ?: false,
                                grantedAccessFrameIds = grantedFrames,
                                pNumber = normalizePNumber(AdminFirestoreHelper.safeStr(d, "pNumber").orEmpty()),
                                customCommissionRate = AdminFirestoreHelper.safeDouble(d, "customCommissionRate", -1.0) ?: -1.0
                            )
                            com.example.admin.auth.AdminAuthService.updateLocalStaffRecord(context, parsed)
                            parsed
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    val mergedStaff = (staff + com.example.admin.auth.AdminAuthService.loadLocalStaffMembers(context))
                        .distinctBy { it.uid }
                    onStaff(mergedStaff)
                }
            } catch (_: Throwable) {
            }
        }

        registrations += db.collection("agencies").addSnapshotListener { snap, err ->
            if (err != null) {
                AdminFirestoreHelper.handleFirestoreError(err, "list", "agencies")
                return@addSnapshotListener
            }
            try {
                if (snap != null) {
                    val list = snap.documents.mapNotNull { d ->
                        try {
                            val id = AdminFirestoreHelper.safeStr(d, "agencyId") ?: d.id
                            val monthlyDia = AdminFirestoreHelper.safeLong(d, "monthlyTargetDiamonds", 0L)
                                ?: AdminFirestoreHelper.safeLong(d, "totalDiamondsEarned", 0L)
                                ?: 0L
                            AgencyData(
                                agencyId = id,
                                agencyName = AdminFirestoreHelper.safeStr(d, "agencyName") ?: id,
                                ownerUid = AdminFirestoreHelper.safeStr(d, "ownerUid") ?: "",
                                ownerName = AdminFirestoreHelper.safeStr(d, "ownerName") ?: "",
                                country = AdminFirestoreHelper.safeStr(d, "country") ?: "Bangladesh",
                                commissionRate = AdminFirestoreHelper.safeDouble(d, "commissionRate", 0.18) ?: 0.18,
                                status = AdminFirestoreHelper.safeStr(d, "status") ?: "ACTIVE",
                                hostCount = AdminFirestoreHelper.safeInt(d, "hostCount", 0) ?: 0,
                                totalDiamondsEarned = monthlyDia,
                                parentOfficialPNumber = normalizePNumber(AdminFirestoreHelper.safeStr(d, "parentOfficialPNumber").orEmpty()),
                                parentOfficialUid = AdminFirestoreHelper.safeStr(d, "parentOfficialUid") ?: "",
                                monthlyTargetDiamonds = monthlyDia,
                                monthlyTargetBeans = AdminFirestoreHelper.safeLong(d, "monthlyTargetBeans", 0L) ?: 0L,
                                logoUrl = AdminFirestoreHelper.safeStr(d, "logoUrl")?.ifBlank { null }
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    onAgencies((list + collectLocalAgenciesSnapshot()).distinctBy { it.agencyId })
                }
            } catch (_: Throwable) {
            }
        }

        registrations += db.collection("diamond_sellers").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    onDiamondSellers(snap.documents.mapNotNull { parseSellerDoc(it, SellerCurrency.DIAMOND) })
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("coin_sellers").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    onCoinSellers(snap.documents.mapNotNull { parseSellerDoc(it, SellerCurrency.COIN) })
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("diamond_transactions").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    onDiamondTxns(snap.documents.mapNotNull { parseSellerTxn(it, SellerCurrency.DIAMOND) })
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("coin_transactions").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    onCoinTxns(snap.documents.mapNotNull { parseSellerTxn(it, SellerCurrency.COIN) })
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("payments").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    val list = snap.documents.mapNotNull { d ->
                        try {
                            PaymentRecord(
                                paymentId = AdminFirestoreHelper.safeStr(d, "paymentId") ?: d.id,
                                targetUid = AdminFirestoreHelper.safeStr(d, "targetUid") ?: "",
                                targetName = AdminFirestoreHelper.safeStr(d, "targetName") ?: "",
                                amount = AdminFirestoreHelper.safeDouble(d, "amount", 0.0) ?: 0.0,
                                currency = AdminFirestoreHelper.safeStr(d, "currency") ?: "BDT",
                                method = AdminFirestoreHelper.safeStr(d, "method") ?: "Official Transfer",
                                status = AdminFirestoreHelper.safeStr(d, "status") ?: "SUCCESSFUL",
                                reason = AdminFirestoreHelper.safeStr(d, "reason") ?: "",
                                timestamp = AdminFirestoreHelper.safeLong(d, "timestamp", System.currentTimeMillis()) ?: System.currentTimeMillis()
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }.sortedByDescending { it.timestamp }
                    onPayments(list)
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("support_tickets").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    val list = snap.documents.mapNotNull { d ->
                        try {
                            SupportTicket(
                                ticketId = AdminFirestoreHelper.safeStr(d, "ticketId") ?: d.id,
                                userUid = AdminFirestoreHelper.safeStr(d, "userUid") ?: "",
                                userName = AdminFirestoreHelper.safeStr(d, "userName") ?: "",
                                country = AdminFirestoreHelper.safeStr(d, "country") ?: "Bangladesh",
                                subject = AdminFirestoreHelper.safeStr(d, "subject") ?: "",
                                message = AdminFirestoreHelper.safeStr(d, "message") ?: "",
                                reply = AdminFirestoreHelper.safeStr(d, "reply") ?: "",
                                assignedToUid = AdminFirestoreHelper.safeStr(d, "assignedToUid") ?: "",
                                status = AdminFirestoreHelper.safeStr(d, "status") ?: "OPEN",
                                updatedAtMs = AdminFirestoreHelper.safeLong(d, "updatedAt", System.currentTimeMillis()) ?: System.currentTimeMillis()
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }.sortedByDescending { it.updatedAtMs }
                    onTickets(list)
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("audit_logs").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    val list = snap.documents.mapNotNull { d ->
                        try {
                            val role = AdminRole.fromStringOrNull(AdminFirestoreHelper.safeStr(d, "adminRole")) ?: AdminRole.OWNER
                            AuditLogEntry(
                                logId = AdminFirestoreHelper.safeStr(d, "logId") ?: d.id,
                                adminRole = role,
                                adminUid = AdminFirestoreHelper.safeStr(d, "adminUid") ?: "",
                                action = AdminFirestoreHelper.safeStr(d, "action") ?: "",
                                targetEntity = AdminFirestoreHelper.safeStr(d, "targetEntity") ?: "",
                                details = AdminFirestoreHelper.safeStr(d, "details") ?: "",
                                country = AdminFirestoreHelper.safeStr(d, "country") ?: "GLOBAL",
                                result = AdminFirestoreHelper.safeStr(d, "result") ?: "SUCCESS",
                                timestamp = AdminFirestoreHelper.safeLong(d, "timestamp", System.currentTimeMillis()) ?: System.currentTimeMillis(),
                                signatureHash = AdminFirestoreHelper.safeStr(d, "signatureHash") ?: ""
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }.sortedByDescending { it.timestamp }
                    onAuditLogs(list)
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("store_items").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    val remoteItems = snap.documents.mapNotNull { d ->
                        try {
                            val itemId = AdminFirestoreHelper.safeStr(d, "itemId") ?: d.id
                            val name = AdminFirestoreHelper.safeStr(d, "name") ?: return@mapNotNull null
                            val catRaw = AdminFirestoreHelper.safeStr(d, "category")?.uppercase() ?: "FRAME"
                            val cat = when (catRaw) {
                                "VEHICLE", "CARS", "CAR" -> StoreCategory.VEHICLE
                                "PROFILE" -> StoreCategory.PROFILE
                                "THEME" -> StoreCategory.THEME
                                "BUBBLE" -> StoreCategory.BUBBLE
                                "LUCKY_ID", "LUCKYID" -> StoreCategory.LUCKY_ID
                                else -> StoreCategory.FRAME
                            }
                            com.example.admin.model.StoreItem(
                                itemId = itemId,
                                category = cat,
                                name = name,
                                assetUrl = AdminFirestoreHelper.safeStr(d, "assetUrl") ?: AdminFirestoreHelper.safeStr(d, "presetStyle") ?: "",
                                durationDays = AdminFirestoreHelper.safeInt(d, "durationDays", 7) ?: 7,
                                priceCoins = AdminFirestoreHelper.safeLong(d, "priceCoins", 0L) ?: 0L,
                                isActive = AdminFirestoreHelper.safeBool(d, "isActive", true) ?: true
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    onStoreItems((remoteItems + collectLocalStoreItems()).distinctBy { it.itemId })
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("virtual_gifts").addSnapshotListener { snap, err ->
            if (err == null && snap != null && !snap.isEmpty) {
                try {
                    val gifts = snap.documents.mapNotNull { d ->
                        try {
                            VirtualGiftItem(
                                giftId = AdminFirestoreHelper.safeStr(d, "giftId") ?: d.id,
                                name = AdminFirestoreHelper.safeStr(d, "name") ?: return@mapNotNull null,
                                category = AdminFirestoreHelper.safeStr(d, "category") ?: "Popular",
                                priceDiamonds = AdminFirestoreHelper.safeLong(d, "priceDiamonds", 99L) ?: 99L,
                                effectLabel = AdminFirestoreHelper.safeStr(d, "effectLabel") ?: "Animated Gift",
                                isEnabled = AdminFirestoreHelper.safeBool(d, "isEnabled", true) ?: true,
                                emoji = AdminFirestoreHelper.safeStr(d, "emoji") ?: "🎁",
                                imageUri = AdminFirestoreHelper.safeStr(d, "imageUri") ?: "",
                                videoUri = AdminFirestoreHelper.safeStr(d, "videoUri") ?: ""
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    DynamicGiftStorage.replaceFromRemote(context, gifts)
                    onGiftItems(gifts)
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("badges").addSnapshotListener { snap, err ->
            if (err == null && snap != null && !snap.isEmpty) {
                try {
                    val badgeList = snap.documents.mapNotNull { d ->
                        try {
                            BadgeItem(
                                badgeId = AdminFirestoreHelper.safeStr(d, "badgeId") ?: d.id,
                                title = AdminFirestoreHelper.safeStr(d, "title") ?: return@mapNotNull null,
                                category = AdminFirestoreHelper.safeStr(d, "category") ?: "Official",
                                description = AdminFirestoreHelper.safeStr(d, "description") ?: "",
                                glowHex = AdminFirestoreHelper.safeStr(d, "glowHex") ?: "#FFD700",
                                isEnabled = AdminFirestoreHelper.safeBool(d, "isEnabled", true) ?: true
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    UserProfileStorage.registerWebPanelBadges(
                        badgeList.filter { it.isEnabled }.map {
                            PlatformBadge(
                                id = it.badgeId,
                                title = it.title,
                                category = it.category,
                                description = it.description,
                                glowColorHex = it.glowHex
                            )
                        }
                    )
                    onBadges(badgeList)
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("banners").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    val bannerList = snap.documents.mapNotNull { d ->
                        try {
                            BannerItem(
                                bannerId = AdminFirestoreHelper.safeStr(d, "bannerId") ?: d.id,
                                title = AdminFirestoreHelper.safeStr(d, "title") ?: "",
                                countryScope = AdminFirestoreHelper.safeStr(d, "countryScope") ?: "ALL",
                                targetRoute = AdminFirestoreHelper.safeStr(d, "targetRoute") ?: "HOME",
                                imageUrl = AdminFirestoreHelper.safeStr(d, "imageUrl") ?: "",
                                priority = AdminFirestoreHelper.safeInt(d, "priority", 1) ?: 1,
                                isActive = AdminFirestoreHelper.safeBool(d, "isActive", true) ?: true
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    onBanners(bannerList)
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("events").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    val eventList = snap.documents.mapNotNull { d ->
                        try {
                            PlatformEventItem(
                                eventId = AdminFirestoreHelper.safeStr(d, "eventId") ?: d.id,
                                title = AdminFirestoreHelper.safeStr(d, "title") ?: "",
                                description = AdminFirestoreHelper.safeStr(d, "description") ?: "",
                                countryScope = AdminFirestoreHelper.safeStr(d, "countryScope") ?: "ALL",
                                rewardSummary = AdminFirestoreHelper.safeStr(d, "rewardSummary") ?: "",
                                startMs = AdminFirestoreHelper.safeLong(d, "startMs", System.currentTimeMillis()) ?: System.currentTimeMillis(),
                                endMs = AdminFirestoreHelper.safeLong(d, "endMs", System.currentTimeMillis() + 7L * 86_400_000L) ?: (System.currentTimeMillis() + 7L * 86_400_000L),
                                isActive = AdminFirestoreHelper.safeBool(d, "isActive", true) ?: true
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    onEvents(eventList)
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("giveaways").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    val grants = snap.documents.mapNotNull { d ->
                        try {
                            val type = GiveawayTargetType.entries.firstOrNull {
                                it.name == AdminFirestoreHelper.safeStr(d, "targetType")
                            } ?: GiveawayTargetType.USER_BADGE
                            GiveawayGrantRecord(
                                grantId = AdminFirestoreHelper.safeStr(d, "grantId") ?: d.id,
                                targetType = type,
                                targetUserId = AdminFirestoreHelper.safeStr(d, "targetUserId") ?: return@mapNotNull null,
                                title = AdminFirestoreHelper.safeStr(d, "title") ?: "Special Reward",
                                imageUri = AdminFirestoreHelper.safeStr(d, "imageUri") ?: "",
                                durationLabel = AdminFirestoreHelper.safeStr(d, "durationLabel") ?: "Unlimited",
                                expiresAtMs = AdminFirestoreHelper.safeLong(d, "expiresAtMs", -1L) ?: -1L,
                                grantedByUid = AdminFirestoreHelper.safeStr(d, "grantedByUid") ?: "",
                                grantedByRole = AdminFirestoreHelper.safeStr(d, "grantedByRole") ?: "",
                                sourceAccessFrameId = AdminFirestoreHelper.safeStr(d, "sourceAccessFrameId")?.ifBlank { null },
                                createdAtMs = AdminFirestoreHelper.safeLong(d, "createdAtMs", System.currentTimeMillis()) ?: System.currentTimeMillis(),
                                isRevoked = AdminFirestoreHelper.safeBool(d, "isRevoked", false) ?: false
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }.sortedByDescending { it.createdAtMs }
                    GiveawayStorage.replaceGrantsFromRemote(context, grants)
                    onGiveawayGrants(GiveawayStorage.getGiveawayGrants(context))
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("access_frames").addSnapshotListener { snap, err ->
            if (err == null && snap != null) {
                try {
                    val frames = snap.documents.mapNotNull { d ->
                        try {
                            AccessFrameItem(
                                frameId = AdminFirestoreHelper.safeStr(d, "frameId") ?: d.id,
                                title = AdminFirestoreHelper.safeStr(d, "title") ?: "Access Frame",
                                imageUri = AdminFirestoreHelper.safeStr(d, "imageUri") ?: return@mapNotNull null,
                                createdByUid = AdminFirestoreHelper.safeStr(d, "createdByUid") ?: "",
                                createdAtMs = AdminFirestoreHelper.safeLong(d, "createdAtMs", System.currentTimeMillis()) ?: System.currentTimeMillis()
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }.sortedByDescending { it.createdAtMs }
                    GiveawayStorage.replaceAccessFramesFromRemote(context, frames)
                    onAccessFrames(GiveawayStorage.getAccessFrames(context))
                } catch (_: Throwable) {
                }
            }
        }

        registrations += db.collection("game_configs").addSnapshotListener { snap, err ->
            if (err == null && snap != null && !snap.isEmpty) {
                try {
                    val remoteGames = snap.documents.mapNotNull { d ->
                        try {
                            GameConfig(
                                gameId = AdminFirestoreHelper.safeStr(d, "gameId") ?: d.id,
                                title = AdminFirestoreHelper.safeStr(d, "title") ?: return@mapNotNull null,
                                isEnabled = AdminFirestoreHelper.safeBool(d, "isEnabled", true) ?: true,
                                houseRtpPercent = AdminFirestoreHelper.safeDouble(d, "houseRtpPercent", 65.0) ?: 65.0,
                                minBet = AdminFirestoreHelper.safeLong(d, "minBet", 20L) ?: 20L,
                                maxBet = AdminFirestoreHelper.safeLong(d, "maxBet", 100_000L) ?: 100_000L,
                                iconUrl = AdminFirestoreHelper.safeStr(d, "iconUrl") ?: "",
                                gameUrl = AdminFirestoreHelper.safeStr(d, "gameUrl") ?: "",
                                screenHeightFraction = (AdminFirestoreHelper.safeDouble(d, "screenHeightFraction", 0.78) ?: 0.78).toFloat(),
                                isCustom = AdminFirestoreHelper.safeBool(d, "isCustom", false) ?: false
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    if (remoteGames.isNotEmpty()) {
                        onGameConfigs(DynamicGameStorage.replaceFromRemote(context, remoteGames))
                    }
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun writeDoc(collection: String, docId: String, data: Map<String, Any?>, onError: (String) -> Unit = {}) {
        FirebaseServiceBridge.writeRtdbNode(context, "$collection/$docId", data, merge = true, onError = onError)
        val firestore = db ?: return
        try {
            firestore.collection(collection).document(docId).set(data, SetOptions.merge())
                .addOnFailureListener { e ->
                    onError(AdminFirestoreHelper.handleFirestoreError(e, "write", "$collection/$docId"))
                }
        } catch (t: Throwable) {
            onError(t.message ?: "Write failed")
        }
    }

    fun deleteDoc(collection: String, docId: String, onError: (String) -> Unit = {}) {
        FirebaseServiceBridge.deleteRtdbNode(context, "$collection/$docId", onError = onError)
        val firestore = db ?: return
        try {
            firestore.collection(collection).document(docId).delete()
                .addOnFailureListener { e ->
                    onError(AdminFirestoreHelper.handleFirestoreError(e, "delete", "$collection/$docId"))
                }
        } catch (t: Throwable) {
            onError(t.message ?: "Delete failed")
        }
    }

    fun stopListeners() {
        rtdbUnsubscribers.forEach { unsub ->
            try { unsub() } catch (_: Throwable) {}
        }
        rtdbUnsubscribers.clear()
        registrations.forEach {
            try { it.remove() } catch (_: Throwable) {}
        }
        registrations.clear()
    }

    private fun parseRtdbSeller(id: String, m: Map<String, Any?>, cur: SellerCurrency): SellerAccount? {
        return try {
            SellerAccount(
                sellerUid = mapStr(m, "sellerUid") ?: id,
                sellerPid = mapStr(m, "sellerPid") ?: id,
                displayName = mapStr(m, "displayName") ?: id,
                currency = cur,
                country = mapStr(m, "country") ?: "Bangladesh",
                receivedTotal = mapLong(m, "receivedTotal", 0L) ?: 0L,
                distributedTotal = mapLong(m, "distributedTotal", 0L) ?: 0L,
                remainingBalance = mapLong(m, "remainingBalance", 0L) ?: 0L,
                status = mapStr(m, "status") ?: "ACTIVE",
                updatedAtMs = mapLong(m, "updatedAt", System.currentTimeMillis()) ?: System.currentTimeMillis()
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun parseRtdbSellerTxn(id: String, m: Map<String, Any?>, cur: SellerCurrency): SellerTransaction? {
        return try {
            val amt = mapLong(m, "amount") ?: return null
            if (amt <= 0L) return null
            SellerTransaction(
                transactionId = mapStr(m, "transactionId") ?: id,
                requestId = mapStr(m, "requestId") ?: id,
                sellerUid = mapStr(m, "sellerUid") ?: "",
                sellerName = mapStr(m, "sellerName") ?: "",
                receiverUid = mapStr(m, "receiverUid") ?: "",
                receiverPid = mapStr(m, "receiverPid") ?: "",
                receiverName = mapStr(m, "receiverName") ?: "",
                currency = cur,
                amount = amt,
                type = normalizeTxnType(mapStr(m, "type")),
                reason = mapStr(m, "reason") ?: "",
                timestamp = mapLong(m, "timestamp", System.currentTimeMillis()) ?: System.currentTimeMillis()
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun parseSellerDoc(d: com.google.firebase.firestore.DocumentSnapshot, cur: SellerCurrency): SellerAccount? {
        return try {
            SellerAccount(
                sellerUid = AdminFirestoreHelper.safeStr(d, "sellerUid") ?: d.id,
                sellerPid = AdminFirestoreHelper.safeStr(d, "sellerPid") ?: d.id,
                displayName = AdminFirestoreHelper.safeStr(d, "displayName") ?: d.id,
                currency = cur,
                country = AdminFirestoreHelper.safeStr(d, "country") ?: "Bangladesh",
                receivedTotal = AdminFirestoreHelper.safeLong(d, "receivedTotal", 0L) ?: 0L,
                distributedTotal = AdminFirestoreHelper.safeLong(d, "distributedTotal", 0L) ?: 0L,
                remainingBalance = AdminFirestoreHelper.safeLong(d, "remainingBalance", 0L) ?: 0L,
                status = AdminFirestoreHelper.safeStr(d, "status") ?: "ACTIVE",
                updatedAtMs = AdminFirestoreHelper.safeLong(d, "updatedAt", System.currentTimeMillis()) ?: System.currentTimeMillis()
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun parseSellerTxn(d: com.google.firebase.firestore.DocumentSnapshot, cur: SellerCurrency): SellerTransaction? {
        return try {
            val amt = AdminFirestoreHelper.safeLong(d, "amount") ?: return null
            if (amt <= 0L) return null
            SellerTransaction(
                transactionId = AdminFirestoreHelper.safeStr(d, "transactionId") ?: d.id,
                requestId = AdminFirestoreHelper.safeStr(d, "requestId") ?: d.id,
                sellerUid = AdminFirestoreHelper.safeStr(d, "sellerUid") ?: "",
                sellerName = AdminFirestoreHelper.safeStr(d, "sellerName") ?: "",
                receiverUid = AdminFirestoreHelper.safeStr(d, "receiverUid") ?: "",
                receiverPid = AdminFirestoreHelper.safeStr(d, "receiverPid") ?: "",
                receiverName = AdminFirestoreHelper.safeStr(d, "receiverName") ?: "",
                currency = cur,
                amount = amt,
                type = normalizeTxnType(AdminFirestoreHelper.safeStr(d, "type")),
                reason = AdminFirestoreHelper.safeStr(d, "reason") ?: "",
                timestamp = AdminFirestoreHelper.safeLong(d, "timestamp", System.currentTimeMillis()) ?: System.currentTimeMillis()
            )
        } catch (_: Throwable) {
            null
        }
    }
}
