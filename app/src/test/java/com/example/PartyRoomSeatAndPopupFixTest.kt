package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.AudioPartyActiveRoomDialog
import com.example.ui.storage.SavedAudioRoom
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class PartyRoomSeatAndPopupFixTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun ownerSeatCountExpansionUpdatesStorageAndRendersAll16SeatsAndProfilePopupOnTap() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    try {
      if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseApp.initializeApp(context)
      }
    } catch (_: Exception) {
    }
    val ownerUid = UserProfileStorage.getActiveUserId(context)
    val roomId = "party_room_$ownerUid"

    val initialRoom = SavedAudioRoom(
      title = "Priya VIP Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      id = roomId,
      creatorUserId = ownerUid,
      creatorUserName = "PriyaHost",
      seatCount = 8,
      roomSkinId = "skin_sunset_beach"
    )
    UserRoomStorage.saveRoom(
      context = context,
      title = initialRoom.title,
      coverUriString = initialRoom.coverUriString,
      country = initialRoom.country,
      flagEmoji = initialRoom.flagEmoji,
      creatorUserId = ownerUid,
      creatorUserName = initialRoom.creatorUserName,
      seatCount = 8,
      roomSkinId = initialRoom.roomSkinId
    )
    assertEquals(8, UserRoomStorage.getRoomSeatCount(context, roomId, 8))

    // Verify storage seat count update 8 -> 12 -> 8 persists cleanly
    UserRoomStorage.updateSeatCount(context, roomId, 12)
    assertEquals(12, UserRoomStorage.getRoomSeatCount(context, roomId, 8))

    UserRoomStorage.updateSeatCount(context, roomId, 8)
    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      AudioPartyActiveRoomDialog(
        room = initialRoom.copy(seatCount = 8),
        onDismiss = {}
      )
    }

    composeRule.mainClock.advanceTimeBy(150)
    // Initially 8 seats are visible
    composeRule.onNodeWithTag("party_seat_1").assertExists()
    composeRule.onNodeWithTag("party_seat_8").assertExists()

    // Tap empty Seat 1 to occupy it, then tap occupied Seat 1 to verify profile popup opens reliably
    composeRule.onNodeWithTag("party_seat_1").performClick()
    composeRule.mainClock.advanceTimeBy(150)
    composeRule.onNodeWithTag("party_seat_1").performClick()
    composeRule.mainClock.advanceTimeBy(150)
    composeRule.onNodeWithTag("voice_room_user_profile_modal").assertExists()

    // Close modal
    composeRule.onNodeWithTag("btn_close_profile_modal").performClick()
    composeRule.mainClock.advanceTimeBy(150)

    // Open menu -> Room Settings -> expand seats from 8 -> 16 -> Save Changes
    composeRule.onNodeWithTag("bottom_bar_menu").performClick()
    composeRule.mainClock.advanceTimeBy(250)
    composeRule.onNodeWithText("Settings").performClick()
    composeRule.mainClock.advanceTimeBy(150)
    composeRule.onNodeWithTag("seat_count_option_16").performClick()
    composeRule.mainClock.advanceTimeBy(100)
    composeRule.onNodeWithTag("btn_save_party_settings").performClick()
    composeRule.mainClock.advanceTimeBy(150)

    assertEquals(16, UserRoomStorage.getRoomSeatCount(context, roomId, 8))
    composeRule.onNodeWithTag("party_seat_16").assertExists()
  }
}
