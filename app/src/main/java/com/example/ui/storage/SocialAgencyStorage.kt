package com.example.ui.storage

import android.content.Context
import android.content.SharedPreferences
import com.example.R
import org.json.JSONArray
import org.json.JSONObject

/**
 * Model representing a user in the social/party ecosystem.
 */
data class SocialUser(
  val id: String,
  val username: String,
  val avatarRes: Int,
  val avatarUri: String? = null,
  val country: String = "Bangladesh",
  val flag: String = "🇧🇩",
  val gender: String = "Female",
  val age: Int = 19,
  val level: String = "Lv.7",
  val vipStatus: String = "VIP 1",
  val isOnline: Boolean = true,
  val isHost: Boolean = false,
  val agencyId: String? = null
)

/**
 * Model representing an Agency Host.
 */
data class AgencyHost(
  val hostId: String,
  val name: String,
  val avatarRes: Int,
  val avatarUri: String? = null,
  val country: String = "Bangladesh",
  val flag: String = "🇧🇩",
  val isOnline: Boolean = true,
  val status: String = "Host",
  val joinDate: String = "2026-09"
)

/**
 * Model representing an Agency Host Request / Pending Invitation.
 */
data class HostRequestItem(
  val requestId: String,
  val userId: String,
  val username: String,
  val avatarRes: Int,
  val avatarUri: String? = null,
  val country: String = "Bangladesh",
  val flag: String = "🇧🇩",
  val message: String = "Wants to join your Agency"
)

/**
 * Model representing an Agency Invitation received in User's Inbox.
 */
data class AgencyInviteMessage(
  val inviteId: String,
  val agencyId: String,
  val agencyName: String,
  val ownerName: String,
  val targetUserId: String,
  val timestamp: String = "Just now",
  val status: String = "PENDING", // PENDING, ACCEPTED, REJECTED
  val ownerId: String = "",
  val ownerAvatarRes: Int = R.drawable.img_profile_max,
  val ownerAvatarUrl: String? = null,
  val agencyLogoUrl: String? = null,
  val requiredRole: String = "Host",
  val diamondCost: Long = 100_000L
)

data class LocalAgency(
  val agencyId: String = "",
  val agencyName: String = "",
  val ownerUid: String = "",
  val ownerPid: String = "",
  val ownerName: String = "",
  val country: String = "Bangladesh",
  val countryCode: String = "BD",
  val countryFlag: String = "🇧🇩",
  val logoUrl: String? = null,
  val hostCount: Int = 0,
  val parentOfficialPNumber: String = "",
  val monthlyTargetDiamonds: Long = 0L,
  val monthlyTargetBeans: Long = 0L,
  val commissionRate: Double = 0.18,
  val status: String = "ACTIVE"
)

data class LocalHostCycleProgress(
  val userPid: String = "",
  val completedDays: Int = 0,
  val pendingRewardCoins: Long = 0L
)

data class LocalHostDailyProgress(
  val dayNumber: Int = 1,
  val dateStamp: String = "",
  val eligibleSeconds: Long = 0L,
  val isCompleted: Boolean = false
)

data class LocalHostRequest(
  val requestId: String = "",
  val userPid: String = "",
  val userName: String = "",
  val userProfilePicture: String? = null,
  val userCountry: String = "Bangladesh",
  val agencyId: String = "",
  val agencyName: String = "",
  val status: String = "PENDING"
)

/**
 * Storage and manager for Follow/Followers, Multi-Account User Isolation, and Agency Host system.
 */
object SocialAgencyStorage {
  private const val PREFS_NAME = "priya_social_agency_prefs"
  private const val KEY_ACTIVE_USER_ID = "active_user_id"
  private const val KEY_FOLLOWING_PREFIX = "following_"
  private const val KEY_FOLLOWERS_PREFIX = "followers_"
  private const val KEY_VISITORS_PREFIX = "profile_visitors_"
  private const val KEY_BLOCKED_PREFIX = "blocked_"
  private const val KEY_HOSTS_PREFIX = "agency_hosts_"
  private const val KEY_REQUESTS_PREFIX = "agency_requests_"
  private const val KEY_INVITES = "agency_invites_json"

  data class ProfileVisitorRecord(
    val visitorId: String,
    val visitedAtMs: Long
  )

  // Real registered users are fetched dynamically from UserProfileStorage and Firestore
  val communityUsers: List<SocialUser> = emptyList()

  private val _followUpdateSignal = kotlinx.coroutines.flow.MutableStateFlow(0L)
  val followUpdateSignal: kotlinx.coroutines.flow.StateFlow<Long> = _followUpdateSignal

  @Volatile
  private var stopRtdbFollowObserver: (() -> Unit)? = null
  @Volatile
  private var stopRtdbFollowersObserver: (() -> Unit)? = null
  @Volatile
  private var stopRtdbNotificationsObserver: (() -> Unit)? = null
  @Volatile
  private var syncedFollowUserId: String? = null
  private val followStateTouchedUsers = java.util.Collections.synchronizedSet(mutableSetOf<String>())

  data class UserNotificationItem(
    val notificationId: String,
    val title: String,
    val message: String,
    val type: String,
    val senderId: String,
    val isRead: Boolean,
    val createdAtMs: Long
  )

  private val _userNotifications = kotlinx.coroutines.flow.MutableStateFlow<List<UserNotificationItem>>(emptyList())
  val userNotifications: kotlinx.coroutines.flow.StateFlow<List<UserNotificationItem>> = _userNotifications

  fun hasFollowStateChanges(userId: String): Boolean = followStateTouchedUsers.contains(userId.trim())

  private fun notifyFollowChanged() {
    _followUpdateSignal.value = _followUpdateSignal.value + 1L
  }

  private fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  // ---------------------------------------------------------------------------
  // ACTIVE USER & ACCOUNT SWITCHING (Data Isolation)
  // ---------------------------------------------------------------------------

  fun getActiveUserId(context: Context): String {
    return UserProfileStorage.getActiveUserId(context)
  }

  fun setActiveUserId(context: Context, userId: String) {
    getPrefs(context).edit().putString(KEY_ACTIVE_USER_ID, userId).apply()
  }

  // ---------------------------------------------------------------------------
  // FOLLOW / FOLLOWER SYSTEM
  // ---------------------------------------------------------------------------

  fun isFollowing(context: Context, followerId: String, targetUserId: String): Boolean {
    val prefs = getPrefs(context)
    val set = prefs.getStringSet(KEY_FOLLOWING_PREFIX + followerId, emptySet()) ?: emptySet()
    return set.contains(targetUserId)
  }

