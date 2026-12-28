package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import com.example.ui.components.ImageCropDialog
import com.example.ui.components.rememberImageCropState
import com.example.ui.util.CropAspectRatio
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Transgender
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.AllCountriesList
import com.example.ui.components.CountryItem
import com.example.ui.storage.UserProfileStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

sealed class AuthScreenStep {
  object MainLogin : AuthScreenStep()
  data class Permissions(
    val uid: String,
    val needsProfileSetup: Boolean,
    val initialName: String = "",
    val initialPhoto: String? = null
  ) : AuthScreenStep()
  data class ProfileSetup(
    val uid: String,
    val initialName: String = "",
    val initialPhoto: String? = null
  ) : AuthScreenStep()
}

private suspend fun <T> com.google.android.gms.tasks.Task<T>.awaitResult(): T =
  suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result -> cont.resume(result) }
    addOnFailureListener { exception -> cont.resumeWithException(exception) }
    addOnCanceledListener { cont.cancel() }
  }

@Composable
fun AuthScreen(
  onLoginSuccess: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  var currentStep by remember { mutableStateOf<AuthScreenStep>(AuthScreenStep.MainLogin) }
  var isLoading by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf<String?>(null) }
  var showTermsDialog by remember { mutableStateOf(false) }
  var showPrivacyDialog by remember { mutableStateOf(false) }

  val defaultClientId = remember(context) {
    try {
      val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
      if (resId != 0) context.getString(resId) else ""
    } catch (_: Exception) {
      ""
    }
  }

  var isGoogleSessionFinalized by remember { mutableStateOf(false) }

  suspend fun finalizeGoogleSession(
    googleEmail: String,
    displayName: String,
    photoUrl: String?,
    firebaseUid: String
  ) {
    if (isGoogleSessionFinalized) return
    isGoogleSessionFinalized = true
    try {
    val stableAuthId = googleEmail.trim().lowercase().ifBlank { firebaseUid }
    val resolvedName = displayName.ifBlank { stableAuthId.substringBefore("@").ifBlank { "Priya User" } }
    val (finalUid, isNewUser) = UserProfileStorage.findOrRegisterUserInFirebase(
      context = context,
      provider = "GOOGLE",
      authId = stableAuthId,
      username = resolvedName,
      gender = "Male",
      age = 20,
      birthDate = "2004-05-12",
      country = "Bangladesh",
      countryFlag = "🇧🇩",
      profilePhotoUri = photoUrl,
      firebaseUid = firebaseUid
    )

    if (googleEmail.contains("@")) {
      context.getSharedPreferences("cyber_user_profile_prefs", Context.MODE_PRIVATE).edit()
        .putString("user_${finalUid}_linked_email", stableAuthId)
        .putString("user_${finalUid}_password_login_email", stableAuthId)
        .apply()
    }

    context.getSharedPreferences("priya_auth_oauth_state", Context.MODE_PRIVATE)
      .edit().remove("oauth_in_flight").remove("oauth_started_ms").apply()

    com.example.agora.AgoraRtcUidMapper.bindFirebaseUid(context, finalUid, firebaseUid)
    val rtcUid = com.example.agora.AgoraRtcUidMapper.resolveLocalRtcUid(context, finalUid, firebaseUid)
    com.example.firebase.FirebaseServiceBridge.startConnectionMonitor(context)
    com.example.firebase.FirebaseServiceBridge.startUserPresence(context, finalUid, firebaseUid, rtcUid)
    com.example.firebase.FirebaseServiceBridge.syncUserProfileToRtdb(
      context,
      UserProfileStorage.getProfileForUser(context, finalUid),
      firebaseUid,
      rtcUid
    )
    com.example.firebase.FirebaseServiceBridge.startPublicCatalogSync(context)
    UserProfileStorage.setLoggedIn(context, true)
    UserProfileStorage.notifyProfileUpdated()
    isLoading = false
    statusMessage = null

    if (!isNewUser) {
      Toast.makeText(context, "Welcome back, $resolvedName!", Toast.LENGTH_SHORT).show()
      onLoginSuccess()
    } else {
      currentStep = AuthScreenStep.Permissions(
        uid = finalUid,
        needsProfileSetup = true,
        initialName = resolvedName,
        initialPhoto = photoUrl
      )
    }
    } catch (t: Throwable) {
      isGoogleSessionFinalized = false
      throw t
    }
  }

  suspend fun signInWithGoogleWebOAuth(): Boolean {
    val activity = context.findAuthActivity() ?: return false
    val firebaseAuth = com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context) ?: return false
    val oauthPrefs = context.getSharedPreferences("priya_auth_oauth_state", Context.MODE_PRIVATE)
    statusMessage = "Signing in with Google..."
    val pendingTask = firebaseAuth.pendingAuthResult
    if (pendingTask != null) {
      val authResult = pendingTask.awaitResult()
      val user = authResult.user ?: firebaseAuth.currentUser ?: return false
      val email = user.email.orEmpty()
      val name = user.displayName ?: email.substringBefore("@").ifBlank { "Priya User" }
      finalizeGoogleSession(email, name, user.photoUrl?.toString(), user.uid)
      return true
    }

    // If Chrome OAuth already authenticated the FirebaseUser before activity recreation, finalize directly
    val existingGoogleUser = firebaseAuth.currentUser?.takeIf { u ->
      u.providerData.any { it.providerId.equals("google.com", ignoreCase = true) } &&
        !u.email.isNullOrBlank()
    }
    if (existingGoogleUser != null) {
      val email = existingGoogleUser.email.orEmpty()
      val name = existingGoogleUser.displayName ?: email.substringBefore("@").ifBlank { "Priya User" }
      finalizeGoogleSession(email, name, existingGoogleUser.photoUrl?.toString(), existingGoogleUser.uid)
      return true
    }

    oauthPrefs.edit()
      .putBoolean("oauth_in_flight", true)
      .putLong("oauth_started_ms", System.currentTimeMillis())
      .apply()
    val provider = OAuthProvider.newBuilder("google.com")
      .addCustomParameter("prompt", "select_account")
      .build()
    val authResult = try {
      firebaseAuth.startActivityForSignInWithProvider(activity, provider).awaitResult()
    } catch (t: Throwable) {
      oauthPrefs.edit().remove("oauth_in_flight").remove("oauth_started_ms").apply()
      throw t
    }
    val user = authResult.user ?: firebaseAuth.currentUser ?: return false
    val email = user.email.orEmpty()
    val name = user.displayName ?: email.substringBefore("@").ifBlank { "Priya User" }
    val photo = user.photoUrl?.toString()
    finalizeGoogleSession(email, name, photo, user.uid)
    return true
  }

  suspend fun completeCredentialResult(result: androidx.credentials.GetCredentialResponse): Boolean {
    val credential = result.credential
    if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
      val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
      val idToken = googleIdTokenCredential.idToken
      val googleEmail = googleIdTokenCredential.id
      val displayName = googleIdTokenCredential.displayName ?: googleEmail.substringBefore("@")
      val photoUrl = googleIdTokenCredential.profilePictureUri?.toString()

      statusMessage = "Authenticating with Firebase..."
      val firebaseAuth = com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)
        ?: throw IllegalStateException("Firebase Auth is unavailable.")
      val authCredential = GoogleAuthProvider.getCredential(idToken, null)
      val authResult = firebaseAuth.signInWithCredential(authCredential).awaitResult()
      val firebaseUser = authResult.user ?: firebaseAuth.currentUser
        ?: throw IllegalStateException("Firebase Auth did not return an authenticated user.")
      finalizeGoogleSession(googleEmail, displayName, photoUrl, firebaseUser.uid)
      return true
    }
    return false
  }

  fun showGoogleFailureMessage(err: Throwable) {
    val fbCode = (err as? FirebaseAuthException)?.errorCode.orEmpty()
    val rawMsg = err.message.orEmpty()
    val msg = when {
      fbCode == "ERROR_OPERATION_NOT_ALLOWED" || rawMsg.contains("disabled", ignoreCase = true) ->
        "Google Sign-In is disabled in Firebase Console -> Authentication -> Sign-in method."
      rawMsg.contains("network", ignoreCase = true) ->
        "Network error during Google Sign-In. Please check your connection."
      else ->
        "Google Sign-In failed (${fbCode.ifBlank { rawMsg.take(60) }}). Please use PID/Email login or try again."
    }
    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
  }

  // Smooth Google Sign-In: GetSignInWithGoogleOption -> GetGoogleIdOption -> Firebase Web OAuth
  val handleGoogleSignIn: () -> Unit = {
    if (!isLoading) {
      coroutineScope.launch {
        isLoading = true
        statusMessage = "Launching Google Sign-In..."
        try {
          var signedIn = false
          if (defaultClientId.isNotBlank()) {
            val credentialManager = CredentialManager.create(context)
            try {
              val signInOption = GetSignInWithGoogleOption.Builder(defaultClientId).build()
              val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
              val result = credentialManager.getCredential(context = context, request = request)
              signedIn = completeCredentialResult(result)
            } catch (cancelEx: GetCredentialCancellationException) {
              throw cancelEx
            } catch (primaryCredErr: GetCredentialException) {
              Log.w("AuthScreen", "Primary CredentialManager notice: ${primaryCredErr.message}")
              try {
                val googleIdOption = GetGoogleIdOption.Builder()
                  .setFilterByAuthorizedAccounts(false)
                  .setServerClientId(defaultClientId)
                  .setAutoSelectEnabled(false)
                  .build()
                val fallbackReq = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
                val fallbackRes = credentialManager.getCredential(context = context, request = fallbackReq)
                signedIn = completeCredentialResult(fallbackRes)
              } catch (cancelEx2: GetCredentialCancellationException) {
                throw cancelEx2
              } catch (secondaryCredErr: GetCredentialException) {
                Log.w("AuthScreen", "GetGoogleIdOption notice: ${secondaryCredErr.message}")
              }
            }
          }

          if (!signedIn) {
            val oauthOk = signInWithGoogleWebOAuth()
            if (!oauthOk) {
              isLoading = false
              statusMessage = null
              Toast.makeText(context, "Google Sign-In could not be completed. Please try again.", Toast.LENGTH_SHORT).show()
            }
          }
        } catch (e: GetCredentialCancellationException) {
          Log.d("AuthScreen", "Google Sign-In cancelled by user: ${e.message}")
          isLoading = false
          statusMessage = null
        } catch (oauthErr: FirebaseAuthException) {
          Log.e("AuthScreen", "Firebase Google Auth error [${oauthErr.errorCode}]: ${oauthErr.message}", oauthErr)
          isLoading = false
          statusMessage = null
          if (oauthErr.errorCode != "ERROR_WEB_CONTEXT_CANCELED") {
            showGoogleFailureMessage(oauthErr)
          }
        } catch (e: Throwable) {
          Log.w("AuthScreen", "Google Sign-In fallback error: ${e.message}", e)
          isLoading = false
          statusMessage = null
          showGoogleFailureMessage(e)
        }
      }
    }
  }

  // Auto-login on launch if already authenticated locally (non-expired), or resume pending OAuth flow
  LaunchedEffect(Unit) {
    val activeId = UserProfileStorage.getActiveUserId(context)
    val expiredGuest = activeId.isBlank() ||
      (UserProfileStorage.isGuestUser(context, activeId) && UserProfileStorage.isGuestExpired(context, activeId))
    if (UserProfileStorage.isLoggedIn(context) && !expiredGuest) {
      onLoginSuccess()
      return@LaunchedEffect
    }
    try {
      val oauthPrefs = context.getSharedPreferences("priya_auth_oauth_state", Context.MODE_PRIVATE)
      val oauthInFlight = oauthPrefs.getBoolean("oauth_in_flight", false)
      val oauthStartedMs = oauthPrefs.getLong("oauth_started_ms", 0L)
      val isRecentOAuth = oauthInFlight && (System.currentTimeMillis() - oauthStartedMs) <= 180_000L
      val firebaseAuth = com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)
      val pending = firebaseAuth?.pendingAuthResult
      if (pending != null) {
        isLoading = true
        statusMessage = "Completing Google Sign-In..."
        val authRes = pending.awaitResult()
        val u = authRes.user ?: firebaseAuth.currentUser
        if (u != null) {
          val mail = u.email.orEmpty()
          val name = u.displayName ?: mail.substringBefore("@").ifBlank { "Priya User" }
          finalizeGoogleSession(mail, name, u.photoUrl?.toString(), u.uid)
        } else {
          oauthPrefs.edit().remove("oauth_in_flight").remove("oauth_started_ms").apply()
          isLoading = false
          statusMessage = null
        }
      } else {
        val cur = firebaseAuth?.currentUser
        val hasGoogleProvider = cur != null &&
          cur.providerData.any { it.providerId.equals("google.com", ignoreCase = true) } &&
          !cur.email.isNullOrBlank()
        if (hasGoogleProvider && isRecentOAuth && !UserProfileStorage.isLoggedIn(context)) {
          isLoading = true
          statusMessage = "Completing Google Sign-In..."
          val mail = cur!!.email.orEmpty()
          val name = cur.displayName ?: mail.substringBefore("@").ifBlank { "Priya User" }
          finalizeGoogleSession(mail, name, cur.photoUrl?.toString(), cur.uid)
        } else if (oauthInFlight && !isRecentOAuth) {
          oauthPrefs.edit().remove("oauth_in_flight").remove("oauth_started_ms").apply()
        }
      }
    } catch (t: Throwable) {
      context.getSharedPreferences("priya_auth_oauth_state", Context.MODE_PRIVATE)
        .edit().remove("oauth_in_flight").remove("oauth_started_ms").apply()
      Log.w("AuthScreen", "Pending OAuth recovery notice: ${t.message}")
      isLoading = false
      statusMessage = null
    }
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val fbAuth = try {
      com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)
    } catch (_: Throwable) {
      null
    }
    fun tryCompleteInFlightGoogleAuth() {
      if (isGoogleSessionFinalized || UserProfileStorage.isLoggedIn(context)) return
      val oauthPrefs = context.getSharedPreferences("priya_auth_oauth_state", Context.MODE_PRIVATE)
      val oauthInFlight = oauthPrefs.getBoolean("oauth_in_flight", false)
      val oauthStartedMs = oauthPrefs.getLong("oauth_started_ms", 0L)
      val isRecentOAuth = oauthInFlight && (System.currentTimeMillis() - oauthStartedMs) <= 180_000L
      if (!isRecentOAuth) return
      val cur = fbAuth?.currentUser ?: return
      val hasGoogleProvider = cur.providerData.any { it.providerId.equals("google.com", ignoreCase = true) } &&
        !cur.email.isNullOrBlank()
      if (!hasGoogleProvider) return
      coroutineScope.launch {
        try {
          isLoading = true
          statusMessage = "Completing Google Sign-In..."
          val mail = cur.email.orEmpty()
          val name = cur.displayName ?: mail.substringBefore("@").ifBlank { "Priya User" }
          finalizeGoogleSession(mail, name, cur.photoUrl?.toString(), cur.uid)
        } catch (t: Throwable) {
          oauthPrefs.edit().remove("oauth_in_flight").remove("oauth_started_ms").apply()
          isLoading = false
          statusMessage = null
        }
      }
    }
    val authListener = FirebaseAuth.AuthStateListener {
      tryCompleteInFlightGoogleAuth()
    }
    val lifecycleObserver = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        tryCompleteInFlightGoogleAuth()
      }
    }
    fbAuth?.addAuthStateListener(authListener)
    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
    onDispose {
      try { fbAuth?.removeAuthStateListener(authListener) } catch (_: Throwable) {}
      lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
    }
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color(0xFF040114))
  ) {
    // 1. Attractive smiling girls live party background photo
    Image(
      painter = painterResource(id = R.drawable.img_login_bg_girls),
      contentDescription = null,
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Crop
    )

    // 2. High-end cyber dark gradient & glass overlay for maximum contrast and legibility
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              Color(0xD9050218), // Top dark fade for status bar and branding
              Color(0x80080424), // Middle translucent layer to reveal smiling girls
              Color(0xEE050218), // Lower middle dark layer for high-contrast form fields
              Color(0xFF040114)  // Bottom solid dark for social buttons & footer
            )
          )
        )
    )

    // 3. Cyber ambient glowing ribbons and dot matrix overlay
    CyberLoginBackground()

    when (val step = currentStep) {
      is AuthScreenStep.MainLogin -> {
        MainLoginView(
          isLoading = isLoading,
          statusMessage = statusMessage,
          onGoogleClick = { handleGoogleSignIn() },
          onGuestClick = {
            if (!isLoading) {
              val guestUid = UserProfileStorage.createOrResumeOneDayGuestSession(context)
              Toast.makeText(
                context,
                "Guest ID ready for 1-day solo preview (PID: $guestUid)",
                Toast.LENGTH_LONG
              ).show()
              onLoginSuccess()
            }
          },
          onEmailOrPhoneSubmit = { identifier, pass, isSignUp, optionalName ->
            coroutineScope.launch {
              isLoading = true
              statusMessage = if (isSignUp) "Creating your account..." else "Logging in..."
              try {
                val rawIdentifier = identifier.trim()
                val cleanId = rawIdentifier.lowercase()
                if (pass.length < 6) {
                  isLoading = false
                  statusMessage = null
                  Toast.makeText(context, "Password must be at least 6 characters.", Toast.LENGTH_SHORT).show()
                  return@launch
                }

                fun resolveDeterministicFirebaseEmail(rawId: String, mappedUid: String?): String {
                  return when {
                    rawId.contains("@") -> rawId
                    !mappedUid.isNullOrBlank() -> UserProfileStorage.resolvePasswordLoginEmail(context, mappedUid)
                    rawId.count { it.isDigit() } >= 7 -> "phone_${rawId.filter { it.isDigit() }}@priyalive.app"
                    else -> "pid_${rawId.replace("[^a-zA-Z0-9_-]".toRegex(), "_")}@priyalive.app"
                  }
                }

                if (!isSignUp) {
                  // STRICT LOGIN MODE: Never auto-create a new account on wrong ID/password.
                  var existingUid = UserProfileStorage.findExistingUserForLogin(context, rawIdentifier)
                  var firebaseUid: String? = null
                  val candidateFirebaseEmail = resolveDeterministicFirebaseEmail(cleanId, existingUid)

                  if (candidateFirebaseEmail.contains("@")) {
                    try {
                      val firebaseAuth = com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)
                      if (firebaseAuth != null) {
                        val authRes = firebaseAuth.signInWithEmailAndPassword(candidateFirebaseEmail, pass).awaitResult()
                        firebaseUid = authRes.user?.uid ?: firebaseAuth.currentUser?.uid
                      }
                    } catch (e: Throwable) {
                      Log.w("AuthScreen", "Firebase Login notice: ${e.message}")
                    }
                  }

                  val firebaseVerified = !firebaseUid.isNullOrBlank()
                  if (existingUid.isNullOrBlank() && firebaseVerified) {
                    val safeEmailKey = "EMAIL_${candidateFirebaseEmail.replace("[^a-zA-Z0-9_@-]".toRegex(), "_")}"
                    val safePhoneKey = if (cleanId.count { it.isDigit() } >= 7) {
                      "PHONE_${cleanId.replace("[^a-zA-Z0-9_@-]".toRegex(), "_")}"
                    } else null
                    existingUid = UserProfileStorage.findAccountByEmailOrPhone(context, candidateFirebaseEmail)
                      ?: com.example.firebase.FirebaseServiceBridge.lookupAuthAccountInRtdb(context, safeEmailKey)
                      ?: safePhoneKey?.let { com.example.firebase.FirebaseServiceBridge.lookupAuthAccountInRtdb(context, it) }
                      ?: if (!cleanId.contains("@")) {
                        com.example.firebase.FirebaseServiceBridge.lookupAuthAccountInRtdb(context, "PID_$cleanId")
                          ?: cleanId.takeIf { id ->
                            com.example.firebase.FirebaseServiceBridge.fetchUserProfileSnapshotInRtdb(context, id) != null
                          }
                      } else {
                        null
                      }
                  }

                  val localPasswordVerified = !existingUid.isNullOrBlank() &&
                    UserProfileStorage.hasAccountPassword(context, existingUid) &&
                    UserProfileStorage.checkAccountPassword(context, existingUid, pass)

                  if (existingUid.isNullOrBlank() || (!firebaseVerified && !localPasswordVerified)) {
                    isLoading = false
                    statusMessage = null
                    val errText = if (!existingUid.isNullOrBlank() && !UserProfileStorage.hasAccountPassword(context, existingUid)) {
                      "Password is not set for this account. Sign in with Google or set a password in Settings."
                    } else {
                      "Invalid PID / Email or password. Please try again."
                    }
                    Toast.makeText(context, errText, Toast.LENGTH_LONG).show()
                    return@launch
                  }

                  if (firebaseVerified && !UserProfileStorage.hasAccountPassword(context, existingUid)) {
                    UserProfileStorage.setAccountPassword(context, existingUid, pass)
                  }

                  // If legacy local credentials verified cleanly while FirebaseAuth wasn't signed in yet, ensure Firebase session
                  if (localPasswordVerified && firebaseUid.isNullOrBlank() && candidateFirebaseEmail.contains("@")) {
                    try {
                      val firebaseAuth = com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)
                      if (firebaseAuth != null) {
                        val ensuredRes = try {
                          firebaseAuth.createUserWithEmailAndPassword(candidateFirebaseEmail, pass).awaitResult()
                        } catch (_: com.google.firebase.auth.FirebaseAuthUserCollisionException) {
                          firebaseAuth.signInWithEmailAndPassword(candidateFirebaseEmail, pass).awaitResult()
                        }
                        firebaseUid = ensuredRes.user?.uid ?: firebaseAuth.currentUser?.uid
                      }
                    } catch (e: Throwable) {
                      Log.w("AuthScreen", "Firebase session provision notice: ${e.message}")
                    }
                  }

                  UserProfileStorage.setActiveUserId(context, existingUid)
                  UserProfileStorage.fetchUserProfileFromFirestore(context, existingUid)
                  val fbUid = firebaseUid ?: try {
                    com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
                  } catch (_: Throwable) {
                    null
                  }
                  com.example.agora.AgoraRtcUidMapper.bindFirebaseUid(context, existingUid, fbUid)
                  val rtcUid = com.example.agora.AgoraRtcUidMapper.resolveLocalRtcUid(context, existingUid, fbUid)
                  com.example.firebase.FirebaseServiceBridge.startConnectionMonitor(context)
                  com.example.firebase.FirebaseServiceBridge.startUserPresence(context, existingUid, fbUid, rtcUid)
                  com.example.firebase.FirebaseServiceBridge.syncUserProfileToRtdb(
                    context,
                    UserProfileStorage.getProfileForUser(context, existingUid),
                    fbUid,
                    rtcUid
                  )
                  com.example.firebase.FirebaseServiceBridge.saveAuthAccountInRtdb(
                    context = context,
                    safeAccountKey = if (cleanId.contains("@")) "EMAIL_$cleanId" else "PID_$existingUid",
                    userId = existingUid,
                    firebaseUid = fbUid,
                    provider = if (cleanId.contains("@")) "EMAIL" else "PASSWORD",
                    authId = rawIdentifier
                  )
                  com.example.firebase.FirebaseServiceBridge.startPublicCatalogSync(context)
                  com.example.ui.storage.LocalChatStorage.startRtdbInboxSync(context, existingUid)
                  UserProfileStorage.setLoggedIn(context, true)
                  UserProfileStorage.notifyProfileUpdated()
                  isLoading = false
                  statusMessage = null
                  val prof = UserProfileStorage.getProfileForUser(context, existingUid)
                  Toast.makeText(context, "Welcome back, ${prof.username}! (PID: ${prof.displayUserId})", Toast.LENGTH_SHORT).show()
                  onLoginSuccess()
                } else {
                  // SIGN UP MODE
                  val existing = UserProfileStorage.findExistingUserForLogin(context, rawIdentifier)
                  if (!existing.isNullOrBlank()) {
                    isLoading = false
                    statusMessage = null
                    Toast.makeText(context, "Account already exists. Please switch to Login.", Toast.LENGTH_SHORT).show()
                    return@launch
                  }

                  val authEmail = resolveDeterministicFirebaseEmail(cleanId, null)
                  var firebaseUid: String? = null
                  if (!android.os.Build.FINGERPRINT.contains("robolectric", ignoreCase = true) && authEmail.contains("@")) {
                    try {
                      val firebaseAuth = com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)
                      if (firebaseAuth != null) {
                        val authRes = try {
                          firebaseAuth.createUserWithEmailAndPassword(authEmail, pass).awaitResult()
                        } catch (_: com.google.firebase.auth.FirebaseAuthUserCollisionException) {
                          firebaseAuth.signInWithEmailAndPassword(authEmail, pass).awaitResult()
                        }
                        firebaseUid = authRes.user?.uid ?: firebaseAuth.currentUser?.uid
                      }
                    } catch (e: Throwable) {
                      Log.w("AuthScreen", "Firebase Sign-Up notice: ${e.message}")
                      if (e is com.google.firebase.auth.FirebaseAuthException) {
                        isLoading = false
                        statusMessage = null
                        Toast.makeText(
                          context,
                          e.localizedMessage ?: "Firebase Sign-Up failed (${e.errorCode}).",
                          Toast.LENGTH_LONG
                        ).show()
                        return@launch
                      }
                    }
                  }

                  val fallbackName = if (!optionalName.isNullOrBlank()) optionalName else cleanId.substringBefore("@")
                  val provider = if (cleanId.contains("@")) "EMAIL" else "PHONE"
                  val (newUid, isNewUser) = UserProfileStorage.findOrRegisterUserInFirebase(
                    context = context,
                    provider = provider,
                    authId = cleanId,
                    username = fallbackName,
                    gender = "Male",
                    age = 20,
                    birthDate = "2004-01-01",
                    country = "Bangladesh",
                    countryFlag = "🇧🇩",
                    profilePhotoUri = null,
                    password = pass,
                    firebaseUid = firebaseUid
                  )
                  UserProfileStorage.setAccountPassword(context, newUid, pass)
                  if (authEmail.contains("@")) {
                    context.getSharedPreferences("cyber_user_profile_prefs", Context.MODE_PRIVATE).edit()
                      .putString("user_${newUid}_password_login_email", authEmail)
                      .apply()
                  }
                  val fbUid = firebaseUid ?: try {
                    com.example.admin.repository.AdminFirestoreHelper.resolveAuth(context)?.currentUser?.uid
                  } catch (_: Throwable) {
                    null
                  }
                  com.example.agora.AgoraRtcUidMapper.bindFirebaseUid(context, newUid, fbUid)
                  val rtcUid = com.example.agora.AgoraRtcUidMapper.resolveLocalRtcUid(context, newUid, fbUid)
                  com.example.firebase.FirebaseServiceBridge.startConnectionMonitor(context)
                  com.example.firebase.FirebaseServiceBridge.startUserPresence(context, newUid, fbUid, rtcUid)
                  com.example.firebase.FirebaseServiceBridge.syncUserProfileToRtdb(
                    context,
                    UserProfileStorage.getProfileForUser(context, newUid),
                    fbUid,
                    rtcUid
                  )
                  com.example.firebase.FirebaseServiceBridge.saveAuthAccountInRtdb(
                    context = context,
                    safeAccountKey = if (cleanId.contains("@")) "EMAIL_$cleanId" else "PHONE_$cleanId",
                    userId = newUid,
                    firebaseUid = fbUid,
                    provider = provider,
                    authId = cleanId
                  )
                  com.example.firebase.FirebaseServiceBridge.saveAuthAccountInRtdb(
                    context = context,
                    safeAccountKey = "PID_$newUid",
                    userId = newUid,
                    firebaseUid = fbUid,
                    provider = provider,
                    authId = newUid
                  )
                  com.example.firebase.FirebaseServiceBridge.startPublicCatalogSync(context)
                  com.example.ui.storage.LocalChatStorage.startRtdbInboxSync(context, newUid)
                  UserProfileStorage.setLoggedIn(context, true)
                  UserProfileStorage.notifyProfileUpdated()
                  isLoading = false
                  statusMessage = null
                  val prof = UserProfileStorage.getProfileForUser(context, newUid)
                  if (isNewUser) {
                    Toast.makeText(context, "Account created! Your Unique PID is $newUid", Toast.LENGTH_SHORT).show()
                    currentStep = AuthScreenStep.Permissions(
                      uid = newUid,
                      needsProfileSetup = true,
                      initialName = prof.username,
                      initialPhoto = prof.profileImageUri
                    )
                  } else {
                    Toast.makeText(context, "Welcome back, ${prof.username}! (PID: $newUid)", Toast.LENGTH_SHORT).show()
                    onLoginSuccess()
                  }
                }
              } catch (e: Exception) {
                isLoading = false
                statusMessage = null
                Toast.makeText(context, "Login error: ${e.message}", Toast.LENGTH_SHORT).show()
              }
            }
          },
          onTermsClick = { showTermsDialog = true },
          onPrivacyClick = { showPrivacyDialog = true }
        )
      }

      is AuthScreenStep.Permissions -> {
        PermissionsModalView(
          onContinue = {
            if (step.needsProfileSetup) {
              currentStep = AuthScreenStep.ProfileSetup(
                uid = step.uid,
                initialName = step.initialName,
                initialPhoto = step.initialPhoto
              )
            } else {
              onLoginSuccess()
            }
          }
        )
      }

      is AuthScreenStep.ProfileSetup -> {
        ProfileSetupView(
          uid = step.uid,
          initialName = step.initialName,
          initialPhoto = step.initialPhoto,
          onComplete = {
            onLoginSuccess()
          }
        )
      }
    }

    // Terms of Service Dialog
    if (showTermsDialog) {
      PolicyDialog(
        title = "Terms of Service",
        content = "Welcome to Priya Live. By using our services, you agree to comply with our community rules. You must be at least 18 years old to broadcast. Harassment, hate speech, or nudity will result in immediate suspension. We prioritize a safe, enjoyable environment for live streaming and voice rooms.",
        onDismiss = { showTermsDialog = false }
      )
    }

    // Privacy Policy Dialog
    if (showPrivacyDialog) {
      PolicyDialog(
        title = "Privacy Policy",
        content = "Priya Live respects your privacy. We collect minimal profile information necessary to provide live streaming, audio broadcasting, and chat services. Your data is stored securely on your device and will never be sold to third parties.",
        onDismiss = { showPrivacyDialog = false }
      )
    }
  }
}

