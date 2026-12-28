const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const OWNER_UID = "adm_owner_01";
const OWNER_EMAIL = "owner@example.com";
const SA_UID = "adm_sa_01";
const BD_MGR_UID = "staff_bd_mgr_01";
const AGENCY_ADMIN_UID = "staff_agency_01";
const DIAMOND_SELLER_UID = "staff_dseller_01";
const COIN_SELLER_UID = "staff_cseller_01";
const OFFICIAL_ROOM_UID = "staff_offroom_01";
const CS_ROOM_UID = "staff_csroom_01";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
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
    await testEnv.clearFirestore();
  }
});

// Helper to seed active staff documents using disabled security rules
async function seedStaff(uid, role, country = "Bangladesh", agencyId = "") {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("admin_staff").doc(uid).set({
      adminUid: uid,
      role,
      assignedCountry: country,
      assignedAgencyId: agencyId,
      status: "ACTIVE",
      updatedAt: Date.now(),
    });
  });
}

// -----------------------------------------------------------------------------
// 1. User Profiles & Protected Financial Balances
// -----------------------------------------------------------------------------
test("Unauthenticated user: cannot read or write user profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set({ username: "Hacker" }));
});

test("Authenticated user: can create and read public profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice",
      gender: "Female",
      country: "Bangladesh",
      countryFlag: "🇧🇩",
      bio: "Hello Priya Live!",
      coins: 100,
      diamonds: 50,
      beans: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Protected Account Data: Ordinary user CANNOT modify another user's role or another user's profile fields", async () => {
  const now = new Date();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice",
      gender: "Female",
      country: "Bangladesh",
      countryFlag: "🇧🇩",
      coins: 500,
      diamonds: 200,
      role: "USER",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "OWNER",
      updatedAt: new Date(),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(),
    })
  );
});

