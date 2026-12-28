package com.example.ui.storage

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class SavedAudioRoom(
  val title: String,
  val coverUriString: String?,
  val country: String,
  val flagEmoji: String,
  val id: String = "",
  val creatorUserId: String = "",
  val creatorUserName: String = "",
  val seatCount: Int = 8,
  val roomTag: String = "Chat",
  val roomSkinId: String = "skin_sunset_beach",
  val customSkinUriString: String? = null,
  val isLocked: Boolean = false
)

object UserRoomStorage {
  private const val TAG = "UserRoomStorage"
  private const val PREFS_NAME = "cyber_party_room_prefs"
  private const val KEY_IS_CREATED = "is_audio_room_created"
  private const val KEY_TITLE = "audio_room_title"
  private const val KEY_COVER_URI = "audio_room_cover_uri"
  private const val KEY_COUNTRY = "audio_room_country"
  private const val KEY_FLAG = "audio_room_flag"
  private const val KEY_CREATOR_UID = "audio_room_creator_uid"
  private const val KEY_CREATOR_USERNAME = "audio_room_creator_username"
  private const val KEY_SEAT_COUNT = "audio_room_seat_count"
  private const val KEY_ROOM_TAG = "audio_room_tag"
  private const val KEY_ROOM_SKIN_ID = "audio_room_skin_id"
  private const val KEY_CUSTOM_SKIN_URI = "audio_room_custom_skin_uri"
  private const val KEY_ACTIVE_ROOMS_JSON = "key_active_party_rooms_directory_json"
  private const val KEY_LAST_CREATED_AT_MS = "audio_room_last_created_at_ms"
  private const val SELF_ROOM_GRACE_WINDOW_MS = 12_000L
  private const val CLOSING_ROOM_TTL_MS = 15_000L

  const val OFFICIAL_ROOM_BD_CS_ID = "official_room_bangladesh_cs"
  const val OFFICIAL_ROOM_CS_BD_ID = "cs_official_bangladesh_room"

  val PERMANENT_OFFICIAL_ROOMS: List<SavedAudioRoom> = emptyList()

  private val PERMANENT_OFFICIAL_IDS = setOf(OFFICIAL_ROOM_BD_CS_ID, OFFICIAL_ROOM_CS_BD_ID)

  fun isPermanentOfficialRoom(roomId: String?): Boolean {
    return !roomId.isNullOrBlank() && PERMANENT_OFFICIAL_IDS.contains(roomId.trim())
  }

  fun mergeWithOfficialRooms(rooms: List<SavedAudioRoom>): List<SavedAudioRoom> {
    val byId = linkedMapOf<String, SavedAudioRoom>()
    rooms.forEach { r ->
      if (r.id.isNotBlank() && !isPermanentOfficialRoom(r.id) && !isRoomClosing(r.id)) {
        byId[r.id] = r
      }
    }
    return byId.values.toList()
  }

  private val _roomSeatCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
  val roomSeatCounts: StateFlow<Map<String, Int>> = _roomSeatCounts.asStateFlow()

  private val _roomSkinIds = MutableStateFlow<Map<String, String>>(emptyMap())
  val roomSkinIds: StateFlow<Map<String, String>> = _roomSkinIds.asStateFlow()

  private val _allActiveRoomsFlow = MutableStateFlow<List<SavedAudioRoom>>(emptyList())
  val allActiveRoomsFlow: StateFlow<List<SavedAudioRoom>> = _allActiveRoomsFlow.asStateFlow()

  private val _hasInitialSync = MutableStateFlow(false)
  val hasInitialSync: StateFlow<Boolean> = _hasInitialSync.asStateFlow()

  private val _roomOccupiedCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
  val roomOccupiedCounts: StateFlow<Map<String, Int>> = _roomOccupiedCounts.asStateFlow()

  private val closingRoomIds = java.util.concurrent.ConcurrentHashMap<String, Long>()