  fun followUser(context: Context, followerId: String, targetUserId: String): Boolean {
    if (followerId == targetUserId) return false
    val prefs = getPrefs(context)

    // Add target to follower's following list
    val following = prefs.getStringSet(KEY_FOLLOWING_PREFIX + followerId, emptySet())?.toMutableSet() ?: mutableSetOf()
    following.add(targetUserId)
    prefs.edit().putStringSet(KEY_FOLLOWING_PREFIX + followerId, following).apply()

    // Add follower to target's followers list
    val followers = prefs.getStringSet(KEY_FOLLOWERS_PREFIX + targetUserId, emptySet())?.toMutableSet() ?: mutableSetOf()
    followers.add(followerId)
    prefs.edit().putStringSet(KEY_FOLLOWERS_PREFIX + targetUserId, followers).apply()

    followStateTouchedUsers.add(followerId)
    followStateTouchedUsers.add(targetUserId)
    UserProfileStorage.updateFollowCounts(
      context = context,
      userId = followerId,
      followingCount = following.size,
      followersCount = getFollowersCount(context, followerId),
      friendsCount = following.count { isFollowing(context, it, followerId) }
    )
    UserProfileStorage.updateFollowCounts(
      context = context,
      userId = targetUserId,
      followingCount = getFollowingCount(context, targetUserId),
      followersCount = followers.size,
      friendsCount = getFollowingList(context, targetUserId).count { followers.contains(it) }
    )

    notifyFollowChanged()
    com.example.firebase.FirebaseServiceBridge.syncFollowRelationToRtdb(context, followerId, targetUserId, true)
    val actorName = UserProfileStorage.getProfileForUser(context, followerId).username.ifBlank { "Someone" }
    com.example.firebase.FirebaseServiceBridge.pushUserNotificationToRtdb(
      context = context,
      targetUserId = targetUserId,
      title = "New Follower",
      message = "$actorName started following you!",
      type = "FOLLOW",
      senderId = followerId
    )
    return true
  }

  fun unfollowUser(context: Context, followerId: String, targetUserId: String): Boolean {
    val prefs = getPrefs(context)

    // Remove target from follower's following list
    val following = prefs.getStringSet(KEY_FOLLOWING_PREFIX + followerId, emptySet())?.toMutableSet() ?: mutableSetOf()
    following.remove(targetUserId)
    prefs.edit().putStringSet(KEY_FOLLOWING_PREFIX + followerId, following).apply()

    // Remove follower from target's followers list
    val followers = prefs.getStringSet(KEY_FOLLOWERS_PREFIX + targetUserId, emptySet())?.toMutableSet() ?: mutableSetOf()
    followers.remove(followerId)
    prefs.edit().putStringSet(KEY_FOLLOWERS_PREFIX + targetUserId, followers).apply()

    followStateTouchedUsers.add(followerId)
    followStateTouchedUsers.add(targetUserId)
    UserProfileStorage.updateFollowCounts(
      context = context,
      userId = followerId,
      followingCount = following.size,
      followersCount = getFollowersCount(context, followerId),
      friendsCount = following.count { isFollowing(context, it, followerId) }
    )
    UserProfileStorage.updateFollowCounts(
      context = context,
      userId = targetUserId,
      followingCount = getFollowingCount(context, targetUserId),
      followersCount = followers.size,
      friendsCount = getFollowingList(context, targetUserId).count { followers.contains(it) }
    )

    notifyFollowChanged()
    com.example.firebase.FirebaseServiceBridge.syncFollowRelationToRtdb(context, followerId, targetUserId, false)
    return true
  }

  fun syncFollowStateFromRtdb(context: Context, userId: String) {
    if (userId.isBlank() || UserProfileStorage.isGuestUser(context, userId)) return
    if (syncedFollowUserId == userId && stopRtdbFollowObserver != null && stopRtdbFollowersObserver != null) return
    stopRtdbFollowObserver?.invoke()
    stopRtdbFollowersObserver?.invoke()
    stopRtdbNotificationsObserver?.invoke()
    syncedFollowUserId = userId
    val appCtx = context.applicationContext ?: context
    stopRtdbFollowObserver = com.example.firebase.FirebaseServiceBridge.observeFollowingInRtdb(
      appCtx,
      userId
    ) { remoteFollowing ->
      followStateTouchedUsers.add(userId)
      val prefs = getPrefs(appCtx)
      val existing = prefs.getStringSet(KEY_FOLLOWING_PREFIX + userId, emptySet()) ?: emptySet()
      if (existing != remoteFollowing) {
        prefs.edit().putStringSet(KEY_FOLLOWING_PREFIX + userId, remoteFollowing.toSet()).apply()
        notifyFollowChanged()
      }
      val followersSet = prefs.getStringSet(KEY_FOLLOWERS_PREFIX + userId, emptySet()) ?: emptySet()
      val friendsCount = remoteFollowing.count { followersSet.contains(it) }
      UserProfileStorage.updateFollowCounts(appCtx, userId, remoteFollowing.size, followersSet.size, friendsCount)
    }
    stopRtdbFollowersObserver = com.example.firebase.FirebaseServiceBridge.observeFollowersInRtdb(
      appCtx,
      userId
    ) { remoteFollowers ->
      followStateTouchedUsers.add(userId)
      val prefs = getPrefs(appCtx)
      val existing = prefs.getStringSet(KEY_FOLLOWERS_PREFIX + userId, emptySet()) ?: emptySet()
      if (existing != remoteFollowers) {
        prefs.edit().putStringSet(KEY_FOLLOWERS_PREFIX + userId, remoteFollowers.toSet()).apply()
        notifyFollowChanged()
      }
      val followingSet = prefs.getStringSet(KEY_FOLLOWING_PREFIX + userId, emptySet()) ?: emptySet()
      val friendsCount = followingSet.count { remoteFollowers.contains(it) }
      UserProfileStorage.updateFollowCounts(appCtx, userId, followingSet.size, remoteFollowers.size, friendsCount)
    }
    stopRtdbNotificationsObserver = com.example.firebase.FirebaseServiceBridge.observeUserNotificationsInRtdb(
      appCtx,
      userId
    ) { rows ->
      _userNotifications.value = rows.map { m ->
        UserNotificationItem(
          notificationId = m["notificationId"]?.toString().orEmpty(),
          title = m["title"]?.toString().orEmpty().ifBlank { "Notification" },
          message = m["message"]?.toString().orEmpty(),
          type = m["type"]?.toString().orEmpty().ifBlank { "GENERAL" },
          senderId = m["senderId"]?.toString().orEmpty(),
          isRead = m["isRead"] as? Boolean ?: false,
          createdAtMs = (m["createdAtMs"] as? Number)?.toLong() ?: 0L
        )
      }
    }
  }

