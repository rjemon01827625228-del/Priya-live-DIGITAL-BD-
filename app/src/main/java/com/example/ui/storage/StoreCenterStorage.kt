package com.example.ui.storage

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class StoreItem(
  val id: String,
  val category: String, // "FRAME", "THEME", "VEHICLE", "BUBBLE"
  val name: String,
  val durationText: String, // "7 DAY", "15 DAY", "30 DAY", "1 MONTH", "PERMANENT"
  val durationDays: Int, // 1, 3, 7, 15, 30, -1
  val coinPrice: Long,
  val diamondPrice: Long = coinPrice,
  val imageUrl: String? = null,
  val presetStyle: String = "GOLDEN_CROWN",
  val isActive: Boolean = true,
  val description: String = "",
  val hasVideo: Boolean = false,
  val videoResId: Int? = null
)

data class PurchaseTransactionRecord(
  val id: String,
  val itemId: String,
  val itemName: String,
  val category: String,
  val diamondsSpent: Long,
  val timestamp: Long,
  val validityText: String,
  val type: String, // "PURCHASE" or "EXTEND"
  val status: String = "SUCCESS"
)

data class OwnedItem(
  val itemId: String,
  val category: String,
  val purchaseTimestamp: Long,
  val expiryTimestamp: Long, // -1 for permanent, or ms timestamp
  val isEquipped: Boolean = false
) {
  val isExpired: Boolean
    get() = expiryTimestamp > 0 && System.currentTimeMillis() > expiryTimestamp

  val remainingTimeText: String
    get() {
      if (expiryTimestamp <= 0) return "Permanent"
      val diff = expiryTimestamp - System.currentTimeMillis()
      if (diff <= 0) return "Expired"
      val days = diff / (1000L * 60 * 60 * 24)
      val hours = (diff % (1000L * 60 * 60 * 24)) / (1000L * 60 * 60)
      return if (days > 0) "${days}d ${hours}h left" else "${hours}h left"
    }
}

sealed class PurchaseResult {
  data class Success(val item: StoreItem, val remainingCoins: Long) : PurchaseResult()
  data class InsufficientCoins(val currentCoins: Long, val price: Long, val needed: Long) : PurchaseResult()
  data class Error(val message: String) : PurchaseResult()
}

object StoreCenterStorage {
  private const val PREFS_NAME = "store_catalog_clean_v4"
  private const val KEY_STORE_ITEMS = "key_store_items_v4"
  private const val KEY_OWNED_ITEMS_PREFIX = "key_owned_items_"
  private const val KEY_EQUIPPED_PREFIX = "key_equipped_"
  private const val KEY_WELCOME_FRAME_PREFIX = "key_welcome_frame_granted_"
  private const val KEY_TRANSACTIONS_PREFIX = "key_tx_history_v2_"
  private const val KEY_DELETED_STORE_IDS = "key_deleted_store_ids_v1"

  private val _itemsFlow = MutableStateFlow<List<StoreItem>>(emptyList())
  val itemsFlow: StateFlow<List<StoreItem>> = _itemsFlow.asStateFlow()

  @Volatile
  private var inventoryRtdbUnsub: (() -> Unit)? = null
  @Volatile
  private var syncedInventoryUid: String? = null

  private fun getPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  private fun syncEquippedFieldToRtdb(
    context: Context,
    uid: String,
    normCategory: String,
    equippedValue: String
  ) {
    val fieldKey = when (normCategory) {
      "FRAME" -> "equippedFrameId"
      "VEHICLE" -> "equippedVehicleId"
      "BUBBLE" -> "equippedBubbleId"
      else -> null
    } ?: return
    com.example.firebase.FirebaseServiceBridge.syncUserProfileExtraToRtdb(
      context = context,
      userId = uid,
      fields = mapOf(fieldKey to equippedValue)
    )
  }

  fun syncInventoryFromRtdb(context: Context, userId: String) {
    val uid = userId.trim()
    if (uid.isBlank() || UserProfileStorage.isGuestUser(context, uid)) return
    if (syncedInventoryUid == uid && inventoryRtdbUnsub != null) return
    inventoryRtdbUnsub?.invoke()
    syncedInventoryUid = uid
    val appCtx = context.applicationContext ?: context
    inventoryRtdbUnsub = com.example.firebase.FirebaseServiceBridge.observeUserInventoryInRtdb(
      appCtx,
      uid
    ) { remoteRows ->
      if (remoteRows.isEmpty()) return@observeUserInventoryInRtdb
      val now = System.currentTimeMillis()
      val existingMap = getOwnedItems(appCtx, uid).associateBy { it.itemId }.toMutableMap()
      val prefsEditor = getPrefs(appCtx).edit()
      remoteRows.forEach { row ->
        val itemId = row["itemId"]?.toString()?.trim().orEmpty()
        if (itemId.isBlank()) return@forEach
        val normCat = normalizeBagCategory(row["category"]?.toString() ?: "FRAME")
        val purchaseTs = (row["purchaseTimestamp"] as? Number)?.toLong() ?: now
        val expiryTs = (row["expiryTimestamp"] as? Number)?.toLong() ?: -1L
        val isEquipped = (row["isEquipped"] as? Boolean) == true && (expiryTs <= 0L || now <= expiryTs)
        existingMap[itemId] = OwnedItem(
          itemId = itemId,
          category = normCat,
          purchaseTimestamp = purchaseTs,
          expiryTimestamp = expiryTs,
          isEquipped = isEquipped
        )
        if (isEquipped) {
          prefsEditor.putString(KEY_EQUIPPED_PREFIX + uid + "_" + normCat, itemId)
        }
      }
      prefsEditor.apply()
      saveOwnedItems(appCtx, uid, existingMap.values.toList())
      UserProfileStorage.notifyProfileUpdated()
    }
  }

  // ---------------------------------------------------------------------------
  // STORE FRAMES (10 User-Provided .webp Frames, Compact K Diamond Pricing)
  // ---------------------------------------------------------------------------
  val storeFrames = listOf(
    StoreItem(
      id = "frame_royal_king",
      category = "FRAME",
      name = "King Crown",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 10_000L,
      diamondPrice = 10_000L,
      imageUrl = "file:///android_asset/store/frames/frame_royal_king.webp",
      presetStyle = "FRAME_ROYAL_KING",
      isActive = true,
      description = "Royal King golden crown frame."
    ),
    StoreItem(
      id = "frame_couple_rose_wings",
      category = "FRAME",
      name = "Sweet Vow",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 12_000L,
      diamondPrice = 12_000L,
      imageUrl = "file:///android_asset/store/frames/frame_couple_rose_wings.webp",
      presetStyle = "FRAME_COUPLE_ROSE_WINGS",
      isActive = true,
      description = "Sweet vow rose wings frame."
    ),
    StoreItem(
      id = "frame_cp_ruby_wings",
      category = "FRAME",
      name = "CP Ruby Wings",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 14_000L,
      diamondPrice = 14_000L,
      imageUrl = "file:///android_asset/store/frames/frame_cp_ruby_wings.webp",
      presetStyle = "FRAME_CP_RUBY_WINGS",
      isActive = true,
      description = "Couple ruby wings frame."
    ),
    StoreItem(
      id = "frame_purple_diya_gold",
      category = "FRAME",
      name = "Golden Diya",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 15_000L,
      diamondPrice = 15_000L,
      imageUrl = "file:///android_asset/store/frames/frame_purple_diya_gold.webp",
      presetStyle = "FRAME_PURPLE_DIYA_GOLD",
      isActive = true,
      description = "Golden diya lotus ring frame."
    ),
    StoreItem(
      id = "frame_solar_flare",
      category = "FRAME",
      name = "Solar Flare",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 16_000L,
      diamondPrice = 16_000L,
      imageUrl = "file:///android_asset/store/frames/frame_solar_flare.webp",
      presetStyle = "FRAME_SOLAR_FLARE",
      isActive = true,
      description = "Glowing orange solar flare frame."
    ),
    StoreItem(
      id = "frame_crimson_rose_ring",
      category = "FRAME",
      name = "Crimson Rose",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 18_000L,
      diamondPrice = 18_000L,
      imageUrl = "file:///android_asset/store/frames/frame_crimson_rose_ring.webp",
      presetStyle = "FRAME_CRIMSON_ROSE_RING",
      isActive = true,
      description = "Crimson rose petal ring frame."
    ),
    StoreItem(
      id = "frame_cs_bunny_rose",
      category = "FRAME",
      name = "CS Bunny Rose",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 20_000L,
      diamondPrice = 20_000L,
      imageUrl = "file:///android_asset/store/frames/frame_cs_bunny_rose.webp",
      presetStyle = "FRAME_CS_BUNNY_ROSE",
      isActive = true,
      description = "CS bunny rose wing frame."
    ),
    StoreItem(
      id = "frame_agent_blue",
      category = "FRAME",
      name = "Agent Crest",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 22_000L,
      diamondPrice = 22_000L,
      imageUrl = "file:///android_asset/store/frames/frame_agent_blue.webp",
      presetStyle = "FRAME_AGENT_BLUE",
      isActive = true,
      description = "Official Agent blue crest frame."
    ),
    StoreItem(
      id = "frame_coin_seller",
      category = "FRAME",
      name = "Coin Seller",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 25_000L,
      diamondPrice = 25_000L,
      imageUrl = "file:///android_asset/store/frames/frame_coin_seller.webp",
      presetStyle = "FRAME_COIN_SELLER",
      isActive = true,
      description = "Official Coin Seller lion crest frame."
    ),
    StoreItem(
      id = "frame_super_admin",
      category = "FRAME",
      name = "Super Admin",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 30_000L,
      diamondPrice = 30_000L,
      imageUrl = "file:///android_asset/store/frames/frame_super_admin.webp",
      presetStyle = "FRAME_SUPER_ADMIN",
      isActive = true,
      description = "Super Admin crimson gold crest frame."
    )
  )

