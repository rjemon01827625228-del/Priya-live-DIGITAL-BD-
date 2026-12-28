package com.example.ui.storage

import android.content.Context
import android.content.SharedPreferences
import com.example.admin.model.AccessFrameItem
import com.example.admin.model.GiveawayGrantRecord
import com.example.admin.model.GiveawayTargetType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

object GiveawayStorage {
  private const val PREFS_NAME = "priya_giveaway_storage_v1"
  private const val KEY_ACCESS_FRAMES = "access_frames_json"
  private const val KEY_GIVEAWAY_GRANTS = "giveaway_grants_json"

  private val _accessFramesFlow = MutableStateFlow<List<AccessFrameItem>>(emptyList())
  val accessFramesFlow: StateFlow<List<AccessFrameItem>> = _accessFramesFlow.asStateFlow()

  private val _giveawayGrantsFlow = MutableStateFlow<List<GiveawayGrantRecord>>(emptyList())
  val giveawayGrantsFlow: StateFlow<List<GiveawayGrantRecord>> = _giveawayGrantsFlow.asStateFlow()

  @Volatile
  private var initialized = false
  @Volatile
  private var giveawayRtdbUnsub: (() -> Unit)? = null
  @Volatile
  private var syncedGiveawayUid: String? = null

  fun syncUserGiveawaysFromRtdb(context: Context, userId: String) {
    val cleanUid = userId.trim()
    if (cleanUid.isBlank()) return
    if (syncedGiveawayUid == cleanUid && giveawayRtdbUnsub != null) return
    giveawayRtdbUnsub?.invoke()
    syncedGiveawayUid = cleanUid
    giveawayRtdbUnsub = com.example.firebase.FirebaseServiceBridge.observeUserGiveawaysInRtdb(context, cleanUid) { remoteRecords ->
      replaceGrantsFromRemote(context, remoteRecords)
    }
  }

  private fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  private fun ensureInitialized(context: Context) {
    if (!initialized) {
      synchronized(this) {
        if (!initialized) {
          _accessFramesFlow.value = readAccessFramesFromPrefs(context)
          _giveawayGrantsFlow.value = readGrantsFromPrefs(context)
          initialized = true
        }
      }
    }
  }

  fun persistImageUri(context: Context, uriString: String, prefix: String): String {
    if (uriString.isBlank()) return ""
    if (uriString.startsWith("res://")) return uriString
    return DynamicBannerStorage.copyUriToInternalStorage(context, uriString, prefix)
  }

  fun getAccessFrames(context: Context): List<AccessFrameItem> {
    ensureInitialized(context)
    return _accessFramesFlow.value
  }

  fun saveAccessFrame(context: Context, item: AccessFrameItem): AccessFrameItem {
    ensureInitialized(context)
    val persistedUri = persistImageUri(context, item.imageUri, "access_frame_${item.frameId}")
    val saved = item.copy(imageUri = persistedUri)
    val updated = (listOf(saved) + _accessFramesFlow.value.filterNot { it.frameId == saved.frameId })
      .sortedByDescending { it.createdAtMs }
    writeAccessFrames(context, updated)
    return saved
  }

  fun removeAccessFrame(context: Context, frameId: String) {
    ensureInitialized(context)
    val updated = _accessFramesFlow.value.filterNot { it.frameId == frameId }
    writeAccessFrames(context, updated)
  }

  fun replaceAccessFramesFromRemote(context: Context, items: List<AccessFrameItem>) {
    ensureInitialized(context)
    val merged = (items + _accessFramesFlow.value)
      .distinctBy { it.frameId }
      .sortedByDescending { it.createdAtMs }
    writeAccessFrames(context, merged)
  }

  fun getGiveawayGrants(context: Context): List<GiveawayGrantRecord> {
    ensureInitialized(context)
    return _giveawayGrantsFlow.value
  }

  fun saveGiveawayGrant(context: Context, record: GiveawayGrantRecord): GiveawayGrantRecord {
    ensureInitialized(context)
    val prefix = if (record.targetType == GiveawayTargetType.USER_BADGE) {
      "giveaway_badge_${record.grantId}"
    } else {
      "giveaway_frame_${record.grantId}"
    }
    val persistedUri = persistImageUri(context, record.imageUri, prefix)
    val saved = record.copy(imageUri = persistedUri)
    val updated = (listOf(saved) + _giveawayGrantsFlow.value.filterNot { it.grantId == saved.grantId })
      .sortedByDescending { it.createdAtMs }
    writeGrants(context, updated)
    return saved
  }

  fun revokeGrant(context: Context, grantId: String) {
    ensureInitialized(context)
    val updated = _giveawayGrantsFlow.value.map {
      if (it.grantId == grantId) it.copy(isRevoked = true) else it
    }
    writeGrants(context, updated)
  }

  fun replaceGrantsFromRemote(context: Context, records: List<GiveawayGrantRecord>) {
    ensureInitialized(context)
    val merged = (records + _giveawayGrantsFlow.value)
      .distinctBy { it.grantId }
      .sortedByDescending { it.createdAtMs }
    writeGrants(context, merged)
    // Remove revoked giveaway frames from StoreCenter inventory
    merged.filter { it.isRevoked && it.targetType == GiveawayTargetType.USER_FRAME }.forEach { revokedGrant ->
      StoreCenterStorage.revokeGiveawayFrameForUser(
        context = context,
        targetUserId = revokedGrant.targetUserId,
        grantId = revokedGrant.grantId
      )
    }
    // Apply newly synced active frame grants onto user local StoreCenter inventory if needed
    val now = System.currentTimeMillis()
    merged.filter { !it.isRevoked && (it.expiresAtMs <= 0L || now <= it.expiresAtMs) }.forEach { grant ->
      if (grant.targetType == GiveawayTargetType.USER_FRAME) {
        val durationMs = if (grant.expiresAtMs <= 0L) -1L else (grant.expiresAtMs - grant.createdAtMs).coerceAtLeast(1L)
        StoreCenterStorage.grantGiveawayFrameToUser(
          context = context,
          targetUserId = grant.targetUserId,
          grantId = grant.grantId,
          title = grant.title,
          imageUri = grant.imageUri,
          durationMs = durationMs,
          durationLabel = grant.durationLabel,
          explicitExpiryMs = grant.expiresAtMs
        )
      }
    }
    UserProfileStorage.notifyBadgesUpdated()
    UserProfileStorage.notifyProfileUpdated()
  }

