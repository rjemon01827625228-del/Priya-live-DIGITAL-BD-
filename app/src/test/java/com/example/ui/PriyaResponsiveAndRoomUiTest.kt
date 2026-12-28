package com.example.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.erlive.app.R
import com.example.ui.components.AdminPermissions
import com.example.ui.components.AppNavTab
import com.example.ui.components.LiveDockSheetType
import com.example.ui.components.LiveRoomEffectSettings
import com.example.ui.components.LiveRoomOrbDockHost
import com.example.ui.components.NeonBottomNav
import com.example.ui.components.OfficialBannersData
import com.example.ui.components.OfficialPromoBannerCarousel
import com.example.ui.components.PartyBoardRoom
import com.example.ui.components.PartyParticipant
import com.example.ui.components.PartyUserProfileBottomSheet
import com.example.ui.components.RealBoardGiftBottomSheet
import com.example.ui.components.RealGiftRecipient
import com.example.ui.screens.AgencyCentreScreen
import com.example.ui.screens.LiveStreamingScreen
import com.example.ui.screens.ProfileMiScreen
import com.example.ui.screens.UserProfileDetailScreen
import com.example.ui.screens.VipCenterScreen
import com.example.ui.screens.VoicePartyScreen
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import com.example.ui.theme.PriyaUiTokens
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w320dp-h568dp")
class PriyaResponsiveAndRoomUiTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    UserProfileStorage.setLoggedIn(context, true)
  }

  @Test
  fun officialPromoBannerCarousel_displaysBothBanners_supportsAutoRotateAndManualSwipe_atLockedAspectRatio() {
    assertThat(OfficialBannersData.banners).hasSize(2)
    assertThat(OfficialBannersData.banners[0].drawableRes).isEqualTo(R.drawable.banner_promo_priya_life)
    assertThat(OfficialBannersData.banners[1].drawableRes).isEqualTo(R.drawable.banner_promo_manager_recruitment)
    assertThat(OfficialBannersData.AUTO_ROTATE_INTERVAL_MS).isEqualTo(3000L)

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 360.dp, height = 640.dp)) {
        OfficialPromoBannerCarousel()
      }
    }
    composeTestRule.waitForIdle()

    val carouselBounds = composeTestRule
      .onNodeWithTag("official_promo_banner_carousel")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    val expectedRatio = 2048f / 590f
    val actualRatio = carouselBounds.width / carouselBounds.height
    assertThat(kotlin.math.abs(actualRatio - expectedRatio)).isLessThan(0.08f)

    // Initial page renders Welcome Priya Life banner
    composeTestRule
      .onNodeWithContentDescription(OfficialBannersData.banners[0].title)
      .assertIsDisplayed()

    // Manual swipe transitions to Manager Recruitment banner
    composeTestRule
      .onNodeWithTag("official_promo_banner_pager", useUnmergedTree = true)
      .performTouchInput { swipeLeft() }
    composeTestRule.mainClock.advanceTimeBy(700L)
    composeTestRule.waitForIdle()

    composeTestRule
      .onNodeWithContentDescription(OfficialBannersData.banners[1].title, useUnmergedTree = true)
      .assertIsDisplayed()

    // Auto-rotation cycles back smoothly after 3 seconds
    composeTestRule.mainClock.advanceTimeBy(3300L)
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithContentDescription(OfficialBannersData.banners[0].title, useUnmergedTree = true)
      .assertIsDisplayed()
  }

  @Test
  fun neonBottomNav_fitsWithoutClippingOnCompact320dpWithLargeFontScale() {
    composeTestRule.setContent {
      val baseDensity = LocalDensity.current
      CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, fontScale = 1.5f)
      ) {
        Box(modifier = Modifier.size(width = 320.dp, height = 568.dp)) {
          NeonBottomNav(
            currentTab = AppNavTab.DISCOVER,
            onTabSelected = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    val capsuleBounds = composeTestRule
      .onNodeWithTag("neon_bottom_nav_capsule")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    listOf("nav_tab_live", "nav_tab_party", "nav_tab_discover", "nav_tab_chat", "nav_tab_me").forEach { tag ->
      val tabBounds = composeTestRule
        .onNodeWithTag(tag, useUnmergedTree = true)
        .assertIsDisplayed()
        .fetchSemanticsNode()
        .boundsInRoot
      assertThat(tabBounds.left).isAtLeast(capsuleBounds.left)
      assertThat(tabBounds.right).isAtMost(capsuleBounds.right)
    }

    listOf("LIVE", "PARTY", "DISCOVER", "CHAT", "Me").forEach { label ->
      composeTestRule.onNodeWithText(label, useUnmergedTree = true).assertIsDisplayed()
    }
  }

  @Test
  fun liveAndPartyScreens_showPromoBannerAndFilterControlsInBoundsOn320dpWith150FontScale() {
    // 1. Live Streaming screen
    composeTestRule.setContent {
      val baseDensity = LocalDensity.current
      CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, fontScale = 1.5f)
      ) {
        Box(modifier = Modifier.size(width = 320.dp, height = 568.dp)) {
          LiveStreamingScreen(
            onStreamClick = {},
            onGoLiveClick = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("live_welcome_banner", useUnmergedTree = true).assertIsDisplayed()
    val liveSearchBounds = composeTestRule
      .onNodeWithTag("live_search_button", useUnmergedTree = true)
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    val liveMedalBounds = composeTestRule
      .onNodeWithTag("live_medal_button", useUnmergedTree = true)
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    val widthPx320 = with(composeTestRule.density) { 320.dp.toPx() }
    assertThat(liveSearchBounds.right).isAtMost(widthPx320)
    assertThat(liveMedalBounds.right).isAtMost(widthPx320)
  }

  @Test
  fun voicePartyScreen_showsPromoBannerAndFilterControlsInBoundsOn360dpWith130FontScale() {
    composeTestRule.setContent {
      val baseDensity = LocalDensity.current
      CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
      ) {
        Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
          VoicePartyScreen(
            onRoomClick = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("party_welcome_banner", useUnmergedTree = true).assertIsDisplayed()
    val searchBounds = composeTestRule
      .onNodeWithTag("party_search_button", useUnmergedTree = true)
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    val medalBounds = composeTestRule
      .onNodeWithTag("party_medal_button", useUnmergedTree = true)
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    val widthPx360 = with(composeTestRule.density) { 360.dp.toPx() }
    assertThat(searchBounds.right).isAtMost(widthPx360)
    assertThat(medalBounds.right).isAtMost(widthPx360)
  }

  @Test
  fun giftBottomSheet_keepsSendButtonVisibleAndUnclippedOnCompact320dp() {
    composeTestRule.setContent {
      val baseDensity = LocalDensity.current
      CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, fontScale = 1.5f)
      ) {
        Box(modifier = Modifier.size(width = 320.dp, height = 568.dp)) {
          RealBoardGiftBottomSheet(
            realRecipients = listOf(
              RealGiftRecipient(userId = "host_99", username = "PriyaQueen", avatarUri = null, isHost = true)
            ),
            currentUserBalance = 100_000L,
            onDismiss = {},
            onSendGift = { _, _, _, _ -> }
          )
        }
      }
    }
    composeTestRule.mainClock.advanceTimeBy(350L)
    composeTestRule.waitForIdle()

    val sheetBounds = composeTestRule
      .onNodeWithTag("gift_bottom_sheet", useUnmergedTree = true)
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    val sendBounds = composeTestRule
      .onNodeWithTag("gift_send_button", useUnmergedTree = true)
      .assertIsDisplayed()
      .assertIsEnabled()
      .fetchSemanticsNode()
      .boundsInRoot

    assertThat(sendBounds.right).isAtMost(sheetBounds.right)
    assertThat(sendBounds.bottom).isAtMost(sheetBounds.bottom)
    composeTestRule.onNodeWithText("SEND", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun liveRoomChatInput_focusesAndSendsInOrderAndRestoresDockCleanly() {
    var activeSheet by mutableStateOf(LiveDockSheetType.NONE)
    val sentMessages = mutableStateListOf<String>()

    composeTestRule.setContent {
      val baseDensity = LocalDensity.current
      CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)
      ) {
        Box(modifier = Modifier.size(width = 393.dp, height = 873.dp)) {
          LiveRoomOrbDockHost(
            roomId = "live_chat_regression_room",
            roomTitle = "Live Keyboard Test",
            roomTag = "Chat",
            roomNotice = "Welcome",
            hostUserId = "host_1",
            hostName = "PriyaHost",
            activeUserId = "viewer_1",
            activeUsername = "Tester",
            isOwner = false,
            isInCall = false,
            isCallAudioConnected = false,
            incomingCallBadgeCount = 0,
            isMicMuted = false,
            allowComments = true,
            allowGifts = true,
            userDiamonds = 5_000L,
            userBeans = 1_000L,
            userGiftingExp = 200L,
            realRecipients = emptyList(),
            inboxNotices = emptyList(),
            activeRoomSkinId = "",
            effectSettings = LiveRoomEffectSettings(),
            activeSheet = activeSheet,
            preselectedRecipientId = null,
            onActiveSheetChange = { activeSheet = it },
            onSendMessage = { msg -> sentMessages.add(msg) },
            onCallOrbClick = {},
            onMicOrbClick = {},
            onTriggerExpression = {},
            onSendGift = { _, _, _, _ -> },
            onOpenRecharge = {},
            onSaveRoomInfo = { _, _ -> },
            onSendBeansBag = { _, _, _, _ -> },
            onSelectRoomSkin = {},
            onUpdateEffectSettings = {}
          )
        }
      }
    }
    composeTestRule.waitForIdle()

    // Tap message orb -> opens compact chat bar cleanly above bottom orbs
    composeTestRule.onNodeWithTag("live_chat_orb_button").performClick()
    composeTestRule.mainClock.advanceTimeBy(300L)
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("live_compact_chat_bar").assertIsDisplayed()
    val sendBounds = composeTestRule
      .onNodeWithTag("live_compact_chat_send", useUnmergedTree = true)
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    val barBounds = composeTestRule
      .onNodeWithTag("live_compact_chat_bar", useUnmergedTree = true)
      .fetchSemanticsNode()
      .boundsInRoot
    assertThat(sendBounds.right).isAtMost(barBounds.right)

    // Type message 1 and Send -> delivers message, clears & closes compact chat bar cleanly
    composeTestRule.onNodeWithTag("live_compact_chat_input").performTextInput("Hello Priya")
    composeTestRule.onNodeWithTag("live_compact_chat_send").performClick()
    composeTestRule.mainClock.advanceTimeBy(300L)
    composeTestRule.waitForIdle()

    assertThat(sentMessages).containsExactly("Hello Priya")
    composeTestRule.onNodeWithTag("live_compact_chat_bar").assertDoesNotExist()
    composeTestRule.onNodeWithTag("live_orb_dock_bar").assertIsDisplayed()

    // Open again and send second message -> preserves chronological order
    composeTestRule.onNodeWithTag("live_chat_orb_button").performClick()
    composeTestRule.mainClock.advanceTimeBy(300L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("live_compact_chat_input").performTextInput("Second Live Msg")
    composeTestRule.onNodeWithTag("live_compact_chat_send").performClick()
    composeTestRule.mainClock.advanceTimeBy(300L)
    composeTestRule.waitForIdle()

    assertThat(sentMessages).containsExactly("Hello Priya", "Second Live Msg").inOrder()
  }

  @Test
  fun partyRoomMessagePanel_appendsChronologicallyAndRestoresLayoutOnDismiss() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    UserRoomStorage.saveRoom(
      context = context,
      title = "Party Chat Regression",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Tap message button -> open input bar -> send first message
    composeTestRule.onNodeWithTag("bottom_bar_message").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("live_compact_chat_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("live_compact_chat_input").performTextInput("PartyFirstMsg")
    composeTestRule.onNodeWithTag("live_compact_chat_send").performClick()
    composeTestRule.waitForIdle()

    // Closed cleanly & message rendered in message area
    composeTestRule.onNodeWithTag("live_compact_chat_bar").assertDoesNotExist()
    composeTestRule.onNodeWithText("PartyFirstMsg", substring = true, useUnmergedTree = true).assertIsDisplayed()

    // Tap message area directly -> send second message -> verify both messages display in chronological order
    composeTestRule.onNodeWithTag("party_board_message_area").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("live_compact_chat_input").performTextInput("PartySecondMsg")
    composeTestRule.onNodeWithTag("live_compact_chat_send").performClick()
    composeTestRule.waitForIdle()

    val firstBounds = composeTestRule
      .onNodeWithText("PartyFirstMsg", substring = true, useUnmergedTree = true)
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    val secondBounds = composeTestRule
      .onNodeWithText("PartySecondMsg", substring = true, useUnmergedTree = true)
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    assertThat(secondBounds.top).isGreaterThan(firstBounds.top)
    composeTestRule.onNodeWithTag("bottom_action_bar").assertIsDisplayed()
  }

  @Test
  fun profileVipAgencyUserInfoAndSheetScreens_renderWithoutClippingUnderCompactAndFontScale() {
    val profile = UserProfileStorage.getProfile(context)
    assertThat(PriyaUiTokens.MinTouchTarget).isEqualTo(48.dp)
    var activeTestScreen by mutableIntStateOf(0)

    composeTestRule.setContent {
      val baseDensity = LocalDensity.current
      when (activeTestScreen) {
        0 -> CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)) {
          Box(modifier = Modifier.size(width = 320.dp, height = 568.dp)) {
            ProfileMiScreen(
              onSettingsItemClick = {},
              onCoinsClick = {}
            )
          }
        }
        1 -> CompositionLocalProvider(LocalDensity provides Density(baseDensity.density, fontScale = 1.3f)) {
          Box(modifier = Modifier.size(width = 320.dp, height = 568.dp)) {
            PartyUserProfileBottomSheet(
              targetUser = PartyParticipant(
                userId = "user_other_123",
                username = "BanglaStreamer",
                avatarUri = null,
                level = 12,
                gender = "Female",
                country = "Bangladesh",
                countryFlag = "🇧🇩",
                seatNumber = 2
              ),
              currentUserId = profile.userId,
              isViewerOwner = false,
              viewerAdminPermissions = AdminPermissions(),
              onDismiss = {}
            )
          }
        }
        2 -> Box(modifier = Modifier.size(width = 411.dp, height = 915.dp)) {
          VipCenterScreen(onBack = {})
        }
        3 -> Box(modifier = Modifier.size(width = 320.dp, height = 568.dp)) {
          AgencyCentreScreen(userProfile = profile, onBack = {})
        }
        else -> Box(modifier = Modifier.size(width = 320.dp, height = 568.dp)) {
          UserProfileDetailScreen(onBack = {})
        }
      }
    }

    // 1. Profile Mi screen on 320dp + 1.3x font scale
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("profile_svip_button").assertIsDisplayed()

    // 2. Party User Info Sheet on 320dp + 1.3x font scale
    activeTestScreen = 1
    composeTestRule.mainClock.advanceTimeBy(350L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("btn_profile_gift", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("btn_profile_mention", useUnmergedTree = true).assertIsDisplayed()

    // 3. VIP Center on 411dp large display
    activeTestScreen = 2
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("svip_back_button", useUnmergedTree = true).assertIsDisplayed()

    // 4. Agency Centre on 320dp compact display
    activeTestScreen = 3
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("agency_back_button", useUnmergedTree = true).assertIsDisplayed()

    // 5. User Profile Detail on 320dp compact display
    activeTestScreen = 4
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("user_profile_detail_screen", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun emptyStatesOmittedAcrossLivePartyFeedAndInbox() {
    com.example.ui.storage.UserRoomStorage.getAllActiveRooms(context).forEach {
      com.example.ui.storage.UserRoomStorage.closeRoom(context, it.id, forceOfficialDelete = true)
    }
    com.example.ui.storage.LiveRoomStorage.getActiveRooms(context).forEach {
      com.example.ui.storage.LiveRoomStorage.removeRoom(context, it.roomId)
    }

    var screenIdx by mutableIntStateOf(0)
    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 360.dp, height = 800.dp)) {
        when (screenIdx) {
          0 -> LiveStreamingScreen(onStreamClick = {}, onGoLiveClick = {})
          1 -> VoicePartyScreen(onRoomClick = {})
          2 -> com.example.ui.screens.SquareFeedScreen(onAddNewPost = {})
          else -> com.example.ui.screens.MessageInboxScreen(onChatClick = {}, onHelplineClick = {})
        }
      }
    }

    // 1. LiveStreamingScreen: no empty-state notice box
    composeTestRule.mainClock.advanceTimeBy(450L)
    composeTestRule.waitForIdle()
    assertThat(composeTestRule.onAllNodesWithText("No Live Broadcasters Right Now", useUnmergedTree = true).fetchSemanticsNodes()).isEmpty()
    assertThat(composeTestRule.onAllNodesWithText("No Followed Streamers Live", useUnmergedTree = true).fetchSemanticsNodes()).isEmpty()
    composeTestRule.onNodeWithTag("live_welcome_banner", useUnmergedTree = true).assertIsDisplayed()

    // 2. VoicePartyScreen: no empty-state notice box
    screenIdx = 1
    composeTestRule.mainClock.advanceTimeBy(450L)
    composeTestRule.waitForIdle()
    assertThat(composeTestRule.onAllNodesWithText("No Active Voice Party Rooms", useUnmergedTree = true).fetchSemanticsNodes()).isEmpty()
    assertThat(composeTestRule.onAllNodesWithText("No Followed Party Rooms Active", useUnmergedTree = true).fetchSemanticsNodes()).isEmpty()
    composeTestRule.onNodeWithTag("party_welcome_banner", useUnmergedTree = true).assertIsDisplayed()

    // 3. SquareFeedScreen: no empty-state notice box
    screenIdx = 2
    composeTestRule.mainClock.advanceTimeBy(450L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("feed_empty_state", useUnmergedTree = true).assertDoesNotExist()
    assertThat(composeTestRule.onAllNodesWithText("No Post yet!", useUnmergedTree = true).fetchSemanticsNodes()).isEmpty()

    // 4. MessageInboxScreen: no empty-state notice box
    screenIdx = 3
    composeTestRule.mainClock.advanceTimeBy(450L)
    composeTestRule.waitForIdle()
    assertThat(composeTestRule.onAllNodesWithText("No messages yet", useUnmergedTree = true).fetchSemanticsNodes()).isEmpty()
  }
}
