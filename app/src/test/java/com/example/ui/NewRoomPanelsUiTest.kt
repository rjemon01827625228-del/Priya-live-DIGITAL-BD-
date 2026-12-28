package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.CreateAudioPartyRoomDialog
import com.example.ui.components.LiveDockSheetType
import com.example.ui.components.LiveRoomDialog
import com.example.ui.components.LiveRoomEffectPrefs
import com.example.ui.components.LiveRoomEffectSettings
import com.example.ui.components.LiveRoomOrbDockHost
import com.example.ui.components.PartyBoardRoom
import com.example.ui.screens.GoLiveDualModeFullScreen
import com.example.ui.storage.ActiveLiveRoom
import com.example.ui.storage.BannerSlot
import com.example.ui.storage.DynamicBannerStorage
import com.example.ui.storage.SavedAudioRoom
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class NewRoomPanelsUiTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun partyRoomThreeDotMenuDisplaysAllSixActionsAndTriggersSettings() {
    val suffix = System.nanoTime()
    val ownerUid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "party_menu_owner_$suffix@gmail.com",
      username = "MenuHost",
      gender = "Female",
      age = 22,
      birthDate = "2003-01-01",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )
    val room = SavedAudioRoom(
      id = "party_menu_test_$suffix",
      title = "Neon Party",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = ownerUid,
      creatorUserName = "MenuHost",
      seatCount = 8
    )

    composeRule.setContent {
      PartyBoardRoom(
        room = room,
        onDismiss = {}
      )
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("bottom_bar_menu").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("floating_menu_panel").assertIsDisplayed()
    composeRule.onNodeWithTag("party_menu_settings").assertIsDisplayed()
    composeRule.onNodeWithTag("party_menu_music").assertIsDisplayed()
    composeRule.onNodeWithTag("party_menu_room_lock").assertIsDisplayed()
    composeRule.onNodeWithTag("party_menu_seat_lock").assertIsDisplayed()
    composeRule.onNodeWithTag("party_menu_seat_open").assertIsDisplayed()
    composeRule.onNodeWithTag("party_menu_mute_audio").assertIsDisplayed()

    composeRule.onNodeWithTag("party_menu_settings").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("floating_menu_panel").assertDoesNotExist()
  }

  @Test
  fun createPartySetupScreenSavesNameDescriptionTagAndLaunchesRoom() {
    val suffix = System.nanoTime()
    UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "party_setup_user_$suffix@gmail.com",
      username = "PartyCreator",
      gender = "Female",
      age = 23,
      birthDate = "2002-02-02",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )

    var createdTitle: String? = null
    var createdBgUri: Uri? = null

    composeRule.setContent {
      CreateAudioPartyRoomDialog(
        onDismiss = {},
        onCreateRoom = { title, _, bgUri, _, _ ->
          createdTitle = title
          createdBgUri = bgUri
        }
      )
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("party_setup_fullscreen_root").assertIsDisplayed()
    composeRule.onNodeWithTag("party_setup_cover_picker").assertIsDisplayed()
    composeRule.onNodeWithTag("party_setup_skin_slot_0").assertIsDisplayed()
    composeRule.onNodeWithTag("party_setup_skin_slot_1").assertIsDisplayed()
    composeRule.onNodeWithTag("party_setup_skin_slot_2").assertIsDisplayed()

    composeRule.onNodeWithTag("party_setup_room_name_input").performTextInput("Moonlight Chill")
    composeRule.onNodeWithTag("party_setup_description_input").performTextInput("Welcome all friends")
    composeRule.onNodeWithTag("party_setup_tag_music").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("btn_confirm_create_party_room").performClick()
    composeRule.waitUntil(timeoutMillis = 3000) { createdTitle != null }

    assertEquals("Moonlight Chill", createdTitle)
    assertEquals(null, createdBgUri)
    val saved = UserRoomStorage.getSavedRoom(context)
    assertEquals("Music", saved.roomTag)
    assertEquals("Welcome all friends", LiveRoomEffectPrefs.getRoomNotice(context, saved.id, ""))
  }

  @Test
  fun liveToolsPanelShowsEightTilesAndOpensPkBattleDialogForOwner() {
    var activeSheet by mutableStateOf(LiveDockSheetType.NONE)
    var pkOpened by mutableStateOf(false)

    composeRule.setContent {
      LiveRoomOrbDockHost(
        roomId = "room_tools_pk",
        roomTitle = "PK Test Room",
        roomTag = "Explore",
        roomNotice = "Welcome!",
        hostUserId = "host_1",
        hostName = "PkHost",
        activeUserId = "host_1",
        activeUsername = "PkHost",
        isOwner = true,
        isInCall = false,
        isCallAudioConnected = true,
        incomingCallBadgeCount = 0,
        isMicMuted = false,
        allowComments = true,
        allowGifts = true,
        userDiamonds = 10_000L,
        userBeans = 1_000L,
        userGiftingExp = 500L,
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
        onOpenPkBattle = { pkOpened = true }
      )
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("live_settings_button").assertIsDisplayed().performClick()
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("tools_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_filter").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_switch_camera").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_camera_toggle").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_music").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_room_notice").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_inbox").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_pk").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_share").assertIsDisplayed()

    composeRule.onNodeWithTag("tool_pk").performClick()
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    assertTrue(pkOpened)
    assertEquals(LiveDockSheetType.NONE, activeSheet)
  }

  @Test
  fun goLiveSetupScreenDisplaysTopBarBeautyWandAndLaunchesStream() {
    val suffix = System.nanoTime()
    UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "golive_setup_$suffix@gmail.com",
      username = "LiveStarter",
      gender = "Female",
      age = 22,
      birthDate = "2003-05-05",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )

    var launchedTitle: String? = null

    composeRule.setContent {
      GoLiveDualModeFullScreen(
        onBack = {},
        onGoLiveSingle = { stream ->
          launchedTitle = stream.streamerName
        }
      )
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("go_live_fullscreen_root").assertIsDisplayed()
    composeRule.onNodeWithTag("go_live_top_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("single_live_avatar_box").assertIsDisplayed()
    composeRule.onNodeWithTag("single_live_name_field").performTextInput("Evening Acoustic")
    composeRule.onNodeWithTag("btn_sticker_beauty").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("go_live_beauty_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_single_go_live").performClick()

    composeRule.waitUntil(timeoutMillis = 3000) { launchedTitle != null }
    assertEquals("Evening Acoustic", launchedTitle)
    assertTrue(DynamicBannerStorage.getBannersForSlot(context, BannerSlot.PARTY_ROOM_SKIN).isEmpty())
  }

  @Test
  fun liveGoLiveButtonInvokesFullScreenRouteWithoutOldDialog() {
    var goLiveClicks = 0
    composeRule.setContent {
      com.example.ui.screens.LiveStreamingScreen(
        onStreamClick = {},
        onGoLiveClick = { goLiveClicks += 1 }
      )
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("live_floating_action_btn").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    assertEquals(1, goLiveClicks)
    composeRule.onNodeWithTag("start_live_dialog").assertDoesNotExist()
  }

  @Test
  fun partyButtonOpensFullScreenPartySetupDialog() {
    composeRule.setContent {
      com.example.ui.screens.VoicePartyScreen(
        onRoomClick = {}
      )
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("party_floating_action_btn").assertIsDisplayed().performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("party_setup_fullscreen_root").assertIsDisplayed()
    composeRule.onNodeWithTag("btn_confirm_create_party_room").assertIsDisplayed()
  }

  @Test
  fun liveAndPartyTopBarsDisplayAllNineExactButtonsAndTriggerActions() {
    var liveSearchClicks = 0
    var liveRankingClicks = 0
    composeRule.setContent {
      com.example.ui.screens.LiveStreamingScreen(
        onStreamClick = {},
        onGoLiveClick = {},
        onOpenSearch = { liveSearchClicks += 1 },
        onOpenRanking = { liveRankingClicks += 1 }
      )
    }
    composeRule.waitForIdle()

    listOf(
      "top_tab_explore",
      "top_tab_new",
      "top_tab_pk",
      "top_tab_follow",
      "filter_all_button",
      "filter_popular_button",
      "filter_country_button",
      "live_search_button",
      "live_medal_button"
    ).forEach { tag ->
      composeRule.onNodeWithTag(tag).assertIsDisplayed()
    }

    composeRule.onNodeWithTag("top_tab_new").performClick()
    composeRule.onNodeWithTag("top_tab_pk").performClick()
    composeRule.onNodeWithTag("top_tab_follow").performClick()
    composeRule.onNodeWithTag("top_tab_explore").performClick()
    composeRule.onNodeWithTag("filter_popular_button").performClick()
    composeRule.onNodeWithTag("filter_all_button").performClick()
    composeRule.onNodeWithTag("live_search_button").performClick()
    composeRule.onNodeWithTag("live_medal_button").performClick()
    composeRule.waitForIdle()

    assertEquals(1, liveSearchClicks)
    assertEquals(1, liveRankingClicks)
  }

  @Test
  fun partyTopBarsDisplayAllNineExactButtonsAndTriggerActions() {
    var partySearchClicks = 0
    var partyRankingClicks = 0
    composeRule.setContent {
      com.example.ui.screens.VoicePartyScreen(
        onRoomClick = {},
        onOpenSearch = { partySearchClicks += 1 },
        onOpenRanking = { partyRankingClicks += 1 }
      )
    }
    composeRule.waitForIdle()

    listOf(
      "top_tab_explore",
      "top_tab_new",
      "top_tab_pk",
      "top_tab_follow",
      "filter_all_button",
      "filter_popular_button",
      "filter_country_button",
      "party_search_button",
      "party_medal_button"
    ).forEach { tag ->
      composeRule.onNodeWithTag(tag).assertIsDisplayed()
    }

    composeRule.onNodeWithTag("party_search_button").performClick()
    composeRule.onNodeWithTag("party_medal_button").performClick()
    composeRule.waitForIdle()

    assertEquals(1, partySearchClicks)
    assertEquals(1, partyRankingClicks)
  }
}
