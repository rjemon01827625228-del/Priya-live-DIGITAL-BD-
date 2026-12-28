const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";

const ALICE_FB_UID = "fb_alice_101";
const ALICE_PID = "101";
const BOB_FB_UID = "fb_bob_102";
const BOB_PID = "102";
const CAROL_FB_UID = "fb_carol_103";
const CAROL_PID = "103";

const OWNER_FB_UID = "fb_owner_001";
const OWNER_PID = "1";
const SA_FB_UID = "fb_sa_002";
const DSELLER_FB_UID = "fb_dseller_003";
const CSELLER_FB_UID = "fb_cseller_004";
const OFF_ROOM_STAFF_UID = "fb_off_005";
const CS_ROOM_STAFF_UID = "fb_cs_006";

before(async () => {
  const rules = fs.readFileSync("./database.rules.json", "utf8");
  const host = (process.env.FIREBASE_DATABASE_EMULATOR_HOST || "127.0.0.1:9000").split(":")[0];
  const port = parseInt((process.env.FIREBASE_DATABASE_EMULATOR_HOST || "127.0.0.1:9000").split(":")[1], 10);
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    database: {
      rules,
      host,
      port,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearDatabase();
  }
});

function rtdbFor(uid, claims = {}) {
  return testEnv.authenticatedContext(uid, claims).database();
}

function unauthRtdb() {
  return testEnv.unauthenticatedContext().database();
}

async function seedIdentityAndRoles() {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.database();
    await db.ref(`uid_map/${ALICE_FB_UID}`).set({
      firebaseUid: ALICE_FB_UID,
      userId: ALICE_PID,
      rtcUid: 10101,
    });
    await db.ref(`uid_map/${BOB_FB_UID}`).set({
      firebaseUid: BOB_FB_UID,
      userId: BOB_PID,
      rtcUid: 10202,
    });
    await db.ref(`uid_map/${CAROL_FB_UID}`).set({
      firebaseUid: CAROL_FB_UID,
      userId: CAROL_PID,
      rtcUid: 10303,
    });
    await db.ref(`uid_map/${OWNER_FB_UID}`).set({
      firebaseUid: OWNER_FB_UID,
      userId: OWNER_PID,
      rtcUid: 10001,
    });
    await db.ref(`users/${ALICE_PID}`).set({
      userId: ALICE_PID,
      firebaseUid: ALICE_FB_UID,
      username: "Alice",
      gender: "Female",
      country: "Bangladesh",
      bio: "Hello!",
      coins: 100,
      diamonds: 50,
      beans: 0,
      vipLevel: 0,
      role: "USER",
      isBanned: false,
      isPanelAuthorized: false,
      isGoldenId: false,
    });
    await db.ref(`users/${BOB_PID}`).set({
      userId: BOB_PID,
      firebaseUid: BOB_FB_UID,
      username: "Bob",
      gender: "Male",
      country: "Bangladesh",
      coins: 50,
      diamonds: 20,
      beans: 0,
      role: "USER",
    });
    await db.ref(`admin_staff/${SA_FB_UID}`).set({
      adminUid: SA_FB_UID,
      role: "SUPER_ADMIN",
      status: "ACTIVE",
    });
    await db.ref(`admin_staff/${DSELLER_FB_UID}`).set({
      adminUid: DSELLER_FB_UID,
      role: "DIAMOND_SELLER",
      status: "ACTIVE",
    });
    await db.ref(`admin_staff/${CSELLER_FB_UID}`).set({
      adminUid: CSELLER_FB_UID,
      role: "COIN_SELLER",
      status: "ACTIVE",
    });
    await db.ref(`admin_staff/${OFF_ROOM_STAFF_UID}`).set({
      adminUid: OFF_ROOM_STAFF_UID,
      role: "OFFICIAL_ROOM",
      status: "ACTIVE",
    });
    await db.ref(`admin_staff/${CS_ROOM_STAFF_UID}`).set({
      adminUid: CS_ROOM_STAFF_UID,
      role: "CS_OFFICIAL_ROOM",
      status: "ACTIVE",
    });
  });
}

