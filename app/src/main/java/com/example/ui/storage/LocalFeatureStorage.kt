package com.example.ui.storage

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FeedPost(
  var postId: String = "",
  var authorId: String = "",
  var authorName: String = "",
  var authorAvatarUri: String? = null,
  var authorLevel: Int = 1,
  var caption: String = "",
  var mediaUri: String? = null,
  var postType: String = "Post",
  var timestamp: Long = System.currentTimeMillis(),
  var likeCount: Int = 0,
  var commentCount: Int = 0,
  var likedUsers: Map<String, Boolean> = emptyMap()
)

data class FeedComment(
  val commentId: String,
  val postId: String,
  val authorId: String,
  val authorName: String,
  val authorAvatarUri: String? = null,
  val text: String,
  val timestamp: Long = System.currentTimeMillis()
)

typealias LocalFeedPost = FeedPost

object LocalFeedStorage {
  private const val PREF_NAME = "priya_feed_storage_v1"
  private const val KEY_POSTS_JSON = "posts_json"
  private const val KEY_COMMENTS_JSON = "comments_json"

  val posts = mutableStateListOf<FeedPost>()
  private val commentsMap = mutableMapOf<String, MutableList<FeedComment>>()
  private val _feedUpdateSignal = MutableStateFlow(0L)
  val feedUpdateSignal: StateFlow<Long> = _feedUpdateSignal.asStateFlow()

  @Volatile
  private var loaded = false

  private fun notifyUpdated() {
    _feedUpdateSignal.value = _feedUpdateSignal.value + 1L
  }

