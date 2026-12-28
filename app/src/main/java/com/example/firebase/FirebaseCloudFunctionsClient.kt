package com.example.firebase

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.admin.repository.AdminFirestoreHelper
import com.example.integration.PriyaIntegrationConfig
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume

/**
 * Lightweight HTTPS Cloud Functions (v2 / asia-southeast1) client for server-verified
 * atomic wallet transactions, store purchases, beans exchange, and owner rewards.
 *
 * Uses Firebase Auth ID Tokens (Bearer auth) and resolves projectId dynamically from
 * FirebaseApp/google-services.json without hardcoding secrets.
 */
object FirebaseCloudFunctionsClient {
  private const val TAG = "CloudFunctionsClient"
  private const val REGION = "asia-southeast1"
  private const val DEFAULT_PROJECT_ID = "priya-live-6a824"

  fun resolveFunctionsBaseUrl(context: Context): String {
    val appCtx = context.applicationContext ?: context
    val projectId = try {
      if (FirebaseApp.getApps(appCtx).isEmpty()) FirebaseApp.initializeApp(appCtx)
      val raw = if (FirebaseApp.getApps(appCtx).isNotEmpty()) {
        FirebaseApp.getInstance().options.projectId?.trim().orEmpty()
      } else ""
      if (raw.isNotBlank() && !PriyaIntegrationConfig.isPlaceholderValue(raw)) raw else DEFAULT_PROJECT_ID
    } catch (_: Throwable) {
      DEFAULT_PROJECT_ID
    }
    return "https://$REGION-$projectId.cloudfunctions.net"
  }

  private suspend fun fetchFirebaseIdToken(context: Context): String? {
    if (Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) return null
    val user = AdminFirestoreHelper.resolveAuth(context)?.currentUser ?: return null
    return withTimeoutOrNull(4000L) {
      suspendCancellableCoroutine { cont ->
        user.getIdToken(false)
          .addOnSuccessListener { res ->
            if (cont.isActive) cont.resume(res.token?.takeIf { it.isNotBlank() })
          }
          .addOnFailureListener {
            if (cont.isActive) cont.resume(null)
          }
      }
    }
  }

  suspend fun postJson(
    context: Context,
    functionName: String,
    payload: JSONObject
  ): Result<JSONObject> = withContext(Dispatchers.IO) {
    if (Build.FINGERPRINT.contains("robolectric", ignoreCase = true)) {
      return@withContext Result.failure(IllegalStateException("Cloud Functions skipped in Robolectric"))
    }
    val idToken = fetchFirebaseIdToken(context)
      ?: return@withContext Result.failure(IllegalStateException("Firebase Auth session required"))

    var conn: HttpURLConnection? = null
    try {
      val baseUrl = resolveFunctionsBaseUrl(context).trimEnd('/')
      val endpoint = "$baseUrl/$functionName"
      conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 8_000
        readTimeout = 8_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("Accept", "application/json")
        setRequestProperty("Authorization", "Bearer $idToken")
      }
      conn.outputStream.use { os ->
        os.write(payload.toString().toByteArray(Charsets.UTF_8))
      }
      val status = conn.responseCode
      val stream = if (status in 200..299) conn.inputStream else conn.errorStream
      val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
      if (status in 200..299) {
        val json = if (text.isBlank()) JSONObject() else JSONObject(text)
        Result.success(json)
      } else {
        val msg = runCatching { JSONObject(text).optString("error") }.getOrNull().orEmpty()
          .ifBlank { "HTTP $status" }
        Log.w(TAG, "$functionName returned $status: $msg")
        Result.failure(IllegalStateException(msg))
      }
    } catch (t: Throwable) {
      Log.d(TAG, "$functionName unavailable: ${t.message}")
      Result.failure(t)
    } finally {
      try { conn?.disconnect() } catch (_: Throwable) {}
    }
  }

  suspend fun sendRoomGift(
    context: Context,
    requestId: String,
    roomId: String,
    isPartyRoom: Boolean,
    senderUserId: String,
    recipientId: String,
    giftId: String,
    giftName: String,
    emoji: String,
    thumbAssetPath: String,
    videoUri: String,
    quantity: Int,
    totalDiamonds: Long
  ): Result<JSONObject> {
    val body = JSONObject().apply {
      put("requestId", requestId)
      put("roomId", roomId)
      put("isPartyRoom", isPartyRoom)
      put("senderUserId", senderUserId)
      put("recipientId", recipientId)
      put("giftId", giftId)
      put("giftName", giftName)
      put("emoji", emoji)
      put("thumbAssetPath", thumbAssetPath)
      put("videoUri", videoUri)
      put("quantity", quantity)
      put("totalDiamonds", totalDiamonds)
    }
    return postJson(context, "sendRoomGift", body)
  }

  suspend fun purchaseStoreItem(
    context: Context,
    requestId: String,
    buyerUserId: String,
    recipientUserId: String,
    itemId: String,
    itemName: String,
    category: String,
    priceDiamonds: Long,
    durationDays: Int,
    autoEquip: Boolean
  ): Result<JSONObject> {
    val body = JSONObject().apply {
      put("requestId", requestId)
      put("buyerUserId", buyerUserId)
      put("recipientUserId", recipientUserId)
      put("itemId", itemId)
      put("itemName", itemName)
      put("category", category)
      put("priceDiamonds", priceDiamonds)
      put("durationDays", durationDays)
      put("autoEquip", autoEquip)
    }
    return postJson(context, "purchaseStoreItem", body)
  }

  suspend fun exchangeBeansToDiamonds(
    context: Context,
    requestId: String,
    userId: String,
    beansRequired: Long,
    diamondsEarned: Long,
    bonusDiamonds: Long
  ): Result<JSONObject> {
    val body = JSONObject().apply {
      put("requestId", requestId)
      put("userId", userId)
      put("beansRequired", beansRequired)
      put("diamondsEarned", diamondsEarned)
      put("bonusDiamonds", bonusDiamonds)
    }
    return postJson(context, "exchangeBeansToDiamonds", body)
  }

  suspend fun grantOwnerReward(
    context: Context,
    requestId: String,
    targetUserId: String,
    currency: String,
    amount: Long,
    reason: String
  ): Result<JSONObject> {
    val body = JSONObject().apply {
      put("requestId", requestId)
      put("targetUserId", targetUserId)
      put("currency", currency)
      put("amount", amount)
      put("reason", reason)
    }
    return postJson(context, "grantOwnerReward", body)
  }
}