test("1. Unauthenticated requests are rejected across all RTDB paths", async () => {
  await seedIdentityAndRoles();
  const db = unauthRtdb();
  await assertFails(db.ref("users/101").get());
  await assertFails(db.ref("users/101/username").set("Hacked"));
  await assertFails(db.ref("live_rooms/room1").get());
  await assertFails(db.ref("party_rooms/party1").get());
  await assertFails(db.ref("diamond_sellers/s1").get());
  await assertFails(db.ref("direct_chats/101___102/messages/m1").get());
  await assertFails(db.ref("user_inboxes/101").get());
});

test("2. Ordinary user can update own profile bio but CANNOT escalate balances, VIP, or role, or edit another user", async () => {
  await seedIdentityAndRoles();
  const aliceDb = rtdbFor(ALICE_FB_UID);
  const bobDb = rtdbFor(BOB_FB_UID);

  await assertSucceeds(aliceDb.ref(`users/${ALICE_PID}/bio`).set("Updated Priya Live bio"));
  await assertSucceeds(aliceDb.ref(`users/${ALICE_PID}`).get());

  // Self privilege / balance tamper denied
  await assertFails(aliceDb.ref(`users/${ALICE_PID}/role`).set("OWNER"));
  await assertFails(aliceDb.ref(`users/${ALICE_PID}/isPanelAuthorized`).set(true));
  await assertFails(aliceDb.ref(`users/${ALICE_PID}/coins`).set(999999));
  await assertFails(aliceDb.ref(`users/${ALICE_PID}/diamonds`).set(999999));
  await assertFails(aliceDb.ref(`users/${ALICE_PID}/vipLevel`).set(10));

  // Cross-user write denied
  await assertFails(bobDb.ref(`users/${ALICE_PID}/bio`).set("Bob was here"));
  await assertFails(bobDb.ref(`users/${ALICE_PID}/isBanned`).set(true));
});

test("3. Seller currency & balance isolation plus idempotent transaction ledger", async () => {
  await seedIdentityAndRoles();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.database();
    await db.ref(`diamond_sellers/${DSELLER_FB_UID}`).set({
      sellerUid: DSELLER_FB_UID,
      currency: "DIAMOND",
      remainingBalance: 5000,
      distributedTotal: 0,
      status: "ACTIVE",
    });
    await db.ref(`coin_sellers/${CSELLER_FB_UID}`).set({
      sellerUid: CSELLER_FB_UID,
      currency: "COIN",
      remainingBalance: 10000,
      distributedTotal: 0,
      status: "ACTIVE",
    });
  });

  const dDb = rtdbFor(DSELLER_FB_UID);
  const cDb = rtdbFor(CSELLER_FB_UID);

  // Diamond seller valid distribution flow
  await assertSucceeds(dDb.ref(`diamond_sellers/${DSELLER_FB_UID}/remainingBalance`).set(4000));
  await assertSucceeds(dDb.ref(`users/${ALICE_PID}/diamonds`).set(1050));
  await assertSucceeds(
    dDb.ref("diamond_transactions/dtx_1").set({
      transactionId: "dtx_1",
      requestId: "req_d_1",
      sellerUid: DSELLER_FB_UID,
      receiverUid: ALICE_PID,
      currency: "DIAMOND",
      amount: 1000,
      type: "SELLER_DISTRIBUTION",
      timestamp: Date.now(),
    })
  );
  await assertSucceeds(
    dDb.ref("wallet_idempotency/req_d_1").set({
      requestId: "req_d_1",
      createdAt: Date.now(),
    })
  );

  // Duplicate requestId & ledger mutation denied
  await assertFails(
    dDb.ref("diamond_transactions/dtx_dup").set({
      transactionId: "dtx_dup",
      requestId: "req_d_1",
      sellerUid: DSELLER_FB_UID,
      receiverUid: ALICE_PID,
      currency: "DIAMOND",
      amount: 1000,
      type: "SELLER_DISTRIBUTION",
    })
  );
  await assertFails(
    dDb.ref("wallet_idempotency/req_d_1").set({
      requestId: "req_d_1",
      createdAt: Date.now() + 1,
    })
  );

  // Diamond seller cannot inflate own balance or touch coins or log OWNER_ALLOCATION
  await assertFails(dDb.ref(`diamond_sellers/${DSELLER_FB_UID}/remainingBalance`).set(999999));
  await assertFails(dDb.ref(`users/${ALICE_PID}/coins`).set(9999));
  await assertFails(dDb.ref(`coin_sellers/${CSELLER_FB_UID}/remainingBalance`).set(100));
  await assertFails(
    dDb.ref("diamond_transactions/dtx_bad_type").set({
      transactionId: "dtx_bad_type",
      requestId: "req_d_2",
      sellerUid: DSELLER_FB_UID,
      currency: "DIAMOND",
      amount: 500,
      type: "OWNER_ALLOCATION",
    })
  );

  // Coin seller cannot write diamond_transactions
  await assertFails(
    cDb.ref("diamond_transactions/dtx_cross").set({
      transactionId: "dtx_cross",
      requestId: "req_c_1",
      sellerUid: CSELLER_FB_UID,
      currency: "DIAMOND",
      amount: 100,
      type: "SELLER_DISTRIBUTION",
    })
  );
});

