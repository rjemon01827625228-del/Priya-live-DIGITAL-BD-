package com.example.ui.storage

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import java.util.Locale

/**
 * VIP RECHARGE AUTO-UNLOCK SYSTEM
 *
 * VIP is NOT purchased separately.
 * VIP level is automatically unlocked according to the user's REAL recharge total.
 *
 * VIP Levels:
 * VIP 1  = 100,000 (100K)
 * VIP 2  = 200,000 (200K)
 * VIP 3  = 400,000 (400K)
 * VIP 4  = 800,000 (800K)
 * VIP 5  = 1,600,000 (1.6M)
 * VIP 6  = 3,200,000 (3.2M)
 * VIP 7  = 6,400,000 (6.4M)
 * VIP 8  = 12,800,000 (12.8M)
 * VIP 9  = 25,600,000 (25.6M)
 * VIP 10 = 51,200,000 (51.2M)
 */
data class VipTier(
  val level: Int,
  val requiredRecharge: Long,
  val title: String,
  val frameId: String,
  val frameName: String,
  val presetStyle: String,
  val badgeText: String,
  val benefits: List<String>
)

data class VerifiedRechargeResult(
  val amountAdded: Long,
  val newTotalRecharge: Long,
  val previousVip: Int,
  val currentVip: Int,
  val didLevelUpVip: Boolean
)

enum class SvipRewardType(val label: String, val storeCategory: String) {
  AVATAR_FRAME("Avatar Frame", "FRAME"),
  ENTRY_BANNER("Entry Banner", "ENTRY_BANNER"),
  NAMEPLATE("Chat Nameplate", "NAMEPLATE"),
  PROFILE_CARD("Profile Card", "PROFILE_CARD"),
  CREST_BADGE("Crest Badge", "CREST_BADGE")
}

data class SvipRewardItem(
  val id: String,
  val tierLevel: Int,
  val type: SvipRewardType,
  val name: String,
  val description: String,
  val primaryAssetPath: String? = null,
  val haloAssetPath: String? = null,
  val secondaryAssetPath: String? = null,
  val isEnabled: Boolean = true
)

object VipSystem {
  private const val PREF_SVIP_OVERRIDES = "priya_svip_overrides_v1"
  private const val KEY_DISABLED_REWARDS = "disabled_rewards_json"
  private const val KEY_DELETED_REWARDS = "deleted_rewards_json"