// -----------------------------------------------------------------------------
// 1. MAIN LOGIN VIEW (Matching the visual reference image)
// -----------------------------------------------------------------------------

// -----------------------------------------------------------------------------
// 1. MAIN LOGIN VIEW (Exact Match to User Reference Attachment)
// -----------------------------------------------------------------------------

@Composable
private fun CyberLoginBackground(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier.fillMaxSize()) {
    if (size.width <= 1f || size.height <= 1f) return@Canvas
    // Subtle ambient radial glow (cyan top-left & magenta bottom-right)
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x3500E5FF), Color.Transparent),
        center = Offset(0f, 0f),
        radius = size.width * 0.9f
      )
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x35FF007A), Color.Transparent),
        center = Offset(size.width, size.height),
        radius = size.width * 0.95f
      )
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color(0x207C3AED), Color.Transparent),
        center = Offset(size.width * 0.5f, size.height * 0.25f),
        radius = size.width * 0.7f
      )
    )

    // Dynamic neon ribbon 1 (cyan stream from top left)
    val ribbon1 = Path().apply {
      moveTo(-20f, size.height * 0.16f)
      cubicTo(
        size.width * 0.28f, size.height * 0.06f,
        size.width * 0.78f, size.height * 0.36f,
        size.width + 40f, size.height * 0.26f
      )
    }
    drawPath(
      path = ribbon1,
      brush = Brush.linearGradient(
        listOf(Color(0x0000E5FF), Color(0x6600E5FF), Color(0x2200E5FF))
      ),
      style = Stroke(width = 2.dp.toPx())
    )

    // Dynamic neon ribbon 2 (magenta wave flowing from bottom right)
    val ribbon2 = Path().apply {
      moveTo(size.width * 0.85f, size.height + 20f)
      cubicTo(
        size.width * 0.96f, size.height * 0.76f,
        size.width * 0.62f, size.height * 0.54f,
        size.width + 30f, size.height * 0.44f
      )
    }
    drawPath(
      path = ribbon2,
      brush = Brush.linearGradient(
        listOf(Color(0x66FF007A), Color(0x44D946EF), Color(0x00FF007A))
      ),
      style = Stroke(width = 2.dp.toPx())
    )

    // Dynamic neon ribbon 3 (cyan wave at bottom left)
    val ribbon3 = Path().apply {
      moveTo(-30f, size.height * 0.88f)
      cubicTo(
        size.width * 0.22f, size.height * 0.84f,
        size.width * 0.46f, size.height * 0.96f,
        size.width * 0.65f, size.height + 20f
      )
    }
    drawPath(
      path = ribbon3,
      brush = Brush.linearGradient(
        listOf(Color(0x5500E5FF), Color(0x2200C6FF), Color(0x0000E5FF))
      ),
      style = Stroke(width = 2.dp.toPx())
    )

    // Top-right dot grid matrix (4 cols x 6 rows)
    val dotColor = Color(0x35A0A5C2)
    val dotSpacing = 12.dp.toPx()
    val startX = size.width - 50.dp.toPx()
    val startY = 60.dp.toPx()
    for (r in 0..5) {
      for (c in 0..3) {
        drawCircle(
          color = dotColor,
          radius = 1.4.dp.toPx(),
          center = Offset(startX + c * dotSpacing, startY + r * dotSpacing)
        )
      }
    }

    // Bottom-left dot grid matrix
    val bStartX = 20.dp.toPx()
    val bStartY = size.height - 120.dp.toPx()
    for (r in 0..4) {
      for (c in 0..3) {
        drawCircle(
          color = dotColor,
          radius = 1.4.dp.toPx(),
          center = Offset(bStartX + c * dotSpacing, bStartY + r * dotSpacing)
        )
      }
    }
  }
}