// -----------------------------------------------------------------------------
// 2. Party Rooms & Official / CS Official Rooms Separation
// -----------------------------------------------------------------------------
test("PartyRoom: Host can create room, connected users can read, invalid seatCount rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date();
  const roomRef = aliceDb.collection("party_rooms").doc("party_room_alice_123");

  await assertSucceeds(
    roomRef.set({
      roomId: "party_room_alice_123",
      hostUid: ALICE_UID,
      roomTitle: "Alice's Party Room",
      seatCount: 12,
      isLocked: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("party_rooms").doc("party_room_alice_123").get());
  await assertSucceeds(roomRef.update({ seatCount: 16, updatedAt: new Date() }));

  // Invalid seat count (e.g. 99) rejected
  await assertFails(
    bobDb.collection("party_rooms").doc("party_room_bad").set({
      roomId: "party_room_bad",
      hostUid: BOB_UID,
      roomTitle: "Bad",
      seatCount: 99,
      isLocked: false,
    })
  );
});

test("Official Room vs CS Official Room permissions are strictly separated", async () => {
  await seedStaff(OFFICIAL_ROOM_UID, "OFFICIAL_ROOM", "Bangladesh");
  await seedStaff(CS_ROOM_UID, "CS_OFFICIAL_ROOM", "Bangladesh");

  const offDb = testEnv.authenticatedContext(OFFICIAL_ROOM_UID).firestore();
  const csDb = testEnv.authenticatedContext(CS_ROOM_UID).firestore();

  await assertSucceeds(
    offDb.collection("official_rooms").doc("OFF_01").set({
      roomId: "OFF_01",
      roomTitle: "Priya Live Official Gala",
    })
  );
  await assertFails(
    offDb.collection("cs_official_rooms").doc("CS_01").set({
      roomId: "CS_01",
      roomTitle: "CS Room Hijack",
    })
  );

  await assertSucceeds(
    csDb.collection("cs_official_rooms").doc("CS_01").set({
      roomId: "CS_01",
      roomTitle: "24/7 BD Support",
    })
  );
  await assertFails(
    csDb.collection("official_rooms").doc("OFF_02").set({
      roomId: "OFF_02",
      roomTitle: "Official Room Hijack",
    })
  );
});

// -----------------------------------------------------------------------------
// 3. Role & Staff Management + Anti-Privilege Escalation (17 Roles)
// -----------------------------------------------------------------------------
test("Owner & Super Admin RBAC: Anti-privilege-escalation and self-edit prevention", async () => {
  await seedStaff(SA_UID, "SUPER_ADMIN", "GLOBAL");
  const ownerDb = testEnv.authenticatedContext("uid_real_owner", {
    email: OWNER_EMAIL,
    email_verified: true,
    role: "OWNER",
  }).firestore();
  const saDb = testEnv.authenticatedContext(SA_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Owner can assign ANY of the 17 roles including BEST_AGENCY_TOP_ONE & DIAMOND_SELLER
  await assertSucceeds(
    ownerDb.collection("admin_staff").doc("staff_best_01").set({
      adminUid: "staff_best_01",
      role: "BEST_AGENCY_TOP_ONE",
      assignedCountry: "Bangladesh",
      status: "ACTIVE",
    })
  );
  await assertSucceeds(
    ownerDb.collection("admin_staff").doc(DIAMOND_SELLER_UID).set({
      adminUid: DIAMOND_SELLER_UID,
      role: "DIAMOND_SELLER",
      assignedCountry: "Bangladesh",
      status: "ACTIVE",
    })
  );

  // Super Admin can assign BD_MANAGER
  await assertSucceeds(
    saDb.collection("admin_staff").doc(BD_MGR_UID).set({
      adminUid: BD_MGR_UID,
      role: "BD_MANAGER",
      assignedCountry: "Bangladesh",
      status: "ACTIVE",
    })
  );

  // Super Admin CANNOT promote someone to OWNER or SUPER_ADMIN
  await assertFails(
    saDb.collection("admin_staff").doc("staff_escalate").set({
      adminUid: "staff_escalate",
      role: "OWNER",
      status: "ACTIVE",
    })
  );

  // Staff CANNOT edit their own admin_staff document
  await assertFails(
    saDb.collection("admin_staff").doc(SA_UID).update({ role: "OWNER" })
  );

  // Ordinary user cannot assign roles
  await assertFails(
    bobDb.collection("admin_staff").doc("hacker_01").set({
      adminUid: "hacker_01",
      role: "ADMIN",
      status: "ACTIVE",
    })
  );

  // Invalid role string blocked
  await assertFails(
    ownerDb.collection("admin_staff").doc("bad_role").set({
      adminUid: "bad_role",
      role: "GOD_MODE",
      status: "ACTIVE",
    })
  );
});

// -----------------------------------------------------------------------------
// 4. Country Isolation & Agency Admin Scope
// -----------------------------------------------------------------------------
test("Country Scoping & Agency Isolation: BD Manager restricted to Bangladesh; Agency Admin to own agency", async () => {
  await seedStaff(BD_MGR_UID, "BD_MANAGER", "Bangladesh");
  await seedStaff(AGENCY_ADMIN_UID, "AGENCY_ADMIN", "Bangladesh", "AG-DHAKA-PRIME");

  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("agencies").doc("AG-DHAKA-PRIME").set({
      agencyId: "AG-DHAKA-PRIME",
      agencyName: "Dhaka Prime",
      ownerUid: ALICE_UID,
      country: "Bangladesh",
      status: "ACTIVE",
    });
    await context.firestore().collection("agencies").doc("AG-DELHI-STAR").set({
      agencyId: "AG-DELHI-STAR",
      agencyName: "Delhi Star",
      ownerUid: BOB_UID,
      country: "India",
      status: "ACTIVE",
    });
  });

  const bdMgrDb = testEnv.authenticatedContext(BD_MGR_UID).firestore();
  const agAdminDb = testEnv.authenticatedContext(AGENCY_ADMIN_UID).firestore();

  // BD Manager can update Bangladesh agency
  await assertSucceeds(
    bdMgrDb.collection("agencies").doc("AG-DHAKA-PRIME").update({ status: "SUSPENDED" })
  );
  // BD Manager CANNOT update India agency
  await assertFails(
    bdMgrDb.collection("agencies").doc("AG-DELHI-STAR").update({ status: "SUSPENDED" })
  );

  // Agency Admin can add host to own agency, blocked from other agency
  await assertSucceeds(
    agAdminDb.collection("agencies").doc("AG-DHAKA-PRIME").collection("hosts").doc("h1").set({
      hostId: "h1",
      name: "Host Priya",
    })
  );
  await assertFails(
    agAdminDb.collection("agencies").doc("AG-DELHI-STAR").update({ agencyName: "Hijacked" })
  );
});

