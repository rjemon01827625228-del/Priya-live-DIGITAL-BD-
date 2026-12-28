package com.example.ui.storage

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.coroutines.resume

data class PlatformBadge(
  val id: String,
  val title: String,
  val iconEmoji: String = "",
  val level: String = "",
  val category: String = "",
  val description: String = "",
  val glowColorHex: String = "#FFD700",
  val drawableRes: Int? = null,
  val iconUrl: String? = null
)

data class UserFullProfile(
  val userId: String,
  val username: String,
  val gender: String, // "Male", "Female", "Other"
  val age: Int,
  val birthDate: String = "2006-01-01",
  val country: String,
  val countryFlag: String,
  val profileImageUri: String?,
  val backgroundImageUri: String?,
  val bio: String,
  val friendCount: String,
  val followCount: String,
  val followersCount: String,
  val visitorsCount: String,
  val vipBadge: String,
  val levelBadge: String,
  val authProvider: String = "GUEST", // GOOGLE, FACEBOOK, PHONE, GUEST
  val authId: String = "",
  // CP Space
  val isCpConnected: Boolean,
  val cpPartnerName: String?,
  val cpPartnerAvatarUri: String?,
  // Agency Space
  val isAgencyJoined: Boolean,
  val isAgencyOwner: Boolean,
  val hasAgencyPermission: Boolean = false,
  val agencyName: String?,
  val agencyLogoUri: String?,
  val agencyLevel: String,
  val hostStatus: String = "inactive", // "inactive", "pending", "active"
  val agencyStatus: String = "inactive", // "inactive", "pending", "active"
  val agencyId: String = "",
  val hostAgencyId: String = "",
  val pendingAgencyRequestId: String = "",
  // Assigned badges
  val assignedBadgeIds: List<String> = emptyList(),
  val coinBalance: Long = 640_000L,
  val diamondBalance: Long = 250_000L,
  val beansBalance: Long = 0L,
  val userLevel: Int = 1,
  val totalRecharge: Long = 0L,
  val vipLevel: Int = 0,
  val isVipEnabled: Boolean = true,
  val isVipHidden: Boolean = false,
  val isPanelAuthorized: Boolean = false,
  val equippedFrameId: String? = null,
  val displayUserId: String = userId,
  val isGoldenId: Boolean = false,
  val maxPartySeats: Int = 16
)

object UserProfileStorage {
  private const val PREFS_NAME = "cyber_user_profile_prefs"

  // Session keys
  private const val KEY_IS_LOGGED_IN = "pref_is_logged_in"
  private const val KEY_ACTIVE_USER_ID = "pref_active_user_id"
  private const val KEY_PERMANENT_USER_ID = "pref_permanent_user_id"
  private const val KEY_ACCOUNTS_MAP = "pref_accounts_index_json"
  private const val KEY_USER_BADGES_PREFIX = "pref_user_badges_"

  // Account specific key prefix helper
  private fun userPrefix(userId: String) = "user_${userId}_"

  private val LEGACY_DEMO_IDS = setOf(
    "9221471", "5487293", "7129481", "3819204", "9201482",
    "9221472", "9221473", "9221474", "9221475", "1000000"
  )
  private const val KEY_ACTIVE_GUEST_UID = "pref_active_guest_uid"
  const val ONE_DAY_GUEST_DURATION_MS = 24L * 60L * 60L * 1000L
  const val INITIAL_GUEST_DIAMONDS = 4_000L

  enum class TransferTargetType { GMAIL, PHONE }

  private val _userLevelFlow = MutableStateFlow(1)
  val userLevelFlow: StateFlow<Int> = _userLevelFlow.asStateFlow()

  private val _profileUpdateSignal = MutableStateFlow(0L)
  val profileUpdateSignal: StateFlow<Long> = _profileUpdateSignal.asStateFlow()

  fun notifyProfileUpdated() {
    _profileUpdateSignal.value = _profileUpdateSignal.value + 1L
  }

  fun isLegacyDemoId(id: String?): Boolean {
    return id.isNullOrBlank() || LEGACY_DEMO_IDS.contains(id.trim())
  }

  private fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  // All Available Platform Badges (Controlled by Admin Panel)
  val availablePlatformBadges = listOf(
    PlatformBadge(
      id = "b_manager",
      title = "Official Manager",
      iconEmoji = "👑",
      level = "Official",
      category = "Management",
      description = "Official Priya Live Community & Operations Manager badge.",
      glowColorHex = "#FFD700",
      drawableRes = com.erlive.app.R.drawable.badge_manager
    ),
    PlatformBadge(
      id = "b_vip",
      title = "VIP Prestige",
      iconEmoji = "⭐",
      level = "VIP 1",
      category = "Prestige",
      description = "Official VIP Club member with bullet chat priority and entrance effects."
    ),
    PlatformBadge(
      id = "b_host",
      title = "Top Talent Host",
      iconEmoji = "🎤",
      level = "Host Lv.1",
      category = "Official Host",
      description = "Certified official broadcaster on Priya Live platform."
    ),
    PlatformBadge(
      id = "b_pk",
      title = "PK Gladiator",
      iconEmoji = "⚔️",
      level = "Gold I",
      category = "Battle Master",
      description = "Recognized warrior in live head-to-head PK battles."
    ),
    PlatformBadge(
      id = "b_cp",
      title = "Love Bond",
      iconEmoji = "💖",
      level = "CP Lv.1",
      category = "Couple Space",
      description = "Couple Space badge honoring true companionship."
    ),
    PlatformBadge(
      id = "b_star",
      title = "Galaxy Star",
      iconEmoji = "🚀",
      level = "Star Lv.1",
      category = "Superstar",
      description = "Superstar community rising star award."
    ),
    PlatformBadge(
      id = "b_verified",
      title = "Official Verified",
      iconEmoji = "🛡️",
      level = "Official",
      category = "Staff & Management",
      description = "Verified platform identity badge issued by platform administration."
    )
  )

  init {
    // Initialized on demand
  }

  /**
   * Session Management
   */
  fun isUserLoggedIn(context: Context): Boolean {
    val prefs = getPrefs(context)
    return prefs.getBoolean(KEY_IS_LOGGED_IN, false)
  }

  fun isLoggedIn(context: Context): Boolean = isUserLoggedIn(context)

  fun setLoggedIn(context: Context, isLoggedIn: Boolean) {
    getPrefs(context).edit().putBoolean(KEY_IS_LOGGED_IN, isLoggedIn).apply()
  }

  fun logout(context: Context) {
    getPrefs(context).edit()
      .putBoolean(KEY_IS_LOGGED_IN, false)
      .apply()
    try {
      context.getSharedPreferences("priya_auth_oauth_state", Context.MODE_PRIVATE)
        .edit().remove("oauth_in_flight").remove("oauth_started_ms").apply()
    } catch (_: Throwable) {}
  }

  fun getOrGenerateUniqueId(context: Context): String = getActiveUserId(context)

  fun getActiveUserId(context: Context): String {
    val prefs = getPrefs(context)
    var activeId = prefs.getString(KEY_ACTIVE_USER_ID, null)
    if (activeId.isNullOrBlank() || isLegacyDemoId(activeId)) {
      val permanentId = prefs.getString(KEY_PERMANENT_USER_ID, null)
      activeId = if (!permanentId.isNullOrBlank() && !isLegacyDemoId(permanentId)) {
        permanentId
      } else {
        val generated = generateNewUniqueId(context)
        prefs.edit().putString(KEY_PERMANENT_USER_ID, generated).apply()
        generated
      }
      prefs.edit().putString(KEY_ACTIVE_USER_ID, activeId).apply()
    }
    return activeId
  }

  fun setActiveUserId(context: Context, userId: String) {
    getPrefs(context).edit()
      .putString(KEY_ACTIVE_USER_ID, userId)
      .putString(KEY_PERMANENT_USER_ID, userId)
      .putBoolean(KEY_IS_LOGGED_IN, true)
      .apply()
    notifyProfileUpdated()
  }

  fun getCoinBalance(context: Context, userId: String? = null): Long {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    return prefs.getLong(prefix + "coin_balance", 0L)
  }

  fun setCoinBalance(context: Context, balance: Long, userId: String? = null) {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    prefs.edit()
      .putLong(prefix + "coin_balance", balance)
      .apply()
    notifyProfileUpdated()
    LiveRecordStorage.notifyUpdate()
    syncProfileToFirestore(context, uid)
  }

  fun addCoins(context: Context, amount: Long, userId: String? = null): Long {
    val current = getCoinBalance(context, userId)
    val newTotal = (current + amount).coerceAtLeast(0L)
    setCoinBalance(context, newTotal, userId)
    return newTotal
  }

  fun getGiftingExp(context: Context, userId: String? = null): Long {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    return if (prefs.contains(prefix + "gifting_exp")) {
      val exp = prefs.getLong(prefix + "gifting_exp", 0L)
      // If exp was set to 200M from the removed test button, verify against real gifts
      if (exp >= 200_000_000L) {
        val realGifts = LiveRecordStorage.getGlobalGifts(context).filter { it.senderUserId == uid }
        val realTotal = realGifts.sumOf { it.coinCost }
        if (realTotal < 200_000_000L) {
          prefs.edit().putLong(prefix + "gifting_exp", realTotal)
            .putInt(prefix + "user_level", LevelSystem.calculateLevel(realTotal))
            .putString(prefix + "level_badge", "Lv.${LevelSystem.calculateLevel(realTotal)}")
            .apply()
          return realTotal
        }
      }
      exp
    } else if (prefs.contains(prefix + "user_level")) {
      val storedLevel = prefs.getInt(prefix + "user_level", 1)
      if (storedLevel >= 50) {
        val realGifts = LiveRecordStorage.getGlobalGifts(context).filter { it.senderUserId == uid }
        val realTotal = realGifts.sumOf { it.coinCost }
        if (realTotal < 200_000_000L) {
          prefs.edit().putLong(prefix + "gifting_exp", realTotal)
            .putInt(prefix + "user_level", LevelSystem.calculateLevel(realTotal))
            .putString(prefix + "level_badge", "Lv.${LevelSystem.calculateLevel(realTotal)}")
            .apply()
          return realTotal
        }
      }
      LevelSystem.requiredCoinsForLevel(storedLevel.coerceIn(1, 50))
    } else {
      0L // Brand new accounts strictly start at 0 EXP (Level 1)
    }
  }

  fun setGiftingExp(context: Context, exp: Long, userId: String? = null) {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val newLevel = LevelSystem.calculateLevel(exp)
    prefs.edit()
      .putLong(prefix + "gifting_exp", exp.coerceAtLeast(0L))
      .putInt(prefix + "user_level", newLevel)
      .putString(prefix + "level_badge", "Lv.$newLevel")
      .apply()
    _userLevelFlow.value = newLevel
    notifyProfileUpdated()
    syncProfileToFirestore(context, uid)
  }

  fun addGiftingExp(context: Context, expAmount: Long, userId: String? = null): Int {
    if (expAmount <= 0L) return getUserLevel(context, userId)
    val currentExp = getGiftingExp(context, userId)
    val newExp = currentExp + expAmount
    setGiftingExp(context, newExp, userId)
    return LevelSystem.calculateLevel(newExp)
  }

  fun getUserLevel(context: Context, userId: String? = null): Int {
    val uid = userId ?: getActiveUserId(context)
    val exp = getGiftingExp(context, uid)
    val level = LevelSystem.calculateLevel(exp)

    if (uid == getActiveUserId(context) && _userLevelFlow.value != level) {
      _userLevelFlow.value = level
    }
    return level
  }

  fun setUserLevel(context: Context, level: Int, userId: String? = null) {
    val uid = userId ?: getActiveUserId(context)
    val clamped = level.coerceIn(1, 50)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val reqExp = LevelSystem.requiredCoinsForLevel(clamped)
    prefs.edit()
      .putLong(prefix + "gifting_exp", reqExp)
      .putInt(prefix + "user_level", clamped)
      .putString(prefix + "level_badge", "Lv.$clamped")
      .apply()
    _userLevelFlow.value = clamped
    notifyProfileUpdated()
    syncProfileToFirestore(context, uid)
  }

  fun addProgressionPoints(context: Context, points: Long, userId: String? = null): Int {
    return addGiftingExp(context, points, userId)
  }

  // ---------------------------------------------------------------------------
  // DIAMOND BALANCE & AGENCY INVITATION DEDUCTION
  // ---------------------------------------------------------------------------

  fun getDiamondBalance(context: Context, userId: String? = null): Long {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    return prefs.getLong(prefix + "diamond_balance", 0L)
  }

  fun setDiamondBalance(context: Context, balance: Long, userId: String? = null) {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    prefs.edit().putLong(prefix + "diamond_balance", balance.coerceAtLeast(0L)).apply()
    notifyProfileUpdated()
    LiveRecordStorage.notifyUpdate()
    syncProfileToFirestore(context, uid)
  }

  fun deductDiamonds(context: Context, amount: Long, userId: String? = null): Boolean {
    val uid = userId ?: getActiveUserId(context)
    val current = getDiamondBalance(context, uid)
    if (current < amount) return false
    setDiamondBalance(context, current - amount, uid)
    return true
  }

  fun addDiamonds(context: Context, amount: Long, userId: String? = null): Long {
    val uid = userId ?: getActiveUserId(context)
    val current = getDiamondBalance(context, uid)
    val newTotal = (current + amount).coerceAtLeast(0L)
    setDiamondBalance(context, newTotal, uid)
    // NOTE: Per user explicit specification, diamond top-up/recharge does NOT increase level.
    // Level progression advances strictly when sending gifts!
    return newTotal
  }

  // ---------------------------------------------------------------------------
  // BEANS BALANCE & ATOMIC EXCHANGE TRANSACTION
  // ---------------------------------------------------------------------------

  data class ExchangeResult(
    val isSuccess: Boolean,
    val newDiamondBalance: Long,
    val newBeansBalance: Long,
    val message: String
  )

  fun getBeansBalance(context: Context, userId: String? = null): Long {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)

    // Authoritative balance reconciliation:
    // Sync all live earnings recorded in LiveRecordStorage into user's beans_balance without duplicating
    val allGifts = LiveRecordStorage.getAllGifts(context, uid)
    var allLiveEarnedBeans = 0L
    for (gift in allGifts) {
      allLiveEarnedBeans += gift.coinCost * 2L
    }
    val lastProcessedLiveBeans = prefs.getLong(prefix + "live_beans_processed", 0L)
    if (allLiveEarnedBeans > lastProcessedLiveBeans) {
      val delta = allLiveEarnedBeans - lastProcessedLiveBeans
      val currentStored = if (prefs.contains(prefix + "beans_balance")) {
        prefs.getLong(prefix + "beans_balance", 0L)
      } else {
        0L
      }
      val newTotal = (currentStored + delta).coerceAtLeast(0L)
      prefs.edit()
        .putLong(prefix + "beans_balance", newTotal)
        .putLong(prefix + "live_beans_processed", allLiveEarnedBeans)
        .apply()
      return newTotal
    }

