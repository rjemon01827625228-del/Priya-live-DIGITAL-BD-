package com.example.admin.repository

import android.content.Context
import android.util.Log
import com.erlive.app.R
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import org.json.JSONObject
import java.util.Date

object AdminFirestoreHelper {
    private const val TAG = "PriyaPanelFirestore"

    @Synchronized
    fun openNamedFirestore(context: Context): FirebaseFirestore? {
        return try {
            if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
                return null
            }
            val appCtx = context.applicationContext ?: context
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx) ?: return null
            }
            val resId = appCtx.resources.getIdentifier("firestore_database_id", "string", appCtx.packageName)
            val dbId = if (resId != 0) appCtx.getString(resId).trim() else ""
            if (dbId.isNotEmpty() && dbId != "(default)") {
                FirebaseFirestore.getInstance(dbId)
            } else {
                FirebaseFirestore.getInstance()
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Firestore unavailable: ${e.message}")
            null
        }
    }

    @Synchronized
    fun resolveFirestore(context: Context? = null): FirebaseFirestore? {
        if (context != null) return openNamedFirestore(context)
        return try {
            val app = FirebaseApp.getInstance()
            openNamedFirestore(app.applicationContext)
        } catch (_: Throwable) {
            null
        }
    }

    @Synchronized
    fun resolveAuth(context: Context? = null): FirebaseAuth? {
        return try {
            if (context != null) {
                val appCtx = context.applicationContext ?: context
                if (FirebaseApp.getApps(appCtx).isEmpty()) {
                    FirebaseApp.initializeApp(appCtx) ?: return null
                }
            } else {
                FirebaseApp.getInstance()
            }
            FirebaseAuth.getInstance()
        } catch (_: Throwable) {
            null
        }
    }

    fun safeStr(doc: DocumentSnapshot, field: String, default: String? = null): String? {
        return try {
            when (val raw = doc.get(field)) {
                null -> default
                is String -> raw
                is Number, is Boolean -> raw.toString()
                else -> default
            }
        } catch (_: Throwable) {
            default
        }
    }

    fun safeLong(doc: DocumentSnapshot, field: String, default: Long? = null): Long? {
        return try {
            when (val raw = doc.get(field)) {
                null -> default
                is Number -> raw.toLong()
                is String -> raw.trim().toLongOrNull() ?: raw.trim().toDoubleOrNull()?.toLong() ?: default
                is Timestamp -> raw.toDate().time
                is Date -> raw.time
                else -> default
            }
        } catch (_: Throwable) {
            default
        }
    }

    fun safeInt(doc: DocumentSnapshot, field: String, default: Int? = null): Int? {
        return safeLong(doc, field)?.toInt() ?: default
    }

    fun safeDouble(doc: DocumentSnapshot, field: String, default: Double? = null): Double? {
        return try {
            when (val raw = doc.get(field)) {
                null -> default
                is Number -> raw.toDouble()
                is String -> raw.trim().toDoubleOrNull() ?: default
                else -> default
            }
        } catch (_: Throwable) {
            default
        }
    }

    fun safeBool(doc: DocumentSnapshot, field: String, default: Boolean? = null): Boolean? {
        return try {
            when (val raw = doc.get(field)) {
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
        } catch (_: Throwable) {
            default
        }
    }

    fun safeStringList(doc: DocumentSnapshot, field: String): List<String> {
        return try {
            val raw = doc.get(field) as? List<*> ?: return emptyList()
            raw.mapNotNull { it?.toString()?.takeIf { s -> s.isNotBlank() } }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun safeTimestampMs(doc: DocumentSnapshot, field: String, default: Long = 0L): Long {
        return try {
            when (val raw = doc.get(field)) {
                null -> default
                is Timestamp -> raw.toDate().time
                is Date -> raw.time
                is Number -> raw.toLong()
                is String -> raw.trim().toLongOrNull() ?: default
                else -> default
            }
        } catch (_: Throwable) {
            default
        }
    }

    /**
     * Structured JSON Firestore Error Logger required for security and permission auditing.
     */
    fun handleFirestoreError(
        error: Throwable,
        operationType: String,
        path: String
    ): String {
        val currentUser = try {
            resolveAuth()?.currentUser
        } catch (_: Throwable) {
            null
        }
        val errJson = JSONObject().apply {
            put("error", error.message ?: "Unknown Firestore error")
            put("operationType", operationType)
            put("path", path)
            put("authInfo", JSONObject().apply {
                put("userId", currentUser?.uid ?: "")
                put("email", currentUser?.email ?: "")
                put("emailVerified", currentUser?.isEmailVerified ?: false)
                put("providerId", currentUser?.providerId ?: "")
            })
        }
        Log.e(TAG, "Firestore Error: $errJson", error)
        return when {
            (error.message ?: "").contains("PERMISSION_DENIED", ignoreCase = true) ->
                "Access Denied: Insufficient Firestore permissions for $operationType on $path."
            (error.message ?: "").contains("UNAVAILABLE", ignoreCase = true) ->
                "Network unavailable: Changes will sync when connection is restored."
            else -> error.message ?: "Operation failed ($operationType)"
        }
    }
}
