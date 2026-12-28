package com.example.ui.storage

/**
 * Mathematical Level Progression System (Level 1 to Level 50)
 *
 * PROGRESSION IS DRIVEN EXCLUSIVELY BY GIFTING (Not Top-Up / Recharge).
 * Authentic User Requirements Table:
 * Level 01: 0
 * Level 02: 100K (100,000)
 * Level 03: 300K (300,000)
 * Level 04: 700K (700,000)
 * Level 05: 1.2M (1,200,000)
 * Level 06: 1.8M (1,800,000)
 * Level 07: 2.5M (2,500,000)
 * Level 08: 3.3M (3,300,000)
 * Level 09: 4.2M (4,200,000)
 * Level 10: 5.2M (5,200,000)
 * Level 11: 5.7M (5,700,000)
 * Level 12: 6.2M (6,200,000)
 * Level 13: 6.8M (6,800,000)
 * Level 14: 7.5M (7,500,000)
 * Level 15: 8.2M (8,200,000)
 * Level 16: 9M (9,000,000)
 * Level 17: 9.8M (9,800,000)
 * Level 18: 10.8M (10,800,000)
 * Level 19: 11.8M (11,800,000)
 * Level 20: 12.9M (12,900,000)
 * Level 21: 14.2M (14,200,000)
 * Level 22: 15.5M (15,500,000)
 * Level 23: 17M (17,000,000)
 * Level 24: 18.7M (18,700,000)
 * Level 25: 20.4M (20,400,000)
 * Level 26: 22.4M (22,400,000)
 * Level 27: 24.5M (24,500,000)
 * Level 28: 26.9M (26,900,000)
 * Level 29: 29.4M (29,400,000)
 * Level 30: 32.2M (32,200,000)
 * Level 31: 35.3M (35,300,000)
 * Level 32: 38.7M (38,700,000)
 * Level 33: 42.4M (42,400,000)
 * Level 34: 46.5M (46,500,000)
 * Level 35: 50.9M (50,900,000)
 * Level 36: 55.8M (55,800,000)
 * Level 37: 61.1M (61,100,000)
 * Level 38: 66.9M (66,900,000)
 * Level 39: 73.3M (73,300,000)
 * Level 40: 80.3M (80,300,000)
 * Level 41: 88M (88,000,000)
 * Level 42: 96.4M (96,400,000)
 * Level 43: 105.6M (105,600,000)
 * Level 44: 115.7M (115,700,000)
 * Level 45: 126.7M (126,700,000)
 * Level 46: 138.8M (138,800,000)
 * Level 47: 152.1M (152,100,000)
 * Level 48: 166.6M (166,600,000)
 * Level 49: 182.6M (182,600,000)
 * Level 50: 200M (200,000,000)
 */
data class LevelProgressInfo(
  val currentLevel: Int,
  val currentCoins: Long,
  val nextLevel: Int,
  val coinsRequiredForNextLevel: Long,
  val progressRatio: Float,
  val coinsRemaining: Long,
  val rewards: List<String>
)

data class LevelTier(
  val level: Int,
  val requiredCoins: Long,
  val title: String,
  val perks: String,
  val badgeEmoji: String,
  val isUnlocked: Boolean,
  val badgeDrawableRes: Int = LevelSystem.getLevelBadgeDrawableRes(level)
)

object LevelSystem {
  const val MIN_LEVEL = 1
  const val MAX_LEVEL = 50

  /**
   * The exact 50-level milestone requirements specified by user.
   * Index matches level number (1 to 50).
   */
  val LEVEL_REQUIREMENTS = longArrayOf(
    0L,               // Index 0 unused
    0L,               // Level 01: 0
    100_000L,         // Level 02: 100K
    300_000L,         // Level 03: 300K
    700_000L,         // Level 04: 700K
    1_200_000L,       // Level 05: 1.2M
    1_800_000L,       // Level 06: 1.8M
    2_500_000L,       // Level 07: 2.5M
    3_300_000L,       // Level 08: 3.3M
    4_200_000L,       // Level 09: 4.2M
    5_200_000L,       // Level 10: 5.2M
    5_700_000L,       // Level 11: 5.7M
    6_200_000L,       // Level 12: 6.2M
    6_800_000L,       // Level 13: 6.8M
    7_500_000L,       // Level 14: 7.5M
    8_200_000L,       // Level 15: 8.2M
    9_000_000L,       // Level 16: 9M
    9_800_000L,       // Level 17: 9.8M
    10_800_000L,      // Level 18: 10.8M
    11_800_000L,      // Level 19: 11.8M
    12_900_000L,      // Level 20: 12.9M
    14_200_000L,      // Level 21: 14.2M
    15_500_000L,      // Level 22: 15.5M
    17_000_000L,      // Level 23: 17M
    18_700_000L,      // Level 24: 18.7M
    20_400_000L,      // Level 25: 20.4M
    22_400_000L,      // Level 26: 22.4M
    24_500_000L,      // Level 27: 24.5M
    26_900_000L,      // Level 28: 26.9M
    29_400_000L,      // Level 29: 29.4M
    32_200_000L,      // Level 30: 32.2M
    35_300_000L,      // Level 31: 35.3M
    38_700_000L,      // Level 32: 38.7M
    42_400_000L,      // Level 33: 42.4M
    46_500_000L,      // Level 34: 46.5M
    50_900_000L,      // Level 35: 50.9M
    55_800_000L,      // Level 36: 55.8M
    61_100_000L,      // Level 37: 61.1M
    66_900_000L,      // Level 38: 66.9M
    73_300_000L,      // Level 39: 73.3M
    80_300_000L,      // Level 40: 80.3M
    88_000_000L,      // Level 41: 88M
    96_400_000L,      // Level 42: 96.4M
    105_600_000L,     // Level 43: 105.6M
    115_700_000L,     // Level 44: 115.7M
    126_700_000L,     // Level 45: 126.7M
    138_800_000L,     // Level 46: 138.8M
    152_100_000L,     // Level 47: 152.1M
    166_600_000L,     // Level 48: 166.6M
    182_600_000L,     // Level 49: 182.6M
    200_000_000L      // Level 50: 200M
  )

