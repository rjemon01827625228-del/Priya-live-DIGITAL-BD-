package com.example.ui.screens

import android.content.Context
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.ui.storage.PurchaseResult
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserProfileStorage
import com.google.common.truth.Truth.assertThat
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MyBagScreenTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    UserProfileStorage.setLoggedIn(context, true)
  }

  @Test
  fun bagHtmlAssetExistsAndExposesMyBagAppBridgeApi() {
    val html = context.assets.open("bag/index.html").bufferedReader().use { it.readText() }
    assertThat(html).isNotEmpty()
    assertThat(html).contains("window.MyBagApp")
    assertThat(html).contains("setBagItems")
    assertThat(html).contains("onEquipItem")
    assertThat(html).contains("onOpenStore")
    assertThat(html).contains("onBack")
  }

  @Test
  fun buildMyBagPayloadJson_groupsOwnedItemsAcrossAllSixCategories() {
    val uid = UserProfileStorage.getActiveUserId(context)
    UserProfileStorage.addDiamonds(context, 200_000L, uid)

    val freeFrame = StoreCenterStorage.storeFrames.first { it.id == "frame_royal_king" }
    val frameRes = StoreCenterStorage.purchaseFromNewStore(
      context = context,
      buyerUserId = uid,
      itemId = freeFrame.id,
      itemName = freeFrame.name,
      category = "frame",
      price = 0L,
      durationLabel = freeFrame.durationText,
      recipientUserId = uid,
      isGift = false,
      imageUrl = freeFrame.imageUrl
    )
    assertThat(frameRes).isInstanceOf(PurchaseResult.Success::class.java)

    val otherPurchases = listOf(
      Triple("bag_car_01", "Cyber Roadster", "cars" to 100L),
      Triple("bag_profile_01", "Aurora Card", "profile" to 100L),
      Triple("bag_theme_01", "Velvet Stage", "theme" to 100L),
      Triple("bag_vip_01", "Royal VIP Pass", "vip" to 100L),
      Triple("bag_lucky_01", "777777", "luckyid" to 100L)
    )
    otherPurchases.forEach { (id, name, catAndPrice) ->
      val result = StoreCenterStorage.purchaseFromNewStore(
        context = context,
        buyerUserId = uid,
        itemId = id,
        itemName = name,
        category = catAndPrice.first,
        price = catAndPrice.second,
        durationLabel = "7 DAY",
        recipientUserId = uid,
        isGift = false
      )
      assertThat(result).isInstanceOf(PurchaseResult.Success::class.java)
    }

    val payload = buildMyBagPayloadJson(context, uid)
    assertThat(payload.keys).containsExactly("cars", "profile", "frame", "theme", "vip", "luckyid")

    val frameArr = JSONArray(payload["frame"])
    val frameIds = (0 until frameArr.length()).map { frameArr.getJSONObject(it).getString("id") }
    assertThat(frameIds).contains("frame_royal_king")

    val carArr = JSONArray(payload["cars"])
    assertThat((0 until carArr.length()).map { carArr.getJSONObject(it).getString("id") }).contains("bag_car_01")

    val profileArr = JSONArray(payload["profile"])
    assertThat((0 until profileArr.length()).map { profileArr.getJSONObject(it).getString("id") }).contains("bag_profile_01")

    val themeArr = JSONArray(payload["theme"])
    assertThat((0 until themeArr.length()).map { themeArr.getJSONObject(it).getString("id") }).contains("bag_theme_01")

    val vipArr = JSONArray(payload["vip"])
    assertThat((0 until vipArr.length()).map { vipArr.getJSONObject(it).getString("id") }).contains("bag_vip_01")

    val luckyArr = JSONArray(payload["luckyid"])
    assertThat((0 until luckyArr.length()).map { luckyArr.getJSONObject(it).getString("id") }).contains("bag_lucky_01")
  }

  @Test
  fun priyaBagBridge_handlesEquipUnequipAndNavigationCallbacks() {
    val uid = UserProfileStorage.getActiveUserId(context)
    val frame = StoreCenterStorage.storeFrames.first { it.id == "frame_cs_bunny_rose" }
    StoreCenterStorage.purchaseFromNewStore(
      context = context,
      buyerUserId = uid,
      itemId = frame.id,
      itemName = frame.name,
      category = "FRAME",
      price = 0L,
      durationLabel = frame.durationText,
      recipientUserId = uid,
      isGift = false,
      imageUrl = frame.imageUrl
    )
    StoreCenterStorage.unequipItem(context, "FRAME", uid)

    var backCount = 0
    var openedStoreCategory: String? = null
    var inventoryChangedCount = 0
    val signalBefore = UserProfileStorage.profileUpdateSignal.value

    val bridge = PriyaBagBridge(
      context = context,
      activeUserId = uid,
      onNavigateBack = { backCount++ },
      onNavigateToStore = { cat -> openedStoreCategory = cat },
      onInventoryChanged = { inventoryChangedCount++ }
    )

    val equipPayload = JSONObject().apply {
      put("category", "frame")
      put("itemId", frame.id)
      put("equipped", true)
    }.toString()
    bridge.onEquipItem(equipPayload)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertThat(StoreCenterStorage.getEquippedItemId(context, "FRAME", uid)).isEqualTo(frame.id)
    assertThat(UserProfileStorage.profileUpdateSignal.value).isGreaterThan(signalBefore)
    assertThat(inventoryChangedCount).isEqualTo(1)

    // Unequip with itemId omitted / null but nested item.id present
    val unequipPayload = JSONObject().apply {
      put("category", "frame")
      put("itemId", JSONObject.NULL)
      put("equipped", false)
      put("item", JSONObject().apply { put("id", frame.id) })
    }.toString()
    bridge.onEquipItem(unequipPayload)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertThat(StoreCenterStorage.getEquippedItemId(context, "FRAME", uid)).isNull()
    assertThat(inventoryChangedCount).isEqualTo(2)

    bridge.onOpenStore("frame")
    bridge.onBack()
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertThat(openedStoreCategory).isEqualTo("frame")
    assertThat(backCount).isEqualTo(1)
  }

  @Test
  fun profileScreen_replacesCommissionWithMyBagAndOpensMyBagScreen() {
    composeRule.setContent {
      Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
        ProfileMiScreen(
          onSettingsItemClick = {},
          onCoinsClick = {}
        )
      }
    }
    composeRule.waitForIdle()

    assertThat(composeRule.onAllNodesWithText("Commission", useUnmergedTree = true).fetchSemanticsNodes()).isEmpty()
    composeRule.onNodeWithTag("profile_my_bag_button")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("my_bag_screen").assertIsDisplayed()
  }
}
