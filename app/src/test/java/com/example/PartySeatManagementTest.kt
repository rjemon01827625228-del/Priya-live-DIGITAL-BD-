package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.agora.AgoraRtcManager
import com.example.ui.components.AudioPartyActiveRoomDialog
import com.example.ui.screens.VoicePartyScreen
import com.example.ui.storage.AtomicPartySeat
import com.example.ui.storage.PartySeatEngine
import com.example.ui.storage.SavedAudioRoom
import com.example.ui.storage.SeatActionResult
import com.example.ui.storage.SeatOccupantProfile
import com.example.ui.storage.UserProfileStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class PartySeatManagementTest {

  @get:Rule
  val composeRule = createComposeRule()

  private fun profile(uid: String, name: String = "User_$uid") = SeatOccupantProfile(
    userId = uid,
    username = name,
    level = 12,
    gender = "Male",
    country = "Bangladesh",
    countryFlag = "🇧🇩"
  )

  @Test
  fun test01_and_test03_oneUserOneSeatStrictRejection_sameAndMultiDevice() {
    val engine = PartySeatEngine(roomId = "room_1", hostUid = "host_1", seatCount = 8)

    val firstJoin = engine.joinSeat(1, profile("u100", "Rafi"), sessionId = "dev_A", isOwner = false)
    assertTrue(firstJoin is SeatActionResult.Joined)
    assertEquals(1, engine.seatForUser("u100"))

    // Same device or second device with same UID attempting to claim Seat 2 MUST be rejected
    val secondJoinSameDevice = engine.joinSeat(2, profile("u100", "Rafi"), sessionId = "dev_A", isOwner = false)
    assertEquals(SeatActionResult.AlreadySeated(1), secondJoinSameDevice)

    val secondJoinOtherDevice = engine.joinSeat(3, profile("u100", "Rafi"), sessionId = "dev_B", isOwner = false)
    assertEquals(SeatActionResult.AlreadySeated(1), secondJoinOtherDevice)

    val snapshot = engine.snapshotSeats()
    assertTrue(snapshot[1]?.isOccupied == true)
    assertFalse(snapshot[2]?.isOccupied == true)
    assertFalse(snapshot[3]?.isOccupied == true)
  }

  @Test
  fun test02_leaveThenJoinAnotherSeatAtomically() {
    val engine = PartySeatEngine(roomId = "room_1", hostUid = "host_1", seatCount = 8)
    assertTrue(engine.joinSeat(1, profile("u100"), sessionId = "s1") is SeatActionResult.Joined)

    // Leave seat 1 explicitly, then join seat 4
    assertTrue(engine.leaveSeat(1, "u100") is SeatActionResult.Left)
    assertNull(engine.seatForUser("u100"))

    val moved = engine.leaveThenJoinSeat(
      fromSeatNumber = 1,
      toSeatNumber = 4,
      profile = profile("u100"),
      sessionId = "s2"
    )
    assertTrue(moved is SeatActionResult.Joined)
    assertEquals(4, engine.seatForUser("u100"))
    assertFalse(engine.snapshotSeats()[1]?.isOccupied == true)
    assertTrue(engine.snapshotSeats()[4]?.isOccupied == true)
  }

  @Test
  fun test04_concurrentUsersRacingSameSeatExactlyOneWinner() {
    val engine = PartySeatEngine(roomId = "room_race", hostUid = "host_1", seatCount = 8)
    val threads = 8
    val executor = Executors.newFixedThreadPool(threads)
    val startLatch = CountDownLatch(1)
    val doneLatch = CountDownLatch(threads)
    val winners = AtomicInteger(0)
    val rejected = AtomicInteger(0)

    for (i in 1..threads) {
      executor.submit {
        startLatch.await()
        val res = engine.joinSeat(2, profile("user_$i"), sessionId = "sess_$i", isOwner = false)
        when (res) {
          is SeatActionResult.Joined -> winners.incrementAndGet()
          is SeatActionResult.SeatOccupiedByOther -> rejected.incrementAndGet()
          else -> {}
        }
        doneLatch.countDown()
      }
    }

    startLatch.countDown()
    doneLatch.await()
    executor.shutdown()

    assertEquals(1, winners.get())
    assertEquals(threads - 1, rejected.get())
    assertTrue(engine.snapshotSeats()[2]?.isOccupied == true)
  }

  @Test
  fun test05_and_test06_and_test07_seatLock_roomLock_hostMute_permissions() {
    val engine = PartySeatEngine(roomId = "room_lock", hostUid = "host_9", seatCount = 8)

    // Unauthorized user cannot lock room or seat
    assertFalse(engine.setRoomLocked(true, isOwner = false))
    assertEquals(SeatActionResult.Unauthorized, engine.setSeatLocked(3, locked = true, isOwner = false))

    // User joins seat 3, host locks seat 3 -> user vacated and future joins rejected
    assertTrue(engine.joinSeat(3, profile("guest_1"), sessionId = "sg1", isOwner = false) is SeatActionResult.Joined)
    assertEquals(SeatActionResult.SeatLocked(3), engine.setSeatLocked(3, locked = true, isOwner = true))
    assertNull(engine.seatForUser("guest_1"))
    assertEquals(SeatActionResult.SeatLocked(3), engine.joinSeat(3, profile("guest_2"), sessionId = "sg2", isOwner = false))

    // Unlock seat 3, lock room -> guest cannot join, host can join
    engine.setSeatLocked(3, locked = false, isOwner = true)
    assertTrue(engine.setRoomLocked(true, isOwner = true))
    assertEquals(SeatActionResult.RoomLocked, engine.joinSeat(3, profile("guest_2"), sessionId = "sg2", isOwner = false))
    assertTrue(engine.joinSeat(1, profile("host_9"), sessionId = "sh9", isOwner = true) is SeatActionResult.Joined)

    // Leave empties all user fields cleanly
    assertTrue(engine.leaveSeat(1, "host_9", isOwnerOrAdmin = true) is SeatActionResult.Left)
    val cleared = engine.snapshotSeats()[1]!!
    assertFalse(cleared.isOccupied)
    assertNull(cleared.userId)
    assertNull(cleared.sessionId)
  }

  @Test
  fun test08_and_test09_and_test10_and_test11_hostMuteAndAgoraState() {
    val engine = PartySeatEngine(roomId = "room_mic", hostUid = "host_1", seatCount = 8)
    assertTrue(engine.joinSeat(1, profile("guest_1"), sessionId = "s1", isOwner = false) is SeatActionResult.Joined)

    // Self mute/unmute succeeds normally
    assertTrue(engine.toggleSelfMute(1, "guest_1", requestedMute = true).isSuccess)
    assertTrue(engine.toggleSelfMute(1, "guest_1", requestedMute = false).isSuccess)

    // Host mutes seat -> participant self-unmute fails until host unmutes
    assertTrue(engine.setHostMute(1, muted = true, isOwner = true))
    assertTrue(engine.snapshotSeats()[1]?.isMutedByHost == true)
    assertTrue(engine.toggleSelfMute(1, "guest_1", requestedMute = false).isFailure)

    assertTrue(engine.setHostMute(1, muted = false, isOwner = true))
    assertTrue(engine.toggleSelfMute(1, "guest_1", requestedMute = false).isSuccess)

    // AgoraRtcManager state transitions (JVM-safe without native JNI crash)
    val context = ApplicationProvider.getApplicationContext<Context>()
    val agora = AgoraRtcManager.getInstance(context)
    agora.setBroadcasterRole(true)
    assertTrue(agora.isBroadcaster.value)
    agora.muteLocalAudio(false)
    assertFalse(agora.isMicMuted.value)
    agora.muteAllRemoteAudio(true)
    assertTrue(agora.isRemoteAudioMuted.value)

    agora.leaveChannel()
    assertFalse(agora.isJoined.value)
    assertFalse(agora.isBroadcaster.value)
    assertTrue(agora.isMicMuted.value)
    assertFalse(agora.isRemoteAudioMuted.value)
  }

  @Test
  fun test13_remoteSnapshotDeduplicationAndSessionCleanup() {
    val engine = PartySeatEngine(roomId = "room_dedup", hostUid = "host_1", seatCount = 8)
    // Simulate corrupted cloud snapshot with same UID in both seat 2 and seat 5
    val corrupted = mapOf(
      2 to AtomicPartySeat(seatNumber = 2, isOccupied = true, userId = "dup_uid", userName = "Dup", sessionId = "sA"),
      5 to AtomicPartySeat(seatNumber = 5, isOccupied = true, userId = "dup_uid", userName = "Dup", sessionId = "sA")
    )
    engine.applyRemoteSnapshot(corrupted)

    val afterDedup = engine.snapshotSeats()
    assertTrue(afterDedup[2]?.isOccupied == true)
    assertFalse(afterDedup[5]?.isOccupied == true)
    assertEquals(2, engine.seatForUser("dup_uid"))

    // Non-matching session does not accidentally wipe active session
    val wrongRelease = engine.releaseAllForUser("dup_uid", matchingSessionId = "other_session")
    assertTrue(wrongRelease.isEmpty())
    assertEquals(2, engine.seatForUser("dup_uid"))

    val cleanRelease = engine.releaseAllForUser("dup_uid", matchingSessionId = "sA")
    assertEquals(listOf(2), cleanRelease)
    assertNull(engine.seatForUser("dup_uid"))
  }

  @Test
  fun test12_partyRoomOverlayConsumesTaps_noCountryFilterPopup_andPromptsOnSecondSeatTap() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    UserProfileStorage.setLoggedIn(context, true)
    val uid = UserProfileStorage.getActiveUserId(context)
    val room = SavedAudioRoom(
      id = "party_room_$uid",
      title = "Test Lounge",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = uid,
      creatorUserName = "Tester",
      seatCount = 8
    )

    composeRule.setContent {
      Box(modifier = Modifier.size(width = 390.dp, height = 840.dp)) {
        VoicePartyScreen(
          onRoomClick = {}
        )
        AudioPartyActiveRoomDialog(
          room = room,
          onDismiss = {}
        )
      }
    }
    composeRule.waitForIdle()

    // Tap background board root -> CountryFilterDialog MUST NOT appear
    composeRule.onNodeWithTag("party_board_room_root").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("country_search_input").assertDoesNotExist()

    // Tap Seat 1 -> joins Seat 1; tap Seat 2 -> seamlessly switches to Seat 2 without warning popup
    composeRule.onNodeWithTag("party_seat_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("party_seat_mic_badge_1", useUnmergedTree = true).assertExists()

    composeRule.onNodeWithTag("party_seat_2").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithText("Already on Seat No.1").assertDoesNotExist()
    composeRule.onNodeWithTag("party_seat_mic_badge_1", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("party_seat_mic_badge_2", useUnmergedTree = true).assertExists()
  }
}
