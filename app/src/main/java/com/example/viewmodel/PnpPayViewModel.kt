package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AccountSnapshot
import com.example.data.AdminReferralReviewResult
import com.example.data.AuthAccountService
import com.example.data.AuthCrypto
import com.example.data.CoinRedeemResult
import com.example.data.CoinReversalResult
import com.example.data.DefaultAuthAccountService
import com.example.data.DefaultRewardClaimService
import com.example.data.DefaultUsdtVerificationService
import com.example.data.DefaultWalletService
import com.example.data.DepositPointsResult
import com.example.data.EngineResult
import com.example.data.HttpPaymentProviderVerifier
import com.example.data.InMemoryAuthDatabaseBackend
import com.example.data.LoginResult
import com.example.data.OtpPurpose
import com.example.data.OtpSendResult
import com.example.data.OtpVerifyResult
import com.example.data.PaymentProviderVerifier
import com.example.data.PersistedAuthDatabaseBackend
import com.example.data.PnpPreferencesRepository
import com.example.data.PointsRedeemResult
import com.example.data.ProfilePhotoStorage
import com.example.data.ProofImageStorage
import com.example.data.PurchaseCoinsResult
import com.example.data.ReferralDepositProgressResult
import com.example.data.ReferralLinkResult
import com.example.data.RegisterResult
import com.example.data.ResetPasswordResult
import com.example.data.RewardClaimResult
import com.example.data.RewardClaimService
import com.example.data.TeamResetResult
import com.example.data.UnconfiguredSmsOtpGateway
import com.example.data.UsdtVerificationResult
import com.example.data.UsdtVerificationService
import com.example.data.WalletDepositResult
import com.example.data.WalletDepositVerifyResult
import com.example.data.WalletLoadResult
import com.example.data.WalletPayoutResult
import com.example.data.WalletService
import com.example.data.WalletUpiMutationResult
import com.example.data.WithdrawalRefundResult
import com.example.data.WithdrawalReserveResult
import com.example.data.applyCoinRedemptionToSnapshot
import com.example.data.applyPointsRedemptionToSnapshot
import com.example.data.applyPurchaseRefundToSnapshot
import com.example.data.applyTeamResetToSnapshot
import com.example.data.applyVerifiedDepositPointsToSnapshot
import com.example.data.applyVerifiedPurchaseCoinsToSnapshot
import com.example.data.applyWithdrawalRefundToSnapshot
import com.example.data.applyWithdrawalReserveToSnapshot
import com.example.firebase.FirestoreSyncState
import com.example.firebase.FirestoreUserAccount
import com.example.firebase.PhoneAuthGateway
import com.example.firebase.PhoneOtpSendOutcome
import com.example.firebase.PhoneOtpVerifyOutcome
import com.example.firebase.PnpFirestoreRepository
import com.example.firebase.PnpMarketplaceFirestoreRepository
import com.example.model.AccountRole
import com.example.model.AdminOrderSearchResult
import com.example.model.AdminReferralFilter
import com.example.model.AppConfiguration
import com.example.model.AppLanguage
import com.example.model.BankAccountVerificationStatus
import com.example.model.BuyOrderRecord
import com.example.model.BuyOrderStatus
import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.CURRENT_STATS_BASELINE_VERSION
import com.example.model.CashbackCategory
import com.example.model.CashbackOffer
import com.example.model.CurrencyType
import com.example.model.DemoMessage
import com.example.model.DemoOrder
import com.example.model.DemoTransaction
import com.example.model.MAXIMUM_USDT_DEPOSIT
import com.example.model.MAXIMUM_USDT_DEPOSIT_ERROR
import com.example.model.MINIMUM_USDT_DEPOSIT
import com.example.model.MINIMUM_USDT_DEPOSIT_ERROR
import com.example.model.MINIMUM_WITHDRAWAL_ERROR
import com.example.model.MIN_REDEEMABLE_COINS
import com.example.model.MIN_REDEEMABLE_POINTS
import com.example.model.ManualWithdrawalMethod
import com.example.model.NEW_USER_REGISTRATION_CASHBACK_INR
import com.example.model.OFFLINE_ERROR_MESSAGE
import com.example.model.OrderIdGenerator
import com.example.model.OrderStatus
import com.example.model.OrderStatusHistoryEntry
import com.example.model.PRIMARY_ADMIN_EMAIL
import com.example.model.PaymentSectionOrder
import com.example.model.PendingReferralAttribution
import com.example.model.PnpUiState
import com.example.model.PromoBanner
import com.example.model.REFERRAL_BONUS_INR
import com.example.model.REGISTRATION_CASHBACK_TITLE
import com.example.model.REGISTRATION_OTP_REQUIRED
import com.example.model.ReferralAttributionSource
import com.example.model.ReferralRecord
import com.example.model.ReferralStatus
import com.example.model.RewardHistoryRecord
import com.example.model.RewardType
import com.example.model.ScoreRecord
import com.example.model.TEAM_B_COMMISSION_RATE_PERCENT
import com.example.model.TeamMember
import com.example.model.TeamStats
import com.example.model.TransactionTab
import com.example.model.TutorialItem
import com.example.model.TxStatus
import com.example.model.USDT_CONFIGURED_RATE_LABEL
import com.example.model.USDT_PAYMENT_WINDOW_SECONDS
import com.example.model.USDT_REVIEW_WINDOW_MILLIS
import com.example.model.UpiAccount
import com.example.model.UpiProvider
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtNetwork
import com.example.model.UserProfile
import com.example.model.UserUsdtWallet
import com.example.model.WalletTransactionRecord
import com.example.model.WalletTxType
import com.example.model.WithdrawalMethodOption
import com.example.model.WithdrawalRecord
import com.example.model.WithdrawalStatusStage
import com.example.model.WithdrawalValidationResult
import com.example.model.calculateCashbackReward
import com.example.model.calculateCoinRedemptionInr
import com.example.model.calculatePurchaseCoins
import com.example.model.calculateRedemptionInr
import com.example.model.computeQualifyingFirstDepositBonus
import com.example.model.convertInrToUsdt
import com.example.model.convertUsdtToInr
import com.example.model.deduplicateTransactionsByOrderCode
import com.example.model.generateEasyMathPuzzle
import com.example.model.getAssignedBankAccountForOrderAmount
import com.example.model.getAssignedBankAccountForOrderIndex
import com.example.model.getAssignedBankAccountForPaymentOrder
import com.example.model.isCashbackOrderRecord
import com.example.model.isLegacyDemoBankAccount
import com.example.model.isValidUsdtWithdrawalAddress
import com.example.model.isValidWithdrawalAmount
import com.example.model.normalizeInvitationLink
import com.example.model.normalizeReferralCode
import com.example.model.registrationCashbackOrderCode
import com.example.model.registrationCashbackTxId
import com.example.model.registrationCashbackWalletTxId
import com.example.model.resolveEnabledWithdrawalWallet
import com.example.model.resolveOrderPayoutDisplay
import com.example.model.resolveVerifiedUserPayoutDetails
import com.example.model.upsertTransactionInList
import com.example.model.validateWithdrawalRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlin.math.roundToInt
import com.example.firebase.AccountRecoveryNotFoundException
import com.example.firebase.AccountRecoveryUnavailableException
import com.example.firebase.IdentityConflictException
import com.example.firebase.LinkedSubcollectionHistory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