test("4. Owner & Super Admin RBAC prevents self-escalation and unauthorized role grants", async () => {
  await seedIdentityAndRoles();
  const ownerDb = rtdbFor(OWNER_FB_UID, {
    email: "me.emon016@gmail.com",
    email_verified: true,
    role: "OWNER",
  });
  const saDb = rtdbFor(SA_FB_UID);
  const aliceDb = rtdbFor(ALICE_FB_UID);

  // Owner bootstrap & assigning SUPER_ADMIN succeeds
  await assertSucceeds(
    ownerDb.ref(`admin_staff/${OWNER_FB_UID}`).set({
      adminUid: OWNER_FB_UID,
      role: "OWNER",
      status: "ACTIVE",
    })
  );
  await assertSucceeds(
    saDb.ref("admin_staff/new_mgr_1").set({
      adminUid: "new_mgr_1",
      role: "BD_MANAGER",
      status: "ACTIVE",
    })
  );

  // Super Admin CANNOT promote someone to OWNER or SUPER_ADMIN, nor edit own record
  await assertFails(
    saDb.ref("admin_staff/escalate_1").set({
      adminUid: "escalate_1",
      role: "OWNER",
      status: "ACTIVE",
    })
  );
  await assertFails(
    saDb.ref(`admin_staff/${SA_FB_UID}/role`).set("OWNER")
  );

  // Ordinary user CANNOT grant self staff role
  await assertFails(
    aliceDb.ref(`admin_staff/${ALICE_FB_UID}`).set({
      adminUid: ALICE_FB_UID,
      role: "ADMIN",
      status: "ACTIVE",
    })
  );
});

test("5. Official vs CS Official room separation", async () => {
  await seedIdentityAndRoles();
  const offDb = rtdbFor(OFF_ROOM_STAFF_UID);
  const csDb = rtdbFor(CS_ROOM_STAFF_UID);
  const aliceDb = rtdbFor(ALICE_FB_UID);

  await assertSucceeds(offDb.ref("official_rooms/off_1").set({ roomId: "off_1", roomTitle: "Official Stage" }));
  await assertFails(offDb.ref("cs_official_rooms/cs_1").set({ roomId: "cs_1", roomTitle: "Hijack" }));

  await assertSucceeds(csDb.ref("cs_official_rooms/cs_1").set({ roomId: "cs_1", roomTitle: "CS Desk" }));
  await assertFails(csDb.ref("official_rooms/off_2").set({ roomId: "off_2", roomTitle: "Hijack" }));

  await assertFails(aliceDb.ref("official_rooms/off_3").set({ roomId: "off_3", roomTitle: "User Fake" }));
});

