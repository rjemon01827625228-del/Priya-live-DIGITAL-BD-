package com.example.ui.storage

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Local persistent image storage manager for profile avatars and room covers.
 */
object LocalImageStorage {
  private const val TAG = "LocalImageStorage"
  private const val LOCAL_PROFILE_DIR = "persistent_profile_images"
  private const val LOCAL_ROOM_DIR = "persistent_room_images"

  enum class ImageType {
    PROFILE,
    ROOM_COVER
  }

  /**
   * Saves a picked Gallery or Camera URI into app internal filesDir.
   */
  fun saveUriLocally(
    context: Context,
    sourceUri: Uri,
    imageType: ImageType,
    identifier: String
  ): File? {
    return try {
      val safeId = identifier.ifBlank { "default" }.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
      try {
        context.contentResolver.takePersistableUriPermission(
          sourceUri,
          Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
      } catch (_: Exception) {
        // Not all URIs support persistable permissions
      }

      val subDirName = when (imageType) {
        ImageType.PROFILE -> LOCAL_PROFILE_DIR
        ImageType.ROOM_COVER -> LOCAL_ROOM_DIR
      }
      val dir = File(context.filesDir, subDirName)
      if (!dir.exists()) {
        dir.mkdirs()
      }

      val prefix = "${imageType.name.lowercase()}_${safeId}"
      val targetFile = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")

      val inputStream = try {
        context.contentResolver.openInputStream(sourceUri)
      } catch (_: Exception) { null }
        ?: if (sourceUri.scheme == "file") {
          sourceUri.path?.let { path ->
            try { java.io.FileInputStream(File(path)) } catch (_: Exception) { null }
          }
        } else null

      if (inputStream == null) return null
      val decodedBitmap = inputStream.use { BitmapFactory.decodeStream(it) }

      if (decodedBitmap != null) {
        val maxDim = 1080
        val scaledBitmap = if (decodedBitmap.width > maxDim || decodedBitmap.height > maxDim) {
          val ratio = minOf(
            maxDim.toFloat() / decodedBitmap.width,
            maxDim.toFloat() / decodedBitmap.height
          )
          val newW = (decodedBitmap.width * ratio).toInt().coerceAtLeast(1)
          val newH = (decodedBitmap.height * ratio).toInt().coerceAtLeast(1)
          Bitmap.createScaledBitmap(decodedBitmap, newW, newH, true)
        } else {
          decodedBitmap
        }

        FileOutputStream(targetFile).use { out ->
          scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
          out.flush()
        }
      } else {
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
          FileOutputStream(targetFile).use { output ->
            input.copyTo(output)
          }
        }
      }

      if (targetFile.exists() && targetFile.length() > 0L) {
        dir.listFiles()?.forEach { existing ->
          if (existing.absolutePath != targetFile.absolutePath &&
            existing.name.startsWith(prefix) &&
            existing.name.endsWith(".jpg")
          ) {
            existing.delete()
          }
        }
        targetFile
      } else {
        null
      }
    } catch (e: Throwable) {
      Log.e(TAG, "Failed to save URI locally ($sourceUri): ${e.message}")
      null
    }
  }

  /**
   * Returns the most recently saved local persistent file if it exists and is non-empty.
   */
  fun getLocalPersistentFile(
    context: Context,
    imageType: ImageType,
    identifier: String
  ): File? {
    val safeId = identifier.ifBlank { "default" }.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
    val subDirName = when (imageType) {
      ImageType.PROFILE -> LOCAL_PROFILE_DIR
      ImageType.ROOM_COVER -> LOCAL_ROOM_DIR
    }
    val dir = File(context.filesDir, subDirName)
    val prefix = "${imageType.name.lowercase()}_${safeId}"
    val matching = dir.listFiles()
      ?.filter {
        it.isFile &&
          it.length() > 0L &&
          it.name.endsWith(".jpg") &&
          (it.name == "$prefix.jpg" || it.name.startsWith("${prefix}_"))
      }
      ?.sortedByDescending { it.lastModified() }
      .orEmpty()
    if (matching.isNotEmpty()) return matching.first()
    val legacyFile = File(dir, "$prefix.jpg")
    return if (legacyFile.exists() && legacyFile.length() > 0L) legacyFile else null
  }