  /**
   * Returns the exact authentic drawable resource for levels 1 to 50 from user assets.
   */
  fun getLevelBadgeDrawableRes(level: Int): Int {
    val clamped = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
    return when (clamped) {
      1 -> com.erlive.app.R.drawable.badge_level_1
      2 -> com.erlive.app.R.drawable.badge_level_2
      3 -> com.erlive.app.R.drawable.badge_level_3
      4 -> com.erlive.app.R.drawable.badge_level_4
      5 -> com.erlive.app.R.drawable.badge_level_5
      6 -> com.erlive.app.R.drawable.badge_level_6
      7 -> com.erlive.app.R.drawable.badge_level_7
      8 -> com.erlive.app.R.drawable.badge_level_8
      9 -> com.erlive.app.R.drawable.badge_level_9
      10 -> com.erlive.app.R.drawable.badge_level_10
      11 -> com.erlive.app.R.drawable.badge_level_11
      12 -> com.erlive.app.R.drawable.badge_level_12
      13 -> com.erlive.app.R.drawable.badge_level_13
      14 -> com.erlive.app.R.drawable.badge_level_14
      15 -> com.erlive.app.R.drawable.badge_level_15
      16 -> com.erlive.app.R.drawable.badge_level_16
      17 -> com.erlive.app.R.drawable.badge_level_17
      18 -> com.erlive.app.R.drawable.badge_level_18
      19 -> com.erlive.app.R.drawable.badge_level_19
      20 -> com.erlive.app.R.drawable.badge_level_20
      21 -> com.erlive.app.R.drawable.badge_level_21
      22 -> com.erlive.app.R.drawable.badge_level_22
      23 -> com.erlive.app.R.drawable.badge_level_23
      24 -> com.erlive.app.R.drawable.badge_level_24
      25 -> com.erlive.app.R.drawable.badge_level_25
      26 -> com.erlive.app.R.drawable.badge_level_26
      27 -> com.erlive.app.R.drawable.badge_level_27
      28 -> com.erlive.app.R.drawable.badge_level_28
      29 -> com.erlive.app.R.drawable.badge_level_29
      30 -> com.erlive.app.R.drawable.badge_level_30
      31 -> com.erlive.app.R.drawable.badge_level_31
      32 -> com.erlive.app.R.drawable.badge_level_32
      33 -> com.erlive.app.R.drawable.badge_level_33
      34 -> com.erlive.app.R.drawable.badge_level_34
      35 -> com.erlive.app.R.drawable.badge_level_35
      36 -> com.erlive.app.R.drawable.badge_level_36
      37 -> com.erlive.app.R.drawable.badge_level_37
      38 -> com.erlive.app.R.drawable.badge_level_38
      39 -> com.erlive.app.R.drawable.badge_level_39
      40 -> com.erlive.app.R.drawable.badge_level_40
      41 -> com.erlive.app.R.drawable.badge_level_41
      42 -> com.erlive.app.R.drawable.badge_level_42
      43 -> com.erlive.app.R.drawable.badge_level_43
      44 -> com.erlive.app.R.drawable.badge_level_44
      45 -> com.erlive.app.R.drawable.badge_level_45
      46 -> com.erlive.app.R.drawable.badge_level_46
      47 -> com.erlive.app.R.drawable.badge_level_47
      48 -> com.erlive.app.R.drawable.badge_level_48
      49 -> com.erlive.app.R.drawable.badge_level_49
      50 -> com.erlive.app.R.drawable.badge_level_50
      else -> com.erlive.app.R.drawable.badge_level_1
    }
  }