  @Synchronized
  fun ensureLoaded(context: Context) {
    if (loaded) return
    loaded = true
    val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    val rawPosts = prefs.getString(KEY_POSTS_JSON, null)
    if (!rawPosts.isNullOrBlank()) {
      runCatching {
        val arr = JSONArray(rawPosts)
        val restored = buildList {
          for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val likedObj = o.optJSONObject("likedUsers")
            val likedMap = buildMap<String, Boolean> {
              if (likedObj != null) {
                val keys = likedObj.keys()
                while (keys.hasNext()) {
                  val k = keys.next()
                  if (likedObj.optBoolean(k, false)) put(k, true)
                }
              }
            }
            add(
              FeedPost(
                postId = o.optString("postId"),
                authorId = o.optString("authorId"),
                authorName = o.optString("authorName", "User"),
                authorAvatarUri = o.optString("authorAvatarUri").ifBlank { null },
                authorLevel = o.optInt("authorLevel", 1).coerceAtLeast(1),
                caption = o.optString("caption"),
                mediaUri = o.optString("mediaUri").ifBlank { null },
                postType = o.optString("postType", "Post").ifBlank { "Post" },
                timestamp = o.optLong("timestamp", System.currentTimeMillis()),
                likeCount = o.optInt("likeCount", 0).coerceAtLeast(0),
                commentCount = o.optInt("commentCount", 0).coerceAtLeast(0),
                likedUsers = likedMap
              )
            )
          }
        }
        posts.clear()
        posts.addAll(restored)
      }
    }
    val rawComments = prefs.getString(KEY_COMMENTS_JSON, null)
    if (!rawComments.isNullOrBlank()) {
      runCatching {
        val obj = JSONObject(rawComments)
        val keys = obj.keys()
        while (keys.hasNext()) {
          val postId = keys.next()
          val arr = obj.optJSONArray(postId) ?: continue
          val list = mutableListOf<FeedComment>()
          for (i in 0 until arr.length()) {
            val c = arr.getJSONObject(i)
            list.add(
              FeedComment(
                commentId = c.optString("commentId"),
                postId = c.optString("postId", postId),
                authorId = c.optString("authorId"),
                authorName = c.optString("authorName", "User"),
                authorAvatarUri = c.optString("authorAvatarUri").ifBlank { null },
                text = c.optString("text"),
                timestamp = c.optLong("timestamp", System.currentTimeMillis())
              )
            )
          }
          commentsMap[postId] = list
        }
      }
    }
  }

  private fun persistPosts(context: Context) {
    val arr = JSONArray()
    posts.forEach { p ->
      val likedObj = JSONObject()
      p.likedUsers.forEach { (k, v) -> if (v) likedObj.put(k, true) }
      arr.put(
        JSONObject().apply {
          put("postId", p.postId)
          put("authorId", p.authorId)
          put("authorName", p.authorName)
          put("authorAvatarUri", p.authorAvatarUri ?: "")
          put("authorLevel", p.authorLevel)
          put("caption", p.caption)
          put("mediaUri", p.mediaUri ?: "")
          put("postType", p.postType)
          put("timestamp", p.timestamp)
          put("likeCount", p.likeCount)
          put("commentCount", p.commentCount)
          put("likedUsers", likedObj)
        }
      )
    }
    context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_POSTS_JSON, arr.toString())
      .apply()
  }

  private fun persistComments(context: Context) {
    val root = JSONObject()
    commentsMap.forEach { (postId, list) ->
      val arr = JSONArray()
      list.forEach { c ->
        arr.put(
          JSONObject().apply {
            put("commentId", c.commentId)
            put("postId", c.postId)
            put("authorId", c.authorId)
            put("authorName", c.authorName)
            put("authorAvatarUri", c.authorAvatarUri ?: "")
            put("text", c.text)
            put("timestamp", c.timestamp)
          }
        )
      }
      root.put(postId, arr)
    }
    context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_COMMENTS_JSON, root.toString())
      .apply()
  }

  @Synchronized
  fun createPost(context: Context, post: FeedPost, onComplete: (Boolean) -> Unit) {
    ensureLoaded(context)
    val key = post.postId.ifBlank { "post_${System.currentTimeMillis()}" }
    val saved = post.copy(postId = key)
    posts.add(0, saved)
    persistPosts(context)
    notifyUpdated()
    onComplete(true)
  }

  @Synchronized
  fun createPost(post: FeedPost, onComplete: (Boolean) -> Unit) {
    val key = post.postId.ifBlank { "post_${System.currentTimeMillis()}" }
    val saved = post.copy(postId = key)
    posts.add(0, saved)
    notifyUpdated()
    onComplete(true)
  }

  @Synchronized
  fun toggleLikePost(context: Context, postId: String, userId: String) {
    ensureLoaded(context)
    toggleLikePost(postId, userId)
    persistPosts(context)
  }

  @Synchronized
  fun toggleLikePost(postId: String, userId: String) {
    val index = posts.indexOfFirst { it.postId == postId }
    if (index != -1) {
      val current = posts[index]
      val currentlyLiked = current.likedUsers[userId] == true
      val updatedLikes = current.likedUsers.toMutableMap()
      if (currentlyLiked) {
        updatedLikes.remove(userId)
      } else {
        updatedLikes[userId] = true
      }
      val newCount = if (currentlyLiked) (current.likeCount - 1).coerceAtLeast(0) else current.likeCount + 1
      posts[index] = current.copy(likedUsers = updatedLikes, likeCount = newCount)
      notifyUpdated()
    }
  }

  @Synchronized
  fun getComments(context: Context, postId: String): List<FeedComment> {
    ensureLoaded(context)
    return commentsMap[postId]?.toList() ?: emptyList()
  }

  @Synchronized
  fun addComment(
    context: Context,
    postId: String,
    authorId: String,
    authorName: String,
    authorAvatarUri: String?,
    text: String
  ): FeedComment? {
    val clean = text.trim()
    if (clean.isBlank()) return null
    ensureLoaded(context)
    val comment = FeedComment(
      commentId = "cmt_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(5)}",
      postId = postId,
      authorId = authorId,
      authorName = authorName.ifBlank { "User" },
      authorAvatarUri = authorAvatarUri,
      text = clean,
      timestamp = System.currentTimeMillis()
    )
    val list = commentsMap.getOrPut(postId) { mutableListOf() }
    list.add(comment)
    val postIdx = posts.indexOfFirst { it.postId == postId }
    if (postIdx != -1) {
      val p = posts[postIdx]
      posts[postIdx] = p.copy(commentCount = list.size)
    }
    persistComments(context)
    persistPosts(context)
    notifyUpdated()
    return comment
  }

  @Synchronized
  fun clearAllForTesting(context: Context) {
    posts.clear()
    commentsMap.clear()
    loaded = false
    context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .apply()
    notifyUpdated()
  }
}

data class DirectMessage(
  var messageId: String = "",
  var senderId: String = "",
  var senderName: String = "",
  var receiverId: String = "",
  var receiverName: String = "",
  var text: String = "",
  var timestamp: Long = System.currentTimeMillis()
)

