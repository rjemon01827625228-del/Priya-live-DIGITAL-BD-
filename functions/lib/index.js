"use strict";
var __createBinding = (this && this.__createBinding) || (Object.create ? (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    var desc = Object.getOwnPropertyDescriptor(m, k);
    if (!desc || ("get" in desc ? !m.__esModule : desc.writable || desc.configurable)) {
      desc = { enumerable: true, get: function() { return m[k]; } };
    }
    Object.defineProperty(o, k2, desc);
}) : (function(o, m, k, k2) {
    if (k2 === undefined) k2 = k;
    o[k2] = m[k];
}));
var __setModuleDefault = (this && this.__setModuleDefault) || (Object.create ? (function(o, v) {
    Object.defineProperty(o, "default", { enumerable: true, value: v });
}) : function(o, v) {
    o["default"] = v;
});
var __importStar = (this && this.__importStar) || (function () {
    var ownKeys = function(o) {
        ownKeys = Object.getOwnPropertyNames || function (o) {
            var ar = [];
            for (var k in o) if (Object.prototype.hasOwnProperty.call(o, k)) ar[ar.length] = k;
            return ar;
        };
        return ownKeys(o);
    };
    return function (mod) {
        if (mod && mod.__esModule) return mod;
        var result = {};
        if (mod != null) for (var k = ownKeys(mod), i = 0; i < k.length; i++) if (k[i] !== "default") __createBinding(result, mod, k[i]);
        __setModuleDefault(result, mod);
        return result;
    };
})();
Object.defineProperty(exports, "__esModule", { value: true });
exports.ownerAdjustWallet = exports.distributeFromSeller = exports.allocateSellerStock = exports.grantOwnerReward = exports.exchangeBeansToDiamonds = exports.purchaseStoreItem = exports.sendRoomGift = exports.generateAgoraToken = exports.onAdminStaffWrite = void 0;
const https_1 = require("firebase-functions/v2/https");
const database_1 = require("firebase-functions/v2/database");
const params_1 = require("firebase-functions/params");
const admin = __importStar(require("firebase-admin"));
const agora_token_1 = require("agora-token");
admin.initializeApp();
const RTDB_URL = process.env.FIREBASE_RTDB_URL ||
    "https://priya-live-6a824-default-rtdb.asia-southeast1.firebasedatabase.app";
const AGORA_APP_ID = (0, params_1.defineSecret)("AGORA_APP_ID");
const AGORA_APP_CERTIFICATE = (0, params_1.defineSecret)("AGORA_APP_CERTIFICATE");
const OWNER_EMAIL = "me.emon016@gmail.com";
const ALLOWED_TXN_TYPES = new Set([
    "OWNER_ALLOCATION",
    "OWNER_ADJUSTMENT",
    "SELLER_DISTRIBUTION",
    "AUTHORIZED_REVERSAL",
]);
function rtdb() {
    return admin.app().database(RTDB_URL);
}
function calcLevelFromExp(exp) {
    if (exp < 1000)
        return 1;
    if (exp >= 50_000_000)
        return 50;
    const approx = Math.floor(Math.log10(Math.max(exp, 1000) / 1000) * 10) + 1;
    return Math.max(1, Math.min(50, approx));
}
async function verifyBearerUser(req) {
    const authHeader = String(req.headers?.authorization || "");
    const idToken = authHeader.startsWith("Bearer ") ? authHeader.slice(7).trim() : "";
    if (!idToken) {
        throw new https_1.HttpsError("unauthenticated", "Missing Firebase ID token");
    }
    const appCheckToken = typeof req.header === "function" ? req.header("X-Firebase-AppCheck") : undefined;
    if (appCheckToken) {
        await admin.appCheck().verifyToken(appCheckToken);
    }
    return admin.auth().verifyIdToken(idToken);
}
async function resolveUserPid(db, firebaseUid, explicitPid) {
    const mapped = (await db.ref(`uid_map/${firebaseUid}/userId`).get()).val();
    if (typeof mapped === "string" && mapped.trim().length > 0) {
        return mapped.trim();
    }
    if (explicitPid && explicitPid.trim().length > 0) {
        const clean = explicitPid.trim();
        const userFb = (await db.ref(`users/${clean}/firebaseUid`).get()).val();
        if (userFb === firebaseUid)
            return clean;
    }
    return "";
}
async function isPrivilegedStaff(db, decoded, allowedRoles) {
    if (decoded.email === OWNER_EMAIL && decoded.email_verified === true)
        return true;
    if (typeof decoded.role === "string" && allowedRoles.includes(decoded.role))
        return true;
    const staffSnap = await db.ref(`admin_staff/${decoded.uid}`).get();
    const staff = staffSnap.val();
    return Boolean(staff && staff.status === "ACTIVE" && allowedRoles.includes(String(staff.role || "")));
}
/**
 * 1) Custom Claims Sync whenever /admin_staff/{adminUid} changes.
 */