  // ---------------------------------------------------------------------------
  // AUTHENTIC VIDEO ROOM ENTRANCE VEHICLES (Diamond Pricing, 7-Day Validity)
  // First Vehicle: Celestial Lotus Goddess = 30,000 Diamonds | 7 Days
  // Second Vehicle: Cloud Palace Fairy = 35,000 Diamonds | 7 Days
  // ---------------------------------------------------------------------------
  val storeVehicles = listOf(
    StoreItem(
      id = "entry_celestial_goddess",
      category = "VEHICLE",
      name = "Celestial Lotus Goddess",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 30_000L,
      diamondPrice = 30_000L,
      presetStyle = "ENTRY_CELESTIAL_GODDESS",
      isActive = true,
      description = "Full-screen cinematic celestial goddess entrance emerging from crystal lotus flowers.",
      hasVideo = true,
      videoResId = com.erlive.app.R.raw.entry_celestial_goddess
    ),
    StoreItem(
      id = "entry_cloud_fairy",
      category = "VEHICLE",
      name = "Cloud Palace Fairy",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 35_000L,
      diamondPrice = 35_000L,
      presetStyle = "ENTRY_CLOUD_FAIRY",
      isActive = true,
      description = "Full-screen ethereal palace maiden descending on enchanted pink clouds with magical fan.",
      hasVideo = true,
      videoResId = com.erlive.app.R.raw.entry_cloud_fairy
    )
  )

  val officialFrames = storeFrames

  // Default store catalog includes the 4 official store frames + 2 video entrances
  val defaultStoreItems: List<StoreItem> = storeFrames + storeVehicles

  // Preset templates available for admin selection when creating items
  val presetTemplates = listOf(
    StoreItem(
      id = "frame_golden_crown",
      category = "FRAME",
      name = "Royal Crown",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 10_000L,
      presetStyle = "GOLDEN_CROWN",
      isActive = true,
      description = "Regal 24K imperial crown with glowing ruby stones and laurel aura."
    ),
    StoreItem(
      id = "frame_angel_wings",
      category = "FRAME",
      name = "Angel Wings",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 15_000L,
      presetStyle = "ANGEL_WINGS",
      isActive = true,
      description = "Ethereal feathered wings with glowing pink-cyan halo and heavenly sparkles."
    ),
    StoreItem(
      id = "frame_spring_blossom",
      category = "FRAME",
      name = "Spring Blossom",
      durationText = "15 DAY",
      durationDays = 15,
      coinPrice = 20_000L,
      presetStyle = "SPRING_BLOSSOM",
      isActive = true,
      description = "Enchanted cherry blossom petals and emerald leaves with morning dew glow."
    ),
    StoreItem(
      id = "frame_starry_moon",
      category = "FRAME",
      name = "Starry Moon",
      durationText = "15 DAY",
      durationDays = 15,
      coinPrice = 25_000L,
      presetStyle = "STARRY_MOON",
      isActive = true,
      description = "Celestial golden crescent moon with violet cosmic mist and dangling stars."
    ),
    StoreItem(
      id = "frame_ruby_roses",
      category = "FRAME",
      name = "Ruby Roses",
      durationText = "30 DAY",
      durationDays = 30,
      coinPrice = 35_000L,
      presetStyle = "RUBY_ROSES",
      isActive = true,
      description = "Velvet scarlet roses wrapped in golden filigree and passion aura."
    ),
    StoreItem(
      id = "frame_ice_lotus",
      category = "FRAME",
      name = "Ice Crystal Lotus",
      durationText = "30 DAY",
      durationDays = 30,
      coinPrice = 40_000L,
      presetStyle = "ICE_LOTUS",
      isActive = true,
      description = "Glacial diamond lotus petals radiating crystalline sub-zero blue glow."
    ),
    StoreItem(
      id = "frame_heart_tiara",
      category = "FRAME",
      name = "Heart Tiara",
      durationText = "30 DAY",
      durationDays = 30,
      coinPrice = 50_000L,
      presetStyle = "HEART_TIARA",
      isActive = true,
      description = "Radiant golden tiara adorned with a beating neon magenta heart gem."
    ),
    StoreItem(
      id = "frame_cyber_matrix",
      category = "FRAME",
      name = "Cyber Matrix",
      durationText = "PERMANENT",
      durationDays = -1,
      coinPrice = 100_000L,
      presetStyle = "CYBER_MATRIX",
      isActive = true,
      description = "Ultra futuristic holographic HUD with revolving pulse rings and energy arcs."
    ),

    // ----------------- THEMES -----------------
    StoreItem(
      id = "theme_cyber_neon",
      category = "THEME",
      name = "Cyberpunk Night",
      durationText = "30 DAY",
      durationDays = 30,
      coinPrice = 20_000L,
      presetStyle = "THEME_CYBER",
      isActive = true,
      description = "Neon violet and cyan party room theme with grid lines."
    ),
    StoreItem(
      id = "theme_royal_gold",
      category = "THEME",
      name = "Imperial Gold",
      durationText = "30 DAY",
      durationDays = 30,
      coinPrice = 30_000L,
      presetStyle = "THEME_GOLD",
      isActive = true,
      description = "Luxurious royal palace golden room theme."
    ),
    StoreItem(
      id = "theme_cosmic_galaxy",
      category = "THEME",
      name = "Galaxy Cosmos",
      durationText = "PERMANENT",
      durationDays = -1,
      coinPrice = 80_000L,
      presetStyle = "THEME_GALAXY",
      isActive = true,
      description = "Deep celestial nebula stars and cosmic stellar dust."
    ),

    // ----------------- VEHICLES -----------------
    StoreItem(
      id = "vehicle_supercar",
      category = "VEHICLE",
      name = "Cyber Supercar",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 30_000L,
      presetStyle = "VEHICLE_CAR",
      isActive = true,
      description = "High-speed electric sports car entrance with tire smoke and strobe lights."
    ),
    StoreItem(
      id = "vehicle_phoenix",
      category = "VEHICLE",
      name = "Fire Phoenix",
      durationText = "15 DAY",
      durationDays = 15,
      coinPrice = 60_000L,
      presetStyle = "VEHICLE_PHOENIX",
      isActive = true,
      description = "Legendary flame bird soaring into the room with sparkling ember wings."
    ),
    StoreItem(
      id = "vehicle_dragon",
      category = "VEHICLE",
      name = "Golden Dragon",
      durationText = "30 DAY",
      durationDays = 30,
      coinPrice = 120_000L,
      presetStyle = "VEHICLE_DRAGON",
      isActive = true,
      description = "Imperial mythical golden dragon spiraling across the screen."
    ),

    // ----------------- BUBBLES -----------------
    StoreItem(
      id = "bubble_holo_cyan",
      category = "BUBBLE",
      name = "Hologram Cyan",
      durationText = "7 DAY",
      durationDays = 7,
      coinPrice = 5_000L,
      presetStyle = "BUBBLE_CYAN",
      isActive = true,
      description = "Translucent cyan glass chat bubble with neon contour."
    ),
    StoreItem(
      id = "bubble_love_pink",
      category = "BUBBLE",
      name = "Love Romance",
      durationText = "15 DAY",
      durationDays = 15,
      coinPrice = 8_000L,
      presetStyle = "BUBBLE_PINK",
      isActive = true,
      description = "Soft glowing pink pastel bubble with miniature floating hearts."
    ),
    StoreItem(
      id = "bubble_vip_gold",
      category = "BUBBLE",
      name = "Golden Crown",
      durationText = "30 DAY",
      durationDays = 30,
      coinPrice = 15_000L,
      presetStyle = "BUBBLE_GOLD",
      isActive = true,
      description = "Exclusive gold plated VIP chat bubble with royal insignia."
    )
  )