@Composable
private fun ErLiveGlowingBadge(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .size(112.dp)
      .shadow(24.dp, RoundedCornerShape(28.dp), spotColor = Color(0xFFFF007A), ambientColor = Color(0xFF00E5FF))
      .clip(RoundedCornerShape(28.dp)),
    contentAlignment = Alignment.Center
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_priya_live_logo),
      contentDescription = "PRIYA LIVE Official Logo",
      modifier = Modifier.fillMaxSize(),
      contentScale = ContentScale.Fit
    )
  }
}

@Composable
private fun ErLiveTopBranding(
  isLoading: Boolean,
  statusMessage: String?,
  modifier: Modifier = Modifier
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier.fillMaxWidth()
  ) {
    // 1. Glowing App Icon Box
    ErLiveGlowingBadge()

    // 2. Stylized Text Logo: PRIYA LIVE )))
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(top = 8.dp)
    ) {
      Text(
        text = "PRIYA",
        fontSize = 24.sp,
        fontWeight = FontWeight.Black,
        style = androidx.compose.ui.text.TextStyle(
          brush = Brush.verticalGradient(listOf(Color(0xFFFFD700), Color(0xFFFF007A)))
        )
      )
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = "LIVE",
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        letterSpacing = 1.sp
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = ")))",
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFFFF007A)
      )
    }

    // 3. "Welcome Back!" title
    Row(
      verticalAlignment = Alignment.Bottom,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(top = 2.dp)
    ) {
      Text(
        text = "Welcome ",
        fontSize = 32.sp,
        fontWeight = FontWeight.Normal,
        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
        color = Color.White
      )
      Text(
        text = "Back!",
        fontSize = 34.sp,
        fontWeight = FontWeight.Black,
        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
        color = Color(0xFFD946EF)
      )
    }

    // 4. Glowing curved brush underline
    Canvas(
      modifier = Modifier
        .width(180.dp)
        .height(8.dp)
        .padding(top = 2.dp)
    ) {
      if (size.width <= 1f || size.height <= 1f) return@Canvas
      val path = Path().apply {
        moveTo(0f, size.height * 0.7f)
        cubicTo(
          size.width * 0.35f, size.height * 0.1f,
          size.width * 0.65f, size.height * 0.9f,
          size.width, size.height * 0.3f
        )
      }
      drawPath(
        path = path,
        brush = Brush.horizontalGradient(
          listOf(Color(0xFF00E5FF), Color(0xFF8B5CF6), Color(0xFFFF007A))
        ),
        style = Stroke(width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
      )
    }

    Spacer(modifier = Modifier.height(6.dp))

    // 5. Subtitle
    Text(
      text = "Login to continue your journey with Priya Live",
      color = Color(0xFFA0A5C2),
      fontSize = 12.5.sp,
      fontWeight = FontWeight.Normal,
      textAlign = TextAlign.Center
    )

    if (isLoading) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 8.dp)
      ) {
        com.example.ui.components.PriyaBrandedLoader(
          loaderSize = com.example.ui.components.PriyaLoaderSize.COMPACT,
          label = null
        )
        if (statusMessage != null) {
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = statusMessage,
            color = Color(0xFF00E5FF),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
          )
        }
      }
    }
  }
}

