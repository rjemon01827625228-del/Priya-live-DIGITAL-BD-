package com.example.admin.security

import android.content.Context
import com.example.admin.model.AdminPermission
import com.example.admin.model.AdminRole
import java.security.MessageDigest
import java.util.UUID

object AdminSecurity {

    const val DEFAULT_PROJECT_OWNER_EMAIL = "me.emon016@gmail.com"
    private const val PREFS_OWNER = "priya_panel_owner_config"
    private const val KEY_OWNER_EMAIL = "configured_owner_email"
    private const val KEY_OWNER_UID = "configured_owner_uid"
    private const val KEY_OWNER_HASH = "configured_owner_hash"
    private const val KEY_OWNER_NAME = "configured_owner_name"
    private const val MASTER_SALT = "PRIYA_LIVE_SEC_SALT_2026_x87f#"

    /**
     * Returns true ONLY when the active FirebaseAuth session is genuinely authenticated
     * with the verified platform Owner Google account (me.emon016@gmail.com).
     */
    fun isVerifiedOwnerSession(context: Context): Boolean {
        return try {
            val fbUser = com.example.admin.repository.AdminFirestoreHelper.resolveAuth(
                context.applicationContext ?: context
            )?.currentUser ?: return false
            val emailMatch = fbUser.email?.trim()?.equals(DEFAULT_PROJECT_OWNER_EMAIL, ignoreCase = true) == true
            val isVerifiedProvider = fbUser.isEmailVerified ||
                fbUser.providerData.any { it.providerId.equals("google.com", ignoreCase = true) }
            emailMatch && isVerifiedProvider
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Security hardening: email string matching alone NEVER elevates an unauthenticated user.
     * Returns true only when [emailOrAuthId] matches the Owner email AND FirebaseAuth holds a
     * verified active session for that Owner account.
     */
    fun isOwnerGoogleEmail(context: Context, emailOrAuthId: String?): Boolean {
        val clean = emailOrAuthId?.trim()?.takeIf { it.isNotBlank() } ?: return false
        return clean.equals(DEFAULT_PROJECT_OWNER_EMAIL, ignoreCase = true) && isVerifiedOwnerSession(context)
    }

    fun hashWithSalt(input: String, salt: String = MASTER_SALT): String {
        val combined = "$salt:$input"
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(combined.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun isOwnerConfigured(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_OWNER, Context.MODE_PRIVATE)
        val email = prefs.getString(KEY_OWNER_EMAIL, null).orEmpty()
        val hash = prefs.getString(KEY_OWNER_HASH, null).orEmpty()
        return email.isNotBlank() && hash.isNotBlank()
    }

    fun getConfiguredOwnerEmail(context: Context): String {
        return context.getSharedPreferences(PREFS_OWNER, Context.MODE_PRIVATE)
            .getString(KEY_OWNER_EMAIL, "")
            .orEmpty()
    }

    fun getConfiguredOwnerUid(context: Context): String {
        return context.getSharedPreferences(PREFS_OWNER, Context.MODE_PRIVATE)
            .getString(KEY_OWNER_UID, "")
            .orEmpty()
    }

    fun getConfiguredOwnerName(context: Context): String {
        return context.getSharedPreferences(PREFS_OWNER, Context.MODE_PRIVATE)
            .getString(KEY_OWNER_NAME, "")
            .orEmpty()
            .ifBlank { "Platform Owner" }
    }

    fun configureOwnerAccount(
        context: Context,
        email: String,
        password: String,
        displayName: String = "Platform Owner",
        uid: String? = null
    ): Boolean {
        val cleanEmail = email.trim().lowercase()
        if (!cleanEmail.contains("@") || password.length < 6) return false
        val resolvedUid = uid?.takeIf { it.isNotBlank() }
            ?: "adm_owner_${hashWithSalt(cleanEmail).take(12)}"
        val hash = hashWithSalt("$cleanEmail:$password")
        context.getSharedPreferences(PREFS_OWNER, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_OWNER_EMAIL, cleanEmail)
            .putString(KEY_OWNER_UID, resolvedUid)
            .putString(KEY_OWNER_HASH, hash)
            .putString(KEY_OWNER_NAME, displayName.trim().ifBlank { "Platform Owner" })
            .apply()
        return true
    }

    fun verifyConfiguredOwnerCredentials(context: Context, email: String, password: String): Boolean {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank() || password.isEmpty()) return false
        val prefs = context.getSharedPreferences(PREFS_OWNER, Context.MODE_PRIVATE)
        val storedEmail = prefs.getString(KEY_OWNER_EMAIL, null)?.trim()?.lowercase().orEmpty()
        val storedHash = prefs.getString(KEY_OWNER_HASH, null).orEmpty()
        if (storedEmail.isBlank() || storedHash.isBlank() || cleanEmail != storedEmail) return false
        return hashWithSalt("$cleanEmail:$password") == storedHash
    }

    fun clearConfiguredOwnerAccount(context: Context) {
        context.getSharedPreferences(PREFS_OWNER, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    fun generateSessionToken(adminUid: String, role: AdminRole): String {
        val uuid = UUID.randomUUID().toString()
        val timestamp = System.currentTimeMillis()
        val payload = "$adminUid:${role.name}:$timestamp:$uuid"
        val signature = hashWithSalt(payload).take(16)
        return "PLS_$payload.$signature"
    }

    fun validateSessionToken(token: String?): Boolean {
        if (token.isNullOrBlank() || !token.startsWith("PLS_")) return false
        val parts = token.removePrefix("PLS_").split(".")
        if (parts.size != 2) return false
        val payload = parts[0]
        val signature = parts[1]
        val expected = hashWithSalt(payload).take(16)
        return signature == expected
    }

    fun signAuditAction(adminUid: String, action: String, target: String, timestamp: Long): String {
        val raw = "$adminUid|$action|$target|$timestamp"
        return hashWithSalt(raw).take(20).uppercase()
    }

    /**
     * Prevents privilege escalation:
     * - Only OWNER can assign/modify OWNER or SUPER_ADMIN.
     * - No staff member can promote anyone to a role >= their own rank (except OWNER).
     * - Staff cannot edit their own admin_staff document.
     */
    fun canAssignRole(actorRole: AdminRole, targetRole: AdminRole): Boolean {
        if (actorRole == AdminRole.OWNER) return true
        if (actorRole == AdminRole.SUPER_ADMIN) {
            return targetRole != AdminRole.OWNER && targetRole != AdminRole.SUPER_ADMIN
        }
        return false
    }

    fun canModifyTargetStaff(actorUid: String, actorRole: AdminRole, targetUid: String, targetRole: AdminRole): Boolean {
        if (actorUid == targetUid && actorRole != AdminRole.OWNER) return false
        return canAssignRole(actorRole, targetRole)
    }

    fun isWithinCountryScope(actorRole: AdminRole, assignedCountry: String, targetCountry: String): Boolean {
        if (!actorRole.isCountryScoped) return true
        if (assignedCountry.equals("GLOBAL", ignoreCase = true) || assignedCountry.equals("ALL", ignoreCase = true)) {
            return true
        }
        return assignedCountry.equals(targetCountry, ignoreCase = true)
    }

    /**
     * Strict 17-Role Permission Matrix
     */
    fun getPermissionsForRole(role: AdminRole): Set<AdminPermission> {
        return when (role) {
            AdminRole.OWNER -> AdminPermission.entries.toSet()

            AdminRole.SUPER_ADMIN -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_COUNTRY_DASHBOARD,
                AdminPermission.MANAGE_USERS,
                AdminPermission.VIEW_USERS,
                AdminPermission.MANAGE_AGENCIES,
                AdminPermission.VIEW_AGENCIES,
                AdminPermission.MANAGE_HOSTS,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.MANAGE_LIVE_ROOMS,
                AdminPermission.MANAGE_PARTY_ROOMS,
                AdminPermission.MANAGE_OFFICIAL_ROOMS,
                AdminPermission.MANAGE_CS_OFFICIAL_ROOMS,
                AdminPermission.MANAGE_STORE,
                AdminPermission.MANAGE_GIFTS,
                AdminPermission.MANAGE_BADGES,
                AdminPermission.MANAGE_VIP,
                AdminPermission.MANAGE_SVIP,
                AdminPermission.MANAGE_LEVELS,
                AdminPermission.MANAGE_BANNERS,
                AdminPermission.MANAGE_EVENTS,
                AdminPermission.MANAGE_COINS,
                AdminPermission.VIEW_DIAMOND_SELLERS,
                AdminPermission.VIEW_COIN_SELLERS,
                AdminPermission.VIEW_PAYMENTS,
                AdminPermission.VIEW_SALARIES,
                AdminPermission.MANAGE_SALARIES,
                AdminPermission.VIEW_COMMISSIONS,
                AdminPermission.MANAGE_COMMISSIONS,
                AdminPermission.MODERATE_FEEDS,
                AdminPermission.AUDIT_MESSAGES,
                AdminPermission.MANAGE_GAMES,
                AdminPermission.MANAGE_SUPPORT,
                AdminPermission.VIEW_SUPPORT,
                AdminPermission.SEND_NOTIFICATIONS,
                AdminPermission.VIEW_REPORTS,
                AdminPermission.VIEW_AUDIT_LOGS
            )

            AdminRole.MANAGER -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_COUNTRY_DASHBOARD,
                AdminPermission.MANAGE_USERS,
                AdminPermission.VIEW_USERS,
                AdminPermission.MANAGE_AGENCIES,
                AdminPermission.VIEW_AGENCIES,
                AdminPermission.MANAGE_HOSTS,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.MANAGE_LIVE_ROOMS,
                AdminPermission.MANAGE_PARTY_ROOMS,
                AdminPermission.MANAGE_OFFICIAL_ROOMS,
                AdminPermission.MANAGE_CS_OFFICIAL_ROOMS,
                AdminPermission.MANAGE_STORE,
                AdminPermission.MANAGE_GIFTS,
                AdminPermission.MANAGE_VIP,
                AdminPermission.MANAGE_SVIP,
                AdminPermission.MANAGE_BANNERS,
                AdminPermission.MANAGE_EVENTS,
                AdminPermission.VIEW_DIAMOND_SELLERS,
                AdminPermission.VIEW_COIN_SELLERS,
                AdminPermission.VIEW_PAYMENTS,
                AdminPermission.VIEW_SALARIES,
                AdminPermission.VIEW_COMMISSIONS,
                AdminPermission.MODERATE_FEEDS,
                AdminPermission.AUDIT_MESSAGES,
                AdminPermission.MANAGE_GAMES,
                AdminPermission.VIEW_SUPPORT,
                AdminPermission.SEND_NOTIFICATIONS,
                AdminPermission.VIEW_REPORTS,
                AdminPermission.VIEW_AUDIT_LOGS
            )

            AdminRole.BD_MANAGER -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_COUNTRY_DASHBOARD,
                AdminPermission.VIEW_USERS,
                AdminPermission.MANAGE_USERS,
                AdminPermission.MANAGE_AGENCIES,
                AdminPermission.VIEW_AGENCIES,
                AdminPermission.MANAGE_HOSTS,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.MANAGE_LIVE_ROOMS,
                AdminPermission.MANAGE_PARTY_ROOMS,
                AdminPermission.VIEW_SALARIES,
                AdminPermission.VIEW_COMMISSIONS,
                AdminPermission.MODERATE_FEEDS,
                AdminPermission.AUDIT_MESSAGES,
                AdminPermission.VIEW_REPORTS,
                AdminPermission.VIEW_AUDIT_LOGS
            )

            AdminRole.COUNTRY_MANAGER -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_COUNTRY_DASHBOARD,
                AdminPermission.VIEW_USERS,
                AdminPermission.MANAGE_USERS,
                AdminPermission.MANAGE_AGENCIES,
                AdminPermission.VIEW_AGENCIES,
                AdminPermission.MANAGE_HOSTS,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.MANAGE_LIVE_ROOMS,
                AdminPermission.MANAGE_PARTY_ROOMS,
                AdminPermission.VIEW_DIAMOND_SELLERS,
                AdminPermission.VIEW_COIN_SELLERS,
                AdminPermission.VIEW_PAYMENTS,
                AdminPermission.VIEW_SALARIES,
                AdminPermission.VIEW_COMMISSIONS,
                AdminPermission.VIEW_REPORTS,
                AdminPermission.VIEW_AUDIT_LOGS
            )

            AdminRole.ADMIN -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_USERS,
                AdminPermission.MANAGE_USERS,
                AdminPermission.VIEW_AGENCIES,
                AdminPermission.MANAGE_AGENCIES,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.MANAGE_LIVE_ROOMS,
                AdminPermission.MANAGE_PARTY_ROOMS,
                AdminPermission.VIEW_PAYMENTS,
                AdminPermission.VIEW_SUPPORT,
                AdminPermission.MANAGE_SUPPORT,
                AdminPermission.VIEW_REPORTS,
                AdminPermission.VIEW_AUDIT_LOGS
            )

            AdminRole.ASSISTANT_MANAGER -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_COUNTRY_DASHBOARD,
                AdminPermission.VIEW_USERS,
                AdminPermission.VIEW_AGENCIES,
                AdminPermission.MANAGE_HOSTS,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.MANAGE_LIVE_ROOMS,
                AdminPermission.MANAGE_PARTY_ROOMS,
                AdminPermission.VIEW_SALARIES,
                AdminPermission.VIEW_REPORTS
            )

