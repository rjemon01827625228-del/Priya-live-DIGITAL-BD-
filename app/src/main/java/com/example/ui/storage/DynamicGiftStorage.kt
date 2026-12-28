package com.example.ui.storage

import android.content.Context
import com.example.admin.model.VirtualGiftItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class GiftCategoryItem(
    val categoryId: String,
    val name: String,
    val sortOrder: Int = 100,
    val rules: String = "",
    val imageUri: String = ""
)

object DynamicGiftStorage {
    private const val PREF_NAME = "priya_dynamic_gifts_v1"
    private const val KEY_GIFTS = "gifts_json"
    private const val KEY_CATEGORIES = "categories_json"
    private const val KEY_HIDDEN_BUILTIN_GIFTS = "hidden_builtin_gifts_json"

    val DEFAULT_CATEGORIES = listOf(
        GiftCategoryItem("cat_popular", "Popular", sortOrder = 10),
        GiftCategoryItem("cat_luxury", "Luxury", sortOrder = 20),
        GiftCategoryItem("cat_romantic", "Romantic", sortOrder = 30),
        GiftCategoryItem("cat_video", "Video", sortOrder = 40),
        GiftCategoryItem("cat_vip", "VIP", sortOrder = 50),
        GiftCategoryItem("cat_event", "Event", sortOrder = 60)
    )

    private val _giftsFlow = MutableStateFlow<List<VirtualGiftItem>>(emptyList())
    val giftsFlow: StateFlow<List<VirtualGiftItem>> = _giftsFlow.asStateFlow()

    private val _categoriesFlow = MutableStateFlow<List<GiftCategoryItem>>(emptyList())
    val categoriesFlow: StateFlow<List<GiftCategoryItem>> = _categoriesFlow.asStateFlow()

    private val _hiddenBuiltinGiftIdsFlow = MutableStateFlow<Set<String>>(emptySet())
    val hiddenBuiltinGiftIdsFlow: StateFlow<Set<String>> = _hiddenBuiltinGiftIdsFlow.asStateFlow()

