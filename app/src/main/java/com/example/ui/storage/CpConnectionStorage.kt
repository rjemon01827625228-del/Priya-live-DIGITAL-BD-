package com.example.ui.storage

import android.content.Context
import android.content.SharedPreferences
import com.example.R
import org.json.JSONArray
import org.json.JSONObject

data class CpInviteItem(
  val inviteId: String,
  val senderUserId: String,
  val senderPid: String,
  val senderName: String,
  val senderAvatarUri: String?,
  val senderAvatarRes: Int = R.drawable.img_profile_max,
  val recipientUserId: String,
  val recipientPid: String,
  val recipientName: String,
  val recipientAvatarUri: String?,
  val recipientAvatarRes: Int = R.drawable.img_streamer_girl,
  val diamondCost: Long = 100_000L,
  val timestamp: Long = System.currentTimeMillis(),
  val status: String = "PENDING" // "PENDING", "ACCEPTED", "DECLINED"
)

object CpConnectionStorage {
  private const val PREFS_NAME = "priya_cp_connections_prefs"
  private const val KEY_CP_INVITES = "key_cp_invitations_json"

  private fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  @Synchronized
  fun getAllInvites(context: Context): List<CpInviteItem> {
    val prefs = getPrefs(context)
    val rawJson = prefs.getString(KEY_CP_INVITES, null) ?: return emptyList()
    return try {
      val arr = JSONArray(rawJson)
      val list = mutableListOf<CpInviteItem>()
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        list.add(
          CpInviteItem(
            inviteId = obj.getString("inviteId"),
            senderUserId = obj.getString("senderUserId"),
            senderPid = obj.optString("senderPid", obj.getString("senderUserId")),
            senderName = obj.optString("senderName", "User"),
            senderAvatarUri = if (obj.isNull("senderAvatarUri")) null else obj.optString("senderAvatarUri").takeIf { it.isNotBlank() },
            senderAvatarRes = obj.optInt("senderAvatarRes", R.drawable.img_profile_max),
            recipientUserId = obj.getString("recipientUserId"),
            recipientPid = obj.optString("recipientPid", obj.getString("recipientUserId")),
            recipientName = obj.optString("recipientName", "User"),
            recipientAvatarUri = if (obj.isNull("recipientAvatarUri")) null else obj.optString("recipientAvatarUri").takeIf { it.isNotBlank() },
            recipientAvatarRes = obj.optInt("recipientAvatarRes", R.drawable.img_streamer_girl),
            diamondCost = obj.optLong("diamondCost", 100_000L),
            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
            status = obj.optString("status", "PENDING")
          )
        )
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }

  @Synchronized
  fun getPendingInvitesForUser(context: Context, userId: String): List<CpInviteItem> {
    return getAllInvites(context).filter {
      (it.recipientUserId == userId || it.recipientPid == userId) && it.status == "PENDING"
    }
  }

  @Synchronized
  fun hasPendingInviteBetween(context: Context, userA: String, userB: String): Boolean {
    return getAllInvites(context).any {
      it.status == "PENDING" &&
        ((it.senderUserId == userA && it.recipientUserId == userB) ||
         (it.senderUserId == userB && it.recipientUserId == userA) ||
         (it.senderPid == userA && it.recipientPid == userB) ||
         (it.senderPid == userB && it.recipientPid == userA))
    }
  }

  @Synchronized
  fun sendCpInvite(
    context: Context,
    senderUserId: String,
    targetUserId: String
  ): Result<CpInviteItem> {
    if (senderUserId == targetUserId) {
      return Result.failure(IllegalArgumentException("You cannot propose CP to yourself."))
    }

    val senderProfile = UserProfileStorage.getProfileForUser(context, senderUserId)
    val targetProfile = UserProfileStorage.getProfileForUser(context, targetUserId)

    // 1. Check if sender already has CP
    if (senderProfile.isCpConnected) {
      return Result.failure(IllegalStateException("You are already in a CP connection. Disconnect first to propose."))
    }

    // 2. Check if target already has CP
    if (targetProfile.isCpConnected) {
      return Result.failure(IllegalStateException("${targetProfile.username} is already connected with a CP partner."))
    }

    // 3. Check for existing pending invite
    if (hasPendingInviteBetween(context, senderUserId, targetUserId)) {
      return Result.failure(IllegalStateException("A CP invitation is already pending with ${targetProfile.username}."))
    }

    // 4. Verify wallet balance
    val balance = UserProfileStorage.getDiamondBalance(context, senderUserId)
    val requiredDiamonds = 100_000L
    if (balance < requiredDiamonds) {
      return Result.failure(IllegalStateException("Insufficient Diamonds. You have $balance 💎, but 100,000 💎 is required."))
    }

    // 5. Deduct exactly 100,000 Diamonds through secure transaction
    val deducted = UserProfileStorage.deductDiamonds(context, requiredDiamonds, senderUserId)
    if (!deducted) {
      return Result.failure(IllegalStateException("Transaction failed. Diamonds could not be deducted."))
    }

    // 6. Create and persist invitation
    val invite = CpInviteItem(
      inviteId = "cp_inv_${System.currentTimeMillis()}_${senderUserId}",
      senderUserId = senderUserId,
      senderPid = senderProfile.userId,
      senderName = senderProfile.username,
      senderAvatarUri = senderProfile.profileImageUri,
      senderAvatarRes = R.drawable.img_profile_max,
      recipientUserId = targetUserId,
      recipientPid = targetProfile.userId,
      recipientName = targetProfile.username,
      recipientAvatarUri = targetProfile.profileImageUri,
      recipientAvatarRes = R.drawable.img_streamer_girl,
      diamondCost = requiredDiamonds,
      timestamp = System.currentTimeMillis(),
      status = "PENDING"
    )

    val currentList = getAllInvites(context).toMutableList()
    currentList.add(0, invite)
    saveInvites(context, currentList)

    return Result.success(invite)
  }

  @Synchronized
  fun respondToCpInvite(
    context: Context,
    inviteId: String,
    accept: Boolean
  ): Boolean {
    val currentList = getAllInvites(context).toMutableList()
    val index = currentList.indexOfFirst { it.inviteId == inviteId }
    if (index == -1) return false

    val invite = currentList[index]
    if (invite.status != "PENDING") return false

    if (accept) {
      // Connect both users atomically in UserProfileStorage
      UserProfileStorage.setCpConnection(
        context = context,
        isConnected = true,
        partnerId = invite.senderUserId,
        partnerName = invite.senderName,
        partnerAvatarUri = invite.senderAvatarUri,
        userId = invite.recipientUserId
      )

      UserProfileStorage.setCpConnection(
        context = context,
        isConnected = true,
        partnerId = invite.recipientUserId,
        partnerName = invite.recipientName,
        partnerAvatarUri = invite.recipientAvatarUri,
        userId = invite.senderUserId
      )

      currentList[index] = invite.copy(status = "ACCEPTED")
    } else {
      currentList[index] = invite.copy(status = "DECLINED")
    }

    saveInvites(context, currentList)
    return true
  }

  private fun saveInvites(context: Context, list: List<CpInviteItem>) {
    val arr = JSONArray()
    for (item in list) {
      val obj = JSONObject().apply {
        put("inviteId", item.inviteId)
        put("senderUserId", item.senderUserId)
        put("senderPid", item.senderPid)
        put("senderName", item.senderName)
        put("senderAvatarUri", item.senderAvatarUri ?: JSONObject.NULL)
        put("senderAvatarRes", item.senderAvatarRes)
        put("recipientUserId", item.recipientUserId)
        put("recipientPid", item.recipientPid)
        put("recipientName", item.recipientName)
        put("recipientAvatarUri", item.recipientAvatarUri ?: JSONObject.NULL)
        put("recipientAvatarRes", item.recipientAvatarRes)
        put("diamondCost", item.diamondCost)
        put("timestamp", item.timestamp)
        put("status", item.status)
      }
      arr.put(obj)
    }
    getPrefs(context).edit().putString(KEY_CP_INVITES, arr.toString()).apply()
  }
}
