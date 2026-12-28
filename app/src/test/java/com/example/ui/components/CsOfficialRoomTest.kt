package com.example.ui.components

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CsOfficialRoomTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    UserProfileStorage.setLoggedIn(context, true)
  }

  @Test
  fun testUsernameLimit_Max80Characters_EnglishAndFancyDesign() {
    val validName = "꧁༒☬𝓟𝓻𝓲𝔂𝓪☬༒꧂"
    val sanitized = UserProfileStorage.sanitizeAndValidateUsername(validName)
    assertThat(sanitized).isEqualTo(validName)

    val longName = "A".repeat(95)
    val truncated = UserProfileStorage.sanitizeAndValidateUsername(longName)
    assertThat(truncated.codePointCount(0, truncated.length)).isEqualTo(80)
    assertThat(truncated).isEqualTo("A".repeat(80))
  }

  @Test
  fun testUsernameLimit_Max80Characters_BanglaUnicode() {
    val banglaShort = "তাহমিদ হাসান ✨"
    val sanitized = UserProfileStorage.sanitizeAndValidateUsername(banglaShort)
    assertThat(sanitized).isEqualTo(banglaShort)

    val banglaLong = "আমার সোনার বাংলা ".repeat(10)
    val truncatedBangla = UserProfileStorage.sanitizeAndValidateUsername(banglaLong)
    val codePoints = truncatedBangla.codePointCount(0, truncatedBangla.length)
    assertThat(codePoints).isEqualTo(80)
  }

  @Test
  fun testAuthenticBadgeList_IncludesManagerBadge() {
    // Verify authentic badges exist and can be loaded
    val allBadges = UserProfileStorage.availablePlatformBadges
    assertThat(allBadges).isNotEmpty()
    val managerBadge = allBadges.find { it.id == "b_manager" }
    assertThat(managerBadge).isNotNull()
    assertThat(managerBadge!!.title).contains("Manager")
  }

  @Test
  fun testOrdinaryPartyRooms_FunctionNormally() {
    // Verify that ordinary user party rooms continue working without CS Official room dependencies
    val rooms = UserRoomStorage.getAllActiveRooms(context)
    assertThat(rooms).isNotNull()
  }
}
