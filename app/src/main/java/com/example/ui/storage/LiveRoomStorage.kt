package com.example.ui.storage

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class ViewerThumbnail(
  val userId: String,
  val username: String,
  val avatarUri: String?,
  val avatarRes: Int,
  val level: Int = 1,
  val displayUserId: String = ""
)

data class CallGuestInfo(
  val userId: String,
  val username: String,
  val avatarUri: String?,
  val avatarRes: Int,
  val isMuted: Boolean = false,
  val joinedTimestamp: Long = System.currentTimeMillis()
)

data class ActiveLiveRoom(
  val roomId: String,
  val hostUserId: String,
  val hostName: String,
  val hostAvatarUri: String?,
  val hostAvatarRes: Int,
  val roomTitle: String,
  val coverUri: String?,
  val countryCode: String,
  val countryName: String,
  val flagEmoji: String,
  val category: String, // "Explore", "New", "PK", "Music", "Chat", etc.
  val startTimeMs: Long,
  val viewerCount: Int = 1,
  val heartScore: Long = 0L,
  val adminUserIds: List<String> = emptyList(),
  val mutedUserIds: List<String> = emptyList(),
  val kickedUserIds: List<String> = emptyList(),
  val isLocked: Boolean = false,
  val activeCallGuest: CallGuestInfo? = null,
  val incomingCallRequester: ViewerThumbnail? = null,
  val viewers: List<ViewerThumbnail> = emptyList(),
  val hostRtcUid: Int = 0
)

object LiveRoomStorage {
  private const val PREFS_NAME = "cyber_live_rooms_storage_v1"
  private const val KEY_ACTIVE_ROOMS_JSON = "key_active_live_rooms_json"
  private const val KEY_ESCAPED_SESSION_JSON = "key_escaped_live_session_json"
  private const val SELF_LIVE_GRACE_WINDOW_MS = 12_000L
  private const val CLOSING_LIVE_TTL_MS = 15_000L

  private fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  private val _activeRoomsFlow = MutableStateFlow<List<ActiveLiveRoom>>(emptyList())
  val activeRoomsFlow: StateFlow<List<ActiveLiveRoom>> = _activeRoomsFlow.asStateFlow()

  private val _hasInitialSync = MutableStateFlow(false)
  val hasInitialSync: StateFlow<Boolean> = _hasInitialSync.asStateFlow()

  private val closingRoomIds = java.util.concurrent.ConcurrentHashMap<String, Long>()

  fun markRoomClosing(roomId: String) {
    if (roomId.isNotBlank()) {
      closingRoomIds[roomId] = System.currentTimeMillis() + CLOSING_LIVE_TTL_MS
      com.example.firebase.FirebaseServiceBridge.markLiveRoomClosing(roomId)
    }
  }

  fun clearRoomClosing(roomId: String) {
    if (roomId.isNotBlank()) {
      closingRoomIds.remove(roomId)
      com.example.firebase.FirebaseServiceBridge.clearLiveRoomClosing(roomId)
    }
  }

  fun isRoomClosing(roomId: String): Boolean {
    if (roomId.isBlank()) return false
    val expiry = closingRoomIds[roomId] ?: return com.example.firebase.FirebaseServiceBridge.isLiveRoomClosing(roomId)
    if (System.currentTimeMillis() > expiry) {
      closingRoomIds.remove(roomId)
      return com.example.firebase.FirebaseServiceBridge.isLiveRoomClosing(roomId)
    }
    return true
  }

  @Volatile
  private var isLiveSyncStarted = false
  @Volatile
  private var stopRtdbObserver: (() -> Unit)? = null
  @Volatile
  private var firestoreReg: com.google.firebase.firestore.ListenerRegistration? = null
  private val liveSyncLock = Any()

  fun stopActiveLiveRoomsSync() {
    synchronized(liveSyncLock) {
      isLiveSyncStarted = false
      try { stopRtdbObserver?.invoke() } catch (_: Throwable) {}
      stopRtdbObserver = null
      try { firestoreReg?.remove() } catch (_: Throwable) {}
      firestoreReg = null
    }
  }

