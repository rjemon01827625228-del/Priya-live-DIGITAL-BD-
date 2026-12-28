package com.example.ui.storage

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class BannerSlot(val label: String) {
  LIVE_PARTY_TOP("Live & Party Top Banner"),
  MEDAL_RANKING("Medal / Top Gifter Banner"),
  ENTRY_POSTER("App Entry Poster"),
  PARTY_ROOM_SKIN("Party Room Background Skin")
}

data class ManagedBannerEntry(
  val id: String,
  val title: String,
  val slot: BannerSlot,
  val imageUri: String,
  val countryScope: String = "ALL",
  val createdAtMs: Long = System.currentTimeMillis()
)

object DynamicBannerStorage {
  private const val PREFS_NAME = "priya_dynamic_banners_v1"
  private const val KEY_BANNERS = "banners_json"
  private const val KEY_DELETED_BANNER_IDS = "deleted_banner_ids_json"

  private val _bannersFlow = MutableStateFlow<List<ManagedBannerEntry>>(emptyList())
  val bannersFlow: StateFlow<List<ManagedBannerEntry>> = _bannersFlow.asStateFlow()

  private val _deletedBannerIdsFlow = MutableStateFlow<Set<String>>(emptySet())
  val deletedBannerIdsFlow: StateFlow<Set<String>> = _deletedBannerIdsFlow.asStateFlow()

  private var initialized = false
  private var deletedInitialized = false

  fun getDeletedBannerIds(context: Context): Set<String> {
    if (!deletedInitialized) {
      loadDeletedIdsFromPrefs(context)
    }
    return _deletedBannerIdsFlow.value
  }

  fun markBannerDeleted(context: Context, bannerId: String) {
    val cleanId = bannerId.trim()
    if (cleanId.isBlank()) return
    val next = getDeletedBannerIds(context) + cleanId
    saveDeletedIdsToPrefs(context, next)
  }

  fun unmarkBannerDeleted(context: Context, bannerId: String) {
    val cleanId = bannerId.trim()
    if (cleanId.isBlank()) return
    val next = getDeletedBannerIds(context) - cleanId
    saveDeletedIdsToPrefs(context, next)
  }

  fun replaceDeletedBannerIdsFromRemote(context: Context, deletedIds: Collection<String>): Set<String> {
    val clean = deletedIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
    saveDeletedIdsToPrefs(context, clean)
    val filteredBanners = getBanners(context).filterNot { it.id in clean }
    saveToPrefs(context, filteredBanners)
    return clean
  }

  fun getBanners(context: Context): List<ManagedBannerEntry> {
    if (!deletedInitialized) {
      loadDeletedIdsFromPrefs(context)
    }
    if (!initialized) {
      loadFromPrefs(context)
    }
    return _bannersFlow.value
  }

  fun getBannersForSlot(context: Context, slot: BannerSlot): List<ManagedBannerEntry> {
    val deletedIds = getDeletedBannerIds(context)
    return getBanners(context).filter { it.slot == slot && it.id !in deletedIds }
  }

  fun addBanner(
    context: Context,
    title: String,
    slot: BannerSlot,
    sourceUri: String,
    countryScope: String = "ALL"
  ): ManagedBannerEntry {
    val id = "ban_${UUID.randomUUID().toString().take(8)}"
    unmarkBannerDeleted(context, id)
    val persistedPath = copyUriToInternalStorage(context, sourceUri, "banner_${slot.name.lowercase()}")
    val entry = ManagedBannerEntry(
      id = id,
      title = title.ifBlank { slot.label },
      slot = slot,
      imageUri = persistedPath,
      countryScope = countryScope.ifBlank { "ALL" }
    )
    val next = listOf(entry) + getBanners(context).filterNot { it.id == id }
    saveToPrefs(context, next)
    return entry
  }

  fun removeBanner(context: Context, bannerId: String) {
    val cleanId = bannerId.trim()
    if (cleanId.isBlank()) return
    markBannerDeleted(context, cleanId)
    val next = getBanners(context).filterNot { it.id == cleanId }
    saveToPrefs(context, next)
  }

  fun replaceFromRemote(context: Context, remoteEntries: List<ManagedBannerEntry>): List<ManagedBannerEntry> {
    val deletedIds = getDeletedBannerIds(context)
    val existingById = getBanners(context).associateBy { it.id }
    val merged = remoteEntries
      .filterNot { it.id in deletedIds }
      .map { remote ->
        val local = existingById[remote.id]
        val resolvedUri = when {
          local != null && local.imageUri.startsWith("file://") &&
            (remote.imageUri.isBlank() || remote.imageUri.startsWith("content://")) -> local.imageUri
          else -> remote.imageUri
        }
        remote.copy(imageUri = resolvedUri)
      }.sortedByDescending { it.createdAtMs }
    saveToPrefs(context, merged)
    return merged
  }