  private val _svipUpdateSignal = MutableStateFlow(0L)
  val svipUpdateSignal: StateFlow<Long> = _svipUpdateSignal.asStateFlow()
  val VIP_LEVELS = listOf(
    VipTier(
      level = 1,
      requiredRecharge = 100_000L,
      title = "Imperial SVIP 1",
      frameId = "frame_svip_1",
      frameName = "SVIP 1 Imperial Crown Frame",
      presetStyle = "VIP_1_IMPERIAL",
      badgeText = "SVIP 1",
      benefits = listOf(
        "SVIP 1 Golden Avatar Frame",
        "Exclusive Gold SVIP 1 Crest Badge",
        "Special Room Entrance Banner",
        "Golden Highlighted Bullet Chat in Live Streams",
        "Priority Live Stream Call Queue"
      )
    ),
    VipTier(
      level = 2,
      requiredRecharge = 200_000L,
      title = "Royal SVIP 2",
      frameId = "frame_svip_2",
      frameName = "SVIP 2 Royal Emerald Frame",
      presetStyle = "VIP_2_ROYAL",
      badgeText = "SVIP 2",
      benefits = listOf(
        "SVIP 2 Royal Emerald Glowing Avatar Frame",
        "Exclusive Royal SVIP 2 Crest Badge",
        "Animated Neon Entrance Flash Effect",
        "Highlighted Chat with Golden Ribbon",
        "1.1x PK Battle Multiplier Boost"
      )
    ),
    VipTier(
      level = 3,
      requiredRecharge = 400_000L,
      title = "Majestic SVIP 3",
      frameId = "frame_svip_3",
      frameName = "SVIP 3 Majestic Sapphire Frame",
      presetStyle = "VIP_3_MAJESTIC",
      badgeText = "SVIP 3",
      benefits = listOf(
        "SVIP 3 Sapphire Laurels Avatar Frame",
        "Exclusive Sapphire SVIP 3 Crest Badge",
        "Full-Screen Live Entrance Animation",
        "Special VIP Flying Bullet Chat",
        "Instant Live Guest Call Auto-Approval"
      )
    ),
    VipTier(
      level = 4,
      requiredRecharge = 800_000L,
      title = "Sovereign SVIP 4",
      frameId = "frame_svip_4",
      frameName = "SVIP 4 Sovereign Ruby Frame",
      presetStyle = "VIP_4_SOVEREIGN",
      badgeText = "SVIP 4",
      benefits = listOf(
        "SVIP 4 Sovereign Ruby Wing Frame",
        "Sovereign SVIP 4 Crest Badge",
        "Custom Voice Party Sound Effect",
        "VIP Exclusive Chat Emotes & Stickers",
        "1.2x PK Battle Multiplier Boost"
      )
    ),
    VipTier(
      level = 5,
      requiredRecharge = 1_600_000L,
      title = "Grand Monarch SVIP 5",
      frameId = "frame_svip_5",
      frameName = "SVIP 5 Grand Monarch Amethyst Frame",
      presetStyle = "VIP_5_MONARCH",
      badgeText = "SVIP 5",
      benefits = listOf(
        "SVIP 5 Grand Monarch Amethyst Tiara Frame",
        "Grand Monarch SVIP 5 Crest Badge",
        "Hypercar Super Entrance Vehicle",
        "Exclusive VIP Room Theme",
        "1.3x PK Multiplier Boost"
      )
    ),
    VipTier(
      level = 6,
      requiredRecharge = 3_200_000L,
      title = "Celestial SVIP 6",
      frameId = "frame_svip_6",
      frameName = "SVIP 6 Celestial Blue Wings Frame",
      presetStyle = "VIP_6_CELESTIAL",
      badgeText = "SVIP 6",
      benefits = listOf(
        "SVIP 6 Celestial Blue Wings Frame",
        "Celestial SVIP 6 Crest Badge",
        "Celestial Dragon Room Entrance",
        "Rainbow Animated Bullet Chat",
        "Dedicated VIP Customer Support"
      )
    ),
    VipTier(
      level = 7,
      requiredRecharge = 6_400_000L,
      title = "Overlord SVIP 7",
      frameId = "frame_svip_7",
      frameName = "SVIP 7 Overlord Imperial Purple Frame",
      presetStyle = "VIP_7_OVERLORD",
      badgeText = "SVIP 7",
      benefits = listOf(
        "SVIP 7 Overlord Imperial Purple Frame",
        "Overlord SVIP 7 Crest Badge",
        "Custom Animated Voice Mic Rim",
        "1.5x PK Multiplier Boost",
        "Permanent Anti-Mute & Anti-Kick"
      )
    ),
    VipTier(
      level = 8,
      requiredRecharge = 12_800_000L,
      title = "Emperor SVIP 8",
      frameId = "frame_svip_8",
      frameName = "SVIP 8 Emperor Winged Crown Frame",
      presetStyle = "VIP_8_EMPEROR",
      badgeText = "SVIP 8",
      benefits = listOf(
        "SVIP 8 Emperor Winged Crown Frame",
        "Emperor SVIP 8 Crest Badge",
        "Global Broadcast Announcement upon Login",
        "Exclusive Emperor Profile Decoration",
        "1.8x PK Multiplier Boost"
      )
    ),
    VipTier(
      level = 9,
      requiredRecharge = 25_600_000L,
      title = "Supreme SVIP 9",
      frameId = "frame_svip_9",
      frameName = "SVIP 9 Supreme Solar Jewel Frame",
      presetStyle = "VIP_9_SUPREME",
      badgeText = "SVIP 9",
      benefits = listOf(
        "SVIP 9 Supreme Solar Jewel Frame",
        "Supreme SVIP 9 Crest Badge",
        "Solar Phoenix Room Entrance",
        "Custom 7-Digit Vanity ID Option",
        "2.0x PK Multiplier Boost"
      )
    ),
    VipTier(
      level = 10,
      requiredRecharge = 51_200_000L,
      title = "Godlike SVIP 10",
      frameId = "frame_svip_10",
      frameName = "SVIP 10 Godlike Celestial Crown Frame",
      presetStyle = "VIP_10_GODLIKE",
      badgeText = "SVIP 10",
      benefits = listOf(
        "SVIP 10 Godlike Celestial Crown Frame",
        "Godlike SVIP 10 Crest Badge",
        "Cosmic Titan Entrance Spectacle",
        "Permanent Custom Room Name Banner",
        "Direct Contact with Platform Executive Management"
      )
    )
  )

  fun getTierThreshold(level: Int): Long =
    VIP_LEVELS.firstOrNull { it.level == level }?.requiredRecharge ?: 0L

