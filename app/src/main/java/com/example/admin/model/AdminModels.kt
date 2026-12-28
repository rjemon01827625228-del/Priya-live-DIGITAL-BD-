package com.example.admin.model

// --- 1. ENUM & 17-ROLE HIERARCHY ---
enum class AdminRole(
    val displayName: String,
    val badgeColorHex: Long,
    val rank: Int,
    val isCountryScoped: Boolean = false
) {
    OWNER("Owner", 0xFFFFB300, 100, false),
    SUPER_ADMIN("Super Admin", 0xFF7C4DFF, 90, false),
    MANAGER("Manager", 0xFF00E5FF, 80, true),
    BD_MANAGER("BD Manager", 0xFF00E676, 75, true),
    COUNTRY_MANAGER("Country Manager", 0xFF26A69A, 70, true),
    ADMIN("Admin", 0xFF448AFF, 65, false),
    ASSISTANT_MANAGER("Assistant Manager", 0xFF40C4FF, 60, true),
    AGENCY_ADMIN("Agency Admin", 0xFFFF9100, 55, true),
    OFFICIAL_BD("Official BD", 0xFF69F0AE, 50, true),
    OFFICIAL_AGENT("Official Agent", 0xFFB2FF59, 45, true),
    CS("CS", 0xFFFF007F, 40, false),
    CS_OFFICIAL_ROOM("CS Official Room", 0xFFFF4081, 38, false),
    OFFICIAL_ROOM("Official Room", 0xFFE040FB, 36, false),
    DIAMOND_SELLER("Diamond Seller", 0xFF00E5FF, 32, true),
    COIN_SELLER("Coin Seller", 0xFFFFD740, 30, true),
    SINGER("Singer", 0xFFFF80AB, 20, false),
    BEST_AGENCY_TOP_ONE("Best Agency Top One", 0xFFFFD700, 15, false);

    companion object {
        // Backward-compatibility alias for existing tests/references
        val BD: AdminRole get() = BD_MANAGER

        fun fromStringOrNull(raw: String?): AdminRole? {
            if (raw.isNullOrBlank()) return null
            val norm = raw.trim().uppercase()
            if (norm == "BD") return BD_MANAGER
            return entries.firstOrNull { it.name == norm }
        }
    }
}

enum class AdminPermission(val label: String) {
    VIEW_DASHBOARD("View Analytics Dashboard"),
    VIEW_COUNTRY_DASHBOARD("View Country & BD Dashboard"),
    MANAGE_USERS("Manage & Ban Users"),
    VIEW_USERS("View User Profiles"),
    MANAGE_AGENCIES("Manage Agencies & Contracts"),
    VIEW_AGENCIES("View Agency Records"),
    MANAGE_HOSTS("Manage Live & Party Hosts"),
    VIEW_HOSTS("View Hosts Performance"),
    MANAGE_LIVE_ROOMS("Moderate & Close Live Rooms"),
    MANAGE_PARTY_ROOMS("Manage Voice Party Rooms"),
    MANAGE_OFFICIAL_ROOMS("Manage Official Rooms"),
    MANAGE_CS_OFFICIAL_ROOMS("Manage CS Official Rooms"),
    MANAGE_STORE("Manage Store Items & Inventory"),
    MANAGE_GIFTS("Manage Virtual Gifts"),
    MANAGE_DIAMONDS("Manage Diamond Supply & Transfers"),
    VIEW_DIAMOND_SELLERS("View Diamond Sellers"),
    MANAGE_DIAMOND_SELLERS("Allocate & Manage Diamond Sellers"),
    VIEW_COIN_SELLERS("View Coin Sellers"),
    MANAGE_COIN_SELLERS("Allocate & Manage Coin Sellers"),
    MANAGE_COINS("Economy & Coin Balance Adjustment"),
    MANAGE_PAYMENTS("Create & Reverse Payment Records"),
    VIEW_PAYMENTS("View Payment Records"),
    MANAGE_SALARIES("Configure & Approve Host Salaries"),
    VIEW_SALARIES("View Host Salaries"),
    MANAGE_COMMISSIONS("Configure & Settle Commissions"),
    VIEW_COMMISSIONS("View Commission Records"),
    MANAGE_VIP("Configure VIP / BIP / BAP Tiers"),
    MANAGE_SVIP("Configure SVIP Membership"),
    MANAGE_BADGES("Manage Platform Badges"),
    MANAGE_LEVELS("Configure Level Progression"),
    MANAGE_BANNERS("Manage Marketing Banners"),
    MANAGE_EVENTS("Manage Platform Events"),
    MODERATE_FEEDS("Moderate Square Feeds & Posts"),
    AUDIT_MESSAGES("Audit Direct Messages & Reports"),
    MANAGE_STAFF("Manage Admin Staff & Roles"),
    MANAGE_SETTINGS("App Server & Security Settings"),
    MANAGE_SELLERS("Manage Authorized Sellers"),
    MANAGE_GAMES("Configure Games & House RTP"),
    MANAGE_SUPPORT("Respond & Resolve Support Tickets"),
    VIEW_SUPPORT("View Support Tickets"),
    SEND_NOTIFICATIONS("Send Targeted Notifications"),
    VIEW_REPORTS("View Financial & Operational Reports"),
    VIEW_AUDIT_LOGS("View Action Audit Logs")
}

