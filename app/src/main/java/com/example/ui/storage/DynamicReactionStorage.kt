package com.example.ui.storage

import android.content.Context
import com.example.ui.components.SvgaCodec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class CustomReactionItem(
    val id: String,
    val name: String,
    val category: String = "All", // All, Love, Fun, CP, SVIP
    val imageUri: String = "",
    val isSvga: Boolean = false
)

object DynamicReactionStorage {
    private const val PREF_NAME = "priya_dynamic_reactions_v1"
    private const val KEY_REACTIONS = "reactions_json"

    val REACTION_CATEGORIES = listOf("All", "Love", "Fun", "CP", "SVIP")

    private val _reactionsFlow = MutableStateFlow<List<CustomReactionItem>>(emptyList())
    val reactionsFlow: StateFlow<List<CustomReactionItem>> = _reactionsFlow.asStateFlow()

    @Synchronized
    fun getReactions(context: Context): List<CustomReactionItem> {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_REACTIONS, null)
        val parsed = if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching {
                val array = JSONArray(raw)
                buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        val id = obj.optString("id").trim()
                        if (id.isNotBlank()) {
                            add(
                                CustomReactionItem(
                                    id = id,
                                    name = obj.optString("name", "Reaction"),
                                    category = obj.optString("category", "All").ifBlank { "All" },
                                    imageUri = obj.optString("imageUri", ""),
                                    isSvga = obj.optBoolean("isSvga", false)
                                )
                            )
                        }
                    }
                }
            }.getOrDefault(emptyList())
        }
        _reactionsFlow.value = parsed
        return parsed
    }

    @Synchronized
    fun saveReaction(context: Context, item: CustomReactionItem): List<CustomReactionItem> {
        val current = getReactions(context).toMutableList()
        val persistedUri = if (item.imageUri.startsWith("content://")) {
            DynamicBannerStorage.copyUriToInternalStorage(context, item.imageUri, "reactions")
        } else {
            item.imageUri
        }
        val normalized = item.copy(
            id = item.id.ifBlank { "rx_${System.currentTimeMillis()}" },
            name = item.name.trim().ifBlank { "Reaction" },
            category = item.category.ifBlank { "All" },
            imageUri = persistedUri,
            isSvga = item.isSvga || SvgaCodec.isSvgaMediaSource(persistedUri)
        )
        val idx = current.indexOfFirst { it.id == normalized.id }
        if (idx >= 0) {
            current[idx] = normalized
        } else {
            current.add(0, normalized)
        }
        persistList(context, current)
        return current
    }

    @Synchronized
    fun deleteReaction(context: Context, id: String): List<CustomReactionItem> {
        val updated = getReactions(context).filterNot { it.id == id }
        persistList(context, updated)
        return updated
    }

    private fun persistList(context: Context, reactions: List<CustomReactionItem>) {
        val array = JSONArray()
        reactions.forEach { rx ->
            array.put(
                JSONObject().apply {
                    put("id", rx.id)
                    put("name", rx.name)
                    put("category", rx.category)
                    put("imageUri", rx.imageUri)
                    put("isSvga", rx.isSvga)
                }
            )
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REACTIONS, array.toString())
            .apply()
        _reactionsFlow.value = reactions
    }
}