data class UserConversationSummary(
  var peerUserId: String = "",
  var peerName: String = "",
  var peerAvatarUri: String? = null,
  var peerFlag: String = "🇧🇩",
  var lastMessage: String = "",
  var timestamp: Long = 0L,
  var unreadCount: Int = 0
)

typealias LocalConversationSummary = UserConversationSummary

object LocalChatStorage {
  private const val PREFS_NAME = "priya_direct_chat_prefs_v1"
  private const val KEY_CONV_PREFIX = "conv_msgs_"
  private const val KEY_INBOX_PREFIX = "user_inbox_"

  private val conversations = mutableMapOf<String, MutableList<DirectMessage>>()
  private val inboxes = mutableMapOf<String, MutableMap<String, UserConversationSummary>>()

  private val _chatUpdateNotifier = MutableStateFlow(0L)
  val chatUpdateNotifier: StateFlow<Long> = _chatUpdateNotifier.asStateFlow()

  @Volatile
  private var activeInboxStopper: (() -> Unit)? = null
  @Volatile
  private var activeInboxUserId: String? = null

  private fun notifyUpdated() {
    _chatUpdateNotifier.value = System.currentTimeMillis()
  }

  private fun getPrefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private fun loadLocalConversationsIfNeeded(context: Context, convKey: String) {
    if (conversations.containsKey(convKey)) return
    val raw = getPrefs(context).getString(KEY_CONV_PREFIX + convKey, null) ?: return
    try {
      val arr = JSONArray(raw)
      val list = mutableListOf<DirectMessage>()
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        list.add(
          DirectMessage(
            messageId = o.optString("messageId"),
            senderId = o.optString("senderId"),
            senderName = o.optString("senderName"),
            receiverId = o.optString("receiverId"),
            receiverName = o.optString("receiverName"),
            text = o.optString("text"),
            timestamp = o.optLong("timestamp", 0L)
          )
        )
      }
      conversations[convKey] = list
    } catch (_: Throwable) {}
  }

  private fun persistConversation(context: Context, convKey: String) {
    val list = conversations[convKey] ?: return
    val arr = JSONArray()
    list.takeLast(300).forEach { msg ->
      arr.put(
        JSONObject().apply {
          put("messageId", msg.messageId)
          put("senderId", msg.senderId)
          put("senderName", msg.senderName)
          put("receiverId", msg.receiverId)
          put("receiverName", msg.receiverName)
          put("text", msg.text)
          put("timestamp", msg.timestamp)
        }
      )
    }
    getPrefs(context).edit().putString(KEY_CONV_PREFIX + convKey, arr.toString()).apply()
  }

  private fun loadLocalInboxIfNeeded(context: Context, userId: String) {
    if (inboxes.containsKey(userId)) return
    val raw = getPrefs(context).getString(KEY_INBOX_PREFIX + userId, null) ?: return
    try {
      val arr = JSONArray(raw)
      val map = mutableMapOf<String, UserConversationSummary>()
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        val peerId = o.optString("peerUserId")
        if (peerId.isNotBlank()) {
          map[peerId] = UserConversationSummary(
            peerUserId = peerId,
            peerName = o.optString("peerName", "User_$peerId"),
            peerAvatarUri = o.optString("peerAvatarUri").ifBlank { null },
            peerFlag = o.optString("peerFlag", "🇧🇩"),
            lastMessage = o.optString("lastMessage"),
            timestamp = o.optLong("timestamp", 0L),
            unreadCount = o.optInt("unreadCount", 0)
          )
        }
      }
      inboxes[userId] = map
    } catch (_: Throwable) {}
  }

  private fun persistInbox(context: Context, userId: String) {
    val map = inboxes[userId] ?: return
    val arr = JSONArray()
    map.values.forEach { s ->
      arr.put(
        JSONObject().apply {
          put("peerUserId", s.peerUserId)
          put("peerName", s.peerName)
          put("peerAvatarUri", s.peerAvatarUri ?: "")
          put("peerFlag", s.peerFlag)
          put("lastMessage", s.lastMessage)
          put("timestamp", s.timestamp)
          put("unreadCount", s.unreadCount)
        }
      )
    }
    getPrefs(context).edit().putString(KEY_INBOX_PREFIX + userId, arr.toString()).apply()
  }

  fun getConversationSummaries(context: Context, userId: String): List<UserConversationSummary> {
    if (userId.isNotBlank()) {
      loadLocalInboxIfNeeded(context, userId)
    }
    return getInboxes(userId)
  }

  fun getConversationKey(u1: String, u2: String): String {
    return if (u1 <= u2) "${u1}___${u2}" else "${u2}___${u1}"
  }

  fun getConversationMessages(u1: String, u2: String): List<DirectMessage> {
    val key = getConversationKey(u1, u2)
    return conversations[key]?.sortedBy { it.timestamp }?.toList() ?: emptyList()
  }

  fun getConversationMessages(context: Context, u1: String, u2: String): List<DirectMessage> {
    val key = getConversationKey(u1, u2)
    loadLocalConversationsIfNeeded(context, key)
    return conversations[key]?.sortedBy { it.timestamp }?.toList() ?: emptyList()
  }

  fun getInboxes(userId: String): List<UserConversationSummary> {
    return inboxes[userId]?.values?.sortedByDescending { it.timestamp } ?: emptyList()
  }

  fun markConversationRead(context: Context, userId: String, peerId: String) {
    if (userId.isBlank() || peerId.isBlank()) return
    loadLocalInboxIfNeeded(context, userId)
    val inbox = inboxes[userId] ?: return
    val existing = inbox[peerId] ?: return
    if (existing.unreadCount > 0) {
      inbox[peerId] = existing.copy(unreadCount = 0)
      persistInbox(context, userId)
      com.example.firebase.FirebaseServiceBridge.writeRtdbNode(
        context,
        "user_inboxes/${com.example.firebase.FirebaseServiceBridge.sanitizeRtdbKey(userId)}/${com.example.firebase.FirebaseServiceBridge.sanitizeRtdbKey(peerId)}",
        mapOf("unreadCount" to 0)
      )
      notifyUpdated()
    }
  }

  fun startRtdbInboxSync(context: Context, userId: String) {
    val cleanUid = userId.trim()
    if (cleanUid.isBlank() || UserProfileStorage.isGuestUser(context, cleanUid)) return
    if (activeInboxUserId == cleanUid && activeInboxStopper != null) return
    stopRtdbInboxSync()
    if (!com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)) return
    loadLocalInboxIfNeeded(context, cleanUid)
    val safeUid = com.example.firebase.FirebaseServiceBridge.sanitizeRtdbKey(cleanUid)
    activeInboxUserId = cleanUid
    activeInboxStopper = com.example.firebase.FirebaseServiceBridge.observeRtdbChildren(
      context = context,
      path = "user_inboxes/$safeUid",
      onSnapshot = { children ->
        val map = inboxes.getOrPut(cleanUid) { mutableMapOf() }
        children.forEach { (peerKey, m) ->
          val peerId = (m["peerUserId"] as? String)?.takeIf { it.isNotBlank() } ?: peerKey
          val lastMsg = (m["lastMessage"] as? String).orEmpty()
          val ts = (m["timestamp"] as? Number)?.toLong() ?: 0L
          val existing = map[peerId]
          if (existing == null || ts >= existing.timestamp) {
            map[peerId] = UserConversationSummary(
              peerUserId = peerId,
              peerName = (m["peerName"] as? String)?.takeIf { it.isNotBlank() } ?: existing?.peerName ?: "User_$peerId",
              peerAvatarUri = (m["peerAvatarUri"] as? String)?.takeIf { it.isNotBlank() } ?: existing?.peerAvatarUri,
              peerFlag = (m["peerFlag"] as? String)?.takeIf { it.isNotBlank() } ?: existing?.peerFlag ?: "🇧🇩",
              lastMessage = lastMsg,
              timestamp = ts,
              unreadCount = (m["unreadCount"] as? Number)?.toInt() ?: 0
            )
          }
        }
        persistInbox(context, cleanUid)
        notifyUpdated()
      }
    )
  }

  fun stopRtdbInboxSync() {
    try { activeInboxStopper?.invoke() } catch (_: Throwable) {}
    activeInboxStopper = null
    activeInboxUserId = null
  }

  fun observeConversationRtdb(context: Context, u1: String, u2: String): () -> Unit {
    if (u1.isBlank() || u2.isBlank()) return {}
    val convKey = getConversationKey(u1, u2)
    loadLocalConversationsIfNeeded(context, convKey)
    if (!com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)) return {}
    val safeKey = com.example.firebase.FirebaseServiceBridge.sanitizeRtdbKey(convKey)
    return com.example.firebase.FirebaseServiceBridge.observeRtdbChildren(
      context = context,
      path = "direct_chats/$safeKey/messages",
      onSnapshot = { children ->
        val list = conversations.getOrPut(convKey) { mutableListOf() }
        val existingIds = list.map { it.messageId }.toMutableSet()
        var changed = false
        children.forEach { (msgKey, m) ->
          val msgId = (m["messageId"] as? String)?.takeIf { it.isNotBlank() } ?: msgKey
          val senderId = (m["senderId"] as? String).orEmpty()
          val receiverId = (m["receiverId"] as? String).orEmpty()
          val text = (m["text"] as? String).orEmpty()
          if (senderId.isNotBlank() && text.isNotBlank() && existingIds.add(msgId)) {
            list.add(
              DirectMessage(
                messageId = msgId,
                senderId = senderId,
                senderName = (m["senderName"] as? String).orEmpty(),
                receiverId = receiverId,
                receiverName = (m["receiverName"] as? String).orEmpty(),
                text = text,
                timestamp = (m["timestamp"] as? Number)?.toLong() ?: System.currentTimeMillis()
              )
            )
            changed = true
          }
        }
        if (changed) {
          list.sortBy { it.timestamp }
          persistConversation(context, convKey)
          notifyUpdated()
        }
      }
    )
  }

  fun sendMessage(
    context: Context,
    senderId: String,
    senderName: String,
    senderAvatar: String?,
    receiverId: String,
    receiverName: String,
    receiverAvatar: String?,
    text: String,
    onComplete: ((Boolean) -> Unit)? = null
  ) {
    sendMessageInternal(
      context = context,
      senderId = senderId,
      senderName = senderName,
      senderAvatar = senderAvatar,
      receiverId = receiverId,
      receiverName = receiverName,
      receiverAvatar = receiverAvatar,
      text = text,
      onComplete = onComplete
    )
  }

  fun sendMessage(
    senderId: String,
    senderName: String,
    senderAvatar: String?,
    receiverId: String,
    receiverName: String,
    receiverAvatar: String?,
    text: String,
    onComplete: ((Boolean) -> Unit)? = null
  ) {
    sendMessageInternal(
      context = null,
      senderId = senderId,
      senderName = senderName,
      senderAvatar = senderAvatar,
      receiverId = receiverId,
      receiverName = receiverName,
      receiverAvatar = receiverAvatar,
      text = text,
      onComplete = onComplete
    )
  }

  private fun sendMessageInternal(
    context: Context?,
    senderId: String,
    senderName: String,
    senderAvatar: String?,
    receiverId: String,
    receiverName: String,
    receiverAvatar: String?,
    text: String,
    onComplete: ((Boolean) -> Unit)? = null
  ) {
    val cleanText = text.trim()
    if (cleanText.isBlank() || senderId.isBlank() || receiverId.isBlank()) {
      onComplete?.invoke(false)
      return
    }
    val convKey = getConversationKey(senderId, receiverId)
    if (context != null) {
      loadLocalConversationsIfNeeded(context, convKey)
      loadLocalInboxIfNeeded(context, senderId)
      loadLocalInboxIfNeeded(context, receiverId)
    }
    val now = System.currentTimeMillis()
    val msgId = "msg_${now}_${java.util.UUID.randomUUID().toString().take(6)}"
    val msg = DirectMessage(
      messageId = msgId,
      senderId = senderId,
      senderName = senderName,
      receiverId = receiverId,
      receiverName = receiverName,
      text = cleanText,
      timestamp = now
    )
    val list = conversations.getOrPut(convKey) { mutableListOf() }
    list.add(msg)

    val senderFlag = context?.let { UserProfileStorage.getProfileForUser(it, senderId).countryFlag.ifBlank { "🇧🇩" } } ?: "🇧🇩"
    val receiverFlag = context?.let { UserProfileStorage.getProfileForUser(it, receiverId).countryFlag.ifBlank { "🇧🇩" } } ?: "🇧🇩"

    val senderSummary = UserConversationSummary(
      peerUserId = receiverId,
      peerName = receiverName.ifBlank { "User_$receiverId" },
      peerAvatarUri = receiverAvatar,
      peerFlag = receiverFlag,
      lastMessage = cleanText,
      timestamp = now,
      unreadCount = 0
    )
    inboxes.getOrPut(senderId) { mutableMapOf() }[receiverId] = senderSummary

    val prevUnread = inboxes[receiverId]?.get(senderId)?.unreadCount ?: 0
    val receiverSummary = UserConversationSummary(
      peerUserId = senderId,
      peerName = senderName.ifBlank { "User_$senderId" },
      peerAvatarUri = senderAvatar,
      peerFlag = senderFlag,
      lastMessage = cleanText,
      timestamp = now,
      unreadCount = prevUnread + 1
    )
    inboxes.getOrPut(receiverId) { mutableMapOf() }[senderId] = receiverSummary

    if (context != null) {
      persistConversation(context, convKey)
      persistInbox(context, senderId)
      persistInbox(context, receiverId)

      if (com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)) {
        val safeKey = com.example.firebase.FirebaseServiceBridge.sanitizeRtdbKey(convKey)
        val safeSender = com.example.firebase.FirebaseServiceBridge.sanitizeRtdbKey(senderId)
        val safeReceiver = com.example.firebase.FirebaseServiceBridge.sanitizeRtdbKey(receiverId)

        com.example.firebase.FirebaseServiceBridge.writeRtdbNode(
          context,
          "direct_chats/$safeKey/messages/$msgId",
          hashMapOf(
            "messageId" to msgId,
            "senderId" to senderId,
            "senderName" to senderName,
            "receiverId" to receiverId,
            "receiverName" to receiverName,
            "text" to cleanText,
            "timestamp" to now
          ),
          merge = false
        )
        com.example.firebase.FirebaseServiceBridge.writeRtdbNode(
          context,
          "user_inboxes/$safeSender/$safeReceiver",
          hashMapOf(
            "peerUserId" to receiverId,
            "peerName" to senderSummary.peerName,
            "peerAvatarUri" to (senderSummary.peerAvatarUri ?: ""),
            "peerFlag" to senderSummary.peerFlag,
            "lastMessage" to cleanText,
            "timestamp" to now,
            "unreadCount" to 0
          )
        )
        com.example.firebase.FirebaseServiceBridge.writeRtdbNode(
          context,
          "user_inboxes/$safeReceiver/$safeSender",
          hashMapOf(
            "peerUserId" to senderId,
            "peerName" to receiverSummary.peerName,
            "peerAvatarUri" to (receiverSummary.peerAvatarUri ?: ""),
            "peerFlag" to receiverSummary.peerFlag,
            "lastMessage" to cleanText,
            "timestamp" to now,
            "unreadCount" to receiverSummary.unreadCount
          )
        )
      }
    }

    notifyUpdated()
    onComplete?.invoke(true)
  }
}