  fun calculateVIPLevel(totalRecharge: Long): Int {
    var vipLevel = 0
    for (vip in VIP_LEVELS) {
      if (totalRecharge >= vip.requiredRecharge) {
        vipLevel = vip.level
      }
    }
    return vipLevel
  }

  fun formatCoins(value: Long): String {
    if (value < 0L) {
      return if (value == Long.MIN_VALUE) "-9.2E" else "-${formatCoins(-value)}"
    }
    fun formatCompact(divisor: Long, suffix: String): String {
      val scaled = value.toDouble() / divisor.toDouble()
      val roundedTenths = kotlin.math.round(scaled * 10.0) / 10.0
      return if (roundedTenths == roundedTenths.toLong().toDouble()) {
        "${roundedTenths.toLong()}$suffix"
      } else {
        String.format(Locale.US, "%.1f%s", roundedTenths, suffix)
      }
    }
    return when {
      value >= 1_000_000_000L -> formatCompact(1_000_000_000L, "B")
      value >= 1_000_000L -> formatCompact(1_000_000L, "M")
      value >= 1_000L -> formatCompact(1_000L, "K")
      else -> value.toString()
    }
  }

  fun getTier(level: Int): VipTier? = VIP_LEVELS.find { it.level == level }

  fun resolveTierHaloAsset(level: Int): String = when {
    level >= 8 -> "svip/halo/halo_cyan_flame.webp"
    level >= 5 -> "svip/halo/halo_pink_purple.webp"
    level >= 3 -> "svip/halo/halo_violet_ring.webp"
    else -> "svip/halo/halo_neon_aura.webp"
  }

  private fun assetExists(context: Context, assetPath: String): Boolean {
    return try {
      context.assets.open(assetPath).use { true }
    } catch (_: Throwable) {
      false
    }
  }

  private fun firstExistingAsset(context: Context, level: Int, candidates: List<String>): String? {
    for (name in candidates) {
      val path = "svip/svip_$level/$name"
      if (assetExists(context, path)) return path
    }
    return null
  }

  private fun readIdSet(context: Context, key: String): Set<String> {
    val raw = context.getSharedPreferences(PREF_SVIP_OVERRIDES, Context.MODE_PRIVATE)
      .getString(key, null) ?: return emptySet()
    return try {
      val arr = JSONArray(raw)
      buildSet {
        for (i in 0 until arr.length()) {
          val id = arr.optString(i).trim()
          if (id.isNotBlank()) add(id)
        }
      }
    } catch (_: Exception) {
      emptySet()
    }
  }

  private fun writeIdSet(context: Context, key: String, ids: Set<String>) {
    val arr = JSONArray()
    ids.forEach { arr.put(it) }
    context.getSharedPreferences(PREF_SVIP_OVERRIDES, Context.MODE_PRIVATE)
      .edit()
      .putString(key, arr.toString())
      .apply()
  }

  fun getDisabledRewardIds(context: Context): Set<String> = readIdSet(context, KEY_DISABLED_REWARDS)

  fun getDeletedRewardIds(context: Context): Set<String> = readIdSet(context, KEY_DELETED_REWARDS)

  fun setRewardEnabled(context: Context, rewardId: String, enabled: Boolean) {
    val id = rewardId.trim()
    if (id.isBlank()) return
    val disabled = getDisabledRewardIds(context).toMutableSet()
    if (enabled) disabled.remove(id) else disabled.add(id)
    writeIdSet(context, KEY_DISABLED_REWARDS, disabled)
    _svipUpdateSignal.value = System.currentTimeMillis()
  }

  fun deleteReward(context: Context, rewardId: String) {
    val id = rewardId.trim()
    if (id.isBlank()) return
    val deleted = getDeletedRewardIds(context).toMutableSet()
    if (deleted.add(id)) {
      writeIdSet(context, KEY_DELETED_REWARDS, deleted)
    }
    _svipUpdateSignal.value = System.currentTimeMillis()
  }

  fun restoreReward(context: Context, rewardId: String) {
    val id = rewardId.trim()
    if (id.isBlank()) return
    val deleted = getDeletedRewardIds(context).toMutableSet()
    val disabled = getDisabledRewardIds(context).toMutableSet()
    deleted.remove(id)
    disabled.remove(id)
    writeIdSet(context, KEY_DELETED_REWARDS, deleted)
    writeIdSet(context, KEY_DISABLED_REWARDS, disabled)
    _svipUpdateSignal.value = System.currentTimeMillis()
  }