  fun refreshTargetFollowCountsFromRtdb(context: Context, userId: String) {
    val uid = userId.trim()
    if (uid.isBlank() || UserProfileStorage.isGuestUser(context, uid)) return
    val appCtx = context.applicationContext ?: context
    com.example.firebase.FirebaseServiceBridge.fetchUserFollowCountsFromRtdb(appCtx, uid) { followingIds, followerIds ->
      followStateTouchedUsers.add(uid)
      val prefs = getPrefs(appCtx)
      val prevFollowing = prefs.getStringSet(KEY_FOLLOWING_PREFIX + uid, emptySet()) ?: emptySet()
      val prevFollowers = prefs.getStringSet(KEY_FOLLOWERS_PREFIX + uid, emptySet()) ?: emptySet()
      val editor = prefs.edit()
      var changed = false
      if (prevFollowing != followingIds) {
        editor.putStringSet(KEY_FOLLOWING_PREFIX + uid, followingIds)
        changed = true
      }
      if (prevFollowers != followerIds) {
        editor.putStringSet(KEY_FOLLOWERS_PREFIX + uid, followerIds)
        changed = true
      }
      if (changed) {
        editor.apply()
      }
      val friendsCount = followingIds.count { followerIds.contains(it) }
      UserProfileStorage.updateFollowCounts(appCtx, uid, followingIds.size, followerIds.size, friendsCount)
      notifyFollowChanged()
    }
  }

  fun getFollowingList(context: Context, userId: String): List<String> {
    val prefs = getPrefs(context)
    return (prefs.getStringSet(KEY_FOLLOWING_PREFIX + userId, emptySet()) ?: emptySet()).toList()
  }

  fun getFollowersList(context: Context, userId: String): List<String> {
    val prefs = getPrefs(context)
    return (prefs.getStringSet(KEY_FOLLOWERS_PREFIX + userId, emptySet()) ?: emptySet()).toList()
  }

  fun getFollowingCount(context: Context, userId: String): Int {
    return getFollowingList(context, userId).size
  }

  fun getFollowersCount(context: Context, userId: String): Int {
    return getFollowersList(context, userId).size
  }

  // ---------------------------------------------------------------------------
  // PROFILE VISITORS TRACKING (Newest first, deduplicated per visitor)
  // ---------------------------------------------------------------------------

  fun recordProfileVisit(context: Context, visitorId: String, targetUserId: String) {
    val vId = visitorId.trim()
    val tId = targetUserId.trim()
    if (vId.isBlank() || tId.isBlank() || vId == tId) return
    val prefs = getPrefs(context)
    val now = System.currentTimeMillis()
    val current = getVisitorsList(context, tId).toMutableList()
    current.removeAll { it.visitorId == vId }
    current.add(0, ProfileVisitorRecord(visitorId = vId, visitedAtMs = now))
    val trimmed = current.take(200)
    val arr = JSONArray()
    trimmed.forEach { rec ->
      arr.put(
        JSONObject().apply {
          put("visitorId", rec.visitorId)
          put("visitedAtMs", rec.visitedAtMs)
        }
      )
    }
    prefs.edit().putString(KEY_VISITORS_PREFIX + tId, arr.toString()).apply()
    followStateTouchedUsers.add(tId)
    notifyFollowChanged()
  }