exports.onAdminStaffWrite = (0, database_1.onValueWritten)({
    ref: "/admin_staff/{adminUid}",
    region: "asia-southeast1",
}, async (event) => {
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
});
/**
 * 2) Agora RTC Token Generator Endpoint (HTTPS POST + Firebase ID Token + App Check)
 */
exports.generateAgoraToken = (0, https_1.onRequest)({
    region: "asia-southeast1",
    secrets: [AGORA_APP_ID, AGORA_APP_CERTIFICATE],
    cors: true,
}, async (req, res) => {
    if (req.method !== "POST") {
        res.status(405).json({ error: "Method not allowed" });
        return;
    }
    try {
        const decoded = await verifyBearerUser(req);
        const firebaseUid = decoded.uid;
        const body = req.body || {};
        const channelId = String(body.channelId || body.channelName || "").trim();
        const parsedRtcUid = Number(body.rtcUid ?? body.uid);
        const rawRole = String(body.role || "audience").trim().toUpperCase();
        if (!channelId || !Number.isInteger(parsedRtcUid) || parsedRtcUid <= 0) {
            res.status(400).json({ error: "Invalid channelId or rtcUid" });
            return;
        }
        const db = rtdb();
        const appUserId = await resolveUserPid(db, firebaseUid, String(body.appUserId || ""));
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
        const agoraRole = rawRole === "BROADCASTER" || rawRole === "PUBLISHER"
            ? agora_token_1.RtcRole.PUBLISHER
            : agora_token_1.RtcRole.SUBSCRIBER;
        const token = agora_token_1.RtcTokenBuilder.buildTokenWithUid(AGORA_APP_ID.value(), AGORA_APP_CERTIFICATE.value(), channelId, parsedRtcUid, agoraRole, privilegeExpiredTs, privilegeExpiredTs);
        res.status(200).json({
            token,
            expiresAt: privilegeExpiredTs,
            expiresAtEpochSec: privilegeExpiredTs,
        });
    }
    catch (err) {
        const code = err?.code === "unauthenticated" ? 401 : 500;
        res.status(code).json({ error: err?.message || "Failed to generate token" });
    }
});
/**
 * 3) Atomic Room Gift Transaction (Sender Diamonds -> Recipient Beans (2x) + EXP + Room Score)
 */