// --- 2. AUTHENTICATION & STAFF SESSION ---
data class AdminStaffMember(
    val uid: String,
    val email: String,
    val userPid: String = "",
    val displayName: String,
    val role: AdminRole,
    val assignedCountry: String = "Bangladesh",
    val assignedAgencyId: String = "",
    val status: String = "ACTIVE", // ACTIVE, SUSPENDED, REVOKED
    val assignedByUid: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val customPermissions: Set<AdminPermission>? = null,
    val passwordHash: String = "",
    val staffBadgeTitle: String = "",
    val staffBadgeUri: String? = null,
    val canGiveFrames: Boolean = false,
    val grantedAccessFrameIds: List<String> = emptyList(),
    val pNumber: String = "",
    val customCommissionRate: Double = -1.0
)

data class AdminAuthSession(
    val isAuthenticated: Boolean = false,
    val isAuthorized: Boolean = false,
    val firebaseUid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: AdminRole? = null,
    val assignedCountry: String = "Bangladesh",
    val assignedAgencyId: String = "",
    val staffStatus: String = "PENDING",
    val sessionToken: String = "",
    val errorMessage: String? = null,
    val customPermissions: Set<AdminPermission>? = null,
    val staffBadgeTitle: String = "",
    val staffBadgeUri: String? = null,
    val canGiveFrames: Boolean = false,
    val grantedAccessFrameIds: List<String> = emptyList(),
    val pNumber: String = "",
    val customCommissionRate: Double = -1.0
)

// --- 3. OWNER & COUNTRY DASHBOARD TELEMETRY (ZERO FAKE DATA) ---
data class SystemMetrics(
    val totalUsers: Long = 0L,
    val onlineUsers: Long = 0L,
    val offlineUsers: Long = 0L,
    val newUsersToday: Long = 0L,
    val totalAgencies: Int = 0,
    val totalHosts: Int = 0,
    val activeLiveStreams: Int = 0,
    val activeVoiceRooms: Int = 0,
    val diamondSupply: Long = 0L,
    val coinSupply: Long = 0L,
    val sellerBalancesTotal: Long = 0L,
    val totalTransactions: Long = 0L,
    val activeStaffCount: Int = 0,
    val dailyRevenue: Double = 0.0,
    val serverHealthStatus: String = "REAL-TIME SYNC READY",
    val activeCountryFilter: String = "ALL"
) {
    val activeUsers: Long get() = onlineUsers
    val coinCirculation: Long get() = coinSupply
    val diamondReserves: Long get() = diamondSupply
}

// --- 4. USER MANAGEMENT ---
data class UserProfileData(
    val uid: String,
    val pid: String,
    val displayName: String,
    val username: String,
    val email: String,
    val country: String = "Bangladesh",
    val countryFlag: String = "🇧🇩",
    val avatarUri: String? = null,
    val registrationDateMs: Long = System.currentTimeMillis(),
    val lastLoginMs: Long = System.currentTimeMillis(),
    val isOnline: Boolean = false,
    val level: Int = 1,
    val vipLevel: Int = 0,
    val svipLevel: Int = 0,
    val coinBalance: Long = 0L,
    val diamondBalance: Long = 0L,
    val beansBalance: Long = 0L,
    val agencyId: String? = null,
    val isBanned: Boolean = false,
    val isRestricted: Boolean = false,
    val banReason: String = "",
    val activitySummary: String = "Active account",
    val deviceId: String = "",
    val banDurationLabel: String = "",
    val banExpiresAtMs: Long = -1L,
    val isGoldenId: Boolean = false,
    val maxPartySeats: Int = 16,
    val isPanelAuthorized: Boolean = false
)

