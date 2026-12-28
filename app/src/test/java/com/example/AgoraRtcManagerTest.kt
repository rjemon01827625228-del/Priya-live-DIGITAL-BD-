package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.agora.AgoraRtcManager
import io.agora.rtc2.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AgoraRtcManagerTest {

  @Test
  fun defaultAgoraCredentialsAreRemovedAndDisconnected() {
    assertEquals("", AgoraRtcManager.DEFAULT_AGORA_APP_ID)
    assertEquals("", AgoraRtcManager.DEFAULT_AGORA_TOKEN)

    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = AgoraRtcManager.getInstance(context)
    manager.clearAccount()

    val hasBuildConfigAppId = com.example.integration.PriyaIntegrationConfig.isValidAgoraAppId(
      com.erlive.app.BuildConfig.AGORA_APP_ID
    )
    assertEquals(hasBuildConfigAppId, manager.isConfigured())
    assertEquals("", manager.resolveConfiguredTempToken())
    if (!hasBuildConfigAppId) {
      assertFalse(manager.initEngine())
      assertFalse(manager.isEngineReady())
      assertTrue(manager.connectionError.value?.contains("not connected", ignoreCase = true) == true)
    } else {
      assertEquals(com.erlive.app.BuildConfig.AGORA_APP_ID, manager.resolveConfiguredAppId())
    }
  }

  @Test
  fun configureAndClearAccount_updatesStoredCredentialsCleanly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = AgoraRtcManager.getInstance(context)

    manager.configureAccount(appId = "new_agora_app_id_123456", tempToken = "007_new_token")
    assertTrue(manager.isConfigured())
    assertEquals("new_agora_app_id_123456", manager.resolveConfiguredAppId())
    assertEquals("007_new_token", manager.resolveConfiguredTempToken())

    manager.clearAccount()
    val hasBuildConfigAppId = com.example.integration.PriyaIntegrationConfig.isValidAgoraAppId(
      com.erlive.app.BuildConfig.AGORA_APP_ID
    )
    assertEquals(hasBuildConfigAppId, manager.isConfigured())
    assertEquals(
      if (hasBuildConfigAppId) com.erlive.app.BuildConfig.AGORA_APP_ID else "",
      manager.resolveConfiguredAppId()
    )
    assertEquals("", manager.resolveConfiguredTempToken())
  }

  @Test
  fun resolveTokenForChannel_returnsNullWithoutTokenAndPreservesExplicitToken() {
    assertNull(
      AgoraRtcManager.resolveTokenForChannel(
        channelId = "party_party_room_1001",
        explicitToken = null
      )
    )
    assertNull(
      AgoraRtcManager.resolveTokenForChannel(
        channelId = "live_room_2002",
        explicitToken = "   "
      )
    )

    val customToken = "007_custom_backend_minted_token_xyz"
    assertEquals(
      customToken,
      AgoraRtcManager.resolveTokenForChannel(
        channelId = "party_room_999",
        explicitToken = "  $customToken  "
      )
    )
  }

  @Test
  fun leaveChannelAndDestroy_resetConnectionStateAndFlagsCleanly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = AgoraRtcManager.getInstance(context)

    manager.muteLocalAudio(false)
    manager.muteAllRemoteAudio(true)
    manager.leaveChannel()

    assertFalse(manager.isJoined.value)
    assertNull(manager.currentChannel.value)
    assertEquals(Constants.CONNECTION_STATE_DISCONNECTED, manager.connectionState.value)
    assertNull(manager.connectionError.value)
    assertFalse(manager.isBroadcaster.value)

    manager.destroy()
    assertFalse(manager.isEngineReady())
    assertFalse(manager.isEngineInitialized.value)
  }

  @Test
  fun enableRealMicrophone_setsUnmutedBroadcasterStateUntilLeave() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = AgoraRtcManager.getInstance(context)

    manager.enableRealMicrophone(muted = false)
    assertTrue(manager.isBroadcaster.value)
    assertFalse(manager.isMicMuted.value)

    manager.muteLocalAudio(true)
    assertTrue(manager.isMicMuted.value)

    manager.leaveChannel()
    assertFalse(manager.isBroadcaster.value)
  }
}
