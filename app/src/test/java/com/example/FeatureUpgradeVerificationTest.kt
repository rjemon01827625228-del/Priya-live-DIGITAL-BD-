package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.admin.auth.AdminAuthService
import com.example.admin.model.AGENCY_COMMISSION_MIN_TARGET
import com.example.admin.model.AdminRole
import com.example.admin.model.AdminStaffMember
import com.example.admin.model.AgencyData
import com.example.admin.model.calculateQualifiedCommission
import com.example.admin.model.normalizePNumber
import com.example.admin.repository.AdminRepositoryImpl
import com.example.ui.storage.LiveRecordStorage
import com.example.ui.storage.UserProfileStorage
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
class FeatureUpgradeVerificationTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    context.getSharedPreferences("er_live_records_storage_v1", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("er_live_profile_storage_v1", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("er_live_social_agency_storage_v1", Context.MODE_PRIVATE).edit().clear().commit()
    context.getSharedPreferences("er_live_admin_portal_creds_v1", Context.MODE_PRIVATE).edit().clear().commit()
  }

  @Test
  fun `p number monotonic allocation normalization and agency binding work`() {
    assertEquals("P5", normalizePNumber("p5"))
    assertEquals("P12", normalizePNumber("12"))
    assertEquals("", normalizePNumber("   "))

    val p1 = AdminAuthService.allocateNextPNumber(context, emptyList())
    assertEquals("P1", p1)

    val existing = listOf(
      AdminStaffMember(
        uid = "staff_1",
        email = "s1@priyalive.app",
        userPid = "staff_1",
        displayName = "Official One",
        role = AdminRole.COUNTRY_MANAGER,
        assignedCountry = "Bangladesh",
        pNumber = p1
      )
    )
    val p2 = AdminAuthService.allocateNextPNumber(context, existing)
    assertEquals("P2", p2)

    val repo = AdminRepositoryImpl(context, null)
    val portalRes = repo.assignStaffWithPowers(
      targetUid = "staff_1",
      email = "s1@priyalive.app",
      passwordHash = "",
      displayName = "Official One",
      role = AdminRole.COUNTRY_MANAGER,
      assignedCountry = "Bangladesh",
      assignedAgencyId = "",
      customPermissions = null,
      actorUid = "owner_1",
      actorRole = AdminRole.OWNER,
      staffBadgeTitle = "",
      staffBadgeUri = null,
      customCommissionRate = 0.08
    )
    assertTrue(portalRes.isSuccess)
    val assignedOfficial = repo.staffMembers.value.first { it.uid == "staff_1" }
    assertTrue(assignedOfficial.pNumber.startsWith("P"))
    assertEquals(0.08, assignedOfficial.customCommissionRate, 0.0001)

    val agency = repo.grantAgencyWithLogo(
      targetUid = "3001",
      agencyName = "Dhaka Stars",
      logoUri = null,
      country = "Bangladesh",
      adminUid = "owner_1",
      adminRole = AdminRole.OWNER,
      parentOfficialPNumber = assignedOfficial.pNumber.lowercase()
    )
    assertEquals(assignedOfficial.pNumber, agency.parentOfficialPNumber)
    assertEquals("staff_1", agency.parentOfficialUid)
  }

  @Test
  fun `thirty lakh minimum target rule gates agency commission accurately`() {
    assertEquals(3_000_000L, AGENCY_COMMISSION_MIN_TARGET)
    assertEquals(0L, calculateQualifiedCommission(2_999_999L, 0.18))
    assertEquals(540_000L, calculateQualifiedCommission(3_000_000L, 0.18))

    val repo = AdminRepositoryImpl(context, null)
    val belowMin = repo.settleCommission(
      periodKey = "2026-12",
      country = "Bangladesh",
      agencyId = "ag_under",
      recipientUid = "u_under",
      recipientRole = "AGENCY",
      baseDiamonds = 2_500_000L,
      rate = 0.10,
      actorUid = "owner_1",
      actorRole = AdminRole.OWNER,
      enforceThirtyLakhRule = true
    )
    assertTrue("Commission below 30 Lakh must fail", belowMin.isFailure)

    val meetsMin = repo.settleCommission(
      periodKey = "2026-12",
      country = "Bangladesh",
      agencyId = "ag_qualified",
      recipientUid = "u_qualified",
      recipientRole = "AGENCY",
      baseDiamonds = 3_000_000L,
      rate = 0.10,
      actorUid = "owner_1",
      actorRole = AdminRole.OWNER,
      enforceThirtyLakhRule = true
    )
    assertTrue("Commission at 30 Lakh must succeed", meetsMin.isSuccess)
    assertEquals(300_000.0, meetsMin.getOrNull()?.commissionAmount ?: 0.0, 0.01)
  }

  @Test
  fun `owner coin add deduct negative guard and monthly country reset work`() {
    val repo = AdminRepositoryImpl(context, null)
    val targetUid = "5001"
    UserProfileStorage.getProfileForUser(context, targetUid)
    val beforeCoins = UserProfileStorage.getCoinBalance(context, targetUid)

    assertTrue(repo.adjustUserBalances(targetUid, 50_000L, 0L, "Topup", "owner_1", AdminRole.OWNER))
    assertEquals(beforeCoins + 50_000L, UserProfileStorage.getCoinBalance(context, targetUid))

    assertTrue(repo.adjustUserBalances(targetUid, -10_000L, 0L, "Deduct", "owner_1", AdminRole.OWNER))
    assertEquals(beforeCoins + 40_000L, UserProfileStorage.getCoinBalance(context, targetUid))

    assertFalse(
      "Deducting below zero must fail cleanly",
      repo.adjustUserBalances(targetUid, -(beforeCoins + 999_999L), 0L, "Over-deduct", "owner_1", AdminRole.OWNER)
    )
    assertEquals(beforeCoins + 40_000L, UserProfileStorage.getCoinBalance(context, targetUid))

    repo.createAgency(
      AgencyData(
        agencyId = "ag_bd",
        agencyName = "BD Elite",
        ownerUid = "5002",
        country = "Bangladesh",
        monthlyTargetDiamonds = 3_500_000L,
        monthlyTargetBeans = 7_000_000L,
        status = "ACTIVE"
      ),
      "owner_1",
      AdminRole.OWNER
    )
    repo.createAgency(
      AgencyData(
        agencyId = "ag_in",
        agencyName = "India Stars",
        ownerUid = "5003",
        country = "India",
        monthlyTargetDiamonds = 4_000_000L,
        monthlyTargetBeans = 8_000_000L,
        status = "ACTIVE"
      ),
      "owner_1",
      AdminRole.OWNER
    )

    val bulkRes = repo.executeMonthlyCountryBulkAction(
      countryScope = "Bangladesh",
      resetAgencyTargets = true,
      resetHostRewards = true,
      coinDelta = 0L,
      reason = "December Monthly Reset",
      actorUid = "owner_1",
      actorRole = AdminRole.OWNER
    )
    assertTrue(bulkRes.isSuccess)
    assertEquals(0L, repo.agencies.value.first { it.agencyId == "ag_bd" }.monthlyTargetDiamonds)
    assertEquals(4_000_000L, repo.agencies.value.first { it.agencyId == "ag_in" }.monthlyTargetDiamonds)
  }

  @Test
  fun `host video continuous vs broken 60m and party 60m reward rules credit idempotently`() {
    val hostA = "host_continuous_1"
    val hostB = "host_broken_2"
    val hostC = "host_party_3"

    UserProfileStorage.getProfileForUser(context, hostA)
    UserProfileStorage.getProfileForUser(context, hostB)
    UserProfileStorage.getProfileForUser(context, hostC)

    val baseEnd = System.currentTimeMillis()
    val startBeansA = UserProfileStorage.getBeansBalance(context, hostA)

    // Case A: Single continuous 60m video live -> +1 Day & 8,000 Beans
    LiveRecordStorage.recordLiveSession(
      context = context,
      hostUserId = hostA,
      sessionId = "vid_cont_1",
      startTimeMs = baseEnd - 3_600_000L,
      endTimeMs = baseEnd,
      sessionType = "VIDEO"
    )
    val summaryA = LiveRecordStorage.getHostRewardSummary(context, hostA)
    assertEquals(1, summaryA.videoCompletedDays)
    assertEquals(8_000L, summaryA.videoDailyRewardBeans)
    assertEquals(startBeansA + 8_000L, UserProfileStorage.getBeansBalance(context, hostA))

    // Case B: Broken 2 x 30m video sessions same day -> 0 Days, 8,000 Beans paid once
    val startBeansB = UserProfileStorage.getBeansBalance(context, hostB)
    LiveRecordStorage.recordLiveSession(
      context = context,
      hostUserId = hostB,
      sessionId = "vid_broken_1",
      startTimeMs = baseEnd - 5_400_000L,
      endTimeMs = baseEnd - 3_600_000L,
      sessionType = "VIDEO"
    )
    LiveRecordStorage.recordLiveSession(
      context = context,
      hostUserId = hostB,
      sessionId = "vid_broken_2",
      startTimeMs = baseEnd - 1_800_000L,
      endTimeMs = baseEnd,
      sessionType = "VIDEO"
    )
    val summaryBroken = LiveRecordStorage.getHostRewardSummary(context, hostB)
    assertEquals(0, summaryBroken.videoCompletedDays)
    assertEquals(1, summaryBroken.videoBrokenRewardCount)
    assertEquals(8_000L, summaryBroken.videoDailyRewardBeans)
    assertEquals(startBeansB + 8_000L, UserProfileStorage.getBeansBalance(context, hostB))

    // Upgrading same day with continuous 60m grants +1 Day without duplicate beans
    LiveRecordStorage.recordLiveSession(
      context = context,
      hostUserId = hostB,
      sessionId = "vid_broken_upgrade",
      startTimeMs = baseEnd - 3_600_000L,
      endTimeMs = baseEnd,
      sessionType = "VIDEO"
    )
    val summaryUpgraded = LiveRecordStorage.getHostRewardSummary(context, hostB)
    assertEquals(1, summaryUpgraded.videoCompletedDays)
    assertEquals(0, summaryUpgraded.videoBrokenRewardCount)
    assertEquals(startBeansB + 8_000L, UserProfileStorage.getBeansBalance(context, hostB))

    // Case C: Party Room 60m open -> +2,000 Beans
    val startBeansC = UserProfileStorage.getBeansBalance(context, hostC)
    LiveRecordStorage.recordLiveSession(
      context = context,
      hostUserId = hostC,
      sessionId = "party_open_1",
      startTimeMs = baseEnd - 3_600_000L,
      endTimeMs = baseEnd,
      sessionType = "PARTY"
    )
    val summaryParty = LiveRecordStorage.getHostRewardSummary(context, hostC)
    assertEquals(2_000L, summaryParty.partyDailyRewardBeans)
    assertEquals(startBeansC + 2_000L, UserProfileStorage.getBeansBalance(context, hostC))
  }

  @Test
  fun `database rules json enforces auth and forbids open wildcards`() {
    val rulesFile = listOf(
      File("database.rules.json"),
      File("../database.rules.json")
    ).firstOrNull { it.exists() } ?: error("database.rules.json not found")
    val text = rulesFile.readText()
    assertTrue(text.contains("auth != null"))
    assertFalse("Root unauthenticated .read: true forbidden", text.contains("\".read\": true"))
    assertFalse("Root unauthenticated .write: true forbidden", text.contains("\".write\": true"))
  }
}
