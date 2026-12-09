package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.test.core.app.ApplicationProvider
import com.example.data.AuthCrypto
import com.example.data.DefaultAuthAccountService
import com.example.data.FrontendPreferences
import com.example.data.InMemoryAuthDatabaseBackend
import com.example.data.LoginResult
import com.example.data.OtpPurpose
import com.example.data.PersistedAuthDatabaseBackend
import com.example.data.PnpPreferencesRepository
import com.example.data.RegisterResult
import com.example.data.UnconfiguredSmsOtpGateway
import com.example.firebase.FirebaseInitializer
import com.example.firebase.FirebasePhoneAuthManager
import com.example.firebase.FirestoreUserAccount
import com.example.firebase.PhoneAuthGateway
import com.example.firebase.PhoneAutoVerificationEvent
import com.example.firebase.PhoneOtpSendOutcome
import com.example.firebase.PhoneOtpVerifyOutcome
import com.example.firebase.PnpFirestoreRepository
import com.example.firebase.findActivity
import com.example.firebase.isPlayServicesConfigFailureMessage
import com.example.firebase.mapCredentialExceptionMessage
import com.example.firebase.mapFirebaseGoogleAuthException
import com.example.model.PendingReferralAttribution
import com.example.viewmodel.PnpPayViewModel
import com.google.firebase.FirebaseApiNotAvailableException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthRepairRobolectricTest {

  private val testDispatcher = StandardTestDispatcher()

  private class FakePhoneAuthGateway(
    override var isConfigured: Boolean = true,
  ) : PhoneAuthGateway {
    private val _autoEvents = MutableStateFlow<PhoneAutoVerificationEvent?>(null)
    override val autoVerificationEvents: StateFlow<PhoneAutoVerificationEvent?> =
      _autoEvents.asStateFlow()

    override var isSuppressingAuthStateChanges: Boolean = false

    val sendCalls = mutableListOf<Pair<String, OtpPurpose>>()
    val verifyLoginCalls = mutableListOf<Triple<String, OtpPurpose, String>>()
    val verifyRecoveryCalls = mutableListOf<Pair<String, String>>()
    var clearCalls = 0

    var nextSendOutcome: (String, OtpPurpose) -> PhoneOtpSendOutcome = { mobile, purpose ->
      PhoneOtpSendOutcome.CodeSent(
        mobile = mobile,
        purpose = purpose,
        verificationId = "ver-id-test",
        expiresInSeconds = 60L,
        resendCooldownSeconds = 60L,
        message = "6-digit SMS OTP sent to $mobile via Firebase.",
      )
    }

    var nextVerifyOutcome: (String, OtpPurpose, String) -> PhoneOtpVerifyOutcome =
      { _, _, _ -> PhoneOtpVerifyOutcome.InvalidCode("Incorrect 6-digit OTP code.") }

    var nextRecoveryOutcome: (String, String) -> PhoneOtpVerifyOutcome = { mobile, code ->
      if (code == "654321") {
        PhoneOtpVerifyOutcome.VerifiedForRecovery(
          verifiedPhoneNumber = mobile,
          message = "OTP verified for $mobile. Create your new password.",
        )
      } else {
        PhoneOtpVerifyOutcome.InvalidCode("Incorrect 6-digit OTP code.")
      }
    }

    override suspend fun sendOtp(mobile: String, purpose: OtpPurpose): PhoneOtpSendOutcome {
      sendCalls += mobile to purpose
      return nextSendOutcome(mobile, purpose)
    }

    override suspend fun verifyOtpAndSignIn(
      mobile: String,
      purpose: OtpPurpose,
      otpCode: String,
    ): PhoneOtpVerifyOutcome {
      verifyLoginCalls += Triple(mobile, purpose, otpCode)
      return nextVerifyOutcome(mobile, purpose, otpCode)
    }

    override suspend fun verifyOtpForRecovery(
      mobile: String,
      otpCode: String,
    ): PhoneOtpVerifyOutcome {
      verifyRecoveryCalls += mobile to otpCode
      return nextRecoveryOutcome(mobile, otpCode)
    }

    override fun clearPendingChallenges() {
      clearCalls++
    }

    fun emitAutoVerification(event: PhoneAutoVerificationEvent?) {
      _autoEvents.value = event
    }
  }

  private class InMemoryPreferencesRepository(context: Context) :
    PnpPreferencesRepository(context) {
    private val state = MutableStateFlow(FrontendPreferences())
    override val preferencesFlow: Flow<FrontendPreferences> = state.asStateFlow()

    var legacyFlatData: LegacyFlatAccountData? = null
    var accountsDbJson: String? = null

    override suspend fun saveActiveSession(userId: String?, isAuthenticated: Boolean) {
      state.value =
        state.value.copy(
          activeUserId = userId,
          isAuthenticated = isAuthenticated,
        )
    }

    override suspend fun savePendingReferralAttribution(attribution: PendingReferralAttribution?) {
      state.value = state.value.copy(pendingReferralAttribution = attribution)
    }

    override suspend fun readLegacyFlatAccountData(): LegacyFlatAccountData? = legacyFlatData

    override suspend fun readAccountsDatabaseJson(): String? = accountsDbJson

    override suspend fun writeAccountsDatabaseJson(json: String) {
      accountsDbJson = json
    }
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun combineCountryCodeAndMobile_formatsE164AndStripsTrunkZeroOrDuplicatedCode() {
    assertEquals("+919876543210", AuthCrypto.combineCountryCodeAndMobile("+91", "9876543210"))
    assertEquals("+919876543210", AuthCrypto.combineCountryCodeAndMobile("+91", "09876543210"))
    assertEquals("+919876543210", AuthCrypto.combineCountryCodeAndMobile("+91", "919876543210"))
    assertEquals("+919876543210", AuthCrypto.combineCountryCodeAndMobile("+91", "+91 98765 43210"))
    assertEquals("+14155552671", AuthCrypto.combineCountryCodeAndMobile("+1", "4155552671"))
    assertNull(AuthCrypto.combineCountryCodeAndMobile("+91", "12345"))
    assertNull(AuthCrypto.combineCountryCodeAndMobile("+91", "987654321012"))
  }

  @Test
  fun googleAuthHelper_findActivityUnwrapsWrappers_and_classifiesConfigErrors() {
    val activity = Robolectric.buildActivity(Activity::class.java).create().get()
    val wrapped: Context = ContextWrapper(ContextWrapper(activity))
    val resolved: Activity? = wrapped.findActivity()
    assertSame(activity, resolved)

    assertTrue(
      isPlayServicesConfigFailureMessage(
        "Developer console is not set up correctly for SHA-1."
      )
    )
    assertTrue(isPlayServicesConfigFailureMessage("Error code 10: DEVELOPER_ERROR"))
    assertTrue(isPlayServicesConfigFailureMessage("App is not whitelisted (28444)"))
    assertFalse(isPlayServicesConfigFailureMessage("User dismissed credential selector."))

    val configCancel = GetCredentialCancellationException("Developer console is not set up correctly")
    val mapped = mapCredentialExceptionMessage(configCancel)
    assertTrue(mapped.contains("SHA-1", ignoreCase = true))

    val invalidCred =
      FirebaseAuthException(
        "ERROR_INVALID_CREDENTIAL",
        "The supplied auth credential is incorrect.",
      )
    assertTrue(
      mapFirebaseGoogleAuthException(invalidCred).contains("default_web_client_id", ignoreCase = true)
    )

    val disabledProvider =
      FirebaseAuthException("ERROR_OPERATION_NOT_ALLOWED", "Disabled")
    assertTrue(
      mapFirebaseGoogleAuthException(disabledProvider).contains("Firebase Console", ignoreCase = true)
    )
  }

  @Test
  fun firebasePhoneAuthManager_mapsVerificationAndSignInExceptionsClearly() {
    val invalidPhone =
      FirebasePhoneAuthManager.mapVerificationException(
        FirebaseAuthException("ERROR_INVALID_PHONE_NUMBER", "bad format")
      )
    assertTrue(invalidPhone.contains("+91", ignoreCase = true))

    val appNotAuth =
      FirebasePhoneAuthManager.mapVerificationException(
        FirebaseAuthException("ERROR_APP_NOT_AUTHORIZED", "SHA mismatch")
      )
    assertTrue(appNotAuth.contains("SHA-1", ignoreCase = true))

    val quotaExceeded =
      FirebasePhoneAuthManager.mapVerificationException(
        FirebaseAuthException("ERROR_QUOTA_EXCEEDED", "quota")
      )
    assertTrue(quotaExceeded.contains("quota", ignoreCase = true))

    val providerDisabled =
      FirebasePhoneAuthManager.mapVerificationException(
        FirebaseAuthException("ERROR_OPERATION_NOT_ALLOWED", "disabled")
      )
    assertTrue(providerDisabled.contains("Phone Number sign-in is disabled", ignoreCase = true))

    val networkErr =
      FirebasePhoneAuthManager.mapVerificationException(
        FirebaseNetworkException("offline")
      )
    assertTrue(networkErr.contains("Network", ignoreCase = true))

    val tooMany =
      FirebasePhoneAuthManager.mapVerificationException(
        FirebaseTooManyRequestsException("throttled")
      )
    assertTrue(tooMany.contains("quota", ignoreCase = true))

    val apiUnavailable =
      FirebasePhoneAuthManager.mapVerificationException(
        FirebaseApiNotAvailableException("no play services")
      )
    assertTrue(apiUnavailable.contains("Google Play Services", ignoreCase = true))

    val wrongOtp =
      FirebasePhoneAuthManager.mapSignInException(
        FirebaseAuthException("ERROR_INVALID_VERIFICATION_CODE", "wrong code")
      )
    assertTrue(wrongOtp.contains("Incorrect 6-digit OTP", ignoreCase = true))

    val expiredOtp =
      FirebasePhoneAuthManager.mapSignInException(
        FirebaseAuthException("ERROR_SESSION_EXPIRED", "expired")
      )
    assertTrue(expiredOtp.contains("expired", ignoreCase = true))

    val billingErr =
      FirebasePhoneAuthManager.mapVerificationException(
        FirebaseAuthException("ERROR_BILLING_NOT_ENABLED", "billing disabled")
      )
    assertTrue(billingErr.contains("Blaze billing", ignoreCase = true))

    val webCancelled =
      FirebasePhoneAuthManager.mapVerificationException(
        FirebaseAuthException("ERROR_WEB_CONTEXT_CANCELED", "cancelled")
      )
    assertTrue(webCancelled.contains("reCAPTCHA", ignoreCase = true))

    val userDisabled =
      FirebasePhoneAuthManager.mapVerificationException(
        FirebaseAuthException("ERROR_USER_DISABLED", "disabled")
      )
    assertTrue(userDisabled.contains("disabled", ignoreCase = true))
  }

  @Test
  fun firebasePhoneAuthManager_requiresSentChallengeBeforeSignIn() = runTest {
    val activity = Robolectric.buildActivity(Activity::class.java).create().get()
    FirebaseInitializer.ensureInitialized(activity)
    val manager = FirebasePhoneAuthManager(context = activity, activityProvider = { activity })
    assertTrue(manager.isConfigured)

    val outcome = manager.verifyOtpAndSignIn("+919876543210", OtpPurpose.LOGIN, "123456")
    assertTrue(outcome is PhoneOtpVerifyOutcome.Error)
    assertTrue(
      (outcome as PhoneOtpVerifyOutcome.Error).message.contains("Send OTP", ignoreCase = true)
    )
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun viewModel_passwordLoginPreservesLocalSessionEvenWhenFirestoreRepoPresentAndFirebaseUserNull() =
    runTest {
      val context = ApplicationProvider.getApplicationContext<Context>()
      FirebaseInitializer.ensureInitialized(context)
      val prefsRepo = InMemoryPreferencesRepository(context)
      val authService =
        DefaultAuthAccountService(
          database = InMemoryAuthDatabaseBackend(),
          smsGateway = UnconfiguredSmsOtpGateway(),
        )
      val reg =
        authService.registerAccountWithAttribution(
          fullName = "Existing Password User",
          rawMobile = "+919811112222",
          password = "Password123",
          confirmPassword = "Password123",
          otpCode = null,
          referralCode = "",
        )
      assertTrue(reg is RegisterResult.Success)
      val expectedUserId = (reg as RegisterResult.Success).account.userId
      assertTrue(expectedUserId.startsWith("PNP-"))

      val fakeGateway = FakePhoneAuthGateway()
      val vm =
        PnpPayViewModel(
          prefsRepository = prefsRepo,
          enableCountdownTicker = false,
          authAccountService = authService,
          firestoreRepo = PnpFirestoreRepository(context),
          phoneAuthGateway = fakeGateway,
          firebaseAuthProvider = { null },
        )
      advanceUntilIdle()

      val puzzleAnswer = vm.uiState.value.loginPuzzle.answer.toString()
      var loginOk = false
      var loginMsg = ""
      vm.loginWithPassword("+919811112222", "Password123", puzzleAnswer) { ok, msg ->
        loginOk = ok
        loginMsg = msg
      }
      advanceUntilIdle()

      assertTrue("Expected mobile+password login to succeed: $loginMsg", loginOk)
      assertTrue(
        "PNP-* local password session must remain authenticated when observePreferences collects",
        vm.uiState.value.isAuthenticated,
      )
      assertEquals(expectedUserId, vm.uiState.value.activeUserId)
    }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun viewModel_otpLoginAndRegistrationFailClosedWhenFirebasePhoneVerificationFails() = runTest {
    val authService =
      DefaultAuthAccountService(
        database = InMemoryAuthDatabaseBackend(),
        smsGateway = UnconfiguredSmsOtpGateway(),
      )
    val fakeGateway = FakePhoneAuthGateway()
    val vm =
      PnpPayViewModel(
        prefsRepository = null,
        enableCountdownTicker = false,
        authAccountService = authService,
        phoneAuthGateway = fakeGateway,
        firebaseAuthProvider = { null },
      )
    advanceUntilIdle()

    // OTP Login should be allowed to request OTP even before any local record exists
    var sendOk = false
    var sendMsg = ""
    vm.sendAuthOtp("+919822223333", OtpPurpose.LOGIN) { ok, msg ->
      sendOk = ok
      sendMsg = msg
    }
    advanceUntilIdle()
    assertTrue("Expected Firebase Phone OTP send to succeed: $sendMsg", sendOk)
    assertEquals(listOf("+919822223333" to OtpPurpose.LOGIN), fakeGateway.sendCalls)
    assertEquals("+919822223333", vm.uiState.value.otpTargetMobile)
    assertTrue(vm.uiState.value.isSmsOtpConfigured)

    // Invalid OTP must fail closed and never authenticate
    val loginPuzzle = vm.uiState.value.loginPuzzle.answer.toString()
    var otpLoginOk = true
    var otpLoginMsg = ""
    vm.loginWithOtp("+919822223333", "000000", loginPuzzle) { ok, msg ->
      otpLoginOk = ok
      otpLoginMsg = msg
    }
    advanceUntilIdle()
    assertFalse(otpLoginOk)
    assertTrue(otpLoginMsg.contains("Incorrect", ignoreCase = true))
    assertFalse(vm.uiState.value.isAuthenticated)

    // When requireOtp = true, registration must reject account creation when Firebase OTP fails
    val regPuzzle = vm.uiState.value.registerPuzzle.answer.toString()
    var regOk = true
    var regMsg = ""
    vm.registerAccountWithOtpSetting(
      fullName = "New User",
      fullMobile = "+919833334444",
      password = "Password123",
      confirmPassword = "Password123",
      otpCode = "000000",
      referralCode = "",
      puzzleAnswer = regPuzzle,
      requireOtp = true,
    ) { ok, msg ->
      regOk = ok
      regMsg = msg
    }
    advanceUntilIdle()
    assertFalse(regOk)
    assertTrue(regMsg.contains("Incorrect", ignoreCase = true))
    assertFalse(authService.isMobileRegistered("+919833334444"))

    // When temporary switch REGISTRATION_OTP_REQUIRED is false, registration bypasses OTP without touching Firebase Phone gateway
    var bypassOk = false
    vm.registerAccount(
      fullName = "Direct Reg User",
      fullMobile = "+919833334455",
      password = "Password123",
      confirmPassword = "Password123",
      otpCode = "",
      referralCode = "",
      puzzleAnswer = vm.uiState.value.registerPuzzle.answer.toString(),
    ) { ok, _ -> bypassOk = ok }
    advanceUntilIdle()
    assertTrue(bypassOk)
    assertTrue(authService.isMobileRegistered("+919833334455"))
    assertTrue(vm.uiState.value.isAuthenticated)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun viewModel_forgotPasswordRecoveryFlowVerifiesViaFirebaseGatewayAndPreservesUserId() = runTest {
    val authService =
      DefaultAuthAccountService(
        database = InMemoryAuthDatabaseBackend(),
        smsGateway = UnconfiguredSmsOtpGateway(),
      )
    val reg =
      authService.registerAccountWithAttribution(
        fullName = "Recovery User",
        rawMobile = "+919844445555",
        password = "OldPassword1",
        confirmPassword = "OldPassword1",
        otpCode = null,
        referralCode = "",
      ) as RegisterResult.Success
    val originalUserId = reg.account.userId

    val fakeGateway = FakePhoneAuthGateway()
    val vm =
      PnpPayViewModel(
        prefsRepository = null,
        enableCountdownTicker = false,
        authAccountService = authService,
        phoneAuthGateway = fakeGateway,
        firebaseAuthProvider = { null },
      )
    advanceUntilIdle()

    // Step 1: Send recovery OTP with solved puzzle
    val forgotPuzzle = vm.uiState.value.forgotPasswordPuzzle.answer.toString()
    var step1Ok = false
    vm.requestForgotPasswordOtp("+919844445555", forgotPuzzle) { ok, _ -> step1Ok = ok }
    advanceUntilIdle()
    assertTrue(step1Ok)

    // Step 2: Verify wrong OTP -> blocked
    var wrongVerifyOk = true
    vm.verifyForgotPasswordOtp("+919844445555", "111111") { ok, _ -> wrongVerifyOk = ok }
    advanceUntilIdle()
    assertFalse(wrongVerifyOk)
    assertNull(vm.uiState.value.forgotPasswordResetToken)

    // Step 2: Verify real OTP -> token issued without prematurely logging in user
    var verifyOk = false
    vm.verifyForgotPasswordOtp("+919844445555", "654321") { ok, _ -> verifyOk = ok }
    advanceUntilIdle()
    assertTrue(verifyOk)
    assertNotNull(vm.uiState.value.forgotPasswordResetToken)
    assertEquals("+919844445555", vm.uiState.value.forgotPasswordVerifiedMobile)
    assertFalse(vm.uiState.value.isAuthenticated)

    // Step 3: Reset password -> preserves originalUserId and updates PBKDF2 hash
    var resetOk = false
    vm.completePasswordReset("+919844445555", "NewPassword2", "NewPassword2") { ok, _ ->
      resetOk = ok
    }
    advanceUntilIdle()
    assertTrue(resetOk)

    val oldLogin = authService.loginWithPassword("+919844445555", "OldPassword1")
    assertTrue(oldLogin is LoginResult.InvalidPassword)

    val newLogin = authService.loginWithPassword("+919844445555", "NewPassword2")
    assertTrue(newLogin is LoginResult.Success)
    assertEquals(originalUserId, (newLogin as LoginResult.Success).account.userId)
  }

  @Test
  fun normalizeMobileNumber_and_mobileLookupCandidates_coverAllHistoricalFormats() {
    assertEquals("+919876543210", AuthCrypto.normalizeMobileNumber("9876543210"))
    assertEquals("+919876543210", AuthCrypto.normalizeMobileNumber("09876543210"))
    assertEquals("+919876543210", AuthCrypto.normalizeMobileNumber("919876543210"))
    assertEquals("+919876543210", AuthCrypto.normalizeMobileNumber("+91 98765 43210"))
    assertEquals("+919876543210", AuthCrypto.normalizeMobileNumber("+9109876543210"))
    assertEquals("+919876543210", AuthCrypto.normalizeMobileNumber("+09876543210"))
    assertEquals("+14155552671", AuthCrypto.normalizeMobileNumber("+14155552671"))

    val candidates = AuthCrypto.mobileLookupCandidates("+919876543210")
    assertTrue(candidates.contains("+919876543210"))
    assertTrue(candidates.contains("9876543210"))
    assertTrue(candidates.contains("09876543210"))
    assertTrue(candidates.contains("919876543210"))
    assertTrue(candidates.contains("+9876543210"))
    assertTrue(candidates.contains("+09876543210"))
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun persistedAuthDatabaseBackend_migratesLegacyFlatDataStoreAndPreservesUidAcrossReset() =
    runTest {
      val context = ApplicationProvider.getApplicationContext<Context>()
      val prefsRepo = InMemoryPreferencesRepository(context)
      val legacyPasswordHash = AuthCrypto.hashSecret("LegacyPass1")
      prefsRepo.legacyFlatData =
        PnpPreferencesRepository.LegacyFlatAccountData(
          activeUserId = "PNP-LEGACY01",
          registeredName = "Old PNP Member",
          registeredMobile = "09876543210",
          registeredPasswordHash = legacyPasswordHash,
          claimedLifetimeRewards = setOf("tier_1000"),
          claimedDailyReward = true,
        )

      val backend = PersistedAuthDatabaseBackend(prefsRepo)
      val authService =
        DefaultAuthAccountService(
          database = backend,
          smsGateway = UnconfiguredSmsOtpGateway(),
        )

      assertTrue(authService.isMobileRegistered("+919876543210"))
      val login = authService.loginWithPassword("+91 98765 43210", "LegacyPass1")
      assertTrue("Expected legacy DataStore user to log in cleanly: $login", login is LoginResult.Success)
      val account = (login as LoginResult.Success).account
      assertEquals("PNP-LEGACY01", account.userId)
      assertEquals("+919876543210", account.normalizedMobile)
      assertEquals(setOf("tier_1000"), account.claimedLifetimeRewards)
      assertTrue(account.claimedDailyReward)

      // Duplicate registration with same 10-digit mobile must be blocked cleanly
      val dup =
        authService.registerAccountWithAttribution(
          fullName = "Duplicate",
          rawMobile = "9876543210",
          password = "Password9",
          confirmPassword = "Password9",
          otpCode = null,
          referralCode = "",
        )
      assertTrue(dup is RegisterResult.AlreadyRegistered)

      // Reset password preserves legacy UID and claimed rewards
      val reset =
        authService.resetPasswordAfterExternalOtpVerification(
          rawMobile = "9876543210",
          newPassword = "UpdatedPass2",
          confirmPassword = "UpdatedPass2",
        )
      assertTrue(reset is com.example.data.ResetPasswordResult.Success)
      val relogin = authService.loginWithPassword("+919876543210", "UpdatedPass2")
      assertTrue(relogin is LoginResult.Success)
      assertEquals("PNP-LEGACY01", (relogin as LoginResult.Success).account.userId)
      assertEquals(setOf("tier_1000"), relogin.account.claimedLifetimeRewards)
    }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun viewModel_autoVerificationPopulatesOtpCodeAndClearsTransientState() = runTest {
    val authService =
      DefaultAuthAccountService(
        database = InMemoryAuthDatabaseBackend(),
        smsGateway = UnconfiguredSmsOtpGateway(),
      )
    val fakeGateway = FakePhoneAuthGateway()
    val vm =
      PnpPayViewModel(
        prefsRepository = null,
        enableCountdownTicker = false,
        authAccountService = authService,
        phoneAuthGateway = fakeGateway,
        firebaseAuthProvider = { null },
      )
    advanceUntilIdle()

    var sentOk = false
    vm.sendAuthOtp("+919855556666", OtpPurpose.LOGIN) { ok, _ -> sentOk = ok }
    advanceUntilIdle()
    assertTrue(sentOk)

    fakeGateway.emitAutoVerification(
      PhoneAutoVerificationEvent(
        mobile = "+919855556666",
        purpose = OtpPurpose.LOGIN,
        message = "SMS code detected automatically for +919855556666.",
        smsCode = "778899",
      )
    )
    advanceUntilIdle()

    assertEquals("778899", vm.uiState.value.autoVerifiedOtpCode)
    assertTrue(vm.uiState.value.isPhoneAutoVerified)

    vm.clearTransientOtpState()
    assertNull(vm.uiState.value.autoVerifiedOtpCode)
    assertFalse(vm.uiState.value.isPhoneAutoVerified)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun viewModel_cloudPasswordRecoveryRestoresFirestoreAccountAndPreservesPnpId() = runTest {
    val context = ApplicationProvider.getApplicationContext<Context>()
    FirebaseInitializer.ensureInitialized(context)
    val authService =
      DefaultAuthAccountService(
        database = InMemoryAuthDatabaseBackend(),
        smsGateway = UnconfiguredSmsOtpGateway(),
      )
    val fakeGateway = FakePhoneAuthGateway()
    val cloudMobile = "+919866667777"
    fakeGateway.nextRecoveryOutcome = { mobile, code ->
      if (mobile == cloudMobile && code == "654321") {
        PhoneOtpVerifyOutcome.VerifiedForRecovery(
          verifiedPhoneNumber = mobile,
          message = "OTP verified for $mobile. Create your new password.",
          firebaseUid = "firebase-old-uid-01",
          existingFirestoreAccount =
            FirestoreUserAccount(
              uid = "firebase-old-uid-01",
              displayName = "Cloud Old User",
              mobileNumber = cloudMobile,
              pnpAccountId = "PNP-CLOUD99",
              balanceInr = 1250.50,
              balanceUsdt = 10.97,
              currentScore = 300.0,
              claimedDailyReward = true,
            ),
        )
      } else {
        PhoneOtpVerifyOutcome.VerifiedForRecovery(
          verifiedPhoneNumber = mobile,
          message = "OTP verified",
          firebaseUid = "firebase-unregistered-uid",
          existingFirestoreAccount = null,
        )
      }
    }

    val vm =
      PnpPayViewModel(
        prefsRepository = null,
        enableCountdownTicker = false,
        authAccountService = authService,
        firestoreRepo = PnpFirestoreRepository(context),
        phoneAuthGateway = fakeGateway,
        firebaseAuthProvider = { null },
      )
    advanceUntilIdle()

    // Truly unregistered mobile (no local record AND no Firestore users/{uid} doc) must be rejected cleanly
    var unknownSendOk = false
    vm.requestForgotPasswordOtp(
      "+919877778888",
      vm.uiState.value.forgotPasswordPuzzle.answer.toString(),
    ) { ok, _ -> unknownSendOk = ok }
    advanceUntilIdle()
    assertTrue(unknownSendOk)

    var unknownVerifyOk = true
    var unknownVerifyMsg = ""
    vm.verifyForgotPasswordOtp("+919877778888", "654321") { ok, msg ->
      unknownVerifyOk = ok
      unknownVerifyMsg = msg
    }
    advanceUntilIdle()
    assertFalse(unknownVerifyOk)
    assertTrue(unknownVerifyMsg.contains("No registered account", ignoreCase = true))
    assertNull(vm.uiState.value.forgotPasswordResetToken)

    // Registered cloud user without local cache recovers account cleanly
    var cloudSendOk = false
    vm.requestForgotPasswordOtp(
      cloudMobile,
      vm.uiState.value.forgotPasswordPuzzle.answer.toString(),
    ) { ok, _ -> cloudSendOk = ok }
    advanceUntilIdle()
    assertTrue(cloudSendOk)

    var cloudVerifyOk = false
    vm.verifyForgotPasswordOtp(cloudMobile, "654321") { ok, _ -> cloudVerifyOk = ok }
    advanceUntilIdle()
    assertTrue(cloudVerifyOk)
    assertNotNull(vm.uiState.value.forgotPasswordResetToken)

    var resetOk = false
    vm.completePasswordReset(cloudMobile, "RecoveredPass9", "RecoveredPass9") { ok, _ ->
      resetOk = ok
    }
    advanceUntilIdle()
    assertTrue(resetOk)

    val loginAfterReset = authService.loginWithPassword(cloudMobile, "RecoveredPass9")
    assertTrue(loginAfterReset is LoginResult.Success)
    val recovered = (loginAfterReset as LoginResult.Success).account
    assertEquals("firebase-old-uid-01", recovered.userId)
    assertEquals("PNP-CLOUD99", recovered.profile.userId)
    assertEquals(1250.50, recovered.previewBalanceInr, 0.01)
    assertTrue(recovered.claimedDailyReward)
  }
}
