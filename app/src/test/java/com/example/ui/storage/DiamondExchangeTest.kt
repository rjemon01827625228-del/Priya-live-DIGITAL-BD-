package com.example.ui.storage

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DiamondExchangeTest {

  private lateinit var context: Context

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
  }

  @Test
  fun testInsufficientBeansExchangeRejected() {
    val testUid = "test_user_insufficient"
    UserProfileStorage.setBeansBalance(context, 50L, testUid)
    UserProfileStorage.setDiamondBalance(context, 70L, testUid)

    // Attempt to exchange 100 Beans for 50 Diamonds + 5 Bonus
    val result = UserProfileStorage.exchangeBeansToDiamonds(
      context = context,
      beansRequired = 100L,
      diamondsEarned = 50L,
      bonusDiamonds = 5L,
      userId = testUid
    )

    assertFalse("Exchange should fail when beans are insufficient", result.isSuccess)
    assertEquals(50L, UserProfileStorage.getBeansBalance(context, testUid))
    assertEquals(70L, UserProfileStorage.getDiamondBalance(context, testUid))
  }

  @Test
  fun testSuccessfulBeansExchangeDeductsBeansAndAddsDiamonds() {
    val testUid = "test_user_success"
    UserProfileStorage.setBeansBalance(context, 500L, testUid)
    UserProfileStorage.setDiamondBalance(context, 100L, testUid)

    // Exchange 200 Beans -> 100 Diamonds + 10 Bonus
    val result = UserProfileStorage.exchangeBeansToDiamonds(
      context = context,
      beansRequired = 200L,
      diamondsEarned = 100L,
      bonusDiamonds = 10L,
      userId = testUid,
      transactionId = "tx_test_unique_1"
    )

    assertTrue("Exchange should succeed", result.isSuccess)
    assertEquals(300L, result.newBeansBalance)
    assertEquals(210L, result.newDiamondBalance) // 100 + (100 + 10)
    assertEquals(300L, UserProfileStorage.getBeansBalance(context, testUid))
    assertEquals(210L, UserProfileStorage.getDiamondBalance(context, testUid))

    // Attempting same transactionId should fail (duplicate prevention)
    val duplicateResult = UserProfileStorage.exchangeBeansToDiamonds(
      context = context,
      beansRequired = 200L,
      diamondsEarned = 100L,
      bonusDiamonds = 10L,
      userId = testUid,
      transactionId = "tx_test_unique_1"
    )
    assertFalse("Duplicate transaction should be rejected", duplicateResult.isSuccess)
    assertEquals(300L, UserProfileStorage.getBeansBalance(context, testUid))
  }
}
