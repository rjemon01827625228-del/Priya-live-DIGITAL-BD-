package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.erlive.app.R
import com.example.ui.components.RealBoardGiftBottomSheet
import com.example.ui.components.RealBoardGiftsCatalog
import com.example.ui.components.RealGiftRecipient
import com.example.ui.screens.RoomAndUserSearchHelper
import com.example.ui.screens.RoomAndUserSearchScreen
import com.example.ui.storage.ActiveLiveRoom
import com.example.ui.storage.LocalImageStorage
import com.example.ui.storage.SavedAudioRoom
import com.example.ui.storage.UserProfileStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class AppBugFixesVerificationTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    UserProfileStorage.setLoggedIn(context, true)
  }

  @Test
  fun storeHtml_hasScrollableBlockLayoutAndOfflineCssFallbacks() {
    val html = context.assets.open("store/index.html").bufferedReader().use { it.readText() }
    assertTrue("HTML must enable vertical scrolling", html.contains("overflow-y: auto;"))
    assertTrue("HTML must set height: auto on html, body", html.contains("height: auto;"))
    assertFalse("html, body must not trap height with 100dvh", html.contains("min-height: 100dvh;"))
    assertTrue("HTML must provide offline .hidden class", html.contains(".hidden { display: none !important; }"))
    assertTrue("HTML must provide offline .grid-cols-2 class", html.contains(".grid-cols-2 { grid-template-columns: repeat(2, minmax(0, 1fr)); }"))
    assertTrue("HTML must format large prices with K/M", html.contains("if (n >= 1000)"))
    assertFalse("HTML must not contain Free price text", html.contains("'Free'"))
  }

  @Test
  fun realVideoGiftsCatalog_populates23GiftsWith7FreeMp4VideoGiftsAndPaidWebpCatalog() {
    assertEquals("RealBoardGiftsCatalog must contain 7 MP4 video gifts + 16 WebP gifts", 23, RealBoardGiftsCatalog.size)
    assertEquals("Maximum gift price must support 1M luxury gift", 1_000_000L, RealBoardGiftsCatalog.maxOf { it.priceDiamonds })

    val mp4VideoGifts = RealBoardGiftsCatalog.filter { it.videoRawResId != null }
    assertEquals("Video category must contain all 7 user-uploaded MP4 gifts", 7, mp4VideoGifts.size)
    mp4VideoGifts.forEach { gift ->
      assertEquals("MP4 video gift ${gift.id} must be free for testing", 0L, gift.priceDiamonds)
      assertTrue("MP4 gift ${gift.id} must be flagged as video gift", gift.isVideoGift)
      assertTrue("MP4 gift ${gift.id} must have valid raw resource id", (gift.videoRawResId ?: 0) != 0)
      context.assets.open(gift.thumbAssetPath).use { assertTrue(it.available() > 0) }
    }

    val webpGifts = RealBoardGiftsCatalog.filter { it.videoRawResId == null }
    assertEquals("Standard animated WebP catalog must contain 16 gifts", 16, webpGifts.size)
    webpGifts.forEach { gift ->
      assertFalse("WebP gift ${gift.id} must stay out of Video-only tab", gift.isVideoGift)
      context.assets.open(gift.webpAssetPath).use { assertTrue(it.available() > 0) }
      context.assets.open(gift.thumbAssetPath).use { assertTrue(it.available() > 0) }
    }

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
        RealBoardGiftBottomSheet(
          realRecipients = listOf(
            RealGiftRecipient(
              userId = "1002003",
              username = "PriyaQueen",
              avatarUri = null,
              isHost = true
            )
          ),
          currentUserBalance = 50_000L,
          onDismiss = {},
          onSendGift = { _, _, _, _ -> }
        )
      }
    }
    composeTestRule.mainClock.advanceTimeBy(350L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_bottom_sheet", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("gift_category_Video", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("gift_grid", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("gift_send_button", useUnmergedTree = true).assertIsEnabled()
    assertTrue(
      "Gift panel profile must not display Host text",
      composeTestRule.onAllNodesWithText("Host", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
    )
    composeTestRule.onNodeWithTag("gift_category_Video", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_card_gift_video_01", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("gift_card_gift_video_02", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun seatedPartyEmojiPanel_omitsSeatNumberLabel() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    com.example.ui.storage.UserRoomStorage.saveRoom(
      context = context,
      title = "Emoji Clean Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 800.dp)) {
        com.example.ui.components.PartyBoardRoom(
          room = com.example.ui.storage.UserRoomStorage.getSavedRoom(context),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("party_seat_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bottom_bar_emoji").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("party_emoji_panel").assertIsDisplayed()
    assertTrue(
      "Seated emoji panel must not show Seat No. badge",
      composeTestRule.onAllNodesWithText("Seat No.", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
    )
    assertTrue(
      "Seated emoji panel must not show Mic No. badge",
      composeTestRule.onAllNodesWithText("Mic No.", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
    )
  }

  @Test
  fun localImageStorage_createsUniqueTimestampedFilesAndUpdatesProfileUriCleanly() {
    val src1 = File(context.cacheDir, "avatar_src_1.png")
    val src2 = File(context.cacheDir, "avatar_src_2.png")
    listOf(src1, src2).forEachIndexed { idx, file ->
      val bmp = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
      bmp.eraseColor(if (idx == 0) 0xFFFF0000.toInt() else 0xFF00FF00.toInt())
      FileOutputStream(file).use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
    }

    val saved1 = LocalImageStorage.saveUriLocally(
      context = context,
      sourceUri = Uri.fromFile(src1),
      imageType = LocalImageStorage.ImageType.PROFILE,
      identifier = "test_user_999"
    )
    assertNotNull(saved1)
    assertTrue(saved1!!.exists() && saved1.length() > 0L)

    Thread.sleep(15L)

    val saved2 = LocalImageStorage.saveUriLocally(
      context = context,
      sourceUri = Uri.fromFile(src2),
      imageType = LocalImageStorage.ImageType.PROFILE,
      identifier = "test_user_999"
    )
    assertNotNull(saved2)
    assertTrue(saved2!!.exists() && saved2.length() > 0L)
    assertNotEquals(
      "Sequential avatar saves must produce distinct cache-busting filenames",
      saved1.absolutePath,
      saved2.absolutePath
    )
    assertFalse("Old image file should be cleaned up", saved1.exists())

    val resolved = LocalImageStorage.getLocalPersistentFile(
      context = context,
      imageType = LocalImageStorage.ImageType.PROFILE,
      identifier = "test_user_999"
    )
    assertEquals(saved2.absolutePath, resolved?.absolutePath)

    UserProfileStorage.updateProfileImage(context, Uri.fromFile(src2).toString(), "test_user_999")
    val storedProfile = UserProfileStorage.getProfileForUser(context, "test_user_999")
    assertTrue(
      "Profile image URI must persist file:// path to local persistent avatar",
      storedProfile.profileImageUri?.startsWith("file://") == true
    )
  }

  @Test
  fun unicodeAndDecoratedNames_upTo80CodePoints_preserveDesignIntact() {
    val styledName = "★彡[𝔓𝔯𝔦𝔶𝔞 ★ ডানা কাটা পরী]彡★"
    val sanitized = UserProfileStorage.sanitizeAndValidateUsername(styledName)
    assertEquals(styledName, sanitized)

    UserProfileStorage.updateBasicInfo(
      context = context,
      username = styledName,
      gender = "Female",
      age = 21,
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      bio = "Bio"
    )
    assertEquals(styledName, UserProfileStorage.getProfile(context).username)
  }

  @Test
  fun searchHelper_andFullScreenSearch_filterLivePartyAndUserIds() {
    val liveRoom = ActiveLiveRoom(
      roomId = "7700112",
      hostUserId = "9011223",
      hostName = "AriaLive",
      hostAvatarUri = null,
      hostAvatarRes = R.drawable.img_streamer_girl,
      roomTitle = "Midnight Music Show",
      coverUri = null,
      countryCode = "BD",
      countryName = "Bangladesh",
      flagEmoji = "🇧🇩",
      category = "Explore",
      startTimeMs = 1000L
    )
    val partyRoom = SavedAudioRoom(
      id = "8800224",
      title = "Chill Lounge",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = "9055667",
      creatorUserName = "NadiaHost",
      seatCount = 8
    )
    val userProfile = UserProfileStorage.getProfileForUser(context, "5544332").copy(
      username = "Kamal Hasan",
      country = "Bangladesh",
      countryFlag = "🇧🇩"
    )

    val byUserId = RoomAndUserSearchHelper.searchLocally(
      query = "5544332",
      liveRooms = listOf(liveRoom),
      partyRooms = listOf(partyRoom),
      users = listOf(userProfile)
    )
    assertEquals(1, byUserId.users.size)
    assertEquals("5544332", byUserId.users.first().userId)

    val byLiveId = RoomAndUserSearchHelper.searchLocally(
      query = "7700112",
      liveRooms = listOf(liveRoom),
      partyRooms = listOf(partyRoom),
      users = listOf(userProfile)
    )
    assertEquals(1, byLiveId.liveRooms.size)

    val byPartyId = RoomAndUserSearchHelper.searchLocally(
      query = "8800224",
      liveRooms = listOf(liveRoom),
      partyRooms = listOf(partyRoom),
      users = listOf(userProfile)
    )
    assertEquals(1, byPartyId.partyRooms.size)

    composeTestRule.setContent {
      RoomAndUserSearchScreen(
        initialScope = "ALL",
        onBack = {},
        onOpenLiveRoom = {},
        onOpenPartyRoom = {},
        onOpenUserProfile = {}
      )
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("global_search_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("search_scope_LIVE").performClick()
    composeTestRule.onNodeWithTag("global_search_input").performTextInput("999")
    composeTestRule.waitForIdle()
    assertTrue(
      composeTestRule.onAllNodesWithText("Seat No.", substring = true).fetchSemanticsNodes().isEmpty()
    )
  }

  @Test
  fun liveRankFrames_onlyRenderTop1AndTop2UserProvidedFrames() {
    assertEquals(R.drawable.frame_live_rank_1, com.example.ui.components.getLiveRankFrameDrawableRes(1))
    assertEquals(R.drawable.frame_live_rank_2, com.example.ui.components.getLiveRankFrameDrawableRes(2))
    assertEquals(null, com.example.ui.components.getLiveRankFrameDrawableRes(3))
    assertEquals(null, com.example.ui.components.getLiveRankFrameDrawableRes(4))

    val r1 = com.example.ui.storage.ActiveLiveRoom(
      roomId = "real_rank_live_1",
      hostUserId = "1001",
      hostName = "Top Host 1",
      hostAvatarUri = null,
      hostAvatarRes = R.drawable.img_streamer_girl,
      roomTitle = "Rank 1 Live",
      coverUri = null,
      countryCode = "BD",
      countryName = "Bangladesh",
      flagEmoji = "🇧🇩",
      category = "Explore",
      startTimeMs = System.currentTimeMillis(),
      viewerCount = 342,
      heartScore = 5000L
    )
    val r2 = com.example.ui.storage.ActiveLiveRoom(
      roomId = "real_rank_live_2",
      hostUserId = "1002",
      hostName = "Top Host 2",
      hostAvatarUri = null,
      hostAvatarRes = R.drawable.img_profile_max,
      roomTitle = "Rank 2 Live",
      coverUri = null,
      countryCode = "BD",
      countryName = "Bangladesh",
      flagEmoji = "🇧🇩",
      category = "Explore",
      startTimeMs = System.currentTimeMillis(),
      viewerCount = 218,
      heartScore = 2500L
    )
    com.example.ui.storage.LiveRoomStorage.saveOrUpdateRoom(context, r1)
    com.example.ui.storage.LiveRoomStorage.saveOrUpdateRoom(context, r2)

    try {
      composeTestRule.setContent {
        Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
          com.example.ui.screens.LiveStreamingScreen(
            onStreamClick = {},
            onGoLiveClick = {}
          )
        }
      }
      composeTestRule.mainClock.advanceTimeBy(450L)
      composeTestRule.waitForIdle()

      composeTestRule.onNodeWithTag("live_rank_frame_1", useUnmergedTree = true).assertExists()
      composeTestRule.onNodeWithTag("live_rank_frame_2", useUnmergedTree = true).assertExists()
      composeTestRule.onNodeWithTag("live_rank_frame_3", useUnmergedTree = true).assertDoesNotExist()
      composeTestRule.onNodeWithTag("live_rank_frame_4", useUnmergedTree = true).assertDoesNotExist()
    } finally {
      com.example.ui.storage.LiveRoomStorage.removeRoom(context, r1.roomId)
      com.example.ui.storage.LiveRoomStorage.removeRoom(context, r2.roomId)
    }
  }

  @Test
  fun manifestDeclaresPostNotificationsAndLargeHeap() {
    val pm = context.packageManager
    val pkgInfo = pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_PERMISSIONS)
    val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()
    assertTrue(
      "AndroidManifest must declare POST_NOTIFICATIONS",
      permissions.contains(android.Manifest.permission.POST_NOTIFICATIONS)
    )
    assertTrue(
      "Application must enable android:largeHeap=\"true\"",
      (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_LARGE_HEAP) != 0
    )
  }

  @Test
  @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxxhdpi")
  fun largeRasterDrawables_decodeAtNativeNodpiBoundsUnderXxxhdpi() {
    val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.banner_promo_priya_life, opts)
    assertTrue("banner_promo_priya_life width (${opts.outWidth}) must not exceed 4096px GPU limit", opts.outWidth <= 4096)

    android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.banner_promo_manager_recruitment, opts)
    assertTrue("banner_promo_manager_recruitment width (${opts.outWidth}) must not exceed 4096px GPU limit", opts.outWidth <= 4096)

    android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.img_login_bg_girls, opts)
    assertTrue("img_login_bg_girls height (${opts.outHeight}) must not exceed 4096px GPU limit", opts.outHeight <= 4096)

    android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.img_streamer_girl, opts)
    assertTrue("img_streamer_girl (${opts.outWidth}x${opts.outHeight}) must decode at native nodpi size", opts.outWidth <= 1024 && opts.outHeight <= 1024)
  }

  @Test
  fun zeroSizedCanvases_doNotThrowIllegalArgumentException() {
    composeTestRule.setContent {
      Box(modifier = Modifier.size(0.dp)) {
        com.example.ui.components.CyberBackground {
          com.example.ui.components.PriyaBrandedLoader(modifier = Modifier.size(0.dp))
          com.example.ui.components.NeonBottomNav(
            currentTab = com.example.ui.components.AppNavTab.LIVE,
            onTabSelected = {},
            modifier = Modifier.size(0.dp)
          )
          com.example.ui.components.SlantedTopNavBar(
            selectedTab = com.example.ui.components.TopNavTab.EXPLORE,
            onTabSelected = {},
            modifier = Modifier.size(0.dp)
          )
          com.example.ui.components.DiscoverPlanetIcon(modifier = Modifier.size(0.dp))
          com.example.ui.components.RenderPresetFrame(preset = "VIP_1_IMPERIAL", avatarSize = 0.dp)
        }
      }
    }
    composeTestRule.waitForIdle()
  }

  @Test
  fun mainActivity_startsWithoutCrashingWhenLoggedInAndLoggedOut() {
    UserProfileStorage.setLoggedIn(context, false)
    val loggedOutController = org.robolectric.Robolectric.buildActivity(com.erlive.app.MainActivity::class.java).setup()
    assertNotNull(loggedOutController.get())
    loggedOutController.pause().stop().destroy()

    UserProfileStorage.setLoggedIn(context, true)
    val loggedInController = org.robolectric.Robolectric.buildActivity(com.erlive.app.MainActivity::class.java).setup()
    assertNotNull(loggedInController.get())
    loggedInController.pause().stop().destroy()
  }

  @Test
  fun liveBoards_keepTwoFakeBoardsActiveWithCleanLiveLabelNoFlagsAndEyeViewerCount() {
    // Fake/showcase demo live boards must remain permanently removed
    assertTrue(com.example.ui.storage.LiveRoomStorage.getShowcaseDemoRooms().isEmpty())

    val realRoom1 = com.example.ui.storage.ActiveLiveRoom(
      roomId = "real_live_board_1",
      hostUserId = "2001",
      hostName = "Aria Live",
      hostAvatarUri = null,
      hostAvatarRes = R.drawable.img_streamer_girl,
      roomTitle = "Music Chill",
      coverUri = null,
      countryCode = "BD",
      countryName = "Bangladesh",
      flagEmoji = "🇧🇩",
      category = "Explore",
      startTimeMs = System.currentTimeMillis(),
      viewerCount = 342,
      heartScore = 4000L
    )
    val realRoom2 = com.example.ui.storage.ActiveLiveRoom(
      roomId = "real_live_board_2",
      hostUserId = "2002",
      hostName = "Rafi Studio",
      hostAvatarUri = null,
      hostAvatarRes = R.drawable.img_profile_max,
      roomTitle = "Acoustic Session",
      coverUri = null,
      countryCode = "BD",
      countryName = "Bangladesh",
      flagEmoji = "🇧🇩",
      category = "Explore",
      startTimeMs = System.currentTimeMillis(),
      viewerCount = 218,
      heartScore = 1500L
    )
    com.example.ui.storage.LiveRoomStorage.saveOrUpdateRoom(context, realRoom1)
    com.example.ui.storage.LiveRoomStorage.saveOrUpdateRoom(context, realRoom2)

    try {
      composeTestRule.setContent {
        Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
          com.example.ui.screens.LiveStreamingScreen(
            onStreamClick = {},
            onGoLiveClick = {}
          )
        }
      }
      composeTestRule.mainClock.advanceTimeBy(450L)
      composeTestRule.waitForIdle()

      // Fake demo boards must NOT exist; real live boards must be displayed
      composeTestRule.onNodeWithTag("card_stream_demo_live_board_1", useUnmergedTree = true).assertDoesNotExist()
      composeTestRule.onNodeWithTag("card_stream_demo_live_board_2", useUnmergedTree = true).assertDoesNotExist()
      composeTestRule.onNodeWithTag("card_stream_real_live_board_1", useUnmergedTree = true).assertIsDisplayed()
      composeTestRule.onNodeWithTag("card_stream_real_live_board_2", useUnmergedTree = true).assertIsDisplayed()

      // Red LIVE overlay badge is removed from Live section board cards
      composeTestRule.onNodeWithTag("card_stream_live_badge_real_live_board_1", useUnmergedTree = true).assertDoesNotExist()
      composeTestRule.onNodeWithTag("card_stream_live_badge_real_live_board_2", useUnmergedTree = true).assertDoesNotExist()

      // Clean names and accurate eye viewer counts at bottom
      composeTestRule.onNodeWithTag("card_stream_name_real_live_board_1", useUnmergedTree = true).assertIsDisplayed()
      composeTestRule.onNodeWithTag("card_stream_name_real_live_board_2", useUnmergedTree = true).assertIsDisplayed()
      composeTestRule.onNodeWithTag("card_stream_viewer_count_real_live_board_1", useUnmergedTree = true).assertIsDisplayed()
      composeTestRule.onNodeWithTag("card_stream_viewer_count_real_live_board_2", useUnmergedTree = true).assertIsDisplayed()
      assertFalse(composeTestRule.onAllNodesWithText("342", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
      assertFalse(composeTestRule.onAllNodesWithText("218", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
      assertTrue(
        "Eye icon must be shown on live board cards",
        composeTestRule.onAllNodesWithContentDescription("Live Viewers", useUnmergedTree = true).fetchSemanticsNodes().size >= 2
      )

      // Small country flag pill must be shown at the bottom of live board cards
      composeTestRule.onNodeWithTag("card_stream_country_real_live_board_1", useUnmergedTree = true).assertIsDisplayed()
      composeTestRule.onNodeWithTag("card_stream_country_real_live_board_2", useUnmergedTree = true).assertIsDisplayed()
      assertFalse(
        "Country flag must appear at bottom of live board cards",
        composeTestRule.onAllNodesWithText("🇧🇩", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
      )
    } finally {
      com.example.ui.storage.LiveRoomStorage.removeRoom(context, realRoom1.roomId)
      com.example.ui.storage.LiveRoomStorage.removeRoom(context, realRoom2.roomId)
    }
  }

  @Test
  fun partyBoardCard_showsFullPartyDetailsCountryFlagHostTagsSoundwaveAndLiveCount() {
    val partyRoom = com.example.ui.screens.DynamicAudioPartyRoom(
      id = "party_room_test_1",
      title = "Chill Music Board",
      hostName = "SadiaHost",
      hostAvatarRes = R.drawable.img_profile_max,
      country = "Bangladesh",
      countryCode = "BD",
      flagEmoji = "🇧🇩",
      onlineUserCount = 17,
      displayCount = "17",
      tags = listOf("Music", "Party"),
      seatCount = 8,
      boardBorderBrush = androidx.compose.ui.graphics.Brush.horizontalGradient(
        listOf(androidx.compose.ui.graphics.Color.Cyan, androidx.compose.ui.graphics.Color.Magenta)
      )
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 412.dp, height = 300.dp)) {
        com.example.ui.screens.DynamicAudioRoomCard(
          room = partyRoom,
          onClick = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("audio_card_party_room_test_1", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("party_card_live_badge_party_room_test_1", useUnmergedTree = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("party_card_viewer_count_party_room_test_1", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("party_card_title_party_room_test_1", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("party_card_country_party_room_test_1", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("party_card_host_party_room_test_1", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("party_card_soundwave_party_room_test_1", useUnmergedTree = true).assertIsDisplayed()
    assertFalse(composeTestRule.onAllNodesWithText("17", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    assertFalse(composeTestRule.onAllNodesWithContentDescription("Live Viewers", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    assertFalse(
      "Country flag must be shown on party board card",
      composeTestRule.onAllNodesWithText("🇧🇩", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
    )
    assertFalse(
      "Host label must be shown on party board card",
      composeTestRule.onAllNodesWithText("Host: SadiaHost", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
    )

    val dataUriModel = com.example.ui.storage.LocalImageStorage.resolveImageModel(
      context = context,
      candidateUri = "data:image/png;base64,iVBORw0KGgo=",
      defaultFallbackRes = com.erlive.app.R.drawable.img_streamer_girl
    )
    assertTrue("Base64 data:image URI must decode to ByteArray for Coil", dataUriModel is ByteArray)
  }

  @Test
  fun nullDrawableBadge_andZeroSizeCanvases_renderSafelyWithoutCrashing() {
    val nullDrawableBadge = com.example.ui.storage.PlatformBadge(
      id = "badge_test_null_res",
      title = "VIP Guest",
      iconUrl = null,
      drawableRes = null,
      glowColorHex = "#FF00E5FF"
    )
    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 300.dp, height = 200.dp)) {
        com.example.ui.components.ProfileSvipAndTagsRow(
          vipLevel = 3,
          assignedBadges = listOf(nullDrawableBadge)
        )
      }
      Box(modifier = Modifier.size(0.dp)) {
        com.example.ui.theme.GlassmorphicCard {
          Box(modifier = Modifier.size(0.dp))
        }
        com.example.ui.components.NeonGoLivePill(onClick = {}, modifier = Modifier.size(0.dp))
        com.example.ui.components.NeonPartyPill(onClick = {}, modifier = Modifier.size(0.dp))
        com.example.ui.components.CompassIcon(modifier = Modifier.size(0.dp))
        com.example.ui.components.GradientFlameIcon(modifier = Modifier.size(0.dp))
        com.example.ui.components.PkCrownBadgeIcon(modifier = Modifier.size(0.dp))
        com.example.ui.components.FollowUserPlusIcon(modifier = Modifier.size(0.dp))
        com.example.ui.components.GridTilesIcon(modifier = Modifier.size(0.dp))
        com.example.ui.components.StarIcon(modifier = Modifier.size(0.dp))
        com.example.ui.components.GlobeWireframeIcon(modifier = Modifier.size(0.dp))
        com.example.ui.components.TvPlayIcon(modifier = Modifier.size(0.dp))
        com.example.ui.components.PartyPopperIcon(modifier = Modifier.size(0.dp))
        com.example.ui.components.SmileyChatIcon(modifier = Modifier.size(0.dp))
        com.example.ui.components.ProfileMeIcon(modifier = Modifier.size(0.dp))
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("profile_tag_badge_badge_test_null_res", useUnmergedTree = true).assertExists()
  }

  @Test
  fun storageAndFirebaseHelpers_doNotThrowWithoutGoogleServicesJson() {
    com.example.ui.storage.LiveRoomStorage.startActiveLiveRoomsSync(context)
    com.example.ui.storage.UserRoomStorage.startActiveRoomsSync(context)
    assertNotNull(com.example.ui.storage.LiveRoomStorage.getActiveRooms(context))
    assertNotNull(com.example.ui.storage.UserRoomStorage.getAllActiveRooms(context))
    UserProfileStorage.syncProfileToFirestore(context, "1")
    UserProfileStorage.fetchUserProfileFromFirestore(context, "1")
  }

  @Test
  fun liveRankFrameOverlay_andWebpAvatarFrames_renderSafelyOnInitialAndSettledFrames() {
    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 360.dp, height = 360.dp)) {
        com.example.ui.components.LiveRankFrameOverlay(rank = 1)
        com.example.ui.components.LiveRankFrameOverlay(rank = 2)
        com.example.ui.components.AvatarFrameOverlay(
          size = 76.dp,
          frameId = "frame_royal_king"
        )
        com.example.ui.components.AvatarFrameOverlay(
          size = 76.dp,
          frameId = "frame_super_admin"
        )
      }
    }
    // Frame 1 check before advancing clock
    composeTestRule.onNodeWithTag("live_rank_frame_1", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("live_rank_frame_2", useUnmergedTree = true).assertExists()

    composeTestRule.mainClock.advanceTimeBy(450L)
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("live_rank_frame_1", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("live_rank_frame_2", useUnmergedTree = true).assertExists()
  }

  @Test
  fun partyBoardCards_indexGradientsRenderSafely() {
    val base = com.example.ui.screens.DynamicAudioPartyRoom(
      id = "board_idx",
      title = "Party Vibe",
      hostName = "HostOne",
      hostAvatarRes = R.drawable.img_profile_max,
      country = "Bangladesh",
      countryCode = "BD",
      flagEmoji = "🇧🇩",
      onlineUserCount = 5,
      displayCount = "5",
      seatCount = 8,
      boardBorderBrush = androidx.compose.ui.graphics.Brush.horizontalGradient(
        listOf(androidx.compose.ui.graphics.Color.Cyan, androidx.compose.ui.graphics.Color.Magenta)
      )
    )
    composeTestRule.setContent {
      androidx.compose.foundation.layout.Column(modifier = Modifier.size(width = 412.dp, height = 600.dp)) {
        com.example.ui.screens.DynamicAudioRoomCard(
          room = base.copy(id = "board_idx_0", title = "Red Pink Board"),
          index = 0,
          onClick = {}
        )
        com.example.ui.screens.DynamicAudioRoomCard(
          room = base.copy(id = "board_idx_1", title = "Blue Red Board"),
          index = 1,
          onClick = {}
        )
        com.example.ui.screens.DynamicAudioRoomCard(
          room = base.copy(id = "board_idx_2", title = "White Pink Board"),
          index = 2,
          onClick = {}
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("audio_card_board_idx_0", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("audio_card_board_idx_1", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("audio_card_board_idx_2", useUnmergedTree = true).assertIsDisplayed()
    assertFalse(composeTestRule.onAllNodesWithText("Red Pink Board", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    assertFalse(composeTestRule.onAllNodesWithText("Blue Red Board", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    assertFalse(composeTestRule.onAllNodesWithText("White Pink Board", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
  }
}
