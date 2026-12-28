package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.admin.model.AdminRole
import com.example.admin.repository.AdminRepositoryImpl
import com.example.ui.components.LiveRoomDialog
import com.example.ui.storage.ActiveLiveRoom
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.ViewerThumbnail
import com.example.ui.storage.VipSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class LiveRoomAndAccessFixesTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun formatCoins_formatsKMBWithoutTrailingDotZero() {
    assertEquals("950", VipSystem.formatCoins(950L))
    assertEquals("1K", VipSystem.formatCoins(1_000L))
    assertEquals("1.5K", VipSystem.formatCoins(1_500L))
    assertEquals("10K", VipSystem.formatCoins(10_000L))
    assertEquals("1M", VipSystem.formatCoins(1_000_000L))
    assertEquals("1M", VipSystem.formatCoins(1_000_500L))
    assertEquals("1.5M", VipSystem.formatCoins(1_500_000L))
    assertEquals("1B", VipSystem.formatCoins(1_000_000_000L))
    assertEquals("2.5B", VipSystem.formatCoins(2_500_000_000L))
  }

  @Test
  fun panelAccess_restrictedToExplicitAuthorizationAndNoEmailBackdoor() {
    val ownerUid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "me.emon016@gmail.com",
      username = "ProjectOwner",
      gender = "Male",
      age = 24,
      birthDate = "2001-01-01",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )
    // Hardened rule: Email address alone must NEVER auto-grant Panel access
    assertFalse(com.example.admin.security.AdminSecurity.isOwnerGoogleEmail(context, "me.emon016@gmail.com"))
    assertFalse(UserProfileStorage.canUserAccessPanel(context, ownerUid))

    // Explicit authorization granted by an active OWNER enables access
    UserProfileStorage.setPanelAuthorized(context, ownerUid, true)
    assertTrue(UserProfileStorage.canUserAccessPanel(context, ownerUid))

    val normalUid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "viewer123@gmail.com",
      username = "NormalViewer",
      gender = "Female",
      age = 22,
      birthDate = "2003-01-01",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )
    assertFalse(UserProfileStorage.canUserAccessPanel(context, normalUid))

    val repo = AdminRepositoryImpl.getInstance(context)
    val grantResult = repo.setUserPanelAccess(
      targetId = normalUid,
      enabled = true,
      actorUid = ownerUid,
      actorRole = AdminRole.OWNER
    )
    assertTrue(grantResult.isSuccess)
    assertTrue(UserProfileStorage.canUserAccessPanel(context, normalUid))

    val revokeResult = repo.setUserPanelAccess(
      targetId = normalUid,
      enabled = false,
      actorUid = ownerUid,
      actorRole = AdminRole.OWNER
    )
    assertTrue(revokeResult.isSuccess)
    assertFalse(UserProfileStorage.canUserAccessPanel(context, normalUid))
  }

  @Test
  fun liveRoomOwnerWithZeroViewers_hidesZeroAudienceAndShowsHostOnlyControls() {
    val hostUid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "host_live@gmail.com",
      username = "LiveHost",
      gender = "Female",
      age = 22,
      birthDate = "2003-01-01",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )
    val room = ActiveLiveRoom(
      roomId = "live_test_empty",
      hostUserId = hostUid,
      hostName = "LiveHost",
      hostAvatarUri = null,
      hostAvatarRes = com.erlive.app.R.drawable.img_streamer_girl,
      roomTitle = "Chill Stream",
      coverUri = null,
      countryCode = "BD",
      countryName = "Bangladesh",
      flagEmoji = "🇧🇩",
      category = "Explore",
      startTimeMs = System.currentTimeMillis(),
      viewerCount = 0,
      viewers = emptyList()
    )

    composeRule.setContent {
      LiveRoomDialog(
        room = room,
        isHost = true,
        onExitRoom = {},
        onEscapeRoom = {}
      )
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("live_audience_pill").assertIsDisplayed()
    composeRule.onNodeWithText("0").assertIsDisplayed()
    composeRule.onNodeWithTag("live_viewer_mini_avatars").assertDoesNotExist()
    composeRule.onNodeWithText("NOTICE").assertDoesNotExist()
    composeRule.onNodeWithTag("live_beauty_pill").assertDoesNotExist()
    composeRule.onNodeWithTag("live_flip_camera_btn").assertDoesNotExist()
    composeRule.onNodeWithTag("live_host_studio_btn").assertDoesNotExist()
    composeRule.onNodeWithTag("live_emoji_button").assertDoesNotExist()
    composeRule.onNodeWithTag("live_mic_button").assertIsDisplayed()
    composeRule.onNodeWithTag("live_settings_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tools_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_filter").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_switch_camera").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_camera_toggle").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_music").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_room_skin").assertDoesNotExist()
    composeRule.onNodeWithTag("tool_filter").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("filter_sheet").assertIsDisplayed()
    composeRule.onNodeWithText("LIVE").assertDoesNotExist()
  }

  @Test
  fun liveRoomViewer_hidesHostControlsAndOpensViewerListSheetOnAudienceTap() {
    val viewerUid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "viewer_only@gmail.com",
      username = "ViewerOne",
      gender = "Male",
      age = 23,
      birthDate = "2002-01-01",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )
    val room = ActiveLiveRoom(
      roomId = "live_test_viewer",
      hostUserId = "other_host_999",
      hostName = "StarHost",
      hostAvatarUri = null,
      hostAvatarRes = com.erlive.app.R.drawable.img_streamer_girl,
      roomTitle = "Music Night",
      coverUri = null,
      countryCode = "BD",
      countryName = "Bangladesh",
      flagEmoji = "🇧🇩",
      category = "Music",
      startTimeMs = System.currentTimeMillis(),
      viewerCount = 0,
      viewers = listOf(
        ViewerThumbnail(
          userId = viewerUid,
          username = "ViewerOne",
          avatarUri = null,
          avatarRes = com.erlive.app.R.drawable.img_streamer_girl,
          level = 5
        )
      )
    )

    composeRule.setContent {
      LiveRoomDialog(
        room = room,
        isHost = false,
        onExitRoom = {},
        onEscapeRoom = {}
      )
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("live_beauty_pill").assertDoesNotExist()
    composeRule.onNodeWithTag("live_flip_camera_btn").assertDoesNotExist()
    composeRule.onNodeWithTag("live_host_studio_btn").assertDoesNotExist()
    composeRule.onNodeWithTag("live_orb_dock_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("live_chat_orb_button").assertIsDisplayed()
    composeRule.onNodeWithTag("live_call_button").assertIsDisplayed()
    composeRule.onNodeWithTag("live_emoji_button").assertDoesNotExist()
    composeRule.onNodeWithTag("live_mic_button").assertDoesNotExist()
    composeRule.onNodeWithTag("live_gift_button").assertIsDisplayed()
    composeRule.onNodeWithTag("live_settings_button").assertDoesNotExist()

    composeRule.onNodeWithTag("live_viewer_mini_avatars").assertIsDisplayed()
    composeRule.onNodeWithTag("live_audience_pill").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("live_viewers_list_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("live_viewer_row_$viewerUid").assertIsDisplayed()
  }

  @Test
  fun liveRoomHostCallSheet_showsOkAndCancelButtonsAndConnectsGuestToRightPip() {
    val hostUid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "host_call_test@gmail.com",
      username = "CallHost",
      gender = "Female",
      age = 22,
      birthDate = "2003-01-01",
      country = "Bangladesh",
      countryFlag = "BD",
      profilePhotoUri = null
    )
    val room = ActiveLiveRoom(
      roomId = "live_test_call_ok_cancel",
      hostUserId = hostUid,
      hostName = "CallHost",
      hostAvatarUri = null,
      hostAvatarRes = com.erlive.app.R.drawable.img_streamer_girl,
      roomTitle = "Call Flow Room",
      coverUri = null,
      countryCode = "BD",
      countryName = "Bangladesh",
      flagEmoji = "BD",
      category = "Explore",
      startTimeMs = System.currentTimeMillis(),
      incomingCallRequester = ViewerThumbnail(
        userId = "caller_42",
        username = "AyeshaCaller",
        avatarUri = null,
        avatarRes = com.erlive.app.R.drawable.img_streamer_girl,
        level = 9
      )
    )

    composeRule.setContent {
      LiveRoomDialog(
        room = room,
        isHost = true,
        onExitRoom = {},
        onEscapeRoom = {}
      )
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("live_call_button").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("live_call_requests_sheet", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("call_sheet_accept_btn", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("call_sheet_reject_btn", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("call_sheet_accept_btn", useUnmergedTree = true).performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("AyeshaCaller", useUnmergedTree = true).assertIsDisplayed()
  }
}