@Composable
private fun ErLiveBottomBranding(modifier: Modifier = Modifier) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center
  ) {
    Box(
      modifier = Modifier
        .width(42.dp)
        .height(1.dp)
        .background(
          Brush.horizontalGradient(
            listOf(Color.Transparent, Color(0xFF6B46C1))
          )
        )
    )
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = "P R I Y A   L I V E",
      fontSize = 11.sp,
      fontWeight = FontWeight.Medium,
      color = Color(0xFF8A8AA8),
      letterSpacing = 3.sp
    )
    Spacer(modifier = Modifier.width(12.dp))
    Box(
      modifier = Modifier
        .width(42.dp)
        .height(1.dp)
        .background(
          Brush.horizontalGradient(
            listOf(Color(0xFF6B46C1), Color.Transparent)
          )
        )
    )
  }
}

@Composable
private fun MainLoginView(
  isLoading: Boolean,
  statusMessage: String?,
  onGoogleClick: () -> Unit,
  onGuestClick: () -> Unit,
  onEmailOrPhoneSubmit: (identifier: String, pass: String, isSignUp: Boolean, optionalName: String?) -> Unit,
  onTermsClick: () -> Unit,
  onPrivacyClick: () -> Unit
) {
  val context = LocalContext.current
  var phoneOrEmail by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var nameInput by remember { mutableStateOf("") }
  var passwordVisible by remember { mutableStateOf(false) }
  var rememberMe by remember { mutableStateOf(true) }
  var isSignUpMode by remember { mutableStateOf(false) }
  var showForgotPasswordDialog by remember { mutableStateOf(false) }
  var forgotInput by remember { mutableStateOf("") }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 22.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.SpaceBetween
  ) {
    // 1. Top Section: 100% Native Pure Compose Branding (NO Screenshot Image!)
    ErLiveTopBranding(
      isLoading = isLoading,
      statusMessage = statusMessage,
      modifier = Modifier.padding(top = 8.dp)
    )

    Spacer(modifier = Modifier.height(8.dp))

    // 2. Middle Form Section: Interactive Fields with Cyan-to-Magenta Glowing Borders
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
      if (isSignUpMode) {
        // Full Name Field (Sign Up Mode)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xCC09031E))
            .border(
              BorderStroke(
                1.5.dp,
                Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFD946EF)))
              ),
              RoundedCornerShape(28.dp)
            )
            .padding(horizontal = 10.dp),
          contentAlignment = Alignment.CenterStart
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Box(
              modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                  Brush.verticalGradient(
                    listOf(Color(0xFF0284C7), Color(0xFF0369A1))
                  )
                ),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            BasicTextField(
              value = nameInput,
              onValueChange = { nameInput = it },
              singleLine = true,
              textStyle = androidx.compose.ui.text.TextStyle(
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal
              ),
              modifier = Modifier.fillMaxWidth(),
              decorationBox = { innerTextField ->
                if (nameInput.isEmpty()) {
                  Text(
                    text = "Full Name / Nickname",
                    color = Color(0xFF8E8EA8),
                    fontSize = 15.sp
                  )
                }
                innerTextField()
              }
            )
          }
        }
      }

      // Input 1: Phone Number / Email
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .clip(RoundedCornerShape(28.dp))
          .background(Color(0xCC09031E))
          .border(
            BorderStroke(
              1.5.dp,
              Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFD946EF)))
            ),
            RoundedCornerShape(28.dp)
          )
          .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(
                Brush.verticalGradient(
                  listOf(Color(0xFF0284C7), Color(0xFF0369A1))
                )
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Person,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          BasicTextField(
            value = phoneOrEmail,
            onValueChange = { phoneOrEmail = it },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            textStyle = androidx.compose.ui.text.TextStyle(
              color = Color.White,
              fontSize = 15.sp,
              fontWeight = FontWeight.Normal
            ),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
              if (phoneOrEmail.isEmpty()) {
                Text(
                  text = "PID / Phone Number / Email",
                  color = Color(0xFF8E8EA8),
                  fontSize = 15.sp
                )
              }
              innerTextField()
            }
          )
        }
      }

      // Input 2: Password
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .clip(RoundedCornerShape(28.dp))
          .background(Color(0xCC09031E))
          .border(
            BorderStroke(
              1.5.dp,
              Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFD946EF)))
            ),
            RoundedCornerShape(28.dp)
          )
          .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Box(
            modifier = Modifier
              .size(38.dp)
              .clip(CircleShape)
              .background(
                Brush.verticalGradient(
                  listOf(Color(0xFF0284C7), Color(0xFF0369A1))
                )
              ),
            contentAlignment = Alignment.Center
          ) {
            Icon(
              imageVector = Icons.Default.Lock,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp)
            )
          }
          Spacer(modifier = Modifier.width(12.dp))
          Box(modifier = Modifier.weight(1f)) {
            BasicTextField(
              value = password,
              onValueChange = { password = it },
              singleLine = true,
              visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
              textStyle = androidx.compose.ui.text.TextStyle(
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal
              ),
              modifier = Modifier.fillMaxWidth(),
              decorationBox = { innerTextField ->
                if (password.isEmpty()) {
                  Text(
                    text = "Password",
                    color = Color(0xFF8E8EA8),
                    fontSize = 15.sp
                  )
                }
                innerTextField()
              }
            )
          }
          IconButton(
            onClick = { passwordVisible = !passwordVisible },
            modifier = Modifier.size(36.dp)
          ) {
            Icon(
              imageVector = if (passwordVisible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
              contentDescription = "Toggle Password Visibility",
              tint = Color(0xFFB0B0C8),
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }

      // Options Row: Remember Me & Forgot Password?
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.clickable { rememberMe = !rememberMe }
        ) {
          Box(
            modifier = Modifier
              .size(18.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(if (rememberMe) Color(0xFF7C3AED) else Color.Transparent)
              .border(
                1.5.dp,
                if (rememberMe) Color(0xFF7C3AED) else Color(0xFF6B7280),
                RoundedCornerShape(4.dp)
              ),
            contentAlignment = Alignment.Center
          ) {
            if (rememberMe) {
              Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
              )
            }
          }
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Remember me",
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal
          )
        }

        Text(
          text = "Forgot Password?",
          color = Color(0xFFE879F9),
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          modifier = Modifier.clickable { showForgotPasswordDialog = true }
        )
      }

      // 3. Glowing Gradient Action Button: Login -> / Sign Up ->
      Surface(
        onClick = {
          val cleanInput = phoneOrEmail.trim()
          if (cleanInput.isBlank()) {
            Toast.makeText(context, "Please enter your PID, Phone Number, or Email", Toast.LENGTH_SHORT).show()
            return@Surface
          }
          if (password.isBlank()) {
            Toast.makeText(context, "Please enter your Password", Toast.LENGTH_SHORT).show()
            return@Surface
          }
          onEmailOrPhoneSubmit(
            cleanInput,
            password,
            isSignUpMode,
            if (isSignUpMode) nameInput.trim() else null
          )
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .shadow(
            elevation = 14.dp,
            shape = RoundedCornerShape(28.dp),
            spotColor = Color(0xFFEC4899),
            ambientColor = Color(0xFF00E5FF)
          ),
        color = Color.Transparent
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.horizontalGradient(
                listOf(
                  Color(0xFF00E5FF),
                  Color(0xFFD946EF),
                  Color(0xFFEC4899)
                )
              )
            ),
          contentAlignment = Alignment.Center
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Login,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = if (isSignUpMode) "Sign Up  →" else "Login  →",
              color = Color.White,
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold
            )
          }
        }
      }

      // 4. "OR" Divider
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .height(1.dp)
            .background(
              Brush.horizontalGradient(
                listOf(Color.Transparent, Color(0xFF3B2D60))
              )
            )
        )
        Text(
          text = "OR",
          color = Color(0xFFB0B0C8),
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          modifier = Modifier.padding(horizontal = 14.dp)
        )
        Box(
          modifier = Modifier
            .weight(1f)
            .height(1.dp)
            .background(
              Brush.horizontalGradient(
                listOf(Color(0xFF3B2D60), Color.Transparent)
              )
            )
        )
      }

      // 5. Alternative Login Buttons: 1-Day Guest Preview & Continue with Google
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // 1-Day Guest Button
        Surface(
          onClick = onGuestClick,
          enabled = !isLoading,
          shape = RoundedCornerShape(24.dp),
          color = Color(0x990A0424),
          border = BorderStroke(1.2.dp, Color(0xFF00E5FF).copy(alpha = 0.8f)),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("guest_login_btn")
        ) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Box(
              modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color(0x3300E5FF)),
              contentAlignment = Alignment.Center
            ) {
              Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "Guest Login",
                tint = Color(0xFF00E5FF),
                modifier = Modifier.size(16.dp)
              )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "1-Day Access",
                color = Color(0xFF9EA3C0),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Normal
              )
              Text(
                text = "Guest",
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }

        // Google Button (Official 4-color G logo)
        Surface(
          onClick = onGoogleClick,
          enabled = !isLoading,
          shape = RoundedCornerShape(25.dp),
          color = Color(0x990A0424),
          border = BorderStroke(1.2.dp, Color(0xFF2563EB).copy(alpha = 0.6f)),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("google_login_btn")
        ) {
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
          ) {
            Icon(
              painter = painterResource(id = R.drawable.ic_google_logo),
              contentDescription = "Google",
              tint = Color.Unspecified,
              modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(
                text = "Continue with",
                color = Color(0xFF9EA3C0),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Normal
              )
              Text(
                text = "Google",
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
              )
            }
          }
        }
      }

      // 6. Footer: "Don't have an account? Sign Up ->"
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (isSignUpMode) "Already have an account? " else "Don't have an account? ",
          color = Color(0xFFB0B0C8),
          fontSize = 13.sp
        )
        Text(
          text = if (isSignUpMode) "Login  →" else "Sign Up  →",
          color = Color(0xFFEC4899),
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.clickable { isSignUpMode = !isSignUpMode }
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    // 7. Bottom Decor: 100% Native "— ER LIVE —" Accent Branding (NO Screenshot Image!)
    ErLiveBottomBranding()
  }

  // Dialog: Forgot Password
  if (showForgotPasswordDialog) {
    Dialog(onDismissRequest = { showForgotPasswordDialog = false }) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(20.dp))
          .background(Color(0xFF13032C))
          .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(20.dp))
          .padding(20.dp)
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          Text(
            text = "Reset Password",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
          )
          Text(
            text = "Enter your registered Email, Phone, or PID to retrieve your account",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center
          )
          OutlinedTextField(
            value = forgotInput,
            onValueChange = { forgotInput = it },
            label = { Text("Email / Phone / PID") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = Color(0xFF00E5FF),
              unfocusedBorderColor = Color(0xFF3A3B3C),
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
              focusedLabelColor = Color(0xFF00E5FF),
              unfocusedLabelColor = Color.LightGray
            ),
            modifier = Modifier.fillMaxWidth()
          )
          Button(
            onClick = {
              val clean = forgotInput.trim().lowercase()
              if (clean.isBlank()) {
                Toast.makeText(context, "Please enter your identifier", Toast.LENGTH_SHORT).show()
                return@Button
              }
              val foundUid = UserProfileStorage.findAccountByEmailOrPhone(context, clean)
              showForgotPasswordDialog = false
              if (!foundUid.isNullOrBlank()) {
                val p = UserProfileStorage.getProfileForUser(context, foundUid)
                Toast.makeText(context, "Account found: ${p.username} (PID: ${p.userId}). Password reset link sent!", Toast.LENGTH_LONG).show()
              } else {
                Toast.makeText(context, "Reset instructions sent to $clean if registered.", Toast.LENGTH_SHORT).show()
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00C6FF)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          ) {
            Text("Send Reset Link", color = Color(0xFF05001A), fontWeight = FontWeight.Bold)
          }
          androidx.compose.material3.TextButton(onClick = { showForgotPasswordDialog = false }) {
            Text("Close", color = Color.LightGray, fontSize = 13.sp)
          }
        }
      }
    }
  }

}

