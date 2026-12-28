package com.erlive.app

import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"

enum class AppCheckProviderMode {
  DEBUG,
  PLAY_INTEGRITY
}

fun resolveAppCheckProviderMode(isDebug: Boolean): AppCheckProviderMode =
  if (isDebug) AppCheckProviderMode.DEBUG else AppCheckProviderMode.PLAY_INTEGRITY

/**
 * Configures Firebase App Check before UI/Firebase operations:
 * - Debug builds: extracts optional FIREBASE_APPCHECK_DEBUG_TOKEN from launch intent, persists
 *   synchronously with commit(), and installs DebugAppCheckProviderFactory.
 * - Release builds: installs PlayIntegrityAppCheckProviderFactory for Google Play Integrity.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
  try {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    if (FirebaseApp.getApps(context).isEmpty()) {
      Log.i(TAG, "Firebase not configured yet; skipping AppCheck setup.")
      return
    }

    val appCheck = FirebaseAppCheck.getInstance()
    when (resolveAppCheckProviderMode(BuildConfig.DEBUG)) {
      AppCheckProviderMode.DEBUG -> {
        val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
        if (!debugToken.isNullOrEmpty()) {
          val persistenceKey = FirebaseApp.getInstance().persistenceKey
          val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
          )
          prefs.edit()
            .putString(DEBUG_SECRET_KEY, debugToken)
            .commit()
          Log.d(TAG, "App Check debug secret persisted synchronously.")
        }
        appCheck.installAppCheckProviderFactory(
          DebugAppCheckProviderFactory.getInstance()
        )
        Log.d(TAG, "DebugAppCheckProviderFactory installed.")
      }
      AppCheckProviderMode.PLAY_INTEGRITY -> {
        appCheck.installAppCheckProviderFactory(
          PlayIntegrityAppCheckProviderFactory.getInstance()
        )
        Log.d(TAG, "PlayIntegrityAppCheckProviderFactory installed.")
      }
    }
  } catch (t: Throwable) {
    Log.e(TAG, "Failed to configure Firebase App Check: ${t.message}", t)
  }
}