  fun markRoomClosing(roomId: String) {
    if (roomId.isNotBlank()) {
      closingRoomIds[roomId] = System.currentTimeMillis() + CLOSING_ROOM_TTL_MS
      com.example.firebase.FirebaseServiceBridge.markPartyRoomClosing(roomId)
    }
  }

  fun clearRoomClosing(roomId: String) {
    if (roomId.isNotBlank()) {
      closingRoomIds.remove(roomId)
      com.example.firebase.FirebaseServiceBridge.clearPartyRoomClosing(roomId)
    }
  }

  fun isRoomClosing(roomId: String): Boolean {
    if (roomId.isBlank()) return false
    val expiry = closingRoomIds[roomId] ?: return com.example.firebase.FirebaseServiceBridge.isPartyRoomClosing(roomId)
    if (System.currentTimeMillis() > expiry) {
      closingRoomIds.remove(roomId)
      return com.example.firebase.FirebaseServiceBridge.isPartyRoomClosing(roomId)
    }
    return true
  }

  @Volatile
  private var isSyncStarted = false
  @Volatile
  private var hasSeededOfficialsInCloud = false
  @Volatile
  private var stopRtdbObserver: (() -> Unit)? = null
  @Volatile
  private var firestoreReg: com.google.firebase.firestore.ListenerRegistration? = null
  private val syncLock = Any()

  fun stopActiveRoomsSync() {
    synchronized(syncLock) {
      isSyncStarted = false
      try { stopRtdbObserver?.invoke() } catch (_: Throwable) {}
      stopRtdbObserver = null
      try { firestoreReg?.remove() } catch (_: Throwable) {}
      firestoreReg = null
    }
  }

  fun normalizeSeatCount(count: Int): Int {
    return when (count) {
      12 -> 12
      16 -> 16
      32 -> 32
      else -> 8
    }
  }

  private fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  fun isRoomCreated(context: Context): Boolean {
    return getPrefs(context).getBoolean(KEY_IS_CREATED, false)
  }

  fun getRoomSeatCount(context: Context, roomId: String, fallback: Int = 8): Int {
    val inMemory = _roomSeatCounts.value[roomId]
    if (inMemory != null) {
      return normalizeSeatCount(inMemory)
    }
    val prefs = getPrefs(context)
    val roomKey = "seat_count_$roomId"
    val stored = if (roomId.isNotBlank() && prefs.contains(roomKey)) {
      prefs.getInt(roomKey, fallback)
    } else if (prefs.contains(KEY_SEAT_COUNT)) {
      prefs.getInt(KEY_SEAT_COUNT, fallback)
    } else {
      fallback
    }
    val normalized = normalizeSeatCount(stored)
    if (roomId.isNotBlank()) {
      _roomSeatCounts.value = _roomSeatCounts.value + (roomId to normalized)
    }
    return normalized
  }

  fun updateSeatCount(context: Context, roomId: String, seatCount: Int) {
    val normalized = normalizeSeatCount(seatCount)
    val editor = getPrefs(context).edit()
      .putInt(KEY_SEAT_COUNT, normalized)
    if (roomId.isNotBlank()) {
      editor.putInt("seat_count_$roomId", normalized)
    }
    editor.apply()
    if (roomId.isNotBlank()) {
      _roomSeatCounts.value = _roomSeatCounts.value + (roomId to normalized)
      val current = _allActiveRoomsFlow.value.map { r ->
        if (r.id == roomId) r.copy(seatCount = normalized) else r
      }
      _allActiveRoomsFlow.value = current
      saveRoomsDirectory(context, current)

      try {
        val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
        db?.collection("party_rooms")
          ?.document(roomId)
          ?.set(
            hashMapOf<String, Any?>(
              "roomId" to roomId,
              "seatCount" to normalized,
              "updatedAt" to Timestamp.now()
            ),
            SetOptions.merge()
          )
      } catch (e: Throwable) {
        Log.w(TAG, "Firestore seatCount merge notice for $roomId: ${e.message}")
      }
      current.find { it.id == roomId }?.let {
        com.example.firebase.FirebaseServiceBridge.syncPartyRoomState(context, it)
      }
    }
  }