// --- 5. STORE, GIFTS, BADGES, VIP, LEVELS, BANNERS & EVENTS ---
enum class StoreCategory { VEHICLE, PROFILE, FRAME, THEME, BUBBLE, LUCKY_ID }

data class StoreItem(
    val itemId: String,
    val category: StoreCategory,
    val name: String,
    val assetUrl: String,
    val durationDays: Int,
    val priceCoins: Long,
    val isActive: Boolean
)

data class VirtualGiftItem(
    val giftId: String,
    val name: String,
    val category: String,
    val priceDiamonds: Long,
    val effectLabel: String = "Animated Gift",
    val isEnabled: Boolean = true,
    val emoji: String = "🎁",
    val imageUri: String = "",
    val videoUri: String = "",
    val vipOnly: Boolean = false
)

data class BadgeItem(
    val badgeId: String,
    val title: String,
    val category: String,
    val description: String,
    val glowHex: String = "#FFD700",
    val isEnabled: Boolean = true,
    val imageUri: String = ""
)

data class VipTierRule(
    val tierType: String, // VIP, BIP, BAP
    val tierLevel: Int,
    val requiredDiamonds: Long,
    val frameReward: String,
    val benefits: String
)

data class LevelThresholdRule(
    val level: Int,
    val requiredExp: Long,
    val badgeTitle: String
)

data class BannerItem(
    val bannerId: String,
    val title: String,
    val countryScope: String = "ALL",
    val targetRoute: String = "HOME",
    val imageUrl: String = "",
    val priority: Int = 1,
    val isActive: Boolean = true
)

data class PlatformEventItem(
    val eventId: String,
    val title: String,
    val description: String,
    val countryScope: String = "ALL",
    val rewardSummary: String = "",
    val startMs: Long = System.currentTimeMillis(),
    val endMs: Long = System.currentTimeMillis() + 7L * 86_400_000L,
    val isActive: Boolean = true
)

// --- 6. AGENCY & HOST MANAGEMENT ---
data class AgencyData(
    val agencyId: String,
    val agencyName: String,
    val ownerUid: String,
    val ownerName: String = "",
    val country: String = "Bangladesh",
    val commissionRate: Double = 0.18,
    val status: String = "PENDING", // PENDING, ACTIVE, SUSPENDED, REJECTED
    val hostCount: Int = 0,
    val totalDiamondsEarned: Long = 0L,
    val parentOfficialPNumber: String = "",
    val parentOfficialUid: String = "",
    val monthlyTargetDiamonds: Long = 0L,
    val monthlyTargetBeans: Long = 0L,
    val logoUrl: String? = null
)

data class HostRecord(
    val hostUid: String,
    val hostPid: String,
    val hostName: String,
    val agencyId: String,
    val agencyName: String,
    val country: String = "Bangladesh",
    val liveType: String = "VIDEO", // VIDEO or AUDIO
    val qualifiedDays: Int = 0,
    val monthlyHours: Double = 0.0,
    val beansEarned: Long = 0L,
    val diamondsEarned: Long = 0L,
    val salaryTaka: Int = 0,
    val status: String = "ACTIVE", // ACTIVE, SUSPENDED, REMOVED
    val lastLiveMs: Long = System.currentTimeMillis()
)

// --- 7. SELLERS (STRICTLY SEPARATE DIAMOND SELLER VS COIN SELLER) ---
enum class SellerCurrency { DIAMOND, COIN }

data class SellerAccount(
    val sellerUid: String,
    val sellerPid: String,
    val displayName: String,
    val currency: SellerCurrency,
    val country: String = "Bangladesh",
    val receivedTotal: Long = 0L,
    val distributedTotal: Long = 0L,
    val remainingBalance: Long = 0L,
    val status: String = "ACTIVE", // ACTIVE, SUSPENDED
    val updatedAtMs: Long = System.currentTimeMillis()
)

