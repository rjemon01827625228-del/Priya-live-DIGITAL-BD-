package com.example.admin

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.admin.model.*
import com.example.admin.repository.AdminRepositoryImpl
import com.example.admin.security.AdminSecurity
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdminControlPanelUnitTest {

    @Test
    fun testSha256SaltedHashing() {
        val hash1 = AdminSecurity.hashWithSalt("secret_passcode_123")
        val hash2 = AdminSecurity.hashWithSalt("secret_passcode_123")
        val hashDifferent = AdminSecurity.hashWithSalt("different_passcode")

        assertNotNull(hash1)
        assertEquals(64, hash1.length)
        assertEquals(hash1, hash2)
        assertNotEquals(hash1, hashDifferent)
    }

    @Test
    fun testSessionTokenGenerationAndValidation() {
        val token = AdminSecurity.generateSessionToken("adm_owner_01", AdminRole.OWNER)
        assertTrue(token.startsWith("PLS_"))
        assertTrue("Valid token should pass signature check", AdminSecurity.validateSessionToken(token))
        assertFalse("Tampered token should fail signature check", AdminSecurity.validateSessionToken(token + "_tampered"))
    }

    @Test
    fun testAll17RolesRbacAndAntiPrivilegeEscalation() {
        assertEquals(17, AdminRole.entries.size)

        // OWNER has every permission
        val ownerPermissions = AdminSecurity.getPermissionsForRole(AdminRole.OWNER)
        assertEquals(AdminPermission.entries.size, ownerPermissions.size)
        assertTrue(AdminSecurity.canAssignRole(AdminRole.OWNER, AdminRole.OWNER))
        assertTrue(AdminSecurity.canAssignRole(AdminRole.OWNER, AdminRole.SUPER_ADMIN))

        // SUPER_ADMIN cannot assign OWNER or SUPER_ADMIN
        assertFalse(AdminSecurity.canAssignRole(AdminRole.SUPER_ADMIN, AdminRole.OWNER))
        assertFalse(AdminSecurity.canAssignRole(AdminRole.SUPER_ADMIN, AdminRole.SUPER_ADMIN))
        assertTrue(AdminSecurity.canAssignRole(AdminRole.SUPER_ADMIN, AdminRole.MANAGER))
        assertFalse(AdminSecurity.hasPermission(AdminRole.SUPER_ADMIN, AdminPermission.MANAGE_STAFF))

        // No self-modification by non-Owner staff
        assertFalse(AdminSecurity.canModifyTargetStaff("staff_1", AdminRole.SUPER_ADMIN, "staff_1", AdminRole.MANAGER))

        // Diamond Seller vs Coin Seller strict separation
        assertTrue(AdminSecurity.hasPermission(AdminRole.DIAMOND_SELLER, AdminPermission.VIEW_DIAMOND_SELLERS))
        assertFalse(AdminSecurity.hasPermission(AdminRole.DIAMOND_SELLER, AdminPermission.VIEW_COIN_SELLERS))
        assertTrue(AdminSecurity.hasPermission(AdminRole.COIN_SELLER, AdminPermission.VIEW_COIN_SELLERS))
        assertFalse(AdminSecurity.hasPermission(AdminRole.COIN_SELLER, AdminPermission.VIEW_DIAMOND_SELLERS))

        // Official Room vs CS Official Room strict separation
        assertTrue(AdminSecurity.hasPermission(AdminRole.OFFICIAL_ROOM, AdminPermission.MANAGE_OFFICIAL_ROOMS))
        assertFalse(AdminSecurity.hasPermission(AdminRole.OFFICIAL_ROOM, AdminPermission.MANAGE_CS_OFFICIAL_ROOMS))
        assertTrue(AdminSecurity.hasPermission(AdminRole.CS_OFFICIAL_ROOM, AdminPermission.MANAGE_CS_OFFICIAL_ROOMS))
        assertFalse(AdminSecurity.hasPermission(AdminRole.CS_OFFICIAL_ROOM, AdminPermission.MANAGE_OFFICIAL_ROOMS))

        // Backward compatibility for AdminRole.BD alias
        assertTrue(AdminSecurity.hasPermission(AdminRole.BD, AdminPermission.MODERATE_FEEDS))
        assertTrue(AdminSecurity.hasPermission(AdminRole.BD, AdminPermission.VIEW_DASHBOARD))
        assertFalse(AdminSecurity.hasPermission(AdminRole.BD, AdminPermission.MANAGE_GAMES))
        assertFalse(AdminSecurity.hasPermission(AdminRole.BD, AdminPermission.MANAGE_COINS))

        // Country scoping checks
        assertTrue(AdminSecurity.isWithinCountryScope(AdminRole.OWNER, "GLOBAL", "India"))
        assertTrue(AdminSecurity.isWithinCountryScope(AdminRole.COUNTRY_MANAGER, "Bangladesh", "Bangladesh"))
        assertFalse(AdminSecurity.isWithinCountryScope(AdminRole.COUNTRY_MANAGER, "Bangladesh", "India"))
    }

    @Test
    fun testSeparateDiamondAndCoinSellerLedgersWithDuplicateAndNegativeGuards() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val repo = AdminRepositoryImpl(context, null)

        val regDiamond = repo.registerSeller(
            sellerUid = "ds_1001",
            sellerPid = "1001",
            displayName = "Dhaka Diamond Seller",
            currency = SellerCurrency.DIAMOND,
            country = "Bangladesh",
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(regDiamond.isSuccess)

        val allocOk = repo.allocateSellerStock(
            sellerUid = "ds_1001",
            currency = SellerCurrency.DIAMOND,
            amount = 50_000L,
            requestId = "REQ_DUP_01",
            reason = "Initial diamond batch",
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(allocOk.isSuccess)
        assertEquals(50_000L, repo.diamondSellers.value.first { it.sellerUid == "ds_1001" }.remainingBalance)
        assertTrue(repo.coinSellers.value.none { it.sellerUid == "ds_1001" })

        // Duplicate requestId must fail
        val allocDup = repo.allocateSellerStock(
            sellerUid = "ds_1001",
            currency = SellerCurrency.DIAMOND,
            amount = 50_000L,
            requestId = "REQ_DUP_01",
            reason = "Duplicate",
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(allocDup.isFailure)

        // Overdraft beyond remainingBalance must fail (no negative balance)
        val overTransfer = repo.transferFromSellerToUser(
            sellerUid = "ds_1001",
            targetUserUid = "user_target_1",
            currency = SellerCurrency.DIAMOND,
            amount = 75_000L,
            requestId = "XFER_OVER_01",
            reason = "Excess",
            actorUid = "ds_1001",
            actorRole = AdminRole.DIAMOND_SELLER
        )
        assertTrue(overTransfer.isFailure)

        // Unverified recipient User ID must be rejected
        val unverifiedTransfer = repo.transferFromSellerToUser(
            sellerUid = "ds_1001",
            targetUserUid = "unknown_unverified_user",
            currency = SellerCurrency.DIAMOND,
            amount = 5_000L,
            requestId = "XFER_UNVERIFIED_01",
            reason = "Should reject",
            actorUid = "ds_1001",
            actorRole = AdminRole.DIAMOND_SELLER
        )
        assertTrue(unverifiedTransfer.isFailure)

        // Valid transfer to verified active user deducts seller balance atomically
        val activeUserUid = com.example.ui.storage.UserProfileStorage.getActiveUserId(context)
        val okTransfer = repo.transferFromSellerToUser(
            sellerUid = "ds_1001",
            targetUserUid = activeUserUid,
            currency = SellerCurrency.DIAMOND,
            amount = 10_000L,
            requestId = "XFER_OK_01",
            reason = "User purchase",
            actorUid = "ds_1001",
            actorRole = AdminRole.DIAMOND_SELLER
        )
        assertTrue(okTransfer.isSuccess)
        assertEquals(40_000L, repo.diamondSellers.value.first { it.sellerUid == "ds_1001" }.remainingBalance)
    }

    @Test
    fun testBangladeshSalaryCalculationAndDuplicateCommissionGuard() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val repo = AdminRepositoryImpl(context, null)
        val policy = SalaryPolicyConfig()

        // Qualified Video tiers (15 days, 30 hours)
        assertEquals(900, repo.calculateHostSalaryTaka("VIDEO", 100_000L, 15, 30.0, policy))
        assertEquals(1800, repo.calculateHostSalaryTaka("VIDEO", 200_000L, 15, 30.0, policy))
        assertEquals(2250, repo.calculateHostSalaryTaka("VIDEO", 250_000L, 16, 32.0, policy))
        assertEquals(4500, repo.calculateHostSalaryTaka("VIDEO", 500_000L, 20, 40.0, policy))

        // Audio tier
        assertEquals(810, repo.calculateHostSalaryTaka("AUDIO", 100_000L, 15, 30.0, policy))

        // Insufficient days or hours -> 0
        assertEquals(0, repo.calculateHostSalaryTaka("VIDEO", 500_000L, 14, 40.0, policy))
        assertEquals(0, repo.calculateHostSalaryTaka("VIDEO", 500_000L, 15, 29.5, policy))

        // Commission payout duplicate period protection
        val firstComm = repo.settleCommission(
            periodKey = "2026-11",
            country = "Bangladesh",
            agencyId = "AG-BD-01",
            recipientUid = "rec_bd_1",
            recipientRole = "OFFICIAL_BD",
            baseDiamonds = 100_000L,
            rate = 0.04,
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(firstComm.isSuccess)
        assertEquals(4_000.0, firstComm.getOrNull()?.commissionAmount ?: 0.0, 0.01)

        val dupComm = repo.settleCommission(
            periodKey = "2026-11",
            country = "Bangladesh",
            agencyId = "AG-BD-01",
            recipientUid = "rec_bd_1",
            recipientRole = "OFFICIAL_BD",
            baseDiamonds = 100_000L,
            rate = 0.04,
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(dupComm.isFailure)
    }

    @Test
    fun testZeroFakeMetricsByDefaultAndAuditSignature() {
        val defaults = SystemMetrics()
        assertEquals(0L, defaults.totalUsers)
        assertEquals(0L, defaults.onlineUsers)
        assertEquals(0, defaults.totalAgencies)
        assertEquals(0, defaults.totalHosts)
        assertEquals(0L, defaults.diamondSupply)
        assertEquals(0L, defaults.coinSupply)

        val now = 1776340000000L
        val signature = AdminSecurity.signAuditAction("adm_owner_01", "CONFIG_RTP", "game_teen_patti", now)
        assertNotNull(signature)
        assertEquals(20, signature.length)
    }

    @Test
    fun testRulesRoleOptionsAndCustomGranularPermissions() {
        val roleLabels = AdminSecurity.rulesRoleOptions.map { it.second }
        assertEquals(listOf("Official", "Manager", "Super Admin", "BD", "CS"), roleLabels)
        assertFalse(roleLabels.contains("Admin"))
        assertEquals("Super Admin", AdminSecurity.displayRoleForRules(AdminRole.SUPER_ADMIN))

        val customPerms = setOf(AdminPermission.VIEW_DASHBOARD, AdminPermission.MANAGE_BANNERS)
        assertTrue(
            AdminSecurity.hasEffectivePermission(
                AdminRole.MANAGER,
                customPerms,
                AdminPermission.MANAGE_BANNERS
            )
        )
        assertFalse(
            AdminSecurity.hasEffectivePermission(
                AdminRole.MANAGER,
                customPerms,
                AdminPermission.MANAGE_GAMES
            )
        )
    }

    @Test
    fun testTimedAndDeviceBanAndOwnerSendDiamondsAndStoreItem() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val repo = AdminRepositoryImpl(context, null)
        val activeUid = com.example.ui.storage.UserProfileStorage.getActiveUserId(context)

        val banOk = repo.banUserWithDuration(
            targetUid = activeUid,
            durationLabel = "24 Hours",
            durationMs = 86_400_000L,
            deviceBanId = "DEV-TEST-01",
            reason = "Policy Test",
            adminUid = "owner_uid",
            adminRole = AdminRole.OWNER
        )
        assertTrue(banOk)
        assertTrue(com.example.ui.storage.UserProfileStorage.isUserCurrentlyBanned(context, activeUid))

        val unbanOk = repo.unbanUser(activeUid, "owner_uid", AdminRole.OWNER)
        assertTrue(unbanOk)
        assertFalse(com.example.ui.storage.UserProfileStorage.isUserCurrentlyBanned(context, activeUid))

        val beforeDiamonds = com.example.ui.storage.UserProfileStorage.getDiamondBalance(context)
        val sendRes = repo.ownerSendDiamondsToUser(
            targetUid = activeUid,
            amount = 2500L,
            reason = "Direct sale",
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(sendRes.isSuccess)
        assertEquals(beforeDiamonds + 2500L, com.example.ui.storage.UserProfileStorage.getDiamondBalance(context))

        val createdItem = repo.addStoreItemFromGallery(
            category = "FRAME",
            name = "Royal Frame",
            priceDiamonds = 1200L,
            durationDays = 7,
            durationLabel = "7 Days",
            imageUri = "content://media/picker/1",
            presetStyle = "CUSTOM_FRAME",
            adminUid = "owner_uid",
            adminRole = AdminRole.OWNER
        )
        assertEquals("Royal Frame", createdItem.name)
        val synced = com.example.ui.storage.StoreCenterStorage.getAllItems(context)
        assertTrue(synced.any { it.name == "Royal Frame" && it.durationText == "7 DAYS" })
    }

    @Test
    fun testGiveawayUserBadgeFrameExpiryAndRevocation() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val repo = AdminRepositoryImpl(context, null)
        val targetUid = "giveaway_test_user_1"

        // 1. User Badge Giveaway
        val badgeRes = repo.giveUserBadge(
            targetUserId = targetUid,
            title = "VIP Star",
            imageUri = "content://media/picker/badge_1",
            duration = GiveawayDuration.HOURS_24,
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(badgeRes.isSuccess)
        val badgeGrant = badgeRes.getOrThrow()

        val assigned = com.example.ui.storage.UserProfileStorage.getAssignedBadges(context, targetUid)
        assertTrue(assigned.any { it.title == "VIP Star" && it.iconUrl == badgeGrant.imageUri })

        // Past expiry time filters out expired badge grant
        val expiredCheck = com.example.ui.storage.GiveawayStorage.getActiveUserBadgeGrants(
            context = context,
            userId = targetUid,
            nowMs = badgeGrant.expiresAtMs + 1000L
        )
        assertTrue(expiredCheck.none { it.grantId == badgeGrant.grantId })

        // Revoking removes badge immediately
        assertTrue(repo.revokeGiveawayGrant(badgeGrant.grantId, "owner_uid", AdminRole.OWNER).isSuccess)
        val afterRevokeBadges = com.example.ui.storage.UserProfileStorage.getAssignedBadges(context, targetUid)
        assertTrue(afterRevokeBadges.none { it.title == "VIP Star" })

        // 2. User Frame Giveaway (must NOT pollute public Store catalog)
        val frameRes = repo.giveUserFrame(
            targetUserId = targetUid,
            title = "Golden Halo",
            imageUri = "content://media/picker/frame_1",
            duration = GiveawayDuration.DAYS_7,
            accessFrameId = null,
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(frameRes.isSuccess)
        val frameGrant = frameRes.getOrThrow()

        val equippedFrame = com.example.ui.storage.StoreCenterStorage.getEquippedFrame(context, targetUid)
        assertNotNull(equippedFrame)
        assertEquals("Golden Halo", equippedFrame?.name)

        val publicFrames = com.example.ui.storage.StoreCenterStorage.getActiveItemsByCategory(context, "FRAME")
        assertTrue(publicFrames.none { it.id == "giveaway_${frameGrant.grantId}" })

        // Revoke un-equips frame automatically
        assertTrue(repo.revokeGiveawayGrant(frameGrant.grantId, "owner_uid", AdminRole.OWNER).isSuccess)
        assertNull(com.example.ui.storage.StoreCenterStorage.getEquippedFrame(context, targetUid))
    }

    @Test
    fun testStaffBadgeAndManagerAccessFrameGrantAndMidSessionRevocation() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val repo = AdminRepositoryImpl(context, null)
        val vm = com.example.admin.viewmodel.AdminViewModel(context, repo, null)

        val managerUid = "mgr_access_01"
        val assignStaff = repo.assignStaffRole(
            targetUid = managerUid,
            email = "mgr01@priyalive.com",
            displayName = "Dhaka Manager",
            role = AdminRole.MANAGER,
            assignedCountry = "Bangladesh",
            assignedAgencyId = "",
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(assignStaff.isSuccess)

        // Assign Staff Badge
        val staffBadgeRes = repo.assignStaffBadge(
            staffUid = managerUid,
            badgeTitle = "Top Manager",
            badgeUri = "content://media/picker/mgr_badge",
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(staffBadgeRes.isSuccess)
        assertEquals("Top Manager", staffBadgeRes.getOrThrow().staffBadgeTitle)

        // Upload Access Frame
        val afRes = repo.addAccessFrame(
            title = "Manager Royal Frame",
            imageUri = "content://media/picker/access_frame_1",
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(afRes.isSuccess)
        val accessFrame = afRes.getOrThrow()

        // Grant Manager checkbox access
        val grantRes = repo.setManagerFrameAccess(
            managerUid = managerUid,
            canGiveFrames = true,
            accessFrameIds = listOf(accessFrame.frameId),
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(grantRes.isSuccess)

        // Log Manager into ViewModel
        vm.setAuthorizedSessionForTesting(
            AdminAuthSession(
                isAuthenticated = true,
                isAuthorized = true,
                firebaseUid = managerUid,
                email = "mgr01@priyalive.com",
                displayName = "Dhaka Manager",
                role = AdminRole.MANAGER,
                assignedCountry = "Bangladesh",
                staffStatus = "ACTIVE",
                sessionToken = AdminSecurity.generateSessionToken(managerUid, AdminRole.MANAGER)
            )
        )
        assertTrue(vm.authSession.value.canGiveFrames)
        assertEquals("Top Manager", vm.authSession.value.staffBadgeTitle)

        // Manager sends approved Access Frame to user
        val targetUid = "user_received_from_mgr"
        vm.giveUserFrame(
            targetUserId = targetUid,
            title = accessFrame.title,
            imageUri = accessFrame.imageUri,
            duration = GiveawayDuration.DAYS_7,
            accessFrameId = accessFrame.frameId
        )
        assertNotNull(com.example.ui.storage.StoreCenterStorage.getEquippedFrame(context, targetUid))

        // Owner unchecks / revokes Manager frame access mid-session
        val revokeAccess = repo.setManagerFrameAccess(
            managerUid = managerUid,
            canGiveFrames = false,
            accessFrameIds = emptyList(),
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(revokeAccess.isSuccess)

        // Robolectric main looper drains observeStaffSessionReactivity collector
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        assertFalse(vm.authSession.value.canGiveFrames)
        assertTrue(vm.authSession.value.grantedAccessFrameIds.isEmpty())

        // Subsequent Manager send attempt must be blocked
        val blockedTarget = "user_should_be_blocked"
        vm.giveUserFrame(
            targetUserId = blockedTarget,
            title = accessFrame.title,
            imageUri = accessFrame.imageUri,
            duration = GiveawayDuration.DAYS_7,
            accessFrameId = accessFrame.frameId
        )
        assertNull(com.example.ui.storage.StoreCenterStorage.getEquippedFrame(context, blockedTarget))
    }

    @Test
    fun testOwnerCredentialVerificationAndLoginSession() = kotlinx.coroutines.test.runTest {
        val context = ApplicationProvider.getApplicationContext<Application>()
        com.example.admin.auth.AdminAuthService.signOut(context)
        AdminSecurity.clearConfiguredOwnerAccount(context)
        assertFalse(AdminSecurity.isOwnerConfigured(context))

        val testOwnerEmail = "owner@example.com"
        val testOwnerPass = "OwnerPass#2026"
        assertTrue(AdminSecurity.configureOwnerAccount(context, testOwnerEmail, testOwnerPass, "Test Owner"))
        assertTrue(AdminSecurity.isOwnerConfigured(context))

        assertTrue(AdminSecurity.verifyConfiguredOwnerCredentials(context, testOwnerEmail, testOwnerPass))
        assertTrue(AdminSecurity.verifyConfiguredOwnerCredentials(context, "  OWNER@EXAMPLE.COM ", testOwnerPass))
        assertFalse(AdminSecurity.verifyConfiguredOwnerCredentials(context, testOwnerEmail, "wrong_pass"))
        assertFalse(AdminSecurity.verifyConfiguredOwnerCredentials(context, "other@gmail.com", testOwnerPass))

        val failedSession = com.example.admin.auth.AdminAuthService.loginWithEmailPassword(
            context = context,
            db = null,
            emailInput = testOwnerEmail,
            passwordInput = "wrong_password"
        )
        assertFalse(failedSession.isAuthorized)

        val ownerSession = com.example.admin.auth.AdminAuthService.loginWithEmailPassword(
            context = context,
            db = null,
            emailInput = testOwnerEmail,
            passwordInput = testOwnerPass
        )
        assertTrue(ownerSession.isAuthenticated)
        assertTrue(ownerSession.isAuthorized)
        assertEquals(AdminRole.OWNER, ownerSession.role)
        assertEquals(testOwnerEmail, ownerSession.email)

        val restored = com.example.admin.auth.AdminAuthService.checkExistingSession(context, null)
        assertNotNull(restored)
        assertTrue(restored?.isAuthorized == true)
        assertEquals(AdminRole.OWNER, restored?.role)
    }

    @Test
    fun testAllPresetOwnerBadgesResolveAndAssignToUserAndStaffPortal() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val repo = AdminRepositoryImpl(context, null)
        val badges = com.example.ui.storage.PresetOwnerBadges.allBadges
        assertEquals(16, badges.size)
        badges.forEach { badge ->
            val resName = context.resources.getResourceEntryName(badge.drawableRes)
            assertTrue("Expected badge_custom_* resource for ${badge.id}, got $resName", resName.startsWith("badge_custom_"))
            assertEquals(badge.drawableRes, com.example.ui.storage.PresetOwnerBadges.resolvePresetBadgeRes(badge.uriKey))
        }
        // Replaced matching badges resolve via legacy aliases to the new user-uploaded tags
        assertEquals(
            com.example.ui.storage.PresetOwnerBadges.findByUriOrId("badge_custom_manager")?.drawableRes,
            com.example.ui.storage.PresetOwnerBadges.resolvePresetBadgeRes("res://badge_custom_manager_wings")
        )

        val targetUserId = "preset_badge_user_01"
        val chosen = badges.first()
        val grantRes = repo.giveUserBadge(
            targetUserId = targetUserId,
            title = chosen.title,
            imageUri = chosen.uriKey,
            duration = GiveawayDuration.DAYS_7,
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(grantRes.isSuccess)
        val assigned = com.example.ui.storage.UserProfileStorage.getAssignedBadges(context, targetUserId)
        assertTrue(assigned.any { it.title == chosen.title && it.drawableRes == chosen.drawableRes })

        val staffUid = "portal_edit_staff_01"
        assertTrue(
            repo.assignStaffRole(
                targetUid = staffUid,
                email = "old_mgr@priyalive.com",
                displayName = "Portal Manager",
                role = AdminRole.MANAGER,
                assignedCountry = "Bangladesh",
                assignedAgencyId = "",
                actorUid = "owner_uid",
                actorRole = AdminRole.OWNER
            ).isSuccess
        )

        val staffBadge = badges.first { it.id == "badge_custom_manager" }
        val updatedRes = repo.updateStaffMemberDetails(
            targetUid = staffUid,
            role = AdminRole.SUPER_ADMIN,
            email = "new_sa@priyalive.com",
            assignedCountry = "India",
            customPermissions = setOf(AdminPermission.VIEW_DASHBOARD, AdminPermission.MANAGE_GAMES),
            staffBadgeTitle = staffBadge.title,
            staffBadgeUri = staffBadge.uriKey,
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(updatedRes.isSuccess)
        val updated = updatedRes.getOrThrow()
        assertEquals(AdminRole.SUPER_ADMIN, updated.role)
        assertEquals("new_sa@priyalive.com", updated.email)
        assertEquals("India", updated.assignedCountry)
        assertEquals(staffBadge.uriKey, updated.staffBadgeUri)
        assertEquals(staffBadge.title, updated.staffBadgeTitle)

        // Clearing badge removes staffBadgeUri and staffBadgeTitle
        val clearedRes = repo.updateStaffMemberDetails(
            targetUid = staffUid,
            role = AdminRole.SUPER_ADMIN,
            email = "new_sa@priyalive.com",
            assignedCountry = "India",
            customPermissions = setOf(AdminPermission.VIEW_DASHBOARD),
            staffBadgeTitle = "",
            staffBadgeUri = null,
            actorUid = "owner_uid",
            actorRole = AdminRole.OWNER
        )
        assertTrue(clearedRes.isSuccess)
        assertNull(clearedRes.getOrThrow().staffBadgeUri)
        assertEquals("", clearedRes.getOrThrow().staffBadgeTitle)
    }

    @Test
    fun testStoreItemDeletionAndDynamicGiftPersistenceSync() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val repo = AdminRepositoryImpl(context, null)
        try {
            val created = repo.addStoreItemFromGallery(
                category = "VEHICLE",
                name = "Test Cyber Car",
                priceDiamonds = 5000L,
                durationDays = 30,
                durationLabel = "30 Days",
                imageUri = "content://media/picker/car_1",
                presetStyle = "CUSTOM_VEHICLE",
                adminUid = "owner_uid",
                adminRole = AdminRole.OWNER
            )
            assertTrue(com.example.ui.storage.StoreCenterStorage.getAllItems(context).any { it.id == created.id })

            repo.deleteStoreItem(created.id, "owner_uid", AdminRole.OWNER)
            assertFalse(com.example.ui.storage.StoreCenterStorage.getAllItems(context).any { it.id == created.id })

            val gift = VirtualGiftItem(
                giftId = "gift_unit_test_01",
                name = "Emerald Rose",
                category = "Romantic",
                priceDiamonds = 150L,
                effectLabel = "Sparkle Bloom",
                isEnabled = true,
                emoji = "🌹"
            )
            repo.saveGiftItem(gift, "owner_uid", AdminRole.OWNER)
            assertTrue(com.example.ui.storage.DynamicGiftStorage.getGifts(context).any { it.giftId == "gift_unit_test_01" && it.emoji == "🌹" })

            repo.deleteGiftItem("gift_unit_test_01", "owner_uid", AdminRole.OWNER)
            assertFalse(com.example.ui.storage.DynamicGiftStorage.getGifts(context).any { it.giftId == "gift_unit_test_01" })
        } finally {
            com.example.ui.storage.DynamicGiftStorage.clearAll(context)
        }
    }
}