exports.sendRoomGift = (0, https_1.onRequest)({
    region: "asia-southeast1",
    cors: true,
}, async (req, res) => {
    if (req.method !== "POST") {
        res.status(405).json({ error: "Method not allowed" });
        return;
    }
    try {
        const decoded = await verifyBearerUser(req);
        const db = rtdb();
        const { requestId, roomId, isPartyRoom, recipientId, giftId, giftName, emoji, thumbAssetPath, videoUri, quantity, totalDiamonds, senderUserId, } = req.body || {};
        const senderPid = await resolveUserPid(db, decoded.uid, String(senderUserId || ""));
        const cleanRecipient = String(recipientId || "").trim();
        const cleanRoomId = String(roomId || "").trim();
        const qty = Math.max(1, Math.floor(Number(quantity || 1)));
        const cost = Math.floor(Number(totalDiamonds || 0));
        const cleanReqId = String(requestId || "").trim();
        if (!senderPid || !cleanRecipient || !cleanRoomId || !cleanReqId || cost <= 0) {
            res.status(400).json({ error: "Invalid gift transaction payload" });
            return;
        }
        const idemRef = db.ref(`wallet_idempotency/${cleanReqId}`);
        if ((await idemRef.get()).exists()) {
            res.status(409).json({ error: "Duplicate gift requestId" });
            return;
        }
        const senderRef = db.ref(`users/${senderPid}`);
        const debitRes = await senderRef.transaction((cur) => {
            if (!cur)
                return;
            const currentDiamonds = Number(cur.diamonds || 0);
            if (currentDiamonds < cost)
                return;
            const nextExp = Number(cur.giftingExp || 0) + cost;
            cur.diamonds = currentDiamonds - cost;
            cur.giftingExp = nextExp;
            cur.userLevel = calcLevelFromExp(nextExp);
            cur.updatedAt = Date.now();
            return cur;
        });
        if (!debitRes.committed) {
            res.status(400).json({ error: "Insufficient diamonds" });
            return;
        }
        const earnedBeans = cost * 2;
        const recipientRef = db.ref(`users/${cleanRecipient}/beans`);
        const creditRes = await recipientRef.transaction((bal) => Number(bal || 0) + earnedBeans);
        const roomBase = isPartyRoom ? "party_rooms" : "live_rooms";
        const scoreField = isPartyRoom ? "coinPool" : "heartScore";
        await db.ref(`${roomBase}/${cleanRoomId}/${scoreField}`).transaction((s) => Number(s || 0) + cost);
        const now = Date.now();
        const txnId = `GTX-${now}-${Math.random().toString(36).slice(2, 8).toUpperCase()}`;
        await db.ref(`gift_transactions/${txnId}`).set({
            transactionId: txnId,
            requestId: cleanReqId,
            senderUid: senderPid,
            receiverUid: cleanRecipient,
            giftId: String(giftId || "gift"),
            giftName: String(giftName || "Gift"),
            quantity: qty,
            diamondAmount: cost,
            earnedBeans,
            roomId: cleanRoomId,
            isPartyRoom: Boolean(isPartyRoom),
            timestamp: now,
        });
        const senderSnap = await senderRef.get();
        const senderName = String(senderSnap.child("username").val() || `User_${senderPid}`);
        const recipientName = String((await db.ref(`users/${cleanRecipient}/username`).get()).val() || `User_${cleanRecipient}`);
        const eventId = `gev_${now}_${senderPid}`;
        await db.ref(`${roomBase}/${cleanRoomId}/gift_events/${eventId}`).set({
            eventId,
            senderId: senderPid,
            senderName,
            recipientId: cleanRecipient,
            recipientName,
            giftId: String(giftId || "gift"),
            giftName: String(giftName || "Gift"),
            emoji: String(emoji || "🎁"),
            thumbAssetPath: String(thumbAssetPath || ""),
            videoUri: String(videoUri || ""),
            quantity: qty,
            totalDiamonds: cost,
            createdAtMs: now,
        });
        await idemRef.set({ requestId: cleanReqId, txnId, createdAt: now });
        res.status(200).json({
            ok: true,
            transactionId: txnId,
            eventId,
            newSenderDiamonds: Number(debitRes.snapshot.child("diamonds").val() || 0),
            newSenderExp: Number(debitRes.snapshot.child("giftingExp").val() || 0),
            newRecipientBeans: Number(creditRes.snapshot.val() || 0),
        });
    }
    catch (err) {
        const code = err?.code === "unauthenticated" ? 401 : 500;
        res.status(code).json({ error: err?.message || "Gift transaction failed" });
    }
});
/**
 * 4) Atomic Store Purchase / Gift / Extend Endpoint
 */
