package com.example

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.admin.model.AdminAuthSession
import com.example.admin.model.AdminRole
import com.example.admin.repository.AdminRepositoryImpl
import com.example.admin.security.AdminSecurity
import com.example.admin.ui.AdminControlPanelScreen
import com.example.admin.viewmodel.AdminViewModel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.SettingsFullScreen
import com.example.ui.storage.BannerSlot
import com.example.ui.storage.DynamicBannerStorage
import com.example.ui.storage.ManagedBannerEntry
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.StoreItem
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserProfileStorage.TransferTargetType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuthPasswordAndCatalogSyncTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("cyber_user_profile_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        app.getSharedPreferences("priya_store_center_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        app.getSharedPreferences("priya_dynamic_banners_v1", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun testSaltedPasswordStorageAndStrictPidLookup() {
        // Non-existent identifiers must strictly return null
        assertNull(UserProfileStorage.findExistingUserForLogin(app, "unknown_pid_9999"))
        assertNull(UserProfileStorage.findExistingUserForLogin(app, "nobody@example.com"))
        assertFalse(UserProfileStorage.checkAccountPassword(app, "unknown_pid_9999", "secret123"))

        // Register a Google/Phone user with no password initially
        val uid = UserProfileStorage.registerNewUser(
            context = app,
            provider = "GOOGLE",
            authId = "priya.tester@example.com",
            username = "Priya Tester",
            gender = "Female",
            age = 22,
            birthDate = "2002-04-10",
            country = "Bangladesh",
            countryFlag = "🇧🇩",
            profilePhotoUri = null,
            explicitUserId = "778899"
        )
        UserProfileStorage.setActiveUserId(app, uid)

        assertFalse(UserProfileStorage.hasAccountPassword(app, uid))
        assertFalse(UserProfileStorage.checkAccountPassword(app, uid, "secret123"))

        // Validation failures: < 6 chars or mismatch
        val shortRes = UserProfileStorage.updateUserPasswordInSettings(app, "12345", "12345")
        assertTrue(shortRes.isFailure)
        val mismatchRes = UserProfileStorage.updateUserPasswordInSettings(app, "secret123", "secret999")
        assertTrue(mismatchRes.isFailure)
        assertFalse(UserProfileStorage.hasAccountPassword(app, uid))

        // Valid password save from Settings
        val saveRes = UserProfileStorage.updateUserPasswordInSettings(app, "secret123", "secret123")
        assertTrue(saveRes.isSuccess)
        assertTrue(UserProfileStorage.hasAccountPassword(app, uid))

        // Verify salted hash is stored and plaintext password key is absent
        val prefs = app.getSharedPreferences("cyber_user_profile_prefs", Context.MODE_PRIVATE)
        val prefix = "user_${uid}_"
        assertFalse(prefs.getString(prefix + "password_salt", null).isNullOrBlank())
        assertFalse(prefs.getString(prefix + "password_hash", null).isNullOrBlank())
        assertNull(prefs.getString(prefix + "password", null))

        // Lookup strictly resolves by PID, displayUserId, and email
        val profile = UserProfileStorage.getProfileForUser(app, uid)
        assertEquals(uid, UserProfileStorage.findExistingUserForLogin(app, uid))
        assertEquals(uid, UserProfileStorage.findExistingUserForLogin(app, profile.displayUserId))
        assertEquals(uid, UserProfileStorage.findExistingUserForLogin(app, "priya.tester@example.com"))

        // Password verification accepts exact password and rejects wrong password
        assertTrue(UserProfileStorage.checkAccountPassword(app, uid, "secret123"))
        assertFalse(UserProfileStorage.checkAccountPassword(app, uid, "wrongpass"))
    }

    @Test
    fun testSettingsFullScreenAllowsPasswordSetupWithoutAnyShaExposure() {
        val uid = UserProfileStorage.registerNewUser(
            context = app,
            provider = "GOOGLE",
            authId = "settings.user@example.com",
            username = "Settings Tester",
            gender = "Male",
            age = 24,
            birthDate = "2000-01-01",
            country = "Bangladesh",
            countryFlag = "🇧🇩",
            profilePhotoUri = null,
            explicitUserId = "665544"
        )
        UserProfileStorage.setActiveUserId(app, uid)

        composeTestRule.setContent {
            SettingsFullScreen(onBack = {}, onLogout = {})
        }
        composeTestRule.waitForIdle()

        // Ensure no SHA-1 / SHA-256 / Fingerprint diagnostics appear anywhere in Settings
        composeTestRule.onAllNodesWithText("SHA-1", substring = true, ignoreCase = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("SHA-256", substring = true, ignoreCase = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Fingerprint", substring = true, ignoreCase = true).assertCountEquals(0)

        composeTestRule.onNodeWithTag("settings_password_card").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_new_password_input").performTextInput("secret123")
        composeTestRule.onNodeWithTag("settings_confirm_password_input").performTextInput("secret123")
        composeTestRule.onNodeWithTag("settings_save_password_btn").performClick()
        composeTestRule.waitForIdle()

        assertTrue(UserProfileStorage.hasAccountPassword(app, uid))
        assertTrue(UserProfileStorage.checkAccountPassword(app, uid, "secret123"))
    }

    @Test
    fun testAuthScreenShowsGuestAndGoogleWithoutFacebookOrShaDialog() {
        var loginSucceeded = false
        composeTestRule.setContent {
            AuthScreen(onLoginSuccess = { loginSucceeded = true })
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("PID / Phone Number / Email").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_login_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_login_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Guest", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Facebook", substring = true, ignoreCase = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("28444", substring = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Debug SHA-1", substring = true, ignoreCase = true).assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Server Web Client ID", substring = true, ignoreCase = true).assertCountEquals(0)

        composeTestRule.onNodeWithTag("guest_login_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(loginSucceeded)
        val guestUid = UserProfileStorage.getActiveUserId(app)
        assertTrue(UserProfileStorage.isGuestUser(app, guestUid))
    }

    @Test
    fun testOneDayGuestSessionAndTransferWithStrictDuplicateRejection() = runBlocking {
        val existingUid = UserProfileStorage.registerNewUser(
            context = app,
            provider = "GOOGLE",
            authId = "taken.account@gmail.com",
            username = "Existing Owner",
            gender = "Female",
            age = 23,
            birthDate = "2001-03-15",
            country = "Bangladesh",
            countryFlag = "🇧🇩",
            profilePhotoUri = null,
            explicitUserId = "445566"
        )
        assertEquals("taken.account@gmail.com", UserProfileStorage.getLinkedEmail(app, existingUid))

        val guestId = UserProfileStorage.createOrResumeOneDayGuestSession(app)
        assertTrue(UserProfileStorage.isGuestUser(app, guestId))
        assertFalse(UserProfileStorage.isGuestExpired(app, guestId))
        assertEquals(guestId, UserProfileStorage.createOrResumeOneDayGuestSession(app))

        // Guest cannot transfer to Phone or to an already used Gmail
        val guestToPhoneRes = UserProfileStorage.transferAccountIdentifier(app, "+8801711002233", TransferTargetType.PHONE)
        assertTrue(guestToPhoneRes.isFailure)
        val guestToTakenRes = UserProfileStorage.transferAccountIdentifier(app, "taken.account@gmail.com", TransferTargetType.GMAIL)
        assertTrue(guestToTakenRes.isFailure)
        assertTrue(UserProfileStorage.isGuestUser(app, guestId))

        // Guest can transfer to an unused Gmail while preserving exact Guest PID
        val guestToFreshRes = UserProfileStorage.transferAccountIdentifier(app, "fresh.guest@gmail.com", TransferTargetType.GMAIL)
        assertTrue(guestToFreshRes.isSuccess)
        assertFalse(UserProfileStorage.isGuestUser(app, guestId))
        assertEquals("fresh.guest@gmail.com", UserProfileStorage.getLinkedEmail(app, guestId))

        // Transfer from Gmail -> Phone works and updates linkedPhone while keeping PID
        val toPhoneRes = UserProfileStorage.transferAccountIdentifier(app, "+8801711002233", TransferTargetType.PHONE)
        assertTrue(toPhoneRes.isSuccess)
        assertEquals("+8801711002233", UserProfileStorage.getLinkedPhone(app, guestId))

        // Trying to transfer original user onto the now-taken Phone must be blocked
        UserProfileStorage.setActiveUserId(app, existingUid)
        val conflictPhoneRes = UserProfileStorage.transferAccountIdentifier(app, "+8801711002233", TransferTargetType.PHONE)
        assertTrue(conflictPhoneRes.isFailure)

        // Original user transferring to unused Gmail succeeds
        val freshGmailRes = UserProfileStorage.transferAccountIdentifier(app, "new.owner.transfer@gmail.com", TransferTargetType.GMAIL)
        assertTrue(freshGmailRes.isSuccess)
        assertEquals("new.owner.transfer@gmail.com", UserProfileStorage.getLinkedEmail(app, existingUid))
    }

    @Test
    fun testSettingsFullScreenShowsGmailAndPerformsValidatedTransfer() {
        UserProfileStorage.registerNewUser(
            context = app,
            provider = "GOOGLE",
            authId = "taken.other@gmail.com",
            username = "Other Owner",
            gender = "Male",
            age = 25,
            birthDate = "1999-02-02",
            country = "Bangladesh",
            countryFlag = "🇧🇩",
            profilePhotoUri = null,
            explicitUserId = "332211"
        )
        val uid = UserProfileStorage.registerNewUser(
            context = app,
            provider = "GOOGLE",
            authId = "priya.owner@gmail.com",
            username = "Priya Owner",
            gender = "Female",
            age = 22,
            birthDate = "2002-07-07",
            country = "Bangladesh",
            countryFlag = "🇧🇩",
            profilePhotoUri = null,
            explicitUserId = "889900"
        )
        UserProfileStorage.setActiveUserId(app, uid)

        composeTestRule.setContent {
            SettingsFullScreen(onBack = {}, onLogout = {})
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("settings_account_identity_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Signed in with Gmail: priya.owner@gmail.com").assertIsDisplayed()

        composeTestRule.onNodeWithTag("settings_transfer_card").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_transfer_dialog").assertIsDisplayed()

        // Existing Gmail must be rejected inside dialog
        composeTestRule.onNodeWithTag("settings_transfer_target_input").performTextInput("taken.other@gmail.com")
        composeTestRule.onNodeWithTag("settings_transfer_confirm_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000L) {
            composeTestRule.onAllNodesWithTag("settings_transfer_error_text").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("settings_transfer_error_text").assertIsDisplayed()

        // Replace with unused Gmail and transfer cleanly
        composeTestRule.onNodeWithTag("settings_transfer_target_input").performTextReplacement("new.owner@gmail.com")
        composeTestRule.onNodeWithTag("settings_transfer_confirm_btn").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000L) {
            composeTestRule.onAllNodesWithText("Signed in with Gmail: new.owner@gmail.com").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("new.owner@gmail.com", UserProfileStorage.getLinkedEmail(app, uid))
    }

    @Test
    fun testStoreAndBannerRemoteSyncAndOwnerCatalogViews() {
        val remoteItem = StoreItem(
            id = "remote_car_royal",
            category = "VEHICLE",
            name = "Royal Neon Jet",
            durationText = "7 DAY",
            durationDays = 7,
            coinPrice = 25_000L,
            diamondPrice = 25_000L,
            imageUrl = "https://example.com/royal_jet.png",
            presetStyle = "CUSTOM_VEHICLE",
            isActive = true,
            description = "Synced luxury entrance"
        )
        StoreCenterStorage.replaceDynamicItemsFromRemote(app, listOf(remoteItem))
        assertTrue(StoreCenterStorage.itemsFlow.value.any { it.id == "remote_car_royal" })

        val remoteBanner = ManagedBannerEntry(
            id = "banner_eid_special",
            title = "Eid Mega Live",
            slot = BannerSlot.LIVE_PARTY_TOP,
            imageUri = "https://example.com/banner.jpg",
            countryScope = "ALL"
        )
        DynamicBannerStorage.replaceFromRemote(app, listOf(remoteBanner))
        assertNotNull(DynamicBannerStorage.bannersFlow.value.firstOrNull { it.id == "banner_eid_special" })

        val repo = AdminRepositoryImpl(app, null)
        val vm = AdminViewModel(app, repo, null)
        composeTestRule.setContent {
            AdminControlPanelScreen(onBack = {}, viewModel = vm)
        }
        composeTestRule.waitForIdle()

        vm.setAuthorizedSessionForTesting(
            AdminAuthSession(
                isAuthenticated = true,
                isAuthorized = true,
                firebaseUid = "owner_catalog_test",
                email = "owner@example.com",
                displayName = "Owner",
                role = AdminRole.OWNER,
                assignedCountry = "GLOBAL",
                staffStatus = "ACTIVE",
                sessionToken = AdminSecurity.generateSessionToken("owner_catalog_test", AdminRole.OWNER)
            )
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("dashboard_catalog_summary"))
        composeTestRule.onNodeWithTag("dashboard_catalog_summary").assertIsDisplayed()

        composeTestRule.onNodeWithTag("quick_filter_store").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("catalog_events_tab").assertIsDisplayed()

        listOf("vehicle", "profile", "frame", "theme", "bubble", "lucky_id").forEach { cat ->
            composeTestRule.onNodeWithTag("store_cat_$cat").assertIsDisplayed()
        }

        // Open SVIP 1-10 sub-tab and verify tier overview & add button
        composeTestRule.onNodeWithText("SVIP 1–10", substring = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("svip_tier_overview_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_svip_reward_btn").assertIsDisplayed()
    }

    @Test
    fun testRtdbKeySanitizationAndProfileValidationGuards() {
        val illegalKey = com.example.firebase.FirebaseServiceBridge.sanitizeRtdbKey("GOOGLE_me.emon016@gmail.com")
        assertFalse(illegalKey.contains("."))
        assertFalse(illegalKey.contains("#"))
        assertFalse(illegalKey.contains("$"))
        assertFalse(illegalKey.contains("["))
        assertFalse(illegalKey.contains("]"))
        assertEquals("GOOGLE_me_emon016@gmail_com", illegalKey)

        val badPathKey = com.example.firebase.FirebaseServiceBridge.sanitizeRtdbKey("bad.key#1\$[2]/3")
        assertEquals("bad_key_1__2__3", badPathKey)

        assertEquals("Male", com.example.firebase.FirebaseServiceBridge.normalizeRtdbGender("m"))
        assertEquals("Female", com.example.firebase.FirebaseServiceBridge.normalizeRtdbGender("Female"))
        assertEquals("Other", com.example.firebase.FirebaseServiceBridge.normalizeRtdbGender("other"))
        assertEquals("Male", com.example.firebase.FirebaseServiceBridge.normalizeRtdbGender("unknown_value"))

        assertEquals(
            "https://priya-live-6a824-default-rtdb.asia-southeast1.firebasedatabase.app",
            com.example.integration.PriyaIntegrationConfig.resolveFirebaseRtdbUrl(app)
        )
    }

    @Test
    fun testCpCoupleBoxRendersCleanlyWithoutExtraOverlayText() {
        val uid = UserProfileStorage.registerNewUser(
            context = app,
            provider = "GOOGLE",
            authId = "cp.tester@example.com",
            username = "CP Tester",
            gender = "Female",
            age = 22,
            birthDate = "2002-05-10",
            country = "Bangladesh",
            countryFlag = "🇧🇩",
            profilePhotoUri = null,
            explicitUserId = "554433"
        )
        UserProfileStorage.setActiveUserId(app, uid)

        composeTestRule.setContent {
            com.example.ui.screens.UserProfileDetailScreen(
                onBack = {},
                targetUserId = null,
                allowEdit = true
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodes(hasScrollToIndexAction()).onFirst()
            .performScrollToNode(hasTestTag("cp_luxury_banner_card"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cp_luxury_banner_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cp_box_user_avatar", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("cp_box_partner_slot", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithText("CP Lv.1", substring = true, useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onAllNodes(
            hasAnyAncestor(hasTestTag("cp_luxury_banner_card")).and(hasText("Lv.", substring = true)),
            useUnmergedTree = true
        ).assertCountEquals(0)
    }
}
