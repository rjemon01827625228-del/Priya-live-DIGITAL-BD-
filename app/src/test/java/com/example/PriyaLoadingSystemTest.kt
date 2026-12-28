package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.components.PriyaFullScreenLoadingOverlay
import com.example.ui.components.PriyaLoadErrorBanner
import com.example.ui.components.PriyaPaginationFooter
import com.example.ui.loading.PriyaErrorKind
import com.example.ui.loading.PriyaLoadError
import com.example.ui.loading.PriyaLoadingController
import com.example.ui.loading.PriyaLoadingManager
import com.example.ui.loading.PriyaLoadingScreens
import com.example.ui.loading.StartupLoadState
import kotlinx.coroutines.TimeoutCancellationException
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class PriyaLoadingSystemTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Before
  fun setUp() {
    PriyaLoadingManager.Global.resetForTesting()
  }

  @After
  fun tearDown() {
    PriyaLoadingManager.Global.resetForTesting()
  }

  @Test
  fun startupLoadingCompletesAndHandlesErrorRetryTransition() {
    val controller = PriyaLoadingController()
    controller.beginStartup()
    assertTrue(controller.startupState.value is StartupLoadState.Loading)

    controller.failStartup(RuntimeException("network unavailable"))
    val err = controller.startupState.value as StartupLoadState.Error
    assertEquals(PriyaErrorKind.OFFLINE, err.error.kind)

    controller.beginStartup()
    controller.completeStartup()
    assertTrue(controller.startupState.value is StartupLoadState.Ready)
  }

  @Test
  fun firstLoadVsCachedRevisitAndSingleFlightPullToRefresh() {
    val controller = PriyaLoadingController()

    // First load without cached data -> shows initial loader
    assertTrue(controller.beginScreenLoad(PriyaLoadingScreens.HOME_LIVE, hasCachedData = false, isRefresh = false))
    assertTrue(controller.screenState(PriyaLoadingScreens.HOME_LIVE).isInitialLoading)

    controller.completeScreenLoad(PriyaLoadingScreens.HOME_LIVE, hasMore = true)
    assertFalse(controller.screenState(PriyaLoadingScreens.HOME_LIVE).isInitialLoading)
    assertTrue(controller.screenState(PriyaLoadingScreens.HOME_LIVE).hasLoadedOnce)

    // Cached revisit -> silent sync without wiping list
    assertTrue(controller.beginScreenLoad(PriyaLoadingScreens.HOME_LIVE, hasCachedData = true, isRefresh = false))
    assertFalse(controller.screenState(PriyaLoadingScreens.HOME_LIVE).isInitialLoading)
    assertTrue(controller.screenState(PriyaLoadingScreens.HOME_LIVE).isSyncing)

    // Single-flight pull-to-refresh prevents duplicate concurrent trigger
    assertTrue(controller.beginScreenLoad(PriyaLoadingScreens.HOME_LIVE, hasCachedData = true, isRefresh = true))
    assertFalse(controller.beginScreenLoad(PriyaLoadingScreens.HOME_LIVE, hasCachedData = true, isRefresh = true))
    controller.completeScreenLoad(PriyaLoadingScreens.HOME_LIVE, hasMore = false)
    assertFalse(controller.screenState(PriyaLoadingScreens.HOME_LIVE).isRefreshing)
  }

  @Test
  fun actionDoubleSubmitLockAndDuplicateListenerGuardWork() {
    val controller = PriyaLoadingController()
    assertTrue(controller.tryStartAction("join_seat_1"))
    assertFalse(controller.tryStartAction("join_seat_1"))
    controller.finishAction("join_seat_1")
    assertTrue(controller.tryStartAction("join_seat_1"))

    assertTrue(controller.registerListenerKey("rooms_active_sync"))
    assertFalse(controller.registerListenerKey("rooms_active_sync"))
    controller.unregisterListenerKey("rooms_active_sync")
    assertTrue(controller.registerListenerKey("rooms_active_sync"))
  }

  @Test
  fun errorClassificationMapsTimeoutAndOfflineAndPermission() {
    val timeoutErr = PriyaLoadingController.classifyError(RuntimeException("Connection timeout reached"))
    assertEquals(PriyaErrorKind.TIMEOUT, timeoutErr.kind)

    val offlineErr = PriyaLoadingController.classifyError(RuntimeException("Unable to resolve host"))
    assertEquals(PriyaErrorKind.OFFLINE, offlineErr.kind)

    val permErr = PriyaLoadingController.classifyError(RuntimeException("Permission denied"))
    assertEquals(PriyaErrorKind.PERMISSION_DENIED, permErr.kind)
  }

  @Test
  fun activeLiveOrPartySessionBlocksFullScreenOverlayWhileErrorRetryBannerWorks() {
    PriyaLoadingManager.Global.markSessionActive(true)
    assertFalse(PriyaLoadingManager.Global.canShowFullScreenOverlay())

    var retryClicks by mutableIntStateOf(0)
    var showError by mutableStateOf(true)

    composeRule.setContent {
      PriyaFullScreenLoadingOverlay(
        visible = true,
        label = "Loading Priya Live..."
      )
      if (showError) {
        PriyaLoadErrorBanner(
          error = PriyaLoadError(PriyaErrorKind.OFFLINE, "Network unavailable. Showing saved data."),
          onRetry = {
            retryClicks += 1
            showError = false
          }
        )
      }
      PriyaPaginationFooter(
        isLoadingMore = true,
        hasMore = true
      )
    }

    composeRule.waitForIdle()
    // Fullscreen overlay must NOT appear over an active Live or Party Room!
    composeRule.onNodeWithTag("priya_fullscreen_loading_overlay").assertDoesNotExist()
    composeRule.onNodeWithTag("priya_error_banner").assertIsDisplayed()
    composeRule.onNodeWithTag("priya_pagination_footer").assertIsDisplayed()
    composeRule.onNodeWithText("Loading more...").assertIsDisplayed()

    composeRule.onNodeWithTag("priya_retry_button").performClick()
    composeRule.waitForIdle()
    assertEquals(1, retryClicks)
  }
}