  fun getVisitorsList(context: Context, targetUserId: String): List<ProfileVisitorRecord> {
    val tId = targetUserId.trim()
    if (tId.isBlank()) return emptyList()
    val raw = getPrefs(context).getString(KEY_VISITORS_PREFIX + tId, null) ?: return emptyList()
    return try {
      val arr = JSONArray(raw)
      val out = mutableListOf<ProfileVisitorRecord>()
      for (i in 0 until arr.length()) {
        val obj = arr.optJSONObject(i) ?: continue
        val vId = obj.optString("visitorId").trim()
        if (vId.isNotBlank()) {
          out.add(
            ProfileVisitorRecord(
              visitorId = vId,
              visitedAtMs = obj.optLong("visitedAtMs", 0L)
            )
          )
        }
      }
      out.sortedByDescending { it.visitedAtMs }
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun getVisitorsCount(context: Context, targetUserId: String): Int {
    return getVisitorsList(context, targetUserId).size
  }

  // ---------------------------------------------------------------------------
  // BLOCK SYSTEM
  // ---------------------------------------------------------------------------

  fun isBlocked(context: Context, blockerId: String, targetUserId: String): Boolean {
    val prefs = getPrefs(context)
    val set = prefs.getStringSet(KEY_BLOCKED_PREFIX + blockerId, emptySet()) ?: emptySet()
    return set.contains(targetUserId)
  }

  fun blockUser(context: Context, blockerId: String, targetUserId: String): Boolean {
    if (blockerId == targetUserId) return false
    val prefs = getPrefs(context)
    val blocked = prefs.getStringSet(KEY_BLOCKED_PREFIX + blockerId, emptySet())?.toMutableSet() ?: mutableSetOf()
    blocked.add(targetUserId)
    prefs.edit().putStringSet(KEY_BLOCKED_PREFIX + blockerId, blocked).apply()
    // Automatically unfollow when blocking
    unfollowUser(context, blockerId, targetUserId)
    return true
  }

  fun unblockUser(context: Context, blockerId: String, targetUserId: String): Boolean {
    val prefs = getPrefs(context)
    val blocked = prefs.getStringSet(KEY_BLOCKED_PREFIX + blockerId, emptySet())?.toMutableSet() ?: mutableSetOf()
    blocked.remove(targetUserId)
    prefs.edit().putStringSet(KEY_BLOCKED_PREFIX + blockerId, blocked).apply()
    return true
  }

  fun getBlockedList(context: Context, userId: String): List<String> {
    val prefs = getPrefs(context)
    return (prefs.getStringSet(KEY_BLOCKED_PREFIX + userId, emptySet()) ?: emptySet()).toList()
  }

  // ---------------------------------------------------------------------------
  // FRIEND & REPORT SYSTEM
  // ---------------------------------------------------------------------------

  private const val KEY_FRIENDS_PREFIX = "friends_"
  private const val KEY_REPORTED_PREFIX = "reported_"

  fun isFriend(context: Context, userId: String, targetUserId: String): Boolean {
    if (userId == targetUserId) return false
    val prefs = getPrefs(context)
    val explicitFriends = prefs.getStringSet(KEY_FRIENDS_PREFIX + userId, emptySet()) ?: emptySet()
    if (explicitFriends.contains(targetUserId)) return true
    return isFollowing(context, userId, targetUserId) && isFollowing(context, targetUserId, userId)
  }

  fun addFriend(context: Context, userId: String, targetUserId: String): Boolean {
    if (userId == targetUserId) return false
    val prefs = getPrefs(context)
    val userFriends = prefs.getStringSet(KEY_FRIENDS_PREFIX + userId, emptySet())?.toMutableSet() ?: mutableSetOf()
    userFriends.add(targetUserId)
    val targetFriends = prefs.getStringSet(KEY_FRIENDS_PREFIX + targetUserId, emptySet())?.toMutableSet() ?: mutableSetOf()
    targetFriends.add(userId)
    prefs.edit()
      .putStringSet(KEY_FRIENDS_PREFIX + userId, userFriends)
      .putStringSet(KEY_FRIENDS_PREFIX + targetUserId, targetFriends)
      .apply()
    if (!isFollowing(context, userId, targetUserId)) {
      followUser(context, userId, targetUserId)
    }
    return true
  }

  fun removeFriend(context: Context, userId: String, targetUserId: String): Boolean {
    val prefs = getPrefs(context)
    val userFriends = prefs.getStringSet(KEY_FRIENDS_PREFIX + userId, emptySet())?.toMutableSet() ?: mutableSetOf()
    userFriends.remove(targetUserId)
    val targetFriends = prefs.getStringSet(KEY_FRIENDS_PREFIX + targetUserId, emptySet())?.toMutableSet() ?: mutableSetOf()
    targetFriends.remove(userId)
    prefs.edit()
      .putStringSet(KEY_FRIENDS_PREFIX + userId, userFriends)
      .putStringSet(KEY_FRIENDS_PREFIX + targetUserId, targetFriends)
      .apply()
    return true
  }

  fun getFriendsList(context: Context, userId: String): List<String> {
    val prefs = getPrefs(context)
    val explicitFriends = prefs.getStringSet(KEY_FRIENDS_PREFIX + userId, emptySet()) ?: emptySet()
    val following = getFollowingList(context, userId)
    val followers = getFollowersList(context, userId)
    val mutuals = following.filter { followers.contains(it) }
    return (explicitFriends + mutuals).distinct()
  }

  fun getFriendsCount(context: Context, userId: String): Int {
    return getFriendsList(context, userId).size
  }

  fun isReported(context: Context, reporterId: String, targetUserId: String): Boolean {
    val prefs = getPrefs(context)
    val set = prefs.getStringSet(KEY_REPORTED_PREFIX + reporterId, emptySet()) ?: emptySet()
    return set.contains(targetUserId)
  }

  fun reportUser(context: Context, reporterId: String, targetUserId: String): Boolean {
    if (reporterId == targetUserId) return false
    val prefs = getPrefs(context)
    val reported = prefs.getStringSet(KEY_REPORTED_PREFIX + reporterId, emptySet())?.toMutableSet() ?: mutableSetOf()
    reported.add(targetUserId)
    prefs.edit().putStringSet(KEY_REPORTED_PREFIX + reporterId, reported).apply()
    return true
  }

  // ---------------------------------------------------------------------------
  // AGENCY & HOST MANAGEMENT
  // ---------------------------------------------------------------------------

  private fun validateDrawableRes(context: Context, resId: Int, defaultRes: Int = R.drawable.img_streamer_girl): Int {
    if (resId <= 0) return defaultRes
    return try {
      context.resources.getResourceName(resId)
      resId
    } catch (e: Exception) {
      defaultRes
    }
  }

  fun getAgencyHosts(context: Context, agencyOwnerId: String): List<AgencyHost> {
    val prefs = getPrefs(context)
    val rawJson = prefs.getString(KEY_HOSTS_PREFIX + agencyOwnerId, null)
    if (rawJson.isNullOrBlank()) {
      return emptyList()
    }
    return try {
      val array = JSONArray(rawJson)
      val list = mutableListOf<AgencyHost>()
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        list.add(
          AgencyHost(
            hostId = obj.getString("hostId"),
            name = obj.getString("name"),
            avatarRes = validateDrawableRes(context, obj.optInt("avatarRes", R.drawable.img_streamer_girl)),
            avatarUri = obj.optString("avatarUri").takeIf { it.isNotBlank() },
            country = obj.optString("country", "Bangladesh"),
            flag = obj.optString("flag", "🇧🇩"),
            isOnline = obj.optBoolean("isOnline", true),
            status = obj.optString("status", "Host"),
            joinDate = obj.optString("joinDate", "2026-09")
          )
        )
      }
      list
    } catch (e: Exception) {
      emptyList()
    }
  }

  fun saveAgencyHosts(context: Context, agencyOwnerId: String, hosts: List<AgencyHost>) {
    val array = JSONArray()
    for (host in hosts) {
      val obj = JSONObject().apply {
        put("hostId", host.hostId)
        put("name", host.name)
        put("avatarRes", host.avatarRes)
        put("avatarUri", host.avatarUri ?: "")
        put("country", host.country)
        put("flag", host.flag)
        put("isOnline", host.isOnline)
        put("status", host.status)
        put("joinDate", host.joinDate)
      }
      array.put(obj)
    }
    getPrefs(context).edit().putString(KEY_HOSTS_PREFIX + agencyOwnerId, array.toString()).apply()
  }

  fun getAgencyHostRequests(context: Context, agencyOwnerId: String): List<HostRequestItem> {
    val prefs = getPrefs(context)
    val rawJson = prefs.getString(KEY_REQUESTS_PREFIX + agencyOwnerId, null)
    if (rawJson.isNullOrBlank()) {
      return emptyList()
    }
    return try {
      val array = JSONArray(rawJson)
      val list = mutableListOf<HostRequestItem>()
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        list.add(
          HostRequestItem(
            requestId = obj.getString("requestId"),
            userId = obj.getString("userId"),
            username = obj.getString("username"),
            avatarRes = validateDrawableRes(context, obj.optInt("avatarRes", R.drawable.img_streamer_girl)),
            avatarUri = obj.optString("avatarUri").takeIf { it.isNotBlank() },
            country = obj.optString("country", "Bangladesh"),
            flag = obj.optString("flag", "🇧🇩"),
            message = obj.optString("message", "Wants to join Agency")
          )
        )
      }
      list
    } catch (e: Exception) {
      emptyList()
    }
  }

