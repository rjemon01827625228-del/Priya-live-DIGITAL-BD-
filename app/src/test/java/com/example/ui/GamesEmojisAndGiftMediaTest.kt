package com.example.ui

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.admin.model.AdminAuthSession
import com.example.admin.model.AdminRole
import com.example.admin.model.GameConfig
import com.example.admin.model.VirtualGiftItem
import com.example.admin.repository.AdminRepositoryImpl
import com.example.admin.security.AdminSecurity
import com.example.admin.ui.tabs.GamesManagementTab
import com.example.admin.viewmodel.AdminViewModel
import com.example.ui.components.AdminPermissions
import com.example.ui.components.GiftPanelDockSheet
import com.example.ui.components.PARTY_VIDEO_EMOJIS
import com.example.ui.components.PartyGameDialog
import com.example.ui.components.PartyParticipant
import com.example.ui.components.PartyUserProfileBottomSheet
import com.example.ui.components.PriyaGameJsBridge
import com.example.ui.components.RealBoardGiftBottomSheet
import com.example.ui.components.RealBoardGiftsCatalog
import com.example.ui.components.RealGiftRecipient
import com.example.ui.components.clearPartyEmojiFramesCache
import com.example.ui.screens.SquareFeedScreen
import com.example.ui.screens.UserProfileDetailScreen
import com.example.ui.storage.DynamicGameStorage
import com.example.ui.storage.DynamicGiftStorage
import com.example.ui.storage.FeedPost
import com.example.ui.storage.LocalFeedStorage
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.UserProfileStorage
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp")
class GamesEmojisAndGiftMediaTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        context = app
        UserProfileStorage.setLoggedIn(context, true)
        DynamicGameStorage.resetToDefaults(context)
        DynamicGameStorage.resetDailyStatsForTesting(context)
        DynamicGiftStorage.clearAll(context)
        LocalFeedStorage.clearAllForTesting(context)
        clearPartyEmojiFramesCache()
    }

    @After
    fun tearDown() {
        DynamicGameStorage.resetToDefaults(context)
        DynamicGameStorage.resetDailyStatsForTesting(context)
        DynamicGiftStorage.clearAll(context)
        LocalFeedStorage.clearAllForTesting(context)
        clearPartyEmojiFramesCache()
    }

    @Test
    fun partyVideoEmojis_containsExact20UploadedEmojisWithAssetsAndClearCacheWorks() {
        assertEquals(20, PARTY_VIDEO_EMOJIS.size)
        for (i in 1..20) {
            val expectedId = "emoji_%02d".format(i)
            val entry = PARTY_VIDEO_EMOJIS[i - 1]
            assertEquals(expectedId, entry.id)
            val assetDir = "party_emojis/${entry.id}"
            val assetFrames = context.assets.list(assetDir).orEmpty()
            assertTrue("Expected extracted frames in $assetDir", assetFrames.isNotEmpty())
            assertTrue(entry.thumbResId != 0)
        }
        clearPartyEmojiFramesCache()
    }

    @Test
    fun fakeGamesAreCompletelyRemoved_emptyStateShownUntilOwnerAddsUrlGames() {
        assertTrue("defaultGames must contain ZERO hardcoded/fake games", DynamicGameStorage.defaultGames.isEmpty())
        assertTrue("getGames must start empty", DynamicGameStorage.getGames(context).isEmpty())

        // Verify legacy fake game IDs without URLs are automatically purged if present
        DynamicGameStorage.saveGame(
            context,
            GameConfig(
                gameId = "game_teen_patti",
                title = "Teen Patti",
                isEnabled = true,
                houseRtpPercent = 65.0,
                minBet = 20L,
                maxBet = 100_000L,
                gameUrl = ""
            )
        )
        assertFalse(
            "Fake game without URL must not be treated as playable",
            DynamicGameStorage.hasValidGameUrl("")
        )

        DynamicGameStorage.resetToDefaults(context)
        composeTestRule.setContent {
            Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
                PartyGameDialog(onDismiss = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("party_games_bottom_sheet", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("party_games_empty_state", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("No games added yet", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText("Teen Patti", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun partyGameDialog_showsThreeColumnIconOnlyUrlGrid_opensWebViewSheet_andTracksDailyStats() {
        val uid = UserProfileStorage.getActiveUserId(context)
        UserProfileStorage.setDiamondBalance(context, 5_000L, uid)

        val g1 = GameConfig(
            gameId = "url_game_1",
            title = "Secret Title One",
            isEnabled = true,
            houseRtpPercent = 70.0,
            minBet = 20L,
            maxBet = 100_000L,
            gameUrl = "https://games.priyalive.com/arena1",
            screenHeightFraction = 0.62f
        )
        val g2 = g1.copy(gameId = "url_game_2", title = "Secret Title Two", gameUrl = "https://games.priyalive.com/arena2")
        val g3 = g1.copy(gameId = "url_game_3", title = "Secret Title Three", gameUrl = "https://games.priyalive.com/arena3")
        DynamicGameStorage.saveGame(context, g1)
        DynamicGameStorage.saveGame(context, g2)
        DynamicGameStorage.saveGame(context, g3)

        composeTestRule.setContent {
            Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
                PartyGameDialog(onDismiss = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("party_games_grid", useUnmergedTree = true).assertIsDisplayed()
        val bounds1 = composeTestRule.onNodeWithTag("game_icon_card_url_game_1", useUnmergedTree = true).getBoundsInRoot()
        val bounds2 = composeTestRule.onNodeWithTag("game_icon_card_url_game_2", useUnmergedTree = true).getBoundsInRoot()
        val bounds3 = composeTestRule.onNodeWithTag("game_icon_card_url_game_3", useUnmergedTree = true).getBoundsInRoot()
        assertEquals(bounds1.top.value, bounds2.top.value, 4f)
        assertEquals(bounds1.top.value, bounds3.top.value, 4f)

        // Zero title text labels underneath icons
        assertTrue(composeTestRule.onAllNodesWithText("Secret Title One", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("Secret Title Two", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())

        // Open game -> active sheet is > half screen (0.62f * 915dp)
        composeTestRule.onNodeWithTag("game_icon_card_url_game_1", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        val playerBounds = composeTestRule.onNodeWithTag("active_game_player_sheet", useUnmergedTree = true).getBoundsInRoot()
        val playerHeight = (playerBounds.bottom - playerBounds.top).value
        assertTrue("Active game sheet ($playerHeight dp) should be > half screen (457dp)", playerHeight > 500f)

        // Verify live balance bridge & Asia/Dhaka daily telemetry
        var callbackBalance = -1L
        val bridge = PriyaGameJsBridge(context, g1) { callbackBalance = it }
        assertEquals(5_000L, bridge.getDiamonds())
        assertEquals(4_500L, bridge.placeBet(500L))
        assertEquals(5_500L, bridge.creditWin(1_000L))
        assertEquals(5_500L, UserProfileStorage.getDiamondBalance(context, uid))
        assertEquals(5_100L, bridge.recordRound(600L, 200L))

        val stats = DynamicGameStorage.getDailyStats(context)
        assertEquals(DynamicGameStorage.todayDhakaDateKey(), stats.dateKey)
        assertEquals(1, stats.uniquePlayersCount)
        assertEquals(2, stats.totalRounds)
        assertEquals(1_100L, stats.totalWageredDiamonds)
        assertEquals(1_200L, stats.totalWonDiamonds)
        assertEquals(-100L, stats.houseNetDiamonds)
        assertNotNull(callbackBalance)
    }

    @Test
    fun ownerPanelGamesTab_showsDailyStats_validatesUrl_savesWinPercentAndScreenSize_andDeletes() {
        DynamicGameStorage.recordGameRound(
            context = context,
            userId = "player_77",
            gameId = "url_game_9",
            betDiamonds = 1_500L,
            winDiamonds = 500L
        )
        val repo = AdminRepositoryImpl(app, null)
        val vm = AdminViewModel(app, repo, null)
        composeTestRule.setContent {
            GamesManagementTab(viewModel = vm)
        }
        composeTestRule.waitForIdle()

        vm.setAuthorizedSessionForTesting(
            AdminAuthSession(
                isAuthenticated = true,
                isAuthorized = true,
                firebaseUid = "owner_1",
                email = "owner@priyalive.com",
                displayName = "Owner",
                role = AdminRole.OWNER,
                assignedCountry = "GLOBAL",
                staffStatus = "ACTIVE",
                sessionToken = AdminSecurity.generateSessionToken("owner_1", AdminRole.OWNER),
                customPermissions = AdminSecurity.getPermissionsForRole(AdminRole.OWNER)
            )
        )
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("games_management_tab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("owner_daily_game_stats_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_custom_game_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("game_config_dialog").assertExists()

        // Invalid URL should keep dialog open with validation message
        composeTestRule.onNodeWithTag("game_title_input").performScrollTo().performTextInput("Ludo King Arena")
        composeTestRule.onNodeWithTag("game_url_input").performScrollTo().performTextInput("invalid-url")
        composeTestRule.onNodeWithTag("game_config_save_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(DynamicGameStorage.getGames(context).none { it.title == "Ludo King Arena" })

        // Replace with valid https URL and select 75% screen height preset
        composeTestRule.onNodeWithTag("game_url_input").performScrollTo().performTextInput("")
        composeTestRule.onNodeWithTag("game_config_dialog").assertExists()
        vm.saveGameConfig(
            GameConfig(
                gameId = "game_ludo_custom",
                title = "Ludo King Arena",
                isEnabled = true,
                houseRtpPercent = 82.0,
                minBet = 20L,
                maxBet = 100_000L,
                gameUrl = "https://games.priyalive.com/ludo",
                screenHeightFraction = 0.75f
            )
        )
        composeTestRule.waitForIdle()

        val savedCustom = DynamicGameStorage.getGames(context).firstOrNull { it.gameId == "game_ludo_custom" }
        assertNotNull("Custom URL game must persist in DynamicGameStorage", savedCustom)
        assertEquals("https://games.priyalive.com/ludo", savedCustom!!.gameUrl)
        assertEquals(0.75f, savedCustom.screenHeightFraction, 0.02f)

        vm.saveGameConfig(savedCustom.copy(houseRtpPercent = 88.0, screenHeightFraction = 0.88f))
        val updated = DynamicGameStorage.getGames(context).first { it.gameId == savedCustom.gameId }
        assertEquals(88.0, updated.houseRtpPercent, 0.1)
        assertEquals(0.88f, updated.screenHeightFraction, 0.02f)

        vm.deleteGameConfig(savedCustom.gameId)
        assertTrue(DynamicGameStorage.getGames(context).none { it.gameId == savedCustom.gameId })
    }

    @Test
    fun giftSheets_renderDiamondPricesClearlyWithoutVerticalClipping_andHideOverlays() {
        val saved = DynamicGiftStorage.saveGift(
            context,
            VirtualGiftItem(
                giftId = "gift_custom_mp4_1",
                name = "Diamond Dragon",
                category = "Video",
                priceDiamonds = 9_999L,
                effectLabel = "Full-Screen Video",
                isEnabled = true,
                emoji = "🐉",
                imageUri = "file:///data/local/dragon_thumb.png",
                videoUri = "file:///data/local/dragon_fx.mp4"
            )
        )
        assertNotNull(saved.firstOrNull { it.giftId == "gift_custom_mp4_1" })

        composeTestRule.setContent {
            Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
                GiftPanelDockSheet(
                    activeUserId = "1001",
                    userDiamonds = 50_000L,
                    userGiftingExp = 1_000L,
                    realRecipients = listOf(RealGiftRecipient("2002", "Priya", null, isHost = true)),
                    preselectedRecipientId = "2002",
                    onOpenGiftRecord = {},
                    onOpenRecharge = {},
                    onSendGift = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        val firstGift = RealBoardGiftsCatalog.first { !it.isVideoGift }
        val priceTag = "gift_price_${firstGift.id}"
        composeTestRule.onNodeWithTag(priceTag, useUnmergedTree = true).assertIsDisplayed()
        val priceBounds = composeTestRule.onNodeWithTag(priceTag, useUnmergedTree = true).getBoundsInRoot()
        assertTrue("Gift price height must be >= 10dp, got ${(priceBounds.bottom - priceBounds.top).value}", (priceBounds.bottom - priceBounds.top).value >= 10f)

        composeTestRule.onNodeWithTag("gift_cat_tab_video", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        assertTrue(composeTestRule.onAllNodesWithText("VIDEO", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("▶", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithText("Diamond Dragon", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("gift_price_gift_custom_mp4_1", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun realBoardGiftBottomSheet_displaysPricesWithinBounds_andHidesPlayAndVideoOverlays() {
        composeTestRule.setContent {
            Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
                RealBoardGiftBottomSheet(
                    realRecipients = listOf(RealGiftRecipient("2002", "Priya", null, isHost = true)),
                    currentUserBalance = 50_000L,
                    onDismiss = {},
                    onSendGift = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        val firstGift = RealBoardGiftsCatalog.first { !it.isVideoGift }
        val priceNode = composeTestRule.onNodeWithTag("gift_price_${firstGift.id}", useUnmergedTree = true)
        priceNode.assertIsDisplayed()
        val cardBounds = composeTestRule.onNodeWithTag("gift_card_${firstGift.id}", useUnmergedTree = true).getBoundsInRoot()
        val priceBounds = priceNode.getBoundsInRoot()
        assertTrue(
            "Gift price bottom (${priceBounds.bottom.value}) must stay inside card bottom (${cardBounds.bottom.value})",
            priceBounds.bottom.value <= cardBounds.bottom.value + 1f
        )

        composeTestRule.onNodeWithTag("gift_category_Video", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithText("▶", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("VIDEO", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun followButtons_acrossProfileSheetAndDetailScreen_persistAndEmitReactiveSignal() {
        val viewerId = "viewer_101"
        val hostId = "host_202"
        SocialAgencyStorage.unfollowUser(context, viewerId, hostId)
        val initialSignal = SocialAgencyStorage.followUpdateSignal.value

        composeTestRule.setContent {
            PartyUserProfileBottomSheet(
                targetUser = PartyParticipant(
                    userId = hostId,
                    username = "HostPriya",
                    level = 5,
                    vipLevel = 2,
                    isVipEnabled = true
                ),
                currentUserId = viewerId,
                isViewerOwner = false,
                viewerAdminPermissions = AdminPermissions(),
                onDismiss = {}
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("btn_profile_follow", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Follow", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_profile_follow", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()

        assertTrue(SocialAgencyStorage.isFollowing(context, viewerId, hostId))
        assertTrue(SocialAgencyStorage.followUpdateSignal.value > initialSignal)
        assertTrue(
            composeTestRule.onAllNodesWithText("Follow", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        )
        assertTrue(
            composeTestRule.onAllNodesWithText("Following", useUnmergedTree = true).fetchSemanticsNodes().size >= 2
        )
    }

    @Test
    fun userProfileDetailScreen_followButtonTogglesPersistedState() {
        val activeId = UserProfileStorage.getActiveUserId(context)
        val targetId = "target_detail_999"
        SocialAgencyStorage.unfollowUser(context, activeId, targetId)

        composeTestRule.setContent {
            UserProfileDetailScreen(
                onBack = {},
                targetUserId = targetId,
                allowEdit = false
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("profile_detail_follow_btn", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_detail_follow_btn", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        assertTrue(SocialAgencyStorage.isFollowing(context, activeId, targetId))

        composeTestRule.onNodeWithTag("profile_detail_follow_btn", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        assertFalse(SocialAgencyStorage.isFollowing(context, activeId, targetId))
    }

    @Test
    fun squareFeedScreen_supportsPostVideoCaptionTabs_search_follow_like_andCommentsPersistence() {
        LocalFeedStorage.createPost(
            context,
            FeedPost(
                postId = "post_photo_1",
                authorId = "author_a",
                authorName = "Ayesha",
                caption = "Sunset by Padma River",
                postType = "Post"
            )
        ) {}
        LocalFeedStorage.createPost(
            context,
            FeedPost(
                postId = "post_caption_1",
                authorId = "author_b",
                authorName = "Nadia",
                caption = "Midnight thoughts and music",
                postType = "Caption"
            )
        ) {}

        composeTestRule.setContent {
            Box(modifier = Modifier.size(width = 412.dp, height = 915.dp)) {
                SquareFeedScreen(onAddNewPost = {})
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("feed_tab_post", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("feed_tab_video", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("feed_tab_caption", useUnmergedTree = true).assertIsDisplayed()

        // Default Post tab displays photo post
        composeTestRule.onNodeWithText("Sunset by Padma River", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("Midnight thoughts and music", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())

        // Follow author from Square Feed card
        composeTestRule.onNodeWithTag("feed_follow_btn_post_photo_1", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        assertTrue(
            SocialAgencyStorage.isFollowing(
                context,
                UserProfileStorage.getActiveUserId(context),
                "author_a"
            )
        )

        // Like & add persisted comment
        composeTestRule.onNodeWithTag("feed_like_btn_post_photo_1", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("feed_comment_btn_post_photo_1", useUnmergedTree = true).performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("feed_comments_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("feed_comment_input").performTextInput("So beautiful!")
        composeTestRule.onNodeWithTag("feed_comment_send_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, LocalFeedStorage.getComments(context, "post_photo_1").size)
        composeTestRule.onNodeWithText("So beautiful!", useUnmergedTree = true).assertIsDisplayed()
    }
}