data class RoomChatMessage(
  var messageId: String = "",
  var roomId: String = "",
  var senderUserId: String = "",
  var senderName: String = "",
  var senderAvatarUri: String? = null,
  var senderLevel: Int = 1,
  var senderVipLevel: Int = 0,
  var content: String = "",
  var timestamp: Long = System.currentTimeMillis()
)

data class PartySeatData(
  var seatNumber: Int = 1,
  var isOccupied: Boolean = false,
  var isLocked: Boolean = false,
  var userId: String? = null,
  var userName: String? = null,
  var userAvatarUri: String? = null,
  var userLevel: Int = 1,
  var userGender: String = "Male",
  var userCountry: String = "Bangladesh",
  var userCountryFlag: String = "🇧🇩",
  var userFrameId: String? = null,
  var userFrameUrl: String? = null,
  var isSpeaking: Boolean = false,
  var isMuted: Boolean = false
)

data class RoomMusicState(
  var title: String = "",
  var audioUrl: String = "",
  var isPlaying: Boolean = false,
  var position: Long = 0L,
  var updatedAt: Long = 0L,
  var startedBy: String = ""
)

data class PartyRoomData(
  var roomId: String = "",
  var roomTitle: String = "Party Board",
  var hostUid: String = "",
  var hostPID: String = "",
  var hostName: String = "",
  var hostAvatarUri: String? = null,
  var hostUserId: String = "",
  var coverUri: String? = null,
  var country: String = "Bangladesh",
  var countryCode: String = "BD",
  var flagEmoji: String = "🇧🇩",
  var isLocked: Boolean = false,
  var seatCount: Int = 8,
  var seats: Map<String, PartySeatData> = emptyMap(),
  var music: RoomMusicState? = null,
  var viewerCount: Int = 1,
  var coinPool: Long = 0L,
  var active: Boolean = true,
  var lastActivityTimestamp: Long = System.currentTimeMillis()
)

