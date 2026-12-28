package com.example.firebase

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.admin.model.AdminAuthSession
import com.example.admin.model.AdminPermission
import com.example.admin.model.AdminRole
import com.example.admin.model.AdminStaffMember
import com.example.admin.repository.AdminFirestoreHelper
import com.example.admin.security.AdminSecurity
import com.example.agora.AgoraRtcUidMapper
import com.example.integration.PriyaIntegrationConfig
import com.example.ui.storage.ActiveLiveRoom
import com.example.ui.storage.AtomicPartySeat
import com.example.ui.storage.LocalImageStorage
import com.example.ui.storage.SavedAudioRoom
import com.example.ui.storage.UserFullProfile
import com.example.ui.storage.UserProfileStorage
import com.google.firebase.FirebaseApp
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * Exception-safe primary Firebase Realtime Database (RTDB), Presence, Auth/Profile sync,
 * Cloud Storage, and FCM coordinator.
 *
 * Designed to stay completely inactive & safe when `google-services.json` is disconnected,
 * and activate seamlessly once the user connects their Firebase project.
 */
object FirebaseServiceBridge {
  private const val TAG = "FirebaseServiceBridge"
  private const val PREFS_FCM = "priya_fcm_prefs"
  private const val KEY_FCM_TOKEN = "fcm_token"

  private val _isRtdbConnected = MutableStateFlow(false)
  val isRtdbConnected: StateFlow<Boolean> = _isRtdbConnected.asStateFlow()

  private val _lastError = MutableStateFlow<String?>(null)
  val lastError: StateFlow<String?> = _lastError.asStateFlow()

  @Volatile
  private var connectedRef: DatabaseReference? = null
  @Volatile
  private var connectedListener: ValueEventListener? = null
  @Volatile
  private var activePresenceUserId: String? = null
  @Volatile
  private var publicCatalogUnsubscribers: List<() -> Unit> = emptyList()
  private val catalogSyncLock = Any()
  private val closingPartyRoomIds = java.util.concurrent.ConcurrentHashMap<String, Long>()
  private val closingLiveRoomIds = java.util.concurrent.ConcurrentHashMap<String, Long>()
  private const val CLOSING_ROOM_TTL_MS = 15_000L

  fun markPartyRoomClosing(roomId: String) {
    if (roomId.isNotBlank()) {
      closingPartyRoomIds[roomId] = System.currentTimeMillis() + CLOSING_ROOM_TTL_MS
    }
  }

  fun clearPartyRoomClosing(roomId: String) {
    if (roomId.isNotBlank()) {
      closingPartyRoomIds.remove(roomId)
    }
  }

  fun isPartyRoomClosing(roomId: String): Boolean {
    if (roomId.isBlank()) return false
    val expiry = closingPartyRoomIds[roomId] ?: return false
    if (System.currentTimeMillis() > expiry) {
      closingPartyRoomIds.remove(roomId)
      return false
    }
    return true
  }

  fun markLiveRoomClosing(roomId: String) {
    if (roomId.isNotBlank()) {
      closingLiveRoomIds[roomId] = System.currentTimeMillis() + CLOSING_ROOM_TTL_MS
    }
  }

  fun clearLiveRoomClosing(roomId: String) {
    if (roomId.isNotBlank()) {
      closingLiveRoomIds.remove(roomId)
    }
  }

  fun isLiveRoomClosing(roomId: String): Boolean {
    if (roomId.isBlank()) return false
    val expiry = closingLiveRoomIds[roomId] ?: return false
    if (System.currentTimeMillis() > expiry) {
      closingLiveRoomIds.remove(roomId)
      return false
    }
    return true
  }

  private fun snapStr(snapshot: DataSnapshot, key: String, default: String? = null): String? {
    val raw = snapshot.child(key).value ?: return default
    return when (raw) {
      is String -> raw
      is Number, is Boolean -> raw.toString()
      else -> default
    }
  }

  private fun snapLong(snapshot: DataSnapshot, key: String, default: Long? = null): Long? {
    val raw = snapshot.child(key).value ?: return default
    return when (raw) {
      is Number -> raw.toLong()
      is String -> raw.trim().toLongOrNull() ?: raw.trim().toDoubleOrNull()?.toLong() ?: default
      else -> default
    }
  }

  private fun snapInt(snapshot: DataSnapshot, key: String, default: Int? = null): Int? {
    return snapLong(snapshot, key)?.toInt() ?: default
  }

  private fun snapBool(snapshot: DataSnapshot, key: String, default: Boolean? = null): Boolean? {
    val raw = snapshot.child(key).value ?: return default
    return when (raw) {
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

  fun sanitizeRtdbKey(raw: String): String {
    return raw.trim().replace("[.#$\\[\\]/]".toRegex(), "_")
  }

  fun normalizeRtdbGender(raw: String?): String {
    return when (raw?.trim()?.lowercase()) {
      "female", "f" -> "Female"
      "male", "m" -> "Male"
      "other", "o" -> "Other"
      else -> "Male"
    }
  }

  fun hasSignedInFirebaseUser(context: Context): Boolean {
    return try {
      AdminFirestoreHelper.resolveAuth(context.applicationContext ?: context)?.currentUser != null
    } catch (_: Throwable) {
      false
    }
  }

  @Synchronized
  fun resolveRealtimeDatabase(context: Context): FirebaseDatabase? {
    return try {
      val appCtx = context.applicationContext ?: context
      if (FirebaseApp.getApps(appCtx).isEmpty()) {
        FirebaseApp.initializeApp(appCtx) ?: return null
      }
      val resolvedUrl = PriyaIntegrationConfig.resolveFirebaseRtdbUrl(appCtx)
      if (resolvedUrl.isBlank()) {
        null
      } else {
        FirebaseDatabase.getInstance(resolvedUrl).also { db ->
          try { db.goOnline() } catch (_: Throwable) {}
        }
      }
    } catch (t: Throwable) {
      _lastError.value = t.message
      Log.w(TAG, "RTDB unavailable: ${t.message}")
      null
    }
  }

  fun rtdbRef(context: Context, path: String): DatabaseReference? {
    return try {
      resolveRealtimeDatabase(context)?.getReference(path)
    } catch (t: Throwable) {
      _lastError.value = t.message
      Log.w(TAG, "RTDB ref unavailable ($path): ${t.message}")
      null
    }
  }

  @Synchronized
  fun resolveStorage(context: Context): FirebaseStorage? {
    return try {
      val appCtx = context.applicationContext ?: context
      if (FirebaseApp.getApps(appCtx).isEmpty()) {
        FirebaseApp.initializeApp(appCtx) ?: return null
      }
      val app = FirebaseApp.getInstance()
      val bucket = app.options.storageBucket?.trim().orEmpty()
      if (bucket.isBlank() || PriyaIntegrationConfig.isPlaceholderValue(bucket)) {
        val projectId = app.options.projectId?.trim().orEmpty()
        if (projectId.isBlank() || PriyaIntegrationConfig.isPlaceholderValue(projectId)) return null
        FirebaseStorage.getInstance("gs://$projectId.firebasestorage.app")
      } else {
        FirebaseStorage.getInstance()
      }
    } catch (t: Throwable) {
      _lastError.value = t.message
      Log.w(TAG, "Firebase Storage unavailable: ${t.message}")
      null
    }
  }

  /**
   * Monitors Firebase RTDB `.info/connected` state without leaking listeners.
   */
  @Synchronized
  fun startConnectionMonitor(
    context: Context,
    onConnectedStateChanged: ((Boolean) -> Unit)? = null
  ) {
    stopConnectionMonitor()
    try {
      val db = resolveRealtimeDatabase(context) ?: run {
        _isRtdbConnected.value = false
        return
      }
      val ref = db.getReference(".info/connected")
      val listener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
          val connected = snapshot.getValue(Boolean::class.java) ?: false
          _isRtdbConnected.value = connected
          if (connected) {
            _lastError.value = null
          }
          onConnectedStateChanged?.invoke(connected)
        }

        override fun onCancelled(error: DatabaseError) {
          _isRtdbConnected.value = false
          _lastError.value = error.message
          onConnectedStateChanged?.invoke(false)
        }
      }
      connectedRef = ref
      connectedListener = listener
      ref.addValueEventListener(listener)
    } catch (t: Throwable) {
      _isRtdbConnected.value = false
      _lastError.value = t.message
      Log.w(TAG, "startConnectionMonitor notice: ${t.message}")
    }
  }

  @Synchronized
  fun stopConnectionMonitor() {
    try {
      val ref = connectedRef
      val listener = connectedListener
      if (ref != null && listener != null) {
        ref.removeEventListener(listener)
      }
    } catch (_: Throwable) {}
    connectedRef = null
    connectedListener = null
    _isRtdbConnected.value = false
  }

  /**
   * Marks the user online in RTDB `presence/{userId}` and registers `onDisconnect()`
   * so network drops or process crashes automatically mark them offline and clear active rooms.
   */
  fun startUserPresence(
    context: Context,
    userId: String,
    firebaseUid: String? = null,
    rtcUid: Int = 0,
    currentRoomId: String? = null
  ) {
    val cleanUserId = userId.trim()
    if (cleanUserId.isBlank()) return
    activePresenceUserId = cleanUserId
    try {
      val appCtx = context.applicationContext ?: context
      val resolvedFbUid = firebaseUid?.trim()?.takeIf { it.isNotBlank() }
        ?: AdminFirestoreHelper.resolveAuth(appCtx)?.currentUser?.uid
      val resolvedRtcUid = if (AgoraRtcUidMapper.isValidRtcUid(rtcUid)) {
        rtcUid
      } else {
        AgoraRtcUidMapper.resolveLocalRtcUid(appCtx, cleanUserId, resolvedFbUid)
      }

      val presenceRef = rtdbRef(appCtx, "presence/$cleanUserId") ?: return
      val offlineState = hashMapOf<String, Any?>(
        "userId" to cleanUserId,
        "firebaseUid" to resolvedFbUid,
        "rtcUid" to resolvedRtcUid,
        "online" to false,
        "currentRoomId" to null,
        "lastSeenAt" to ServerValue.TIMESTAMP
      )
      presenceRef.onDisconnect().updateChildren(offlineState)

      val onlineState = hashMapOf<String, Any?>(
        "userId" to cleanUserId,
        "firebaseUid" to resolvedFbUid,
        "rtcUid" to resolvedRtcUid,
        "online" to true,
        "currentRoomId" to currentRoomId?.takeIf { it.isNotBlank() },
        "lastSeenAt" to ServerValue.TIMESTAMP
      )
      presenceRef.updateChildren(onlineState)
    } catch (t: Throwable) {
      _lastError.value = t.message
      Log.w(TAG, "startUserPresence notice: ${t.message}")
    }
  }

  fun updatePresenceRoom(context: Context, userId: String, currentRoomId: String?) {
    val cleanUserId = userId.trim()
    if (cleanUserId.isBlank()) return
    try {
      val fbUid = AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
      val updates = hashMapOf<String, Any?>(
        "userId" to cleanUserId,
        "online" to true,
        "currentRoomId" to currentRoomId?.takeIf { it.isNotBlank() },
        "lastSeenAt" to ServerValue.TIMESTAMP
      )
      if (!fbUid.isNullOrBlank()) {
        updates["firebaseUid"] = fbUid
      }
      rtdbRef(context, "presence/$cleanUserId")?.updateChildren(updates)
        ?.addOnFailureListener { e ->
          _lastError.value = e.message
          Log.w(TAG, "updatePresenceRoom failed: ${e.message}")
        }
    } catch (t: Throwable) {
      Log.w(TAG, "updatePresenceRoom notice: ${t.message}")
    }
  }

  fun stopUserPresence(context: Context, userId: String) {
    val cleanUserId = userId.trim()
    if (cleanUserId.isBlank()) return
    try {
      val ref = rtdbRef(context, "presence/$cleanUserId")
      ref?.onDisconnect()?.cancel()
      ref?.updateChildren(
        hashMapOf<String, Any?>(
          "userId" to cleanUserId,
          "online" to false,
          "currentRoomId" to null,
          "lastSeenAt" to ServerValue.TIMESTAMP
        )
      )
      if (activePresenceUserId == cleanUserId) {
        activePresenceUserId = null
      }
    } catch (t: Throwable) {
      Log.w(TAG, "stopUserPresence notice: ${t.message}")
    }
  }

  private val protectedProfileFields = setOf(
    "coins", "diamonds", "beans", "vipLevel", "svipLevel", "totalRecharge",
    "role", "isBanned", "isPanelAuthorized", "isGoldenId", "assignedBadgeIds"
  )

  fun resolveUploadScopeUid(context: Context): String {
    val appCtx = context.applicationContext ?: context
    val authUid = try {
      AdminFirestoreHelper.resolveAuth(appCtx)?.currentUser?.uid?.trim()?.takeIf { it.isNotBlank() }
    } catch (_: Throwable) {
      null
    }
    if (!authUid.isNullOrBlank()) return authUid
    val activePid = sanitizeRtdbKey(UserProfileStorage.getActiveUserId(appCtx))
    return activePid.ifBlank { "anonymous" }
  }

  internal fun normalizeStorageUploadPath(context: Context, rawPath: String): String {
    val clean = rawPath.trim().trimStart('/')
    val uid = resolveUploadScopeUid(context)
    val fileName = clean.substringAfterLast('/').ifBlank { "media_${System.currentTimeMillis()}.jpg" }
    return when {
      clean.startsWith("profile_avatars/", ignoreCase = true) -> "avatars/$uid/$fileName"
      clean.startsWith("avatars/", ignoreCase = true) -> "avatars/$uid/$fileName"
      clean.startsWith("profile_covers/", ignoreCase = true) -> "covers/$uid/$fileName"
      clean.startsWith("covers/", ignoreCase = true) -> "covers/$uid/$fileName"
      clean.startsWith("live_covers/", ignoreCase = true) ||
        clean.startsWith("room_covers/", ignoreCase = true) ||
        clean.startsWith("room_wallpapers/", ignoreCase = true) -> "room_covers/$uid/$fileName"
      clean.startsWith("posts/", ignoreCase = true) -> "posts/$uid/$fileName"
      clean.startsWith("agencies/", ignoreCase = true) -> clean
      else -> "avatars/$uid/$fileName"
    }
  }

