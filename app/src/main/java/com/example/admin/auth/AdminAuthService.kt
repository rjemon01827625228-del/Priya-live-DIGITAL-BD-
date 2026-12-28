package com.example.admin.auth

import android.content.Context
import android.util.Log
import com.erlive.app.R
import com.example.admin.model.AdminAuthSession
import com.example.admin.model.AdminPermission
import com.example.admin.model.AdminRole
import com.example.admin.model.AdminStaffMember
import com.example.admin.repository.AdminFirestoreHelper
import com.example.admin.security.AdminSecurity
import com.example.firebase.FirebaseServiceBridge
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

object AdminAuthService {
    private const val TAG = "AdminAuthService"
    private const val PREFS_CREDS = "priya_panel_staff_creds"
    private const val KEY_STAFF_JSON = "staff_records_json"
    private const val KEY_ACTIVE_PANEL_UID = "active_panel_session_uid"
    private const val KEY_NEXT_P_NUMBER = "next_p_number_seq"

    fun allocateNextPNumber(
        context: Context,
        existingStaff: List<AdminStaffMember> = loadLocalStaffMembers(context)
    ): String {
        val prefs = context.getSharedPreferences(PREFS_CREDS, Context.MODE_PRIVATE)
        val savedNext = prefs.getInt(KEY_NEXT_P_NUMBER, 1).coerceAtLeast(1)
        val maxExisting = existingStaff.mapNotNull { member ->
            val norm = com.example.admin.model.normalizePNumber(member.pNumber)
            norm.removePrefix("P").toIntOrNull()
        }.maxOrNull() ?: 0
        val nextNum = maxOf(savedNext, maxExisting + 1)
        prefs.edit().putInt(KEY_NEXT_P_NUMBER, nextNum + 1).apply()
        return "P$nextNum"
    }

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Restores an explicit Panel session:
     * - When Firebase is connected, requires an authenticated FirebaseUser verified against RTDB
     *   `/admin_staff/{uid}` (or Firestore `admin_staff`) with `status == "ACTIVE"`.
     * - Never auto-grants OWNER or Panel access based on email address alone.
     */
    suspend fun checkExistingSession(context: Context, db: FirebaseFirestore?): AdminAuthSession? {
        val prefs = context.getSharedPreferences(PREFS_CREDS, Context.MODE_PRIVATE)
        val savedUid = prefs.getString(KEY_ACTIVE_PANEL_UID, null)?.trim().orEmpty()
        val isFirebaseConnected = db != null

        val fbUser = try {
            AdminFirestoreHelper.resolveAuth(context)?.currentUser
        } catch (_: Throwable) {
            null
        }

        if (isFirebaseConnected || AdminSecurity.isVerifiedOwnerSession(context)) {
            if (fbUser == null) {
                prefs.edit().remove(KEY_ACTIVE_PANEL_UID).apply()
                return null
            }
            val session = authorizeVerifiedIdentity(
                context = context,
                firebaseUid = fbUser.uid,
                email = fbUser.email.orEmpty(),
                displayName = fbUser.displayName.orEmpty(),
                emailVerified = fbUser.isEmailVerified ||
                    fbUser.providerData.any { it.providerId.equals("google.com", ignoreCase = true) },
                db = db
            )
            if (session.isAuthorized) {
                saveActivePanelSessionUid(context, session.firebaseUid)
                return session
            }
            prefs.edit().remove(KEY_ACTIVE_PANEL_UID).apply()
            return null
        }

        // Offline / disconnected unit-test path: only explicit saved panel session UIDs
        if (savedUid.isBlank()) return null

        val localMatch = loadLocalStaffMembers(context).firstOrNull {
            it.uid == savedUid && it.status.equals("ACTIVE", true)
        }
        if (localMatch != null) {
            return staffMemberToSession(localMatch)
        }

        val configuredOwnerUid = AdminSecurity.getConfiguredOwnerUid(context)
        val configuredOwnerEmail = AdminSecurity.getConfiguredOwnerEmail(context)
        if (configuredOwnerUid.isNotBlank() && savedUid == configuredOwnerUid) {
            return AdminAuthSession(
                isAuthenticated = true,
                isAuthorized = true,
                firebaseUid = configuredOwnerUid,
                email = configuredOwnerEmail,
                displayName = AdminSecurity.getConfiguredOwnerName(context),
                role = AdminRole.OWNER,
                assignedCountry = "GLOBAL",
                assignedAgencyId = "",
                staffStatus = "ACTIVE",
                sessionToken = AdminSecurity.generateSessionToken(configuredOwnerUid, AdminRole.OWNER),
                canGiveFrames = true,
                pNumber = "P1"
            )
        }

        prefs.edit().remove(KEY_ACTIVE_PANEL_UID).apply()
        return null
    }