  fun updateSeatsOccupied(context: Context, roomId: String, occupiedCount: Int) {
    if (roomId.isNotBlank() && isRoomClosing(roomId)) return
    val cleanCount = occupiedCount.coerceAtLeast(1)
    val editor = getPrefs(context).edit()
      .putInt("seats_occupied", cleanCount)
    if (roomId.isNotBlank()) {
      editor.putInt("seats_occupied_$roomId", cleanCount)
      _roomOccupiedCounts.value = _roomOccupiedCounts.value + (roomId to cleanCount)
      val roomObj = _allActiveRoomsFlow.value.find { it.id == roomId }
      if (roomObj != null) {
        try {
          val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
          db?.collection("party_rooms")
            ?.document(roomId)
            ?.update(
              mapOf<String, Any?>(
                "occupiedCount" to cleanCount,
                "updatedAt" to Timestamp.now()
              )
            )
        } catch (_: Throwable) {}
        com.example.firebase.FirebaseServiceBridge.syncPartyRoomState(context, roomObj, occupiedCount = cleanCount)
      }
    }
    editor.apply()
  }

  fun getRoomOccupiedCount(context: Context, roomId: String): Int {
    val inMemory = _roomOccupiedCounts.value[roomId]
    if (inMemory != null) return inMemory.coerceAtLeast(1)
    val stored = if (roomId.isNotBlank()) {
      getPrefs(context).getInt("seats_occupied_$roomId", 1)
    } else {
      1
    }
    return stored.coerceAtLeast(1)
  }

  fun getSavedRoom(context: Context): SavedAudioRoom {
    val prefs = getPrefs(context)
    val rawTitle = prefs.getString(KEY_TITLE, "Cyber Sound Lounge") ?: "Cyber Sound Lounge"
    val title = rawTitle.replace("👑", "").replace("🎧", "").trim().ifBlank { "Cyber Sound Lounge" }
    val coverUri = prefs.getString(KEY_COVER_URI, null)
    val country = prefs.getString(KEY_COUNTRY, "Bangladesh") ?: "Bangladesh"
    val flag = prefs.getString(KEY_FLAG, "BD") ?: "BD"
    val creatorUid = prefs.getString(KEY_CREATOR_UID, UserProfileStorage.getActiveUserId(context)) ?: ""
    val creatorName = prefs.getString(KEY_CREATOR_USERNAME, "")?.ifBlank {
      UserProfileStorage.getUserProfile(context, creatorUid).username
    } ?: UserProfileStorage.getUserProfile(context, creatorUid).username
    val roomId = "party_room_$creatorUid"
    val seatCount = getRoomSeatCount(context, roomId, prefs.getInt(KEY_SEAT_COUNT, 8))
    val roomTag = prefs.getString(KEY_ROOM_TAG, "Chat") ?: "Chat"
    val customSkinUri = prefs.getString(KEY_CUSTOM_SKIN_URI, null)
    val perRoomSkin = if (roomId.isNotBlank()) prefs.getString("room_skin_$roomId", null) else null
    val defaultSkinId = if (!customSkinUri.isNullOrBlank()) "skin_custom" else "skin_sunset_beach"
    val roomSkinId = perRoomSkin ?: prefs.getString(KEY_ROOM_SKIN_ID, defaultSkinId) ?: defaultSkinId
    val isLocked = prefs.getBoolean("room_locked_$roomId", false)
    return SavedAudioRoom(
      id = roomId,
      title = title,
      coverUriString = coverUri,
      country = country,
      flagEmoji = flag,
      creatorUserId = creatorUid,
      creatorUserName = creatorName,
      seatCount = seatCount,
      roomTag = roomTag,
      roomSkinId = roomSkinId,
      customSkinUriString = customSkinUri,
      isLocked = isLocked
    )
  }