            AdminRole.AGENCY_ADMIN -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_AGENCIES,
                AdminPermission.MANAGE_HOSTS,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.VIEW_SALARIES,
                AdminPermission.VIEW_COMMISSIONS
            )

            AdminRole.OFFICIAL_BD -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_COUNTRY_DASHBOARD,
                AdminPermission.VIEW_AGENCIES,
                AdminPermission.MANAGE_AGENCIES,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.MANAGE_HOSTS,
                AdminPermission.VIEW_COMMISSIONS
            )

            AdminRole.OFFICIAL_AGENT -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_COUNTRY_DASHBOARD,
                AdminPermission.VIEW_AGENCIES,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.MANAGE_HOSTS
            )

            AdminRole.CS -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_USERS,
                AdminPermission.VIEW_AGENCIES,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.AUDIT_MESSAGES,
                AdminPermission.MODERATE_FEEDS,
                AdminPermission.VIEW_SUPPORT,
                AdminPermission.MANAGE_SUPPORT,
                AdminPermission.MANAGE_CS_OFFICIAL_ROOMS
            )

            AdminRole.CS_OFFICIAL_ROOM -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.MANAGE_CS_OFFICIAL_ROOMS,
                AdminPermission.VIEW_SUPPORT,
                AdminPermission.MANAGE_SUPPORT
            )

            AdminRole.OFFICIAL_ROOM -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.MANAGE_OFFICIAL_ROOMS,
                AdminPermission.VIEW_HOSTS
            )

            AdminRole.DIAMOND_SELLER -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_USERS,
                AdminPermission.VIEW_DIAMOND_SELLERS,
                AdminPermission.VIEW_PAYMENTS
            )

            AdminRole.COIN_SELLER -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_USERS,
                AdminPermission.VIEW_COIN_SELLERS,
                AdminPermission.VIEW_PAYMENTS
            )

            AdminRole.SINGER -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.MANAGE_LIVE_ROOMS,
                AdminPermission.MANAGE_PARTY_ROOMS,
                AdminPermission.VIEW_SALARIES
            )

            AdminRole.BEST_AGENCY_TOP_ONE -> setOf(
                AdminPermission.VIEW_DASHBOARD,
                AdminPermission.VIEW_AGENCIES,
                AdminPermission.VIEW_HOSTS,
                AdminPermission.VIEW_COMMISSIONS,
                AdminPermission.VIEW_REPORTS
            )
        }
    }

    fun hasPermission(role: AdminRole, permission: AdminPermission): Boolean {
        return getPermissionsForRole(role).contains(permission)
    }

    fun hasEffectivePermission(
        role: AdminRole,
        customPermissions: Set<AdminPermission>?,
        permission: AdminPermission
    ): Boolean {
        if (role == AdminRole.OWNER) return true
        val effective = customPermissions ?: getPermissionsForRole(role)
        return effective.contains(permission)
    }

    val rulesRoleOptions: List<Pair<AdminRole, String>> = listOf(
        AdminRole.OFFICIAL_AGENT to "Official",
        AdminRole.MANAGER to "Manager",
        AdminRole.SUPER_ADMIN to "Super Admin",
        AdminRole.BD_MANAGER to "BD",
        AdminRole.CS to "CS"
    )

    fun displayRoleForRules(role: AdminRole): String = when (role) {
        AdminRole.OFFICIAL_AGENT -> "Official"
        AdminRole.ADMIN, AdminRole.SUPER_ADMIN -> "Super Admin"
        AdminRole.BD_MANAGER -> "BD"
        else -> role.displayName
    }
}