    /**
     * Registers a brand-new Owner account cleanly (replacing any previous disconnected owner).
     * Stores salted SHA-256 credentials locally and optionally provisions Firebase Auth + admin_staff
     * OWNER record when a new Firebase project is connected.
     */
    suspend fun setupOwnerAccount(
        context: Context,
        db: FirebaseFirestore?,
        emailInput: String,
        passwordInput: String,
        displayNameInput: String = "Platform Owner"
    ): AdminAuthSession {
        val cleanEmail = emailInput.trim().lowercase()
        if (!cleanEmail.contains("@")) {
            return AdminAuthSession(errorMessage = "Please enter a valid owner email address.")
        }
        if (passwordInput.length < 6) {
            return AdminAuthSession(errorMessage = "Owner password must be at least 6 characters.")
        }
        val cleanName = displayNameInput.trim().ifBlank { cleanEmail.substringBefore("@") }
        var resolvedUid = "adm_owner_${AdminSecurity.hashWithSalt(cleanEmail).take(12)}"

        val isFirebaseConnected = db != null || try {
            FirebaseApp.getApps(context.applicationContext ?: context).isNotEmpty()
        } catch (_: Throwable) {
            false
        }
        if (isFirebaseConnected) {
            val apiKey = readFirebaseApiKey(context)
            if (apiKey.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    try {
                        val payload = JSONObject().apply {
                            put("email", cleanEmail)
                            put("password", passwordInput)
                            put("displayName", cleanName)
                            put("returnSecureToken", true)
                        }.toString()
                        val req = Request.Builder()
                            .url("https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$apiKey")
                            .header("X-Android-Package", context.packageName)
                            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                            .build()
                        httpClient.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) {
                                val json = JSONObject(resp.body?.string().orEmpty())
                                val fbUid = json.optString("localId")
                                if (fbUid.isNotBlank()) resolvedUid = fbUid
                            }
                        }
                    } catch (e: Exception) {
                        Log.d(TAG, "Optional Firebase owner signUp skipped: ${e.message}")
                    }
                }
            }
            val (sdkUser, _) = withContext(Dispatchers.IO) {
                withTimeoutOrNull(10_000L) {
                    signInWithFirebaseAuthSdk(cleanEmail, passwordInput)
                } ?: (null to null)
            }
            if (sdkUser != null && sdkUser.uid.isNotBlank()) {
                resolvedUid = sdkUser.uid
            }
        }

        AdminSecurity.configureOwnerAccount(
            context = context,
            email = cleanEmail,
            password = passwordInput,
            displayName = cleanName,
            uid = resolvedUid
        )

        val ownerPNumber = loadLocalStaffMembers(context)
            .firstOrNull { it.uid == resolvedUid || it.role == AdminRole.OWNER }
            ?.pNumber?.takeIf { it.isNotBlank() }
            ?: "P1"
        val ownerStaff = AdminStaffMember(
            uid = resolvedUid,
            email = cleanEmail,
            displayName = cleanName,
            role = AdminRole.OWNER,
            assignedCountry = "GLOBAL",
            status = "ACTIVE",
            passwordHash = AdminSecurity.hashWithSalt("$cleanEmail:$passwordInput"),
            canGiveFrames = true,
            pNumber = ownerPNumber
        )
        saveStaffMemberLocally(context, ownerStaff)
        FirebaseServiceBridge.writeAdminStaffToRtdb(context, ownerStaff)

        if (db != null) {
            try {
                db.collection("admin_staff").document(resolvedUid).set(
                    hashMapOf(
                        "adminUid" to resolvedUid,
                        "email" to cleanEmail,
                        "displayName" to cleanName,
                        "role" to AdminRole.OWNER.name,
                        "assignedCountry" to "GLOBAL",
                        "assignedAgencyId" to "",
                        "status" to "ACTIVE",
                        "canGiveFrames" to true,
                        "pNumber" to ownerPNumber,
                        "updatedAt" to System.currentTimeMillis()
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                )
            } catch (_: Throwable) {
            }
        }

        saveActivePanelSessionUid(context, resolvedUid)
        return AdminAuthSession(
            isAuthenticated = true,
            isAuthorized = true,
            firebaseUid = resolvedUid,
            email = cleanEmail,
            displayName = cleanName,
            role = AdminRole.OWNER,
            assignedCountry = "GLOBAL",
            assignedAgencyId = "",
            staffStatus = "ACTIVE",
            sessionToken = AdminSecurity.generateSessionToken(resolvedUid, AdminRole.OWNER),
            canGiveFrames = true,
            pNumber = ownerPNumber
        )
    }

    /**
     * Saves Panel login credentials (salted SHA-256 hash) locally and attempts best-effort
     * Firebase Auth signUp so Owner-created Staff & Diamond Sellers can log into Profile -> Panel
     * using their assigned Email & Password.
     */
    suspend fun registerPanelAccountCredentials(
        context: Context,
        staff: AdminStaffMember,
        rawPassword: String
    ): AdminStaffMember {
        val cleanEmail = staff.email.trim().lowercase()
        val pwdHash = if (rawPassword.isNotBlank()) {
            AdminSecurity.hashWithSalt("$cleanEmail:$rawPassword")
        } else {
            staff.passwordHash
        }
        val updated = staff.copy(email = cleanEmail, passwordHash = pwdHash)
        saveStaffMemberLocally(context, updated)

        if (rawPassword.isNotBlank() && cleanEmail.contains("@")) {
            val apiKey = readFirebaseApiKey(context)
            if (apiKey.isNotBlank()) {
                withContext(Dispatchers.IO) {
                    try {
                        val payload = JSONObject().apply {
                            put("email", cleanEmail)
                            put("password", rawPassword)
                            put("displayName", updated.displayName)
                            put("returnSecureToken", false)
                        }.toString()
                        val req = Request.Builder()
                            .url("https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=$apiKey")
                            .header("X-Android-Package", context.packageName)
                            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                            .build()
                        httpClient.newCall(req).execute().close()
                    } catch (e: Exception) {
                        Log.d(TAG, "Optional Firebase signUp skipped: ${e.message}")
                    }
                }
            }
        }
        return updated
    }

    fun updateLocalStaffRecord(context: Context, staff: AdminStaffMember) {
        saveStaffMemberLocally(context, staff)
    }

    fun loadLocalStaffMembers(context: Context): List<AdminStaffMember> {
        return try {
            val raw = context.getSharedPreferences(PREFS_CREDS, Context.MODE_PRIVATE)
                .getString(KEY_STAFF_JSON, "[]") ?: "[]"
            val arr = JSONArray(raw)
            val list = mutableListOf<AdminStaffMember>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val role = AdminRole.fromStringOrNull(obj.optString("role")) ?: continue
                val permsArr = obj.optJSONArray("customPermissions")
                val perms = if (permsArr != null) {
                    val s = mutableSetOf<AdminPermission>()
                    for (j in 0 until permsArr.length()) {
                        AdminPermission.entries.firstOrNull { it.name == permsArr.optString(j) }?.let { s.add(it) }
                    }
                    s
                } else null
                val grantedArr = obj.optJSONArray("grantedAccessFrameIds")
                val grantedFrames = if (grantedArr != null) {
                    (0 until grantedArr.length()).mapNotNull { idx ->
                        grantedArr.optString(idx).takeIf { it.isNotBlank() }
                    }
                } else emptyList()
                list.add(
                    AdminStaffMember(
                        uid = obj.optString("uid"),
                        email = obj.optString("email"),
                        userPid = obj.optString("userPid"),
                        displayName = obj.optString("displayName"),
                        role = role,
                        assignedCountry = obj.optString("assignedCountry", "Bangladesh"),
                        assignedAgencyId = obj.optString("assignedAgencyId"),
                        status = obj.optString("status", "ACTIVE"),
                        assignedByUid = obj.optString("assignedByUid"),
                        updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis()),
                        customPermissions = perms,
                        passwordHash = obj.optString("passwordHash"),
                        staffBadgeTitle = obj.optString("staffBadgeTitle"),
                        staffBadgeUri = obj.optString("staffBadgeUri").ifBlank { null },
                        canGiveFrames = obj.optBoolean("canGiveFrames", false),
                        grantedAccessFrameIds = grantedFrames,
                        pNumber = com.example.admin.model.normalizePNumber(obj.optString("pNumber")),
                        customCommissionRate = obj.optDouble("customCommissionRate", -1.0)
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveStaffMemberLocally(context: Context, staff: AdminStaffMember) {
        try {
            val current = loadLocalStaffMembers(context)
                .filterNot { it.uid == staff.uid || (staff.email.isNotBlank() && it.email.equals(staff.email, true)) }
                .toMutableList()
            current.add(0, staff)
            val arr = JSONArray()
            current.forEach { m ->
                val obj = JSONObject().apply {
                    put("uid", m.uid)
                    put("email", m.email.lowercase())
                    put("userPid", m.userPid)
                    put("displayName", m.displayName)
                    put("role", m.role.name)
                    put("assignedCountry", m.assignedCountry)
                    put("assignedAgencyId", m.assignedAgencyId)
                    put("status", m.status)
                    put("assignedByUid", m.assignedByUid)
                    put("updatedAtMs", m.updatedAtMs)
                    put("passwordHash", m.passwordHash)
                    put("staffBadgeTitle", m.staffBadgeTitle)
                    put("staffBadgeUri", m.staffBadgeUri ?: "")
                    put("canGiveFrames", m.canGiveFrames)
                    put("pNumber", m.pNumber)
                    put("customCommissionRate", m.customCommissionRate)
                    val gArr = JSONArray()
                    m.grantedAccessFrameIds.forEach { gArr.put(it) }
                    put("grantedAccessFrameIds", gArr)
                    m.customPermissions?.let { set ->
                        val pArr = JSONArray()
                        set.forEach { pArr.put(it.name) }
                        put("customPermissions", pArr)
                    }
                }
                arr.put(obj)
            }
            context.getSharedPreferences(PREFS_CREDS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_STAFF_JSON, arr.toString())
                .apply()
        } catch (_: Exception) {
        }
    }

    /**
     * Authenticates email + password:
     * 1. Establishes a real FirebaseAuth SDK session via signInWithEmailAndPassword
     *    so Firestore security rules (`request.auth`) authorize all Panel writes/reads.
     * 2. Falls back to Firebase Identity Toolkit REST with X-Android-Package header if needed.
     * 3. For Staff / Diamond Sellers created inside the Panel, also verifies salted SHA-256
     *    passwordHash stored in Firestore admin_staff or local staff directory.
     */
    suspend fun loginWithEmailPassword(
        context: Context,
        db: FirebaseFirestore?,
        emailInput: String,
        passwordInput: String
    ): AdminAuthSession {
        val cleanEmail = emailInput.trim()
        if (cleanEmail.isBlank() || passwordInput.isBlank()) {
            return AdminAuthSession(errorMessage = "Please enter both email and password.")
        }

        val isFirebaseConnected = db != null

        if (!isFirebaseConnected) {
            // Disconnected / unit-test mode: verify explicit local configured owner or local staff credentials
            val configuredOwnerEmail = AdminSecurity.getConfiguredOwnerEmail(context)
            if (configuredOwnerEmail.isNotBlank() && cleanEmail.equals(configuredOwnerEmail, ignoreCase = true)) {
                if (!AdminSecurity.verifyConfiguredOwnerCredentials(context, cleanEmail, passwordInput)) {
                    return AdminAuthSession(
                        errorMessage = "Owner authentication failed. Check email and password."
                    )
                }
                val resolvedUid = AdminSecurity.getConfiguredOwnerUid(context)
                    .ifBlank { "adm_owner_${AdminSecurity.hashWithSalt(cleanEmail).take(12)}" }
                saveActivePanelSessionUid(context, resolvedUid)
                return AdminAuthSession(
                    isAuthenticated = true,
                    isAuthorized = true,
                    firebaseUid = resolvedUid,
                    email = configuredOwnerEmail,
                    displayName = AdminSecurity.getConfiguredOwnerName(context),
                    role = AdminRole.OWNER,
                    assignedCountry = "GLOBAL",
                    assignedAgencyId = "",
                    staffStatus = "ACTIVE",
                    sessionToken = AdminSecurity.generateSessionToken(resolvedUid, AdminRole.OWNER),
                    canGiveFrames = true,
                    pNumber = "P1"
                )
            }

            val staffSession = verifyPanelCreatedCredentials(context, null, cleanEmail, passwordInput)
            if (staffSession != null) {
                if (staffSession.isAuthorized) {
                    saveActivePanelSessionUid(context, staffSession.firebaseUid)
                }
                return staffSession
            }
            return AdminAuthSession(errorMessage = "Firebase is not connected and no matching local staff account exists.")
        }

        // Firebase Connected Mode: require genuine Firebase Auth verification + active RTDB /admin_staff/{uid}
        val (sdkUser, sdkError) = withContext(Dispatchers.IO) {
            withTimeoutOrNull(10_000L) {
                signInWithFirebaseAuthSdk(cleanEmail, passwordInput)
            } ?: (null to "Authentication timed out.")
        }
        if (sdkUser != null) {
            val session = authorizeVerifiedIdentity(
                context = context,
                firebaseUid = sdkUser.uid,
                email = sdkUser.email ?: cleanEmail,
                displayName = sdkUser.displayName ?: cleanEmail.substringBefore("@"),
                emailVerified = sdkUser.isEmailVerified,
                db = db
            )
            if (session.isAuthorized) {
                saveActivePanelSessionUid(context, session.firebaseUid)
            }
            return session
        }

        val apiKey = readFirebaseApiKey(context)
        var firebaseError: String? = sdkError?.takeIf { it.isNotBlank() }?.let { mapFirebaseAuthError(it) }

        if (apiKey.isNotBlank()) {
            val authResult = withContext(Dispatchers.IO) {
                try {
                    val payload = JSONObject().apply {
                        put("email", cleanEmail)
                        put("password", passwordInput)
                        put("returnSecureToken", true)
                    }.toString()

                    val request = Request.Builder()
                        .url("https://identitytoolkit.googleapis.com/v1/accounts:signInWithPassword?key=$apiKey")
                        .header("X-Android-Package", context.packageName)
                        .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                        .build()

                    httpClient.newCall(request).execute().use { resp ->
                        val rawBody = resp.body?.string().orEmpty()
                        val json = try { JSONObject(rawBody) } catch (_: Exception) { JSONObject() }
                        if (!resp.isSuccessful) {
                            val fbErr = json.optJSONObject("error")?.optString("message").orEmpty()
                            Triple<String?, String?, String?>(null, null, mapFirebaseAuthError(fbErr))
                        } else {
                            val localId = json.optString("localId")
                            val email = json.optString("email", cleanEmail)
                            val displayName = json.optString("displayName", email.substringBefore("@"))
                            Triple(localId, "$email|$displayName", null)
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Email/Password REST auth error: ${e.message}")
                    Triple<String?, String?, String?>(null, null, "Network error: ${e.message ?: "Unable to connect."}")
                }
            }

            val uid = authResult.first
            if (authResult.third != null) firebaseError = authResult.third
            if (!uid.isNullOrBlank() && authResult.third == null) {
                withContext(Dispatchers.IO) {
                    withTimeoutOrNull(8_000L) {
                        signInWithFirebaseAuthSdk(cleanEmail, passwordInput)
                    }
                }
                val metaParts = authResult.second.orEmpty().split("|", limit = 2)
                val verifiedEmail = metaParts.getOrElse(0) { cleanEmail }
                val displayName = metaParts.getOrElse(1) { verifiedEmail.substringBefore("@") }
                val session = authorizeVerifiedIdentity(
                    context = context,
                    firebaseUid = uid,
                    email = verifiedEmail,
                    displayName = displayName,
                    emailVerified = true,
                    db = db
                )
                if (session.isAuthorized) {
                    saveActivePanelSessionUid(context, session.firebaseUid)
                }
                return session
            }
        }

        return AdminAuthSession(errorMessage = firebaseError ?: "Authentication failed. Verify your Firebase Auth email and password.")
    }

    private suspend fun signInWithFirebaseAuthSdk(
        email: String,
        password: String
    ): Pair<FirebaseUser?, String?> = suspendCancellableCoroutine { cont ->
        try {
            val auth = AdminFirestoreHelper.resolveAuth()
            if (auth == null) {
                if (cont.isActive) cont.resume(null to "Firebase Auth unavailable.")
                return@suspendCancellableCoroutine
            }
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result.user to null)
                }
                .addOnFailureListener { err ->
                    if (cont.isActive) cont.resume(null to err.message)
                }
                .addOnCanceledListener {
                    if (cont.isActive) cont.resume(null to "Authentication cancelled.")
                }
        } catch (e: Throwable) {
            if (cont.isActive) cont.resume(null to e.message)
        }
    }

    private suspend fun fetchStaffDocByUid(db: FirebaseFirestore, uid: String): AdminAuthSession? =
        suspendCancellableCoroutine { cont ->
            try {
                db.collection("admin_staff").document(uid).get()
                    .addOnSuccessListener { doc ->
                        val parsed = try {
                            if (doc != null && doc.exists()) {
                                parseStaffSession(
                                    doc,
                                    AdminFirestoreHelper.safeStr(doc, "adminUid") ?: doc.id,
                                    AdminFirestoreHelper.safeStr(doc, "email").orEmpty(),
                                    AdminFirestoreHelper.safeStr(doc, "displayName").orEmpty()
                                )
                            } else {
                                null
                            }
                        } catch (_: Throwable) {
                            null
                        }
                        if (cont.isActive) cont.resume(parsed)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }

    private suspend fun verifyPanelCreatedCredentials(
        context: Context,
        db: FirebaseFirestore?,
        email: String,
        rawPassword: String
    ): AdminAuthSession? {
        val cleanEmail = email.trim().lowercase()
        val expectedHash = AdminSecurity.hashWithSalt("$cleanEmail:$rawPassword")

        val localMatch = loadLocalStaffMembers(context).firstOrNull {
            it.email.equals(cleanEmail, ignoreCase = true)
        }
        if (localMatch != null && localMatch.passwordHash.isNotBlank()) {
            return if (localMatch.passwordHash == expectedHash && localMatch.status.equals("ACTIVE", true)) {
                staffMemberToSession(localMatch)
            } else if (localMatch.status != "ACTIVE") {
                AdminAuthSession(errorMessage = "Access Denied: Account status is ${localMatch.status}.")
            } else {
                AdminAuthSession(errorMessage = "Invalid password for $cleanEmail.")
            }
        }

        if (db == null) return null

        return suspendCancellableCoroutine { cont ->
            try {
                db.collection("admin_staff")
                    .whereEqualTo("email", cleanEmail)
                    .limit(1)
                    .get()
                    .addOnSuccessListener { snap ->
                        val doc = snap?.documents?.firstOrNull()
                        if (doc == null) {
                            if (cont.isActive) cont.resume(null)
                            return@addOnSuccessListener
                        }
                        val storedHash = AdminFirestoreHelper.safeStr(doc, "passwordHash").orEmpty()
                        if (storedHash.isBlank() || storedHash != expectedHash) {
                            if (cont.isActive) {
                                cont.resume(AdminAuthSession(errorMessage = "Invalid email or password."))
                            }
                            return@addOnSuccessListener
                        }
                        val parsed = try {
                            parseStaffSession(
                                doc,
                                AdminFirestoreHelper.safeStr(doc, "adminUid") ?: doc.id,
                                cleanEmail,
                                cleanEmail.substringBefore("@")
                            )
                        } catch (_: Throwable) {
                            null
                        }
                        if (cont.isActive) cont.resume(parsed)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    /**
     * Sends Firebase password reset link for an authorized email address.
     */
    suspend fun sendPasswordReset(emailInput: String): Result<String> {
        val clean = emailInput.trim()
        if (clean.isBlank() || !clean.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid email address."))
        }
        return suspendCancellableCoroutine { cont ->
            try {
                val auth = AdminFirestoreHelper.resolveAuth()
                if (auth == null) {
                    if (cont.isActive) cont.resume(Result.failure(IllegalStateException("Firebase Auth unavailable.")))
                    return@suspendCancellableCoroutine
                }
                auth.sendPasswordResetEmail(clean)
                    .addOnSuccessListener {
                        if (cont.isActive) {
                            cont.resume(Result.success("Password reset email sent to $clean. Check your inbox."))
                        }
                    }
                    .addOnFailureListener { err ->
                        val msg = mapFirebaseAuthError(err.message.orEmpty())
                        if (cont.isActive) cont.resume(Result.failure(Exception(msg)))
                    }
            } catch (e: Throwable) {
                if (cont.isActive) cont.resume(Result.failure(e))
            }
        }
    }

    @JvmOverloads
    fun signOut(context: Context? = null) {
        if (context != null) {
            try {
                context.getSharedPreferences(PREFS_CREDS, Context.MODE_PRIVATE)
                    .edit()
                    .remove(KEY_ACTIVE_PANEL_UID)
                    .apply()
            } catch (_: Throwable) {
            }
        }
        try {
            AdminFirestoreHelper.resolveAuth(context)?.signOut()
        } catch (_: Throwable) {
        }
    }

    private fun saveActivePanelSessionUid(context: Context, uid: String) {
        if (uid.isBlank()) return
        try {
            context.getSharedPreferences(PREFS_CREDS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_PANEL_UID, uid)
                .apply()
        } catch (_: Exception) {
        }
    }

    private fun staffMemberToSession(member: AdminStaffMember): AdminAuthSession {
        return AdminAuthSession(
            isAuthenticated = true,
            isAuthorized = true,
            firebaseUid = member.uid,
            email = member.email,
            displayName = member.displayName,
            role = member.role,
            assignedCountry = member.assignedCountry,
            assignedAgencyId = member.assignedAgencyId,
            staffStatus = member.status,
            sessionToken = AdminSecurity.generateSessionToken(member.uid, member.role),
            customPermissions = member.customPermissions,
            staffBadgeTitle = member.staffBadgeTitle,
            staffBadgeUri = member.staffBadgeUri,
            canGiveFrames = member.canGiveFrames,
            grantedAccessFrameIds = member.grantedAccessFrameIds,
            pNumber = member.pNumber,
            customCommissionRate = member.customCommissionRate
        )
    }

    private fun readFirebaseApiKey(context: Context): String {
        return try {
            val resId = context.resources.getIdentifier("google_api_key", "string", context.packageName)
            if (resId != 0) context.getString(resId).trim() else ""
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Auto-provisions and syncs the verified Platform Owner record in local + RTDB + Firestore.
     */
    fun ensureVerifiedOwnerStaffRecord(
        context: Context,
        firebaseUid: String,
        email: String,
        displayName: String,
        db: FirebaseFirestore? = null
    ): AdminAuthSession {
        val cleanEmail = email.trim().lowercase().ifBlank { AdminSecurity.DEFAULT_PROJECT_OWNER_EMAIL }
        val resolvedUid = firebaseUid.trim().ifBlank { "owner_uid_1" }
        val existingLocal = loadLocalStaffMembers(context).firstOrNull {
            it.uid == resolvedUid || it.email.equals(cleanEmail, ignoreCase = true)
        }
        if (existingLocal != null && !existingLocal.status.equals("ACTIVE", ignoreCase = true)) {
            return AdminAuthSession(
                isAuthenticated = true,
                isAuthorized = false,
                firebaseUid = resolvedUid,
                email = cleanEmail,
                staffStatus = existingLocal.status,
                errorMessage = "Access Denied: Staff account is ${existingLocal.status}."
            )
        }
        val cleanName = displayName.trim().ifBlank {
            existingLocal?.displayName?.takeIf { it.isNotBlank() } ?: "Platform Owner"
        }
        val ownerStaff = AdminStaffMember(
            uid = resolvedUid,
            email = cleanEmail,
            userPid = "1",
            displayName = cleanName,
            role = AdminRole.OWNER,
            assignedCountry = "GLOBAL",
            assignedAgencyId = "",
            status = "ACTIVE",
            passwordHash = existingLocal?.passwordHash.orEmpty(),
            canGiveFrames = true,
            pNumber = "P1",
            updatedAtMs = System.currentTimeMillis()
        )
        saveStaffMemberLocally(context, ownerStaff)
        FirebaseServiceBridge.writeAdminStaffToRtdb(context, ownerStaff)
        if (db != null) {
            try {
                db.collection("admin_staff").document(resolvedUid).set(
                    hashMapOf(
                        "adminUid" to resolvedUid,
                        "email" to cleanEmail,
                        "userPid" to "1",
                        "displayName" to cleanName,
                        "role" to AdminRole.OWNER.name,
                        "assignedCountry" to "GLOBAL",
                        "assignedAgencyId" to "",
                        "status" to "ACTIVE",
                        "canGiveFrames" to true,
                        "pNumber" to "P1",
                        "updatedAt" to System.currentTimeMillis()
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
                )
            } catch (_: Throwable) {}
        }
        saveActivePanelSessionUid(context, resolvedUid)
        return staffMemberToSession(ownerStaff)
    }

    /**
     * Resolves verified Panel identity strictly from Firebase:
     * 1. RTDB `/admin_staff/{firebaseUid}` (PRIMARY)
     * 2. RTDB `/admin_staff` query by verified email (if uid document wasn't keyed by Auth UID yet)
     * 3. Verified Platform Owner self-provisioning (me.emon016@gmail.com only with verified auth)
     * 4. Firestore `admin_staff` fallback
     * Only active records (`status == "ACTIVE"`) are authorized. No unauthenticated backdoor!
     */
    private suspend fun authorizeVerifiedIdentity(
        context: Context,
        firebaseUid: String,
        email: String,
        displayName: String,
        emailVerified: Boolean,
        db: FirebaseFirestore?
    ): AdminAuthSession {
        val isVerifiedOwner = email.trim().equals(AdminSecurity.DEFAULT_PROJECT_OWNER_EMAIL, ignoreCase = true) &&
            (emailVerified || AdminSecurity.isVerifiedOwnerSession(context))

        val rtdbByUid = FirebaseServiceBridge.fetchAdminStaffInRtdb(context, firebaseUid)
        if (rtdbByUid != null) {
            if (isVerifiedOwner && rtdbByUid.isAuthorized && rtdbByUid.role != AdminRole.OWNER) {
                return ensureVerifiedOwnerStaffRecord(context, firebaseUid, email, displayName, db)
            }
            return rtdbByUid
        }
        val rtdbByEmail = if (email.isNotBlank()) {
            FirebaseServiceBridge.findAdminStaffByEmailInRtdb(context, email)
        } else {
            null
        }
        if (rtdbByEmail != null) {
            if (isVerifiedOwner && rtdbByEmail.isAuthorized) {
                return ensureVerifiedOwnerStaffRecord(context, firebaseUid, email, displayName, db)
            }
            return rtdbByEmail
        }

        if (isVerifiedOwner) {
            return ensureVerifiedOwnerStaffRecord(context, firebaseUid, email, displayName, db)
        }

        val isFirebaseConnected = db != null || try {
            FirebaseApp.getApps(context.applicationContext ?: context).isNotEmpty()
        } catch (_: Throwable) {
            false
        }

        if (!isFirebaseConnected) {
            val localStaff = loadLocalStaffMembers(context).firstOrNull {
                it.uid == firebaseUid || (email.isNotBlank() && it.email.equals(email, true))
            }
            if (localStaff != null) {
                if (localStaff.status != "ACTIVE") {
                    return AdminAuthSession(errorMessage = "Access Denied: Staff account is ${localStaff.status}.")
                }
                return staffMemberToSession(localStaff.copy(email = email.ifBlank { localStaff.email }))
            }
            return AdminAuthSession(
                isAuthenticated = true,
                isAuthorized = false,
                firebaseUid = firebaseUid,
                email = email,
                errorMessage = "Access Denied: No staff role found for $email."
            )
        }

        if (db == null) {
            return AdminAuthSession(
                isAuthenticated = true,
                isAuthorized = false,
                firebaseUid = firebaseUid,
                email = email,
                errorMessage = "Unauthorized: No active /admin_staff record for $firebaseUid."
            )
        }

        val byUidDoc = fetchStaffDocByUid(db, firebaseUid)
        if (byUidDoc != null) {
            return byUidDoc
        }

        return suspendCancellableCoroutine { cont ->
            try {
                db.collection("admin_staff")
                    .whereEqualTo("email", email.lowercase())
                    .limit(1)
                    .get()
                    .addOnSuccessListener { snap ->
                        val match = snap?.documents?.firstOrNull()
                        val parsed = if (match != null) {
                            try {
                                parseStaffSession(
                                    match,
                                    AdminFirestoreHelper.safeStr(match, "adminUid") ?: firebaseUid,
                                    email,
                                    displayName
                                )
                            } catch (_: Throwable) {
                                AdminAuthSession(
                                    isAuthenticated = true,
                                    isAuthorized = false,
                                    firebaseUid = firebaseUid,
                                    email = email,
                                    errorMessage = "Unable to parse staff profile for $email."
                                )
                            }
                        } else {
                            AdminAuthSession(
                                isAuthenticated = true,
                                isAuthorized = false,
                                firebaseUid = firebaseUid,
                                email = email,
                                errorMessage = "Unauthorized: $email does not hold an active Priya Live Panel role."
                            )
                        }
                        if (cont.isActive) cont.resume(parsed)
                    }
                    .addOnFailureListener { e ->
                        val msg = AdminFirestoreHelper.handleFirestoreError(e, "get", "admin_staff")
                        if (cont.isActive) {
                            cont.resume(
                                AdminAuthSession(
                                    isAuthenticated = true,
                                    isAuthorized = false,
                                    firebaseUid = firebaseUid,
                                    email = email,
                                    errorMessage = msg
                                )
                            )
                        }
                    }
            } catch (t: Throwable) {
                if (cont.isActive) {
                    cont.resume(
                        AdminAuthSession(
                            isAuthenticated = true,
                            isAuthorized = false,
                            firebaseUid = firebaseUid,
                            email = email,
                            errorMessage = t.message ?: "Unable to verify staff role."
                        )
                    )
                }
            }
        }
    }

    private fun parseStaffSession(
        doc: com.google.firebase.firestore.DocumentSnapshot,
        firebaseUid: String,
        email: String,
        displayName: String
    ): AdminAuthSession {
        val status = AdminFirestoreHelper.safeStr(doc, "status")?.uppercase() ?: "REVOKED"
        val role = AdminRole.fromStringOrNull(AdminFirestoreHelper.safeStr(doc, "role"))
        val country = AdminFirestoreHelper.safeStr(doc, "assignedCountry") ?: "Bangladesh"
        val agencyId = AdminFirestoreHelper.safeStr(doc, "assignedAgencyId") ?: ""
        val staffName = AdminFirestoreHelper.safeStr(doc, "displayName") ?: displayName
        val rawPerms = AdminFirestoreHelper.safeStringList(doc, "customPermissions")
        val customPerms = rawPerms.takeIf { doc.contains("customPermissions") }?.mapNotNull { name ->
            AdminPermission.entries.firstOrNull { it.name == name }
        }?.toSet()
        val badgeTitle = AdminFirestoreHelper.safeStr(doc, "staffBadgeTitle").orEmpty()
        val badgeUri = AdminFirestoreHelper.safeStr(doc, "staffBadgeUri")?.ifBlank { null }
        val canGiveFrames = AdminFirestoreHelper.safeBool(doc, "canGiveFrames", false) ?: false
        val grantedAccessFrameIds = AdminFirestoreHelper.safeStringList(doc, "grantedAccessFrameIds")
        val pNumber = com.example.admin.model.normalizePNumber(AdminFirestoreHelper.safeStr(doc, "pNumber").orEmpty())
        val customCommissionRate = AdminFirestoreHelper.safeDouble(doc, "customCommissionRate", -1.0) ?: -1.0

        if (status != "ACTIVE" || role == null) {
            return AdminAuthSession(
                isAuthenticated = true,
                isAuthorized = false,
                firebaseUid = firebaseUid,
                email = email,
                staffStatus = status,
                errorMessage = "Access Denied: Staff account status is $status."
            )
        }

        return AdminAuthSession(
            isAuthenticated = true,
            isAuthorized = true,
            firebaseUid = firebaseUid,
            email = email,
            displayName = staffName,
            role = role,
            assignedCountry = country,
            assignedAgencyId = agencyId,
            staffStatus = status,
            sessionToken = AdminSecurity.generateSessionToken(firebaseUid, role),
            customPermissions = customPerms,
            staffBadgeTitle = badgeTitle,
            staffBadgeUri = badgeUri,
            canGiveFrames = canGiveFrames,
            grantedAccessFrameIds = grantedAccessFrameIds,
            pNumber = pNumber,
            customCommissionRate = customCommissionRate
        )
    }

    private fun mapFirebaseAuthError(raw: String): String {
        val upper = raw.uppercase()
        return when {
            upper.contains("INVALID_LOGIN_CREDENTIALS") || upper.contains("INVALID_PASSWORD") ->
                "Invalid email or password."
            upper.contains("EMAIL_NOT_FOUND") ->
                "Account not found for this email."
            upper.contains("USER_DISABLED") ->
                "This account has been disabled."
            upper.contains("TOO_MANY_ATTEMPTS") ->
                "Too many failed login attempts. Please wait a few minutes and try again."
            raw.isBlank() -> "Authentication failed."
            else -> raw
        }
    }
}