  fun getDeletedItemIds(context: Context): Set<String> {
    val raw = getPrefs(context).getString(KEY_DELETED_STORE_IDS, null) ?: return emptySet()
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

  private fun saveDeletedItemIds(context: Context, ids: Set<String>) {
    val arr = JSONArray()
    ids.forEach { arr.put(it) }
    getPrefs(context).edit().putString(KEY_DELETED_STORE_IDS, arr.toString()).apply()
  }

  fun markItemDeleted(context: Context, itemId: String) {
    val cleanId = itemId.trim()
    if (cleanId.isBlank()) return
    val current = getDeletedItemIds(context).toMutableSet()
    if (current.add(cleanId)) {
      saveDeletedItemIds(context, current)
    }
  }

  fun unmarkItemDeleted(context: Context, itemId: String) {
    val cleanId = itemId.trim()
    if (cleanId.isBlank()) return
    val current = getDeletedItemIds(context).toMutableSet()
    if (current.remove(cleanId)) {
      saveDeletedItemIds(context, current)
    }
  }

  fun replaceDeletedIdsFromRemote(context: Context, deletedIds: Collection<String>): List<StoreItem> {
    val clean = deletedIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
    saveDeletedItemIds(context, clean)
    return getAllItems(context)
  }

  /**
   * Reads all store items from SharedPreferences (Admin dynamic source) + built-in store frames/vehicles,
   * excluding any item IDs explicitly deleted by the Owner/Admin.
   */
  fun getAllItems(context: Context): List<StoreItem> {
    val prefs = getPrefs(context)
    val deletedIds = getDeletedItemIds(context)
    val rawJson = prefs.getString(KEY_STORE_ITEMS, null)
    val parsedOverrides = mutableMapOf<String, StoreItem>()
    val customDynamicList = mutableListOf<StoreItem>()
    if (!rawJson.isNullOrBlank()) {
      try {
        val arr = JSONArray(rawJson)
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val id = obj.getString("id")
          if (id in deletedIds) continue
          val coinPrice = obj.optLong("coinPrice", 0L)
          val diamondPrice = obj.optLong("diamondPrice", coinPrice)
          val parsed = StoreItem(
            id = id,
            category = obj.optString("category", "FRAME"),
            name = obj.optString("name", id),
            durationText = obj.optString("durationText", "7 DAY"),
            durationDays = obj.optInt("durationDays", 7),
            coinPrice = diamondPrice,
            diamondPrice = diamondPrice,
            imageUrl = if (obj.has("imageUrl") && !obj.isNull("imageUrl")) obj.getString("imageUrl") else null,
            presetStyle = obj.optString("presetStyle", "GOLDEN_CROWN"),
            isActive = obj.optBoolean("isActive", true),
            description = obj.optString("description", "")
          )
          if (storeFrames.any { it.id == id } || storeVehicles.any { it.id == id }) {
            parsedOverrides[id] = parsed
          } else {
            customDynamicList.add(parsed)
          }
        }
      } catch (_: Exception) {
      }
    }

    val mergedBuiltins = (storeFrames + storeVehicles)
      .filterNot { it.id in deletedIds }
      .map { builtin ->
        val ov = parsedOverrides[builtin.id]
        if (ov != null) {
          builtin.copy(
            coinPrice = if (ov.diamondPrice > 0L) ov.diamondPrice else builtin.coinPrice,
            diamondPrice = if (ov.diamondPrice > 0L) ov.diamondPrice else builtin.diamondPrice,
            durationDays = if (ov.durationDays != 0) ov.durationDays else builtin.durationDays,
            isActive = ov.isActive
          )
        } else {
          builtin
        }
      }

    val merged = (mergedBuiltins + customDynamicList).distinctBy { it.id }
    _itemsFlow.value = merged
    return merged
  }

  fun replaceDynamicItemsFromRemote(context: Context, remoteItems: List<StoreItem>): List<StoreItem> {
    val deletedIds = getDeletedItemIds(context)
    val existingCustom = getDynamicAdminStoreItemsIncludingInactive(context)
      .filterNot { it.id in deletedIds }
      .associateBy { it.id }
      .toMutableMap()
    val builtinOverrides = mutableMapOf<String, StoreItem>()
    remoteItems.forEach { item ->
      if (item.id in deletedIds) return@forEach
      if (storeFrames.any { it.id == item.id } || storeVehicles.any { it.id == item.id }) {
        builtinOverrides[item.id] = item
      } else {
        val localPrev = existingCustom[item.id]
        val resolvedImage = when {
          !item.imageUrl.isNullOrBlank() && item.imageUrl != localPrev?.imageUrl -> item.imageUrl
          !localPrev?.imageUrl.isNullOrBlank() -> localPrev?.imageUrl
          else -> item.imageUrl
        }
        existingCustom[item.id] = item.copy(imageUrl = resolvedImage)
      }
    }

    val mergedBuiltins = (storeFrames + storeVehicles)
      .filterNot { it.id in deletedIds }
      .map { builtin ->
        val ov = builtinOverrides[builtin.id]
        if (ov != null) {
          builtin.copy(
            coinPrice = if (ov.diamondPrice > 0L) ov.diamondPrice else builtin.coinPrice,
            diamondPrice = if (ov.diamondPrice > 0L) ov.diamondPrice else builtin.diamondPrice,
            durationDays = if (ov.durationDays != 0) ov.durationDays else builtin.durationDays,
            isActive = ov.isActive
          )
        } else {
          builtin
        }
      }
    val combined = (mergedBuiltins + existingCustom.values.toList()).distinctBy { it.id }
    saveItems(context, combined)
    return getAllItems(context)
  }

