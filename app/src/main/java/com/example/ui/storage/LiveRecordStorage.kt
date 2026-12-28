package com.example.ui.storage

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Record of an individual completed live streaming session.
 */
data class LiveSessionRecord(
  val sessionId: String,
  val hostUserId: String,
  val startTimeMs: Long,
  val endTimeMs: Long,
  val durationSeconds: Long,
  val monthKey: String, // Format: "yyyy-MM" in Asia/Dhaka timezone
  val sessionType: String = "VIDEO" // "VIDEO" or "PARTY"
)

data class HostRewardSummary(
  val monthKey: String,
  val videoCompletedDays: Int = 0,
  val videoContinuousDays: Int = 0,
  val videoBrokenRewardCount: Int = 0,
  val videoDailyRewardBeans: Long = 0L,
  val partyDailyRewardBeans: Long = 0L,
  val totalRewardBeans: Long = 0L,
  val todayVideoSeconds: Long = 0L,
  val todayPartySeconds: Long = 0L,
  val todayVideoContinuousMaxSeconds: Long = 0L,
  val todayStatusLabel: String = "0m / 60m"
)

/**
 * Record of an individual gift received by a host.
 */
data class LiveGiftRecord(
  val giftEventId: String,
  val recipientUserId: String,
  val senderUserId: String,
  val giftId: String,
  val giftName: String,
  val quantity: Int,
  val coinCost: Long,
  val timestamp: Long,
  val monthKey: String // Format: "yyyy-MM" in Asia/Dhaka timezone
)

/**
 * Aggregated live streaming and gifts statistics for a specific month.
 */
data class MonthlyLiveStats(
  val monthKey: String,
  val totalSeconds: Long,
  val days: Long,
  val hours: Long,
  val minutes: Long,
  val formattedLiveTime: String,
  val totalGifts: Long,
  val rawGiftCoins: Long,
  val beansBalance: Long
)

enum class GifterRankFilter {
  TOP_1_3,
  TOP_4_10,
  TOP_11_20,
  ALL
}

data class AgencyLeaderboardEntry(
  val rank: Int,
  val agencyId: String,
  val agencyName: String,
  val ownerPid: String,
  val ownerName: String,
  val logoUrl: String?,
  val hostCount: Int,
  val totalPoints: Long
)

data class GifterLeaderboardEntry(
  val rank: Int,
  val userId: String,
  val userPid: String,
  val displayName: String,
  val avatarUri: String?,
  val avatarRes: Int,
  val totalGiftsSent: Long,
  val totalCoinCost: Long,
  val levelBadge: String = "Lv.10",
  val vipBadge: String = "VIP"
)

data class CpLeaderboardEntry(
  val rank: Int,
  val coupleId: String,
  val user1Id: String,
  val user1Name: String,
  val user1AvatarUri: String?,
  val user1AvatarRes: Int,
  val user2Id: String,
  val user2Name: String,
  val user2AvatarUri: String?,
  val user2AvatarRes: Int,
  val cpScore: Long,
  val cpLevel: Int,
  val daysTogether: Long
)

/**
 * Persistent storage and monthly calculation engine for Live Records and Beans.
 *
 * Rules:
 * 1. Automatic Live Time: Real duration of host's live sessions are tracked and accumulated.
 * 2. Real Gifts: Only actually received gifts are counted.
 * 3. 2x Beans Rule: Beans Balance = Total Gift Coins * 2L.
 * 4. Monthly Reset: Based on Asia/Dhaka (UTC+6) timezone. On the 1st of each month, the displayed
 *    monthly stats reset to 0, while all historical session and gift records are retained permanently.
 * 5. Deduplication: Sessions and gift events are keyed by unique IDs to prevent double counting.
 */
object LiveRecordStorage {
  private const val PREFS_NAME = "er_live_records_storage_v1"
  private const val KEY_SESSIONS_PREFIX = "sessions_list_"
  private const val KEY_GIFTS_PREFIX = "gifts_list_"
  private const val KEY_ACTIVE_SESSION_PREFIX = "active_session_"
  private const val KEY_GLOBAL_GIFTS_LEDGER = "global_gifts_ledger_v2"
  private const val KEY_HOST_REWARDS_PREFIX = "host_rewards_ledger_v1_"