exports.purchaseStoreItem = (0, https_1.onRequest)({
    region: "asia-southeast1",
    cors: true,
}, async (req, res) => {
    if (req.method !== "POST") {
        res.status(405).json({ error: "Method not allowed" });
        return;
    }
    try {
        const decoded = await verifyBearerUser(req);
        const db = rtdb();
        const { requestId, buyerUserId, recipientUserId, itemId, itemName, category, priceDiamonds, durationDays, autoEquip, } = req.body || {};
        const buyerPid = await resolveUserPid(db, decoded.uid, String(buyerUserId || ""));
        const targetPid = String(recipientUserId || buyerPid).trim();
        const cleanItemId = String(itemId || "").trim();
        const cleanCategory = String(category || "FRAME").trim().toUpperCase();
        const cost = Math.max(0, Math.floor(Number(priceDiamonds || 0)));
        const cleanReqId = String(requestId || "").trim();
        const days = Number(durationDays ?? 7);
        if (!buyerPid || !targetPid || !cleanItemId || !cleanReqId) {
            res.status(400).json({ error: "Invalid store purchase request" });
            return;
        }
        const idemRef = db.ref(`wallet_idempotency/${cleanReqId}`);
        if ((await idemRef.get()).exists()) {
            res.status(409).json({ error: "Duplicate store requestId" });
            return;
        }
        let remainingDiamonds = Number((await db.ref(`users/${buyerPid}/diamonds`).get()).val() || 0);
        if (cost > 0) {
            const debit = await db.ref(`users/${buyerPid}/diamonds`).transaction((bal) => {
                const cur = Number(bal || 0);
                if (cur < cost)
                    return;
                return cur - cost;
            });
            if (!debit.committed) {
                res.status(400).json({ error: "Insufficient diamonds" });
                return;
            }
            remainingDiamonds = Number(debit.snapshot.val() || 0);
        }
        const now = Date.now();
        const expiryTimestamp = days <= 0 ? -1 : now + days * 86_400_000;
        const shouldEquip = Boolean(autoEquip);
        await db.ref(`user_inventory/${targetPid}/${cleanItemId}`).set({
            itemId: cleanItemId,
            itemName: String(itemName || cleanItemId),
            category: cleanCategory,
            purchaseTimestamp: now,
            expiryTimestamp,
            isEquipped: shouldEquip,
        });
        if (shouldEquip) {
            if (cleanCategory === "FRAME") {
                await db.ref(`users/${targetPid}/equippedFrameId`).set(cleanItemId);
            }
            else if (cleanCategory === "VEHICLE") {
                await db.ref(`users/${targetPid}/equippedVehicleId`).set(cleanItemId);
            }
            else if (cleanCategory === "BUBBLE") {
                await db.ref(`users/${targetPid}/equippedBubbleId`).set(cleanItemId);
            }
        }
        const txnId = `STX-${now}-${Math.random().toString(36).slice(2, 8).toUpperCase()}`;
        await db.ref(`users/${buyerPid}/transactions/${txnId}`).set({
            transactionId: txnId,
            requestId: cleanReqId,
            itemId: cleanItemId,
            category: cleanCategory,
            diamondsSpent: cost,
            recipientUserId: targetPid,
            timestamp: now,
            type: targetPid === buyerPid ? "PURCHASE" : "GIFT",
        });
        await idemRef.set({ requestId: cleanReqId, txnId, createdAt: now });
        res.status(200).json({
            ok: true,
            transactionId: txnId,
            remainingDiamonds,
            expiryTimestamp,
        });
    }
    catch (err) {
        const code = err?.code === "unauthenticated" ? 401 : 500;
        res.status(code).json({ error: err?.message || "Store purchase failed" });
    }
});
/**
 * 5) Atomic Beans -> Diamonds Exchange Endpoint
 */
