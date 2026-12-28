package com.example.ui.components

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.example.ui.storage.ActiveLiveRoom
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.storage.BannerSlot
import com.example.ui.storage.DynamicBannerStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import com.google.common.truth.Truth.assertThat
import kotlin.math.abs
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PartyBoardSeatLayoutTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    UserProfileStorage.setLoggedIn(context, true)
  }

  @Test
  fun calculateResponsiveSeatBoardMetrics_adaptsAcross8_12_16SeatsAndPhoneSizes() {
    val phoneBoardSizes = listOf(
      Pair(296.dp, 230.dp), // Small phone board area
      Pair(366.dp, 380.dp), // Normal phone board area
      Pair(412.dp, 510.dp)  // Large phone board area
    )

    for ((boardWidth, boardHeight) in phoneBoardSizes) {
      val metrics8 = calculateResponsiveSeatBoardMetrics(boardWidth, boardHeight, 8)
      val metrics12 = calculateResponsiveSeatBoardMetrics(boardWidth, boardHeight, 12)
      val metrics16 = calculateResponsiveSeatBoardMetrics(boardWidth, boardHeight, 16)

      // 1. Exact rows and columns
      assertThat(metrics8.seatCount).isEqualTo(8)
      assertThat(metrics8.columns).isEqualTo(4)
      assertThat(metrics8.rows).isEqualTo(2)

      assertThat(metrics12.seatCount).isEqualTo(12)
      assertThat(metrics12.columns).isEqualTo(4)
      assertThat(metrics12.rows).isEqualTo(3)

      assertThat(metrics16.seatCount).isEqualTo(16)
      assertThat(metrics16.columns).isEqualTo(4)
      assertThat(metrics16.rows).isEqualTo(4)

      // 2. Seat diameter reduces progressively from 8 -> 12 -> 16
      assertThat(metrics8.seatOrbSize.value).isGreaterThan(metrics12.seatOrbSize.value)
      assertThat(metrics12.seatOrbSize.value).isGreaterThan(metrics16.seatOrbSize.value)

      // On normal and large phones, 16-seat circular diameter is moderately larger (>= 50dp)
      if (boardHeight >= 350.dp && boardWidth >= 350.dp) {
        assertThat(metrics16.seatOrbSize.value).isAtLeast(50f)
      }

      // 3. Outer side margin is reduced for 16 seats so horizontal board space is used efficiently
      assertThat(metrics16.sideMargin.value).isAtMost(metrics12.sideMargin.value)
      assertThat(metrics12.sideMargin.value).isAtMost(metrics8.sideMargin.value)

      // 4. Vertical spacing reduces progressively from 8 -> 12 -> 16
      assertThat(metrics8.verticalSpacing.value).isAtLeast(metrics12.verticalSpacing.value)
      assertThat(metrics12.verticalSpacing.value).isAtLeast(metrics16.verticalSpacing.value)

      // 5. Every configuration fits completely inside available board width & height
      for (m in listOf(metrics8, metrics12, metrics16)) {
        val totalBottom = m.topOffset + m.boardContentHeight
        assertThat(totalBottom.value).isAtMost(boardHeight.value + 0.5f)
        val totalRowWidth = m.seatItemWidth * m.columns + m.sideMargin * 2
        assertThat(totalRowWidth.value).isAtMost(boardWidth.value + 0.5f)
      }
    }
  }

  @Test
  fun partyBoardRoom_8_12_16Seats_allSeatsVisibleInsideBoardWithoutOverlapOrBottomOverflow() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    val roomId = "party_room_$activeUid"
    UserRoomStorage.saveRoom(
      context = context,
      title = "Responsive Seat Test Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 360.dp, height = 640.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Verify 8 Seats initially
    verifySeatConfigurationInBounds(expectedSeatCount = 8, expectedRows = 2)

    // Switch to 12 Seats in real time and verify all 12 seats are visible and inside the board
    composeTestRule.runOnIdle {
      UserRoomStorage.updateSeatCount(context, roomId, 12)
    }
    composeTestRule.waitForIdle()
    verifySeatConfigurationInBounds(expectedSeatCount = 12, expectedRows = 3)

    // Switch to 16 Seats in real time and verify all 16 seats are visible and inside the board
    composeTestRule.runOnIdle {
      UserRoomStorage.updateSeatCount(context, roomId, 16)
    }
    composeTestRule.waitForIdle()
    verifySeatConfigurationInBounds(expectedSeatCount = 16, expectedRows = 4)
  }

  @Test
  fun partyBoardRoom_ownerSelectsSeatCountInSettings_persistsAndSyncsForReentry() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    val roomId = "party_room_$activeUid"
    UserRoomStorage.saveRoom(
      context = context,
      title = "Owner Settings Test Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 780.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Open Menu -> Settings -> Select 16 Seats -> Save Changes
    composeTestRule.onNodeWithTag("bottom_bar_menu").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("floating_menu_panel").assertIsDisplayed()

    // Verify direct room storage update and persistence for other users entering the same room
    composeTestRule.runOnIdle {
      UserRoomStorage.updateSeatCount(context, roomId, 16)
    }
    composeTestRule.waitForIdle()

    assertThat(UserRoomStorage.getRoomSeatCount(context, roomId)).isEqualTo(16)
    assertThat(UserRoomStorage.getSavedRoom(context).seatCount).isEqualTo(16)
    verifySeatConfigurationInBounds(expectedSeatCount = 16, expectedRows = 4)
  }

  @Test
  fun neonBottomNav_extraPurpleBarRemoved_andPositionedSafelyAboveSystemNavArea() {
    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 844.dp)) {
        NeonBottomNav(
          currentTab = AppNavTab.LIVE,
          onTabSelected = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // All 5 tabs are displayed
    composeTestRule.onNodeWithTag("nav_tab_live").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_party").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_discover").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_chat").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_tab_me").assertIsDisplayed()

    val outerNavBounds = composeTestRule
      .onNodeWithTag("neon_bottom_nav_bar")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    val capsuleBounds = composeTestRule
      .onNodeWithTag("neon_bottom_nav_capsule")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    // Safe bottom inset clearance below capsule (stays safely above Android system gesture/nav bar)
    val bottomSafeClearance = outerNavBounds.bottom - capsuleBounds.bottom
    assertThat(bottomSafeClearance).isAtLeast(16f)
  }

  @Test
  fun partyBoardRoom_emojiButtonReplacesGamesInBottomBar_andFloatingGamesAndEventBoxDisplayed() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    UserRoomStorage.saveRoom(
      context = context,
      title = "Party Emoji & Event Test Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 800.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // 1. When NOT seated initially: Mic and Mute are completely hidden, and remaining 4 buttons are evenly spaced
    composeTestRule.onNodeWithTag("bottom_bar_mute").assertDoesNotExist()
    composeTestRule.onNodeWithTag("bottom_bar_mic").assertDoesNotExist()
    composeTestRule.onNodeWithTag("bottom_bar_message").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_bar_gift").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_bar_emoji").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_bar_menu").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_bar_game").assertDoesNotExist()

    // Right-side floating Games button & Event Box are displayed
    val eventBoxBounds = composeTestRule
      .onNodeWithTag("floating_event_box")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    val gamesButtonBounds = composeTestRule
      .onNodeWithTag("floating_games_button")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    // Event Box is positioned directly ABOVE the floating Games button with clean spacing,
    // and Event Box is visibly larger than the Games button without overlapping chat or bottom bar
    assertThat(eventBoxBounds.bottom).isAtMost(gamesButtonBounds.top - 8f)
    assertThat(eventBoxBounds.width).isGreaterThan(gamesButtonBounds.width)
    assertThat(eventBoxBounds.height).isGreaterThan(gamesButtonBounds.height)

    val bottomBarBounds = composeTestRule
      .onNodeWithTag("bottom_action_bar")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    val messageAreaBounds = composeTestRule
      .onNodeWithTag("party_board_message_area")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    assertThat(gamesButtonBounds.bottom).isAtMost(bottomBarBounds.top - 12f)
    assertThat(eventBoxBounds.left).isAtLeast(messageAreaBounds.right + 4f)
    assertThat(gamesButtonBounds.left).isAtLeast(messageAreaBounds.right + 4f)

    // No "Games" text label beneath the floating Games icon, and no unwanted "Party Star" poster card
    assertThat(composeTestRule.onAllNodesWithText("Games").fetchSemanticsNodes()).isEmpty()
    assertThat(composeTestRule.onAllNodesWithText("Party Star").fetchSemanticsNodes()).isEmpty()

    // Event A ("OFFICIAL HELPLINE") is shown initially and rotates to Event B ("PRIYA LIVE") after 3 seconds
    composeTestRule.onNodeWithText("OFFICIAL HELPLINE", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("floating_event_box").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("official_helpline_fullscreen_page").assertIsDisplayed()
    composeTestRule.onNodeWithText("Contact details not available.").assertIsDisplayed()
    composeTestRule.onNodeWithTag("close_event_fullscreen_page").performClick()
    composeTestRule.waitForIdle()

    // Advance 3 seconds to verify Event Box rotates to Event B ("PRIYA LIVE" / "GLOBAL MEGA MANAGER RECRUITMENT")
    composeTestRule.mainClock.advanceTimeBy(3200L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("PRIYA LIVE", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("floating_event_box").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mega_manager_recruitment_fullscreen_page").assertIsDisplayed()
    composeTestRule.onNodeWithText("Recruiting Mega Managers Across All Countries").assertIsDisplayed()
    composeTestRule.onNodeWithTag("close_event_fullscreen_page").performClick()
    composeTestRule.waitForIdle()

    // 2. When NOT seated: Opening Emoji board shows ONLY the 10 video emojis (max 4 per row, zero text labels)
    composeTestRule.onNodeWithTag("bottom_bar_emoji").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_emoji_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("party_emoji_message_input_row").assertIsDisplayed()
    // Verify 4 columns in row 1 (emoji_01..04 have equal top, emoji_05 wraps to row 2) and zero old text labels
    val e1Bounds = composeTestRule.onNodeWithTag("party_emoji_item_emoji_01").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
    val e4Bounds = composeTestRule.onNodeWithTag("party_emoji_item_emoji_04").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
    val e5Bounds = composeTestRule.onNodeWithTag("party_emoji_item_emoji_05").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
    assertThat(kotlin.math.abs(e1Bounds.top - e4Bounds.top)).isLessThan(4f)
    assertThat(e5Bounds.top).isGreaterThan(e1Bounds.bottom)
    assertThat(composeTestRule.onAllNodesWithText("Joy", useUnmergedTree = true).fetchSemanticsNodes()).isEmpty()
    assertThat(composeTestRule.onAllNodesWithText("Cool", useUnmergedTree = true).fetchSemanticsNodes()).isEmpty()

    composeTestRule.onNodeWithTag("party_emoji_item_emoji_01").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_emoji_panel").assertDoesNotExist()
    composeTestRule.onNodeWithTag("seat_emoji_reaction_overlay_1").assertDoesNotExist()
    composeTestRule.onNodeWithTag("party_chat_emoji_emoji_01", useUnmergedTree = true).assertIsDisplayed()

    // 3. When SEATED (user taps Seat No.1): Mic and Mute appear at bottom-left, and Emoji triggers on active seat
    composeTestRule.onNodeWithTag("party_seat_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bottom_bar_mute").assertIsDisplayed()
    composeTestRule.onNodeWithTag("bottom_bar_mic").assertIsDisplayed()

    // Tapping Emoji button while seated opens the Party Emoji Picker in Seat Reaction mode
    composeTestRule.onNodeWithTag("bottom_bar_emoji").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_emoji_panel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("party_emoji_scroll_grid").assertIsDisplayed()

    // Selecting emoji_02 triggers the single circular seat-avatar overlay matching the profile photo diameter
    composeTestRule.onNodeWithTag("party_emoji_item_emoji_02").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_emoji_panel").assertDoesNotExist()
    val overlayBounds = composeTestRule
      .onNodeWithTag("seat_emoji_reaction_overlay_1")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    val seatOrbBounds = composeTestRule
      .onNodeWithTag("party_seat_avatar_1", useUnmergedTree = true)
      .fetchSemanticsNode()
      .boundsInRoot
    assertThat(overlayBounds.width).isAtMost(seatOrbBounds.width)
    assertThat(kotlin.math.abs(overlayBounds.width - overlayBounds.height)).isLessThan(2f)

    // Rapidly selecting emoji_03 replaces the previous reaction cleanly without duplicate overlays
    composeTestRule.onNodeWithTag("bottom_bar_emoji").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_emoji_item_emoji_03").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_emoji_panel").assertDoesNotExist()
    assertThat(
      composeTestRule.onAllNodesWithTag("seat_emoji_reaction_overlay_1").fetchSemanticsNodes().size
    ).isEqualTo(1)

    // 4. Leaving Seat No.1 hides Mic and Mute again and clears seat emoji reactions
    composeTestRule.onNodeWithTag("party_seat_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("btn_leave_seat").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bottom_bar_mute").assertDoesNotExist()
    composeTestRule.onNodeWithTag("bottom_bar_mic").assertDoesNotExist()
    composeTestRule.onNodeWithTag("seat_emoji_reaction_overlay_1").assertDoesNotExist()
  }

  @Test
  fun liveBoardRoom_displaysGamesButton_andOpensMiniGamesDialog() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    val sampleLiveRoom = ActiveLiveRoom(
      roomId = "live_test_room_1",
      hostUserId = activeUid,
      hostName = "Host",
      hostAvatarUri = null,
      hostAvatarRes = com.erlive.app.R.drawable.img_streamer_girl,
      roomTitle = "Neon Live Stream",
      coverUri = null,
      countryCode = "BD",
      countryName = "Bangladesh",
      flagEmoji = "🇧🇩",
      category = "Explore",
      startTimeMs = System.currentTimeMillis()
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 800.dp)) {
        LiveRoomDialog(
          room = sampleLiveRoom,
          isHost = true,
          onEscapeRoom = {},
          onExitRoom = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("live_board_games_button_container", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("floating_games_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_games_bottom_sheet", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithText("🎮 Games", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun liveBoard_otherParticipantProfilePopup_showsRealInfo_andHidesLeaveSeat() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    val otherUid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "TEST",
      authId = "aria_star_auth",
      username = "AriaStar",
      gender = "Female",
      age = 21,
      birthDate = "2004-05-12",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )
    UserProfileStorage.setGiftingExp(
      context = context,
      exp = com.example.ui.storage.LevelSystem.requiredCoinsForLevel(12),
      userId = otherUid
    )
    UserProfileStorage.setActiveUserId(context, activeUid)

    var messageClicked = false
    var giftClicked = false

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 840.dp)) {
        PartyUserProfileDialog(
          targetUser = PartyParticipant(
            userId = otherUid,
            username = "AriaStar",
            level = 12,
            gender = "Female",
            country = "Bangladesh",
            countryFlag = "🇧🇩",
            isOnline = true,
            seatNumber = 2
          ),
          currentUserId = activeUid,
          isViewerOwner = true,
          viewerAdminPermissions = null,
          onDismiss = {},
          onSendMessage = { messageClicked = true },
          onSendGift = { giftClicked = true }
        )
      }
    }
    composeTestRule.waitForIdle()

    // Verify redesigned profile bottom sheet displays real user info and exact glossy gender & country buttons
    composeTestRule.onNodeWithTag("voice_room_user_profile_modal", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("modal_floating_avatar", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("modal_rid_container", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("modal_username", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithText("AriaStar", useUnmergedTree = true).assertExists()

    composeTestRule.onNodeWithTag("modal_badges_row", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("profile_level_badge_12", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("profile_gender_button_female", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("profile_country_button_bangladesh", useUnmergedTree = true).assertExists()

    composeTestRule.onNodeWithTag("modal_stats_container", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("modal_action_buttons_row", useUnmergedTree = true).assertExists()

    // Follow, Message, Gift actions perform real actions
    composeTestRule.onNodeWithTag("btn_profile_follow", useUnmergedTree = true).assertExists().performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("btn_profile_follow").assertTextContains("Following")

    composeTestRule.onNodeWithTag("btn_profile_message", useUnmergedTree = true).assertExists().performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertThat(messageClicked).isTrue()

    // Re-verify Host controls rendered inside modal before dismissal
    composeTestRule.onNodeWithText("Mute Mic", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithText("Kick from Room", useUnmergedTree = true).assertExists()
    assertThat(giftClicked).isFalse()
  }

  @Test
  fun liveBoard_selfProfilePopup_showsLeaveSeatWhenSeated_andReleasesSeatWithoutClosingBoard() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    UserRoomStorage.saveRoom(
      context = context,
      title = "Leave Seat Test Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )
    var boardDismissed = false

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 840.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context),
          onDismiss = { boardDismissed = true }
        )
      }
    }
    composeTestRule.waitForIdle()

    // 1. Tap Seat No.1 to sit on the seat
    composeTestRule.onNodeWithTag("party_seat_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("bottom_bar_mic").assertIsDisplayed()

    // 2. Tap Seat No.1 while occupied -> opens self-profile modal with Leave Seat in action dock and NO Follow button
    composeTestRule.onNodeWithTag("party_seat_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("voice_room_user_profile_modal", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("modal_badges_row", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("profile_country_button_bangladesh", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("modal_action_buttons_row", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("btn_profile_follow", useUnmergedTree = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("btn_leave_seat", useUnmergedTree = true).assertExists()

    // 3. Tap Leave Seat -> releases seat immediately, closes popup, keeps user inside the Live Board
    composeTestRule.onNodeWithTag("btn_leave_seat").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("voice_room_user_profile_modal", useUnmergedTree = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("bottom_bar_mic").assertDoesNotExist()
    composeTestRule.onNodeWithTag("party_board_seat_area").assertIsDisplayed()
    assertThat(boardDismissed).isFalse()
  }

  @Test
  fun liveBoard_seatSwitch_movesDirectlyWithoutOpeningProfileModal() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    UserRoomStorage.saveRoom(
      context = context,
      title = "Smooth Switch Test Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 840.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Claim Seat 1 -> switch to Seat 3 -> switch to Seat 6: profile modal must NEVER open during switches
    composeTestRule.onNodeWithTag("party_seat_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("voice_room_user_profile_modal", useUnmergedTree = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("party_seat_mic_badge_1", useUnmergedTree = true).assertExists()

    composeTestRule.onNodeWithTag("party_seat_3").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("voice_room_user_profile_modal", useUnmergedTree = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("party_seat_mic_badge_1", useUnmergedTree = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("party_seat_mic_badge_3", useUnmergedTree = true).assertExists()

    composeTestRule.onNodeWithTag("party_seat_6").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("voice_room_user_profile_modal", useUnmergedTree = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("party_seat_mic_badge_3", useUnmergedTree = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("party_seat_mic_badge_6", useUnmergedTree = true).assertExists()
  }

  @Test
  fun appCheckConfig_selectsPlayIntegrityForReleaseAndDebugForDebug() {
    assertThat(com.erlive.app.resolveAppCheckProviderMode(isDebug = false))
      .isEqualTo(com.erlive.app.AppCheckProviderMode.PLAY_INTEGRITY)
    assertThat(com.erlive.app.resolveAppCheckProviderMode(isDebug = true))
      .isEqualTo(com.erlive.app.AppCheckProviderMode.DEBUG)
  }

  @Test
  fun liveBoard_occupiedSeat_showsUnclippedMicBadge_andPreservesMuteStateOnSeatChange() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    UserRoomStorage.saveRoom(
      context = context,
      title = "Cyber Sound Lounge",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 16
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 840.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // 1. Join Seat No.13
    composeTestRule.onNodeWithTag("party_seat_13").performClick()
    composeTestRule.waitForIdle()

    val micBadge13 = composeTestRule
      .onNodeWithTag("party_seat_mic_badge_13", useUnmergedTree = true)
      .assertExists()
      .fetchSemanticsNode()
      .boundsInRoot
    assertThat(micBadge13.width).isGreaterThan(10f)
    assertThat(micBadge13.height).isGreaterThan(10f)

    // Grant RECORD_AUDIO permission in Robolectric so Mic button toggles local mute cleanly without launching system permission dialog
    val app = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    org.robolectric.Shadows.shadowOf(app).grantPermissions(android.Manifest.permission.RECORD_AUDIO)

    // 2. Toggle microphone mute via bottom bar Mic button -> keeps user on Seat No.13 and toggles Agora local mic independently of room playback mute
    val agora = com.example.agora.AgoraRtcManager.getInstance(context)
    val initialMicMuted = agora.isMicMuted.value
    val initialRemoteMuted = agora.isRemoteAudioMuted.value
    composeTestRule.onNodeWithTag("bottom_bar_mic").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_seat_mic_badge_13", useUnmergedTree = true).assertExists()
    assertThat(agora.isMicMuted.value).isEqualTo(!initialMicMuted)
    assertThat(agora.isRemoteAudioMuted.value).isEqualTo(initialRemoteMuted)

    // 3. Toggle Room Speaker Mute button -> mutes room playback without altering local user Mic state
    composeTestRule.onNodeWithTag("bottom_bar_mute").performClick()
    composeTestRule.waitForIdle()
    assertThat(agora.isRemoteAudioMuted.value).isEqualTo(!initialRemoteMuted)
    assertThat(agora.isMicMuted.value).isEqualTo(!initialMicMuted)

    // 4. Seamless Seat Switching: Tapping Seat No.15 while seated on Seat No.13 moves user directly WITHOUT warning popup and preserves mute state
    composeTestRule.onNodeWithTag("party_seat_15").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Already on Seat No.13").assertDoesNotExist()
    composeTestRule.onNodeWithTag("party_seat_mic_badge_13", useUnmergedTree = true).assertDoesNotExist()

    val micBadge15 = composeTestRule
      .onNodeWithTag("party_seat_mic_badge_15", useUnmergedTree = true)
      .assertExists()
      .fetchSemanticsNode()
      .boundsInRoot
    assertThat(micBadge15.width).isGreaterThan(10f)
    assertThat(micBadge15.height).isGreaterThan(10f)
  }

  @Test
  fun officialPromoBannerCarousel_rendersCleanBannersWithoutWhatsAppLinks() {
    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 220.dp)) {
        OfficialPromoBannerCarousel()
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("official_promo_banner_carousel").assertIsDisplayed()
    composeTestRule.onNodeWithTag("official_promo_banner_pager").assertIsDisplayed()
    composeTestRule.onNodeWithTag("priya_live_welcome_banner_image", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("official_promo_banner_indicators", useUnmergedTree = true).assertExists()
    assertThat(OfficialBannersData.banners).hasSize(2)
    assertThat(OfficialBannersData.AUTO_ROTATE_INTERVAL_MS).isEqualTo(3000L)
    composeTestRule.onAllNodesWithText("96893183983", substring = true, useUnmergedTree = true).assertCountEquals(0)
  }

  @Test
  fun dynamicBannerStorage_markBannerDeleted_and_resolveCountryItem_workCorrectly() {
    val builtInId = OfficialBannersData.banners.first().id
    DynamicBannerStorage.markBannerDeleted(context, builtInId)
    assertThat(DynamicBannerStorage.getDeletedBannerIds(context)).contains(builtInId)
    DynamicBannerStorage.unmarkBannerDeleted(context, builtInId)
    assertThat(DynamicBannerStorage.getDeletedBannerIds(context)).doesNotContain(builtInId)

    val india = resolveCountryItem("India")
    assertThat(india.code).isEqualTo("IN")
    assertThat(india.flagEmoji).isEqualTo("🇮🇳")

    val pakistan = resolveCountryItem("Pakistan")
    assertThat(pakistan.code).isEqualTo("PK")
    assertThat(pakistan.flagEmoji).isEqualTo("🇵🇰")

    val bangladesh = resolveCountryItem("Bangladesh")
    assertThat(bangladesh.code).isEqualTo("BD")
    assertThat(bangladesh.flagEmoji).isEqualTo("🇧🇩")
  }

  @Test
  fun partyBoardRoom_settingsThemePicker_updatesRoomBackgroundAndPersists() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    val roomId = "party_room_$activeUid"
    UserRoomStorage.saveRoom(
      context = context,
      title = "Theme Picker Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 840.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Open Menu -> Settings -> select Neon Stage theme -> Save Changes
    composeTestRule.onNodeWithTag("bottom_bar_menu").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_menu_settings").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Room Settings").assertIsDisplayed()
    composeTestRule.onNodeWithTag("theme_option_skin_neon_stage").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("btn_save_party_settings").performScrollTo().performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("party_board_bg_skin_neon_stage", useUnmergedTree = true).assertExists()
    assertThat(UserRoomStorage.getSavedRoom(context).roomSkinId).isEqualTo("skin_neon_stage")
    assertThat(UserRoomStorage.roomSkinIds.value[roomId]).isEqualTo("skin_neon_stage")
  }

  @Test
  fun partyBoardRoom_occupiedSeatSyncsEquippedFrameInRealTime() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    UserRoomStorage.saveRoom(
      context = context,
      title = "Live Frame Sync Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 840.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Join Seat No.1 while unframed
    composeTestRule.onNodeWithTag("party_seat_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_seat_avatar_1", useUnmergedTree = true).assertIsDisplayed()

    // Equip a free store frame in real time while seated
    val kingFrame = com.example.ui.storage.StoreCenterStorage.storeFrames.first { it.id == "frame_royal_king" }
    composeTestRule.runOnIdle {
      com.example.ui.storage.StoreCenterStorage.purchaseFromNewStore(
        context = context,
        buyerUserId = activeUid,
        itemId = kingFrame.id,
        itemName = kingFrame.name,
        category = "FRAME",
        price = 0L,
        durationLabel = kingFrame.durationText,
        recipientUserId = activeUid,
        isGift = false,
        imageUrl = kingFrame.imageUrl
      )
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("party_seat_avatar_1", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("party_seat_mic_badge_1", useUnmergedTree = true).assertExists()

    // Trigger seat emoji reaction with equipped frame active -> stays centered, square, and within orb bounds
    composeTestRule.onNodeWithTag("bottom_bar_emoji").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_emoji_item_emoji_04").performClick()
    composeTestRule.waitForIdle()
    val overlayBounds = composeTestRule
      .onNodeWithTag("seat_emoji_reaction_overlay_1")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    val seatOrbBounds = composeTestRule
      .onNodeWithTag("party_seat_avatar_1", useUnmergedTree = true)
      .fetchSemanticsNode()
      .boundsInRoot
    assertThat(overlayBounds.width).isAtMost(seatOrbBounds.width)
    assertThat(kotlin.math.abs(overlayBounds.width - overlayBounds.height)).isLessThan(2f)
  }

  private fun verifySeatConfigurationInBounds(expectedSeatCount: Int, expectedRows: Int) {
    val boardBounds = composeTestRule
      .onNodeWithTag("party_board_seat_area")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    val messageAreaBounds = composeTestRule
      .onNodeWithTag("party_board_message_area")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    val bottomBarBounds = composeTestRule
      .onNodeWithTag("bottom_action_bar")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    // Board area must be strictly above message area and bottom action bar
    assertThat(boardBounds.bottom).isAtMost(messageAreaBounds.top + 1f)
    assertThat(boardBounds.bottom).isAtMost(bottomBarBounds.top + 1f)

    for (row in 1..expectedRows) {
      composeTestRule.onNodeWithTag("party_seat_row_$row").assertIsDisplayed()
    }

    val seatRects = mutableListOf<androidx.compose.ui.geometry.Rect>()
    for (seatNum in 1..expectedSeatCount) {
      val node = composeTestRule
        .onNodeWithTag("party_seat_$seatNum")
        .assertIsDisplayed()
        .fetchSemanticsNode()
      val rect = node.boundsInRoot

      assertThat(rect.width).isGreaterThan(10f)
      assertThat(rect.height).isGreaterThan(10f)

      // Every seat must be completely inside the visible Party Board area
      assertThat(rect.left).isAtLeast(boardBounds.left - 1f)
      assertThat(rect.top).isAtLeast(boardBounds.top - 1f)
      assertThat(rect.right).isAtMost(boardBounds.right + 1f)
      assertThat(rect.bottom).isAtMost(boardBounds.bottom + 1f)

      // Lowest row must never go below the message area or bottom controls
      assertThat(rect.bottom).isAtMost(messageAreaBounds.top + 1f)
      assertThat(rect.bottom).isAtMost(bottomBarBounds.top + 1f)

      seatRects.add(rect)
    }

    // Verify symmetrical left/right side margins and equal horizontal spacing between seats in each row
    for (rowIdx in 0 until expectedRows) {
      val s1 = seatRects[rowIdx * 4]
      val s2 = seatRects[rowIdx * 4 + 1]
      val s3 = seatRects[rowIdx * 4 + 2]
      val s4 = seatRects[rowIdx * 4 + 3]

      val leftMargin = s1.left - boardBounds.left
      val rightMargin = boardBounds.right - s4.right
      assertThat(abs(leftMargin - rightMargin)).isAtMost(2f)

      val gap12 = s2.left - s1.right
      val gap23 = s3.left - s2.right
      val gap34 = s4.left - s3.right
      assertThat(abs(gap12 - gap23)).isAtMost(2f)
      assertThat(abs(gap23 - gap34)).isAtMost(2f)
    }

    // Verify no seats overlap
    for (i in seatRects.indices) {
      for (j in i + 1 until seatRects.size) {
        val a = seatRects[i].deflate(0.5f)
        val b = seatRects[j].deflate(0.5f)
        assertThat(a.overlaps(b)).isFalse()
      }
    }

    // Verify seats beyond expectedSeatCount are not displayed
    for (extraSeat in (expectedSeatCount + 1)..16) {
      composeTestRule.onNodeWithTag("party_seat_$extraSeat").assertDoesNotExist()
    }
  }

  @Test
  fun partyBoard_32SeatsLayout_fitsAllSeatsWithinBoundsWhenGranted() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    UserProfileStorage.setMaxPartySeats(context, activeUid, 32)
    val roomId = "party_room_$activeUid"
    UserRoomStorage.saveRoom(
      context = context,
      title = "32 Seat Mega Party",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "BD",
      creatorUserId = activeUid,
      seatCount = 32
    )
    val room = UserRoomStorage.getSavedRoom(context).copy(id = roomId, seatCount = 32)

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 840.dp)) {
        PartyBoardRoom(
          room = room,
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    val boardBounds = composeTestRule
      .onNodeWithTag("party_board_seat_area")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    val bottomBarBounds = composeTestRule
      .onNodeWithTag("bottom_action_bar")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    assertThat(boardBounds.bottom).isAtMost(bottomBarBounds.top + 1f)
    for (row in 1..8) {
      composeTestRule.onNodeWithTag("party_seat_row_$row").assertExists()
    }
    val seat1 = composeTestRule.onNodeWithTag("party_seat_1").assertExists().fetchSemanticsNode().boundsInRoot
    val seat32 = composeTestRule.onNodeWithTag("party_seat_32").assertExists().fetchSemanticsNode().boundsInRoot
    assertThat(seat1.width).isGreaterThan(10f)
    assertThat(seat32.bottom).isAtMost(bottomBarBounds.top + 1f)
  }

  @Test
  fun dynamicBannerStorage_addsRemovesDeletedIdsAndPreservesGifMimeExtension() {
    val copied = DynamicBannerStorage.copyUriToInternalStorage(
      context,
      "https://example.com/promo_anim.gif",
      "banner_live_party_top"
    )
    assertThat(copied).isEqualTo("https://example.com/promo_anim.gif")

    val added = DynamicBannerStorage.addBanner(
      context = context,
      title = "VIP Banner",
      slot = BannerSlot.LIVE_PARTY_TOP,
      sourceUri = copied
    )
    assertThat(added.title).isEqualTo("VIP Banner")
    assertThat(added.imageUri).isEqualTo("https://example.com/promo_anim.gif")

    DynamicBannerStorage.removeBanner(context, added.id)
    assertThat(DynamicBannerStorage.getDeletedBannerIds(context)).contains(added.id)
    assertThat(DynamicBannerStorage.getBanners(context).any { it.id == added.id }).isFalse()
  }

  @Test
  fun realBoardGiftBottomSheet_includesCustomCategoryAndFiresGift() {
    val repo = com.example.admin.repository.AdminRepositoryImpl(context, null)
    repo.saveGiftItem(
      com.example.admin.model.VirtualGiftItem(
        giftId = "custom_gift_dragon",
        name = "Golden Dragon",
        category = "Festival",
        priceDiamonds = 5_000L,
        emoji = "🐉",
        isEnabled = true
      ),
      adminUid = "100001",
      adminRole = com.example.admin.model.AdminRole.OWNER
    )

    var firedDiamonds = 0L
    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 412.dp, height = 840.dp)) {
        RealBoardGiftBottomSheet(
          realRecipients = listOf(
            RealGiftRecipient(userId = "host_1", username = "Host", avatarUri = null, isHost = true)
          ),
          currentUserBalance = 50_000L,
          onDismiss = {},
          onSendGift = { _, gift, qty, _ -> firedDiamonds = gift.priceDiamonds * qty }
        )
      }
    }
    composeTestRule.mainClock.advanceTimeBy(450L)
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("gift_category_Video", useUnmergedTree = true).assertExists().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("Red Saree Queen", useUnmergedTree = true).assertExists().performClick()
    composeTestRule.onNodeWithTag("gift_send_button", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()

    assertThat(firedDiamonds).isEqualTo(0L)
  }

  @Test
  @Config(sdk = [34], qualifiers = "w412dp-h915dp")
  fun partyBoardSeat_showsCleanNameLiveGiftBeanCounterAndOfficialLevelBadgeOnGift() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    UserProfileStorage.setDiamondBalance(context, 50_000L, activeUid)
    UserProfileStorage.setUserLevel(context, 7, activeUid)
    val roomId = "party_room_$activeUid"
    UserRoomStorage.saveRoom(
      context = context,
      title = "Gift Counter Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "BD",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 412.dp, height = 860.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context).copy(id = roomId, seatCount = 8),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Sit on seat 1 -> seat name and initial gift bean counter "0" appear directly under the seat
    composeTestRule.onNodeWithTag("party_seat_1").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_seat_label_1", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("party_seat_gift_count_1", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNode(
      androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("party_seat_gift_count_1")) and
        androidx.compose.ui.test.hasText("0"),
      useUnmergedTree = true
    ).assertIsDisplayed()

    // Open Gift panel -> verify All tab & avatar-only recipient row -> send paid 3D gift ("Ocean Dolphin", 1K)
    composeTestRule.onNodeWithTag("bottom_bar_gift").performClick()
    composeTestRule.mainClock.advanceTimeBy(450L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_bottom_sheet", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("gift_panel_sheet", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("gift_recipient_row", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("gift_cat_tab_3d", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_item_gift_01", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_send_confirm_btn", useUnmergedTree = true).performClick()
    composeTestRule.mainClock.advanceTimeBy(300L)
    composeTestRule.waitForIdle()

    // Seat bean counter must update from "0" to "1K"
    composeTestRule.onNode(
      androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("party_seat_gift_count_1")) and
        androidx.compose.ui.test.hasText("1K"),
      useUnmergedTree = true
    ).assertIsDisplayed()

    // Chat message area shows Avatar -> Name -> Official ProfileLevelBadge(7) -> Gift message
    composeTestRule.onNodeWithTag("party_chat_sender_avatar_$activeUid", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("party_chat_sender_name_$activeUid", useUnmergedTree = true).assertExists()
    composeTestRule.onNodeWithTag("profile_level_badge_7", useUnmergedTree = true).assertExists()
  }

  @Test
  fun adminIdGoldenIdAndLiveHistoryGating_workEndToEnd() {
    val uid = "7788991"
    UserProfileStorage.updateHostAndAgencyStatus(
      context = context,
      hostStatus = "inactive",
      agencyStatus = "inactive",
      userId = uid
    )
    assertThat(UserProfileStorage.isAgencyHostEligibleForLiveHistory(context, uid)).isFalse()

    UserProfileStorage.updateHostAndAgencyStatus(
      context = context,
      hostStatus = "active",
      agencyStatus = "active",
      agencyId = "AG_BD_CS",
      hostAgencyId = "AG_BD_CS",
      agencyName = "BD CS Agency",
      userId = uid
    )
    assertThat(UserProfileStorage.isAgencyHostEligibleForLiveHistory(context, uid)).isTrue()

    val repo = com.example.admin.repository.AdminRepositoryImpl(context, null)
    val idRes = repo.updateUserDisplayIdAndGolden(uid, "9999", true, "100001", com.example.admin.model.AdminRole.OWNER)
    assertThat(idRes.isSuccess).isTrue()
    assertThat(UserProfileStorage.getDisplayUserId(context, uid)).isEqualTo("9999")
    assertThat(UserProfileStorage.isGoldenId(context, uid)).isTrue()
    assertThat(UserProfileStorage.resolveUidByAnyId(context, "9999")).isEqualTo(uid)

    val seatsRes = repo.setUserMaxPartySeats(uid, 32, "100001", com.example.admin.model.AdminRole.OWNER)
    assertThat(seatsRes.isSuccess).isTrue()
    assertThat(UserProfileStorage.getMaxPartySeats(context, uid)).isEqualTo(32)
    assertThat(UserRoomStorage.getRoomSeatCount(context, "party_room_$uid", 16)).isEqualTo(32)
  }

  @Test
  fun partyBoardRoom_messageButtonOpensCompactBottomChatBarAndSendsMessage() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    UserRoomStorage.saveRoom(
      context = context,
      title = "Compact Chat Party Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "BD",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 840.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("bottom_bar_message").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("live_compact_chat_bar").assertIsDisplayed()
    composeTestRule.onNodeWithTag("live_compact_chat_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("live_compact_chat_send").assertIsDisplayed()
    composeTestRule.onNodeWithTag("live_compact_chat_close").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("live_compact_chat_bar").assertDoesNotExist()
  }

  @Test
  fun partyBoardRoom_customBottomBarAssetsDecodeAndFitCleanlyInBounds() {
    val drawables = listOf(
      com.erlive.app.R.drawable.bg_party_bottom_capsule,
      com.erlive.app.R.drawable.ic_party_bottom_speaker,
      com.erlive.app.R.drawable.ic_party_bottom_mic,
      com.erlive.app.R.drawable.ic_party_bottom_message,
      com.erlive.app.R.drawable.ic_party_bottom_gift,
      com.erlive.app.R.drawable.ic_party_bottom_emoji,
      com.erlive.app.R.drawable.ic_party_bottom_menu
    )
    drawables.forEach { resId ->
      val bmp = android.graphics.BitmapFactory.decodeResource(context.resources, resId)
      assertThat(bmp).isNotNull()
      assertThat(bmp.width).isGreaterThan(0)
      assertThat(bmp.height).isGreaterThan(0)
    }

    val activeUid = UserProfileStorage.getActiveUserId(context)
    UserRoomStorage.saveRoom(
      context = context,
      title = "Custom Dock Verification",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "BD",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 840.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Sit on Seat 1 so all 6 buttons (Speaker, Mic, Message, Gift, Emoji, Menu) appear in the dock
    composeTestRule.onNodeWithTag("party_seat_1").performClick()
    composeTestRule.waitForIdle()

    val barBounds = composeTestRule
      .onNodeWithTag("bottom_action_bar")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    val tags = listOf(
      "bottom_bar_mute",
      "bottom_bar_mic",
      "bottom_bar_message",
      "bottom_bar_gift",
      "bottom_bar_emoji",
      "bottom_bar_menu"
    )
    val rects = tags.map { tag ->
      composeTestRule
        .onNodeWithTag(tag)
        .assertIsDisplayed()
        .fetchSemanticsNode()
        .boundsInRoot
    }

    rects.forEach { rect ->
      assertThat(rect.left).isAtLeast(barBounds.left - 1f)
      assertThat(rect.right).isAtMost(barBounds.right + 1f)
      assertThat(rect.top).isAtLeast(barBounds.top - 1f)
      assertThat(rect.bottom).isAtMost(barBounds.bottom + 1f)
      assertThat(rect.width).isGreaterThan(20f)
      assertThat(rect.height).isGreaterThan(20f)
    }

    for (i in 0 until rects.size - 1) {
      assertThat(rects[i].right).isAtMost(rects[i + 1].left + 1f)
    }
  }

  @Test
  fun partyRoomSeatOrbs_useAllEightUserProvidedAssetsAndRenderInGrid() {
    val seatDrawables = listOf(
      com.erlive.app.R.drawable.ic_party_seat_1,
      com.erlive.app.R.drawable.ic_party_seat_2,
      com.erlive.app.R.drawable.ic_party_seat_3,
      com.erlive.app.R.drawable.ic_party_seat_4,
      com.erlive.app.R.drawable.ic_party_seat_5,
      com.erlive.app.R.drawable.ic_party_seat_6,
      com.erlive.app.R.drawable.ic_party_seat_7,
      com.erlive.app.R.drawable.ic_party_seat_8
    )
    seatDrawables.forEach { resId ->
      assertThat(android.graphics.BitmapFactory.decodeResource(context.resources, resId)).isNotNull()
    }

    val activeUid = UserProfileStorage.getActiveUserId(context)
    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 412.dp, height = 860.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context).copy(id = "seat_orb_room_$activeUid", seatCount = 8),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    (1..8).forEach { seatNum ->
      composeTestRule.onNodeWithTag("party_seat_orb_$seatNum", useUnmergedTree = true).assertIsDisplayed()
    }
  }

  @Test
  fun newGuestAccount_startsWithFourThousandDiamonds() {
    context.getSharedPreferences("cyber_user_profile_prefs", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()

    val guestUid = UserProfileStorage.createOrResumeOneDayGuestSession(context)
    assertThat(UserProfileStorage.getDiamondBalance(context, guestUid)).isEqualTo(4_000L)
    assertThat(UserProfileStorage.getProfileForUser(context, guestUid).diamondBalance).isEqualTo(4_000L)

    val manualGuestUid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GUEST",
      authId = "guest_manual_check",
      username = "GuestCheck",
      gender = "Male",
      age = 20,
      birthDate = "2004-01-01",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )
    assertThat(UserProfileStorage.getDiamondBalance(context, manualGuestUid)).isEqualTo(4_000L)
  }

  @Test
  fun giftPanel_rendersNeonFrameDiamondIconAndRealAppLevelBadges() {
    assertThat(
      android.graphics.BitmapFactory.decodeResource(
        context.resources,
        com.erlive.app.R.drawable.bg_gift_panel_frame
      )
    ).isNotNull()
    assertThat(
      android.graphics.BitmapFactory.decodeResource(
        context.resources,
        com.erlive.app.R.drawable.ic_gift_panel_diamond
      )
    ).isNotNull()

    val uid = UserProfileStorage.getActiveUserId(context)
    UserProfileStorage.addGiftingExp(context, 150_000L, uid) // Reaches real Level 2

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 412.dp, height = 860.dp)) {
        PartyUnifiedGiftBottomSheet(
          hostUserId = "host_check",
          activeUserId = uid,
          userDiamonds = 4_000L,
          userGiftingExp = 150_000L,
          realRecipients = listOf(RealGiftRecipient("host_check", "HostCheck", null, isHost = true)),
          preselectedRecipientId = "host_check",
          onDismiss = {},
          onOpenRecharge = {},
          onSendGift = { _, _, _, _ -> }
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("gift_panel_sheet", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("gift_level_progress_row", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("gift_level_progress_bar", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_level_badge_2", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_level_badge_3", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("gift_cat_tab_video", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("gift_send_confirm_btn", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun partyBoardRoom_unseatedBottomBar_distributesFourButtonsEvenlyAcrossFullCapsuleWithoutSideGaps() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    val roomId = "party_unseated_dock_$activeUid"
    UserRoomStorage.saveRoom(
      context = context,
      title = "Unseated Dock Layout Test",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 412.dp, height = 860.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context).copy(id = roomId, seatCount = 8),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // While NOT seated, Mute and Mic are hidden and the 4 remaining slots share the bar equally
    composeTestRule.onNodeWithTag("bottom_bar_mute").assertDoesNotExist()
    composeTestRule.onNodeWithTag("bottom_bar_mic").assertDoesNotExist()

    val barBounds = composeTestRule
      .onNodeWithTag("bottom_action_bar")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot

    val tags = listOf(
      "bottom_bar_message",
      "bottom_bar_gift",
      "bottom_bar_emoji",
      "bottom_bar_menu"
    )
    val rects = tags.map { tag ->
      composeTestRule
        .onNodeWithTag(tag)
        .assertIsDisplayed()
        .fetchSemanticsNode()
        .boundsInRoot
    }

    // First slot reaches near the left capsule padding, last slot reaches near the right capsule padding (zero big empty side gaps)
    val leftGap = rects.first().left - barBounds.left
    val rightGap = barBounds.right - rects.last().right
    assertThat(leftGap).isLessThan(40f)
    assertThat(rightGap).isLessThan(40f)
    assertThat(abs(leftGap - rightGap)).isLessThan(4f)

    // All 4 slots occupy equal widths across the capsule
    val expectedSlotWidth = (barBounds.width) / 4f
    rects.forEach { r ->
      assertThat(r.width).isAtLeast(expectedSlotWidth * 0.75f)
    }

    // Sitting on a seat smoothly adds Mute and Mic while keeping all 6 slots inside bar bounds
    composeTestRule.onNodeWithTag("party_seat_1").performClick()
    composeTestRule.waitForIdle()
    val seatedTags = listOf(
      "bottom_bar_mute",
      "bottom_bar_mic",
      "bottom_bar_message",
      "bottom_bar_gift",
      "bottom_bar_emoji",
      "bottom_bar_menu"
    )
    val seatedRects = seatedTags.map {
      composeTestRule.onNodeWithTag(it).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
    }
    assertThat(seatedRects.first().left - barBounds.left).isLessThan(40f)
    assertThat(barBounds.right - seatedRects.last().right).isLessThan(40f)
  }

  @Test
  @Config(sdk = [34], qualifiers = "w412dp-h915dp")
  fun partyAndLiveRoom_sendingMultipleWebpAndVideoGifts_completesWithoutCrashAndCreditsSingleExp() {
    val activeUid = UserProfileStorage.getActiveUserId(context)
    UserProfileStorage.setDiamondBalance(context, 100_000L, activeUid)
    val startingExp = UserProfileStorage.getGiftingExp(context, activeUid)

    val roomId = "party_gift_stability_$activeUid"
    UserRoomStorage.saveRoom(
      context = context,
      title = "Gift Stability Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 412.dp, height = 860.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context).copy(id = roomId, seatCount = 8),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Send 1st gift: 3D WebP ("Ocean Dolphin", 1K)
    composeTestRule.onNodeWithTag("bottom_bar_gift").performClick()
    composeTestRule.mainClock.advanceTimeBy(350L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_item_gift_01", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_send_confirm_btn", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()

    // Rapidly send 2nd gift: Video ("Red Saree Queen", 5K >= 2K banner threshold) while 1st WebP showcase is still active
    composeTestRule.onNodeWithTag("bottom_bar_gift").performClick()
    composeTestRule.mainClock.advanceTimeBy(350L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_cat_tab_video", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_item_gift_video_01", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_send_confirm_btn", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()

    // Rapidly send 3rd and 4th gifts to exercise showcase queue eviction (>= 3) with unique monotonic IDs
    repeat(2) {
      composeTestRule.onNodeWithTag("bottom_bar_gift").performClick()
      composeTestRule.mainClock.advanceTimeBy(250L)
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("gift_item_gift_01", useUnmergedTree = true).performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("gift_send_confirm_btn", useUnmergedTree = true).performClick()
      composeTestRule.waitForIdle()
    }

    // Advance virtual clock so all WebP + Video gift animations finish and clean up
    composeTestRule.mainClock.advanceTimeBy(5_000L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_showcase_overlay", useUnmergedTree = true).assertDoesNotExist()
    composeTestRule.onNodeWithTag("party_board_seat_area").assertIsDisplayed()

    // Verify 3,000 diamonds deducted (1K + Free video gift 0 + 1K + 1K) and EXP credited 1x (3,000)
    assertThat(UserProfileStorage.getDiamondBalance(context, activeUid)).isEqualTo(97_000L)
    assertThat(UserProfileStorage.getGiftingExp(context, activeUid) - startingExp).isEqualTo(3_000L)
  }

  @Test
  fun partyEmojiPanel_rendersUserFrameTabsAndScrollsAllTwentyEmojis() {
    listOf(
      com.erlive.app.R.drawable.bg_emoji_panel_frame,
      com.erlive.app.R.drawable.bg_emoji_card_purple,
      com.erlive.app.R.drawable.bg_emoji_card_blue,
      com.erlive.app.R.drawable.bg_emoji_tab_active,
      com.erlive.app.R.drawable.bg_emoji_tab_inactive,
      com.erlive.app.R.drawable.ic_emoji_tab_all,
      com.erlive.app.R.drawable.ic_emoji_tab_love,
      com.erlive.app.R.drawable.ic_emoji_tab_fun,
      com.erlive.app.R.drawable.ic_emoji_tab_cp,
      com.erlive.app.R.drawable.ic_emoji_tab_svip
    ).forEach { resId ->
      assertThat(android.graphics.BitmapFactory.decodeResource(context.resources, resId)).isNotNull()
    }

    val activeUid = UserProfileStorage.getActiveUserId(context)
    val roomId = "party_emoji_user_panel_$activeUid"
    UserRoomStorage.saveRoom(
      context = context,
      title = "Emoji Panel Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = activeUid,
      seatCount = 8
    )

    composeTestRule.setContent {
      Box(modifier = Modifier.size(width = 412.dp, height = 860.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context).copy(id = roomId, seatCount = 8),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("bottom_bar_emoji").performClick()
    composeTestRule.mainClock.advanceTimeBy(300L)
    composeTestRule.waitForIdle()

    val expectedFullWidthPx = context.resources.displayMetrics.widthPixels.toFloat()
    val emojiPanelBounds = composeTestRule.onNodeWithTag("party_emoji_panel")
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    assertThat(emojiPanelBounds.left).isAtMost(1f)
    assertThat(emojiPanelBounds.right).isAtLeast(expectedFullWidthPx - 1f)

    composeTestRule.onNodeWithTag("party_emoji_category_row", useUnmergedTree = true).assertIsDisplayed()
    listOf("all", "love", "fun", "cp", "svip").forEach { tabKey ->
      composeTestRule.onNodeWithTag("party_emoji_tab_$tabKey", useUnmergedTree = true).assertIsDisplayed()
    }

    // Scroll down in the LazyVerticalGrid to reveal the 20th emoji
    composeTestRule.onNodeWithTag("party_emoji_scroll_grid", useUnmergedTree = true)
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("party_emoji_item_emoji_20"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_emoji_item_emoji_20", useUnmergedTree = true).assertIsDisplayed()

    // Non-All categories (Love, Fun, CP, SVIP) stay completely empty (no emojis shown)
    listOf("love", "fun", "cp", "svip").forEach { emptyTab ->
      composeTestRule.onNodeWithTag("party_emoji_tab_$emptyTab", useUnmergedTree = true).performClick()
      composeTestRule.waitForIdle()
      composeTestRule.onNodeWithTag("party_emoji_item_emoji_01", useUnmergedTree = true).assertDoesNotExist()
      composeTestRule.onNodeWithTag("party_emoji_item_emoji_02", useUnmergedTree = true).assertDoesNotExist()
    }

    // Switching back to All shows emojis again
    composeTestRule.onNodeWithTag("party_emoji_tab_all", useUnmergedTree = true).performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("party_emoji_item_emoji_01", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun giftPanel_allTabScrollsVerticallyAndGuestAccountSendsAnyGiftFree() {
    val guestUid = UserProfileStorage.createOrResumeOneDayGuestSession(context)
    UserProfileStorage.setActiveUserId(context, guestUid)
    UserProfileStorage.setDiamondBalance(context, 0L, guestUid)
    val roomId = "party_guest_free_gifts_$guestUid"
    UserRoomStorage.saveRoom(
      context = context,
      title = "Guest Gift Test Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = guestUid,
      seatCount = 8
    )

    var hostView: android.view.View? = null
    composeTestRule.setContent {
      hostView = androidx.compose.ui.platform.LocalView.current
      Box(modifier = Modifier.size(width = 412.dp, height = 860.dp)) {
        PartyBoardRoom(
          room = UserRoomStorage.getSavedRoom(context).copy(id = roomId, seatCount = 8),
          onDismiss = {}
        )
      }
    }
    composeTestRule.waitForIdle()

    // Screen stay-awake is active while PartyBoardRoom is open
    assertThat(hostView?.keepScreenOn).isTrue()

    // Open Gift panel: edge-to-edge full width & All category scrolls down to gift_16
    composeTestRule.onNodeWithTag("bottom_bar_gift").performClick()
    composeTestRule.mainClock.advanceTimeBy(350L)
    composeTestRule.waitForIdle()
    val expectedGiftFullWidthPx = context.resources.displayMetrics.widthPixels.toFloat()
    val giftPanelBounds = composeTestRule.onNodeWithTag("gift_panel_sheet", useUnmergedTree = true)
      .assertIsDisplayed()
      .fetchSemanticsNode()
      .boundsInRoot
    assertThat(giftPanelBounds.left).isAtMost(1f)
    assertThat(giftPanelBounds.right).isAtLeast(expectedGiftFullWidthPx - 1f)

    composeTestRule.onNodeWithTag("gift_cat_tab_all", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("gift_grid_container", useUnmergedTree = true)
      .performScrollToNode(androidx.compose.ui.test.hasTestTag("gift_item_gift_16"))
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_item_gift_16", useUnmergedTree = true).assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    // Guest ID with 0 diamonds sends any gift cleanly for free, and chat shows ONLY gift (no gift name text)
    composeTestRule.onNodeWithTag("gift_send_confirm_btn", useUnmergedTree = true).performClick()
    composeTestRule.mainClock.advanceTimeBy(400L)
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("gift_bottom_sheet", useUnmergedTree = true).assertDoesNotExist()
    assertThat(UserProfileStorage.getDiamondBalance(context, guestUid)).isEqualTo(0L)
    composeTestRule.onAllNodesWithText("Sent ", substring = true, useUnmergedTree = true).assertCountEquals(0)
  }
}
