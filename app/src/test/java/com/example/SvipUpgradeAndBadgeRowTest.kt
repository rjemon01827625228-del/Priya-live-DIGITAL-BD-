package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.ui.components.AdminPermissions
import com.example.ui.components.PartyParticipant
import com.example.ui.components.PartyUserProfileBottomSheet
import com.example.ui.components.ProfileCountryButton
import com.example.ui.components.ProfileGenderButton
import com.example.ui.components.ProfileLevelBadge
import com.example.ui.components.ProfileSvipAndTagsRow
import com.example.ui.storage.PlatformBadge
import com.example.ui.storage.StoreCenterStorage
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class SvipUpgradeAndBadgeRowTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun upgradingSvipReplacesAndRemovesLowerSvipFramesFromInventoryAndEquippedSlot() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val uid = "svip_upgrade_test_user"
    context.getSharedPreferences("store_center_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("user_profile_prefs", Context.MODE_PRIVATE).edit().clear().commit()

    // Recharge to reach SVIP 1 (VipSystem threshold = 100,000)
    UserProfileStorage.recordVerifiedRecharge(context, 100_000L, uid)
    assertEquals(1, UserProfileStorage.getVipLevel(context, uid))
    StoreCenterStorage.equipItem(context, "FRAME", "frame_svip_1", uid)
    assertEquals("frame_svip_1", StoreCenterStorage.getEquippedFrame(context, uid)?.id)
    assertTrue(StoreCenterStorage.hasItem(context, "frame_svip_1", uid))

    // Upgrade via verified recharge to SVIP 2+ (total 250,000 >= 200,000)
    UserProfileStorage.recordVerifiedRecharge(context, 150_000L, uid)
    val newVip = UserProfileStorage.getVipLevel(context, uid)
    assertTrue("Expected SVIP >= 2 after recharge, was $newVip", newVip >= 2)

    val expectedFrame = "frame_svip_$newVip"
    assertFalse(
      "Previous lower SVIP frame_svip_1 must be completely removed from storage",
      StoreCenterStorage.hasItem(context, "frame_svip_1", uid)
    )
    assertTrue(
      "Highest unlocked SVIP frame $expectedFrame must be unlocked in storage",
      StoreCenterStorage.hasItem(context, expectedFrame, uid)
    )

    // Attempting to equip superseded SVIP 1 frame must be rejected; equipped slot stays clean
    StoreCenterStorage.equipItem(context, "FRAME", "frame_svip_1", uid)
    val currentEquipped = StoreCenterStorage.getEquippedFrame(context, uid)
    assertNull("Superseded SVIP 1 frame must NOT remain equipped", currentEquipped?.takeIf { it.id == "frame_svip_1" })

    // Equipping the current active tier frame succeeds
    StoreCenterStorage.equipItem(context, "FRAME", expectedFrame, uid)
    assertEquals(expectedFrame, StoreCenterStorage.getEquippedFrame(context, uid)?.id)
  }

  @Test
  fun row1HasOnlyLevelGenderCountryAndRow2HasSvipAndTagsAcrossProfileAndBoardPopup() {
    val badges = listOf(
      PlatformBadge(id = "official_host", title = "Official Host", level = "Verified", glowColorHex = "#FFD700")
    )

    composeRule.setContent {
      Column {
        Row(modifier = Modifier.testTag("profile_row_1")) {
          ProfileLevelBadge(level = 20)
          ProfileGenderButton(gender = "Female")
          ProfileCountryButton(country = "Bangladesh", flagEmoji = "🇧🇩")
        }
        ProfileSvipAndTagsRow(
          vipLevel = 3,
          isVipEnabled = true,
          isVipHidden = false,
          assignedBadges = badges
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_level_badge_20").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_gender_button_female").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_country_button_bangladesh").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_svip_and_badges_row").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_svip_badge_3").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_tag_badge_official_host").assertIsDisplayed()
  }

  @Test
  fun partyUserProfileBottomSheetShowsRow1AndDedicatedRow2Svip() {
    val participant = PartyParticipant(
      userId = "888811",
      username = "QueenPriya",
      frameId = "frame_svip_4",
      level = 15,
      vipLevel = 4,
      isVipEnabled = true,
      isVipHidden = false,
      gender = "Female",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      isHost = false,
      seatNumber = 2
    )

    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      PartyUserProfileBottomSheet(
        targetUser = participant,
        currentUserId = "999999",
        isViewerOwner = false,
        viewerAdminPermissions = AdminPermissions(),
        onDismiss = {}
      )
    }

    composeRule.mainClock.advanceTimeBy(100)
    composeRule.onNodeWithTag("voice_room_user_profile_modal").assertExists()
    composeRule.onNodeWithTag("modal_badges_row", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("profile_svip_and_badges_row", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("profile_svip_badge_4", useUnmergedTree = true).assertIsDisplayed()
  }
}
