package com.example.integration

import android.content.Context
import com.example.agora.AgoraRtcManager
import com.example.agora.AgoraRtcUidMapper
import com.example.firebase.FirebaseServiceBridge
import com.google.firebase.FirebaseApp

/**
 * Central, account-independent configuration & readiness inspector for Firebase and Agora RTC.
 *
 * Ensures:
 * - Zero hardcoded project IDs, App IDs, App Certificates, or permanent tokens.
 * - Clean separation between source code and account-specific configuration (supplied later via
 *   `app/google-services.json`, AI Studio Secrets / `.env`, `strings.xml`, or runtime settings).
 * - Safe disconnection of local account bindings without deleting any cloud resources.
 */
object PriyaIntegrationConfig {
  private const val PREFS_NAME = "priya_integration_prefs"
  private const val KEY_AGORA_PREFS = "agora_account_prefs"
  private const val KEY_AGORA_APP_ID = "agora_app_id"
  private const val KEY_AGORA_TEMP_TOKEN = "agora_temp_token"
  private const val KEY_AGORA_TOKEN_ENDPOINT = "agora_token_endpoint"
  private const val KEY_FIREBASE_RTDB_URL = "firebase_rtdb_url"

  private val REJECTED_PROJECT_IDS = setOf("", "null", "remixed-project-id", "your-project-id")

  // Project metadata resolved dynamically from google-services.json, strings.xml, or AI Studio Secrets.
  const val AUTHORITATIVE_APP_NAME = "Priya Live"
  const val AUTHORITATIVE_ANDROID_PACKAGE = "com.priyalive.live"
  const val AUTHORITATIVE_FIREBASE_PROJECT_NAME = "Priya Live"

  data class IntegrationReadinessReport(
    val packageName: String,
    val firebaseConfigured: Boolean,
    val firebaseProjectId: String,
    val firebaseRealtimeDbUrl: String,
    val firebaseStorageBucket: String,
    val hasGoogleSignInClientId: Boolean,
    val firebaseAuthSignedIn: Boolean,
    val firebaseUid: String,
    val rtdbConnected: Boolean,
    val agoraAppIdConfigured: Boolean,
    val agoraTokenEndpointConfigured: Boolean
  )

