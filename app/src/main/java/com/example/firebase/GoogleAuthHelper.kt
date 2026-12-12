package com.example.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.ui.i18n.t
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqIcon
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqTextPrimary
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

fun isFirebaseConfigured(context: Context): Boolean = FirebaseInitializer.isInitialized(context)

tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

private fun resolveDefaultWebClientId(context: Context): String? {
  val direct = runCatching { context.getString(R.string.default_web_client_id).trim() }.getOrNull()
  if (!direct.isNullOrEmpty()) return direct
  val appCtx = context.applicationContext
  if (appCtx != null && appCtx !== context) {
    val appDirect = runCatching { appCtx.getString(R.string.default_web_client_id).trim() }.getOrNull()
    if (!appDirect.isNullOrEmpty()) return appDirect
  }
  Log.e("Auth", "Google Sign-In configuration missing: R.string.default_web_client_id is empty or missing")
  return null
}

fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: (FirebaseUser?) -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  val initResult = FirebaseInitializer.ensureInitialized(context)
  if (!initResult.isSuccess) {
    Log.w("Auth", "Skipping silent auto sign-in: ${initResult.diagnosticMessage}")
    onUnauthenticated()
    return
  }
  val auth = runCatching { FirebaseInitializer.getAuth(context) }.getOrNull()
  if (auth == null) {
    Log.w("Auth", "Skipping silent auto sign-in: FirebaseAuth unavailable")
    onUnauthenticated()
    return
  }
  val existingUser = runCatching { auth.currentUser }.getOrNull()
  if (existingUser != null) {
    onAuthSuccess(existingUser)
    return
  }
  val clientId = resolveDefaultWebClientId(context)
  if (clientId == null) {
    onUnauthenticated()
    return
  }
  val googleIdOption =
    GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(clientId)
      .setAutoSelectEnabled(true)
      .build()
  val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(context, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        val authResult =
          auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        val signedInUser = authResult.user ?: auth.currentUser
        if (signedInUser != null) {
          onAuthSuccess(signedInUser)
        } else {
          onUnauthenticated()
        }
      } else {
        onUnauthenticated()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager,
  onAuthSuccess: (FirebaseUser?) -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
) {
  val initResult = FirebaseInitializer.ensureInitialized(context)
  if (initResult is FirebaseInitializer.InitResult.Failed) {
    Log.e("Auth", "Google Sign-In blocked by Firebase initialization failure: ${initResult.reason}", initResult.error)
    onAuthError("Firebase initialization failed: ${initResult.reason}")
    return
  }
  val auth =
    runCatching { FirebaseInitializer.getAuth(context) }
      .onFailure { err ->
        Log.e("Auth", "Failed to obtain FirebaseAuth instance", err)
      }
      .getOrNull()
  if (auth == null) {
    onAuthError("FirebaseAuth is unavailable after initialization.")
    return
  }
  val activityContext = context.findActivity()
  if (activityContext == null) {
    onAuthError("Activity context is required for Google Sign-In.")
    return
  }
  val clientId = resolveDefaultWebClientId(context)
  if (clientId == null) {
    onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
    return
  }
  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
  scope.launch {
    try {
      val credential =
        try {
          credentialManager.getCredential(activityContext, request).credential
        } catch (noCred: NoCredentialException) {
          Log.w(
            "Auth",
            "GetSignInWithGoogleOption returned NoCredentialException; retrying single-option GoogleIdOption fallback: ${noCred.message}",
          )
          val fallbackOption =
            GetGoogleIdOption.Builder()
              .setFilterByAuthorizedAccounts(false)
              .setServerClientId(clientId)
              .setAutoSelectEnabled(false)
              .build()
          val fallbackRequest =
            GetCredentialRequest.Builder().addCredentialOption(fallbackOption).build()
          credentialManager.getCredential(activityContext, fallbackRequest).credential
        }

      if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
        val token = googleCred.idToken
        if (token.isBlank()) {
          Log.e("Auth", "Google Sign-In returned blank ID token for ${googleCred.id}")
          onAuthError("Google Sign-In did not return an ID token. Check Web Client ID & SHA-1 configuration in Firebase Console.")
          return@launch
        }
        val authResult =
          auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        val signedInUser = authResult.user ?: auth.currentUser
        if (signedInUser == null) {
          Log.e("Auth", "FirebaseAuth signInWithCredential resolved with null FirebaseUser")
          onAuthError("Google Sign-In could not create a Firebase session. Please try again.")
          return@launch
        }
        Log.i("Auth", "Google Sign-In succeeded for uid=${signedInUser.uid}")
        onAuthSuccess(signedInUser)
      } else {
        Log.e("Auth", "Unexpected credential type returned by Google Sign-In: ${credential.type}")
        onAuthError("Unexpected credential type returned by Google Sign-In (${credential.type}).")
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      val msg = e.message.orEmpty()
      Log.w("Auth", "Google Sign-In cancellation exception: $msg", e)
      if (isPlayServicesConfigFailureMessage(msg)) {
        onAuthError(
          "Google Sign-In failed configuration check ($msg). Ensure this build's SHA-1 & SHA-256 fingerprints are registered in Firebase Console."
        )
      } else {
        onAuthCancelled()
      }
    } catch (e: NoCredentialException) {
      Log.w("Auth", "No Google credentials available or SHA/WebClient configuration mismatch: ${e.message}", e)
      onAuthError(
        "No Google account available or Google Sign-In SHA-1/Web Client ID is not configured for this APK build."
      )
    } catch (e: GetCredentialException) {
      Log.e("Auth", "Credential Manager Google Sign-In error (${e.type}): ${e.message}", e)
      onAuthError(mapCredentialExceptionMessage(e))
    } catch (e: FirebaseNetworkException) {
      Log.e("Auth", "FirebaseAuth Google Sign-In network error: ${e.message}", e)
      onAuthError("Internet connection required to complete Google Sign-In.")
    } catch (e: FirebaseAuthException) {
      Log.e("Auth", "FirebaseAuth signInWithCredential failed (${e.errorCode}): ${e.message}", e)
      onAuthError(mapFirebaseGoogleAuthException(e))
    } catch (e: Exception) {
      Log.e("Auth", "Google Sign-In failed", e)
      onAuthError(e.localizedMessage ?: "Google Sign-In failed")
    }
  }
}

