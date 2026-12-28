package com.example.agora

import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.integration.PriyaIntegrationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.InflaterInputStream

enum class AgoraChannelRole {
  BROADCASTER,
  AUDIENCE
}

data class AgoraTokenRequest(
  val channelId: String,
  val rtcUid: Int,
  val firebaseUid: String?,
  val appUserId: String,
  val firebaseIdToken: String?,
  val role: AgoraChannelRole,
  val isProtectedRoom: Boolean = false
)

sealed class AgoraTokenResult {
  data class Token(
    val token: String,
    val expiresAtEpochSeconds: Long? = null,
    val channelId: String,
    val rtcUid: Int
  ) : AgoraTokenResult()

  data class AppIdModeAllowed(
    val channelId: String,
    val rtcUid: Int
  ) : AgoraTokenResult()

  data class Failure(
    val reason: String,
    val isAuthRequired: Boolean = false,
    val isUnauthorized: Boolean = false
  ) : AgoraTokenResult()
}

/**
 * Clean abstraction for Agora RTC token retrieval and validation.
 *
 * Security rules:
 * - Never embeds or accepts an Agora App Certificate on the client.
 * - Never generates fake, placeholder, or insecure local tokens.
 * - Ready to connect to a secure remote Token Generator backend endpoint once deployed.
 */
interface AgoraTokenProvider {
  suspend fun fetchToken(request: AgoraTokenRequest): AgoraTokenResult

  fun validateTokenForJoin(
    token: String,
    channelId: String,
    rtcUid: Int,
    expectedAppId: String
  ): Boolean
}