  fun isPlaceholderValue(raw: String?): Boolean {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank()) return true
    if (clean.startsWith("YOUR_", ignoreCase = true)) return true
    if (clean.startsWith("MY_", ignoreCase = true)) return true
    if (clean.equals("null", ignoreCase = true)) return true
    if (clean.equals("remixed-project-id", ignoreCase = true)) return true
    return false
  }

  fun isValidAgoraAppId(raw: String?): Boolean {
    val clean = sanitizeValue(raw)
    if (clean.length < 16) return false
    if (clean.all { it.isDigit() } && clean.length < 24) return false
    return clean.all { it.isLetterOrDigit() || it == '_' || it == '-' }
  }

  fun isValidHttpsUrl(raw: String?): Boolean {
    val clean = sanitizeValue(raw)
    if (clean.isBlank()) return false
    return try {
      val parsed = java.net.URL(clean)
      parsed.protocol.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
    } catch (_: Throwable) {
      false
    }
  }

  private fun sanitizeValue(raw: String?): String {
    val clean = raw?.trim().orEmpty()
    return if (isPlaceholderValue(clean)) "" else clean
  }

  private fun readBuildConfigField(fieldName: String): String {
    return try {
      val cls = Class.forName("com.erlive.app.BuildConfig")
      sanitizeValue(cls.getField(fieldName).get(null) as? String)
    } catch (_: Throwable) {
      ""
    }
  }

  private fun readStringResource(context: Context, name: String): String {
    return try {
      val appCtx = context.applicationContext ?: context
      val resId = appCtx.resources.getIdentifier(name, "string", appCtx.packageName)
      if (resId != 0) sanitizeValue(appCtx.getString(resId)) else ""
    } catch (_: Throwable) {
      ""
    }
  }

  fun resolveAgoraAppId(context: Context): String {
    val appCtx = context.applicationContext ?: context
    val fromPrefs = sanitizeValue(
      appCtx.getSharedPreferences(KEY_AGORA_PREFS, Context.MODE_PRIVATE).getString(KEY_AGORA_APP_ID, "")
    )
    if (isValidAgoraAppId(fromPrefs)) return fromPrefs
    val fromBuildConfig = readBuildConfigField("AGORA_APP_ID")
    if (isValidAgoraAppId(fromBuildConfig)) return fromBuildConfig
    val fromRes = readStringResource(appCtx, "agora_app_id")
    return if (isValidAgoraAppId(fromRes)) fromRes else ""
  }

  fun resolveAgoraTempToken(context: Context): String {
    val appCtx = context.applicationContext ?: context
    val fromPrefs = sanitizeValue(
      appCtx.getSharedPreferences(KEY_AGORA_PREFS, Context.MODE_PRIVATE).getString(KEY_AGORA_TEMP_TOKEN, "")
    )
    if (fromPrefs.isNotEmpty()) return fromPrefs
    val fromBuildConfig = readBuildConfigField("AGORA_TEMP_TOKEN")
    if (fromBuildConfig.isNotEmpty()) return fromBuildConfig
    return readStringResource(appCtx, "agora_temp_token")
  }

  fun resolveAgoraTokenEndpoint(context: Context): String {
    val appCtx = context.applicationContext ?: context
    val fromPrefs = sanitizeValue(
      appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_AGORA_TOKEN_ENDPOINT, "")
    )
    if (isValidHttpsUrl(fromPrefs)) return fromPrefs
    val fromBuildConfig = readBuildConfigField("AGORA_TOKEN_ENDPOINT")
    if (isValidHttpsUrl(fromBuildConfig)) return fromBuildConfig
    val fromRes = readStringResource(appCtx, "agora_token_endpoint")
    return if (isValidHttpsUrl(fromRes)) fromRes else ""
  }

  fun configureAgoraTokenEndpoint(context: Context, endpointUrl: String) {
    val appCtx = context.applicationContext ?: context
    val clean = sanitizeValue(endpointUrl).takeIf { isValidHttpsUrl(it) }.orEmpty()
    appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_AGORA_TOKEN_ENDPOINT, clean)
      .apply()
  }

  fun resolveFirebaseRtdbUrl(context: Context): String {
    val appCtx = context.applicationContext ?: context
    val fromPrefs = sanitizeValue(
      appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_FIREBASE_RTDB_URL, "")
    ).trimEnd('/')
    if (isValidHttpsUrl(fromPrefs)) return fromPrefs

    // Active google-services.json / strings.xml takes precedence over stale BuildConfig secrets.
    val fromRes = readStringResource(appCtx, "firebase_database_url").trimEnd('/')
    if (isValidHttpsUrl(fromRes)) return fromRes

    val activeProjectId = try {
      if (FirebaseApp.getApps(appCtx).isEmpty()) FirebaseApp.initializeApp(appCtx)
      if (FirebaseApp.getApps(appCtx).isNotEmpty()) {
        val opts = FirebaseApp.getInstance().options
        val explicit = sanitizeValue(opts.databaseUrl).trimEnd('/')
        if (isValidHttpsUrl(explicit)) return explicit
        sanitizeValue(opts.projectId)
      } else {
        ""
      }
    } catch (_: Throwable) {
      ""
    }

    val fromBuildConfig = readBuildConfigField("FIREBASE_RTDB_URL").trimEnd('/')
    if (isValidHttpsUrl(fromBuildConfig)) {
      if (activeProjectId.isBlank() || fromBuildConfig.contains(activeProjectId, ignoreCase = true)) {
        return fromBuildConfig
      }
    }

    return when {
      activeProjectId.lowercase() in REJECTED_PROJECT_IDS -> ""
      else -> "https://$activeProjectId-default-rtdb.firebaseio.com"
    }
  }

  fun configureFirebaseRtdbUrl(context: Context, rtdbUrl: String) {
    val appCtx = context.applicationContext ?: context
    val clean = sanitizeValue(rtdbUrl).trimEnd('/').takeIf { isValidHttpsUrl(it) }.orEmpty()
    appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_FIREBASE_RTDB_URL, clean)
      .apply()
  }

  /**
   * Safely disconnects local account/project bindings from this Android client without
   * deleting any cloud-side Firebase/Agora project, user records, or media assets.
   */
  fun disconnectAllAccountBindings(context: Context) {
    val appCtx = context.applicationContext ?: context
    appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
    AgoraRtcManager.getInstance(appCtx).clearAccount()
    AgoraRtcUidMapper.clearAllMappings(appCtx)
    FirebaseServiceBridge.clearLocalFirebaseState(appCtx)
  }

  fun inspectReadiness(context: Context): IntegrationReadinessReport {
    val appCtx = context.applicationContext ?: context
    val firebaseApp = try {
      if (FirebaseApp.getApps(appCtx).isEmpty()) FirebaseApp.initializeApp(appCtx)
      if (FirebaseApp.getApps(appCtx).isNotEmpty()) FirebaseApp.getInstance() else null
    } catch (_: Throwable) {
      null
    }
    val projectId = sanitizeValue(firebaseApp?.options?.projectId)
      .takeUnless { it.lowercase() in REJECTED_PROJECT_IDS }
      .orEmpty()
    val storageBucket = sanitizeValue(firebaseApp?.options?.storageBucket)
    val webClientId = readStringResource(appCtx, "default_web_client_id")
    val currentFbUser = try {
      com.example.admin.repository.AdminFirestoreHelper.resolveAuth(appCtx)?.currentUser
    } catch (_: Throwable) {
      null
    }

    return IntegrationReadinessReport(
      packageName = appCtx.packageName,
      firebaseConfigured = projectId.isNotEmpty(),
      firebaseProjectId = projectId,
      firebaseRealtimeDbUrl = resolveFirebaseRtdbUrl(appCtx),
      firebaseStorageBucket = storageBucket,
      hasGoogleSignInClientId = webClientId.isNotEmpty(),
      firebaseAuthSignedIn = currentFbUser != null,
      firebaseUid = currentFbUser?.uid.orEmpty(),
      rtdbConnected = FirebaseServiceBridge.isRtdbConnected.value,
      agoraAppIdConfigured = resolveAgoraAppId(appCtx).isNotEmpty(),
      agoraTokenEndpointConfigured = resolveAgoraTokenEndpoint(appCtx).isNotEmpty()
    )
  }
}
