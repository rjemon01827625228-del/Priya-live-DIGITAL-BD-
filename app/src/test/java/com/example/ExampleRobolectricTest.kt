package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.erlive.app.MainActivity
import com.erlive.app.R
import com.example.ui.storage.UserProfileStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class ExampleRobolectricTest {

  @get:Rule
  val composeRule = createEmptyComposeRule()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Priya Live", appName)
  }

  @Test
  fun `verify permanent unique user id generation and persistence`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val id1 = UserProfileStorage.getActiveUserId(context)
    assertNotNull(id1)
    assertTrue(
      "User ID should be non-empty numeric PID",
      id1.isNotBlank() && id1.all { it.isDigit() } && !UserProfileStorage.isLegacyDemoId(id1)
    )

    // Verify calling it again returns the exact same permanent ID
    val id2 = UserProfileStorage.getActiveUserId(context)
    assertEquals("Permanent User ID must remain identical across sessions", id1, id2)
  }

  @Test
  fun `verify MainActivity launches successfully`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    UserProfileStorage.setLoggedIn(context, false)
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      composeRule.mainClock.advanceTimeBy(1000L)
      composeRule.waitForIdle()
      scenario.onActivity { activity ->
        assertFalse("MainActivity must not auto-exit", activity.isFinishing || activity.isDestroyed)
      }
      composeRule.onNodeWithText("PRIYA").assertIsDisplayed()
      composeRule.onNodeWithText("Login  →").assertIsDisplayed()
    }
  }

  @Test
  fun `verify logged in MainActivity stays alive across tabs and Store entry`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    UserProfileStorage.setLoggedIn(context, true)

    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      composeRule.waitForIdle()
      scenario.onActivity { activity ->
        assertFalse("MainActivity must not auto-exit on entry", activity.isFinishing || activity.isDestroyed)
      }
      composeRule.onNodeWithTag("neon_bottom_nav_bar").assertIsDisplayed()

      composeRule.onNodeWithTag("nav_tab_party").performClick()
      composeRule.waitForIdle()

      composeRule.onNodeWithTag("nav_tab_discover").performClick()
      composeRule.waitForIdle()

      composeRule.onNodeWithTag("nav_tab_chat").performClick()
      composeRule.waitForIdle()

      composeRule.onNodeWithTag("nav_tab_me").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("profile_mi_screen").assertIsDisplayed()

      composeRule.onNodeWithText("Store").performClick()
      composeRule.waitForIdle()
      composeRule.onNodeWithTag("store_center_screen").assertIsDisplayed()

      scenario.onActivity { activity ->
        assertFalse("MainActivity must stay alive after tab & Store navigation", activity.isFinishing || activity.isDestroyed)
      }
    }
  }
}