  fun getActiveUserBadgeGrants(
    context: Context,
    userId: String,
    nowMs: Long = System.currentTimeMillis()
  ): List<GiveawayGrantRecord> {
    val uid = userId.trim()
    if (uid.isBlank()) return emptyList()
    return getGiveawayGrants(context).filter { grant ->
      !grant.isRevoked &&
        grant.targetType == GiveawayTargetType.USER_BADGE &&
        grant.targetUserId.equals(uid, ignoreCase = true) &&
        (grant.expiresAtMs <= 0L || nowMs <= grant.expiresAtMs)
    }
  }

  fun getActiveUserFrameGrants(
    context: Context,
    userId: String,
    nowMs: Long = System.currentTimeMillis()
  ): List<GiveawayGrantRecord> {
    val uid = userId.trim()
    if (uid.isBlank()) return emptyList()
    return getGiveawayGrants(context).filter { grant ->
      !grant.isRevoked &&
        grant.targetType == GiveawayTargetType.USER_FRAME &&
        grant.targetUserId.equals(uid, ignoreCase = true) &&
        (grant.expiresAtMs <= 0L || nowMs <= grant.expiresAtMs)
    }
  }

  fun isGiveawayGrantActive(
    context: Context,
    grantId: String,
    nowMs: Long = System.currentTimeMillis()
  ): Boolean {
    val grant = getGiveawayGrants(context).firstOrNull { it.grantId == grantId } ?: return false
    return !grant.isRevoked && (grant.expiresAtMs <= 0L || nowMs <= grant.expiresAtMs)
  }

  private fun readAccessFramesFromPrefs(context: Context): List<AccessFrameItem> {
    val raw = getPrefs(context).getString(KEY_ACCESS_FRAMES, null) ?: return emptyList()
    val list = mutableListOf<AccessFrameItem>()
    try {
      val arr = JSONArray(raw)
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        list.add(
          AccessFrameItem(
            frameId = obj.optString("frameId"),
            title = obj.optString("title", "Access Frame"),
            imageUri = obj.optString("imageUri"),
            createdByUid = obj.optString("createdByUid"),
            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis())
          )
        )
      }
    } catch (_: Exception) {
    }
    return list
  }

  private fun writeAccessFrames(context: Context, list: List<AccessFrameItem>) {
    _accessFramesFlow.value = list
    val arr = JSONArray()
    list.forEach { f ->
      arr.put(
        JSONObject().apply {
          put("frameId", f.frameId)
          put("title", f.title)
          put("imageUri", f.imageUri)
          put("createdByUid", f.createdByUid)
          put("createdAtMs", f.createdAtMs)
        }
      )
    }
    getPrefs(context).edit().putString(KEY_ACCESS_FRAMES, arr.toString()).apply()
  }

  private fun readGrantsFromPrefs(context: Context): List<GiveawayGrantRecord> {
    val raw = getPrefs(context).getString(KEY_GIVEAWAY_GRANTS, null) ?: return emptyList()
    val list = mutableListOf<GiveawayGrantRecord>()
    try {
      val arr = JSONArray(raw)
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val type = GiveawayTargetType.entries.firstOrNull {
          it.name == obj.optString("targetType")
        } ?: GiveawayTargetType.USER_BADGE
        list.add(
          GiveawayGrantRecord(
            grantId = obj.optString("grantId"),
            targetType = type,
            targetUserId = obj.optString("targetUserId"),
            title = obj.optString("title"),
            imageUri = obj.optString("imageUri"),
            durationLabel = obj.optString("durationLabel", "Unlimited"),
            expiresAtMs = obj.optLong("expiresAtMs", -1L),
            grantedByUid = obj.optString("grantedByUid"),
            grantedByRole = obj.optString("grantedByRole"),
            sourceAccessFrameId = obj.optString("sourceAccessFrameId").ifBlank { null },
            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
            isRevoked = obj.optBoolean("isRevoked", false)
          )
        )
      }
    } catch (_: Exception) {
    }
    return list
  }

  private fun writeGrants(context: Context, list: List<GiveawayGrantRecord>) {
    _giveawayGrantsFlow.value = list
    val arr = JSONArray()
    list.forEach { g ->
      arr.put(
        JSONObject().apply {
          put("grantId", g.grantId)
          put("targetType", g.targetType.name)
          put("targetUserId", g.targetUserId)
          put("title", g.title)
          put("imageUri", g.imageUri)
          put("durationLabel", g.durationLabel)
          put("expiresAtMs", g.expiresAtMs)
          put("grantedByUid", g.grantedByUid)
          put("grantedByRole", g.grantedByRole)
          put("sourceAccessFrameId", g.sourceAccessFrameId ?: "")
          put("createdAtMs", g.createdAtMs)
          put("isRevoked", g.isRevoked)
        }
      )
    }
    getPrefs(context).edit().putString(KEY_GIVEAWAY_GRANTS, arr.toString()).apply()
  }
}
