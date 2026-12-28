package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.admin.model.GiveawayGrantRecord
import com.example.admin.model.GiveawayTargetType
import com.example.agora.AgoraChannelRole
import com.example.agora.AgoraTokenRequest
import com.example.agora.AgoraTokenResult
import com.example.agora.DefaultAgoraTokenProvider
import com.example.firebase.FirebaseServiceBridge
import com.example.integration.PriyaIntegrationConfig
import com.example.ui.components.shouldShowTopGiftBanner
import com.example.ui.screens.RoomAndUserSearchHelper
import com.example.ui.storage.ActiveLiveRoom
import com.example.ui.storage.GiveawayStorage
import com.example.ui.storage.LiveRoomStorage
import com.example.ui.storage.LocalChatStorage
import com.example.ui.storage.SocialAgencyStorage
import com.example.ui.storage.StoreCenterStorage
import com.example.ui.storage.UserProfileStorage
import com.example.ui.storage.UserRoomStorage
import com.example.ui.storage.ViewerThumbnail
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MultiUserSyncAndLiveRepairTest {

  private lateinit var context: Context

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    StoreCenterStorage.resetToDefaults(context)
  }

  @Test
  fun multiUserFollowAndProfileCountsUpdateBidirectionally() {
    val uidA = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "alice_sync@example.com",
      username = "AliceSync",
      gender = "Female",
      age = 22,
      birthDate = "2003-04-10",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )
    val uidB = UserProfileStorage.registerNewUser(
      context = context,
      provider = "GOOGLE",
      authId = "bob_sync@example.com",
      username = "BobSync",
      gender = "Male",
      age = 24,
      birthDate = "2001-08-20",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = null
    )

    assertNotEquals(uidA, uidB)

    assertTrue(SocialAgencyStorage.followUser(context, uidA, uidB))
    assertTrue(SocialAgencyStorage.hasFollowStateChanges(uidA))
    assertTrue(SocialAgencyStorage.hasFollowStateChanges(uidB))
    assertEquals(1, SocialAgencyStorage.getFollowingCount(context, uidA))
    assertEquals(1, SocialAgencyStorage.getFollowersCount(context, uidB))
    assertEquals("1", UserProfileStorage.getProfileForUser(context, uidA).followCount)
    assertEquals("1", UserProfileStorage.getProfileForUser(context, uidB).followersCount)

    assertTrue(SocialAgencyStorage.followUser(context, uidB, uidA))
    assertTrue(SocialAgencyStorage.isFriend(context, uidA, uidB))
    assertEquals("1", UserProfileStorage.getProfileForUser(context, uidA).friendCount)
    assertEquals("1", UserProfileStorage.getProfileForUser(context, uidB).friendCount)

    assertTrue(SocialAgencyStorage.unfollowUser(context, uidA, uidB))
    assertFalse(SocialAgencyStorage.isFollowing(context, uidA, uidB))
    assertEquals("0", UserProfileStorage.getProfileForUser(context, uidA).followCount)
    assertEquals("0", UserProfileStorage.getProfileForUser(context, uidB).followersCount)
  }

  @Test
  fun twoWayDirectMessagingSynchronizesConversationsForBothUsers() {
    val uidA = UserProfileStorage.registerNewUser(
      context, "GOOGLE", "chat_a@example.com", "ChatA", "Female", 21, "2004-01-01", "Bangladesh", "🇧🇩", null
    )
    val uidB = UserProfileStorage.registerNewUser(
      context, "GOOGLE", "chat_b@example.com", "ChatB", "Male", 23, "2002-01-01", "Bangladesh", "🇧🇩", null
    )

    LocalChatStorage.sendMessage(
      context = context,
      senderId = uidA,
      senderName = "ChatA",
      senderAvatar = null,
      receiverId = uidB,
      receiverName = "ChatB",
      receiverAvatar = null,
      text = "Hello Bob from Alice!"
    )
    LocalChatStorage.sendMessage(
      context = context,
      senderId = uidB,
      senderName = "ChatB",
      senderAvatar = null,
      receiverId = uidA,
      receiverName = "ChatA",
      receiverAvatar = null,
      text = "Hey Alice, message received!"
    )

    val msgsFromA = LocalChatStorage.getConversationMessages(context, uidA, uidB)
    val msgsFromB = LocalChatStorage.getConversationMessages(context, uidB, uidA)
    assertEquals(2, msgsFromA.size)
    assertEquals(2, msgsFromB.size)
    assertEquals("Hello Bob from Alice!", msgsFromB.first().text)
    assertEquals("Hey Alice, message received!", msgsFromA.last().text)
  }

  @Test
  fun rtdbProfileCachingParsesBadgeMapsAndRemoteEquippedItemsSafely() {
    val targetUid = "user_rtdb_sync_901"
    val remoteMap = mapOf<String, Any?>(
      "userId" to targetUid,
      "username" to "RemoteStar",
      "country" to "Bangladesh",
      "countryFlag" to "🇧🇩",
      "followersCount" to 12,
      "followCount" to 4,
      "friendCount" to 2,
      "equippedFrameId" to "frame_royal_king",
      "assignedBadgeIds" to mapOf(
        "GBADGE_1" to mapOf("grantId" to "GBADGE_1", "title" to "VIP Host")
      )
    )

    val profile = UserProfileStorage.cacheRtdbProfile(context, targetUid, remoteMap)
    assertEquals("RemoteStar", profile?.username)
    assertEquals("12", profile?.followersCount)
    assertEquals(listOf("GBADGE_1"), profile?.assignedBadgeIds)
    assertEquals("frame_royal_king", StoreCenterStorage.getEquippedItemId(context, "FRAME", targetUid))

    UserProfileStorage.cacheRtdbProfile(
      context,
      targetUid,
      remoteMap + ("equippedFrameId" to "NONE")
    )
    assertNull(StoreCenterStorage.getEquippedItemId(context, "FRAME", targetUid))
  }

  @Test
  fun giveawayGrantsAndRevocationsUpdateInventoryAndStoreUnequipsUnowned() {
    val uid = UserProfileStorage.registerNewUser(
      context, "GOOGLE", "store_tester@example.com", "StoreTester", "Female", 21, "2004-01-01", "Bangladesh", "🇧🇩", null
    )
    StoreCenterStorage.equipItem(context, "FRAME", "frame_super_admin", uid)
    assertNull("Unowned frame must not equip", StoreCenterStorage.getEquippedItemId(context, "FRAME", uid))

    val activeGrant = GiveawayGrantRecord(
      grantId = "GFRAME_TEST_1",
      targetType = GiveawayTargetType.USER_FRAME,
      targetUserId = uid,
      title = "Starlight Frame",
      imageUri = "",
      durationLabel = "7 Days",
      expiresAtMs = System.currentTimeMillis() + 86_400_000L,
      grantedByUid = "owner_1",
      grantedByRole = "OWNER",
      createdAtMs = System.currentTimeMillis(),
      isRevoked = false
    )
    GiveawayStorage.replaceGrantsFromRemote(context, listOf(activeGrant))
    assertEquals("giveaway_GFRAME_TEST_1", StoreCenterStorage.getEquippedItemId(context, "FRAME", uid))

    GiveawayStorage.replaceGrantsFromRemote(context, listOf(activeGrant.copy(isRevoked = true)))
    assertNull(StoreCenterStorage.getEquippedItemId(context, "FRAME", uid))
    assertFalse(StoreCenterStorage.hasItem(context, "giveaway_GFRAME_TEST_1", uid))
  }

  @Test
  fun beansToDiamondsExchangeIsAtomicAndValidatesBalance() {
    val uid = UserProfileStorage.registerNewUser(
      context, "GOOGLE", "wallet_exch@example.com", "Exchanger", "Male", 24, "2001-01-01", "Bangladesh", "🇧🇩", null
    )
    UserProfileStorage.addBeans(context, 10_000L, uid)
    val failRes = UserProfileStorage.exchangeBeansToDiamonds(context, 15_000L, 5_000L, 0L, uid)
    assertFalse(failRes.isSuccess)

    val okRes = UserProfileStorage.exchangeBeansToDiamonds(context, 4_000L, 2_000L, 100L, uid)
    assertTrue(okRes.isSuccess)
    assertEquals(6_000L, okRes.newBeansBalance)
    assertEquals(2_100L, okRes.newDiamondBalance)
    assertEquals(6_000L, UserProfileStorage.getBeansBalance(context, uid))
    assertEquals(2_100L, UserProfileStorage.getDiamondBalance(context, uid))
  }

  @Test
  fun storagePathsNormalizeLegacyPrefixesToValidSecurityPaths() {
    val normalizedAvatar = FirebaseServiceBridge.normalizeStorageUploadPath(
      context,
      "profile_avatars/legacy_name.jpg"
    )
    val normalizedRoom = FirebaseServiceBridge.normalizeStorageUploadPath(
      context,
      "room_wallpapers/room_99.jpg"
    )
    assertTrue(normalizedAvatar.startsWith("avatars/"))
    assertTrue(normalizedRoom.startsWith("room_covers/"))
  }

  @Test
  fun agoraTokenProviderEnforcesProtectedRoomAuthAndAllowsUnlockedFallback() = runBlocking {
    PriyaIntegrationConfig.configureAgoraTokenEndpoint(context, "")
    val provider = DefaultAgoraTokenProvider(context)

    val protectedNoAuth = provider.fetchToken(
      AgoraTokenRequest(
        channelId = "party_100",
        rtcUid = 12345,
        firebaseUid = null,
        appUserId = "100",
        firebaseIdToken = null,
        role = AgoraChannelRole.AUDIENCE,
        isProtectedRoom = true
      )
    )
    assertTrue(protectedNoAuth is AgoraTokenResult.Failure)

    val unlocked = provider.fetchToken(
      AgoraTokenRequest(
        channelId = "live_100_1",
        rtcUid = 12345,
        firebaseUid = null,
        appUserId = "100",
        firebaseIdToken = null,
        role = AgoraChannelRole.BROADCASTER,
        isProtectedRoom = false
      )
    )
    assertTrue(unlocked is AgoraTokenResult.AppIdModeAllowed)
  }

  @Test
  fun databaseRulesContainHardenedPrivateAndFollowNodesAndBannerThreshold() {
    assertFalse(shouldShowTopGiftBanner(1999L))
    assertTrue(shouldShowTopGiftBanner(2000L))

    val rulesFile = listOf(File("database.rules.json"), File("../database.rules.json")).first { it.exists() }
    val rules = JSONObject(rulesFile.readText()).getJSONObject("rules")
    assertTrue(rules.has("user_giveaways"))
    assertTrue(rules.has("user_inventory"))
    assertTrue(rules.has("user_notifications"))
    assertTrue(rules.has("user_directory"))
    assertTrue(rules.getJSONObject("users").getJSONObject("\$userId").has("assignedBadgeIds"))
  }

  @Test
  fun partyRoomCloseGuardPreventsResurrectionAndSeparatesVideoPartyFlag() {
    val uid = UserProfileStorage.registerNewUser(
      context, "GOOGLE", "party_guard@example.com", "PartyHost", "Female", 22, "2003-01-01", "Bangladesh", "🇧🇩", null
    )
    UserProfileStorage.setActiveUserId(context, uid)

    // Saving video_party_* with customRoomId must NOT flip standard party room isRoomCreated
    UserRoomStorage.saveRoom(
      context = context,
      title = "Video Party",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      seatCount = 8,
      customRoomId = "video_party_$uid"
    )
    assertFalse(UserRoomStorage.isRoomCreated(context))

    // Opening and closing standard party room sets closing guard and clears occupied counts
    val partyId = "party_room_$uid"
    UserRoomStorage.saveRoom(
      context = context,
      title = "Audio Lounge",
      coverUriString = null,
      country = "Bangladesh",
      flagEmoji = "🇧🇩",
      seatCount = 8
    )
    assertTrue(UserRoomStorage.isRoomCreated(context))
    assertFalse(UserRoomStorage.isRoomClosing(partyId))

    UserRoomStorage.closeRoom(context, partyId)
    assertTrue(UserRoomStorage.isRoomClosing(partyId))
    assertFalse(UserRoomStorage.isRoomCreated(context))

    UserRoomStorage.updateSeatsOccupied(context, partyId, 3)
    assertFalse(UserRoomStorage.roomOccupiedCounts.value.containsKey(partyId))
  }

  @Test
  fun liveRoomPreservesHostRtcUidViewerDisplayIdAndClosingGuard() {
    val roomId = "live_test_rtc_1"
    val room = ActiveLiveRoom(
      roomId = roomId,
      hostUserId = "10055",
      hostName = "LiveHost",
      hostAvatarUri = null,
      hostAvatarRes = 0,
      roomTitle = "Music Live",
      coverUri = null,
      countryCode = "BD",
      countryName = "Bangladesh",
      flagEmoji = "🇧🇩",
      category = "Explore",
      startTimeMs = System.currentTimeMillis(),
      hostRtcUid = 987654,
      viewers = listOf(
        ViewerThumbnail(
          userId = "20088",
          displayUserId = "777888",
          username = "ViewerOne",
          avatarUri = null,
          avatarRes = 0,
          level = 9
        )
      )
    )
    LiveRoomStorage.saveOrUpdateRoom(context, room)
    val loaded = LiveRoomStorage.getActiveRooms(context).firstOrNull { it.roomId == roomId }
    assertEquals(987654, loaded?.hostRtcUid)
    assertEquals("777888", loaded?.viewers?.firstOrNull()?.displayUserId)

    LiveRoomStorage.removeRoom(context, roomId)
    assertTrue(LiveRoomStorage.isRoomClosing(roomId))
    assertFalse(LiveRoomStorage.getActiveRooms(context).any { it.roomId == roomId })
  }

  @Test
  fun searchHelperMatchesDisplayUserIdAndPrioritizesExactPid() {
    val uid1 = UserProfileStorage.registerNewUser(
      context, "GOOGLE", "search_1@example.com", "Aria Queen", "Female", 22, "2003-01-01", "Bangladesh", "🇧🇩", null
    )
    val prof1 = UserProfileStorage.getProfileForUser(context, uid1).copy(displayUserId = "990044")
    val prof2 = UserProfileStorage.getProfileForUser(context, uid1).copy(
      userId = "888222",
      displayUserId = "112233",
      username = "Nadia Live"
    )
    val resByPid = RoomAndUserSearchHelper.searchLocally(
      query = "990044",
      liveRooms = emptyList(),
      partyRooms = emptyList(),
      users = listOf(prof2, prof1)
    )
    assertEquals(1, resByPid.users.size)
    assertEquals(uid1, resByPid.users.first().userId)
  }
}
