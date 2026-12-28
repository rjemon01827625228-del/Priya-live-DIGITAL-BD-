package com.example.agora

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Base64
import android.util.Log
import android.view.SurfaceView
import android.view.TextureView
import com.example.admin.repository.AdminFirestoreHelper
import com.example.firebase.FirebaseServiceBridge
import com.example.integration.PriyaIntegrationConfig
import com.example.ui.storage.UserProfileStorage
import io.agora.rtc2.ChannelMediaOptions
import io.agora.rtc2.Constants
import io.agora.rtc2.DataStreamConfig
import io.agora.rtc2.IRtcEngineEventHandler
import io.agora.rtc2.RtcEngine
import io.agora.rtc2.RtcEngineConfig
import io.agora.rtc2.video.VideoCanvas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.InflaterInputStream

/**
 * Agora RTC Audio/Video Engine Manager.
 *
 * Account-independent & production-ready:
 * - Zero hardcoded Agora App ID, App Certificate, or permanent tokens.
 * - Deterministic positive 31-bit RTC UID assignment via [AgoraRtcUidMapper] (reused across reconnects).
 * - Token retrieval, validation, and live renewal via [AgoraTokenProvider] (`onTokenPrivilegeWillExpire` / `onRequestToken`).
 * - Global routing + TCP Cloud Proxy auto-fallback + clean channel/engine teardown.
 */
data class AgoraDataMessage(
  val senderRtcUid: Int,
  val message: String,
  val timestampMs: Long = System.currentTimeMillis()
)

class AgoraRtcManager private constructor(private val appContext: Context) {