class DefaultAgoraTokenProvider(
  private val context: Context
) : AgoraTokenProvider {

  companion object {
    private const val TAG = "AgoraTokenProvider"
  }

  override suspend fun fetchToken(request: AgoraTokenRequest): AgoraTokenResult {
    val cleanChannel = request.channelId.trim()
    if (cleanChannel.isBlank()) {
      return AgoraTokenResult.Failure("Channel name cannot be blank")
    }
    if (!AgoraRtcUidMapper.isValidRtcUid(request.rtcUid)) {
      return AgoraTokenResult.Failure("Invalid RTC UID: ${request.rtcUid}")
    }
    if (request.isProtectedRoom && request.firebaseUid.isNullOrBlank()) {
      return AgoraTokenResult.Failure(
        reason = "Authentication required before joining protected room",
        isAuthRequired = true,
        isUnauthorized = true
      )
    }

    val expectedAppId = PriyaIntegrationConfig.resolveAgoraAppId(context)
    val endpoint = PriyaIntegrationConfig.resolveAgoraTokenEndpoint(context)
    if (endpoint.isNotBlank()) {
      return fetchFromRemoteEndpoint(endpoint, request, expectedAppId)
    }

    if (request.isProtectedRoom) {
      return AgoraTokenResult.Failure(
        reason = "Secure RTC Token service is not connected yet for protected rooms.",
        isUnauthorized = true
      )
    }

    val optionalConsoleToken = PriyaIntegrationConfig.resolveAgoraTempToken(context)
    if (optionalConsoleToken.isNotBlank() &&
      validateTokenForJoin(optionalConsoleToken, cleanChannel, request.rtcUid, expectedAppId)
    ) {
      return AgoraTokenResult.Token(
        token = optionalConsoleToken,
        expiresAtEpochSeconds = null,
        channelId = cleanChannel,
        rtcUid = request.rtcUid
      )
    }

    return AgoraTokenResult.AppIdModeAllowed(
      channelId = cleanChannel,
      rtcUid = request.rtcUid
    )
  }

  override fun validateTokenForJoin(
    token: String,
    channelId: String,
    rtcUid: Int,
    expectedAppId: String
  ): Boolean {
    val candidate = token.trim()
    if (candidate.isBlank() || channelId.isBlank() || !AgoraRtcUidMapper.isValidRtcUid(rtcUid)) {
      return false
    }
    if (PriyaIntegrationConfig.isPlaceholderValue(candidate)) {
      return false
    }
    if (!candidate.startsWith("007")) {
      // Non-007 tokens (e.g. 006 AccessToken) cannot be zlib-inspected client-side;
      // require matching prefix and non-placeholder format.
      return candidate.startsWith("006") && candidate.length > 32
    }
    return isAgora007TokenValidForChannelAndAppId(
      token = candidate,
      channelId = channelId,
      expectedAppId = expectedAppId
    )
  }

  private suspend fun fetchFromRemoteEndpoint(
    endpointUrl: String,
    request: AgoraTokenRequest,
    expectedAppId: String
  ): AgoraTokenResult = withContext(Dispatchers.IO) {
    var conn: HttpURLConnection? = null
    try {
      val parsed = URL(endpointUrl)
      if (!parsed.protocol.equals("https", ignoreCase = true)) {
        return@withContext AgoraTokenResult.Failure(
          reason = "Agora token endpoint must use HTTPS",
          isUnauthorized = true
        )
      }
      conn = (parsed.openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 8_000
        readTimeout = 8_000
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
        setRequestProperty("Accept", "application/json")
        if (!request.firebaseIdToken.isNullOrBlank()) {
          setRequestProperty("Authorization", "Bearer ${request.firebaseIdToken}")
        }
      }
      val body = JSONObject().apply {
        put("channelName", request.channelId)
        put("uid", request.rtcUid)
        put("role", request.role.name.lowercase())
        put("appUserId", request.appUserId)
        put("firebaseUid", request.firebaseUid ?: "")
      }.toString()
      conn.outputStream.use { os ->
        os.write(body.toByteArray(Charsets.UTF_8))
      }

      val status = conn.responseCode
      if (status == HttpURLConnection.HTTP_UNAUTHORIZED || status == HttpURLConnection.HTTP_FORBIDDEN) {
        return@withContext AgoraTokenResult.Failure(
          reason = "Unauthorized to join Agora channel (HTTP $status)",
          isUnauthorized = true
        )
      }
      if (status !in 200..299) {
        if (!request.isProtectedRoom && status == HttpURLConnection.HTTP_NOT_FOUND) {
          Log.w(TAG, "Token endpoint not deployed yet (HTTP 404); falling back to App-ID mode for unlocked room")
          return@withContext AgoraTokenResult.AppIdModeAllowed(
            channelId = request.channelId,
            rtcUid = request.rtcUid
          )
        }
        return@withContext AgoraTokenResult.Failure("Token server returned HTTP $status")
      }

      val responseText = conn.inputStream.bufferedReader().use { it.readText() }
      val json = JSONObject(responseText)
      val token = json.optString("token", json.optString("rtcToken", "")).trim()
      val expiresAt = json.optLong("expiresAt", 0L).takeIf { it > 0L }
      if (!validateTokenForJoin(token, request.channelId, request.rtcUid, expectedAppId)) {
        return@withContext AgoraTokenResult.Failure(
          reason = "Received invalid or mismatched Agora RTC token for channel ${request.channelId}",
          isUnauthorized = true
        )
      }
      AgoraTokenResult.Token(
        token = token,
        expiresAtEpochSeconds = expiresAt,
        channelId = request.channelId,
        rtcUid = request.rtcUid
      )
    } catch (t: Throwable) {
      Log.w(TAG, "Agora token request failed: ${t.message}")
      if (!request.isProtectedRoom) {
        AgoraTokenResult.AppIdModeAllowed(
          channelId = request.channelId,
          rtcUid = request.rtcUid
        )
      } else {
        AgoraTokenResult.Failure(t.message ?: "Unable to fetch RTC token")
      }
    } finally {
      try {
        conn?.disconnect()
      } catch (_: Throwable) {}
    }
  }

  private fun isAgora007TokenValidForChannelAndAppId(
    token: String,
    channelId: String,
    expectedAppId: String
  ): Boolean {
    return try {
      val compressed = Base64.decode(token.substring(3), Base64.DEFAULT)
      val inflated = ByteArrayOutputStream().use { out ->
        InflaterInputStream(ByteArrayInputStream(compressed)).use { inf ->
          inf.copyTo(out)
        }
        out.toByteArray()
      }
      val text = String(inflated, Charsets.ISO_8859_1)
      val cleanAppId = expectedAppId.trim()
      val matchesAppId = cleanAppId.isBlank() || text.contains(cleanAppId)
      matchesAppId && text.contains(channelId)
    } catch (_: Throwable) {
      false
    }
  }
}