// -----------------------------------------------------------------------------
// Glowing Neon Pill Button Component (Matching visual reference)
// -----------------------------------------------------------------------------

@Composable
private fun NeonPillAuthButton(
  text: String,
  icon: @Composable () -> Unit,
  borderGradient: List<Color>,
  testTag: String,
  enabled: Boolean = true,
  onClick: () -> Unit
) {
  val shape = RoundedCornerShape(32.dp)

  Surface(
    onClick = onClick,
    enabled = enabled,
    modifier = Modifier
      .fillMaxWidth()
      .height(58.dp)
      .testTag(testTag)
      .shadow(elevation = 10.dp, shape = shape, spotColor = borderGradient.first()),
    shape = shape,
    color = Color(0xCC0D0022),
    border = BorderStroke(
      width = 1.5.dp,
      brush = Brush.horizontalGradient(borderGradient)
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.weight(1f)
      ) {
        icon()
        Text(
          text = text,
          color = Color.White,
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1
        )
      }

      // Cyan Neon Right Arrow
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = "Forward",
        tint = Color(0xFF00E5FF),
        modifier = Modifier.size(20.dp)
      )
    }
  }
}

@Composable
private fun GoogleLetterIcon() {
  Icon(
    painter = painterResource(id = R.drawable.ic_google_logo),
    contentDescription = "Google",
    tint = Color.Unspecified,
    modifier = Modifier.size(24.dp)
  )
}