  /**
   * Persists a room picture locally and invokes [onComplete] with the permanent file URI.
   */
  fun persistRoomPicture(
    context: Context,
    roomId: String,
    sourceUri: Uri,
    onComplete: (String) -> Unit
  ) {
    val localFile = saveUriLocally(context, sourceUri, ImageType.ROOM_COVER, roomId)
    val localUriStr = localFile?.let { "file://${it.absolutePath}" } ?: sourceUri.toString()
    UserRoomStorage.updateRoom(context, "", localUriStr)
    onComplete(localUriStr)
  }

  /**
   * Resolves a potentially expired or missing URI string into a valid Coil model.
   */
  fun resolveImageModel(
    context: Context,
    candidateUri: String?,
    imageType: ImageType = ImageType.PROFILE,
    entityId: String? = null,
    defaultFallbackRes: Int
  ): Any {
    if (candidateUri.isNullOrBlank()) {
      if (!entityId.isNullOrBlank()) {
        val localFallback = getLocalPersistentFile(context, imageType, entityId)
        if (localFallback != null) return localFallback
      }
      return defaultFallbackRes
    }

    val trimmed = candidateUri.trim()

    if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
      return trimmed
    }

    if (trimmed.startsWith("data:image", ignoreCase = true)) {
      val base64Idx = trimmed.indexOf("base64,", ignoreCase = true)
      if (base64Idx >= 0) {
        val rawB64 = trimmed.substring(base64Idx + 7).trim()
        if (rawB64.isNotEmpty()) {
          val decoded = try {
            Base64.decode(rawB64, Base64.DEFAULT)
          } catch (_: Throwable) {
            null
          }
          if (decoded != null && decoded.isNotEmpty()) {
            return decoded
          }
        }
      }
    }

    if (trimmed.startsWith("file://")) {
      val path = trimmed.removePrefix("file://")
      val file = File(path)
      if (file.exists() && file.length() > 0L) {
        return file
      }
    } else if (trimmed.startsWith("/")) {
      val file = File(trimmed)
      if (file.exists() && file.length() > 0L) {
        return file
      }
    }

    if (trimmed.startsWith("content://")) {
      return try {
        val uri = Uri.parse(trimmed)
        val canRead = context.contentResolver.openInputStream(uri)?.use { true } ?: false
        if (canRead) {
          if (!entityId.isNullOrBlank()) {
            val saved = saveUriLocally(context, uri, imageType, entityId)
            if (saved != null) return saved
          }
          uri
        } else {
          if (!entityId.isNullOrBlank()) {
            val localFallback = getLocalPersistentFile(context, imageType, entityId)
            if (localFallback != null) return localFallback
          }
          defaultFallbackRes
        }
      } catch (_: Throwable) {
        if (!entityId.isNullOrBlank()) {
          val localFallback = getLocalPersistentFile(context, imageType, entityId)
          if (localFallback != null) return localFallback
        }
        defaultFallbackRes
      }
    }