    @Synchronized
    fun getGifts(context: Context): List<VirtualGiftItem> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_GIFTS, null)
        val parsed = if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        add(
                            VirtualGiftItem(
                                giftId = obj.optString("giftId"),
                                name = obj.optString("name"),
                                category = obj.optString("category", "Popular"),
                                priceDiamonds = obj.optLong("priceDiamonds", 10L),
                                effectLabel = obj.optString("effectLabel", "Animated Pop"),
                                isEnabled = obj.optBoolean("isEnabled", true),
                                emoji = obj.optString("emoji", "🎁").ifBlank { "🎁" },
                                imageUri = obj.optString("imageUri", ""),
                                videoUri = obj.optString("videoUri", ""),
                                vipOnly = obj.optBoolean("vipOnly", false)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
        _giftsFlow.value = parsed
        return parsed
    }

    @Synchronized
    fun saveGift(context: Context, gift: VirtualGiftItem): List<VirtualGiftItem> {
        val current = getGifts(context).toMutableList()
        val persistedImageUri = if (gift.imageUri.startsWith("content://")) {
            DynamicBannerStorage.copyUriToInternalStorage(context, gift.imageUri, "gifts")
        } else {
            gift.imageUri
        }
        val persistedVideoUri = if (gift.videoUri.startsWith("content://")) {
            DynamicBannerStorage.copyUriToInternalStorage(context, gift.videoUri, "gift_video")
        } else {
            gift.videoUri
        }
        val normalized = gift.copy(
            emoji = gift.emoji.ifBlank { "🎁" },
            imageUri = persistedImageUri,
            videoUri = persistedVideoUri
        )
        val idx = current.indexOfFirst { it.giftId == normalized.giftId }
        if (idx >= 0) {
            current[idx] = normalized
        } else {
            current.add(normalized)
        }
        persistList(context, current)
        return current
    }

    @Synchronized
    fun deleteGift(context: Context, giftId: String): List<VirtualGiftItem> {
        val updated = getGifts(context).filterNot { it.giftId == giftId }
        persistList(context, updated)
        return updated
    }

    @Synchronized
    fun replaceFromRemote(context: Context, gifts: List<VirtualGiftItem>): List<VirtualGiftItem> {
        val normalized = gifts.map {
            it.copy(emoji = it.emoji.ifBlank { "🎁" })
        }
        persistList(context, normalized)
        return normalized
    }

    @Synchronized
    fun getCategories(context: Context): List<GiftCategoryItem> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CATEGORIES, null)
        val parsed = if (raw.isNullOrBlank()) {
            DEFAULT_CATEGORIES
        } else {
            runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val name = obj.optString("name").trim()
                        if (name.isNotBlank()) {
                            add(
                                GiftCategoryItem(
                                    categoryId = obj.optString("categoryId").ifBlank { "cat_${name.lowercase()}" },
                                    name = name,
                                    sortOrder = obj.optInt("sortOrder", 100),
                                    rules = obj.optString("rules", ""),
                                    imageUri = obj.optString("imageUri", "")
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(DEFAULT_CATEGORIES)
        }.sortedWith(compareBy<GiftCategoryItem> { it.sortOrder }.thenBy { it.name.lowercase() })
        _categoriesFlow.value = parsed
        return parsed
    }

    @Synchronized
    fun saveCategory(context: Context, category: GiftCategoryItem): List<GiftCategoryItem> {
        val current = getCategories(context).toMutableList()
        val persistedImage = if (category.imageUri.startsWith("content://")) {
            DynamicBannerStorage.copyUriToInternalStorage(context, category.imageUri, "gift_cats")
        } else {
            category.imageUri
        }
        val normalized = category.copy(
            categoryId = category.categoryId.ifBlank { "cat_${System.currentTimeMillis()}" },
            name = category.name.trim(),
            imageUri = persistedImage
        )
        val idx = current.indexOfFirst { it.categoryId == normalized.categoryId }
        if (idx >= 0) {
            current[idx] = normalized
        } else {
            current.add(normalized)
        }
        val sorted = current.sortedWith(compareBy<GiftCategoryItem> { it.sortOrder }.thenBy { it.name.lowercase() })
        persistCategories(context, sorted)
        return sorted
    }

    @Synchronized
    fun deleteCategory(context: Context, categoryId: String): List<GiftCategoryItem> {
        val updated = getCategories(context).filterNot { it.categoryId == categoryId }
        persistCategories(context, updated)
        return updated
    }

    @Synchronized
    fun getHiddenBuiltinGiftIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_HIDDEN_BUILTIN_GIFTS, null)
        val parsed = if (raw.isNullOrBlank()) {
            emptySet()
        } else {
            runCatching {
                val arr = JSONArray(raw)
                buildSet {
                    for (i in 0 until arr.length()) {
                        val id = arr.optString(i).trim()
                        if (id.isNotBlank()) add(id)
                    }
                }
            }.getOrDefault(emptySet())
        }
        _hiddenBuiltinGiftIdsFlow.value = parsed
        return parsed
    }

    @Synchronized
    fun hideBuiltinGift(context: Context, giftId: String): Set<String> {
        val updated = getHiddenBuiltinGiftIds(context) + giftId
        persistHiddenBuiltinIds(context, updated)
        return updated
    }

    @Synchronized
    fun restoreBuiltinGift(context: Context, giftId: String): Set<String> {
        val updated = getHiddenBuiltinGiftIds(context) - giftId
        persistHiddenBuiltinIds(context, updated)
        return updated
    }

    @Synchronized
    fun clearAll(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_GIFTS)
            .apply()
        _giftsFlow.value = emptyList()
    }

    private fun persistList(context: Context, gifts: List<VirtualGiftItem>) {
        val array = JSONArray()
        gifts.forEach { gift ->
            array.put(
                JSONObject().apply {
                    put("giftId", gift.giftId)
                    put("name", gift.name)
                    put("category", gift.category)
                    put("priceDiamonds", gift.priceDiamonds)
                    put("effectLabel", gift.effectLabel)
                    put("isEnabled", gift.isEnabled)
                    put("emoji", gift.emoji.ifBlank { "🎁" })
                    put("imageUri", gift.imageUri)
                    put("videoUri", gift.videoUri)
                    put("vipOnly", gift.vipOnly)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GIFTS, array.toString())
            .apply()
        _giftsFlow.value = gifts
    }

    private fun persistCategories(context: Context, categories: List<GiftCategoryItem>) {
        val array = JSONArray()
        categories.forEach { cat ->
            array.put(
                JSONObject().apply {
                    put("categoryId", cat.categoryId)
                    put("name", cat.name)
                    put("sortOrder", cat.sortOrder)
                    put("rules", cat.rules)
                    put("imageUri", cat.imageUri)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CATEGORIES, array.toString())
            .apply()
        _categoriesFlow.value = categories
    }

    private fun persistHiddenBuiltinIds(context: Context, ids: Set<String>) {
        val array = JSONArray()
        ids.forEach { array.put(it) }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HIDDEN_BUILTIN_GIFTS, array.toString())
            .apply()
        _hiddenBuiltinGiftIdsFlow.value = ids
    }
}
