package com.example.ui.loading

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeout

enum class PriyaErrorKind {
  OFFLINE,
  TIMEOUT,
  PERMISSION_DENIED,
  AUTH_EXPIRED,
  UNKNOWN
}

data class PriyaLoadError(
  val kind: PriyaErrorKind,
  val message: String,
  val timestampMs: Long = System.currentTimeMillis()
)

sealed interface StartupLoadState {
  data object Loading : StartupLoadState
  data object Ready : StartupLoadState
  data class Error(val error: PriyaLoadError) : StartupLoadState
}

data class ScreenLoadState(
  val isInitialLoading: Boolean = false,
  val isRefreshing: Boolean = false,
  val isSyncing: Boolean = false,
  val isLoadingMore: Boolean = false,
  val hasLoadedOnce: Boolean = false,
  val hasMore: Boolean = true,
  val error: PriyaLoadError? = null,
  val lastUpdatedMs: Long = 0L
) {
  val isBusy: Boolean get() = isInitialLoading || isRefreshing
}

object PriyaLoadingScreens {
  const val HOME_LIVE = "home_live"
  const val HOME_PARTY = "home_party"
  const val DISCOVER_SQUARE = "discover_square"
  const val PROFILE_MI = "profile_mi"
  const val PROFILE_DETAIL = "profile_detail"
  const val MESSAGES = "messages"
  const val NOTIFICATIONS = "notifications"
  const val AGENCY_CENTRE = "agency_centre"
  const val AGENCY_INVITE = "agency_invite"
  const val RANKING = "ranking"
  const val STORE = "store"
  const val VIP_CENTER = "vip_center"
  const val HOST_CENTER = "host_center"
  const val SETTINGS = "settings"
  const val ADMIN_PANEL = "admin_panel"
}

/**
 * Centralized loading, refresh, pagination, action-deduplication, and error-recovery coordinator
 * for Priya Live. Includes an explicit active Live/Party Room guard so background/full-screen
 * loaders never disrupt an active audio/video session, seats, mic, or chat.
 */
class PriyaLoadingController {

  private val _startupState = MutableStateFlow<StartupLoadState>(StartupLoadState.Loading)
  val startupState: StateFlow<StartupLoadState> = _startupState.asStateFlow()

  private val _screenStates = MutableStateFlow<Map<String, ScreenLoadState>>(emptyMap())
  val screenStates: StateFlow<Map<String, ScreenLoadState>> = _screenStates.asStateFlow()

  private val _activeButtonActions = MutableStateFlow<Set<String>>(emptySet())
  val activeButtonActions: StateFlow<Set<String>> = _activeButtonActions.asStateFlow()

  private val _isLiveOrPartySessionActive = MutableStateFlow(false)
  val isLiveOrPartySessionActive: StateFlow<Boolean> = _isLiveOrPartySessionActive.asStateFlow()

  private val registeredListenerKeys = mutableSetOf<String>()

  fun screenState(screenKey: String): ScreenLoadState {
    return _screenStates.value[screenKey] ?: ScreenLoadState()
  }

  fun isActionRunning(actionKey: String): Boolean {
    return _activeButtonActions.value.contains(actionKey)
  }

  fun markSessionActive(active: Boolean) {
    _isLiveOrPartySessionActive.value = active
  }

  fun canShowFullScreenOverlay(allowOverActiveRoom: Boolean = false): Boolean {
    if (allowOverActiveRoom) return true
    return !_isLiveOrPartySessionActive.value
  }

  fun beginStartup() {
    _startupState.value = StartupLoadState.Loading
  }

  fun completeStartup() {
    _startupState.value = StartupLoadState.Ready
  }

  fun failStartup(error: PriyaLoadError) {
    _startupState.value = StartupLoadState.Error(error)
  }

  fun failStartup(throwable: Throwable) {
    _startupState.value = StartupLoadState.Error(classifyError(throwable))
  }

  /**
   * Starts a first-time load, cached revisit silent sync, or pull-to-refresh.
   * Returns false if a refresh/load is already in flight (single-flight protection).
   */
  fun beginScreenLoad(
    screenKey: String,
    hasCachedData: Boolean,
    isRefresh: Boolean = false
  ): Boolean {
    var started = false
    _screenStates.update { map ->
      val current = map[screenKey] ?: ScreenLoadState()
      if (isRefresh && current.isRefreshing) {
        return@update map
      }
      if (!isRefresh && current.isInitialLoading) {
        return@update map
      }
      started = true
      val next = when {
        isRefresh -> current.copy(
          isRefreshing = true,
          error = null
        )
        hasCachedData || current.hasLoadedOnce -> current.copy(
          isInitialLoading = false,
          isSyncing = true,
          error = null
        )
        else -> current.copy(
          isInitialLoading = true,
          error = null
        )
      }
      map + (screenKey to next)
    }
    return started
  }

  fun completeScreenLoad(
    screenKey: String,
    hasMore: Boolean = true,
    nowMs: Long = System.currentTimeMillis()
  ) {
    _screenStates.update { map ->
      val current = map[screenKey] ?: ScreenLoadState()
      map + (
        screenKey to current.copy(
          isInitialLoading = false,
          isRefreshing = false,
          isSyncing = false,
          isLoadingMore = false,
          hasLoadedOnce = true,
          hasMore = hasMore,
          error = null,
          lastUpdatedMs = nowMs
        )
      )
    }
  }