  fun saveRoom(
    context: Context,
    title: String,
    coverUriString: String?,
    country: String,
    flagEmoji: String,
    creatorUserId: String = "",
    creatorUserName: String = "",
    seatCount: Int? = null,
    roomTag: String = "Chat",
    roomSkinId: String = "skin_sunset_beach",
    customSkinUriString: String? = null,
    customRoomId: String? = null
  ) {
    val uid = if (creatorUserId.isNotBlank()) creatorUserId else UserProfileStorage.getActiveUserId(context)
    val uName = if (creatorUserName.isNotBlank()) creatorUserName else UserProfileStorage.getUserProfile(context, uid).username
    val isStandardPartyRoom = customRoomId.isNullOrBlank()
    val roomId = customRoomId?.trim()?.takeIf { it.isNotBlank() } ?: "party_room_$uid"
    clearRoomClosing(roomId)
    val prefs = getPrefs(context)
    val resolvedSeatCount = normalizeSeatCount(
      seatCount ?: getRoomSeatCount(context, roomId, prefs.getInt(KEY_SEAT_COUNT, 8))
    )
    val resolvedSkinId = if (!customSkinUriString.isNullOrBlank()) "skin_custom" else roomSkinId
    val nowMs = System.currentTimeMillis()
    val editor = prefs.edit()
      .putString(KEY_TITLE, title.ifBlank { "My Neon Party Room" })
      .putString(KEY_COVER_URI, coverUriString)
      .putString(KEY_COUNTRY, country)
      .putString(KEY_FLAG, flagEmoji)
      .putString(KEY_CREATOR_UID, uid)
      .putString(KEY_CREATOR_USERNAME, uName)
      .putInt(KEY_SEAT_COUNT, resolvedSeatCount)
      .putInt("seat_count_$roomId", resolvedSeatCount)
      .putString(KEY_ROOM_TAG, roomTag)
      .putString(KEY_ROOM_SKIN_ID, resolvedSkinId)
      .putString("room_skin_$roomId", resolvedSkinId)
      .putString(KEY_CUSTOM_SKIN_URI, customSkinUriString)
    if (isStandardPartyRoom) {
      editor.putBoolean(KEY_IS_CREATED, true)
      editor.putLong(KEY_LAST_CREATED_AT_MS, nowMs)
    }
    editor.apply()
    _roomSeatCounts.value = _roomSeatCounts.value + (roomId to resolvedSeatCount)
    _roomSkinIds.value = _roomSkinIds.value + (roomId to resolvedSkinId)

    val room = SavedAudioRoom(
      id = roomId,
      title = title.ifBlank { "My Neon Party Room" },
      coverUriString = coverUriString,
      country = country,
      flagEmoji = flagEmoji,
      creatorUserId = uid,
      creatorUserName = uName,
      seatCount = resolvedSeatCount,
      roomTag = roomTag,
      roomSkinId = resolvedSkinId,
      customSkinUriString = customSkinUriString
    )

    // Update memory and local disk directory
    val current = _allActiveRoomsFlow.value.toMutableList()
    val idx = current.indexOfFirst { it.id == roomId }
    if (idx != -1) current[idx] = room else current.add(0, room)
    val mergedWithOfficials = mergeWithOfficialRooms(current)
    _allActiveRoomsFlow.value = mergedWithOfficials
    saveRoomsDirectory(context, mergedWithOfficials)

    if (UserProfileStorage.isGuestUser(context, uid)) {
      return
    }

    PartySeatFirestoreSync.init(context)
    // Sync to Cloud Firestore for real multi-user visibility
    try {
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      if (db != null) {
        val now = Timestamp.now()
        val data = hashMapOf<String, Any?>(
          "roomId" to roomId,
          "hostUid" to uid,
          "roomTitle" to title.ifBlank { "Cyber Sound Lounge" },
          "seatCount" to resolvedSeatCount,
          "isLocked" to false,
          "country" to country,
          "flagEmoji" to flagEmoji,
          "creatorUserName" to uName,
          "coverUriString" to coverUriString,
          "roomTag" to roomTag,
          "roomSkinId" to resolvedSkinId,
          "customSkinUriString" to customSkinUriString,
          "createdAt" to now,
          "updatedAt" to now
        )
        db.collection("party_rooms").document(roomId).set(data)
          .addOnSuccessListener {
            Log.i(TAG, "Party room successfully synced to Firestore: $roomId")
          }
          .addOnFailureListener { e ->
            Log.w(TAG, "Firestore sync warning for party room $roomId: ${e.message}")
          }
      }
      com.example.firebase.FirebaseServiceBridge.syncPartyRoomState(context, room)
    } catch (e: Throwable) {
      Log.w(TAG, "Could not sync party room to Firestore: ${e.message}")
    }
  }