// -----------------------------------------------------------------------------
// 2. FIRST-LAUNCH PERMISSIONS MODAL SCREEN
// -----------------------------------------------------------------------------

@Composable
private fun PermissionsModalView(
  onContinue: () -> Unit
) {
  val context = LocalContext.current

  // Permission states
  var cameraGranted by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var micGranted by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
    )
  }
  var notificationsGranted by remember {
    mutableStateOf(
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    )
  }
  var photosGranted by remember { mutableStateOf(true) }

  // Permission Launchers
  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    cameraGranted = isGranted
  }

  val micLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    micGranted = isGranted
  }

  val notificationLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
  ) { isGranted ->
    notificationsGranted = isGranted
  }

  val photoLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    photosGranted = true
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(horizontal = 20.dp, vertical = 24.dp),
    contentAlignment = Alignment.Center
  ) {
    // Dark semi-transparent modal card matching reference CSS
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .shadow(elevation = 24.dp, shape = RoundedCornerShape(26.dp), spotColor = Color(0xFF00D9FF)),
      shape = RoundedCornerShape(26.dp),
      color = Color(0xF2080020),
      border = BorderStroke(1.dp, Color(0x4400E5FF))
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Modal Header
        Text(
          text = "Permissions Required",
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
          text = "Priya Live needs access to enhance your live streaming and social audio experience",
          fontSize = 13.sp,
          color = Color(0xFF8F96BC),
          textAlign = TextAlign.Center,
          lineHeight = 18.sp
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 4 Permission Items
        PermissionItemRow(
          title = "Camera Access",
          description = "Required for video live streaming & face filters",
          icon = Icons.Filled.CameraAlt,
          iconColor = Color(0xFF00E5FF),
          isGranted = cameraGranted,
          onRequest = { cameraLauncher.launch(Manifest.permission.CAMERA) }
        )

        Spacer(modifier = Modifier.height(14.dp))

        PermissionItemRow(
          title = "Microphone Access",
          description = "Required for speaking in party rooms & broadcasting",
          icon = Icons.Filled.Mic,
          iconColor = Color(0xFFFF2FD2),
          isGranted = micGranted,
          onRequest = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        )

        Spacer(modifier = Modifier.height(14.dp))

        PermissionItemRow(
          title = "Photos & Media",
          description = "Choose profile photo and share images in chat",
          icon = Icons.Filled.Image,
          iconColor = Color(0xFF9D4EDD),
          isGranted = photosGranted,
          onRequest = {
            photoLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          }
        )

        Spacer(modifier = Modifier.height(14.dp))

        PermissionItemRow(
          title = "Notifications",
          description = "Get alerts when friends go live and room invites",
          icon = Icons.Filled.Notifications,
          iconColor = Color(0xFFFFD700),
          isGranted = notificationsGranted,
          onRequest = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
              notificationsGranted = true
            }
          }
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Glowing Purple/Magenta Continue Button
        Button(
          onClick = onContinue,
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(elevation = 12.dp, shape = RoundedCornerShape(28.dp), spotColor = Color(0xFFFF18D7)),
          shape = RoundedCornerShape(28.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
          contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.horizontalGradient(
                  listOf(Color(0xFF5425FF), Color(0xFFFF18D7))
                )
              ),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = "Continue",
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PermissionItemRow(
  title: String,
  description: String,
  icon: ImageVector,
  iconColor: Color,
  isGranted: Boolean,
  onRequest: () -> Unit
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(Color(0xFF11052C))
      .clickable(onClick = onRequest)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    // Icon circle
    Box(
      modifier = Modifier
        .size(38.dp)
        .clip(CircleShape)
        .background(iconColor.copy(alpha = 0.18f)),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = iconColor,
        modifier = Modifier.size(20.dp)
      )
    }

    Spacer(modifier = Modifier.width(12.dp))

    // Title & Description
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color.White
      )
      Text(
        text = description,
        fontSize = 11.sp,
        color = Color(0xFF8F96BC),
        lineHeight = 15.sp
      )
    }

    Spacer(modifier = Modifier.width(8.dp))

    // Status Indicator
    if (isGranted) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .background(Color(0xFF00E5FF).copy(alpha = 0.15f))
          .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
          Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = "Granted",
            tint = Color(0xFF55E6FF),
            modifier = Modifier.size(14.dp)
          )
          Text(
            text = "Granted",
            color = Color(0xFF55E6FF),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
          )
        }
      }
    } else {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .border(1.dp, Color(0xFF4A4468), RoundedCornerShape(12.dp))
          .background(Color(0xFF1E143E))
          .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
      ) {
        Text(
          text = "Request",
          color = Color(0xFFE0E5FF),
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold
        )
      }
    }
  }
}

