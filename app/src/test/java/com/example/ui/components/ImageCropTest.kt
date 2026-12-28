package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.RectF
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.ui.util.CropAspectRatio
import com.example.ui.util.ImageCropUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ImageCropTest {

  @Test
  fun `verify ImageCropState lifecycle - launch, callback, and dismiss`() {
    val state = ImageCropState()
    assertFalse("State should initially not be visible", state.isVisible)
    assertEquals(null, state.pendingUri)

    val testUri = Uri.parse("content://media/external/images/media/42")
    var croppedResultUri: Uri? = null

    state.launchCrop(
      uri = testUri,
      aspectRatio = CropAspectRatio.SQUARE,
      isCircleOverlay = true,
      cropTitle = "Crop Profile Photo"
    ) { uri ->
      croppedResultUri = uri
    }

    assertTrue("State should be visible after launchCrop", state.isVisible)
    assertEquals(testUri, state.pendingUri)
    assertEquals(CropAspectRatio.SQUARE, state.currentAspectRatio)
    assertTrue("Should have circle overlay enabled", state.isCircleGuide)
    assertEquals("Crop Profile Photo", state.title)

    // Simulate callback trigger
    val dummyCropped = Uri.parse("file:///data/user/0/cache/cropped.jpg")
    state.onCroppedCallback?.invoke(dummyCropped)
    assertEquals(dummyCropped, croppedResultUri)

    // Dismiss
    state.dismiss()
    assertFalse("State should not be visible after dismiss", state.isVisible)
    assertEquals(null, state.pendingUri)
    assertEquals(null, state.onCroppedCallback)
  }

  @Test
  fun `verify executeCrop produces valid cropped bitmap on standard phone resolution`() {
    // 800x600 test source bitmap
    val sourceBmp = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.BLUE)
    }

    val containerWidth = 1080f
    val containerHeight = 1920f
    val cropRect = RectF(140f, 560f, 940f, 1360f) // 800x800 square frame

    val cropped = ImageCropUtils.executeCrop(
      sourceBitmap = sourceBmp,
      userRotationDegrees = 0,
      cropRectInScreen = cropRect,
      containerWidth = containerWidth,
      containerHeight = containerHeight,
      zoomScale = 1.0f,
      panOffsetX = 0f,
      panOffsetY = 0f
    )

    assertNotNull("Cropped bitmap should not be null", cropped)
    assertTrue("Cropped width must be > 0", cropped!!.width > 0)
    assertTrue("Cropped height must be > 0", cropped.height > 0)
    assertEquals(cropped.width, cropped.height) // Square aspect
  }

  @Test
  fun `verify executeCrop handles zoom and pan repositioning correctly`() {
    val sourceBmp = Bitmap.createBitmap(1200, 800, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.MAGENTA)
    }

    val containerWidth = 1080f
    val containerHeight = 2400f
    val cropRect = RectF(100f, 600f, 980f, 1480f)

    // Zoomed 2.5x with positive pan offset
    val croppedZoomed = ImageCropUtils.executeCrop(
      sourceBitmap = sourceBmp,
      userRotationDegrees = 0,
      cropRectInScreen = cropRect,
      containerWidth = containerWidth,
      containerHeight = containerHeight,
      zoomScale = 2.5f,
      panOffsetX = 50f,
      panOffsetY = -30f
    )

    assertNotNull(croppedZoomed)
    assertTrue(croppedZoomed!!.width > 0)
    assertTrue(croppedZoomed.height > 0)
  }

  @Test
  fun `verify executeCrop with 90 degree rotation`() {
    val sourceBmp = Bitmap.createBitmap(600, 400, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.CYAN)
    }

    val cropRect = RectF(50f, 200f, 650f, 800f)

    val croppedRotated = ImageCropUtils.executeCrop(
      sourceBitmap = sourceBmp,
      userRotationDegrees = 90,
      cropRectInScreen = cropRect,
      containerWidth = 720f,
      containerHeight = 1280f,
      zoomScale = 1.0f,
      panOffsetX = 0f,
      panOffsetY = 0f
    )

    assertNotNull(croppedRotated)
    assertTrue(croppedRotated!!.width > 0)
    assertTrue(croppedRotated.height > 0)
  }

  @Test
  fun `verify executeCrop on large tablet screen resolution`() {
    val sourceBmp = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.GREEN)
    }

    // Tablet: 1600x2560
    val containerWidth = 1600f
    val containerHeight = 2560f
    val cropRect = RectF(200f, 680f, 1400f, 1880f) // 1200x1200 square

    val croppedTablet = ImageCropUtils.executeCrop(
      sourceBitmap = sourceBmp,
      userRotationDegrees = 0,
      cropRectInScreen = cropRect,
      containerWidth = containerWidth,
      containerHeight = containerHeight,
      zoomScale = 1.5f,
      panOffsetX = 0f,
      panOffsetY = 0f
    )

    assertNotNull(croppedTablet)
    assertTrue(croppedTablet!!.width > 0)
    assertTrue(croppedTablet.height > 0)
    assertEquals(croppedTablet.width, croppedTablet.height)
  }

  @Test
  fun `verify executeCrop supports all aspect ratios without out of bounds errors`() {
    val sourceBmp = Bitmap.createBitmap(1000, 1000, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.YELLOW)
    }

    val screenW = 1080f
    val screenH = 2200f

    val aspectConfigs = listOf(
      CropAspectRatio.SQUARE to RectF(140f, 600f, 940f, 1400f),
      CropAspectRatio.ROOM_4_3 to RectF(100f, 700f, 980f, 1360f),
      CropAspectRatio.COVER_16_9 to RectF(50f, 800f, 1030f, 1351f),
      CropAspectRatio.WALLPAPER_9_16 to RectF(200f, 400f, 880f, 1608f)
    )

    for ((ratio, rect) in aspectConfigs) {
      val cropped = ImageCropUtils.executeCrop(
        sourceBitmap = sourceBmp,
        userRotationDegrees = 0,
        cropRectInScreen = rect,
        containerWidth = screenW,
        containerHeight = screenH,
        zoomScale = 1.2f,
        panOffsetX = 10f,
        panOffsetY = -15f
      )
      assertNotNull("Crop failed for ratio ${ratio.label}", cropped)
      assertTrue("Crop width <= 0 for ${ratio.label}", cropped!!.width > 0)
      assertTrue("Crop height <= 0 for ${ratio.label}", cropped.height > 0)
    }
  }

  @Test
  fun `verify saveCroppedBitmapToCache writes persistent JPEG file`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val testBmp = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888).apply {
      eraseColor(Color.RED)
    }

    val savedFile: File? = ImageCropUtils.saveCroppedBitmapToCache(
      context = context,
      bitmap = testBmp,
      prefix = "test_crop_"
    )

    assertNotNull("Saved file should not be null", savedFile)
    assertTrue("File should exist on disk", savedFile!!.exists())
    assertTrue("File length should be > 0 bytes", savedFile.length() > 0)
    assertTrue("File name should have prefix", savedFile.name.startsWith("test_crop_"))
    assertTrue("File name should end with .jpg", savedFile.name.endsWith(".jpg"))

    // Cleanup
    savedFile.delete()
  }
}