  private fun sanitizeRemoteImageUri(raw: String?): String? {
    val clean = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
    if (clean.startsWith("file://", ignoreCase = true) ||
      clean.startsWith("content://", ignoreCase = true) ||
      clean.startsWith("/")
    ) {
      return null
    }
    return clean.take(65000)
  }

  /**
   * Syncs user profile + separate Firebase UID & deterministic Agora RTC UID mappings to RTDB.
   * Omits server-protected currency/privilege fields on client updates so zero-trust RTDB rules
   * never reject profile edits or presence refreshes when balances already exist in RTDB.
   */
  fun syncUserProfileToRtdb(
    context: Context,
    profile: UserFullProfile,
    firebaseUid: String? = null,
    rtcUid: Int = 0,
    extraFields: Map<String, Any?> = emptyMap()
  ) {
    val cleanUserId = sanitizeRtdbKey(profile.userId)
    if (cleanUserId.isBlank()) return
    try {
      val appCtx = context.applicationContext ?: context
      val resolvedFbUid = firebaseUid?.trim()?.takeIf { it.isNotBlank() }
        ?: AdminFirestoreHelper.resolveAuth(appCtx)?.currentUser?.uid
      val resolvedRtcUid = if (AgoraRtcUidMapper.isValidRtcUid(rtcUid)) {
        rtcUid
      } else {
        AgoraRtcUidMapper.resolveLocalRtcUid(appCtx, cleanUserId, resolvedFbUid)
      }

      val payload = hashMapOf<String, Any?>(
        "userId" to cleanUserId,
        "username" to profile.username.trim().ifBlank { "User_$cleanUserId" }.take(50),
        "gender" to normalizeRtdbGender(profile.gender),
        "age" to profile.age.coerceIn(1, 120),
        "country" to profile.country.trim().ifBlank { "Bangladesh" }.take(60),
        "countryFlag" to profile.countryFlag.trim().ifBlank { "🇧🇩" }.take(20),
        "bio" to profile.bio.trim().take(300),
        "userLevel" to profile.userLevel.coerceIn(1, 200),
        "firebaseUid" to resolvedFbUid,
        "rtcUid" to resolvedRtcUid,
        "updatedAt" to System.currentTimeMillis()
      )
      sanitizeRemoteImageUri(profile.profileImageUri)?.let { payload["profileImageUri"] = it }
      sanitizeRemoteImageUri(profile.backgroundImageUri)?.let { payload["backgroundImageUri"] = it }
      val savedFcm = getSavedFcmToken(appCtx)
      if (savedFcm.isNotBlank()) {
        payload["fcmToken"] = savedFcm
      }
      extraFields.forEach { (k, v) ->
        if (k !in protectedProfileFields) {
          when (k) {
            "username" -> payload[k] = v?.toString()?.trim()?.ifBlank { "User_$cleanUserId" }?.take(50)
            "gender" -> payload[k] = normalizeRtdbGender(v?.toString())
            "age" -> payload[k] = (v as? Number)?.toInt()?.coerceIn(1, 120) ?: 18
            "country" -> payload[k] = v?.toString()?.trim()?.take(60)
            "countryFlag" -> payload[k] = v?.toString()?.trim()?.take(20)
            "bio" -> payload[k] = v?.toString()?.trim()?.take(300)
            "profileImageUri", "backgroundImageUri" -> {
              sanitizeRemoteImageUri(v?.toString())?.let { payload[k] = it }
            }
            "userLevel" -> payload[k] = (v as? Number)?.toInt()?.coerceIn(1, 200) ?: 1
            else -> payload[k] = v
          }
        }
      }

      rtdbRef(appCtx, "rtc_uid_map/$resolvedRtcUid")?.setValue(
        hashMapOf<String, Any?>(
          "rtcUid" to resolvedRtcUid,
          "userId" to cleanUserId,
          "firebaseUid" to resolvedFbUid,
          "updatedAt" to System.currentTimeMillis()
        )
      )

      val writeUserNode = {
        rtdbRef(appCtx, "users/$cleanUserId")?.updateChildren(payload)
          ?.addOnFailureListener { e ->
            _lastError.value = e.message
            Log.w(TAG, "syncUserProfileToRtdb rejected for $cleanUserId: ${e.message}")
          }
        val cleanUsername = payload["username"]?.toString()?.trim().orEmpty().ifBlank { "User_$cleanUserId" }
        val resolvedDisplayId = profile.displayUserId.trim().ifBlank { cleanUserId }
        val dirPayload = hashMapOf<String, Any?>(
          "userId" to cleanUserId,
          "displayUserId" to resolvedDisplayId,
          "username" to cleanUsername,
          "usernameLower" to cleanUsername.lowercase(),
          "gender" to payload["gender"],
          "country" to payload["country"],
          "countryFlag" to payload["countryFlag"],
          "userLevel" to payload["userLevel"],
          "firebaseUid" to resolvedFbUid,
          "updatedAt" to System.currentTimeMillis()
        )
        (payload["profileImageUri"] as? String)?.let { dirPayload["profileImageUri"] = it }
        rtdbRef(appCtx, "user_directory/$cleanUserId")?.updateChildren(dirPayload)
          ?.addOnFailureListener { e ->
            Log.w(TAG, "user_directory sync notice for $cleanUserId: ${e.message}")
          }
      }

      if (!resolvedFbUid.isNullOrBlank()) {
        val uidMapTask = rtdbRef(appCtx, "uid_map/${sanitizeRtdbKey(resolvedFbUid)}")?.setValue(
          hashMapOf<String, Any?>(
            "firebaseUid" to resolvedFbUid,
            "userId" to cleanUserId,
            "rtcUid" to resolvedRtcUid,
            "updatedAt" to System.currentTimeMillis()
          )
        )
        if (uidMapTask != null) {
          uidMapTask
            .addOnSuccessListener { writeUserNode() }
            .addOnFailureListener { e ->
              _lastError.value = e.message
              Log.w(TAG, "uid_map sync failed: ${e.message}")
              writeUserNode()
            }
        } else {
          writeUserNode()
        }
      } else {
        writeUserNode()
      }
    } catch (t: Throwable) {
      _lastError.value = t.message
      Log.w(TAG, "syncUserProfileToRtdb notice: ${t.message}")
    }
  }

  fun syncLiveRoomState(context: Context, room: ActiveLiveRoom, isLocalHost: Boolean = false) {
    if (room.roomId.isBlank() || isLiveRoomClosing(room.roomId)) return
    try {
      val hostRtcUid = room.hostRtcUid.takeIf { AgoraRtcUidMapper.isValidRtcUid(it) }
        ?: AgoraRtcUidMapper.resolveParticipantRtcUid(context, room.hostUserId)
        ?: 0
      val hostFbUid = AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
      val payload = hashMapOf<String, Any?>(
        "roomId" to room.roomId,
        "agoraChannel" to AgoraRtcUidMapper.liveChannelName(room.roomId),
        "hostUserId" to room.hostUserId,
        "hostRtcUid" to hostRtcUid,
        "hostName" to room.hostName,
        "hostAvatarUri" to room.hostAvatarUri,
        "roomTitle" to room.roomTitle,
        "coverUri" to room.coverUri,
        "countryCode" to room.countryCode,
        "countryName" to room.countryName,
        "flagEmoji" to room.flagEmoji,
        "category" to room.category,
        "viewerCount" to room.viewerCount,
        "heartScore" to room.heartScore,
        "isLocked" to room.isLocked,
        "updatedAt" to System.currentTimeMillis()
      )
      if (!hostFbUid.isNullOrBlank()) {
        payload["hostFirebaseUid"] = hostFbUid
      }
      val ref = rtdbRef(context, "live_rooms/${room.roomId}") ?: return
      if (isLocalHost) {
        ref.onDisconnect().removeValue()
      }
      ref.updateChildren(payload).addOnFailureListener { e ->
        _lastError.value = e.message
        Log.w(TAG, "syncLiveRoomState rejected (${room.roomId}): ${e.message}")
      }
    } catch (t: Throwable) {
      _lastError.value = t.message
      Log.w(TAG, "syncLiveRoomState notice: ${t.message}")
    }
  }

  fun removeLiveRoomState(context: Context, roomId: String) {
    if (roomId.isBlank()) return
    markLiveRoomClosing(roomId)
    try {
      val ref = rtdbRef(context, "live_rooms/$roomId")
      ref?.onDisconnect()?.cancel()
      ref?.removeValue()
    } catch (t: Throwable) {
      Log.w(TAG, "removeLiveRoomState notice: ${t.message}")
    }
  }

  fun attachLiveRoomViewerPresence(
    context: Context,
    roomId: String,
    userId: String,
    username: String,
    avatarUri: String?,
    level: Int,
    rtcUid: Int,
    displayUserId: String = ""
  ) {
    if (roomId.isBlank() || userId.isBlank()) return
    try {
      val resolvedDisplayId = displayUserId.trim().ifBlank {
        UserProfileStorage.getProfileForUser(context, userId).displayUserId
      }
      val ref = rtdbRef(context, "live_rooms/$roomId/viewers/$userId") ?: return
      ref.onDisconnect().removeValue()
      ref.setValue(
        hashMapOf<String, Any?>(
          "userId" to userId,
          "displayUserId" to resolvedDisplayId,
          "username" to username,
          "avatarUri" to avatarUri,
          "level" to level,
          "rtcUid" to rtcUid,
          "joinedAt" to ServerValue.TIMESTAMP
        )
      )
    } catch (t: Throwable) {
      Log.w(TAG, "attachLiveRoomViewerPresence notice: ${t.message}")
    }
  }

  fun detachLiveRoomViewerPresence(context: Context, roomId: String, userId: String) {
    if (roomId.isBlank() || userId.isBlank()) return
    try {
      val ref = rtdbRef(context, "live_rooms/$roomId/viewers/$userId")
      ref?.onDisconnect()?.cancel()
      ref?.removeValue()
    } catch (t: Throwable) {
      Log.w(TAG, "detachLiveRoomViewerPresence notice: ${t.message}")
    }
  }

  fun observeLiveRoomsInRtdb(
    context: Context,
    onRoomsChanged: (List<ActiveLiveRoom>) -> Unit
  ): () -> Unit = observeLiveRoomsInRtdb(context, onRoomsChanged, null)

  fun observeLiveRoomsInRtdb(
    context: Context,
    onRoomsChanged: (List<ActiveLiveRoom>) -> Unit,
    onCancelled: ((DatabaseError) -> Unit)?
  ): () -> Unit {
    val ref = rtdbRef(context, "live_rooms") ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val rooms = snapshot.children.mapNotNull { child ->
          try {
            val rId = snapStr(child, "roomId") ?: child.key ?: return@mapNotNull null
            if (isLiveRoomClosing(rId)) return@mapNotNull null
            val hId = snapStr(child, "hostUserId") ?: snapStr(child, "hostUid") ?: return@mapNotNull null
            val hRtcUid = snapInt(child, "hostRtcUid") ?: 0
            if (AgoraRtcUidMapper.isValidRtcUid(hRtcUid)) {
              AgoraRtcUidMapper.registerRemoteMapping(context, hId, hRtcUid)
            }
            val rTitle = snapStr(child, "roomTitle") ?: snapStr(child, "title") ?: "Live Room"
            ActiveLiveRoom(
              roomId = rId,
              hostUserId = hId,
              hostName = snapStr(child, "hostName") ?: "Host",
              hostAvatarUri = snapStr(child, "hostAvatarUri"),
              hostAvatarRes = com.erlive.app.R.drawable.img_streamer_girl,
              roomTitle = rTitle,
              coverUri = snapStr(child, "coverUri"),
              countryCode = snapStr(child, "countryCode") ?: "BD",
              countryName = snapStr(child, "countryName") ?: "Bangladesh",
              flagEmoji = snapStr(child, "flagEmoji") ?: "🇧🇩",
              category = snapStr(child, "category") ?: "Explore",
              startTimeMs = snapLong(child, "startTimeMs") ?: snapLong(child, "updatedAt") ?: System.currentTimeMillis(),
              viewerCount = (snapInt(child, "viewerCount") ?: 1).coerceAtLeast(1),
              heartScore = snapLong(child, "heartScore") ?: 0L,
              isLocked = snapBool(child, "isLocked") ?: false,
              hostRtcUid = hRtcUid
            )
          } catch (_: Throwable) {
            null
          }
        }
        onRoomsChanged(rooms)
      }

