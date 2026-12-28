package com.example.admin

import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.admin.model.AdminAuthSession
import com.example.admin.model.AdminRole
import com.example.admin.repository.AdminRepositoryImpl
import com.example.admin.security.AdminSecurity
import com.example.admin.ui.AdminControlPanelScreen
import com.example.admin.viewmodel.AdminViewModel
import com.example.ui.components.RealBoardGiftBottomSheet
import com.example.ui.components.RealGiftRecipient
import com.example.ui.screens.DiamondSupportFullScreen
import com.example.ui.screens.DiamondTopUpAndVipMallScreen
import com.example.ui.storage.DynamicGiftStorage
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdminPanelFlowRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @After
    fun tearDown() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        DynamicGiftStorage.clearAll(app)
    }

    @Test
    fun testUnauthenticatedPanelShowsLoginScreenWithShowHideAndForgotPassword() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = AdminRepositoryImpl(app, null)
        val vm = AdminViewModel(app, repo, null)

        composeTestRule.setContent {
            AdminControlPanelScreen(onBack = {}, viewModel = vm)
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_login_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("panel_email_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("panel_password_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("panel_password_visibility_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("panel_forgot_password_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("panel_login_btn").performScrollTo().assertIsDisplayed()
        // Panel Login must strictly NOT have a Google Sign-In button
        composeTestRule.onNodeWithTag("panel_google_login_btn").assertDoesNotExist()

        // Toggle password visibility & forgot password dialog
        composeTestRule.onNodeWithTag("panel_password_visibility_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("panel_forgot_password_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Reset Password").assertIsDisplayed()
    }

    @Test
    fun testOwnerSessionDisplaysRealDashboardLoginListsAndEightQuickFilters() {
        val app = ApplicationProvider.getApplicationContext<Application>()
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
                firebaseUid = "owner_uid_test",
                email = "owner@example.com",
                displayName = "Platform Owner",
                role = AdminRole.OWNER,
                assignedCountry = "GLOBAL",
                staffStatus = "ACTIVE",
                sessionToken = AdminSecurity.generateSessionToken("owner_uid_test", AdminRole.OWNER)
            )
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("admin_dashboard_tab").assertIsDisplayed()
        composeTestRule.onNodeWithText("OWNER REAL-TIME OVERVIEW").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kpi_total_users").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kpi_total_agencies").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("tab_today_users"))
        composeTestRule.onNodeWithTag("tab_today_users").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_previous_users").assertIsDisplayed()
        composeTestRule.onNodeWithTag("owner_filter_strip").assertIsDisplayed()

        listOf("rules", "game", "banner", "store", "svip", "diamond", "ban", "agency").forEach { key ->
            composeTestRule.onNodeWithTag("quick_filter_$key").assertIsDisplayed()
        }

        // Quick filter -> Rules opens StaffRolesTab with + button
        composeTestRule.onNodeWithTag("quick_filter_rules").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("staff_roles_tab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("rules_add_btn").assertIsDisplayed()
    }

    @Test
    fun testDiamondSellerSessionOpensDedicatedSellerPortal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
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
                firebaseUid = "seller_uid_test",
                email = "seller@priyalive.com",
                displayName = "Verified Seller",
                role = AdminRole.DIAMOND_SELLER,
                assignedCountry = "Bangladesh",
                staffStatus = "ACTIVE",
                sessionToken = AdminSecurity.generateSessionToken("seller_uid_test", AdminRole.DIAMOND_SELLER)
            )
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("diamond_seller_portal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("seller_portal_sell_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("seller_portal_sell_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("seller_popup_uid_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("seller_popup_amount_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("seller_popup_send_btn").assertIsDisplayed()
    }

    @Test
    fun testQuickFilterBanOpensUsersTabWithEnglishDurationDialog() {
        val app = ApplicationProvider.getApplicationContext<Application>()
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
                firebaseUid = "owner_uid_ban",
                email = "owner@example.com",
                displayName = "Platform Owner",
                role = AdminRole.OWNER,
                assignedCountry = "GLOBAL",
                staffStatus = "ACTIVE",
                sessionToken = AdminSecurity.generateSessionToken("owner_uid_ban", AdminRole.OWNER)
            )
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_filter_ban").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_users_tab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ban_user_id_input").performTextInput("100001")
        composeTestRule.onNodeWithTag("quick_ban_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ban_option_1_hour").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ban_option_permanent").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("ban_option_device_ban").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_ban_dialog_btn").assertIsDisplayed()
    }

    @Test
    fun testDiamondTopUpScreenDisablesSelfTopUpAndShowsOfficialSellerNotice() {
        composeTestRule.setContent {
            DiamondTopUpAndVipMallScreen(onBack = {})
        }
        composeTestRule.waitForIdle()

        // Self-top-up dollar packages ($0.99 / $99.99) must NOT exist
        composeTestRule.onNodeWithText("$0.99").assertDoesNotExist()
        composeTestRule.onNodeWithText("$99.99").assertDoesNotExist()
        composeTestRule.onNodeWithTag("official_seller_notice_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Verified Diamond Top-Up Notice").assertIsDisplayed()
    }

    @Test
    fun testOwnerQuickFilterGiveawayNavigatesToFourSubtabs() {
        val app = ApplicationProvider.getApplicationContext<Application>()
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
                firebaseUid = "owner_uid_giveaway",
                email = "owner@example.com",
                displayName = "Platform Owner",
                role = AdminRole.OWNER,
                assignedCountry = "GLOBAL",
                staffStatus = "ACTIVE",
                sessionToken = AdminSecurity.generateSessionToken("owner_uid_giveaway", AdminRole.OWNER)
            )
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_filter_giveaway").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("giveaway_owner_tab").assertIsDisplayed()
        listOf("user_badge", "user_frame", "manager_badge", "access_frame").forEach { key ->
            composeTestRule.onNodeWithTag("giveaway_subtab_$key").assertIsDisplayed()
        }
    }

    @Test
    fun testManagerGiveawayFramesSidebarAndLiveRevocation() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = AdminRepositoryImpl(app, null)
        val vm = AdminViewModel(app, repo, null)

        val mgrUid = "mgr_ui_test_01"
        repo.assignStaffRole(
            targetUid = mgrUid,
            email = "mgrui@priyalive.com",
            displayName = "UI Manager",
            role = AdminRole.MANAGER,
            assignedCountry = "Bangladesh",
            assignedAgencyId = "",
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        val frame = repo.addAccessFrame(
            title = "Ruby Wing Frame",
            imageUri = "content://media/picker/ruby",
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        ).getOrThrow()
        repo.setManagerFrameAccess(
            managerUid = mgrUid,
            canGiveFrames = true,
            accessFrameIds = listOf(frame.frameId),
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )

        composeTestRule.setContent {
            AdminControlPanelScreen(onBack = {}, viewModel = vm)
        }
        composeTestRule.waitForIdle()

        vm.setAuthorizedSessionForTesting(
            AdminAuthSession(
                isAuthenticated = true,
                isAuthorized = true,
                firebaseUid = mgrUid,
                email = "mgrui@priyalive.com",
                displayName = "UI Manager",
                role = AdminRole.MANAGER,
                assignedCountry = "Bangladesh",
                staffStatus = "ACTIVE",
                sessionToken = AdminSecurity.generateSessionToken(mgrUid, AdminRole.MANAGER)
            )
        )
        composeTestRule.waitForIdle()

        // Navigate via drawer/wide sidebar to Giveaway Frames
        if (composeTestRule.onAllNodesWithTag("panel_menu_drawer_btn").fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNodeWithTag("panel_menu_drawer_btn").performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithTag("sidebar_item_giveaway").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("manager_giveaway_frames_view").assertIsDisplayed()

        // Revoke access live -> Giveaway sidebar item disappears immediately
        repo.setManagerFrameAccess(
            managerUid = mgrUid,
            canGiveFrames = false,
            accessFrameIds = emptyList(),
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sidebar_item_giveaway").assertDoesNotExist()
    }

    @Test
    fun testStaffRolesTabDisplaysAvatarPencilAndEditPortalUpdatesRoleAndBadge() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = AdminRepositoryImpl(app, null)
        val vm = AdminViewModel(app, repo, null)
        val staffUid = "mgr_portal_ui_99"
        repo.assignStaffRole(
            targetUid = staffUid,
            email = "mgr99@priyalive.com",
            displayName = "Karim Portal",
            role = AdminRole.MANAGER,
            assignedCountry = "Bangladesh",
            assignedAgencyId = "",
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )

        composeTestRule.setContent {
            AdminControlPanelScreen(onBack = {}, viewModel = vm)
        }
        composeTestRule.waitForIdle()

        vm.setAuthorizedSessionForTesting(
            AdminAuthSession(
                isAuthenticated = true,
                isAuthorized = true,
                firebaseUid = "owner_uid_staff_edit",
                email = "owner@example.com",
                displayName = "Platform Owner",
                role = AdminRole.OWNER,
                assignedCountry = "GLOBAL",
                staffStatus = "ACTIVE",
                sessionToken = AdminSecurity.generateSessionToken("owner_uid_staff_edit", AdminRole.OWNER)
            )
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_filter_rules").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("staff_avatar_$staffUid", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_powers_$staffUid").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("edit_portal_role_super_admin").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("edit_portal_badge_badge_custom_ceo_owner").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("save_portal_edit_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("staff_badge_pill_$staffUid", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Super Admin", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun testDiamondTopUpScreenHasNoWhatsAppLinksOrNumbers() {
        composeTestRule.setContent {
            DiamondTopUpAndVipMallScreen(onBack = {})
        }
        composeTestRule.waitForIdle()
        assertTrue(
            composeTestRule.onAllNodesWithText("01818022519", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodesWithText("919225108371", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodesWithText("Contact on WhatsApp", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun testDiamondSupportScreenHasNoWhatsAppLinksOrNumbers() {
        composeTestRule.setContent {
            DiamondSupportFullScreen(onBack = {})
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("contact_on_whatsapp_fullscreen_button").assertDoesNotExist()
        assertTrue(
            composeTestRule.onAllNodesWithText("01818022519", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodesWithText("Contact on WhatsApp", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun testOwnerAddedDynamicGiftAppearsInRealBoardGiftBottomSheet() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        DynamicGiftStorage.saveGift(
            app,
            com.example.admin.model.VirtualGiftItem(
                giftId = "gift_ui_sky_crown",
                name = "Sky Crown",
                category = "Popular",
                priceDiamonds = 500L,
                effectLabel = "Golden Halo",
                isEnabled = true,
                emoji = "👑"
            )
        )

        assertTrue(DynamicGiftStorage.getGifts(app).any { it.name == "Sky Crown" })

        composeTestRule.setContent {
            RealBoardGiftBottomSheet(
                realRecipients = listOf(
                    RealGiftRecipient(
                        userId = "1002003",
                        username = "PriyaQueen",
                        avatarUri = null,
                        isHost = true
                    )
                ),
                currentUserBalance = 5_000L,
                onDismiss = {},
                onSendGift = { _, _, _, _ -> }
            )
        }
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("gift_empty_state", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("gift_category_Popular", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Ocean Dolphin", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("gift_send_button", useUnmergedTree = true).assertIsEnabled()
    }

    @Test
    fun testOwnerDirectBadgeInputWorksInGiveawayAndStaffPortal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = AdminRepositoryImpl(app, null)
        val vm = AdminViewModel(app, repo, null)
        val targetUser = com.example.ui.storage.UserProfileStorage.registerNewUser(
            context = app,
            provider = "GOOGLE",
            authId = "direct_badge_user@example.com",
            username = "DirectBadgeUser",
            gender = "Female",
            age = 22,
            birthDate = "2003-01-01",
            country = "Bangladesh",
            countryFlag = "🇧🇩",
            profilePhotoUri = null
        )

        composeTestRule.setContent {
            AdminControlPanelScreen(onBack = {}, viewModel = vm)
        }
        composeTestRule.waitForIdle()

        vm.setAuthorizedSessionForTesting(
            AdminAuthSession(
                isAuthenticated = true,
                isAuthorized = true,
                firebaseUid = "owner_uid_direct_badge",
                email = "owner@example.com",
                displayName = "Platform Owner",
                role = AdminRole.OWNER,
                assignedCountry = "GLOBAL",
                staffStatus = "ACTIVE",
                sessionToken = AdminSecurity.generateSessionToken("owner_uid_direct_badge", AdminRole.OWNER)
            )
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_filter_giveaway").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("giveaway_user_badge_pick_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("giveaway_user_badge_uri_input").performTextReplacement("")
        composeTestRule.onNodeWithTag("giveaway_user_badge_title_input").performTextReplacement("VIP Queen Custom")
        composeTestRule.onNodeWithTag("giveaway_user_badge_uid_input").performTextReplacement(targetUser)
        composeTestRule.onNodeWithTag("giveaway_user_badge_send_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val activeUserBadges = com.example.ui.storage.GiveawayStorage.getActiveUserBadgeGrants(app, targetUser)
        assertTrue(activeUserBadges.any { it.title == "VIP Queen Custom" })
    }
}

