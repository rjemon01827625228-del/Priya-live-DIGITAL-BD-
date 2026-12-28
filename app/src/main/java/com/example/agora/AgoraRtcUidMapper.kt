package com.example.agora

import android.content.Context
import java.nio.ByteBuffer
import java.security.MessageDigest

/**
 * Deterministic, collision-resistant Agora RTC UID & channel name coordinator.
 *
 * Design invariants:
 * 1. Keeps Firebase Auth UID and Priya Live app userId strictly separate from numeric Agora RTC UIDs.
 * 2. Maps any authenticated identity (preferring Firebase UID, falling back to stable app userId)
 *    to a consistent positive 31-bit non-zero integer in [MIN_RTC_UID..MAX_RTC_UID] using SHA-256.
 * 3. Reuses the exact same RTC UID across app restarts and room reconnections (never passes 0/random
 *    for an identified user).
 * 4. Produces identical uint32 values across Android and any future backend RTC Token Generator.
 */
object AgoraRtcUidMapper {
  private const val PREFS_NAME = "agora_rtc_uid_map_prefs"
  private const val KEY_UID_PREFIX = "rtc_uid_for_"
  private const val KEY_REVERSE_PREFIX = "identity_for_uid_"
  private const val KEY_FIREBASE_UID_PREFIX = "firebase_uid_for_"

  const val MIN_RTC_UID = 100_000
  const val MAX_RTC_UID = Int.MAX_VALUE // 2,147,483,647 (safe positive uint32 for Android & backend)

  fun isValidRtcUid(uid: Int): Boolean = uid in 1..MAX_RTC_UID

  fun liveChannelName(roomId: String): String {
    val clean = roomId.trim().replace("[^a-zA-Z0-9_\\-]".toRegex(), "_")
    return if (clean.isBlank()) "live_room_default" else if (clean.startsWith("live_")) clean else "live_$clean"
  }

  fun partyChannelName(roomId: String): String {
    val clean = roomId.trim().replace("[^a-zA-Z0-9_\\-]".toRegex(), "_")
    return if (clean.isBlank()) "party_room_default" else if (clean.startsWith("party_")) clean else "party_$clean"
  }

  /**
   * Computes a deterministic positive 31-bit integer UID from [canonicalIdentity].
   * Matches backend token generation using SHA-256("priyalive:rtc_uid:<identity>").
   */
  fun computeDeterministicUid(canonicalIdentity: String): Int {
    val clean = canonicalIdentity.trim().ifBlank { "guest_fallback" }
    val digest = MessageDigest.getInstance("SHA-256")
      .digest("priyalive:rtc_uid:$clean".toByteArray(Charsets.UTF_8))
    val rawPositive = ByteBuffer.wrap(digest, 0, 4).int and 0x7FFFFFFF
    val range = (MAX_RTC_UID - MIN_RTC_UID)
    return MIN_RTC_UID + (rawPositive % range)
  }

  /**
   * Deterministic secondary UID only used when Agora rejects a UID due to an active channel collision.
   */
  fun computeConflictFallbackUid(canonicalIdentity: String, attempt: Int): Int {
    val safeAttempt = attempt.coerceIn(1, 32)
    return computeDeterministicUid("${canonicalIdentity.trim()}:conflict_slot:$safeAttempt")
  }

  fun bindFirebaseUid(context: Context, appUserId: String, firebaseUid: String?) {
    val cleanAppUid = appUserId.trim()
    val cleanFbUid = firebaseUid?.trim().orEmpty()
    if (cleanAppUid.isBlank() || cleanFbUid.isBlank()) return
    val appCtx = context.applicationContext ?: context
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val rtcUid = resolveOrCreateUidForKey(prefs, cleanFbUid, cleanAppUid)
    prefs.edit()
      .putString(KEY_FIREBASE_UID_PREFIX + cleanAppUid, cleanFbUid)
      .putInt(KEY_UID_PREFIX + cleanAppUid, rtcUid)
      .putInt(KEY_UID_PREFIX + cleanFbUid, rtcUid)
      .putString(KEY_REVERSE_PREFIX + rtcUid, cleanAppUid)
      .apply()
  }