  fun failScreenLoad(screenKey: String, throwable: Throwable) {
    failScreenLoad(screenKey, classifyError(throwable))
  }

  fun failScreenLoad(screenKey: String, error: PriyaLoadError) {
    _screenStates.update { map ->
      val current = map[screenKey] ?: ScreenLoadState()
      map + (
        screenKey to current.copy(
          isInitialLoading = false,
          isRefreshing = false,
          isSyncing = false,
          isLoadingMore = false,
          error = error
        )
      )
    }
  }

  fun beginLoadMore(screenKey: String): Boolean {
    var started = false
    _screenStates.update { map ->
      val current = map[screenKey] ?: ScreenLoadState()
      if (current.isLoadingMore || current.isRefreshing || !current.hasMore) {
        return@update map
      }
      started = true
      map + (screenKey to current.copy(isLoadingMore = true, error = null))
    }
    return started
  }

  fun completeLoadMore(screenKey: String, hasMore: Boolean) {
    _screenStates.update { map ->
      val current = map[screenKey] ?: ScreenLoadState()
      map + (
        screenKey to current.copy(
          isLoadingMore = false,
          hasMore = hasMore,
          error = null
        )
      )
    }
  }

  fun clearError(screenKey: String) {
    _screenStates.update { map ->
      val current = map[screenKey] ?: return@update map
      map + (screenKey to current.copy(error = null))
    }
  }

  /**
   * Prevents duplicate button submissions when a user double-taps an action.
   */
  fun tryStartAction(actionKey: String): Boolean {
    var acquired = false
    _activeButtonActions.update { set ->
      if (set.contains(actionKey)) {
        set
      } else {
        acquired = true
        set + actionKey
      }
    }
    return acquired
  }

  fun finishAction(actionKey: String) {
    _activeButtonActions.update { set -> set - actionKey }
  }

  suspend fun <T> runAction(
    actionKey: String,
    timeoutMs: Long = 15_000L,
    block: suspend () -> T
  ): Result<T>? {
    if (!tryStartAction(actionKey)) return null
    return try {
      val result = withTimeout(timeoutMs) { block() }
      Result.success(result)
    } catch (t: Throwable) {
      Result.failure(t)
    } finally {
      finishAction(actionKey)
    }
  }

  @Synchronized
  fun registerListenerKey(listenerKey: String): Boolean {
    return registeredListenerKeys.add(listenerKey)
  }

  @Synchronized
  fun unregisterListenerKey(listenerKey: String) {
    registeredListenerKeys.remove(listenerKey)
  }

  @Synchronized
  fun hasListenerKey(listenerKey: String): Boolean {
    return registeredListenerKeys.contains(listenerKey)
  }

  @Synchronized
  fun resetForTesting() {
    registeredListenerKeys.clear()
    _startupState.value = StartupLoadState.Loading
    _screenStates.value = emptyMap()
    _activeButtonActions.value = emptySet()
    _isLiveOrPartySessionActive.value = false
  }

  companion object {
    fun classifyError(throwable: Throwable): PriyaLoadError {
      return when (throwable) {
        is TimeoutCancellationException -> PriyaLoadError(
          kind = PriyaErrorKind.TIMEOUT,
          message = "Connection timed out. Please try again."
        )
        is FirebaseNetworkException -> PriyaLoadError(
          kind = PriyaErrorKind.OFFLINE,
          message = "Network unavailable. Showing saved data."
        )
        is FirebaseFirestoreException -> when (throwable.code) {
          FirebaseFirestoreException.Code.PERMISSION_DENIED -> PriyaLoadError(
            kind = PriyaErrorKind.PERMISSION_DENIED,
            message = "Access restricted for this action."
          )
          FirebaseFirestoreException.Code.UNAUTHENTICATED -> PriyaLoadError(
            kind = PriyaErrorKind.AUTH_EXPIRED,
            message = "Session expired. Please sign in again."
          )
          FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> PriyaLoadError(
            kind = PriyaErrorKind.TIMEOUT,
            message = "Server took too long to respond."
          )
          FirebaseFirestoreException.Code.UNAVAILABLE -> PriyaLoadError(
            kind = PriyaErrorKind.OFFLINE,
            message = "Service temporarily unreachable."
          )
          else -> PriyaLoadError(
            kind = PriyaErrorKind.UNKNOWN,
            message = throwable.message ?: "Unable to sync right now."
          )
        }
        else -> {
          val msg = throwable.message?.lowercase().orEmpty()
          when {
            msg.contains("timeout") -> PriyaLoadError(
              kind = PriyaErrorKind.TIMEOUT,
              message = "Request timed out. Please retry."
            )
            msg.contains("network") || msg.contains("offline") || msg.contains("unable to resolve host") ->
              PriyaLoadError(
                kind = PriyaErrorKind.OFFLINE,
                message = "No internet connection. Please try again."
              )
            msg.contains("permission") -> PriyaLoadError(
              kind = PriyaErrorKind.PERMISSION_DENIED,
              message = "Permission denied."
            )
            else -> PriyaLoadError(
              kind = PriyaErrorKind.UNKNOWN,
              message = throwable.message?.take(90) ?: "Something went wrong. Please retry."
            )
          }
        }
      }
    }
  }
}

object PriyaLoadingManager {
  val Global: PriyaLoadingController = PriyaLoadingController()
}