// -----------------------------------------------------------------------------
// 5. Diamond Seller vs Coin Seller Separation & Immutable Financial Ledgers
// -----------------------------------------------------------------------------
test("Seller Separation & Immutable Ledgers: Diamond Seller vs Coin Seller cannot cross currencies or mutate ledgers", async () => {
  await seedStaff(DIAMOND_SELLER_UID, "DIAMOND_SELLER", "Bangladesh");
  await seedStaff(COIN_SELLER_UID, "COIN_SELLER", "Bangladesh");

  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "Alice",
      diamonds: 100,
      coins: 500,
    });
    await context.firestore().collection("diamond_sellers").doc(DIAMOND_SELLER_UID).set({
      sellerUid: DIAMOND_SELLER_UID,
      currency: "DIAMOND",
      receivedTotal: 50000,
      distributedTotal: 0,
      remainingBalance: 50000,
      status: "ACTIVE",
    });
    await context.firestore().collection("coin_sellers").doc(COIN_SELLER_UID).set({
      sellerUid: COIN_SELLER_UID,
      currency: "COIN",
      receivedTotal: 100000,
      distributedTotal: 0,
      remainingBalance: 100000,
      status: "ACTIVE",
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, { role: "OWNER" }).firestore();
  const dSellerDb = testEnv.authenticatedContext(DIAMOND_SELLER_UID).firestore();
  const cSellerDb = testEnv.authenticatedContext(COIN_SELLER_UID).firestore();

  // Diamond Seller can deduct own diamond stock & credit user diamonds
  await assertSucceeds(
    dSellerDb.collection("diamond_sellers").doc(DIAMOND_SELLER_UID).update({
      remainingBalance: 45000,
      distributedTotal: 5000,
    })
  );
  await assertSucceeds(
    dSellerDb.collection("users").doc(ALICE_UID).update({
      diamonds: 5100,
      updatedAt: new Date(),
    })
  );
  await assertSucceeds(
    dSellerDb.collection("diamond_transactions").doc("DTX_1").set({
      transactionId: "DTX_1",
      requestId: "req_1",
      sellerUid: DIAMOND_SELLER_UID,
      receiverUid: ALICE_UID,
      currency: "DIAMOND",
      amount: 5000,
      timestamp: Date.now(),
    })
  );

  // Diamond Seller CANNOT mint extra balance for self or touch COIN ledgers or user coins
  await assertFails(
    dSellerDb.collection("diamond_sellers").doc(DIAMOND_SELLER_UID).update({
      remainingBalance: 999999,
    })
  );
  await assertFails(
    dSellerDb.collection("coin_sellers").doc(COIN_SELLER_UID).update({
      remainingBalance: 90000,
    })
  );
  await assertFails(
    dSellerDb.collection("users").doc(ALICE_UID).update({
      coins: 50000,
      updatedAt: new Date(),
    })
  );

  // Coin Seller can send COINS but CANNOT touch DIAMONDS
  await assertSucceeds(
    cSellerDb.collection("coin_transactions").doc("CTX_1").set({
      transactionId: "CTX_1",
      requestId: "req_2",
      sellerUid: COIN_SELLER_UID,
      receiverUid: ALICE_UID,
      currency: "COIN",
      amount: 2000,
      timestamp: Date.now(),
    })
  );
  await assertFails(
    cSellerDb.collection("diamond_transactions").doc("DTX_FAKE").set({
      transactionId: "DTX_FAKE",
      sellerUid: COIN_SELLER_UID,
      currency: "DIAMOND",
      amount: 1000,
    })
  );

  // Owner creates immutable payment record; updates/deletes are blocked
  await assertSucceeds(
    ownerDb.collection("payments").doc("PAY_1").set({
      paymentId: "PAY_1",
      targetUid: DIAMOND_SELLER_UID,
      amount: 50000,
      currency: "BDT",
      status: "SUCCESSFUL",
      timestamp: Date.now(),
    })
  );
  await assertFails(ownerDb.collection("payments").doc("PAY_1").update({ amount: 0 }));
  await assertFails(ownerDb.collection("diamond_transactions").doc("DTX_1").delete());
});

// -----------------------------------------------------------------------------
// 6. Virtual Gifts & Security Audit Logs
// -----------------------------------------------------------------------------
test("Gift Transaction & Audit Logs: Immutable and anti-spoof", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(OWNER_UID, { role: "OWNER", admin: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("gift_transactions").doc("txn_001").set({
      transactionId: "txn_001",
      senderUid: ALICE_UID,
      receiverUid: BOB_UID,
      giftId: "gift_rose_01",
      diamondAmount: 100,
      timestamp: Date.now(),
    })
  );
  await assertFails(aliceDb.collection("gift_transactions").doc("txn_001").delete());
  await assertFails(bobDb.collection("audit_logs").doc("LOG-001").get());
  await assertSucceeds(
    adminDb.collection("audit_logs").doc("LOG-001").set({
      logId: "LOG-001",
      adminRole: "OWNER",
      adminUid: OWNER_UID,
      action: "BAN_USER",
      targetEntity: "usr_spammer",
      timestamp: Date.now(),
    })
  );
  await assertFails(adminDb.collection("audit_logs").doc("LOG-001").delete());
});