exports.exchangeBeansToDiamonds = (0, https_1.onRequest)({
    region: "asia-southeast1",
    cors: true,
}, async (req, res) => {
    if (req.method !== "POST") {
        res.status(405).json({ error: "Method not allowed" });
        return;
    }
    try {
        const decoded = await verifyBearerUser(req);
        const db = rtdb();
        const { requestId, userId, beansRequired, diamondsEarned, bonusDiamonds } = req.body || {};
        const pid = await resolveUserPid(db, decoded.uid, String(userId || ""));
        const cleanReqId = String(requestId || "").trim();
        const beansCost = Math.floor(Number(beansRequired || 0));
        const addedDiamonds = Math.floor(Number(diamondsEarned || 0)) + Math.max(0, Math.floor(Number(bonusDiamonds || 0)));
        if (!pid || !cleanReqId || beansCost <= 0 || addedDiamonds <= 0) {
            res.status(400).json({ error: "Invalid exchange payload" });
            return;
        }
        const idemRef = db.ref(`wallet_idempotency/${cleanReqId}`);
        if ((await idemRef.get()).exists()) {
            res.status(409).json({ error: "Duplicate exchange requestId" });
            return;
        }
        const txRes = await db.ref(`users/${pid}`).transaction((cur) => {
            if (!cur)
                return;
            const curBeans = Number(cur.beans || 0);
            if (curBeans < beansCost)
                return;
            cur.beans = curBeans - beansCost;
            cur.diamonds = Number(cur.diamonds || 0) + addedDiamonds;
            cur.updatedAt = Date.now();
            return cur;
        });
        if (!txRes.committed) {
            res.status(400).json({ error: "Insufficient beans" });
            return;
        }
        const now = Date.now();
        await idemRef.set({ requestId: cleanReqId, type: "BEANS_TO_DIAMONDS", createdAt: now });
        res.status(200).json({
            ok: true,
            newBeansBalance: Number(txRes.snapshot.child("beans").val() || 0),
            newDiamondBalance: Number(txRes.snapshot.child("diamonds").val() || 0),
        });
    }
    catch (err) {
        const code = err?.code === "unauthenticated" ? 401 : 500;
        res.status(code).json({ error: err?.message || "Exchange failed" });
    }
});
/**
 * 6) Owner / SuperAdmin Reward & Giveaway Dispatch Endpoint
 */
