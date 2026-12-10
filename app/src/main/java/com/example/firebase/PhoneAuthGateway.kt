package com.example.firebase

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.data.AuthCrypto
import com.example.data.OtpPurpose
import com.google.firebase.FirebaseApiNotAvailableException
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class PhoneAutoVerificationEvent(
  val mobile: String,
  val purpose: OtpPurpose,
  val message: String,
  val smsCode: String? = null,
  val timestampEpochMs: Long = System.currentTimeMillis(),
)

sealed interface PhoneOtpSendOutcome {
  data class CodeSent(
    val mobile: String,
    val purpose: OtpPurpose,
    val verificationId: String,
    val expiresInSeconds: Long,
    val resendCooldownSeconds: Long,
    val message: String,
  ) : PhoneOtpSendOutcome

  data class AutoVerified(
    val mobile: String,
    val purpose: OtpPurpose,
    val smsCode: String?,
    val message: String,
  ) : PhoneOtpSendOutcome

  data class RateLimited(val message: String) : PhoneOtpSendOutcome

  data class Error(val message: String, val errorCode: String? = null) : PhoneOtpSendOutcome
}

sealed interface PhoneOtpVerifyOutcome {
  data class SignedIn(
    val user: FirebaseUser,
    val verifiedPhoneNumber: String,
    val message: String,
  ) : PhoneOtpVerifyOutcome

  data class VerifiedForRecovery(
    val verifiedPhoneNumber: String,
    val message: String,
    val firebaseUid: String? = null,
    val existingFirestoreAccount: FirestoreUserAccount? = null,
  ) : PhoneOtpVerifyOutcome

  data class InvalidCode(val message: String) : PhoneOtpVerifyOutcome

  data class Expired(val message: String) : PhoneOtpVerifyOutcome

  data class Error(val message: String) : PhoneOtpVerifyOutcome
}

interface PhoneAuthGateway {
  val isConfigured: Boolean
  val autoVerificationEvents: StateFlow<PhoneAutoVerificationEvent?>
  val isSuppressingAuthStateChanges: Boolean

  suspend fun sendOtp(mobile: String, purpose: OtpPurpose): PhoneOtpSendOutcome

  suspend fun verifyOtpAndSignIn(
    mobile: String,
    purpose: OtpPurpose,
    otpCode: String,
  ): PhoneOtpVerifyOutcome

  suspend fun verifyOtpForRecovery(
    mobile: String,
    otpCode: String,
  ): PhoneOtpVerifyOutcome

  fun clearPendingChallenges()
}

/**
 * Production Firebase Phone Authentication gateway powered by [PhoneAuthProvider.verifyPhoneNumber].
 *
 * All verification callbacks (`onVerificationCompleted`, `onVerificationFailed`, `onCodeSent`,
 * `onCodeAutoRetrievalTimeOut`) are handled explicitly and never bypass server-side verification.
 */