data class GiftEventData(
  var id: String = "",
  var eventId: String = "",
  var roomId: String = "",
  var senderUid: String = "",
  var senderUserId: String = "",
  var senderName: String = "",
  var senderAvatar: String? = null,
  var senderAvatarUri: String? = null,
  var receiverUserId: String? = null,
  var receiverName: String? = null,
  var giftId: String = "",
  var giftName: String = "",
  var giftEmoji: String = "",
  var coinCost: Long = 0L,
  var coinValue: Long = 0L,
  var timestamp: Long = System.currentTimeMillis()
)

data class AgencyItem(
  var agencyId: String = "",
  var agencyName: String = "",
  var ownerUid: String = "",
  var ownerPid: String = "",
  var ownerName: String = "",
  var logoUrl: String? = null,
  var country: String = "Bangladesh",
  var countryFlag: String = "🇧🇩",
  var status: String = "active",
  var level: String = "Lv.1",
  var hostCount: Int = 0,
  var notice: String = "Official verified broadcasting agency",
  var createdAt: Long = System.currentTimeMillis(),
  var updatedAt: Long = System.currentTimeMillis()
)

data class HostJoinRequest(
  var requestId: String = "",
  var userPid: String = "",
  var userUid: String = "",
  var userName: String = "",
  var userProfilePicture: String? = null,
  var userCountry: String = "Bangladesh",
  var agencyId: String = "",
  var agencyName: String = "",
  var agencyOwnerUid: String = "",
  var agencyOwnerPid: String = "",
  var status: String = "PENDING",
  var timestamp: Long = System.currentTimeMillis(),
  var reviewedAt: Long = 0L
)