exports.grantOwnerReward = (0, https_1.onRequest)({
    region: "asia-southeast1",
    cors: true,
}, async (req, res) => {
    if (req.method !== "POST") {
        res.status(405).json({ error: "Method not allowed" });
        return;
    }
    try {
        const decoded = await verifyBearerUser(req);
        const db = rtdb();
        const allowed = await isPrivilegedStaff(db, decoded, ["OWNER", "SUPER_ADMIN"]);
        if (!allowed) {
            res.status(403).json({ error: "Only OWNER or SUPER_ADMIN may dispatch rewards" });
            return;
        }
        const { requestId, targetUserId, currency, amount, reason } = req.body || {};
        const cleanTarget = String(targetUserId || "").trim();
        const cleanCurrency = String(currency || "DIAMOND").trim().toUpperCase();
        const qty = Math.floor(Number(amount || 0));
        const cleanReqId = String(requestId || "").trim();
        if (!cleanTarget || !["DIAMOND", "COIN"].includes(cleanCurrency) || qty <= 0 || !cleanReqId) {
            res.status(400).json({ error: "Invalid reward payload" });
            return;
        }
        const idemRef = db.ref(`wallet_idempotency/${cleanReqId}`);
        if ((await idemRef.get()).exists()) {
            res.status(409).json({ error: "Duplicate reward requestId" });
            return;
        }
        const field = cleanCurrency === "DIAMOND" ? "diamonds" : "coins";
        const resTx = await db.ref(`users/${cleanTarget}/${field}`).transaction((bal) => Number(bal || 0) + qty);
        const now = Date.now();
        const txnPath = cleanCurrency === "DIAMOND" ? "diamond_transactions" : "coin_transactions";
        const txnId = `RWD-${now}-${Math.random().toString(36).slice(2, 8).toUpperCase()}`;
        await db.ref(`${txnPath}/${txnId}`).set({
            transactionId: txnId,
            requestId: cleanReqId,
            sellerUid: decoded.uid,
            receiverUid: cleanTarget,
            currency: cleanCurrency,
            amount: qty,
            type: "OWNER_ALLOCATION",
            reason: String(reason || "Owner direct reward"),
            timestamp: now,
        });
        await idemRef.set({ requestId: cleanReqId, txnId, createdAt: now });
        res.status(200).json({
            ok: true,
            transactionId: txnId,
            newBalance: Number(resTx.snapshot.val() || 0),
        });
    }
    catch (err) {
        const code = err?.code === "unauthenticated" ? 401 : 500;
        res.status(code).json({ error: err?.message || "Grant reward failed" });
    }
});
/**
 * 7) Atomic Seller Stock Allocation (OWNER / SUPER_ADMIN -> DIAMOND_SELLER or COIN_SELLER)
 */