  fun saveAgencyHostRequests(context: Context, agencyOwnerId: String, requests: List<HostRequestItem>) {
    val array = JSONArray()
    for (req in requests) {
      val obj = JSONObject().apply {
        put("requestId", req.requestId)
        put("userId", req.userId)
        put("username", req.username)
        put("avatarRes", req.avatarRes)
        put("avatarUri", req.avatarUri ?: "")
        put("country", req.country)
        put("flag", req.flag)
        put("message", req.message)
      }
      array.put(obj)
    }
    getPrefs(context).edit().putString(KEY_REQUESTS_PREFIX + agencyOwnerId, array.toString()).apply()
  }

  fun acceptHostRequest(context: Context, agencyOwnerId: String, requestId: String): Boolean {
    val requests = getAgencyHostRequests(context, agencyOwnerId).toMutableList()
    val match = requests.find { it.requestId == requestId } ?: return false
    requests.remove(match)
    saveAgencyHostRequests(context, agencyOwnerId, requests)

    // Add to hosts list
    val currentHosts = getAgencyHosts(context, agencyOwnerId).toMutableList()
    if (currentHosts.none { it.hostId == match.userId }) {
      currentHosts.add(
        AgencyHost(
          hostId = match.userId,
          name = match.username,
          avatarRes = match.avatarRes,
          avatarUri = match.avatarUri,
          country = match.country,
          flag = match.flag,
          isOnline = true,
          status = "Host",
          joinDate = "2026-09"
        )
      )
      saveAgencyHosts(context, agencyOwnerId, currentHosts)
    }
    return true
  }

  fun rejectHostRequest(context: Context, agencyOwnerId: String, requestId: String): Boolean {
    val requests = getAgencyHostRequests(context, agencyOwnerId).toMutableList()
    val match = requests.find { it.requestId == requestId } ?: return false
    requests.remove(match)
    saveAgencyHostRequests(context, agencyOwnerId, requests)
    return true
  }

  // ---------------------------------------------------------------------------
  // AGENCY INVITATION MESSAGES (Inbox)
  // ---------------------------------------------------------------------------