data class HostDailyProgress(
  var dayNumber: Int = 1,
  var dateStamp: String = "",
  var eligibleSeconds: Long = 0L,
  var requiredSeconds: Long = 4980L,
  var isCompleted: Boolean = false,
  var rewardCoins: Long = 4000L,
  var isClaimed: Boolean = false,
  var claimedAt: Long = 0L
)

data class HostCycleProgress(
  var userPid: String = "",
  var userUid: String = "",
  var completedDays: Int = 0,
  var totalDaysRequired: Int = 10,
  var dailyRequiredSeconds: Long = 4980L,
  var dailyRewardCoins: Long = 4000L,
  var totalCycleRewardCoins: Long = 40000L,
  var pendingRewardCoins: Long = 0L,
  var claimedRewardCoins: Long = 0L,
  var isCycleCompleted: Boolean = false,
  var lastStreamingDateStamp: String = "",
  var updatedAt: Long = System.currentTimeMillis()
)

object LocalHostAgencyStorage {
  const val REQUIRED_DAILY_LIVE_SECONDS = 4980L
  const val DAILY_REWARD_COINS = 4000L

  private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  private val agencies = mutableListOf<AgencyItem>()
  private val requests = mutableMapOf<String, HostJoinRequest>()
  private val cycleMap = mutableMapOf<String, HostCycleProgress>()
  private val daysMap = mutableMapOf<String, MutableList<HostDailyProgress>>()

