package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.agora.AgoraChannelRole
import com.example.agora.AgoraRtcManager
import com.example.agora.AgoraRtcUidMapper
import com.example.agora.AgoraTokenProvider
import com.example.agora.AgoraTokenRequest
import com.example.agora.AgoraTokenResult
import com.example.agora.DefaultAgoraTokenProvider
import com.example.firebase.FirebaseServiceBridge
import com.example.integration.PriyaIntegrationConfig
import com.example.ui.storage.ActiveLiveRoom
import com.example.ui.storage.AtomicPartySeat
import com.example.ui.storage.SavedAudioRoom
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class IntegrationPreparationTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    PriyaIntegrationConfig.disconnectAllAccountBindings(context)
  }

  @Test
  fun integrationConfig_hasZeroStaleAccountBindingsByDefault() {
    val report = PriyaIntegrationConfig.inspectReadiness(context)
    val hasBuildConfigAppId = PriyaIntegrationConfig.isValidAgoraAppId(com.erlive.app.BuildConfig.AGORA_APP_ID)
    assertEquals("com.priyalive.live", report.packageName)
    assertTrue(report.firebaseConfigured)
    assertEquals("priya-live-6a824", report.firebaseProjectId)
    assertEquals(
      "https://priya-live-6a824-default-rtdb.asia-southeast1.firebasedatabase.app",
      report.firebaseRealtimeDbUrl
    )
    assertEquals(hasBuildConfigAppId, report.agoraAppIdConfigured)
    assertFalse(report.agoraTokenEndpointConfigured)
    assertFalse(report.rtdbConnected)

    assertTrue(PriyaIntegrationConfig.isPlaceholderValue("YOUR_AGORA_APP_ID"))
    assertTrue(PriyaIntegrationConfig.isPlaceholderValue("MY_SECRET"))
    assertTrue(PriyaIntegrationConfig.isPlaceholderValue("remixed-project-id"))
    assertTrue(PriyaIntegrationConfig.isPlaceholderValue("null"))
    assertFalse(PriyaIntegrationConfig.isPlaceholderValue("real_app_id_abc123"))
  }

  @Test
  fun disconnectAllAccountBindings_clearsAllLocalConfigurations() {
    val rtc = AgoraRtcManager.getInstance(context)
    rtc.configureAccount(appId = "test_agora_app_id", tempToken = "007_temp_token")
    PriyaIntegrationConfig.configureAgoraTokenEndpoint(context, "https://token.example.com/rtc")
    PriyaIntegrationConfig.configureFirebaseRtdbUrl(context, "https://demo-project-default-rtdb.firebaseio.com")
    AgoraRtcUidMapper.bindFirebaseUid(context, appUserId = "1001", firebaseUid = "fb_uid_abc")

    assertTrue(rtc.isConfigured())
    assertEquals("https://token.example.com/rtc", PriyaIntegrationConfig.resolveAgoraTokenEndpoint(context))
    assertEquals(
      "https://demo-project-default-rtdb.firebaseio.com",
      PriyaIntegrationConfig.resolveFirebaseRtdbUrl(context)
    )
    assertEquals("fb_uid_abc", AgoraRtcUidMapper.getBoundFirebaseUid(context, "1001"))

    PriyaIntegrationConfig.disconnectAllAccountBindings(context)

    val hasBuildConfigAppId = PriyaIntegrationConfig.isValidAgoraAppId(com.erlive.app.BuildConfig.AGORA_APP_ID)
    assertEquals(hasBuildConfigAppId, rtc.isConfigured())
    assertEquals(
      if (hasBuildConfigAppId) com.erlive.app.BuildConfig.AGORA_APP_ID else "",
      rtc.resolveConfiguredAppId()
    )
    val expectedTempToken = if (PriyaIntegrationConfig.isPlaceholderValue(com.erlive.app.BuildConfig.AGORA_TEMP_TOKEN)) {
      ""
    } else {
      com.erlive.app.BuildConfig.AGORA_TEMP_TOKEN.trim()
    }
    assertEquals(expectedTempToken, rtc.resolveConfiguredTempToken())
    assertEquals("", PriyaIntegrationConfig.resolveAgoraTokenEndpoint(context))
    assertEquals(
      "https://priya-live-6a824-default-rtdb.asia-southeast1.firebasedatabase.app",
      PriyaIntegrationConfig.resolveFirebaseRtdbUrl(context)
    )
    assertEquals(null, AgoraRtcUidMapper.getBoundFirebaseUid(context, "1001"))
  }

  @Test
  fun uidMapper_producesDeterministicPositiveNonZeroRtcUidAndConsistentChannelNames() {
    AgoraRtcUidMapper.bindFirebaseUid(context, appUserId = "user_alpha", firebaseUid = "fb_alpha_9988")
    val uidFirst = AgoraRtcUidMapper.resolveLocalRtcUid(context, "user_alpha", "fb_alpha_9988")
    val uidReconnect = AgoraRtcUidMapper.resolveLocalRtcUid(context, "user_alpha", null)
    val uidDirect = AgoraRtcUidMapper.computeDeterministicUid("fb_alpha_9988")

    assertTrue(AgoraRtcUidMapper.isValidRtcUid(uidFirst))
    assertTrue(uidFirst >= AgoraRtcUidMapper.MIN_RTC_UID)
    assertEquals(uidFirst, uidReconnect)
    assertEquals(uidDirect, uidFirst)

    // Firebase UID remains separate from numeric Agora RTC UID
    assertNotEquals("fb_alpha_9988", uidFirst.toString())
    assertEquals("fb_alpha_9988", AgoraRtcUidMapper.getBoundFirebaseUid(context, "user_alpha"))

    // Conflict fallback produces valid distinct secondary slots
    val conflict1 = AgoraRtcUidMapper.computeConflictFallbackUid("fb_alpha_9988", 1)
    val conflict2 = AgoraRtcUidMapper.computeConflictFallbackUid("fb_alpha_9988", 2)
    assertTrue(AgoraRtcUidMapper.isValidRtcUid(conflict1))
    assertTrue(AgoraRtcUidMapper.isValidRtcUid(conflict2))
    assertNotEquals(uidFirst, conflict1)
    assertNotEquals(conflict1, conflict2)

    // Channel naming parity across Firebase and Agora
    assertEquals("live_room_77", AgoraRtcUidMapper.liveChannelName("room_77"))
    assertEquals("live_room_77", AgoraRtcUidMapper.liveChannelName("live_room_77"))
    assertEquals("party_room_88", AgoraRtcUidMapper.partyChannelName("room_88"))
    assertEquals("party_room_88", AgoraRtcUidMapper.partyChannelName("party_room_88"))
  }

  @Test
  fun tokenProvider_blocksProtectedUnauthorizedJoinsAndValidatesTokens() = runBlocking {
    val provider = DefaultAgoraTokenProvider(context)

    val unauthResult = provider.fetchToken(
      AgoraTokenRequest(
        channelId = "live_vip_100",
        rtcUid = 123456,
        firebaseUid = null,
        appUserId = "100",
        firebaseIdToken = null,
        role = AgoraChannelRole.AUDIENCE,
        isProtectedRoom = true
      )
    )
    assertTrue(unauthResult is AgoraTokenResult.Failure)
    val unauthFail = unauthResult as AgoraTokenResult.Failure
    assertTrue(unauthFail.isAuthRequired)
    assertTrue(unauthFail.isUnauthorized)

    val missingServerResult = provider.fetchToken(
      AgoraTokenRequest(
        channelId = "live_vip_100",
        rtcUid = 123456,
        firebaseUid = "fb_user_1",
        appUserId = "100",
        firebaseIdToken = "id_tok",
        role = AgoraChannelRole.BROADCASTER,
        isProtectedRoom = true
      )
    )
    assertTrue(missingServerResult is AgoraTokenResult.Failure)
    assertTrue((missingServerResult as AgoraTokenResult.Failure).isUnauthorized)

    val openRoomResult = provider.fetchToken(
      AgoraTokenRequest(
        channelId = "party_room_55",
        rtcUid = 555666,
        firebaseUid = "fb_user_1",
        appUserId = "55",
        firebaseIdToken = null,
        role = AgoraChannelRole.AUDIENCE,
        isProtectedRoom = false
      )
    )
    assertTrue(openRoomResult is AgoraTokenResult.AppIdModeAllowed)

    assertFalse(provider.validateTokenForJoin("", "party_room_55", 555666, "app123"))
    assertFalse(provider.validateTokenForJoin("YOUR_AGORA_TEMP_TOKEN", "party_room_55", 555666, "app123"))
    assertFalse(provider.validateTokenForJoin("007_invalid_base64_!", "party_room_55", 555666, "app123"))

    // Verify AgoraRtcManager blocks join cleanly when custom AgoraTokenProvider denies authorization
    val manager = AgoraRtcManager.getInstance(context)
    manager.setTokenProvider(object : AgoraTokenProvider {
      override suspend fun fetchToken(request: AgoraTokenRequest): AgoraTokenResult {
        return AgoraTokenResult.Failure("Unauthorized channel join test", isUnauthorized = true)
      }

      override fun validateTokenForJoin(
        token: String,
        channelId: String,
        rtcUid: Int,
        expectedAppId: String
      ): Boolean = false
    })
    val joined = manager.joinAudioChannelAuthorized(
      channelId = "party_room_55",
      appUserId = "55",
      firebaseUid = "fb_55",
      isBroadcaster = true,
      isProtectedRoom = true
    )
    assertFalse(joined)
    assertFalse(manager.isJoined.value)
    assertNotNull(manager.connectionError.value)
    assertTrue(manager.connectionError.value!!.contains("Unauthorized"))
  }

  @Test
  fun firebaseServiceBridge_handlesOfflineAndUnauthenticatedStateGracefullyWithoutCrashing() {
    val db = FirebaseServiceBridge.resolveRealtimeDatabase(context)
    assertNotNull(db)
    assertEquals(
      "https://priya-live-6a824-default-rtdb.asia-southeast1.firebasedatabase.app",
      PriyaIntegrationConfig.resolveFirebaseRtdbUrl(context)
    )
    FirebaseServiceBridge.startConnectionMonitor(context)
    assertFalse(FirebaseServiceBridge.isRtdbConnected.value)

    FirebaseServiceBridge.startUserPresence(context, userId = "101", firebaseUid = "fb_101", rtcUid = 202020)
    FirebaseServiceBridge.updatePresenceRoom(context, userId = "101", currentRoomId = "party_room_101")
    val profile = com.example.ui.storage.UserProfileStorage.getProfileForUser(context, "101")
    FirebaseServiceBridge.syncUserProfileToRtdb(
      context,
      profile,
      firebaseUid = "fb_101",
      rtcUid = 202020
    )
    FirebaseServiceBridge.syncLiveRoomState(
      context,
      ActiveLiveRoom(
        roomId = "room_101",
        hostUserId = "101",
        hostName = "Tester",
        hostAvatarUri = null,
        hostAvatarRes = 0,
        roomTitle = "Test Live",
        coverUri = null,
        countryCode = "BD",
        countryName = "Bangladesh",
        flagEmoji = "🇧🇩",
        category = "Explore",
        startTimeMs = 1L
      ),
      isLocalHost = true
    )
    FirebaseServiceBridge.attachLiveRoomViewerPresence(
      context = context,
      roomId = "room_101",
      userId = "102",
      username = "Viewer",
      avatarUri = null,
      level = 2,
      rtcUid = 303030
    )
    FirebaseServiceBridge.syncPartyRoomState(
      context,
      SavedAudioRoom(
        title = "Party",
        coverUriString = null,
        country = "Bangladesh",
        flagEmoji = "🇧🇩",
        id = "party_room_101",
        creatorUserId = "101",
        creatorUserName = "Tester",
        seatCount = 8
      )
    )
    FirebaseServiceBridge.syncPartySeatStateToRtdb(
      context,
      roomId = "party_room_101",
      seat = AtomicPartySeat(seatNumber = 1, isOccupied = true, userId = "101", userName = "Tester"),
      isLocalUserSeat = true
    )

    val stopLiveObs = FirebaseServiceBridge.observeLiveRoomsInRtdb(context) {}
    val stopSeatObs = FirebaseServiceBridge.observePartyRoomSeatsInRtdb(context, "party_room_101") {}
    stopLiveObs()
    stopSeatObs()

    FirebaseServiceBridge.removePartySeatPresence(context, "party_room_101", 1, "101")
    FirebaseServiceBridge.detachLiveRoomViewerPresence(context, "room_101", "102")
    FirebaseServiceBridge.stopUserPresence(context, "101")
    FirebaseServiceBridge.clearLocalFirebaseState(context)
    assertFalse(FirebaseServiceBridge.isRtdbConnected.value)
  }
}