  fun updateRoom(context: Context, newTitle: String, newCoverUriString: String?, newSeatCount: Int? = null) {
    val editor = getPrefs(context).edit()
    if (newTitle.isNotBlank()) {
      editor.putString(KEY_TITLE, newTitle)
    }
    if (newCoverUriString != null) {
      editor.putString(KEY_COVER_URI, newCoverUriString)
    }
    val creatorUid = getPrefs(context).getString(KEY_CREATOR_UID, UserProfileStorage.getActiveUserId(context)) ?: ""
    val roomId = "party_room_$creatorUid"
    if (newSeatCount != null) {
      val normalized = normalizeSeatCount(newSeatCount)
      editor.putInt(KEY_SEAT_COUNT, normalized)
      editor.putInt("seat_count_$roomId", normalized)
      _roomSeatCounts.value = _roomSeatCounts.value + (roomId to normalized)
    }
    editor.apply()

    if (isRoomCreated(context)) {
      val updated = getSavedRoom(context)
      val current = _allActiveRoomsFlow.value.toMutableList()
      val idx = current.indexOfFirst { it.id == roomId }
      if (idx != -1) current[idx] = updated else current.add(0, updated)
      _allActiveRoomsFlow.value = current
      saveRoomsDirectory(context, current)

      try {
        val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
        if (db != null) {
          val updates = hashMapOf<String, Any?>(
            "roomTitle" to updated.title,
            "coverUriString" to updated.coverUriString,
            "seatCount" to updated.seatCount,
            "updatedAt" to Timestamp.now()
          )
          db.collection("party_rooms").document(roomId).update(updates)
        }
        com.example.firebase.FirebaseServiceBridge.syncPartyRoomState(context, updated)
      } catch (e: Throwable) {
        Log.w(TAG, "Error updating party room on Firestore: ${e.message}")
      }
    }
  }

  fun updateRoomTheme(context: Context, roomId: String, skinId: String, customSkinUri: String? = null) {
    val resolvedSkin = skinId.ifBlank { "skin_sunset_beach" }
    val editor = getPrefs(context).edit()
      .putString(KEY_ROOM_SKIN_ID, resolvedSkin)
    if (roomId.isNotBlank()) {
      editor.putString("room_skin_$roomId", resolvedSkin)
      _roomSkinIds.value = _roomSkinIds.value + (roomId to resolvedSkin)
    }
    if (customSkinUri != null) {
      editor.putString(KEY_CUSTOM_SKIN_URI, customSkinUri)
    } else if (resolvedSkin != "skin_custom") {
      editor.remove(KEY_CUSTOM_SKIN_URI)
    }
    editor.apply()

    val current = _allActiveRoomsFlow.value.map { r ->
      if (r.id == roomId) {
        r.copy(
          roomSkinId = resolvedSkin,
          customSkinUriString = if (resolvedSkin == "skin_custom") (customSkinUri ?: r.customSkinUriString) else null
        )
      } else r
    }
    _allActiveRoomsFlow.value = current
    saveRoomsDirectory(context, current)

    val customForCloud = if (resolvedSkin == "skin_custom") customSkinUri else null
    com.example.firebase.FirebaseServiceBridge.syncPartyRoomThemeToRtdb(
      context = context,
      roomId = roomId,
      themeId = resolvedSkin,
      customSkinUri = customForCloud
    )

    try {
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      if (db != null) {
        val updates = hashMapOf<String, Any?>(
          "roomSkinId" to resolvedSkin,
          "customSkinUriString" to customForCloud,
          "updatedAt" to Timestamp.now()
        )
        db.collection("party_rooms").document(roomId).update(updates)
      }
    } catch (e: Throwable) {
      Log.w(TAG, "Error updating party room theme on Firestore: ${e.message}")
    }
  }