test("6. Live & Party room host control, non-host tamper prevention, seat rules, and anti-spoof messages", async () => {
  await seedIdentityAndRoles();
  const aliceDb = rtdbFor(ALICE_FB_UID);
  const bobDb = rtdbFor(BOB_FB_UID);

  // Alice creates live room & party room
  await assertSucceeds(
    aliceDb.ref("live_rooms/lr_alice").set({
      roomId: "lr_alice",
      hostUserId: ALICE_PID,
      hostFirebaseUid: ALICE_FB_UID,
      roomTitle: "Alice Live",
    })
  );
  await assertSucceeds(
    aliceDb.ref("party_rooms/pr_alice").set({
      roomId: "pr_alice",
      hostUid: ALICE_PID,
      hostFirebaseUid: ALICE_FB_UID,
      roomTitle: "Alice Party",
      seatCount: 8,
    })
  );

  // Non-host Bob cannot overwrite Alice's room metadata, PK, or lock state
  await assertFails(bobDb.ref("live_rooms/lr_alice/pk").set({ isPkActive: true, hostScore: 9999 }));
  await assertFails(bobDb.ref("party_rooms/pr_alice/isLocked").set(true));
  await assertFails(bobDb.ref("party_rooms/pr_alice/kickedUserIds").set([ALICE_PID]));

  // Bob can take open seat #2 as himself, cannot spoof Alice in seat #3
  await assertSucceeds(
    bobDb.ref("party_rooms/pr_alice/seats/2").set({
      seatNumber: 2,
      isOccupied: true,
      isLocked: false,
      userId: BOB_PID,
      userName: "Bob",
    })
  );
  await assertFails(
    bobDb.ref("party_rooms/pr_alice/seats/3").set({
      seatNumber: 3,
      isOccupied: true,
      isLocked: false,
      userId: ALICE_PID,
      userName: "FakeAlice",
    })
  );

  // Bob sends chat as self; cannot spoof senderId=Alice
  await assertSucceeds(
    bobDb.ref("live_rooms/lr_alice/messages/m1").set({
      id: "m1",
      senderId: BOB_PID,
      senderName: "Bob",
      message: "Hi host!",
      timestampMs: Date.now(),
    })
  );
  await assertFails(
    bobDb.ref("live_rooms/lr_alice/messages/m_spoof").set({
      id: "m_spoof",
      senderId: ALICE_PID,
      senderName: "Alice",
      message: "Fake msg",
    })
  );
});

test("7. Direct chats & User inboxes isolate third parties", async () => {
  await seedIdentityAndRoles();
  const aliceDb = rtdbFor(ALICE_FB_UID);
  const bobDb = rtdbFor(BOB_FB_UID);
  const carolDb = rtdbFor(CAROL_FB_UID);
  const convKey = `${ALICE_PID}___${BOB_PID}`;

  // Alice sends DM to Bob + updates both inboxes
  await assertSucceeds(
    aliceDb.ref(`direct_chats/${convKey}/messages/dm_1`).set({
      messageId: "dm_1",
      senderId: ALICE_PID,
      receiverId: BOB_PID,
      text: "Secret DM",
      timestamp: Date.now(),
    })
  );
  await assertSucceeds(
    aliceDb.ref(`user_inboxes/${BOB_PID}/${ALICE_PID}`).set({
      peerUserId: ALICE_PID,
      lastMessage: "Secret DM",
      unreadCount: 1,
    })
  );

  // Bob reads DM and inbox; Carol is completely blocked
  await assertSucceeds(bobDb.ref(`direct_chats/${convKey}/messages/dm_1`).get());
  await assertSucceeds(bobDb.ref(`user_inboxes/${BOB_PID}/${ALICE_PID}`).get());
  await assertFails(carolDb.ref(`direct_chats/${convKey}/messages/dm_1`).get());
  await assertFails(carolDb.ref(`user_inboxes/${BOB_PID}`).get());
  await assertFails(
    carolDb.ref(`direct_chats/${convKey}/messages/dm_inject`).set({
      messageId: "dm_inject",
      senderId: ALICE_PID,
      receiverId: BOB_PID,
      text: "Injected",
    })
  );
});