  const val REQUIRED_DAILY_SECONDS = 3600L // 60 minutes
  const val VIDEO_REWARD_DIAMONDS = 4_000L
  const val VIDEO_REWARD_BEANS = 8_000L // 4,000 Diamonds at 2x Beans
  const val PARTY_REWARD_DIAMONDS = 1_000L
  const val PARTY_REWARD_BEANS = 2_000L // 1,000 Diamonds at 2x Beans

  val DHAKA_TIMEZONE: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

  private val _updateNotifier = MutableStateFlow(0L)
  val updateNotifier: StateFlow<Long> = _updateNotifier.asStateFlow()

  fun notifyUpdate() {
    _updateNotifier.value = System.currentTimeMillis()
  }

  private fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  /**
   * Generates the month key formatted as "yyyy-MM" in Asia/Dhaka timezone.
   */
  fun getMonthKey(timestampMs: Long = System.currentTimeMillis()): String {
    val sdf = SimpleDateFormat("yyyy-MM", Locale.US).apply {
      timeZone = DHAKA_TIMEZONE
    }
    return sdf.format(Date(timestampMs))
  }

  fun currentDhakaMonthKey(): String = getMonthKey(System.currentTimeMillis())

  fun getDhakaDayKey(timestampMs: Long = System.currentTimeMillis()): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
      timeZone = DHAKA_TIMEZONE
    }
    return sdf.format(Date(timestampMs))
  }

  /**
   * Starts tracking an active ongoing live session for the host.
   */
  fun startActiveLiveSession(
    context: Context,
    hostUserId: String,
    sessionId: String,
    startTimeMs: Long = System.currentTimeMillis(),
    sessionType: String = "VIDEO"
  ) {
    if (hostUserId.isBlank()) return
    val normalizedType = if (sessionType.equals("PARTY", ignoreCase = true)) "PARTY" else "VIDEO"
    val obj = JSONObject().apply {
      put("sessionId", sessionId)
      put("startTimeMs", startTimeMs)
      put("sessionType", normalizedType)
    }
    getPrefs(context).edit().putString(KEY_ACTIVE_SESSION_PREFIX + hostUserId, obj.toString()).apply()
    _updateNotifier.value = System.currentTimeMillis()
  }

  /**
   * Evaluates live progress during an ongoing session so 60-minute continuous / cumulative
   * rewards and party rewards trigger cleanly in real time.
   */
  fun syncActiveLiveProgress(
    context: Context,
    hostUserId: String,
    sessionId: String,
    startTimeMs: Long,
    nowMs: Long = System.currentTimeMillis(),
    sessionType: String = "VIDEO"
  ) {
    if (hostUserId.isBlank() || sessionId.isBlank()) return
    val elapsedSec = ((nowMs - startTimeMs) / 1000L).coerceAtLeast(0L)
    if (elapsedSec <= 0L) return
    val normalizedType = if (sessionType.equals("PARTY", ignoreCase = true)) "PARTY" else "VIDEO"
    val activeRecord = LiveSessionRecord(
      sessionId = sessionId,
      hostUserId = hostUserId,
      startTimeMs = startTimeMs,
      endTimeMs = nowMs,
      durationSeconds = elapsedSec,
      monthKey = getMonthKey(nowMs),
      sessionType = normalizedType
    )
    evaluateDailyHostRewards(context, hostUserId, nowMs, activeRecord)
    _updateNotifier.value = System.currentTimeMillis()
  }

  /**
   * Clears active ongoing live session.
   */
  fun clearActiveLiveSession(context: Context, hostUserId: String) {
    if (hostUserId.isBlank()) return
    getPrefs(context).edit().remove(KEY_ACTIVE_SESSION_PREFIX + hostUserId).apply()
    _updateNotifier.value = System.currentTimeMillis()
  }

  /**
   * Records a completed live streaming session.
   * Prevents duplicate recording using sessionId and evaluates Host daily earning rules.
   */
  fun recordLiveSession(
    context: Context,
    hostUserId: String,
    sessionId: String,
    startTimeMs: Long,
    endTimeMs: Long,
    sessionType: String = "VIDEO"
  ) {
    if (hostUserId.isBlank() || sessionId.isBlank()) return
    val durationSeconds = ((endTimeMs - startTimeMs) / 1000L).coerceAtLeast(0L)
    if (durationSeconds <= 0L) return

    val monthKey = getMonthKey(endTimeMs)
    val normalizedType = if (sessionType.equals("PARTY", ignoreCase = true)) "PARTY" else "VIDEO"
    val existingSessions = getAllSessions(context, hostUserId).toMutableList()

    // Deduplication check
    if (existingSessions.any { it.sessionId == sessionId }) {
      return
    }

    val newRecord = LiveSessionRecord(
      sessionId = sessionId,
      hostUserId = hostUserId,
      startTimeMs = startTimeMs,
      endTimeMs = endTimeMs,
      durationSeconds = durationSeconds,
      monthKey = monthKey,
      sessionType = normalizedType
    )
    existingSessions.add(newRecord)
    saveSessions(context, hostUserId, existingSessions)

    // Clear active session marker first, then evaluate daily reward rules
    clearActiveLiveSession(context, hostUserId)
    evaluateDailyHostRewards(context, hostUserId, endTimeMs, activeSessionRecord = null)
    _updateNotifier.value = System.currentTimeMillis()
  }

  /**
   * Records a gift received by the recipient (host).
   * Prevents duplicate counting using giftEventId.
   */
  fun recordGiftReceived(
    context: Context,
    recipientUserId: String,
    senderUserId: String,
    giftId: String,
    giftName: String,
    quantity: Int,
    coinCost: Long,
    timestamp: Long = System.currentTimeMillis(),
    customEventId: String? = null
  ) {
    if (recipientUserId.isBlank() || quantity <= 0 || coinCost < 0) return

    val eventId = customEventId ?: "gift_${recipientUserId}_${timestamp}_${giftId}_$quantity"
    val existingGifts = getAllGifts(context, recipientUserId).toMutableList()

    // Deduplication check
    if (existingGifts.any { it.giftEventId == eventId }) {
      return
    }

    val monthKey = getMonthKey(timestamp)
    val newRecord = LiveGiftRecord(
      giftEventId = eventId,
      recipientUserId = recipientUserId,
      senderUserId = senderUserId,
      giftId = giftId,
      giftName = giftName,
      quantity = quantity,
      coinCost = coinCost,
      timestamp = timestamp,
      monthKey = monthKey
    )
    existingGifts.add(newRecord)
    saveGifts(context, recipientUserId, existingGifts)

    // Also persist to global gift ledger for Top Gifter ranking
    val globalLedger = getGlobalGifts(context).toMutableList()
    if (globalLedger.none { it.giftEventId == eventId }) {
      globalLedger.add(newRecord)
      saveGlobalGifts(context, globalLedger)
    }

    // Authoritative live earnings: directly credit 2x Beans to UserProfileStorage for the recipient host
    val earnedBeans = coinCost * 2L
    UserProfileStorage.addBeans(context, earnedBeans, recipientUserId)

    // Mathematical Level Progression: Sending gifts increases user's Gifting EXP and advances level!
    UserProfileStorage.addGiftingExp(context, coinCost, senderUserId)

    _updateNotifier.value = System.currentTimeMillis()
  }

  /**
   * Retrieves all historical live sessions for the host.
   */
  fun getAllSessions(context: Context, hostUserId: String): List<LiveSessionRecord> {
    if (hostUserId.isBlank()) return emptyList()
    val jsonStr = getPrefs(context).getString(KEY_SESSIONS_PREFIX + hostUserId, null) ?: return emptyList()
    return try {
      val arr = JSONArray(jsonStr)
      val list = mutableListOf<LiveSessionRecord>()
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        list.add(
          LiveSessionRecord(
            sessionId = o.getString("sessionId"),
            hostUserId = o.getString("hostUserId"),
            startTimeMs = o.getLong("startTimeMs"),
            endTimeMs = o.getLong("endTimeMs"),
            durationSeconds = o.getLong("durationSeconds"),
            monthKey = o.optString("monthKey", getMonthKey(o.getLong("endTimeMs"))),
            sessionType = o.optString("sessionType", "VIDEO")
          )
        )
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }

  /**
   * Retrieves all historical gifts received by the host.
   */
  fun getAllGifts(context: Context, recipientUserId: String): List<LiveGiftRecord> {
    if (recipientUserId.isBlank()) return emptyList()
    val jsonStr = getPrefs(context).getString(KEY_GIFTS_PREFIX + recipientUserId, null) ?: return emptyList()
    return try {
      val arr = JSONArray(jsonStr)
      val list = mutableListOf<LiveGiftRecord>()
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        list.add(
          LiveGiftRecord(
            giftEventId = o.getString("giftEventId"),
            recipientUserId = o.getString("recipientUserId"),
            senderUserId = o.optString("senderUserId", ""),
            giftId = o.getString("giftId"),
            giftName = o.getString("giftName"),
            quantity = o.getInt("quantity"),
            coinCost = o.getLong("coinCost"),
            timestamp = o.getLong("timestamp"),
            monthKey = o.optString("monthKey", getMonthKey(o.getLong("timestamp")))
          )
        )
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }

  /**
   * Calculates monthly statistics for the current month in Asia/Dhaka timezone.
   * If a live session is currently ongoing, includes the active elapsed time in real time.
   */
  fun getMonthlyStats(
    context: Context,
    userId: String,
    targetMonthKey: String = getMonthKey()
  ): MonthlyLiveStats {
    if (userId.isBlank()) {
      return MonthlyLiveStats(
        monthKey = targetMonthKey,
        totalSeconds = 0L,
        days = 0L,
        hours = 0L,
        minutes = 0L,
        formattedLiveTime = "0d 0h 0m",
        totalGifts = 0L,
        rawGiftCoins = 0L,
        beansBalance = 0L
      )
    }

    // Filter sessions belonging to targetMonthKey
    val sessions = getAllSessions(context, userId).filter { it.monthKey == targetMonthKey }
    var totalSeconds = sessions.sumOf { it.durationSeconds }

    // If there is currently an active ongoing stream for this user in the same month, include live elapsed seconds
    val activeJson = getPrefs(context).getString(KEY_ACTIVE_SESSION_PREFIX + userId, null)
    if (activeJson != null) {
      try {
        val o = JSONObject(activeJson)
        val start = o.optLong("startTimeMs", 0L)
        if (start > 0L && getMonthKey(start) == targetMonthKey) {
          val activeElapsed = ((System.currentTimeMillis() - start) / 1000L).coerceAtLeast(0L)
          totalSeconds += activeElapsed
        }
      } catch (_: Exception) { }
    }

    val rewardSummary = getHostRewardSummary(context, userId, targetMonthKey)
    val days = maxOf(totalSeconds / 86400L, rewardSummary.videoCompletedDays.toLong())
    val hours = (totalSeconds % 86400L) / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val formattedLiveTime = "${days}d ${hours}h ${minutes}m"

    // Filter gifts received in targetMonthKey
    val gifts = getAllGifts(context, userId).filter { it.monthKey == targetMonthKey }
    val totalGifts = gifts.sumOf { it.quantity.toLong() }
    val rawGiftCoins = gifts.sumOf { it.coinCost }

    // Authoritative Beans Balance from shared UserProfileStorage
    val beansBalance = UserProfileStorage.getBeansBalance(context, userId)

    return MonthlyLiveStats(
      monthKey = targetMonthKey,
      totalSeconds = totalSeconds,
      days = days,
      hours = hours,
      minutes = minutes,
      formattedLiveTime = formattedLiveTime,
      totalGifts = totalGifts,
      rawGiftCoins = rawGiftCoins,
      beansBalance = beansBalance
    )
  }

  private fun evaluateDailyHostRewards(
    context: Context,
    hostUserId: String,
    evaluationTimeMs: Long,
    activeSessionRecord: LiveSessionRecord? = null
  ) {
    if (hostUserId.isBlank() || UserProfileStorage.isGuestUser(context, hostUserId)) return

    val dayKey = getDhakaDayKey(evaluationTimeMs)
    val monthKey = getMonthKey(evaluationTimeMs)

    val savedToday = getAllSessions(context, hostUserId)
      .filter { getDhakaDayKey(it.endTimeMs) == dayKey }
      .toMutableList()

    if (activeSessionRecord != null &&
      getDhakaDayKey(activeSessionRecord.endTimeMs) == dayKey &&
      savedToday.none { it.sessionId == activeSessionRecord.sessionId }
    ) {
      savedToday.add(activeSessionRecord)
    }

    val videoSessions = savedToday.filter { !it.sessionType.equals("PARTY", ignoreCase = true) }
    val partySessions = savedToday.filter { it.sessionType.equals("PARTY", ignoreCase = true) }

    val totalVideoSeconds = videoSessions.sumOf { it.durationSeconds }
    val maxContinuousVideoSeconds = videoSessions.maxOfOrNull { it.durationSeconds } ?: 0L
    val totalPartySeconds = partySessions.sumOf { it.durationSeconds }

    val ledger = loadHostRewardLedger(context, hostUserId).toMutableList()
    val idx = ledger.indexOfFirst { it.dayKey == dayKey }
    var entry = if (idx >= 0) ledger[idx] else DailyRewardLedgerEntry(dayKey = dayKey, monthKey = monthKey)

    var beansDelta = 0L
    var diamondsForAgency = 0L

    // Rule 1 & 2: Video Live 60-min Continuous vs Broken Cumulative
    if (maxContinuousVideoSeconds >= REQUIRED_DAILY_SECONDS) {
      if (!entry.dayAwarded) {
        entry = entry.copy(dayAwarded = true, brokenBonusOnly = false)
      }
      if (entry.videoBeansAwarded == 0L) {
        beansDelta += VIDEO_REWARD_BEANS
        diamondsForAgency += VIDEO_REWARD_DIAMONDS
        entry = entry.copy(videoBeansAwarded = VIDEO_REWARD_BEANS)
      }
    } else if (totalVideoSeconds >= REQUIRED_DAILY_SECONDS) {
      if (entry.videoBeansAwarded == 0L) {
        beansDelta += VIDEO_REWARD_BEANS
        diamondsForAgency += VIDEO_REWARD_DIAMONDS
        entry = entry.copy(videoBeansAwarded = VIDEO_REWARD_BEANS, brokenBonusOnly = true)
      }
    }

    // Rule 3: Voice / Party Room Open 60-min
    if (totalPartySeconds >= REQUIRED_DAILY_SECONDS && entry.partyBeansAwarded == 0L) {
      beansDelta += PARTY_REWARD_BEANS
      diamondsForAgency += PARTY_REWARD_DIAMONDS
      entry = entry.copy(partyBeansAwarded = PARTY_REWARD_BEANS)
    }

    if (idx >= 0) {
      ledger[idx] = entry
    } else if (entry.dayAwarded || entry.videoBeansAwarded > 0L || entry.partyBeansAwarded > 0L) {
      ledger.add(entry)
    }

    if (ledger.isNotEmpty()) {
      saveHostRewardLedger(context, hostUserId, ledger)
    }

    if (beansDelta > 0L) {
      UserProfileStorage.addBeans(context, beansDelta, hostUserId)
      val hostProfile = UserProfileStorage.getProfileForUser(context, hostUserId)
      val resolvedAgencyId = hostProfile.agencyId.ifBlank {
        SocialAgencyStorage.getAgencyHosts(context, hostUserId).firstOrNull()?.hostId.orEmpty()
      }
      if (resolvedAgencyId.isNotBlank()) {
        SocialAgencyStorage.addAgencyTargetProgress(
          context = context,
          agencyId = resolvedAgencyId,
          diamondsDelta = diamondsForAgency,
          beansDelta = beansDelta
        )
      }
    }
  }

  fun getHostRewardSummary(
    context: Context,
    userId: String,
    monthKey: String = getMonthKey()
  ): HostRewardSummary {
    if (userId.isBlank()) {
      return HostRewardSummary(monthKey = monthKey)
    }
    val ledger = loadHostRewardLedger(context, userId).filter { it.monthKey == monthKey }
    val todayKey = getDhakaDayKey()

    val savedToday = getAllSessions(context, userId)
      .filter { getDhakaDayKey(it.endTimeMs) == todayKey }
      .toMutableList()

    val activeJson = getPrefs(context).getString(KEY_ACTIVE_SESSION_PREFIX + userId, null)
    if (activeJson != null) {
      try {
        val o = JSONObject(activeJson)
        val activeId = o.optString("sessionId", "")
        val start = o.optLong("startTimeMs", 0L)
        val type = o.optString("sessionType", "VIDEO")
        val nowMs = System.currentTimeMillis()
        if (start > 0L && getDhakaDayKey(nowMs) == todayKey && savedToday.none { it.sessionId == activeId }) {
          val elapsed = ((nowMs - start) / 1000L).coerceAtLeast(0L)
          savedToday.add(
            LiveSessionRecord(
              sessionId = activeId,
              hostUserId = userId,
              startTimeMs = start,
              endTimeMs = nowMs,
              durationSeconds = elapsed,
              monthKey = monthKey,
              sessionType = type
            )
          )
        }
      } catch (_: Exception) { }
    }

    val todayVideoSeconds = savedToday
      .filter { !it.sessionType.equals("PARTY", ignoreCase = true) }
      .sumOf { it.durationSeconds }
    val todayContinuousMax = savedToday
      .filter { !it.sessionType.equals("PARTY", ignoreCase = true) }
      .maxOfOrNull { it.durationSeconds } ?: 0L
    val todayPartySeconds = savedToday
      .filter { it.sessionType.equals("PARTY", ignoreCase = true) }
      .sumOf { it.durationSeconds }

    val continuousDays = ledger.count { it.dayAwarded }
    val brokenRewardCount = ledger.count { !it.dayAwarded && it.videoBeansAwarded > 0L }
    val videoBeans = ledger.sumOf { it.videoBeansAwarded }
    val partyBeans = ledger.sumOf { it.partyBeansAwarded }

    val todayEntry = ledger.firstOrNull { it.dayKey == todayKey }
    val statusLabel = when {
      todayEntry?.dayAwarded == true -> "Continuous 60m Completed (+1 Day & 8,000 Beans)"
      todayEntry?.brokenBonusOnly == true -> "Broken 60m Bonus Paid (8,000 Beans • 0 Days)"
      todayPartySeconds >= REQUIRED_DAILY_SECONDS -> "Party Room 60m Completed (+2,000 Beans)"
      else -> "Today Video ${todayVideoSeconds / 60}m / 60m • Party ${todayPartySeconds / 60}m / 60m"
    }

    return HostRewardSummary(
      monthKey = monthKey,
      videoCompletedDays = continuousDays,
      videoContinuousDays = continuousDays,
      videoBrokenRewardCount = brokenRewardCount,
      videoDailyRewardBeans = videoBeans,
      partyDailyRewardBeans = partyBeans,
      totalRewardBeans = videoBeans + partyBeans,
      todayVideoSeconds = todayVideoSeconds,
      todayPartySeconds = todayPartySeconds,
      todayVideoContinuousMaxSeconds = todayContinuousMax,
      todayStatusLabel = statusLabel
    )
  }

  fun resetMonthlyHostRewards(
    context: Context,
    userId: String,
    monthKey: String = getMonthKey()
  ) {
    if (userId.isBlank()) return
    val remaining = loadHostRewardLedger(context, userId).filterNot { it.monthKey == monthKey }
    saveHostRewardLedger(context, userId, remaining)
    _updateNotifier.value = System.currentTimeMillis()
  }

  fun resetAllMonthlyHostRewardsForMonth(
    context: Context,
    monthKey: String = getMonthKey()
  ) {
    val prefs = getPrefs(context)
    val keys = prefs.all.keys.filter { it.startsWith(KEY_HOST_REWARDS_PREFIX) }
    keys.forEach { key ->
      val uid = key.removePrefix(KEY_HOST_REWARDS_PREFIX)
      resetMonthlyHostRewards(context, uid, monthKey)
    }
  }

  private data class DailyRewardLedgerEntry(
    val dayKey: String,
    val monthKey: String,
    val dayAwarded: Boolean = false,
    val videoBeansAwarded: Long = 0L,
    val partyBeansAwarded: Long = 0L,
    val brokenBonusOnly: Boolean = false
  )

  private fun loadHostRewardLedger(context: Context, userId: String): List<DailyRewardLedgerEntry> {
    val json = getPrefs(context).getString(KEY_HOST_REWARDS_PREFIX + userId, null) ?: return emptyList()
    return try {
      val arr = JSONArray(json)
      buildList {
        for (i in 0 until arr.length()) {
          val o = arr.getJSONObject(i)
          add(
            DailyRewardLedgerEntry(
              dayKey = o.optString("dayKey", ""),
              monthKey = o.optString("monthKey", ""),
              dayAwarded = o.optBoolean("dayAwarded", false),
              videoBeansAwarded = o.optLong("videoBeansAwarded", 0L),
              partyBeansAwarded = o.optLong("partyBeansAwarded", 0L),
              brokenBonusOnly = o.optBoolean("brokenBonusOnly", false)
            )
          )
        }
      }.filter { it.dayKey.isNotBlank() }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun saveHostRewardLedger(context: Context, userId: String, list: List<DailyRewardLedgerEntry>) {
    val arr = JSONArray()
    list.forEach { item ->
      arr.put(
        JSONObject().apply {
          put("dayKey", item.dayKey)
          put("monthKey", item.monthKey)
          put("dayAwarded", item.dayAwarded)
          put("videoBeansAwarded", item.videoBeansAwarded)
          put("partyBeansAwarded", item.partyBeansAwarded)
          put("brokenBonusOnly", item.brokenBonusOnly)
        }
      )
    }
    getPrefs(context).edit().putString(KEY_HOST_REWARDS_PREFIX + userId, arr.toString()).apply()
  }

  private fun saveSessions(context: Context, hostUserId: String, list: List<LiveSessionRecord>) {
    val arr = JSONArray()
    for (item in list) {
      val o = JSONObject().apply {
        put("sessionId", item.sessionId)
        put("hostUserId", item.hostUserId)
        put("startTimeMs", item.startTimeMs)
        put("endTimeMs", item.endTimeMs)
        put("durationSeconds", item.durationSeconds)
        put("monthKey", item.monthKey)
        put("sessionType", item.sessionType)
      }
      arr.put(o)
    }
    getPrefs(context).edit().putString(KEY_SESSIONS_PREFIX + hostUserId, arr.toString()).apply()
  }

  private fun saveGifts(context: Context, recipientUserId: String, list: List<LiveGiftRecord>) {
    val arr = JSONArray()
    for (item in list) {
      val o = JSONObject().apply {
        put("giftEventId", item.giftEventId)
        put("recipientUserId", item.recipientUserId)
        put("senderUserId", item.senderUserId)
        put("giftId", item.giftId)
        put("giftName", item.giftName)
        put("quantity", item.quantity)
        put("coinCost", item.coinCost)
        put("timestamp", item.timestamp)
        put("monthKey", item.monthKey)
      }
      arr.put(o)
    }
    getPrefs(context).edit().putString(KEY_GIFTS_PREFIX + recipientUserId, arr.toString()).apply()
  }

  fun getGlobalGifts(context: Context): List<LiveGiftRecord> {
    val jsonStr = getPrefs(context).getString(KEY_GLOBAL_GIFTS_LEDGER, null) ?: return emptyList()
    return try {
      val arr = JSONArray(jsonStr)
      val list = mutableListOf<LiveGiftRecord>()
      for (i in 0 until arr.length()) {
        val o = arr.getJSONObject(i)
        list.add(
          LiveGiftRecord(
            giftEventId = o.getString("giftEventId"),
            recipientUserId = o.getString("recipientUserId"),
            senderUserId = o.optString("senderUserId", ""),
            giftId = o.getString("giftId"),
            giftName = o.getString("giftName"),
            quantity = o.getInt("quantity"),
            coinCost = o.getLong("coinCost"),
            timestamp = o.getLong("timestamp"),
            monthKey = o.optString("monthKey", getMonthKey(o.getLong("timestamp")))
          )
        )
      }
      list
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun saveGlobalGifts(context: Context, list: List<LiveGiftRecord>) {
    val arr = JSONArray()
    for (item in list) {
      val o = JSONObject().apply {
        put("giftEventId", item.giftEventId)
        put("recipientUserId", item.recipientUserId)
        put("senderUserId", item.senderUserId)
        put("giftId", item.giftId)
        put("giftName", item.giftName)
        put("quantity", item.quantity)
        put("coinCost", item.coinCost)
        put("timestamp", item.timestamp)
        put("monthKey", item.monthKey)
      }
      arr.put(o)
    }
    getPrefs(context).edit().putString(KEY_GLOBAL_GIFTS_LEDGER, arr.toString()).apply()
  }

  /**
   * Real Top Gifters ranking calculation derived directly from actual recorded gifts.
   * Empty state is returned if no real gifters exist.
   */
  fun getTopGiftersRanking(
    context: Context,
    filter: GifterRankFilter = GifterRankFilter.ALL
  ): List<GifterLeaderboardEntry> {
    val allGifts = getGlobalGifts(context)
    if (allGifts.isEmpty()) return emptyList()

    val grouped = allGifts.filter { it.senderUserId.isNotBlank() }
      .groupBy { it.senderUserId }

    if (grouped.isEmpty()) return emptyList()

    val ranked = grouped.map { (senderId, giftList) ->
      val totalGifts = giftList.sumOf { it.quantity.toLong() }
      val totalCost = giftList.sumOf { it.coinCost }
      val profile = UserProfileStorage.getProfileForUser(context, senderId)
      Triple(senderId, profile, Pair(totalGifts, totalCost))
    }
      .sortedWith(
        compareByDescending<Triple<String, UserFullProfile, Pair<Long, Long>>> { it.third.second }
          .thenByDescending { it.third.first }
      )
      .mapIndexed { index, (senderId, profile, stats) ->
        GifterLeaderboardEntry(
          rank = index + 1,
          userId = senderId,
          userPid = if (profile.userId.isNotBlank()) profile.userId else senderId,
          displayName = if (profile.username.isNotBlank()) profile.username else "User $senderId",
          avatarUri = profile.profileImageUri,
          avatarRes = com.erlive.app.R.drawable.img_profile_max,
          totalGiftsSent = stats.first,
          totalCoinCost = stats.second,
          levelBadge = profile.levelBadge.ifBlank { "Lv.${profile.userLevel.coerceAtLeast(1)}" },
          vipBadge = profile.vipBadge.ifBlank { "VIP ${profile.vipLevel}" }
        )
      }

    return when (filter) {
      GifterRankFilter.TOP_1_3 -> ranked.filter { it.rank in 1..3 }
      GifterRankFilter.TOP_4_10 -> ranked.filter { it.rank in 4..10 }
      GifterRankFilter.TOP_11_20 -> ranked.filter { it.rank in 11..20 }
      GifterRankFilter.ALL -> ranked
    }
  }

  /**
   * Real Top Agencies ranking calculation derived from actual registered agencies.
   * Empty state is returned if no real agencies exist.
   */
  fun getTopAgenciesRanking(context: Context): List<AgencyLeaderboardEntry> {
    val allAgencies = SocialAgencyStorage.getAllLocalAgencies(context)
    if (allAgencies.isEmpty()) return emptyList()

    return allAgencies
      .map { agency ->
        val points = (agency.hostCount * 2500L).coerceAtLeast(0L)
        agency to points
      }
      .sortedByDescending { it.second }
      .mapIndexed { index, (agency, points) ->
        AgencyLeaderboardEntry(
          rank = index + 1,
          agencyId = agency.agencyId,
          agencyName = agency.agencyName,
          ownerPid = agency.ownerPid.ifBlank { agency.ownerUid },
          ownerName = agency.ownerName.ifBlank { "Agency Owner" },
          logoUrl = agency.logoUrl,
          hostCount = agency.hostCount,
          totalPoints = points
        )
      }
  }

  /**
   * Real Top CP ranking calculation derived from actual accepted CP connections.
   * Empty state is returned if no real CP couples exist.
   */
  fun getTopCpRanking(context: Context): List<CpLeaderboardEntry> {
    val acceptedInvites = CpConnectionStorage.getAllInvites(context)
      .filter { it.status == "ACCEPTED" }
    if (acceptedInvites.isEmpty()) return emptyList()

    return acceptedInvites
      .map { item ->
        val daysTogether = ((System.currentTimeMillis() - item.timestamp) / (1000L * 60 * 60 * 24)).coerceAtLeast(1L)
        val cpScore = item.diamondCost + (daysTogether * 500L)
        val cpLevel = (1 + (cpScore / 25000L)).toInt().coerceIn(1, 99)
        val profile1 = UserProfileStorage.getProfileForUser(context, item.senderUserId)
        val profile2 = UserProfileStorage.getProfileForUser(context, item.recipientUserId)
        CpLeaderboardEntry(
          rank = 0,
          coupleId = item.inviteId,
          user1Id = item.senderUserId,
          user1Name = if (profile1.username.isNotBlank()) profile1.username else item.senderName,
          user1AvatarUri = profile1.profileImageUri ?: item.senderAvatarUri,
          user1AvatarRes = item.senderAvatarRes,
          user2Id = item.recipientUserId,
          user2Name = if (profile2.username.isNotBlank()) profile2.username else item.recipientName,
          user2AvatarUri = profile2.profileImageUri ?: item.recipientAvatarUri,
          user2AvatarRes = item.recipientAvatarRes,
          cpScore = cpScore,
          cpLevel = cpLevel,
          daysTogether = daysTogether
        )
      }
      .sortedByDescending { it.cpScore }
      .mapIndexed { index, entry -> entry.copy(rank = index + 1) }
  }
}