  fun closeRoom(context: Context, roomId: String? = null, forceOfficialDelete: Boolean = false) {
    val prefs = getPrefs(context)
    val creatorUid = prefs.getString(KEY_CREATOR_UID, UserProfileStorage.getActiveUserId(context)) ?: ""
    val activeUid = UserProfileStorage.getActiveUserId(context)
    val targetRoomId = roomId?.trim()?.takeIf { it.isNotBlank() } ?: "party_room_$creatorUid"
    if (isPermanentOfficialRoom(targetRoomId) && !forceOfficialDelete) {
      return
    }
    markRoomClosing(targetRoomId)

    val editor = prefs.edit()
      .remove("room_locked_$targetRoomId")
      .remove("seats_occupied_$targetRoomId")
    if (targetRoomId == "party_room_$creatorUid" || targetRoomId == "party_room_$activeUid") {
      editor.putBoolean(KEY_IS_CREATED, false)
      editor.putLong(KEY_LAST_CREATED_AT_MS, 0L)
    }
    editor.apply()
    _roomOccupiedCounts.value = _roomOccupiedCounts.value - targetRoomId

    val current = _allActiveRoomsFlow.value.toMutableList()
    current.removeAll { it.id == targetRoomId }
    val finalList = if (forceOfficialDelete) current else mergeWithOfficialRooms(current)
    _allActiveRoomsFlow.value = finalList
    saveRoomsDirectory(context, finalList)

    if (targetRoomId.startsWith("video_party_")) {
      LiveRoomStorage.removeRoom(context, targetRoomId)
    }

    PartySeatFirestoreSync.init(context)
    PartySeatFirestoreSync.cleanupRoomCollectionsBestEffort(targetRoomId)
    com.example.firebase.FirebaseServiceBridge.removePartyRoomState(context, targetRoomId)
    try {
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      db?.collection("party_rooms")?.document(targetRoomId)?.delete()
        ?.addOnSuccessListener {
          Log.i(TAG, "Party room deleted from Firestore: $targetRoomId")
        }
        ?.addOnFailureListener { e ->
          Log.w(TAG, "Failed to delete party room from Firestore: ${e.message}")
        }
    } catch (e: Throwable) {
      Log.w(TAG, "Error deleting party room from Firestore: ${e.message}")
    }
  }

  private fun freshSelfRoomIfCreating(context: Context): List<SavedAudioRoom> {
    if (!isRoomCreated(context)) return emptyList()
    val createdAt = getPrefs(context).getLong(KEY_LAST_CREATED_AT_MS, 0L)
    val elapsed = System.currentTimeMillis() - createdAt
    if (createdAt <= 0L || elapsed !in 0..SELF_ROOM_GRACE_WINDOW_MS) return emptyList()
    val saved = getSavedRoom(context)
    if (isRoomClosing(saved.id)) return emptyList()
    return listOf(saved)
  }

  fun updateRoomLock(context: Context, roomId: String, locked: Boolean) {
    getPrefs(context).edit().putBoolean("room_locked_$roomId", locked).apply()
    val current = _allActiveRoomsFlow.value.map { r ->
      if (r.id == roomId) r.copy(isLocked = locked) else r
    }
    _allActiveRoomsFlow.value = current
    saveRoomsDirectory(context, current)
    PartySeatFirestoreSync.setRoomLockedInFirestore(roomId, locked)
  }

