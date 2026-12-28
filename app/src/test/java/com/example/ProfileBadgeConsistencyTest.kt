package com.example

import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.erlive.app.R
import com.example.ui.components.AllCountriesList
import com.example.ui.components.ProfileBadgeAssets
import com.example.ui.components.ProfileCountryButton
import com.example.ui.components.ProfileGenderButton
import com.example.ui.components.ProfileLevelBadge
import com.example.ui.storage.LevelSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProfileBadgeConsistencyTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun test14_genderAndAll49CountryButtonsResolveExactDrawables() {
    assertEquals(R.drawable.btn_gender_male, ProfileBadgeAssets.getGenderDrawableRes("Male"))
    assertEquals(R.drawable.btn_gender_male, ProfileBadgeAssets.getGenderDrawableRes("♂"))
    assertEquals(R.drawable.btn_gender_female, ProfileBadgeAssets.getGenderDrawableRes("Female"))
    assertEquals(R.drawable.btn_gender_female, ProfileBadgeAssets.getGenderDrawableRes("♀"))

    val supported49Countries = listOf(
      "Afghanistan", "Armenia", "Azerbaijan", "Bahrain", "Bangladesh", "Bhutan",
      "Brunei", "Cambodia", "China", "Cyprus", "East Timor", "Georgia",
      "India", "Indonesia", "Iran", "Iraq", "Israel", "Japan",
      "Jordan", "Kazakhstan", "Kuwait", "Kyrgyzstan", "Laos", "Malaysia",
      "Maldives", "Mongolia", "Myanmar", "Nepal", "North Korea", "Oman",
      "Pakistan", "Palestine", "Philippines", "Qatar", "Russia", "Saudi Arabia",
      "Singapore", "South Korea", "Sri Lanka", "Syria", "Tajikistan", "Thailand",
      "Timor-Leste", "Turkey", "Turkmenistan", "UAE", "Uzbekistan", "Vietnam", "Yemen"
    )
    assertEquals(49, supported49Countries.size)

    for (country in supported49Countries) {
      assertNotNull(
        "Missing exact drawable asset for country '$country'",
        ProfileBadgeAssets.getCountryDrawableRes(country)
      )
      assertNotNull(
        "Missing country picker entry for '$country'",
        AllCountriesList.firstOrNull {
          it.name.equals(country, ignoreCase = true) ||
            (country == "UAE" && it.code.equals("AE", ignoreCase = true))
        }
      )
    }

    // Aliases and flag fallbacks
    assertEquals(R.drawable.btn_country_uae, ProfileBadgeAssets.getCountryDrawableRes("United Arab Emirates"))
    assertEquals(R.drawable.btn_country_bangladesh, ProfileBadgeAssets.getCountryDrawableRes("", "🇧🇩"))
    assertNotNull(LevelSystem.getLevelBadgeDrawableRes(25))
  }

  @Test
  fun test15_unifiedProfileBadgeComposablesRenderConsistentTags() {
    composeRule.setContent {
      Row {
        ProfileLevelBadge(level = 18)
        ProfileGenderButton(gender = "Female")
        ProfileCountryButton(country = "Bangladesh", flagEmoji = "🇧🇩")
      }
    }

    composeRule.onNodeWithTag("profile_level_badge_18").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_gender_button_female").assertIsDisplayed()
    composeRule.onNodeWithTag("profile_country_button_bangladesh").assertIsDisplayed()
  }
}
