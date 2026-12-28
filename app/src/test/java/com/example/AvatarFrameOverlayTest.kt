package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.erlive.app.R
import com.example.ui.components.AvatarFrameOverlay
import com.example.ui.components.getFrameDrawableRes
import com.example.ui.components.resolveFrameApertureSpec
import com.example.ui.components.resolveInnerAvatarScale
import com.example.ui.storage.StoreCenterStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class AvatarFrameOverlayTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun allOfficialFrameDrawablesHaveOuterApertureScaleAndSafeShift() {
    val svipFrameIds = (1..10).map { "frame_svip_$it" }
    svipFrameIds.forEach { id ->
      val resId = getFrameDrawableRes(id)
      assertNotNull("Drawable missing for $id", resId)
      val spec = resolveFrameApertureSpec(resId)
      assertTrue(
        "Frame $id containerScale (${spec.containerScale}) must be in compact proportional bounds 1.32f..1.50f",
        spec.containerScale in 1.32f..1.50f
      )
      assertTrue(
        "Frame $id shift (${spec.frameVerticalShiftFraction}) must remain concentric within bounds",
        spec.frameVerticalShiftFraction in -0.10f..0.10f
      )
      assertTrue(
        "Frame $id innerAvatarScale (${spec.innerAvatarScale}) must fit cleanly within inner ring",
        spec.innerAvatarScale in 0.70f..0.95f
      )
    }

    val assetFrames = listOf(
      "frame_royal_king", "frame_couple_rose_wings", "frame_cp_ruby_wings",
      "frame_purple_diya_gold", "frame_solar_flare", "frame_crimson_rose_ring",
      "frame_cs_bunny_rose", "frame_agent_blue", "frame_coin_seller", "frame_super_admin"
    )
    assetFrames.forEach { id ->
      val spec = com.example.ui.components.resolveFrameApertureSpecById(id)
      assertNotNull("Aperture spec missing for asset frame $id", spec)
      assertTrue(spec!!.containerScale in 1.32f..1.50f)
      assertTrue(spec.frameVerticalShiftFraction in -0.10f..0.10f)
      assertTrue(spec.innerAvatarScale in 0.70f..0.95f)
    }

    StoreCenterStorage.storeFrames.forEach { storeFrame ->
      assertTrue("Store frame ${storeFrame.id} price must be >= 5,000", storeFrame.coinPrice >= 5_000L)
      assertTrue("Store frame ${storeFrame.id} diamondPrice must be >= 5,000", storeFrame.diamondPrice >= 5_000L)
      val resId = getFrameDrawableRes(storeFrame.id)
      val innerScale = resolveInnerAvatarScale(storeFrame, resId)
      assertTrue("Store frame ${storeFrame.id} inner scale out of bounds: $innerScale", innerScale in 0.70f..0.95f)
    }
    assertEquals(0.72f, resolveInnerAvatarScale(StoreCenterStorage.storeFrames.first { it.id == "frame_super_admin" }, null), 0.001f)
    assertEquals(1.0f, resolveInnerAvatarScale(null, null), 0.001f)
    assertNull(getFrameDrawableRes(null))
    assertEquals(R.drawable.frame_svip_2, getFrameDrawableRes("FRAME_SVIP_2"))
  }

  @Test
  fun framedAvatarRendersAcrossSizesAndPreservesFrameWhenPhotoChanges() {
    var photoUri by mutableStateOf<String?>("file:///tmp/photo_a.jpg")

    composeRule.setContent {
      Box {
        AvatarFrameOverlay(
          size = 84.dp,
          frameId = "frame_svip_2",
          profileImageUri = photoUri,
          modifier = Modifier.testTag("framed_profile_avatar")
        )
        Box(modifier = Modifier.size(160.dp)) {
          AvatarFrameOverlay(
            size = 112.dp,
            frameId = "frame_royal_king",
            profileImageUri = photoUri,
            modifier = Modifier.testTag("framed_detail_avatar")
          )
        }
        AvatarFrameOverlay(
          size = 56.dp,
          frameId = null,
          profileImageUri = photoUri,
          showDefaultBorder = true,
          modifier = Modifier.testTag("unframed_avatar")
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("framed_profile_avatar").assertIsDisplayed()
    composeRule.onNodeWithTag("framed_detail_avatar").assertIsDisplayed()
    composeRule.onNodeWithTag("unframed_avatar").assertIsDisplayed()

    // Changing profile photo must preserve the active frame overlay without crashing or disappearing
    photoUri = "file:///tmp/photo_b.jpg"
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("framed_profile_avatar").assertIsDisplayed()
    composeRule.onNodeWithTag("framed_detail_avatar").assertIsDisplayed()
  }
}