  fun getAgenciesForCountry(country: String): List<AgencyItem> {
    val trimmed = country.trim()
    return agencies.filter {
      it.country.trim().equals(trimmed, ignoreCase = true) &&
        it.status.trim().equals("active", ignoreCase = true)
    }
  }

  fun getHostProgress(userPid: String): Pair<HostCycleProgress, List<HostDailyProgress>> {
    val cycle = cycleMap.getOrPut(userPid) { HostCycleProgress(userPid = userPid, userUid = userPid) }
    val days = daysMap.getOrPut(userPid) {
      (1..10).map { HostDailyProgress(dayNumber = it) }.toMutableList()
    }
    return Pair(cycle, days.toList())
  }

  fun getHostRequest(requestId: String): HostJoinRequest? {
    return requests[requestId]
  }

  fun sendHostJoinRequest(
    context: Context,
    agencyId: String,
    onResult: (Boolean, String) -> Unit
  ) {
    val trimmedId = agencyId.trim()
    if (trimmedId.isBlank()) {
      onResult(false, "Please enter an Agency ID.")
      return
    }
    val userProfile = UserProfileStorage.getProfile(context)
    val userPid = userProfile.userId
    val agency = agencies.find { it.agencyId == trimmedId }
    val agencyName = agency?.agencyName ?: "Agency $trimmedId"
    val requestId = "req_${userPid}_${trimmedId}"
    val req = HostJoinRequest(
      requestId = requestId,
      userPid = userPid,
      userUid = userPid,
      userName = userProfile.username,
      userProfilePicture = userProfile.profileImageUri,
      userCountry = userProfile.country.ifBlank { "Bangladesh" },
      agencyId = trimmedId,
      agencyName = agencyName,
      status = "PENDING"
    )
    requests[requestId] = req
    UserProfileStorage.updateHostAndAgencyStatus(
      context = context,
      hostStatus = "pending",
      agencyStatus = "pending",
      agencyId = trimmedId,
      agencyName = agencyName,
      pendingRequestId = requestId,
      userId = userPid
    )
    onResult(true, "Request sent to $agencyName! Awaiting approval.")
  }