  /**
   * Starts RTDB primary + Firestore mirror real-time listener for active live rooms across devices.
   */
  fun startActiveLiveRoomsSync(context: Context, forceRestart: Boolean = false) {
    synchronized(liveSyncLock) {
      if (forceRestart) {
        isLiveSyncStarted = false
        try { stopRtdbObserver?.invoke() } catch (_: Throwable) {}
        stopRtdbObserver = null
        try { firestoreReg?.remove() } catch (_: Throwable) {}
        firestoreReg = null
      }
      if (isLiveSyncStarted) return
      isLiveSyncStarted = true
    }
    if (!_hasInitialSync.value && _activeRoomsFlow.value.isEmpty()) {
      val cached = readCachedActiveRooms(context).filter { !isRoomClosing(it.roomId) }
      if (cached.isNotEmpty()) {
        _activeRoomsFlow.value = cached
      }
    }
    if (!com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)) {
      synchronized(liveSyncLock) {
        isLiveSyncStarted = false
      }
      return
    }
    try {
      stopRtdbObserver = com.example.firebase.FirebaseServiceBridge.observeLiveRoomsInRtdb(
        context = context,
        onRoomsChanged = { rtdbRooms ->
          val activeUid = UserProfileStorage.getActiveUserId(context)
          val freshLocalSelf = readCachedActiveRooms(context).filter {
            !isRoomClosing(it.roomId) &&
              it.hostUserId == activeUid &&
              (System.currentTimeMillis() - it.startTimeMs) in 0..SELF_LIVE_GRACE_WINDOW_MS
          }
          val merged = (rtdbRooms.filter { !it.isLocked && !isRoomClosing(it.roomId) } + freshLocalSelf)
            .distinctBy { it.roomId }
          _hasInitialSync.value = true
          saveRoomsList(context, merged)
        },
        onCancelled = {
          synchronized(liveSyncLock) {
            isLiveSyncStarted = false
          }
        }
      )
      // Only attach Firestore mirror listener if RTDB is not configured; otherwise RTDB is authoritative
      if (com.example.firebase.FirebaseServiceBridge.resolveRealtimeDatabase(context) != null) return
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context) ?: return
      firestoreReg = db.collection("live_rooms").addSnapshotListener { snapshot, error ->
        if (error != null) {
          android.util.Log.w("LiveRoomStorage", "Firestore live rooms listener error: ${error.message}")
          return@addSnapshotListener
        }
        if (snapshot != null) {
          try {
            val helper = com.example.admin.repository.AdminFirestoreHelper
            val cloudRooms = snapshot.documents.mapNotNull { doc ->
              try {
                val rId = helper.safeStr(doc, "roomId") ?: doc.id
                if (isRoomClosing(rId)) return@mapNotNull null
                val hUid = helper.safeStr(doc, "hostUserId") ?: return@mapNotNull null
                val hRtcUid = helper.safeInt(doc, "hostRtcUid") ?: 0
                val hName = helper.safeStr(doc, "hostName") ?: "Host"
                val rTitle = helper.safeStr(doc, "roomTitle") ?: "Live Stream"
                val rawCode = helper.safeStr(doc, "countryCode")
                val cName = helper.safeStr(doc, "countryName") ?: "Bangladesh"
                val resolvedCountry = com.example.ui.components.resolveCountryItem(
                  countryOrCode = cName.ifBlank { rawCode },
                  flagFallback = helper.safeStr(doc, "flagEmoji")
                )
                val cCode = resolvedCountry.code
                val fEmoji = resolvedCountry.flagEmoji
                val cat = helper.safeStr(doc, "category") ?: "Explore"
                val sTime = helper.safeLong(doc, "startTimeMs") ?: System.currentTimeMillis()
                val vCount = helper.safeInt(doc, "viewerCount") ?: 1
                val hScore = helper.safeLong(doc, "heartScore") ?: 0L
                val cover = helper.safeStr(doc, "coverUri")
                val isLocked = helper.safeBool(doc, "isLocked") ?: false
                if (isLocked) return@mapNotNull null
                @Suppress("UNCHECKED_CAST")
                val guestMap = doc.get("activeCallGuest") as? Map<String, Any?>
                val activeGuest = guestMap?.let { g ->
                  val gId = g["userId"]?.toString()?.takeIf { it.isNotBlank() } ?: return@let null
                  CallGuestInfo(
                    userId = gId,
                    username = g["username"]?.toString() ?: "Guest",
                    avatarUri = g["avatarUri"]?.toString(),
                    avatarRes = com.erlive.app.R.drawable.img_streamer_girl,
                    isMuted = g["isMuted"] as? Boolean ?: false,
                    joinedTimestamp = (g["joinedTimestamp"] as? Number)?.toLong() ?: System.currentTimeMillis()
                  )
                }
                @Suppress("UNCHECKED_CAST")
                val reqMap = doc.get("incomingCallRequester") as? Map<String, Any?>
                val incomingReq = reqMap?.let { r ->
                  val reqId = r["userId"]?.toString()?.takeIf { it.isNotBlank() } ?: return@let null
                  ViewerThumbnail(
                    userId = reqId,
                    username = r["username"]?.toString() ?: "Viewer",
                    avatarUri = r["avatarUri"]?.toString(),
                    avatarRes = com.erlive.app.R.drawable.img_streamer_girl,
                    level = (r["level"] as? Number)?.toInt() ?: 1
                  )
                }
                ActiveLiveRoom(
                  roomId = rId,
                  hostUserId = hUid,
                  hostName = hName,
                  hostAvatarUri = helper.safeStr(doc, "hostAvatarUri"),
                  hostAvatarRes = com.erlive.app.R.drawable.img_streamer_girl,
                  roomTitle = rTitle,
                  coverUri = cover,
                  countryCode = cCode,
                  countryName = cName,
                  flagEmoji = fEmoji,
                  category = cat,
                  startTimeMs = sTime,
                  viewerCount = vCount,
                  heartScore = hScore,
                  isLocked = false,
                  activeCallGuest = activeGuest,
                  incomingCallRequester = incomingReq,
                  hostRtcUid = hRtcUid
                )
              } catch (_: Throwable) {
                null
              }
            }
            val activeUid = UserProfileStorage.getActiveUserId(context)
            val freshLocalSelf = readCachedActiveRooms(context).filter {
              !isRoomClosing(it.roomId) &&
                it.hostUserId == activeUid &&
                (System.currentTimeMillis() - it.startTimeMs) in 0..SELF_LIVE_GRACE_WINDOW_MS
            }
            val merged = (cloudRooms + freshLocalSelf).distinctBy { it.roomId }
            _hasInitialSync.value = true
            saveRoomsList(context, merged)
          } catch (t: Throwable) {
            android.util.Log.w("LiveRoomStorage", "Skipped malformed live_rooms snapshot: ${t.message}")
          }
        }
      }
    } catch (e: Throwable) {
      android.util.Log.w("LiveRoomStorage", "Failed to start live rooms Firestore sync: ${e.message}")
    }
  }

  private fun readCachedActiveRooms(context: Context): List<ActiveLiveRoom> {
    val jsonStr = getPrefs(context).getString(KEY_ACTIVE_ROOMS_JSON, null) ?: return emptyList()
    return try {
      val arr = JSONArray(jsonStr)
      val list = mutableListOf<ActiveLiveRoom>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        list.add(parseRoom(obj))
      }
      list
    } catch (_: Throwable) {
      emptyList()
    }
  }

  /**
   * Retrieves all active live rooms currently hosted.
   * Starts empty - no fake/mock users or rooms.
   */
  fun getActiveRooms(context: Context): List<ActiveLiveRoom> {
    startActiveLiveRoomsSync(context)
    if (_hasInitialSync.value) {
      return _activeRoomsFlow.value.filter { !isRoomClosing(it.roomId) }
    }
    val current = _activeRoomsFlow.value
    if (current.isNotEmpty()) return current.filter { !isRoomClosing(it.roomId) }
    return readCachedActiveRooms(context).filter { !isRoomClosing(it.roomId) }
  }

  /**
   * Returns active rooms prioritized by the user's selected/current country first.
   * Empty if no active rooms exist. No fake rooms added.
   */
  fun getCountryPrioritizedRooms(context: Context, userCountryCode: String): List<ActiveLiveRoom> {
    val all = getActiveRooms(context)
    if (all.isEmpty()) return emptyList()

    val sameCountry = all.filter { it.countryCode.equals(userCountryCode, ignoreCase = true) }
    val otherCountries = all.filter { !it.countryCode.equals(userCountryCode, ignoreCase = true) }
    return sameCountry + otherCountries
  }

  fun isShowcaseDemoRoomId(roomId: String): Boolean {
    return roomId.startsWith("demo_live_board_")
  }

  /**
   * Fake/showcase demo rooms removed — only real active host live streams are shown.
   */
  fun getShowcaseDemoRooms(): List<ActiveLiveRoom> = emptyList()

  /**
   * Finds a room by ID.
   */
  fun getRoomById(context: Context, roomId: String): ActiveLiveRoom? {
    return getActiveRooms(context).find { it.roomId == roomId }
  }

  /**
   * Creates or updates a live room for the host.
   */
  fun saveOrUpdateRoom(context: Context, room: ActiveLiveRoom) {
    if (isShowcaseDemoRoomId(room.roomId)) return
    clearRoomClosing(room.roomId)
    val resolvedHostRtcUid = room.hostRtcUid.takeIf { com.example.agora.AgoraRtcUidMapper.isValidRtcUid(it) }
      ?: com.example.agora.AgoraRtcUidMapper.resolveParticipantRtcUid(context, room.hostUserId)
      ?: 0
    val normalizedRoom = if (resolvedHostRtcUid > 0 && room.hostRtcUid != resolvedHostRtcUid) {
      room.copy(hostRtcUid = resolvedHostRtcUid)
    } else {
      room
    }
    val rooms = getActiveRooms(context).toMutableList()
    val index = rooms.indexOfFirst { it.roomId == normalizedRoom.roomId || it.hostUserId == normalizedRoom.hostUserId }
    if (index != -1) {
      rooms[index] = normalizedRoom
    } else {
      rooms.add(0, normalizedRoom)
    }
    saveRoomsList(context, rooms)

    if (UserProfileStorage.isGuestUser(context, normalizedRoom.hostUserId)) {
      return
    }

    try {
      com.example.firebase.FirebaseServiceBridge.syncLiveRoomState(context, normalizedRoom)
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      val liveData = hashMapOf<String, Any?>(
        "roomId" to normalizedRoom.roomId,
        "hostUserId" to normalizedRoom.hostUserId,
        "hostRtcUid" to normalizedRoom.hostRtcUid,
        "hostName" to normalizedRoom.hostName,
        "hostAvatarUri" to normalizedRoom.hostAvatarUri,
        "roomTitle" to normalizedRoom.roomTitle,
        "coverUri" to normalizedRoom.coverUri,
        "countryCode" to normalizedRoom.countryCode,
        "countryName" to normalizedRoom.countryName,
        "flagEmoji" to normalizedRoom.flagEmoji,
        "category" to normalizedRoom.category,
        "startTimeMs" to normalizedRoom.startTimeMs,
        "viewerCount" to normalizedRoom.viewerCount,
        "heartScore" to normalizedRoom.heartScore,
        "isLocked" to normalizedRoom.isLocked,
        "activeCallGuest" to normalizedRoom.activeCallGuest?.let { g ->
          hashMapOf<String, Any?>(
            "userId" to g.userId,
            "username" to g.username,
            "avatarUri" to g.avatarUri,
            "isMuted" to g.isMuted,
            "joinedTimestamp" to g.joinedTimestamp
          )
        },
        "incomingCallRequester" to normalizedRoom.incomingCallRequester?.let { r ->
          hashMapOf<String, Any?>(
            "userId" to r.userId,
            "username" to r.username,
            "avatarUri" to r.avatarUri,
            "level" to r.level
          )
        },
        "createdAt" to com.google.firebase.Timestamp.now(),
        "updatedAt" to com.google.firebase.Timestamp.now()
      )
      db?.collection("live_rooms")?.document(normalizedRoom.roomId)?.set(liveData)
    } catch (e: Throwable) {
      android.util.Log.w("LiveRoomStorage", "Error syncing live room to cloud: ${e.message}")
    }
  }

  fun updateViewerCount(context: Context, roomId: String, viewerCount: Int) {
    if (isShowcaseDemoRoomId(roomId) || isRoomClosing(roomId)) return
    val cleanCount = viewerCount.coerceAtLeast(1)
    val rooms = getActiveRooms(context).toMutableList()
    val index = rooms.indexOfFirst { it.roomId == roomId }
    if (index != -1 && rooms[index].viewerCount != cleanCount) {
      rooms[index] = rooms[index].copy(viewerCount = cleanCount)
      saveRoomsList(context, rooms)
    }
    if (index == -1) return
    try {
      com.example.firebase.FirebaseServiceBridge.rtdbRef(context, "live_rooms/$roomId/viewerCount")
        ?.setValue(cleanCount)
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      db?.collection("live_rooms")?.document(roomId)?.update(
        mapOf(
          "viewerCount" to cleanCount,
          "updatedAt" to com.google.firebase.Timestamp.now()
        )
      )
    } catch (e: Throwable) {
      android.util.Log.w("LiveRoomStorage", "Error syncing viewerCount: ${e.message}")
    }
  }

  /**
   * Closes and removes a live room when the host ends the stream.
   */
  fun removeRoom(context: Context, roomId: String) {
    if (isShowcaseDemoRoomId(roomId)) return
    markRoomClosing(roomId)
    val rooms = getActiveRooms(context).toMutableList()
    rooms.removeAll { it.roomId == roomId }
    saveRoomsList(context, rooms)

    // Also clear escaped session if it was this room
    val escaped = getEscapedSession(context)
    if (escaped?.roomId == roomId) {
      clearEscapedSession(context)
    }

    try {
      com.example.firebase.FirebaseServiceBridge.removeLiveRoomState(context, roomId)
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      db?.collection("live_rooms")?.document(roomId)?.delete()
    } catch (e: Throwable) {
      android.util.Log.w("LiveRoomStorage", "Error removing live room from cloud: ${e.message}")
    }
  }

  /**
   * Saves an active room state when the user selects ESCAPE.
   */
  fun saveEscapedSession(context: Context, room: ActiveLiveRoom) {
    val json = serializeRoom(room)
    getPrefs(context).edit().putString(KEY_ESCAPED_SESSION_JSON, json.toString()).apply()
  }

  /**
   * Gets the currently escaped live session, if any.
   */
  fun getEscapedSession(context: Context): ActiveLiveRoom? {
    val jsonStr = getPrefs(context).getString(KEY_ESCAPED_SESSION_JSON, null) ?: return null
    return try {
      parseRoom(JSONObject(jsonStr))
    } catch (_: Exception) {
      null
    }
  }

  /**
   * Clears the escaped session upon exit.
   */
  fun clearEscapedSession(context: Context) {
    getPrefs(context).edit().remove(KEY_ESCAPED_SESSION_JSON).apply()
  }

  private fun saveRoomsList(context: Context, rooms: List<ActiveLiveRoom>) {
    _activeRoomsFlow.value = rooms
    val arr = JSONArray()
    for (room in rooms) {
      arr.put(serializeRoom(room))
    }
    getPrefs(context).edit().putString(KEY_ACTIVE_ROOMS_JSON, arr.toString()).apply()
  }

  private fun serializeRoom(room: ActiveLiveRoom): JSONObject {
    return JSONObject().apply {
      put("roomId", room.roomId)
      put("hostUserId", room.hostUserId)
      put("hostName", room.hostName)
      put("hostAvatarUri", room.hostAvatarUri ?: JSONObject.NULL)
      put("hostAvatarRes", room.hostAvatarRes)
      put("roomTitle", room.roomTitle)
      put("coverUri", room.coverUri ?: JSONObject.NULL)
      put("countryCode", room.countryCode)
      put("countryName", room.countryName)
      put("flagEmoji", room.flagEmoji)
      put("category", room.category)
      put("startTimeMs", room.startTimeMs)
      put("viewerCount", room.viewerCount)
      put("heartScore", room.heartScore)
      put("isLocked", room.isLocked)
      put("hostRtcUid", room.hostRtcUid)

      val adminArr = JSONArray()
      room.adminUserIds.forEach { adminArr.put(it) }
      put("adminUserIds", adminArr)

      val mutedArr = JSONArray()
      room.mutedUserIds.forEach { mutedArr.put(it) }
      put("mutedUserIds", mutedArr)

      val kickedArr = JSONArray()
      room.kickedUserIds.forEach { kickedArr.put(it) }
      put("kickedUserIds", kickedArr)

      if (room.activeCallGuest != null) {
        val guestObj = JSONObject().apply {
          put("userId", room.activeCallGuest.userId)
          put("username", room.activeCallGuest.username)
          put("avatarUri", room.activeCallGuest.avatarUri ?: JSONObject.NULL)
          put("avatarRes", room.activeCallGuest.avatarRes)
          put("isMuted", room.activeCallGuest.isMuted)
          put("joinedTimestamp", room.activeCallGuest.joinedTimestamp)
        }
        put("activeCallGuest", guestObj)
      } else {
        put("activeCallGuest", JSONObject.NULL)
      }

      if (room.incomingCallRequester != null) {
        val reqObj = JSONObject().apply {
          put("userId", room.incomingCallRequester.userId)
          put("username", room.incomingCallRequester.username)
          put("avatarUri", room.incomingCallRequester.avatarUri ?: JSONObject.NULL)
          put("avatarRes", room.incomingCallRequester.avatarRes)
          put("level", room.incomingCallRequester.level)
        }
        put("incomingCallRequester", reqObj)
      } else {
        put("incomingCallRequester", JSONObject.NULL)
      }

      val viewersArr = JSONArray()
      room.viewers.forEach { viewer ->
        val vObj = JSONObject().apply {
          put("userId", viewer.userId)
          put("username", viewer.username)
          put("avatarUri", viewer.avatarUri ?: JSONObject.NULL)
          put("avatarRes", viewer.avatarRes)
          put("level", viewer.level)
          put("displayUserId", viewer.displayUserId)
        }
        viewersArr.put(vObj)
      }
      put("viewers", viewersArr)
    }
  }

  private fun parseRoom(obj: JSONObject): ActiveLiveRoom {
    val roomId = obj.getString("roomId")
    val hostUserId = obj.getString("hostUserId")
    val hostName = obj.getString("hostName")
    val hostAvatarUri = if (obj.isNull("hostAvatarUri")) null else obj.getString("hostAvatarUri")
    val hostAvatarRes = obj.optInt("hostAvatarRes", com.erlive.app.R.drawable.img_profile_max)
    val roomTitle = obj.optString("roomTitle", "Live Stream")
    val coverUri = if (obj.isNull("coverUri")) null else obj.getString("coverUri")
    val countryCode = obj.optString("countryCode", "BD")
    val countryName = obj.optString("countryName", "Bangladesh")
    val flagEmoji = obj.optString("flagEmoji", "🇧🇩")
    val category = obj.optString("category", "Explore")
    val startTimeMs = obj.optLong("startTimeMs", System.currentTimeMillis())
    val viewerCount = obj.optInt("viewerCount", 1)
    val heartScore = obj.optLong("heartScore", 0L)
    val isLocked = obj.optBoolean("isLocked", false)
    val hostRtcUid = obj.optInt("hostRtcUid", 0)

    val adminList = mutableListOf<String>()
    val adminArr = obj.optJSONArray("adminUserIds")
    if (adminArr != null) {
      for (i in 0 until adminArr.length()) {
        adminList.add(adminArr.getString(i))
      }
    }

    val mutedList = mutableListOf<String>()
    val mutedArr = obj.optJSONArray("mutedUserIds")
    if (mutedArr != null) {
      for (i in 0 until mutedArr.length()) {
        mutedList.add(mutedArr.getString(i))
      }
    }

    val kickedList = mutableListOf<String>()
    val kickedArr = obj.optJSONArray("kickedUserIds")
    if (kickedArr != null) {
      for (i in 0 until kickedArr.length()) {
        kickedList.add(kickedArr.getString(i))
      }
    }

    var activeCallGuest: CallGuestInfo? = null
    if (!obj.isNull("activeCallGuest")) {
      val gObj = obj.getJSONObject("activeCallGuest")
      activeCallGuest = CallGuestInfo(
        userId = gObj.getString("userId"),
        username = gObj.getString("username"),
        avatarUri = if (gObj.isNull("avatarUri")) null else gObj.getString("avatarUri"),
        avatarRes = gObj.optInt("avatarRes", com.erlive.app.R.drawable.img_streamer_girl),
        isMuted = gObj.optBoolean("isMuted", false),
        joinedTimestamp = gObj.optLong("joinedTimestamp", System.currentTimeMillis())
      )
    }

    var incomingCallRequester: ViewerThumbnail? = null
    if (!obj.isNull("incomingCallRequester")) {
      val rObj = obj.getJSONObject("incomingCallRequester")
      incomingCallRequester = ViewerThumbnail(
        userId = rObj.getString("userId"),
        username = rObj.getString("username"),
        avatarUri = if (rObj.isNull("avatarUri")) null else rObj.getString("avatarUri"),
        avatarRes = rObj.optInt("avatarRes", com.erlive.app.R.drawable.img_streamer_girl),
        level = rObj.optInt("level", 1)
      )
    }

    val viewersList = mutableListOf<ViewerThumbnail>()
    val vArr = obj.optJSONArray("viewers")
    if (vArr != null) {
      for (i in 0 until vArr.length()) {
        val vObj = vArr.getJSONObject(i)
        viewersList.add(
          ViewerThumbnail(
            userId = vObj.getString("userId"),
            username = vObj.getString("username"),
            avatarUri = if (vObj.isNull("avatarUri")) null else vObj.getString("avatarUri"),
            avatarRes = vObj.optInt("avatarRes", com.erlive.app.R.drawable.img_streamer_girl),
            level = vObj.optInt("level", 1),
            displayUserId = vObj.optString("displayUserId", "")
          )
        )
      }
    }

    return ActiveLiveRoom(
      roomId = roomId,
      hostUserId = hostUserId,
      hostName = hostName,
      hostAvatarUri = hostAvatarUri,
      hostAvatarRes = hostAvatarRes,
      roomTitle = roomTitle,
      coverUri = coverUri,
      countryCode = countryCode,
      countryName = countryName,
      flagEmoji = flagEmoji,
      category = category,
      startTimeMs = startTimeMs,
      viewerCount = viewerCount,
      heartScore = heartScore,
      adminUserIds = adminList,
      mutedUserIds = mutedList,
      kickedUserIds = kickedList,
      isLocked = isLocked,
      activeCallGuest = activeCallGuest,
      incomingCallRequester = incomingCallRequester,
      viewers = viewersList,
      hostRtcUid = hostRtcUid
    )
  }
}