  companion object {
    private const val TAG = "AgoraRtcManager"

    private const val PREFS_NAME = "agora_account_prefs"
    private const val KEY_AGORA_APP_ID = "agora_app_id"
    private const val KEY_AGORA_TEMP_TOKEN = "agora_temp_token"

    // Disconnected by default: previous Agora credentials removed so a new account can be connected cleanly.
    const val DEFAULT_AGORA_APP_ID = ""
    const val DEFAULT_AGORA_TOKEN = ""

    @Volatile
    private var instance: AgoraRtcManager? = null

    fun getInstance(context: Context): AgoraRtcManager {
      return instance ?: synchronized(this) {
        instance ?: AgoraRtcManager(context.applicationContext).also { instance = it }
      }
    }

    /**
     * Resolves the safest RTC token for [channelId]:
     * - If caller passes a non-blank non-placeholder [explicitToken], use it directly.
     * - Otherwise inspect [fallbackToken] (e.g. a temporary Agora 007 console token):
     *   if it is expired or minted for a different channel name, return `null` so the
     *   project's App-ID mode connects instead of sending a mismatched/expired token
     *   that causes Agora server rejection.
     */
    internal fun resolveTokenForChannel(
      channelId: String,
      explicitToken: String?,
      fallbackToken: String? = DEFAULT_AGORA_TOKEN,
      nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
      expectedAppId: String = DEFAULT_AGORA_APP_ID
    ): String? {
      val explicit = explicitToken?.trim()?.takeIf {
        it.isNotEmpty() && !PriyaIntegrationConfig.isPlaceholderValue(it)
      }
      if (explicit != null) return explicit

      val candidate = fallbackToken?.trim()?.takeIf {
        it.isNotEmpty() && !PriyaIntegrationConfig.isPlaceholderValue(it)
      } ?: return null
      if (!candidate.startsWith("007")) return candidate

      return if (isAgora007TokenValidForChannel(candidate, channelId, nowEpochSeconds, expectedAppId)) {
        candidate
      } else {
        null
      }
    }

    private fun isAgora007TokenValidForChannel(
      token: String,
      channelId: String,
      nowEpochSeconds: Long,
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
        cleanAppId.isNotEmpty() &&
          text.contains(cleanAppId) &&
          channelId.isNotBlank() &&
          text.contains(channelId) &&
          nowEpochSeconds > 0L
      } catch (_: Throwable) {
        false
      }
    }
  }

  private val engineLock = Any()
  private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  @Volatile
  private var rtcEngine: RtcEngine? = null

  @Volatile
  private var tokenProvider: AgoraTokenProvider = DefaultAgoraTokenProvider(appContext)

  @Volatile
  private var activeTokenRenewalJob: Job? = null

  private val _isEngineInitialized = MutableStateFlow(false)
  val isEngineInitialized: StateFlow<Boolean> = _isEngineInitialized.asStateFlow()

  private val _isJoined = MutableStateFlow(false)
  val isJoined: StateFlow<Boolean> = _isJoined.asStateFlow()

  private val _currentChannel = MutableStateFlow<String?>(null)
  val currentChannel: StateFlow<String?> = _currentChannel.asStateFlow()

  private val _activeRtcUid = MutableStateFlow(0)
  val activeRtcUid: StateFlow<Int> = _activeRtcUid.asStateFlow()

  private val _connectionState = MutableStateFlow(Constants.CONNECTION_STATE_DISCONNECTED)
  val connectionState: StateFlow<Int> = _connectionState.asStateFlow()

  private val _isReconnecting = MutableStateFlow(false)
  val isReconnecting: StateFlow<Boolean> = _isReconnecting.asStateFlow()

  private val _connectionError = MutableStateFlow<String?>(null)
  val connectionError: StateFlow<String?> = _connectionError.asStateFlow()

  private val _tokenStatus = MutableStateFlow<String?>(null)
  val tokenStatus: StateFlow<String?> = _tokenStatus.asStateFlow()

  private val _isBroadcaster = MutableStateFlow(false)
  val isBroadcaster: StateFlow<Boolean> = _isBroadcaster.asStateFlow()

  private val _isMicMuted = MutableStateFlow(false)
  val isMicMuted: StateFlow<Boolean> = _isMicMuted.asStateFlow()

  private val _isRemoteAudioMuted = MutableStateFlow(false)
  val isRemoteAudioMuted: StateFlow<Boolean> = _isRemoteAudioMuted.asStateFlow()

  private val _isVideoMuted = MutableStateFlow(false)
  val isVideoMuted: StateFlow<Boolean> = _isVideoMuted.asStateFlow()

  private val _audioRoute = MutableStateFlow("SPEAKER")
  val audioRoute: StateFlow<String> = _audioRoute.asStateFlow()

  private val _remoteUsers = MutableStateFlow<Set<Int>>(emptySet())
  val remoteUsers: StateFlow<Set<Int>> = _remoteUsers.asStateFlow()

  private val _speakingUsers = MutableStateFlow<Set<Int>>(emptySet())
  val speakingUsers: StateFlow<Set<Int>> = _speakingUsers.asStateFlow()

  private val _incomingDataMessages = MutableSharedFlow<AgoraDataMessage>(extraBufferCapacity = 64)
  val incomingDataMessages: SharedFlow<AgoraDataMessage> = _incomingDataMessages.asSharedFlow()

  @Volatile
  private var activeDataStreamId: Int? = null
  @Volatile
  private var activeJoinChannelId: String? = null
  @Volatile
  private var activeJoinUid: Int = 0
  @Volatile
  private var activeJoinIsVideo: Boolean = false
  @Volatile
  private var activeJoinIsBroadcaster: Boolean = false
  @Volatile
  private var activeJoinProtectedRoom: Boolean = false
  @Volatile
  private var activeTokenUsed: String? = null
  @Volatile
  private var hasRetriedTokenlessFallback: Boolean = false
  @Volatile
  private var hasAppliedForcedTcpProxy: Boolean = false
  @Volatile
  private var uidConflictRetryCount: Int = 0
  @Volatile
  private var pendingBroadcasterIntent: Boolean? = null
  @Volatile
  private var pendingMicMutedIntent: Boolean? = null

  fun setTokenProvider(provider: AgoraTokenProvider) {
    tokenProvider = provider
  }

  private fun isNetworkAvailable(): Boolean {
    return try {
      val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return true
      val network = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(network) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Throwable) {
      true
    }
  }

  private fun ensureDeterministicRtcUid(requestedUid: Int, appUserId: String = "", firebaseUid: String? = null): Int {
    if (AgoraRtcUidMapper.isValidRtcUid(requestedUid)) {
      return requestedUid
    }
    val resolvedUserId = appUserId.trim().ifBlank {
      try {
        UserProfileStorage.getActiveUserId(appContext)
      } catch (_: Throwable) {
        ""
      }
    }
    val resolvedFbUid = firebaseUid?.trim()?.takeIf { it.isNotBlank() } ?: try {
      AdminFirestoreHelper.resolveAuth(appContext)?.currentUser?.uid
    } catch (_: Throwable) {
      null
    }
    return AgoraRtcUidMapper.resolveLocalRtcUid(appContext, resolvedUserId, resolvedFbUid)
  }

  private fun handleUidConflictRetry() {
    val channel = activeJoinChannelId ?: return
    if (uidConflictRetryCount >= 3) {
      _connectionError.value = "Agora RTC UID conflict could not be resolved for $channel"
      return
    }
    uidConflictRetryCount += 1
    val resolvedUserId = try {
      UserProfileStorage.getActiveUserId(appContext)
    } catch (_: Throwable) {
      ""
    }
    val identity = AgoraRtcUidMapper.getBoundFirebaseUid(appContext, resolvedUserId)
      ?: resolvedUserId.ifBlank { "uid_$activeJoinUid" }
    val fallbackUid = AgoraRtcUidMapper.computeConflictFallbackUid(identity, uidConflictRetryCount)
    Log.w(TAG, "Agora UID conflict detected on uid=$activeJoinUid; retrying with fallback uid=$fallbackUid")
    activeJoinUid = fallbackUid
    _activeRtcUid.value = fallbackUid
    try {
      rtcEngine?.leaveChannel()
      if (activeJoinIsVideo) {
        joinVideoChannelInternal(channel, fallbackUid, activeTokenUsed, activeJoinIsBroadcaster)
      } else {
        joinAudioChannelInternal(channel, fallbackUid, activeTokenUsed, activeJoinIsBroadcaster)
      }
    } catch (t: Throwable) {
      Log.w(TAG, "UID conflict fallback retry failed: ${t.message}")
    }
  }

  private fun retryTokenlessJoinIfEligible() {
    val channel = activeJoinChannelId ?: return
    if (activeJoinProtectedRoom) {
      _connectionError.value = "Protected room requires a valid RTC token from the token service."
      return
    }
    if (activeTokenUsed == null || hasRetriedTokenlessFallback) return
    hasRetriedTokenlessFallback = true
    activeTokenUsed = null
    Log.w(TAG, "Agora rejected/expired token for $channel; retrying in tokenless App-ID mode")
    try {
      rtcEngine?.leaveChannel()
      if (activeJoinIsVideo) {
        joinVideoChannelInternal(channel, activeJoinUid, null, activeJoinIsBroadcaster)
      } else {
        joinAudioChannelInternal(channel, activeJoinUid, null, activeJoinIsBroadcaster)
      }
    } catch (t: Throwable) {
      Log.w(TAG, "Tokenless fallback retry failed: ${t.message}")
    }
  }

  private fun triggerAsyncTokenRenewal(channelId: String, uid: Int) {
    activeTokenRenewalJob?.cancel()
    activeTokenRenewalJob = managerScope.launch {
      try {
        val currentFbUser = try {
          AdminFirestoreHelper.resolveAuth(appContext)?.currentUser
        } catch (_: Throwable) {
          null
        }
        val fbIdToken = try {
          currentFbUser?.getIdToken(false)?.await()?.token
        } catch (_: Throwable) {
          null
        }
        val activeUserId = try {
          UserProfileStorage.getActiveUserId(appContext)
        } catch (_: Throwable) {
          ""
        }
        val role = if (activeJoinIsBroadcaster) AgoraChannelRole.BROADCASTER else AgoraChannelRole.AUDIENCE
        val result = tokenProvider.fetchToken(
          AgoraTokenRequest(
            channelId = channelId,
            rtcUid = uid,
            firebaseUid = currentFbUser?.uid,
            appUserId = activeUserId,
            firebaseIdToken = fbIdToken,
            role = role,
            isProtectedRoom = activeJoinProtectedRoom
          )
        )
        when (result) {
          is AgoraTokenResult.Token -> {
            val expectedAppId = resolveConfiguredAppId()
            if (tokenProvider.validateTokenForJoin(result.token, channelId, uid, expectedAppId)) {
              activeTokenUsed = result.token
              _tokenStatus.value = "Token renewed"
              rtcEngine?.renewToken(result.token)
            } else {
              _connectionError.value = "Renewed RTC token failed channel/AppID validation"
            }
          }
          is AgoraTokenResult.AppIdModeAllowed -> {
            _tokenStatus.value = "App-ID mode active"
            retryTokenlessJoinIfEligible()
          }
          is AgoraTokenResult.Failure -> {
            _tokenStatus.value = result.reason
            if (activeJoinProtectedRoom || result.isUnauthorized) {
              _connectionError.value = result.reason
            } else {
              retryTokenlessJoinIfEligible()
            }
          }
        }
      } catch (t: Throwable) {
        Log.w(TAG, "Async Agora token renewal notice: ${t.message}")
      }
    }
  }

  private val rtcEventHandler = object : IRtcEngineEventHandler() {
    override fun onJoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
      Log.i(TAG, "Successfully connected to Agora channel: $channel, uid: $uid")
      _isJoined.value = true
      _isReconnecting.value = false
      _currentChannel.value = channel
      _activeRtcUid.value = uid
      _connectionError.value = null
      _connectionState.value = Constants.CONNECTION_STATE_CONNECTED
      if (pendingBroadcasterIntent == true || _isBroadcaster.value) {
        val wantMuted = pendingMicMutedIntent ?: _isMicMuted.value
        enableRealMicrophone(muted = wantMuted)
        if (activeJoinIsVideo && !_isVideoMuted.value) {
          enableRealCamera(true)
        }
      }
    }

    override fun onRejoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
      Log.i(TAG, "Rejoined Agora channel cleanly: $channel, uid: $uid")
      _isJoined.value = true
      _isReconnecting.value = false
      _currentChannel.value = channel
      _activeRtcUid.value = uid
      _connectionError.value = null
      _connectionState.value = Constants.CONNECTION_STATE_CONNECTED
      if (pendingBroadcasterIntent == true || _isBroadcaster.value) {
        val wantMuted = pendingMicMutedIntent ?: _isMicMuted.value
        enableRealMicrophone(muted = wantMuted)
        if (activeJoinIsVideo && !_isVideoMuted.value) {
          enableRealCamera(true)
        }
      }
    }

    override fun onConnectionStateChanged(state: Int, reason: Int) {
      _connectionState.value = state
      when (state) {
        Constants.CONNECTION_STATE_CONNECTED -> {
          _isReconnecting.value = false
          _connectionError.value = null
        }
        Constants.CONNECTION_STATE_RECONNECTING -> {
          _isReconnecting.value = true
          Log.w(TAG, "Agora reconnecting (reason=$reason)")
        }
        Constants.CONNECTION_STATE_FAILED -> {
          _isReconnecting.value = false
          if (reason == Constants.CONNECTION_CHANGED_INVALID_TOKEN ||
            reason == Constants.CONNECTION_CHANGED_TOKEN_EXPIRED ||
            reason == Constants.CONNECTION_CHANGED_REJECTED_BY_SERVER
          ) {
            if (activeJoinProtectedRoom) {
              _connectionError.value = "Agora rejected or expired token for protected channel (reason=$reason)"
            } else {
              retryTokenlessJoinIfEligible()
            }
          } else if (reason == Constants.CONNECTION_CHANGED_KEEP_ALIVE_TIMEOUT ||
            reason == Constants.CONNECTION_CHANGED_LOST
          ) {
            _connectionError.value = "Connection lost to Agora media server (reason=$reason)"
            if (!hasAppliedForcedTcpProxy) {
              hasAppliedForcedTcpProxy = true
              try {
                rtcEngine?.setCloudProxy(Constants.PROXY_TYPE_TCP_CLOUD_PROXY)
              } catch (_: Throwable) {}
            }
          } else {
            _connectionError.value = "Agora connection failed (reason=$reason)"
          }
        }
        Constants.CONNECTION_STATE_DISCONNECTED -> {
          _isReconnecting.value = false
        }
      }
    }

    override fun onUserJoined(uid: Int, elapsed: Int) {
      Log.i(TAG, "Remote user joined Agora audio/video stream: $uid")
      _remoteUsers.value = _remoteUsers.value + uid
    }

    override fun onUserOffline(uid: Int, reason: Int) {
      Log.i(TAG, "Remote user offline: $uid, reason: $reason")
      _remoteUsers.value = _remoteUsers.value - uid
      _speakingUsers.value = _speakingUsers.value - uid
    }

    override fun onAudioVolumeIndication(speakers: Array<out AudioVolumeInfo>?, totalVolume: Int) {
      speakers?.let { list ->
        val speaking = list.filter { it.volume > 10 }.map { it.uid }.toSet()
        _speakingUsers.value = speaking
      }
    }

    override fun onAudioRouteChanged(routing: Int) {
      _audioRoute.value = when (routing) {
        Constants.AUDIO_ROUTE_SPEAKERPHONE -> "SPEAKER"
        Constants.AUDIO_ROUTE_EARPIECE -> "EARPIECE"
        Constants.AUDIO_ROUTE_HEADSET -> "HEADSET"
        else -> "ROUTE_$routing"
      }
    }

    override fun onTokenPrivilegeWillExpire(token: String?) {
      Log.w(TAG, "Agora token will expire soon")
      val channel = activeJoinChannelId ?: return
      val uid = activeJoinUid
      triggerAsyncTokenRenewal(channel, uid)
    }

    override fun onRequestToken() {
      Log.w(TAG, "Agora SDK requested refreshed token for channel=$activeJoinChannelId")
      val channel = activeJoinChannelId ?: return
      triggerAsyncTokenRenewal(channel, activeJoinUid)
    }

    override fun onStreamMessage(uid: Int, streamId: Int, data: ByteArray?) {
      if (data == null || data.isEmpty()) return
      try {
        val text = String(data, Charsets.UTF_8)
        if (text.isNotBlank()) {
          _incomingDataMessages.tryEmit(AgoraDataMessage(senderRtcUid = uid, message = text))
        }
      } catch (_: Throwable) {}
    }

    override fun onLeaveChannel(stats: RtcStats?) {
      Log.i(TAG, "Left Agora RTC channel")
      activeDataStreamId = null
      _isJoined.value = false
      _isReconnecting.value = false
      _currentChannel.value = null
      _isBroadcaster.value = false
      _remoteUsers.value = emptySet()
      _speakingUsers.value = emptySet()
    }

    override fun onError(err: Int) {
      Log.e(TAG, "Agora RTC Error callback code: $err")
      when (err) {
        Constants.ERR_INVALID_TOKEN,
        Constants.ERR_TOKEN_EXPIRED -> {
          if (activeJoinProtectedRoom) {
            activeJoinChannelId?.let { triggerAsyncTokenRenewal(it, activeJoinUid) }
          } else {
            retryTokenlessJoinIfEligible()
          }
        }
        Constants.ERR_INVALID_USER_ID,
        Constants.ERR_INVALID_ARGUMENT -> handleUidConflictRetry()
        Constants.ERR_INVALID_APP_ID -> _connectionError.value = "Invalid Agora App ID"
        Constants.ERR_CONNECTION_LOST -> _connectionError.value = "Agora network link silent/lost"
      }
    }
  }

  fun isEngineReady(): Boolean = rtcEngine != null

  fun resolveConfiguredAppId(): String {
    val resolved = PriyaIntegrationConfig.resolveAgoraAppId(appContext)
    return if (resolved.isNotBlank()) resolved else DEFAULT_AGORA_APP_ID
  }

  fun resolveConfiguredTempToken(): String {
    val resolved = PriyaIntegrationConfig.resolveAgoraTempToken(appContext)
    return if (resolved.isNotBlank()) resolved else DEFAULT_AGORA_TOKEN
  }

  fun isConfigured(): Boolean = resolveConfiguredAppId().isNotBlank()

  fun configureAccount(appId: String, tempToken: String? = null) {
    val cleanAppId = appId.trim().takeIf { PriyaIntegrationConfig.isValidAgoraAppId(it) }.orEmpty()
    val cleanToken = tempToken?.trim().orEmpty()
    val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
      .putString(KEY_AGORA_APP_ID, cleanAppId)
      .putString(KEY_AGORA_TEMP_TOKEN, cleanToken)
      .apply()
    _connectionError.value = if (appId.isNotBlank() && cleanAppId.isBlank()) {
      "Invalid Agora App ID rejected."
    } else {
      null
    }
  }

  fun clearAccount() {
    activeTokenRenewalJob?.cancel()
    activeTokenRenewalJob = null
    val prevChannel = activeJoinChannelId
    val prevUid = activeJoinUid
    val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
      .remove(KEY_AGORA_APP_ID)
      .remove(KEY_AGORA_TEMP_TOKEN)
      .apply()
    tokenProvider = DefaultAgoraTokenProvider(appContext)
    synchronized(engineLock) {
      if (!prevChannel.isNullOrBlank() && AgoraRtcUidMapper.isValidRtcUid(prevUid)) {
        FirebaseServiceBridge.removeAgoraSessionState(appContext, prevChannel, prevUid)
      }
      try {
        rtcEngine?.leaveChannel()
      } catch (_: Throwable) {}
      try {
        RtcEngine.destroy()
      } catch (_: Throwable) {}
      rtcEngine = null
      _isEngineInitialized.value = false
      _isJoined.value = false
      _isReconnecting.value = false
      _currentChannel.value = null
      _activeRtcUid.value = 0
      _isBroadcaster.value = false
      _remoteUsers.value = emptySet()
      _speakingUsers.value = emptySet()
      _connectionState.value = Constants.CONNECTION_STATE_DISCONNECTED
      _connectionError.value = null
      _tokenStatus.value = null
      activeJoinChannelId = null
      activeJoinUid = 0
      activeJoinProtectedRoom = false
      activeTokenUsed = null
      activeDataStreamId = null
      uidConflictRetryCount = 0
      pendingBroadcasterIntent = null
      pendingMicMutedIntent = null
    }
  }

  /**
   * Initializes the Agora RTC Engine lazily on-demand with global routing and TCP Cloud Proxy
   * auto-fallback so restricted NAT/emulator networks never get stuck on dead UDP links.
   */
  fun initEngine(appId: String = resolveConfiguredAppId()): Boolean {
    if (rtcEngine != null) return true
    synchronized(engineLock) {
      if (rtcEngine != null) return true
      val resolvedAppId = appId.trim().ifBlank { resolveConfiguredAppId() }
      if (!PriyaIntegrationConfig.isValidAgoraAppId(resolvedAppId)) {
        _isEngineInitialized.value = false
        _connectionError.value = "Agora account is not connected. Add your valid Agora App ID."
        Log.i(TAG, "Agora RtcEngine skipped: invalid or missing Agora App ID")
        return false
      }
      return try {
        val logFile = File(appContext.filesDir, "agora_rtc.log").absolutePath
        val config = RtcEngineConfig().apply {
          mContext = appContext
          mAppId = resolvedAppId
          mEventHandler = rtcEventHandler
          mChannelProfile = Constants.CHANNEL_PROFILE_LIVE_BROADCASTING
          mAreaCode = RtcEngineConfig.AreaCode.AREA_CODE_GLOB
          mLogConfig = RtcEngineConfig.LogConfig().apply {
            filePath = logFile
            fileSizeInKB = 512
            level = Constants.LogLevel.getValue(Constants.LogLevel.LOG_LEVEL_WARN)
          }
        }
        rtcEngine = RtcEngine.create(config).apply {
          setCloudProxy(Constants.PROXY_TYPE_TCP_AUTO_FALLBACK)
          setLogLevel(Constants.LogLevel.getValue(Constants.LogLevel.LOG_LEVEL_WARN))
          enableAudio()
          setDefaultAudioRoutetoSpeakerphone(true)
          enableAudioVolumeIndication(200, 3, true)
          setAudioProfile(Constants.AUDIO_PROFILE_MUSIC_STANDARD, Constants.AUDIO_SCENARIO_GAME_STREAMING)
        }
        _isEngineInitialized.value = true
        _connectionError.value = null
        Log.i(TAG, "Agora RtcEngine initialized cleanly (AppID=${resolvedAppId.take(6)}..., TCP auto-fallback enabled)")
        true
      } catch (t: Throwable) {
        _isEngineInitialized.value = false
        Log.w(TAG, "Agora RtcEngine unavailable in this environment: ${t.message}")
        false
      }
    }
  }

  /**
   * Authoritative async channel join that fetches and validates a channel+UID token via [AgoraTokenProvider]
   * before calling the RTC engine. Blocks unauthorized joins on protected rooms or invalid tokens.
   */
  suspend fun joinAudioChannelAuthorized(
    channelId: String,
    uid: Int = 0,
    firebaseUid: String? = null,
    appUserId: String = "",
    firebaseIdToken: String? = null,
    isBroadcaster: Boolean = false,
    isProtectedRoom: Boolean = false
  ): Boolean {
    val cleanChannel = channelId.trim().ifBlank { "party_room_default" }
    val resolvedUid = ensureDeterministicRtcUid(uid, appUserId, firebaseUid)
    val expectedAppId = resolveConfiguredAppId()
    val result = tokenProvider.fetchToken(
      AgoraTokenRequest(
        channelId = cleanChannel,
        rtcUid = resolvedUid,
        firebaseUid = firebaseUid,
        appUserId = appUserId,
        firebaseIdToken = firebaseIdToken,
        role = if (isBroadcaster) AgoraChannelRole.BROADCASTER else AgoraChannelRole.AUDIENCE,
        isProtectedRoom = isProtectedRoom
      )
    )
    return when (result) {
      is AgoraTokenResult.Failure -> {
        _tokenStatus.value = result.reason
        _connectionError.value = result.reason
        false
      }
      is AgoraTokenResult.AppIdModeAllowed -> {
        activeJoinProtectedRoom = false
        _tokenStatus.value = "App-ID mode"
        val effectiveBroadcaster = pendingBroadcasterIntent ?: isBroadcaster
        joinAudioChannel(cleanChannel, resolvedUid, token = null, isBroadcaster = effectiveBroadcaster)
      }
      is AgoraTokenResult.Token -> {
        if (!tokenProvider.validateTokenForJoin(result.token, cleanChannel, resolvedUid, expectedAppId)) {
          _tokenStatus.value = "Invalid token rejected before join"
          _connectionError.value = "Invalid Agora RTC token for channel $cleanChannel"
          false
        } else {
          activeJoinProtectedRoom = isProtectedRoom
          _tokenStatus.value = "Token verified"
          val effectiveBroadcaster = pendingBroadcasterIntent ?: isBroadcaster
          joinAudioChannel(cleanChannel, resolvedUid, token = result.token, isBroadcaster = effectiveBroadcaster)
        }
      }
    }
  }

  suspend fun joinVideoChannelAuthorized(
    channelId: String,
    uid: Int = 0,
    firebaseUid: String? = null,
    appUserId: String = "",
    firebaseIdToken: String? = null,
    isBroadcaster: Boolean = false,
    isProtectedRoom: Boolean = false
  ): Boolean {
    val cleanChannel = channelId.trim().ifBlank { "live_room_default" }
    val resolvedUid = ensureDeterministicRtcUid(uid, appUserId, firebaseUid)
    val expectedAppId = resolveConfiguredAppId()
    val result = tokenProvider.fetchToken(
      AgoraTokenRequest(
        channelId = cleanChannel,
        rtcUid = resolvedUid,
        firebaseUid = firebaseUid,
        appUserId = appUserId,
        firebaseIdToken = firebaseIdToken,
        role = if (isBroadcaster) AgoraChannelRole.BROADCASTER else AgoraChannelRole.AUDIENCE,
        isProtectedRoom = isProtectedRoom
      )
    )
    return when (result) {
      is AgoraTokenResult.Failure -> {
        _tokenStatus.value = result.reason
        _connectionError.value = result.reason
        false
      }
      is AgoraTokenResult.AppIdModeAllowed -> {
        activeJoinProtectedRoom = false
        _tokenStatus.value = "App-ID mode"
        val effectiveBroadcaster = pendingBroadcasterIntent ?: isBroadcaster
        joinVideoChannel(cleanChannel, resolvedUid, token = null, isBroadcaster = effectiveBroadcaster)
      }
      is AgoraTokenResult.Token -> {
        if (!tokenProvider.validateTokenForJoin(result.token, cleanChannel, resolvedUid, expectedAppId)) {
          _tokenStatus.value = "Invalid token rejected before join"
          _connectionError.value = "Invalid Agora RTC token for channel $cleanChannel"
          false
        } else {
          activeJoinProtectedRoom = isProtectedRoom
          _tokenStatus.value = "Token verified"
          val effectiveBroadcaster = pendingBroadcasterIntent ?: isBroadcaster
          joinVideoChannel(cleanChannel, resolvedUid, token = result.token, isBroadcaster = effectiveBroadcaster)
        }
      }
    }
  }

  /**
   * Join an audio/voice room channel (for Party Voice Rooms).
   * Prevents duplicate join calls on the same active channel and guarantees a deterministic non-zero UID.
   */
  fun joinAudioChannel(
    channelId: String,
    uid: Int = 0,
    token: String? = null,
    isBroadcaster: Boolean = false
  ): Boolean {
    val cleanChannel = channelId.trim().ifBlank { "party_room_default" }
    val resolvedUid = ensureDeterministicRtcUid(uid)
    _activeRtcUid.value = resolvedUid

    if (_isJoined.value && _currentChannel.value == cleanChannel) {
      setBroadcasterRole(isBroadcaster)
      return true
    }

    if (!isNetworkAvailable()) {
      Log.w(TAG, "Skipping Agora audio join for $cleanChannel: network unavailable")
      _connectionError.value = "Network unavailable"
      _isBroadcaster.value = isBroadcaster
      return false
    }

    if (rtcEngine == null && !initEngine()) {
      _isBroadcaster.value = isBroadcaster
      return false
    }

    hasRetriedTokenlessFallback = false
    hasAppliedForcedTcpProxy = false
    uidConflictRetryCount = 0
    val resolvedToken = resolveTokenForChannel(
      channelId = cleanChannel,
      explicitToken = token,
      fallbackToken = resolveConfiguredTempToken(),
      expectedAppId = resolveConfiguredAppId()
    )
    if (resolvedToken != null && !tokenProvider.validateTokenForJoin(resolvedToken, cleanChannel, resolvedUid, resolveConfiguredAppId())) {
      _connectionError.value = "Rejected mismatched Agora RTC token for $cleanChannel"
      return false
    }
    return joinAudioChannelInternal(cleanChannel, resolvedUid, resolvedToken, isBroadcaster)
  }

  private fun joinAudioChannelInternal(
    cleanChannel: String,
    uid: Int,
    resolvedToken: String?,
    isBroadcaster: Boolean
  ): Boolean {
    val effectiveBroadcaster = pendingBroadcasterIntent ?: isBroadcaster
    val effectiveMuted = if (effectiveBroadcaster) (pendingMicMutedIntent ?: false) else true
    activeJoinChannelId = cleanChannel
    activeJoinUid = uid
    _activeRtcUid.value = uid
    activeJoinIsVideo = false
    activeJoinIsBroadcaster = effectiveBroadcaster
    activeTokenUsed = resolvedToken

    return try {
      if (_isJoined.value && _currentChannel.value != null && _currentChannel.value != cleanChannel) {
        rtcEngine?.leaveChannel()
      }
      rtcEngine?.setCloudProxy(Constants.PROXY_TYPE_TCP_AUTO_FALLBACK)
      rtcEngine?.enableAudio()
      rtcEngine?.setDefaultAudioRoutetoSpeakerphone(true)
      rtcEngine?.enableLocalAudio(effectiveBroadcaster)
      rtcEngine?.muteLocalAudioStream(effectiveMuted)
      rtcEngine?.adjustRecordingSignalVolume(100)
      val options = ChannelMediaOptions().apply {
        channelProfile = Constants.CHANNEL_PROFILE_LIVE_BROADCASTING
        clientRoleType = if (effectiveBroadcaster) Constants.CLIENT_ROLE_BROADCASTER else Constants.CLIENT_ROLE_AUDIENCE
        autoSubscribeAudio = true
        autoSubscribeVideo = false
        publishMicrophoneTrack = effectiveBroadcaster
      }
      val res = rtcEngine?.joinChannel(resolvedToken, cleanChannel, uid, options)
      _isBroadcaster.value = effectiveBroadcaster
      _isMicMuted.value = effectiveMuted
      if (res == Constants.ERR_OK) {
        FirebaseServiceBridge.syncAgoraSessionState(appContext, cleanChannel, uid, "party", effectiveBroadcaster)
      }
      Log.i(TAG, "joinAudioChannel sent for channel=$cleanChannel uid=$uid broadcaster=$effectiveBroadcaster muted=$effectiveMuted tokenPresent=${resolvedToken != null} (res=$res)")
      res == Constants.ERR_OK
    } catch (t: Throwable) {
      Log.e(TAG, "Error joining audio channel $cleanChannel: ${t.message}", t)
      false
    }
  }

  /**
   * Join a video live stream channel (for Live Streaming Rooms).
   */
  fun joinVideoChannel(
    channelId: String,
    uid: Int = 0,
    token: String? = null,
    isBroadcaster: Boolean = false
  ): Boolean {
    val cleanChannel = channelId.trim().ifBlank { "live_room_default" }
    val resolvedUid = ensureDeterministicRtcUid(uid)
    _activeRtcUid.value = resolvedUid

    if (_isJoined.value && _currentChannel.value == cleanChannel) {
      setBroadcasterRole(isBroadcaster)
      return true
    }

    if (!isNetworkAvailable()) {
      Log.w(TAG, "Skipping Agora video join for $cleanChannel: network unavailable")
      _connectionError.value = "Network unavailable"
      _isBroadcaster.value = isBroadcaster
      return false
    }

    if (rtcEngine == null && !initEngine()) {
      _isBroadcaster.value = isBroadcaster
      return false
    }

    hasRetriedTokenlessFallback = false
    hasAppliedForcedTcpProxy = false
    uidConflictRetryCount = 0
    val resolvedToken = resolveTokenForChannel(
      channelId = cleanChannel,
      explicitToken = token,
      fallbackToken = resolveConfiguredTempToken(),
      expectedAppId = resolveConfiguredAppId()
    )
    if (resolvedToken != null && !tokenProvider.validateTokenForJoin(resolvedToken, cleanChannel, resolvedUid, resolveConfiguredAppId())) {
      _connectionError.value = "Rejected mismatched Agora RTC token for $cleanChannel"
      return false
    }
    return joinVideoChannelInternal(cleanChannel, resolvedUid, resolvedToken, isBroadcaster)
  }

  private fun joinVideoChannelInternal(
    cleanChannel: String,
    uid: Int,
    resolvedToken: String?,
    isBroadcaster: Boolean
  ): Boolean {
    val effectiveBroadcaster = pendingBroadcasterIntent ?: isBroadcaster
    val effectiveMuted = if (effectiveBroadcaster) (pendingMicMutedIntent ?: false) else true
    activeJoinChannelId = cleanChannel
    activeJoinUid = uid
    _activeRtcUid.value = uid
    activeJoinIsVideo = true
    activeJoinIsBroadcaster = effectiveBroadcaster
    activeTokenUsed = resolvedToken

    return try {
      if (_isJoined.value && _currentChannel.value != null && _currentChannel.value != cleanChannel) {
        rtcEngine?.leaveChannel()
      }
      rtcEngine?.setCloudProxy(Constants.PROXY_TYPE_TCP_AUTO_FALLBACK)
      rtcEngine?.enableAudio()
      rtcEngine?.enableVideo()
      rtcEngine?.enableLocalAudio(effectiveBroadcaster)
      rtcEngine?.muteLocalAudioStream(effectiveMuted)
      rtcEngine?.enableLocalVideo(effectiveBroadcaster)
      rtcEngine?.setDefaultAudioRoutetoSpeakerphone(true)
      val options = ChannelMediaOptions().apply {
        channelProfile = Constants.CHANNEL_PROFILE_LIVE_BROADCASTING
        clientRoleType = if (effectiveBroadcaster) Constants.CLIENT_ROLE_BROADCASTER else Constants.CLIENT_ROLE_AUDIENCE
        autoSubscribeAudio = true
        autoSubscribeVideo = true
        publishCameraTrack = effectiveBroadcaster
        publishMicrophoneTrack = effectiveBroadcaster
      }
      val res = rtcEngine?.joinChannel(resolvedToken, cleanChannel, uid, options)
      _isBroadcaster.value = effectiveBroadcaster
      _isMicMuted.value = effectiveMuted
      _isVideoMuted.value = !effectiveBroadcaster
      if (res == Constants.ERR_OK) {
        FirebaseServiceBridge.syncAgoraSessionState(appContext, cleanChannel, uid, "live", effectiveBroadcaster)
      }
      Log.i(TAG, "joinVideoChannel sent for channel=$cleanChannel uid=$uid broadcaster=$effectiveBroadcaster tokenPresent=${resolvedToken != null} (res=$res)")
      res == Constants.ERR_OK
    } catch (t: Throwable) {
      Log.e(TAG, "Error joining video channel $cleanChannel: ${t.message}", t)
      false
    }
  }

  /**
   * Re-enables local audio capture and publishing once RECORD_AUDIO permission is granted or
   * when claiming/switching a Party Room seat.
   */
  fun enableRealMicrophone(muted: Boolean = false) {
    pendingBroadcasterIntent = true
    pendingMicMutedIntent = muted
    _isBroadcaster.value = true
    _isMicMuted.value = muted
    try {
      rtcEngine?.enableAudio()
      rtcEngine?.setDefaultAudioRoutetoSpeakerphone(true)
      rtcEngine?.enableLocalAudio(true)
      rtcEngine?.adjustRecordingSignalVolume(100)
      rtcEngine?.setClientRole(Constants.CLIENT_ROLE_BROADCASTER)
      val options = ChannelMediaOptions().apply {
        clientRoleType = Constants.CLIENT_ROLE_BROADCASTER
        publishMicrophoneTrack = true
        autoSubscribeAudio = true
        if (activeJoinIsVideo) {
          publishCameraTrack = !_isVideoMuted.value
          autoSubscribeVideo = true
        }
      }
      rtcEngine?.updateChannelMediaOptions(options)
      rtcEngine?.muteLocalAudioStream(muted)
    } catch (t: Throwable) {
      Log.w(TAG, "enableRealMicrophone warning: ${t.message}")
    }
  }

  /**
   * Re-enables or pauses local camera capture & publishing cleanly.
   */
  fun enableRealCamera(enabled: Boolean = true) {
    _isVideoMuted.value = !enabled
    try {
      rtcEngine?.enableVideo()
      rtcEngine?.enableLocalVideo(enabled)
      rtcEngine?.muteLocalVideoStream(!enabled)
      val options = ChannelMediaOptions().apply {
        clientRoleType = if (_isBroadcaster.value) Constants.CLIENT_ROLE_BROADCASTER else Constants.CLIENT_ROLE_AUDIENCE
        publishCameraTrack = enabled
        autoSubscribeVideo = true
      }
      rtcEngine?.updateChannelMediaOptions(options)
      if (enabled) {
        rtcEngine?.startPreview()
      } else {
        rtcEngine?.stopPreview()
      }
    } catch (t: Throwable) {
      Log.w(TAG, "enableRealCamera warning: ${t.message}")
    }
  }

  fun setupLocalVideo(textureView: TextureView): Boolean {
    val engine = rtcEngine ?: return false
    return try {
      engine.enableVideo()
      engine.enableLocalVideo(true)
      engine.muteLocalVideoStream(false)
      val canvas = VideoCanvas(textureView, VideoCanvas.RENDER_MODE_HIDDEN, 0)
      engine.setupLocalVideo(canvas)
      engine.startPreview()
      _isVideoMuted.value = false
      true
    } catch (t: Throwable) {
      Log.e(TAG, "Error setting up local TextureView video: ${t.message}", t)
      false
    }
  }

  fun setupLocalVideo(surfaceView: SurfaceView): Boolean {
    val engine = rtcEngine ?: return false
    return try {
      engine.enableVideo()
      engine.enableLocalVideo(true)
      engine.muteLocalVideoStream(false)
      val canvas = VideoCanvas(surfaceView, VideoCanvas.RENDER_MODE_HIDDEN, 0)
      engine.setupLocalVideo(canvas)
      engine.startPreview()
      _isVideoMuted.value = false
      true
    } catch (t: Throwable) {
      Log.e(TAG, "Error setting up local video: ${t.message}", t)
      false
    }
  }

  fun stopLocalVideoPreview() {
    try {
      rtcEngine?.stopPreview()
    } catch (t: Throwable) {
      Log.w(TAG, "stopLocalVideoPreview warning: ${t.message}")
    }
  }

  fun setupRemoteVideo(textureView: TextureView, uid: Int) {
    try {
      rtcEngine?.enableVideo()
      val canvas = VideoCanvas(textureView, VideoCanvas.RENDER_MODE_HIDDEN, uid)
      rtcEngine?.setupRemoteVideo(canvas)
    } catch (t: Throwable) {
      Log.e(TAG, "Error setting up remote TextureView video: ${t.message}", t)
    }
  }

  fun setupRemoteVideo(surfaceView: SurfaceView, uid: Int) {
    try {
      rtcEngine?.enableVideo()
      val canvas = VideoCanvas(surfaceView, VideoCanvas.RENDER_MODE_HIDDEN, uid)
      rtcEngine?.setupRemoteVideo(canvas)
    } catch (t: Throwable) {
      Log.e(TAG, "Error setting up remote video: ${t.message}", t)
    }
  }

  fun muteLocalAudio(mute: Boolean) {
    pendingMicMutedIntent = mute
    try {
      if (!mute) {
        rtcEngine?.enableAudio()
        rtcEngine?.enableLocalAudio(true)
      }
      rtcEngine?.muteLocalAudioStream(mute)
    } catch (t: Throwable) {
      Log.w(TAG, "muteLocalAudio warning: ${t.message}")
    }
    _isMicMuted.value = mute
  }

  fun muteAllRemoteAudio(mute: Boolean) {
    try {
      rtcEngine?.muteAllRemoteAudioStreams(mute)
    } catch (t: Throwable) {
      Log.w(TAG, "muteAllRemoteAudio warning: ${t.message}")
    }
    _isRemoteAudioMuted.value = mute
  }

  fun setBroadcasterRole(isBroadcaster: Boolean) {
    pendingBroadcasterIntent = isBroadcaster
    if (!isBroadcaster) {
      pendingMicMutedIntent = true
    }
    _isBroadcaster.value = isBroadcaster
    try {
      val role = if (isBroadcaster) Constants.CLIENT_ROLE_BROADCASTER else Constants.CLIENT_ROLE_AUDIENCE
      if (isBroadcaster) {
        rtcEngine?.enableAudio()
        rtcEngine?.adjustRecordingSignalVolume(100)
      }
      rtcEngine?.enableLocalAudio(isBroadcaster)
      rtcEngine?.setClientRole(role)
      val options = ChannelMediaOptions().apply {
        clientRoleType = role
        publishMicrophoneTrack = isBroadcaster
        autoSubscribeAudio = true
      }
      rtcEngine?.updateChannelMediaOptions(options)
      if (!isBroadcaster) {
        rtcEngine?.muteLocalAudioStream(true)
        _isMicMuted.value = true
      }
    } catch (t: Throwable) {
      Log.w(TAG, "Error updating Agora client role: ${t.message}")
      if (!isBroadcaster) {
        _isMicMuted.value = true
      }
    }
  }

  fun muteLocalVideo(mute: Boolean) {
    try {
      rtcEngine?.enableLocalVideo(!mute)
      rtcEngine?.muteLocalVideoStream(mute)
    } catch (t: Throwable) {
      Log.w(TAG, "muteLocalVideo warning: ${t.message}")
    }
    _isVideoMuted.value = mute
  }

  fun switchCamera() {
    try {
      rtcEngine?.switchCamera()
    } catch (t: Throwable) {
      Log.w(TAG, "switchCamera warning: ${t.message}")
    }
  }

  fun ensureDataStream(): Int? {
    val engine = rtcEngine ?: return null
    val existing = activeDataStreamId
    if (existing != null && existing >= 0) return existing
    return try {
      val cfg = DataStreamConfig().apply {
        syncWithAudio = false
        ordered = true
      }
      val streamId = engine.createDataStream(cfg)
      if (streamId >= 0) {
        activeDataStreamId = streamId
        streamId
      } else {
        null
      }
    } catch (t: Throwable) {
      Log.w(TAG, "ensureDataStream failed: ${t.message}")
      null
    }
  }

  fun sendInRoomDataMessage(message: String): Boolean {
    val trimmed = message.trim()
    if (trimmed.isEmpty()) return false
    val engine = rtcEngine ?: return false
    if (!_isJoined.value) return false
    val streamId = ensureDataStream() ?: return false
    return try {
      val bytes = trimmed.toByteArray(Charsets.UTF_8)
      if (bytes.size > 1024) return false
      engine.sendStreamMessage(streamId, bytes) == 0
    } catch (t: Throwable) {
      Log.w(TAG, "sendInRoomDataMessage failed: ${t.message}")
      false
    }
  }

  fun leaveChannel() {
    activeTokenRenewalJob?.cancel()
    activeTokenRenewalJob = null
    val prevChannel = activeJoinChannelId
    val prevUid = activeJoinUid
    try {
      if (!prevChannel.isNullOrBlank() && AgoraRtcUidMapper.isValidRtcUid(prevUid)) {
        FirebaseServiceBridge.removeAgoraSessionState(appContext, prevChannel, prevUid)
      }
      rtcEngine?.muteLocalAudioStream(true)
      rtcEngine?.enableLocalAudio(false)
      rtcEngine?.leaveChannel()
    } catch (t: Throwable) {
      Log.e(TAG, "Error leaving channel: ${t.message}", t)
    } finally {
      activeDataStreamId = null
      activeJoinChannelId = null
      activeJoinUid = 0
      activeJoinProtectedRoom = false
      activeTokenUsed = null
      hasRetriedTokenlessFallback = false
      hasAppliedForcedTcpProxy = false
      uidConflictRetryCount = 0
      _isJoined.value = false
      _isReconnecting.value = false
      _currentChannel.value = null
      _activeRtcUid.value = 0
      _connectionState.value = Constants.CONNECTION_STATE_DISCONNECTED
      _connectionError.value = null
      _tokenStatus.value = null
      _isBroadcaster.value = false
      _isMicMuted.value = true
      _isRemoteAudioMuted.value = false
      _remoteUsers.value = emptySet()
      _speakingUsers.value = emptySet()
      pendingBroadcasterIntent = null
      pendingMicMutedIntent = null
    }
  }

  fun destroy() {
    leaveChannel()
    synchronized(engineLock) {
      try {
        RtcEngine.destroy()
      } catch (t: Throwable) {
        Log.w(TAG, "RtcEngine.destroy warning: ${t.message}")
      }
      rtcEngine = null
      _isEngineInitialized.value = false
    }
  }
}