  fun recordEligibleLiveStreamingTime(
    context: Context,
    userPid: String,
    elapsedSeconds: Long
  ) {
    if (elapsedSeconds <= 0L) return
    val userProfile = UserProfileStorage.getProfile(context)
    if (!userProfile.hostStatus.equals("active", ignoreCase = true)) return

    val todayStamp = dateFormat.format(Date())
    val (cycle, currentDays) = getHostProgress(userPid)
    val mutableDays = currentDays.toMutableList()

    var targetIndex = (cycle.completedDays).coerceIn(0, 9)
    val existingTodayIdx = mutableDays.indexOfFirst { it.dateStamp == todayStamp }
    if (existingTodayIdx != -1) {
      targetIndex = existingTodayIdx
    }

    val targetDay = mutableDays[targetIndex]
    val newSeconds = targetDay.eligibleSeconds + elapsedSeconds
    val isNowCompleted = newSeconds >= REQUIRED_DAILY_LIVE_SECONDS
    var completedDays = cycle.completedDays
    var pendingCoins = cycle.pendingRewardCoins

    if (isNowCompleted && !targetDay.isCompleted) {
      completedDays = (completedDays + 1).coerceAtMost(10)
      pendingCoins += DAILY_REWARD_COINS
    }

    mutableDays[targetIndex] = targetDay.copy(
      dateStamp = todayStamp,
      eligibleSeconds = newSeconds,
      isCompleted = isNowCompleted || targetDay.isCompleted
    )
    daysMap[userPid] = mutableDays
    cycleMap[userPid] = cycle.copy(
      completedDays = completedDays,
      pendingRewardCoins = pendingCoins,
      isCycleCompleted = completedDays >= 10,
      lastStreamingDateStamp = todayStamp,
      updatedAt = System.currentTimeMillis()
    )
  }

  fun claimHostReward(
    context: Context,
    userPid: String,
    onResult: (Boolean, Long, String) -> Unit
  ) {
    val (cycle, currentDays) = getHostProgress(userPid)
    val pending = cycle.pendingRewardCoins
    if (pending <= 0L) {
      onResult(false, 0L, "No pending rewards available to claim.")
      return
    }
    val updatedDays = currentDays.map {
      if (it.isCompleted && !it.isClaimed) {
        it.copy(isClaimed = true, claimedAt = System.currentTimeMillis())
      } else {
        it
      }
    }.toMutableList()
    daysMap[userPid] = updatedDays
    cycleMap[userPid] = cycle.copy(
      pendingRewardCoins = 0L,
      claimedRewardCoins = cycle.claimedRewardCoins + pending,
      updatedAt = System.currentTimeMillis()
    )
    UserProfileStorage.addCoins(context, pending, userPid)
    onResult(true, pending, "Successfully claimed $pending Diamonds!")
  }
}

object LocalFeatureStorage {
  fun getFeedPosts(context: Context): List<FeedPost> {
    LocalFeedStorage.ensureLoaded(context)
    return LocalFeedStorage.posts.toList()
  }

  fun toggleLikePost(context: Context, postId: String, userId: String) {
    LocalFeedStorage.toggleLikePost(context, postId, userId)
  }

  fun recordEligibleLiveStreamingTime(context: Context, userPid: String, elapsedSeconds: Long) {
    LocalHostAgencyStorage.recordEligibleLiveStreamingTime(context, userPid, elapsedSeconds)
  }
}