  private fun getDynamicAdminStoreItemsIncludingInactive(context: Context): List<StoreItem> {
    val rawJson = getPrefs(context).getString(KEY_STORE_ITEMS, null) ?: return emptyList()
    val list = mutableListOf<StoreItem>()
    try {
      val arr = JSONArray(rawJson)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val id = obj.optString("id")
        if (id.isBlank()) continue
        if (storeFrames.any { it.id == id } || storeVehicles.any { it.id == id }) continue
        val coinPrice = obj.optLong("coinPrice", 0L)
        val diamondPrice = obj.optLong("diamondPrice", coinPrice)
        list.add(
          StoreItem(
            id = id,
            category = obj.optString("category", "FRAME"),
            name = obj.optString("name", id),
            durationText = obj.optString("durationText", "1 WEEK"),
            durationDays = obj.optInt("durationDays", 7),
            coinPrice = diamondPrice,
            diamondPrice = diamondPrice,
            imageUrl = if (obj.has("imageUrl") && !obj.isNull("imageUrl")) obj.getString("imageUrl") else null,
            presetStyle = obj.optString("presetStyle", "CUSTOM_FRAME"),
            isActive = obj.optBoolean("isActive", true),
            description = obj.optString("description", "")
          )
        )
      }
    } catch (_: Exception) {
    }
    return list
  }

  fun normalizeBagCategory(rawCategory: String): String {
    return when (rawCategory.trim().lowercase()) {
      "cars", "car", "vehicle" -> "VEHICLE"
      "profile" -> "PROFILE"
      "frame" -> "FRAME"
      "theme" -> "THEME"
      "bubble", "chat_bubble", "chat bubble" -> "BUBBLE"
      "vip" -> "VIP"
      "luckyid", "lucky_id", "lucky id" -> "LUCKY_ID"
      "entry_banner", "entry banner", "banner" -> "ENTRY_BANNER"
      "nameplate" -> "NAMEPLATE"
      "profile_card", "profile card" -> "PROFILE_CARD"
      "crest_badge", "crest badge", "badge" -> "CREST_BADGE"
      else -> rawCategory.trim().uppercase()
    }
  }

  fun parseSvipTierFromRewardId(itemId: String): Int? {
    val tierStr = when {
      itemId.startsWith("svip_banner_") -> itemId.removePrefix("svip_banner_")
      itemId.startsWith("svip_nameplate_") -> itemId.removePrefix("svip_nameplate_")
      itemId.startsWith("svip_card_") -> itemId.removePrefix("svip_card_")
      itemId.startsWith("svip_crest_") -> itemId.removePrefix("svip_crest_")
      else -> return null
    }
    return tierStr.toIntOrNull()?.takeIf { it in 1..10 }
  }

  fun getEquippedItemId(context: Context, category: String, userId: String? = null): String? {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val normCategory = normalizeBagCategory(category)
    val saved = getPrefs(context).getString(KEY_EQUIPPED_PREFIX + uid + "_" + normCategory, null)
    if (saved == null || saved == "NONE") return null
    // If it's an SVIP frame, verify it matches the user's CURRENT SVIP tier unlocked via real recharge
    if (saved.startsWith("frame_svip_")) {
      val svipLvl = saved.removePrefix("frame_svip_").toIntOrNull() ?: 0
      val totalRecharge = UserProfileStorage.getTotalRecharge(context, uid)
      val userVip = VipSystem.calculateVIPLevel(totalRecharge)
      if (svipLvl in 1..10 && userVip == svipLvl) {
        return saved
      }
      // Outdated / lower / locked SVIP frame: remove & unequip automatically
      reconcileSvipFrameTier(context, userVip, uid)
      return null
    }
    // Check unlocked SVIP decorative rewards (banner, nameplate, profile card, crest badge)
    val svipRewardTier = parseSvipTierFromRewardId(saved)
    if (svipRewardTier != null) {
      val userVip = VipSystem.calculateVIPLevel(UserProfileStorage.getTotalRecharge(context, uid))
      if (userVip >= svipRewardTier) {
        return saved
      }
      unequipItem(context, normCategory, uid)
      return null
    }
    // Strict ownership validation: user must actually own this item in backpack and it must NOT be expired
    val owned = getOwnedItems(context, uid).find { it.itemId == saved }
    if (owned != null && !owned.isExpired) {
      if (category.equals("FRAME", ignoreCase = true) && saved.startsWith("giveaway_")) {
        val grantId = saved.removePrefix("giveaway_")
        if (!GiveawayStorage.isGiveawayGrantActive(context, grantId)) {
          unequipItem(context, category, uid)
          return null
        }
      }
      return saved
    }
    // If not owned or expired, unequip and return null
    unequipItem(context, category, uid)
    return null
  }

  fun getEquippedEntryBannerId(context: Context, userId: String? = null): String? =
    getEquippedItemId(context, "ENTRY_BANNER", userId)

  fun getEquippedNameplateId(context: Context, userId: String? = null): String? =
    getEquippedItemId(context, "NAMEPLATE", userId)

  fun getEquippedProfileCardId(context: Context, userId: String? = null): String? =
    getEquippedItemId(context, "PROFILE_CARD", userId)

  fun getEquippedCrestBadgeId(context: Context, userId: String? = null): String? =
    getEquippedItemId(context, "CREST_BADGE", userId)

  /**
   * Returns only active items belonging to the given category.
   */
  fun getActiveItemsByCategory(context: Context, category: String): List<StoreItem> {
    return getAllItems(context).filter { it.category.equals(category, ignoreCase = true) && it.isActive }
  }

  /**
   * Admin: Add a new item to the store catalog.
   */
  fun addItem(context: Context, item: StoreItem) {
    unmarkItemDeleted(context, item.id)
    val items = getAllItems(context).toMutableList()
    // Remove if already exists with same ID
    items.removeAll { it.id == item.id }
    items.add(0, item)
    saveItems(context, items)
  }

  /**
   * Admin: Update an existing item.
   */
  fun updateItem(context: Context, item: StoreItem) {
    unmarkItemDeleted(context, item.id)
    val items = getAllItems(context).toMutableList()
    val idx = items.indexOfFirst { it.id == item.id }
    if (idx != -1) {
      items[idx] = item
    } else {
      items.add(0, item)
    }
    saveItems(context, items)
  }

  /**
   * Admin: Toggle Active/Inactive state.
   */
  fun toggleItemActive(context: Context, itemId: String): Boolean {
    val items = getAllItems(context).toMutableList()
    val idx = items.indexOfFirst { it.id == itemId }
    if (idx != -1) {
      val newState = !items[idx].isActive
      items[idx] = items[idx].copy(isActive = newState)
      saveItems(context, items)
      return newState
    }
    return false
  }

  /**
   * Admin: Delete item from catalog (tracks built-in or custom deletions persistently).
   */
  fun deleteItem(context: Context, itemId: String) {
    markItemDeleted(context, itemId)
    val items = getAllItems(context).toMutableList()
    items.removeAll { it.id == itemId }
    saveItems(context, items)
  }

  /**
   * Admin: Reset to default factory items.
   */
  fun resetToDefaults(context: Context) {
    saveDeletedItemIds(context, emptySet())
    saveItems(context, defaultStoreItems)
  }

  private fun saveItems(context: Context, items: List<StoreItem>) {
    val arr = JSONArray()
    items.forEach { item ->
      val obj = JSONObject().apply {
        put("id", item.id)
        put("category", item.category)
        put("name", item.name)
        put("durationText", item.durationText)
        put("durationDays", item.durationDays)
        put("coinPrice", item.coinPrice)
        put("imageUrl", item.imageUrl ?: JSONObject.NULL)
        put("presetStyle", item.presetStyle)
        put("isActive", item.isActive)
        put("description", item.description)
      }
      arr.put(obj)
    }
    getPrefs(context).edit().putString(KEY_STORE_ITEMS, arr.toString()).apply()
    _itemsFlow.value = items.distinctBy { it.id }
  }

  // ---------------------------------------------------------------------------
  // USER INVENTORY & OWNERSHIP
  // ---------------------------------------------------------------------------

  fun checkAndGrantWelcomeFrame(context: Context, userId: String? = null): Boolean {
    return false
  }

  fun getOwnedItems(context: Context, userId: String? = null): List<OwnedItem> {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val prefs = getPrefs(context)
    val raw = prefs.getString(KEY_OWNED_ITEMS_PREFIX + uid, null)
    val list = mutableListOf<OwnedItem>()
    val now = System.currentTimeMillis()
    if (!raw.isNullOrBlank()) {
      try {
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) {
          val obj = arr.getJSONObject(i)
          val id = obj.getString("itemId")
          // Skip deprecated ER welcome frame
          if (id == "frame_er_welcome") continue

          val exp = obj.optLong("expiryTimestamp", -1L)
          val isExpired = exp > 0 && now > exp
          val isEquipped = obj.optBoolean("isEquipped", false)

          list.add(
            OwnedItem(
              itemId = id,
              category = obj.optString("category", "FRAME"),
              purchaseTimestamp = obj.optLong("purchaseTimestamp", now),
              expiryTimestamp = exp,
              isEquipped = if (isExpired) false else isEquipped
            )
          )
        }
      } catch (_: Exception) {}
    }

    return list
  }

  private fun saveOwnedItems(context: Context, uid: String, list: List<OwnedItem>) {
    val arr = JSONArray()
    list.forEach { item ->
      val obj = JSONObject().apply {
        put("itemId", item.itemId)
        put("category", item.category)
        put("purchaseTimestamp", item.purchaseTimestamp)
        put("expiryTimestamp", item.expiryTimestamp)
        put("isEquipped", item.isEquipped)
      }
      arr.put(obj)
    }
    getPrefs(context).edit().putString(KEY_OWNED_ITEMS_PREFIX + uid, arr.toString()).apply()
  }

  /**
   * Gets the currently equipped frame for the active user.
   */
  fun getEquippedFrame(context: Context, userId: String? = null): StoreItem? {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)

    val prefs = getPrefs(context)
    val frameId = prefs.getString(KEY_EQUIPPED_PREFIX + uid + "_FRAME", null) ?: return null

    // If deprecated welcome frame, unequip
    if (frameId == "frame_er_welcome") {
      unequipItem(context, "FRAME", uid)
      return null
    }

    // Check if it's an SVIP frame matching the user's CURRENT SVIP tier unlocked via recharge
    if (frameId.startsWith("frame_svip_")) {
      val svipLvl = frameId.removePrefix("frame_svip_").toIntOrNull() ?: 0
      val totalRecharge = UserProfileStorage.getTotalRecharge(context, uid)
      val userVip = VipSystem.calculateVIPLevel(totalRecharge)
      if (svipLvl in 1..10 && userVip == svipLvl) {
        return StoreItem(
          id = frameId,
          category = "FRAME",
          name = "SVIP $svipLvl Frame",
          durationText = "PERMANENT",
          durationDays = -1,
          coinPrice = 0L,
          presetStyle = "SVIP_$svipLvl",
          isActive = true
        )
      }
      // Outdated lower SVIP frame (e.g. user upgraded SVIP 1 -> SVIP 2): unequip & remove stale SVIP frames
      reconcileSvipFrameTier(context, userVip, uid)
      return null
    }

    // Check if owned and not expired
    val owned = getOwnedItems(context, uid).find { it.itemId == frameId }
    if (owned == null || owned.isExpired) {
      unequipItem(context, "FRAME", uid)
      return null
    }
    if (frameId.startsWith("giveaway_")) {
      val grantId = frameId.removePrefix("giveaway_")
      if (!GiveawayStorage.isGiveawayGrantActive(context, grantId)) {
        unequipItem(context, "FRAME", uid)
        return null
      }
    }

    return (officialFrames + getAllItems(context)).find { it.id == frameId }
  }

  /**
   * Equips an item (e.g. FRAME, THEME, ENTRY_BANNER, NAMEPLATE, PROFILE_CARD, CREST_BADGE) to the user's profile.
   */
  fun equipItem(context: Context, category: String, itemId: String, userId: String? = null) {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val normCategory = normalizeBagCategory(category)
    if (itemId.isBlank() || itemId.equals("NONE", ignoreCase = true)) {
      unequipItem(context, normCategory, uid)
      return
    }
    val svipRewardTier = parseSvipTierFromRewardId(itemId)
    // If it's an SVIP frame, verify SVIP level unlocked via recharge
    if (itemId.startsWith("frame_svip_")) {
      val svipLvl = itemId.removePrefix("frame_svip_").toIntOrNull() ?: 0
      val totalRecharge = UserProfileStorage.getTotalRecharge(context, uid)
      val userVip = VipSystem.calculateVIPLevel(totalRecharge)
      if (svipLvl !in 1..10 || svipLvl != userVip) {
        return // Only the current unlocked SVIP tier frame can be equipped
      }
      reconcileSvipFrameTier(context, userVip, uid)
    } else if (svipRewardTier != null) {
      val userVip = VipSystem.calculateVIPLevel(UserProfileStorage.getTotalRecharge(context, uid))
      if (userVip < svipRewardTier) {
        return
      }
      grantPermanentItem(context, itemId, normCategory, uid)
    } else {
      val owned = getOwnedItems(context, uid).toMutableList()
      // Strict ownership validation: user cannot equip an item they don't own or that is expired
      val ownedItem = owned.find { it.itemId == itemId }
      if (ownedItem == null || ownedItem.isExpired) {
        return
      }
    }
    val owned = getOwnedItems(context, uid).toMutableList()
    val updated = owned.map {
      if (normalizeBagCategory(it.category) == normCategory) {
        it.copy(isEquipped = (it.itemId == itemId))
      } else {
        it
      }
    }
    saveOwnedItems(context, uid, updated)
    getPrefs(context).edit().putString(KEY_EQUIPPED_PREFIX + uid + "_" + normCategory, itemId).apply()
    updated.filter { normalizeBagCategory(it.category) == normCategory }.forEach { ownedItem ->
      com.example.firebase.FirebaseServiceBridge.syncUserInventoryItemToRtdb(
        context = context,
        userId = uid,
        itemId = ownedItem.itemId,
        category = normCategory,
        purchaseTimestamp = ownedItem.purchaseTimestamp,
        expiryTimestamp = ownedItem.expiryTimestamp,
        isEquipped = ownedItem.isEquipped
      )
    }
    syncEquippedFieldToRtdb(context, uid, normCategory, itemId)
    UserProfileStorage.notifyProfileUpdated()
  }

  /**
   * Unequips whatever item is active in the category.
   */
  fun unequipItem(context: Context, category: String, userId: String? = null) {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val normCategory = normalizeBagCategory(category)
    val owned = getOwnedItems(context, uid).toMutableList()
    val updated = owned.map {
      if (normalizeBagCategory(it.category) == normCategory) it.copy(isEquipped = false) else it
    }
    saveOwnedItems(context, uid, updated)
    getPrefs(context).edit().putString(KEY_EQUIPPED_PREFIX + uid + "_" + normCategory, "NONE").apply()
    updated.filter { normalizeBagCategory(it.category) == normCategory }.forEach { ownedItem ->
      com.example.firebase.FirebaseServiceBridge.syncUserInventoryItemToRtdb(
        context = context,
        userId = uid,
        itemId = ownedItem.itemId,
        category = normCategory,
        purchaseTimestamp = ownedItem.purchaseTimestamp,
        expiryTimestamp = ownedItem.expiryTimestamp,
        isEquipped = false
      )
    }
    syncEquippedFieldToRtdb(context, uid, normCategory, "NONE")
    UserProfileStorage.notifyProfileUpdated()
  }

  /**
   * Updates local equipped state from a cloud snapshot without echoing writes back to RTDB.
   */
  fun unequipItemLocalOnly(context: Context, category: String, userId: String? = null) {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val normCategory = normalizeBagCategory(category)
    val owned = getOwnedItems(context, uid).map {
      if (normalizeBagCategory(it.category) == normCategory) it.copy(isEquipped = false) else it
    }
    saveOwnedItems(context, uid, owned)
    getPrefs(context).edit().putString(KEY_EQUIPPED_PREFIX + uid + "_" + normCategory, "NONE").apply()
    UserProfileStorage.notifyProfileUpdated()
  }

  /**
   * Applies a remote equipped item ID cached from another user's profile or own profile snapshot
   * without bouncing updates back to RTDB.
   */
  fun applyRemoteEquippedId(context: Context, category: String, itemId: String, userId: String? = null) {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val normCategory = normalizeBagCategory(category)
    val cleanId = itemId.trim()
    if (cleanId.isBlank() || cleanId.equals("NONE", ignoreCase = true)) {
      unequipItemLocalOnly(context, normCategory, uid)
      return
    }
    val owned = getOwnedItems(context, uid).toMutableList()
    val existingIdx = owned.indexOfFirst { it.itemId == cleanId }
    if (existingIdx == -1 && !cleanId.startsWith("frame_svip_") && parseSvipTierFromRewardId(cleanId) == null) {
      owned.add(
        0,
        OwnedItem(
          itemId = cleanId,
          category = normCategory,
          purchaseTimestamp = System.currentTimeMillis(),
          expiryTimestamp = -1L,
          isEquipped = true
        )
      )
    }
    val updated = owned.map {
      if (normalizeBagCategory(it.category) == normCategory) {
        it.copy(isEquipped = (it.itemId == cleanId))
      } else {
        it
      }
    }
    saveOwnedItems(context, uid, updated)
    getPrefs(context).edit().putString(KEY_EQUIPPED_PREFIX + uid + "_" + normCategory, cleanId).apply()
    UserProfileStorage.notifyProfileUpdated()
  }

  fun isItemEquipped(context: Context, category: String, itemId: String, userId: String? = null): Boolean {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    return getEquippedItemId(context, normalizeBagCategory(category), uid) == itemId
  }

  /**
   * Ensures that when a user unlocks or upgrades SVIP (e.g. SVIP 1 -> SVIP 2):
   * 1. Any older/lower `frame_svip_*` frames are completely removed from owned storage.
   * 2. If an older/lower SVIP frame was currently equipped (or no frame was set yet), upgrades/equips `frame_svip_$currentVip`.
   * 3. Only the current highest unlocked `frame_svip_$currentVip` is granted into storage.
   */
  fun reconcileSvipFrameTier(context: Context, currentVip: Int, userId: String? = null) {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val prefs = getPrefs(context)
    val targetFrameId = if (currentVip in 1..10) "frame_svip_$currentVip" else null

    val owned = getOwnedItems(context, uid).toMutableList()
    val filtered = owned.filterNot { it.itemId.startsWith("frame_svip_") && it.itemId != targetFrameId }.toMutableList()
    val removedAny = filtered.size != owned.size
    if (removedAny) {
      saveOwnedItems(context, uid, filtered)
    }

    val currentEquipped = prefs.getString(KEY_EQUIPPED_PREFIX + uid + "_FRAME", null)
    if (currentEquipped != null && currentEquipped.startsWith("frame_svip_") && currentEquipped != targetFrameId) {
      prefs.edit().putString(KEY_EQUIPPED_PREFIX + uid + "_FRAME", targetFrameId ?: "NONE").apply()
    } else if (targetFrameId != null && currentEquipped == null) {
      prefs.edit().putString(KEY_EQUIPPED_PREFIX + uid + "_FRAME", targetFrameId).apply()
    }

    if (targetFrameId != null) {
      grantPermanentItem(context, targetFrameId, "FRAME", uid)
    }
  }

  /**
   * Grants a permanent item to the user's inventory without duplicates.
   */
  fun grantPermanentItem(context: Context, itemId: String, category: String, userId: String? = null) {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val owned = getOwnedItems(context, uid).toMutableList()
    val existingIndex = owned.indexOfFirst { it.itemId == itemId }
    if (existingIndex == -1) {
      val now = System.currentTimeMillis()
      owned.add(
        OwnedItem(
          itemId = itemId,
          category = category,
          purchaseTimestamp = now,
          expiryTimestamp = -1L,
          isEquipped = false
        )
      )
      saveOwnedItems(context, uid, owned)
      com.example.firebase.FirebaseServiceBridge.syncUserInventoryItemToRtdb(
        context = context,
        userId = uid,
        itemId = itemId,
        category = normalizeBagCategory(category),
        purchaseTimestamp = now,
        expiryTimestamp = -1L,
        isEquipped = false
      )
    }
  }

  fun hasItem(context: Context, itemId: String, userId: String? = null): Boolean {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    parseSvipTierFromRewardId(itemId)?.let { tier ->
      return VipSystem.calculateVIPLevel(UserProfileStorage.getTotalRecharge(context, uid)) >= tier
    }
    return getOwnedItems(context, uid).any { it.itemId == itemId && !it.isExpired }
  }

  // ---------------------------------------------------------------------------
  // PURCHASE SYSTEM (Diamond Transactions with Real Balance Deductions)
  // ---------------------------------------------------------------------------

  fun purchaseItem(context: Context, item: StoreItem, userId: String? = null): PurchaseResult {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val price = if (item.diamondPrice > 0L) item.diamondPrice else item.coinPrice
    val currentDiamonds = UserProfileStorage.getDiamondBalance(context, uid)

    if (price > 0L) {
      if (currentDiamonds < price) {
        val needed = price - currentDiamonds
        return PurchaseResult.InsufficientCoins(currentCoins = currentDiamonds, price = price, needed = needed)
      }
      val deducted = UserProfileStorage.deductDiamonds(context, price, uid)
      if (!deducted) {
        return PurchaseResult.Error("Failed to deduct diamonds")
      }
    }

    val now = System.currentTimeMillis()
    val validityMs = if (item.durationDays > 0) {
      item.durationDays.toLong() * 24L * 60L * 60L * 1000L
    } else {
      7L * 24L * 60L * 60L * 1000L // Default 7 days validity
    }
    val expiry = now + validityMs

    val ownedList = getOwnedItems(context, uid).toMutableList()
    ownedList.removeAll { it.itemId == item.id }
    ownedList.add(
      0,
      OwnedItem(
        itemId = item.id,
        category = item.category,
        purchaseTimestamp = now,
        expiryTimestamp = expiry,
        isEquipped = true
      )
    )
    saveOwnedItems(context, uid, ownedList)

    // Auto-apply/equip to user profile!
    equipItem(context, item.category, item.id, uid)

    // Record persistent transaction history
    val txId = "TX_${System.currentTimeMillis()}_${(1000..9999).random()}"
    val txRecord = PurchaseTransactionRecord(
      id = txId,
      itemId = item.id,
      itemName = item.name,
      category = item.category,
      diamondsSpent = price,
      timestamp = now,
      validityText = item.durationText,
      type = "PURCHASE",
      status = "SUCCESS"
    )
    saveTransaction(context, txRecord, uid)
    com.example.firebase.FirebaseServiceBridge.syncUserInventoryItemToRtdb(
      context = context,
      userId = uid,
      itemId = item.id,
      category = normalizeBagCategory(item.category),
      purchaseTimestamp = now,
      expiryTimestamp = expiry,
      isEquipped = true,
      itemName = item.name
    )
    if (com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)) {
      CoroutineScope(Dispatchers.IO).launch {
        com.example.firebase.FirebaseCloudFunctionsClient.purchaseStoreItem(
          context = context.applicationContext ?: context,
          requestId = txId,
          buyerUserId = uid,
          recipientUserId = uid,
          itemId = item.id,
          itemName = item.name,
          category = normalizeBagCategory(item.category),
          priceDiamonds = price,
          durationDays = if (item.durationDays > 0) item.durationDays else 7,
          autoEquip = true
        )
      }
    }

    val remainingDiamonds = UserProfileStorage.getDiamondBalance(context, uid)
    return PurchaseResult.Success(item = item, remainingCoins = remainingDiamonds)
  }

  /**
   * Extends the validity of an existing item by 7 days using Diamonds.
   * If item is currently active: expiry = currentExpiry + 7 days.
   * If item is expired: expiry = now + 7 days.
   */
  fun extendItem(context: Context, item: StoreItem, userId: String? = null): PurchaseResult {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val price = if (item.diamondPrice > 0L) item.diamondPrice else item.coinPrice
    val currentDiamonds = UserProfileStorage.getDiamondBalance(context, uid)

    if (price > 0L) {
      if (currentDiamonds < price) {
        val needed = price - currentDiamonds
        return PurchaseResult.InsufficientCoins(currentCoins = currentDiamonds, price = price, needed = needed)
      }
      val deducted = UserProfileStorage.deductDiamonds(context, price, uid)
      if (!deducted) {
        return PurchaseResult.Error("Failed to deduct diamonds")
      }
    }

    val now = System.currentTimeMillis()
    val extensionMs = 7L * 24L * 60L * 60L * 1000L // 7 Days

    val ownedList = getOwnedItems(context, uid).toMutableList()
    val existingIndex = ownedList.indexOfFirst { it.itemId == item.id }
    val newExpiry: Long
    if (existingIndex != -1) {
      val existing = ownedList[existingIndex]
      newExpiry = if (existing.expiryTimestamp > now) {
        existing.expiryTimestamp + extensionMs
      } else {
        now + extensionMs
      }
      ownedList[existingIndex] = existing.copy(expiryTimestamp = newExpiry, isEquipped = true)
    } else {
      newExpiry = now + extensionMs
      ownedList.add(
        0,
        OwnedItem(
          itemId = item.id,
          category = item.category,
          purchaseTimestamp = now,
          expiryTimestamp = newExpiry,
          isEquipped = true
        )
      )
    }
    saveOwnedItems(context, uid, ownedList)
    equipItem(context, item.category, item.id, uid)

    // Record extension transaction
    val txId = "TX_EXT_${System.currentTimeMillis()}_${(1000..9999).random()}"
    val txRecord = PurchaseTransactionRecord(
      id = txId,
      itemId = item.id,
      itemName = item.name,
      category = item.category,
      diamondsSpent = price,
      timestamp = now,
      validityText = "+7 Days",
      type = "EXTEND",
      status = "SUCCESS"
    )
    saveTransaction(context, txRecord, uid)
    com.example.firebase.FirebaseServiceBridge.syncUserInventoryItemToRtdb(
      context = context,
      userId = uid,
      itemId = item.id,
      category = normalizeBagCategory(item.category),
      purchaseTimestamp = now,
      expiryTimestamp = newExpiry,
      isEquipped = true,
      itemName = item.name
    )
    if (com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)) {
      CoroutineScope(Dispatchers.IO).launch {
        com.example.firebase.FirebaseCloudFunctionsClient.purchaseStoreItem(
          context = context.applicationContext ?: context,
          requestId = txId,
          buyerUserId = uid,
          recipientUserId = uid,
          itemId = item.id,
          itemName = item.name,
          category = normalizeBagCategory(item.category),
          priceDiamonds = price,
          durationDays = 7,
          autoEquip = true
        )
      }
    }

    val remainingDiamonds = UserProfileStorage.getDiamondBalance(context, uid)
    return PurchaseResult.Success(item = item, remainingCoins = remainingDiamonds)
  }

  // ---------------------------------------------------------------------------
  // PURCHASE & EXTENSION TRANSACTION HISTORY
  // ---------------------------------------------------------------------------

  fun saveTransaction(context: Context, record: PurchaseTransactionRecord, userId: String? = null) {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val list = getTransactionHistory(context, uid).toMutableList()
    list.add(0, record)
    val arr = JSONArray()
    list.take(100).forEach { tx ->
      val obj = JSONObject().apply {
        put("id", tx.id)
        put("itemId", tx.itemId)
        put("itemName", tx.itemName)
        put("category", tx.category)
        put("diamondsSpent", tx.diamondsSpent)
        put("timestamp", tx.timestamp)
        put("validityText", tx.validityText)
        put("type", tx.type)
        put("status", tx.status)
      }
      arr.put(obj)
    }
    getPrefs(context).edit().putString(KEY_TRANSACTIONS_PREFIX + uid, arr.toString()).apply()
  }

  fun getTransactionHistory(context: Context, userId: String? = null): List<PurchaseTransactionRecord> {
    val uid = userId ?: UserProfileStorage.getActiveUserId(context)
    val raw = getPrefs(context).getString(KEY_TRANSACTIONS_PREFIX + uid, null) ?: return emptyList()
    val list = mutableListOf<PurchaseTransactionRecord>()
    try {
      val arr = JSONArray(raw)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        list.add(
          PurchaseTransactionRecord(
            id = obj.optString("id", "TX_${i}"),
            itemId = obj.optString("itemId", ""),
            itemName = obj.optString("itemName", "Item"),
            category = obj.optString("category", "STORE"),
            diamondsSpent = obj.optLong("diamondsSpent", 0L),
            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
            validityText = obj.optString("validityText", "7 Days"),
            type = obj.optString("type", "PURCHASE"),
            status = obj.optString("status", "SUCCESS")
          )
        )
      }
    } catch (_: Exception) {}
    return list
  }

  /**
   * Adds an Owner-configured Store or SVIP item with gallery image persistence and duration rules
   * (24 Hours, 7 Days, 15 Days, 1 Month / 30 Days, etc.).
   */
  fun addCustomAdminItem(
    context: Context,
    category: String,
    name: String,
    priceDiamonds: Long,
    durationDays: Int,
    durationLabel: String,
    sourceImageUri: String?,
    presetStyle: String = "CUSTOM"
  ): StoreItem {
    val persistedUri = if (!sourceImageUri.isNullOrBlank()) {
      DynamicBannerStorage.copyUriToInternalStorage(context, sourceImageUri, "store_${category.lowercase()}")
    } else null
    val item = StoreItem(
      id = "${category.lowercase()}_${System.currentTimeMillis()}",
      category = category.uppercase(),
      name = name.trim(),
      durationText = durationLabel.uppercase(),
      durationDays = durationDays.coerceAtLeast(1),
      coinPrice = priceDiamonds.coerceAtLeast(0L),
      diamondPrice = priceDiamonds.coerceAtLeast(0L),
      imageUrl = persistedUri,
      presetStyle = presetStyle,
      isActive = true,
      description = "${name.trim()} (${durationLabel})"
    )
    addItem(context, item)
    return item
  }

  /**
   * Grants and auto-equips a Giveaway frame directly to a user without listing it in the public Store catalog.
   */
  fun grantGiveawayFrameToUser(
    context: Context,
    targetUserId: String,
    grantId: String,
    title: String,
    imageUri: String?,
    durationMs: Long,
    durationLabel: String,
    explicitExpiryMs: Long? = null
  ): StoreItem {
    val uid = targetUserId.trim()
    val itemId = "giveaway_$grantId"
    val persistedUri = if (!imageUri.isNullOrBlank()) {
      DynamicBannerStorage.copyUriToInternalStorage(context, imageUri, "giveaway_frame_$grantId")
    } else null
    val durationDays = if (durationMs <= 0L) -1 else ((durationMs / 86_400_000L).toInt().coerceAtLeast(1))
    val item = StoreItem(
      id = itemId,
      category = "FRAME",
      name = title.trim().ifBlank { "Giveaway Frame" },
      durationText = durationLabel.uppercase(),
      durationDays = durationDays,
      coinPrice = 0L,
      diamondPrice = 0L,
      imageUrl = persistedUri,
      presetStyle = "CUSTOM_FRAME",
      isActive = false,
      description = "Exclusive Giveaway Frame ($durationLabel)"
    )
    addItem(context, item)

    val now = System.currentTimeMillis()
    val expiry = explicitExpiryMs ?: if (durationMs <= 0L) -1L else now + durationMs
    val ownedList = getOwnedItems(context, uid).toMutableList()
    ownedList.removeAll { it.itemId == itemId }
    ownedList.add(
      0,
      OwnedItem(
        itemId = itemId,
        category = "FRAME",
        purchaseTimestamp = now,
        expiryTimestamp = expiry,
        isEquipped = true
      )
    )
    saveOwnedItems(context, uid, ownedList)
    equipItem(context, "FRAME", itemId, uid)
    com.example.firebase.FirebaseServiceBridge.syncUserInventoryItemToRtdb(
      context = context,
      userId = uid,
      itemId = itemId,
      category = "FRAME",
      purchaseTimestamp = now,
      expiryTimestamp = expiry,
      isEquipped = true,
      itemName = item.name
    )
    UserProfileStorage.notifyProfileUpdated()
    return item
  }

  fun revokeGiveawayFrameForUser(context: Context, targetUserId: String, grantId: String) {
    val uid = targetUserId.trim()
    val itemId = "giveaway_$grantId"
    val ownedList = getOwnedItems(context, uid).filterNot { it.itemId == itemId }
    saveOwnedItems(context, uid, ownedList)
    com.example.firebase.FirebaseServiceBridge.removeUserInventoryItemInRtdb(context, uid, itemId)
    if (getPrefs(context).getString(KEY_EQUIPPED_PREFIX + uid + "_FRAME", null) == itemId) {
      unequipItem(context, "FRAME", uid)
    } else {
      UserProfileStorage.notifyProfileUpdated()
    }
  }

  /**
   * Returns only active dynamic items stored in SharedPreferences (excluding legacy hardcoded defaults)
   * so the new Store starts completely clean & blank unless Owner/Admin publishes items.
   */
  fun getDynamicAdminStoreItems(context: Context): List<StoreItem> {
    val rawJson = getPrefs(context).getString(KEY_STORE_ITEMS, null) ?: return emptyList()
    val list = mutableListOf<StoreItem>()
    try {
      val arr = JSONArray(rawJson)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val id = obj.optString("id")
        if (id.isBlank()) continue
        if (id.startsWith("giveaway_")) continue
        if (storeFrames.any { it.id == id } || storeVehicles.any { it.id == id }) continue
        val isActive = obj.optBoolean("isActive", true)
        if (!isActive) continue
        val coinPrice = obj.optLong("coinPrice", 0L)
        val diamondPrice = obj.optLong("diamondPrice", coinPrice)
        list.add(
          StoreItem(
            id = id,
            category = obj.optString("category", "FRAME"),
            name = obj.optString("name", id),
            durationText = obj.optString("durationText", "1 WEEK"),
            durationDays = obj.optInt("durationDays", 7),
            coinPrice = diamondPrice,
            diamondPrice = diamondPrice,
            imageUrl = if (obj.has("imageUrl") && !obj.isNull("imageUrl")) obj.getString("imageUrl") else null,
            presetStyle = obj.optString("presetStyle", "CUSTOM_FRAME"),
            isActive = true,
            description = obj.optString("description", "")
          )
        )
      }
    } catch (_: Exception) {
    }
    return list
  }

  fun parseDurationLabelToDays(durationLabel: String): Int {
    val norm = durationLabel.trim().lowercase()
    return when {
      norm.contains("day") -> norm.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(1) ?: 1
      norm.contains("week") -> (norm.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(1) ?: 1) * 7
      norm.contains("month") -> (norm.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(1) ?: 1) * 30
      norm.contains("year") -> (norm.filter { it.isDigit() }.toIntOrNull()?.coerceAtLeast(1) ?: 1) * 365
      norm.contains("perm") || norm.contains("unlim") -> -1
      else -> 30
    }
  }

  fun purchaseFromNewStore(
    context: Context,
    buyerUserId: String,
    itemId: String,
    itemName: String,
    category: String,
    price: Long,
    durationLabel: String,
    recipientUserId: String,
    isGift: Boolean,
    imageUrl: String? = null
  ): PurchaseResult {
    val cleanBuyer = buyerUserId.trim().ifBlank { UserProfileStorage.getActiveUserId(context) }
    val cleanRecipient = recipientUserId.trim()
    if (cleanRecipient.isBlank()) {
      return PurchaseResult.Error("Enter Account ID")
    }
    val safePrice = price.coerceAtLeast(0L)
    val currentBalance = UserProfileStorage.getDiamondBalance(context, cleanBuyer)
    if (safePrice > 0L) {
      if (currentBalance < safePrice) {
        return PurchaseResult.InsufficientCoins(
          currentCoins = currentBalance,
          price = safePrice,
          needed = safePrice - currentBalance
        )
      }
      if (!UserProfileStorage.deductDiamonds(context, safePrice, cleanBuyer)) {
        return PurchaseResult.Error("Failed to deduct balance")
      }
    }

    val normalizedCategory = normalizeBagCategory(category)
    val durationDays = parseDurationLabelToDays(durationLabel)
    val now = System.currentTimeMillis()
    val expiry = if (durationDays <= 0) -1L else now + durationDays.toLong() * 86_400_000L

    // Ensure catalog lookup succeeds for all 6 Bag categories (Cars, Profile, Frame, Theme, VIP, Lucky ID)
    val resolvedId = itemId.ifBlank { "${normalizedCategory.lowercase()}_$now" }
    val existingCatalogItem = getAllItems(context).find { it.id == resolvedId }
    val storeItem = existingCatalogItem ?: StoreItem(
      id = resolvedId,
      category = normalizedCategory,
      name = itemName.ifBlank { resolvedId },
      durationText = durationLabel.uppercase(),
      durationDays = durationDays,
      coinPrice = safePrice,
      diamondPrice = safePrice,
      imageUrl = imageUrl?.takeIf { it.isNotBlank() },
      presetStyle = "CUSTOM_$normalizedCategory",
      isActive = false,
      description = "${itemName.ifBlank { resolvedId }} ($durationLabel)"
    )
    if (existingCatalogItem == null) {
      addItem(context, storeItem)
    }

    val shouldAutoEquip = !isGift && normalizedCategory in setOf("FRAME", "VEHICLE", "THEME", "PROFILE", "BUBBLE")
    val ownedList = getOwnedItems(context, cleanRecipient).toMutableList()
    ownedList.removeAll { it.itemId == resolvedId }
    ownedList.add(
      0,
      OwnedItem(
        itemId = resolvedId,
        category = normalizedCategory,
        purchaseTimestamp = now,
        expiryTimestamp = expiry,
        isEquipped = shouldAutoEquip
      )
    )
    saveOwnedItems(context, cleanRecipient, ownedList)

    if (shouldAutoEquip) {
      equipItem(context, normalizedCategory, resolvedId, cleanRecipient)
    } else if (normalizedCategory == "VIP") {
      UserProfileStorage.setVipEnabled(context, cleanRecipient, true)
    }

    val txId = "TX_${now}_${(1000..9999).random()}"
    saveTransaction(
      context = context,
      record = PurchaseTransactionRecord(
        id = txId,
        itemId = resolvedId,
        itemName = storeItem.name,
        category = normalizedCategory,
        diamondsSpent = safePrice,
        timestamp = now,
        validityText = durationLabel,
        type = if (isGift) "GIFT" else "PURCHASE",
        status = "SUCCESS"
      ),
      userId = cleanBuyer
    )
    com.example.firebase.FirebaseServiceBridge.syncUserInventoryItemToRtdb(
      context = context,
      userId = cleanRecipient,
      itemId = resolvedId,
      category = normalizedCategory,
      purchaseTimestamp = now,
      expiryTimestamp = expiry,
      isEquipped = shouldAutoEquip,
      itemName = storeItem.name
    )
    if (com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(context)) {
      CoroutineScope(Dispatchers.IO).launch {
        com.example.firebase.FirebaseCloudFunctionsClient.purchaseStoreItem(
          context = context.applicationContext ?: context,
          requestId = txId,
          buyerUserId = cleanBuyer,
          recipientUserId = cleanRecipient,
          itemId = resolvedId,
          itemName = storeItem.name,
          category = normalizedCategory,
          priceDiamonds = safePrice,
          durationDays = durationDays,
          autoEquip = shouldAutoEquip
        )
      }
    }
    UserProfileStorage.notifyProfileUpdated()
    val remaining = UserProfileStorage.getDiamondBalance(context, cleanBuyer)
    return PurchaseResult.Success(item = storeItem, remainingCoins = remaining)
  }
}