      override fun onCancelled(error: DatabaseError) {
        _lastError.value = error.message
        Log.w(TAG, "observeLiveRoomsInRtdb cancelled: ${error.message}")
        onCancelled?.invoke(error)
      }
    }
    ref.addValueEventListener(listener)
    return {
      try {
        ref.removeEventListener(listener)
      } catch (_: Throwable) {}
    }
  }

  fun syncPartyRoomState(
    context: Context,
    room: SavedAudioRoom,
    occupiedCount: Int? = null
  ) {
    if (room.id.isBlank() || isPartyRoomClosing(room.id)) return
    try {
      val activeUid = UserProfileStorage.getActiveUserId(context)
      val hostUid = room.creatorUserId.ifBlank { activeUid }
      val hostRtcUid = AgoraRtcUidMapper.resolveParticipantRtcUid(context, hostUid) ?: 0
      val hostFbUid = AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
      val isLocalHost = hostUid == activeUid
      val payload = hashMapOf<String, Any?>(
        "roomId" to room.id,
        "agoraChannel" to AgoraRtcUidMapper.partyChannelName(room.id),
        "hostUid" to hostUid,
        "hostRtcUid" to hostRtcUid,
        "roomTitle" to room.title.ifBlank { "Voice Party Lounge" },
        "seatCount" to room.seatCount,
        "country" to room.country,
        "flagEmoji" to room.flagEmoji,
        "creatorUserName" to room.creatorUserName,
        "coverUriString" to room.coverUriString,
        "roomTag" to room.roomTag,
        "roomSkinId" to room.roomSkinId,
        "customSkinUriString" to room.customSkinUriString,
        "isLocked" to room.isLocked,
        "updatedAt" to System.currentTimeMillis()
      )
      if (!hostFbUid.isNullOrBlank()) {
        payload["hostFirebaseUid"] = hostFbUid
      }
      if (occupiedCount != null) {
        payload["occupiedCount"] = occupiedCount
      }
      val ref = rtdbRef(context, "party_rooms/${room.id}") ?: return
      if (isLocalHost) {
        ref.onDisconnect().removeValue()
      }
      ref.updateChildren(payload)
        .addOnFailureListener { e ->
          _lastError.value = e.message
          Log.w(TAG, "syncPartyRoomState rejected (${room.id}): ${e.message}")
        }
    } catch (t: Throwable) {
      _lastError.value = t.message
      Log.w(TAG, "syncPartyRoomState notice: ${t.message}")
    }
  }

  fun removePartyRoomState(context: Context, roomId: String) {
    if (roomId.isBlank()) return
    markPartyRoomClosing(roomId)
    try {
      val ref = rtdbRef(context, "party_rooms/$roomId")
      ref?.onDisconnect()?.cancel()
      ref?.removeValue()
    } catch (t: Throwable) {
      Log.w(TAG, "removePartyRoomState notice: ${t.message}")
    }
  }

  /**
   * Mirrors Party Room seat state to RTDB `party_rooms/{roomId}/seats/{seatNumber}` and attaches
   * `onDisconnect()` cleanup when [isLocalUserSeat] is occupied so abruptly disconnected users never
   * stay stuck on a seat.
   */
  fun syncPartySeatStateToRtdb(
    context: Context,
    roomId: String,
    seat: AtomicPartySeat,
    isLocalUserSeat: Boolean = false
  ) {
    if (roomId.isBlank() || seat.seatNumber !in 1..32 || isPartyRoomClosing(roomId)) return
    try {
      val seatRef = rtdbRef(context, "party_rooms/$roomId/seats/${seat.seatNumber}") ?: return
      val occUid = seat.userId?.trim()?.takeIf { it.isNotBlank() }
      val ownerRef = occUid?.let { rtdbRef(context, "party_rooms/$roomId/seat_owners/$it") }

      if (isLocalUserSeat && seat.isOccupied && occUid != null) {
        val clearedOnDisconnect = hashMapOf<String, Any?>(
          "seatNumber" to seat.seatNumber,
          "isOccupied" to false,
          "isLocked" to seat.isLocked,
          "userId" to null,
          "userName" to null,
          "userAvatarUri" to null,
          "rtcUid" to null,
          "isMuted" to false,
          "isMutedByHost" to false,
          "isSpeaking" to false,
          "sessionId" to null,
          "updatedAt" to ServerValue.TIMESTAMP
        )
        seatRef.onDisconnect().updateChildren(clearedOnDisconnect)
        ownerRef?.onDisconnect()?.removeValue()
      } else if (!seat.isOccupied) {
        seatRef.onDisconnect().cancel()
        ownerRef?.onDisconnect()?.cancel()
      }

      val occupantRtcUid = if (seat.isOccupied && occUid != null) {
        AgoraRtcUidMapper.resolveParticipantRtcUid(context, occUid) ?: 0
      } else {
        null
      }

      val seatPayload = hashMapOf<String, Any?>(
        "seatNumber" to seat.seatNumber,
        "isOccupied" to seat.isOccupied,
        "isLocked" to seat.isLocked,
        "userId" to occUid,
        "userName" to seat.userName,
        "userAvatarUri" to seat.userAvatarUri,
        "userFrameId" to seat.userFrameId,
        "frameStyle" to seat.userFrameId,
        "userFrameUrl" to seat.userFrameUrl,
        "frameUrl" to seat.userFrameUrl,
        "userGender" to seat.userGender,
        "userCountry" to seat.userCountry,
        "userCountryFlag" to seat.userCountryFlag,
        "rtcUid" to occupantRtcUid,
        "userLevel" to seat.userLevel,
        "isMuted" to seat.isMuted,
        "isMutedByHost" to seat.isMutedByHost,
        "isSpeaking" to seat.isSpeaking,
        "sessionId" to seat.sessionId,
        "updatedAt" to System.currentTimeMillis()
      )
      seatRef.updateChildren(seatPayload)

      if (seat.isOccupied && occUid != null) {
        ownerRef?.setValue(
          hashMapOf<String, Any?>(
            "userId" to occUid,
            "seatNumber" to seat.seatNumber,
            "rtcUid" to occupantRtcUid,
            "sessionId" to seat.sessionId,
            "updatedAt" to System.currentTimeMillis()
          )
        )
      }
    } catch (t: Throwable) {
      Log.w(TAG, "syncPartySeatStateToRtdb notice: ${t.message}")
    }
  }

  fun removePartySeatPresence(context: Context, roomId: String, seatNumber: Int, userId: String) {
    if (roomId.isBlank() || isPartyRoomClosing(roomId)) return
    try {
      if (seatNumber in 1..32) {
        val seatRef = rtdbRef(context, "party_rooms/${sanitizeRtdbKey(roomId)}/seats/$seatNumber")
        seatRef?.onDisconnect()?.cancel()
        seatRef?.runTransaction(object : Transaction.Handler {
          override fun doTransaction(currentData: MutableData): Transaction.Result {
            // Do not re-create a deleted seat/room sub-node if the node does not exist
            if (currentData.value == null || isPartyRoomClosing(roomId)) {
              return Transaction.success(currentData)
            }
            val existingLocked = (currentData.child("isLocked").value as? Boolean) ?: false
            currentData.child("seatNumber").value = seatNumber
            currentData.child("isOccupied").value = false
            currentData.child("isLocked").value = existingLocked
            currentData.child("userId").value = null
            currentData.child("userName").value = null
            currentData.child("userAvatarUri").value = null
            currentData.child("rtcUid").value = null
            currentData.child("isMuted").value = false
            currentData.child("isSpeaking").value = false
            currentData.child("sessionId").value = null
            currentData.child("updatedAt").value = System.currentTimeMillis()
            return Transaction.success(currentData)
          }

          override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {}
        })
      }
      if (userId.isNotBlank()) {
        val ownerRef = rtdbRef(context, "party_rooms/${sanitizeRtdbKey(roomId)}/seat_owners/${sanitizeRtdbKey(userId)}")
        ownerRef?.onDisconnect()?.cancel()
        ownerRef?.removeValue()
      }
    } catch (t: Throwable) {
      Log.w(TAG, "removePartySeatPresence notice: ${t.message}")
    }
  }

  fun observePartyRoomSeatsInRtdb(
    context: Context,
    roomId: String,
    onSeatsChanged: (Map<Int, AtomicPartySeat>) -> Unit
  ): () -> Unit {
    if (roomId.isBlank()) return {}
    val ref = rtdbRef(context, "party_rooms/$roomId/seats") ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val map = mutableMapOf<Int, AtomicPartySeat>()
        for (child in snapshot.children) {
          try {
            val sNum = snapInt(child, "seatNumber")
              ?: child.key?.toIntOrNull()
              ?: continue
            if (sNum !in 1..32) continue
            val isOcc = snapBool(child, "isOccupied") ?: false
            val uId = if (isOcc) snapStr(child, "userId") else null
            val rtcUid = snapInt(child, "rtcUid")
            if (isOcc && !uId.isNullOrBlank() && rtcUid != null && AgoraRtcUidMapper.isValidRtcUid(rtcUid)) {
              AgoraRtcUidMapper.registerRemoteMapping(context, uId, rtcUid)
            }
            map[sNum] = AtomicPartySeat(
              seatNumber = sNum,
              isOccupied = isOcc && !uId.isNullOrBlank(),
              isLocked = snapBool(child, "isLocked") ?: false,
              userId = uId,
              userName = if (isOcc) snapStr(child, "userName") else null,
              userAvatarUri = if (isOcc) snapStr(child, "userAvatarUri") else null,
              userFrameId = if (isOcc) (snapStr(child, "userFrameId") ?: snapStr(child, "frameStyle")) else null,
              userFrameUrl = if (isOcc) (snapStr(child, "userFrameUrl") ?: snapStr(child, "frameUrl")) else null,
              userLevel = snapInt(child, "userLevel") ?: 1,
              userGender = if (isOcc) (snapStr(child, "userGender") ?: "Male") else "Male",
              userCountry = if (isOcc) (snapStr(child, "userCountry") ?: "Bangladesh") else "Bangladesh",
              userCountryFlag = if (isOcc) (snapStr(child, "userCountryFlag") ?: "🇧🇩") else "🇧🇩",
              isMuted = if (isOcc) (snapBool(child, "isMuted") ?: false) else false,
              isMutedByHost = if (isOcc) (snapBool(child, "isMutedByHost") ?: false) else false,
              isSpeaking = if (isOcc) (snapBool(child, "isSpeaking") ?: false) else false,
              sessionId = if (isOcc) snapStr(child, "sessionId") else null,
              updatedAtMs = snapLong(child, "updatedAt") ?: 0L
            )
          } catch (_: Throwable) {}
        }
        onSeatsChanged(map)
      }

      override fun onCancelled(error: DatabaseError) {
        _lastError.value = error.message
        Log.w(TAG, "observePartyRoomSeatsInRtdb cancelled: ${error.message}")
      }
    }
    ref.addValueEventListener(listener)
    return {
      try {
        ref.removeEventListener(listener)
      } catch (_: Throwable) {}
    }
  }

  fun syncLivePkState(
    context: Context,
    roomId: String,
    isPkActive: Boolean,
    hostName: String,
    hostScore: Long,
    opponentId: String,
    opponentName: String,
    opponentScore: Long,
    secondsRemaining: Int
  ) {
    if (roomId.isBlank()) return
    try {
      val pkMap = hashMapOf<String, Any?>(
        "isPkActive" to isPkActive,
        "hostName" to hostName,
        "hostScore" to hostScore,
        "opponentId" to opponentId,
        "opponentName" to opponentName,
        "opponentScore" to opponentScore,
        "secondsRemaining" to secondsRemaining,
        "updatedAt" to System.currentTimeMillis()
      )
      rtdbRef(context, "live_rooms/$roomId/pk")?.setValue(pkMap)

      AdminFirestoreHelper.openNamedFirestore(context)
        ?.collection("live_rooms")
        ?.document(roomId)
        ?.set(
          hashMapOf("pk" to pkMap, "updatedAt" to com.google.firebase.Timestamp.now()),
          com.google.firebase.firestore.SetOptions.merge()
        )
    } catch (t: Throwable) {
      Log.w(TAG, "syncLivePkState notice: ${t.message}")
    }
  }

  fun saveFcmToken(context: Context, token: String) {
    val clean = token.trim()
    if (clean.isBlank()) return
    try {
      val appCtx = context.applicationContext ?: context
      appCtx.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_FCM_TOKEN, clean)
        .apply()

      if (UserProfileStorage.isLoggedIn(appCtx)) {
        val activePid = sanitizeRtdbKey(UserProfileStorage.getActiveUserId(appCtx))
        val fbUser = AdminFirestoreHelper.resolveAuth(appCtx)?.currentUser
        if (activePid.isNotBlank() && fbUser != null) {
          val prof = UserProfileStorage.getProfileForUser(appCtx, activePid)
          rtdbRef(appCtx, "users/$activePid")?.updateChildren(
            hashMapOf<String, Any?>(
              "userId" to activePid,
              "username" to prof.username.trim().ifBlank { "User_$activePid" }.take(50),
              "fcmToken" to clean,
              "updatedAt" to System.currentTimeMillis()
            )
          )
          AdminFirestoreHelper.openNamedFirestore(appCtx)
            ?.collection("users")
            ?.document(activePid)
            ?.set(
              hashMapOf("fcmToken" to clean, "updatedAt" to com.google.firebase.Timestamp.now()),
              com.google.firebase.firestore.SetOptions.merge()
            )
        }
      }
    } catch (t: Throwable) {
      Log.w(TAG, "saveFcmToken notice: ${t.message}")
    }
  }

  fun getSavedFcmToken(context: Context): String {
    return try {
      context.applicationContext
        .getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE)
        .getString(KEY_FCM_TOKEN, "")
        .orEmpty()
    } catch (_: Throwable) {
      ""
    }
  }

  fun registerCurrentFcmToken(context: Context) {
    try {
      val appCtx = context.applicationContext ?: context
      if (FirebaseApp.getApps(appCtx).isEmpty()) {
        FirebaseApp.initializeApp(appCtx) ?: return
      }
      FirebaseMessaging.getInstance().token
        .addOnSuccessListener { token ->
          if (!token.isNullOrBlank()) {
            saveFcmToken(appCtx, token)
          }
        }
        .addOnFailureListener { err ->
          Log.w(TAG, "FCM token fetch skipped: ${err.message}")
        }
    } catch (t: Throwable) {
      Log.w(TAG, "registerCurrentFcmToken notice: ${t.message}")
    }
  }

  fun uploadMediaUri(
    context: Context,
    remotePath: String,
    localUri: Uri,
    onComplete: (downloadUrl: String?, error: String?) -> Unit
  ) {
    try {
      val storage = resolveStorage(context)
      if (storage == null) {
        onComplete(null, "Firebase Storage is not configured yet.")
        return
      }
      val normalizedPath = normalizeStorageUploadPath(context, remotePath)
      val ref = storage.reference.child(normalizedPath)
      ref.putFile(localUri)
        .continueWithTask { task ->
          if (!task.isSuccessful) {
            throw (task.exception ?: IllegalStateException("Upload failed"))
          }
          ref.downloadUrl
        }
        .addOnSuccessListener { uri ->
          onComplete(uri.toString(), null)
        }
        .addOnFailureListener { err ->
          onComplete(null, err.message ?: "Upload failed")
        }
    } catch (t: Throwable) {
      onComplete(null, t.message ?: "Storage error")
    }
  }

  /**
   * Uploads an image to Firebase Storage if reachable, otherwise compresses it into a compact
   * `data:image/jpeg;base64,...` URI so avatars, covers, and room skins render on every device.
   */
  suspend fun uploadImageWithCompactFallback(
    context: Context,
    sourceUri: Uri,
    storagePath: String,
    maxDim: Int = 320
  ): String {
    val rawStr = sourceUri.toString().trim()
    if (rawStr.startsWith("https://", ignoreCase = true) ||
      rawStr.startsWith("http://", ignoreCase = true) ||
      rawStr.startsWith("data:image", ignoreCase = true)
    ) {
      return rawStr
    }
    val appCtx = context.applicationContext ?: context
    val normalizedPath = normalizeStorageUploadPath(appCtx, storagePath)
    val isProfileLike = storagePath.contains("profile", ignoreCase = true) ||
      storagePath.contains("avatar", ignoreCase = true) ||
      storagePath.contains("cover", ignoreCase = true)
    val persistedFile = LocalImageStorage.saveUriLocally(
      context = appCtx,
      sourceUri = sourceUri,
      imageType = if (isProfileLike) {
        LocalImageStorage.ImageType.PROFILE
      } else {
        LocalImageStorage.ImageType.ROOM_COVER
      },
      identifier = normalizedPath.replace("/", "_").takeLast(40)
    )
    val uploadUri = persistedFile?.let { Uri.fromFile(it) } ?: sourceUri
    if (!android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
      val uploadedUrl = withTimeoutOrNull(4500L) {
        suspendCancellableCoroutine<String?> { cont ->
          uploadMediaUri(appCtx, normalizedPath, uploadUri) { url, _ ->
            if (cont.isActive) cont.resume(url?.takeIf { it.isNotBlank() })
          }
        }
      }
      if (!uploadedUrl.isNullOrBlank()) {
        return uploadedUrl
      }
    }
    return LocalImageStorage.compressUriToCompactDataUri(appCtx, uploadUri, maxDim = maxDim, maxBytes = 24_000)
      ?: uploadUri.toString()
  }

  /**
   * Uploads catalog assets (.svga, .mp4 videos, or standard images) preserving raw bytes and
   * file extensions for SVGA & videos instead of converting them into JPEG.
   */
  suspend fun uploadCatalogAssetWithFallback(
    context: Context,
    sourceUri: Uri,
    storageBasePath: String,
    maxDim: Int = 360
  ): String {
    val rawStr = sourceUri.toString().trim()
    if (rawStr.startsWith("https://", ignoreCase = true) ||
      rawStr.startsWith("http://", ignoreCase = true) ||
      rawStr.startsWith("data:image", ignoreCase = true) ||
      rawStr.startsWith("data:application/svga", ignoreCase = true)
    ) {
      return rawStr
    }
    val appCtx = context.applicationContext ?: context
    val cleanBase = storageBasePath
      .removeSuffix(".jpg")
      .removeSuffix(".jpeg")
      .removeSuffix(".png")
      .removeSuffix(".svga")
      .removeSuffix(".mp4")

    if (LocalImageStorage.isSvgaContentUri(appCtx, sourceUri)) {
      val localSvga = LocalImageStorage.saveRawMediaLocally(
        context = appCtx,
        sourceUri = sourceUri,
        subDir = "persistent_catalog_media",
        prefix = cleanBase.replace("/", "_").takeLast(36),
        extension = "svga"
      )
      val uploadUri = localSvga?.let { Uri.fromFile(it) } ?: sourceUri
      val remotePath = normalizeStorageUploadPath(appCtx, "$cleanBase.svga")
      if (!android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
        val uploadedUrl = withTimeoutOrNull(12_000L) {
          suspendCancellableCoroutine<String?> { cont ->
            uploadMediaUri(appCtx, remotePath, uploadUri) { url, _ ->
              if (cont.isActive) cont.resume(url?.takeIf { it.isNotBlank() })
            }
          }
        }
        if (!uploadedUrl.isNullOrBlank()) {
          return uploadedUrl
        }
      }
      return localSvga?.let { LocalImageStorage.encodeFileToDataUriIfCompact(it, "application/svga") }
        ?: uploadUri.toString()
    }

    if (LocalImageStorage.isVideoContentUri(appCtx, sourceUri)) {
      val videoExt = LocalImageStorage.resolveVideoExtension(appCtx, sourceUri)
      val localVideo = LocalImageStorage.saveRawMediaLocally(
        context = appCtx,
        sourceUri = sourceUri,
        subDir = "persistent_catalog_media",
        prefix = cleanBase.replace("/", "_").takeLast(36),
        extension = videoExt
      )
      val uploadUri = localVideo?.let { Uri.fromFile(it) } ?: sourceUri
      val remotePath = normalizeStorageUploadPath(appCtx, "$cleanBase.$videoExt")
      if (!android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
        val uploadedUrl = withTimeoutOrNull(15_000L) {
          suspendCancellableCoroutine<String?> { cont ->
            uploadMediaUri(appCtx, remotePath, uploadUri) { url, _ ->
              if (cont.isActive) cont.resume(url?.takeIf { it.isNotBlank() })
            }
          }
        }
        if (!uploadedUrl.isNullOrBlank()) {
          return uploadedUrl
        }
      }
      return uploadUri.toString()
    }

    return uploadImageWithCompactFallback(
      context = appCtx,
      sourceUri = sourceUri,
      storagePath = "$cleanBase.jpg",
      maxDim = maxDim
    )
  }

  /**
   * Allocates the next monotonic 1-based user serial ID via RTDB `counters/user_serial`.
   */
  suspend fun allocateNextSerialIdInRtdb(context: Context): Long? {
    val appCtx = context.applicationContext ?: context
    if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return null
    val db = resolveRealtimeDatabase(appCtx) ?: return null
    try { db.goOnline() } catch (_: Throwable) {}
    val ref = db.getReference("counters/user_serial")
    val currentUser = AdminFirestoreHelper.resolveAuth(appCtx)?.currentUser
    if (currentUser != null) {
      withTimeoutOrNull(3000L) {
        suspendCancellableCoroutine<Unit> { cont ->
          currentUser.getIdToken(false).addOnCompleteListener {
            if (cont.isActive) cont.resume(Unit)
          }
        }
      }
    }
    return withTimeoutOrNull(7500L) {
      repeat(3) {
        val allocated = suspendCancellableCoroutine<Long?> { cont ->
          try {
            ref.runTransaction(object : Transaction.Handler {
              override fun doTransaction(currentData: MutableData): Transaction.Result {
                val existing = (currentData.child("lastSerial").value as? Number)?.toLong() ?: 0L
                val next = if (existing < 99L) 100L else existing + 1L
                currentData.child("lastSerial").value = next
                currentData.child("updatedAt").value = System.currentTimeMillis()
                return Transaction.success(currentData)
              }

              override fun onComplete(
                error: DatabaseError?,
                committed: Boolean,
                currentData: DataSnapshot?
              ) {
                if (!cont.isActive) return
                if (error == null && committed) {
                  val valLong = currentData?.child("lastSerial")?.getValue(Long::class.java)
                  cont.resume(valLong)
                } else {
                  _lastError.value = error?.message
                  cont.resume(null)
                }
              }
            })
          } catch (_: Throwable) {
            if (cont.isActive) cont.resume(null)
          }
        }
        if (allocated != null && allocated >= 100L) return@withTimeoutOrNull allocated
      }
      null
    }
  }

  suspend fun lookupUidMapInRtdb(context: Context, firebaseUid: String): String? {
    val cleanFbUid = sanitizeRtdbKey(firebaseUid)
    if (cleanFbUid.isBlank()) return null
    if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return null
    val ref = rtdbRef(context, "uid_map/$cleanFbUid") ?: return null
    return withTimeoutOrNull(2500L) {
      suspendCancellableCoroutine { cont ->
        try {
          ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
              if (!cont.isActive) return
              val uid = snapshot.child("userId").getValue(String::class.java)?.trim()
              cont.resume(uid?.takeIf { it.isNotBlank() })
            }

            override fun onCancelled(error: DatabaseError) {
              if (cont.isActive) cont.resume(null)
            }
          })
        } catch (_: Throwable) {
          if (cont.isActive) cont.resume(null)
        }
      }
    }
  }

  suspend fun lookupAuthAccountInRtdb(context: Context, safeAccountKey: String): String? {
    val cleanKey = sanitizeRtdbKey(safeAccountKey)
    if (cleanKey.isBlank()) return null
    if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return null
    val ref = rtdbRef(context, "auth_accounts/$cleanKey") ?: return null
    return withTimeoutOrNull(2500L) {
      suspendCancellableCoroutine { cont ->
        try {
          ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
              if (!cont.isActive) return
              val uid = snapshot.child("userId").getValue(String::class.java)?.trim()
              cont.resume(uid?.takeIf { it.isNotBlank() })
            }

            override fun onCancelled(error: DatabaseError) {
              if (cont.isActive) cont.resume(null)
            }
          })
        } catch (_: Throwable) {
          if (cont.isActive) cont.resume(null)
        }
      }
    }
  }

  fun saveAuthAccountInRtdb(
    context: Context,
    safeAccountKey: String,
    userId: String,
    firebaseUid: String? = null,
    provider: String = "GOOGLE",
    authId: String = safeAccountKey
  ) {
    val cleanKey = sanitizeRtdbKey(safeAccountKey)
    if (cleanKey.isBlank() || userId.isBlank()) return
    try {
      val resolvedFbUid = firebaseUid?.takeIf { it.isNotBlank() }
        ?: AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
      val resolvedAuthId = authId.trim().ifBlank { cleanKey }
      rtdbRef(context, "auth_accounts/$cleanKey")?.updateChildren(
        hashMapOf<String, Any?>(
          "userId" to userId,
          "firebaseUid" to resolvedFbUid,
          "provider" to provider,
          "authId" to resolvedAuthId,
          "updatedAt" to System.currentTimeMillis()
        )
      )?.addOnFailureListener { e ->
        _lastError.value = e.message
        Log.w(TAG, "saveAuthAccountInRtdb failed: ${e.message}")
      }
    } catch (_: Throwable) {}
  }

  @Suppress("UNCHECKED_CAST")
  suspend fun fetchUserProfileSnapshotInRtdb(context: Context, userId: String): Map<String, Any?>? {
    if (userId.isBlank()) return null
    val ref = rtdbRef(context, "users/$userId") ?: return null
    return suspendCancellableCoroutine { cont ->
      try {
        ref.addListenerForSingleValueEvent(object : ValueEventListener {
          override fun onDataChange(snapshot: DataSnapshot) {
            if (!cont.isActive) return
            val map = snapshot.value as? Map<String, Any?>
            cont.resume(map)
          }

          override fun onCancelled(error: DatabaseError) {
            if (cont.isActive) cont.resume(null)
          }
        })
      } catch (_: Throwable) {
        if (cont.isActive) cont.resume(null)
      }
    }
  }

  @Suppress("UNCHECKED_CAST")
  fun observeUserProfileInRtdb(
    context: Context,
    userId: String,
    onUpdate: (Map<String, Any?>) -> Unit
  ): () -> Unit {
    if (userId.isBlank()) return {}
    val ref = rtdbRef(context, "users/$userId") ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val map = snapshot.value as? Map<String, Any?> ?: return
        onUpdate(map)
      }

      override fun onCancelled(error: DatabaseError) {
        _lastError.value = error.message
      }
    }
    ref.addValueEventListener(listener)
    return {
      try {
        ref.removeEventListener(listener)
      } catch (_: Throwable) {}
    }
  }

  fun syncUserProfileExtraToRtdb(context: Context, userId: String, fields: Map<String, Any?>) {
    val cleanId = sanitizeRtdbKey(userId)
    if (cleanId.isBlank() || fields.isEmpty()) return
    try {
      val prof = UserProfileStorage.getProfileForUser(context, cleanId)
      val fbUid = AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
      val safeFields = hashMapOf<String, Any?>(
        "userId" to cleanId,
        "username" to prof.username.trim().ifBlank { "User_$cleanId" }.take(50)
      )
      if (!fbUid.isNullOrBlank()) {
        safeFields["firebaseUid"] = fbUid
      }
      fields.forEach { (k, v) ->
        if (k !in protectedProfileFields) {
          when (k) {
            "username" -> safeFields[k] = v?.toString()?.trim()?.ifBlank { "User_$cleanId" }?.take(50)
            "gender" -> safeFields[k] = normalizeRtdbGender(v?.toString())
            "age" -> safeFields[k] = (v as? Number)?.toInt()?.coerceIn(1, 120) ?: 18
            "country" -> safeFields[k] = v?.toString()?.trim()?.take(60)
            "countryFlag" -> safeFields[k] = v?.toString()?.trim()?.take(20)
            "bio" -> safeFields[k] = v?.toString()?.trim()?.take(300)
            "profileImageUri", "backgroundImageUri" -> {
              sanitizeRemoteImageUri(v?.toString())?.let { safeFields[k] = it }
            }
            "userLevel" -> safeFields[k] = (v as? Number)?.toInt()?.coerceIn(1, 200) ?: 1
            else -> safeFields[k] = v
          }
        }
      }
      rtdbRef(context, "users/$cleanId")?.updateChildren(safeFields)
        ?.addOnFailureListener { e ->
          _lastError.value = e.message
          Log.w(TAG, "syncUserProfileExtraToRtdb rejected for $cleanId: ${e.message}")
        }
    } catch (_: Throwable) {}
  }

  private fun parseAdminStaffSnapshot(snapshot: DataSnapshot, fallbackUid: String): AdminAuthSession? {
    if (!snapshot.exists()) return null
    val status = snapshot.child("status").getValue(String::class.java)?.trim()?.uppercase() ?: "REVOKED"
    val role = AdminRole.fromStringOrNull(snapshot.child("role").getValue(String::class.java))
    val uid = snapshot.child("adminUid").getValue(String::class.java)?.takeIf { it.isNotBlank() }
      ?: snapshot.child("uid").getValue(String::class.java)?.takeIf { it.isNotBlank() }
      ?: snapshot.key
      ?: fallbackUid
    val email = snapshot.child("email").getValue(String::class.java).orEmpty()
    val displayName = snapshot.child("displayName").getValue(String::class.java).orEmpty()
    val country = snapshot.child("assignedCountry").getValue(String::class.java) ?: "Bangladesh"
    val agencyId = snapshot.child("assignedAgencyId").getValue(String::class.java) ?: ""
    val customPermsSnapshot = snapshot.child("customPermissions")
    val customPerms = if (customPermsSnapshot.exists()) {
      customPermsSnapshot.children.mapNotNull { c ->
        val name = c.getValue(String::class.java) ?: return@mapNotNull null
        AdminPermission.entries.firstOrNull { it.name == name }
      }.toSet()
    } else null
    val badgeTitle = snapshot.child("staffBadgeTitle").getValue(String::class.java).orEmpty()
    val badgeUri = snapshot.child("staffBadgeUri").getValue(String::class.java)?.ifBlank { null }
    val canGiveFrames = snapshot.child("canGiveFrames").getValue(Boolean::class.java) ?: false
    val grantedAccessFrameIds = snapshot.child("grantedAccessFrameIds").children.mapNotNull {
      it.getValue(String::class.java)?.takeIf { s -> s.isNotBlank() }
    }
    val pNumber = com.example.admin.model.normalizePNumber(
      snapshot.child("pNumber").getValue(String::class.java).orEmpty()
    )
    val customCommissionRate = (snapshot.child("customCommissionRate").value as? Number)?.toDouble() ?: -1.0

    if (status != "ACTIVE" || role == null) {
      return AdminAuthSession(
        isAuthenticated = true,
        isAuthorized = false,
        firebaseUid = uid,
        email = email,
        staffStatus = status,
        errorMessage = "Access Denied: Staff account status is $status."
      )
    }
    return AdminAuthSession(
      isAuthenticated = true,
      isAuthorized = true,
      firebaseUid = uid,
      email = email,
      displayName = displayName.ifBlank { email.substringBefore("@") },
      role = role,
      assignedCountry = country,
      assignedAgencyId = agencyId,
      staffStatus = status,
      sessionToken = AdminSecurity.generateSessionToken(uid, role),
      customPermissions = customPerms,
      staffBadgeTitle = badgeTitle,
      staffBadgeUri = badgeUri,
      canGiveFrames = canGiveFrames,
      grantedAccessFrameIds = grantedAccessFrameIds,
      pNumber = pNumber,
      customCommissionRate = customCommissionRate
    )
  }

  suspend fun fetchAdminStaffInRtdb(context: Context, firebaseUid: String): AdminAuthSession? {
    if (firebaseUid.isBlank()) return null
    val ref = rtdbRef(context, "admin_staff/$firebaseUid") ?: return null
    return suspendCancellableCoroutine { cont ->
      try {
        ref.addListenerForSingleValueEvent(object : ValueEventListener {
          override fun onDataChange(snapshot: DataSnapshot) {
            if (!cont.isActive) return
            cont.resume(parseAdminStaffSnapshot(snapshot, firebaseUid))
          }

          override fun onCancelled(error: DatabaseError) {
            if (cont.isActive) cont.resume(null)
          }
        })
      } catch (_: Throwable) {
        if (cont.isActive) cont.resume(null)
      }
    }
  }

  suspend fun findAdminStaffByEmailInRtdb(context: Context, email: String): AdminAuthSession? {
    val cleanEmail = email.trim().lowercase()
    if (cleanEmail.isBlank()) return null
    val ref = rtdbRef(context, "admin_staff") ?: return null
    return suspendCancellableCoroutine { cont ->
      try {
        ref.orderByChild("email").equalTo(cleanEmail).limitToFirst(1)
          .addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
              if (!cont.isActive) return
              val first = snapshot.children.firstOrNull()
              if (first == null) {
                cont.resume(null)
              } else {
                cont.resume(parseAdminStaffSnapshot(first, first.key.orEmpty()))
              }
            }

            override fun onCancelled(error: DatabaseError) {
              if (cont.isActive) cont.resume(null)
            }
          })
      } catch (_: Throwable) {
        if (cont.isActive) cont.resume(null)
      }
    }
  }

  fun writeAdminStaffToRtdb(context: Context, staff: AdminStaffMember) {
    if (staff.uid.isBlank()) return
    try {
      val map = hashMapOf<String, Any?>(
        "adminUid" to staff.uid,
        "uid" to staff.uid,
        "email" to staff.email.lowercase(),
        "userPid" to staff.userPid,
        "displayName" to staff.displayName,
        "role" to staff.role.name,
        "assignedCountry" to staff.assignedCountry,
        "assignedAgencyId" to staff.assignedAgencyId,
        "status" to staff.status,
        "assignedByUid" to staff.assignedByUid,
        "updatedAt" to staff.updatedAtMs,
        "staffBadgeTitle" to staff.staffBadgeTitle,
        "staffBadgeUri" to (staff.staffBadgeUri ?: ""),
        "canGiveFrames" to staff.canGiveFrames,
        "grantedAccessFrameIds" to staff.grantedAccessFrameIds,
        "pNumber" to staff.pNumber,
        "customCommissionRate" to staff.customCommissionRate
      )
      staff.customPermissions?.let { perms ->
        map["customPermissions"] = perms.map { it.name }
      }
      rtdbRef(context, "admin_staff/${staff.uid}")?.updateChildren(map)
    } catch (_: Throwable) {}
  }

  @Suppress("UNCHECKED_CAST")
  fun observeRtdbChildren(
    context: Context,
    path: String,
    onSnapshot: (Map<String, Map<String, Any?>>) -> Unit,
    onError: (String) -> Unit = {}
  ): () -> Unit {
    val ref = rtdbRef(context, path) ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val result = linkedMapOf<String, Map<String, Any?>>()
        for (child in snapshot.children) {
          val key = child.key ?: continue
          val valueMap = child.value as? Map<String, Any?> ?: continue
          result[key] = valueMap
        }
        onSnapshot(result)
      }

      override fun onCancelled(error: DatabaseError) {
        _lastError.value = error.message
        onError(error.message)
      }
    }
    ref.addValueEventListener(listener)
    return {
      try {
        ref.removeEventListener(listener)
      } catch (_: Throwable) {}
    }
  }

  fun writeRtdbNode(
    context: Context,
    path: String,
    data: Map<String, Any?>,
    merge: Boolean = true,
    onError: (String) -> Unit = {}
  ) {
    try {
      val ref = rtdbRef(context, path) ?: return
      val task = if (merge) ref.updateChildren(data) else ref.setValue(data)
      task.addOnFailureListener { e ->
        _lastError.value = e.message
        onError(e.message ?: "RTDB write failed")
      }
    } catch (t: Throwable) {
      onError(t.message ?: "RTDB write failed")
    }
  }

  fun deleteRtdbNode(
    context: Context,
    path: String,
    onError: (String) -> Unit = {}
  ) {
    try {
      rtdbRef(context, path)?.removeValue()?.addOnFailureListener { e ->
        _lastError.value = e.message
        onError(e.message ?: "RTDB delete failed")
      }
    } catch (t: Throwable) {
      onError(t.message ?: "RTDB delete failed")
    }
  }

  fun executeAtomicWalletTransactionInRtdb(
    context: Context,
    sellerNode: String,
    sellerUid: String,
    targetUserUid: String,
    targetCurrencyField: String,
    amount: Long,
    requestId: String,
    txnCollection: String,
    txnId: String,
    txnRecord: Map<String, Any?>,
    onResult: (Boolean, String?) -> Unit
  ) {
    val db = resolveRealtimeDatabase(context)
    if (db == null) {
      onResult(false, null)
      return
    }
    val idemRef = db.getReference("wallet_idempotency/$requestId")
    idemRef.addListenerForSingleValueEvent(object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        if (snapshot.exists()) {
          onResult(false, "Duplicate request blocked ($requestId).")
          return
        }
        val sellerRef = db.getReference("$sellerNode/$sellerUid")
        sellerRef.runTransaction(object : Transaction.Handler {
          override fun doTransaction(currentData: MutableData): Transaction.Result {
            val remaining = (currentData.child("remainingBalance").value as? Number)?.toLong() ?: 0L
            val soldTotal = (currentData.child("soldTotal").value as? Number)?.toLong() ?: 0L
            val status = (currentData.child("status").value as? String)?.uppercase() ?: "ACTIVE"
            if (status != "ACTIVE" || remaining < amount) {
              return Transaction.abort()
            }
            currentData.child("remainingBalance").value = remaining - amount
            currentData.child("soldTotal").value = soldTotal + amount
            currentData.child("updatedAt").value = System.currentTimeMillis()
            return Transaction.success(currentData)
          }

          override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
            if (error != null || !committed) {
              onResult(false, error?.message ?: "Insufficient seller balance.")
              return
            }
            val userBalRef = db.getReference("users/$targetUserUid/$targetCurrencyField")
            userBalRef.runTransaction(object : Transaction.Handler {
              override fun doTransaction(userData: MutableData): Transaction.Result {
                val cur = (userData.value as? Number)?.toLong() ?: 0L
                userData.value = cur + amount
                return Transaction.success(userData)
              }

              override fun onComplete(uErr: DatabaseError?, uCommitted: Boolean, uSnap: DataSnapshot?) {
                if (uErr == null && uCommitted) {
                  val now = System.currentTimeMillis()
                  val cleanTxn = txnRecord.toMutableMap().apply {
                    put("requestId", requestId)
                    put("amount", amount)
                    put("createdAt", now)
                  }
                  db.getReference("$txnCollection/$txnId").setValue(cleanTxn)
                  db.getReference("wallet_idempotency/$requestId").setValue(
                    hashMapOf("requestId" to requestId, "txnId" to txnId, "createdAt" to now)
                  )
                  onResult(true, null)
                } else {
                  onResult(false, uErr?.message ?: "User balance credit failed.")
                }
              }
            })
          }
        })
      }

      override fun onCancelled(error: DatabaseError) {
        onResult(false, error.message)
      }
    })
  }

  fun observePartyRoomsInRtdb(
    context: Context,
    onRoomsChanged: (List<SavedAudioRoom>) -> Unit
  ): () -> Unit = observePartyRoomsInRtdb(context, onRoomsChanged, null)

  fun observePartyRoomsInRtdb(
    context: Context,
    onRoomsChanged: (List<SavedAudioRoom>) -> Unit,
    onCancelled: ((DatabaseError) -> Unit)?
  ): () -> Unit {
    val ref = rtdbRef(context, "party_rooms") ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val rooms = snapshot.children.mapNotNull { child ->
          try {
            val rId = snapStr(child, "roomId") ?: child.key ?: return@mapNotNull null
            if (isPartyRoomClosing(rId)) return@mapNotNull null
            val creatorUid = (snapStr(child, "hostUid")
              ?: snapStr(child, "hostUserId")
              ?: snapStr(child, "creatorUserId"))
              ?.trim()
              ?.takeIf { it.isNotBlank() }
              ?: return@mapNotNull null
            val title = (snapStr(child, "roomTitle") ?: snapStr(child, "title"))
              ?.trim()
              ?.takeIf { it.isNotBlank() }
              ?: return@mapNotNull null
            SavedAudioRoom(
              title = title,
              coverUriString = snapStr(child, "coverUriString"),
              country = snapStr(child, "country") ?: "Bangladesh",
              flagEmoji = snapStr(child, "flagEmoji") ?: "🇧🇩",
              id = rId,
              creatorUserId = creatorUid,
              creatorUserName = snapStr(child, "creatorUserName") ?: "",
              seatCount = (snapInt(child, "seatCount") ?: 8).coerceIn(4, 32),
              roomTag = snapStr(child, "roomTag") ?: "PARTY",
              roomSkinId = snapStr(child, "roomSkinId") ?: "skin_midnight_pulse",
              customSkinUriString = snapStr(child, "customSkinUriString"),
              isLocked = snapBool(child, "isLocked") ?: false
            )
          } catch (_: Throwable) {
            null
          }
        }
        onRoomsChanged(rooms)
      }

      override fun onCancelled(error: DatabaseError) {
        _lastError.value = error.message
        Log.w(TAG, "observePartyRoomsInRtdb cancelled: ${error.message}")
        onCancelled?.invoke(error)
      }
    }
    ref.addValueEventListener(listener)
    return {
      try {
        ref.removeEventListener(listener)
      } catch (_: Throwable) {}
    }
  }

  fun atomicJoinPartySeatInRtdb(
    context: Context,
    roomId: String,
    seatNumber: Int,
    userId: String,
    userName: String,
    userAvatarUri: String?,
    userLevel: Int,
    frameStyle: String?,
    frameUrl: String?,
    bubbleStyle: String?,
    sessionId: String,
    isHostBypassLock: Boolean,
    userGender: String = "Male",
    userCountry: String = "Bangladesh",
    userCountryFlag: String = "🇧🇩",
    onResult: (Boolean, String?) -> Unit
  ) {
    val db = resolveRealtimeDatabase(context)
    if (db == null) {
      onResult(false, "RTDB_UNAVAILABLE")
      return
    }
    val seatRef = db.getReference("party_rooms/$roomId/seats/$seatNumber")
    val occRtcUid = AgoraRtcUidMapper.resolveParticipantRtcUid(context, userId) ?: 0
    seatRef.runTransaction(object : Transaction.Handler {
      override fun doTransaction(currentData: MutableData): Transaction.Result {
        val locked = (currentData.child("isLocked").value as? Boolean) ?: false
        val occ = (currentData.child("isOccupied").value as? Boolean) ?: false
        val currentUser = currentData.child("userId").value as? String
        if (locked && !isHostBypassLock) return Transaction.abort()
        if (occ && !currentUser.isNullOrBlank() && currentUser != userId) return Transaction.abort()
        val now = System.currentTimeMillis()
        currentData.child("seatNumber").value = seatNumber
        currentData.child("isOccupied").value = true
        currentData.child("isLocked").value = locked
        currentData.child("userId").value = userId
        currentData.child("userName").value = userName
        currentData.child("userAvatarUri").value = userAvatarUri
        currentData.child("rtcUid").value = occRtcUid
        currentData.child("userLevel").value = userLevel
        currentData.child("isMuted").value = false
        currentData.child("isMutedByHost").value = false
        currentData.child("isSpeaking").value = false
        currentData.child("userFrameId").value = frameStyle
        currentData.child("frameStyle").value = frameStyle
        currentData.child("userFrameUrl").value = frameUrl
        currentData.child("frameUrl").value = frameUrl
        currentData.child("bubbleStyle").value = bubbleStyle
        currentData.child("userGender").value = userGender
        currentData.child("userCountry").value = userCountry
        currentData.child("userCountryFlag").value = userCountryFlag
        currentData.child("sessionId").value = sessionId
        currentData.child("updatedAt").value = now
        return Transaction.success(currentData)
      }

      override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
        if (error == null && committed) {
          db.getReference("party_rooms/$roomId/seat_owners/$userId").setValue(
            hashMapOf(
              "userId" to userId,
              "seatNumber" to seatNumber,
              "rtcUid" to occRtcUid,
              "sessionId" to sessionId,
              "updatedAt" to System.currentTimeMillis()
            )
          )
          onResult(true, null)
        } else {
          onResult(false, error?.message ?: "Seat locked or already occupied.")
        }
      }
    })
  }

  fun atomicLeavePartySeatInRtdb(
    context: Context,
    roomId: String,
    seatNumber: Int,
    userId: String,
    isHostKick: Boolean,
    onResult: (Boolean) -> Unit
  ) {
    if (isPartyRoomClosing(roomId)) {
      onResult(true)
      return
    }
    val db = resolveRealtimeDatabase(context)
    if (db == null) {
      onResult(false)
      return
    }
    val seatRef = db.getReference("party_rooms/$roomId/seats/$seatNumber")
    seatRef.runTransaction(object : Transaction.Handler {
      override fun doTransaction(currentData: MutableData): Transaction.Result {
        if (currentData.value == null || isPartyRoomClosing(roomId)) {
          return Transaction.success(currentData)
        }
        val currentUser = currentData.child("userId").value as? String
        if (!isHostKick && !currentUser.isNullOrBlank() && currentUser != userId) {
          return Transaction.abort()
        }
        val locked = (currentData.child("isLocked").value as? Boolean) ?: false
        currentData.child("seatNumber").value = seatNumber
        currentData.child("isOccupied").value = false
        currentData.child("isLocked").value = locked
        currentData.child("userId").value = null
        currentData.child("userName").value = null
        currentData.child("userAvatarUri").value = null
        currentData.child("rtcUid").value = null
        currentData.child("isMuted").value = false
        currentData.child("isMutedByHost").value = false
        currentData.child("isSpeaking").value = false
        currentData.child("sessionId").value = null
        currentData.child("updatedAt").value = System.currentTimeMillis()
        return Transaction.success(currentData)
      }

      override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
        if (error == null && committed && userId.isNotBlank()) {
          db.getReference("party_rooms/$roomId/seat_owners/$userId").removeValue()
        }
        onResult(error == null && committed)
      }
    })
  }

  fun atomicSwitchPartySeatInRtdb(
    context: Context,
    roomId: String,
    fromSeatNumber: Int,
    toSeatNumber: Int,
    userId: String,
    userName: String,
    userAvatarUri: String?,
    userLevel: Int,
    frameStyle: String?,
    frameUrl: String?,
    bubbleStyle: String?,
    sessionId: String,
    isHostBypassLock: Boolean,
    userGender: String = "Male",
    userCountry: String = "Bangladesh",
    userCountryFlag: String = "🇧🇩",
    onResult: (Boolean, String?) -> Unit
  ) {
    atomicJoinPartySeatInRtdb(
      context, roomId, toSeatNumber, userId, userName, userAvatarUri, userLevel,
      frameStyle, frameUrl, bubbleStyle, sessionId, isHostBypassLock,
      userGender, userCountry, userCountryFlag
    ) { joined, reason ->
      if (joined) {
        if (fromSeatNumber in 1..32 && fromSeatNumber != toSeatNumber) {
          removePartySeatPresence(context, roomId, fromSeatNumber, "")
        }
        onResult(true, null)
      } else {
        onResult(false, reason)
      }
    }
  }

  fun setPartySeatLockedInRtdb(context: Context, roomId: String, seatNumber: Int, locked: Boolean) {
    if (roomId.isBlank() || seatNumber !in 1..32) return
    val seatRef = rtdbRef(context, "party_rooms/${sanitizeRtdbKey(roomId)}/seats/$seatNumber") ?: return
    seatRef.runTransaction(object : Transaction.Handler {
      override fun doTransaction(currentData: MutableData): Transaction.Result {
        val occ = (currentData.child("isOccupied").value as? Boolean) ?: false
        currentData.child("seatNumber").value = seatNumber
        currentData.child("isOccupied").value = occ
        currentData.child("isLocked").value = locked
        currentData.child("updatedAt").value = System.currentTimeMillis()
        return Transaction.success(currentData)
      }

      override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
        if (error != null) {
          _lastError.value = error.message
        }
      }
    })
  }

  fun syncPartyRoomLockToRtdb(context: Context, roomId: String, locked: Boolean) {
    if (roomId.isBlank()) return
    writeRtdbNode(
      context,
      "party_rooms/$roomId",
      hashMapOf("isLocked" to locked, "updatedAt" to System.currentTimeMillis())
    )
  }

  fun syncPartyRoomThemeToRtdb(context: Context, roomId: String, themeId: String, customSkinUri: String?) {
    if (roomId.isBlank()) return
    writeRtdbNode(
      context,
      "party_rooms/$roomId",
      hashMapOf(
        "roomSkinId" to themeId,
        "customSkinUriString" to customSkinUri,
        "updatedAt" to System.currentTimeMillis()
      )
    )
  }

  fun syncPartySeatAudioToRtdb(
    context: Context,
    roomId: String,
    seatNumber: Int,
    userId: String,
    isMuted: Boolean? = null,
    isMutedByHost: Boolean? = null,
    isSpeaking: Boolean? = null
  ) {
    if (roomId.isBlank() || seatNumber !in 1..32) return
    val map = hashMapOf<String, Any?>(
      "seatNumber" to seatNumber,
      "userId" to userId,
      "updatedAt" to System.currentTimeMillis()
    )
    if (isMuted != null) map["isMuted"] = isMuted
    if (isMutedByHost != null) map["isMutedByHost"] = isMutedByHost
    if (isSpeaking != null) map["isSpeaking"] = isSpeaking
    writeRtdbNode(context, "party_rooms/$roomId/seats/$seatNumber", map)
  }

  fun syncPartySeatCosmeticsToRtdb(
    context: Context,
    roomId: String,
    seatNumber: Int,
    userId: String,
    frameStyle: String?,
    frameUrl: String?,
    bubbleStyle: String?
  ) {
    if (roomId.isBlank() || seatNumber !in 1..32) return
    writeRtdbNode(
      context,
      "party_rooms/$roomId/seats/$seatNumber",
      hashMapOf(
        "seatNumber" to seatNumber,
        "userId" to userId,
        "frameStyle" to frameStyle,
        "frameUrl" to frameUrl,
        "bubbleStyle" to bubbleStyle,
        "updatedAt" to System.currentTimeMillis()
      )
    )
  }

  fun cleanupPartyRoomNodesInRtdb(context: Context, roomId: String) {
    if (roomId.isBlank()) return
    deleteRtdbNode(context, "party_rooms/$roomId")
  }

  fun syncPartyRoomKicksToRtdb(context: Context, roomId: String, kickedUserIds: List<String>) {
    if (roomId.isBlank()) return
    try {
      rtdbRef(context, "party_rooms/$roomId/kickedUserIds")?.setValue(kickedUserIds)
    } catch (_: Throwable) {}
  }

  fun observeLiveRoomDetailInRtdb(
    context: Context,
    roomId: String,
    onUpdate: (Map<String, Any?>) -> Unit
  ): () -> Unit {
    if (roomId.isBlank()) return {}
    val ref = rtdbRef(context, "live_rooms/$roomId") ?: return {}
    val listener = object : ValueEventListener {
      @Suppress("UNCHECKED_CAST")
      override fun onDataChange(snapshot: DataSnapshot) {
        val map = snapshot.value as? Map<String, Any?> ?: return
        onUpdate(map)
      }

      override fun onCancelled(error: DatabaseError) {
        _lastError.value = error.message
      }
    }
    ref.addValueEventListener(listener)
    return {
      try { ref.removeEventListener(listener) } catch (_: Throwable) {}
    }
  }

  fun syncLiveRoomHeartScoreToRtdb(context: Context, roomId: String, heartScore: Long) {
    if (roomId.isBlank()) return
    try {
      rtdbRef(context, "live_rooms/$roomId/heartScore")?.setValue(heartScore.coerceAtLeast(0L))
    } catch (_: Throwable) {}
  }

  fun syncLiveRoomCallStateToRtdb(
    context: Context,
    roomId: String,
    guestMap: Map<String, Any?>?,
    incomingRequesterMap: Map<String, Any?>?
  ) {
    if (roomId.isBlank()) return
    try {
      if (guestMap == null) {
        rtdbRef(context, "live_rooms/$roomId/call_guest")?.removeValue()
      } else {
        rtdbRef(context, "live_rooms/$roomId/call_guest")?.setValue(guestMap)
      }
      if (incomingRequesterMap == null) {
        rtdbRef(context, "live_rooms/$roomId/incoming_call_requester")?.removeValue()
      } else {
        rtdbRef(context, "live_rooms/$roomId/incoming_call_requester")?.setValue(incomingRequesterMap)
      }
    } catch (_: Throwable) {}
  }

  fun pushLiveRoomMessageToRtdb(context: Context, roomId: String, messageMap: Map<String, Any?>) {
    if (roomId.isBlank()) return
    try {
      val msgId = messageMap["id"]?.toString()?.takeIf { it.isNotBlank() }
        ?: rtdbRef(context, "live_rooms/$roomId/messages")?.push()?.key
        ?: return
      rtdbRef(context, "live_rooms/$roomId/messages/$msgId")?.setValue(messageMap)
    } catch (_: Throwable) {}
  }

  @Suppress("UNCHECKED_CAST")
  fun observeLiveRoomMessagesInRtdb(
    context: Context,
    roomId: String,
    onMessages: (List<Map<String, Any?>>) -> Unit
  ): () -> Unit {
    if (roomId.isBlank()) return {}
    val ref = rtdbRef(context, "live_rooms/$roomId/messages")?.limitToLast(60) ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val list = snapshot.children.mapNotNull { it.value as? Map<String, Any?> }
        onMessages(list)
      }

      override fun onCancelled(error: DatabaseError) {}
    }
    ref.addValueEventListener(listener)
    return {
      try { ref.removeEventListener(listener) } catch (_: Throwable) {}
    }
  }

  @Suppress("UNCHECKED_CAST")
  fun observeLiveRoomViewersInRtdb(
    context: Context,
    roomId: String,
    onViewers: (List<Map<String, Any?>>) -> Unit
  ): () -> Unit {
    if (roomId.isBlank()) return {}
    val ref = rtdbRef(context, "live_rooms/$roomId/viewers") ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val list = snapshot.children.mapNotNull { it.value as? Map<String, Any?> }
        onViewers(list)
      }

      override fun onCancelled(error: DatabaseError) {}
    }
    ref.addValueEventListener(listener)
    return {
      try { ref.removeEventListener(listener) } catch (_: Throwable) {}
    }
  }

  fun observePartyRoomDetailInRtdb(
    context: Context,
    roomId: String,
    onUpdate: (Map<String, Any?>) -> Unit
  ): () -> Unit {
    if (roomId.isBlank()) return {}
    val ref = rtdbRef(context, "party_rooms/$roomId") ?: return {}
    val listener = object : ValueEventListener {
      @Suppress("UNCHECKED_CAST")
      override fun onDataChange(snapshot: DataSnapshot) {
        val map = snapshot.value as? Map<String, Any?> ?: return
        onUpdate(map)
      }

      override fun onCancelled(error: DatabaseError) {}
    }
    ref.addValueEventListener(listener)
    return {
      try { ref.removeEventListener(listener) } catch (_: Throwable) {}
    }
  }

  fun pushPartyMessageToRtdb(context: Context, roomId: String, messageMap: Map<String, Any?>) {
    if (roomId.isBlank()) return
    try {
      val msgId = messageMap["id"]?.toString()?.takeIf { it.isNotBlank() }
        ?: rtdbRef(context, "party_rooms/$roomId/messages")?.push()?.key
        ?: return
      rtdbRef(context, "party_rooms/$roomId/messages/$msgId")?.setValue(messageMap)
    } catch (_: Throwable) {}
  }

  @Suppress("UNCHECKED_CAST")
  fun observePartyMessagesInRtdb(
    context: Context,
    roomId: String,
    onMessages: (List<Map<String, Any?>>) -> Unit
  ): () -> Unit {
    if (roomId.isBlank()) return {}
    val ref = rtdbRef(context, "party_rooms/$roomId/messages")?.limitToLast(60) ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val list = snapshot.children.mapNotNull { it.value as? Map<String, Any?> }
        onMessages(list)
      }

      override fun onCancelled(error: DatabaseError) {}
    }
    ref.addValueEventListener(listener)
    return {
      try { ref.removeEventListener(listener) } catch (_: Throwable) {}
    }
  }

  fun syncPartySeatEmojiToRtdb(
    context: Context,
    roomId: String,
    seatNumber: Int,
    emoji: String,
    timestampMs: Long = System.currentTimeMillis()
  ) {
    if (roomId.isBlank() || seatNumber !in 1..32 || emoji.isBlank()) return
    try {
      rtdbRef(context, "party_rooms/$roomId/seat_emojis/$seatNumber")?.setValue(
        hashMapOf<String, Any?>(
          "seatNumber" to seatNumber,
          "emoji" to emoji,
          "timestampMs" to timestampMs
        )
      )
    } catch (_: Throwable) {}
  }

  @Suppress("UNCHECKED_CAST")
  fun observePartySeatEmojisInRtdb(
    context: Context,
    roomId: String,
    onSeatEmojis: (Map<Int, Pair<String, Long>>) -> Unit
  ): () -> Unit {
    if (roomId.isBlank()) return {}
    val ref = rtdbRef(context, "party_rooms/$roomId/seat_emojis") ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val result = mutableMapOf<Int, Pair<String, Long>>()
        snapshot.children.forEach { child ->
          val seatNum = snapInt(child, "seatNumber") ?: child.key?.toIntOrNull() ?: return@forEach
          val emoji = snapStr(child, "emoji") ?: return@forEach
          val ts = snapLong(child, "timestampMs") ?: 0L
          if (seatNum in 1..32 && emoji.isNotBlank()) {
            result[seatNum] = emoji to ts
          }
        }
        onSeatEmojis(result)
      }

      override fun onCancelled(error: DatabaseError) {}
    }
    ref.addValueEventListener(listener)
    return {
      try { ref.removeEventListener(listener) } catch (_: Throwable) {}
    }
  }

  fun pushRoomGiftEventToRtdb(
    context: Context,
    isPartyRoom: Boolean,
    roomId: String,
    eventMap: Map<String, Any?>
  ) {
    if (roomId.isBlank()) return
    val base = if (isPartyRoom) "party_rooms" else "live_rooms"
    try {
      val eventId = eventMap["eventId"]?.toString()?.takeIf { it.isNotBlank() }
        ?: rtdbRef(context, "$base/$roomId/gift_events")?.push()?.key
        ?: return
      val payload = eventMap.toMutableMap().apply { put("eventId", eventId) }
      rtdbRef(context, "$base/$roomId/gift_events/$eventId")?.setValue(payload)
    } catch (_: Throwable) {}
  }

  @Suppress("UNCHECKED_CAST")
  fun observeRoomGiftEventsInRtdb(
    context: Context,
    isPartyRoom: Boolean,
    roomId: String,
    onEvent: (Map<String, Any?>) -> Unit
  ): () -> Unit {
    if (roomId.isBlank()) return {}
    val base = if (isPartyRoom) "party_rooms" else "live_rooms"
    val ref = rtdbRef(context, "$base/$roomId/gift_events")?.limitToLast(25) ?: return {}
    val listener = object : ChildEventListener {
      override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
        val map = snapshot.value as? Map<String, Any?> ?: return
        onEvent(map + ("eventId" to (map["eventId"] ?: snapshot.key.orEmpty())))
      }

      override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {}
      override fun onChildRemoved(snapshot: DataSnapshot) {}
      override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
      override fun onCancelled(error: DatabaseError) {}
    }
    ref.addChildEventListener(listener)
    return {
      try { ref.removeEventListener(listener) } catch (_: Throwable) {}
    }
  }

  fun syncAgoraSessionState(
    context: Context,
    channelId: String,
    rtcUid: Int,
    roomType: String,
    isBroadcaster: Boolean
  ) {
    if (channelId.isBlank() || !AgoraRtcUidMapper.isValidRtcUid(rtcUid)) return
    try {
      val appCtx = context.applicationContext ?: context
      val activeUserId = UserProfileStorage.getActiveUserId(appCtx)
      val fbUid = AdminFirestoreHelper.resolveAuth(appCtx)?.currentUser?.uid
      val ref = rtdbRef(appCtx, "agora_sessions/$channelId/$rtcUid") ?: return
      ref.onDisconnect().removeValue()
      ref.setValue(
        hashMapOf<String, Any?>(
          "channelId" to channelId,
          "rtcUid" to rtcUid,
          "userId" to activeUserId,
          "firebaseUid" to fbUid,
          "roomType" to roomType,
          "isBroadcaster" to isBroadcaster,
          "connected" to true,
          "updatedAt" to ServerValue.TIMESTAMP
        )
      )
    } catch (_: Throwable) {}
  }

  fun removeAgoraSessionState(context: Context, channelId: String, rtcUid: Int) {
    if (channelId.isBlank() || !AgoraRtcUidMapper.isValidRtcUid(rtcUid)) return
    try {
      val ref = rtdbRef(context, "agora_sessions/$channelId/$rtcUid")
      ref?.onDisconnect()?.cancel()
      ref?.removeValue()
    } catch (_: Throwable) {}
  }

  /**
   * Starts real-time RTDB listeners for public-read catalog nodes (games, gifts, badges, frames)
   * safe for any signed-in user (`auth != null`) without touching admin-only nodes.
   */
  fun startPublicCatalogSync(context: Context) {
    val appCtx = context.applicationContext ?: context
    if (resolveRealtimeDatabase(appCtx) == null) return
    if (!hasSignedInFirebaseUser(appCtx)) return
    synchronized(catalogSyncLock) {
      stopPublicCatalogSyncLocked()
      val unsubs = mutableListOf<() -> Unit>()
      unsubs += observeRtdbChildren(appCtx, "game_configs", { children ->
        val remoteGames = children.mapNotNull { (id, m) ->
          val gid = mapStr(m, "gameId") ?: id
          val title = mapStr(m, "title") ?: return@mapNotNull null
          com.example.admin.model.GameConfig(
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
          com.example.ui.storage.DynamicGameStorage.replaceFromRemote(appCtx, remoteGames)
        }
      })
      unsubs += observeRtdbChildren(appCtx, "virtual_gifts", { children ->
        val gifts = children.mapNotNull { (id, m) ->
          com.example.admin.model.VirtualGiftItem(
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
        com.example.ui.storage.DynamicGiftStorage.replaceFromRemote(appCtx, gifts)
      })
      unsubs += observeRtdbChildren(appCtx, "badges", { children ->
        val badgeList = children.mapNotNull { (id, m) ->
          val title = mapStr(m, "title") ?: return@mapNotNull null
          val enabled = mapBool(m, "isEnabled", true) ?: true
          if (!enabled) return@mapNotNull null
          com.example.ui.storage.PlatformBadge(
            id = mapStr(m, "badgeId") ?: id,
            title = title,
            category = mapStr(m, "category") ?: "Official",
            description = mapStr(m, "description") ?: "",
            glowColorHex = mapStr(m, "glowHex") ?: "#FFD700"
          )
        }
        UserProfileStorage.registerWebPanelBadges(badgeList)
      })
      unsubs += observeRtdbChildren(appCtx, "deleted_store_ids", { children ->
        com.example.ui.storage.StoreCenterStorage.replaceDeletedIdsFromRemote(appCtx, children.keys)
      })
      unsubs += observeRtdbChildren(appCtx, "store_items", { children ->
        val remoteStore = children.mapNotNull { (id, m) ->
          val name = mapStr(m, "name") ?: return@mapNotNull null
          val durationDays = (mapLong(m, "durationDays", 7L) ?: 7L).toInt()
          val price = mapLong(m, "priceCoins", 0L) ?: 0L
          com.example.ui.storage.StoreItem(
            id = mapStr(m, "itemId") ?: id,
            category = (mapStr(m, "category") ?: "FRAME").uppercase(),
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
        com.example.ui.storage.StoreCenterStorage.replaceDynamicItemsFromRemote(appCtx, remoteStore)
      })
      unsubs += observeRtdbChildren(appCtx, "svip_configs", { children ->
        com.example.ui.storage.VipSystem.applyRemoteSvipConfigs(appCtx, children)
      })
      unsubs += observeRtdbChildren(appCtx, "deleted_banner_ids", { children ->
        com.example.ui.storage.DynamicBannerStorage.replaceDeletedBannerIdsFromRemote(appCtx, children.keys)
      })
      unsubs += observeRtdbChildren(appCtx, "banners", { children ->
        val remoteBanners = children.mapNotNull { (id, m) ->
          val active = mapBool(m, "isActive", true) ?: true
          if (!active) return@mapNotNull null
          val imageUri = mapStr(m, "imageUrl")?.ifBlank { null } ?: mapStr(m, "imageUri")?.ifBlank { null } ?: ""
          val slotName = mapStr(m, "slot") ?: "LIVE_PARTY_TOP"
          val slot = com.example.ui.storage.BannerSlot.entries.firstOrNull { it.name == slotName }
            ?: com.example.ui.storage.BannerSlot.LIVE_PARTY_TOP
          com.example.ui.storage.ManagedBannerEntry(
            id = mapStr(m, "bannerId") ?: id,
            title = mapStr(m, "title") ?: slot.label,
            slot = slot,
            imageUri = imageUri,
            countryScope = mapStr(m, "countryScope") ?: "ALL",
            createdAtMs = mapLong(m, "createdAtMs", System.currentTimeMillis()) ?: System.currentTimeMillis()
          )
        }
        com.example.ui.storage.DynamicBannerStorage.replaceFromRemote(appCtx, remoteBanners)
      })
      unsubs += observeRtdbChildren(appCtx, "access_frames", { children ->
        val frames = children.mapNotNull { (id, m) ->
          val imageUri = mapStr(m, "imageUri") ?: return@mapNotNull null
          com.example.admin.model.AccessFrameItem(
            frameId = mapStr(m, "frameId") ?: id,
            title = mapStr(m, "title") ?: "Access Frame",
            imageUri = imageUri,
            createdByUid = mapStr(m, "createdByUid") ?: "",
            createdAtMs = mapLong(m, "createdAtMs", System.currentTimeMillis()) ?: System.currentTimeMillis()
          )
        }
        if (frames.isNotEmpty()) {
          com.example.ui.storage.GiveawayStorage.replaceAccessFramesFromRemote(appCtx, frames)
        }
      })
      publicCatalogUnsubscribers = unsubs
    }
  }

  private fun stopPublicCatalogSyncLocked() {
    publicCatalogUnsubscribers.forEach { unsub ->
      try { unsub() } catch (_: Throwable) {}
    }
    publicCatalogUnsubscribers = emptyList()
  }

  fun stopPublicCatalogSync() {
    synchronized(catalogSyncLock) {
      stopPublicCatalogSyncLocked()
    }
  }

  @Suppress("UNCHECKED_CAST")
  fun observeOnlineUsersInRtdb(
    context: Context,
    excludeUserId: String,
    onUsersChanged: (List<UserFullProfile>) -> Unit
  ): () -> Unit {
    val ref = rtdbRef(context, "presence") ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val onlineIds = snapshot.children.mapNotNull { child ->
          val uid = snapStr(child, "userId") ?: child.key ?: return@mapNotNull null
          val isOnline = snapBool(child, "online") == true
          if (isOnline && uid != excludeUserId && !UserProfileStorage.isGuestUser(context, uid)) uid else null
        }.take(40)
        if (onlineIds.isEmpty()) {
          onUsersChanged(emptyList())
          return
        }
        val collected = mutableListOf<UserFullProfile>()
        var remaining = onlineIds.size
        onlineIds.forEach { uid ->
          rtdbRef(context, "users/$uid")?.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(uSnap: DataSnapshot) {
              val map = uSnap.value as? Map<String, Any?>
              if (map != null) {
                UserProfileStorage.cacheRtdbProfile(context, uid, map)?.let { collected.add(it) }
              }
              remaining -= 1
              if (remaining <= 0) {
                onUsersChanged(collected.toList())
              }
            }

            override fun onCancelled(error: DatabaseError) {
              remaining -= 1
              if (remaining <= 0) {
                onUsersChanged(collected.toList())
              }
            }
          }) ?: run {
            remaining -= 1
            if (remaining <= 0) {
              onUsersChanged(collected.toList())
            }
          }
        }
      }

      override fun onCancelled(error: DatabaseError) {
        Log.w(TAG, "observeOnlineUsersInRtdb cancelled: ${error.message}")
      }
    }
    ref.addValueEventListener(listener)
    return {
      try { ref.removeEventListener(listener) } catch (_: Throwable) {}
    }
  }

  fun fetchUserFollowCountsFromRtdb(
    context: Context,
    userId: String,
    onLoaded: (followingIds: Set<String>, followerIds: Set<String>) -> Unit
  ) {
    val cleanUser = sanitizeRtdbKey(userId)
    if (cleanUser.isBlank() || android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
      onLoaded(emptySet(), emptySet())
      return
    }
    val followingRef = rtdbRef(context, "users/$cleanUser/following")
    val followersRef = rtdbRef(context, "users/$cleanUser/followers")
    if (followingRef == null || followersRef == null) {
      onLoaded(emptySet(), emptySet())
      return
    }
    followingRef.addListenerForSingleValueEvent(object : ValueEventListener {
      override fun onDataChange(followingSnap: DataSnapshot) {
        val followingSet = followingSnap.children.mapNotNull { it.key?.takeIf { k -> k.isNotBlank() } }.toSet()
        followersRef.addListenerForSingleValueEvent(object : ValueEventListener {
          override fun onDataChange(followersSnap: DataSnapshot) {
            val followerSet = followersSnap.children.mapNotNull { it.key?.takeIf { k -> k.isNotBlank() } }.toSet()
            onLoaded(followingSet, followerSet)
          }

          override fun onCancelled(error: DatabaseError) {
            onLoaded(followingSet, emptySet())
          }
        })
      }

      override fun onCancelled(error: DatabaseError) {
        Log.w(TAG, "fetchUserFollowCountsFromRtdb cancelled: ${error.message}")
      }
    })
  }

  fun searchUsersInRtdb(
    context: Context,
    query: String,
    limit: Int = 30,
    onResult: (List<UserFullProfile>) -> Unit
  ) {
    val cleanQuery = query.trim()
    if (cleanQuery.isBlank() || android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
      onResult(emptyList())
      return
    }
    val appCtx = context.applicationContext ?: context
    val qLower = cleanQuery.lowercase()
    val digitsOnly = cleanQuery.filter { it.isDigit() }
    val dirRef = rtdbRef(appCtx, "user_directory")
    if (dirRef == null) {
      onResult(emptyList())
      return
    }
    dirRef.limitToLast(300).addListenerForSingleValueEvent(object : ValueEventListener {
      @Suppress("UNCHECKED_CAST")
      override fun onDataChange(snapshot: DataSnapshot) {
        val matchedProfiles = mutableListOf<UserFullProfile>()
        for (child in snapshot.children) {
          val map = child.value as? Map<String, Any?> ?: continue
          val uid = (map["userId"]?.toString()?.takeIf { it.isNotBlank() } ?: child.key ?: "").trim()
          if (uid.isBlank() || UserProfileStorage.isLegacyDemoId(uid)) continue
          val displayPid = map["displayUserId"]?.toString()?.trim().orEmpty().ifBlank { uid }
          val username = map["username"]?.toString()?.trim().orEmpty()
          val usernameLower = map["usernameLower"]?.toString()?.trim().orEmpty().ifBlank { username.lowercase() }
          val matches = uid.lowercase().contains(qLower) ||
            displayPid.lowercase().contains(qLower) ||
            usernameLower.contains(qLower) ||
            (digitsOnly.isNotEmpty() && (uid.contains(digitsOnly) || displayPid.contains(digitsOnly)))
          if (matches) {
            val cached = UserProfileStorage.cacheRtdbProfile(appCtx, uid, map)
            if (cached != null) {
              matchedProfiles.add(cached)
            }
          }
        }
        val sorted = matchedProfiles
          .distinctBy { it.userId }
          .sortedWith(
            compareByDescending<UserFullProfile> {
              it.displayUserId.equals(cleanQuery, ignoreCase = true) ||
                it.userId.equals(cleanQuery, ignoreCase = true) ||
                (digitsOnly.isNotEmpty() && (it.displayUserId == digitsOnly || it.userId == digitsOnly))
            }.thenByDescending {
              it.username.startsWith(cleanQuery, ignoreCase = true)
            }.thenByDescending {
              it.userLevel
            }
          )
          .take(limit.coerceIn(1, 50))

        if (digitsOnly.isNotEmpty() && sorted.none { it.userId == digitsOnly || it.displayUserId == digitsOnly }) {
          val directRef = rtdbRef(appCtx, "users/$digitsOnly")
          if (directRef != null) {
            directRef.addListenerForSingleValueEvent(object : ValueEventListener {
              @Suppress("UNCHECKED_CAST")
              override fun onDataChange(userSnap: DataSnapshot) {
                val uMap = userSnap.value as? Map<String, Any?>
                val directProf = if (uMap != null) UserProfileStorage.cacheRtdbProfile(appCtx, digitsOnly, uMap) else null
                val merged = if (directProf != null) {
                  (listOf(directProf) + sorted).distinctBy { it.userId }.take(limit.coerceIn(1, 50))
                } else {
                  sorted
                }
                onResult(merged)
              }

              override fun onCancelled(error: DatabaseError) {
                onResult(sorted)
              }
            })
            return
          }
        }
        onResult(sorted)
      }

      override fun onCancelled(error: DatabaseError) {
        Log.w(TAG, "searchUsersInRtdb cancelled: ${error.message}")
        onResult(emptyList())
      }
    })
  }

  fun syncFollowRelationToRtdb(
    context: Context,
    followerId: String,
    targetUserId: String,
    isFollowing: Boolean
  ) {
    val cleanFollower = sanitizeRtdbKey(followerId)
    val cleanTarget = sanitizeRtdbKey(targetUserId)
    if (cleanFollower.isBlank() || cleanTarget.isBlank() || cleanFollower == cleanTarget) return
    if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return
    try {
      val followingRef = rtdbRef(context, "users/$cleanFollower/following/$cleanTarget")
      val followersRef = rtdbRef(context, "users/$cleanTarget/followers/$cleanFollower")
      if (isFollowing) {
        val now = System.currentTimeMillis()
        followingRef?.setValue(
          hashMapOf<String, Any?>(
            "targetUserId" to cleanTarget,
            "followedAt" to now
          )
        )
        followersRef?.setValue(
          hashMapOf<String, Any?>(
            "followerUserId" to cleanFollower,
            "followerId" to cleanFollower,
            "followedAt" to now
          )
        )
      } else {
        followingRef?.removeValue()
        followersRef?.removeValue()
      }
    } catch (t: Throwable) {
      Log.w(TAG, "syncFollowRelationToRtdb notice: ${t.message}")
    }
  }

  fun observeFollowingInRtdb(
    context: Context,
    userId: String,
    onFollowingLoaded: (Set<String>) -> Unit
  ): () -> Unit {
    val cleanUser = sanitizeRtdbKey(userId)
    if (cleanUser.isBlank()) return {}
    if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return {}
    val ref = rtdbRef(context, "users/$cleanUser/following") ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val ids = snapshot.children.mapNotNull { it.key?.takeIf { k -> k.isNotBlank() } }.toSet()
        onFollowingLoaded(ids)
      }

      override fun onCancelled(error: DatabaseError) {
        Log.w(TAG, "observeFollowingInRtdb cancelled: ${error.message}")
      }
    }
    ref.addValueEventListener(listener)
    return {
      try { ref.removeEventListener(listener) } catch (_: Throwable) {}
    }
  }

  fun observeFollowersInRtdb(
    context: Context,
    userId: String,
    onFollowersLoaded: (Set<String>) -> Unit
  ): () -> Unit {
    val cleanUser = sanitizeRtdbKey(userId)
    if (cleanUser.isBlank()) return {}
    if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return {}
    val ref = rtdbRef(context, "users/$cleanUser/followers") ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val ids = snapshot.children.mapNotNull { it.key?.takeIf { k -> k.isNotBlank() } }.toSet()
        onFollowersLoaded(ids)
      }

      override fun onCancelled(error: DatabaseError) {
        Log.w(TAG, "observeFollowersInRtdb cancelled: ${error.message}")
      }
    }
    ref.addValueEventListener(listener)
    return {
      try { ref.removeEventListener(listener) } catch (_: Throwable) {}
    }
  }

  fun pushUserNotificationToRtdb(
    context: Context,
    targetUserId: String,
    title: String,
    message: String,
    type: String = "GENERAL",
    senderId: String = ""
  ) {
    val cleanTarget = sanitizeRtdbKey(targetUserId)
    if (cleanTarget.isBlank() || android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return
    if (!hasSignedInFirebaseUser(context)) return
    val fbUid = AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid.orEmpty()
    val notifId = "ntf_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}"
    val payload = hashMapOf<String, Any?>(
      "notificationId" to notifId,
      "title" to title.take(100),
      "message" to message.take(300),
      "type" to type.take(40),
      "senderId" to sanitizeRtdbKey(senderId),
      "senderUid" to fbUid,
      "isRead" to false,
      "createdAtMs" to System.currentTimeMillis()
    )
    writeRtdbNode(context, "user_notifications/$cleanTarget/$notifId", payload, merge = false)
  }

  @Suppress("UNCHECKED_CAST")
  fun observeUserNotificationsInRtdb(
    context: Context,
    userId: String,
    onNotificationsLoaded: (List<Map<String, Any?>>) -> Unit
  ): () -> Unit {
    val cleanUser = sanitizeRtdbKey(userId)
    if (cleanUser.isBlank() || android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return {}
    return observeRtdbChildren(context, "user_notifications/$cleanUser", { children ->
      val sorted = children.map { (id, m) -> m + ("notificationId" to (m["notificationId"] ?: id)) }
        .sortedByDescending { (it["createdAtMs"] as? Number)?.toLong() ?: 0L }
      onNotificationsLoaded(sorted)
    })
  }

  fun syncUserInventoryItemToRtdb(
    context: Context,
    userId: String,
    itemId: String,
    category: String,
    purchaseTimestamp: Long,
    expiryTimestamp: Long,
    isEquipped: Boolean,
    itemName: String = ""
  ) {
    val cleanUid = sanitizeRtdbKey(userId)
    val cleanItem = sanitizeRtdbKey(itemId)
    if (cleanUid.isBlank() || cleanItem.isBlank()) return
    if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return
    if (!hasSignedInFirebaseUser(context)) return
    writeRtdbNode(
      context = context,
      path = "user_inventory/$cleanUid/$cleanItem",
      data = hashMapOf(
        "itemId" to itemId,
        "itemName" to itemName.ifBlank { itemId },
        "category" to category,
        "purchaseTimestamp" to purchaseTimestamp,
        "expiryTimestamp" to expiryTimestamp,
        "isEquipped" to isEquipped,
        "updatedAt" to System.currentTimeMillis()
      ),
      merge = true
    )
  }

  fun removeUserInventoryItemInRtdb(context: Context, userId: String, itemId: String) {
    val cleanUid = sanitizeRtdbKey(userId)
    val cleanItem = sanitizeRtdbKey(itemId)
    if (cleanUid.isBlank() || cleanItem.isBlank()) return
    if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return
    if (!hasSignedInFirebaseUser(context)) return
    deleteRtdbNode(context, "user_inventory/$cleanUid/$cleanItem")
  }

  fun observeUserInventoryInRtdb(
    context: Context,
    userId: String,
    onInventoryLoaded: (List<Map<String, Any?>>) -> Unit
  ): () -> Unit {
    val cleanUid = sanitizeRtdbKey(userId)
    if (cleanUid.isBlank() || android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return {}
    return observeRtdbChildren(context, "user_inventory/$cleanUid", { children ->
      val list = children.map { (id, m) -> m + ("itemId" to (m["itemId"] ?: id)) }
      onInventoryLoaded(list)
    })
  }

  fun syncUserGiveawayToRtdb(
    context: Context,
    grant: com.example.admin.model.GiveawayGrantRecord
  ) {
    val cleanTarget = sanitizeRtdbKey(grant.targetUserId)
    val cleanGrant = sanitizeRtdbKey(grant.grantId)
    if (cleanTarget.isBlank() || cleanGrant.isBlank()) return
    if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return
    if (!hasSignedInFirebaseUser(context)) return
    val payload = hashMapOf<String, Any?>(
      "grantId" to grant.grantId,
      "targetType" to grant.targetType.name,
      "targetUserId" to grant.targetUserId,
      "title" to grant.title,
      "imageUri" to (sanitizeRemoteImageUri(grant.imageUri) ?: grant.imageUri),
      "durationLabel" to grant.durationLabel,
      "expiresAtMs" to grant.expiresAtMs,
      "grantedByUid" to grant.grantedByUid,
      "grantedByRole" to grant.grantedByRole,
      "sourceAccessFrameId" to (grant.sourceAccessFrameId ?: ""),
      "createdAtMs" to grant.createdAtMs,
      "isRevoked" to grant.isRevoked
    )
    writeRtdbNode(context, "user_giveaways/$cleanTarget/$cleanGrant", payload, merge = true)
    if (grant.targetType == com.example.admin.model.GiveawayTargetType.USER_BADGE) {
      if (grant.isRevoked) {
        deleteRtdbNode(context, "users/$cleanTarget/assignedBadgeIds/$cleanGrant")
      } else {
        writeRtdbNode(
          context,
          "users/$cleanTarget/assignedBadgeIds/$cleanGrant",
          hashMapOf(
            "grantId" to grant.grantId,
            "title" to grant.title,
            "imageUri" to (sanitizeRemoteImageUri(grant.imageUri) ?: grant.imageUri),
            "expiresAtMs" to grant.expiresAtMs
          ),
          merge = true
        )
      }
    }
  }

  fun observeUserGiveawaysInRtdb(
    context: Context,
    userId: String,
    onGrantsLoaded: (List<com.example.admin.model.GiveawayGrantRecord>) -> Unit
  ): () -> Unit {
    val cleanUid = sanitizeRtdbKey(userId)
    if (cleanUid.isBlank() || android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return {}
    return observeRtdbChildren(context, "user_giveaways/$cleanUid", { children ->
      val records = children.mapNotNull { (id, m) ->
        val rawType = mapStr(m, "targetType") ?: return@mapNotNull null
        val type = com.example.admin.model.GiveawayTargetType.entries.firstOrNull { it.name == rawType }
          ?: com.example.admin.model.GiveawayTargetType.USER_BADGE
        com.example.admin.model.GiveawayGrantRecord(
          grantId = mapStr(m, "grantId") ?: id,
          targetType = type,
          targetUserId = mapStr(m, "targetUserId") ?: cleanUid,
          title = mapStr(m, "title") ?: "Exclusive Reward",
          imageUri = mapStr(m, "imageUri") ?: "",
          durationLabel = mapStr(m, "durationLabel") ?: "Unlimited",
          expiresAtMs = mapLong(m, "expiresAtMs", -1L) ?: -1L,
          grantedByUid = mapStr(m, "grantedByUid") ?: "",
          grantedByRole = mapStr(m, "grantedByRole") ?: "",
          sourceAccessFrameId = mapStr(m, "sourceAccessFrameId")?.ifBlank { null },
          createdAtMs = mapLong(m, "createdAtMs", System.currentTimeMillis()) ?: System.currentTimeMillis(),
          isRevoked = mapBool(m, "isRevoked") ?: false
        )
      }
      onGrantsLoaded(records)
    })
  }

  fun observeAppConfigGiftBannerUrlInRtdb(
    context: Context,
    onUrlChanged: (String?) -> Unit
  ): () -> Unit {
    if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return {}
    val ref = rtdbRef(context, "app_config/gift_banner_url") ?: return {}
    val listener = object : ValueEventListener {
      override fun onDataChange(snapshot: DataSnapshot) {
        val raw = snapshot.value
        val url = when (raw) {
          is String -> raw.trim().ifBlank { null }
          is Map<*, *> -> (raw["url"] as? String)?.trim()?.ifBlank { null }
          else -> null
        }
        onUrlChanged(url)
      }

      override fun onCancelled(error: DatabaseError) {
        Log.w(TAG, "observeAppConfigGiftBannerUrlInRtdb cancelled: ${error.message}")
      }
    }
    ref.addValueEventListener(listener)
    return {
      try { ref.removeEventListener(listener) } catch (_: Throwable) {}
    }
  }

  /**
   * Safely disconnects local Firebase state (stops connection monitor & presence,
   * clears local FCM token cache, and signs out Firebase Auth) without deleting any cloud project data.
   */
  fun clearLocalFirebaseState(context: Context) {
    val appCtx = context.applicationContext ?: context
    stopPublicCatalogSync()
    activePresenceUserId?.let { stopUserPresence(appCtx, it) }
    stopConnectionMonitor()
    _lastError.value = null
    try {
      appCtx.getSharedPreferences(PREFS_FCM, Context.MODE_PRIVATE).edit().clear().apply()
    } catch (_: Throwable) {}
    try {
      AdminFirestoreHelper.resolveAuth(appCtx)?.signOut()
    } catch (_: Throwable) {}
  }
}