    return defaultFallbackRes
  }

  /**
   * Compresses a local image URI into a compact `data:image/jpeg;base64,...` URI
   * sized safely under Firebase RTDB validation limits so cross-device peers always
   * see profile photos, room covers, and wallpapers even if Firebase Storage fails.
   */
  fun compressUriToCompactDataUri(
    context: Context,
    sourceUri: Uri,
    maxDim: Int = 320,
    maxBytes: Int = 24_000
  ): String? {
    return try {
      val inputStream = try {
        context.contentResolver.openInputStream(sourceUri)
      } catch (_: Throwable) {
        null
      } ?: if (sourceUri.scheme == "file") {
        sourceUri.path?.let { p ->
          try { java.io.FileInputStream(File(p)) } catch (_: Throwable) { null }
        }
      } else null

      val decoded = inputStream?.use { BitmapFactory.decodeStream(it) } ?: return null
      var currentDim = maxDim.coerceIn(96, 512)
      var resultUri: String? = null

      while (currentDim >= 96 && resultUri == null) {
        val ratio = minOf(
          currentDim.toFloat() / decoded.width.coerceAtLeast(1),
          currentDim.toFloat() / decoded.height.coerceAtLeast(1),
          1f
        )
        val w = (decoded.width * ratio).toInt().coerceAtLeast(1)
        val h = (decoded.height * ratio).toInt().coerceAtLeast(1)
        val scaled = if (w != decoded.width || h != decoded.height) {
          Bitmap.createScaledBitmap(decoded, w, h, true)
        } else {
          decoded
        }
        for (quality in listOf(80, 65, 50, 35)) {
          val baos = ByteArrayOutputStream()
          scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
          val bytes = baos.toByteArray()
          if (bytes.isNotEmpty()) {
            val candidate = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (candidate.length <= maxBytes) {
              resultUri = candidate
              break
            }
          }
        }
        if (scaled != decoded) {
          try { scaled.recycle() } catch (_: Throwable) {}
        }
        currentDim = (currentDim * 2) / 3
      }
      if (!decoded.isRecycled) {
        try { decoded.recycle() } catch (_: Throwable) {}
      }
      resultUri
    } catch (t: Throwable) {
      Log.w(TAG, "compressUriToCompactDataUri notice: ${t.message}")
      null
    }
  }

  fun isSvgaContentUri(context: Context, uri: Uri): Boolean {
    val raw = uri.toString()
    if (com.example.ui.components.SvgaCodec.isSvgaMediaSource(raw)) return true
    val displayName = try {
      context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
      }.orEmpty()
    } catch (_: Throwable) { "" }
    if (displayName.lowercase().endsWith(".svga")) return true
    return try {
      val stream = context.contentResolver.openInputStream(uri)
        ?: if (uri.scheme == "file") uri.path?.let { java.io.FileInputStream(File(it)) } else null
      stream?.use { input ->
        val probe = ByteArray(1024)
        val n = input.read(probe)
        n > 4 && com.example.ui.components.SvgaCodec.isSvgaFileBytes(probe.copyOf(n))
      } ?: false
    } catch (_: Throwable) {
      false
    }
  }

  fun isVideoContentUri(context: Context, uri: Uri): Boolean {
    val mime = try { context.contentResolver.getType(uri)?.lowercase().orEmpty() } catch (_: Throwable) { "" }
    if (mime.startsWith("video/")) return true
    val clean = uri.toString().substringBefore('?').lowercase()
    return clean.endsWith(".mp4") || clean.endsWith(".mov") || clean.endsWith(".webm") || clean.endsWith(".mkv")
  }

  fun resolveVideoExtension(context: Context, uri: Uri): String {
    val mime = try { context.contentResolver.getType(uri)?.lowercase().orEmpty() } catch (_: Throwable) { "" }
    val clean = uri.toString().substringBefore('?').lowercase()
    return when {
      mime.contains("webm") || clean.endsWith(".webm") -> "webm"
      mime.contains("quicktime") || clean.endsWith(".mov") -> "mov"
      clean.endsWith(".mkv") -> "mkv"
      else -> "mp4"
    }
  }

  fun saveRawMediaLocally(
    context: Context,
    sourceUri: Uri,
    subDir: String = "persistent_catalog_media",
    prefix: String = "asset",
    extension: String = "svga"
  ): File? {
    return try {
      val dir = File(context.filesDir, subDir).apply { mkdirs() }
      val safePrefix = prefix.ifBlank { "asset" }.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
      val target = File(dir, "${safePrefix}_${System.currentTimeMillis()}.$extension")
      val inputStream = try {
        context.contentResolver.openInputStream(sourceUri)
      } catch (_: Throwable) { null }
        ?: if (sourceUri.scheme == "file") {
          sourceUri.path?.let { path ->
            try { java.io.FileInputStream(File(path)) } catch (_: Throwable) { null }
          }
        } else null
      inputStream?.use { input ->
        FileOutputStream(target).use { output ->
          input.copyTo(output)
          output.flush()
        }
      }
      target.takeIf { it.exists() && it.length() > 0L }
    } catch (t: Throwable) {
      Log.w(TAG, "saveRawMediaLocally failed: ${t.message}")
      null
    }
  }

  fun encodeFileToDataUriIfCompact(
    file: File,
    mimeType: String = "application/svga",
    maxBytes: Int = 140_000
  ): String? {
    return try {
      if (!file.exists() || file.length() <= 0L || file.length() > maxBytes) return null
      val bytes = file.readBytes()
      if (bytes.isEmpty()) return null
      "data:$mimeType;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    } catch (_: Throwable) {
      null
    }
  }
}
