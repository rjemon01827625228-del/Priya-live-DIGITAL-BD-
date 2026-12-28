package com.example.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream

/**
 * Supported crop aspect ratios for ER Live:
 * - SQUARE (1:1): Ideal for profile avatars, partner avatars, agency logos.
 * - ROOM_4_3 (4:3): Standard room card cover aspect ratio.
 * - COVER_16_9 (16:9): Widescreen live room cover banner.
 * - WALLPAPER_9_16 (9:16): Full-screen audio party wallpaper & room background.
 * - FREE: Freeform / custom aspect ratio.
 */
enum class CropAspectRatio(val label: String, val ratio: Float, val isDefaultCircle: Boolean = false) {
  SQUARE("1:1", 1.0f, true),
  ROOM_4_3("4:3", 4f / 3f, false),
  COVER_16_9("16:9", 16f / 9f, false),
  WALLPAPER_9_16("9:16", 9f / 16f, false),
  FREE("Free", 0f, false)
}

object ImageCropUtils {
  private const val TAG = "ImageCropUtils"

  /**
   * Decodes a Bitmap from [sourceUri], respecting any EXIF rotation tags.
   */
  fun loadBitmapWithExif(context: Context, sourceUri: Uri): Bitmap? {
    return try {
      val inputStream = context.contentResolver.openInputStream(sourceUri) ?: return null
      val original = BitmapFactory.decodeStream(inputStream) ?: return null
      inputStream.close()

      // Read EXIF orientation
      val rotationAngle = try {
        context.contentResolver.openInputStream(sourceUri)?.use { exifStream ->
          val exif = ExifInterface(exifStream)
          when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
          }
        } ?: 0f
      } catch (_: Exception) {
        0f
      }

      if (rotationAngle != 0f) {
        val matrix = Matrix().apply { postRotate(rotationAngle) }
        Bitmap.createBitmap(original, 0, 0, original.width, original.height, matrix, true)
      } else {
        original
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed to load bitmap with EXIF from $sourceUri: ${e.message}")
      null
    }
  }

  /**
   * Crops the specified [sourceBitmap] to match the user's on-screen crop rectangle.
   *
   * @param sourceBitmap The decoded, EXIF-corrected original bitmap.
   * @param userRotationDegrees Additional 90/180/270 degree rotation selected by user.
   * @param cropRectInScreen Screen coordinates of the crop frame box.
   * @param containerWidth Width of the gesture viewport in pixels.
   * @param containerHeight Height of the gesture viewport in pixels.
   * @param zoomScale Current zoom multiplier applied by user (>= 1.0f).
   * @param panOffsetX Current horizontal pan offset in pixels.
   * @param panOffsetY Current vertical pan offset in pixels.
   */
  fun executeCrop(
    sourceBitmap: Bitmap,
    userRotationDegrees: Int,
    cropRectInScreen: RectF,
    containerWidth: Float,
    containerHeight: Float,
    zoomScale: Float,
    panOffsetX: Float,
    panOffsetY: Float
  ): Bitmap? {
    return try {
      // 1. Apply additional user rotation if present
      val rotatedBitmap = if (userRotationDegrees % 360 != 0) {
        val matrix = Matrix().apply { postRotate(userRotationDegrees.toFloat()) }
        Bitmap.createBitmap(sourceBitmap, 0, 0, sourceBitmap.width, sourceBitmap.height, matrix, true)
      } else {
        sourceBitmap
      }

      val bmpW = rotatedBitmap.width.toFloat()
      val bmpH = rotatedBitmap.height.toFloat()

      val cropW = cropRectInScreen.width()
      val cropH = cropRectInScreen.height()

      // Base scale needed so the image covers the crop window
      val baseScale = maxOf(cropW / bmpW, cropH / bmpH)
      val totalScale = baseScale * zoomScale.coerceAtLeast(1.0f)

      // Center of the displayed image in screen coordinates
      val imgCenterX = containerWidth / 2f + panOffsetX
      val imgCenterY = containerHeight / 2f + panOffsetY

      // Map screen crop rect corners into the rotated bitmap coordinate space
      val leftBmp = ((cropRectInScreen.left - imgCenterX) / totalScale) + (bmpW / 2f)
      val topBmp = ((cropRectInScreen.top - imgCenterY) / totalScale) + (bmpH / 2f)
      val rightBmp = ((cropRectInScreen.right - imgCenterX) / totalScale) + (bmpW / 2f)
      val bottomBmp = ((cropRectInScreen.bottom - imgCenterY) / totalScale) + (bmpH / 2f)

      // Clamp coordinates safely within the bitmap
      val safeLeft = leftBmp.coerceIn(0f, bmpW)
      val safeTop = topBmp.coerceIn(0f, bmpH)
      val safeRight = rightBmp.coerceIn(0f, bmpW)
      val safeBottom = bottomBmp.coerceIn(0f, bmpH)

      val targetWidth = (safeRight - safeLeft).toInt().coerceAtLeast(1)
      val targetHeight = (safeBottom - safeTop).toInt().coerceAtLeast(1)

      val startX = safeLeft.toInt().coerceIn(0, (bmpW - targetWidth).toInt().coerceAtLeast(0))
      val startY = safeTop.toInt().coerceIn(0, (bmpH - targetHeight).toInt().coerceAtLeast(0))

      // Extract the sub-bitmap
      Bitmap.createBitmap(rotatedBitmap, startX, startY, targetWidth, targetHeight)
    } catch (e: Exception) {
      Log.e(TAG, "Failed to execute crop: ${e.message}", e)
      null
    }
  }

  /**
   * Compresses and saves the cropped bitmap into app cacheDir with high quality (JPEG 92).
   */
  fun saveCroppedBitmapToCache(
    context: Context,
    bitmap: Bitmap,
    prefix: String = "cropped_"
  ): File? {
    return try {
      val cacheDir = File(context.cacheDir, "cropped_images")
      if (!cacheDir.exists()) {
        cacheDir.mkdirs()
      }
      val targetFile = File(cacheDir, "${prefix}${System.currentTimeMillis()}.jpg")
      FileOutputStream(targetFile).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        out.flush()
      }
      if (targetFile.exists() && targetFile.length() > 0) targetFile else null
    } catch (e: Exception) {
      Log.e(TAG, "Failed to save cropped bitmap: ${e.message}")
      null
    }
  }
}