  fun getPendingInvitesForUser(context: Context, targetUserId: String): List<AgencyInviteMessage> {
    val prefs = getPrefs(context)
    val rawJson = prefs.getString(KEY_INVITES, null) ?: return emptyList()
    return try {
      val array = JSONArray(rawJson)
      val list = mutableListOf<AgencyInviteMessage>()
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        if (obj.getString("targetUserId") == targetUserId && obj.getString("status") == "PENDING") {
          list.add(
            AgencyInviteMessage(
              inviteId = obj.getString("inviteId"),
              agencyId = obj.getString("agencyId"),
              agencyName = obj.getString("agencyName"),
              ownerName = obj.getString("ownerName"),
              targetUserId = obj.getString("targetUserId"),
              timestamp = obj.optString("timestamp", "Just now"),
              status = obj.optString("status", "PENDING"),
              ownerId = obj.optString("ownerId", ""),
              ownerAvatarRes = obj.optInt("ownerAvatarRes", R.drawable.img_profile_max),
              ownerAvatarUrl = obj.optString("ownerAvatarUrl").takeIf { it.isNotBlank() },
              agencyLogoUrl = obj.optString("agencyLogoUrl").takeIf { it.isNotBlank() },
              requiredRole = obj.optString("requiredRole", "Host"),
              diamondCost = obj.optLong("diamondCost", 100_000L)
            )
          )
        }
      }
      list
    } catch (e: Exception) {
      emptyList()
    }
  }

  fun getAgencyInvitationsForUser(context: Context, targetUserId: String): List<AgencyInviteMessage> {
    return getPendingInvitesForUser(context, targetUserId)
  }

  fun getInvitationById(context: Context, inviteId: String): AgencyInviteMessage? {
    val prefs = getPrefs(context)
    val rawJson = prefs.getString(KEY_INVITES, null) ?: return null
    return try {
      val array = JSONArray(rawJson)
      for (i in 0 until array.length()) {
        val obj = array.getJSONObject(i)
        if (obj.getString("inviteId") == inviteId) {
          return AgencyInviteMessage(
            inviteId = obj.getString("inviteId"),
            agencyId = obj.getString("agencyId"),
            agencyName = obj.getString("agencyName"),
            ownerName = obj.getString("ownerName"),
            targetUserId = obj.getString("targetUserId"),
            timestamp = obj.optString("timestamp", "Just now"),
            status = obj.optString("status", "PENDING"),
            ownerId = obj.optString("ownerId", ""),
            ownerAvatarRes = obj.optInt("ownerAvatarRes", R.drawable.img_profile_max),
            ownerAvatarUrl = obj.optString("ownerAvatarUrl").takeIf { it.isNotBlank() },
            agencyLogoUrl = obj.optString("agencyLogoUrl").takeIf { it.isNotBlank() },
            requiredRole = obj.optString("requiredRole", "Host"),
            diamondCost = obj.optLong("diamondCost", 100_000L)
          )
        }
      }
      null
    } catch (_: Exception) {
      null
    }
  }

  fun sendAgencyInvitation(
    context: Context,
    agencyId: String,
    agencyName: String,
    ownerName: String,
    targetUserId: String
  ): Boolean {
    return sendPaidAgencyInvitation(
      context = context,
      agencyId = agencyId,
      agencyName = agencyName,
      agencyLogoUrl = null,
      inviterUid = getActiveUserId(context),
      inviterName = ownerName,
      inviterAvatarUrl = null,
      inviterAvatarRes = R.drawable.img_profile_max,
      targetUserId = targetUserId,
      diamondCost = 100_000L
    )
  }

  fun sendPaidAgencyInvitation(
    context: Context,
    agencyId: String,
    agencyName: String,
    agencyLogoUrl: String?,
    inviterUid: String,
    inviterName: String,
    inviterAvatarUrl: String?,
    inviterAvatarRes: Int = R.drawable.img_profile_max,
    targetUserId: String,
    diamondCost: Long = 100_000L
  ): Boolean {
    val prefs = getPrefs(context)
    val rawJson = prefs.getString(KEY_INVITES, null)
    val array = if (rawJson.isNullOrBlank()) JSONArray() else JSONArray(rawJson)

    // Check if already invited and pending
    for (i in 0 until array.length()) {
      val obj = array.getJSONObject(i)
      if (obj.getString("agencyId") == agencyId &&
        obj.getString("targetUserId") == targetUserId &&
        obj.getString("status") == "PENDING"
      ) {
        return false // Already pending
      }
    }

    val newInvite = JSONObject().apply {
      put("inviteId", "inv_" + System.currentTimeMillis())
      put("agencyId", agencyId)
      put("agencyName", agencyName)
      put("agencyLogoUrl", agencyLogoUrl ?: "")
      put("ownerId", inviterUid)
      put("ownerName", inviterName)
      put("ownerAvatarUrl", inviterAvatarUrl ?: "")
      put("ownerAvatarRes", inviterAvatarRes)
      put("targetUserId", targetUserId)
      put("requiredRole", "Host")
      put("diamondCost", diamondCost)
      put("timestamp", "Just now")
      put("status", "PENDING")
    }
    array.put(newInvite)
    prefs.edit().putString(KEY_INVITES, array.toString()).apply()
    return true
  }

  fun respondToInvitation(
    context: Context,
    inviteId: String,
    accept: Boolean
  ): Boolean {
    val prefs = getPrefs(context)
    val rawJson = prefs.getString(KEY_INVITES, null) ?: return false
    val array = JSONArray(rawJson)
    var foundInvite: JSONObject? = null

    for (i in 0 until array.length()) {
      val obj = array.getJSONObject(i)
      if (obj.getString("inviteId") == inviteId) {
        obj.put("status", if (accept) "ACCEPTED" else "REJECTED")
        foundInvite = obj
        break
      }
    }
    prefs.edit().putString(KEY_INVITES, array.toString()).apply()

    if (accept && foundInvite != null) {
      val targetAgencyId = foundInvite.getString("agencyId")
      val targetAgencyName = foundInvite.optString("agencyName", "Official Agency")
      val targetAgencyLogo = foundInvite.optString("agencyLogoUrl", "").takeIf { it.isNotBlank() }
      val targetUserId = foundInvite.getString("targetUserId")

      // Find user details
      val user = searchUserExactId(context, targetUserId)
      val username = user?.username ?: "Host $targetUserId"
      val avatarRes = user?.avatarRes ?: R.drawable.img_streamer_girl

      val currentHosts = getAgencyHosts(context, targetAgencyId).toMutableList()
      if (currentHosts.none { it.hostId == targetUserId }) {
        currentHosts.add(
          AgencyHost(
            hostId = targetUserId,
            name = username,
            avatarRes = avatarRes,
            country = "Bangladesh",
            flag = "🇧🇩",
            isOnline = true,
            status = "Host",
            joinDate = "2026-10"
          )
        )
        saveAgencyHosts(context, targetAgencyId, currentHosts)
      }

      // Update recipient's persistent profile to show agency membership & Host role in real time!
      UserProfileStorage.updateAgency(
        context = context,
        isJoined = true,
        isOwner = false,
        name = targetAgencyName,
        logoUri = targetAgencyLogo,
        level = "Host Official",
        userId = targetUserId
      )
      UserProfileStorage.setAgencyId(context, targetAgencyId, targetUserId)
      UserProfileStorage.updateHostAndAgencyStatus(
        context = context,
        hostStatus = "active",
        agencyStatus = "active",
        agencyId = targetAgencyId,
        hostAgencyId = targetAgencyId,
        agencyName = targetAgencyName,
        userId = targetUserId
      )
    }
    return true
  }

  /**
   * Searches known users across the platform by exact ID or Name.
   */
  fun searchUser(query: String): SocialUser? {
    val clean = query.trim().lowercase()
    if (clean.isBlank()) return null
    return communityUsers.find {
      it.id.equals(clean, ignoreCase = true) || it.username.lowercase().contains(clean)
    }
  }

  /**
   * Searches known real users across the platform by exact JIM Live User ID.
   */
  fun searchUserExactId(context: Context, query: String): SocialUser? {
    val clean = query.trim()
    if (clean.isBlank()) return null

    // Trigger background Firestore fetch so subsequent lookups also have cloud data cached
    UserProfileStorage.fetchUserProfileFromFirestore(context, clean)

    val matchedProfile = UserProfileStorage.getSearchableUsers(context)
      .find { it.userId.equals(clean, ignoreCase = true) }
      ?: UserProfileStorage.getProfileForUser(context, clean).takeIf {
        it.username != "User_$clean" || it.authProvider.isNotBlank()
      }

    if (matchedProfile != null) {
      return SocialUser(
        id = matchedProfile.userId,
        username = matchedProfile.username,
        avatarRes = R.drawable.img_profile_max,
        avatarUri = matchedProfile.profileImageUri,
        country = matchedProfile.country,
        flag = matchedProfile.countryFlag,
        gender = matchedProfile.gender,
        age = matchedProfile.age,
        level = "Lv.${matchedProfile.userLevel}",
        vipStatus = matchedProfile.vipBadge.ifBlank { "VIP ${matchedProfile.vipLevel}" },
        isOnline = true,
        isHost = matchedProfile.hostStatus == "HOST" || matchedProfile.isAgencyJoined,
        agencyId = matchedProfile.agencyId
      )
    }

    return null
  }

  // ---------------------------------------------------------------------------
  // LOCAL AGENCY REGISTRY & HOST CYCLE PROGRESS HELPERS
  // ---------------------------------------------------------------------------

  const val REQUIRED_DAILY_LIVE_SECONDS = 4980L // 1h 23m
  private const val KEY_LOCAL_AGENCIES = "local_agencies_json"
  private const val KEY_HOST_REQUESTS_MAP = "local_host_requests_json"
  private const val KEY_HOST_CYCLE_PREFIX = "local_host_cycle_"
  private const val KEY_HOST_DAILY_PREFIX = "local_host_daily_"

  fun resolveCountryCode(country: String): String {
    return com.example.ui.components.resolveCountryItem(country).code
  }

  fun matchesCountryQuery(agency: LocalAgency, query: String): Boolean {
    val q = query.trim().lowercase()
    if (q.isBlank()) return true
    val agencyCode = agency.countryCode.ifBlank { resolveCountryCode(agency.country) }.lowercase()
    val queryCode = resolveCountryCode(query).lowercase()
    return agency.country.lowercase().contains(q) ||
      agencyCode == q ||
      agencyCode == queryCode ||
      agency.agencyId.lowercase().contains(q) ||
      agency.agencyName.lowercase().contains(q)
  }

  fun getAllLocalAgencies(context: Context): List<LocalAgency> {
    val raw = getPrefs(context).getString(KEY_LOCAL_AGENCIES, null) ?: return emptyList()
    return try {
      val arr = JSONArray(raw)
      val list = mutableListOf<LocalAgency>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        list.add(
          LocalAgency(
            agencyId = obj.optString("agencyId"),
            agencyName = obj.optString("agencyName"),
            ownerUid = obj.optString("ownerUid"),
            ownerPid = obj.optString("ownerPid"),
            ownerName = obj.optString("ownerName"),
            country = obj.optString("country", "Bangladesh"),
            countryCode = obj.optString("countryCode", "BD"),
            countryFlag = obj.optString("countryFlag", "🇧🇩"),
            logoUrl = obj.optString("logoUrl").takeIf { it.isNotBlank() },
            hostCount = obj.optInt("hostCount", 0),
            parentOfficialPNumber = com.example.admin.model.normalizePNumber(obj.optString("parentOfficialPNumber")),
            monthlyTargetDiamonds = obj.optLong("monthlyTargetDiamonds", 0L),
            monthlyTargetBeans = obj.optLong("monthlyTargetBeans", 0L),
            commissionRate = obj.optDouble("commissionRate", 0.18),
            status = obj.optString("status", "ACTIVE").ifBlank { "ACTIVE" }
          )
        )
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }

  fun getAgenciesForCountry(context: Context, country: String): List<LocalAgency> {
    val all = getAllLocalAgencies(context)
    if (country.isBlank()) return all
    return all.filter { matchesCountryQuery(it, country) }
  }

  fun getAgenciesForOfficialPNumber(context: Context, pNumber: String): List<LocalAgency> {
    val normalized = com.example.admin.model.normalizePNumber(pNumber)
    if (normalized.isBlank()) return emptyList()
    return getAllLocalAgencies(context).filter {
      com.example.admin.model.normalizePNumber(it.parentOfficialPNumber) == normalized
    }
  }

  private fun saveAllLocalAgencies(context: Context, list: List<LocalAgency>) {
    val arr = JSONArray()
    for (a in list) {
      arr.put(
        JSONObject().apply {
          put("agencyId", a.agencyId)
          put("agencyName", a.agencyName)
          put("ownerUid", a.ownerUid)
          put("ownerPid", a.ownerPid)
          put("ownerName", a.ownerName)
          put("country", a.country)
          put("countryCode", a.countryCode)
          put("countryFlag", a.countryFlag)
          put("logoUrl", a.logoUrl ?: "")
          put("hostCount", a.hostCount)
          put("parentOfficialPNumber", a.parentOfficialPNumber)
          put("monthlyTargetDiamonds", a.monthlyTargetDiamonds)
          put("monthlyTargetBeans", a.monthlyTargetBeans)
          put("commissionRate", a.commissionRate)
          put("status", a.status)
        }
      )
    }
    getPrefs(context).edit().putString(KEY_LOCAL_AGENCIES, arr.toString()).apply()
  }

  fun createOrUpdateAgency(
    context: Context,
    agencyId: String,
    agencyName: String,
    ownerUid: String,
    ownerPid: String,
    ownerName: String,
    country: String,
    countryFlag: String,
    logoUrl: String?,
    parentOfficialPNumber: String? = null,
    monthlyTargetDiamonds: Long? = null,
    monthlyTargetBeans: Long? = null,
    commissionRate: Double? = null,
    status: String? = null
  ) {
    val current = getAllLocalAgencies(context).toMutableList()
    val existing = current.firstOrNull { it.agencyId == agencyId }
    val hostCount = maxOf(
      getAgencyHosts(context, ownerPid).size,
      existing?.hostCount ?: 0
    )
    val resolvedLogo = when {
      !logoUrl.isNullOrBlank() && logoUrl.startsWith("content://") ->
        DynamicBannerStorage.copyUriToInternalStorage(context, logoUrl, "agency_logo_$agencyId")
      !logoUrl.isNullOrBlank() -> logoUrl
      else -> existing?.logoUrl
    }
    val resolvedParentP = parentOfficialPNumber?.let { com.example.admin.model.normalizePNumber(it) }
      ?: existing?.parentOfficialPNumber.orEmpty()
    val updated = LocalAgency(
      agencyId = agencyId,
      agencyName = agencyName,
      ownerUid = ownerUid,
      ownerPid = ownerPid,
      ownerName = ownerName,
      country = country,
      countryCode = resolveCountryCode(country),
      countryFlag = countryFlag,
      logoUrl = resolvedLogo,
      hostCount = hostCount,
      parentOfficialPNumber = resolvedParentP,
      monthlyTargetDiamonds = monthlyTargetDiamonds ?: (existing?.monthlyTargetDiamonds ?: 0L),
      monthlyTargetBeans = monthlyTargetBeans ?: (existing?.monthlyTargetBeans ?: 0L),
      commissionRate = commissionRate ?: (existing?.commissionRate ?: 0.18),
      status = status?.ifBlank { null } ?: (existing?.status ?: "ACTIVE")
    )
    val index = current.indexOfFirst { it.agencyId == agencyId }
    if (index >= 0) {
      current[index] = updated
    } else {
      current.add(updated)
    }
    saveAllLocalAgencies(context, current)
  }

  fun addAgencyTargetProgress(
    context: Context,
    agencyId: String,
    diamondsDelta: Long = 0L,
    beansDelta: Long = 0L
  ) {
    if (agencyId.isBlank() || (diamondsDelta == 0L && beansDelta == 0L)) return
    val current = getAllLocalAgencies(context).toMutableList()
    val idx = current.indexOfFirst { it.agencyId == agencyId || it.ownerUid == agencyId || it.ownerPid == agencyId }
    if (idx < 0) return
    val existing = current[idx]
    current[idx] = existing.copy(
      monthlyTargetDiamonds = (existing.monthlyTargetDiamonds + diamondsDelta).coerceAtLeast(0L),
      monthlyTargetBeans = (existing.monthlyTargetBeans + beansDelta).coerceAtLeast(0L)
    )
    saveAllLocalAgencies(context, current)
  }

  fun resetAgencyTarget(context: Context, agencyId: String): LocalAgency? {
    if (agencyId.isBlank()) return null
    val current = getAllLocalAgencies(context).toMutableList()
    val idx = current.indexOfFirst { it.agencyId == agencyId || it.ownerUid == agencyId }
    if (idx < 0) return null
    val updated = current[idx].copy(
      monthlyTargetDiamonds = 0L,
      monthlyTargetBeans = 0L
    )
    current[idx] = updated
    saveAllLocalAgencies(context, current)
    return updated
  }

  fun resetAllMonthlyAgencyTargets(context: Context, countryScope: String = "ALL"): Int {
    val cleanScope = countryScope.trim()
    val isAll = cleanScope.isBlank() || cleanScope.equals("ALL", ignoreCase = true)
    val current = getAllLocalAgencies(context).toMutableList()
    var resetCount = 0
    val next = current.map { agency ->
      if (isAll || matchesCountryQuery(agency, cleanScope)) {
        resetCount++
        agency.copy(monthlyTargetDiamonds = 0L, monthlyTargetBeans = 0L)
      } else {
        agency
      }
    }
    saveAllLocalAgencies(context, next)
    return resetCount
  }

  fun sendHostJoinRequest(
    context: Context,
    agencyId: String,
    onResult: (Boolean, String) -> Unit
  ) {
    val profile = UserProfileStorage.getProfile(context)
    val agency = getAllLocalAgencies(context).find { it.agencyId == agencyId }
    val agencyName = agency?.agencyName ?: "Agency $agencyId"
    val reqId = "req_${profile.userId}_$agencyId"
    val req = LocalHostRequest(
      requestId = reqId,
      userPid = profile.userId,
      userName = profile.username,
      userProfilePicture = profile.profileImageUri,
      userCountry = profile.country,
      agencyId = agencyId,
      agencyName = agencyName,
      status = "PENDING"
    )

    val prefs = getPrefs(context)
    val rawMap = prefs.getString(KEY_HOST_REQUESTS_MAP, "{}") ?: "{}"
    val mapObj = try { JSONObject(rawMap) } catch (_: Exception) { JSONObject() }
    mapObj.put(
      reqId,
      JSONObject().apply {
        put("requestId", req.requestId)
        put("userPid", req.userPid)
        put("userName", req.userName)
        put("userProfilePicture", req.userProfilePicture ?: "")
        put("userCountry", req.userCountry)
        put("agencyId", req.agencyId)
        put("agencyName", req.agencyName)
        put("status", req.status)
      }
    )
    prefs.edit().putString(KEY_HOST_REQUESTS_MAP, mapObj.toString()).apply()

    // Also add to agency owner's local host requests
    val ownerReqs = getAgencyHostRequests(context, agencyId).toMutableList()
    if (ownerReqs.none { it.userId == profile.userId }) {
      ownerReqs.add(
        HostRequestItem(
          requestId = reqId,
          userId = profile.userId,
          username = profile.username,
          avatarRes = R.drawable.img_streamer_girl,
          avatarUri = profile.profileImageUri,
          country = profile.country,
          flag = profile.countryFlag,
          message = "Wants to join your Agency"
        )
      )
      saveAgencyHostRequests(context, agencyId, ownerReqs)
    }

    UserProfileStorage.updateHostAndAgencyStatus(
      context = context,
      hostStatus = "pending",
      agencyStatus = "pending",
      agencyId = agencyId,
      hostAgencyId = agencyId,
      agencyName = agencyName,
      pendingRequestId = reqId,
      userId = profile.userId
    )
    onResult(true, "Request sent to $agencyName!")
  }

  fun getHostRequest(context: Context, requestId: String): LocalHostRequest? {
    if (requestId.isBlank()) return null
    val rawMap = getPrefs(context).getString(KEY_HOST_REQUESTS_MAP, "{}") ?: "{}"
    return try {
      val mapObj = JSONObject(rawMap)
      if (!mapObj.has(requestId)) return null
      val obj = mapObj.getJSONObject(requestId)
      LocalHostRequest(
        requestId = obj.optString("requestId", requestId),
        userPid = obj.optString("userPid"),
        userName = obj.optString("userName"),
        userProfilePicture = obj.optString("userProfilePicture").takeIf { it.isNotBlank() },
        userCountry = obj.optString("userCountry", "Bangladesh"),
        agencyId = obj.optString("agencyId"),
        agencyName = obj.optString("agencyName"),
        status = obj.optString("status", "PENDING")
      )
    } catch (_: Exception) {
      null
    }
  }

  fun getHostCycleProgress(context: Context, userPid: String): LocalHostCycleProgress {
    val raw = getPrefs(context).getString(KEY_HOST_CYCLE_PREFIX + userPid, null)
      ?: return LocalHostCycleProgress(userPid = userPid)
    return try {
      val obj = JSONObject(raw)
      LocalHostCycleProgress(
        userPid = userPid,
        completedDays = obj.optInt("completedDays", 0),
        pendingRewardCoins = obj.optLong("pendingRewardCoins", 0L)
      )
    } catch (_: Exception) {
      LocalHostCycleProgress(userPid = userPid)
    }
  }

  fun getHostDailyProgressList(context: Context, userPid: String): List<LocalHostDailyProgress> {
    val raw = getPrefs(context).getString(KEY_HOST_DAILY_PREFIX + userPid, null)
    if (raw.isNullOrBlank()) {
      return (1..10).map { day -> LocalHostDailyProgress(dayNumber = day) }
    }
    return try {
      val arr = JSONArray(raw)
      val list = mutableListOf<LocalHostDailyProgress>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        list.add(
          LocalHostDailyProgress(
            dayNumber = obj.optInt("dayNumber", i + 1),
            dateStamp = obj.optString("dateStamp"),
            eligibleSeconds = obj.optLong("eligibleSeconds", 0L),
            isCompleted = obj.optBoolean("isCompleted", false)
          )
        )
      }
      if (list.isEmpty()) (1..10).map { day -> LocalHostDailyProgress(dayNumber = day) } else list
    } catch (_: Exception) {
      (1..10).map { day -> LocalHostDailyProgress(dayNumber = day) }
    }
  }

  fun claimHostReward(
    context: Context,
    userPid: String,
    onResult: (Boolean, Long, String) -> Unit
  ) {
    val cycle = getHostCycleProgress(context, userPid)
    if (cycle.pendingRewardCoins <= 0L) {
      onResult(false, 0L, "No claimable rewards available yet.")
      return
    }
    val reward = cycle.pendingRewardCoins
    UserProfileStorage.addCoins(context, reward, userPid)
    val updatedObj = JSONObject().apply {
      put("completedDays", cycle.completedDays)
      put("pendingRewardCoins", 0L)
    }
    getPrefs(context).edit()
      .putString(KEY_HOST_CYCLE_PREFIX + userPid, updatedObj.toString())
      .apply()
    onResult(true, reward, "Claimed $reward Diamonds!")
  }
}
