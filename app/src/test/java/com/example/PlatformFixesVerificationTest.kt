package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.admin.model.AdminAuthSession
import com.example.admin.model.AdminRole
import com.example.admin.model.GameConfig
import com.example.admin.repository.AdminRepositoryImpl
import com.example.admin.security.AdminSecurity
import com.example.admin.ui.tabs.CatalogEventsTab
import com.example.admin.viewmodel.AdminViewModel
import com.example.agora.AgoraRtcManager
import com.example.ui.components.TopGiftAnnouncementBanner
import com.example.ui.components.TopGiftBannerData
import com.example.ui.components.shouldShowTopGiftBanner
import com.example.ui.screens.EditAgencyDialogContent
import com.example.ui.storage.DynamicGameStorage
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import com.example.ui.storage.VipSystem
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class PlatformFixesVerificationTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    StoreCenterStorage.resetToDefaults(context)
    DynamicGameStorage.resetToDefaults(context)
    VipSystem.restoreReward(context, "frame_svip_1")
    VipSystem.restoreReward(context, "svip_banner_1")
  }

  @Test
  fun sequentialUserIdAllocationStartsAt100AndIncrementsMonotonically() {
    val first = UserProfileStorage.generateNewUniqueId(context).toLong()
    val second = UserProfileStorage.generateNewUniqueId(context).toLong()
    val third = UserProfileStorage.generateNewUniqueId(context).toLong()

    assertTrue("First sequential ID must be >= 100 (was $first)", first >= 100L)
    assertEquals(first + 1L, second)
    assertEquals(second + 1L, third)
  }

  @Test
  fun fakeShowcaseAndDefaultOfficialRoomsAreRemovedWhileRealUserRoomsWork() {
    assertTrue(UserRoomStorage.PERMANENT_OFFICIAL_ROOMS.isEmpty())
    assertTrue(com.example.ui.storage.LiveRoomStorage.getShowcaseDemoRooms().isEmpty())
    val initialRooms = UserRoomStorage.mergeWithOfficialRooms(emptyList())
    assertFalse(initialRooms.any { it.id == UserRoomStorage.OFFICIAL_ROOM_BD_CS_ID })
    assertFalse(initialRooms.any { it.id == UserRoomStorage.OFFICIAL_ROOM_CS_BD_ID })

    UserRoomStorage.saveRoom(
      context = context,
      title = "User Temporary Room",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      creatorUserId = "999",
      creatorUserName = "Tester"
    )
    assertTrue("party_room_999" in UserRoomStorage.allActiveRoomsFlow.value.map { it.id })

    UserRoomStorage.closeRoom(context, "party_room_999", forceOfficialDelete = false)
    assertFalse("party_room_999" in UserRoomStorage.allActiveRoomsFlow.value.map { it.id })
  }

  @Test
  fun topGiftBannerShowsOnlyAt2000DiamondsOrAbove() {
    assertFalse(shouldShowTopGiftBanner(1999L))
    assertTrue(shouldShowTopGiftBanner(2000L))
    assertTrue(shouldShowTopGiftBanner(25000L))

    var bannerState: TopGiftBannerData? = TopGiftBannerData(
      id = 1L,
      senderName = "SenderOne",
      recipientName = "HostOne",
      giftName = "Rose",
      quantity = 1,
      totalDiamonds = 1999L
    )

    composeRule.setContent {
      TopGiftAnnouncementBanner(banner = bannerState)
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("top_gift_announcement_banner").assertDoesNotExist()
  }

  @Test
  fun topGiftBannerRendersAt2000Diamonds() {
    val qualifyingBanner = TopGiftBannerData(
      id = 2L,
      senderName = "RoyalSender",
      recipientName = "StarHost",
      giftName = "Luxury Yacht",
      quantity = 1,
      totalDiamonds = 2000L
    )

    composeRule.setContent {
      TopGiftAnnouncementBanner(banner = qualifyingBanner)
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("top_gift_announcement_banner").assertIsDisplayed()
  }

  @Test
  fun gameConfigUsesTallerDefaultHeightAndZeroFakeGames() {
    val defaultConfig = GameConfig(
      gameId = "g_real_1",
      title = "Real Ludo",
      isEnabled = true,
      houseRtpPercent = 90.0,
      minBet = 100L,
      maxBet = 10_000L,
      gameUrl = "https://games.example.com/ludo"
    )
    assertEquals(0.78f, defaultConfig.screenHeightFraction, 0.001f)
    assertTrue("No fake default games allowed", DynamicGameStorage.getGames(context).isEmpty())

    val savedTall = DynamicGameStorage.saveGame(
      context,
      defaultConfig.copy(screenHeightFraction = 0.99f)
    )
    assertEquals(1, savedTall.size)
    assertEquals(0.95f, savedTall.first().screenHeightFraction, 0.001f)

    val savedShort = DynamicGameStorage.saveGame(
      context,
      defaultConfig.copy(screenHeightFraction = 0.20f)
    )
    assertEquals(0.45f, savedShort.first().screenHeightFraction, 0.001f)
  }

  @Test
  fun storeCenterStorageAndAdminDeleteRemoveBuiltInAndRemoteDeletedItems() {
    val allBefore = StoreCenterStorage.getAllItems(context)
    val builtIn = allBefore.first { !it.presetStyle.startsWith("SVIP_") }
    val repo = AdminRepositoryImpl(context, null)
    repo.deleteStoreItem(builtIn.id, "owner_test", AdminRole.OWNER)

    val allAfterLocalDelete = StoreCenterStorage.getAllItems(context)
    assertFalse(allAfterLocalDelete.any { it.id == builtIn.id })

    val secondItem = allAfterLocalDelete.first { !it.presetStyle.startsWith("SVIP_") }
    StoreCenterStorage.replaceDeletedIdsFromRemote(context, listOf(builtIn.id, secondItem.id))
    val allAfterRemoteSync = StoreCenterStorage.getAllItems(context)
    assertFalse(allAfterRemoteSync.any { it.id == secondItem.id })
  }

  @Test
  fun svipBuiltinToggleDeleteAndOwnerPanelUiWorkCorrectly() {
    val rewardsBefore = VipSystem.getRewardsForTier(context, 1)
    assertTrue(rewardsBefore.any { it.id == "frame_svip_1" })

    VipSystem.setRewardEnabled(context, "frame_svip_1", false)
    assertFalse(VipSystem.getRewardsForTier(context, 1).any { it.id == "frame_svip_1" })
    assertTrue(VipSystem.getAllRewardsForTierAdmin(context, 1).any { it.id == "frame_svip_1" && !it.isEnabled })

    VipSystem.applyRemoteSvipConfigs(
      context,
      mapOf(
        "frame_svip_1" to mapOf("rewardId" to "frame_svip_1", "isEnabled" to true, "isDeleted" to false),
        "svip_banner_1" to mapOf("rewardId" to "svip_banner_1", "isEnabled" to false, "isDeleted" to true)
      )
    )
    assertTrue(VipSystem.getRewardsForTier(context, 1).any { it.id == "frame_svip_1" })
    assertFalse(VipSystem.getAllRewardsForTierAdmin(context, 1).any { it.id == "svip_banner_1" })

    val repo = AdminRepositoryImpl(context, null)
    val vm = AdminViewModel(context.applicationContext as android.app.Application, repo, null)
    vm.setAuthorizedSessionForTesting(
      AdminAuthSession(
        isAuthenticated = true,
        isAuthorized = true,
        firebaseUid = "owner_svip_test",
        email = "owner@priyalive.app",
        displayName = "Owner",
        role = AdminRole.OWNER,
        assignedCountry = "GLOBAL",
        staffStatus = "ACTIVE",
        sessionToken = AdminSecurity.generateSessionToken("owner_svip_test", AdminRole.OWNER)
      )
    )

    composeRule.setContent {
      CatalogEventsTab(viewModel = vm, initialSubTab = 1)
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("svip_tier_overview_1").assertIsDisplayed()
    composeRule.onNodeWithTag("add_svip_reward_btn").assertIsDisplayed()
    composeRule.onNodeWithTag("svip_builtin_card_frame_svip_1").assertIsDisplayed()
    composeRule.onNodeWithTag("delete_svip_builtin_frame_svip_1").performClick()
    composeRule.waitForIdle()
    assertFalse(VipSystem.getAllRewardsForTierAdmin(context, 1).any { it.id == "frame_svip_1" })
  }

  @Test
  fun editAgencyDialogLocksCountryFieldAndPreservesOriginalCountryOnSave() {
    var savedCountry = ""
    var savedName = ""
    composeRule.setContent {
      EditAgencyDialogContent(
        currentName = "Dhaka Queens",
        currentCountry = "Bangladesh",
        currentLogoUri = null,
        onDismiss = {},
        onSave = { name, country, _ ->
          savedName = name
          savedCountry = country
        }
      )
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("edit_agency_country_locked_input").assertIsDisplayed().assertIsNotEnabled()
    composeRule.onNodeWithTag("save_agency_edit_button").performClick()
    composeRule.waitForIdle()

    assertEquals("Dhaka Queens", savedName)
    assertEquals("Bangladesh", savedCountry)
  }

  @Test
  fun databaseRulesAndAgoraDataMessageContractsAreIntact() {
    val rulesFile = listOf(
      File("database.rules.json"),
      File("../database.rules.json")
    ).firstOrNull { it.exists() } ?: error("database.rules.json not found")
    val json = JSONObject(rulesFile.readText())
    val rules = json.getJSONObject("rules")

    assertTrue(rules.has("deleted_store_ids"))
    assertTrue(rules.has("svip_configs"))
    val liveRoomNode = rules.getJSONObject("live_rooms").getJSONObject("\$roomId")
    assertTrue(liveRoomNode.has("viewerCount"))
    assertTrue(liveRoomNode.has("heartScore"))
    assertTrue(liveRoomNode.has("incoming_call_requester"))
    assertTrue(liveRoomNode.has("gift_events"))

    val partyRoomNode = rules.getJSONObject("party_rooms").getJSONObject("\$roomId")
    assertTrue(partyRoomNode.has("gift_events"))
    assertTrue(partyRoomNode.has("seat_emojis"))
    assertTrue(partyRoomNode.has("kickedUserIds"))
    assertTrue(partyRoomNode.has("isLocked"))
    assertTrue(partyRoomNode.has("occupiedCount"))

    val countersWrite = rules.getJSONObject("counters").getJSONObject("user_serial").getString(".write")
    assertTrue(countersWrite.contains(">= 100"))

    val rtc = AgoraRtcManager.getInstance(context)
    rtc.clearAccount()
    assertFalse(rtc.sendInRoomDataMessage("{\"type\":\"CHAT\"}"))
    assertNotEquals(99L, UserProfileStorage.generateNewUniqueId(context).toLong())
  }
}