  fun applyRemoteSvipConfigs(context: Context, children: Map<String, Map<String, Any?>>) {
    val disabled = mutableSetOf<String>()
    val deleted = mutableSetOf<String>()
    children.forEach { (key, m) ->
      val rewardId = (m["rewardId"] as? String)?.trim()?.ifBlank { null } ?: key.trim()
      if (rewardId.isBlank()) return@forEach
      val isDeleted = (m["isDeleted"] as? Boolean) ?: (m["deleted"] as? Boolean) ?: false
      val isEnabled = (m["isEnabled"] as? Boolean) ?: true
      if (isDeleted) {
        deleted.add(rewardId)
      } else if (!isEnabled) {
        disabled.add(rewardId)
      }
    }
    writeIdSet(context, KEY_DELETED_REWARDS, deleted)
    writeIdSet(context, KEY_DISABLED_REWARDS, disabled)
    _svipUpdateSignal.value = System.currentTimeMillis()
  }

  fun getAllRewardsForTierAdmin(context: Context, level: Int): List<SvipRewardItem> {
    val tierNum = level.coerceIn(1, 10)
    val deleted = getDeletedRewardIds(context)
    val disabled = getDisabledRewardIds(context)
    val tier = getTier(tierNum)
    val halo = resolveTierHaloAsset(tierNum).takeIf { assetExists(context, it) }
    val bannerAsset = firstExistingAsset(context, tierNum, listOf("banner.webp", "stage.webp", "header.webp"))
    val nameplateAsset = firstExistingAsset(context, tierNum, listOf("strip.webp", "header.webp", "banner.webp"))
    val cardAsset = firstExistingAsset(context, tierNum, listOf("card.webp", "poster.webp", "square.webp", "stage.webp", "header.webp"))
    val crestAsset = firstExistingAsset(context, tierNum, listOf("badge.webp", "circle.webp", "square.webp"))
    val frameBackdrop = firstExistingAsset(context, tierNum, listOf("circle.webp", "stage.webp"))

    return listOf(
      SvipRewardItem(
        id = "frame_svip_$tierNum",
        tierLevel = tierNum,
        type = SvipRewardType.AVATAR_FRAME,
        name = tier?.frameName ?: "SVIP $tierNum Frame",
        description = "Animated luxury avatar ring with radiant aura around your profile and room seat.",
        primaryAssetPath = frameBackdrop,
        haloAssetPath = halo,
        secondaryAssetPath = bannerAsset
      ),
      SvipRewardItem(
        id = "svip_banner_$tierNum",
        tierLevel = tierNum,
        type = SvipRewardType.ENTRY_BANNER,
        name = "SVIP $tierNum Entrance Banner",
        description = "Grand animated announcement banner played when you enter Live or Party rooms.",
        primaryAssetPath = bannerAsset,
        haloAssetPath = halo,
        secondaryAssetPath = firstExistingAsset(context, tierNum, listOf("stage.webp", "header.webp"))
      ),
      SvipRewardItem(
        id = "svip_nameplate_$tierNum",
        tierLevel = tierNum,
        type = SvipRewardType.NAMEPLATE,
        name = "SVIP $tierNum Nameplate",
        description = "Glowing ribbon nameplate and highlighted bullet chat bar inside rooms.",
        primaryAssetPath = nameplateAsset,
        haloAssetPath = halo,
        secondaryAssetPath = crestAsset
      ),
      SvipRewardItem(
        id = "svip_card_$tierNum",
        tierLevel = tierNum,
        type = SvipRewardType.PROFILE_CARD,
        name = "SVIP $tierNum Stage Card",
        description = "Royal SVIP showcase card displayed on your profile header and prestige space.",
        primaryAssetPath = cardAsset,
        haloAssetPath = halo,
        secondaryAssetPath = bannerAsset
      ),
      SvipRewardItem(
        id = "svip_crest_$tierNum",
        tierLevel = tierNum,
        type = SvipRewardType.CREST_BADGE,
        name = "SVIP $tierNum Royal Crest",
        description = "Official glowing SVIP $tierNum crest emblem beside your name in profiles and viewer lists.",
        primaryAssetPath = crestAsset,
        haloAssetPath = halo,
        secondaryAssetPath = nameplateAsset
      )
    ).filterNot { it.id in deleted }
      .map { it.copy(isEnabled = it.id !in disabled) }
  }

  fun getRewardsForTier(context: Context, level: Int): List<SvipRewardItem> {
    return getAllRewardsForTierAdmin(context, level).filter { it.isEnabled }
  }
}