  fun getBoundFirebaseUid(context: Context, appUserId: String): String? {
    val cleanAppUid = appUserId.trim()
    if (cleanAppUid.isBlank()) return null
    val appCtx = context.applicationContext ?: context
    return appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_FIREBASE_UID_PREFIX + cleanAppUid, null)
      ?.takeIf { it.isNotBlank() }
  }

  /**
   * Resolves the consistent local Agora RTC UID for an authenticated user.
   * Prefers bound Firebase UID when available so the same Google/Firebase account
   * keeps a single RTC UID across devices; falls back deterministically to [appUserId].
   */
  fun resolveLocalRtcUid(
    context: Context,
    appUserId: String,
    firebaseUid: String? = null
  ): Int {
    val appCtx = context.applicationContext ?: context
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val cleanAppUid = appUserId.trim()
    val boundFb = firebaseUid?.trim()?.takeIf { it.isNotBlank() }
      ?: if (cleanAppUid.isNotBlank()) prefs.getString(KEY_FIREBASE_UID_PREFIX + cleanAppUid, null) else null

    val canonicalKey = boundFb?.takeIf { it.isNotBlank() }
      ?: cleanAppUid.takeIf { it.isNotBlank() }
      ?: return computeDeterministicUid("anonymous_session")

    val uid = resolveOrCreateUidForKey(prefs, canonicalKey, cleanAppUid)
    if (boundFb != null && cleanAppUid.isNotBlank()) {
      prefs.edit()
        .putString(KEY_FIREBASE_UID_PREFIX + cleanAppUid, boundFb)
        .putInt(KEY_UID_PREFIX + cleanAppUid, uid)
        .apply()
    }
    return uid
  }

  /**
   * Resolves a remote participant's expected RTC UID from their app userId or bound Firebase UID.
   */
  fun resolveParticipantRtcUid(
    context: Context,
    userId: String?,
    explicitRtcUid: Int? = null,
    firebaseUid: String? = null
  ): Int? {
    if (explicitRtcUid != null && isValidRtcUid(explicitRtcUid)) {
      return explicitRtcUid
    }
    val cleanId = userId?.trim()?.takeIf { it.isNotBlank() } ?: return null
    val appCtx = context.applicationContext ?: context
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val cached = prefs.getInt(KEY_UID_PREFIX + cleanId, 0)
    if (isValidRtcUid(cached)) return cached
    val canonical = firebaseUid?.trim()?.takeIf { it.isNotBlank() } ?: cleanId
    return computeDeterministicUid(canonical)
  }

  fun registerRemoteMapping(context: Context, userId: String, rtcUid: Int, firebaseUid: String? = null) {
    if (userId.isBlank() || !isValidRtcUid(rtcUid)) return
    val appCtx = context.applicationContext ?: context
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val editor = prefs.edit()
      .putInt(KEY_UID_PREFIX + userId.trim(), rtcUid)
      .putString(KEY_REVERSE_PREFIX + rtcUid, userId.trim())
    if (!firebaseUid.isNullOrBlank()) {
      editor.putString(KEY_FIREBASE_UID_PREFIX + userId.trim(), firebaseUid.trim())
      editor.putInt(KEY_UID_PREFIX + firebaseUid.trim(), rtcUid)
    }
    editor.apply()
  }

  fun lookupUserIdForRtcUid(context: Context, rtcUid: Int): String? {
    if (!isValidRtcUid(rtcUid)) return null
    val appCtx = context.applicationContext ?: context
    return appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_REVERSE_PREFIX + rtcUid, null)
      ?.takeIf { it.isNotBlank() }
  }

  fun clearAllMappings(context: Context) {
    val appCtx = context.applicationContext ?: context
    appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .apply()
  }

  private fun resolveOrCreateUidForKey(
    prefs: android.content.SharedPreferences,
    canonicalKey: String,
    reverseUserId: String
  ): Int {
    val cached = prefs.getInt(KEY_UID_PREFIX + canonicalKey, 0)
    if (isValidRtcUid(cached)) return cached
    val computed = computeDeterministicUid(canonicalKey)
    val editor = prefs.edit().putInt(KEY_UID_PREFIX + canonicalKey, computed)
    if (reverseUserId.isNotBlank()) {
      editor.putString(KEY_REVERSE_PREFIX + computed, reverseUserId)
    }
    editor.apply()
    return computed
  }
}