class PnpPayViewModel(
  private val prefsRepository: PnpPreferencesRepository? = null,
  private val usdtVerificationService: UsdtVerificationService = DefaultUsdtVerificationService(),
  private val rewardClaimService: RewardClaimService = DefaultRewardClaimService(),
  private val enableCountdownTicker: Boolean = true,
  authAccountService: AuthAccountService? = null,
  private val walletService: WalletService = DefaultWalletService(),
  private val nowMillis: () -> Long = { System.currentTimeMillis() },
  private val firestoreRepo: PnpFirestoreRepository? = null,
  private val marketplaceRepo: PnpMarketplaceFirestoreRepository? = null,
  private val proofImageStorage: ProofImageStorage? = null,
  private val providerVerifier: PaymentProviderVerifier =
    HttpPaymentProviderVerifier(BuildConfig.AUTH_API_BASE_URL),
  private val orderScreenshotSaver: (suspend (String, Uri, Long) -> ProofImageStorage.SaveProofResult)? = null,
  connectivityFlow: StateFlow<Boolean>? = null,
  private val phoneAuthGateway: PhoneAuthGateway? = null,
  private val firebaseAuthProvider: (() -> FirebaseAuth?)? = null,
) : ViewModel() {

  private val authService: AuthAccountService =
    authAccountService
      ?: DefaultAuthAccountService(
        database =
          if (prefsRepository != null) PersistedAuthDatabaseBackend(prefsRepository)
          else InMemoryAuthDatabaseBackend(),
        smsGateway = UnconfiguredSmsOtpGateway(),
        backendBaseUrl = BuildConfig.AUTH_API_BASE_URL,
        idTokenProvider = {
          runCatching { currentFirebaseAuth()?.currentUser?.getIdToken(false)?.await()?.token }.getOrNull()
        },
      )

  private fun currentFirebaseAuth(): FirebaseAuth? =
    firebaseAuthProvider?.invoke() ?: runCatching { Firebase.auth }.getOrNull()

  private fun effectiveSmsOtpConfigured(): Boolean =
    authService.isSmsOtpConfigured || (phoneAuthGateway?.isConfigured == true)

  private fun defaultOtpGuidanceMessage(): String? =
    if (effectiveSmsOtpConfigured()) null else authService.smsConfigurationGuidance

  private val _uiState =
    MutableStateFlow(
      createInitialState().copy(
        isSmsOtpConfigured = effectiveSmsOtpConfigured(),
        isWalletBackendConfigured = walletService.isBackendConfigured,
        otpStatusMessage = defaultOtpGuidanceMessage(),
        isOnline = connectivityFlow?.value ?: true,
      )
    )
  val uiState: StateFlow<PnpUiState> = _uiState.asStateFlow()
  private val idSeq = java.util.concurrent.atomic.AtomicLong(1L)
  private val authSyncMutex = Mutex()
  private val pointsMutex = Mutex()
  private val redemptionMutex = Mutex()
  private val withdrawalMutex = Mutex()
  private val usdtSubmitMutex = Mutex()
  private val inrOrderMutex = Mutex()
  private var firestoreSyncJob: Job? = null
  private var activeFirebaseUid: String? = null
  @Volatile private var pendingExternalPhoneFlowMobile: String? = null
  @Volatile private var pendingRecoveryCloudSnapshot: AccountSnapshot? = null
  @Volatile private var activeAccountCreatedAtEpochMs: Long = 0L

  private val marketplaceCoordinator =
    MarketplaceCoordinator(
      authService = authService,
      uiState = _uiState,
      marketplaceRepo = marketplaceRepo,
      proofImageStorage = proofImageStorage,
      providerVerifier = providerVerifier,
      nowMillis = nowMillis,
      hasFirebaseSession = { hasActiveFirebaseSession() },
      onPersistActiveUser = { persistCurrentAccountSnapshot() },
      onVerifiedDepositCredited = { creditedUid, depositId, verifiedAmountInr ->
        recordVerifiedDepositForReferralForUser(
          referredUserId = creditedUid,
          depositTxId = depositId,
          depositAmountInr = verifiedAmountInr,
        )
      },
    )

  init {
    if (connectivityFlow != null) {
      observeConnectivity(connectivityFlow)
    }
    if (phoneAuthGateway != null) {
      viewModelScope.launch {
        phoneAuthGateway.autoVerificationEvents.collect { event ->
          if (event != null) {
            _uiState.update { state ->
              if (
                state.otpTargetMobile == event.mobile &&
                  state.otpPurpose == event.purpose.apiValue
              ) {
                state.copy(
                  otpStatusMessage = event.message,
                  autoVerifiedOtpCode =
                    event.smsCode?.takeIf { it.isNotBlank() } ?: state.autoVerifiedOtpCode,
                  isPhoneAutoVerified = true,
                )
              } else {
                state
              }
            }
          }
        }
      }
    }
    if (enableCountdownTicker) {
      startOrderCountdownTicker()
    }
    observePreferences()
    viewModelScope.launch {
      marketplaceCoordinator.hydrateFromLocalStore()
    }
  }

  private fun isNetworkOnline(): Boolean = _uiState.value.isOnline

  private inline fun requireOnline(onOffline: (String) -> Unit): Boolean {
    if (!isNetworkOnline()) {
      onOffline(OFFLINE_ERROR_MESSAGE)
      return false
    }
    return true
  }

  private fun observeConnectivity(flow: StateFlow<Boolean>) {
    var wasOnline = flow.value
    _uiState.update { it.copy(isOnline = wasOnline) }
    viewModelScope.launch {
      flow.collect { online ->
        val reconnected = !wasOnline && online
        wasOnline = online
        _uiState.update { it.copy(isOnline = online) }
        if (reconnected) {
          val curState = _uiState.value
          if (curState.isAuthenticated) {
            val currentUser = currentFirebaseAuth()?.currentUser
            if (firestoreRepo != null && currentUser != null) {
              onFirebaseUserAuthenticated(currentUser)
            }
            if (curState.activeUserId.isNotBlank()) {
              refreshWallet()
              refreshReferralRecordsLocked(curState.activeUserId)
            }
          }
        }
      }
    }
  }

  private fun hasActiveFirebaseSession(): Boolean =
    firestoreRepo != null && currentFirebaseAuth()?.currentUser != null

  fun detachFirebaseListeners() {
    firestoreSyncJob?.cancel()
    firestoreSyncJob = null
    activeFirebaseUid = null
  }

  fun onFirebaseUserAuthenticated(
    user: FirebaseUser,
    preferredSeedSnapshot: AccountSnapshot? = null,
    allowCreateNewAccount: Boolean? = null,
  ) {
    val repo = firestoreRepo ?: return
    val currentUid = currentFirebaseAuth()?.currentUser?.uid
    if (currentUid != user.uid) return
    if (preferredSeedSnapshot == null && pendingExternalPhoneFlowMobile != null) return
    if (
      activeFirebaseUid == user.uid &&
        (firestoreSyncJob?.isActive == true || _uiState.value.authLoading) &&
        preferredSeedSnapshot == null
    ) {
      return
    }

    firestoreSyncJob =
      viewModelScope.launch {
        authenticateFirebaseUserInternal(
          repo = repo,
          user = user,
          preferredSeedSnapshot = preferredSeedSnapshot,
          allowCreateNewAccount = allowCreateNewAccount,
        )
      }
  }

  private suspend fun collectRecoveryCandidateUids(
    user: FirebaseUser,
    mobileHint: String?,
    preferredSeedSnapshot: AccountSnapshot?,
  ): List<String> {
    val normalizedTargetMobile =
      mobileHint?.trim()?.takeIf { it.isNotEmpty() }?.let { AuthCrypto.normalizeMobileNumber(it) ?: it }
    val normalizedEmail = user.email?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
    val legacy = runCatching { prefsRepository?.readLegacyFlatAccountData() }.getOrNull()
    val legacyMobileNorm =
      legacy?.registeredMobile?.trim()?.takeIf { it.isNotEmpty() }
        ?.let { AuthCrypto.normalizeMobileNumber(it) ?: it }
    val localSnapshots = runCatching { authService.listAccountSnapshots() }.getOrElse { emptyList() }
    val localByMobile =
      normalizedTargetMobile?.let { runCatching { authService.getAccountSnapshotByMobile(it) }.getOrNull() }

    val matchingLocalUids =
      localSnapshots
        .filter { snap ->
          val snapMobileNorm =
            snap.normalizedMobile.trim().takeIf { it.isNotEmpty() }
              ?.let { AuthCrypto.normalizeMobileNumber(it) ?: it }
          (normalizedTargetMobile != null && snapMobileNorm == normalizedTargetMobile) ||
            (normalizedEmail != null && snap.userId == user.uid)
        }
        .map { it.userId }

    return (
      listOfNotNull(
        preferredSeedSnapshot?.userId,
        localByMobile?.userId,
        legacy?.activeUserId?.takeIf {
          normalizedTargetMobile == null || legacyMobileNorm == normalizedTargetMobile
        },
      ) + matchingLocalUids
    )
      .map { it.trim() }
      .filter { it.isNotEmpty() && it != user.uid && !it.startsWith("PNP-") }
      .distinct()
  }

  private suspend fun authenticateFirebaseUserInternal(
    repo: PnpFirestoreRepository,
    user: FirebaseUser,
    preferredSeedSnapshot: AccountSnapshot? = null,
    allowCreateNewAccount: Boolean? = null,
  ): Result<FirestoreUserAccount> = authSyncMutex.withLock {
    val currentUid = currentFirebaseAuth()?.currentUser?.uid
    if (currentUid != user.uid) {
      return@withLock Result.failure(IllegalStateException("Authenticated Firebase session changed."))
    }
    if (activeFirebaseUid == user.uid && _uiState.value.isAuthenticated && preferredSeedSnapshot == null) {
      val currentProfile = _uiState.value.profile
      return@withLock Result.success(
        FirestoreUserAccount(
          uid = user.uid,
          displayName = currentProfile.displayName,
          email = user.email,
          mobileNumber = _uiState.value.registeredMobile.takeIf { it.isNotBlank() },
          pnpAccountId = currentProfile.userId,
        )
      )
    }

    activeFirebaseUid = user.uid
    _uiState.update { it.copy(authLoading = true, authErrorMessage = null, adminEmail = user.email) }

    val isPhoneProvider =
      user.providerData.any { it.providerId == "phone" } ||
        (!user.phoneNumber.isNullOrBlank() && user.email.isNullOrBlank())
    val isGoogleProvider =
      user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID } ||
        (!user.email.isNullOrBlank() && !isPhoneProvider)
    val effectiveAllowCreate = allowCreateNewAccount ?: (isGoogleProvider && !isPhoneProvider)

    val seedDisplayName =
      user.displayName?.trim()?.takeIf { it.isNotEmpty() }
        ?: user.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
        ?: "PNP Member"
    val isPrimaryAdmin = user.email?.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true) == true
    val localByPhone =
      user.phoneNumber?.trim()?.takeIf { it.isNotEmpty() }
        ?.let { authService.getAccountSnapshotByMobile(it) }
    val candidateMobile =
      preferredSeedSnapshot?.normalizedMobile?.takeIf { it.isNotBlank() }
        ?: localByPhone?.normalizedMobile?.takeIf { it.isNotBlank() }
        ?: user.phoneNumber.orEmpty()
    val candidateUids =
      collectRecoveryCandidateUids(
        user = user,
        mobileHint = candidateMobile,
        preferredSeedSnapshot = preferredSeedSnapshot,
      )

    val resolvedSeed =
      when {
        preferredSeedSnapshot != null ->
          if (isPrimaryAdmin) preferredSeedSnapshot.copy(role = AccountRole.OWNER) else preferredSeedSnapshot
        localByPhone != null ->
          if (isPrimaryAdmin) localByPhone.copy(role = AccountRole.OWNER) else localByPhone
        effectiveAllowCreate -> {
          val generatedPnpId = AuthCrypto.generatePermanentUserId()
          val baseSeed =
            com.example.data.DefaultAccountProvisioner.createNewAccountSnapshot(
              userId = user.uid,
              displayName = seedDisplayName,
              normalizedMobile = candidateMobile,
              referralCode = "",
              nowEpochMs = nowMillis(),
              grantRegistrationCashback = false,
            ).let { snap ->
              snap.copy(profile = snap.profile.copy(userId = generatedPnpId))
            }
          if (isPrimaryAdmin) baseSeed.copy(role = AccountRole.OWNER) else baseSeed
        }
        else -> {
          // Recovery-only descriptor: never invent a fresh permanent PNP ID during login recovery.
          AccountSnapshot(
            userId = user.uid,
            normalizedMobile = candidateMobile,
            role = if (isPrimaryAdmin) AccountRole.OWNER else AccountRole.USER,
            profile =
              UserProfile(
                userId = "",
                displayName = seedDisplayName,
              ),
          )
        }
      }

    val idToken = runCatching { user.getIdToken(false).await()?.token }.getOrNull()
    val initResult =
      repo.resolveOrRecoverUserAccount(
        snapshot = resolvedSeed,
        email = user.email,
        backendBaseUrl = BuildConfig.AUTH_API_BASE_URL,
        idToken = idToken,
        allowCreateNewAccount = effectiveAllowCreate,
        candidateUids = candidateUids,
      )
    if (initResult.isFailure) {
      val err = initResult.exceptionOrNull() ?: IllegalStateException("Unable to load PNP Pay cloud account.")
      runCatching { Log.e("Auth", "Firestore user resolution/recovery failed for uid=${user.uid}", err) }
      activeFirebaseUid = null
      val friendlyError =
        when (err) {
          is IdentityConflictException -> err.message ?: "Account identity conflict detected."
          is AccountRecoveryNotFoundException ->
            err.message ?: "No existing PNP Pay account found for this number or email. Please create a new account first."
          is AccountRecoveryUnavailableException ->
            err.message ?: "Unable to verify cloud account recovery right now. Please check your connection and retry."
          else ->
            "Cloud sign-in could not complete for this account: ${err.localizedMessage ?: "Please check your connection and retry."}"
        }
      prefsRepository?.saveActiveSession(null, false)
      _uiState.update {
        it.copy(
          isAuthenticated = false,
          authLoading = false,
          authErrorMessage = friendlyError,
        )
      }
      if (err is IdentityConflictException || err is AccountRecoveryNotFoundException) {
        runCatching { currentFirebaseAuth()?.signOut() }
      }
      return@withLock Result.failure(err)
    }

    val cloudAccount = initResult.getOrThrow()
    val linkedSourceUids = cloudAccount.linkedUids.filter { it.isNotBlank() && it != user.uid }
    val linkedHistory =
      if (linkedSourceUids.isNotEmpty()) {
        runCatching { repo.fetchLinkedHistoricalRecords(linkedSourceUids) }
          .getOrElse { LinkedSubcollectionHistory() }
      } else {
        LinkedSubcollectionHistory()
      }
    prefsRepository?.saveActiveSession(user.uid, true)
    applyFirestoreAccount(cloudAccount, linkedHistory)
    runCatching {
      val hydratedSnapshot = buildSnapshotFromState(_uiState.value, authService.restoreAccountByUserId(user.uid))
      authService.upsertRecoveredAccount(hydratedSnapshot)
    }
    _uiState.update { it.copy(authLoading = false, authErrorMessage = null) }

    val publishedCode =
      repo.ensureUniqueReferralCodePublished(
        invitationCode = cloudAccount.invitationCode,
        pnpAccountId = cloudAccount.pnpAccountId,
        displayName = cloudAccount.displayName,
      ).getOrNull()
    if (!publishedCode.isNullOrBlank() && publishedCode != cloudAccount.invitationCode) {
      _uiState.update { st ->
        st.copy(
          profile =
            st.profile.copy(
              invitationCode = publishedCode,
              invitationLink = normalizeInvitationLink(st.profile.invitationLink),
            )
        )
      }
    }
    val pendingAttr = _uiState.value.pendingReferralAttribution
    if (pendingAttr != null &&
      pendingAttr.referralCode.isNotBlank() &&
      cloudAccount.referredByUserId.isBlank()
    ) {
      val linked =
        repo.linkReferralByCode(
          rawReferralCode = pendingAttr.referralCode,
          referredPnpId = cloudAccount.pnpAccountId.ifBlank { user.uid },
          referredDisplayName = cloudAccount.displayName.ifBlank { seedDisplayName },
          referralDate = currentTimestampLabel(),
          attributionSource = pendingAttr.source,
          apkDownloaded = pendingAttr.apkDownloaded,
        )
      linked.getOrNull()?.let { rec ->
        repo.markUserReferredBy(
          referrerUid = rec.referrerUserId,
          referrerCode = rec.referrerCode,
        )
        _uiState.update {
          it.copy(
            pendingReferralAttribution = null,
            showReferralLandingOnOpen = false,
          )
        }
        prefsRepository?.savePendingReferralAttribution(null)
      }
    }

    val mRepo = marketplaceRepo
    val resolvedAdminRole = mRepo?.resolveAdminRole(user.uid)
    val effectiveRole =
      when {
        isPrimaryAdmin || resolvedAdminRole == AccountRole.OWNER -> AccountRole.OWNER
        resolvedAdminRole == AccountRole.ADMIN -> AccountRole.ADMIN
        else -> AccountRole.USER
      }
    val isAdmin = effectiveRole == AccountRole.OWNER || effectiveRole == AccountRole.ADMIN
    _uiState.update { cur ->
      cur.copy(
        accountRole = effectiveRole,
        adminEmail = if (isAdmin) (user.email ?: if (effectiveRole == AccountRole.OWNER) PRIMARY_ADMIN_EMAIL else null) else null,
      )
    }

    val scope = viewModelScope
    firestoreSyncJob =
      scope.launch {
        launch {
          repo.observeUserAccount(user.uid).collect { syncState ->
            if (syncState is FirestoreSyncState.Success && syncState.data != null) {
              applyFirestoreAccount(syncState.data)
            }
          }
        }
        launch {
          repo.observeMyReferrals(user.uid).collect { myRefs ->
            _uiState.update { it.copy(referralRecords = myRefs) }
            myRefs
              .filter {
                it.status == ReferralStatus.QUALIFIED &&
                  it.complianceVerified &&
                  !it.suspiciousFlag &&
                  !it.bonusCredited &&
                  it.referralId !in _uiState.value.processedReferralBonusIds
              }
              .forEach { qualified ->
                repo.settleQualifiedReferralBonusAtomically(
                  referralId = qualified.referralId,
                  createdAtLabel = currentTimestampLabel(),
                )
              }
          }
        }
        launch {
          repo.observeMyReferralBonuses(user.uid).collect { myBonuses ->
            _uiState.update { cur ->
              cur.copy(
                referralBonusTransactions = myBonuses,
                processedReferralBonusIds = cur.processedReferralBonusIds + myBonuses.map { it.referralId },
              )
            }
          }
        }
        if (isAdmin) {
          launch {
            repo.observeAllReferralsForAdmin().collect { allRefs ->
              _uiState.update { it.copy(allReferralRecordsForAdmin = allRefs) }
            }
          }
          launch {
            repo.observeAllReferralBonusesForAdmin().collect { allBonuses ->
              _uiState.update { cur ->
                if (allBonuses.isEmpty()) cur
                else cur.copy(referralBonusTransactions = (cur.referralBonusTransactions + allBonuses).distinctBy { it.bonusTxId })
              }
            }
          }
          launch {
            repo.observeAllRewardHistoryForAdmin().collect { allRewards ->
              _uiState.update { cur ->
                cur.copy(
                  allRewardHistoryForAdmin =
                    (allRewards + cur.allRewardHistoryForAdmin).distinctBy { it.rewardTxId }
                      .sortedByDescending { it.createdAtEpochMs }
                )
              }
            }
          }
          launch {
            repo.observeAllOrderRecordsForAdmin().collect { cloudOrderRecords ->
              _uiState.update { cur ->
                val merged = cur.orderRecords.toMutableMap()
                cloudOrderRecords.forEach { rec ->
                  val existing = merged[rec.orderCode]
                  if (existing == null || rec.updatedAtEpochMs >= existing.updatedAtEpochMs) {
                    merged[rec.orderCode] = rec
                  }
                }
                cur.copy(orderRecords = merged)
              }
            }
          }
        }
        launch {
          repo.observeOrders(user.uid).catch { }.collect { cloudOrders ->
            val merged = (cloudOrders + linkedHistory.orders).distinctBy { it.orderCode }
            val sanitizedOrders =
              merged.mapIndexed { idx, ord -> sanitizeOrderBankDetails(ord, fallbackIndex = idx) }
            _uiState.update { st ->
              st.copy(
                orders = sanitizedOrders,
                activeOrderIndex = st.activeOrderIndex.coerceIn(0, (sanitizedOrders.size - 1).coerceAtLeast(0)),
              )
            }
            runCatching { authService.upsertRecoveredAccount(buildSnapshotFromState(_uiState.value)) }
          }
        }
        launch {
          repo.observeUsdtDeposits(user.uid).catch { }.collect { cloudDeposits ->
            val merged =
              (cloudDeposits + linkedHistory.usdtDeposits)
                .distinctBy { it.orderCode.ifBlank { it.id } }
            _uiState.update { it.copy(usdtDeposits = merged) }
            runCatching { authService.upsertRecoveredAccount(buildSnapshotFromState(_uiState.value)) }
          }
        }
        launch {
          repo.observeWithdrawals(user.uid).catch { }.collect { cloudWithdrawals ->
            val merged = (cloudWithdrawals + linkedHistory.withdrawals).distinctBy { it.requestId }
            _uiState.update { it.copy(withdrawalRequests = merged) }
            runCatching { authService.upsertRecoveredAccount(buildSnapshotFromState(_uiState.value)) }
          }
        }
        launch {
          repo.observeTransactions(user.uid).catch { }.collect { cloudTxs ->
            val merged =
              deduplicateTransactionsByOrderCode(
                (cloudTxs + linkedHistory.transactions).distinctBy { it.id.ifBlank { it.orderCode } }
              )
            _uiState.update { it.copy(transactions = merged) }
            runCatching { authService.upsertRecoveredAccount(buildSnapshotFromState(_uiState.value)) }
          }
        }
        launch {
          repo.observeUserUsdtWallets(user.uid).catch { }.collect { cloudUsdtWallets ->
            val merged =
              (cloudUsdtWallets + linkedHistory.usdtWallets)
                .distinctBy { "${it.network.name}:${it.walletAddress.lowercase()}" }
            _uiState.update { it.copy(usdtWallets = merged) }
            runCatching { authService.upsertRecoveredAccount(buildSnapshotFromState(_uiState.value)) }
          }
        }
        launch {
          repo.observeMyRewardHistory(user.uid).catch { }.collect { myRewards ->
            _uiState.update { cur ->
              val merged = (myRewards + cur.rewardHistory).distinctBy { it.rewardTxId }
                .sortedByDescending { it.createdAtEpochMs }
              cur.copy(rewardHistory = merged)
            }
          }
        }
        launch {
          repo.observeUpiAccounts(user.uid).catch { }.collect { cloudUpis ->
            val nowMs = nowMillis()
            val mergedUpis =
              (cloudUpis + linkedHistory.upiAccounts).distinctBy { it.upiId.lowercase() }
            val normalizedUpis =
              mergedUpis.map { u -> if (u.isVerified && u.isExpired(nowMs)) u.copy(isVerified = false) else u }
            _uiState.update { cur ->
              val updated = cur.copy(upiAccounts = normalizedUpis)
              val (w, a, u) = resolveVerifiedUserPayoutDetails(updated, nowMs)
              val savedWallet =
                cur.profile.payoutWallet.trim().takeIf {
                  it.isNotBlank() && !it.equals("PNP Non-Custodial Wallet", ignoreCase = true)
                }
              updated.copy(
                profile = updated.profile.copy(payoutWallet = savedWallet ?: w, payoutAccount = a, payoutUpi = u)
              )
            }
            runCatching { authService.upsertRecoveredAccount(buildSnapshotFromState(_uiState.value)) }
          }
        }

        if (mRepo != null) {
          launch {
            mRepo.observeAppConfig().catch { }.collect { cfg ->
              marketplaceCoordinator.mergeCloudSlice { it.copy(appConfiguration = cfg) }
            }
          }
          launch {
            mRepo.observePublicOrders().catch { }.collect { list ->
              marketplaceCoordinator.mergeCloudSlice { it.copy(publicOrders = list) }
            }
          }
          launch {
            mRepo.observeUserBankAccounts(user.uid).catch { }.collect { list ->
              marketplaceCoordinator.mergeCloudSlice { st ->
                val others = st.bankAccounts.filterNot { it.userId == user.uid }
                st.copy(bankAccounts = list + others)
              }
            }
          }
          launch {
            mRepo.observeUserUpiDetails(user.uid).catch { }.collect { list ->
              marketplaceCoordinator.mergeCloudSlice { st ->
                val others = st.upiDetails.filterNot { it.userId == user.uid }
                st.copy(upiDetails = list + others)
              }
            }
          }
          if (isAdmin) {
            launch {
              mRepo.observeAllDepositsForAdmin().catch { }.collect { list ->
                marketplaceCoordinator.mergeCloudSlice { it.copy(depositRequests = list) }
              }
            }
            launch {
              mRepo.observeAllWithdrawalsForAdmin().catch { }.collect { list ->
                marketplaceCoordinator.mergeCloudSlice { it.copy(managedWithdrawals = list) }
              }
            }
            launch {
              mRepo.observeAllPaymentTransactionsForAdmin().catch { }.collect { list ->
                marketplaceCoordinator.mergeCloudSlice { it.copy(orderPaymentTransactions = list) }
              }
            }
            launch {
              mRepo.observeAllLedgerForAdmin().catch { }.collect { list ->
                marketplaceCoordinator.mergeCloudSlice { it.copy(walletLedger = list) }
              }
            }
            launch {
              mRepo.observeAdminApprovals().catch { }.collect { list ->
                marketplaceCoordinator.mergeCloudSlice { it.copy(adminApprovals = list) }
              }
            }
            launch {
              mRepo.observeAuditLogs().catch { }.collect { list ->
                marketplaceCoordinator.mergeCloudSlice { it.copy(auditLogs = list) }
              }
            }
            launch {
              mRepo.observeProviderEvents().catch { }.collect { list ->
                marketplaceCoordinator.mergeCloudSlice { it.copy(paymentProviderEvents = list) }
              }
            }
            launch {
              mRepo.observePlatformUsersForAdmin().catch { }.collect { users ->
                _uiState.update { it.copy(userDirectory = users) }
              }
            }
          } else {
            launch {
              mRepo.observeUserDeposits(user.uid).catch { }.collect { list ->
                marketplaceCoordinator.mergeCloudSlice { st ->
                  val others = st.depositRequests.filterNot { it.userId == user.uid }
                  st.copy(depositRequests = list + others)
                }
              }
            }
            launch {
              mRepo.observeUserWithdrawals(user.uid).catch { }.collect { list ->
                marketplaceCoordinator.mergeCloudSlice { st ->
                  val others = st.managedWithdrawals.filterNot { it.userId == user.uid }
                  st.copy(managedWithdrawals = list + others)
                }
              }
            }
            launch {
              mRepo.observeUserPaymentTransactions(user.uid).catch { }.collect { list ->
                marketplaceCoordinator.mergeCloudSlice { st ->
                  val others = st.orderPaymentTransactions.filterNot { it.payerUserId == user.uid }
                  st.copy(orderPaymentTransactions = list + others)
                }
              }
            }
            launch {
              mRepo.observeUserLedger(user.uid).catch { }.collect { list ->
                marketplaceCoordinator.mergeCloudSlice { st ->
                  val others = st.walletLedger.filterNot { it.userId == user.uid }
                  st.copy(walletLedger = list + others)
                }
              }
            }
          }
        }
      }
    return@withLock Result.success(cloudAccount)
  }

  private fun applyFirestoreAccount(
    doc: FirestoreUserAccount,
    linkedHistory: LinkedSubcollectionHistory? = null,
  ) {
    doc.createdAt?.toDate()?.time?.takeIf { it > 0L }?.let { ts ->
      activeAccountCreatedAtEpochMs =
        if (activeAccountCreatedAtEpochMs > 0L) minOf(activeAccountCreatedAtEpochMs, ts) else ts
    }
    var syncedSnapshot: AccountSnapshot? = null
    _uiState.update { current ->
      val parsedCurrency =
        CurrencyType.entries.firstOrNull { it.name == doc.preferredCurrency } ?: current.preferredCurrency
      val parsedNetwork =
        UsdtNetwork.entries.firstOrNull { it.name == doc.selectedUsdtNetwork } ?: current.selectedUsdtNetwork
      val effectiveUid = doc.uid.ifBlank { current.activeUserId }
      val normalizedDocMobile =
        doc.mobileNumber?.trim()?.takeIf { it.isNotEmpty() }
          ?.let { AuthCrypto.normalizeMobileNumber(it) ?: it }
      val wtxId = registrationCashbackWalletTxId(effectiveUid)
      val txId = registrationCashbackTxId(effectiveUid)
      val dateLabel = currentTimestampLabel()
      val nowMs = nowMillis()
      val nextWalletTxs =
        if (doc.registrationCashbackCredited && effectiveUid.isNotBlank() && current.walletTransactions.none { it.id == wtxId }) {
          current.walletTransactions +
            WalletTransactionRecord(
              id = wtxId,
              type = WalletTxType.DEPOSIT,
              amount = NEW_USER_REGISTRATION_CASHBACK_INR,
              status = TxStatus.SUCCESS,
              createdAt = dateLabel,
              note = "$REGISTRATION_CASHBACK_TITLE (₹200)",
              createdAtEpochMs = nowMs,
            )
        } else {
          current.walletTransactions
        }
      val cashbackOrderCode = registrationCashbackOrderCode(effectiveUid)
      val baseTxs =
        if (linkedHistory != null && linkedHistory.transactions.isNotEmpty()) {
          (current.transactions + linkedHistory.transactions).distinctBy { it.id.ifBlank { it.orderCode } }
        } else {
          current.transactions
        }
      val nextTxs =
        if (doc.registrationCashbackCredited && effectiveUid.isNotBlank() &&
          baseTxs.none { it.id == txId || it.orderCode == cashbackOrderCode }
        ) {
          upsertTransactionInList(
            baseTxs,
            DemoTransaction(
              id = txId,
              orderCode = cashbackOrderCode,
              title = REGISTRATION_CASHBACK_TITLE,
              tab = TransactionTab.RECEIVE,
              currency = CurrencyType.INR,
              amount = NEW_USER_REGISTRATION_CASHBACK_INR,
              rewardAmount = 0.0,
              date = dateLabel,
              status = TxStatus.SUCCESS,
              createdAtEpochMs = nowMs,
              isCashbackOrder = false,
              updatedAtEpochMs = nowMs,
            ),
          )
        } else {
          deduplicateTransactionsByOrderCode(baseTxs)
        }
      val mergedOrders =
        if (linkedHistory != null && linkedHistory.orders.isNotEmpty()) {
          (current.orders + linkedHistory.orders)
            .distinctBy { it.orderCode }
            .mapIndexed { idx, ord -> sanitizeOrderBankDetails(ord, fallbackIndex = idx) }
        } else {
          current.orders
        }
      val mergedWithdrawals =
        if (linkedHistory != null && linkedHistory.withdrawals.isNotEmpty()) {
          (current.withdrawalRequests + linkedHistory.withdrawals).distinctBy { it.requestId }
        } else {
          current.withdrawalRequests
        }
      val mergedDeposits =
        if (linkedHistory != null && linkedHistory.usdtDeposits.isNotEmpty()) {
          (current.usdtDeposits + linkedHistory.usdtDeposits).distinctBy { it.orderCode.ifBlank { it.id } }
        } else {
          current.usdtDeposits
        }
      val mergedUpis =
        if (linkedHistory != null && linkedHistory.upiAccounts.isNotEmpty()) {
          (current.upiAccounts + linkedHistory.upiAccounts).distinctBy { it.upiId.lowercase() }
        } else {
          current.upiAccounts
        }
      val mergedUsdtWallets =
        if (linkedHistory != null && linkedHistory.usdtWallets.isNotEmpty()) {
          (current.usdtWallets + linkedHistory.usdtWallets)
            .distinctBy { "${it.network.name}:${it.walletAddress.lowercase()}" }
        } else {
          current.usdtWallets
        }
      val cleanDocPayoutWallet =
        doc.payoutWallet.trim().takeIf {
          it.isNotBlank() && !it.equals("PNP Non-Custodial Wallet", ignoreCase = true)
        }.orEmpty()
      val cleanDocPayoutAccount =
        doc.payoutAccount.trim().takeIf {
          it.isNotBlank() && !it.startsWith("ACCT-", ignoreCase = true)
        }.orEmpty()
      val cleanDocPayoutUpi =
        doc.payoutUpi.trim().takeIf {
          it.isNotBlank() && !it.endsWith("@pnpupi", ignoreCase = true)
        }.orEmpty()
      val regRewardId = "reward_reg_cb_$effectiveUid"
      val nextRewardHistory =
        if (doc.registrationCashbackCredited && effectiveUid.isNotBlank() &&
          current.rewardHistory.none { it.rewardTxId == regRewardId }
        ) {
          (
            listOf(
              RewardHistoryRecord(
                id = regRewardId,
                rewardTxId = regRewardId,
                userId = effectiveUid,
                userName = doc.displayName.ifBlank { current.profile.displayName.ifBlank { "PNP Member" } },
                amountInr = NEW_USER_REGISTRATION_CASHBACK_INR,
                rewardDateTime = dateLabel,
                createdAtEpochMs = nowMs,
                rewardType = "Registration Cashback",
                status = "Credited",
                note = "₹200 New User Registration Cashback",
              )
            ) + current.rewardHistory
          ).distinctBy { it.rewardTxId }
        } else {
          current.rewardHistory
        }
      val baseUpdated =
        current.copy(
          isAuthenticated = true,
          activeUserId = effectiveUid,
          registeredMobile = normalizedDocMobile ?: current.registeredMobile,
          referredByUserId = doc.referredByUserId.ifBlank { current.referredByUserId },
          referredByCode = doc.referredByCode.ifBlank { current.referredByCode },
          accountFrozen = doc.accountFrozen,
          reservedWithdrawalInr = doc.reservedWithdrawalInr,
          profile =
            current.profile.copy(
              userId = doc.pnpAccountId.ifBlank { doc.uid },
              displayName = doc.displayName.ifBlank { current.profile.displayName },
              tierLabel = doc.tierLabel.ifBlank { current.profile.tierLabel },
              invitationCode = doc.invitationCode.ifBlank { current.profile.invitationCode },
              invitationLink = normalizeInvitationLink(doc.invitationLink),
              payoutWallet = cleanDocPayoutWallet.ifBlank { current.profile.payoutWallet },
              payoutAccount = cleanDocPayoutAccount.ifBlank { current.profile.payoutAccount },
              payoutUpi = cleanDocPayoutUpi.ifBlank { current.profile.payoutUpi },
              avatarPath = doc.avatarPath,
            ),
          preferredCurrency = parsedCurrency,
          selectedUsdtNetwork = parsedNetwork,
          scoreTier = doc.scoreTier.ifBlank { current.scoreTier },
          scoreConversionRate = doc.scoreConversionRate.takeIf { it > 0.0 } ?: current.scoreConversionRate,
          previewBalanceInr = doc.balanceInr,
          previewBalanceUsdt = doc.balanceUsdt,
          previewRewardInr = doc.previewRewardInr,
          actualPayableRewardInr = doc.actualPayableRewardInr,
          previewPendingInr = doc.previewPendingInr,
          currentScore = doc.currentScore,
          redeemedPoints = doc.redeemedPoints,
          coins = doc.coins,
          redeemedCoins = doc.redeemedCoins,
          totalDepositsInr = doc.totalDepositsInr,
          totalRedemptionsInr = doc.totalRedemptionsInr,
          totalPurchasesInr = doc.totalPurchasesInr,
          registrationBonusAwarded = doc.registrationCashbackCredited,
          lifetimeAddingInr = doc.lifetimeAddingInr,
          dailyAddingInr = doc.dailyAddingInr,
          claimedDailyReward = doc.claimedDailyReward,
          claimedLifetimeRewards = doc.claimedLifetimeRewards.toSet(),
          orders = mergedOrders,
          withdrawalRequests = mergedWithdrawals,
          usdtDeposits = mergedDeposits,
          upiAccounts = mergedUpis,
          usdtWallets = mergedUsdtWallets,
          walletTransactions = nextWalletTxs,
          transactions = nextTxs,
          rewardHistory = nextRewardHistory,
        )
      val (resolvedWallet, resolvedAccount, resolvedUpi) =
        resolveVerifiedUserPayoutDetails(baseUpdated, nowMs)
      val preferredSavedWallet =
        cleanDocPayoutWallet.ifBlank {
          baseUpdated.profile.payoutWallet.trim().takeIf {
            it.isNotBlank() && !it.equals("PNP Non-Custodial Wallet", ignoreCase = true)
          }.orEmpty()
        }
      val updated =
        baseUpdated.copy(
          profile =
            baseUpdated.profile.copy(
              payoutWallet = preferredSavedWallet.ifBlank { resolvedWallet },
              payoutAccount = resolvedAccount,
              payoutUpi = resolvedUpi,
            )
        )
      syncedSnapshot = buildSnapshotFromState(updated)
      updated
    }
    syncedSnapshot?.let { marketplaceCoordinator.syncActiveUserIntoEngine(it) }
  }

  private fun observePreferences() {
    val repo = prefsRepository ?: return
    viewModelScope.launch {
      var hasSyncedLanguage = false
      var lastObservedLanguage: AppLanguage? = null
      repo.preferencesFlow.collect { prefs ->
        if (!hasSyncedLanguage || prefs.preferredLanguage != lastObservedLanguage) {
          hasSyncedLanguage = true
          lastObservedLanguage = prefs.preferredLanguage
          if (_uiState.value.preferredLanguage != prefs.preferredLanguage) {
            _uiState.update { it.copy(preferredLanguage = prefs.preferredLanguage) }
          }
        }
        val pendingAttr = prefs.pendingReferralAttribution
        if (pendingAttr != null && pendingAttr != _uiState.value.pendingReferralAttribution) {
          _uiState.update {
            it.copy(
              pendingReferralAttribution = pendingAttr,
              showReferralLandingOnOpen = pendingAttr.apkDownloaded && !it.isAuthenticated,
            )
          }
        }
        val activeUid = prefs.activeUserId
        if (prefs.isAuthenticated && !activeUid.isNullOrBlank()) {
          if (
            firestoreRepo != null &&
              !activeUid.startsWith("PNP-") &&
              currentFirebaseAuth()?.currentUser == null
          ) {
            repo.saveActiveSession(null, false)
            return@collect
          }
          if (activeFirebaseUid == null && (_uiState.value.activeUserId != activeUid || !_uiState.value.isAuthenticated)) {
            val restored = authService.restoreAccountByUserId(activeUid)
            if (restored != null) {
              applyAccountSnapshot(restored)
              return@collect
            }
          }
        } else if (!prefs.isAuthenticated && _uiState.value.isAuthenticated && activeFirebaseUid == null) {
          _uiState.update { state ->
            createInitialState().copy(
              isAuthenticated = false,
              activeUserId = "",
              pendingReferralAttribution = pendingAttr,
              showReferralLandingOnOpen = pendingAttr?.apkDownloaded == true,
              isSmsOtpConfigured = effectiveSmsOtpConfigured(),
              isWalletBackendConfigured = walletService.isBackendConfigured,
              otpStatusMessage = defaultOtpGuidanceMessage(),
              preferredCurrency = prefs.preferredCurrency,
              preferredLanguage = prefs.preferredLanguage,
              scoreTier = prefs.preferredScoreTier,
            )
          }
        }
      }
    }
  }

  private fun reconcileOrderExpirationsInState(
    state: PnpUiState,
    nowMs: Long,
    decrementUnanchoredByOne: Boolean,
  ): Pair<PnpUiState, Boolean> {
    val hasActiveOrder = state.orders.any { it.status == OrderStatus.AWAITING_PAYMENT }
    val hasActiveUsdt =
      state.usdtDeposits.any {
        it.status == TxStatus.PENDING &&
          it.isAwaitingPayment &&
          it.paymentExpiresAtEpochMs != null
      }
    if (!hasActiveOrder && !hasActiveUsdt) {
      return state to false
    }

    val expiredOrders = ArrayList<DemoOrder>()
    val updatedOrders =
      state.orders.map { order ->
        if (order.status == OrderStatus.AWAITING_PAYMENT) {
          val expiresAt = order.paymentExpiresAtEpochMs
          if (expiresAt != null) {
            if (nowMs >= expiresAt) {
              expiredOrders.add(order)
              order.copy(expirySecondsRemaining = 0, status = OrderStatus.CANCELLED)
            } else {
              val remSec = ((expiresAt - nowMs + 999L) / 1000L).toInt().coerceAtLeast(1)
              if (remSec != order.expirySecondsRemaining) {
                order.copy(expirySecondsRemaining = remSec)
              } else {
                order
              }
            }
          } else if (decrementUnanchoredByOne) {
            if (order.expirySecondsRemaining > 1) {
              order.copy(expirySecondsRemaining = order.expirySecondsRemaining - 1)
            } else {
              expiredOrders.add(order)
              order.copy(expirySecondsRemaining = 0, status = OrderStatus.CANCELLED)
            }
          } else {
            order
          }
        } else {
          order
        }
      }

    val expiredUsdtDeposits = ArrayList<UsdtDepositRecord>()
    val updatedUsdtDeposits =
      state.usdtDeposits.map { dep ->
        val expiresAt = dep.paymentExpiresAtEpochMs
        if (
          dep.status == TxStatus.PENDING &&
            dep.isAwaitingPayment &&
            expiresAt != null &&
            nowMs >= expiresAt
        ) {
          expiredUsdtDeposits.add(dep)
          dep.copy(
            status = TxStatus.FAILED,
            isAwaitingPayment = false,
            verificationMessage = "Payment window expired after 15 minutes. Moved to Failed History.",
          )
        } else {
          dep
        }
      }

    if (expiredOrders.isEmpty() && expiredUsdtDeposits.isEmpty()) {
      return state.copy(orders = updatedOrders, usdtDeposits = updatedUsdtDeposits) to false
    }

    val nowLabel =
      java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date(nowMs))
    var pendingInr = state.previewPendingInr
    val addedTxs = ArrayList<DemoTransaction>()
    val existingFailedCodes =
      state.transactions
        .filter { it.status == TxStatus.FAILED }
        .mapTo(HashSet()) { it.orderCode }

    expiredOrders.forEach { expired ->
      pendingInr = (pendingInr - expired.inrAmount).coerceAtLeast(0.0).roundToTwoDecimals()
      if (expired.orderCode !in existingFailedCodes) {
        existingFailedCodes.add(expired.orderCode)
        addedTxs.add(
          DemoTransaction(
            id = "tx-exp-$nowMs-${idSeq.getAndIncrement()}",
            orderCode = expired.orderCode,
            title = "Expired Order (15m window ended)",
            tab = TransactionTab.PURCHASE,
            currency = CurrencyType.INR,
            amount = expired.inrAmount,
            rewardAmount = 0.0,
            date = nowLabel,
            status = TxStatus.FAILED,
            createdAtEpochMs = nowMs,
            isCashbackOrder = isCashbackOrderRecord(expired),
            updatedAtEpochMs = nowMs,
          )
        )
      }
    }

    expiredUsdtDeposits.forEach { expiredDep ->
      if (expiredDep.orderCode !in existingFailedCodes) {
        existingFailedCodes.add(expiredDep.orderCode)
        addedTxs.add(
          DemoTransaction(
            id = "tx-usdt-exp-$nowMs-${idSeq.getAndIncrement()}",
            orderCode = expiredDep.orderCode,
            title = "USDT Deposit Expired (${expiredDep.network.displayName})",
            tab = TransactionTab.RECEIVE,
            currency = CurrencyType.USDT,
            amount = expiredDep.requestedAmountUsdt,
            rewardAmount = 0.0,
            date = nowLabel,
            status = TxStatus.FAILED,
            createdAtEpochMs = nowMs,
            updatedAtEpochMs = nowMs,
          )
        )
      }
    }

    return state.copy(
      orders = updatedOrders,
      usdtDeposits = updatedUsdtDeposits,
      previewPendingInr = pendingInr,
      transactions = addedTxs.fold(state.transactions) { acc, tx -> upsertTransactionInList(acc, tx) },
    ) to true
  }

  private fun startOrderCountdownTicker() {
    viewModelScope.launch {
      while (true) {
        delay(1000L)
        val snapshot = _uiState.value
        val hasActiveOrders =
          snapshot.orders.any { it.status == OrderStatus.AWAITING_PAYMENT } ||
            snapshot.usdtDeposits.any {
              it.status == TxStatus.PENDING &&
                it.isAwaitingPayment &&
                it.paymentExpiresAtEpochMs != null
            }
        val hasActiveOtpTimers =
          snapshot.otpExpiresInSeconds > 0L || snapshot.otpResendCooldownSeconds > 0L
        if (!hasActiveOrders && !hasActiveOtpTimers) continue

        val nowMs = nowMillis()
        var expiredAny = false
        _uiState.update { state ->
          val nextOtpExpiry = (state.otpExpiresInSeconds - 1L).coerceAtLeast(0L)
          val nextResendCooldown = (state.otpResendCooldownSeconds - 1L).coerceAtLeast(0L)
          val nextOtpStatus =
            if (state.otpExpiresInSeconds > 0L && nextOtpExpiry == 0L && state.otpTargetMobile != null) {
              "OTP expired. Tap Send OTP to request a new 6-digit code."
            } else {
              state.otpStatusMessage
            }
          val timerUpdated =
            if (state.otpExpiresInSeconds > 0L || state.otpResendCooldownSeconds > 0L) {
              state.copy(
                otpExpiresInSeconds = nextOtpExpiry,
                otpResendCooldownSeconds = nextResendCooldown,
                otpStatusMessage = nextOtpStatus,
              )
            } else {
              state
            }
          if (!hasActiveOrders) {
            timerUpdated
          } else {
            val (reconciled, changed) =
              reconcileOrderExpirationsInState(
                state = timerUpdated,
                nowMs = nowMs,
                decrementUnanchoredByOne = true,
              )
            if (changed) expiredAny = true
            reconciled
          }
        }
        if (expiredAny) {
          persistCurrentAccountSnapshot()
        }
      }
    }
  }

  fun refreshLoginPuzzle() {
    _uiState.update {
      it.copy(loginPuzzle = generateEasyMathPuzzle(excludeQuestion = it.loginPuzzle.question))
    }
  }

  fun refreshRegisterPuzzle() {
    _uiState.update {
      it.copy(registerPuzzle = generateEasyMathPuzzle(excludeQuestion = it.registerPuzzle.question))
    }
  }

  fun refreshForgotPasswordPuzzle() {
    _uiState.update {
      it.copy(
        forgotPasswordPuzzle =
          generateEasyMathPuzzle(excludeQuestion = it.forgotPasswordPuzzle.question)
      )
    }
  }

  fun clearTransientOtpState() {
    pendingRecoveryCloudSnapshot = null
    _uiState.update {
      it.copy(
        otpTargetMobile = null,
        otpPurpose = null,
        otpExpiresInSeconds = 0L,
        otpResendCooldownSeconds = 0L,
        otpStatusMessage = defaultOtpGuidanceMessage(),
        autoVerifiedOtpCode = null,
        isPhoneAutoVerified = false,
        forgotPasswordResetToken = null,
        forgotPasswordVerifiedMobile = null,
      )
    }
  }

  fun checkMobileRegistered(
    fullMobile: String,
    onResult: (Boolean, String?) -> Unit,
  ) {
    if (!isNetworkOnline()) {
      onResult(false, null)
      return
    }
    val normalized = AuthCrypto.normalizeMobileNumber(fullMobile)
    if (normalized == null) {
      onResult(false, null)
      return
    }
    viewModelScope.launch {
      val exists = authService.isMobileRegistered(normalized)
      onResult(exists, normalized)
    }
  }

  fun sendAuthOtp(
    fullMobile: String,
    purpose: OtpPurpose = OtpPurpose.LOGIN,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val current = _uiState.value
    if (current.otpSendingInProgress) return
    val candidateNormalized = AuthCrypto.normalizeMobileNumber(fullMobile)
    if (
      candidateNormalized != null &&
        current.otpResendCooldownSeconds > 0L &&
        current.otpTargetMobile == candidateNormalized &&
        current.otpPurpose == purpose.apiValue
    ) {
      val waitMsg = "Please wait ${current.otpResendCooldownSeconds}s before requesting another OTP."
      _uiState.update { it.copy(otpStatusMessage = waitMsg) }
      onDone(false, waitMsg)
      return
    }
    viewModelScope.launch {
      _uiState.update { it.copy(otpSendingInProgress = true, authErrorMessage = null) }
      try {
        val gateway = phoneAuthGateway
        if (gateway != null) {
          val normalized = candidateNormalized
          if (normalized == null) {
            val msg = "Enter a valid mobile number with country code (e.g. +91XXXXXXXXXX)."
            _uiState.update { it.copy(otpStatusMessage = msg) }
            onDone(false, msg)
            return@launch
          }
          if (purpose == OtpPurpose.REGISTRATION && authService.isMobileRegistered(normalized)) {
            val msg = "This mobile number is already registered. Please log in to your existing account."
            _uiState.update { it.copy(otpStatusMessage = msg) }
            onDone(false, msg)
            return@launch
          }
          if (purpose == OtpPurpose.PASSWORD_RESET && firestoreRepo == null && !authService.isMobileRegistered(normalized)) {
            val msg = "No registered password account found for $normalized."
            _uiState.update { it.copy(otpStatusMessage = msg) }
            onDone(false, msg)
            return@launch
          }
          if (purpose == OtpPurpose.PASSWORD_RESET) {
            pendingRecoveryCloudSnapshot = null
          }
          _uiState.update {
            it.copy(
              otpTargetMobile = normalized,
              otpPurpose = purpose.apiValue,
              autoVerifiedOtpCode = null,
              isPhoneAutoVerified = false,
            )
          }
          when (val outcome = gateway.sendOtp(normalized, purpose)) {
            is PhoneOtpSendOutcome.CodeSent -> {
              _uiState.update {
                it.copy(
                  otpTargetMobile = outcome.mobile,
                  otpPurpose = outcome.purpose.apiValue,
                  otpExpiresInSeconds = outcome.expiresInSeconds,
                  otpResendCooldownSeconds = outcome.resendCooldownSeconds,
                  otpStatusMessage = outcome.message,
                )
              }
              onDone(true, outcome.message)
            }
            is PhoneOtpSendOutcome.AutoVerified -> {
              _uiState.update {
                it.copy(
                  otpTargetMobile = outcome.mobile,
                  otpPurpose = outcome.purpose.apiValue,
                  otpExpiresInSeconds = 60L,
                  otpResendCooldownSeconds = 60L,
                  otpStatusMessage = outcome.message,
                  autoVerifiedOtpCode =
                    outcome.smsCode?.takeIf { code -> code.isNotBlank() } ?: it.autoVerifiedOtpCode,
                  isPhoneAutoVerified = true,
                )
              }
              onDone(true, outcome.message)
            }
            is PhoneOtpSendOutcome.RateLimited -> {
              _uiState.update {
                it.copy(
                  otpResendCooldownSeconds = 60L,
                  otpStatusMessage = outcome.message,
                  autoVerifiedOtpCode = null,
                  isPhoneAutoVerified = false,
                )
              }
              onDone(false, outcome.message)
            }
            is PhoneOtpSendOutcome.Error -> {
              _uiState.update {
                it.copy(
                  otpExpiresInSeconds = 0L,
                  otpResendCooldownSeconds = 0L,
                  otpStatusMessage = outcome.message,
                  autoVerifiedOtpCode = null,
                  isPhoneAutoVerified = false,
                )
              }
              onDone(false, outcome.message)
            }
          }
          return@launch
        }

        when (val result = authService.requestOtp(fullMobile, purpose)) {
          is OtpSendResult.Sent -> {
            _uiState.update {
              it.copy(
                otpTargetMobile = result.mobile,
                otpPurpose = result.purpose.apiValue,
                otpExpiresInSeconds = result.expiresInSeconds,
                otpResendCooldownSeconds = result.resendCooldownSeconds,
                otpStatusMessage = result.message,
              )
            }
            onDone(true, result.message)
          }
          is OtpSendResult.NotConfigured -> {
            _uiState.update {
              it.copy(
                otpStatusMessage = result.providerGuidance,
                otpExpiresInSeconds = 0L,
                otpResendCooldownSeconds = 0L,
              )
            }
            onDone(false, result.providerGuidance)
          }
          is OtpSendResult.RateLimited -> {
            _uiState.update {
              it.copy(
                otpResendCooldownSeconds = result.retryAfterSeconds,
                otpStatusMessage = result.message,
              )
            }
            onDone(false, result.message)
          }
          is OtpSendResult.AccountNotFound -> {
            _uiState.update { it.copy(otpStatusMessage = result.message) }
            onDone(false, result.message)
          }
          is OtpSendResult.AlreadyRegistered -> {
            _uiState.update { it.copy(otpStatusMessage = result.message) }
            onDone(false, result.message)
          }
          is OtpSendResult.Error -> {
            _uiState.update { it.copy(otpStatusMessage = result.message) }
            onDone(false, result.message)
          }
        }
      } finally {
        _uiState.update { it.copy(otpSendingInProgress = false) }
      }
    }
  }

  fun requestForgotPasswordOtp(
    fullMobile: String,
    puzzleAnswer: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val state = _uiState.value
    val normalized = AuthCrypto.normalizeMobileNumber(fullMobile)
    if (normalized == null) {
      onDone(false, "Enter a valid registered mobile number.")
      return
    }
    val parsedPuzzle = puzzleAnswer.trim().toIntOrNull()
    if (parsedPuzzle == null || parsedPuzzle != state.forgotPasswordPuzzle.answer) {
      refreshForgotPasswordPuzzle()
      onDone(false, "Incorrect math puzzle answer. Please solve the new puzzle.")
      return
    }
    refreshForgotPasswordPuzzle()
    sendAuthOtp(normalized, OtpPurpose.PASSWORD_RESET, onDone)
  }

  fun verifyForgotPasswordOtp(
    fullMobile: String,
    otpCode: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val normalized = AuthCrypto.normalizeMobileNumber(fullMobile)
    if (normalized == null) {
      onDone(false, "Enter a valid mobile number.")
      return
    }
    viewModelScope.launch {
      val gateway = phoneAuthGateway
      if (gateway != null) {
        when (val outcome = gateway.verifyOtpForRecovery(normalized, otpCode)) {
          is PhoneOtpVerifyOutcome.VerifiedForRecovery -> {
            val hasLocal =
              authService.isMobileRegistered(normalized) ||
                authService.isMobileRegistered(outcome.verifiedPhoneNumber)
            val recoveredSnapshot =
              if (!hasLocal && firestoreRepo != null) {
                outcome.existingFirestoreAccount?.let { cloudDoc ->
                  firestoreAccountToSnapshot(cloudDoc, outcome.verifiedPhoneNumber)
                }
              } else {
                null
              }
            if (!hasLocal && firestoreRepo != null && recoveredSnapshot == null) {
              pendingRecoveryCloudSnapshot = null
              val notFoundMsg =
                "No registered account found for ${outcome.verifiedPhoneNumber}. Please create a new account."
              _uiState.update {
                it.copy(
                  forgotPasswordResetToken = null,
                  forgotPasswordVerifiedMobile = null,
                  otpStatusMessage = notFoundMsg,
                )
              }
              onDone(false, notFoundMsg)
            } else {
              pendingRecoveryCloudSnapshot = recoveredSnapshot
              _uiState.update {
                it.copy(
                  forgotPasswordResetToken = AuthCrypto.generateOpaqueToken(),
                  forgotPasswordVerifiedMobile = normalized,
                  otpStatusMessage = outcome.message,
                )
              }
              onDone(true, outcome.message)
            }
          }
          is PhoneOtpVerifyOutcome.SignedIn -> {
            val hasLocal =
              authService.isMobileRegistered(normalized) ||
                authService.isMobileRegistered(outcome.verifiedPhoneNumber)
            if (!hasLocal && firestoreRepo != null) {
              val cloudDoc =
                firestoreRepo.fetchExistingUserAccount(outcome.user.uid).getOrNull()
                  ?: runCatching {
                    firestoreRepo.lookupCanonicalAccountForRecovery(outcome.verifiedPhoneNumber)
                  }.getOrNull()
              val recoveredSnapshot =
                cloudDoc?.let { firestoreAccountToSnapshot(it, outcome.verifiedPhoneNumber) }
              if (recoveredSnapshot == null) {
                pendingRecoveryCloudSnapshot = null
                val notFoundMsg =
                  "No registered account found for ${outcome.verifiedPhoneNumber}. Please create a new account."
                _uiState.update {
                  it.copy(
                    forgotPasswordResetToken = null,
                    forgotPasswordVerifiedMobile = null,
                    otpStatusMessage = notFoundMsg,
                  )
                }
                onDone(false, notFoundMsg)
                return@launch
              }
              pendingRecoveryCloudSnapshot = recoveredSnapshot
            } else {
              pendingRecoveryCloudSnapshot = null
            }
            _uiState.update {
              it.copy(
                forgotPasswordResetToken = AuthCrypto.generateOpaqueToken(),
                forgotPasswordVerifiedMobile = normalized,
                otpStatusMessage = outcome.message,
              )
            }
            onDone(true, outcome.message)
          }
          is PhoneOtpVerifyOutcome.InvalidCode -> {
            _uiState.update { it.copy(otpStatusMessage = outcome.message) }
            onDone(false, outcome.message)
          }
          is PhoneOtpVerifyOutcome.Expired -> {
            pendingRecoveryCloudSnapshot = null
            _uiState.update {
              it.copy(
                forgotPasswordResetToken = null,
                forgotPasswordVerifiedMobile = null,
                otpStatusMessage = outcome.message,
              )
            }
            onDone(false, outcome.message)
          }
          is PhoneOtpVerifyOutcome.Error -> {
            _uiState.update { it.copy(otpStatusMessage = outcome.message) }
            onDone(false, outcome.message)
          }
        }
        return@launch
      }

      when (val result = authService.verifyOtp(normalized, OtpPurpose.PASSWORD_RESET, otpCode)) {
        is OtpVerifyResult.Verified -> {
          _uiState.update {
            it.copy(
              forgotPasswordResetToken = result.verificationToken,
              forgotPasswordVerifiedMobile = normalized,
              otpStatusMessage = result.message,
            )
          }
          onDone(true, result.message)
        }
        is OtpVerifyResult.InvalidCode -> {
          _uiState.update { it.copy(otpStatusMessage = result.message) }
          onDone(false, result.message)
        }
        is OtpVerifyResult.Expired -> {
          _uiState.update {
            it.copy(
              forgotPasswordResetToken = null,
              forgotPasswordVerifiedMobile = null,
              otpStatusMessage = result.message,
            )
          }
          onDone(false, result.message)
        }
        is OtpVerifyResult.TooManyAttempts -> {
          _uiState.update {
            it.copy(
              forgotPasswordResetToken = null,
              forgotPasswordVerifiedMobile = null,
              otpExpiresInSeconds = 0L,
              otpStatusMessage = result.message,
            )
          }
          onDone(false, result.message)
        }
        is OtpVerifyResult.NotConfigured -> {
          _uiState.update { it.copy(otpStatusMessage = result.message) }
          onDone(false, result.message)
        }
        is OtpVerifyResult.Error -> {
          _uiState.update { it.copy(otpStatusMessage = result.message) }
          onDone(false, result.message)
        }
      }
    }
  }

  fun completePasswordReset(
    fullMobile: String,
    newPassword: String,
    confirmPassword: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val normalized = AuthCrypto.normalizeMobileNumber(fullMobile)
    val state = _uiState.value
    val token = state.forgotPasswordResetToken
    if (normalized == null || token.isNullOrBlank() || state.forgotPasswordVerifiedMobile != normalized) {
      onDone(false, "Please verify your OTP for this mobile number first.")
      return
    }
    viewModelScope.launch {
      val result =
        if (phoneAuthGateway != null) {
          authService.resetPasswordAfterExternalOtpVerification(
            rawMobile = normalized,
            newPassword = newPassword,
            confirmPassword = confirmPassword,
            recoveredCloudSnapshot = pendingRecoveryCloudSnapshot,
          )
        } else {
          authService.resetPasswordWithToken(
            rawMobile = normalized,
            verificationToken = token,
            newPassword = newPassword,
            confirmPassword = confirmPassword,
          )
        }
      when (result) {
        is ResetPasswordResult.Success -> {
          clearTransientOtpState()
          refreshForgotPasswordPuzzle()
          onDone(true, result.message)
        }
        is ResetPasswordResult.AccountNotFound -> onDone(false, result.message)
        is ResetPasswordResult.InvalidOrExpiredVerification -> {
          clearTransientOtpState()
          onDone(false, result.message)
        }
        is ResetPasswordResult.Error -> onDone(false, result.message)
      }
    }
  }

  fun loginWithPassword(
    fullMobile: String,
    password: String,
    puzzleAnswer: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val normalized = AuthCrypto.normalizeMobileNumber(fullMobile)
    val state = _uiState.value
    if (normalized == null) {
      onDone(false, "Enter a valid mobile number.")
      return
    }
    if (password.isBlank()) {
      onDone(false, "Enter your password.")
      return
    }
    val parsedPuzzle = puzzleAnswer.trim().toIntOrNull()
    if (parsedPuzzle == null || parsedPuzzle != state.loginPuzzle.answer) {
      refreshLoginPuzzle()
      onDone(false, "Incorrect math puzzle answer. Please solve the new puzzle.")
      return
    }
    viewModelScope.launch {
      when (val result = authService.loginWithPassword(normalized, password)) {
        is LoginResult.Success -> {
          applyAccountSnapshot(result.account)
          prefsRepository?.saveActiveSession(result.account.userId, true)
          onDone(true, result.message)
        }
        is LoginResult.InvalidPassword -> {
          refreshLoginPuzzle()
          onDone(false, result.message)
        }
        is LoginResult.AccountNotFound -> {
          refreshLoginPuzzle()
          onDone(false, result.message)
        }
        is LoginResult.Error -> {
          refreshLoginPuzzle()
          onDone(false, result.message)
        }
      }
    }
  }

  fun loginWithOtp(
    fullMobile: String,
    otpCode: String,
    puzzleAnswer: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val normalized = AuthCrypto.normalizeMobileNumber(fullMobile)
    val state = _uiState.value
    if (normalized == null) {
      onDone(false, "Enter a valid mobile number.")
      return
    }
    val parsedPuzzle = puzzleAnswer.trim().toIntOrNull()
    if (parsedPuzzle == null || parsedPuzzle != state.loginPuzzle.answer) {
      refreshLoginPuzzle()
      onDone(false, "Incorrect math puzzle answer. Please solve the new puzzle.")
      return
    }
    viewModelScope.launch {
      val gateway = phoneAuthGateway
      if (gateway != null) {
        pendingExternalPhoneFlowMobile = normalized
        try {
          when (val outcome = gateway.verifyOtpAndSignIn(normalized, OtpPurpose.LOGIN, otpCode)) {
            is PhoneOtpVerifyOutcome.SignedIn -> {
              val existingLocal =
                authService.getAccountSnapshotByMobile(outcome.verifiedPhoneNumber)
                  ?: authService.getAccountSnapshotByMobile(normalized)
              if (firestoreRepo != null) {
                val cloudInit =
                  authenticateFirebaseUserInternal(
                    repo = firestoreRepo,
                    user = outcome.user,
                    preferredSeedSnapshot = existingLocal,
                    allowCreateNewAccount = false,
                  )
                if (cloudInit.isFailure) {
                  val err = cloudInit.exceptionOrNull()
                  if (err is AccountRecoveryNotFoundException && existingLocal != null) {
                    applyAccountSnapshot(existingLocal)
                    prefsRepository?.saveActiveSession(existingLocal.userId, true)
                    _uiState.update { it.copy(authLoading = false, authErrorMessage = null) }
                  } else {
                    refreshLoginPuzzle()
                    val errMsg =
                      _uiState.value.authErrorMessage
                        ?: err?.localizedMessage
                        ?: "Unable to load your PNP Pay cloud account."
                    onDone(false, errMsg)
                    return@launch
                  }
                } else {
                  prefsRepository?.saveActiveSession(outcome.user.uid, true)
                }
              } else {
                if (existingLocal == null) {
                  refreshLoginPuzzle()
                  onDone(
                    false,
                    "No account found for ${outcome.verifiedPhoneNumber}. Please create a new account first.",
                  )
                  return@launch
                }
                applyAccountSnapshot(existingLocal)
                prefsRepository?.saveActiveSession(existingLocal.userId, true)
              }
              val welcomeName =
                _uiState.value.profile.displayName.ifBlank {
                  existingLocal?.profile?.displayName?.ifBlank { "PNP Member" } ?: "PNP Member"
                }
              onDone(true, "OTP verified. Welcome back, $welcomeName!")
            }
            is PhoneOtpVerifyOutcome.InvalidCode -> {
              refreshLoginPuzzle()
              onDone(false, outcome.message)
            }
            is PhoneOtpVerifyOutcome.Expired -> {
              refreshLoginPuzzle()
              onDone(false, outcome.message)
            }
            is PhoneOtpVerifyOutcome.VerifiedForRecovery -> {
              refreshLoginPuzzle()
              onDone(false, "Please use OTP login to sign in.")
            }
            is PhoneOtpVerifyOutcome.Error -> {
              refreshLoginPuzzle()
              onDone(false, outcome.message)
            }
          }
        } finally {
          pendingExternalPhoneFlowMobile = null
        }
        return@launch
      }

      when (val result = authService.loginWithOtp(normalized, otpCode)) {
        is LoginResult.Success -> {
          applyAccountSnapshot(result.account)
          prefsRepository?.saveActiveSession(result.account.userId, true)
          onDone(true, result.message)
        }
        is LoginResult.InvalidPassword -> {
          refreshLoginPuzzle()
          onDone(false, result.message)
        }
        is LoginResult.AccountNotFound -> {
          refreshLoginPuzzle()
          onDone(false, result.message)
        }
        is LoginResult.Error -> {
          refreshLoginPuzzle()
          onDone(false, result.message)
        }
      }
    }
  }

  fun registerAccount(
    fullName: String,
    fullMobile: String,
    password: String,
    confirmPassword: String,
    otpCode: String,
    referralCode: String,
    puzzleAnswer: String,
    onAlreadyExists: (String) -> Unit = {},
    onDone: (Boolean, String) -> Unit,
  ) {
    registerAccountWithOtpSetting(
      fullName = fullName,
      fullMobile = fullMobile,
      password = password,
      confirmPassword = confirmPassword,
      otpCode = otpCode,
      referralCode = referralCode,
      puzzleAnswer = puzzleAnswer,
      requireOtp = REGISTRATION_OTP_REQUIRED,
      onAlreadyExists = onAlreadyExists,
      onDone = onDone,
    )
  }

  fun registerAccountWithOtpSetting(
    fullName: String,
    fullMobile: String,
    password: String,
    confirmPassword: String,
    otpCode: String,
    referralCode: String,
    puzzleAnswer: String,
    requireOtp: Boolean = REGISTRATION_OTP_REQUIRED,
    onAlreadyExists: (String) -> Unit = {},
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val cleanName = fullName.trim()
    val normalized = AuthCrypto.normalizeMobileNumber(fullMobile)
    val state = _uiState.value
    if (cleanName.length < 2) {
      onDone(false, "Enter your full name.")
      return
    }
    if (normalized == null) {
      onDone(false, "Enter a valid mobile number.")
      return
    }
    val strengthErr = AuthCrypto.validatePasswordStrength(password)
    if (strengthErr != null) {
      onDone(false, strengthErr)
      return
    }
    if (password != confirmPassword) {
      onDone(false, "Passwords do not match.")
      return
    }
    val parsedPuzzle = puzzleAnswer.trim().toIntOrNull()
    if (parsedPuzzle == null || parsedPuzzle != state.registerPuzzle.answer) {
      refreshRegisterPuzzle()
      onDone(false, "Incorrect math puzzle answer. Please solve the new puzzle.")
      return
    }

    viewModelScope.launch {
      val effectiveReferralCode =
        referralCode.trim().ifBlank { state.pendingReferralAttribution?.referralCode.orEmpty() }
      val gateway = phoneAuthGateway
      if (requireOtp && gateway != null) {
        if (authService.isMobileRegistered(normalized)) {
          refreshRegisterPuzzle()
          onAlreadyExists(normalized)
          onDone(
            false,
            "This mobile number is already registered. Please log in to your existing account.",
          )
          return@launch
        }
        pendingExternalPhoneFlowMobile = normalized
        try {
          when (
            val verifyOutcome =
              gateway.verifyOtpAndSignIn(normalized, OtpPurpose.REGISTRATION, otpCode)
          ) {
            is PhoneOtpVerifyOutcome.SignedIn -> {
              if (firestoreRepo != null) {
                val idToken = runCatching { verifyOutcome.user.getIdToken(false).await()?.token }.getOrNull()
                val candidateUids =
                  collectRecoveryCandidateUids(
                    user = verifyOutcome.user,
                    mobileHint = verifyOutcome.verifiedPhoneNumber,
                    preferredSeedSnapshot = null,
                  )
                val recoveryProbe =
                  firestoreRepo.resolveOrRecoverUserAccount(
                    snapshot =
                      AccountSnapshot(
                        userId = verifyOutcome.user.uid,
                        normalizedMobile = verifyOutcome.verifiedPhoneNumber,
                        profile = UserProfile(userId = "", displayName = cleanName),
                      ),
                    email = verifyOutcome.user.email,
                    backendBaseUrl = BuildConfig.AUTH_API_BASE_URL,
                    idToken = idToken,
                    allowCreateNewAccount = false,
                    candidateUids = candidateUids,
                  )
                if (recoveryProbe.isSuccess) {
                  val existingCloud = recoveryProbe.getOrThrow()
                  val restoredInit =
                    authenticateFirebaseUserInternal(
                      repo = firestoreRepo,
                      user = verifyOutcome.user,
                      preferredSeedSnapshot = null,
                      allowCreateNewAccount = false,
                    )
                  if (restoredInit.isSuccess) {
                    onDone(
                      true,
                      "Existing account restored for ${existingCloud.displayName.ifBlank { verifyOutcome.verifiedPhoneNumber }}.",
                    )
                  } else {
                    refreshRegisterPuzzle()
                    onDone(
                      false,
                      _uiState.value.authErrorMessage
                        ?: restoredInit.exceptionOrNull()?.localizedMessage
                        ?: "Unable to restore existing account.",
                    )
                  }
                  return@launch
                }
                val probeErr = recoveryProbe.exceptionOrNull()
                if (probeErr != null && probeErr !is AccountRecoveryNotFoundException) {
                  refreshRegisterPuzzle()
                  onDone(
                    false,
                    probeErr.localizedMessage
                      ?: "Unable to verify whether an existing account belongs to this mobile number.",
                  )
                  return@launch
                }
              }
              if (effectiveReferralCode.isNotEmpty() && firestoreRepo != null) {
                val validRef = firestoreRepo.validateReferralCode(effectiveReferralCode).getOrNull()
                if (validRef == null) {
                  refreshRegisterPuzzle()
                  onDone(false, "Invalid referral code. Please check and try again.")
                  return@launch
                }
                if (validRef.referrerUid == verifyOutcome.user.uid) {
                  refreshRegisterPuzzle()
                  onDone(false, "Self-referral is not permitted.")
                  return@launch
                }
              }
              val result =
                authService.registerAccountAfterExternalOtpVerification(
                  fullName = cleanName,
                  rawMobile = verifyOutcome.verifiedPhoneNumber,
                  password = password,
                  confirmPassword = confirmPassword,
                  referralCode = if (firestoreRepo != null) "" else effectiveReferralCode,
                  attributionSource =
                    state.pendingReferralAttribution?.source ?: ReferralAttributionSource.MANUAL_CODE,
                  apkDownloaded = state.pendingReferralAttribution?.apkDownloaded ?: false,
                )
              when (result) {
                is RegisterResult.Success -> {
                  if (firestoreRepo != null) {
                    if (effectiveReferralCode.isNotEmpty()) {
                      val attrSource =
                        state.pendingReferralAttribution?.source ?: ReferralAttributionSource.MANUAL_CODE
                      val apkDown = state.pendingReferralAttribution?.apkDownloaded ?: false
                      _uiState.update {
                        it.copy(
                          pendingReferralAttribution =
                            PendingReferralAttribution(
                              referralCode = normalizeReferralCode(effectiveReferralCode),
                              source = attrSource,
                              capturedAtEpochMs = nowMillis(),
                              apkDownloaded = apkDown,
                            )
                        )
                      }
                    }
                    onFirebaseUserAuthenticated(
                      user = verifyOutcome.user,
                      preferredSeedSnapshot = result.account,
                      allowCreateNewAccount = true,
                    )
                  } else {
                    prefsRepository?.savePendingReferralAttribution(null)
                    prefsRepository?.saveActiveSession(verifyOutcome.user.uid, true)
                    _uiState.update {
                      it.copy(
                        pendingReferralAttribution = null,
                        showReferralLandingOnOpen = false,
                      )
                    }
                    applyAccountSnapshot(result.account)
                  }
                  val refNotice =
                    if (effectiveReferralCode.isNotEmpty()) {
                      " (Referral $effectiveReferralCode noted)"
                    } else {
                      ""
                    }
                  onDone(true, "Account created for $cleanName$refNotice.")
                }
                is RegisterResult.AlreadyRegistered -> {
                  refreshRegisterPuzzle()
                  onAlreadyExists(result.existingMobile)
                  onDone(false, result.message)
                }
                is RegisterResult.Error -> {
                  refreshRegisterPuzzle()
                  onDone(false, result.message)
                }
              }
            }
            is PhoneOtpVerifyOutcome.InvalidCode -> {
              refreshRegisterPuzzle()
              onDone(false, verifyOutcome.message)
            }
            is PhoneOtpVerifyOutcome.Expired -> {
              refreshRegisterPuzzle()
              onDone(false, verifyOutcome.message)
            }
            is PhoneOtpVerifyOutcome.VerifiedForRecovery -> {
              refreshRegisterPuzzle()
              onDone(false, "Unexpected verification state. Please try again.")
            }
            is PhoneOtpVerifyOutcome.Error -> {
              refreshRegisterPuzzle()
              onDone(false, verifyOutcome.message)
            }
          }
        } finally {
          pendingExternalPhoneFlowMobile = null
        }
        return@launch
      }

      val result =
        authService.registerAccountWithAttribution(
          fullName = cleanName,
          rawMobile = normalized,
          password = password,
          confirmPassword = confirmPassword,
          otpCode = otpCode.trim().takeIf { it.isNotEmpty() },
          referralCode = effectiveReferralCode,
          attributionSource = state.pendingReferralAttribution?.source ?: ReferralAttributionSource.MANUAL_CODE,
          apkDownloaded = state.pendingReferralAttribution?.apkDownloaded ?: false,
          requireOtp = requireOtp,
        )
      when (result) {
        is RegisterResult.Success -> {
          prefsRepository?.savePendingReferralAttribution(null)
          prefsRepository?.saveActiveSession(result.account.userId, true)
          _uiState.update {
            it.copy(
              pendingReferralAttribution = null,
              showReferralLandingOnOpen = false,
            )
          }
          applyAccountSnapshot(result.account)
          val refNotice =
            if (effectiveReferralCode.isNotEmpty()) " (Referral $effectiveReferralCode noted)" else ""
          onDone(true, "Account created for $cleanName$refNotice.")
        }
        is RegisterResult.AlreadyRegistered -> {
          refreshRegisterPuzzle()
          onAlreadyExists(result.existingMobile)
          onDone(false, result.message)
        }
        is RegisterResult.Error -> {
          refreshRegisterPuzzle()
          onDone(false, result.message)
        }
      }
    }
  }

  fun logout() {
    detachFirebaseListeners()
    phoneAuthGateway?.clearPendingChallenges()
    pendingExternalPhoneFlowMobile = null
    pendingRecoveryCloudSnapshot = null
    activeAccountCreatedAtEpochMs = 0L
    _uiState.update { state ->
      createInitialState().copy(
        isAuthenticated = false,
        activeUserId = "",
        registeredMobile = state.registeredMobile,
        isOnline = state.isOnline,
        isSmsOtpConfigured = effectiveSmsOtpConfigured(),
        isWalletBackendConfigured = walletService.isBackendConfigured,
        otpStatusMessage = defaultOtpGuidanceMessage(),
        preferredLanguage = state.preferredLanguage,
        loginPuzzle = generateEasyMathPuzzle(excludeQuestion = state.loginPuzzle.question),
      )
    }
    viewModelScope.launch { prefsRepository?.saveActiveSession(null, false) }
  }

  fun setPreferredLanguage(language: AppLanguage) {
    _uiState.update { it.copy(preferredLanguage = language) }
    viewModelScope.launch {
      prefsRepository?.savePreferredLanguage(language)
    }
  }

  fun setPreferredCurrency(currency: CurrencyType) {
    if (!isNetworkOnline()) return
    _uiState.update { it.copy(preferredCurrency = currency) }
    viewModelScope.launch {
      prefsRepository?.savePreferredCurrency(currency)
      if (hasActiveFirebaseSession()) {
        val current = _uiState.value
        firestoreRepo?.updateUserPreferencesAndProfile(
          preferredCurrency = currency,
          selectedUsdtNetwork = current.selectedUsdtNetwork,
          scoreTier = current.scoreTier,
          scoreConversionRate = current.scoreConversionRate,
        )
      }
      persistCurrentAccountSnapshot()
    }
  }

  fun resetPreviewData() {
    viewModelScope.launch {
      setLoading(true, "Resetting account state...")
      delay(400L)
      val currentCurrency = _uiState.value.preferredCurrency
      val currentLanguage = _uiState.value.preferredLanguage
      val currentAuth = _uiState.value.isAuthenticated
      val currentUserId = _uiState.value.activeUserId
      val currentRole = _uiState.value.accountRole
      val currentProfile = _uiState.value.profile
      val currentMobile = _uiState.value.registeredMobile
      _uiState.value =
        createInitialState().copy(
          isAuthenticated = currentAuth,
          activeUserId = currentUserId,
          accountRole = currentRole,
          profile = currentProfile,
          registeredMobile = currentMobile,
          preferredCurrency = currentCurrency,
          preferredLanguage = currentLanguage,
          isSmsOtpConfigured = effectiveSmsOtpConfigured(),
          isWalletBackendConfigured = walletService.isBackendConfigured,
          otpStatusMessage = defaultOtpGuidanceMessage(),
        )
      prefsRepository?.saveClaimedTaskRewards(emptySet(), false)
      persistCurrentAccountSnapshot()
    }
  }

  private fun firestoreAccountToSnapshot(
    doc: FirestoreUserAccount,
    fallbackMobile: String,
  ): AccountSnapshot {
    val nowMs = nowMillis()
    val createdMs = doc.createdAt?.toDate()?.time ?: nowMs
    val normalizedMobile =
      doc.mobileNumber?.let { AuthCrypto.normalizeMobileNumber(it) }
        ?: AuthCrypto.normalizeMobileNumber(fallbackMobile)
        ?: fallbackMobile
    val resolvedName =
      doc.displayName.trim().takeIf { it.isNotEmpty() }
        ?: doc.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
        ?: "PNP Member"
    val base =
      com.example.data.DefaultAccountProvisioner.createNewAccountSnapshot(
        userId = doc.uid.ifBlank { doc.pnpAccountId.ifBlank { "PNP-$nowMs" } },
        displayName = resolvedName,
        normalizedMobile = normalizedMobile,
        referralCode = "",
        nowEpochMs = createdMs,
        grantRegistrationCashback = false,
      )
    val parsedCurrency =
      CurrencyType.entries.firstOrNull { it.name == doc.preferredCurrency } ?: base.preferredCurrency
    val parsedNetwork =
      UsdtNetwork.entries.firstOrNull { it.name == doc.selectedUsdtNetwork } ?: base.selectedUsdtNetwork
    val parsedRole =
      if (doc.email?.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true) == true) {
        AccountRole.OWNER
      } else {
        AccountRole.entries.firstOrNull { it.name == doc.role } ?: AccountRole.USER
      }
    return base.copy(
      role = parsedRole,
      accountFrozen = doc.accountFrozen,
      referralCode = doc.invitationCode.ifBlank { base.referralCode },
      referredByUserId = doc.referredByUserId,
      referredByCode = doc.referredByCode,
      updatedAtEpochMs = doc.updatedAt?.toDate()?.time ?: nowMs,
      profile =
        base.profile.copy(
          userId = doc.pnpAccountId.ifBlank { doc.uid },
          displayName = resolvedName,
          tierLabel = doc.tierLabel.ifBlank { base.profile.tierLabel },
          invitationCode = doc.invitationCode.ifBlank { base.profile.invitationCode },
          invitationLink = normalizeInvitationLink(doc.invitationLink),
          payoutWallet = doc.payoutWallet,
          payoutAccount = doc.payoutAccount,
          payoutUpi = doc.payoutUpi,
          avatarPath = doc.avatarPath,
        ),
      previewBalanceInr = doc.balanceInr,
      previewBalanceUsdt = doc.balanceUsdt,
      previewRewardInr = doc.previewRewardInr,
      actualPayableRewardInr = doc.actualPayableRewardInr,
      previewPendingInr = doc.previewPendingInr,
      currentScore = doc.currentScore,
      redeemedPoints = doc.redeemedPoints,
      coins = doc.coins,
      redeemedCoins = doc.redeemedCoins,
      totalDepositsInr = doc.totalDepositsInr,
      totalRedemptionsInr = doc.totalRedemptionsInr,
      totalPurchasesInr = doc.totalPurchasesInr,
      registrationBonusAwarded = doc.registrationCashbackCredited,
      scoreTier = doc.scoreTier.ifBlank { base.scoreTier },
      scoreConversionRate = doc.scoreConversionRate.takeIf { it > 0.0 } ?: base.scoreConversionRate,
      preferredCurrency = parsedCurrency,
      selectedUsdtNetwork = parsedNetwork,
      reservedWithdrawalInr = doc.reservedWithdrawalInr,
      lifetimeAddingInr = doc.lifetimeAddingInr,
      dailyAddingInr = doc.dailyAddingInr,
      claimedDailyReward = doc.claimedDailyReward,
      claimedLifetimeRewards = doc.claimedLifetimeRewards.toSet(),
    )
  }

  private fun applyAccountSnapshot(account: AccountSnapshot) {
    pendingRecoveryCloudSnapshot = null
    if (account.createdAtEpochMs > 0L) {
      activeAccountCreatedAtEpochMs = account.createdAtEpochMs
    }
    val nowMs = nowMillis()
    var expiredAny = false
    _uiState.update { state ->
      val normalizedUpis =
        account.upiAccounts.map { upi ->
          if (upi.isVerified && upi.isExpired(nowMs)) upi.copy(isVerified = false) else upi
        }
      val mapped =
        state.copy(
          isAuthenticated = true,
          activeUserId = account.userId,
          accountRole = account.role,
          registeredMobile = account.normalizedMobile,
          referredByUserId = account.referredByUserId,
          referredByCode = account.referredByCode,
          isSmsOtpConfigured = effectiveSmsOtpConfigured(),
          isWalletBackendConfigured = walletService.isBackendConfigured,
          otpTargetMobile = null,
          otpPurpose = null,
          otpExpiresInSeconds = 0L,
          otpResendCooldownSeconds = 0L,
          otpStatusMessage = defaultOtpGuidanceMessage(),
          autoVerifiedOtpCode = null,
          isPhoneAutoVerified = false,
          forgotPasswordResetToken = null,
          forgotPasswordVerifiedMobile = null,
          loginPuzzle = generateEasyMathPuzzle(excludeQuestion = state.loginPuzzle.question),
          registerPuzzle = generateEasyMathPuzzle(excludeQuestion = state.registerPuzzle.question),
          forgotPasswordPuzzle =
            generateEasyMathPuzzle(excludeQuestion = state.forgotPasswordPuzzle.question),
          profile =
            account.profile.copy(
              invitationLink = normalizeInvitationLink(account.profile.invitationLink),
            ),
          previewBalanceInr = account.previewBalanceInr,
          previewBalanceUsdt = account.previewBalanceUsdt,
          previewRewardInr = account.previewRewardInr,
          actualPayableRewardInr = account.actualPayableRewardInr,
          previewPendingInr = account.previewPendingInr,
          currentScore = account.currentScore,
          redeemedPoints = account.redeemedPoints,
          coins = account.coins,
          redeemedCoins = account.redeemedCoins,
          totalDepositsInr = account.totalDepositsInr,
          totalRedemptionsInr = account.totalRedemptionsInr,
          totalPurchasesInr = account.totalPurchasesInr,
          registrationBonusAwarded = account.registrationBonusAwarded,
          statsBaselineEpochMs = account.statsBaselineEpochMs,
          scoreTier = account.scoreTier,
          scoreConversionRate = account.scoreConversionRate,
          preferredCurrency = account.preferredCurrency,
          selectedUsdtNetwork = account.selectedUsdtNetwork,
          creditedTxHashes = account.creditedTxHashes,
          awardedDepositTxIds = account.awardedDepositTxIds,
          processedRedemptionIds = account.processedRedemptionIds,
          awardedPurchaseCoinOrderIds = account.awardedPurchaseCoinOrderIds,
          reversedCoinOrderIds = account.reversedCoinOrderIds,
          processedCoinRedemptionIds = account.processedCoinRedemptionIds,
          processedWithdrawalRequestIds = account.processedWithdrawalRequestIds,
          processedReferralBonusIds = account.processedReferralBonusIds,
          reservedWithdrawalInr = account.reservedWithdrawalInr,
          reservedOrderDeductions = account.reservedOrderDeductions,
          refundedOrderCodes = account.refundedOrderCodes,
          lifetimeAddingInr = account.lifetimeAddingInr,
          dailyAddingInr = account.dailyAddingInr,
          claimedLifetimeRewards = account.claimedLifetimeRewards,
          claimedDailyReward = account.claimedDailyReward,
          teamStats = account.teamStats,
          teamMembers = account.teamMembers,
          referralBonusTransactions = account.referralBonusTransactions,
          transactions = deduplicateTransactionsByOrderCode(account.transactions),
          orders =
            account.orders.mapIndexed { idx, ord ->
              sanitizeOrderBankDetails(ord, fallbackIndex = idx)
            },
          buyOrders = account.buyOrders,
          usdtDeposits = account.usdtDeposits,
          scoreHistory = account.scoreHistory,
          messages = account.messages.ifEmpty { createInitialState().messages },
          cashbackOffers = account.cashbackOffers.ifEmpty { createInitialState().cashbackOffers },
          upiAccounts = normalizedUpis,
          usdtWallets = account.usdtWallets.ifEmpty { state.usdtWallets },
          rewardHistory =
            run {
              val combined = (account.rewardHistory + state.rewardHistory).distinctBy { it.rewardTxId }
              val regRewardId = "reward_reg_cb_${account.userId}"
              if (account.registrationBonusAwarded && account.userId.isNotBlank() &&
                combined.none { it.rewardTxId == regRewardId }
              ) {
                (
                  listOf(
                    RewardHistoryRecord(
                      id = regRewardId,
                      rewardTxId = regRewardId,
                      userId = account.userId,
                      userName = account.profile.displayName.ifBlank { "PNP Member" },
                      amountInr = NEW_USER_REGISTRATION_CASHBACK_INR,
                      rewardDateTime = currentTimestampLabel(),
                      createdAtEpochMs = account.createdAtEpochMs.takeIf { it > 0L } ?: nowMs,
                      rewardType = "Registration Cashback",
                      status = "Credited",
                      note = "₹200 New User Registration Cashback",
                    )
                  ) + combined
                ).distinctBy { it.rewardTxId }
              } else {
                combined
              }
            },
          walletTransactions = account.walletTransactions,
          withdrawalRequests = account.withdrawalRequests,
          selectedPaymentOrderIds = account.selectedPaymentOrderIds,
          accountFrozen = account.accountFrozen,
          isLoading = false,
          loadingMessage = "",
        )
      val (resolvedWallet, resolvedAcc, resolvedUpi) = resolveVerifiedUserPayoutDetails(mapped, nowMs)
      val savedWallet =
        mapped.profile.payoutWallet.trim().takeIf {
          it.isNotBlank() && !it.equals("PNP Non-Custodial Wallet", ignoreCase = true)
        }
      val withResolvedPayout =
        mapped.copy(
          profile =
            mapped.profile.copy(
              payoutWallet = savedWallet ?: resolvedWallet,
              payoutAccount = resolvedAcc,
              payoutUpi = resolvedUpi,
            )
        )
      val (reconciled, changed) =
        reconcileOrderExpirationsInState(
          state = withResolvedPayout,
          nowMs = nowMs,
          decrementUnanchoredByOne = false,
        )
      expiredAny = changed
      reconciled
    }
    marketplaceCoordinator.syncActiveUserIntoEngine(account)
    if (!hasActiveFirebaseSession() && account.userId.isNotBlank()) {
      viewModelScope.launch { refreshReferralRecordsLocked(account.userId) }
    }
    if (expiredAny) {
      viewModelScope.launch { persistCurrentAccountSnapshot() }
    }
  }

  private fun sanitizeOrderBankDetails(order: DemoOrder, fallbackIndex: Int): DemoOrder {
    if (!isLegacyDemoBankAccount(order.payeeAccount, order.payeeName, order.ifscCode)) {
      return order
    }
    val assignedAccount =
      getAssignedBankAccountForOrderAmount(order.inrAmount, fallbackIndex = fallbackIndex)
    return order.copy(
      payeeAccount = assignedAccount.accountNumber,
      payeeName = assignedAccount.holderName,
      ifscCode = assignedAccount.ifscCode,
    )
  }

  private fun buildSnapshotFromState(
    state: PnpUiState,
    existing: AccountSnapshot? = null,
  ): AccountSnapshot {
    val uid = state.activeUserId.ifBlank { state.profile.userId }
    val permanentProfileId =
      state.profile.userId
        .trim()
        .takeIf { it.isNotEmpty() && (it != uid || it.startsWith("PNP", ignoreCase = true)) }
        ?: existing?.profile?.userId?.trim()?.takeIf { it.isNotEmpty() }
        ?: uid
    val now = nowMillis()
    val createdEpoch =
      existing?.createdAtEpochMs?.takeIf { it > 0L }
        ?: activeAccountCreatedAtEpochMs.takeIf { it > 0L }
        ?: now
    return AccountSnapshot(
      userId = uid,
      normalizedMobile = state.registeredMobile,
      role = existing?.role ?: state.accountRole,
      accountFrozen = state.accountFrozen,
      referralCode = existing?.referralCode.orEmpty(),
      referredByUserId = state.referredByUserId.ifBlank { existing?.referredByUserId.orEmpty() },
      referredByCode = state.referredByCode.ifBlank { existing?.referredByCode.orEmpty() },
      createdAtEpochMs = createdEpoch,
      updatedAtEpochMs = now,
      statsBaselineVersion = existing?.statsBaselineVersion ?: CURRENT_STATS_BASELINE_VERSION,
      statsBaselineEpochMs =
        state.statsBaselineEpochMs.takeIf { it > 0L } ?: (existing?.statsBaselineEpochMs ?: now),
      profile = state.profile.copy(userId = permanentProfileId),
      previewBalanceInr = state.previewBalanceInr,
      previewBalanceUsdt = state.previewBalanceUsdt,
      previewRewardInr = state.previewRewardInr,
      actualPayableRewardInr = state.actualPayableRewardInr,
      previewPendingInr = state.previewPendingInr,
      currentScore = state.currentScore,
      redeemedPoints = state.redeemedPoints,
      coins = state.coins,
      redeemedCoins = state.redeemedCoins,
      totalDepositsInr = state.totalDepositsInr,
      totalRedemptionsInr = state.totalRedemptionsInr,
      totalPurchasesInr = state.totalPurchasesInr,
      registrationBonusAwarded = state.registrationBonusAwarded,
      scoreTier = state.scoreTier,
      scoreConversionRate = state.scoreConversionRate,
      preferredCurrency = state.preferredCurrency,
      selectedUsdtNetwork = state.selectedUsdtNetwork,
      creditedTxHashes = state.creditedTxHashes,
      awardedDepositTxIds = state.awardedDepositTxIds,
      processedRedemptionIds = state.processedRedemptionIds,
      awardedPurchaseCoinOrderIds = state.awardedPurchaseCoinOrderIds,
      reversedCoinOrderIds = state.reversedCoinOrderIds,
      processedCoinRedemptionIds = state.processedCoinRedemptionIds,
      processedWithdrawalRequestIds = state.processedWithdrawalRequestIds,
      processedReferralBonusIds = state.processedReferralBonusIds,
      reservedWithdrawalInr = state.reservedWithdrawalInr,
      reservedOrderDeductions = state.reservedOrderDeductions,
      refundedOrderCodes = state.refundedOrderCodes,
      lifetimeAddingInr = state.lifetimeAddingInr,
      dailyAddingInr = state.dailyAddingInr,
      claimedLifetimeRewards = state.claimedLifetimeRewards,
      claimedDailyReward = state.claimedDailyReward,
      teamStats = state.teamStats,
      teamMembers = state.teamMembers,
      referralBonusTransactions = state.referralBonusTransactions,
      transactions = state.transactions,
      orders = state.orders,
      buyOrders = state.buyOrders,
      usdtDeposits = state.usdtDeposits,
      scoreHistory = state.scoreHistory,
      messages = state.messages,
      cashbackOffers = state.cashbackOffers,
      upiAccounts = state.upiAccounts,
      usdtWallets = state.usdtWallets,
      walletTransactions = state.walletTransactions,
      withdrawalRequests = state.withdrawalRequests,
      rewardHistory = state.rewardHistory,
      selectedPaymentOrderIds = state.selectedPaymentOrderIds,
    )
  }

  private suspend fun persistCurrentAccountSnapshot() {
    val state = _uiState.value
    if (!state.isAuthenticated || state.activeUserId.isBlank()) return
    val existing = authService.restoreAccountByUserId(state.activeUserId)
    val snapshot = buildSnapshotFromState(state, existing)
    authService.saveAccountSnapshot(snapshot)
    if (hasActiveFirebaseSession()) {
      firestoreRepo?.updateUserPreferencesAndProfile(
        preferredCurrency = state.preferredCurrency,
        selectedUsdtNetwork = state.selectedUsdtNetwork,
        scoreTier = state.scoreTier,
        scoreConversionRate = state.scoreConversionRate,
      )
    }
  }

  fun uploadProfilePhoto(
    sourceUri: Uri,
    storage: ProfilePhotoStorage,
    onDone: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val state = _uiState.value
      val ownerId = state.activeUserId.ifBlank { state.profile.userId.ifBlank { "guest" } }
      when (val result = storage.saveUserAvatarFromUri(ownerId, sourceUri)) {
        is ProfilePhotoStorage.SavePhotoResult.Success -> {
          val savedPath = result.filePath
          _uiState.update { current ->
            current.copy(profile = current.profile.copy(avatarPath = savedPath))
          }
          if (state.isAuthenticated && state.activeUserId.isNotBlank()) {
            authService.updateUserAvatar(state.activeUserId, savedPath)
          }
          if (hasActiveFirebaseSession()) {
            val latest = _uiState.value
            firestoreRepo?.updateUserPreferencesAndProfile(
              preferredCurrency = latest.preferredCurrency,
              selectedUsdtNetwork = latest.selectedUsdtNetwork,
              scoreTier = latest.scoreTier,
              scoreConversionRate = latest.scoreConversionRate,
              avatarPath = savedPath,
              includeAvatar = true,
            )
          }
          onDone(true, "Profile photo updated and saved to your account.")
        }
        is ProfilePhotoStorage.SavePhotoResult.Error -> {
          onDone(false, result.message)
        }
      }
    }
  }

  fun removeProfilePhoto(
    storage: ProfilePhotoStorage,
    onDone: (Boolean, String) -> Unit,
  ) {
    viewModelScope.launch {
      val state = _uiState.value
      val ownerId = state.activeUserId.ifBlank { state.profile.userId.ifBlank { "guest" } }
      if (!state.profile.avatarPath.isNullOrBlank()) {
        storage.deleteUserAvatar(ownerId)
      }
      _uiState.update { current ->
        current.copy(profile = current.profile.copy(avatarPath = null))
      }
      if (state.isAuthenticated && state.activeUserId.isNotBlank()) {
        authService.updateUserAvatar(state.activeUserId, null)
      }
      if (hasActiveFirebaseSession()) {
        val latest = _uiState.value
        firestoreRepo?.updateUserPreferencesAndProfile(
          preferredCurrency = latest.preferredCurrency,
          selectedUsdtNetwork = latest.selectedUsdtNetwork,
          scoreTier = latest.scoreTier,
          scoreConversionRate = latest.scoreConversionRate,
          avatarPath = null,
          includeAvatar = true,
        )
      }
      onDone(true, "Profile photo reset to default.")
    }
  }

  private suspend fun awardDepositPointsForVerifiedTx(
    depositTxId: String,
    verifiedAmountInr: Double,
    referenceCode: String,
    noteTitle: String,
  ): Double =
    pointsMutex.withLock {
      val state = _uiState.value
      if (depositTxId in state.awardedDepositTxIds || verifiedAmountInr <= 0.0) {
        return@withLock 0.0
      }
      if (state.isAuthenticated && state.activeUserId.isNotBlank()) {
        persistCurrentAccountSnapshot()
        when (
          val res =
            authService.awardVerifiedDepositPoints(
              userId = state.activeUserId,
              depositTxId = depositTxId,
              verifiedAmountInr = verifiedAmountInr,
              referenceCode = referenceCode,
              noteTitle = noteTitle,
            )
        ) {
          is DepositPointsResult.Awarded -> {
            applyAccountSnapshot(res.snapshot)
            res.earnedPoints
          }
          is DepositPointsResult.AlreadyAwarded -> {
            applyAccountSnapshot(res.snapshot)
            0.0
          }
          is DepositPointsResult.Rejected -> 0.0
        }
      } else {
        val now = System.currentTimeMillis()
        val res =
          applyVerifiedDepositPointsToSnapshot(
            snapshot = buildSnapshotFromState(state),
            depositTxId = depositTxId,
            verifiedAmountInr = verifiedAmountInr,
            referenceCode = referenceCode,
            noteTitle = noteTitle,
            nowEpochMs = now,
            dateLabel = currentTimestampLabel(),
            monthTag = currentMonthTagLabel(),
          )
        when (res) {
          is DepositPointsResult.Awarded -> {
            _uiState.update { current ->
              current.copy(
                currentScore = res.snapshot.currentScore,
                totalDepositsInr = res.snapshot.totalDepositsInr,
                awardedDepositTxIds = res.snapshot.awardedDepositTxIds,
                scoreHistory = res.snapshot.scoreHistory,
              )
            }
            res.earnedPoints
          }
          else -> 0.0
        }
      }
    }

  fun redeemPoints(
    pointsToRedeem: Int,
    requestId: String = "rdm-${System.currentTimeMillis()}-${idSeq.getAndIncrement()}",
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      redemptionMutex.withLock {
        val state = _uiState.value
        if (requestId in state.processedRedemptionIds) {
          onDone(false, "This redemption request has already been processed.")
          return@withLock
        }
        if (pointsToRedeem < MIN_REDEEMABLE_POINTS || pointsToRedeem % MIN_REDEEMABLE_POINTS != 0) {
          onDone(false, "Enter points in multiples of 100 (minimum 100 pts).")
          return@withLock
        }
        if (pointsToRedeem.toDouble() > state.currentScore + 1e-6) {
          onDone(false, "Insufficient available points.")
          return@withLock
        }

        if (state.isAuthenticated && state.activeUserId.isNotBlank()) {
          persistCurrentAccountSnapshot()
          when (
            val res =
              authService.redeemPoints(
                userId = state.activeUserId,
                pointsToRedeem = pointsToRedeem,
                requestId = requestId,
              )
          ) {
            is PointsRedeemResult.Success -> {
              val uidNow = state.activeUserId.ifBlank { state.profile.userId }
              val uNameNow = state.profile.displayName.ifBlank { "PNP Member" }
              applyAccountSnapshot(res.snapshot)
              recordRealReward(
                rewardTxId = "reward_pts_$requestId",
                userId = uidNow,
                userName = uNameNow,
                amountInr = calculateRedemptionInr(pointsToRedeem),
                rewardType = "Points Redemption",
                status = "Credited",
                note = "$pointsToRedeem pts redeemed",
              )
              onDone(true, res.message)
            }
            is PointsRedeemResult.DuplicateRequest -> {
              applyAccountSnapshot(res.snapshot)
              onDone(false, res.message)
            }
            is PointsRedeemResult.Rejected -> {
              onDone(false, res.reason)
            }
          }
        } else {
          val now = nowMillis()
          when (
            val res =
              applyPointsRedemptionToSnapshot(
                snapshot = buildSnapshotFromState(state),
                pointsToRedeem = pointsToRedeem,
                requestId = requestId,
                nowEpochMs = now,
                dateLabel = currentTimestampLabel(),
                monthTag = currentMonthTagLabel(),
              )
          ) {
            is PointsRedeemResult.Success -> {
              _uiState.update { current ->
                current.copy(
                  currentScore = res.snapshot.currentScore,
                  redeemedPoints = res.snapshot.redeemedPoints,
                  previewBalanceInr = res.snapshot.previewBalanceInr,
                  previewBalanceUsdt = res.snapshot.previewBalanceUsdt,
                  totalRedemptionsInr = res.snapshot.totalRedemptionsInr,
                  processedRedemptionIds = res.snapshot.processedRedemptionIds,
                  walletTransactions = res.snapshot.walletTransactions,
                  transactions = deduplicateTransactionsByOrderCode(res.snapshot.transactions),
                  scoreHistory = res.snapshot.scoreHistory,
                )
              }
              recordRealReward(
                rewardTxId = "reward_pts_$requestId",
                userId = state.activeUserId.ifBlank { state.profile.userId },
                userName = state.profile.displayName.ifBlank { "PNP Member" },
                amountInr = calculateRedemptionInr(pointsToRedeem),
                rewardType = "Points Redemption",
                status = "Credited",
                note = "$pointsToRedeem pts redeemed",
                createdAtEpochMs = now,
              )
              onDone(true, res.message)
            }
            is PointsRedeemResult.DuplicateRequest -> onDone(false, res.message)
            is PointsRedeemResult.Rejected -> onDone(false, res.reason)
          }
        }
      }
    }
  }

  fun redeemCoins(
    coinsToRedeem: Int,
    requestId: String = "crdm-${System.currentTimeMillis()}-${idSeq.getAndIncrement()}",
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      redemptionMutex.withLock {
        val state = _uiState.value
        if (requestId in state.processedCoinRedemptionIds) {
          onDone(false, "This coin redemption request has already been processed.")
          return@withLock
        }
        if (coinsToRedeem < MIN_REDEEMABLE_COINS) {
          onDone(false, "Enter at least 1 Coin to redeem.")
          return@withLock
        }
        if (coinsToRedeem.toDouble() > state.coins + 1e-6) {
          onDone(false, "Insufficient available Coins.")
          return@withLock
        }

        if (state.isAuthenticated && state.activeUserId.isNotBlank()) {
          persistCurrentAccountSnapshot()
          when (
            val res =
              authService.redeemCoins(
                userId = state.activeUserId,
                coinsToRedeem = coinsToRedeem,
                requestId = requestId,
              )
          ) {
            is CoinRedeemResult.Success -> {
              val uidNow = state.activeUserId.ifBlank { state.profile.userId }
              val uNameNow = state.profile.displayName.ifBlank { "PNP Member" }
              applyAccountSnapshot(res.snapshot)
              recordRealReward(
                rewardTxId = "reward_coin_$requestId",
                userId = uidNow,
                userName = uNameNow,
                amountInr = calculateCoinRedemptionInr(coinsToRedeem),
                rewardType = "Coin Redemption",
                status = "Credited",
                note = "$coinsToRedeem Coins redeemed",
              )
              onDone(true, res.message)
            }
            is CoinRedeemResult.DuplicateRequest -> {
              applyAccountSnapshot(res.snapshot)
              onDone(false, res.message)
            }
            is CoinRedeemResult.Rejected -> onDone(false, res.reason)
          }
        } else {
          val now = nowMillis()
          when (
            val res =
              applyCoinRedemptionToSnapshot(
                snapshot = buildSnapshotFromState(state),
                coinsToRedeem = coinsToRedeem,
                requestId = requestId,
                nowEpochMs = now,
                dateLabel = currentTimestampLabel(),
                monthTag = currentMonthTagLabel(),
              )
          ) {
            is CoinRedeemResult.Success -> {
              _uiState.update { current ->
                current.copy(
                  coins = res.snapshot.coins,
                  redeemedCoins = res.snapshot.redeemedCoins,
                  previewBalanceInr = res.snapshot.previewBalanceInr,
                  previewBalanceUsdt = res.snapshot.previewBalanceUsdt,
                  totalRedemptionsInr = res.snapshot.totalRedemptionsInr,
                  processedCoinRedemptionIds = res.snapshot.processedCoinRedemptionIds,
                  walletTransactions = res.snapshot.walletTransactions,
                  transactions = deduplicateTransactionsByOrderCode(res.snapshot.transactions),
                  scoreHistory = res.snapshot.scoreHistory,
                )
              }
              recordRealReward(
                rewardTxId = "reward_coin_$requestId",
                userId = state.activeUserId.ifBlank { state.profile.userId },
                userName = state.profile.displayName.ifBlank { "PNP Member" },
                amountInr = calculateCoinRedemptionInr(coinsToRedeem),
                rewardType = "Coin Redemption",
                status = "Credited",
                note = "$coinsToRedeem Coins redeemed",
                createdAtEpochMs = now,
              )
              onDone(true, res.message)
            }
            is CoinRedeemResult.DuplicateRequest -> onDone(false, res.message)
            is CoinRedeemResult.Rejected -> onDone(false, res.reason)
          }
        }
      }
    }
  }

  fun recordVerifiedBuyOrder(
    totalPriceInr: Double,
    status: BuyOrderStatus,
    paymentCode: String = "PAY-${(100000..999999).random()}",
    orderCode: String = generateOrderCode("BUY"),
    deductedFromWallet: Boolean = false,
    onDone: (Boolean, String, BuyOrderRecord?) -> Unit = { _, _, _ -> },
  ) {
    if (!requireOnline { onDone(false, it, null) }) return
    if (!totalPriceInr.isFinite() || totalPriceInr <= 0.0) {
      onDone(false, "Buy order amount must be greater than ₹0.", null)
      return
    }
    viewModelScope.launch {
      pointsMutex.withLock {
        val roundedPrice = totalPriceInr.roundToTwoDecimals()
        val cashback =
          if (status == BuyOrderStatus.FAILED) 0.0 else calculateCashbackReward(roundedPrice)
        val totalGet =
          if (status == BuyOrderStatus.FAILED) 0.0 else (roundedPrice + cashback).roundToTwoDecimals()
        val nowMs = System.currentTimeMillis()
        val dateLabel = currentTimestampLabel()
        val isSuccess = status == BuyOrderStatus.SUCCESS || status == BuyOrderStatus.COMPLETED
        val potentialCoins = if (isSuccess) calculatePurchaseCoins(roundedPrice) else 0.0
        val record =
          BuyOrderRecord(
            id = "buy-$nowMs-${idSeq.getAndIncrement()}",
            orderCode = orderCode,
            paymentCode = paymentCode,
            totalPriceInr = roundedPrice,
            cashbackInr = cashback,
            totalGetInr = totalGet,
            status = status,
            createdAtLabel = dateLabel,
            createdAtEpochMs = nowMs,
            coinsEarned = potentialCoins,
            coinsReversed = status == BuyOrderStatus.FAILED,
          )
        val ledgerTx =
          DemoTransaction(
            id = "tx-buy-$nowMs-${idSeq.getAndIncrement()}",
            orderCode = orderCode,
            title =
              when (status) {
                BuyOrderStatus.SUCCESS,
                BuyOrderStatus.COMPLETED -> "Buy Order Verified ($orderCode)"
                BuyOrderStatus.FAILED -> "Buy Order Failed ($orderCode • No Charge)"
              },
            tab = TransactionTab.PURCHASE,
            currency = CurrencyType.INR,
            amount = roundedPrice,
            rewardAmount = cashback,
            date = dateLabel,
            status = if (status == BuyOrderStatus.FAILED) TxStatus.FAILED else TxStatus.SUCCESS,
            createdAtEpochMs = nowMs,
            isCashbackOrder = false,
          )
        _uiState.update { current ->
          val updatedReserved =
            if (deductedFromWallet && status != BuyOrderStatus.FAILED) {
              current.reservedOrderDeductions + (orderCode to roundedPrice)
            } else {
              current.reservedOrderDeductions
            }
          current.copy(
            buyOrders = listOf(record) + current.buyOrders,
            transactions = upsertTransactionInList(current.transactions, ledgerTx),
            reservedOrderDeductions = updatedReserved,
          )
        }

        val stateAfterInsert = _uiState.value
        if (isSuccess) {
          if (stateAfterInsert.isAuthenticated && stateAfterInsert.activeUserId.isNotBlank()) {
            persistCurrentAccountSnapshot()
            when (
              val res =
                authService.awardVerifiedPurchaseCoins(
                  userId = stateAfterInsert.activeUserId,
                  orderCode = orderCode,
                  verifiedPurchaseInr = roundedPrice,
                )
            ) {
              is PurchaseCoinsResult.Awarded -> {
                applyAccountSnapshot(res.snapshot)
                onDone(true, res.message, record)
              }
              is PurchaseCoinsResult.AlreadyAwarded -> {
                applyAccountSnapshot(res.snapshot)
                onDone(true, res.message, record)
              }
              is PurchaseCoinsResult.Rejected -> {
                onDone(false, res.reason, record)
              }
            }
          } else {
            val res =
              applyVerifiedPurchaseCoinsToSnapshot(
                snapshot = buildSnapshotFromState(stateAfterInsert),
                orderCode = orderCode,
                verifiedPurchaseInr = roundedPrice,
                nowEpochMs = nowMs,
                dateLabel = dateLabel,
                monthTag = currentMonthTagLabel(),
              )
            when (res) {
              is PurchaseCoinsResult.Awarded -> {
                _uiState.update { current ->
                  current.copy(
                    coins = res.snapshot.coins,
                    totalPurchasesInr = res.snapshot.totalPurchasesInr,
                    awardedPurchaseCoinOrderIds = res.snapshot.awardedPurchaseCoinOrderIds,
                    scoreHistory = res.snapshot.scoreHistory,
                  )
                }
                onDone(true, res.message, record)
              }
              is PurchaseCoinsResult.AlreadyAwarded -> onDone(true, res.message, record)
              is PurchaseCoinsResult.Rejected -> onDone(false, res.reason, record)
            }
          }
        } else {
          // Failed purchase awards 0 Coins and refunds any deducted INR automatically
          val stateNow = _uiState.value
          val deduction = stateNow.reservedOrderDeductions[orderCode] ?: 0.0
          if (deduction > 0.0) {
            if (stateNow.isAuthenticated && stateNow.activeUserId.isNotBlank()) {
              persistCurrentAccountSnapshot()
              val rfd =
                authService.reversePurchaseCoinsAndRefund(
                  userId = stateNow.activeUserId,
                  orderCode = orderCode,
                  refundInr = deduction,
                  reason = "Buy Order Failed",
                )
              if (rfd is CoinReversalResult.Reversed) {
                applyAccountSnapshot(rfd.snapshot)
                onDone(true, rfd.message, record)
                return@withLock
              }
            } else {
              val rfd =
                applyPurchaseRefundToSnapshot(
                  snapshot = buildSnapshotFromState(stateNow),
                  orderCode = orderCode,
                  refundInr = deduction,
                  reason = "Buy Order Failed",
                  nowEpochMs = nowMs,
                  dateLabel = dateLabel,
                  monthTag = currentMonthTagLabel(),
                )
              if (rfd is CoinReversalResult.Reversed) {
                _uiState.update { current ->
                  current.copy(
                    coins = rfd.snapshot.coins,
                    previewBalanceInr = rfd.snapshot.previewBalanceInr,
                    previewBalanceUsdt = rfd.snapshot.previewBalanceUsdt,
                    walletTransactions = rfd.snapshot.walletTransactions,
                    reservedOrderDeductions = rfd.snapshot.reservedOrderDeductions,
                    refundedOrderCodes = rfd.snapshot.refundedOrderCodes,
                    reversedCoinOrderIds = rfd.snapshot.reversedCoinOrderIds,
                    buyOrders = rfd.snapshot.buyOrders,
                    scoreHistory = rfd.snapshot.scoreHistory,
                  )
                }
                onDone(true, rfd.message, record)
                return@withLock
              }
            }
          }
          persistCurrentAccountSnapshot()
          onDone(true, "Buy order $orderCode marked Failed. 0 Coins earned; no charge.", record)
        }
      }
    }
  }

  fun refundBuyOrder(
    orderCode: String,
    reason: String = "Order Failed",
    onDone: (Boolean, String) -> Unit = { _, _ -> },
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      pointsMutex.withLock {
        val state = _uiState.value
        val nowMs = System.currentTimeMillis()
        val dateLabel = currentTimestampLabel()
        val buyRec = state.buyOrders.firstOrNull { it.orderCode == orderCode }
        val refundAmt = state.reservedOrderDeductions[orderCode] ?: buyRec?.totalPriceInr ?: 0.0
        if (state.isAuthenticated && state.activeUserId.isNotBlank()) {
          persistCurrentAccountSnapshot()
          when (
            val res =
              authService.reversePurchaseCoinsAndRefund(
                userId = state.activeUserId,
                orderCode = orderCode,
                refundInr = refundAmt,
                reason = reason,
              )
          ) {
            is CoinReversalResult.Reversed -> {
              applyAccountSnapshot(res.snapshot)
              onDone(true, res.message)
            }
            is CoinReversalResult.AlreadyReversed -> {
              applyAccountSnapshot(res.snapshot)
              onDone(false, res.message)
            }
            is CoinReversalResult.Rejected -> onDone(false, res.reason)
          }
        } else {
          when (
            val res =
              applyPurchaseRefundToSnapshot(
                snapshot = buildSnapshotFromState(state),
                orderCode = orderCode,
                refundInr = refundAmt,
                reason = reason,
                nowEpochMs = nowMs,
                dateLabel = dateLabel,
                monthTag = currentMonthTagLabel(),
              )
          ) {
            is CoinReversalResult.Reversed -> {
              _uiState.update { current ->
                current.copy(
                  coins = res.snapshot.coins,
                  totalPurchasesInr = res.snapshot.totalPurchasesInr,
                  previewBalanceInr = res.snapshot.previewBalanceInr,
                  previewBalanceUsdt = res.snapshot.previewBalanceUsdt,
                  buyOrders = res.snapshot.buyOrders,
                  reversedCoinOrderIds = res.snapshot.reversedCoinOrderIds,
                  refundedOrderCodes = res.snapshot.refundedOrderCodes,
                  reservedOrderDeductions = res.snapshot.reservedOrderDeductions,
                  scoreHistory = res.snapshot.scoreHistory,
                  walletTransactions = res.snapshot.walletTransactions,
                )
              }
              onDone(true, res.message)
            }
            is CoinReversalResult.AlreadyReversed -> onDone(false, res.message)
            is CoinReversalResult.Rejected -> onDone(false, res.reason)
          }
        }
      }
    }
  }

  fun resetTeamData(onDone: (Boolean, String) -> Unit) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      val state = _uiState.value
      if (!state.isOwnerAdmin) {
        onDone(false, "Unauthorized: Only the platform Owner can reset Team data.")
        return@launch
      }
      if (state.isAuthenticated && state.activeUserId.isNotBlank()) {
        persistCurrentAccountSnapshot()
        when (val res = authService.resetTeamData(state.activeUserId)) {
          is TeamResetResult.Success -> {
            applyAccountSnapshot(res.snapshot)
            onDone(true, res.message)
          }
          is TeamResetResult.Unauthorized -> onDone(false, res.reason)
          is TeamResetResult.Rejected -> onDone(false, res.reason)
        }
      } else {
        onDone(false, "Owner authentication is required to reset Team data.")
      }
    }
  }

  fun requestDepositPreview(amountInr: Double, methodLabel: String, onDone: (String) -> Unit) {
    if (!requireOnline(onDone)) return
    viewModelScope.launch {
      setLoading(true, "Validating deposit request...")
      delay(450L)
      val code = generateOrderCode("DEP")
      val newTx =
        DemoTransaction(
          id = "tx-${System.currentTimeMillis()}",
          orderCode = code,
          title = "Deposit Request ($methodLabel • Backend Required)",
          tab = TransactionTab.RECEIVE,
          currency = CurrencyType.INR,
          amount = amountInr,
          rewardAmount = 0.0,
          date = "2026-11-24 09:50",
          status = TxStatus.PENDING,
        )
      _uiState.update { state ->
        state.copy(
          previewPendingInr = (state.previewPendingInr + amountInr).roundToTwoDecimals(),
          transactions = upsertTransactionInList(state.transactions, newTx),
          isLoading = false,
          loadingMessage = "",
        )
      }
      if (hasActiveFirebaseSession()) {
        firestoreRepo?.createTransaction(newTx)
      }
      persistCurrentAccountSnapshot()
      onDone("Deposit request $code logged as Pending. Balance stays ₹200.00 until backend verification.")
    }
  }

  fun selectUsdtNetwork(network: UsdtNetwork) {
    _uiState.update { it.copy(selectedUsdtNetwork = network) }
    if (hasActiveFirebaseSession()) {
      viewModelScope.launch {
        val current = _uiState.value
        firestoreRepo?.updateUserPreferencesAndProfile(
          preferredCurrency = current.preferredCurrency,
          selectedUsdtNetwork = network,
          scoreTier = current.scoreTier,
          scoreConversionRate = current.scoreConversionRate,
        )
      }
    }
  }

  fun selectUsdtDepositByCode(orderCode: String): Boolean {
    val nowMs = nowMillis()
    var expiredAny = false
    _uiState.update { state ->
      val (reconciled, changed) =
        reconcileOrderExpirationsInState(
          state = state,
          nowMs = nowMs,
          decrementUnanchoredByOne = false,
        )
      expiredAny = changed
      reconciled
    }
    if (expiredAny) {
      viewModelScope.launch { persistCurrentAccountSnapshot() }
    }
    val target =
      _uiState.value.usdtDeposits.firstOrNull {
        it.orderCode.equals(orderCode, ignoreCase = true) || it.id == orderCode
      } ?: return false
    _uiState.update {
      it.copy(
        selectedUsdtDepositId = target.id,
        selectedUsdtNetwork = target.network,
      )
    }
    return true
  }

  fun clearSelectedUsdtDeposit() {
    _uiState.update { it.copy(selectedUsdtDepositId = null) }
  }

  private fun generateUsdtOrderCode(): String =
    OrderIdGenerator.generateUniqueOrderCode(collectAllKnownOrderCodes(_uiState.value))

  private fun currentTimestampLabel(): String =
    java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
      .format(java.util.Date(nowMillis()))

  private fun currentMonthTagLabel(): String =
    java.text.SimpleDateFormat("MMM yyyy", java.util.Locale.US)
      .format(java.util.Date(nowMillis()))

  fun createUsdtDepositOrder(
    network: UsdtNetwork,
    amountUsdt: Double,
    onDone: (Boolean, String, UsdtDepositRecord?) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it, null) }) return
    if (!amountUsdt.isFinite() || amountUsdt < MINIMUM_USDT_DEPOSIT) {
      onDone(false, MINIMUM_USDT_DEPOSIT_ERROR, null)
      return
    }
    if (amountUsdt > MAXIMUM_USDT_DEPOSIT) {
      onDone(false, MAXIMUM_USDT_DEPOSIT_ERROR, null)
      return
    }
    val roundedUsdt = amountUsdt.roundToTwoDecimals()
    val nowMs = nowMillis()
    val recentDuplicate =
      _uiState.value.usdtDeposits.firstOrNull { dep ->
        dep.status == TxStatus.PENDING &&
          dep.isAwaitingPayment &&
          dep.network == network &&
          dep.requestedAmountUsdt == roundedUsdt &&
          dep.createdAtEpochMs > 0L &&
          (nowMs - dep.createdAtEpochMs) in 0L..2_000L
      }
    if (recentDuplicate != null) {
      _uiState.update {
        it.copy(
          selectedUsdtNetwork = network,
          selectedUsdtDepositId = recentDuplicate.id,
        )
      }
      onDone(true, "Order #${recentDuplicate.orderCode} is already active.", recentDuplicate)
      return
    }
    val code = generateUsdtOrderCode()
    val record =
      UsdtDepositRecord(
        id = "usdt-$nowMs-${idSeq.getAndIncrement()}",
        orderCode = code,
        network = network,
        recipientAddress = network.walletAddress,
        tokenContract = network.usdtContractAddress,
        requestedAmountUsdt = roundedUsdt,
        verifiedAmountUsdt = null,
        txHash = null,
        status = TxStatus.PENDING,
        verificationMessage = "Complete USDT transfer within 15 minutes, then submit TXID & screenshot.",
        createdAt = currentTimestampLabel(),
        creditedToBalance = false,
        screenshotUri = null,
        isAwaitingPayment = true,
        paymentExpiresAtEpochMs = nowMs + USDT_PAYMENT_WINDOW_SECONDS * 1000L,
        createdAtEpochMs = nowMs,
      )
    _uiState.update { state ->
      state.copy(
        selectedUsdtNetwork = network,
        selectedUsdtDepositId = record.id,
        usdtDeposits = listOf(record) + state.usdtDeposits,
      )
    }
    val curSnap = _uiState.value
    upsertLocalAndCloudOrderRecord(
      orderCode = code,
      userId = curSnap.activeUserId.ifBlank { curSnap.profile.userId },
      userName = curSnap.profile.displayName.ifBlank { "PNP Member" },
      amountInr = convertUsdtToInr(roundedUsdt),
      createdAtEpochMs = nowMs,
      createdAtLabel = record.createdAt,
      paymentMethod = "USDT ${network.shortName}",
      payoutWallet = network.displayName,
      payoutUpi = network.walletAddress,
      transactionId = "",
      status = "Pending",
      note = "USDT deposit created (${formatAmount(roundedUsdt)} USDT)",
      actor = curSnap.activeUserId.ifBlank { "user" },
      sourceKind = "USDT_DEPOSIT",
    )
    viewModelScope.launch {
      if (hasActiveFirebaseSession()) {
        firestoreRepo?.createUsdtDeposit(record)
      }
      persistCurrentAccountSnapshot()
    }
    onDone(true, "Deposit order #$code created! Complete payment within 15 minutes.", record)
  }

  fun submitUsdtDepositProof(
    orderId: String?,
    network: UsdtNetwork,
    amountUsdt: Double,
    txHash: String,
    screenshotUri: String?,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    if (!amountUsdt.isFinite() || amountUsdt < MINIMUM_USDT_DEPOSIT) {
      onDone(false, MINIMUM_USDT_DEPOSIT_ERROR)
      return
    }
    if (amountUsdt > MAXIMUM_USDT_DEPOSIT) {
      onDone(false, MAXIMUM_USDT_DEPOSIT_ERROR)
      return
    }
    val trimmedHash = txHash.trim()
    if (trimmedHash.isEmpty()) {
      onDone(false, "Transaction ID (TXID) is required.")
      return
    }
    if (screenshotUri.isNullOrBlank()) {
      onDone(false, "Please upload your payment screenshot first.")
      return
    }

    viewModelScope.launch {
      usdtSubmitMutex.withLock {
        val preNowMs = nowMillis()
        var expiredAny = false
        _uiState.update { state ->
          val (reconciled, changed) =
            reconcileOrderExpirationsInState(
              state = state,
              nowMs = preNowMs,
              decrementUnanchoredByOne = false,
            )
          expiredAny = changed
          reconciled
        }
        if (expiredAny) {
          persistCurrentAccountSnapshot()
        }

        val existingOrder =
          orderId?.let { id -> _uiState.value.usdtDeposits.firstOrNull { it.id == id } }
        if (orderId != null && existingOrder == null) {
          onDone(false, "Selected deposit order was not found.")
          return@withLock
        }
        if (existingOrder != null) {
          if (existingOrder.status == TxStatus.FAILED) {
            onDone(false, "Payment time expired. Please create a new order.")
            return@withLock
          }
          if (existingOrder.status != TxStatus.PENDING || !existingOrder.isAwaitingPayment) {
            onDone(false, "Order #${existingOrder.orderCode} has already been submitted and cannot be modified.")
            return@withLock
          }
          val roundedInput = amountUsdt.roundToTwoDecimals()
          if (network != existingOrder.network || roundedInput != existingOrder.requestedAmountUsdt) {
            onDone(false, "Existing order amount and network cannot be edited.")
            return@withLock
          }
        }

        val targetNetwork = existingOrder?.network ?: network
        val roundedUsdt = existingOrder?.requestedAmountUsdt ?: amountUsdt.roundToTwoDecimals()
        val duplicateInOrders =
          _uiState.value.usdtDeposits.any { dep ->
            dep.id != existingOrder?.id &&
              dep.status != TxStatus.FAILED &&
              !dep.txHash.isNullOrBlank() &&
              dep.txHash.trim().equals(trimmedHash, ignoreCase = true)
          }
        if (duplicateInOrders) {
          onDone(false, "This Transaction ID (TXID) is already linked to another deposit order.")
          return@withLock
        }

        setLoading(true, "Submitting ${targetNetwork.displayName} deposit for review...")
        val creditedSnapshot = _uiState.value.creditedTxHashes
        val result =
          usdtVerificationService.verifyDeposit(
            network = targetNetwork,
            expectedAmountUsdt = roundedUsdt,
            txHash = trimmedHash,
            alreadyCreditedHashes = creditedSnapshot,
          )
        val nowMs = nowMillis()
        val code = existingOrder?.orderCode ?: generateUsdtOrderCode()
        val nowLabel = currentTimestampLabel()
        val preservedCreatedAtEpoch = existingOrder?.createdAtEpochMs?.takeIf { it > 0L } ?: nowMs

        when (result) {
          is UsdtVerificationResult.Verified -> {
            var duplicateBlocked = false
            val verifiedDepositId = existingOrder?.id ?: "usdt-$nowMs-${idSeq.getAndIncrement()}"
            var addedInr = 0.0
            var verifiedRecordForCloud: UsdtDepositRecord? = null
            var verifiedTxForCloud: DemoTransaction? = null
            _uiState.update { state ->
              if (result.normalizedTxHash in state.creditedTxHashes) {
                duplicateBlocked = true
                state.copy(isLoading = false, loadingMessage = "")
              } else {
                val verifiedAmount = result.verifiedAmountUsdt.roundToTwoDecimals()
                addedInr = convertUsdtToInr(verifiedAmount)
                val depositRecord =
                  UsdtDepositRecord(
                    id = verifiedDepositId,
                    orderCode = code,
                    network = targetNetwork,
                    recipientAddress = result.recipientAddress,
                    tokenContract = result.tokenContract,
                    requestedAmountUsdt = roundedUsdt,
                    verifiedAmountUsdt = verifiedAmount,
                    txHash = result.normalizedTxHash,
                    status = TxStatus.SUCCESS,
                    verificationMessage = result.message,
                    createdAt = existingOrder?.createdAt ?: nowLabel,
                    creditedToBalance = true,
                    screenshotUri = screenshotUri,
                    isAwaitingPayment = false,
                    paymentExpiresAtEpochMs = existingOrder?.paymentExpiresAtEpochMs,
                    reviewStartedAtEpochMs = nowMs,
                    reviewExpiresAtEpochMs = nowMs,
                    createdAtEpochMs = preservedCreatedAtEpoch,
                  )
                verifiedRecordForCloud = depositRecord
                val updatedDeposits =
                  if (existingOrder != null) {
                    state.usdtDeposits.map { if (it.id == existingOrder.id) depositRecord else it }
                  } else {
                    listOf(depositRecord) + state.usdtDeposits
                  }
                val newTx =
                  DemoTransaction(
                    id = "tx-$nowMs-${idSeq.getAndIncrement()}",
                    orderCode = code,
                    title = "USDT Deposit Verified (${targetNetwork.displayName})",
                    tab = TransactionTab.RECEIVE,
                    currency = CurrencyType.USDT,
                    amount = verifiedAmount,
                    rewardAmount = calculateCashbackReward(verifiedAmount),
                    date = nowLabel,
                    status = TxStatus.SUCCESS,
                    createdAtEpochMs = nowMs,
                  )
                verifiedTxForCloud = newTx
                state.copy(
                  selectedUsdtNetwork = targetNetwork,
                  selectedUsdtDepositId = null,
                  previewBalanceUsdt = (state.previewBalanceUsdt + verifiedAmount).roundToTwoDecimals(),
                  creditedTxHashes = state.creditedTxHashes + result.normalizedTxHash,
                  lifetimeAddingInr = (state.lifetimeAddingInr + addedInr).roundToTwoDecimals(),
                  dailyAddingInr = (state.dailyAddingInr + addedInr).roundToTwoDecimals(),
                  usdtDeposits = updatedDeposits,
                  transactions = upsertTransactionInList(state.transactions, newTx),
                  isLoading = false,
                  loadingMessage = "",
                )
              }
            }
            if (duplicateBlocked) {
              onDone(false, "Duplicate transaction detected. Duplicate credits are blocked.")
            } else {
              val earnedPts =
                awardDepositPointsForVerifiedTx(
                  depositTxId = verifiedDepositId,
                  verifiedAmountInr = addedInr,
                  referenceCode = result.normalizedTxHash,
                  noteTitle = "USDT Deposit Points (${targetNetwork.displayName})",
                )
              if (hasActiveFirebaseSession()) {
                verifiedRecordForCloud?.let { rec ->
                  if (existingOrder != null) {
                    firestoreRepo?.updateUsdtDepositProof(
                      depositId = existingOrder.id,
                      txHash = rec.txHash,
                      screenshotUri = rec.screenshotUri,
                      verificationMessage = rec.verificationMessage,
                      reviewStartedAtEpochMs = rec.reviewStartedAtEpochMs,
                      reviewExpiresAtEpochMs = rec.reviewExpiresAtEpochMs,
                    )
                    firestoreRepo?.completeOrFailUsdtDeposit(
                      depositId = existingOrder.id,
                      status = TxStatus.SUCCESS,
                      verifiedAmountUsdt = rec.verifiedAmountUsdt,
                      creditedToBalance = true,
                      verificationMessage = rec.verificationMessage,
                    )
                  } else {
                    firestoreRepo?.createUsdtDeposit(rec)
                  }
                }
                verifiedTxForCloud?.let { firestoreRepo?.createTransaction(it) }
              }
              recordVerifiedDepositForReferral(
                depositTxId = verifiedDepositId,
                depositAmountInr = addedInr,
                txStatus = TxStatus.SUCCESS,
              )
              val stAfter = _uiState.value
              upsertLocalAndCloudOrderRecord(
                orderCode = code,
                userId = stAfter.activeUserId.ifBlank { stAfter.profile.userId },
                userName = stAfter.profile.displayName.ifBlank { "PNP Member" },
                amountInr = addedInr,
                createdAtEpochMs = preservedCreatedAtEpoch,
                createdAtLabel = existingOrder?.createdAt ?: nowLabel,
                paymentMethod = "USDT ${targetNetwork.shortName}",
                payoutWallet = targetNetwork.displayName,
                payoutUpi = result.recipientAddress,
                transactionId = result.normalizedTxHash,
                status = "Success",
                note = "USDT payment verified and credited",
                actor = stAfter.activeUserId.ifBlank { "system" },
                sourceKind = "USDT_DEPOSIT",
              )
              persistCurrentAccountSnapshot()
              val ptsMsg =
                if (earnedPts > 0.0) " +${formatAmount(earnedPts)} pts earned." else ""
              onDone(
                true,
                "Payment verified! ${formatAmount(result.verifiedAmountUsdt)} USDT credited.$ptsMsg",
              )
            }
          }

          is UsdtVerificationResult.Pending -> {
            val depositRecord =
              UsdtDepositRecord(
                id = existingOrder?.id ?: "usdt-$nowMs-${idSeq.getAndIncrement()}",
                orderCode = code,
                network = targetNetwork,
                recipientAddress = existingOrder?.recipientAddress?.ifBlank { targetNetwork.walletAddress } ?: targetNetwork.walletAddress,
                tokenContract = existingOrder?.tokenContract?.ifBlank { targetNetwork.usdtContractAddress } ?: targetNetwork.usdtContractAddress,
                requestedAmountUsdt = roundedUsdt,
                verifiedAmountUsdt = null,
                txHash = result.normalizedTxHash ?: trimmedHash,
                status = TxStatus.PENDING,
                verificationMessage = "Your payment is under review. Review time: up to 2 hours.",
                createdAt = existingOrder?.createdAt ?: nowLabel,
                creditedToBalance = false,
                screenshotUri = screenshotUri,
                isAwaitingPayment = false,
                paymentExpiresAtEpochMs = existingOrder?.paymentExpiresAtEpochMs,
                reviewStartedAtEpochMs = nowMs,
                reviewExpiresAtEpochMs = nowMs + USDT_REVIEW_WINDOW_MILLIS,
                createdAtEpochMs = preservedCreatedAtEpoch,
              )
            val newTx =
              DemoTransaction(
                id = "tx-$nowMs-${idSeq.getAndIncrement()}",
                orderCode = code,
                title = "USDT Deposit (${targetNetwork.displayName} • Under Review)",
                tab = TransactionTab.RECEIVE,
                currency = CurrencyType.USDT,
                amount = roundedUsdt,
                rewardAmount = calculateCashbackReward(roundedUsdt),
                date = nowLabel,
                status = TxStatus.PENDING,
                createdAtEpochMs = nowMs,
              )
            _uiState.update { state ->
              val updatedDeposits =
                if (existingOrder != null) {
                  state.usdtDeposits.map { if (it.id == existingOrder.id) depositRecord else it }
                } else {
                  listOf(depositRecord) + state.usdtDeposits
                }
              state.copy(
                selectedUsdtNetwork = targetNetwork,
                selectedUsdtDepositId = null,
                usdtDeposits = updatedDeposits,
                transactions = upsertTransactionInList(state.transactions, newTx),
                isLoading = false,
                loadingMessage = "",
              )
            }
            if (hasActiveFirebaseSession()) {
              if (existingOrder != null) {
                firestoreRepo?.updateUsdtDepositProof(
                  depositId = existingOrder.id,
                  txHash = depositRecord.txHash,
                  screenshotUri = depositRecord.screenshotUri,
                  verificationMessage = depositRecord.verificationMessage,
                  reviewStartedAtEpochMs = depositRecord.reviewStartedAtEpochMs,
                  reviewExpiresAtEpochMs = depositRecord.reviewExpiresAtEpochMs,
                )
              } else {
                firestoreRepo?.createUsdtDeposit(depositRecord)
              }
              firestoreRepo?.createTransaction(newTx)
            }
            val stReview = _uiState.value
            upsertLocalAndCloudOrderRecord(
              orderCode = code,
              userId = stReview.activeUserId.ifBlank { stReview.profile.userId },
              userName = stReview.profile.displayName.ifBlank { "PNP Member" },
              amountInr = convertUsdtToInr(roundedUsdt),
              createdAtEpochMs = preservedCreatedAtEpoch,
              createdAtLabel = depositRecord.createdAt,
              paymentMethod = "USDT ${targetNetwork.shortName}",
              payoutWallet = targetNetwork.displayName,
              payoutUpi = depositRecord.recipientAddress,
              transactionId = depositRecord.txHash.orEmpty(),
              status = "Under Review",
              note = "TXID & screenshot submitted; under 2h admin review",
              actor = stReview.activeUserId.ifBlank { "user" },
              sourceKind = "USDT_DEPOSIT",
            )
            persistCurrentAccountSnapshot()
            onDone(true, "Order #$code submitted. Under Review for up to 2 hours.")
          }

          is UsdtVerificationResult.Rejected -> {
            if (result.recordAsFailed) {
              val depositRecord =
                UsdtDepositRecord(
                  id = existingOrder?.id ?: "usdt-$nowMs-${idSeq.getAndIncrement()}",
                  orderCode = code,
                  network = targetNetwork,
                  recipientAddress = existingOrder?.recipientAddress?.ifBlank { targetNetwork.walletAddress } ?: targetNetwork.walletAddress,
                  tokenContract = existingOrder?.tokenContract?.ifBlank { targetNetwork.usdtContractAddress } ?: targetNetwork.usdtContractAddress,
                  requestedAmountUsdt = roundedUsdt,
                  verifiedAmountUsdt = null,
                  txHash = result.normalizedTxHash,
                  status = TxStatus.FAILED,
                  verificationMessage = result.reason,
                  createdAt = existingOrder?.createdAt ?: nowLabel,
                  creditedToBalance = false,
                  screenshotUri = screenshotUri,
                  isAwaitingPayment = false,
                  paymentExpiresAtEpochMs = existingOrder?.paymentExpiresAtEpochMs,
                  createdAtEpochMs = preservedCreatedAtEpoch,
                )
              val failedTx =
                DemoTransaction(
                  id = "tx-$nowMs-${idSeq.getAndIncrement()}",
                  orderCode = code,
                  title = "USDT Deposit Failed (${targetNetwork.displayName})",
                  tab = TransactionTab.RECEIVE,
                  currency = CurrencyType.USDT,
                  amount = roundedUsdt,
                  rewardAmount = 0.0,
                  date = nowLabel,
                  status = TxStatus.FAILED,
                  createdAtEpochMs = nowMs,
                )
              _uiState.update { state ->
                val updatedDeposits =
                  if (existingOrder != null) {
                    state.usdtDeposits.map { if (it.id == existingOrder.id) depositRecord else it }
                  } else {
                    listOf(depositRecord) + state.usdtDeposits
                  }
                state.copy(
                  selectedUsdtNetwork = targetNetwork,
                  selectedUsdtDepositId = null,
                  usdtDeposits = updatedDeposits,
                  transactions = upsertTransactionInList(state.transactions, failedTx),
                  isLoading = false,
                  loadingMessage = "",
                )
              }
              if (hasActiveFirebaseSession()) {
                if (existingOrder != null) {
                  firestoreRepo?.updateUsdtDepositProof(
                    depositId = existingOrder.id,
                    txHash = depositRecord.txHash,
                    screenshotUri = depositRecord.screenshotUri,
                    verificationMessage = depositRecord.verificationMessage,
                    reviewStartedAtEpochMs = null,
                    reviewExpiresAtEpochMs = null,
                  )
                  firestoreRepo?.completeOrFailUsdtDeposit(
                    depositId = existingOrder.id,
                    status = TxStatus.FAILED,
                    verifiedAmountUsdt = null,
                    creditedToBalance = false,
                    verificationMessage = depositRecord.verificationMessage,
                  )
                } else {
                  firestoreRepo?.createUsdtDeposit(depositRecord)
                }
                firestoreRepo?.createTransaction(failedTx)
              }
              val stFailed = _uiState.value
              upsertLocalAndCloudOrderRecord(
                orderCode = code,
                userId = stFailed.activeUserId.ifBlank { stFailed.profile.userId },
                userName = stFailed.profile.displayName.ifBlank { "PNP Member" },
                amountInr = convertUsdtToInr(roundedUsdt),
                createdAtEpochMs = preservedCreatedAtEpoch,
                createdAtLabel = depositRecord.createdAt,
                paymentMethod = "USDT ${targetNetwork.shortName}",
                payoutWallet = targetNetwork.displayName,
                payoutUpi = depositRecord.recipientAddress,
                transactionId = depositRecord.txHash.orEmpty(),
                status = "Failed",
                note = result.reason,
                actor = "system",
                sourceKind = "USDT_DEPOSIT",
              )
              persistCurrentAccountSnapshot()
            } else {
              _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
            }
            onDone(false, result.reason)
          }
        }
      }
    }
  }

  fun recheckUsdtDepositStatus(
    depositId: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val target = _uiState.value.usdtDeposits.firstOrNull { it.id == depositId } ?: return
    val hash = target.txHash?.trim().orEmpty()
    if (hash.isEmpty()) {
      onDone(false, "Submit TXID and payment screenshot before checking verification status.")
      return
    }
    viewModelScope.launch {
      setLoading(true, "Checking ${target.network.displayName} confirmation...")
      val result =
        usdtVerificationService.verifyDeposit(
          network = target.network,
          expectedAmountUsdt = target.requestedAmountUsdt,
          txHash = hash,
          alreadyCreditedHashes = _uiState.value.creditedTxHashes,
        )
      when (result) {
        is UsdtVerificationResult.Verified -> {
          val verifiedAmount = result.verifiedAmountUsdt.roundToTwoDecimals()
          val addedInr = convertUsdtToInr(verifiedAmount)
          val nowMs = System.currentTimeMillis()
          val nowLabel = currentTimestampLabel()
          var creditedNow = false
          _uiState.update { state ->
            if (result.normalizedTxHash in state.creditedTxHashes) {
              state.copy(isLoading = false, loadingMessage = "")
            } else {
              creditedNow = true
              val existingTx = state.transactions.firstOrNull { it.orderCode == target.orderCode }
              val upsertedTx =
                DemoTransaction(
                  id = existingTx?.id ?: "tx-$nowMs-${idSeq.getAndIncrement()}",
                  orderCode = target.orderCode,
                  title = "USDT Deposit Verified (${target.network.displayName})",
                  tab = TransactionTab.RECEIVE,
                  currency = CurrencyType.USDT,
                  amount = verifiedAmount,
                  rewardAmount = existingTx?.rewardAmount ?: calculateCashbackReward(verifiedAmount),
                  date = existingTx?.date ?: nowLabel,
                  status = TxStatus.SUCCESS,
                  createdAtEpochMs = existingTx?.createdAtEpochMs?.takeIf { it > 0L } ?: nowMs,
                  updatedAtEpochMs = nowMs,
                )
              val updatedTxs = upsertTransactionInList(state.transactions, upsertedTx)
              state.copy(
                previewBalanceUsdt = (state.previewBalanceUsdt + verifiedAmount).roundToTwoDecimals(),
                creditedTxHashes = state.creditedTxHashes + result.normalizedTxHash,
                lifetimeAddingInr = (state.lifetimeAddingInr + addedInr).roundToTwoDecimals(),
                dailyAddingInr = (state.dailyAddingInr + addedInr).roundToTwoDecimals(),
                usdtDeposits =
                  state.usdtDeposits.map {
                    if (it.id == depositId) {
                      it.copy(
                        verifiedAmountUsdt = verifiedAmount,
                        status = TxStatus.SUCCESS,
                        verificationMessage = result.message,
                        creditedToBalance = true,
                        isAwaitingPayment = false,
                      )
                    } else it
                  },
                transactions = updatedTxs,
                isLoading = false,
                loadingMessage = "",
              )
            }
          }
          val earnedPts =
            if (creditedNow) {
              awardDepositPointsForVerifiedTx(
                depositTxId = depositId,
                verifiedAmountInr = addedInr,
                referenceCode = result.normalizedTxHash,
                noteTitle = "USDT Deposit Points (${target.network.displayName})",
              )
            } else 0.0
          if (creditedNow && hasActiveFirebaseSession()) {
            firestoreRepo?.completeOrFailUsdtDeposit(
              depositId = depositId,
              status = TxStatus.SUCCESS,
              verifiedAmountUsdt = verifiedAmount,
              creditedToBalance = true,
              verificationMessage = result.message,
            )
            val updatedTx = _uiState.value.transactions.firstOrNull { it.orderCode == target.orderCode }
            updatedTx?.let {
              firestoreRepo?.createTransaction(it)
            }
          }
          if (creditedNow) {
            recordVerifiedDepositForReferral(
              depositTxId = depositId,
              depositAmountInr = addedInr,
              txStatus = TxStatus.SUCCESS,
            )
            val stOk = _uiState.value
            upsertLocalAndCloudOrderRecord(
              orderCode = target.orderCode,
              userId = stOk.activeUserId.ifBlank { stOk.profile.userId },
              userName = stOk.profile.displayName.ifBlank { "PNP Member" },
              amountInr = addedInr,
              createdAtEpochMs = target.createdAtEpochMs.takeIf { it > 0L } ?: nowMs,
              createdAtLabel = target.createdAt,
              paymentMethod = "USDT ${target.network.shortName}",
              payoutWallet = target.network.displayName,
              payoutUpi = target.recipientAddress,
              transactionId = result.normalizedTxHash,
              status = "Success",
              note = "USDT deposit verified on recheck",
              actor = "system",
              sourceKind = "USDT_DEPOSIT",
            )
          }
          persistCurrentAccountSnapshot()
          val ptsMsg = if (earnedPts > 0.0) " +${formatAmount(earnedPts)} pts earned." else ""
          onDone(true, "Payment verified successfully! Balance credited.$ptsMsg")
        }
        is UsdtVerificationResult.Pending -> {
          _uiState.update { state ->
            state.copy(
              usdtDeposits =
                state.usdtDeposits.map {
                  if (it.id == depositId) it.copy(verificationMessage = result.message) else it
                },
              isLoading = false,
              loadingMessage = "",
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.updateUsdtDepositProof(
              depositId = depositId,
              txHash = target.txHash,
              screenshotUri = target.screenshotUri,
              verificationMessage = result.message,
              reviewStartedAtEpochMs = target.reviewStartedAtEpochMs,
              reviewExpiresAtEpochMs = target.reviewExpiresAtEpochMs,
            )
          }
          persistCurrentAccountSnapshot()
          onDone(true, result.message)
        }
        is UsdtVerificationResult.Rejected -> {
          _uiState.update { state ->
            state.copy(
              usdtDeposits =
                state.usdtDeposits.map {
                  if (it.id == depositId) {
                    it.copy(status = TxStatus.FAILED, verificationMessage = result.reason, isAwaitingPayment = false)
                  } else it
                },
              isLoading = false,
              loadingMessage = "",
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.completeOrFailUsdtDeposit(
              depositId = depositId,
              status = TxStatus.FAILED,
              verifiedAmountUsdt = null,
              creditedToBalance = false,
              verificationMessage = result.reason,
            )
          }
          val stRej = _uiState.value
          upsertLocalAndCloudOrderRecord(
            orderCode = target.orderCode,
            userId = stRej.activeUserId.ifBlank { stRej.profile.userId },
            userName = stRej.profile.displayName.ifBlank { "PNP Member" },
            amountInr = convertUsdtToInr(target.requestedAmountUsdt),
            createdAtEpochMs = target.createdAtEpochMs.takeIf { it > 0L } ?: nowMillis(),
            createdAtLabel = target.createdAt,
            paymentMethod = "USDT ${target.network.shortName}",
            payoutWallet = target.network.displayName,
            payoutUpi = target.recipientAddress,
            transactionId = target.txHash.orEmpty(),
            status = "Failed",
            note = result.reason,
            actor = "system",
            sourceKind = "USDT_DEPOSIT",
          )
          persistCurrentAccountSnapshot()
          onDone(false, result.reason)
        }
      }
    }
  }

  fun requestUsdtDepositPreview(
    network: UsdtNetwork,
    amountUsdt: Double,
    txHash: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    if (!amountUsdt.isFinite() || amountUsdt < MINIMUM_USDT_DEPOSIT) {
      onDone(false, MINIMUM_USDT_DEPOSIT_ERROR)
      return
    }
    if (amountUsdt > MAXIMUM_USDT_DEPOSIT) {
      onDone(false, MAXIMUM_USDT_DEPOSIT_ERROR)
      return
    }
    viewModelScope.launch {
      setLoading(true, "Verifying ${network.displayName} USDT deposit...")
      val roundedUsdt = amountUsdt.roundToTwoDecimals()
      val creditedSnapshot = _uiState.value.creditedTxHashes
      val result =
        usdtVerificationService.verifyDeposit(
          network = network,
          expectedAmountUsdt = roundedUsdt,
          txHash = txHash,
          alreadyCreditedHashes = creditedSnapshot,
        )
      val code = generateOrderCode("USD")
      val nowLabel = currentTimestampLabel()
      val nowMs = System.currentTimeMillis()

      when (result) {
        is UsdtVerificationResult.Verified -> {
          var duplicateBlocked = false
          val verifiedDepositId = "usdt-$nowMs-${idSeq.getAndIncrement()}"
          var addedInr = 0.0
          var cloudVerifiedDeposit: UsdtDepositRecord? = null
          var cloudVerifiedTx: DemoTransaction? = null
          _uiState.update { state ->
            if (result.normalizedTxHash in state.creditedTxHashes) {
              duplicateBlocked = true
              state.copy(isLoading = false, loadingMessage = "")
            } else {
              val verifiedAmount = result.verifiedAmountUsdt.roundToTwoDecimals()
              addedInr = convertUsdtToInr(verifiedAmount)
              val depositRecord =
                UsdtDepositRecord(
                  id = verifiedDepositId,
                  orderCode = code,
                  network = network,
                  recipientAddress = result.recipientAddress,
                  tokenContract = result.tokenContract,
                  requestedAmountUsdt = roundedUsdt,
                  verifiedAmountUsdt = verifiedAmount,
                  txHash = result.normalizedTxHash,
                  status = TxStatus.SUCCESS,
                  verificationMessage = result.message,
                  createdAt = nowLabel,
                  creditedToBalance = true,
                  createdAtEpochMs = nowMs,
                )
              cloudVerifiedDeposit = depositRecord
              val newTx =
                DemoTransaction(
                  id = "tx-$nowMs-${idSeq.getAndIncrement()}",
                  orderCode = code,
                  title = "USDT Deposit Verified (${network.displayName})",
                  tab = TransactionTab.RECEIVE,
                  currency = CurrencyType.USDT,
                  amount = verifiedAmount,
                  rewardAmount = calculateCashbackReward(verifiedAmount),
                  date = nowLabel,
                  status = TxStatus.SUCCESS,
                  createdAtEpochMs = nowMs,
                )
              cloudVerifiedTx = newTx
              state.copy(
                selectedUsdtNetwork = network,
                previewBalanceUsdt = (state.previewBalanceUsdt + verifiedAmount).roundToTwoDecimals(),
                creditedTxHashes = state.creditedTxHashes + result.normalizedTxHash,
                lifetimeAddingInr = (state.lifetimeAddingInr + addedInr).roundToTwoDecimals(),
                dailyAddingInr = (state.dailyAddingInr + addedInr).roundToTwoDecimals(),
                usdtDeposits = listOf(depositRecord) + state.usdtDeposits,
                transactions = upsertTransactionInList(state.transactions, newTx),
                isLoading = false,
                loadingMessage = "",
              )
            }
          }
          if (duplicateBlocked) {
            onDone(false, "Duplicate transaction detected. Duplicate credits are blocked.")
          } else {
            val earnedPts =
              awardDepositPointsForVerifiedTx(
                depositTxId = verifiedDepositId,
                verifiedAmountInr = addedInr,
                referenceCode = result.normalizedTxHash,
                noteTitle = "USDT Deposit Points (${network.displayName})",
              )
            if (hasActiveFirebaseSession()) {
              cloudVerifiedDeposit?.let { firestoreRepo?.createUsdtDeposit(it) }
              cloudVerifiedTx?.let { firestoreRepo?.createTransaction(it) }
            }
            recordVerifiedDepositForReferral(
              depositTxId = verifiedDepositId,
              depositAmountInr = addedInr,
              txStatus = TxStatus.SUCCESS,
            )
            persistCurrentAccountSnapshot()
            val ptsMsg =
              if (earnedPts > 0.0) " +${formatAmount(earnedPts)} pts earned." else ""
            onDone(
              true,
              "Verified ${formatAmount(result.verifiedAmountUsdt)} USDT on ${network.displayName} ($code). Balance updated.$ptsMsg",
            )
          }
        }

        is UsdtVerificationResult.Pending -> {
          val hashLabel =
            result.normalizedTxHash?.let { "TX: ${it.take(10)}..." } ?: "Awaiting Verification"
          val depositRecord =
            UsdtDepositRecord(
              id = "usdt-$nowMs-${idSeq.getAndIncrement()}",
              orderCode = code,
              network = network,
              recipientAddress = network.walletAddress,
              tokenContract = network.usdtContractAddress,
              requestedAmountUsdt = roundedUsdt,
              verifiedAmountUsdt = null,
              txHash = result.normalizedTxHash,
              status = TxStatus.PENDING,
              verificationMessage = result.message,
              createdAt = nowLabel,
              creditedToBalance = false,
              reviewStartedAtEpochMs = nowMs,
              reviewExpiresAtEpochMs = nowMs + USDT_REVIEW_WINDOW_MILLIS,
            )
          val newTx =
            DemoTransaction(
              id = "tx-$nowMs-${idSeq.getAndIncrement()}",
              orderCode = code,
              title = "USDT Deposit (${network.displayName} • $hashLabel)",
              tab = TransactionTab.RECEIVE,
              currency = CurrencyType.USDT,
              amount = roundedUsdt,
              rewardAmount = calculateCashbackReward(roundedUsdt),
              date = nowLabel,
              status = TxStatus.PENDING,
            )
          _uiState.update { state ->
            state.copy(
              selectedUsdtNetwork = network,
              usdtDeposits = listOf(depositRecord) + state.usdtDeposits,
              transactions = upsertTransactionInList(state.transactions, newTx),
              isLoading = false,
              loadingMessage = "",
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.createUsdtDeposit(depositRecord)
            firestoreRepo?.createTransaction(newTx)
          }
          persistCurrentAccountSnapshot()
          onDone(true, result.message)
        }

        is UsdtVerificationResult.Rejected -> {
          var failedDepositCloud: UsdtDepositRecord? = null
          var failedTxCloud: DemoTransaction? = null
          if (result.recordAsFailed) {
            val depositRecord =
              UsdtDepositRecord(
                id = "usdt-$nowMs-${idSeq.getAndIncrement()}",
                orderCode = code,
                network = network,
                recipientAddress = network.walletAddress,
                tokenContract = network.usdtContractAddress,
                requestedAmountUsdt = roundedUsdt,
                verifiedAmountUsdt = null,
                txHash = result.normalizedTxHash,
                status = TxStatus.FAILED,
                verificationMessage = result.reason,
                createdAt = nowLabel,
                creditedToBalance = false,
              )
            val failedTx =
              DemoTransaction(
                id = "tx-$nowMs-${idSeq.getAndIncrement()}",
                orderCode = code,
                title = "USDT Deposit Failed (${network.displayName})",
                tab = TransactionTab.RECEIVE,
                currency = CurrencyType.USDT,
                amount = roundedUsdt,
                rewardAmount = 0.0,
                date = nowLabel,
                status = TxStatus.FAILED,
              )
            failedDepositCloud = depositRecord
            failedTxCloud = failedTx
            _uiState.update { state ->
              state.copy(
                selectedUsdtNetwork = network,
                usdtDeposits = listOf(depositRecord) + state.usdtDeposits,
                transactions = upsertTransactionInList(state.transactions, failedTx),
                isLoading = false,
                loadingMessage = "",
              )
            }
          } else {
            _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
          }
          if (result.recordAsFailed) {
            if (hasActiveFirebaseSession()) {
              failedDepositCloud?.let { firestoreRepo?.createUsdtDeposit(it) }
              failedTxCloud?.let { firestoreRepo?.createTransaction(it) }
            }
            persistCurrentAccountSnapshot()
          }
          onDone(false, result.reason)
        }
      }
    }
  }

  fun requestWithdrawalPreview(amountInr: Double, targetUpi: String, onDone: (String) -> Unit) {
    if (!requireOnline(onDone)) return
    if (!isValidWithdrawalAmount(amountInr)) {
      onDone(MINIMUM_WITHDRAWAL_ERROR)
      return
    }
    viewModelScope.launch {
      setLoading(true, "Checking withdrawal eligibility...")
      delay(300L)
      _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
      onDone(
        "₹${formatAmount(_uiState.value.previewBalanceInr)} requires an authorized backend & payment provider configured via AUTH_API_BASE_URL to withdraw ₹${formatAmount(amountInr)} to $targetUpi."
      )
    }
  }

  fun refreshWallet(onDone: (Boolean, String) -> Unit = { _, _ -> }) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      val state = _uiState.value
      setLoading(true, "Refreshing wallet...")
      when (val result = walletService.fetchWallet(state.activeUserId)) {
        is WalletLoadResult.Loaded -> {
          val fetchedTxs = result.transactions
          _uiState.update { current ->
            val updatedBalance = result.balanceInr ?: current.previewBalanceInr
            current.copy(
              previewBalanceInr = updatedBalance,
              previewBalanceUsdt = convertInrToUsdt(updatedBalance),
              upiAccounts = result.upiAccounts ?: current.upiAccounts,
              walletTransactions = fetchedTxs ?: current.walletTransactions,
              isLoading = false,
              loadingMessage = "",
            )
          }
          fetchedTxs
            ?.filter { it.type == WalletTxType.DEPOSIT && it.status == TxStatus.SUCCESS }
            ?.forEach { wtx ->
              awardDepositPointsForVerifiedTx(
                depositTxId = wtx.id,
                verifiedAmountInr = wtx.amount,
                referenceCode = wtx.id,
                noteTitle = "Verified Pay In Points",
              )
            }
          persistCurrentAccountSnapshot()
          onDone(true, result.message)
        }
        is WalletLoadResult.Error -> {
          _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
          onDone(false, result.message)
        }
      }
    }
  }

  fun verifyWalletDeposit(
    transactionId: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      val state = _uiState.value
      setLoading(true, "Verifying deposit status...")
      when (val result = walletService.verifyDepositStatus(state.activeUserId, transactionId)) {
        is WalletDepositVerifyResult.Verified -> {
          val verifiedAmt = result.verifiedAmountInr.roundToTwoDecimals()
          val nowMs = System.currentTimeMillis()
          var alreadyCredited = false
          _uiState.update { current ->
            if (transactionId in current.awardedDepositTxIds) {
              alreadyCredited = true
              current.copy(isLoading = false, loadingMessage = "")
            } else {
              val hasWalletTx = current.walletTransactions.any { it.id == transactionId }
              val updatedWtx =
                if (hasWalletTx) {
                  current.walletTransactions.map {
                    if (it.id == transactionId) result.transaction else it
                  }
                } else {
                  listOf(result.transaction) + current.walletTransactions
                }
              val newLedgerTx =
                DemoTransaction(
                  id = "tx-vrf-$nowMs-${idSeq.getAndIncrement()}",
                  orderCode = transactionId,
                  title = "Wallet Pay In Verified",
                  tab = TransactionTab.RECEIVE,
                  currency = CurrencyType.INR,
                  amount = verifiedAmt,
                  rewardAmount = 0.0,
                  date = currentTimestampLabel(),
                  status = TxStatus.SUCCESS,
                  createdAtEpochMs = nowMs,
                )
              val newBal = (current.previewBalanceInr + verifiedAmt).roundToTwoDecimals()
              current.copy(
                previewBalanceInr = newBal,
                previewBalanceUsdt = convertInrToUsdt(newBal),
                walletTransactions = updatedWtx,
                transactions = upsertTransactionInList(current.transactions, newLedgerTx),
                isLoading = false,
                loadingMessage = "",
              )
            }
          }
          if (alreadyCredited) {
            onDone(false, "Deposit $transactionId already verified.")
          } else {
            val earnedPts =
              awardDepositPointsForVerifiedTx(
                depositTxId = transactionId,
                verifiedAmountInr = verifiedAmt,
                referenceCode = transactionId,
                noteTitle = "Verified Pay In Points",
              )
            recordVerifiedDepositForReferral(
              depositTxId = transactionId,
              depositAmountInr = verifiedAmt,
              txStatus = TxStatus.SUCCESS,
            )
            persistCurrentAccountSnapshot()
            onDone(
              true,
              "Deposit verified! ₹${formatAmount(verifiedAmt)} credited and ${formatAmount(earnedPts)} pts awarded.",
            )
          }
        }
        is WalletDepositVerifyResult.Pending -> {
          _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
          onDone(false, result.message)
        }
        is WalletDepositVerifyResult.Rejected -> {
          _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
          onDone(false, result.reason)
        }
      }
    }
  }

  fun saveUpiAccount(
    provider: UpiProvider,
    rawUpiId: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      val state = _uiState.value
      setLoading(true, "Saving ${provider.displayName} UPI...")
      when (
        val result =
          walletService.saveUpiAccount(
            userId = state.activeUserId,
            provider = provider,
            upiId = rawUpiId,
            existingAccounts = state.upiAccounts,
          )
      ) {
        is WalletUpiMutationResult.Saved -> {
          val nowMs = nowMillis()
          _uiState.update { current ->
            val updatedList = current.upiAccounts.filterNot { it.id == result.account.id } + result.account
            val withUpis =
              current.copy(
                upiAccounts = updatedList,
                isLoading = false,
                loadingMessage = "",
              )
            val (w, a, u) = resolveVerifiedUserPayoutDetails(withUpis, nowMs)
            withUpis.copy(
              profile = withUpis.profile.copy(payoutWallet = w, payoutAccount = a, payoutUpi = u)
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.saveUpiAccount(result.account)
          }
          marketplaceCoordinator.syncUpiAccountVerificationState(result.account)
          persistCurrentAccountSnapshot()
          onDone(true, result.message)
        }
        is WalletUpiMutationResult.Deleted -> {
          _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
          onDone(true, result.message)
        }
        is WalletUpiMutationResult.Rejected -> {
          _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
          onDone(false, result.reason)
        }
      }
    }
  }

  fun deleteUpiAccount(
    upiAccountId: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      val state = _uiState.value
      setLoading(true, "Removing UPI ID...")
      when (val result = walletService.deleteUpiAccount(state.activeUserId, upiAccountId)) {
        is WalletUpiMutationResult.Deleted -> {
          val nowMs = nowMillis()
          _uiState.update { current ->
            val remaining = current.upiAccounts.filterNot { it.id == result.id }
            val withRemaining =
              current.copy(
                upiAccounts = remaining,
                isLoading = false,
                loadingMessage = "",
              )
            val (w, a, u) = resolveVerifiedUserPayoutDetails(withRemaining, nowMs)
            withRemaining.copy(
              profile = withRemaining.profile.copy(payoutWallet = w, payoutAccount = a, payoutUpi = u)
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.deleteUpiAccount(result.id)
          }
          persistCurrentAccountSnapshot()
          onDone(true, result.message)
        }
        is WalletUpiMutationResult.Saved -> {
          _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
          onDone(true, result.message)
        }
        is WalletUpiMutationResult.Rejected -> {
          _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
          onDone(false, result.reason)
        }
      }
    }
  }

  fun toggleUpiAccountEnabled(
    upiAccountId: String,
    enabled: Boolean,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      val state = _uiState.value
      val target = state.upiAccounts.firstOrNull { it.id == upiAccountId }
      if (target == null) {
        onDone(false, "Saved UPI ID not found.")
        return@launch
      }
      when (
        val result =
          walletService.setUpiAccountEnabled(
            userId = state.activeUserId,
            upiAccountId = target.id,
            enabled = enabled,
          )
      ) {
        is WalletUpiMutationResult.Saved -> {
          val updatedAccount = target.copy(isEnabled = result.account.isEnabled)
          val nowMs = nowMillis()
          _uiState.update { current ->
            val updatedList =
              current.upiAccounts.map { if (it.id == updatedAccount.id) updatedAccount else it }
            val withUpis = current.copy(upiAccounts = updatedList)
            val (w, a, u) = resolveVerifiedUserPayoutDetails(withUpis, nowMs)
            withUpis.copy(
              profile = withUpis.profile.copy(payoutWallet = w, payoutAccount = a, payoutUpi = u)
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.updateUpiAccountEnabled(updatedAccount.id, updatedAccount.isEnabled)
          }
          marketplaceCoordinator.syncUpiAccountVerificationState(updatedAccount)
          persistCurrentAccountSnapshot()
          onDone(true, result.message)
        }
        is WalletUpiMutationResult.Rejected -> onDone(false, result.reason)
        is WalletUpiMutationResult.Deleted -> onDone(true, result.message)
      }
    }
  }

  fun verifyUpiAccount(
    upiAccountId: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      val state = _uiState.value
      val target = state.upiAccounts.firstOrNull { it.id == upiAccountId }
      if (target == null) {
        onDone(false, "Saved UPI ID not found.")
        return@launch
      }
      setLoading(true, "Verifying ${target.upiId}...")
      when (val result = walletService.verifyUpiAccount(state.activeUserId, target)) {
        is WalletUpiMutationResult.Saved -> {
          val nowMs = nowMillis()
          _uiState.update { current ->
            val updatedList =
              current.upiAccounts.map { if (it.id == result.account.id) result.account else it }
            val withUpis =
              current.copy(
                upiAccounts = updatedList,
                isLoading = false,
                loadingMessage = "",
              )
            val (w, a, u) = resolveVerifiedUserPayoutDetails(withUpis, nowMs)
            withUpis.copy(
              profile = withUpis.profile.copy(payoutWallet = w, payoutAccount = a, payoutUpi = u)
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.updateUpiAccountVerification(result.account)
          }
          marketplaceCoordinator.syncUpiAccountVerificationState(result.account)
          persistCurrentAccountSnapshot()
          onDone(true, result.message)
        }
        is WalletUpiMutationResult.Rejected -> {
          val nowMs = nowMillis()
          val failedAccount =
            target.copy(
              isVerified = false,
              verifiedAtEpochMs = null,
              verificationExpiresAtEpochMs = null,
              verificationMessage = result.reason,
              verificationStatus = result.verificationStatus,
            )
          _uiState.update { current ->
            val updatedList =
              current.upiAccounts.map { if (it.id == failedAccount.id) failedAccount else it }
            val withUpis =
              current.copy(
                upiAccounts = updatedList,
                isLoading = false,
                loadingMessage = "",
              )
            val (w, a, u) = resolveVerifiedUserPayoutDetails(withUpis, nowMs)
            withUpis.copy(
              profile = withUpis.profile.copy(payoutWallet = w, payoutAccount = a, payoutUpi = u)
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.updateUpiAccountVerification(failedAccount)
          }
          marketplaceCoordinator.syncUpiAccountVerificationState(failedAccount)
          persistCurrentAccountSnapshot()
          onDone(false, result.reason)
        }
        is WalletUpiMutationResult.Deleted -> {
          _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
          onDone(false, result.message)
        }
      }
    }
  }

  fun submitWalletDeposit(
    amountInr: Double,
    onRedirectUrl: (String) -> Unit,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      val state = _uiState.value
      setLoading(true, "Preparing Pay In...")
      when (val result = walletService.initiateDeposit(state.activeUserId, amountInr)) {
        is WalletDepositResult.GatewayRedirect -> {
          val nowMs = System.currentTimeMillis()
          val ledgerTx =
            DemoTransaction(
              id = "tx-$nowMs",
              orderCode = generateOrderCode("PAY"),
              title = "Wallet Pay In (Gateway Redirect)",
              tab = TransactionTab.RECEIVE,
              currency = CurrencyType.INR,
              amount = amountInr.roundToTwoDecimals(),
              rewardAmount = 0.0,
              date = result.transaction.createdAt,
              status = TxStatus.PENDING,
              createdAtEpochMs = nowMs,
            )
          _uiState.update { current ->
            current.copy(
              walletTransactions = listOf(result.transaction) + current.walletTransactions,
              transactions = upsertTransactionInList(current.transactions, ledgerTx),
              previewPendingInr = (current.previewPendingInr + amountInr).roundToTwoDecimals(),
              isLoading = false,
              loadingMessage = "",
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.createTransaction(ledgerTx)
          }
          persistCurrentAccountSnapshot()
          onRedirectUrl(result.paymentUrl)
          onDone(true, result.message)
        }
        is WalletDepositResult.PendingVerification -> {
          val nowMs = System.currentTimeMillis()
          val ledgerTx =
            DemoTransaction(
              id = "tx-$nowMs",
              orderCode = generateOrderCode("PAY"),
              title = "Wallet Pay In (Pending Gateway)",
              tab = TransactionTab.RECEIVE,
              currency = CurrencyType.INR,
              amount = amountInr.roundToTwoDecimals(),
              rewardAmount = 0.0,
              date = result.transaction.createdAt,
              status = TxStatus.PENDING,
              createdAtEpochMs = nowMs,
            )
          _uiState.update { current ->
            current.copy(
              walletTransactions = listOf(result.transaction) + current.walletTransactions,
              transactions = upsertTransactionInList(current.transactions, ledgerTx),
              previewPendingInr = (current.previewPendingInr + amountInr).roundToTwoDecimals(),
              isLoading = false,
              loadingMessage = "",
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.createTransaction(ledgerTx)
          }
          persistCurrentAccountSnapshot()
          onDone(true, result.message)
        }
        is WalletDepositResult.Rejected -> {
          _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
          onDone(false, result.reason)
        }
      }
    }
  }

  fun submitWalletPayout(
    amountInr: Double,
    upiAccountId: String,
    requestId: String = "wdr-${System.currentTimeMillis()}-${idSeq.getAndIncrement()}",
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    if (!isValidWithdrawalAmount(amountInr)) {
      onDone(false, MINIMUM_WITHDRAWAL_ERROR)
      return
    }
    val initialState = _uiState.value
    val targetUpi = initialState.upiAccounts.firstOrNull { it.id == upiAccountId }
    if (targetUpi == null) {
      onDone(false, "Please select a saved UPI ID first.")
      return
    }
    viewModelScope.launch {
      withdrawalMutex.withLock {
        val state = _uiState.value
        val roundedAmt = amountInr.roundToTwoDecimals()
        if (requestId in state.processedWithdrawalRequestIds) {
          onDone(false, "Duplicate withdrawal request blocked.")
          return@withLock
        }
        if (roundedAmt > state.previewBalanceInr + 1e-6) {
          onDone(false, "Insufficient wallet balance for this payout.")
          return@withLock
        }
        val currentTargetUpi =
          state.upiAccounts.firstOrNull { it.id == upiAccountId } ?: targetUpi
        val checkNowMs = nowMillis()
        if (!currentTargetUpi.isEnabled) {
          onDone(
            false,
            "Selected UPI ID (${currentTargetUpi.upiId}) is disabled. Enable it before withdrawing.",
          )
          return@withLock
        }
        if (currentTargetUpi.isExpired(checkNowMs)) {
          onDone(
            false,
            "Verification for ${currentTargetUpi.upiId} has expired. Please re-verify before withdrawing.",
          )
          return@withLock
        }
        if (!currentTargetUpi.isVerified) {
          onDone(
            false,
            "Selected UPI ID (${currentTargetUpi.upiId}) must be verified before withdrawing.",
          )
          return@withLock
        }
        if (!walletService.isBackendConfigured) {
          onDone(
            false,
            "Live payouts require an authorized backend & payment provider configured via AUTH_API_BASE_URL. No funds were deducted.",
          )
          return@withLock
        }

        setLoading(true, "Submitting payout request...")
        val nowMs = System.currentTimeMillis()

        // Step 1: Atomically reserve payout funds before invoking payment gateway
        val reservedOk =
          if (state.isAuthenticated && state.activeUserId.isNotBlank()) {
            persistCurrentAccountSnapshot()
            when (
              val res =
                authService.reserveWithdrawal(
                  userId = state.activeUserId,
                  amountInr = roundedAmt,
                  requestId = requestId,
                )
            ) {
              is WithdrawalReserveResult.Reserved -> {
                applyAccountSnapshot(res.snapshot)
                true
              }
              is WithdrawalReserveResult.DuplicateRequest -> {
                applyAccountSnapshot(res.snapshot)
                _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
                onDone(false, res.message)
                false
              }
              is WithdrawalReserveResult.Rejected -> {
                _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
                onDone(false, res.reason)
                false
              }
            }
          } else {
            when (
              val res =
                applyWithdrawalReserveToSnapshot(
                  snapshot = buildSnapshotFromState(state),
                  amountInr = roundedAmt,
                  requestId = requestId,
                  nowEpochMs = nowMs,
                )
            ) {
              is WithdrawalReserveResult.Reserved -> {
                _uiState.update { current ->
                  current.copy(
                    previewBalanceInr = res.snapshot.previewBalanceInr,
                    previewBalanceUsdt = res.snapshot.previewBalanceUsdt,
                    reservedWithdrawalInr = res.snapshot.reservedWithdrawalInr,
                    processedWithdrawalRequestIds = res.snapshot.processedWithdrawalRequestIds,
                  )
                }
                true
              }
              is WithdrawalReserveResult.DuplicateRequest -> {
                _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
                onDone(false, res.message)
                false
              }
              is WithdrawalReserveResult.Rejected -> {
                _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
                onDone(false, res.reason)
                false
              }
            }
          }

        if (!reservedOk) return@withLock

        // Step 2: Execute payout against verified backend
        val result =
          walletService.submitPayout(
            userId = state.activeUserId,
            amountInr = roundedAmt,
            upiAccount = targetUpi,
            availableBalanceInr = state.previewBalanceInr,
            requestId = requestId,
          )
        when (result) {
          is WalletPayoutResult.Submitted -> {
            val ledgerTx =
              DemoTransaction(
                id = "tx-wdr-$nowMs-${idSeq.getAndIncrement()}",
                orderCode = generateOrderCode("WDR"),
                title = "Wallet Payout (${targetUpi.upiId})",
                tab = TransactionTab.PURCHASE,
                currency = CurrencyType.INR,
                amount = roundedAmt,
                rewardAmount = 0.0,
                date = result.transaction.createdAt,
                status = result.transaction.status,
                createdAtEpochMs = nowMs,
              )
            _uiState.update { current ->
              current.copy(
                reservedWithdrawalInr =
                  (current.reservedWithdrawalInr - roundedAmt).coerceAtLeast(0.0).roundToTwoDecimals(),
                walletTransactions = listOf(result.transaction) + current.walletTransactions,
                transactions = upsertTransactionInList(current.transactions, ledgerTx),
                isLoading = false,
                loadingMessage = "",
              )
            }
            persistCurrentAccountSnapshot()
            onDone(true, result.message)
          }
          is WalletPayoutResult.Rejected -> {
            // Step 3: Automatic refund of reserved balance on payout failure
            val currentAfterReserve = _uiState.value
            val dateLabel = currentTimestampLabel()
            if (currentAfterReserve.isAuthenticated && currentAfterReserve.activeUserId.isNotBlank()) {
              persistCurrentAccountSnapshot()
              val rfd =
                authService.refundFailedWithdrawal(
                  userId = currentAfterReserve.activeUserId,
                  amountInr = roundedAmt,
                  requestId = requestId,
                  reason = result.reason,
                )
              if (rfd is WithdrawalRefundResult.Refunded) {
                applyAccountSnapshot(rfd.snapshot)
              } else {
                _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
              }
            } else {
              val rfd =
                applyWithdrawalRefundToSnapshot(
                  snapshot = buildSnapshotFromState(currentAfterReserve),
                  amountInr = roundedAmt,
                  requestId = requestId,
                  reason = result.reason,
                  nowEpochMs = nowMs,
                  dateLabel = dateLabel,
                )
              if (rfd is WithdrawalRefundResult.Refunded) {
                _uiState.update { current ->
                  current.copy(
                    previewBalanceInr = rfd.snapshot.previewBalanceInr,
                    previewBalanceUsdt = rfd.snapshot.previewBalanceUsdt,
                    reservedWithdrawalInr = rfd.snapshot.reservedWithdrawalInr,
                    walletTransactions = rfd.snapshot.walletTransactions,
                    isLoading = false,
                    loadingMessage = "",
                  )
                }
              } else {
                _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
              }
            }
            val failedLedgerTx =
              DemoTransaction(
                id = "tx-wdr-fail-$nowMs-${idSeq.getAndIncrement()}",
                orderCode = generateOrderCode("WDR"),
                title = "Wallet Payout Failed (${targetUpi.upiId} • Refunded)",
                tab = TransactionTab.PURCHASE,
                currency = CurrencyType.INR,
                amount = roundedAmt,
                rewardAmount = 0.0,
                date = dateLabel,
                status = TxStatus.FAILED,
                createdAtEpochMs = nowMs,
              )
            _uiState.update { current ->
              current.copy(
                transactions = upsertTransactionInList(current.transactions, failedLedgerTx),
                isLoading = false,
                loadingMessage = "",
              )
            }
            persistCurrentAccountSnapshot()
            onDone(false, "${result.reason} ₹${formatAmount(roundedAmt)} refunded automatically.")
          }
        }
      }
    }
  }

  fun submitPremiumWithdrawalRequest(
    mode: WithdrawalMethodOption,
    amount: Double,
    destination: String,
    usdtNetwork: UsdtNetwork = _uiState.value.selectedUsdtNetwork,
    requestId: String = "pwdr-${System.currentTimeMillis()}-${idSeq.getAndIncrement()}",
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val cleanDestination = destination.trim()
    val preState = _uiState.value
    when (
      val validation =
        validateWithdrawalRequest(
          mode = mode,
          amount = amount,
          destination = cleanDestination,
          usdtNetwork = usdtNetwork,
          availableBalanceInr = preState.previewBalanceInr,
          eligibleVerifiedCashbackInr = preState.actualPayableRewardInr,
        )
    ) {
      is WithdrawalValidationResult.Invalid -> {
        onDone(false, validation.reason)
        return
      }
      is WithdrawalValidationResult.Valid -> Unit
    }

    viewModelScope.launch {
      withdrawalMutex.withLock {
        val state = _uiState.value
        val roundedAmount = amount.roundToTwoDecimals()
        val amountInrEquivalent =
          if (mode.isUsdt) convertUsdtToInr(roundedAmount) else roundedAmount

        when (
          val validation =
            validateWithdrawalRequest(
              mode = mode,
              amount = roundedAmount,
              destination = cleanDestination,
              usdtNetwork = usdtNetwork,
              availableBalanceInr = state.previewBalanceInr,
              eligibleVerifiedCashbackInr = state.actualPayableRewardInr,
            )
        ) {
          is WithdrawalValidationResult.Invalid -> {
            onDone(false, validation.reason)
            return@withLock
          }
          is WithdrawalValidationResult.Valid -> Unit
        }

        if (requestId in state.processedWithdrawalRequestIds) {
          onDone(false, "Duplicate withdrawal request blocked.")
          return@withLock
        }

        val nowMs = nowMillis()
        val dateLabel = currentTimestampLabel()
        if (!mode.isUsdt) {
          val matchingWalletUpi =
            state.upiAccounts.firstOrNull { it.upiId.equals(cleanDestination, ignoreCase = true) }
          val matchingCoreUpi =
            state.upiDetails.firstOrNull {
              it.userId == state.activeUserId && it.upiId.equals(cleanDestination, ignoreCase = true)
            }
          when {
            matchingWalletUpi != null -> {
              if (!matchingWalletUpi.isEnabled) {
                onDone(
                  false,
                  "UPI ID (${matchingWalletUpi.upiId}) is disabled. Enable it before withdrawing.",
                )
                return@withLock
              }
              if (matchingWalletUpi.isExpired(nowMs)) {
                onDone(
                  false,
                  "UPI verification for ${matchingWalletUpi.upiId} has expired. Please re-verify.",
                )
                return@withLock
              }
              if (!matchingWalletUpi.isVerified) {
                onDone(
                  false,
                  "UPI ID (${matchingWalletUpi.upiId}) must be verified before withdrawing.",
                )
                return@withLock
              }
            }
            matchingCoreUpi != null -> {
              if (!matchingCoreUpi.isEnabled) {
                onDone(
                  false,
                  "UPI ID (${matchingCoreUpi.upiId}) is disabled. Enable it before withdrawing.",
                )
                return@withLock
              }
              if (matchingCoreUpi.isExpired(nowMs)) {
                onDone(
                  false,
                  "UPI verification for ${matchingCoreUpi.upiId} has expired. Please re-verify.",
                )
                return@withLock
              }
              if (matchingCoreUpi.verificationStatus != BankAccountVerificationStatus.VERIFIED) {
                onDone(
                  false,
                  "UPI ID (${matchingCoreUpi.upiId}) must be verified before withdrawing.",
                )
                return@withLock
              }
            }
            else -> {
              onDone(
                false,
                "Add, enable, and verify UPI ID ($cleanDestination) in My Wallet before withdrawing.",
              )
              return@withLock
            }
          }
        }
        val bonusInr =
          if (mode == WithdrawalMethodOption.INR_MANUAL) {
            computeQualifyingFirstDepositBonus(state.totalDepositsInr)
          } else {
            0.0
          }
        val currency = if (mode.isUsdt) CurrencyType.USDT else CurrencyType.INR
        val uidSnapshot = state.activeUserId.ifBlank { state.profile.userId }
        val userNameSnapshot = state.profile.displayName.ifBlank { "PNP Member" }
        val walletAppLabel =
          if (mode.isUsdt) {
            usdtNetwork.displayName
          } else {
            state.upiAccounts.firstOrNull { it.upiId.equals(cleanDestination, ignoreCase = true) }
              ?.provider?.displayName
              ?: state.profile.payoutWallet.ifBlank { "UPI" }
          }

        if (!walletService.isBackendConfigured) {
          val pendingId = generateOrderCode("WDR")
          val pendingRecord =
            WithdrawalRecord(
              id = pendingId,
              requestId = requestId,
              userId = uidSnapshot,
              userName = userNameSnapshot,
              mode = mode,
              currency = currency,
              amount = roundedAmount,
              amountInrEquivalent = amountInrEquivalent,
              destination = cleanDestination,
              payoutWallet = walletAppLabel,
              usdtNetwork = if (mode.isUsdt) usdtNetwork else null,
              status = WithdrawalStatusStage.PENDING,
              statusMessage =
                "Pending backend verification (AUTH_API_BASE_URL not configured). Balance unchanged.",
              qualifyingBonusInr = bonusInr,
              statusHistory =
                listOf(
                  OrderStatusHistoryEntry(
                    status = "Pending",
                    changedAtEpochMs = nowMs,
                    changedAtLabel = dateLabel,
                    note = "${mode.title} withdrawal requested",
                    changedBy = uidSnapshot,
                  )
                ),
              createdAt = dateLabel,
              createdAtEpochMs = nowMs,
            )
          _uiState.update { current ->
            current.copy(
              selectedUsdtNetwork = if (mode.isUsdt) usdtNetwork else current.selectedUsdtNetwork,
              withdrawalRequests = listOf(pendingRecord) + current.withdrawalRequests,
            )
          }
          upsertLocalAndCloudOrderRecord(
            orderCode = pendingId,
            userId = uidSnapshot,
            userName = userNameSnapshot,
            amountInr = amountInrEquivalent,
            createdAtEpochMs = nowMs,
            createdAtLabel = dateLabel,
            paymentMethod = mode.title,
            payoutWallet = walletAppLabel,
            payoutUpi = cleanDestination,
            transactionId = "",
            status = "Pending",
            note = pendingRecord.statusMessage,
            actor = uidSnapshot,
            sourceKind = "WITHDRAWAL",
          )
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.createWithdrawal(pendingRecord)
          }
          persistCurrentAccountSnapshot()
          val unitStr =
            if (mode.isUsdt) "${formatAmount(roundedAmount)} USDT (${usdtNetwork.shortName})"
            else "₹${formatAmount(roundedAmount)}"
          onDone(
            false,
            "Withdrawal ($unitStr) logged as Pending. Live payouts require an authorized backend configured via AUTH_API_BASE_URL; no funds were deducted.",
          )
          return@withLock
        }

        setLoading(
          true,
          if (mode.isAutomatic) "Auto processing ${mode.title}..." else "Submitting ${mode.title}...",
        )

        val allowInclusive500 = mode == WithdrawalMethodOption.INR_MANUAL || mode.isUsdt
        val reservedOk =
          if (state.isAuthenticated && state.activeUserId.isNotBlank()) {
            persistCurrentAccountSnapshot()
            when (
              val res =
                authService.reserveWithdrawal(
                  userId = state.activeUserId,
                  amountInr = amountInrEquivalent,
                  requestId = requestId,
                  allowInclusive500 = allowInclusive500,
                )
            ) {
              is WithdrawalReserveResult.Reserved -> {
                applyAccountSnapshot(res.snapshot)
                true
              }
              is WithdrawalReserveResult.DuplicateRequest -> {
                applyAccountSnapshot(res.snapshot)
                _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
                onDone(false, res.message)
                false
              }
              is WithdrawalReserveResult.Rejected -> {
                _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
                onDone(false, res.reason)
                false
              }
            }
          } else {
            when (
              val res =
                applyWithdrawalReserveToSnapshot(
                  snapshot = buildSnapshotFromState(state),
                  amountInr = amountInrEquivalent,
                  requestId = requestId,
                  nowEpochMs = nowMs,
                  allowInclusive500 = allowInclusive500,
                )
            ) {
              is WithdrawalReserveResult.Reserved -> {
                _uiState.update { current ->
                  current.copy(
                    previewBalanceInr = res.snapshot.previewBalanceInr,
                    previewBalanceUsdt = res.snapshot.previewBalanceUsdt,
                    reservedWithdrawalInr = res.snapshot.reservedWithdrawalInr,
                    processedWithdrawalRequestIds = res.snapshot.processedWithdrawalRequestIds,
                  )
                }
                true
              }
              is WithdrawalReserveResult.DuplicateRequest -> {
                _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
                onDone(false, res.message)
                false
              }
              is WithdrawalReserveResult.Rejected -> {
                _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
                onDone(false, res.reason)
                false
              }
            }
          }

        if (!reservedOk) return@withLock

        val payoutChannel =
          if (mode.isUsdt) {
            UpiAccount(
              id = "usdt-${usdtNetwork.shortName.lowercase()}",
              provider = UpiProvider.PHONEPE,
              upiId = "${usdtNetwork.shortName}:$cleanDestination",
            )
          } else {
            state.upiAccounts.firstOrNull { it.upiId.equals(cleanDestination, ignoreCase = true) }
              ?: UpiAccount(
                id = "upi-manual-${idSeq.getAndIncrement()}",
                provider = UpiProvider.PHONEPE,
                upiId = cleanDestination,
              )
          }

        when (
          val result =
            walletService.submitPayout(
              userId = state.activeUserId,
              amountInr = amountInrEquivalent,
              upiAccount = payoutChannel,
              availableBalanceInr = state.previewBalanceInr,
              requestId = requestId,
              allowInclusive500 = allowInclusive500,
            )
        ) {
          is WalletPayoutResult.Submitted -> {
            val stage =
              when {
                result.transaction.status == TxStatus.SUCCESS -> WithdrawalStatusStage.WITHDRAWAL_RECEIVED
                mode.isAutomatic -> WithdrawalStatusStage.PROCESSING
                else -> WithdrawalStatusStage.PENDING
              }
            val orderCode = generateOrderCode("WDR")
            val stageLabel =
              when (stage) {
                WithdrawalStatusStage.WITHDRAWAL_RECEIVED,
                WithdrawalStatusStage.COMPLETED -> "Completed"
                else -> "Pending"
              }
            val record =
              WithdrawalRecord(
                id = orderCode,
                requestId = requestId,
                userId = uidSnapshot,
                userName = userNameSnapshot,
                mode = mode,
                currency = currency,
                amount = roundedAmount,
                amountInrEquivalent = amountInrEquivalent,
                destination = cleanDestination,
                payoutWallet = walletAppLabel,
                usdtNetwork = if (mode.isUsdt) usdtNetwork else null,
                status = stage,
                statusMessage = result.message,
                qualifyingBonusInr = bonusInr,
                transactionId = result.transaction.id,
                statusHistory =
                  listOf(
                    OrderStatusHistoryEntry(
                      status = stageLabel,
                      changedAtEpochMs = nowMs,
                      changedAtLabel = result.transaction.createdAt.ifBlank { dateLabel },
                      note = result.message,
                      changedBy = uidSnapshot,
                    )
                  ),
                createdAt = result.transaction.createdAt.ifBlank { dateLabel },
                createdAtEpochMs = nowMs,
              )
            val ledgerTx =
              DemoTransaction(
                id = "tx-pwdr-$nowMs-${idSeq.getAndIncrement()}",
                orderCode = orderCode,
                title = "${mode.title} ($cleanDestination)",
                tab = TransactionTab.PURCHASE,
                currency = currency,
                amount = roundedAmount,
                rewardAmount = 0.0,
                date = record.createdAt,
                status = result.transaction.status,
                createdAtEpochMs = nowMs,
              )
            _uiState.update { current ->
              val remainingCashback =
                if (mode == WithdrawalMethodOption.INR_AUTO) {
                  (current.actualPayableRewardInr - amountInrEquivalent)
                    .coerceAtLeast(0.0)
                    .roundToTwoDecimals()
                } else {
                  current.actualPayableRewardInr
                }
              current.copy(
                selectedUsdtNetwork = if (mode.isUsdt) usdtNetwork else current.selectedUsdtNetwork,
                actualPayableRewardInr = remainingCashback,
                reservedWithdrawalInr =
                  (current.reservedWithdrawalInr - amountInrEquivalent)
                    .coerceAtLeast(0.0)
                    .roundToTwoDecimals(),
                walletTransactions = listOf(result.transaction) + current.walletTransactions,
                withdrawalRequests = listOf(record) + current.withdrawalRequests,
                transactions = upsertTransactionInList(current.transactions, ledgerTx),
                isLoading = false,
                loadingMessage = "",
              )
            }
            upsertLocalAndCloudOrderRecord(
              orderCode = orderCode,
              userId = uidSnapshot,
              userName = userNameSnapshot,
              amountInr = amountInrEquivalent,
              createdAtEpochMs = nowMs,
              createdAtLabel = record.createdAt,
              paymentMethod = mode.title,
              payoutWallet = walletAppLabel,
              payoutUpi = cleanDestination,
              transactionId = result.transaction.id,
              status = stageLabel,
              note = result.message,
              actor = uidSnapshot,
              sourceKind = "WITHDRAWAL",
            )
            if (hasActiveFirebaseSession()) {
              firestoreRepo?.createWithdrawal(record)
              firestoreRepo?.createTransaction(ledgerTx)
            }
            persistCurrentAccountSnapshot()
            onDone(true, "${mode.title} • ${stage.label}: ${result.message}")
          }
          is WalletPayoutResult.Rejected -> {
            val currentAfterReserve = _uiState.value
            if (currentAfterReserve.isAuthenticated && currentAfterReserve.activeUserId.isNotBlank()) {
              persistCurrentAccountSnapshot()
              val rfd =
                authService.refundFailedWithdrawal(
                  userId = currentAfterReserve.activeUserId,
                  amountInr = amountInrEquivalent,
                  requestId = requestId,
                  reason = result.reason,
                )
              if (rfd is WithdrawalRefundResult.Refunded) {
                applyAccountSnapshot(rfd.snapshot)
              }
            } else {
              val rfd =
                applyWithdrawalRefundToSnapshot(
                  snapshot = buildSnapshotFromState(currentAfterReserve),
                  amountInr = amountInrEquivalent,
                  requestId = requestId,
                  reason = result.reason,
                  nowEpochMs = nowMs,
                  dateLabel = dateLabel,
                )
              if (rfd is WithdrawalRefundResult.Refunded) {
                _uiState.update { current ->
                  current.copy(
                    previewBalanceInr = rfd.snapshot.previewBalanceInr,
                    previewBalanceUsdt = rfd.snapshot.previewBalanceUsdt,
                    reservedWithdrawalInr = rfd.snapshot.reservedWithdrawalInr,
                    walletTransactions = rfd.snapshot.walletTransactions,
                  )
                }
              }
            }
            val failedOrderCode = generateOrderCode("WDR")
            val failedRecord =
              WithdrawalRecord(
                id = failedOrderCode,
                requestId = requestId,
                userId = uidSnapshot,
                userName = userNameSnapshot,
                mode = mode,
                currency = currency,
                amount = roundedAmount,
                amountInrEquivalent = amountInrEquivalent,
                destination = cleanDestination,
                payoutWallet = walletAppLabel,
                usdtNetwork = if (mode.isUsdt) usdtNetwork else null,
                status = WithdrawalStatusStage.FAILED,
                statusMessage = "${result.reason} ₹${formatAmount(amountInrEquivalent)} refunded automatically.",
                qualifyingBonusInr = bonusInr,
                statusHistory =
                  listOf(
                    OrderStatusHistoryEntry(
                      status = "Rejected",
                      changedAtEpochMs = nowMs,
                      changedAtLabel = dateLabel,
                      note = result.reason,
                      changedBy = "system",
                    )
                  ),
                createdAt = dateLabel,
                createdAtEpochMs = nowMs,
              )
            val failedLedgerTx =
              DemoTransaction(
                id = "tx-pwdr-fail-$nowMs-${idSeq.getAndIncrement()}",
                orderCode = failedOrderCode,
                title = "${mode.title} Failed ($cleanDestination • Refunded)",
                tab = TransactionTab.PURCHASE,
                currency = currency,
                amount = roundedAmount,
                rewardAmount = 0.0,
                date = dateLabel,
                status = TxStatus.FAILED,
                createdAtEpochMs = nowMs,
              )
            _uiState.update { current ->
              current.copy(
                withdrawalRequests = listOf(failedRecord) + current.withdrawalRequests,
                transactions = upsertTransactionInList(current.transactions, failedLedgerTx),
                isLoading = false,
                loadingMessage = "",
              )
            }
            upsertLocalAndCloudOrderRecord(
              orderCode = failedOrderCode,
              userId = uidSnapshot,
              userName = userNameSnapshot,
              amountInr = amountInrEquivalent,
              createdAtEpochMs = nowMs,
              createdAtLabel = dateLabel,
              paymentMethod = mode.title,
              payoutWallet = walletAppLabel,
              payoutUpi = cleanDestination,
              transactionId = "",
              status = "Rejected",
              note = failedRecord.statusMessage,
              actor = "system",
              sourceKind = "WITHDRAWAL",
            )
            if (hasActiveFirebaseSession()) {
              firestoreRepo?.createWithdrawal(failedRecord)
              firestoreRepo?.createTransaction(failedLedgerTx)
            }
            persistCurrentAccountSnapshot()
            onDone(false, "${result.reason} ₹${formatAmount(amountInrEquivalent)} refunded automatically.")
          }
        }
      }
    }
  }

  fun selectOrder(index: Int) {
    _uiState.update { state ->
      if (index in state.orders.indices) state.copy(activeOrderIndex = index) else state
    }
  }

  fun selectOrderByCode(orderCode: String): Boolean {
    val nowMs = nowMillis()
    var expiredAny = false
    _uiState.update { state ->
      val (reconciled, changed) =
        reconcileOrderExpirationsInState(
          state = state,
          nowMs = nowMs,
          decrementUnanchoredByOne = false,
        )
      expiredAny = changed
      reconciled
    }
    if (expiredAny) {
      viewModelScope.launch { persistCurrentAccountSnapshot() }
    }
    val idx = _uiState.value.orders.indexOfFirst { it.orderCode == orderCode }
    return if (idx >= 0) {
      _uiState.update { it.copy(activeOrderIndex = idx) }
      true
    } else {
      false
    }
  }

  fun createNewPreviewOrder(amountInr: Double, onCreated: (String) -> Unit) {
    if (!requireOnline(onCreated)) return
    if (!amountInr.isFinite() || amountInr < 100.0 || amountInr > 100000.0) {
      onCreated("Enter an amount between ₹100 and ₹1,00,000.")
      return
    }
    viewModelScope.launch {
      inrOrderMutex.withLock {
        val roundedAmount = amountInr.roundToTwoDecimals()
        val nowMs = nowMillis()
        val recentDuplicate =
          _uiState.value.orders.firstOrNull { ord ->
            ord.status == OrderStatus.AWAITING_PAYMENT &&
              !isCashbackOrderRecord(ord) &&
              ord.inrAmount == roundedAmount &&
              ord.createdAtEpochMs > 0L &&
              (nowMs - ord.createdAtEpochMs) in 0L..2_000L
          }
        if (recentDuplicate != null) {
          _uiState.update { st ->
            st.copy(activeOrderIndex = st.orders.indexOf(recentDuplicate).coerceAtLeast(0))
          }
          onCreated("Order ${recentDuplicate.orderCode} is already active")
          return@withLock
        }
        setLoading(true, "Creating order...")
        delay(400L)
        val createNowMs = nowMillis()
        val code = generateOrderCode("ORD")
        val previewReward = calculateCashbackReward(roundedAmount)
        val nowLabel = currentTimestampLabel()
        val assignedAccount =
          getAssignedBankAccountForOrderAmount(
            amountInr = roundedAmount,
            fallbackIndex = _uiState.value.orders.count { !isCashbackOrderRecord(it) },
          )
        val stateSnap = _uiState.value
        val enabledWallet = resolveEnabledWithdrawalWallet(stateSnap, createNowMs)
        val savedWallet =
          stateSnap.profile.payoutWallet.trim().takeIf {
            it.isNotBlank() && !it.equals("PNP Non-Custodial Wallet", ignoreCase = true)
          } ?: enabledWallet?.providerName.orEmpty()
        val newOrder =
          DemoOrder(
            orderCode = code,
            inrAmount = roundedAmount,
            rewardAmount = previewReward,
            expirySecondsRemaining = 900,
            instructions =
              "VERIFICATION NOTICE: Do not enter real banking credentials. Attach a payment receipt or tap Continue to submit for backend verification.",
            payeeAccount = assignedAccount.accountNumber,
            payeeName = assignedAccount.holderName,
            ifscCode = assignedAccount.ifscCode,
            paymentType = "UPI / IMPS",
            payoutWallet = savedWallet,
            payoutAccount = enabledWallet?.providerName.orEmpty(),
            payoutUpi = enabledWallet?.upiId.orEmpty(),
            status = OrderStatus.AWAITING_PAYMENT,
            createdAt = nowLabel,
            isCashbackOrder = false,
            createdAtEpochMs = createNowMs,
            paymentExpiresAtEpochMs = createNowMs + 900_000L,
          )
        _uiState.update { state ->
          state.copy(
            orders = listOf(newOrder) + state.orders,
            activeOrderIndex = 0,
            previewPendingInr = (state.previewPendingInr + roundedAmount).roundToTwoDecimals(),
            isLoading = false,
            loadingMessage = "",
          )
        }
        upsertLocalAndCloudOrderRecord(
          orderCode = code,
          userId = stateSnap.activeUserId.ifBlank { stateSnap.profile.userId },
          userName = stateSnap.profile.displayName.ifBlank { "PNP Member" },
          amountInr = roundedAmount,
          createdAtEpochMs = createNowMs,
          createdAtLabel = nowLabel,
          paymentMethod = newOrder.paymentType,
          payoutWallet = savedWallet,
          payoutUpi = enabledWallet?.upiId.orEmpty(),
          transactionId = "",
          status = "Pending",
          note = "INR deposit order created (awaiting payment)",
          actor = stateSnap.activeUserId.ifBlank { "user" },
          sourceKind = "INR_ORDER",
        )
        if (hasActiveFirebaseSession()) {
          firestoreRepo?.createOrder(newOrder)
        }
        persistCurrentAccountSnapshot()
        onCreated("Order $code created")
      }
    }
  }

  fun receivePaymentSectionOrder(paymentOrder: PaymentSectionOrder, onDone: (String) -> Unit) {
    if (!requireOnline(onDone)) return
    val nowMs = nowMillis()
    val stateSnapshot = _uiState.value
    val recentDuplicate =
      stateSnapshot.orders.firstOrNull { ord ->
        ord.status == OrderStatus.AWAITING_PAYMENT &&
          !isCashbackOrderRecord(ord) &&
          ord.inrAmount == paymentOrder.amount &&
          ord.createdAtEpochMs > 0L &&
          (nowMs - ord.createdAtEpochMs) in 0L..2_000L
      }
    if (recentDuplicate != null) {
      _uiState.update { state ->
        state.copy(
          activeOrderIndex = state.orders.indexOf(recentDuplicate).coerceAtLeast(0),
          selectedPaymentOrderIds = state.selectedPaymentOrderIds + paymentOrder.id,
        )
      }
      onDone("Order ${recentDuplicate.orderCode} already active (${paymentOrder.sectionName})")
      return
    }
    val code = generateOrderCode("ORD")
    val nowLabel = currentTimestampLabel()
    val enabledWallet = resolveEnabledWithdrawalWallet(stateSnapshot, nowMs)
    val savedWallet =
      stateSnapshot.profile.payoutWallet.trim().takeIf {
        it.isNotBlank() && !it.equals("PNP Non-Custodial Wallet", ignoreCase = true)
      } ?: enabledWallet?.providerName.orEmpty()
    val assignedAccount = getAssignedBankAccountForPaymentOrder(paymentOrder)
    val newOrder =
      DemoOrder(
        orderCode = code,
        inrAmount = paymentOrder.amount,
        rewardAmount = paymentOrder.cashback,
        expirySecondsRemaining = 900,
        instructions =
          "Notice: If you have already paid, please wait patiently for the transaction review, please do not cancel the order.",
        payeeAccount = assignedAccount.accountNumber,
        payeeName = assignedAccount.holderName,
        ifscCode = assignedAccount.ifscCode,
        paymentType = "IMPS",
        payoutWallet = savedWallet,
        payoutAccount = enabledWallet?.providerName.orEmpty(),
        payoutUpi = enabledWallet?.upiId.orEmpty(),
        status = OrderStatus.AWAITING_PAYMENT,
        createdAt = nowLabel,
        isCashbackOrder = false,
        createdAtEpochMs = nowMs,
        paymentExpiresAtEpochMs = nowMs + 900_000L,
      )
    _uiState.update { state ->
      state.copy(
        orders = listOf(newOrder) + state.orders,
        activeOrderIndex = 0,
        selectedPaymentOrderIds = state.selectedPaymentOrderIds + paymentOrder.id,
        previewPendingInr = (state.previewPendingInr + paymentOrder.amount).roundToTwoDecimals(),
      )
    }
    upsertLocalAndCloudOrderRecord(
      orderCode = code,
      userId = stateSnapshot.activeUserId.ifBlank { stateSnapshot.profile.userId },
      userName = stateSnapshot.profile.displayName.ifBlank { "PNP Member" },
      amountInr = paymentOrder.amount,
      createdAtEpochMs = nowMs,
      createdAtLabel = nowLabel,
      paymentMethod = newOrder.paymentType,
      payoutWallet = savedWallet,
      payoutUpi = enabledWallet?.upiId.orEmpty(),
      transactionId = "",
      status = "Pending",
      note = "Order received from Payment Section (${paymentOrder.sectionName})",
      actor = stateSnapshot.activeUserId.ifBlank { "user" },
      sourceKind = "INR_ORDER",
    )
    viewModelScope.launch {
      if (hasActiveFirebaseSession()) {
        firestoreRepo?.createOrder(newOrder)
      }
      persistCurrentAccountSnapshot()
    }
    onDone("Order $code received (${paymentOrder.sectionName})")
  }

  fun updateOrderPaymentDetails(
    payeeAccount: String,
    payeeName: String,
    ifscCode: String,
    payoutWallet: String,
    payoutAccount: String,
    payoutUpi: String,
    onDone: (String) -> Unit = {},
  ) {
    if (!requireOnline(onDone)) return
    if (!_uiState.value.isOwnerAdmin) {
      onDone("Bank and payout details are locked. Only the primary owner administrator can update bank details.")
      return
    }
    val cleanWallet = payoutWallet.trim()
    val cleanPayeeAcc = payeeAccount.trim()
    val cleanPayeeName = payeeName.trim()
    val cleanIfsc = ifscCode.trim().uppercase()
    val cleanPayoutAcc = payoutAccount.trim()
    val cleanUpi = payoutUpi.trim()
    var updatedOrderCode: String? = null

    _uiState.update { state ->
      val activeCode = state.activeOrder?.orderCode
      updatedOrderCode = activeCode
      val updatedOrders =
        state.orders.map { order ->
          if (order.orderCode == activeCode) {
            order.copy(
              payeeAccount = cleanPayeeAcc,
              payeeName = cleanPayeeName,
              ifscCode = cleanIfsc,
              payoutWallet = cleanWallet,
              payoutAccount = cleanPayoutAcc,
              payoutUpi = cleanUpi,
            )
          } else {
            order
          }
        }
      state.copy(
        profile =
          state.profile.copy(
            payoutWallet = cleanWallet,
            payoutAccount = cleanPayoutAcc,
            payoutUpi = cleanUpi,
          ),
        orders = updatedOrders,
      )
    }
    viewModelScope.launch {
      if (hasActiveFirebaseSession() && !updatedOrderCode.isNullOrBlank()) {
        firestoreRepo?.updateOrderPaymentDetails(
          orderCode = updatedOrderCode,
          payeeAccount = cleanPayeeAcc,
          payeeName = cleanPayeeName,
          ifscCode = cleanIfsc,
          payoutWallet = cleanWallet,
          payoutAccount = cleanPayoutAcc,
          payoutUpi = cleanUpi,
        )
      }
      persistCurrentAccountSnapshot()
    }
    onDone("Payment details updated")
  }

  fun attachOrderReceipt(orderCode: String, uriString: String?, useSample: Boolean) {
    if (!isNetworkOnline()) return
    val nowMs = nowMillis()
    var expiredAny = false
    var updatedAny = false
    var updatedOrderSnapshot: DemoOrder? = null
    _uiState.update { state ->
      val (reconciled, changed) =
        reconcileOrderExpirationsInState(
          state = state,
          nowMs = nowMs,
          decrementUnanchoredByOne = false,
        )
      if (changed) expiredAny = true
      val target = reconciled.orders.firstOrNull { it.orderCode == orderCode }
      if (
        target == null ||
          target.isScreenshotLocked() ||
          target.status == OrderStatus.CANCELLED ||
          target.status == OrderStatus.COMPLETED ||
          (target.status == OrderStatus.AWAITING_PAYMENT && target.expirySecondsRemaining <= 0)
      ) {
        reconciled
      } else {
        updatedAny = true
        val realUri = uriString?.trim()?.takeIf { it.isNotEmpty() }
        val updated =
          reconciled.orders.map { order ->
            if (order.orderCode == orderCode) {
              val modified =
                order.copy(
                  voucherUri = realUri,
                  hasSampleVoucher = useSample || realUri != null,
                  screenshotUploaded = realUri != null,
                  screenshotUploadedAtEpochMs = if (realUri != null) nowMs else order.screenshotUploadedAtEpochMs,
                  status =
                    if (order.status == OrderStatus.AWAITING_PAYMENT) {
                      OrderStatus.PENDING_REVIEW
                    } else {
                      order.status
                    },
                )
              updatedOrderSnapshot = modified
              modified
            } else {
              order
            }
          }
        reconciled.copy(orders = updated)
      }
    }
    if (expiredAny || updatedAny) {
      viewModelScope.launch {
        if (hasActiveFirebaseSession()) {
          updatedOrderSnapshot?.let { ord ->
            val cleanUri = ord.voucherUri
            if (ord.screenshotUploaded && !cleanUri.isNullOrBlank()) {
              firestoreRepo?.uploadOrderScreenshotAtomically(
                orderCode = ord.orderCode,
                voucherUri = cleanUri,
                status = ord.status,
                expirySecondsRemaining = ord.expirySecondsRemaining,
                uploadedAtEpochMs = ord.screenshotUploadedAtEpochMs ?: nowMs,
              )
            } else {
              firestoreRepo?.updateOrderReceiptAndStatus(
                orderCode = ord.orderCode,
                voucherUri = ord.voucherUri,
                hasSampleVoucher = ord.hasSampleVoucher,
                status = ord.status,
                expirySecondsRemaining = ord.expirySecondsRemaining,
              )
            }
          }
        }
        updatedOrderSnapshot?.let { ord ->
          val stNow = _uiState.value
          upsertLocalAndCloudOrderRecord(
            orderCode = ord.orderCode,
            userId = stNow.activeUserId.ifBlank { stNow.profile.userId },
            userName = stNow.profile.displayName.ifBlank { "PNP Member" },
            amountInr = ord.inrAmount,
            createdAtEpochMs = ord.createdAtEpochMs.takeIf { it > 0L } ?: nowMs,
            createdAtLabel = ord.createdAt,
            paymentMethod = ord.paymentType,
            payoutWallet = ord.payoutWallet,
            payoutUpi = ord.payoutUpi,
            transactionId = "",
            status = if (ord.status == OrderStatus.PENDING_REVIEW) "Under Review" else ord.status.name,
            note = "Payment receipt uploaded",
            actor = stNow.activeUserId.ifBlank { "user" },
            sourceKind = "INR_ORDER",
          )
        }
        persistCurrentAccountSnapshot()
      }
    }
  }

  fun updateOrderPayoutWalletName(
    orderCode: String,
    newWalletName: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val cleanName = newWalletName.trim().take(128)
    if (cleanName.isEmpty()) {
      onDone(false, "Please enter or select a valid UPI application name.")
      return
    }
    viewModelScope.launch {
      inrOrderMutex.withLock {
        val nowMs = nowMillis()
        var expiredAny = false
        _uiState.update { state ->
          val (reconciled, changed) =
            reconcileOrderExpirationsInState(
              state = state,
              nowMs = nowMs,
              decrementUnanchoredByOne = false,
            )
          if (changed) expiredAny = true
          reconciled
        }
        if (expiredAny) {
          persistCurrentAccountSnapshot()
        }
        val target = _uiState.value.orders.firstOrNull { it.orderCode == orderCode }
        if (target == null) {
          onDone(false, "Order $orderCode was not found.")
          return@withLock
        }
        if (target.isScreenshotLocked()) {
          onDone(false, "UPI app name is locked after screenshot upload for order $orderCode.")
          return@withLock
        }
        if (!target.canEditPayoutWallet()) {
          onDone(false, "Order $orderCode is closed or expired and cannot be updated.")
          return@withLock
        }
        if (hasActiveFirebaseSession()) {
          val orderRes = firestoreRepo?.updateOrderPayoutWalletNameAtomically(orderCode, cleanName)
          if (orderRes != null && orderRes.isFailure) {
            val errMsg =
              orderRes.exceptionOrNull()?.localizedMessage
                ?: "Unable to update UPI app name in Firebase."
            onDone(false, errMsg)
            return@withLock
          }
          firestoreRepo?.updateUserPayoutWalletName(cleanName)
        }
        _uiState.update { state ->
          state.copy(
            profile = state.profile.copy(payoutWallet = cleanName),
            orders =
              state.orders.map { ord ->
                if (ord.orderCode == orderCode) ord.copy(payoutWallet = cleanName) else ord
              },
          )
        }
        persistCurrentAccountSnapshot()
        onDone(true, "UPI app updated to $cleanName.")
      }
    }
  }

  fun uploadOrderScreenshot(
    orderCode: String,
    sourceUri: Uri,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      inrOrderMutex.withLock {
        val nowMs = nowMillis()
        var expiredAny = false
        _uiState.update { state ->
          val (reconciled, changed) =
            reconcileOrderExpirationsInState(
              state = state,
              nowMs = nowMs,
              decrementUnanchoredByOne = false,
            )
          if (changed) expiredAny = true
          reconciled
        }
        if (expiredAny) {
          persistCurrentAccountSnapshot()
        }
        val target = _uiState.value.orders.firstOrNull { it.orderCode == orderCode }
        if (target == null) {
          onDone(false, "Order $orderCode was not found.")
          return@withLock
        }
        if (target.isScreenshotLocked()) {
          onDone(false, "Screenshot already uploaded for $orderCode. Only one upload per Order ID is allowed.")
          return@withLock
        }
        val isClosedOrExpired =
          target.status == OrderStatus.CANCELLED ||
            target.status == OrderStatus.COMPLETED ||
            (target.status == OrderStatus.AWAITING_PAYMENT && target.expirySecondsRemaining <= 0)
        if (isClosedOrExpired) {
          onDone(false, "Order $orderCode has expired or closed. Upload disabled.")
          return@withLock
        }

        setLoading(true, "Uploading payment screenshot...")
        val saveResult =
          when {
            orderScreenshotSaver != null -> orderScreenshotSaver.invoke("order_$orderCode", sourceUri, nowMs)
            proofImageStorage != null -> proofImageStorage.saveProofFromUri("order_$orderCode", sourceUri, nowMs)
            else -> {
              val raw = sourceUri.toString().trim()
              if (raw.isEmpty()) ProofImageStorage.SaveProofResult.Error("Invalid image selected.")
              else ProofImageStorage.SaveProofResult.Success(raw)
            }
          }

        val savedPath =
          when (saveResult) {
            is ProofImageStorage.SaveProofResult.Success -> saveResult.filePath
            is ProofImageStorage.SaveProofResult.Error -> {
              _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
              onDone(false, saveResult.message)
              return@withLock
            }
          }

        val nextStatus =
          if (target.status == OrderStatus.AWAITING_PAYMENT) OrderStatus.PENDING_REVIEW else target.status
        if (hasActiveFirebaseSession()) {
          val cloudResult =
            firestoreRepo?.uploadOrderScreenshotAtomically(
              orderCode = orderCode,
              voucherUri = savedPath,
              status = nextStatus,
              expirySecondsRemaining = target.expirySecondsRemaining,
              uploadedAtEpochMs = nowMs,
            )
          if (cloudResult != null && cloudResult.isFailure) {
            _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
            val errMsg =
              cloudResult.exceptionOrNull()?.localizedMessage
                ?: "Screenshot upload failed. Please try again."
            onDone(false, errMsg)
            return@withLock
          }
        }

        _uiState.update { state ->
          state.copy(
            orders =
              state.orders.map { ord ->
                if (ord.orderCode == orderCode) {
                  ord.copy(
                    voucherUri = savedPath,
                    hasSampleVoucher = true,
                    screenshotUploaded = true,
                    screenshotUploadedAtEpochMs = nowMs,
                    status = nextStatus,
                  )
                } else {
                  ord
                }
              },
            isLoading = false,
            loadingMessage = "",
          )
        }
        val stUp = _uiState.value
        val updatedOrd = stUp.orders.firstOrNull { it.orderCode == orderCode }
        if (updatedOrd != null) {
          upsertLocalAndCloudOrderRecord(
            orderCode = updatedOrd.orderCode,
            userId = stUp.activeUserId.ifBlank { stUp.profile.userId },
            userName = stUp.profile.displayName.ifBlank { "PNP Member" },
            amountInr = updatedOrd.inrAmount,
            createdAtEpochMs = updatedOrd.createdAtEpochMs.takeIf { it > 0L } ?: nowMs,
            createdAtLabel = updatedOrd.createdAt,
            paymentMethod = updatedOrd.paymentType,
            payoutWallet = updatedOrd.payoutWallet,
            payoutUpi = updatedOrd.payoutUpi,
            transactionId = "",
            status = "Under Review",
            note = "Payment screenshot uploaded ($savedPath)",
            actor = stUp.activeUserId.ifBlank { "user" },
            sourceKind = "INR_ORDER",
          )
        }
        persistCurrentAccountSnapshot()
        onDone(true, "Screenshot uploaded for $orderCode. Waiting for payment verification.")
      }
    }
  }

  fun cancelOrder(orderCode: String, onDone: (String) -> Unit) {
    if (!requireOnline(onDone)) return
    viewModelScope.launch {
      setLoading(true, "Cancelling order...")
      delay(350L)
      var cancelledAmount = 0.0
      var cancelledWasCashback = false
      val nowMs = nowMillis()
      val dateLabel = currentTimestampLabel()
      var cancelledTxCloud: DemoTransaction? = null
      _uiState.update { state ->
        val updatedOrders =
          state.orders.map { order ->
            if (order.orderCode == orderCode) {
              cancelledAmount = order.inrAmount
              cancelledWasCashback = order.isCashbackOrder || orderCode.startsWith("CBK-", ignoreCase = true)
              order.copy(status = OrderStatus.CANCELLED, expirySecondsRemaining = 0)
            } else {
              order
            }
          }
        val cancelledTx =
          DemoTransaction(
            id = "tx-${nowMs}-${idSeq.getAndIncrement()}",
            orderCode = orderCode,
            title = "Cancelled Order",
            tab = TransactionTab.PURCHASE,
            currency = CurrencyType.INR,
            amount = cancelledAmount,
            rewardAmount = 0.0,
            date = dateLabel,
            status = TxStatus.FAILED,
            createdAtEpochMs = nowMs,
            isCashbackOrder = cancelledWasCashback,
            updatedAtEpochMs = nowMs,
          )
        cancelledTxCloud = cancelledTx
        state.copy(
          orders = updatedOrders,
          previewPendingInr =
            (state.previewPendingInr - cancelledAmount).coerceAtLeast(0.0).roundToTwoDecimals(),
          transactions = upsertTransactionInList(state.transactions, cancelledTx),
          isLoading = false,
          loadingMessage = "",
        )
      }

      val stateAfterCancel = _uiState.value
      val deductedAmount = stateAfterCancel.reservedOrderDeductions[orderCode] ?: 0.0
      var refundMsg = ""
      if (deductedAmount > 0.0 && orderCode !in stateAfterCancel.refundedOrderCodes) {
        if (stateAfterCancel.isAuthenticated && stateAfterCancel.activeUserId.isNotBlank()) {
          persistCurrentAccountSnapshot()
          val res =
            authService.reversePurchaseCoinsAndRefund(
              userId = stateAfterCancel.activeUserId,
              orderCode = orderCode,
              refundInr = deductedAmount,
              reason = "Order Cancelled",
            )
          if (res is CoinReversalResult.Reversed) {
            applyAccountSnapshot(res.snapshot)
            refundMsg = " ₹${formatAmount(deductedAmount)} refunded automatically."
          }
        } else {
          val res =
            applyPurchaseRefundToSnapshot(
              snapshot = buildSnapshotFromState(stateAfterCancel),
              orderCode = orderCode,
              refundInr = deductedAmount,
              reason = "Order Cancelled",
              nowEpochMs = nowMs,
              dateLabel = dateLabel,
              monthTag = currentMonthTagLabel(),
            )
          if (res is CoinReversalResult.Reversed) {
            _uiState.update { current ->
              current.copy(
                coins = res.snapshot.coins,
                totalPurchasesInr = res.snapshot.totalPurchasesInr,
                previewBalanceInr = res.snapshot.previewBalanceInr,
                previewBalanceUsdt = res.snapshot.previewBalanceUsdt,
                walletTransactions = res.snapshot.walletTransactions,
                reservedOrderDeductions = res.snapshot.reservedOrderDeductions,
                refundedOrderCodes = res.snapshot.refundedOrderCodes,
                reversedCoinOrderIds = res.snapshot.reversedCoinOrderIds,
                buyOrders = res.snapshot.buyOrders,
                scoreHistory = res.snapshot.scoreHistory,
              )
            }
            refundMsg = " ₹${formatAmount(deductedAmount)} refunded automatically."
          }
        }
      }
      if (hasActiveFirebaseSession()) {
        firestoreRepo?.cancelOrder(orderCode)
        cancelledTxCloud?.let { firestoreRepo?.createTransaction(it) }
      }
      val cancelledOrd = _uiState.value.orders.firstOrNull { it.orderCode == orderCode }
      upsertLocalAndCloudOrderRecord(
        orderCode = orderCode,
        userId = stateAfterCancel.activeUserId.ifBlank { stateAfterCancel.profile.userId },
        userName = stateAfterCancel.profile.displayName.ifBlank { "PNP Member" },
        amountInr = cancelledAmount,
        createdAtEpochMs = cancelledOrd?.createdAtEpochMs?.takeIf { it > 0L } ?: nowMs,
        createdAtLabel = cancelledOrd?.createdAt ?: dateLabel,
        paymentMethod = cancelledOrd?.paymentType ?: "UPI / IMPS",
        payoutWallet = cancelledOrd?.payoutWallet.orEmpty(),
        payoutUpi = cancelledOrd?.payoutUpi.orEmpty(),
        transactionId = "",
        status = "Failed",
        note = "Order cancelled by user",
        actor = stateAfterCancel.activeUserId.ifBlank { "user" },
        sourceKind = "INR_ORDER",
      )
      persistCurrentAccountSnapshot()
      onDone("Order $orderCode cancelled.$refundMsg".trim())
    }
  }

  fun continueOrderPreview(orderCode: String, onDone: (String) -> Unit) {
    if (!requireOnline(onDone)) return
    viewModelScope.launch {
      inrOrderMutex.withLock {
        val preNowMs = nowMillis()
        var expiredAny = false
        _uiState.update { state ->
          val (reconciled, changed) =
            reconcileOrderExpirationsInState(
              state = state,
              nowMs = preNowMs,
              decrementUnanchoredByOne = false,
            )
          if (changed) expiredAny = true
          reconciled
        }
        val targetOrder = _uiState.value.orders.firstOrNull { it.orderCode == orderCode }
        if (targetOrder == null) {
          if (expiredAny) persistCurrentAccountSnapshot()
          onDone("Order $orderCode was not found.")
          return@withLock
        }
        if (
          targetOrder.status == OrderStatus.CANCELLED ||
            targetOrder.status == OrderStatus.COMPLETED ||
            (targetOrder.status == OrderStatus.AWAITING_PAYMENT && targetOrder.expirySecondsRemaining <= 0)
        ) {
          if (expiredAny) persistCurrentAccountSnapshot()
          onDone("Order $orderCode has expired or closed and cannot be submitted.")
          return@withLock
        }

        setLoading(true, "Submitting for backend review...")
        delay(500L)
        var orderAmount = 0.0
        var previewReward = 0.0
        var isCashback = false
        val nowMs = nowMillis()
        val dateLabel = currentTimestampLabel()
        var updatedOrderCloud: DemoOrder? = null
        var pendingTxCloud: DemoTransaction? = null
        _uiState.update { state ->
          val updatedOrders =
            state.orders.map { order ->
              if (order.orderCode == orderCode) {
                orderAmount = order.inrAmount
                previewReward = order.rewardAmount
                isCashback = order.isCashbackOrder || orderCode.startsWith("CBK-", ignoreCase = true)
                val updated =
                  order.copy(
                    status = OrderStatus.PENDING_REVIEW,
                    hasSampleVoucher = true,
                  )
                updatedOrderCloud = updated
                updated
              } else {
                order
              }
            }
          val pendingTx =
            DemoTransaction(
              id = "tx-${nowMs}-${idSeq.getAndIncrement()}",
              orderCode = orderCode,
              title = "Order Submitted (Awaiting Verified Backend)",
              tab = TransactionTab.PURCHASE,
              currency = CurrencyType.INR,
              amount = orderAmount,
              rewardAmount = previewReward,
              date = dateLabel,
              status = TxStatus.PENDING,
              createdAtEpochMs = nowMs,
              isCashbackOrder = isCashback,
              updatedAtEpochMs = nowMs,
            )
          pendingTxCloud = pendingTx
          state.copy(
            orders = updatedOrders,
            previewRewardInr = (state.previewRewardInr + previewReward).roundToTwoDecimals(),
            transactions = upsertTransactionInList(state.transactions, pendingTx),
            isLoading = false,
            loadingMessage = "",
          )
        }
        if (hasActiveFirebaseSession()) {
          updatedOrderCloud?.let { ord ->
            firestoreRepo?.updateOrderReceiptAndStatus(
              orderCode = ord.orderCode,
              voucherUri = ord.voucherUri,
              hasSampleVoucher = ord.hasSampleVoucher,
              status = ord.status,
              expirySecondsRemaining = ord.expirySecondsRemaining,
            )
          }
          pendingTxCloud?.let { firestoreRepo?.createTransaction(it) }
        }
        updatedOrderCloud?.let { ord ->
          val stCont = _uiState.value
          upsertLocalAndCloudOrderRecord(
            orderCode = ord.orderCode,
            userId = stCont.activeUserId.ifBlank { stCont.profile.userId },
            userName = stCont.profile.displayName.ifBlank { "PNP Member" },
            amountInr = ord.inrAmount,
            createdAtEpochMs = ord.createdAtEpochMs.takeIf { it > 0L } ?: nowMs,
            createdAtLabel = ord.createdAt,
            paymentMethod = ord.paymentType,
            payoutWallet = ord.payoutWallet,
            payoutUpi = ord.payoutUpi,
            transactionId = "",
            status = "Under Review",
            note = "Submitted for backend verification",
            actor = stCont.activeUserId.ifBlank { "user" },
            sourceKind = "INR_ORDER",
          )
        }
        persistCurrentAccountSnapshot()
        onDone(
          "Order $orderCode moved to Pending Backend Review. Actual settlement requires an authorized payment provider."
        )
      }
    }
  }

  fun updateCashbackQuantity(offerId: String, delta: Int) {
    _uiState.update { state ->
      val updated =
        state.cashbackOffers.map { offer ->
          if (offer.id == offerId) {
            val nextQty = (offer.selectedQuantity + delta).coerceIn(1, offer.maxQuantity)
            offer.copy(selectedQuantity = nextQty)
          } else {
            offer
          }
        }
      state.copy(cashbackOffers = updated)
    }
  }

  fun receiveCashbackOffer(offerId: String, onDone: (String) -> Unit) {
    if (!requireOnline(onDone)) return
    val offer = _uiState.value.cashbackOffers.firstOrNull { it.id == offerId } ?: return
    val totalAmount = (offer.orderAmountInr * offer.selectedQuantity).roundToTwoDecimals()
    val totalPreviewReward = calculateCashbackReward(totalAmount)
    viewModelScope.launch {
      setLoading(true, "Preparing cashback order...")
      delay(400L)
      val code = generateOrderCode("CBK")
      val nowMs = nowMillis()
      val nowLabel = currentTimestampLabel()
      val assignedAccount = getAssignedBankAccountForOrderIndex(_uiState.value.orders.size)
      val stateSnap = _uiState.value
      val enabledWallet = resolveEnabledWithdrawalWallet(stateSnap, nowMs)
      val savedWallet =
        stateSnap.profile.payoutWallet.trim().takeIf {
          it.isNotBlank() && !it.equals("PNP Non-Custodial Wallet", ignoreCase = true)
        } ?: enabledWallet?.providerName.orEmpty()
      val newOrder =
        DemoOrder(
          orderCode = code,
          inrAmount = totalAmount,
          rewardAmount = totalPreviewReward,
          expirySecondsRemaining = 900,
          instructions =
            "CASHBACK ORDER (${offer.title} × ${offer.selectedQuantity}): Estimated $CASHBACK_RATE_PERCENT% reward is ₹${formatAmount(totalPreviewReward)}. Payable rewards are ₹0.00 until backend verification.",
          payeeAccount = assignedAccount.accountNumber,
          payeeName = assignedAccount.holderName,
          ifscCode = assignedAccount.ifscCode,
          paymentType =
            if (offer.category == CashbackCategory.USDT) "USDT TRC20"
            else "UPI / IMPS",
          payoutWallet = savedWallet,
          payoutAccount = enabledWallet?.providerName.orEmpty(),
          payoutUpi = enabledWallet?.upiId.orEmpty(),
          status = OrderStatus.AWAITING_PAYMENT,
          createdAt = nowLabel,
          isCashbackOrder = true,
          createdAtEpochMs = nowMs,
          paymentExpiresAtEpochMs = nowMs + 900_000L,
        )
      _uiState.update { state ->
        val updatedOffers =
          state.cashbackOffers.map { item ->
            if (item.id == offerId) item.copy(isClaimed = true) else item
          }
        state.copy(
          cashbackOffers = updatedOffers,
          orders = listOf(newOrder) + state.orders,
          activeOrderIndex = 0,
          previewPendingInr = (state.previewPendingInr + totalAmount).roundToTwoDecimals(),
          previewRewardInr = (state.previewRewardInr + totalPreviewReward).roundToTwoDecimals(),
          isLoading = false,
          loadingMessage = "",
        )
      }
      upsertLocalAndCloudOrderRecord(
        orderCode = code,
        userId = stateSnap.activeUserId.ifBlank { stateSnap.profile.userId },
        userName = stateSnap.profile.displayName.ifBlank { "PNP Member" },
        amountInr = totalAmount,
        createdAtEpochMs = nowMs,
        createdAtLabel = nowLabel,
        paymentMethod = newOrder.paymentType,
        payoutWallet = newOrder.payoutWallet,
        payoutUpi = newOrder.payoutUpi,
        transactionId = "",
        status = "Pending",
        note = "Cashback order prepared (${offer.title})",
        actor = stateSnap.activeUserId.ifBlank { stateSnap.profile.userId },
        sourceKind = "CASHBACK_ORDER",
      )
      if (hasActiveFirebaseSession()) {
        firestoreRepo?.createOrder(newOrder)
      }
      persistCurrentAccountSnapshot()
      onDone("Order $code prepared (+₹${formatAmount(totalPreviewReward)} est. reward)")
    }
  }

  fun cancelCashbackClaim(offerId: String, onDone: (String) -> Unit) {
    if (!requireOnline(onDone)) return
    _uiState.update { state ->
      val updated =
        state.cashbackOffers.map { item ->
          if (item.id == offerId) item.copy(isClaimed = false, selectedQuantity = 1) else item
        }
      state.copy(cashbackOffers = updated)
    }
    viewModelScope.launch { persistCurrentAccountSnapshot() }
    onDone("Reset cashback selection")
  }

  fun confirmCashbackBatch(onDone: (String) -> Unit) {
    if (!requireOnline(onDone)) return
    val activeOffers = _uiState.value.cashbackOffers.filter { it.isClaimed }
    val targetOffer = activeOffers.firstOrNull() ?: _uiState.value.cashbackOffers.firstOrNull()
    if (targetOffer != null) {
      receiveCashbackOffer(targetOffer.id, onDone)
    }
  }

  fun changeScoreTier(newTier: String, newRate: Double) {
    if (!isNetworkOnline()) return
    _uiState.update { it.copy(scoreTier = newTier, scoreConversionRate = newRate) }
    viewModelScope.launch {
      prefsRepository?.savePreferredScoreTier(newTier)
      if (hasActiveFirebaseSession()) {
        val current = _uiState.value
        firestoreRepo?.updateUserPreferencesAndProfile(
          preferredCurrency = current.preferredCurrency,
          selectedUsdtNetwork = current.selectedUsdtNetwork,
          scoreTier = newTier,
          scoreConversionRate = newRate,
        )
      }
      persistCurrentAccountSnapshot()
    }
  }

  fun claimTaskReward(
    rewardId: String,
    rewardType: RewardType,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      setLoading(true, "Verifying reward claim...")
      val snapshot = _uiState.value
      val result =
        rewardClaimService.claimReward(
          rewardId = rewardId,
          rewardType = rewardType,
          lifetimeTotal = snapshot.lifetimeAddingInr,
          dailyTotal = snapshot.dailyAddingInr,
          claimedLifetime = snapshot.claimedLifetimeRewards,
          claimedDaily = snapshot.claimedDailyReward,
        )

      when (result) {
        is RewardClaimResult.Rejected -> {
          _uiState.update { it.copy(isLoading = false, loadingMessage = "") }
          onDone(false, result.reason)
        }
        is RewardClaimResult.ClaimedPendingSettlement -> {
          val code = generateOrderCode("TSK")
          val updatedLifetime =
            if (result.rewardType == RewardType.LIFETIME)
              snapshot.claimedLifetimeRewards + result.rewardId
            else snapshot.claimedLifetimeRewards
          val updatedDaily =
            if (result.rewardType == RewardType.DAILY) true else snapshot.claimedDailyReward
          val newTx =
            DemoTransaction(
              id = "tx-${System.currentTimeMillis()}",
              orderCode = code,
              title = "Task Reward Claim (${result.rewardId})",
              tab = TransactionTab.RECEIVE,
              currency = CurrencyType.INR,
              amount = result.rewardAmountInr,
              rewardAmount = result.rewardAmountInr,
              date = "2026-11-25 02:36",
              status = TxStatus.PENDING,
            )
          _uiState.update { state ->
            state.copy(
              claimedLifetimeRewards = updatedLifetime,
              claimedDailyReward = updatedDaily,
              previewRewardInr = (state.previewRewardInr + result.rewardAmountInr).roundToTwoDecimals(),
              transactions = upsertTransactionInList(state.transactions, newTx),
              isLoading = false,
              loadingMessage = "",
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.createTransaction(newTx)
          }
          val stPendingTsk = _uiState.value
          recordRealReward(
            rewardTxId = "reward_task_${result.rewardId}_${stPendingTsk.activeUserId.ifBlank { "user" }}",
            userId = stPendingTsk.activeUserId.ifBlank { stPendingTsk.profile.userId },
            userName = stPendingTsk.profile.displayName.ifBlank { "PNP Member" },
            amountInr = result.rewardAmountInr,
            rewardType = "Task Reward (${result.rewardType.name})",
            status = "Pending",
            note = "Task ${result.rewardId} claimed (pending settlement)",
          )
          prefsRepository?.saveClaimedTaskRewards(updatedLifetime, updatedDaily)
          persistCurrentAccountSnapshot()
          onDone(true, result.message)
        }
        is RewardClaimResult.ClaimedVerified -> {
          val code = generateOrderCode("TSK")
          val updatedLifetime =
            if (result.rewardType == RewardType.LIFETIME)
              snapshot.claimedLifetimeRewards + result.rewardId
            else snapshot.claimedLifetimeRewards
          val updatedDaily =
            if (result.rewardType == RewardType.DAILY) true else snapshot.claimedDailyReward
          val newTx =
            DemoTransaction(
              id = "tx-${System.currentTimeMillis()}",
              orderCode = code,
              title = "Task Reward Verified (${result.rewardId})",
              tab = TransactionTab.RECEIVE,
              currency = CurrencyType.INR,
              amount = result.rewardAmountInr,
              rewardAmount = result.rewardAmountInr,
              date = currentTimestampLabel(),
              status = TxStatus.SUCCESS,
            )
          _uiState.update { state ->
            state.copy(
              claimedLifetimeRewards = updatedLifetime,
              claimedDailyReward = updatedDaily,
              previewRewardInr = (state.previewRewardInr + result.rewardAmountInr).roundToTwoDecimals(),
              actualPayableRewardInr =
                (state.actualPayableRewardInr + result.rewardAmountInr).roundToTwoDecimals(),
              transactions = upsertTransactionInList(state.transactions, newTx),
              isLoading = false,
              loadingMessage = "",
            )
          }
          if (hasActiveFirebaseSession()) {
            firestoreRepo?.createTransaction(newTx)
          }
          val stVerifiedTsk = _uiState.value
          recordRealReward(
            rewardTxId = "reward_task_${result.rewardId}_${stVerifiedTsk.activeUserId.ifBlank { "user" }}",
            userId = stVerifiedTsk.activeUserId.ifBlank { stVerifiedTsk.profile.userId },
            userName = stVerifiedTsk.profile.displayName.ifBlank { "PNP Member" },
            amountInr = result.rewardAmountInr,
            rewardType = "Task Reward (${result.rewardType.name})",
            status = "Credited",
            note = "Task ${result.rewardId} verified & credited",
          )
          prefsRepository?.saveClaimedTaskRewards(updatedLifetime, updatedDaily)
          persistCurrentAccountSnapshot()
          onDone(true, result.message)
        }
      }
    }
  }

  fun rollOutScorePreview(pointsToRollOut: Double, onDone: (String) -> Unit) {
    if (!requireOnline(onDone)) return
    viewModelScope.launch {
      setLoading(true, "Submitting roll out request...")
      delay(450L)
      val ref = generateOrderCode("SCR")
      val newRecord =
        ScoreRecord(
          id = "sc-${System.currentTimeMillis()}",
          title = "Score Roll Out Request",
          date = currentTimestampLabel(),
          monthTag = currentMonthTagLabel(),
          reference = ref,
          pointsDelta = -pointsToRollOut,
          isRollOut = true,
        )
      _uiState.update { state ->
        state.copy(
          currentScore =
            (state.currentScore - pointsToRollOut).coerceAtLeast(0.0).roundToTwoDecimals(),
          scoreHistory = listOf(newRecord) + state.scoreHistory,
          isLoading = false,
          loadingMessage = "",
        )
      }
      persistCurrentAccountSnapshot()
      onDone(
        "Logged roll out request for ${formatAmount(pointsToRollOut)} pts ($ref). ₹200.00 balance remains unchanged until backend payout."
      )
    }
  }

  fun markMessageRead(messageId: String) {
    _uiState.update { state ->
      state.copy(
        messages =
          state.messages.map { msg ->
            if (msg.id == messageId) msg.copy(isUnread = false) else msg
          }
      )
    }
    viewModelScope.launch { persistCurrentAccountSnapshot() }
  }

  fun markAllMessagesRead() {
    _uiState.update { state ->
      state.copy(messages = state.messages.map { it.copy(isUnread = false) })
    }
    viewModelScope.launch { persistCurrentAccountSnapshot() }
  }

  private fun setLoading(loading: Boolean, message: String) {
    _uiState.update { it.copy(isLoading = loading, loadingMessage = message) }
  }

  private fun generateOrderCode(@Suppress("UNUSED_PARAMETER") prefix: String = ""): String =
    OrderIdGenerator.generateUniqueOrderCode(collectAllKnownOrderCodes(_uiState.value))

  private fun collectAllKnownOrderCodes(state: PnpUiState): Set<String> =
    buildSet {
      state.orders.forEach { add(it.orderCode.uppercase()) }
      state.usdtDeposits.forEach { add(it.orderCode.uppercase()) }
      state.transactions.forEach { add(it.orderCode.uppercase()) }
      state.buyOrders.forEach { add(it.orderCode.uppercase()) }
      state.publicOrders.forEach { add(it.orderId.uppercase()) }
      state.managedWithdrawals.forEach {
        add(it.id.uppercase())
        add(it.requestId.uppercase())
      }
      state.withdrawalRequests.forEach {
        add(it.id.uppercase())
        add(it.requestId.uppercase())
      }
      state.orderRecords.keys.forEach { add(it.uppercase()) }
    }

  private fun recordRealReward(
    rewardTxId: String,
    userId: String,
    userName: String,
    amountInr: Double,
    rewardType: String,
    status: String = "Credited",
    note: String = "",
    createdAtEpochMs: Long = nowMillis(),
    createdAtLabel: String = currentTimestampLabel(),
  ) {
    if (amountInr <= 0.0 || rewardTxId.isBlank()) return
    val cleanUid = userId.ifBlank { _uiState.value.activeUserId.ifBlank { _uiState.value.profile.userId } }
    val cleanName = userName.ifBlank { _uiState.value.profile.displayName.ifBlank { "PNP Member" } }
    val record =
      RewardHistoryRecord(
        id = rewardTxId,
        rewardTxId = rewardTxId,
        userId = cleanUid,
        userName = cleanName,
        amountInr = amountInr.roundToTwoDecimals(),
        rewardDateTime = createdAtLabel,
        createdAtEpochMs = createdAtEpochMs,
        rewardType = rewardType,
        status = status,
        note = note,
      )
    var inserted = false
    _uiState.update { cur ->
      if (cur.rewardHistory.any { it.rewardTxId == rewardTxId }) {
        cur
      } else {
        inserted = true
        cur.copy(
          rewardHistory = (listOf(record) + cur.rewardHistory).sortedByDescending { it.createdAtEpochMs },
          allRewardHistoryForAdmin =
            if (cur.isReferralAdminAuthorized) {
              (listOf(record) + cur.allRewardHistoryForAdmin)
                .distinctBy { it.rewardTxId }
                .sortedByDescending { it.createdAtEpochMs }
            } else {
              cur.allRewardHistoryForAdmin
            },
        )
      }
    }
    if (inserted && hasActiveFirebaseSession()) {
      viewModelScope.launch { firestoreRepo?.recordRewardHistoryAtomically(record) }
    }
  }

  private fun upsertLocalAndCloudOrderRecord(
    orderCode: String,
    userId: String,
    userName: String,
    amountInr: Double,
    createdAtEpochMs: Long,
    createdAtLabel: String,
    paymentMethod: String,
    payoutWallet: String,
    payoutUpi: String,
    transactionId: String,
    status: String,
    note: String,
    actor: String,
    sourceKind: String,
  ) {
    val cleanCode = OrderIdGenerator.normalize(orderCode)
    if (cleanCode.isEmpty()) return
    val nowMs = nowMillis()
    val nowLabel = currentTimestampLabel()
    val datePart = createdAtLabel.substringBefore(' ').ifBlank { nowLabel.substringBefore(' ') }
    val timePart = createdAtLabel.substringAfter(' ', "").ifBlank { nowLabel.substringAfter(' ', "00:00") }
    val newEntry =
      OrderStatusHistoryEntry(
        status = status,
        changedAtEpochMs = nowMs,
        changedAtLabel = nowLabel,
        note = note,
        changedBy = actor,
      )
    var toSync: AdminOrderSearchResult? = null
    _uiState.update { cur ->
      val existing = cur.orderRecords[cleanCode]
      val prevHistory = existing?.statusHistory.orEmpty()
      val updatedHistory =
        if (prevHistory.lastOrNull()?.status == status && prevHistory.lastOrNull()?.note == note) {
          prevHistory
        } else {
          prevHistory + newEntry
        }
      val merged =
        AdminOrderSearchResult(
          orderCode = cleanCode,
          userId = userId.ifBlank { existing?.userId.orEmpty() },
          userName = userName.ifBlank { existing?.userName.orEmpty() }.ifBlank { "PNP Member" },
          amountInr = if (amountInr > 0.0) amountInr else (existing?.amountInr ?: 0.0),
          orderDate = existing?.orderDate?.ifBlank { datePart } ?: datePart,
          orderTime = existing?.orderTime?.ifBlank { timePart } ?: timePart,
          paymentMethod = paymentMethod.ifBlank { existing?.paymentMethod.orEmpty() },
          payoutWallet = payoutWallet.ifBlank { existing?.payoutWallet.orEmpty() },
          payoutUpi = payoutUpi.ifBlank { existing?.payoutUpi.orEmpty() },
          transactionId = transactionId.ifBlank { existing?.transactionId.orEmpty() },
          currentStatus = status,
          statusHistory = updatedHistory,
          sourceKind = sourceKind.ifBlank { existing?.sourceKind ?: "ORDER" },
          createdAtEpochMs = existing?.createdAtEpochMs?.takeIf { it > 0L } ?: createdAtEpochMs,
          updatedAtEpochMs = nowMs,
        )
      toSync = merged
      cur.copy(orderRecords = cur.orderRecords + (cleanCode to merged))
    }
    if (hasActiveFirebaseSession()) {
      toSync?.let { rec -> viewModelScope.launch { firestoreRepo?.upsertOrderRecord(rec) } }
    }
  }

  private fun Double.roundToTwoDecimals(): Double = (this * 100.0).roundToInt() / 100.0

  fun saveBankAccount(
    accountHolderName: String,
    accountNumber: String,
    confirmAccountNumber: String,
    ifscCode: String,
    bankName: String,
    securityVerified: Boolean,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      when (
        val res =
          marketplaceCoordinator.saveBankAccount(
            accountHolderName = accountHolderName,
            accountNumber = accountNumber,
            confirmAccountNumber = confirmAccountNumber,
            ifscCode = ifscCode,
            bankName = bankName,
            securityVerified = securityVerified,
          )
      ) {
        is EngineResult.Success -> onDone(true, res.message)
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun saveVerifiedUpiDetail(upiId: String, providerName: String = "UPI", onDone: (Boolean, String) -> Unit) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      when (val res = marketplaceCoordinator.saveVerifiedUpiDetail(upiId, providerName)) {
        is EngineResult.Success -> onDone(true, res.message)
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun submitDepositWithProof(
    amountInr: Double,
    paymentMethod: String,
    submittedUid: String,
    transactionId: String,
    screenshotUri: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      when (
        val res =
          marketplaceCoordinator.submitDepositWithProof(
            amountInr = amountInr,
            paymentMethod = paymentMethod,
            submittedUid = submittedUid,
            transactionId = transactionId,
            screenshotRawUri = screenshotUri,
          )
      ) {
        is EngineResult.Success -> onDone(true, res.message)
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun submitManualWithdrawalRequest(
    amountInr: Double,
    method: ManualWithdrawalMethod,
    accountHolderName: String,
    bankAccountNumber: String,
    ifscCode: String,
    bankName: String,
    upiId: String,
    qrPayload: String = "",
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      when (
        val res =
          marketplaceCoordinator.submitManualWithdrawal(
            amountInr = amountInr,
            method = method,
            accountHolderName = accountHolderName,
            bankAccountNumber = bankAccountNumber,
            ifscCode = ifscCode,
            bankName = bankName,
            upiId = upiId,
            qrPayload = qrPayload,
          )
      ) {
        is EngineResult.Success -> {
          val wdr = _uiState.value.managedWithdrawals.firstOrNull { it.id == res.referenceId }
          if (wdr != null) {
            upsertLocalAndCloudOrderRecord(
              orderCode = wdr.id,
              userId = wdr.userId,
              userName = wdr.userName,
              amountInr = wdr.amountInr,
              createdAtEpochMs = wdr.createdAtEpochMs,
              createdAtLabel = wdr.createdAt,
              paymentMethod = wdr.method.label,
              payoutWallet = wdr.payoutWallet,
              payoutUpi = wdr.upiId.ifBlank { wdr.bankAccountNumber },
              transactionId = wdr.transactionId,
              status = "Pending",
              note = "Manual withdrawal submitted for Admin approval",
              actor = wdr.userId,
              sourceKind = "WITHDRAWAL",
            )
          }
          onDone(true, res.message)
        }
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun claimPublicOrder(orderId: String, onDone: (Boolean, String) -> Unit) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      when (val res = marketplaceCoordinator.claimPublicOrder(orderId)) {
        is EngineResult.Success -> onDone(true, res.message)
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun submitPublicOrderPaymentProof(
    orderId: String,
    payerSubmittedUid: String,
    transactionId: String,
    screenshotUri: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    viewModelScope.launch {
      when (
        val res =
          marketplaceCoordinator.submitPublicOrderPaymentProof(
            orderId = orderId,
            payerSubmittedUid = payerSubmittedUid,
            transactionId = transactionId,
            screenshotRawUri = screenshotUri,
          )
      ) {
        is EngineResult.Success -> onDone(true, res.message)
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun adminApproveDeposit(depositId: String, onDone: (Boolean, String) -> Unit) {
    if (!requireOnline { onDone(false, it) }) return
    if (!_uiState.value.isOwnerAdmin) {
      onDone(false, "Unauthorized: Owner privileges required to approve deposits and edit wallet balances.")
      return
    }
    viewModelScope.launch {
      when (val res = marketplaceCoordinator.adminApproveDeposit(depositId)) {
        is EngineResult.Success -> {
          val dep = _uiState.value.depositRequests.firstOrNull { it.id == depositId }
          if (dep != null) {
            upsertLocalAndCloudOrderRecord(
              orderCode = dep.depositCode,
              userId = dep.userId,
              userName = dep.userName,
              amountInr = dep.amountInr,
              createdAtEpochMs = dep.createdAtEpochMs,
              createdAtLabel = dep.createdAt,
              paymentMethod = dep.paymentMethod,
              payoutWallet = "",
              payoutUpi = dep.submittedUid,
              transactionId = dep.transactionId,
              status = "Approved",
              note = "Deposit approved by ${_uiState.value.adminEmail ?: PRIMARY_ADMIN_EMAIL}",
              actor = _uiState.value.adminEmail ?: PRIMARY_ADMIN_EMAIL,
              sourceKind = "DEPOSIT",
            )
          }
          onDone(true, res.message)
        }
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun adminRejectDeposit(depositId: String, reason: String, onDone: (Boolean, String) -> Unit) {
    if (!requireOnline { onDone(false, it) }) return
    if (!_uiState.value.isOwnerAdmin) {
      onDone(false, "Unauthorized: Owner privileges required to reject deposits.")
      return
    }
    viewModelScope.launch {
      when (val res = marketplaceCoordinator.adminRejectDeposit(depositId, reason)) {
        is EngineResult.Success -> {
          val dep = _uiState.value.depositRequests.firstOrNull { it.id == depositId }
          if (dep != null) {
            upsertLocalAndCloudOrderRecord(
              orderCode = dep.depositCode,
              userId = dep.userId,
              userName = dep.userName,
              amountInr = dep.amountInr,
              createdAtEpochMs = dep.createdAtEpochMs,
              createdAtLabel = dep.createdAt,
              paymentMethod = dep.paymentMethod,
              payoutWallet = "",
              payoutUpi = dep.submittedUid,
              transactionId = dep.transactionId,
              status = "Rejected",
              note = reason,
              actor = _uiState.value.adminEmail ?: PRIMARY_ADMIN_EMAIL,
              sourceKind = "DEPOSIT",
            )
          }
          onDone(true, res.message)
        }
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun adminApproveManagedWithdrawal(withdrawalId: String, onDone: (Boolean, String) -> Unit) {
    if (!requireOnline { onDone(false, it) }) return
    if (!_uiState.value.isOwnerAdmin) {
      onDone(false, "Unauthorized: Owner privileges required for withdrawal approval.")
      return
    }
    viewModelScope.launch {
      when (val res = marketplaceCoordinator.adminApproveWithdrawal(withdrawalId)) {
        is EngineResult.Success -> {
          val wdr = _uiState.value.managedWithdrawals.firstOrNull { it.id == withdrawalId }
          if (wdr != null) {
            upsertLocalAndCloudOrderRecord(
              orderCode = wdr.id,
              userId = wdr.userId,
              userName = wdr.userName,
              amountInr = wdr.amountInr,
              createdAtEpochMs = wdr.createdAtEpochMs,
              createdAtLabel = wdr.createdAt,
              paymentMethod = wdr.method.label,
              payoutWallet = wdr.payoutWallet,
              payoutUpi = wdr.upiId.ifBlank { wdr.bankAccountNumber },
              transactionId = wdr.transactionId,
              status = "Approved",
              note = "Approved and published to Public Order List (${wdr.publicOrderId.orEmpty()})",
              actor = _uiState.value.adminEmail ?: PRIMARY_ADMIN_EMAIL,
              sourceKind = "WITHDRAWAL",
            )
          }
          onDone(true, res.message)
        }
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun adminRejectManagedWithdrawal(withdrawalId: String, reason: String, onDone: (Boolean, String) -> Unit) {
    if (!requireOnline { onDone(false, it) }) return
    if (!_uiState.value.isOwnerAdmin) {
      onDone(false, "Unauthorized: Owner privileges required for withdrawal rejection and refunds.")
      return
    }
    viewModelScope.launch {
      when (val res = marketplaceCoordinator.adminRejectWithdrawal(withdrawalId, reason)) {
        is EngineResult.Success -> {
          val wdr = _uiState.value.managedWithdrawals.firstOrNull { it.id == withdrawalId }
          if (wdr != null) {
            upsertLocalAndCloudOrderRecord(
              orderCode = wdr.id,
              userId = wdr.userId,
              userName = wdr.userName,
              amountInr = wdr.amountInr,
              createdAtEpochMs = wdr.createdAtEpochMs,
              createdAtLabel = wdr.createdAt,
              paymentMethod = wdr.method.label,
              payoutWallet = wdr.payoutWallet,
              payoutUpi = wdr.upiId.ifBlank { wdr.bankAccountNumber },
              transactionId = wdr.transactionId,
              status = "Rejected",
              note = reason.ifBlank { "Rejected by admin" },
              actor = _uiState.value.adminEmail ?: PRIMARY_ADMIN_EMAIL,
              sourceKind = "WITHDRAWAL",
            )
          }
          onDone(true, res.message)
        }
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun adminCompleteManagedWithdrawal(
    withdrawalId: String,
    transactionId: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    if (!_uiState.value.isOwnerAdmin) {
      onDone(false, "Unauthorized: Owner privileges required for withdrawal completion and deductions.")
      return
    }
    viewModelScope.launch {
      when (val res = marketplaceCoordinator.adminCompleteWithdrawal(withdrawalId, transactionId)) {
        is EngineResult.Success -> {
          val wdr = _uiState.value.managedWithdrawals.firstOrNull { it.id == withdrawalId }
          if (wdr != null) {
            upsertLocalAndCloudOrderRecord(
              orderCode = wdr.id,
              userId = wdr.userId,
              userName = wdr.userName,
              amountInr = wdr.amountInr,
              createdAtEpochMs = wdr.createdAtEpochMs,
              createdAtLabel = wdr.createdAt,
              paymentMethod = wdr.method.label,
              payoutWallet = wdr.payoutWallet,
              payoutUpi = wdr.upiId.ifBlank { wdr.bankAccountNumber },
              transactionId = transactionId.trim(),
              status = "Completed",
              note = "Completed by Admin (TXN: ${transactionId.trim()})",
              actor = _uiState.value.adminEmail ?: PRIMARY_ADMIN_EMAIL,
              sourceKind = "WITHDRAWAL",
            )
          }
          onDone(true, res.message)
        }
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun adminVerifyPublicOrderPayment(
    paymentTxId: String,
    approve: Boolean,
    rejectionReason: String = "",
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    if (!_uiState.value.isOwnerAdmin) {
      onDone(false, "Unauthorized: Owner privileges required to verify and settle public order balances.")
      return
    }
    viewModelScope.launch {
      when (
        val res =
          marketplaceCoordinator.adminVerifyPublicOrderPayment(
            paymentTxId = paymentTxId,
            approve = approve,
            rejectionReason = rejectionReason,
          )
      ) {
        is EngineResult.Success -> {
          val ptx = _uiState.value.orderPaymentTransactions.firstOrNull { it.id == paymentTxId }
          val wdr = ptx?.let { p -> _uiState.value.managedWithdrawals.firstOrNull { it.id == p.withdrawalId } }
          if (wdr != null && ptx != null) {
            upsertLocalAndCloudOrderRecord(
              orderCode = wdr.id,
              userId = wdr.userId,
              userName = wdr.userName,
              amountInr = wdr.amountInr,
              createdAtEpochMs = wdr.createdAtEpochMs,
              createdAtLabel = wdr.createdAt,
              paymentMethod = wdr.method.label,
              payoutWallet = wdr.payoutWallet,
              payoutUpi = wdr.upiId.ifBlank { wdr.bankAccountNumber },
              transactionId = if (approve) ptx.transactionId else "",
              status = if (approve) "Completed" else "Approved",
              note =
                if (approve) "Public order settled (TXN: ${ptx.transactionId})"
                else "Payment proof rejected: $rejectionReason",
              actor = _uiState.value.adminEmail ?: PRIMARY_ADMIN_EMAIL,
              sourceKind = "WITHDRAWAL",
            )
          }
          onDone(true, res.message)
        }
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun adminToggleUserFreeze(targetUserId: String, freeze: Boolean, onDone: (Boolean, String) -> Unit) {
    if (!requireOnline { onDone(false, it) }) return
    if (!_uiState.value.isOwnerAdmin) {
      onDone(false, "Unauthorized: Owner privileges required to freeze or unfreeze accounts.")
      return
    }
    viewModelScope.launch {
      when (val res = marketplaceCoordinator.adminToggleUserFreeze(targetUserId, freeze)) {
        is EngineResult.Success -> onDone(true, res.message)
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun adminUpdateAppConfiguration(newConfig: AppConfiguration, onDone: (Boolean, String) -> Unit) {
    if (!requireOnline { onDone(false, it) }) return
    if (!_uiState.value.isOwnerAdmin) {
      onDone(false, "Unauthorized: Owner privileges required for global and crypto configuration changes.")
      return
    }
    viewModelScope.launch {
      when (val res = marketplaceCoordinator.adminUpdateConfiguration(newConfig)) {
        is EngineResult.Success -> onDone(true, res.message)
        is EngineResult.Error -> onDone(false, res.reason)
      }
    }
  }

  fun captureReferralAttribution(
    referralCode: String,
    source: ReferralAttributionSource,
    apkDownloaded: Boolean = false,
  ) {
    val cleanCode = normalizeReferralCode(referralCode)
    if (cleanCode.length < 4) return
    val state = _uiState.value
    if (state.isAuthenticated &&
      state.profile.invitationCode.isNotBlank() &&
      cleanCode.equals(state.profile.invitationCode, ignoreCase = true)
    ) {
      return
    }
    val attr =
      PendingReferralAttribution(
        referralCode = cleanCode,
        source = source,
        capturedAtEpochMs = nowMillis(),
        apkDownloaded = apkDownloaded,
      )
    _uiState.update {
      it.copy(
        pendingReferralAttribution = attr,
        showReferralLandingOnOpen = !it.isAuthenticated,
      )
    }
    viewModelScope.launch {
      prefsRepository?.savePendingReferralAttribution(attr)
      if (hasActiveFirebaseSession()) {
        val cur = _uiState.value
        val activeUid = cur.activeUserId
        if (activeUid.isNotBlank() && cur.referredByUserId.isBlank()) {
          val linked =
            firestoreRepo?.linkReferralByCode(
              rawReferralCode = cleanCode,
              referredPnpId = cur.profile.userId.ifBlank { activeUid },
              referredDisplayName = cur.profile.displayName.ifBlank { "Member" },
              referralDate = currentTimestampLabel(),
              attributionSource = source,
              apkDownloaded = apkDownloaded,
            )?.getOrNull()
          if (linked != null) {
            firestoreRepo?.markUserReferredBy(linked.referrerUserId, linked.referrerCode)
            prefsRepository?.savePendingReferralAttribution(null)
            _uiState.update {
              it.copy(
                pendingReferralAttribution = null,
                showReferralLandingOnOpen = false,
                referredByUserId = linked.referrerUserId,
                referredByCode = linked.referrerCode,
              )
            }
          }
        }
      }
    }
  }

  fun dismissReferralLanding() {
    _uiState.update { it.copy(showReferralLandingOnOpen = false) }
  }

  suspend fun recordVerifiedDepositForReferral(
    depositTxId: String,
    depositAmountInr: Double,
    txStatus: TxStatus = TxStatus.SUCCESS,
  ) {
    val uid = _uiState.value.activeUserId
    if (uid.isBlank()) return
    recordVerifiedDepositForReferralForUser(
      referredUserId = uid,
      depositTxId = depositTxId,
      depositAmountInr = depositAmountInr,
      txStatus = txStatus,
    )
  }

  suspend fun recordVerifiedDepositForReferralForUser(
    referredUserId: String,
    depositTxId: String,
    depositAmountInr: Double,
    txStatus: TxStatus = TxStatus.SUCCESS,
  ) {
    if (referredUserId.isBlank() || txStatus != TxStatus.SUCCESS || depositAmountInr <= 0.0) return
    val nowLabel = currentTimestampLabel()
    if (hasActiveFirebaseSession()) {
      firestoreRepo?.recordVerifiedDepositOnReferralForUser(
        referredUserId = referredUserId,
        depositTxId = depositTxId,
        depositAmountInr = depositAmountInr,
        createdAtLabel = nowLabel,
        txStatus = txStatus,
      )
      return
    }
    when (
      val res =
        authService.processVerifiedDepositForReferral(
          referredUserId = referredUserId,
          depositTxId = depositTxId,
          verifiedAmountInr = depositAmountInr,
        )
    ) {
      is ReferralDepositProgressResult.Progressed -> {
        val activeUid = _uiState.value.activeUserId
        refreshReferralRecordsLocked(activeUid)
        if (res.bonusCreditedNow) {
          recordRealReward(
            rewardTxId = "reward_ref_${res.referral.referralId}",
            userId = res.referral.referrerUserId,
            userName = res.updatedReferrerSnapshot?.profile?.displayName ?: "PNP Member",
            amountInr = REFERRAL_BONUS_INR,
            rewardType = "Referral Bonus",
            status = "Credited",
            note = "₹400 Referral Bonus for ${res.referral.referredDisplayName}",
          )
          if (res.referral.referrerUserId == activeUid) {
            val updated = res.updatedReferrerSnapshot ?: authService.restoreAccountByUserId(activeUid)
            updated?.let { applyAccountSnapshot(it) }
          }
        }
      }
      is ReferralDepositProgressResult.DuplicateOrIgnored,
      is ReferralDepositProgressResult.NoReferral -> Unit
    }
  }

  private suspend fun refreshReferralRecordsLocked(activeUid: String) {
    if (activeUid.isBlank()) return
    val myRefs = authService.getReferralsForReferrer(activeUid)
    val myBonuses =
      authService.getAllReferralBonusTransactions(activeUid, _uiState.value.adminEmail)
        .filter { it.referrerUserId == activeUid }
    val allRefsForAdmin =
      if (_uiState.value.isReferralAdminAuthorized) {
        authService.getAllReferralsForAdmin(
          requesterUserId = activeUid,
          requesterEmail = _uiState.value.adminEmail,
          filter = AdminReferralFilter.ALL,
          searchQuery = "",
        )
      } else {
        emptyList()
      }
    _uiState.update { cur ->
      cur.copy(
        referralRecords = if (!hasActiveFirebaseSession()) myRefs else cur.referralRecords,
        referralBonusTransactions =
          (myBonuses + cur.referralBonusTransactions).distinctBy { it.bonusTxId },
        allReferralRecordsForAdmin =
          if (!hasActiveFirebaseSession()) allRefsForAdmin else cur.allReferralRecordsForAdmin,
      )
    }
  }

  fun adminReviewReferral(
    referralId: String,
    approve: Boolean,
    reason: String = "",
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val state = _uiState.value
    if (!state.isOwnerAdmin) {
      onDone(false, "Unauthorized: Owner privileges required to approve or reject referral bonuses.")
      return
    }
    viewModelScope.launch {
      if (hasActiveFirebaseSession()) {
        val r =
          firestoreRepo?.adminReviewReferral(
            referralId = referralId,
            approve = approve,
            reason = reason,
            createdAtLabel = currentTimestampLabel(),
          )
        if (r?.isSuccess == true) {
          onDone(true, if (approve) "Referral approved and settled." else "Referral rejected.")
        } else {
          onDone(false, r?.exceptionOrNull()?.message ?: "Referral review failed.")
        }
        return@launch
      }
      when (
        val res =
          authService.reviewReferralByAdmin(
            requesterUserId = state.activeUserId,
            requesterEmail = state.adminEmail,
            referralId = referralId,
            approve = approve,
            reason = reason,
          )
      ) {
        is AdminReferralReviewResult.Updated -> {
          refreshReferralRecordsLocked(state.activeUserId)
          if (res.updatedReferrerSnapshot != null && res.referral.referrerUserId == state.activeUserId) {
            applyAccountSnapshot(res.updatedReferrerSnapshot)
          }
          onDone(true, res.message)
        }
        is AdminReferralReviewResult.Unauthorized -> onDone(false, res.reason)
        is AdminReferralReviewResult.Rejected -> onDone(false, res.reason)
      }
    }
  }

  fun flagReferralSuspicious(
    referralId: String,
    reason: String,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val state = _uiState.value
    if (!state.isOwnerAdmin) {
      onDone(false, "Unauthorized: Owner privileges required for referral compliance changes.")
      return
    }
    viewModelScope.launch {
      if (hasActiveFirebaseSession()) {
        val r = firestoreRepo?.flagReferralSuspicious(referralId, reason)
        if (r?.isSuccess == true) {
          onDone(true, "Referral flagged as suspicious.")
        } else {
          onDone(false, r?.exceptionOrNull()?.message ?: "Failed to flag referral.")
        }
        return@launch
      }
      when (
        val res =
          authService.flagReferralSuspicious(
            requesterUserId = state.activeUserId,
            requesterEmail = state.adminEmail,
            referralId = referralId,
            reason = reason,
          )
      ) {
        is AdminReferralReviewResult.Updated -> {
          refreshReferralRecordsLocked(state.activeUserId)
          onDone(true, res.message)
        }
        is AdminReferralReviewResult.Unauthorized -> onDone(false, res.reason)
        is AdminReferralReviewResult.Rejected -> onDone(false, res.reason)
      }
    }
  }

  fun addOrUpdateUsdtWallet(
    network: UsdtNetwork,
    rawAddress: String,
    label: String = "",
    editingWalletId: String? = null,
    onDone: (Boolean, String) -> Unit,
  ) {
    if (!requireOnline { onDone(false, it) }) return
    val cleanAddress = rawAddress.trim()
    val cleanLabel = label.trim().take(48)
    if (!isValidUsdtWithdrawalAddress(cleanAddress, network)) {
      onDone(
        false,
        "Invalid ${network.shortName} (${network.fullNetworkName}) wallet address format.",
      )
      return
    }
    val curState = _uiState.value
    val duplicate =
      curState.usdtWallets.any { existing ->
        existing.id != editingWalletId &&
          existing.network == network &&
          existing.walletAddress.equals(cleanAddress, ignoreCase = network != UsdtNetwork.TRON_TRC20 && network != UsdtNetwork.TON)
      }
    if (duplicate) {
      onDone(false, "This ${network.shortName} wallet address is already saved.")
      return
    }
    val nowMs = nowMillis()
    val nowLabel = currentTimestampLabel()
    val uid = curState.activeUserId.ifBlank { curState.profile.userId }
    val existingItem = editingWalletId?.let { eid -> curState.usdtWallets.firstOrNull { it.id == eid } }
    val savedWallet =
      UserUsdtWallet(
        id = existingItem?.id ?: "uw_${nowMs}_${idSeq.getAndIncrement()}",
        userId = uid,
        network = network,
        walletAddress = cleanAddress,
        label = cleanLabel,
        createdAt = existingItem?.createdAt ?: nowLabel,
        createdAtEpochMs = existingItem?.createdAtEpochMs ?: nowMs,
        updatedAtEpochMs = nowMs,
      )
    _uiState.update { state ->
      val updatedList =
        if (existingItem != null) {
          state.usdtWallets.map { if (it.id == existingItem.id) savedWallet else it }
        } else {
          listOf(savedWallet) + state.usdtWallets
        }
      state.copy(usdtWallets = updatedList)
    }
    viewModelScope.launch {
      if (hasActiveFirebaseSession()) {
        firestoreRepo?.saveUsdtWallet(savedWallet)
      }
      persistCurrentAccountSnapshot()
      onDone(
        true,
        if (existingItem != null) "${network.shortName} USDT wallet updated." else "${network.shortName} USDT wallet added.",
      )
    }
  }

  fun deleteUsdtWallet(walletId: String, onDone: (Boolean, String) -> Unit) {
    if (!requireOnline { onDone(false, it) }) return
    val target = _uiState.value.usdtWallets.firstOrNull { it.id == walletId }
    if (target == null) {
      onDone(false, "USDT wallet not found.")
      return
    }
    _uiState.update { state ->
      state.copy(usdtWallets = state.usdtWallets.filterNot { it.id == walletId })
    }
    viewModelScope.launch {
      if (hasActiveFirebaseSession()) {
        firestoreRepo?.deleteUsdtWallet(walletId)
      }
      persistCurrentAccountSnapshot()
      onDone(true, "${target.network.shortName} USDT wallet deleted.")
    }
  }

  fun adminSearchOrderById(
    rawOrderCode: String,
    onResult: (AdminOrderSearchResult?, String?) -> Unit,
  ) {
    if (!requireOnline { onResult(null, it) }) return
    val state = _uiState.value
    if (!state.isReferralAdminAuthorized) {
      onResult(null, "Unauthorized: Admin access required.")
      return
    }
    val cleanCode = OrderIdGenerator.normalize(rawOrderCode)
    if (!OrderIdGenerator.isValidOrderCode(cleanCode)) {
      onResult(null, "Enter a valid 8-character alphanumeric Order ID (A-Z, 0-9).")
      return
    }
    viewModelScope.launch {
      if (hasActiveFirebaseSession()) {
        val cloudRes = firestoreRepo?.searchOrderRecordByCodeForAdmin(cleanCode)?.getOrNull()
        if (cloudRes != null) {
          _uiState.update { it.copy(orderRecords = it.orderRecords + (cleanCode to cloudRes)) }
          onResult(cloudRes, null)
          return@launch
        }
      }
      val cur = _uiState.value
      cur.orderRecords[cleanCode]?.let {
        onResult(it, null)
        return@launch
      }
      val ord = cur.orders.firstOrNull { it.orderCode.equals(cleanCode, ignoreCase = true) }
      if (ord != null) {
        val parts = ord.createdAt.split(" ")
        val payoutDisplay = resolveOrderPayoutDisplay(cur, ord, nowMillis())
        onResult(
          AdminOrderSearchResult(
            orderCode = ord.orderCode,
            userId = cur.activeUserId.ifBlank { cur.profile.userId },
            userName = cur.profile.displayName.ifBlank { "PNP Member" },
            amountInr = ord.inrAmount,
            orderDate = parts.getOrNull(0).orEmpty(),
            orderTime = parts.getOrNull(1).orEmpty(),
            paymentMethod = ord.paymentType,
            payoutWallet = payoutDisplay.payoutWallet,
            payoutUpi = payoutDisplay.payoutUpi,
            transactionId = "",
            currentStatus =
              when (ord.status) {
                OrderStatus.AWAITING_PAYMENT -> "Pending"
                OrderStatus.PENDING_REVIEW -> "Under Review"
                OrderStatus.COMPLETED -> "Success"
                OrderStatus.CANCELLED -> "Failed"
              },
            statusHistory =
              listOf(
                OrderStatusHistoryEntry(
                  status = ord.status.name,
                  changedAtEpochMs = ord.createdAtEpochMs,
                  changedAtLabel = ord.createdAt,
                  note = ord.instructions.take(120),
                  changedBy = cur.activeUserId,
                )
              ),
            sourceKind = "INR_ORDER",
            createdAtEpochMs = ord.createdAtEpochMs,
            updatedAtEpochMs = nowMillis(),
          ),
          null,
        )
        return@launch
      }
      val usdtDep = cur.usdtDeposits.firstOrNull { it.orderCode.equals(cleanCode, ignoreCase = true) }
      if (usdtDep != null) {
        val parts = usdtDep.createdAt.split(" ")
        onResult(
          AdminOrderSearchResult(
            orderCode = usdtDep.orderCode,
            userId = cur.activeUserId.ifBlank { cur.profile.userId },
            userName = cur.profile.displayName.ifBlank { "PNP Member" },
            amountInr = convertUsdtToInr(usdtDep.verifiedAmountUsdt ?: usdtDep.requestedAmountUsdt),
            orderDate = parts.getOrNull(0).orEmpty(),
            orderTime = parts.getOrNull(1).orEmpty(),
            paymentMethod = "USDT ${usdtDep.network.shortName}",
            payoutWallet = usdtDep.network.displayName,
            payoutUpi = usdtDep.recipientAddress,
            transactionId = usdtDep.txHash.orEmpty(),
            currentStatus = usdtDep.status.name,
            statusHistory =
              listOf(
                OrderStatusHistoryEntry(
                  status = usdtDep.status.name,
                  changedAtEpochMs = usdtDep.createdAtEpochMs,
                  changedAtLabel = usdtDep.createdAt,
                  note = usdtDep.verificationMessage,
                  changedBy = cur.activeUserId,
                )
              ),
            sourceKind = "USDT_DEPOSIT",
            createdAtEpochMs = usdtDep.createdAtEpochMs,
            updatedAtEpochMs = nowMillis(),
          ),
          null,
        )
        return@launch
      }
      val wdr =
        cur.managedWithdrawals.firstOrNull {
          it.id.equals(cleanCode, ignoreCase = true) ||
            it.requestId.equals(cleanCode, ignoreCase = true) ||
            it.publicOrderId.equals(cleanCode, ignoreCase = true)
        }
      if (wdr != null) {
        val parts = wdr.createdAt.split(" ")
        onResult(
          AdminOrderSearchResult(
            orderCode = wdr.id,
            userId = wdr.userId,
            userName = wdr.userName,
            amountInr = wdr.amountInr,
            orderDate = parts.getOrNull(0).orEmpty(),
            orderTime = parts.getOrNull(1).orEmpty(),
            paymentMethod = wdr.method.label,
            payoutWallet = wdr.payoutWallet.ifBlank { wdr.bankName },
            payoutUpi = wdr.upiId.ifBlank { wdr.bankAccountNumber },
            transactionId = wdr.transactionId,
            currentStatus = wdr.status.label,
            statusHistory = wdr.statusHistory,
            sourceKind = "WITHDRAWAL",
            createdAtEpochMs = wdr.createdAtEpochMs,
            updatedAtEpochMs = wdr.updatedAtEpochMs,
          ),
          null,
        )
        return@launch
      }
      val pubOrd = cur.publicOrders.firstOrNull { it.orderId.equals(cleanCode, ignoreCase = true) }
      if (pubOrd != null) {
        val parts = pubOrd.createdAt.split(" ")
        onResult(
          AdminOrderSearchResult(
            orderCode = pubOrd.orderId,
            userId = pubOrd.ownerUserId,
            userName = pubOrd.ownerUserName,
            amountInr = pubOrd.amountInr,
            orderDate = parts.getOrNull(0).orEmpty(),
            orderTime = parts.getOrNull(1).orEmpty(),
            paymentMethod = pubOrd.method.label,
            payoutWallet = pubOrd.bankName.ifBlank { "Public Order" },
            payoutUpi = pubOrd.upiId.ifBlank { pubOrd.bankAccountNumber },
            transactionId = pubOrd.activePaymentTxId.orEmpty(),
            currentStatus = pubOrd.status.label,
            statusHistory =
              listOf(
                OrderStatusHistoryEntry(
                  status = pubOrd.status.label,
                  changedAtEpochMs = pubOrd.updatedAtEpochMs,
                  changedAtLabel = pubOrd.createdAt,
                  note = "Public Order ${pubOrd.orderId}",
                  changedBy = pubOrd.ownerUserId,
                )
              ),
            sourceKind = "PUBLIC_ORDER",
            createdAtEpochMs = pubOrd.createdAtEpochMs,
            updatedAtEpochMs = pubOrd.updatedAtEpochMs,
          ),
          null,
        )
        return@launch
      }
      onResult(null, "Order Not Found")
    }
  }

  class Factory(
    private val repo: PnpPreferencesRepository,
    private val firestoreRepo: PnpFirestoreRepository? = null,
    private val marketplaceRepo: PnpMarketplaceFirestoreRepository? = null,
    private val proofImageStorage: ProofImageStorage? = null,
    private val connectivityFlow: StateFlow<Boolean>? = null,
    private val phoneAuthGateway: PhoneAuthGateway? = null,
    private val firebaseAuthProvider: (() -> FirebaseAuth?)? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      val tokenSupplier: suspend () -> String? = {
        val auth = firebaseAuthProvider?.invoke() ?: runCatching { Firebase.auth }.getOrNull()
        runCatching { auth?.currentUser?.getIdToken(false)?.await()?.token }.getOrNull()
      }
      return PnpPayViewModel(
        prefsRepository = repo,
        walletService =
          DefaultWalletService(
            backendBaseUrl = BuildConfig.AUTH_API_BASE_URL,
            idTokenProvider = tokenSupplier,
          ),
        firestoreRepo = firestoreRepo,
        marketplaceRepo = marketplaceRepo,
        proofImageStorage = proofImageStorage,
        providerVerifier =
          HttpPaymentProviderVerifier(
            baseUrl = BuildConfig.AUTH_API_BASE_URL,
            idTokenProvider = tokenSupplier,
          ),
        connectivityFlow = connectivityFlow,
        phoneAuthGateway = phoneAuthGateway,
        firebaseAuthProvider = firebaseAuthProvider,
      ) as T
    }
  }

  companion object {
    private fun formatAmount(value: Double): String = String.format("%,.2f", value)

    private fun createInitialState(): PnpUiState {
      val profile = UserProfile()
      val banners =
        listOf(
          PromoBanner(
            id = "banner-1",
            tag = "CASHBACK",
            title = "$CASHBACK_RATE_PERCENT% Cashback Rewards",
            subtitle = "Calculate $CASHBACK_RATE_PERCENT% estimated rewards across ₹200–₹10,000 order slots.",
            ctaLabel = "View Cashback",
            isPurpleTheme = true,
            targetRoute = "cashback",
          ),
          PromoBanner(
            id = "banner-2",
            tag = "GUIDES & TEAM",
            title = "Level B (2%) & C Referral Rewards",
            subtitle = "Inspect 2% Level B & 1.5% Level C commission structure and UPI tutorials.",
            ctaLabel = "Open Tutorials",
            isPurpleTheme = false,
            targetRoute = "tutorials",
          ),
        )

      val orders = emptyList<DemoOrder>()
      val transactions = emptyList<DemoTransaction>()
      val teamMembers = emptyList<TeamMember>()

      val cashbackOffers =
        listOf(
          CashbackOffer(
            id = "cb-1",
            title = "Starter ₹200 Slot",
            category = CashbackCategory.FAST_PAYOUT,
            orderAmountInr = 200.00,
            cashbackPercent = CASHBACK_RATE_PERCENT,
            rewardInr = calculateCashbackReward(200.00),
            maxQuantity = 5,
            selectedQuantity = 1,
            isTopPick = true,
          ),
          CashbackOffer(
            id = "cb-2",
            title = "Priority Payout Slot",
            category = CashbackCategory.FAST_PAYOUT,
            orderAmountInr = 1000.00,
            cashbackPercent = CASHBACK_RATE_PERCENT,
            rewardInr = calculateCashbackReward(1000.00),
            maxQuantity = 4,
            selectedQuantity = 1,
            isTopPick = true,
          ),
          CashbackOffer(
            id = "cb-3",
            title = "VIP Tier Slot",
            category = CashbackCategory.VIP_TIER,
            orderAmountInr = 2500.00,
            cashbackPercent = CASHBACK_RATE_PERCENT,
            rewardInr = calculateCashbackReward(2500.00),
            maxQuantity = 3,
            selectedQuantity = 1,
            isTopPick = true,
          ),
          CashbackOffer(
            id = "cb-4",
            title = "USDT Settlement Slot",
            category = CashbackCategory.USDT,
            orderAmountInr = 5000.00,
            cashbackPercent = CASHBACK_RATE_PERCENT,
            rewardInr = calculateCashbackReward(5000.00),
            maxQuantity = 2,
            selectedQuantity = 1,
            isTopPick = false,
          ),
        )

      val scoreHistory = emptyList<ScoreRecord>()

      val messages =
        listOf(
          DemoMessage(
            id = "msg-1",
            title = "Welcome to PNP Pay",
            preview = "Your wallet balance is ₹0.00. Submit a deposit to begin.",
            body =
              "PNP Pay starts at ₹0.00 balance ($USDT_CONFIGURED_RATE_LABEL). Link your bank account, submit a deposit with UTR & screenshot for Admin verification, or claim approved Public Orders once available.",
            timestamp = "System",
            category = "System",
            isUnread = true,
          ),
          DemoMessage(
            id = "msg-2",
            title = "Team Commission Summary",
            preview = "Level B (${TEAM_B_COMMISSION_RATE_PERCENT.toInt()}%) & C commission metrics ready.",
            body =
              "Review your Level B (${TEAM_B_COMMISSION_RATE_PERCENT.toInt()}% rate) and Level C (1.5% rate) commission breakdown in the Team screen. Payouts require verified backend settlement.",
            timestamp = "System",
            category = "Team",
            isUnread = false,
          ),
        )

      val tutorials =
        listOf(
          TutorialItem(
            id = "tut-1",
            title = "Sell Tutorial",
            subtitle = "Understand order layout, receipt upload, and verification status flow.",
            date = "2026-11-20",
            duration = "2 min guide",
            steps =
              listOf(
                "1. Open the Order tab from the center bottom navigation button.",
                "2. Check the ₹200.00 order amount, reference code, and expiry countdown.",
                "3. Copy the payment details using the Copy buttons.",
                "4. Upload a receipt via Photo Picker and tap Continue or Cancel.",
              ),
          ),
          TutorialItem(
            id = "tut-2",
            title = "Buy Payout Order",
            subtitle = "How cashback rewards and payout orders work.",
            date = "2026-11-21",
            duration = "3 min guide",
            steps =
              listOf(
                "1. Open Cashback from Home or My Account to check your 5.2% cashback rate and reward totals.",
                "2. Open Payment or Order History to inspect Received and Purchase orders.",
                "3. Upload your payment screenshot to move Pending orders to Under Review.",
                "4. Failed orders will not be charged and any deducted amount is refunded automatically.",
              ),
          ),
          TutorialItem(
            id = "tut-3",
            title = "UPI Link Tutorial",
            subtitle = "Configure and copy your UPI payout handle safely.",
            date = "2026-11-22",
            duration = "2 min guide",
            steps =
              listOf(
                "1. View your UPI handle on My Account or inside any active Order.",
                "2. Tap the Copy icon to copy your UPI handle.",
                "3. Never share real banking PINs or passwords inside the app.",
              ),
          ),
        )

      return PnpUiState(
        profile = profile,
        banners = banners,
        transactions = transactions,
        orders = orders,
        teamStats = TeamStats(),
        teamMembers = teamMembers,
        cashbackOffers = cashbackOffers,
        scoreHistory = scoreHistory,
        messages = messages,
        tutorials = tutorials,
        previewRewardInr = 0.0,
        currentScore = 0.0,
        redeemedPoints = 0.0,
        totalDepositsInr = 0.0,
        totalRedemptionsInr = 0.0,
      )
    }
  }
}
