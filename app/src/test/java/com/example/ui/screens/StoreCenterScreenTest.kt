package com.example.ui.screens

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserProfileStorage
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class StoreCenterScreenTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    UserProfileStorage.setLoggedIn(context, true)
    context.getSharedPreferences("store_catalog_clean_v4", Context.MODE_PRIVATE).edit().clear().commit()
  }

  @Test
  fun newStoreAssetExistsAndContainsExactStoreAppApi() {
    val html = context.assets.open("store/index.html").bufferedReader().use { it.readText() }
    assertTrue(html.contains("window.StoreApp"))
    assertTrue(html.contains("setCategoryItems"))
    assertTrue(html.contains("Gift for Friend"))
    assertTrue(html.contains("view-luckyid"))
    assertTrue(html.contains("view-bubble"))
  }

  @Test
  fun storeCenterScreen_rendersCleanlyInCompose() {
    composeRule.setContent {
      StoreCenterScreen(onBack = {})
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("store_center_screen").assertIsDisplayed()
  }

  @Test
  fun tenPricedFramesLoadInFrameTabAndOtherCategoriesStartBlank() {
    assertTrue(
      "Dynamic admin items start empty when no custom items are added",
      StoreCenterStorage.getDynamicAdminStoreItems(context).isEmpty()
    )

    val initialPayloads = buildCategoryPayloadJson(context)
    val initialFrames = JSONArray(initialPayloads.getValue("frame"))
    assertEquals(10, initialFrames.length())
    for (i in 0 until initialFrames.length()) {
      val obj = initialFrames.getJSONObject(i)
      assertTrue("Frame price must be >= 5K", obj.getLong("price") >= 5_000L)
      assertEquals("beans/week", obj.getString("unit"))
      assertTrue(obj.getString("imageUrl").startsWith("file:///android_asset/store/frames/"))
    }
    assertEquals(0, JSONArray(initialPayloads.getValue("cars")).length())
    assertEquals(0, JSONArray(initialPayloads.getValue("profile")).length())
    assertEquals(0, JSONArray(initialPayloads.getValue("theme")).length())
    assertEquals(0, JSONArray(initialPayloads.getValue("luckyid")).length())

    StoreCenterStorage.addCustomAdminItem(
      context = context,
      category = "FRAME",
      name = "Emerald Wing",
      priceDiamonds = 5000L,
      durationDays = 7,
      durationLabel = "7 DAYS",
      sourceImageUri = "https://example.com/frame.png"
    )
    StoreCenterStorage.addCustomAdminItem(
      context = context,
      category = "VEHICLE",
      name = "Neon Coupe",
      priceDiamonds = 12000L,
      durationDays = 7,
      durationLabel = "7 DAYS",
      sourceImageUri = "https://example.com/car.png"
    )

    val payloads = buildCategoryPayloadJson(context)
    val frameArr = JSONArray(payloads.getValue("frame"))
    val carsArr = JSONArray(payloads.getValue("cars"))
    assertEquals(11, frameArr.length())
    assertEquals("Emerald Wing", frameArr.getJSONObject(10).getString("name"))
    assertEquals(1, carsArr.length())
    assertEquals("Neon Coupe", carsArr.getJSONObject(0).getString("name"))
  }

  @Test
  fun priyaStoreBridge_handlesSelfPurchaseFriendGiftInsufficientBalanceAndBack() {
    val buyerUid = "99001122"
    val friendUid = "88776655"
    UserProfileStorage.addDiamonds(context, 10_000L, buyerUid)

    var backCalled = false
    val jsCalls = mutableListOf<String>()
    val bridge = PriyaStoreBridge(
      context = context,
      buyerUserId = buyerUid,
      onNavigateBack = { backCalled = true },
      onEvaluateJs = { jsCalls.add(it) }
    )

    // 1. Self Frame purchase deducts balance and auto-equips
    val selfPayload = JSONObject().apply {
      put(
        "item",
        JSONObject().apply {
          put("id", "frame_gold_1")
          put("name", "Gold Aura Frame")
          put("category", "frame")
          put("imageUrl", "https://example.com/gold.png")
        }
      )
      put("duration", "1 Week")
      put("price", 3000L)
      put("recipientId", buyerUid)
      put("isGift", false)
    }
    bridge.onPurchase(selfPayload.toString())
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertEquals(7_000L, UserProfileStorage.getDiamondBalance(context, buyerUid))
    assertEquals("frame_gold_1", StoreCenterStorage.getEquippedFrame(context, buyerUid)?.id)
    assertTrue(jsCalls.last().contains("Purchased Gold Aura Frame"))

    // 2. Friend Gift purchase deducts buyer balance and grants item to friend without equipping on buyer
    val giftPayload = JSONObject().apply {
      put(
        "item",
        JSONObject().apply {
          put("id", "car_phoenix_1")
          put("name", "Phoenix Ride")
          put("category", "cars")
          put("imageUrl", "https://example.com/phoenix.png")
        }
      )
      put("duration", "1 Months")
      put("price", 4000L)
      put("recipientId", friendUid)
      put("isGift", true)
    }
    bridge.onPurchase(giftPayload.toString())
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertEquals(3_000L, UserProfileStorage.getDiamondBalance(context, buyerUid))
    assertTrue(StoreCenterStorage.hasItem(context, "car_phoenix_1", friendUid))
    assertNull(StoreCenterStorage.getEquippedItemId(context, "VEHICLE", buyerUid))
    assertTrue(jsCalls.last().contains("Sent Phoenix Ride to ID $friendUid"))

    // 3. Insufficient balance purchase fails gracefully without deducting
    val expensiveVipPayload = JSONObject().apply {
      put(
        "item",
        JSONObject().apply {
          put("id", "vvip")
          put("name", "VVIP")
          put("category", "vip")
        }
      )
      put("duration", "1 Months")
      put("price", 1_000_000L)
      put("recipientId", buyerUid)
      put("isGift", false)
    }
    bridge.onPurchase(expensiveVipPayload.toString())
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertEquals(3_000L, UserProfileStorage.getDiamondBalance(context, buyerUid))
    assertTrue(jsCalls.last().contains("Insufficient beans"))

    // 4. Back navigation triggers onBack
    bridge.onBack()
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertTrue(backCalled)
  }
}