  /**
   * Required Gifting Points threshold to reach a given level.
   */
  fun requiredCoinsForLevel(level: Int): Long {
    val clamped = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
    return LEVEL_REQUIREMENTS[clamped]
  }

  fun getRequiredCoins(level: Int): Long = requiredCoinsForLevel(level)

  /**
   * Calculates user level (1 to 50) based on accumulated gifting points.
   * Progression occurs ONLY when sending gifts.
   */
  fun calculateLevel(points: Long): Int {
    if (points <= 0L) {
      return 1
    }
    for (lvl in MAX_LEVEL downTo MIN_LEVEL) {
      if (points >= LEVEL_REQUIREMENTS[lvl]) {
        return lvl
      }
    }
    return 1
  }

  fun getTierIndex(level: Int): Int {
    return when {
      level >= 50 -> 6
      level >= 41 -> 5
      level >= 31 -> 4
      level >= 21 -> 3
      level >= 11 -> 2
      else -> 1
    }
  }

  fun getTierName(level: Int): String {
    return when {
      level >= 50 -> "Supreme Sovereign"
      level >= 41 -> "Crimson Emperor"
      level >= 31 -> "Sunset Archduke"
      level >= 21 -> "Amethyst Overlord"
      level >= 11 -> "Sapphire Knight"
      else -> "Emerald Pioneer"
    }
  }

  fun getAllTiers(currentCoins: Long): List<LevelTier> {
    val currentLvl = calculateLevel(currentCoins)
    return (1..MAX_LEVEL).map { lvl ->
      val req = requiredCoinsForLevel(lvl)
      val unlocked = currentLvl >= lvl
      LevelTier(
        level = lvl,
        requiredCoins = req,
        title = getTierName(lvl),
        perks = "Level $lvl Official Privileges",
        badgeEmoji = "",
        isUnlocked = unlocked,
        badgeDrawableRes = getLevelBadgeDrawableRes(lvl)
      )
    }
  }

  /**
   * Generates a full progress report for the given gifting points amount.
   */
  fun getProgressInfo(coins: Long): LevelProgressInfo {
    val currentLvl = calculateLevel(coins)
    val nextLvl = (currentLvl + 1).coerceAtMost(MAX_LEVEL)
    val currentLevelReq = requiredCoinsForLevel(currentLvl)
    val nextLevelReq = if (currentLvl >= MAX_LEVEL) currentLevelReq else requiredCoinsForLevel(nextLvl)

    val progressRatio: Float
    val coinsRemaining: Long

    if (currentLvl >= MAX_LEVEL) {
      progressRatio = 1.0f
      coinsRemaining = 0L
    } else {
      val span = nextLevelReq - currentLevelReq
      val inLevel = (coins - currentLevelReq).coerceAtLeast(0L)
      progressRatio = if (span > 0) {
        (inLevel.toDouble() / span.toDouble()).toFloat().coerceIn(0f, 1f)
      } else {
        1.0f
      }
      coinsRemaining = (nextLevelReq - coins).coerceAtLeast(0L)
    }

    return LevelProgressInfo(
      currentLevel = currentLvl,
      currentCoins = coins,
      nextLevel = nextLvl,
      coinsRequiredForNextLevel = nextLevelReq,
      progressRatio = progressRatio,
      coinsRemaining = coinsRemaining,
      rewards = getRewardsForLevel(currentLvl)
    )
  }

  /**
   * Level Perks & Privileges configuration for Level 1 to Level 50.
   */
  fun getRewardsForLevel(level: Int): List<String> {
    return when {
      level >= 50 -> listOf(
        "Supreme Sovereign Avatar Halo",
        "Celestial Sovereign Entrance Animation",
        "Global Server Announcement Privilege",
        "100% Experience Boost Multiplier"
      )
      level >= 41 -> listOf(
        "Crimson Emperor Profile Crest",
        "Cyber Hypercar Entrance Animation",
        "Unlimited Megaphone Broadcast Rights",
        "Room Kick & Mute Immunity"
      )
      level >= 31 -> listOf(
        "Archduke Holographic Badge",
        "Phantom Neon Entrance Effect",
        "Glowing Chat Bubble Styling",
        "Audio Party Priority Seat Access"
      )
      level >= 21 -> listOf(
        "Amethyst Prestige Identity Badge",
        "Superbike Entrance Animation",
        "Streamer Spotlight Highlight",
        "Store Discount Privileges"
      )
      level >= 11 -> listOf(
        "Sapphire Noble Nameplate",
        "Cyan Entrance Flash Accent",
        "Special Chat Styling",
        "Level Exclusive Gift Access"
      )
      else -> listOf(
        "Emerald Identity Crest",
        "Standard Room Voice & Chat Access",
        "Daily Progression Privileges"
      )
    }
  }

  /**
   * Formats points / coin / diamond amounts cleanly in K / M compact notation.
   */
  fun formatCoins(amount: Long): String {
    return VipSystem.formatCoins(amount)
  }
}