class FirebasePhoneAuthManager(
  context: Context,
  private val activityProvider: () -> Activity?,
  private val firestoreRepoProvider: (() -> PnpFirestoreRepository?)? = null,
) : PhoneAuthGateway {

  private val appContext: Context = context.applicationContext ?: context

  private data class PendingChallenge(
    val mobile: String,
    val purpose: OtpPurpose,
    val verificationId: String? = null,
    val resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    val autoVerifiedCredential: PhoneAuthCredential? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val timedOutAutoRetrieval: Boolean = false,
  )

  private val lock = Any()
  private val challenges = mutableMapOf<Pair<String, OtpPurpose>, PendingChallenge>()
  private val suppressingAuthListener = AtomicBoolean(false)

  private val _autoVerificationEvents = MutableStateFlow<PhoneAutoVerificationEvent?>(null)
  override val autoVerificationEvents: StateFlow<PhoneAutoVerificationEvent?> =
    _autoVerificationEvents.asStateFlow()

  override val isSuppressingAuthStateChanges: Boolean
    get() = suppressingAuthListener.get()

  override val isConfigured: Boolean
    get() = FirebaseInitializer.isInitialized(appContext)

  override fun clearPendingChallenges() {
    synchronized(lock) { challenges.clear() }
    _autoVerificationEvents.value = null
  }

  override suspend fun sendOtp(mobile: String, purpose: OtpPurpose): PhoneOtpSendOutcome {
    val normalized =
      AuthCrypto.normalizeMobileNumber(mobile)
        ?: return PhoneOtpSendOutcome.Error(
          "Enter a valid mobile number with country code (e.g. +91XXXXXXXXXX)."
        )

    val initResult = FirebaseInitializer.ensureInitialized(appContext)
    if (initResult is FirebaseInitializer.InitResult.Failed) {
      Log.e(TAG, "Phone Auth blocked by Firebase init failure: ${initResult.reason}", initResult.error)
      return PhoneOtpSendOutcome.Error("Firebase initialization failed: ${initResult.reason}")
    }

    val auth =
      runCatching { FirebaseInitializer.getAuth(appContext) }
        .onFailure { Log.e(TAG, "Failed to get FirebaseAuth for Phone OTP", it) }
        .getOrNull()
        ?: return PhoneOtpSendOutcome.Error("FirebaseAuth is unavailable.")

    val activity = activityProvider()
    if (activity == null || activity.isFinishing || activity.isDestroyed) {
      Log.e(TAG, "Phone Auth requires a foreground non-finishing Activity")
      return PhoneOtpSendOutcome.Error("Active screen is required to start phone verification. Please try again.")
    }

    val existingResendToken =
      synchronized(lock) {
        challenges[normalized to purpose]?.takeIf {
          System.currentTimeMillis() - it.createdAtEpochMs < RESEND_TOKEN_TTL_MS
        }?.resendToken
      }

    val deferred = CompletableDeferred<PhoneOtpSendOutcome>()
    val key = normalized to purpose

    val callbacks =
      object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
          Log.i(TAG, "onVerificationCompleted fired for $normalized (purpose=$purpose, hasSmsCode=${!credential.smsCode.isNullOrBlank()})")
          synchronized(lock) {
            val prev = challenges[key]
            challenges[key] =
              PendingChallenge(
                mobile = normalized,
                purpose = purpose,
                verificationId = prev?.verificationId,
                resendToken = prev?.resendToken,
                autoVerifiedCredential = credential,
                createdAtEpochMs = prev?.createdAtEpochMs ?: System.currentTimeMillis(),
              )
          }
          val autoMsg =
            if (!credential.smsCode.isNullOrBlank()) {
              "SMS code detected automatically for $normalized."
            } else {
              "Phone number verified automatically by Google Play Services."
            }
          _autoVerificationEvents.value =
            PhoneAutoVerificationEvent(
              mobile = normalized,
              purpose = purpose,
              message = autoMsg,
              smsCode = credential.smsCode,
            )
          if (!deferred.isCompleted) {
            deferred.complete(
              PhoneOtpSendOutcome.AutoVerified(
                mobile = normalized,
                purpose = purpose,
                smsCode = credential.smsCode,
                message = autoMsg,
              )
            )
          }
        }

        override fun onVerificationFailed(e: FirebaseException) {
          val errorCode = (e as? FirebaseAuthException)?.errorCode
          Log.e(TAG, "onVerificationFailed for $normalized (code=$errorCode): ${e.message}", e)
          val mappedMessage = mapVerificationException(e)
          val outcome =
            if (e is FirebaseTooManyRequestsException || errorCode == "ERROR_TOO_MANY_REQUESTS") {
              PhoneOtpSendOutcome.RateLimited(mappedMessage)
            } else {
              PhoneOtpSendOutcome.Error(mappedMessage, errorCode)
            }
          if (!deferred.isCompleted) {
            deferred.complete(outcome)
          }
        }

        override fun onCodeSent(
          verificationId: String,
          token: PhoneAuthProvider.ForceResendingToken,
        ) {
          Log.i(TAG, "onCodeSent fired for $normalized (purpose=$purpose)")
          synchronized(lock) {
            val prev = challenges[key]
            challenges[key] =
              PendingChallenge(
                mobile = normalized,
                purpose = purpose,
                verificationId = verificationId,
                resendToken = token,
                autoVerifiedCredential = prev?.autoVerifiedCredential,
                createdAtEpochMs = System.currentTimeMillis(),
              )
          }
          if (!deferred.isCompleted) {
            deferred.complete(
              PhoneOtpSendOutcome.CodeSent(
                mobile = normalized,
                purpose = purpose,
                verificationId = verificationId,
                expiresInSeconds = OTP_TIMEOUT_SECONDS,
                resendCooldownSeconds = OTP_TIMEOUT_SECONDS,
                message = "6-digit SMS OTP sent to $normalized via Firebase.",
              )
            )
          }
        }

        override fun onCodeAutoRetrievalTimeOut(verificationId: String) {
          Log.w(TAG, "onCodeAutoRetrievalTimeOut for $normalized (purpose=$purpose)")
          synchronized(lock) {
            val prev = challenges[key]
            challenges[key] =
              PendingChallenge(
                mobile = normalized,
                purpose = purpose,
                verificationId = verificationId,
                resendToken = prev?.resendToken,
                autoVerifiedCredential = prev?.autoVerifiedCredential,
                createdAtEpochMs = prev?.createdAtEpochMs ?: System.currentTimeMillis(),
                timedOutAutoRetrieval = true,
              )
          }
        }
      }

    return try {
      withContext(Dispatchers.Main) {
        val builder =
          PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(normalized)
            .setTimeout(OTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (existingResendToken != null) {
          builder.setForceResendingToken(existingResendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
      }

      withTimeoutOrNull(VERIFY_CALLBACK_WAIT_MS) { deferred.await() }
        ?: PhoneOtpSendOutcome.Error(
          "Timed out waiting for Firebase Phone verification response. Check internet connection, Play Integrity / reCAPTCHA, and retry."
        )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.e(TAG, "Exception starting PhoneAuthProvider.verifyPhoneNumber", e)
      PhoneOtpSendOutcome.Error(mapVerificationException(e))
    }
  }

  override suspend fun verifyOtpAndSignIn(
    mobile: String,
    purpose: OtpPurpose,
    otpCode: String,
  ): PhoneOtpVerifyOutcome {
    val normalized =
      AuthCrypto.normalizeMobileNumber(mobile)
        ?: return PhoneOtpVerifyOutcome.Error("Enter a valid mobile number.")
    val auth =
      runCatching { FirebaseInitializer.getAuth(appContext) }.getOrNull()
        ?: return PhoneOtpVerifyOutcome.Error("FirebaseAuth is not initialized.")

    val credential =
      when (val credRes = resolveCredential(normalized, purpose, otpCode)) {
        is CredentialResolution.Ready -> credRes.credential
        is CredentialResolution.Missing -> return PhoneOtpVerifyOutcome.Error(credRes.message)
      }

    return try {
      val authResult = auth.signInWithCredential(credential).await()
      val user = authResult.user ?: auth.currentUser
      if (user == null) {
        PhoneOtpVerifyOutcome.Error("Firebase Phone verification completed without a user session.")
      } else {
        synchronized(lock) { challenges.remove(normalized to purpose) }
        _autoVerificationEvents.value = null
        PhoneOtpVerifyOutcome.SignedIn(
          user = user,
          verifiedPhoneNumber = user.phoneNumber?.takeIf { it.isNotBlank() } ?: normalized,
          message = "Mobile number verified via Firebase SMS OTP.",
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseAuthInvalidCredentialsException) {
      Log.w(TAG, "Phone OTP sign-in invalid credentials (${e.errorCode}): ${e.message}", e)
      if (e.errorCode == "ERROR_SESSION_EXPIRED") {
        synchronized(lock) { challenges.remove(normalized to purpose) }
        PhoneOtpVerifyOutcome.Expired("OTP session expired. Please tap Send OTP to request a new code.")
      } else {
        PhoneOtpVerifyOutcome.InvalidCode(mapSignInException(e))
      }
    } catch (e: Exception) {
      Log.e(TAG, "Phone OTP signInWithCredential failed", e)
      PhoneOtpVerifyOutcome.Error(mapSignInException(e))
    }
  }

  override suspend fun verifyOtpForRecovery(
    mobile: String,
    otpCode: String,
  ): PhoneOtpVerifyOutcome {
    val normalized =
      AuthCrypto.normalizeMobileNumber(mobile)
        ?: return PhoneOtpVerifyOutcome.Error("Enter a valid mobile number.")
    val auth =
      runCatching { FirebaseInitializer.getAuth(appContext) }.getOrNull()
        ?: return PhoneOtpVerifyOutcome.Error("FirebaseAuth is not initialized.")

    val credential =
      when (val credRes = resolveCredential(normalized, OtpPurpose.PASSWORD_RESET, otpCode)) {
        is CredentialResolution.Ready -> credRes.credential
        is CredentialResolution.Missing -> return PhoneOtpVerifyOutcome.Error(credRes.message)
      }

    val hadSignedInUser = auth.currentUser != null
    suppressingAuthListener.set(true)
    return try {
      val authResult = auth.signInWithCredential(credential).await()
      val user = authResult.user ?: auth.currentUser
      val verifiedNumber = user?.phoneNumber?.takeIf { it.isNotBlank() } ?: normalized
      if (user == null) {
        PhoneOtpVerifyOutcome.Error("OTP verification failed to confirm phone ownership.")
      } else {
        val repo = firestoreRepoProvider?.invoke()
        val existingCloud =
          runCatching {
            repo?.fetchExistingUserAccount(user.uid)?.getOrNull()
              ?: repo?.lookupCanonicalAccountForRecovery(verifiedNumber)
          }.getOrNull()
        synchronized(lock) { challenges.remove(normalized to OtpPurpose.PASSWORD_RESET) }
        _autoVerificationEvents.value = null
        PhoneOtpVerifyOutcome.VerifiedForRecovery(
          verifiedPhoneNumber = verifiedNumber,
          message = "OTP verified for $verifiedNumber. Create your new password.",
          firebaseUid = existingCloud?.uid?.takeIf { it.isNotBlank() } ?: user.uid,
          existingFirestoreAccount = existingCloud,
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseAuthInvalidCredentialsException) {
      Log.w(TAG, "Recovery Phone OTP invalid credentials (${e.errorCode}): ${e.message}", e)
      if (e.errorCode == "ERROR_SESSION_EXPIRED") {
        synchronized(lock) { challenges.remove(normalized to OtpPurpose.PASSWORD_RESET) }
        PhoneOtpVerifyOutcome.Expired("OTP session expired. Please request a fresh recovery OTP.")
      } else {
        PhoneOtpVerifyOutcome.InvalidCode(mapSignInException(e))
      }
    } catch (e: Exception) {
      Log.e(TAG, "Recovery Phone OTP verification failed", e)
      PhoneOtpVerifyOutcome.Error(mapSignInException(e))
    } finally {
      if (!hadSignedInUser) {
        runCatching { auth.signOut() }
      }
      suppressingAuthListener.set(false)
    }
  }

  private sealed interface CredentialResolution {
    data class Ready(val credential: PhoneAuthCredential) : CredentialResolution
    data class Missing(val message: String) : CredentialResolution
  }

  private fun resolveCredential(
    normalizedMobile: String,
    purpose: OtpPurpose,
    otpCode: String,
  ): CredentialResolution {
    val challenge =
      synchronized(lock) { challenges[normalizedMobile to purpose] }
        ?: return CredentialResolution.Missing(
          "No active OTP request found for $normalizedMobile. Tap Send OTP first."
        )

    val cleanCode = otpCode.trim()
    if (cleanCode.isNotEmpty()) {
      if (cleanCode.length != 6 || !cleanCode.all { it.isDigit() }) {
        return CredentialResolution.Missing("Enter a valid 6-digit SMS OTP.")
      }
      val verId = challenge.verificationId
      if (!verId.isNullOrBlank()) {
        return CredentialResolution.Ready(PhoneAuthProvider.getCredential(verId, cleanCode))
      }
      val autoCred = challenge.autoVerifiedCredential
      if (autoCred != null) {
        return CredentialResolution.Ready(autoCred)
      }
      return CredentialResolution.Missing("Verification session missing. Tap Send OTP again.")
    }

    val autoCred = challenge.autoVerifiedCredential
    if (autoCred != null) {
      return CredentialResolution.Ready(autoCred)
    }
    return CredentialResolution.Missing("Enter the 6-digit SMS OTP sent to $normalizedMobile.")
  }

  companion object {
    private const val TAG = "PhoneAuth"
    private const val OTP_TIMEOUT_SECONDS = 60L
    private const val RESEND_TOKEN_TTL_MS = 10 * 60 * 1000L
    private const val VERIFY_CALLBACK_WAIT_MS = 90_000L

    fun mapVerificationException(e: Throwable): String {
      if (e is FirebaseNetworkException) {
        return "Network error contacting Firebase Phone Auth. Check your internet connection and retry."
      }
      if (e is FirebaseTooManyRequestsException) {
        return "SMS OTP rate limit or Firebase project SMS quota exceeded. Wait a few minutes or check Firebase Console Phone Auth quota."
      }
      if (e is FirebaseApiNotAvailableException) {
        return "Google Play Services is unavailable on this device for Phone verification."
      }
      if (e is FirebaseAuthException) {
        return when (e.errorCode) {
          "ERROR_INVALID_PHONE_NUMBER",
          "ERROR_MISSING_PHONE_NUMBER" ->
            "Invalid mobile number format. Include country code (for example +91XXXXXXXXXX)."
          "ERROR_MISSING_CLIENT_IDENTIFIER",
          "ERROR_APP_NOT_AUTHORIZED",
          "ERROR_INVALID_APP_CREDENTIAL" ->
            "Firebase rejected app verification (${e.errorCode}). Register this APK's SHA-1 & SHA-256 in Firebase Console and enable Phone sign-in."
          "ERROR_BILLING_NOT_ENABLED" ->
            "Firebase Phone Auth SMS delivery requires the Blaze billing plan enabled in Firebase Console for real mobile numbers."
          "ERROR_QUOTA_EXCEEDED" ->
            "Firebase SMS quota exceeded or billing is required for live SMS delivery."
          "ERROR_TOO_MANY_REQUESTS" ->
            "Too many OTP attempts from this device or number. Please wait before trying again."
          "ERROR_CAPTCHA_CHECK_FAILED",
          "ERROR_WEB_CONTEXT_CANCELED" ->
            "reCAPTCHA verification failed or was cancelled. Please try again."
          "ERROR_WEB_CONTEXT_ALREADY_PRESENTED" ->
            "Security verification is already open. Complete it or retry in a moment."
          "ERROR_OPERATION_NOT_ALLOWED" ->
            "Phone Number sign-in is disabled in Firebase Console Authentication settings."
          "ERROR_USER_DISABLED" ->
            "This mobile account has been disabled in Firebase Authentication."
          else ->
            e.localizedMessage?.takeIf { it.isNotBlank() }
              ?: "Phone verification failed (${e.errorCode})."
        }
      }
      return e.localizedMessage?.takeIf { it.isNotBlank() }
        ?: "Failed to send SMS OTP. Please verify connection and Firebase Phone Auth setup."
    }

    fun mapSignInException(e: Throwable): String {
      if (e is FirebaseNetworkException) {
        return "Internet connection required to verify OTP."
      }
      if (e is FirebaseAuthUserCollisionException) {
        return "This mobile number is already linked with another Firebase account."
      }
      if (e is FirebaseAuthException) {
        return when (e.errorCode) {
          "ERROR_INVALID_VERIFICATION_CODE" ->
            "Incorrect 6-digit OTP code. Please check the SMS and try again."
          "ERROR_SESSION_EXPIRED" ->
            "OTP session has expired. Tap Send OTP to request a fresh code."
          "ERROR_INVALID_PHONE_NUMBER",
          "ERROR_MISSING_PHONE_NUMBER" ->
            "Invalid mobile number format."
          "ERROR_OPERATION_NOT_ALLOWED" ->
            "Phone sign-in provider is not enabled in Firebase Console."
          "ERROR_USER_DISABLED" ->
            "This mobile account has been disabled. Please contact support."
          "ERROR_CREDENTIAL_ALREADY_IN_USE" ->
            "This mobile number is already linked to another Firebase account."
          else ->
            e.localizedMessage?.takeIf { it.isNotBlank() }
              ?: "OTP verification failed (${e.errorCode})."
        }
      }
      return e.localizedMessage?.takeIf { it.isNotBlank() } ?: "OTP verification failed."
    }
  }
}