enum class GranularPower(
    val label: String,
    val permissions: Set<AdminPermission>
) {
    BAN_USERS(
        "ID & Device Ban",
        setOf(AdminPermission.VIEW_USERS, AdminPermission.MANAGE_USERS)
    ),
    MANAGE_BANNERS(
        "Banner Upload",
        setOf(AdminPermission.MANAGE_BANNERS, AdminPermission.MANAGE_EVENTS)
    ),
    MANAGE_STORE(
        "Store & Frames",
        setOf(AdminPermission.MANAGE_STORE, AdminPermission.MANAGE_GIFTS, AdminPermission.MANAGE_BADGES)
    ),
    MANAGE_SVIP(
        "SVIP Tier Frames",
        setOf(AdminPermission.MANAGE_SVIP, AdminPermission.MANAGE_VIP)
    ),
    MANAGE_GAMES(
        "Game Control",
        setOf(AdminPermission.MANAGE_GAMES, AdminPermission.MANAGE_LIVE_ROOMS, AdminPermission.MANAGE_PARTY_ROOMS)
    ),
    MANAGE_AGENCY(
        "Create & Manage Agency",
        setOf(AdminPermission.VIEW_AGENCIES, AdminPermission.MANAGE_AGENCIES, AdminPermission.VIEW_HOSTS, AdminPermission.MANAGE_HOSTS)
    ),
    SEND_DIAMONDS(
        "Send Diamonds",
        setOf(AdminPermission.MANAGE_DIAMONDS, AdminPermission.VIEW_DIAMOND_SELLERS)
    ),
    CREATE_SELLERS(
        "Create Sellers",
        setOf(AdminPermission.MANAGE_DIAMOND_SELLERS)
    );

    companion object {
        fun buildPermissionSet(selected: Set<GranularPower>): Set<AdminPermission> {
            val base = mutableSetOf(AdminPermission.VIEW_DASHBOARD)
            selected.forEach { base.addAll(it.permissions) }
            return base
        }

        fun extractSelectedPowers(permissions: Set<AdminPermission>): Set<GranularPower> {
            return entries.filter { power ->
                power.permissions.any { permissions.contains(it) }
            }.toSet()
        }
    }
}