internal fun isPlayServicesConfigFailureMessage(rawMessage: String): Boolean {
  val lower = rawMessage.lowercase()
  return lower.contains("developer console") ||
    lower.contains("not whitelisted") ||
    lower.contains("28444") ||
    lower.contains("12500") ||
    lower.contains("10:") ||
    lower.contains("developer_error")
}

internal fun mapCredentialExceptionMessage(e: GetCredentialException): String {
  val raw = e.message.orEmpty()
  if (isPlayServicesConfigFailureMessage(raw)) {
    return "Google Sign-In configuration error ($raw). Register this APK's SHA-1 & SHA-256 in Firebase Console."
  }
  return e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Google Sign-In failed (${e.type})."
}

internal fun mapFirebaseGoogleAuthException(e: FirebaseAuthException): String {
  return when (e.errorCode) {
    "ERROR_OPERATION_NOT_ALLOWED" ->
      "Google Sign-In provider is disabled in Firebase Console Authentication settings."
    "ERROR_INVALID_CREDENTIAL",
    "ERROR_INVALID_IDP_RESPONSE" ->
      "Google ID token was rejected by Firebase. Verify Web Client ID (default_web_client_id) and SHA-1/SHA-256 in Firebase Console."
    "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
      "An account already exists with the same email under a different sign-in method."
    "ERROR_USER_DISABLED" ->
      "This account has been disabled in Firebase."
    "ERROR_NETWORK_REQUEST_FAILED" ->
      "Internet connection required to complete Google Sign-In."
    else ->
      e.localizedMessage?.takeIf { it.isNotBlank() }
        ?: "Firebase authentication failed (${e.errorCode})."
  }
}

fun signOutFromFirebase(
  context: Context,
  credentialManager: CredentialManager,
  scope: CoroutineScope,
  onBeforeSignOut: suspend () -> Unit = {},
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        onBeforeSignOut()
        credentialManager.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w("Auth", "Failed to clear credential state: ${e.message}")
      } finally {
        if (isFirebaseConfigured(context)) {
          runCatching { FirebaseInitializer.getAuth(context).signOut() }
        }
        onSignOutComplete()
      }
    }
  }
}

@Composable
fun GoogleSignInButton(
  onAuthSuccess: (FirebaseUser?) -> Unit,
  onAuthError: (String) -> Unit,
  modifier: Modifier = Modifier,
  scope: CoroutineScope? = null,
  onBeforeLaunch: () -> Unit = {},
) {
  val context = LocalContext.current
  val localScope = rememberCoroutineScope()
  val effectiveScope = scope ?: localScope
  val credentialManagerLazy = remember(context) { lazy { CredentialManager.create(context) } }
  var isLoading by remember { mutableStateOf(false) }

  OutlinedButton(
    onClick = {
      isLoading = true
      onBeforeLaunch()
      onGoogleSignInClicked(
        context = context,
        credentialManager = credentialManagerLazy.value,
        onAuthSuccess = { user ->
          isLoading = false
          onAuthSuccess(user)
        },
        onAuthError = { msg ->
          isLoading = false
          onAuthError(msg)
        },
        scope = effectiveScope,
        onAuthCancelled = { isLoading = false },
      )
    },
    enabled = !isLoading,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.2.dp, TurqBorder),
    colors =
      ButtonDefaults.outlinedButtonColors(
        containerColor = TurqCardWhite,
        contentColor = TurqTextPrimary,
      ),
    modifier = modifier.fillMaxWidth().height(50.dp).testTag("login_google_signin_button"),
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          color = TurqPrimary,
          strokeWidth = 2.dp,
        )
        Text(
          text = t("Signing in with Google...", "Google से साइन इन हो रहा है..."),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        )
      } else {
        Icon(
          imageVector = Icons.Default.AccountCircle,
          contentDescription = t("Google Sign-In", "Google साइन-इन"),
          tint = TurqIcon,
          modifier = Modifier.size(22.dp),
        )
        Text(
          text = t("Sign in with Google", "Google से साइन इन करें"),
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = TurqTextPrimary,
        )
      }
    }
  }
}