object WalletTransactionTypes {
    const val OWNER_ALLOCATION = "OWNER_ALLOCATION"
    const val OWNER_ADJUSTMENT = "OWNER_ADJUSTMENT"
    const val SELLER_DISTRIBUTION = "SELLER_DISTRIBUTION"
    const val AUTHORIZED_REVERSAL = "AUTHORIZED_REVERSAL"

    val ALLOWED_SET: Set<String> = setOf(
        OWNER_ALLOCATION,
        OWNER_ADJUSTMENT,
        SELLER_DISTRIBUTION,
        AUTHORIZED_REVERSAL
    )
}

data class SellerTransaction(
    val transactionId: String,
    val requestId: String,
    val sellerUid: String,
    val sellerName: String,
    val receiverUid: String,
    val receiverPid: String,
    val receiverName: String,
    val currency: SellerCurrency,
    val amount: Long,
    val type: String, // OWNER_ALLOCATION, OWNER_ADJUSTMENT, SELLER_DISTRIBUTION, AUTHORIZED_REVERSAL
    val reason: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class PaymentRecord(
    val paymentId: String,
    val targetUid: String,
    val targetName: String,
    val amount: Double,
    val currency: String = "BDT",
    val method: String = "Official Transfer",
    val status: String = "SUCCESSFUL", // PENDING, SUCCESSFUL, FAILED, REVERSED
    val reason: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

// --- 8. HOST SALARY & COMMISSION SYSTEM ---
data class SalaryTier(
    val targetDiamonds: Long,
    val payoutTaka: Int
)

data class SalaryPolicyConfig(
    val policyId: String = "BD_DEFAULT_2026",
    val country: String = "Bangladesh",
    val videoTiers: List<SalaryTier> = listOf(
        SalaryTier(100_000L, 900),
        SalaryTier(200_000L, 1800),
        SalaryTier(250_000L, 2250),
        SalaryTier(500_000L, 4500)
    ),
    val audioTiers: List<SalaryTier> = listOf(
        SalaryTier(100_000L, 810)
    ),
    val requiredDays: Int = 15,
    val requiredHours: Int = 30,
    val dailyMinHours: Int = 1,
    val dailyRewardDiamonds: Long = 5_000L,
    val effectiveFromMs: Long = System.currentTimeMillis(),
    val updatedByUid: String = ""
)

data class HostSalaryRecord(
    val salaryId: String,
    val hostUid: String,
    val hostName: String,
    val country: String,
    val periodKey: String,
    val streamType: String, // VIDEO or AUDIO
    val qualifiedDays: Int,
    val totalHours: Double,
    val diamondsEarned: Long,
    val payoutTaka: Int,
    val status: String // PENDING, APPROVED, PAID, REJECTED
)

data class CommissionConfig(
    val configId: String = "COMMISSION_BD_DEFAULT",
    val country: String = "Bangladesh",
    val agencyRate: Double = 0.18,
    val bdRate: Double = 0.04,
    val countrySuperAdminRate: Double = 0.02,
    val countryManagerRate: Double = 0.04,
    val effectiveFromMs: Long = System.currentTimeMillis()
)

data class CommissionRecord(
    val recordId: String,
    val periodKey: String,
    val country: String,
    val recipientUid: String,
    val recipientRole: String,
    val baseDiamonds: Long,
    val rate: Double,
    val commissionAmount: Double,
    val status: String, // CALCULATED, SETTLED
    val timestamp: Long = System.currentTimeMillis()
)

// --- 9. LIVE, PARTY, OFFICIAL & CS OFFICIAL ROOMS ---
data class VoiceRoomData(
    val roomId: String,
    val hostUid: String,
    val hostName: String = "",
    val roomTitle: String,
    val country: String = "Bangladesh",
    val roomKind: String = "PARTY", // LIVE_VIDEO, PARTY, OFFICIAL_ROOM, CS_OFFICIAL_ROOM
    val viewerCount: Int = 0,
    val seatGridCount: Int, // 8 to 16 Seats
    val isLocked: Boolean,
    val mutedSeats: Set<Int> = emptySet()
)

// --- 10. ECONOMY, GAMES, SUPPORT, NOTIFICATIONS, AUDIT & APP SETTINGS ---
data class TransactionLog(
    val transactionId: String,
    val userUid: String,
    val amount: Long,
    val type: String, // RECHARGE, GIFT_SEND, STORE_PURCHASE, GAME_BET, SELLER_TRANSFER, ADMIN_ADJUST
    val timestamp: Long
)

// Supported In-App & Custom URL Games (Teen Patti, Fruit Loop, Roulette, Lucky 777, Wheel of Fortune + Owner URL Games)
data class GameConfig(
    val gameId: String,
    val title: String,
    val isEnabled: Boolean,
    val houseRtpPercent: Double,
    val minBet: Long,
    val maxBet: Long,
    val iconUrl: String = "",
    val gameUrl: String = "",
    val screenHeightFraction: Float = 0.78f,
    val isCustom: Boolean = false
)

data class SupportTicket(
    val ticketId: String,
    val userUid: String,
    val userName: String,
    val country: String = "Bangladesh",
    val subject: String,
    val message: String,
    val reply: String = "",
    val assignedToUid: String = "",
    val status: String = "OPEN", // OPEN, IN_PROGRESS, ESCALATED, RESOLVED
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class AdminNotificationItem(
    val notifId: String,
    val title: String,
    val body: String,
    val targetAudience: String, // ALL_USERS, SPECIFIC_COUNTRY, HOSTS, AGENCIES, SELLERS
    val countryScope: String = "ALL",
    val sentByUid: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class AuditLogEntry(
    val logId: String,
    val adminRole: AdminRole,
    val adminUid: String,
    val action: String,
    val targetEntity: String,
    val details: String,
    val country: String = "GLOBAL",
    val result: String = "SUCCESS",
    val timestamp: Long,
    val signatureHash: String,
    val ipAddress: String = "app-panel"
)

data class AppGlobalSettings(
    val maintenanceMode: Boolean = false,
    val announcementText: String = "",
    val availableCountries: String = "Bangladesh, India, Pakistan, UAE, Saudi Arabia, Malaysia",
    val videoLiveEnabled: Boolean = true,
    val audioPartyEnabled: Boolean = true,
    val supportWhatsApp: String = "",
    val updatedAtMs: Long = System.currentTimeMillis()
)

// --- 11. GIVEAWAY SYSTEM (BADGES, FRAMES, STAFF BADGES & MANAGER ACCESS FRAMES) ---
enum class GiveawayDuration(val label: String, val durationMs: Long) {
    HOURS_24("24 Hours", 86_400_000L),
    DAYS_7("7 Days", 7L * 86_400_000L),
    DAYS_30("30 Days", 30L * 86_400_000L),
    UNLIMITED("Unlimited", -1L)
}

enum class GiveawayTargetType {
    USER_BADGE,
    USER_FRAME
}

data class AccessFrameItem(
    val frameId: String,
    val title: String,
    val imageUri: String,
    val createdByUid: String = "",
    val createdAtMs: Long = System.currentTimeMillis()
)

data class GiveawayGrantRecord(
    val grantId: String,
    val targetType: GiveawayTargetType,
    val targetUserId: String,
    val title: String,
    val imageUri: String,
    val durationLabel: String,
    val expiresAtMs: Long, // -1L for Unlimited
    val grantedByUid: String = "",
    val grantedByRole: String = "",
    val sourceAccessFrameId: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val isRevoked: Boolean = false
)

// --- 12. OFFICIAL P NUMBER & 30 LAKH MINIMUM COMMISSION RULE HELPERS ---
const val AGENCY_COMMISSION_MIN_TARGET = 3_000_000L

fun normalizePNumber(raw: String): String {
    val cleaned = raw.trim().uppercase().replace(" ", "")
    if (cleaned.isBlank()) return ""
    val digits = cleaned.removePrefix("P").trim()
    return if (digits.all { it.isDigit() } && digits.isNotEmpty()) {
        "P${digits.toIntOrNull() ?: digits}"
    } else if (cleaned.startsWith("P")) {
        cleaned
    } else {
        "P$cleaned"
    }
}

fun calculateQualifiedCommission(monthlyTarget: Long, rate: Double): Long {
    if (monthlyTarget < AGENCY_COMMISSION_MIN_TARGET || rate <= 0.0) return 0L
    return (monthlyTarget.toDouble() * rate).toLong().coerceAtLeast(0L)
}
