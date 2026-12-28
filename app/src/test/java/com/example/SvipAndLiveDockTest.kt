package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.admin.model.AdminRole
import com.example.admin.repository.AdminRepositoryImpl
import com.example.ui.components.LiveDockSheetType
import com.example.ui.components.LiveRoomEffectSettings
import com.example.ui.components.LiveRoomOrbDockHost
import com.example.ui.components.RealGiftRecipient
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.SvipRewardType
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.VipSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class SvipAndLiveDockTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun verifiedRechargeAndSellerCoinTopUpUnlockSvipWithoutDoubleCreditingCoins() {
    val suffix = System.nanoTime()
    val uid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "svip_coin_test_$suffix@gmail.com",
      username = "CoinTopUpUser_$suffix",
      gender = "Female",
      age = 24,
      birthDate = "2001-02-02",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )

    val beforeCoins = UserProfileStorage.getCoinBalance(context, uid)
    // Simulating an already-credited seller/owner top-up (creditCoins = false)
    val res = UserProfileStorage.recordVerifiedRecharge(
      context = context,
      rechargeAmount = 100_000L,
      userId = uid,
      creditCoins = false
    )
    assertEquals(1, res.currentVip)
    assertTrue(res.didLevelUpVip)
    assertEquals(1, UserProfileStorage.getVipLevel(context, uid))
    assertEquals(beforeCoins, UserProfileStorage.getCoinBalance(context, uid))

    // Also test Owner direct coin adjustment via AdminRepositoryImpl unlocks higher SVIP tier
    val ownerUid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "me.emon016@gmail.com",
      username = "OwnerAccount",
      gender = "Male",
      age = 26,
      birthDate = "1999-01-01",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )
    val repo = AdminRepositoryImpl.getInstance(context)
    val adjustOk = repo.adjustUserBalances(
      uid = uid,
      coinDelta = 100_000L,
      diamondDelta = 0L,
      reason = "Verified coin top-up",
      adminUid = ownerUid,
      adminRole = AdminRole.OWNER
    )
    assertTrue(adjustOk)
    assertTrue("SVIP should be >= 2 after 200,000 total recharge", UserProfileStorage.getVipLevel(context, uid) >= 2)
  }

  @Test
  fun svipRewardsAcrossTiersLoadAssetsAndEnforceTierUnlockInStoreCenterStorage() {
    val uid = "svip_rewards_user_${System.nanoTime()}"
    UserProfileStorage.recordVerifiedRecharge(context, 400_000L, uid) // Reaches SVIP 3
    val currentVip = UserProfileStorage.getVipLevel(context, uid)
    assertTrue("Expected SVIP >= 3, was $currentVip", currentVip >= 3)

    val tier3Rewards = VipSystem.getRewardsForTier(context, 3)
    assertEquals(SvipRewardType.entries.size, tier3Rewards.size)
    tier3Rewards.forEach { reward ->
      assertNotNull("Expected primary asset for ${reward.id}", reward.primaryAssetPath)
    }

    // Equip unlocked tier 3 rewards
    StoreCenterStorage.equipItem(context, "ENTRY_BANNER", "svip_banner_3", uid)
    StoreCenterStorage.equipItem(context, "NAMEPLATE", "svip_nameplate_3", uid)
    StoreCenterStorage.equipItem(context, "PROFILE_CARD", "svip_card_3", uid)
    StoreCenterStorage.equipItem(context, "CREST_BADGE", "svip_crest_3", uid)

    assertEquals("svip_banner_3", StoreCenterStorage.getEquippedEntryBannerId(context, uid))
    assertEquals("svip_nameplate_3", StoreCenterStorage.getEquippedNameplateId(context, uid))
    assertEquals("svip_card_3", StoreCenterStorage.getEquippedProfileCardId(context, uid))
    assertEquals("svip_crest_3", StoreCenterStorage.getEquippedCrestBadgeId(context, uid))

    // Attempt to equip higher locked tier 9 reward should be rejected
    StoreCenterStorage.equipItem(context, "CREST_BADGE", "svip_crest_9", uid)
    assertEquals("svip_crest_3", StoreCenterStorage.getEquippedCrestBadgeId(context, uid))

    // Unequip clears equipped slot
    StoreCenterStorage.equipItem(context, "CREST_BADGE", "NONE", uid)
    assertNull(StoreCenterStorage.getEquippedCrestBadgeId(context, uid))
  }

  @Test
  fun liveRoomViewerDockShowsOnlyChatCallGiftBeforeCall_andAddsMicAfterCallAccepted() {
    var activeSheet by mutableStateOf(LiveDockSheetType.NONE)
    var isInCall by mutableStateOf(false)

    composeRule.setContent {
      LiveRoomOrbDockHost(
        roomId = "room_dock_viewer_test",
        roomTitle = "Neon Dock Test",
        roomTag = "Chat",
        roomNotice = "Welcome to Neon Dock Test!",
        hostUserId = "host_1",
        hostName = "PriyaHost",
        activeUserId = "viewer_1",
        activeUsername = "ViewerOne",
        isOwner = false,
        isInCall = isInCall,
        isCallAudioConnected = isInCall,
        incomingCallBadgeCount = 0,
        isMicMuted = false,
        allowComments = true,
        allowGifts = true,
        userDiamonds = 50_000L,
        userBeans = 10_000L,
        userGiftingExp = 1_200L,
        realRecipients = listOf(
          RealGiftRecipient(userId = "host_1", username = "PriyaHost", avatarUri = null, isHost = true)
        ),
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
        onUpdateEffectSettings = {}
      )
    }

    composeRule.waitForIdle()
    // Before call acceptance: Viewer sees ONLY Chat, Call, Gift (NO Mic, NO Settings)
    composeRule.onNodeWithTag("live_orb_dock_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("live_emoji_button").assertDoesNotExist()
    composeRule.onNodeWithTag("live_chat_orb_button").assertIsDisplayed()
    composeRule.onNodeWithTag("live_call_button").assertIsDisplayed()
    composeRule.onNodeWithTag("live_gift_button").assertIsDisplayed()
    composeRule.onNodeWithTag("live_mic_button").assertDoesNotExist()
    composeRule.onNodeWithTag("live_settings_button").assertDoesNotExist()

    // Tap Chat orb -> opens compact chat bar
    composeRule.onNodeWithTag("live_chat_orb_button").performClick()
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("live_compact_chat_bar").assertIsDisplayed()

    // Tap Gift orb -> closes compact chat bar and opens unified half-screen Gift bottom sheet
    composeRule.onNodeWithTag("live_gift_button").performClick()
    composeRule.mainClock.advanceTimeBy(450)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("live_compact_chat_bar").assertDoesNotExist()
    composeRule.onNodeWithTag("gift_bottom_sheet", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("gift_panel_sheet", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("gift_recipient_host_1", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithText("PriyaHost").assertDoesNotExist()
    composeRule.onNodeWithTag("gift_cat_tab_video", useUnmergedTree = true).assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("gift_item_gift_video_01", useUnmergedTree = true).assertIsDisplayed()

    // After Host accepts viewer call (isInCall = true): Mic orb appears on dock, Settings remains hidden
    activeSheet = LiveDockSheetType.NONE
    isInCall = true
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("live_mic_button").assertIsDisplayed()
    composeRule.onNodeWithTag("live_settings_button").assertDoesNotExist()
  }

  @Test
  fun liveRoomOwnerToolsOpenFilterSheetAndToggleFilterMode() {
    var activeSheet by mutableStateOf(LiveDockSheetType.NONE)
    var isBeautyEnabled by mutableStateOf(false)

    composeRule.setContent {
      LiveRoomOrbDockHost(
        roomId = "room_host_filter",
        roomTitle = "Host Filter Test",
        roomTag = "Explore",
        roomNotice = "Welcome!",
        hostUserId = "host_1",
        hostName = "PriyaHost",
        activeUserId = "host_1",
        activeUsername = "PriyaHost",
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
        isBeautyEnabled = isBeautyEnabled,
        onToggleBeauty = { isBeautyEnabled = it },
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
        onUpdateEffectSettings = {}
      )
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("live_mic_button").assertIsDisplayed()
    composeRule.onNodeWithTag("live_settings_button").performClick()
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tools_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_filter").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_switch_camera").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_camera_toggle").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_music").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_room_skin").assertDoesNotExist()

    composeRule.onNodeWithTag("tool_pk").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_room_notice").assertIsDisplayed()
    composeRule.onNodeWithTag("tool_inbox").performClick()
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("room_inbox_sheet").assertIsDisplayed()

    composeRule.onNodeWithTag("live_dock_sheet_backdrop").performTouchInput {
      click(Offset(centerX, 80f))
    }
    composeRule.mainClock.advanceTimeBy(250)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("live_settings_button").performClick()
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tool_share").performClick()
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("share_sheet").assertIsDisplayed()

    composeRule.onNodeWithTag("live_dock_sheet_backdrop").performTouchInput {
      click(Offset(centerX, 80f))
    }
    composeRule.mainClock.advanceTimeBy(250)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("live_settings_button").performClick()
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("tool_filter").performClick()
    composeRule.mainClock.advanceTimeBy(300)
    composeRule.waitForIdle()
    assertTrue(isBeautyEnabled)
    composeRule.onNodeWithTag("filter_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("filter_mode_switch").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    assertEquals(false, isBeautyEnabled)
  }
}
