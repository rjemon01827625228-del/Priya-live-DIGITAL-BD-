package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.SplashEntryScreen
import com.example.ui.storage.BannerSlot
import com.example.ui.storage.DynamicBannerStorage
import com.example.ui.storage.LocalImageStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.DeflaterOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class SvgaAndGiftOverlayPolicyTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  private fun createTinyPngBytes(color: Int = android.graphics.Color.MAGENTA): ByteArray {
    val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
    bmp.eraseColor(color)
    return ByteArrayOutputStream().use { out ->
      bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
      bmp.recycle()
      out.toByteArray()
    }
  }

  private fun writeVarint(out: ByteArrayOutputStream, value: Int) {
    var v = value
    while (true) {
      if ((v and 0x7F.inv()) == 0) {
        out.write(v)
        return
      }
      out.write((v and 0x7F) or 0x80)
      v = v ushr 7
    }
  }

  private fun writeTag(out: ByteArrayOutputStream, fieldNumber: Int, wireType: Int) {
    writeVarint(out, (fieldNumber shl 3) or wireType)
  }

  private fun writeFloatLE(out: ByteArrayOutputStream, value: Float) {
    val buf = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
    buf.putFloat(value)
    out.write(buf.array())
  }

  private fun writeLengthDelimited(out: ByteArrayOutputStream, fieldNumber: Int, payload: ByteArray) {
    writeTag(out, fieldNumber, 2)
    writeVarint(out, payload.size)
    out.write(payload)
  }

  private fun buildSyntheticSvga2Bytes(
    width: Float = 512f,
    height: Float = 512f,
    fps: Int = 20,
    frames: Int = 10
  ): ByteArray {
    val params = ByteArrayOutputStream().apply {
      writeTag(this, 1, 5); writeFloatLE(this, width)
      writeTag(this, 2, 5); writeFloatLE(this, height)
      writeTag(this, 3, 0); writeVarint(this, fps)
      writeTag(this, 4, 0); writeVarint(this, frames)
    }.toByteArray()

    val pngBytes = createTinyPngBytes()
    val imgEntry = ByteArrayOutputStream().apply {
      writeLengthDelimited(this, 1, "star_key".toByteArray(Charsets.UTF_8))
      writeLengthDelimited(this, 2, pngBytes)
    }.toByteArray()

    val rectArgs = ByteArrayOutputStream().apply {
      writeTag(this, 1, 5); writeFloatLE(this, 20f)
      writeTag(this, 2, 5); writeFloatLE(this, 20f)
      writeTag(this, 3, 5); writeFloatLE(this, 120f)
      writeTag(this, 4, 5); writeFloatLE(this, 120f)
    }.toByteArray()

    val rgbaColor = ByteArrayOutputStream().apply {
      writeTag(this, 1, 5); writeFloatLE(this, 1f)
      writeTag(this, 2, 5); writeFloatLE(this, 0.2f)
      writeTag(this, 3, 5); writeFloatLE(this, 0.7f)
      writeTag(this, 4, 5); writeFloatLE(this, 1f)
    }.toByteArray()

    val shapeStyle = ByteArrayOutputStream().apply {
      writeLengthDelimited(this, 1, rgbaColor)
    }.toByteArray()

    val shapeEntity = ByteArrayOutputStream().apply {
      writeTag(this, 1, 0); writeVarint(this, 1) // RECT
      writeLengthDelimited(this, 3, rectArgs)
      writeLengthDelimited(this, 10, shapeStyle)
    }.toByteArray()

    val layoutBytes = ByteArrayOutputStream().apply {
      writeTag(this, 1, 5); writeFloatLE(this, 0f)
      writeTag(this, 2, 5); writeFloatLE(this, 0f)
      writeTag(this, 3, 5); writeFloatLE(this, 256f)
      writeTag(this, 4, 5); writeFloatLE(this, 256f)
    }.toByteArray()

    val frameBytes = ByteArrayOutputStream().apply {
      writeTag(this, 1, 5); writeFloatLE(this, 1f)
      writeLengthDelimited(this, 2, layoutBytes)
      writeLengthDelimited(this, 5, shapeEntity)
    }.toByteArray()

    val spriteBytes = ByteArrayOutputStream().apply {
      writeLengthDelimited(this, 1, "star_key".toByteArray(Charsets.UTF_8))
      repeat(frames) {
        writeLengthDelimited(this, 2, frameBytes)
      }
    }.toByteArray()

    val movieRaw = ByteArrayOutputStream().apply {
      writeLengthDelimited(this, 1, "2.0.0".toByteArray(Charsets.UTF_8))
      writeLengthDelimited(this, 2, params)
      writeLengthDelimited(this, 3, imgEntry)
      writeLengthDelimited(this, 4, spriteBytes)
    }.toByteArray()

    return ByteArrayOutputStream().use { baos ->
      DeflaterOutputStream(baos).use { dos ->
        dos.write(movieRaw)
      }
      baos.toByteArray()
    }
  }

  private fun buildSyntheticSvga1ZipBytes(): ByteArray {
    val specJson = """
      {
        "ver": "1.0.0",
        "movie": {
          "viewBox": { "width": 360, "height": 640 },
          "fps": 15,
          "frames": 2
        },
        "images": {
          "badge": "badge.png"
        },
        "sprites": [
          {
            "imageKey": "badge",
            "frames": [
              {
                "alpha": 1.0,
                "layout": { "x": 10, "y": 10, "width": 100, "height": 100 },
                "transform": { "a": 1, "b": 0, "c": 0, "d": 1, "tx": 0, "ty": 0 }
              },
              {
                "alpha": 0.8,
                "layout": { "x": 20, "y": 20, "width": 100, "height": 100 },
                "transform": { "a": 1, "b": 0, "c": 0, "d": 1, "tx": 0, "ty": 0 }
              }
            ]
          }
        ]
      }
    """.trimIndent().toByteArray(Charsets.UTF_8)

    val png = createTinyPngBytes(android.graphics.Color.CYAN)
    return ByteArrayOutputStream().use { baos ->
      ZipOutputStream(baos).use { zos ->
        zos.putNextEntry(ZipEntry("movie.spec"))
        zos.write(specJson)
        zos.closeEntry()

        zos.putNextEntry(ZipEntry("badge.png"))
        zos.write(png)
        zos.closeEntry()
      }
      baos.toByteArray()
    }
  }

  @Test
  fun svgaCodec_parsesSvga2Protobuf_Svga1Zip_andExtractsPreviewPng() {
    assertTrue(SvgaCodec.isSvgaMediaSource("file:///storage/emulated/0/gift.svga"))
    assertTrue(
      SvgaCodec.isSvgaMediaSource(
        "https://firebasestorage.googleapis.com/v0/b/app.appspot.com/o/catalog_assets%2Fentry_1.svga?alt=media&token=abc"
      )
    )
    assertTrue(SvgaCodec.isSvgaMediaSource("data:application/svga;base64,AAE="))
    assertFalse(SvgaCodec.isSvgaMediaSource("https://example.com/intro.mp4"))

    val svga2Bytes = buildSyntheticSvga2Bytes(width = 600f, height = 800f, fps = 24, frames = 8)
    assertTrue("SVGA 2.0 zlib stream must be detected", SvgaCodec.isSvgaFileBytes(svga2Bytes))
    val movie2 = SvgaCodec.loadMovieFromBytes(svga2Bytes, cacheKey = "test_svga2")
    assertNotNull(movie2)
    assertEquals(600f, movie2!!.viewBoxWidth, 0.1f)
    assertEquals(800f, movie2.viewBoxHeight, 0.1f)
    assertEquals(24, movie2.fps)
    assertEquals(8, movie2.frames)
    assertTrue(movie2.images.containsKey("star_key"))
    assertEquals(1, movie2.sprites.size)
    assertEquals(1, movie2.sprites[0].frames[0].shapes.size)

    val svga1Bytes = buildSyntheticSvga1ZipBytes()
    assertTrue("SVGA 1.x zip must be detected", SvgaCodec.isSvgaFileBytes(svga1Bytes))
    val movie1 = SvgaCodec.loadMovieFromBytes(svga1Bytes, cacheKey = "test_svga1")
    assertNotNull(movie1)
    assertEquals(360f, movie1!!.viewBoxWidth, 0.1f)
    assertEquals(640f, movie1.viewBoxHeight, 0.1f)
    assertEquals(15, movie1.fps)
    assertEquals(2, movie1.frames)
    assertTrue(movie1.images.containsKey("badge"))

    val svgaFile = File(context.cacheDir, "unit_preview_gift_${System.nanoTime()}.svga")
    svgaFile.writeBytes(svga2Bytes)
    val previewUri = SvgaCodec.resolveOrExtractSvgaPreviewFile(context, Uri.fromFile(svgaFile).toString())
    assertNotNull(previewUri)
    assertTrue(previewUri!!.startsWith("file://") && previewUri.endsWith(".png"))
    val previewFile = File(Uri.parse(previewUri).path!!)
    assertTrue(previewFile.exists() && previewFile.length() > 100L)
  }

  @Test
  fun localMediaStorage_preservesRawSvgaBytesWithoutJpegConversion() {
    val rawSvga = buildSyntheticSvga2Bytes()
    val srcFile = File(context.cacheDir, "picked_gift_${System.nanoTime()}.svga")
    srcFile.writeBytes(rawSvga)
    val srcUri = Uri.fromFile(srcFile)

    assertTrue(LocalImageStorage.isSvgaContentUri(context, srcUri))

    val saved = LocalImageStorage.saveRawMediaLocally(
      context = context,
      sourceUri = srcUri,
      prefix = "svga_test",
      extension = "svga"
    )
    assertNotNull(saved)
    assertTrue(saved!!.name.endsWith(".svga"))
    assertTrue(SvgaCodec.isSvgaFileBytes(saved.readBytes()))

    val dataUri = LocalImageStorage.encodeFileToDataUriIfCompact(saved)
    assertNotNull(dataUri)
    assertTrue(dataUri!!.startsWith("data:application/svga;base64,"))
  }

  @Test
  fun giftShowcase_entrance_andSplash_neverShowSkip_andKeepDockButtonsClickable() {
    val svgaFile = File(context.cacheDir, "showcase_${System.nanoTime()}.svga")
    svgaFile.writeBytes(buildSyntheticSvga2Bytes(fps = 20, frames = 5))
    val svgaUri = Uri.fromFile(svgaFile).toString()

    val svgaGift = RealBoardGift(
      id = "custom_svga_gift",
      name = "Golden Dragon SVGA",
      emoji = "🐉",
      priceDiamonds = 5000L,
      formattedPrice = "5K",
      category = "Video",
      webpAssetPath = svgaUri,
      thumbAssetPath = svgaUri,
      isVideoGift = true,
      videoUri = svgaUri
    )

    var activeSheet by mutableStateOf(LiveDockSheetType.NONE)

    composeRule.setContent {
      Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
        // Middle bounded GiftShowcaseOverlay (zIndex = 18f)
        GiftShowcaseOverlay(
          activeShowcases = listOf(
            ActiveGiftShowcase(
              id = 101L,
              gift = svgaGift,
              recipientUserId = "host_1",
              recipientName = "PriyaHost",
              senderName = "Tester",
              quantity = 1
            )
          ),
          rootCenterProvider = { Offset(206f, 450f) },
          targetCenterProvider = { Offset(206f, 120f) },
          onArrivedAtProfile = {},
          onShowcaseFinished = {},
          topClearance = 96.dp,
          bottomClearance = 108.dp
        )

        // Dock Host sits above video/SVGA gift layer (zIndex = 30f)
        LiveRoomOrbDockHost(
          roomId = "room_no_skip_test",
          roomTitle = "SVGA Policy Room",
          roomTag = "Music",
          roomNotice = "Welcome",
          hostUserId = "host_1",
          hostName = "PriyaHost",
          activeUserId = "viewer_99",
          activeUsername = "Viewer",
          isOwner = false,
          isInCall = false,
          isCallAudioConnected = false,
          incomingCallBadgeCount = 0,
          isMicMuted = false,
          allowComments = true,
          allowGifts = true,
          userDiamonds = 50_000L,
          userBeans = 0L,
          userGiftingExp = 0L,
          realRecipients = emptyList(),
          inboxNotices = emptyList(),
          activeRoomSkinId = "",
          effectSettings = LiveRoomEffectSettings(),
          activeSheet = activeSheet,
          preselectedRecipientId = null,
          onActiveSheetChange = { activeSheet = it },
          onSendMessage = {},
          onCallOrbClick = {},
          onMicOrbClick = {},
          onTriggerExpression = {},
          onSendGift = { _, _, _, _ -> },
          onOpenRecharge = {},
          onSaveRoomInfo = { _, _ -> },
          onSendBeansBag = { _, _, _, _ -> },
          onSelectRoomSkin = {},
          onUpdateEffectSettings = {},
          modifier = Modifier
            .fillMaxSize()
            .zIndex(30f)
        )
      }
    }

    composeRule.waitForIdle()

    // Gift video/SVGA overlay is shown WITHOUT any Skip button
    composeRule.onNodeWithTag("gift_video_showcase_custom_svga_gift").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_skip_video_gift").assertDoesNotExist()
    composeRule.onNodeWithText("Skip", substring = true, ignoreCase = true).assertDoesNotExist()

    // Dock orb buttons remain completely visible and interactive during video/SVGA playback
    composeRule.onNodeWithTag("live_orb_dock_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("live_chat_orb_button").assertIsDisplayed()
    composeRule.onNodeWithTag("live_gift_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertEquals(LiveDockSheetType.GIFT_PANEL, activeSheet)
  }

  @Test
  fun videoEntranceOverlay_andSplashEntry_haveNoSkipButton() {
    val svgaFile = File(context.cacheDir, "entrance_${System.nanoTime()}.svga")
    svgaFile.writeBytes(buildSyntheticSvga2Bytes(fps = 20, frames = 4))
    val svgaUri = Uri.fromFile(svgaFile).toString()

    // Ensure SplashEntryScreen also renders active entry poster without Skip
    val posterPng = File(context.cacheDir, "poster_${System.nanoTime()}.png")
    posterPng.writeBytes(createTinyPngBytes())
    val posterEntry = DynamicBannerStorage.addBanner(
      context = context,
      title = "Launch Poster",
      slot = BannerSlot.ENTRY_POSTER,
      sourceUri = Uri.fromFile(posterPng).toString()
    )

    try {
      composeRule.setContent {
        Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
          FullScreenVideoEntranceOverlay(
            mediaUri = svgaUri,
            userName = "RoyalVip",
            userAvatarUri = null,
            entranceTitle = "Dragon Entrance",
            durationSeconds = 5,
            topClearance = 96.dp,
            bottomClearance = 108.dp,
            onDismiss = {}
          )
          SplashEntryScreen(onAnimationFinished = {})
        }
      }

      composeRule.waitForIdle()
      composeRule.onNodeWithTag("video_entrance_overlay").assertIsDisplayed()
      composeRule.onNodeWithText("Skip", substring = true, ignoreCase = true).assertDoesNotExist()
      composeRule.onNodeWithTag("btn_skip_video_gift").assertDoesNotExist()
    } finally {
      DynamicBannerStorage.removeBanner(context, posterEntry.id)
    }
  }
}