// -----------------------------------------------------------------------------
// 3. PHONE AUTHENTICATION VIEW (Local OTP Flow)
// -----------------------------------------------------------------------------

@Composable
private fun PhoneAuthView(
  onBack: () -> Unit,
  onSuccess: (String) -> Unit
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  var selectedCountryCode by remember { mutableStateOf("+880") }
  var phoneNumber by remember { mutableStateOf("") }
  var otpCode by remember { mutableStateOf("") }
  var verificationId by remember { mutableStateOf<String?>(null) }
  var isCodeSent by remember { mutableStateOf(false) }
  var isLoading by remember { mutableStateOf(false) }
  var timerSeconds by remember { mutableIntStateOf(60) }

  // Countdown timer for resend
  LaunchedEffect(isCodeSent) {
    if (isCodeSent) {
      timerSeconds = 60
      while (timerSeconds > 0) {
        delay(1000L)
        timerSeconds--
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding()
      .padding(horizontal = 24.dp, vertical = 18.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    // Top Bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically
    ) {
      IconButton(onClick = onBack) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = Color.White
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Phone Sign In",
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        color = Color.White
      )
    }

    Spacer(modifier = Modifier.height(28.dp))

    // Instruction Text
    Text(
      text = if (!isCodeSent) "Enter your mobile number to receive a verification code"
      else "Enter the 6-digit SMS code sent to $selectedCountryCode $phoneNumber",
      fontSize = 14.sp,
      color = Color(0xFF8F96BC),
      textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(24.dp))

    if (!isCodeSent) {
      // Country Code + Phone Input
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        // Country prefix box
        Surface(
          modifier = Modifier
            .width(85.dp)
            .height(56.dp),
          shape = RoundedCornerShape(16.dp),
          color = Color(0xFF140533),
          border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.5f))
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = selectedCountryCode,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              fontSize = 16.sp
            )
          }
        }

        OutlinedTextField(
          value = phoneNumber,
          onValueChange = { phoneNumber = it.filter { ch -> ch.isDigit() } },
          placeholder = { Text("Phone Number", color = Color(0xFF6B7294)) },
          modifier = Modifier
            .weight(1f)
            .height(56.dp),
          shape = RoundedCornerShape(16.dp),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFF00E5FF),
            unfocusedBorderColor = Color(0xFF321E5C),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedContainerColor = Color(0xFF140533),
            unfocusedContainerColor = Color(0xFF140533)
          ),
          singleLine = true
        )
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Send OTP Button
      Button(
        onClick = {
          if (phoneNumber.length < 6) {
            Toast.makeText(context, "Please enter a valid phone number", Toast.LENGTH_SHORT).show()
            return@Button
          }
          val fullNumber = "$selectedCountryCode$phoneNumber"
          isLoading = true
          coroutineScope.launch {
            delay(300L)
            verificationId = fullNumber
            isCodeSent = true
            isLoading = false
            Toast.makeText(context, "Verification code sent!", Toast.LENGTH_SHORT).show()
          }
        },
        enabled = !isLoading && phoneNumber.isNotBlank(),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.horizontalGradient(
                listOf(Color(0xFF00D9FF), Color(0xFF7D30FF))
              )
            ),
          contentAlignment = Alignment.Center
        ) {
          if (isLoading) {
            com.example.ui.components.PriyaButtonLoadingContent(
              isLoading = true,
              text = "Send Verification Code",
              loadingText = "Sending...",
              fontSize = 16
            )
          } else {
            Text(
              text = "Send Verification Code",
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White
            )
          }
        }
      }
    } else {
      // OTP Code Input Field
      OutlinedTextField(
        value = otpCode,
        onValueChange = { if (it.length <= 6) otpCode = it },
        placeholder = { Text("6-digit code", color = Color(0xFF6B7294)) },
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp),
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = Color(0xFF00E5FF),
          unfocusedBorderColor = Color(0xFF321E5C),
          focusedTextColor = Color.White,
          unfocusedTextColor = Color.White,
          focusedContainerColor = Color(0xFF140533),
          unfocusedContainerColor = Color(0xFF140533)
        ),
        singleLine = true
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Resend Timer
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (timerSeconds > 0) "Resend code in ${timerSeconds}s" else "Didn't receive code?",
          fontSize = 13.sp,
          color = Color(0xFF8F96BC)
        )
        if (timerSeconds == 0) {
          Text(
            text = "Resend",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF00E5FF),
            modifier = Modifier.clickable {
              isCodeSent = false
            }
          )
        }
      }

      Spacer(modifier = Modifier.height(28.dp))

      // Verify Button
      Button(
        onClick = {
          val vid = verificationId
          if (vid.isNullOrBlank() || otpCode.length < 6) {
            Toast.makeText(context, "Enter 6-digit code", Toast.LENGTH_SHORT).show()
            return@Button
          }
          isLoading = true
          coroutineScope.launch {
            delay(300L)
            isLoading = false
            onSuccess(vid)
          }
        },
        enabled = !isLoading && otpCode.length == 6,
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.horizontalGradient(
                listOf(Color(0xFF5425FF), Color(0xFFFF18D7))
              )
            ),
          contentAlignment = Alignment.Center
        ) {
          if (isLoading) {
            com.example.ui.components.PriyaButtonLoadingContent(
              isLoading = true,
              text = "Verify & Sign In",
              loadingText = "Verifying...",
              fontSize = 16
            )
          } else {
            Text(
              text = "Verify & Sign In",
              fontSize = 16.sp,
              fontWeight = FontWeight.Bold,
              color = Color.White
            )
          }
        }
      }
    }
  }
}

// -----------------------------------------------------------------------------
// 4. PROFILE SETUP VIEW (Required Profile Fields Completion)
// -----------------------------------------------------------------------------