    return prefs.getLong(prefix + "beans_balance", 0L)
  }

  fun setBeansBalance(context: Context, balance: Long, userId: String? = null) {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val cleanBalance = balance.coerceAtLeast(0L)
    prefs.edit().putLong(prefix + "beans_balance", cleanBalance).apply()
    LiveRecordStorage.notifyUpdate()
    syncProfileToFirestore(context, uid)
  }

  fun deductBeans(context: Context, amount: Long, userId: String? = null): Boolean {
    val uid = userId ?: getActiveUserId(context)
    val current = getBeansBalance(context, uid)
    if (current < amount) return false
    setBeansBalance(context, current - amount, uid)
    return true
  }

  fun addBeans(context: Context, amount: Long, userId: String? = null): Long {
    val uid = userId ?: getActiveUserId(context)
    val current = getBeansBalance(context, uid)
    val newTotal = (current + amount).coerceAtLeast(0L)
    setBeansBalance(context, newTotal, uid)
    return newTotal
  }

  /**
   * Performs an atomic Beans to Diamonds exchange transaction.
   */
  @Synchronized
  fun exchangeBeansToDiamonds(
    context: Context,
    beansRequired: Long,
    diamondsEarned: Long,
    bonusDiamonds: Long,
    userId: String? = null,
    transactionId: String? = null
  ): ExchangeResult {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)

    val txKey = "tx_exchange_${transactionId ?: System.currentTimeMillis()}"
    if (prefs.getBoolean(txKey, false)) {
      return ExchangeResult(
        isSuccess = false,
        newDiamondBalance = getDiamondBalance(context, uid),
        newBeansBalance = getBeansBalance(context, uid),
        message = "This transaction was already processed."
      )
    }

    val currentBeans = getBeansBalance(context, uid)
    if (currentBeans < beansRequired) {
      return ExchangeResult(
        isSuccess = false,
        newDiamondBalance = getDiamondBalance(context, uid),
        newBeansBalance = currentBeans,
        message = "Insufficient Beans! You need $beansRequired Beans to complete this exchange."
      )
    }

    val totalDiamondsToAdd = diamondsEarned + bonusDiamonds
    val updatedBeans = (currentBeans - beansRequired).coerceAtLeast(0L)
    val currentDiamonds = getDiamondBalance(context, uid)
    val updatedDiamonds = (currentDiamonds + totalDiamondsToAdd).coerceAtLeast(0L)

    val editor = prefs.edit()
      .putLong(prefix + "beans_balance", updatedBeans)
      .putLong(prefix + "diamond_balance", updatedDiamonds)
      .putBoolean(txKey, true)
    editor.apply()
    notifyProfileUpdated()
    LiveRecordStorage.notifyUpdate()
    syncProfileToFirestore(context, uid)
    if (com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)) {
      val reqId = "EXCH_${uid}_${System.currentTimeMillis()}"
      kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        com.example.firebase.FirebaseCloudFunctionsClient.exchangeBeansToDiamonds(
          context = context.applicationContext ?: context,
          requestId = reqId,
          userId = uid,
          beansRequired = beansRequired,
          diamondsEarned = diamondsEarned,
          bonusDiamonds = bonusDiamonds
        )
      }
    }

    return ExchangeResult(
      isSuccess = true,
      newDiamondBalance = updatedDiamonds,
      newBeansBalance = updatedBeans,
      message = "Exchange Successful! +$totalDiamondsToAdd Diamonds added."
    )
  }

  fun setAgencyId(context: Context, agencyId: String, userId: String? = null) {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    prefs.edit()
      .putString(prefix + "agency_id", agencyId)
      .putString(prefix + "host_agency_id", agencyId)
      .apply()
    syncProfileToFirestore(context, uid)
  }

  // ---------------------------------------------------------------------------
  // VIP RECHARGE AUTO-UNLOCK SYSTEM (Backend Lifetime Recharge & Auto Unlock)
  // ---------------------------------------------------------------------------

  fun getTotalRecharge(context: Context, userId: String? = null): Long {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    return if (prefs.contains(prefix + "total_recharge")) {
      prefs.getLong(prefix + "total_recharge", 0L)
    } else {
      0L
    }
  }

  fun getVipLevel(context: Context, userId: String? = null): Int {
    val totalRecharge = getTotalRecharge(context, userId)
    return VipSystem.calculateVIPLevel(totalRecharge)
  }

  fun getVipBadge(context: Context, userId: String? = null): String {
    val lvl = getVipLevel(context, userId)
    return if (lvl > 0) "VIP $lvl" else "None"
  }

  /**
   * Records a verified recharge from the backend/payment gateway.
   * Updates totalRecharge, adds coins, and automatically recalculates and activates VIP.
   */
  fun recordVerifiedRecharge(
    context: Context,
    rechargeAmount: Long,
    userId: String? = null,
    creditCoins: Boolean = true
  ): VerifiedRechargeResult {
    val uid = resolveUidByAnyId(context, userId ?: getActiveUserId(context)).ifBlank {
      userId ?: getActiveUserId(context)
    }
    if (rechargeAmount <= 0) {
      val currentRecharge = getTotalRecharge(context, uid)
      val currentVip = VipSystem.calculateVIPLevel(currentRecharge)
      return VerifiedRechargeResult(0L, currentRecharge, currentVip, currentVip, false)
    }

    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val currentRecharge = getTotalRecharge(context, uid)
    val previousVip = VipSystem.calculateVIPLevel(currentRecharge)

    val newTotalRecharge = currentRecharge + rechargeAmount
    val newVip = VipSystem.calculateVIPLevel(newTotalRecharge)

    val editor = prefs.edit()
      .putLong(prefix + "total_recharge", newTotalRecharge)
      .putInt(prefix + "vip_level", newVip)
      .putString(prefix + "vip_badge", if (newVip > 0) "VIP $newVip" else "None")
    if (newVip > previousVip && !prefs.contains(prefix + "vip_enabled")) {
      editor.putBoolean(prefix + "vip_enabled", true)
    }
    editor.apply()

    // Add coins to user's balance when called from direct Store/TopUp recharge (skip when already credited by Seller/Owner)
    if (creditCoins) {
      val coinsToAdd = if (rechargeAmount >= 2000L) rechargeAmount else maxOf(rechargeAmount * 20L, 2000L)
      addCoins(context, coinsToAdd, uid)
    }

    // Automatically activate and unlock VIP benefits & frames for all tiers up to newVip
    if (newVip > 0) {
      ensureVipAssetsUnlocked(context, newVip, uid)
    }
    notifyProfileUpdated()
    LiveRecordStorage.notifyUpdate()
    syncProfileToFirestore(context, uid)

    return VerifiedRechargeResult(
      amountAdded = rechargeAmount,
      newTotalRecharge = newTotalRecharge,
      previousVip = previousVip,
      currentVip = newVip,
      didLevelUpVip = newVip > previousVip
    )
  }

  /**
   * Ensures only the user's current unlocked SVIP tier frame is held in storage and removes
   * any older/lower SVIP frames from both equipped profile slot and inventory storage.
   */
  fun ensureVipAssetsUnlocked(context: Context, vipLevel: Int, userId: String) {
    StoreCenterStorage.reconcileSvipFrameTier(context, vipLevel, userId)
  }

  /**
   * Generates sequential collision-free RID starting cleanly from 100 (100, 101, 102, ...).
   */
  fun generateNewUniqueId(context: Context): String {
    val prefs = getPrefs(context)
    var counter = prefs.getLong("pref_next_serial_rid_counter", 100L)
    if (counter < 100L) counter = 100L
    while (prefs.contains(userPrefix(counter.toString()) + "username") ||
           prefs.contains(userPrefix(counter.toString()) + "auth_id") ||
           LEGACY_DEMO_IDS.contains(counter.toString())) {
      counter++
    }
    val assignedId = counter.toString()
    prefs.edit().putLong("pref_next_serial_rid_counter", counter + 1L).apply()
    return assignedId
  }

  /**
   * Atomically allocates the next sequential serial RID (100, 101, 102...) via Firebase RTDB (`counters/user_serial`)
   * first, then Firestore `counters/user_serial` fallback, then local sequential counter if offline.
   */
  suspend fun allocateNextSerialIdFromFirebase(context: Context, uniquenessSeed: String = ""): String {
    val isRobolectric = android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
    if (!isRobolectric) {
      val rtdbSerial = try {
        com.example.firebase.FirebaseServiceBridge.allocateNextSerialIdInRtdb(context)
      } catch (e: Throwable) {
        Log.w("UserProfileStorage", "RTDB serial counter fallback: ${e.message}")
        null
      }
      if (rtdbSerial != null && rtdbSerial >= 100L) {
        getPrefs(context).edit().putLong("pref_next_serial_rid_counter", rtdbSerial + 1L).apply()
        return rtdbSerial.toString()
      }
    }

    fun offlineFallbackId(): String {
      if (isRobolectric) {
        return generateNewUniqueId(context)
      }
      // On real devices, avoid handing every new user the hardcoded "100" ID when cloud counters are unreachable.
      val entropy = (uniquenessSeed + ":" + System.currentTimeMillis() + ":" + java.util.UUID.randomUUID().toString()).hashCode()
      var candidate = (10000 + kotlin.math.abs(entropy % 89999)).toLong()
      val prefs = getPrefs(context)
      while (prefs.contains(userPrefix(candidate.toString()) + "username") ||
        prefs.contains(userPrefix(candidate.toString()) + "auth_id") ||
        LEGACY_DEMO_IDS.contains(candidate.toString())
      ) {
        candidate++
      }
      return candidate.toString()
    }

    return suspendCancellableCoroutine { cont ->
      try {
        val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
        if (db == null) {
          val fallback = offlineFallbackId()
          if (cont.isActive) cont.resume(fallback)
          return@suspendCancellableCoroutine
        }
        val counterRef = db.collection("counters").document("user_serial")
        db.runTransaction { transaction ->
          val snap = transaction.get(counterRef)
          val currentLast = snap.getLong("lastSerial") ?: 0L
          val nextSerial = if (currentLast < 99L) 100L else currentLast + 1L
          transaction.set(
            counterRef,
            hashMapOf(
              "lastSerial" to nextSerial,
              "updatedAt" to Timestamp.now()
            ),
            SetOptions.merge()
          )
          nextSerial.toString()
        }.addOnSuccessListener { allocatedId ->
          val nextLong = (allocatedId.toLongOrNull() ?: 100L).coerceAtLeast(100L) + 1L
          getPrefs(context).edit().putLong("pref_next_serial_rid_counter", nextLong).apply()
          if (cont.isActive) cont.resume(allocatedId)
        }.addOnFailureListener { e ->
          Log.w("UserProfileStorage", "Firestore serial counter fallback: ${e.message}")
          val fallback = offlineFallbackId()
          if (cont.isActive) cont.resume(fallback)
        }
      } catch (e: Throwable) {
        Log.w("UserProfileStorage", "Firestore unavailable for serial ID: ${e.message}")
        val fallback = offlineFallbackId()
        if (cont.isActive) cont.resume(fallback)
      }
    }
  }

  /**
   * Looks up an existing account by auth provider and authId (e.g. email, phone, or fbId).
   */
  fun findAccountByAuth(context: Context, provider: String, authId: String): String? {
    if (authId.isBlank()) return null
    val clean = authId.trim().lowercase()
    val prefs = getPrefs(context)
    val mapStr = prefs.getString(KEY_ACCOUNTS_MAP, "{}") ?: "{}"
    val json = JSONObject(mapStr)
    val key = "${provider.uppercase()}_$clean"
    if (json.has(key)) return json.getString(key)
    
    // Also check direct authId
    if (json.has(clean)) return json.getString(clean)

    // Check across all keys
    val keys = json.keys()
    while (keys.hasNext()) {
      val k = keys.next()
      if (k.lowercase() == key.lowercase() || k.lowercase().endsWith("_$clean")) {
        return json.optString(k)
      }
    }
    return null
  }

  /**
   * General account lookup by either Email or Phone Number.
   * If the user previously logged in or registered with this email or phone,
   * returns their exact existing RID and profile.
   */
  fun findAccountByEmailOrPhone(context: Context, identifier: String): String? {
    val clean = identifier.trim().lowercase()
    if (clean.isBlank()) return null
    val prefs = getPrefs(context)
    val mapStr = prefs.getString(KEY_ACCOUNTS_MAP, "{}") ?: "{}"
    val json = JSONObject(mapStr)

    val candidates = listOf(
      "EMAIL_$clean",
      "PHONE_$clean",
      "GOOGLE_$clean",
      "FACEBOOK_$clean",
      clean
    )
    for (cand in candidates) {
      if (json.has(cand)) {
        val uid = json.optString(cand)
        if (uid.isNotBlank()) return uid
      }
    }

    val keys = json.keys()
    while (keys.hasNext()) {
      val k = keys.next()
      if (k.lowercase().endsWith("_$clean") || k.lowercase() == clean) {
        val uid = json.optString(k)
        if (uid.isNotBlank()) return uid
      }
    }
    return null
  }

  private fun generatePasswordSalt(): String {
    val bytes = ByteArray(16)
    SecureRandom().nextBytes(bytes)
    return bytes.joinToString("") { "%02x".format(it) }
  }

  private fun hashPasswordSalted(salt: String, pass: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
      .digest("$salt:$pass".toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun hasAccountPassword(context: Context, userId: String): Boolean {
    if (userId.isBlank()) return false
    val prefs = getPrefs(context)
    val prefix = userPrefix(userId)
    val hash = prefs.getString(prefix + "password_hash", null)
    if (!hash.isNullOrBlank()) return true
    val legacy = prefs.getString(prefix + "password", null)
    return !legacy.isNullOrBlank()
  }

  fun setAccountPassword(context: Context, userId: String, pass: String) {
    if (userId.isBlank() || pass.isBlank()) return
    val salt = generatePasswordSalt()
    val hash = hashPasswordSalted(salt, pass)
    val prefix = userPrefix(userId)
    getPrefs(context).edit()
      .putString(prefix + "password_salt", salt)
      .putString(prefix + "password_hash", hash)
      .remove(prefix + "password")
      .apply()
  }

  fun checkAccountPassword(context: Context, userId: String, inputPass: String): Boolean {
    if (userId.isBlank() || inputPass.isEmpty()) return false
    val prefs = getPrefs(context)
    val prefix = userPrefix(userId)
    val salt = prefs.getString(prefix + "password_salt", null)
    val hash = prefs.getString(prefix + "password_hash", null)
    if (!salt.isNullOrBlank() && !hash.isNullOrBlank()) {
      return hashPasswordSalted(salt, inputPass) == hash
    }
    val legacy = prefs.getString(prefix + "password", null)
    if (!legacy.isNullOrBlank() && legacy == inputPass) {
      setAccountPassword(context, userId, inputPass)
      return true
    }
    return false
  }

  fun resolvePasswordLoginEmail(context: Context, userId: String): String {
    val uid = userId.trim()
    if (uid.isBlank()) return ""
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val saved = prefs.getString(prefix + "password_login_email", null)?.trim()?.lowercase()
    if (!saved.isNullOrBlank() && saved.contains("@")) return saved
    val authId = prefs.getString(prefix + "auth_id", null)?.trim()?.lowercase().orEmpty()
    if (authId.contains("@")) return authId
    return "pid_${uid.lowercase()}@priyalive.app"
  }

  /**
   * Strict lookup for existing account login by PID, Phone Number, or Email.
   * Never returns an invented or non-existent userId.
   */
  fun findExistingUserForLogin(context: Context, identifier: String): String? {
    val clean = identifier.trim().lowercase()
    if (clean.isBlank()) return null
    val prefs = getPrefs(context)

    findAccountByEmailOrPhone(context, clean)?.takeIf { !isLegacyDemoId(it) }?.let { return it }

    prefs.getString("pid_to_uid_$clean", null)
      ?.trim()
      ?.takeIf { it.isNotBlank() && !isLegacyDemoId(it) }
      ?.let { return it }

    val rawClean = identifier.trim()
    if (!isLegacyDemoId(rawClean) &&
      (prefs.contains(userPrefix(rawClean) + "username") ||
        prefs.contains(userPrefix(rawClean) + "auth_id") ||
        prefs.contains(userPrefix(rawClean) + "password_hash") ||
        prefs.contains(userPrefix(rawClean) + "password"))
    ) {
      return rawClean
    }

    val exact = getSearchableUsers(context, clean).firstOrNull { profile ->
      profile.userId.equals(rawClean, ignoreCase = true) ||
        profile.displayUserId.equals(rawClean, ignoreCase = true) ||
        (profile.authId.isNotBlank() && profile.authId.equals(clean, ignoreCase = true))
    }
    return exact?.userId
  }

  fun updateUserPasswordInSettings(
    context: Context,
    newPassword: String,
    confirmPassword: String
  ): Result<String> {
    if (newPassword.length < 6) {
      return Result.failure(IllegalArgumentException("Password must be at least 6 characters"))
    }
    if (newPassword != confirmPassword) {
      return Result.failure(IllegalArgumentException("Passwords do not match"))
    }
    val uid = getActiveUserId(context).trim()
    if (uid.isBlank() || isLegacyDemoId(uid)) {
      return Result.failure(IllegalStateException("No active account logged in"))
    }

    setAccountPassword(context, uid, newPassword)
    val profile = getProfileForUser(context, uid)
    val loginEmail = resolvePasswordLoginEmail(context, uid)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    prefs.edit().putString(prefix + "password_login_email", loginEmail).apply()

    registerAuthMapping(context, "PID", uid, uid)
    if (profile.displayUserId.isNotBlank() && !profile.displayUserId.equals(uid, ignoreCase = true)) {
      registerAuthMapping(context, "PID", profile.displayUserId, uid)
    }
    if (loginEmail.isNotBlank()) {
      registerAuthMapping(context, "EMAIL", loginEmail, uid)
    }

    val salt = prefs.getString(prefix + "password_salt", "").orEmpty()
    val hash = prefs.getString(prefix + "password_hash", "").orEmpty()
    try {
      com.example.firebase.FirebaseServiceBridge.writeRtdbNode(
        context = context,
        path = "users/$uid/security",
        data = hashMapOf(
          "hasPassword" to true,
          "loginEmail" to loginEmail,
          "passwordSalt" to salt,
          "passwordHash" to hash,
          "updatedAt" to System.currentTimeMillis()
        )
      )
      com.example.firebase.FirebaseServiceBridge.saveAuthAccountInRtdb(
        context = context,
        safeAccountKey = "PID_${uid.lowercase()}",
        userId = uid,
        provider = "PID",
        authId = uid
      )
      val fbAuth = com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)
      val fbUser = fbAuth?.currentUser
      if (fbUser != null) {
        val targetEmail = fbUser.email?.trim()?.takeIf { it.isNotBlank() } ?: loginEmail
        val hasEmailProvider = fbUser.providerData.any {
          it.providerId == com.google.firebase.auth.EmailAuthProvider.PROVIDER_ID
        }
        if (hasEmailProvider) {
          fbUser.updatePassword(newPassword)
        } else if (targetEmail.contains("@")) {
          fbUser.linkWithCredential(
            com.google.firebase.auth.EmailAuthProvider.getCredential(targetEmail, newPassword)
          )
        }
      }
    } catch (_: Throwable) {
    }

    notifyProfileUpdated()
    return Result.success(profile.displayUserId.ifBlank { uid })
  }

  fun isGuestUser(context: Context, userId: String? = null): Boolean {
    val uid = (userId ?: getActiveUserId(context)).trim()
    if (uid.isBlank()) return false
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val provider = prefs.getString(prefix + "auth_provider", null)
    val explicitGuest = prefs.getBoolean(prefix + "guest_mode", false)
    return explicitGuest || provider.equals("GUEST", ignoreCase = true)
  }

  fun getGuestExpiryMs(context: Context, userId: String? = null): Long {
    val uid = (userId ?: getActiveUserId(context)).trim()
    if (uid.isBlank()) return 0L
    return getPrefs(context).getLong(userPrefix(uid) + "guest_expires_at", 0L)
  }

  fun isGuestExpired(context: Context, userId: String? = null): Boolean {
    val uid = (userId ?: getActiveUserId(context)).trim()
    if (!isGuestUser(context, uid)) return false
    val exp = getGuestExpiryMs(context, uid)
    return exp > 0L && System.currentTimeMillis() > exp
  }

  fun getGuestRemainingLabel(context: Context, userId: String? = null): String {
    val uid = (userId ?: getActiveUserId(context)).trim()
    val exp = getGuestExpiryMs(context, uid)
    if (exp <= 0L) return "24h Solo Preview"
    val diff = (exp - System.currentTimeMillis()).coerceAtLeast(0L)
    if (diff == 0L) return "Expired"
    val hrs = diff / (1000L * 60L * 60L)
    val mins = (diff % (1000L * 60L * 60L)) / (1000L * 60L)
    return "${hrs}h ${mins}m left"
  }

  fun getLinkedEmail(context: Context, userId: String? = null): String {
    val uid = (userId ?: getActiveUserId(context)).trim()
    if (uid.isBlank() || isGuestUser(context, uid)) return ""
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val linked = prefs.getString(prefix + "linked_email", null)?.trim().orEmpty()
    if (linked.contains("@")) return linked
    val authId = prefs.getString(prefix + "auth_id", null)?.trim().orEmpty()
    if (authId.contains("@")) return authId
    return ""
  }

  fun getLinkedPhone(context: Context, userId: String? = null): String {
    val uid = (userId ?: getActiveUserId(context)).trim()
    if (uid.isBlank() || isGuestUser(context, uid)) return ""
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val linked = prefs.getString(prefix + "linked_phone", null)?.trim().orEmpty()
    if (linked.isNotBlank()) return linked
    val provider = prefs.getString(prefix + "auth_provider", "").orEmpty()
    val authId = prefs.getString(prefix + "auth_id", "").orEmpty()
    return if (provider.equals("PHONE", ignoreCase = true)) authId else ""
  }

  /**
   * Creates or resumes a local-only 1-day (24h) Guest session without using Firebase anonymous auth.
   */
  fun createOrResumeOneDayGuestSession(context: Context): String {
    val prefs = getPrefs(context)
    val existingGuest = prefs.getString(KEY_ACTIVE_GUEST_UID, null)?.trim().orEmpty()
    val now = System.currentTimeMillis()
    if (existingGuest.isNotBlank() &&
      isGuestUser(context, existingGuest) &&
      !isGuestExpired(context, existingGuest)
    ) {
      setActiveUserId(context, existingGuest)
      setLoggedIn(context, true)
      notifyProfileUpdated()
      return existingGuest
    }

    var guestId = "8" + (100000..899999).random().toString()
    while (LEGACY_DEMO_IDS.contains(guestId) || prefs.contains(userPrefix(guestId) + "username")) {
      guestId = "8" + (100000..899999).random().toString()
    }
    val expiresAt = now + ONE_DAY_GUEST_DURATION_MS
    val prefix = userPrefix(guestId)
    prefs.edit()
      .putString(KEY_ACTIVE_GUEST_UID, guestId)
      .putString(prefix + "username", "Guest_${guestId.takeLast(4)}")
      .putString(prefix + "gender", "Male")
      .putInt(prefix + "age", 20)
      .putString(prefix + "birth_date", "2004-01-01")
      .putString(prefix + "country", "Bangladesh")
      .putString(prefix + "flag", "🇧🇩")
      .putString(prefix + "bio", "1-Day Solo Guest Preview")
      .putString(prefix + "auth_provider", "GUEST")
      .putString(prefix + "auth_id", "guest_$guestId")
      .putBoolean(prefix + "guest_mode", true)
      .putLong(prefix + "guest_expires_at", expiresAt)
      .putString(prefix + "friend_count", "0")
      .putString(prefix + "follow_count", "0")
      .putString(prefix + "followers_count", "0")
      .putString(prefix + "visitors_count", "0")
      .putString(prefix + "vip_badge", "None")
      .putString(prefix + "level_badge", "Lv.1")
      .putInt(prefix + "user_level", 1)
      .putLong(prefix + "gifting_exp", 0L)
      .putLong(prefix + "diamond_balance", INITIAL_GUEST_DIAMONDS)
      .putBoolean(prefix + "cp_connected", false)
      .putBoolean(prefix + "agency_joined", false)
      .putBoolean(prefix + "agency_owner", false)
      .apply()

    setActiveUserId(context, guestId)
    setLoggedIn(context, true)
    notifyProfileUpdated()
    return guestId
  }

  private fun sanitizeAuthKeyPart(raw: String): String {
    return raw.trim().lowercase().replace("[^a-zA-Z0-9_@-]".toRegex(), "_")
  }

  private suspend fun lookupCloudAccountOwner(
    context: Context,
    candidateKeys: List<String>,
    cleanIdentifier: String
  ): String? {
    if (android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
      return null
    }
    for (key in candidateKeys) {
      val rtdbUid = try {
        com.example.firebase.FirebaseServiceBridge.lookupAuthAccountInRtdb(context, key)
          ?.takeIf { !isLegacyDemoId(it) }
      } catch (_: Throwable) {
        null
      }
      if (!rtdbUid.isNullOrBlank()) return rtdbUid
    }

    return withTimeoutOrNull(3000L) {
      suspendCancellableCoroutine { cont ->
        try {
          val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
          if (db == null) {
            if (cont.isActive) cont.resume(null)
            return@suspendCancellableCoroutine
          }
          fun checkDocAt(index: Int) {
            if (index >= candidateKeys.size) {
              db.collection("users").whereEqualTo("authId", cleanIdentifier).limit(1).get()
                .addOnSuccessListener { snap ->
                  val uid = snap.documents.firstOrNull()?.getString("userId")?.takeIf { !isLegacyDemoId(it) }
                  if (cont.isActive) cont.resume(uid)
                }
                .addOnFailureListener {
                  if (cont.isActive) cont.resume(null)
                }
              return
            }
            db.collection("auth_accounts").document(candidateKeys[index]).get()
              .addOnSuccessListener { doc ->
                val foundUid = doc.getString("userId")?.takeIf { !isLegacyDemoId(it) }
                if (!foundUid.isNullOrBlank()) {
                  if (cont.isActive) cont.resume(foundUid)
                } else {
                  checkDocAt(index + 1)
                }
              }
              .addOnFailureListener {
                checkDocAt(index + 1)
              }
          }
          checkDocAt(0)
        } catch (_: Throwable) {
          if (cont.isActive) cont.resume(null)
        }
      }
    }
  }

  /**
   * Transfers the active account (Guest -> unused Gmail, or Gmail/Email/Phone -> another unused Gmail or Phone)
   * while strictly rejecting any target Gmail/Phone that already belongs to another account.
   */
  suspend fun transferAccountIdentifier(
    context: Context,
    rawTarget: String,
    targetType: TransferTargetType
  ): Result<String> {
    val uid = getActiveUserId(context).trim()
    if (uid.isBlank() || isLegacyDemoId(uid)) {
      return Result.failure(IllegalStateException("No active account logged in."))
    }

    val wasGuest = isGuestUser(context, uid)
    if (wasGuest && targetType != TransferTargetType.GMAIL) {
      return Result.failure(IllegalArgumentException("Guest ID can only be transferred to an unused Gmail."))
    }

    val normalizedTarget = when (targetType) {
      TransferTargetType.GMAIL -> rawTarget.trim().lowercase()
      TransferTargetType.PHONE -> rawTarget.trim().replace("[^0-9+]".toRegex(), "")
    }

    if (targetType == TransferTargetType.GMAIL) {
      val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
      if (!emailRegex.matches(normalizedTarget)) {
        return Result.failure(IllegalArgumentException("Please enter a valid Gmail address."))
      }
    } else {
      val digitCount = normalizedTarget.count { it.isDigit() }
      if (digitCount < 7 || digitCount > 16) {
        return Result.failure(IllegalArgumentException("Please enter a valid Phone Number (7–15 digits)."))
      }
    }

    val safePart = sanitizeAuthKeyPart(normalizedTarget)
    val candidateKeys = if (targetType == TransferTargetType.GMAIL) {
      listOf("GOOGLE_$safePart", "EMAIL_$safePart")
    } else {
      listOf("PHONE_$safePart", "EMAIL_$safePart")
    }

    // 1. Strict local duplicate check
    val localOwner = findAccountByEmailOrPhone(context, normalizedTarget)
      ?: findExistingUserForLogin(context, normalizedTarget)
    if (!localOwner.isNullOrBlank()) {
      val msg = if (localOwner.equals(uid, ignoreCase = true)) {
        "This ${if (targetType == TransferTargetType.GMAIL) "Gmail" else "Phone Number"} is already linked to your account."
      } else {
        "This ${if (targetType == TransferTargetType.GMAIL) "Gmail" else "Phone Number"} already has an existing account. Transfer blocked."
      }
      return Result.failure(IllegalStateException(msg))
    }

    // 2. Strict cloud duplicate check (RTDB + Firestore)
    val cloudOwner = lookupCloudAccountOwner(context, candidateKeys, normalizedTarget)
    if (!cloudOwner.isNullOrBlank()) {
      val msg = if (cloudOwner.equals(uid, ignoreCase = true)) {
        "This ${if (targetType == TransferTargetType.GMAIL) "Gmail" else "Phone Number"} is already linked to your account."
      } else {
        "This ${if (targetType == TransferTargetType.GMAIL) "Gmail" else "Phone Number"} already has an existing account. Transfer blocked."
      }
      return Result.failure(IllegalStateException(msg))
    }

    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val oldAuthId = prefs.getString(prefix + "auth_id", "").orEmpty().trim().lowercase()

    // Remove stale account map entries pointing to this uid except PID mappings
    val mapStr = prefs.getString(KEY_ACCOUNTS_MAP, "{}") ?: "{}"
    val mapJson = JSONObject(mapStr)
    val keysToRemove = mutableListOf<String>()
    val iter = mapJson.keys()
    while (iter.hasNext()) {
      val k = iter.next()
      val v = mapJson.optString(k)
      if (v == uid && !k.startsWith("PID_", ignoreCase = true) && !k.equals(uid, ignoreCase = true)) {
        if (oldAuthId.isBlank() || k.lowercase().endsWith("_$oldAuthId") || k.equals(oldAuthId, ignoreCase = true)) {
          keysToRemove.add(k)
        }
      }
    }
    keysToRemove.forEach { mapJson.remove(it) }
    prefs.edit().putString(KEY_ACCOUNTS_MAP, mapJson.toString()).apply()

    val editor = prefs.edit()
      .putBoolean(prefix + "guest_mode", false)
      .remove(prefix + "guest_expires_at")
    if (prefs.getString(KEY_ACTIVE_GUEST_UID, null) == uid) {
      editor.remove(KEY_ACTIVE_GUEST_UID)
    }

    if (targetType == TransferTargetType.GMAIL) {
      editor
        .putString(prefix + "auth_provider", "GOOGLE")
        .putString(prefix + "auth_id", normalizedTarget)
        .putString(prefix + "linked_email", normalizedTarget)
        .putString(prefix + "password_login_email", normalizedTarget)
      val currentName = prefs.getString(prefix + "username", "").orEmpty()
      if (wasGuest && currentName.startsWith("Guest_")) {
        editor.putString(prefix + "username", sanitizeAndValidateUsername(normalizedTarget.substringBefore("@"), "User_$uid"))
      }
      editor.apply()

      registerAuthMapping(context, "GOOGLE", normalizedTarget, uid)
      registerAuthMapping(context, "EMAIL", normalizedTarget, uid)
      registerAuthMapping(context, "PID", uid, uid)
    } else {
      editor
        .putString(prefix + "auth_provider", "PHONE")
        .putString(prefix + "auth_id", normalizedTarget)
        .putString(prefix + "linked_phone", normalizedTarget)
        .apply()

      registerAuthMapping(context, "PHONE", normalizedTarget, uid)
      registerAuthMapping(context, "PID", uid, uid)
    }

    // Sync new auth_accounts & profile to RTDB + Firestore
    try {
      val providerName = if (targetType == TransferTargetType.GMAIL) "GOOGLE" else "PHONE"
      candidateKeys.forEach { key ->
        com.example.firebase.FirebaseServiceBridge.saveAuthAccountInRtdb(
          context = context,
          safeAccountKey = key,
          userId = uid,
          provider = providerName,
          authId = normalizedTarget
        )
      }
      com.example.firebase.FirebaseServiceBridge.saveAuthAccountInRtdb(
        context = context,
        safeAccountKey = "PID_${uid.lowercase()}",
        userId = uid,
        provider = "PID",
        authId = uid
      )
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      if (db != null) {
        candidateKeys.forEach { key ->
          db.collection("auth_accounts").document(key).set(
            hashMapOf(
              "userId" to uid,
              "provider" to providerName,
              "authId" to normalizedTarget,
              "updatedAt" to Timestamp.now()
            ),
            SetOptions.merge()
          )
        }
      }
    } catch (_: Throwable) { }

    syncProfileToFirestore(context, uid)
    if (wasGuest) {
      try {
        val fbUid = com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
        val rtcUid = com.example.agora.AgoraRtcUidMapper.resolveLocalRtcUid(context, uid, fbUid)
        com.example.firebase.FirebaseServiceBridge.startConnectionMonitor(context)
        com.example.firebase.FirebaseServiceBridge.startUserPresence(context, uid, fbUid, rtcUid)
        UserRoomStorage.startActiveRoomsSync(context, forceRestart = true)
        LiveRoomStorage.startActiveLiveRoomsSync(context, forceRestart = true)
      } catch (_: Throwable) { }
    }
    notifyProfileUpdated()
    return Result.success(normalizedTarget)
  }

  fun registerAuthMapping(context: Context, provider: String, authId: String, userId: String) {
    if (authId.isBlank()) return
    val clean = authId.trim().lowercase()
    val prefs = getPrefs(context)
    val mapStr = prefs.getString(KEY_ACCOUNTS_MAP, "{}") ?: "{}"
    val json = JSONObject(mapStr)
    json.put("${provider.uppercase()}_$clean", userId)
    json.put(clean, userId)
    prefs.edit().putString(KEY_ACCOUNTS_MAP, json.toString()).apply()
  }

  /**
   * Registers a new account with complete profile and sets as active logged in user.
   */
  fun registerNewUser(
    context: Context,
    provider: String,
    authId: String,
    username: String,
    gender: String,
    age: Int,
    birthDate: String,
    country: String,
    countryFlag: String,
    profilePhotoUri: String?,
    password: String = "",
    explicitUserId: String? = null
  ): String {
    val newUserId = explicitUserId?.takeIf { !isLegacyDemoId(it) } ?: generateNewUniqueId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(newUserId)

    prefs.edit()
      .putString(prefix + "username", sanitizeAndValidateUsername(username, "User_$newUserId"))
      .putString(prefix + "gender", gender.ifBlank { "Male" })
      .putInt(prefix + "age", age.coerceAtLeast(18))
      .putString(prefix + "birth_date", birthDate)
      .putString(prefix + "country", country.ifBlank { "Bangladesh" })
      .putString(prefix + "flag", countryFlag.ifBlank { "🇧🇩" })
      .putString(prefix + "profile_uri", profilePhotoUri)
      .putString(prefix + "bio", "Welcome to Priya Live • Live Stream & Audio Party!")
      .putString(prefix + "auth_provider", provider)
      .putString(prefix + "auth_id", authId)
      .putBoolean(prefix + "guest_mode", provider.equals("GUEST", ignoreCase = true))
      .apply {
        if (authId.contains("@")) {
          putString(prefix + "linked_email", authId.trim().lowercase())
        }
        if (provider.equals("PHONE", ignoreCase = true) && authId.isNotBlank()) {
          putString(prefix + "linked_phone", authId.trim())
        }
      }
      .putString(
        prefix + "password_login_email",
        when {
          authId.contains("@") -> authId.trim().lowercase()
          provider.equals("PHONE", ignoreCase = true) && authId.any { it.isDigit() } ->
            "phone_${authId.filter { it.isDigit() }}@priyalive.app"
          else -> "pid_${newUserId.lowercase()}@priyalive.app"
        }
      )
      // Strictly 0 for new user accounts
      .putString(prefix + "friend_count", "0")
      .putString(prefix + "follow_count", "0")
      .putString(prefix + "followers_count", "0")
      .putString(prefix + "visitors_count", "0")
      .putString(prefix + "vip_badge", "None")
      .putString(prefix + "level_badge", "Lv.1")
      .putInt(prefix + "user_level", 1)
      .putLong(prefix + "gifting_exp", 0L)
      .apply {
        if (provider.equals("GUEST", ignoreCase = true)) {
          putLong(prefix + "diamond_balance", INITIAL_GUEST_DIAMONDS)
        }
      }
      .putBoolean(prefix + "cp_connected", false)
      .putBoolean(prefix + "agency_joined", false)
      .putBoolean(prefix + "agency_owner", false)
      .apply()

    if (password.isNotBlank()) {
      setAccountPassword(context, newUserId, password)
    }
    registerAuthMapping(context, provider, authId, newUserId)
    registerAuthMapping(context, "PID", newUserId, newUserId)
    setActiveUserId(context, newUserId)
    syncProfileToFirestore(context, newUserId)

    return newUserId
  }

  /**
   * Registers or restores a user account using Firebase Firestore so sequential serial IDs (#1, #2, #3...)
   * and user profiles are preserved and shared across all devices.
   * Returns Pair(userId, isNewUser).
   */
  suspend fun findOrRegisterUserInFirebase(
    context: Context,
    provider: String,
    authId: String,
    username: String,
    gender: String = "Male",
    age: Int = 20,
    birthDate: String = "2004-05-12",
    country: String = "Bangladesh",
    countryFlag: String = "🇧🇩",
    profilePhotoUri: String? = null,
    password: String = "",
    firebaseUid: String? = null
  ): Pair<String, Boolean> {
    val cleanAuthId = authId.trim().lowercase()
    val safeKeyPart = sanitizeAuthKeyPart(cleanAuthId)
    val safeKey = "${provider.uppercase()}_$safeKeyPart"
      .ifBlank { "user_${System.currentTimeMillis()}" }
    val resolvedFbUid = firebaseUid?.trim()?.takeIf { it.isNotBlank() }
      ?: try {
        com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
      } catch (_: Throwable) {
        null
      }

    // 0. Verified Platform Owner (me.emon016@gmail.com) ALWAYS maps to PID "1" & auto-provisions Panel access
    val isVerifiedOwnerGoogle = provider.equals("GOOGLE", ignoreCase = true) &&
      cleanAuthId == com.example.admin.security.AdminSecurity.DEFAULT_PROJECT_OWNER_EMAIL &&
      com.example.admin.security.AdminSecurity.isVerifiedOwnerSession(context)

    if (isVerifiedOwnerGoogle) {
      val ownerPid = "1"
      val prefs = getPrefs(context)
      val prefix1 = userPrefix(ownerPid)
      val existed = prefs.contains(prefix1 + "username") ||
        com.example.firebase.FirebaseServiceBridge.fetchUserProfileSnapshotInRtdb(context, ownerPid) != null
      val rtdbOwnerSnap = try {
        com.example.firebase.FirebaseServiceBridge.fetchUserProfileSnapshotInRtdb(context, ownerPid)
      } catch (_: Throwable) {
        null
      }
      if (rtdbOwnerSnap != null) {
        cacheRtdbProfile(context, ownerPid, rtdbOwnerSnap)
      }
      if (!prefs.contains(prefix1 + "username")) {
        registerNewUser(
          context = context,
          provider = "GOOGLE",
          authId = cleanAuthId,
          username = username.ifBlank { "Platform Owner" },
          gender = gender,
          age = age,
          birthDate = birthDate,
          country = country,
          countryFlag = countryFlag,
          profilePhotoUri = profilePhotoUri,
          password = password,
          explicitUserId = ownerPid
        )
      } else {
        prefs.edit()
          .putString(prefix1 + "auth_provider", "GOOGLE")
          .putString(prefix1 + "auth_id", cleanAuthId)
          .putString(prefix1 + "linked_email", cleanAuthId)
          .apply()
        if (!profilePhotoUri.isNullOrBlank() && prefs.getString(prefix1 + "profile_uri", null).isNullOrBlank()) {
          prefs.edit().putString(prefix1 + "profile_uri", profilePhotoUri).apply()
        }
      }
      registerAuthMapping(context, "GOOGLE", cleanAuthId, ownerPid)
      registerAuthMapping(context, "EMAIL", cleanAuthId, ownerPid)
      registerAuthMapping(context, "PID", ownerPid, ownerPid)
      setPanelAuthorized(context, ownerPid, true)
      setActiveUserId(context, ownerPid)

      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      com.example.admin.auth.AdminAuthService.ensureVerifiedOwnerStaffRecord(
        context = context,
        firebaseUid = resolvedFbUid ?: "owner_uid_1",
        email = cleanAuthId,
        displayName = username.ifBlank { "Platform Owner" },
        db = db
      )
      try {
        com.example.firebase.FirebaseServiceBridge.saveAuthAccountInRtdb(
          context = context,
          safeAccountKey = safeKey,
          userId = ownerPid,
          firebaseUid = resolvedFbUid,
          provider = "GOOGLE",
          authId = cleanAuthId
        )
        com.example.firebase.FirebaseServiceBridge.saveAuthAccountInRtdb(
          context = context,
          safeAccountKey = "EMAIL_$safeKeyPart",
          userId = ownerPid,
          firebaseUid = resolvedFbUid,
          provider = "EMAIL",
          authId = cleanAuthId
        )
        db?.collection("auth_accounts")?.document(safeKey)?.set(
          hashMapOf(
            "userId" to ownerPid,
            "provider" to "GOOGLE",
            "authId" to cleanAuthId,
            "updatedAt" to Timestamp.now()
          ),
          SetOptions.merge()
        )
      } catch (_: Throwable) {}
      syncProfileToFirestore(context, ownerPid)
      return Pair(ownerPid, !existed)
    }

    // 1. Check local mapping first (if non-legacy)
    val localExisting = (findAccountByAuth(context, provider, authId)
      ?: findAccountByEmailOrPhone(context, cleanAuthId))?.takeIf { !isLegacyDemoId(it) }

    if (localExisting != null) {
      setActiveUserId(context, localExisting)
      fetchUserProfileFromFirestore(context, localExisting)
      return Pair(localExisting, false)
    }

    // 2. Check RTDB uid_map/$fbUid + auth_accounts primary, then Firestore fallback
    val uidMapMatch = resolvedFbUid?.let { fbUid ->
      try {
        com.example.firebase.FirebaseServiceBridge.lookupUidMapInRtdb(context, fbUid)
          ?.takeIf { !isLegacyDemoId(it) }
      } catch (_: Throwable) {
        null
      }
    }
    val lookupKeys = if (provider.equals("GOOGLE", ignoreCase = true) || cleanAuthId.contains("@")) {
      listOf(
        safeKey,
        "GOOGLE_$safeKeyPart",
        "EMAIL_$safeKeyPart"
      ).distinct()
    } else {
      listOf(safeKey)
    }
    val cloudLookupUid: String? = uidMapMatch ?: lookupCloudAccountOwner(context, lookupKeys, cleanAuthId)

    if (!cloudLookupUid.isNullOrBlank()) {
      // Restore full profile from RTDB users/{cloudLookupUid} primary, then Firestore fallback
      val rtdbMap = try {
        com.example.firebase.FirebaseServiceBridge.fetchUserProfileSnapshotInRtdb(context, cloudLookupUid)
      } catch (_: Throwable) {
        null
      }
      val restoredFromRtdb = rtdbMap != null && cacheRtdbProfile(context, cloudLookupUid, rtdbMap) != null

      val restored: Boolean = if (restoredFromRtdb) {
        true
      } else {
        suspendCancellableCoroutine { cont ->
          try {
            val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
            if (db == null) {
              if (cont.isActive) cont.resume(false)
              return@suspendCancellableCoroutine
            }
            db.collection("users").document(cloudLookupUid).get()
              .addOnSuccessListener { userDoc ->
                if (userDoc.exists()) {
                  cacheFirestoreProfile(context, userDoc)
                }
                if (cont.isActive) cont.resume(true)
              }
              .addOnFailureListener {
                if (cont.isActive) cont.resume(false)
              }
          } catch (_: Throwable) {
            if (cont.isActive) cont.resume(false)
          }
        }
      }
      if (restored) {
        registerAuthMapping(context, provider, authId, cloudLookupUid)
        if (password.isNotBlank()) setAccountPassword(context, cloudLookupUid, password)
        setActiveUserId(context, cloudLookupUid)
        return Pair(cloudLookupUid, false)
      }
    }

    // 3. Brand new account -> allocate sequential serial RID via RTDB/Firestore counter
    val allocatedRid = allocateNextSerialIdFromFirebase(context, cleanAuthId)
    registerNewUser(
      context = context,
      provider = provider,
      authId = authId,
      username = username,
      gender = gender,
      age = age,
      birthDate = birthDate,
      country = country,
      countryFlag = countryFlag,
      profilePhotoUri = profilePhotoUri,
      password = password,
      explicitUserId = allocatedRid
    )

    // Save auth_accounts lookup in RTDB primary + Firestore mirror
    try {
      com.example.firebase.FirebaseServiceBridge.saveAuthAccountInRtdb(
        context = context,
        safeAccountKey = safeKey,
        userId = allocatedRid,
        firebaseUid = resolvedFbUid,
        provider = provider.uppercase(),
        authId = cleanAuthId
      )
      com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
        ?.collection("auth_accounts")?.document(safeKey)?.set(
          hashMapOf(
            "userId" to allocatedRid,
            "provider" to provider.uppercase(),
            "authId" to cleanAuthId,
            "updatedAt" to Timestamp.now()
          ),
          SetOptions.merge()
        )
    } catch (_: Throwable) { }

    return Pair(allocatedRid, true)
  }

  fun getUserProfile(context: Context, userId: String): UserFullProfile {
    return getProfileForUser(context, userId)
  }

  /**
   * Retrieves profile for a specific user ID with complete account data separation.
   */
  fun getProfileForUser(context: Context, userId: String): UserFullProfile {
    val prefs = getPrefs(context)
    val prefix = userPrefix(userId)

    val username = prefs.getString(prefix + "username", null) ?: "User_$userId"

    val gender = prefs.getString(prefix + "gender", null) ?: "Male"

    val age = prefs.getInt(prefix + "age", 18)

    val birthDate = prefs.getString(prefix + "birth_date", "2006-01-01") ?: "2006-01-01"

    val country = prefs.getString(prefix + "country", null) ?: "Bangladesh"

    val flag = prefs.getString(prefix + "flag", null) ?: "🇧🇩"

    val profileUri = prefs.getString(prefix + "profile_uri", null)

    val resolvedProfileUri = profileUri?.ifBlank { null }
      ?: LocalImageStorage.getLocalPersistentFile(context, LocalImageStorage.ImageType.PROFILE, userId)?.let { "file://${it.absolutePath}" }

    val bgUri = prefs.getString(prefix + "bg_uri", null)

    val resolvedBgUri = bgUri?.ifBlank { null }
      ?: LocalImageStorage.getLocalPersistentFile(context, LocalImageStorage.ImageType.ROOM_COVER, "bg_$userId")?.let { "file://${it.absolutePath}" }

    val bio = prefs.getString(prefix + "bio", null)
      ?: "Welcome to Priya Live • Live Stream & Audio Party!"

    val friendCount = prefs.getString(prefix + "friend_count", null) ?: "0"

    val followCount = prefs.getString(prefix + "follow_count", null) ?: "0"

    val followersCount = prefs.getString(prefix + "followers_count", null) ?: "0"

    val visitorsCount = prefs.getString(prefix + "visitors_count", null) ?: "0"

    val totalRecharge = getTotalRecharge(context, userId)
    val vipEnabled = isVipEnabled(context, userId)
    val vipHidden = isVipHidden(context, userId)
    val rawVipLevel = VipSystem.calculateVIPLevel(totalRecharge)
    val calculatedVipLevel = if (!vipEnabled) 0 else rawVipLevel
    val vipBadge = when {
      !vipEnabled -> "Disabled"
      vipHidden -> "Hidden"
      calculatedVipLevel > 0 -> "VIP $calculatedVipLevel"
      else -> "None"
    }

    val coinBalance = getCoinBalance(context, userId)
    val diamondBalance = getDiamondBalance(context, userId)
    val calculatedLevel = getUserLevel(context, userId)
    val levelBadge = "Lv.$calculatedLevel"

    val isCpConnected = prefs.getBoolean(prefix + "cp_connected", false)

    val cpPartnerName = prefs.getString(prefix + "cp_partner_name", null)

    val cpPartnerAvatarUri = prefs.getString(prefix + "cp_partner_avatar", null)

    val isAgencyJoined = prefs.getBoolean(prefix + "agency_joined", false)

    val isAgencyOwner = prefs.getBoolean(prefix + "agency_owner", false)

    val hasAgencyPermission = if (prefs.contains(prefix + "agency_permission")) {
      prefs.getBoolean(prefix + "agency_permission", false)
    } else {
      isAgencyOwner
    }

    val agencyName = prefs.getString(prefix + "agency_name", null)

    val agencyLogoUri = prefs.getString(prefix + "agency_logo", null)

    val agencyLevel = prefs.getString(prefix + "agency_level", null) ?: "Official Agency"

    val authProvider = prefs.getString(prefix + "auth_provider", "GUEST") ?: "GUEST"
    val authId = prefs.getString(prefix + "auth_id", "") ?: ""
    val badgeIds = getAssignedBadgeIds(context, userId)
    val isPanelAuthorized = prefs.getBoolean(prefix + "panel_authorized", false)

    val hostStatus = prefs.getString(prefix + "host_status", "inactive") ?: "inactive"
    val agencyStatus = prefs.getString(prefix + "agency_status", "inactive") ?: "inactive"
    val agencyId = prefs.getString(prefix + "agency_id", "") ?: ""
    val hostAgencyId = prefs.getString(prefix + "host_agency_id", "") ?: ""
    val pendingAgencyRequestId = prefs.getString(prefix + "pending_agency_request_id", "") ?: ""

    return UserFullProfile(
      userId = userId,
      username = username,
      gender = gender,
      age = age,
      birthDate = birthDate,
      country = country,
      countryFlag = flag,
      profileImageUri = resolvedProfileUri,
      backgroundImageUri = resolvedBgUri,
      bio = bio,
      friendCount = friendCount,
      followCount = followCount,
      followersCount = followersCount,
      visitorsCount = visitorsCount,
      vipBadge = vipBadge,
      levelBadge = levelBadge,
      authProvider = authProvider,
      authId = authId,
      isCpConnected = isCpConnected,
      cpPartnerName = cpPartnerName,
      cpPartnerAvatarUri = cpPartnerAvatarUri,
      isAgencyJoined = isAgencyJoined || agencyStatus == "active",
      isAgencyOwner = isAgencyOwner,
      hasAgencyPermission = hasAgencyPermission,
      agencyName = agencyName,
      agencyLogoUri = agencyLogoUri,
      agencyLevel = agencyLevel,
      hostStatus = hostStatus,
      agencyStatus = agencyStatus,
      agencyId = agencyId,
      hostAgencyId = hostAgencyId,
      pendingAgencyRequestId = pendingAgencyRequestId,
      assignedBadgeIds = badgeIds,
      coinBalance = coinBalance,
      diamondBalance = getDiamondBalance(context, userId),
      beansBalance = getBeansBalance(context, userId),
      userLevel = calculatedLevel,
      totalRecharge = totalRecharge,
      vipLevel = calculatedVipLevel,
      isVipEnabled = vipEnabled,
      isVipHidden = vipHidden,
      isPanelAuthorized = isPanelAuthorized,
      equippedFrameId = StoreCenterStorage.getEquippedItemId(context, "FRAME", userId),
      displayUserId = getDisplayUserId(context, userId),
      isGoldenId = isGoldenId(context, userId),
      maxPartySeats = getMaxPartySeats(context, userId)
    )
  }

  fun updateHostAndAgencyStatus(
    context: Context,
    hostStatus: String,
    agencyStatus: String,
    agencyId: String = "",
    hostAgencyId: String = "",
    agencyName: String? = null,
    pendingRequestId: String = "",
    userId: String? = null
  ) {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val editor = prefs.edit()
      .putString(prefix + "host_status", hostStatus)
      .putString(prefix + "agency_status", agencyStatus)
      .putString(prefix + "agency_id", agencyId)
      .putString(prefix + "host_agency_id", hostAgencyId)
      .putString(prefix + "pending_agency_request_id", pendingRequestId)
    if (agencyStatus == "active") {
      editor.putBoolean(prefix + "agency_joined", true)
    }
    if (!agencyName.isNullOrBlank()) {
      editor.putString(prefix + "agency_name", agencyName)
    }
    editor.apply()
  }

  fun isPanelAuthorized(context: Context, userId: String): Boolean {
    val prefs = getPrefs(context)
    val prefix = userPrefix(userId)
    return prefs.getBoolean(prefix + "panel_authorized", false)
  }

  fun setPanelAuthorized(context: Context, userId: String, authorized: Boolean) {
    val uid = userId.trim()
    if (uid.isBlank()) return
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    prefs.edit().putBoolean(prefix + "panel_authorized", authorized).apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, uid)
  }

  fun canUserAccessPanel(context: Context, userId: String? = null): Boolean {
    val uid = (userId ?: getActiveUserId(context)).trim()
    if (uid.isBlank()) return false
    val profile = getProfileForUser(context, uid)
    if (com.example.admin.security.AdminSecurity.isVerifiedOwnerSession(context) &&
      (uid == "1" || profile.authId.equals(com.example.admin.security.AdminSecurity.DEFAULT_PROJECT_OWNER_EMAIL, ignoreCase = true))
    ) {
      return true
    }
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    if (prefs.contains(prefix + "panel_authorized")) {
      return prefs.getBoolean(prefix + "panel_authorized", false)
    }
    val displayPid = getDisplayUserId(context, uid)
    return com.example.admin.auth.AdminAuthService.loadLocalStaffMembers(context).any { staff ->
      staff.status.equals("ACTIVE", ignoreCase = true) &&
        (staff.uid.equals(uid, ignoreCase = true) ||
          staff.userPid.equals(uid, ignoreCase = true) ||
          staff.userPid.equals(displayPid, ignoreCase = true) ||
          (profile.authId.isNotBlank() && staff.email.equals(profile.authId, ignoreCase = true)))
    }
  }

  fun isVipEnabled(context: Context, userId: String): Boolean {
    val prefs = getPrefs(context)
    val prefix = userPrefix(userId)
    return prefs.getBoolean(prefix + "vip_enabled", true)
  }

  fun setVipEnabled(context: Context, userId: String, enabled: Boolean) {
    val prefs = getPrefs(context)
    val prefix = userPrefix(userId)
    prefs.edit().putBoolean(prefix + "vip_enabled", enabled).apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, userId)
  }

  fun isVipHidden(context: Context, userId: String): Boolean {
    val prefs = getPrefs(context)
    val prefix = userPrefix(userId)
    return prefs.getBoolean(prefix + "vip_hidden", false)
  }

  fun setVipHidden(context: Context, userId: String, hidden: Boolean) {
    val prefs = getPrefs(context)
    val prefix = userPrefix(userId)
    prefs.edit().putBoolean(prefix + "vip_hidden", hidden).apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, userId)
  }

  fun isVipEntranceEffectEnabled(context: Context, userId: String): Boolean {
    val prefs = getPrefs(context)
    return prefs.getBoolean(userPrefix(userId) + "vip_entrance_effect_enabled", true)
  }

  fun setVipEntranceEffectEnabled(context: Context, userId: String, enabled: Boolean) {
    getPrefs(context).edit().putBoolean(userPrefix(userId) + "vip_entrance_effect_enabled", enabled).apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, userId)
  }

  fun isVipChatBadgeEnabled(context: Context, userId: String): Boolean {
    val prefs = getPrefs(context)
    return prefs.getBoolean(userPrefix(userId) + "vip_chat_badge_enabled", true)
  }

  fun setVipChatBadgeEnabled(context: Context, userId: String, enabled: Boolean) {
    getPrefs(context).edit().putBoolean(userPrefix(userId) + "vip_chat_badge_enabled", enabled).apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, userId)
  }

  fun getDisplayUserId(context: Context, userId: String): String {
    val uid = userId.trim()
    if (uid.isBlank()) return uid
    val prefs = getPrefs(context)
    val custom = prefs.getString(userPrefix(uid) + "display_user_id", null)?.trim()
    return if (!custom.isNullOrBlank()) custom else uid
  }

  fun setDisplayUserId(context: Context, targetUserId: String, newDisplayId: String): Boolean {
    val uid = resolveUidByAnyId(context, targetUserId).ifBlank { targetUserId.trim() }
    if (uid.isBlank()) return false
    val cleanNewId = newDisplayId.trim()
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val oldDisplayId = prefs.getString(prefix + "display_user_id", null)?.trim()
    val editor = prefs.edit()
    if (!oldDisplayId.isNullOrBlank() && !oldDisplayId.equals(uid, ignoreCase = true)) {
      editor.remove("pid_to_uid_${oldDisplayId.lowercase()}")
    }
    if (cleanNewId.isBlank() || cleanNewId.equals(uid, ignoreCase = true)) {
      editor.remove(prefix + "display_user_id")
    } else {
      editor.putString(prefix + "display_user_id", cleanNewId)
      editor.putString("pid_to_uid_${cleanNewId.lowercase()}", uid)
    }
    editor.apply()
    val effectivePid = cleanNewId.ifBlank { uid }
    com.example.firebase.FirebaseServiceBridge.syncUserProfileExtraToRtdb(
      context = context,
      userId = uid,
      fields = mapOf(
        "displayUserId" to effectivePid,
        "pid" to effectivePid
      )
    )
    syncProfileToFirestore(context, uid)
    notifyProfileUpdated()
    return true
  }

  fun resolveUidByAnyId(context: Context, queryId: String): String {
    val q = queryId.trim()
    if (q.isBlank()) return ""
    val prefs = getPrefs(context)
    val mapped = prefs.getString("pid_to_uid_${q.lowercase()}", null)?.trim()
    if (!mapped.isNullOrBlank()) return mapped
    val active = getActiveUserId(context)
    if (active.equals(q, ignoreCase = true) || getDisplayUserId(context, active).equals(q, ignoreCase = true)) {
      return active
    }
    val matches = getSearchableUsers(context, q)
    val exact = matches.firstOrNull {
      it.userId.equals(q, ignoreCase = true) ||
        it.displayUserId.equals(q, ignoreCase = true) ||
        it.username.equals(q, ignoreCase = true)
    }
    return exact?.userId ?: q
  }

  fun isGoldenId(context: Context, userId: String): Boolean {
    val uid = userId.trim()
    if (uid.isBlank()) return false
    return getPrefs(context).getBoolean(userPrefix(uid) + "is_golden_id", false)
  }

  fun setGoldenId(context: Context, targetUserId: String, golden: Boolean) {
    val uid = resolveUidByAnyId(context, targetUserId).ifBlank { targetUserId.trim() }
    if (uid.isBlank()) return
    getPrefs(context).edit().putBoolean(userPrefix(uid) + "is_golden_id", golden).apply()
    syncProfileToFirestore(context, uid)
    notifyProfileUpdated()
  }

  fun getMaxPartySeats(context: Context, userId: String): Int {
    val uid = userId.trim()
    if (uid.isBlank()) return 16
    val stored = getPrefs(context).getInt(userPrefix(uid) + "max_party_seats", 16)
    return if (stored >= 32) 32 else 16
  }

  fun setMaxPartySeats(context: Context, targetUserId: String, maxSeats: Int) {
    val uid = resolveUidByAnyId(context, targetUserId).ifBlank { targetUserId.trim() }
    if (uid.isBlank()) return
    val normalized = if (maxSeats >= 32) 32 else 16
    getPrefs(context).edit().putInt(userPrefix(uid) + "max_party_seats", normalized).apply()
    syncProfileToFirestore(context, uid)
    notifyProfileUpdated()
  }

  fun isAgencyHostEligibleForLiveHistory(context: Context, userId: String? = null): Boolean {
    val uid = (userId ?: getActiveUserId(context)).trim()
    if (uid.isBlank()) return false
    val profile = getProfileForUser(context, uid)
    return profile.isAgencyOwner ||
      profile.hasAgencyPermission ||
      profile.isAgencyJoined ||
      profile.agencyStatus.equals("active", ignoreCase = true) ||
      profile.hostStatus.equals("active", ignoreCase = true) ||
      profile.hostStatus.equals("approved", ignoreCase = true) ||
      profile.hostStatus.equals("HOST", ignoreCase = true) ||
      profile.hostAgencyId.isNotBlank() ||
      profile.agencyId.isNotBlank()
  }

  /**
   * Retrieves profile for the currently active/logged-in user.
   */
  fun getProfile(context: Context): UserFullProfile {
    val activeId = getActiveUserId(context)
    return getProfileForUser(context, activeId)
  }

  /**
   * Preserves decorated Unicode / styled name designs up to 80 code points without stripping symbols or combining marks.
   */
  fun sanitizeAndValidateUsername(rawName: String, fallback: String = "User"): String {
    val trimmed = rawName.trim()
    if (trimmed.isEmpty()) return fallback
    val maxCodePoints = 80
    val codePoints = trimmed.codePointCount(0, trimmed.length)
    if (codePoints <= maxCodePoints) return trimmed
    val endOffset = trimmed.offsetByCodePoints(0, maxCodePoints)
    return trimmed.substring(0, endOffset)
  }

  fun updateBasicInfo(
    context: Context,
    username: String,
    gender: String,
    age: Int,
    country: String,
    countryFlag: String,
    bio: String? = null
  ) {
    val activeId = getActiveUserId(context)
    val prefix = userPrefix(activeId)
    val cleanName = sanitizeAndValidateUsername(username, "User_$activeId")
    val editor = getPrefs(context).edit()
      .putString(prefix + "username", cleanName)
      .putString(prefix + "gender", gender)
      .putInt(prefix + "age", age)
      .putString(prefix + "country", country)
      .putString(prefix + "flag", countryFlag)

    if (bio != null) {
      editor.putString(prefix + "bio", bio)
    }
    editor.apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, activeId)
  }

  fun updateProfileImage(context: Context, uriString: String?, userId: String? = null) {
    if (uriString.isNullOrBlank()) return
    val activeId = userId ?: getActiveUserId(context)
    val prefix = userPrefix(activeId)

    var persistentUri = uriString
    val parsedScheme = try { android.net.Uri.parse(uriString).scheme } catch (_: Exception) { null }
    if (parsedScheme == "content" || parsedScheme == "file") {
      try {
        val parsedUri = android.net.Uri.parse(uriString)
        val file = LocalImageStorage.saveUriLocally(
          context = context,
          sourceUri = parsedUri,
          imageType = LocalImageStorage.ImageType.PROFILE,
          identifier = activeId
        )
        if (file != null && file.exists()) {
          persistentUri = "file://${file.absolutePath}"
        }
      } catch (e: Exception) {
        android.util.Log.w("UserProfileStorage", "Error persisting profile image: ${e.message}")
      }
    }

    getPrefs(context).edit()
      .putString(prefix + "profile_uri", persistentUri)
      .putLong(prefix + "profile_uri_updated_ms", System.currentTimeMillis())
      .apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, activeId)
  }

  fun updateProfileImageUri(context: Context, uriString: String?) {
    updateProfileImage(context, uriString)
  }

  fun updateBackgroundImage(context: Context, uriString: String?, userId: String? = null) {
    if (uriString.isNullOrBlank()) return
    val activeId = userId ?: getActiveUserId(context)
    val prefix = userPrefix(activeId)

    var persistentUri = uriString
    val parsedScheme = try { android.net.Uri.parse(uriString).scheme } catch (_: Exception) { null }
    if (parsedScheme == "content" || parsedScheme == "file") {
      try {
        val parsedUri = android.net.Uri.parse(uriString)
        val file = LocalImageStorage.saveUriLocally(
          context = context,
          sourceUri = parsedUri,
          imageType = LocalImageStorage.ImageType.ROOM_COVER,
          identifier = "bg_$activeId"
        )
        if (file != null && file.exists()) {
          persistentUri = "file://${file.absolutePath}"
        }
      } catch (e: Exception) {
        android.util.Log.w("UserProfileStorage", "Error persisting background image: ${e.message}")
      }
    }

    getPrefs(context).edit()
      .putString(prefix + "bg_uri", persistentUri)
      .putLong(prefix + "bg_uri_updated_ms", System.currentTimeMillis())
      .apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, activeId)
  }

  fun updateCpPartner(context: Context, isConnected: Boolean, partnerName: String?, partnerAvatarUri: String?) {
    val activeId = getActiveUserId(context)
    val prefix = userPrefix(activeId)
    getPrefs(context).edit()
      .putBoolean(prefix + "cp_connected", isConnected)
      .putString(prefix + "cp_partner_name", partnerName)
      .putString(prefix + "cp_partner_avatar", partnerAvatarUri)
      .apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, activeId)
  }

  fun updateAgency(
    context: Context,
    isJoined: Boolean,
    isOwner: Boolean,
    name: String?,
    logoUri: String?,
    level: String?,
    userId: String? = null
  ) {
    val activeId = userId ?: getActiveUserId(context)
    val prefix = userPrefix(activeId)
    getPrefs(context).edit()
      .putBoolean(prefix + "agency_joined", isJoined)
      .putBoolean(prefix + "agency_owner", isOwner)
      .putString(prefix + "agency_name", name)
      .putString(prefix + "agency_logo", logoUri)
      .putString(prefix + "agency_level", level ?: "Diamond Agency")
      .apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, activeId)
  }

  fun setAgencyPermission(context: Context, hasPermission: Boolean, userId: String? = null) {
    val uid = userId ?: getActiveUserId(context)
    val prefix = userPrefix(uid)
    getPrefs(context).edit()
      .putBoolean(prefix + "agency_owner", hasPermission)
      .putBoolean(prefix + "agency_permission", hasPermission)
      .apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, uid)
  }

  private val _badgesUpdateNotifier = MutableStateFlow(System.currentTimeMillis())
  val badgesUpdateNotifier: StateFlow<Long> = _badgesUpdateNotifier.asStateFlow()

  /**
   * ADMIN-CONTROLLED BADGE SYSTEM
   * Only badges assigned by an authorized Admin appear on user profiles.
   * If not assigned, zero badges appear. No fake or placeholder badges.
   */
  fun getAssignedBadgeIds(context: Context, userId: String): List<String> {
    val prefs = getPrefs(context)
    val raw = prefs.getString(KEY_USER_BADGES_PREFIX + userId, null)
    if (raw != null) {
      return try {
        val arr = JSONArray(raw)
        val list = mutableListOf<String>()
        for (i in 0 until arr.length()) {
          list.add(arr.getString(i))
        }
        list
      } catch (_: Exception) {
        emptyList()
      }
    }
    // No auto-generated badges. Badges are provided strictly via web panel / admin.
    return emptyList()
  }

  // Dynamic Badges Registered by Web Panel
  private val _customPlatformBadges = mutableListOf<PlatformBadge>()

  fun registerWebPanelBadges(badges: List<PlatformBadge>) {
    for (b in badges) {
      _customPlatformBadges.removeAll { it.id == b.id }
      _customPlatformBadges.add(b)
    }
    _badgesUpdateNotifier.value = System.currentTimeMillis()
  }

  fun unregisterWebPanelBadge(badgeId: String) {
    _customPlatformBadges.removeAll { it.id == badgeId }
    _badgesUpdateNotifier.value = System.currentTimeMillis()
  }

  fun setAssignedBadgeIds(context: Context, userId: String, badgeIds: List<String>) {
    saveBadgeIds(context, userId, badgeIds)
  }

  fun notifyBadgesUpdated() {
    _badgesUpdateNotifier.value = System.currentTimeMillis()
  }

  fun getAssignedBadges(context: Context, userId: String): List<PlatformBadge> {
    val ids = getAssignedBadgeIds(context, userId)
    val all = availablePlatformBadges + _customPlatformBadges
    val staticAndPanel = if (ids.isEmpty()) emptyList() else all.filter { ids.contains(it.id) }
    val giveawayBadges = GiveawayStorage.getActiveUserBadgeGrants(context, userId).map { grant ->
      val presetRes = PresetOwnerBadges.resolvePresetBadgeRes(grant.imageUri)
      PlatformBadge(
        id = "giveaway_badge_${grant.grantId}",
        title = grant.title.ifBlank { "Special Badge" },
        iconEmoji = "🏅",
        level = grant.durationLabel,
        category = "Giveaway",
        description = "Awarded via Giveaway (${grant.durationLabel})",
        glowColorHex = "#FFD700",
        drawableRes = presetRes,
        iconUrl = if (presetRes != null) null else grant.imageUri.ifBlank { null }
      )
    }
    return (staticAndPanel + giveawayBadges).distinctBy { it.id }
  }

  fun assignBadge(context: Context, userId: String, badgeId: String) {
    val current = getAssignedBadgeIds(context, userId).toMutableList()
    if (!current.contains(badgeId)) {
      current.add(badgeId)
      saveBadgeIds(context, userId, current)
    }
  }

  fun removeBadge(context: Context, userId: String, badgeId: String) {
    val current = getAssignedBadgeIds(context, userId).toMutableList()
    if (current.contains(badgeId)) {
      current.remove(badgeId)
      saveBadgeIds(context, userId, current)
    }
  }

  fun toggleBadge(context: Context, userId: String, badgeId: String): Boolean {
    val current = getAssignedBadgeIds(context, userId).toMutableList()
    val isNowAssigned = if (current.contains(badgeId)) {
      current.remove(badgeId)
      false
    } else {
      current.add(badgeId)
      true
    }
    saveBadgeIds(context, userId, current)
    return isNowAssigned
  }

  private fun saveBadgeIds(context: Context, userId: String, ids: List<String>) {
    val arr = JSONArray(ids)
    getPrefs(context).edit()
      .putString(KEY_USER_BADGES_PREFIX + userId, arr.toString())
      .apply()
    _badgesUpdateNotifier.value = System.currentTimeMillis()
  }

  fun setCpConnection(
    context: Context,
    isConnected: Boolean,
    partnerId: String?,
    partnerName: String?,
    partnerAvatarUri: String?,
    userId: String? = null
  ) {
    val uid = userId ?: getActiveUserId(context)
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    prefs.edit()
      .putBoolean(prefix + "cp_connected", isConnected)
      .putString(prefix + "cp_partner_id", partnerId)
      .putString(prefix + "cp_partner_name", partnerName)
      .putString(prefix + "cp_partner_avatar", partnerAvatarUri)
      .apply()
    notifyProfileUpdated()
    syncProfileToFirestore(context, uid)
  }

  fun disconnectCp(context: Context, userId: String? = null) {
    setCpConnection(context, false, null, null, null, userId)
  }

  fun updateFollowCounts(
    context: Context,
    userId: String,
    followingCount: Int,
    followersCount: Int,
    friendsCount: Int? = null
  ) {
    val uid = userId.trim()
    if (uid.isBlank() || isLegacyDemoId(uid) || isGuestUser(context, uid)) return
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val editor = prefs.edit()
      .putString(prefix + "follow_count", followingCount.coerceAtLeast(0).toString())
      .putString(prefix + "followers_count", followersCount.coerceAtLeast(0).toString())
    if (friendsCount != null) {
      editor.putString(prefix + "friend_count", friendsCount.coerceAtLeast(0).toString())
    }
    editor.apply()
    notifyProfileUpdated()
  }

  fun syncProfileToFirestore(context: Context, userId: String? = null) {
    val uid = (userId ?: getActiveUserId(context)).trim()
    if (uid.isBlank() || isLegacyDemoId(uid) || isGuestUser(context, uid)) return
    try {
      val profile = getProfileForUser(context, uid)
      val hasFollowData = SocialAgencyStorage.hasFollowStateChanges(uid) ||
        SocialAgencyStorage.getFollowingCount(context, uid) > 0 ||
        SocialAgencyStorage.getFollowersCount(context, uid) > 0
      val followCount = if (hasFollowData) {
        SocialAgencyStorage.getFollowingCount(context, uid).toString()
      } else {
        (profile.followCount.toIntOrNull() ?: 0).toString()
      }
      val followersCount = if (hasFollowData) {
        SocialAgencyStorage.getFollowersCount(context, uid).toString()
      } else {
        (profile.followersCount.toIntOrNull() ?: 0).toString()
      }
      val friendCount = if (hasFollowData) {
        SocialAgencyStorage.getFriendsCount(context, uid).toString()
      } else {
        (profile.friendCount.toIntOrNull() ?: 0).toString()
      }

      val fbUid = com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
      com.example.firebase.FirebaseServiceBridge.syncUserProfileToRtdb(
        context = context,
        profile = profile,
        firebaseUid = fbUid,
        extraFields = hashMapOf<String, Any?>(
          "birthDate" to profile.birthDate,
          "giftingExp" to getGiftingExp(context, uid),
          "levelBadge" to profile.levelBadge,
          "vipBadge" to profile.vipBadge,
          "isVipEnabled" to profile.isVipEnabled,
          "isVipHidden" to profile.isVipHidden,
          "isVipEntranceEffectEnabled" to isVipEntranceEffectEnabled(context, uid),
          "isVipChatBadgeEnabled" to isVipChatBadgeEnabled(context, uid),
          "equippedFrameId" to profile.equippedFrameId,
          "friendCount" to friendCount,
          "followCount" to followCount,
          "followersCount" to followersCount,
          "visitorsCount" to profile.visitorsCount,
          "isCpConnected" to profile.isCpConnected,
          "cpPartnerName" to profile.cpPartnerName,
          "cpPartnerAvatarUri" to profile.cpPartnerAvatarUri,
          "isAgencyJoined" to profile.isAgencyJoined,
          "isAgencyOwner" to profile.isAgencyOwner,
          "agencyName" to profile.agencyName,
          "agencyLogoUri" to profile.agencyLogoUri,
          "agencyLevel" to profile.agencyLevel,
          "hostStatus" to profile.hostStatus,
          "agencyStatus" to profile.agencyStatus,
          "agencyId" to profile.agencyId,
          "assignedBadgeIds" to profile.assignedBadgeIds,
          "authProvider" to profile.authProvider,
          "authId" to profile.authId,
          "displayUserId" to profile.displayUserId,
          "maxPartySeats" to profile.maxPartySeats,
          "updatedAt" to System.currentTimeMillis()
        )
      )

      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context) ?: return
      val now = Timestamp.now()
      val payload = hashMapOf<String, Any?>(
        "userId" to profile.userId,
        "username" to profile.username,
        "gender" to profile.gender,
        "age" to profile.age,
        "birthDate" to profile.birthDate,
        "country" to profile.country,
        "countryFlag" to profile.countryFlag,
        "profileImageUri" to profile.profileImageUri,
        "backgroundImageUri" to profile.backgroundImageUri,
        "bio" to profile.bio,
        "userLevel" to profile.userLevel,
        "giftingExp" to getGiftingExp(context, uid),
        "levelBadge" to profile.levelBadge,
        "vipLevel" to profile.vipLevel,
        "svipLevel" to profile.vipLevel,
        "vipBadge" to profile.vipBadge,
        "totalRecharge" to profile.totalRecharge,
        "isVipEnabled" to profile.isVipEnabled,
        "isVipHidden" to profile.isVipHidden,
        "isVipEntranceEffectEnabled" to isVipEntranceEffectEnabled(context, uid),
        "isVipChatBadgeEnabled" to isVipChatBadgeEnabled(context, uid),
        "equippedFrameId" to profile.equippedFrameId,
        "friendCount" to friendCount,
        "followCount" to followCount,
        "followersCount" to followersCount,
        "visitorsCount" to profile.visitorsCount,
        "isCpConnected" to profile.isCpConnected,
        "cpPartnerName" to profile.cpPartnerName,
        "cpPartnerAvatarUri" to profile.cpPartnerAvatarUri,
        "isAgencyJoined" to profile.isAgencyJoined,
        "isAgencyOwner" to profile.isAgencyOwner,
        "agencyName" to profile.agencyName,
        "agencyLogoUri" to profile.agencyLogoUri,
        "agencyLevel" to profile.agencyLevel,
        "hostStatus" to profile.hostStatus,
        "agencyStatus" to profile.agencyStatus,
        "agencyId" to profile.agencyId,
        "assignedBadgeIds" to profile.assignedBadgeIds,
        "coins" to profile.coinBalance,
        "diamonds" to profile.diamondBalance,
        "beans" to profile.beansBalance,
        "authProvider" to profile.authProvider,
        "authId" to profile.authId,
        "displayUserId" to profile.displayUserId,
        "isGoldenId" to profile.isGoldenId,
        "isPanelAuthorized" to profile.isPanelAuthorized,
        "maxPartySeats" to profile.maxPartySeats,
        "updatedAt" to now
      )
      db.collection("users").document(uid).set(payload, SetOptions.merge())
        .addOnFailureListener { e ->
          Log.w("UserProfileStorage", "Firestore profile sync notice for $uid: ${e.message}")
        }
    } catch (e: Throwable) {
      Log.w("UserProfileStorage", "Error syncing profile to cloud: ${e.message}")
    }
  }

  fun cacheFirestoreProfile(context: Context, doc: DocumentSnapshot): UserFullProfile? {
    return try {
      if (!doc.exists()) return null
      val uid = (com.example.admin.repository.AdminFirestoreHelper.safeStr(doc, "userId") ?: doc.id).trim()
      if (uid.isBlank() || isLegacyDemoId(uid)) return null

      val helper = com.example.admin.repository.AdminFirestoreHelper
      val prefs = getPrefs(context)
      val prefix = userPrefix(uid)
      val editor = prefs.edit()

      helper.safeStr(doc, "username")?.takeIf { it.isNotBlank() }?.let {
        editor.putString(prefix + "username", sanitizeAndValidateUsername(it, "User_$uid"))
      }
      helper.safeStr(doc, "gender")?.takeIf { it.isNotBlank() }?.let {
        editor.putString(prefix + "gender", it)
      }
      helper.safeInt(doc, "age")?.let {
        editor.putInt(prefix + "age", it.coerceAtLeast(18))
      }
      helper.safeStr(doc, "birthDate")?.takeIf { it.isNotBlank() }?.let {
        editor.putString(prefix + "birth_date", it)
      }
      helper.safeStr(doc, "country")?.takeIf { it.isNotBlank() }?.let {
        editor.putString(prefix + "country", it)
      }
      helper.safeStr(doc, "countryFlag")?.takeIf { it.isNotBlank() }?.let {
        editor.putString(prefix + "flag", it)
      }
      helper.safeStr(doc, "bio")?.takeIf { it.isNotBlank() }?.let {
        editor.putString(prefix + "bio", it)
      }

      val existingProfileUri = prefs.getString(prefix + "profile_uri", null)
      val hasValidLocalAvatar = existingProfileUri?.startsWith("file://") == true &&
        java.io.File(existingProfileUri.removePrefix("file://")).let { it.exists() && it.length() > 0L }
      val cloudAvatar = helper.safeStr(doc, "profileImageUri")?.takeIf { it.isNotBlank() }
      if (cloudAvatar != null && !cloudAvatar.startsWith("file://") &&
        (cloudAvatar.startsWith("https://") || cloudAvatar.startsWith("http://") || cloudAvatar.startsWith("data:image/") || !hasValidLocalAvatar)
      ) {
        editor.putString(prefix + "profile_uri", cloudAvatar)
      }
      val existingBgUri = prefs.getString(prefix + "bg_uri", null)
      val hasValidLocalBg = existingBgUri?.startsWith("file://") == true &&
        java.io.File(existingBgUri.removePrefix("file://")).let { it.exists() && it.length() > 0L }
      val cloudBg = helper.safeStr(doc, "backgroundImageUri")?.takeIf { it.isNotBlank() }
      if (cloudBg != null && !cloudBg.startsWith("file://") &&
        (cloudBg.startsWith("https://") || cloudBg.startsWith("http://") || cloudBg.startsWith("data:image/") || !hasValidLocalBg)
      ) {
        editor.putString(prefix + "bg_uri", cloudBg)
      }

      val cloudLevel = helper.safeInt(doc, "userLevel")
      val cloudExp = helper.safeLong(doc, "giftingExp")
      if (cloudExp != null) {
        val resolvedLvl = LevelSystem.calculateLevel(cloudExp)
        editor.putLong(prefix + "gifting_exp", cloudExp)
        editor.putInt(prefix + "user_level", resolvedLvl)
        editor.putString(prefix + "level_badge", "Lv.$resolvedLvl")
      } else if (cloudLevel != null) {
        val clamped = cloudLevel.coerceIn(1, 50)
        editor.putInt(prefix + "user_level", clamped)
        editor.putString(prefix + "level_badge", "Lv.$clamped")
      }

      helper.safeStr(doc, "friendCount")?.let { editor.putString(prefix + "friend_count", it) }
      helper.safeStr(doc, "followCount")?.let { editor.putString(prefix + "follow_count", it) }
      helper.safeStr(doc, "followersCount")?.let { editor.putString(prefix + "followers_count", it) }
      helper.safeStr(doc, "visitorsCount")?.let { editor.putString(prefix + "visitors_count", it) }

      helper.safeBool(doc, "isCpConnected")?.let { editor.putBoolean(prefix + "cp_connected", it) }
      helper.safeStr(doc, "cpPartnerName")?.let { editor.putString(prefix + "cp_partner_name", it) }
      helper.safeStr(doc, "cpPartnerAvatarUri")?.let { editor.putString(prefix + "cp_partner_avatar", it) }

      helper.safeBool(doc, "isAgencyJoined")?.let { editor.putBoolean(prefix + "agency_joined", it) }
      helper.safeBool(doc, "isAgencyOwner")?.let { editor.putBoolean(prefix + "agency_owner", it) }
      helper.safeStr(doc, "agencyName")?.let { editor.putString(prefix + "agency_name", it) }
      helper.safeStr(doc, "agencyLogoUri")?.let { editor.putString(prefix + "agency_logo", it) }
      helper.safeStr(doc, "agencyLevel")?.let { editor.putString(prefix + "agency_level", it) }
      helper.safeStr(doc, "hostStatus")?.let { editor.putString(prefix + "host_status", it) }
      helper.safeStr(doc, "agencyStatus")?.let { editor.putString(prefix + "agency_status", it) }
      helper.safeStr(doc, "agencyId")?.let { editor.putString(prefix + "agency_id", it) }
      helper.safeStr(doc, "authProvider")?.let { editor.putString(prefix + "auth_provider", it) }
      helper.safeStr(doc, "authId")?.let { editor.putString(prefix + "auth_id", it) }

      helper.safeLong(doc, "coins")?.let { remoteCoins ->
        editor.putLong(prefix + "coin_balance", remoteCoins.coerceAtLeast(0L))
      }
      helper.safeLong(doc, "diamonds")?.let { remoteDiamonds ->
        editor.putLong(prefix + "diamond_balance", remoteDiamonds.coerceAtLeast(0L))
      }
      helper.safeLong(doc, "beans")?.let { remoteBeans ->
        editor.putLong(prefix + "beans_balance", remoteBeans.coerceAtLeast(0L))
      }

      val remoteTotalRecharge = helper.safeLong(doc, "totalRecharge")
      val cloudVipLevel = helper.safeInt(doc, "vipLevel") ?: helper.safeInt(doc, "svipLevel")
      val resolvedRecharge = when {
        remoteTotalRecharge != null -> remoteTotalRecharge.coerceAtLeast(0L)
        cloudVipLevel != null && cloudVipLevel in 1..10 -> {
          val minForTier = VipSystem.getTierThreshold(cloudVipLevel)
          maxOf(prefs.getLong(prefix + "total_recharge", 0L), minForTier)
        }
        else -> null
      }
      if (resolvedRecharge != null) {
        editor.putLong(prefix + "total_recharge", resolvedRecharge)
      }
      val effectiveRecharge = resolvedRecharge ?: prefs.getLong(prefix + "total_recharge", 0L)
      val resolvedVipFromRecharge = VipSystem.calculateVIPLevel(effectiveRecharge)
      val finalVipLevel = maxOf(resolvedVipFromRecharge, (cloudVipLevel ?: 0).coerceIn(0, 10))
      if (resolvedRecharge != null || cloudVipLevel != null) {
        editor.putInt(prefix + "vip_level", finalVipLevel)
        editor.putString(prefix + "vip_badge", if (finalVipLevel > 0) "VIP $finalVipLevel" else "None")
      }
      helper.safeStr(doc, "vipBadge")?.let { editor.putString(prefix + "vip_badge", it) }
      helper.safeBool(doc, "isVipEnabled")?.let { editor.putBoolean(prefix + "vip_enabled", it) }
      helper.safeBool(doc, "isVipHidden")?.let { editor.putBoolean(prefix + "vip_hidden", it) }
      helper.safeBool(doc, "isVipEntranceEffectEnabled")?.let { editor.putBoolean(prefix + "vip_entrance_effect_enabled", it) }
      helper.safeBool(doc, "isVipChatBadgeEnabled")?.let { editor.putBoolean(prefix + "vip_chat_badge_enabled", it) }
      helper.safeStr(doc, "displayUserId")?.takeIf { it.isNotBlank() }?.let { customPid ->
        editor.putString(prefix + "display_user_id", customPid.trim())
        if (!customPid.trim().equals(uid, ignoreCase = true)) {
          editor.putString("pid_to_uid_${customPid.trim().lowercase()}", uid)
        }
      }
      helper.safeBool(doc, "isGoldenId")?.let { editor.putBoolean(prefix + "is_golden_id", it) }
      helper.safeBool(doc, "isPanelAuthorized")?.let { editor.putBoolean(prefix + "panel_authorized", it) }
      helper.safeInt(doc, "maxPartySeats")?.let { seats ->
        editor.putInt(prefix + "max_party_seats", if (seats >= 32) 32 else 16)
      }

      if (doc.contains("assignedBadgeIds")) {
        val badgeList = helper.safeStringList(doc, "assignedBadgeIds")
        val jsonArr = JSONArray()
        badgeList.forEach { jsonArr.put(it) }
        editor.putString(KEY_USER_BADGES_PREFIX + uid, jsonArr.toString())
      }

      editor.apply()

      val resolvedVipAfterSync = maxOf(
        VipSystem.calculateVIPLevel(getTotalRecharge(context, uid)),
        (cloudVipLevel ?: 0).coerceIn(0, 10)
      )
      if (resolvedVipAfterSync in 1..10) {
        StoreCenterStorage.reconcileSvipFrameTier(context, resolvedVipAfterSync, uid)
      }

      val cloudFrameId = helper.safeStr(doc, "equippedFrameId")?.trim()
      if (cloudFrameId != null) {
        if (cloudFrameId.isBlank() || cloudFrameId.equals("NONE", ignoreCase = true)) {
          if (StoreCenterStorage.getEquippedItemId(context, "FRAME", uid) != null) {
            StoreCenterStorage.unequipItemLocalOnly(context, "FRAME", uid)
          }
        } else {
          StoreCenterStorage.applyRemoteEquippedId(context, "FRAME", cloudFrameId, uid)
        }
      }

      val currentActive = prefs.getString(KEY_ACTIVE_USER_ID, null)
      if (uid == currentActive && cloudLevel != null) {
        _userLevelFlow.value = cloudLevel.coerceIn(1, 50)
      }
      notifyProfileUpdated()
      getProfileForUser(context, uid)
    } catch (t: Throwable) {
      Log.w("UserProfileStorage", "Error caching Firestore profile: ${t.message}")
      null
    }
  }

  fun cacheRtdbProfile(context: Context, userId: String, map: Map<String, Any?>): UserFullProfile? {
    return try {
      val uid = (map["userId"]?.toString()?.takeIf { it.isNotBlank() } ?: userId).trim()
      if (uid.isBlank() || isLegacyDemoId(uid)) return null
      val prefs = getPrefs(context)
      val prefix = userPrefix(uid)
      val editor = prefs.edit()

      (map["username"] as? String)?.takeIf { it.isNotBlank() }?.let {
        editor.putString(prefix + "username", sanitizeAndValidateUsername(it, "User_$uid"))
      }
      (map["gender"] as? String)?.takeIf { it.isNotBlank() }?.let { editor.putString(prefix + "gender", it) }
      (map["age"] as? Number)?.toInt()?.let { editor.putInt(prefix + "age", it.coerceAtLeast(18)) }
      (map["birthDate"] as? String)?.takeIf { it.isNotBlank() }?.let { editor.putString(prefix + "birth_date", it) }
      (map["country"] as? String)?.takeIf { it.isNotBlank() }?.let { editor.putString(prefix + "country", it) }
      (map["countryFlag"] as? String)?.takeIf { it.isNotBlank() }?.let { editor.putString(prefix + "flag", it) }
      (map["bio"] as? String)?.takeIf { it.isNotBlank() }?.let { editor.putString(prefix + "bio", it) }

      val existingProfileUri = prefs.getString(prefix + "profile_uri", null)
      val hasValidLocalAvatar = existingProfileUri?.startsWith("file://") == true &&
        java.io.File(existingProfileUri.removePrefix("file://")).let { it.exists() && it.length() > 0L }
      val cloudAvatar = (map["profileImageUri"] as? String)?.takeIf { it.isNotBlank() }
      if (cloudAvatar != null && !cloudAvatar.startsWith("file://") &&
        (cloudAvatar.startsWith("https://") || cloudAvatar.startsWith("http://") || cloudAvatar.startsWith("data:image/") || !hasValidLocalAvatar)
      ) {
        editor.putString(prefix + "profile_uri", cloudAvatar)
      }
      val existingBgUri = prefs.getString(prefix + "bg_uri", null)
      val hasValidLocalBg = existingBgUri?.startsWith("file://") == true &&
        java.io.File(existingBgUri.removePrefix("file://")).let { it.exists() && it.length() > 0L }
      val cloudBg = (map["backgroundImageUri"] as? String)?.takeIf { it.isNotBlank() }
      if (cloudBg != null && !cloudBg.startsWith("file://") &&
        (cloudBg.startsWith("https://") || cloudBg.startsWith("http://") || cloudBg.startsWith("data:image/") || !hasValidLocalBg)
      ) {
        editor.putString(prefix + "bg_uri", cloudBg)
      }

      val cloudLevel = (map["userLevel"] as? Number)?.toInt()
      val cloudExp = (map["giftingExp"] as? Number)?.toLong()
      if (cloudExp != null) {
        val resolvedLvl = LevelSystem.calculateLevel(cloudExp)
        editor.putLong(prefix + "gifting_exp", cloudExp)
        editor.putInt(prefix + "user_level", resolvedLvl)
        editor.putString(prefix + "level_badge", "Lv.$resolvedLvl")
      } else if (cloudLevel != null) {
        val clamped = cloudLevel.coerceIn(1, 50)
        editor.putInt(prefix + "user_level", clamped)
        editor.putString(prefix + "level_badge", "Lv.$clamped")
      }

      map["friendCount"]?.toString()?.let { editor.putString(prefix + "friend_count", it) }
      map["followCount"]?.toString()?.let { editor.putString(prefix + "follow_count", it) }
      map["followersCount"]?.toString()?.let { editor.putString(prefix + "followers_count", it) }
      map["visitorsCount"]?.toString()?.let { editor.putString(prefix + "visitors_count", it) }
      (map["isCpConnected"] as? Boolean)?.let { editor.putBoolean(prefix + "cp_connected", it) }
      (map["cpPartnerName"] as? String)?.let { editor.putString(prefix + "cp_partner_name", it) }
      (map["cpPartnerAvatarUri"] as? String)?.let { editor.putString(prefix + "cp_partner_avatar", it) }
      (map["isAgencyJoined"] as? Boolean)?.let { editor.putBoolean(prefix + "agency_joined", it) }
      (map["isAgencyOwner"] as? Boolean)?.let { editor.putBoolean(prefix + "agency_owner", it) }
      (map["agencyName"] as? String)?.let { editor.putString(prefix + "agency_name", it) }
      (map["agencyLogoUri"] as? String)?.let { editor.putString(prefix + "agency_logo", it) }
      (map["agencyLevel"] as? String)?.let { editor.putString(prefix + "agency_level", it) }
      (map["hostStatus"] as? String)?.let { editor.putString(prefix + "host_status", it) }
      (map["agencyStatus"] as? String)?.let { editor.putString(prefix + "agency_status", it) }
      (map["agencyId"] as? String)?.let { editor.putString(prefix + "agency_id", it) }
      (map["authProvider"] as? String)?.let { editor.putString(prefix + "auth_provider", it) }
      (map["authId"] as? String)?.let { editor.putString(prefix + "auth_id", it) }

      (map["coins"] as? Number)?.toLong()?.let { editor.putLong(prefix + "coin_balance", it.coerceAtLeast(0L)) }
      (map["diamonds"] as? Number)?.toLong()?.let { editor.putLong(prefix + "diamond_balance", it.coerceAtLeast(0L)) }
      (map["beans"] as? Number)?.toLong()?.let { editor.putLong(prefix + "beans_balance", it.coerceAtLeast(0L)) }

      val remoteTotalRecharge = (map["totalRecharge"] as? Number)?.toLong()
      val cloudVipLevel = (map["vipLevel"] as? Number)?.toInt() ?: (map["svipLevel"] as? Number)?.toInt()
      val resolvedRecharge = when {
        remoteTotalRecharge != null -> remoteTotalRecharge.coerceAtLeast(0L)
        cloudVipLevel != null && cloudVipLevel in 1..10 ->
          maxOf(prefs.getLong(prefix + "total_recharge", 0L), VipSystem.getTierThreshold(cloudVipLevel))
        else -> null
      }
      if (resolvedRecharge != null) editor.putLong(prefix + "total_recharge", resolvedRecharge)
      val effectiveRecharge = resolvedRecharge ?: prefs.getLong(prefix + "total_recharge", 0L)
      val finalVipLevel = maxOf(VipSystem.calculateVIPLevel(effectiveRecharge), (cloudVipLevel ?: 0).coerceIn(0, 10))
      if (resolvedRecharge != null || cloudVipLevel != null) {
        editor.putInt(prefix + "vip_level", finalVipLevel)
        editor.putString(prefix + "vip_badge", if (finalVipLevel > 0) "VIP $finalVipLevel" else "None")
      }
      (map["vipBadge"] as? String)?.let { editor.putString(prefix + "vip_badge", it) }
      (map["isVipEnabled"] as? Boolean)?.let { editor.putBoolean(prefix + "vip_enabled", it) }
      (map["isVipHidden"] as? Boolean)?.let { editor.putBoolean(prefix + "vip_hidden", it) }
      (map["isVipEntranceEffectEnabled"] as? Boolean)?.let { editor.putBoolean(prefix + "vip_entrance_effect_enabled", it) }
      (map["isVipChatBadgeEnabled"] as? Boolean)?.let { editor.putBoolean(prefix + "vip_chat_badge_enabled", it) }
      (map["displayUserId"] as? String)?.takeIf { it.isNotBlank() }?.let { customPid ->
        editor.putString(prefix + "display_user_id", customPid.trim())
        if (!customPid.trim().equals(uid, ignoreCase = true)) {
          editor.putString("pid_to_uid_${customPid.trim().lowercase()}", uid)
        }
      }
      (map["isGoldenId"] as? Boolean)?.let { editor.putBoolean(prefix + "is_golden_id", it) }
      (map["isPanelAuthorized"] as? Boolean)?.let { editor.putBoolean(prefix + "panel_authorized", it) }
      (map["maxPartySeats"] as? Number)?.toInt()?.let { seats ->
        editor.putInt(prefix + "max_party_seats", if (seats >= 32) 32 else 16)
      }
      val rawBadges = when (val bVal = map["assignedBadgeIds"]) {
        is List<*> -> bVal.mapNotNull { it?.toString()?.takeIf { s -> s.isNotBlank() } }
        is Map<*, *> -> bVal.values.mapNotNull { item ->
          when (item) {
            is String -> item.takeIf { it.isNotBlank() }
            is Map<*, *> -> item["grantId"]?.toString()?.takeIf { it.isNotBlank() }
            else -> null
          }
        }
        else -> null
      }
      if (rawBadges != null) {
        val jsonArr = JSONArray()
        rawBadges.forEach { jsonArr.put(it) }
        editor.putString(KEY_USER_BADGES_PREFIX + uid, jsonArr.toString())
      }

      editor.apply()

      val resolvedVipAfterSync = maxOf(
        VipSystem.calculateVIPLevel(getTotalRecharge(context, uid)),
        (cloudVipLevel ?: 0).coerceIn(0, 10)
      )
      if (resolvedVipAfterSync in 1..10) {
        StoreCenterStorage.reconcileSvipFrameTier(context, resolvedVipAfterSync, uid)
      }
      val cloudFrameId = (map["equippedFrameId"] as? String)?.trim()
      if (cloudFrameId != null) {
        if (cloudFrameId.isBlank() || cloudFrameId.equals("NONE", ignoreCase = true)) {
          StoreCenterStorage.unequipItemLocalOnly(context, "FRAME", uid)
        } else {
          StoreCenterStorage.applyRemoteEquippedId(context, "FRAME", cloudFrameId, uid)
        }
      }
      val cloudVehicleId = (map["equippedVehicleId"] as? String)?.trim()
      if (!cloudVehicleId.isNullOrBlank() && !cloudVehicleId.equals("NONE", ignoreCase = true)) {
        StoreCenterStorage.applyRemoteEquippedId(context, "VEHICLE", cloudVehicleId, uid)
      }
      val cloudBubbleId = (map["equippedBubbleId"] as? String)?.trim()
      if (!cloudBubbleId.isNullOrBlank() && !cloudBubbleId.equals("NONE", ignoreCase = true)) {
        StoreCenterStorage.applyRemoteEquippedId(context, "BUBBLE", cloudBubbleId, uid)
      }

      val currentActive = prefs.getString(KEY_ACTIVE_USER_ID, null)
      if (uid == currentActive && cloudLevel != null) {
        _userLevelFlow.value = cloudLevel.coerceIn(1, 50)
      }
      notifyProfileUpdated()
      getProfileForUser(context, uid)
    } catch (t: Throwable) {
      Log.w("UserProfileStorage", "Error caching RTDB profile: ${t.message}")
      null
    }
  }

  fun fetchUserProfileFromFirestore(
    context: Context,
    userId: String,
    onLoaded: ((UserFullProfile) -> Unit)? = null
  ) {
    val uid = userId.trim()
    if (uid.isBlank() || isLegacyDemoId(uid)) return
    try {
      val rtdbRef = com.example.firebase.FirebaseServiceBridge.rtdbRef(context, "users/$uid")
      if (rtdbRef != null) {
        rtdbRef.addListenerForSingleValueEvent(object : com.google.firebase.database.ValueEventListener {
          @Suppress("UNCHECKED_CAST")
          override fun onDataChange(snapshot: com.google.firebase.database.DataSnapshot) {
            val map = snapshot.value as? Map<String, Any?>
            if (map != null) {
              val cached = cacheRtdbProfile(context, uid, map) ?: getProfileForUser(context, uid)
              onLoaded?.invoke(cached)
              return
            }
            fetchUserProfileFromFirestoreFallback(context, uid, onLoaded)
          }

          override fun onCancelled(error: com.google.firebase.database.DatabaseError) {
            fetchUserProfileFromFirestoreFallback(context, uid, onLoaded)
          }
        })
        return
      }
      fetchUserProfileFromFirestoreFallback(context, uid, onLoaded)
    } catch (_: Throwable) {
      onLoaded?.invoke(getProfileForUser(context, uid))
    }
  }

  private fun fetchUserProfileFromFirestoreFallback(
    context: Context,
    uid: String,
    onLoaded: ((UserFullProfile) -> Unit)?
  ) {
    try {
      val db = com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
      if (db == null) {
        onLoaded?.invoke(getProfileForUser(context, uid))
        return
      }
      db.collection("users").document(uid).get()
        .addOnSuccessListener { doc ->
          val cached = try {
            cacheFirestoreProfile(context, doc)
          } catch (_: Throwable) {
            null
          } ?: getProfileForUser(context, uid)
          onLoaded?.invoke(cached)
        }
        .addOnFailureListener {
          onLoaded?.invoke(getProfileForUser(context, uid))
        }
    } catch (_: Throwable) {
      onLoaded?.invoke(getProfileForUser(context, uid))
    }
  }

  fun observeUserProfileFromFirestore(
    context: Context,
    userId: String,
    onUpdated: (UserFullProfile) -> Unit
  ): ListenerRegistration? {
    val uid = userId.trim()
    if (uid.isBlank() || isLegacyDemoId(uid) || isGuestUser(context, uid)) return null
    if (!com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)) return null
    val stopRtdb = com.example.firebase.FirebaseServiceBridge.observeUserProfileInRtdb(context, uid) { map ->
      val cached = cacheRtdbProfile(context, uid, map)
      if (cached != null) {
        onUpdated(cached)
      }
    }
    val firestoreReg = try {
      com.example.admin.repository.AdminFirestoreHelper.openNamedFirestore(context)
        ?.collection("users")?.document(uid)
        ?.addSnapshotListener { doc, error ->
          try {
            if (error != null || doc == null || !doc.exists()) return@addSnapshotListener
            val cached = cacheFirestoreProfile(context, doc)
            if (cached != null) {
              onUpdated(cached)
            }
          } catch (t: Throwable) {
            Log.w("UserProfileStorage", "Profile snapshot notice for $uid: ${t.message}")
          }
        }
    } catch (_: Throwable) {
      null
    }
    return ListenerRegistration {
      try { stopRtdb() } catch (_: Throwable) {}
      try { firestoreReg?.remove() } catch (_: Throwable) {}
    }
  }

  fun getSearchableUsers(context: Context, query: String = ""): List<UserFullProfile> {
    val allIds = mutableSetOf<String>()
    val active = getActiveUserId(context)
    if (!isLegacyDemoId(active)) allIds.add(active)
    try {
      val prefs = getPrefs(context)
      val mapStr = prefs.getString(KEY_ACCOUNTS_MAP, "{}") ?: "{}"
      val json = JSONObject(mapStr)
      val keys = json.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val uid = json.optString(k)
        if (uid.isNotBlank() && !isLegacyDemoId(uid)) allIds.add(uid)
      }
    } catch (_: Exception) { }

    val cleanQuery = query.trim().lowercase()
    return allIds.map { getProfileForUser(context, it) }
      .filter { profile ->
        if (cleanQuery.isEmpty()) true
        else {
          profile.userId.lowercase().contains(cleanQuery) ||
            profile.displayUserId.lowercase().contains(cleanQuery) ||
            profile.username.lowercase().contains(cleanQuery)
        }
      }
  }

  /**
   * Owner/Authorized Staff grants Agency Portal directly to a user ID with agency name and gallery logo.
   */
  fun grantAgencyPortalForUser(
    context: Context,
    targetUserId: String,
    agencyName: String,
    logoUri: String?,
    country: String = "Bangladesh",
    parentOfficialPNumber: String = ""
  ) {
    val uid = targetUserId.trim()
    if (uid.isBlank()) return
    val persistedLogo = if (!logoUri.isNullOrBlank()) {
      DynamicBannerStorage.copyUriToInternalStorage(context, logoUri, "agency_logo_$uid")
    } else null
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val editor = prefs.edit()
      .putBoolean(prefix + "agency_permission", true)
      .putBoolean(prefix + "agency_owner", true)
      .putBoolean(prefix + "agency_joined", true)
      .putString(prefix + "agency_status", "active")
      .putString(prefix + "agency_id", uid)
      .putString(prefix + "agency_name", agencyName.trim())
    if (!persistedLogo.isNullOrBlank()) {
      editor.putString(prefix + "agency_logo", persistedLogo)
    }
    editor.apply()

    val normalizedCountry = country.ifBlank { "Bangladesh" }
    val resolvedFlag = when {
      normalizedCountry.equals("India", ignoreCase = true) -> "🇮🇳"
      normalizedCountry.equals("Pakistan", ignoreCase = true) -> "🇵🇰"
      normalizedCountry.equals("Nepal", ignoreCase = true) -> "🇳🇵"
      normalizedCountry.equals("Saudi Arabia", ignoreCase = true) -> "🇸🇦"
      normalizedCountry.equals("UAE", ignoreCase = true) -> "🇦🇪"
      else -> "🇧🇩"
    }
    SocialAgencyStorage.createOrUpdateAgency(
      context = context,
      agencyId = uid,
      agencyName = agencyName.trim(),
      ownerUid = uid,
      ownerPid = uid,
      ownerName = getProfileForUser(context, uid).username,
      country = normalizedCountry,
      countryFlag = resolvedFlag,
      logoUrl = persistedLogo,
      parentOfficialPNumber = parentOfficialPNumber.takeIf { it.isNotBlank() }
    )
    notifyProfileUpdated()
  }

  fun setUserBanDetails(
    context: Context,
    targetUserId: String,
    isBanned: Boolean,
    durationLabel: String = "Permanent",
    expiresAtMs: Long = -1L,
    deviceBanId: String = "",
    reason: String = ""
  ) {
    val uid = targetUserId.trim()
    if (uid.isBlank()) return
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    prefs.edit()
      .putBoolean(prefix + "is_banned", isBanned)
      .putString(prefix + "ban_duration_label", durationLabel)
      .putLong(prefix + "ban_expires_ms", expiresAtMs)
      .putString(prefix + "ban_device_id", deviceBanId.trim())
      .putString(prefix + "ban_reason", reason.trim())
      .apply()
    if (deviceBanId.isNotBlank()) {
      prefs.edit().putBoolean("device_banned_${deviceBanId.trim()}", isBanned).apply()
    }
    notifyProfileUpdated()
  }

  fun isUserCurrentlyBanned(context: Context, userId: String): Boolean {
    val uid = userId.trim()
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val banned = prefs.getBoolean(prefix + "is_banned", false)
    if (!banned) return false
    val expires = prefs.getLong(prefix + "ban_expires_ms", -1L)
    if (expires > 0L && System.currentTimeMillis() > expires) {
      setUserBanDetails(context, uid, false, "", -1L, "", "")
      return false
    }
    return true
  }

  fun getUserBanSummary(context: Context, userId: String): String {
    val uid = userId.trim()
    if (!isUserCurrentlyBanned(context, uid)) return ""
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val label = prefs.getString(prefix + "ban_duration_label", "Permanent").orEmpty()
    val reason = prefs.getString(prefix + "ban_reason", "").orEmpty()
    return if (reason.isBlank()) label else "$label ($reason)"
  }

  fun recordUserLoginEvent(context: Context, userId: String) {
    val uid = userId.trim()
    if (uid.isBlank()) return
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val now = System.currentTimeMillis()
    val first = prefs.getLong(prefix + "first_seen_ms", 0L)
    val editor = prefs.edit().putLong(prefix + "last_login_ms", now)
    if (first <= 0L) editor.putLong(prefix + "first_seen_ms", now)
    editor.apply()
  }

  fun getUserLoginTimestamps(context: Context, userId: String): Pair<Long, Long> {
    val uid = userId.trim()
    val prefs = getPrefs(context)
    val prefix = userPrefix(uid)
    val now = System.currentTimeMillis()
    val first = prefs.getLong(prefix + "first_seen_ms", now)
    val last = prefs.getLong(prefix + "last_login_ms", now)
    return first to last
  }
}