test("8. Gift transactions, audit logs, and game_daily_stats security", async () => {
  await seedIdentityAndRoles();
  const aliceDb = rtdbFor(ALICE_FB_UID);
  const saDb = rtdbFor(SA_FB_UID);

  // Gift transaction append-only & anti-spoof
  await assertSucceeds(
    aliceDb.ref("gift_transactions/gtx_1").set({
      senderUid: ALICE_PID,
      receiverUid: BOB_PID,
      giftId: "rose",
      diamondAmount: 50,
    })
  );
  await assertFails(aliceDb.ref("gift_transactions/gtx_1/diamondAmount").set(50000));
  await assertFails(aliceDb.ref("gift_transactions/gtx_1").remove());

  // Audit log append-only by active staff matching adminUid
  await assertSucceeds(
    saDb.ref("audit_logs/log_1").set({
      adminUid: SA_FB_UID,
      action: "TEST",
    })
  );
  await assertFails(saDb.ref("audit_logs/log_1").remove());
  await assertFails(aliceDb.ref("audit_logs").get());

  // game_daily_stats readable only by staff, rejects negative numbers
  await assertSucceeds(
    aliceDb.ref("game_daily_stats/2026-12-09").set({
      dateKey: "2026-12-09",
      totalRounds: 1,
      totalWageredDiamonds: 100,
      totalWonDiamonds: 50,
    })
  );
  await assertFails(aliceDb.ref("game_daily_stats/2026-12-09").get());
  await assertSucceeds(saDb.ref("game_daily_stats/2026-12-09").get());
  await assertFails(
    aliceDb.ref("game_daily_stats/2026-12-09").set({
      dateKey: "2026-12-09",
      totalRounds: -5,
      totalWageredDiamonds: 100,
      totalWonDiamonds: 50,
    })
  );
});

test("9. Multi-user follow, followers visibility, user_giveaways, inventory, and app_config", async () => {
  await seedIdentityAndRoles();
  const aliceDb = rtdbFor(ALICE_FB_UID);
  const bobDb = rtdbFor(BOB_FB_UID);
  const carolDb = rtdbFor(CAROL_FB_UID);
  const ownerDb = rtdbFor(OWNER_FB_UID, {
    email: "me.emon016@gmail.com",
    email_verified: true,
    role: "OWNER",
  });

  // Alice follows Bob across both edges + pushes follow notification
  await assertSucceeds(aliceDb.ref(`users/${ALICE_PID}/following/${BOB_PID}`).set(true));
  await assertSucceeds(aliceDb.ref(`users/${BOB_PID}/followers/${ALICE_PID}`).set(true));
  await assertSucceeds(
    aliceDb.ref(`user_notifications/${BOB_PID}/notif_follow_1`).set({
      notifId: "notif_follow_1",
      senderId: ALICE_PID,
      senderUid: ALICE_FB_UID,
      type: "FOLLOW",
      message: "Alice started following you",
      timestamp: Date.now(),
    })
  );

  // Bob can read his followers & notifications; Carol cannot spoof Alice's following or read Bob's private notifications
  await assertSucceeds(bobDb.ref(`users/${BOB_PID}/followers/${ALICE_PID}`).get());
  await assertSucceeds(bobDb.ref(`user_notifications/${BOB_PID}/notif_follow_1`).get());
  await assertFails(carolDb.ref(`users/${ALICE_PID}/following/${BOB_PID}`).set(true));
  await assertFails(carolDb.ref(`user_notifications/${BOB_PID}/notif_follow_1`).get());

  // User giveaways & app_config writable by Owner only, readable by authenticated users
  await assertSucceeds(
    ownerDb.ref(`user_giveaways/${BOB_PID}/GBADGE_1`).set({
      grantId: "GBADGE_1",
      targetType: "USER_BADGE",
      targetUserId: BOB_PID,
      title: "Royal Star",
      isRevoked: false,
    })
  );
  await assertSucceeds(bobDb.ref(`user_giveaways/${BOB_PID}/GBADGE_1`).get());
  await assertSucceeds(aliceDb.ref(`user_giveaways/${BOB_PID}/GBADGE_1`).get());
  await assertFails(
    bobDb.ref(`user_giveaways/${BOB_PID}/GBADGE_FAKE`).set({
      grantId: "GBADGE_FAKE",
      title: "Hacked Badge",
    })
  );

  await assertSucceeds(
    ownerDb.ref("app_config/gift_banner_url").set("https://example.com/banner.webp")
  );
  await assertSucceeds(bobDb.ref("app_config/gift_banner_url").get());
  await assertFails(bobDb.ref("app_config/gift_banner_url").set("https://evil.com/x.png"));

  // Inventory readable/writable by owner user, blocked for third parties
  await assertSucceeds(
    aliceDb.ref(`user_inventory/${ALICE_PID}/frame_neon`).set({
      itemId: "frame_neon",
      category: "FRAME",
      isEquipped: true,
    })
  );
  await assertSucceeds(aliceDb.ref(`user_inventory/${ALICE_PID}/frame_neon`).get());
  await assertFails(bobDb.ref(`user_inventory/${ALICE_PID}/frame_neon`).get());
  await assertFails(
    bobDb.ref(`user_inventory/${ALICE_PID}/frame_evil`).set({
      itemId: "frame_evil",
      category: "FRAME",
    })
  );
});