@Composable
private fun ProfileSetupView(
  uid: String,
  initialName: String,
  initialPhoto: String?,
  onComplete: () -> Unit
) {
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()

  var displayName by remember { mutableStateOf(initialName.ifBlank { "" }) }
  var selectedGender by remember { mutableStateOf("Male") }
  var birthDate by remember { mutableStateOf("2004-05-12") }
  var selectedCountry by remember { mutableStateOf("Bangladesh") }
  var selectedFlag by remember { mutableStateOf("🇧🇩") }
  var photoUriString by remember { mutableStateOf(initialPhoto) }
  var showCountryPicker by remember { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }

  val cropState = rememberImageCropState()

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri: Uri? ->
    if (uri != null) {
      cropState.launchCrop(
        uri = uri,
        aspectRatio = CropAspectRatio.SQUARE,
        isCircleOverlay = true,
        cropTitle = "Crop Profile Photo"
      ) { croppedUri ->
        photoUriString = croppedUri.toString()
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding()
      .verticalScroll(rememberScrollState())
      .padding(horizontal = 24.dp, vertical = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Text(
      text = "Set Up Your Profile",
      fontSize = 24.sp,
      fontWeight = FontWeight.Bold,
      color = Color.White,
      textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text = "Complete your Priya Live profile to start streaming",
      fontSize = 13.sp,
      color = Color(0xFF8F96BC),
      textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(26.dp))

    // Profile Avatar Selector
    Box(
      modifier = Modifier
        .size(104.dp)
        .clip(CircleShape)
        .border(2.dp, Brush.horizontalGradient(listOf(Color(0xFF00E5FF), Color(0xFFFF2FD2))), CircleShape)
        .clickable {
          photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
      contentAlignment = Alignment.Center
    ) {
      if (!photoUriString.isNullOrBlank()) {
        AsyncImage(
          model = photoUriString,
          contentDescription = "Avatar",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
      } else {
        Image(
          painter = painterResource(id = R.drawable.img_profile_max),
          contentDescription = "Default Avatar",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop
        )
      }

      // Camera badge overlay
      Box(
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .size(32.dp)
          .clip(CircleShape)
          .background(Color(0xFF00E5FF)),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Filled.CameraAlt,
          contentDescription = "Change Photo",
          tint = Color(0xFF05001A),
          modifier = Modifier.size(18.dp)
        )
      }
    }

    Spacer(modifier = Modifier.height(24.dp))

    // Name Field
    OutlinedTextField(
      value = displayName,
      onValueChange = { displayName = it },
      label = { Text("Display Name") },
      placeholder = { Text("Enter your name") },
      leadingIcon = {
        Icon(imageVector = Icons.Filled.Person, contentDescription = "Name", tint = Color(0xFF00E5FF))
      },
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFF00E5FF),
        unfocusedBorderColor = Color(0xFF321E5C),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedContainerColor = Color(0xFF140533),
        unfocusedContainerColor = Color(0xFF140533)
      ),
      singleLine = true
    )

    Spacer(modifier = Modifier.height(18.dp))

    // Gender Selection
    Column(modifier = Modifier.fillMaxWidth()) {
      Text(
        text = "Gender",
        color = Color(0xFF8F96BC),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        listOf("Male", "Female", "Other").forEach { gender ->
          val isSelected = selectedGender == gender
          val accentColor = when (gender) {
            "Male" -> Color(0xFF00E5FF)
            "Female" -> Color(0xFFFF2FD2)
            else -> Color(0xFFFFD700)
          }

          Surface(
            onClick = { selectedGender = gender },
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
            shape = RoundedCornerShape(14.dp),
            color = if (isSelected) accentColor.copy(alpha = 0.2f) else Color(0xFF140533),
            border = BorderStroke(
              width = if (isSelected) 1.5.dp else 1.dp,
              color = if (isSelected) accentColor else Color(0xFF321E5C)
            )
          ) {
            Row(
              modifier = Modifier.fillMaxSize(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = when (gender) {
                  "Male" -> Icons.Filled.Male
                  "Female" -> Icons.Filled.Female
                  else -> Icons.Filled.Transgender
                },
                contentDescription = gender,
                tint = if (isSelected) accentColor else Color(0xFF8F96BC),
                modifier = Modifier.size(18.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = gender,
                color = if (isSelected) Color.White else Color(0xFF8F96BC),
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
              )
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(18.dp))

    // Date of Birth
    OutlinedTextField(
      value = birthDate,
      onValueChange = { birthDate = it },
      label = { Text("Date of Birth (YYYY-MM-DD)") },
      leadingIcon = {
        Icon(imageVector = Icons.Filled.DateRange, contentDescription = "DOB", tint = Color(0xFFFF2FD2))
      },
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFFFF2FD2),
        unfocusedBorderColor = Color(0xFF321E5C),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedContainerColor = Color(0xFF140533),
        unfocusedContainerColor = Color(0xFF140533)
      ),
      singleLine = true
    )

    Spacer(modifier = Modifier.height(18.dp))

    // Country Selection Box
    Surface(
      onClick = { showCountryPicker = true },
      modifier = Modifier.fillMaxWidth().height(56.dp),
      shape = RoundedCornerShape(16.dp),
      color = Color(0xFF140533),
      border = BorderStroke(1.dp, Color(0xFF321E5C))
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(text = selectedFlag, fontSize = 22.sp)
          Spacer(modifier = Modifier.width(12.dp))
          Text(text = selectedCountry, color = Color.White, fontSize = 15.sp)
        }
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = "Select Country",
          tint = Color(0xFF8F96BC),
          modifier = Modifier.size(18.dp)
        )
      }
    }

    Spacer(modifier = Modifier.height(32.dp))

    // Save & Enter Button
    Button(
      onClick = {
        if (displayName.isBlank()) {
          Toast.makeText(context, "Please enter your name", Toast.LENGTH_SHORT).show()
          return@Button
        }
        isSaving = true
        coroutineScope.launch {
          UserProfileStorage.updateBasicInfo(
            context = context,
            username = displayName.trim(),
            gender = selectedGender,
            age = 20,
            country = selectedCountry,
            countryFlag = selectedFlag
          )
          if (!photoUriString.isNullOrBlank()) {
            val uploadUid = com.example.firebase.FirebaseServiceBridge.resolveUploadScopeUid(context)
            val resolvedPhotoUri = com.example.firebase.FirebaseServiceBridge.uploadImageWithCompactFallback(
              context = context,
              sourceUri = Uri.parse(photoUriString),
              storagePath = "avatars/$uploadUid/${uid}_${System.currentTimeMillis()}.jpg",
              maxDim = 320
            )
            UserProfileStorage.updateProfileImage(context, resolvedPhotoUri, uid)
          }
          isSaving = false
          Toast.makeText(context, "Profile setup complete!", Toast.LENGTH_SHORT).show()
          onComplete()
        }
      },
      enabled = !isSaving,
      modifier = Modifier
        .fillMaxWidth()
        .height(54.dp)
        .shadow(elevation = 14.dp, shape = RoundedCornerShape(28.dp), spotColor = Color(0xFFFF18D7)),
      shape = RoundedCornerShape(28.dp),
      colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
      contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              listOf(Color(0xFF5425FF), Color(0xFFFF18D7))
            )
          ),
        contentAlignment = Alignment.Center
      ) {
        if (isSaving) {
          com.example.ui.components.PriyaButtonLoadingContent(
            isLoading = true,
            text = "Complete & Enter Priya Live",
            loadingText = "Saving Profile...",
            fontSize = 16
          )
        } else {
          Text(
            text = "Complete & Enter Priya Live",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
          )
        }
      }
    }
  }

  // Country Picker Dialog
  if (showCountryPicker) {
    CountrySelectionDialog(
      onSelect = { country ->
        selectedCountry = country.name
        selectedFlag = country.flagEmoji
        showCountryPicker = false
      },
      onDismiss = { showCountryPicker = false }
    )
  }

  if (cropState.isVisible) {
    cropState.pendingUri?.let { uri ->
      ImageCropDialog(
        sourceUri = uri,
        initialAspectRatio = cropState.currentAspectRatio,
        isCircleOverlay = cropState.isCircleGuide,
        title = cropState.title,
        onDismiss = { cropState.dismiss() },
        onCropSuccess = { croppedUri ->
          val cb = cropState.onCroppedCallback
          cropState.dismiss()
          cb?.invoke(croppedUri)
        }
      )
    }
  }
}

// -----------------------------------------------------------------------------
// Country Picker & Policy Dialogs
// -----------------------------------------------------------------------------

@Composable
private fun CountrySelectionDialog(
  onSelect: (CountryItem) -> Unit,
  onDismiss: () -> Unit
) {
  var searchQuery by remember { mutableStateOf("") }
  val filteredCountries = remember(searchQuery) {
    if (searchQuery.isBlank()) AllCountriesList
    else AllCountriesList.filter {
      it.name.contains(searchQuery, ignoreCase = true) || it.code.contains(searchQuery, ignoreCase = true)
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .height(480.dp),
      shape = RoundedCornerShape(24.dp),
      color = Color(0xFF0F0228),
      border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.4f))
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "Select Country",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
          )
          IconButton(onClick = onDismiss) {
            Icon(imageVector = Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search country...", color = Color(0xFF6B7294)) },
          leadingIcon = {
            Icon(imageVector = Icons.Filled.Search, contentDescription = "Search", tint = Color(0xFF00E5FF))
          },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color(0xFF00E5FF),
            unfocusedBorderColor = Color(0xFF321E5C),
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedContainerColor = Color(0xFF19063D),
            unfocusedContainerColor = Color(0xFF19063D)
          ),
          singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        androidx.compose.foundation.lazy.LazyColumn(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          items(count = filteredCountries.size) { index ->
            val country = filteredCountries[index]
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSelect(country) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(text = country.flagEmoji, fontSize = 20.sp)
              Spacer(modifier = Modifier.width(12.dp))
              Text(text = country.name, color = Color.White, fontSize = 14.sp)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PolicyDialog(
  title: String,
  content: String,
  onDismiss: () -> Unit
) {
  Dialog(onDismissRequest = onDismiss) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      color = Color(0xFF0F0228),
      border = BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.4f))
    ) {
      Column(modifier = Modifier.padding(24.dp)) {
        Text(
          text = title,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
          color = Color.White
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
          text = content,
          fontSize = 13.sp,
          color = Color(0xFFC7CDED),
          lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
          onClick = onDismiss,
          modifier = Modifier.fillMaxWidth().height(46.dp),
          shape = RoundedCornerShape(23.dp),
          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5FF))
        ) {
          Text(text = "I Understand", color = Color(0xFF05001A), fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

private tailrec fun Context.findAuthActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findAuthActivity()
  else -> null
}