exports.allocateSellerStock = (0, https_1.onCall)({ region: "asia-southeast1" }, async (request) => {
    if (!request.auth)
        throw new https_1.HttpsError("unauthenticated", "Login required");
    const db = rtdb();
    const actorUid = request.auth.uid;
    const actorSnap = await db.ref(`admin_staff/${actorUid}`).get();
    const actor = actorSnap.val();
    if (!actor || actor.status !== "ACTIVE" || !["OWNER", "SUPER_ADMIN"].includes(actor.role)) {
        throw new https_1.HttpsError("permission-denied", "Only active OWNER or SUPER_ADMIN may allocate stock");
    }
    const { sellerUid, currency, amount, requestId, reason } = request.data || {};
    const qty = Number(amount);
    if (!sellerUid || !["DIAMOND", "COIN"].includes(currency) || !Number.isInteger(qty) || qty <= 0 || !requestId) {
        throw new https_1.HttpsError("invalid-argument", "Invalid sellerUid, currency, amount, or requestId");
    }
    const idemRef = db.ref(`wallet_idempotency/${requestId}`);
    if ((await idemRef.get()).exists()) {
        throw new https_1.HttpsError("already-exists", `Duplicate requestId: ${requestId}`);
    }
    const sellerPath = currency === "DIAMOND" ? `diamond_sellers/${sellerUid}` : `coin_sellers/${sellerUid}`;
    const txnPath = currency === "DIAMOND" ? "diamond_transactions" : "coin_transactions";
    const txRes = await db.ref(sellerPath).transaction((cur) => {
        if (!cur || cur.status !== "ACTIVE")
            return;
        cur.receivedTotal = Number(cur.receivedTotal || 0) + qty;
        cur.remainingBalance = Number(cur.remainingBalance || 0) + qty;
        cur.updatedAt = Date.now();
        return cur;
    });
    if (!txRes.committed) {
        throw new https_1.HttpsError("failed-precondition", "Seller account missing or inactive");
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
});
/**
 * 8) Atomic Seller -> User Distribution (Strictly currency-isolated)
 */
exports.distributeFromSeller = (0, https_1.onCall)({ region: "asia-southeast1" }, async (request) => {
    if (!request.auth)
        throw new https_1.HttpsError("unauthenticated", "Login required");
    const db = rtdb();
    const actorUid = request.auth.uid;
    const actorSnap = await db.ref(`admin_staff/${actorUid}`).get();
    const actor = actorSnap.val();
    if (!actor || actor.status !== "ACTIVE") {
        throw new https_1.HttpsError("permission-denied", "Staff account inactive");
    }
    const { sellerUid, targetUserId, currency, amount, requestId, reason } = request.data || {};
    const qty = Number(amount);
    if (!sellerUid || !targetUserId || !["DIAMOND", "COIN"].includes(currency) || !Number.isInteger(qty) || qty <= 0 || !requestId) {
        throw new https_1.HttpsError("invalid-argument", "Invalid distribution parameters");
    }
    const requiredSellerRole = currency === "DIAMOND" ? "DIAMOND_SELLER" : "COIN_SELLER";
    const isOwner = actor.role === "OWNER" || actor.role === "SUPER_ADMIN";
    if (!isOwner && !(actor.role === requiredSellerRole && actorUid === sellerUid)) {
        throw new https_1.HttpsError("permission-denied", `Unauthorized for ${currency} seller distribution`);
    }
    const idemRef = db.ref(`wallet_idempotency/${requestId}`);
    if ((await idemRef.get()).exists()) {
        throw new https_1.HttpsError("already-exists", `Duplicate requestId: ${requestId}`);
    }
    const sellerPath = currency === "DIAMOND" ? `diamond_sellers/${sellerUid}` : `coin_sellers/${sellerUid}`;
    const userField = currency === "DIAMOND" ? "diamonds" : "coins";
    const txnPath = currency === "DIAMOND" ? "diamond_transactions" : "coin_transactions";
    const debit = await db.ref(sellerPath).transaction((cur) => {
        if (!cur || cur.status !== "ACTIVE" || Number(cur.remainingBalance || 0) < qty)
            return;
        cur.remainingBalance = Number(cur.remainingBalance) - qty;
        cur.distributedTotal = Number(cur.distributedTotal || 0) + qty;
        cur.updatedAt = Date.now();
        return cur;
    });
    if (!debit.committed) {
        throw new https_1.HttpsError("failed-precondition", "Insufficient seller balance or inactive seller");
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
});
/**
 * 9) Owner Wallet Adjustment & Authorized Reversal
 */
exports.ownerAdjustWallet = (0, https_1.onCall)({ region: "asia-southeast1" }, async (request) => {
    if (!request.auth)
        throw new https_1.HttpsError("unauthenticated", "Login required");
    const db = rtdb();
    const actorUid = request.auth.uid;
    const actor = (await db.ref(`admin_staff/${actorUid}`).get()).val();
    if (!actor || actor.status !== "ACTIVE" || !["OWNER", "SUPER_ADMIN"].includes(actor.role)) {
        throw new https_1.HttpsError("permission-denied", "OWNER or SUPER_ADMIN required");
    }
    const { targetUserId, currency, delta, type, requestId, reason } = request.data || {};
    const parsedDelta = Number(delta);
    if (!targetUserId ||
        !["DIAMOND", "COIN"].includes(currency) ||
        !Number.isInteger(parsedDelta) ||
        parsedDelta === 0 ||
        !ALLOWED_TXN_TYPES.has(type) ||
        !requestId) {
        throw new https_1.HttpsError("invalid-argument", "Invalid adjustment payload");
    }
    const idemRef = db.ref(`wallet_idempotency/${requestId}`);
    if ((await idemRef.get()).exists()) {
        throw new https_1.HttpsError("already-exists", `Duplicate requestId: ${requestId}`);
    }
    const field = currency === "DIAMOND" ? "diamonds" : "coins";
    const creditRes = await db.ref(`users/${targetUserId}/${field}`).transaction((bal) => {
        const next = Number(bal || 0) + parsedDelta;
        if (next < 0)
            return;
        return next;
    });
    if (!creditRes.committed) {
        throw new https_1.HttpsError("failed-precondition", "Resulting balance cannot be negative");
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
});
//# sourceMappingURL=index.js.map