  fun startActiveRoomsSync(context: Context, forceRestart: Boolean = false) {
    synchronized(syncLock) {
      if (forceRestart) {
        isSyncStarted = false
        try { stopRtdbObserver?.invoke() } catch (_: Throwable) {}
        stopRtdbObserver = null
        try { firestoreReg?.remove() } catch (_: Throwable) {}
        firestoreReg = null
      }
      if (isSyncStarted) return
      isSyncStarted = true
    }

    // Load initial local cache first only if we have not synced from cloud yet
    if (!_hasInitialSync.value) {
      val cached = loadRoomsDirectory(context).filter { !isRoomClosing(it.id) }
      val localSelf = freshSelfRoomIfCreating(context)
      val mergedInit = mergeWithOfficialRooms((cached + localSelf).distinctBy { it.id })
      _allActiveRoomsFlow.value = mergedInit
    }

    if (!com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)) {
      synchronized(syncLock) {
        isSyncStarted = false
      }
      return
    }

    ensureOfficialRoomsSeededInCloud(context)
    PartySeatFirestoreSync.init(context)
    try {
      stopRtdbObserver = com.example.firebase.FirebaseServiceBridge.observePartyRoomsInRtdb(
        context = context,
        onRoomsChanged = { rtdbRooms ->
          val selfRoom = freshSelfRoomIfCreating(context)
          val allMerged = mergeWithOfficialRooms((rtdbRooms + selfRoom).distinctBy { it.id })
          _hasInitialSync.value = true
          _allActiveRoomsFlow.value = allMerged
          saveRoomsDirectory(context, allMerged)
        },
        onCancelled = {
          synchronized(syncLock) {
            isSyncStarted = false
          }
        }
      )
      // RTDB is primary for real-time party rooms; skip Firestore listener override if RTDB is connected
      if (com.example.firebase.FirebaseServiceBridge.resolveRealtimeDatabase(context) != null) return
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
        ?: return
      firestoreReg = db.collection("party_rooms").addSnapshotListener { snapshot, error ->
        if (error != null) {
          Log.w(TAG, "Firestore active rooms listener error: ${error.message}")
          return@addSnapshotListener
        }
        if (snapshot != null) {
          try {
            val helper = com.example.admin.repository.AdminFirestoreHelper
            val cloudRooms = snapshot.documents.mapNotNull { doc ->
              try {
                val isLocked = helper.safeBool(doc, "isLocked") ?: false
                val rId = helper.safeStr(doc, "roomId") ?: doc.id
                if (isRoomClosing(rId)) return@mapNotNull null
                val rTitle = helper.safeStr(doc, "roomTitle") ?: "Voice Party Lounge"
                val hUid = helper.safeStr(doc, "hostUid") ?: ""
                val cName = helper.safeStr(doc, "creatorUserName") ?: ""
                val cCover = helper.safeStr(doc, "coverUriString")
                val cCountry = helper.safeStr(doc, "country") ?: "Bangladesh"
                val cFlag = com.example.ui.components.resolveCountryItem(
                  countryOrCode = cCountry,
                  flagFallback = helper.safeStr(doc, "flagEmoji")
                ).flagEmoji
                val sCount = helper.safeInt(doc, "seatCount") ?: 8
                val rTag = helper.safeStr(doc, "roomTag") ?: "Chat"
                val rSkin = helper.safeStr(doc, "roomSkinId") ?: "skin_sunset_beach"
                val customSkin = helper.safeStr(doc, "customSkinUriString")
                val occupiedCount = helper.safeInt(doc, "occupiedCount")
                if (occupiedCount != null && occupiedCount > 0) {
                  _roomOccupiedCounts.value = _roomOccupiedCounts.value + (rId to occupiedCount)
                }
                SavedAudioRoom(
                  id = rId,
                  title = rTitle,
                  coverUriString = cCover,
                  country = cCountry,
                  flagEmoji = cFlag,
                  creatorUserId = hUid,
                  creatorUserName = cName,
                  seatCount = normalizeSeatCount(sCount),
                  roomTag = rTag,
                  roomSkinId = rSkin,
                  customSkinUriString = customSkin,
                  isLocked = isLocked
                )
              } catch (_: Throwable) {
                null
              }
            }

            val selfRoom = freshSelfRoomIfCreating(context)
            val allMerged = mergeWithOfficialRooms((cloudRooms + selfRoom).distinctBy { it.id })
            _hasInitialSync.value = true
            _allActiveRoomsFlow.value = allMerged
            saveRoomsDirectory(context, allMerged)
            Log.d(TAG, "Synced ${allMerged.size} active party rooms from Firestore")
          } catch (t: Throwable) {
            Log.w(TAG, "Skipped malformed party_rooms snapshot: ${t.message}")
          }
        }
      }
    } catch (e: Throwable) {
      Log.w(TAG, "Could not start Firestore party rooms snapshot listener: ${e.message}")
    }
  }

  @Suppress("UNUSED_PARAMETER")
  private fun ensureOfficialRoomsSeededInCloud(context: Context) {
    // Removed hardcoded demo/official room seeding so only genuine user-created rooms appear.
    hasSeededOfficialsInCloud = true
  }

  fun getAllActiveRooms(context: Context): List<SavedAudioRoom> {
    startActiveRoomsSync(context)
    if (_hasInitialSync.value) {
      return mergeWithOfficialRooms(_allActiveRoomsFlow.value)
    }
    val flowRooms = _allActiveRoomsFlow.value
    if (flowRooms.isNotEmpty()) return mergeWithOfficialRooms(flowRooms)

    val cached = loadRoomsDirectory(context).filter { !isRoomClosing(it.id) }
    val selfRoom = freshSelfRoomIfCreating(context)
    return mergeWithOfficialRooms((cached + selfRoom).distinctBy { it.id })
  }

  private fun saveRoomsDirectory(context: Context, rooms: List<SavedAudioRoom>) {
    try {
      val arr = JSONArray()
      for (r in rooms) {
        val obj = JSONObject().apply {
          put("id", r.id)
          put("title", r.title)
          put("coverUriString", r.coverUriString ?: "")
          put("country", r.country)
          put("flagEmoji", r.flagEmoji)
          put("creatorUserId", r.creatorUserId)
          put("creatorUserName", r.creatorUserName)
          put("seatCount", r.seatCount)
          put("roomTag", r.roomTag)
          put("roomSkinId", r.roomSkinId)
          put("customSkinUriString", r.customSkinUriString ?: "")
          put("isLocked", r.isLocked)
        }
        arr.put(obj)
      }
      getPrefs(context).edit().putString(KEY_ACTIVE_ROOMS_JSON, arr.toString()).apply()
    } catch (e: Exception) {
      Log.e(TAG, "Error saving rooms directory: ${e.message}")
    }
  }

  private fun loadRoomsDirectory(context: Context): List<SavedAudioRoom> {
    val jsonStr = getPrefs(context).getString(KEY_ACTIVE_ROOMS_JSON, null) ?: return emptyList()
    return try {
      val arr = JSONArray(jsonStr)
      val list = mutableListOf<SavedAudioRoom>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val rId = obj.optString("id")
        if (rId.isBlank() || isPermanentOfficialRoom(rId)) continue
        list.add(
          SavedAudioRoom(
            id = rId,
            title = obj.optString("title", "Voice Party"),
            coverUriString = obj.optString("coverUriString").ifBlank { null },
            country = obj.optString("country", "Bangladesh"),
            flagEmoji = com.example.ui.components.resolveCountryItem(
              countryOrCode = obj.optString("country", "Bangladesh"),
              flagFallback = obj.optString("flagEmoji", "")
            ).flagEmoji,
            creatorUserId = obj.optString("creatorUserId"),
            creatorUserName = obj.optString("creatorUserName"),
            seatCount = normalizeSeatCount(obj.optInt("seatCount", 8)),
            roomTag = obj.optString("roomTag", "Chat"),
            roomSkinId = obj.optString("roomSkinId", "skin_sunset_beach"),
            customSkinUriString = obj.optString("customSkinUriString").ifBlank { null },
            isLocked = obj.optBoolean("isLocked", false)
          )
        )
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }
}