test("10. user_directory search privacy, deleted room resurrection prevention, and live viewer ID presence", async () => {
  await seedIdentityAndRoles();
  const aliceDb = rtdbFor(ALICE_FB_UID);
  const bobDb = rtdbFor(BOB_FB_UID);

  // Alice updates her user_directory entry; Bob can read/search it; Bob cannot spoof Alice's directory entry
  await assertSucceeds(
    aliceDb.ref(`user_directory/${ALICE_PID}`).set({
      userId: ALICE_PID,
      displayUserId: "880011",
      username: "Alice Star",
      usernameLower: "alice star",
      userLevel: 12,
      firebaseUid: ALICE_FB_UID,
      updatedAt: Date.now(),
    })
  );
  await assertSucceeds(bobDb.ref("user_directory").get());
  await assertFails(
    bobDb.ref(`user_directory/${ALICE_PID}`).set({
      userId: ALICE_PID,
      username: "Hijacked Alice",
      firebaseUid: BOB_FB_UID,
    })
  );

  // Party room delete prevents occupiedCount resurrection; live viewer writes displayUserId cleanly
  await assertSucceeds(
    aliceDb.ref("party_rooms/pr_close_test").set({
      roomId: "pr_close_test",
      hostUid: ALICE_PID,
      hostFirebaseUid: ALICE_FB_UID,
      roomTitle: "Temp Board",
      seatCount: 8,
    })
  );
  await assertSucceeds(aliceDb.ref("party_rooms/pr_close_test").remove());
  await assertFails(bobDb.ref("party_rooms/pr_close_test/occupiedCount").set(1));

  await assertSucceeds(
    aliceDb.ref("live_rooms/lr_view_test").set({
      roomId: "lr_view_test",
      hostUserId: ALICE_PID,
      hostFirebaseUid: ALICE_FB_UID,
      roomTitle: "Alice Stream",
    })
  );
  await assertSucceeds(
    bobDb.ref(`live_rooms/lr_view_test/viewers/${BOB_PID}`).set({
      userId: BOB_PID,
      displayUserId: "770022",
      username: "Bob",
      level: 5,
      rtcUid: 10202,
    })
  );
  await assertSucceeds(aliceDb.ref(`live_rooms/lr_view_test/viewers/${BOB_PID}`).get());
});

test("11. deleted_banner_ids allows Owner write and denies ordinary users", async () => {
  await seedIdentityAndRoles();
  const ownerDb = rtdbFor(OWNER_FB_UID, {
    email: "me.emon016@gmail.com",
    email_verified: true,
    role: "OWNER",
  });
  const aliceDb = rtdbFor(ALICE_FB_UID);

  await assertSucceeds(
    ownerDb.ref("deleted_banner_ids/banner_promo_priya_life").set({
      bannerId: "banner_promo_priya_life",
      deletedAt: Date.now(),
      deletedBy: OWNER_FB_UID,
    })
  );
  await assertSucceeds(aliceDb.ref("deleted_banner_ids/banner_promo_priya_life").get());
  await assertFails(
    aliceDb.ref("deleted_banner_ids/banner_promo_priya_life").set({
      bannerId: "banner_promo_priya_life",
      deletedAt: Date.now(),
      deletedBy: ALICE_FB_UID,
    })
  );
});