  fun copyUriToInternalStorage(context: Context, uriString: String, prefix: String): String {
    if (uriString.isBlank()) return ""
    if (!uriString.startsWith("content://")) return uriString
    return try {
      val parsed = Uri.parse(uriString)
      val mimeType = context.contentResolver.getType(parsed)?.lowercase().orEmpty()
      val displayName = try {
        context.contentResolver.query(parsed, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
          if (c.moveToFirst()) c.getString(0) else null
        }.orEmpty()
      } catch (_: Throwable) { "" }
      val lowerName = displayName.lowercase()
      val lowerUri = uriString.substringBefore('?').lowercase()
      val looksSvgaByHeader = try {
        context.contentResolver.openInputStream(parsed)?.use { input ->
          val probe = ByteArray(1024)
          val count = input.read(probe)
          if (count > 4) com.example.ui.components.SvgaCodec.isSvgaFileBytes(probe.copyOf(count)) else false
        } ?: false
      } catch (_: Throwable) { false }

      val ext = when {
        lowerName.endsWith(".svga") || lowerUri.endsWith(".svga") || looksSvgaByHeader -> "svga"
        mimeType.contains("mp4") || lowerName.endsWith(".mp4") || lowerUri.endsWith(".mp4") -> "mp4"
        mimeType.contains("webm") || lowerName.endsWith(".webm") || lowerUri.endsWith(".webm") -> "webm"
        mimeType.contains("quicktime") || mimeType.contains("mov") || lowerName.endsWith(".mov") || lowerUri.endsWith(".mov") -> "mov"
        mimeType.contains("video") -> "mp4"
        mimeType.contains("gif") || lowerName.endsWith(".gif") || lowerUri.endsWith(".gif") -> "gif"
        mimeType.contains("webp") || lowerName.endsWith(".webp") || lowerUri.endsWith(".webp") -> "webp"
        mimeType.contains("png") || lowerName.endsWith(".png") || lowerUri.endsWith(".png") -> "png"
        lowerName.endsWith(".mkv") || lowerUri.endsWith(".mkv") -> "mkv"
        else -> "jpg"
      }
      val dir = File(context.filesDir, "admin_assets").apply { mkdirs() }
      val target = File(dir, "${prefix}_${System.currentTimeMillis()}.$ext")
      context.contentResolver.openInputStream(parsed)?.use { input ->
        FileOutputStream(target).use { output ->
          input.copyTo(output)
        }
      }
      Uri.fromFile(target).toString()
    } catch (_: Exception) {
      uriString
    }
  }

  private fun loadDeletedIdsFromPrefs(context: Context) {
    deletedInitialized = true
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_DELETED_BANNER_IDS, null)
    if (raw.isNullOrBlank()) {
      _deletedBannerIdsFlow.value = emptySet()
      return
    }
    val set = linkedSetOf<String>()
    try {
      val arr = JSONArray(raw)
      for (i in 0 until arr.length()) {
        val id = arr.optString(i).trim()
        if (id.isNotBlank()) set.add(id)
      }
    } catch (_: Exception) {
    }
    _deletedBannerIdsFlow.value = set
  }

  private fun saveDeletedIdsToPrefs(context: Context, ids: Set<String>) {
    deletedInitialized = true
    _deletedBannerIdsFlow.value = ids
    val arr = JSONArray()
    ids.forEach { arr.put(it) }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_DELETED_BANNER_IDS, arr.toString())
      .apply()
  }

  private fun loadFromPrefs(context: Context) {
    initialized = true
    val deletedIds = getDeletedBannerIds(context)
    val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_BANNERS, null)
    if (raw.isNullOrBlank()) {
      _bannersFlow.value = emptyList()
      return
    }
    val list = mutableListOf<ManagedBannerEntry>()
    try {
      val arr = JSONArray(raw)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val id = obj.optString("id")
        if (id.isBlank() || id in deletedIds) continue
        val slot = BannerSlot.entries.firstOrNull { it.name == obj.optString("slot") } ?: BannerSlot.LIVE_PARTY_TOP
        list.add(
          ManagedBannerEntry(
            id = id,
            title = obj.optString("title"),
            slot = slot,
            imageUri = obj.optString("imageUri"),
            countryScope = obj.optString("countryScope", "ALL"),
            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis())
          )
        )
      }
    } catch (_: Exception) {
    }
    _bannersFlow.value = list
  }

  private fun saveToPrefs(context: Context, list: List<ManagedBannerEntry>) {
    initialized = true
    _bannersFlow.value = list
    val arr = JSONArray()
    list.forEach { b ->
      arr.put(
        JSONObject().apply {
          put("id", b.id)
          put("title", b.title)
          put("slot", b.slot.name)
          put("imageUri", b.imageUri)
          put("countryScope", b.countryScope)
          put("createdAtMs", b.createdAtMs)
        }
      )
    }
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_BANNERS, arr.toString())
      .apply()
  }
}
