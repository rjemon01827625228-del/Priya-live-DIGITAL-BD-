package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.admin.model.AdminRole
import com.example.admin.model.SellerCurrency
import com.example.admin.model.WalletTransactionTypes
import com.example.admin.repository.AdminRepositoryImpl
import com.example.admin.security.AdminSecurity
import com.example.agora.AgoraRtcManager
import com.example.integration.PriyaIntegrationConfig
import com.example.ui.storage.UserProfileStorage
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityHardeningAndRulesTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    PriyaIntegrationConfig.disconnectAllAccountBindings(context)
  }

  @Test
  fun priyaIntegrationConfig_rejectsInvalidAgoraAppIdAndNonHttpsEndpoints() {
    assertFalse(PriyaIntegrationConfig.isValidAgoraAppId("24"))
    assertFalse(PriyaIntegrationConfig.isValidAgoraAppId("YOUR_AGORA_APP_ID"))
    assertFalse(PriyaIntegrationConfig.isValidAgoraAppId("short"))
    assertTrue(PriyaIntegrationConfig.isValidAgoraAppId("9a8b7c6d5e4f3a2b1c0d9e8f7a6b5c4d"))

    assertFalse(PriyaIntegrationConfig.isValidHttpsUrl("24"))
    assertFalse(PriyaIntegrationConfig.isValidHttpsUrl("http://token.example.com/rtc"))
    assertFalse(PriyaIntegrationConfig.isValidHttpsUrl("YOUR_AGORA_TOKEN_ENDPOINT"))
    assertTrue(PriyaIntegrationConfig.isValidHttpsUrl("https://asia-southeast1-priya-live.cloudfunctions.net/generateAgoraToken"))

    // Verify configure methods reject "24" and non-HTTPS values
    PriyaIntegrationConfig.configureAgoraTokenEndpoint(context, "24")
    assertEquals("", PriyaIntegrationConfig.resolveAgoraTokenEndpoint(context))

    PriyaIntegrationConfig.configureAgoraTokenEndpoint(context, "http://insecure.example.com/token")
    assertEquals("", PriyaIntegrationConfig.resolveAgoraTokenEndpoint(context))

    PriyaIntegrationConfig.configureFirebaseRtdbUrl(context, "24")
    val resolvedRtdbAfterInvalid = PriyaIntegrationConfig.resolveFirebaseRtdbUrl(context)
    assertEquals(
      "https://priya-live-6a824-default-rtdb.asia-southeast1.firebasedatabase.app",
      resolvedRtdbAfterInvalid
    )

    // Verify AgoraRtcManager ignores invalid short/numeric appId "24"
    val rtc = AgoraRtcManager.getInstance(context)
    rtc.configureAccount(appId = "24", tempToken = "")
    assertTrue(rtc.resolveConfiguredAppId() != "24")
    assertEquals("Invalid Agora App ID rejected.", rtc.connectionError.value)

    // Verify project-agnostic app identity constants
    assertEquals("Priya Live", PriyaIntegrationConfig.AUTHORITATIVE_FIREBASE_PROJECT_NAME)
    assertEquals("com.priyalive.live", PriyaIntegrationConfig.AUTHORITATIVE_ANDROID_PACKAGE)
  }

  @Test
  fun ownerAndPanelAccess_enforcesNoEmailBackdoor() {
    assertFalse(AdminSecurity.isOwnerGoogleEmail(context, "me.emon016@gmail.com"))
    assertFalse(AdminSecurity.isOwnerGoogleEmail(context, "any@gmail.com"))
    assertFalse(AdminSecurity.isOwnerGoogleEmail(context, null))

    val uid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "me.emon016@gmail.com",
      username = "OwnerAccount",
      gender = "Male",
      age = 25,
      birthDate = "2000-01-01",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )
    assertFalse(UserProfileStorage.canUserAccessPanel(context, uid))
  }

  @Test
  fun walletTransactionTypes_andRepositoryWalletIsolation_strictlyEnforced() {
    assertEquals(
      setOf(
        "OWNER_ALLOCATION",
        "OWNER_ADJUSTMENT",
        "SELLER_DISTRIBUTION",
        "AUTHORIZED_REVERSAL"
      ),
      WalletTransactionTypes.ALLOWED_SET
    )

    val repo = AdminRepositoryImpl.getInstance(context)
    val userUid = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "wallet_tester@example.com",
      username = "WalletTester",
      gender = "Male",
      age = 22,
      birthDate = "2003-01-01",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )

    val sellerRes = repo.registerSeller(
      sellerUid = "seller_diamond_1",
      sellerPid = "9001",
      displayName = "DiamondDealer",
      currency = SellerCurrency.DIAMOND,
      country = "Bangladesh",
      actorUid = "owner_uid",
      actorRole = AdminRole.OWNER
    )
    assertTrue(sellerRes.isSuccess)

    val allocRes = repo.allocateSellerStock(
      sellerUid = "seller_diamond_1",
      currency = SellerCurrency.DIAMOND,
      amount = 5000L,
      requestId = "req_alloc_1",
      reason = "Initial stock",
      actorUid = "owner_uid",
      actorRole = AdminRole.OWNER
    )
    assertTrue(allocRes.isSuccess)
    assertEquals(WalletTransactionTypes.OWNER_ALLOCATION, allocRes.getOrThrow().type)

    val distRes = repo.transferFromSellerToUser(
      sellerUid = "seller_diamond_1",
      targetUserUid = userUid,
      currency = SellerCurrency.DIAMOND,
      amount = 1200L,
      requestId = "req_dist_1",
      reason = "User purchase",
      actorUid = "seller_diamond_1",
      actorRole = AdminRole.DIAMOND_SELLER
    )
    assertTrue(distRes.isSuccess)
    assertEquals(WalletTransactionTypes.SELLER_DISTRIBUTION, distRes.getOrThrow().type)

    // Duplicate requestId must be rejected cleanly (idempotency)
    val dupRes = repo.transferFromSellerToUser(
      sellerUid = "seller_diamond_1",
      targetUserUid = userUid,
      currency = SellerCurrency.DIAMOND,
      amount = 1200L,
      requestId = "req_dist_1",
      reason = "Duplicate purchase",
      actorUid = "seller_diamond_1",
      actorRole = AdminRole.DIAMOND_SELLER
    )
    assertTrue(dupRes.isFailure)

    // Cross-currency attack blocked (Diamond seller attempting Coin distribution)
    val crossRes = repo.transferFromSellerToUser(
      sellerUid = "seller_diamond_1",
      targetUserUid = userUid,
      currency = SellerCurrency.COIN,
      amount = 100L,
      requestId = "req_cross_1",
      reason = "Cross currency",
      actorUid = "seller_diamond_1",
      actorRole = AdminRole.DIAMOND_SELLER
    )
    assertTrue(crossRes.isFailure)

    // Owner adjustment must fail if user role < SUPER_ADMIN or negative resulting balance
    assertFalse(
      repo.adjustUserBalances(
        uid = userUid,
        coinDelta = 100L,
        diamondDelta = 0L,
        reason = "Unauthorized test",
        adminUid = "mod_1",
        adminRole = AdminRole.ADMIN
      )
    )
    assertFalse(
      repo.adjustUserBalances(
        uid = userUid,
        coinDelta = 0L,
        diamondDelta = -999999L,
        reason = "Negative test",
        adminUid = "owner_uid",
        adminRole = AdminRole.OWNER
      )
    )
    assertTrue(
      repo.adjustUserBalances(
        uid = userUid,
        coinDelta = 250L,
        diamondDelta = 50L,
        reason = "Owner adjustment",
        adminUid = "owner_uid",
        adminRole = AdminRole.OWNER
      )
    )
    assertTrue(
      repo.sellerTransactions.value.all { it.type in WalletTransactionTypes.ALLOWED_SET }
    )
  }

  @Test
  fun databaseRulesJson_isValidZeroTrustWithNoPublicReadOrWrite() {
    val candidatePaths = listOf(
      File("database.rules.json"),
      File("../database.rules.json"),
      File("../../database.rules.json")
    )
    val rulesFile = candidatePaths.firstOrNull { it.exists() }
      ?: error("Could not locate database.rules.json from ${File(".").absolutePath}")

    val raw = rulesFile.readText()
    assertFalse("Zero-trust violated: found '.read': true", raw.contains(Regex("\"\\.read\"\\s*:\\s*true")))
    assertFalse("Zero-trust violated: found '.write': true", raw.contains(Regex("\"\\.write\"\\s*:\\s*true")))

    val json = JSONObject(raw)
    val rules = json.getJSONObject("rules")
    assertFalse(rules.getBoolean(".read"))
    assertFalse(rules.getBoolean(".write"))

    listOf(
      "counters",
      "presence",
      "direct_chats",
      "user_inboxes",
      "uid_map",
      "rtc_uid_map",
      "auth_accounts",
      "agora_sessions",
      "users",
      "live_rooms",
      "party_rooms",
      "official_rooms",
      "cs_official_rooms",
      "store_items",
      "deleted_store_ids",
      "svip_configs",
      "virtual_gifts",
      "badges",
      "banners",
      "events",
      "giveaways",
      "access_frames",
      "gift_transactions",
      "agencies",
      "hosts",
      "agency_invitations",
      "admin_staff",
      "diamond_sellers",
      "coin_sellers",
      "diamond_transactions",
      "coin_transactions",
      "wallet_idempotency",
      "payments",
      "host_salaries",
      "commission_records",
      "salary_policies",
      "commission_configs",
      "support_tickets",
      "audit_logs",
      "admin_notifications",
      "game_configs",
      "game_daily_stats",
      "reports",
      "app_config"
    ).forEach { key ->
      assertTrue("Missing RTDB rule node: $key", rules.has(key))
    }

    val userNode = rules.getJSONObject("users").getJSONObject("\$userId")
    assertTrue(userNode.getJSONObject("profileImageUri").getString(".validate").contains("65536"))
    assertTrue(userNode.getJSONObject("backgroundImageUri").getString(".validate").contains("65536"))
    val adminWrite = rules.getJSONObject("admin_staff").getJSONObject("\$adminUid").getString(".write")
    assertTrue(adminWrite.contains("me.emon016@gmail.com"))
    assertTrue(adminWrite.contains("email_verified === true"))

    val directChatRead = rules.getJSONObject("direct_chats").getJSONObject("\$convKey").getString(".read")
    assertTrue(directChatRead.contains("beginsWith"))
    val inboxRead = rules.getJSONObject("user_inboxes").getJSONObject("\$userId").getString(".read")
    assertTrue(inboxRead.contains("uid_map"))
    val dailyStatsWrite = rules.getJSONObject("game_daily_stats").getJSONObject("\$dateKey").getString(".write")
    assertTrue(dailyStatsWrite.contains("totalWageredDiamonds"))
  }
}
