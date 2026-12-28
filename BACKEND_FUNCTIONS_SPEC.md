# PRIYA LIVE — Authoritative Backend Cloud Functions Specification (Firebase v2)

> **Important Billing Notice:** Deploying Firebase Cloud Functions v2 and storing runtime secrets (`AGORA_APP_CERTIFICATE`) requires upgrading your Firebase project to the **Blaze (Pay-as-you-go)** plan.
> **Do NOT deploy these functions until the project is upgraded and you explicitly choose to publish.**

---

## 1. Security Architecture Summary

1. **RTDB Primary (`asia-southeast1` Singapore):**
   Database URL: `https://priya-live-6a824-default-rtdb.asia-southeast1.firebasedatabase.app`
2. **Agora App Certificate Secret Isolation:**
   Store `AGORA_APP_ID` and `AGORA_APP_CERTIFICATE` in Firebase Functions Secret Manager (`defineSecret`), **never** in the Android client APK or `.env`.
3. **Zero-Trust Auth & Claims:**
   Never trust email strings alone. Always verify `request.auth.uid` + `/admin_staff/{uid}` (`status === "ACTIVE"`).

---

## 2. TypeScript Reference Implementation (`functions/src/index.ts`)

```typescript
import { onCall, onRequest, HttpsError } from "firebase-functions/v2/https";
import { onValueWritten } from "firebase-functions/v2/database";
import { defineSecret } from "firebase-functions/params";
import * as admin from "firebase-admin";
import { RtcTokenBuilder, RtcRole } from "agora-token";

admin.initializeApp();

const RTDB_URL =
  process.env.FIREBASE_RTDB_URL || "https://priya-live-6a824-default-rtdb.asia-southeast1.firebasedatabase.app";
const AGORA_APP_ID = defineSecret("AGORA_APP_ID");
const AGORA_APP_CERTIFICATE = defineSecret("AGORA_APP_CERTIFICATE");

const ALLOWED_TXN_TYPES = new Set([
  "OWNER_ALLOCATION",
  "OWNER_ADJUSTMENT",
  "SELLER_DISTRIBUTION",
  "AUTHORIZED_REVERSAL",
]);

function rtdb() {
  return admin.app().database(RTDB_URL);
}

/**
 * 1) Custom Claims Sync whenever /admin_staff/{adminUid} changes.
 */
export const onAdminStaffWrite = onValueWritten(
  {
    ref: "/admin_staff/{adminUid}",
    region: "asia-southeast1",
  },
  async (event) => {
    const adminUid = event.params.adminUid;
    const afterVal = event.data.after.val();
    if (!afterVal || afterVal.status !== "ACTIVE") {
      await admin.auth().setCustomUserClaims(adminUid, {
        role: null,
        staffStatus: afterVal?.status || "REVOKED",
      });
      return;
    }
    await admin.auth().setCustomUserClaims(adminUid, {
      role: afterVal.role,
      assignedCountry: afterVal.assignedCountry || "GLOBAL",
      staffStatus: "ACTIVE",
    });
  }
);

/**
 * 2) Agora RTC Token Generator Endpoint (HTTPS POST + Firebase ID Token + App Check)
 * Matches Android DefaultAgoraTokenProvider contract:
 * Request JSON:  { channelId, rtcUid, role: "BROADCASTER"|"AUDIENCE", firebaseUid, appUserId }
 * Response JSON: { token, expiresAtEpochSec }
 */
export const generateAgoraToken = onRequest(
  {
    region: "asia-southeast1",
    secrets: [AGORA_APP_ID, AGORA_APP_CERTIFICATE],
    cors: true,
  },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    const authHeader = req.headers.authorization || "";
    const idToken = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
    if (!idToken) {
      res.status(401).json({ error: "Missing Firebase ID token" });
      return;
    }

    // Verify Firebase App Check when enforced
    const appCheckToken = req.header("X-Firebase-AppCheck");
    if (appCheckToken) {
      await admin.appCheck().verifyToken(appCheckToken);
    }

    const decoded = await admin.auth().verifyIdToken(idToken);
    const firebaseUid = decoded.uid;

    const { channelId, rtcUid, role } = req.body || {};
    const parsedRtcUid = Number(rtcUid);
    if (
      typeof channelId !== "string" ||
      !channelId.trim() ||
      !Number.isInteger(parsedRtcUid) ||
      parsedRtcUid <= 0
    ) {
      res.status(400).json({ error: "Invalid channelId or rtcUid" });
      return;
    }

    // Check user ban status via uid_map -> users
    const db = rtdb();
    const uidSnap = await db.ref(`uid_map/${firebaseUid}`).get();
    const appUserId = uidSnap.child("userId").val();
    if (appUserId) {
      const userSnap = await db.ref(`users/${appUserId}`).get();
      if (userSnap.child("isBanned").val() === true) {
        res.status(403).json({ error: "Account is banned from RTC channels" });
        return;
      }
    }

    const ttlSeconds = 3600;
    const nowEpoch = Math.floor(Date.now() / 1000);
    const privilegeExpiredTs = nowEpoch + ttlSeconds;
    const agoraRole =
      role === "BROADCASTER" ? RtcRole.PUBLISHER : RtcRole.SUBSCRIBER;

    const token = RtcTokenBuilder.buildTokenWithUid(
      AGORA_APP_ID.value(),
      AGORA_APP_CERTIFICATE.value(),
      channelId.trim(),
      parsedRtcUid,
      agoraRole,
      privilegeExpiredTs,
      privilegeExpiredTs
    );

    res.status(200).json({
      token,
      expiresAtEpochSec: privilegeExpiredTs,
    });
  }
);

/**
 * 3) Atomic Seller Stock Allocation (OWNER / SUPER_ADMIN -> DIAMOND_SELLER or COIN_SELLER)
 */
export const allocateSellerStock = onCall(
  { region: "asia-southeast1" },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Login required");
    const db = rtdb();
    const actorUid = request.auth.uid;
    const actorSnap = await db.ref(`admin_staff/${actorUid}`).get();
    const actor = actorSnap.val();
    if (!actor || actor.status !== "ACTIVE" || !["OWNER", "SUPER_ADMIN"].includes(actor.role)) {
      throw new HttpsError("permission-denied", "Only active OWNER or SUPER_ADMIN may allocate stock");
    }

    const { sellerUid, currency, amount, requestId, reason } = request.data || {};
    const qty = Number(amount);
    if (!sellerUid || !["DIAMOND", "COIN"].includes(currency) || !Number.isInteger(qty) || qty <= 0 || !requestId) {
      throw new HttpsError("invalid-argument", "Invalid sellerUid, currency, amount, or requestId");
    }

    const idemRef = db.ref(`wallet_idempotency/${requestId}`);
    const idemExists = (await idemRef.get()).exists();
    if (idemExists) {
      throw new HttpsError("already-exists", `Duplicate requestId: ${requestId}`);
    }

    const sellerPath = currency === "DIAMOND" ? `diamond_sellers/${sellerUid}` : `coin_sellers/${sellerUid}`;
    const txnPath = currency === "DIAMOND" ? "diamond_transactions" : "coin_transactions";

    const txRes = await db.ref(sellerPath).transaction((cur) => {
      if (!cur || cur.status !== "ACTIVE") return;
      cur.receivedTotal = Number(cur.receivedTotal || 0) + qty;
      cur.remainingBalance = Number(cur.remainingBalance || 0) + qty;
      cur.updatedAt = Date.now();
      return cur;
    });
    if (!txRes.committed) {
      throw new HttpsError("failed-precondition", "Seller account missing or inactive");
    }

    const txnId = `TXN-${Date.now()}-${Math.random().toString(36).slice(2, 8).toUpperCase()}`;
    await db.ref(`${txnPath}/${txnId}`).set({
      transactionId: txnId,
      requestId,
      sellerUid,
      receiverUid: sellerUid,
      currency,
      amount: qty,
      type: "OWNER_ALLOCATION",
      reason: String(reason || "Owner stock allocation"),
      timestamp: Date.now(),
    });
    await idemRef.set({ requestId, txnId, createdAt: Date.now() });
    return { ok: true, transactionId: txnId };
  }
);

/**
 * 4) Atomic Seller -> User Distribution (Strictly currency-isolated)
 */
export const distributeFromSeller = onCall(
  { region: "asia-southeast1" },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Login required");
    const db = rtdb();
    const actorUid = request.auth.uid;
    const actorSnap = await db.ref(`admin_staff/${actorUid}`).get();
    const actor = actorSnap.val();
    if (!actor || actor.status !== "ACTIVE") {
      throw new HttpsError("permission-denied", "Staff account inactive");
    }

    const { sellerUid, targetUserId, currency, amount, requestId, reason } = request.data || {};
    const qty = Number(amount);
    if (!sellerUid || !targetUserId || !["DIAMOND", "COIN"].includes(currency) || !Number.isInteger(qty) || qty <= 0 || !requestId) {
      throw new HttpsError("invalid-argument", "Invalid distribution parameters");
    }

    const requiredSellerRole = currency === "DIAMOND" ? "DIAMOND_SELLER" : "COIN_SELLER";
    const isOwner = actor.role === "OWNER" || actor.role === "SUPER_ADMIN";
    if (!isOwner && !(actor.role === requiredSellerRole && actorUid === sellerUid)) {
      throw new HttpsError("permission-denied", `Unauthorized for ${currency} seller distribution`);
    }

    const idemRef = db.ref(`wallet_idempotency/${requestId}`);
    if ((await idemRef.get()).exists()) {
      throw new HttpsError("already-exists", `Duplicate requestId: ${requestId}`);
    }

    const sellerPath = currency === "DIAMOND" ? `diamond_sellers/${sellerUid}` : `coin_sellers/${sellerUid}`;
    const userField = currency === "DIAMOND" ? "diamonds" : "coins";
    const txnPath = currency === "DIAMOND" ? "diamond_transactions" : "coin_transactions";

    const debit = await db.ref(sellerPath).transaction((cur) => {
      if (!cur || cur.status !== "ACTIVE" || Number(cur.remainingBalance || 0) < qty) return;
      cur.remainingBalance = Number(cur.remainingBalance) - qty;
      cur.distributedTotal = Number(cur.distributedTotal || 0) + qty;
      cur.updatedAt = Date.now();
      return cur;
    });
    if (!debit.committed) {
      throw new HttpsError("failed-precondition", "Insufficient seller balance or inactive seller");
    }

    await db.ref(`users/${targetUserId}/${userField}`).transaction((bal) => Number(bal || 0) + qty);

    const txnId = `TXN-${Date.now()}-${Math.random().toString(36).slice(2, 8).toUpperCase()}`;
    await db.ref(`${txnPath}/${txnId}`).set({
      transactionId: txnId,
      requestId,
      sellerUid,
      receiverUid: targetUserId,
      currency,
      amount: qty,
      type: "SELLER_DISTRIBUTION",
      reason: String(reason || "Seller distribution"),
      timestamp: Date.now(),
    });
    await idemRef.set({ requestId, txnId, createdAt: Date.now() });
    return { ok: true, transactionId: txnId };
  }
);

/**
 * 5) Owner Wallet Adjustment & Authorized Reversal
 */
export const ownerAdjustWallet = onCall(
  { region: "asia-southeast1" },
  async (request) => {
    if (!request.auth) throw new HttpsError("unauthenticated", "Login required");
    const db = rtdb();
    const actorUid = request.auth.uid;
    const actor = (await db.ref(`admin_staff/${actorUid}`).get()).val();
    if (!actor || actor.status !== "ACTIVE" || !["OWNER", "SUPER_ADMIN"].includes(actor.role)) {
      throw new HttpsError("permission-denied", "OWNER or SUPER_ADMIN required");
    }

    const { targetUserId, currency, delta, type, requestId, reason } = request.data || {};
    const parsedDelta = Number(delta);
    if (
      !targetUserId ||
      !["DIAMOND", "COIN"].includes(currency) ||
      !Number.isInteger(parsedDelta) ||
      parsedDelta === 0 ||
      !ALLOWED_TXN_TYPES.has(type) ||
      !requestId
    ) {
      throw new HttpsError("invalid-argument", "Invalid adjustment payload");
    }

    const idemRef = db.ref(`wallet_idempotency/${requestId}`);
    if ((await idemRef.get()).exists()) {
      throw new HttpsError("already-exists", `Duplicate requestId: ${requestId}`);
    }

    const field = currency === "DIAMOND" ? "diamonds" : "coins";
    const creditRes = await db.ref(`users/${targetUserId}/${field}`).transaction((bal) => {
      const next = Number(bal || 0) + parsedDelta;
      if (next < 0) return;
      return next;
    });
    if (!creditRes.committed) {
      throw new HttpsError("failed-precondition", "Resulting balance cannot be negative");
    }

    const txnPath = currency === "DIAMOND" ? "diamond_transactions" : "coin_transactions";
    const txnId = `TXN-${Date.now()}-${Math.random().toString(36).slice(2, 8).toUpperCase()}`;
    await db.ref(`${txnPath}/${txnId}`).set({
      transactionId: txnId,
      requestId,
      sellerUid: actorUid,
      receiverUid: targetUserId,
      currency,
      amount: Math.abs(parsedDelta),
      type,
      reason: String(reason || "Owner wallet adjustment"),
      timestamp: Date.now(),
    });
    await idemRef.set({ requestId, txnId, createdAt: Date.now() });
    return { ok: true, transactionId: txnId };
  }
);
```
