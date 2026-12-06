package com.example.viewmodel

import android.net.Uri
import com.example.BuildConfig
import com.example.data.*
import com.example.firebase.PnpMarketplaceFirestoreRepository
import com.example.model.*
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Coordinates banking, deposit, withdrawal (automatic & manual), public order claiming/payment,
 * wallet ledger, admin approvals, audit logs, and global configuration across [CoreOperationsEngine],
 * [AuthAccountService], [PaymentProviderVerifier], and optional [PnpMarketplaceFirestoreRepository].
 */
class MarketplaceCoordinator(
  private val authService: AuthAccountService,
  private val uiState: MutableStateFlow<PnpUiState>,
  private val marketplaceRepo: PnpMarketplaceFirestoreRepository? = null,
  private val proofImageStorage: ProofImageStorage? = null,
  private val providerVerifier: PaymentProviderVerifier = HttpPaymentProviderVerifier(BuildConfig.AUTH_API_BASE_URL),
  private val nowMillis: () -> Long = { System.currentTimeMillis() },
  private val hasFirebaseSession: () -> Boolean = { false },
  private val onPersistActiveUser: suspend () -> Unit = {},
  private val onVerifiedDepositCredited: suspend (userId: String, depositId: String, amountInr: Double) -> Unit = { _, _, _ -> },
) {
  val engine = CoreOperationsEngine()
  private val opMutex = Mutex()

  suspend fun hydrateFromLocalStore() {
    opMutex.withLock {
      val stored = authService.getMarketplaceState()
      val snapshots = authService.listAccountSnapshots()
      var merged = stored
      snapshots.forEach { snap ->
        val uid = snap.userId
        if (uid.isNotBlank()) {
          val nextNames = merged.userNames + (uid to snap.profile.displayName.ifBlank { "PNP Member" })
          val nextBal =
            if (uid in merged.userBalances) merged.userBalances
            else merged.userBalances + (uid to snap.previewBalanceInr)
          val nextRes =
            if (uid in merged.userReservedBalances) merged.userReservedBalances
            else merged.userReservedBalances + (uid to snap.reservedWithdrawalInr)
          val nextFrozen = if (snap.accountFrozen) merged.frozenUsers + uid else merged.frozenUsers
          merged =
            merged.copy(
              userNames = nextNames,
              userBalances = nextBal,
              userReservedBalances = nextRes,
              frozenUsers = nextFrozen,
            )
        }
      }
      engine.replaceAll(merged)
      pushEngineStateToUiLocked()
    }
  }

  fun syncActiveUserIntoEngine(snapshot: AccountSnapshot) {
    engine.syncUserSnapshot(
      userId = snapshot.userId,
      displayName = snapshot.profile.displayName,
      availableBalanceInr = snapshot.previewBalanceInr,
      reservedInr = snapshot.reservedWithdrawalInr,
      isFrozen = snapshot.accountFrozen,
      overwriteExisting = true,
    )
    pushEngineStateToUiLocked()
  }

  fun mergeCloudSlice(transform: (SharedMarketplaceState) -> SharedMarketplaceState) {
    val next = transform(engine.snapshot())
    engine.replaceAll(next)
    pushEngineStateToUiLocked()
  }

  suspend fun saveBankAccount(
    accountHolderName: String,
    accountNumber: String,
    confirmAccountNumber: String,
    ifscCode: String,
    bankName: String,
    securityVerified: Boolean,
  ): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      val uid = st.activeUserId.ifBlank { st.profile.userId }
      if (uid.isBlank()) return@withLock EngineResult.Error("Sign in to link a bank account.")
      val res =
        engine.saveBankAccount(
          userId = uid,
          accountHolderName = accountHolderName,
          accountNumber = accountNumber,
          confirmAccountNumber = confirmAccountNumber,
          ifscCode = ifscCode,
          bankName = bankName,
          securityVerified = securityVerified,
          allowModifyByAdmin = st.isReferralAdminAuthorized,
          nowMs = nowMillis(),
        )
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession()) {
          snap.bankAccounts.firstOrNull { it.id == res.referenceId }?.let {
            marketplaceRepo?.upsertBankAccount(it)
          }
        }
        pushEngineStateToUiLocked()
        onPersistActiveUser()
      }
      res
    }

  suspend fun saveVerifiedUpiDetail(upiId: String, providerName: String = "UPI"): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      val uid = st.activeUserId.ifBlank { st.profile.userId }
      if (uid.isBlank()) return@withLock EngineResult.Error("Sign in to save UPI details.")
      val res = engine.saveUpiDetail(userId = uid, upiId = upiId, providerName = providerName, nowMs = nowMillis())
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession()) {
          snap.upiDetails.firstOrNull { it.id == res.referenceId }?.let {
            marketplaceRepo?.upsertUpiDetail(it)
          }
        }
        pushEngineStateToUiLocked()
      }
      res
    }

  suspend fun syncUpiAccountVerificationState(account: UpiAccount) {
    opMutex.withLock {
      val st = uiState.value
      val uid = st.activeUserId.ifBlank { st.profile.userId }
      if (uid.isBlank()) return@withLock
      val res =
        engine.saveUpiDetail(
          userId = uid,
          upiId = account.upiId,
          providerName = account.provider.displayName,
          verificationStatus =
            if (account.isVerified) BankAccountVerificationStatus.VERIFIED
            else BankAccountVerificationStatus.PENDING_VERIFICATION,
          isEnabled = account.isEnabled,
          verifiedAtEpochMs = account.verifiedAtEpochMs,
          verificationExpiresAtEpochMs = account.verificationExpiresAtEpochMs,
          verificationProvider = account.verificationProvider,
          verificationMessage = account.verificationMessage,
          nowMs = nowMillis(),
        )
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession()) {
          snap.upiDetails.firstOrNull { it.id == res.referenceId }?.let {
            marketplaceRepo?.upsertUpiDetail(it)
          }
        }
        pushEngineStateToUiLocked()
      }
    }
  }

  suspend fun submitDepositWithProof(
    amountInr: Double,
    paymentMethod: String,
    submittedUid: String,
    transactionId: String,
    screenshotRawUri: String,
  ): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      val uid = st.activeUserId.ifBlank { st.profile.userId }
      if (uid.isBlank()) return@withLock EngineResult.Error("Sign in to submit a deposit request.")
      val resolvedPath = resolveScreenshotPath("dep_$uid", screenshotRawUri)
        ?: return@withLock EngineResult.Error("Please select a valid payment screenshot.")
      val outcome =
        providerVerifier.verifyTransactionRecord(
          transactionId = transactionId,
          expectedAmountInr = amountInr,
          methodLabel = paymentMethod,
          existingApprovedOrPendingTxIds = engine.knownTransactionIds(),
        )
      val res =
        engine.submitDepositRequest(
          userId = uid,
          userName = st.profile.displayName,
          amountInr = amountInr,
          paymentMethod = paymentMethod,
          submittedUid = submittedUid,
          transactionId = transactionId,
          screenshotUri = resolvedPath,
          providerOutcome = outcome,
          nowMs = nowMillis(),
        )
      val snap = engine.snapshot()
      authService.saveMarketplaceState(snap)
      if (res is EngineResult.Success && hasFirebaseSession()) {
        val dep = snap.depositRequests.firstOrNull { it.id == res.referenceId }
        val ev = snap.paymentProviderEvents.firstOrNull { it.referenceId == res.referenceId }
        if (dep != null) marketplaceRepo?.upsertDeposit(dep, ev)
      }
      pushEngineStateToUiLocked()
      onPersistActiveUser()
      res
    }

  suspend fun adminApproveDeposit(depositId: String): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      if (!st.isReferralAdminAuthorized) {
        return@withLock EngineResult.Error("Unauthorized: Admin access required.")
      }
      val dep =
        engine.snapshot().depositRequests.firstOrNull { it.id == depositId }
          ?: return@withLock EngineResult.Error("Deposit request not found.")
      val outcome =
        providerVerifier.verifyTransactionRecord(
          transactionId = dep.transactionId,
          expectedAmountInr = dep.amountInr,
          methodLabel = dep.paymentMethod,
          existingApprovedOrPendingTxIds =
            engine.snapshot().depositRequests
              .filter { it.id != dep.id && it.status == DepositStatus.SUCCESS }
              .map { it.transactionId.trim().uppercase(Locale.US) }
              .toSet(),
        )
      val adminUid = st.activeUserId.ifBlank { "admin" }
      val adminEmail = st.adminEmail?.ifBlank { PRIMARY_ADMIN_EMAIL } ?: PRIMARY_ADMIN_EMAIL
      val res =
        engine.adminApproveDeposit(
          depositId = depositId,
          adminUid = adminUid,
          adminEmail = adminEmail,
          providerOutcome = outcome,
          nowMs = nowMillis(),
        )
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        syncAllAffectedSnapshots(snap, setOf(dep.userId))
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession()) {
          val updatedDep = snap.depositRequests.firstOrNull { it.id == depositId }
          val autoWdr = snap.managedWithdrawals.firstOrNull { it.sourceDepositId == depositId }
          val autoOrd = autoWdr?.publicOrderId?.let { oid -> snap.publicOrders.firstOrNull { it.id == oid } }
          val ledgers =
            snap.walletLedger.filter {
              it.id == "led_dep_$depositId" || (autoWdr != null && it.id == "led_res_${autoWdr.id}")
            }
          marketplaceRepo?.syncAdminMarketplaceArtifacts(
            deposits = listOfNotNull(updatedDep),
            withdrawals = listOfNotNull(autoWdr),
            orders = listOfNotNull(autoOrd),
            ledgerEntries = ledgers,
            approval = snap.adminApprovals.firstOrNull(),
            auditLog = snap.auditLogs.firstOrNull(),
            userBalanceUpdates =
              mapOf(
                dep.userId to Pair(
                  snap.userBalances[dep.userId] ?: 0.0,
                  snap.userReservedBalances[dep.userId] ?: 0.0,
                )
              ),
          )
        }
        pushEngineStateToUiLocked()
        onPersistActiveUser()
        onVerifiedDepositCredited(dep.userId, depositId, dep.amountInr)
      }
      res
    }

  suspend fun adminRejectDeposit(depositId: String, reason: String): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      if (!st.isReferralAdminAuthorized) {
        return@withLock EngineResult.Error("Unauthorized: Admin access required.")
      }
      val adminUid = st.activeUserId.ifBlank { "admin" }
      val adminEmail = st.adminEmail?.ifBlank { PRIMARY_ADMIN_EMAIL } ?: PRIMARY_ADMIN_EMAIL
      val res = engine.adminRejectDeposit(depositId, adminUid, adminEmail, reason, nowMillis())
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession()) {
          val updatedDep = snap.depositRequests.firstOrNull { it.id == depositId }
          marketplaceRepo?.syncAdminMarketplaceArtifacts(
            deposits = listOfNotNull(updatedDep),
            approval = snap.adminApprovals.firstOrNull(),
            auditLog = snap.auditLogs.firstOrNull(),
          )
        }
        pushEngineStateToUiLocked()
      }
      res
    }

  suspend fun submitManualWithdrawal(
    amountInr: Double,
    method: ManualWithdrawalMethod,
    accountHolderName: String,
    bankAccountNumber: String,
    ifscCode: String,
    bankName: String,
    upiId: String,
    qrPayload: String,
  ): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      val uid = st.activeUserId.ifBlank { st.profile.userId }
      if (uid.isBlank()) return@withLock EngineResult.Error("Sign in to request a withdrawal.")
      val res =
        engine.submitManualWithdrawal(
          userId = uid,
          userName = st.profile.displayName,
          amountInr = amountInr,
          method = method,
          accountHolderName = accountHolderName,
          bankAccountNumber = bankAccountNumber,
          ifscCode = ifscCode,
          bankName = bankName,
          upiId = upiId,
          qrPayload = qrPayload,
          nowMs = nowMillis(),
        )
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        syncAllAffectedSnapshots(snap, setOf(uid))
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession()) {
          val wdr = snap.managedWithdrawals.firstOrNull { it.id == res.referenceId }
          val ledger = snap.walletLedger.firstOrNull { it.id == "led_res_${res.referenceId}" }
          marketplaceRepo?.syncAdminMarketplaceArtifacts(
            withdrawals = listOfNotNull(wdr),
            ledgerEntries = listOfNotNull(ledger),
            userBalanceUpdates =
              mapOf(uid to Pair(snap.userBalances[uid] ?: 0.0, snap.userReservedBalances[uid] ?: 0.0)),
          )
        }
        pushEngineStateToUiLocked()
        onPersistActiveUser()
      }
      res
    }

  suspend fun adminApproveWithdrawal(withdrawalId: String): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      if (!st.isReferralAdminAuthorized) {
        return@withLock EngineResult.Error("Unauthorized: Admin access required.")
      }
      val adminUid = st.activeUserId.ifBlank { "admin" }
      val adminEmail = st.adminEmail?.ifBlank { PRIMARY_ADMIN_EMAIL } ?: PRIMARY_ADMIN_EMAIL
      val res = engine.adminApproveWithdrawal(withdrawalId, adminUid, adminEmail, nowMillis())
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession()) {
          val wdr = snap.managedWithdrawals.firstOrNull { it.id == withdrawalId }
          val ord = snap.publicOrders.firstOrNull { it.id == res.referenceId }
          marketplaceRepo?.syncAdminMarketplaceArtifacts(
            withdrawals = listOfNotNull(wdr),
            orders = listOfNotNull(ord),
            approval = snap.adminApprovals.firstOrNull(),
            auditLog = snap.auditLogs.firstOrNull(),
          )
        }
        pushEngineStateToUiLocked()
      }
      res
    }

  suspend fun adminRejectWithdrawal(withdrawalId: String, reason: String): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      if (!st.isReferralAdminAuthorized) {
        return@withLock EngineResult.Error("Unauthorized: Admin access required.")
      }
      val adminUid = st.activeUserId.ifBlank { "admin" }
      val adminEmail = st.adminEmail?.ifBlank { PRIMARY_ADMIN_EMAIL } ?: PRIMARY_ADMIN_EMAIL
      val res = engine.adminRejectWithdrawal(withdrawalId, adminUid, adminEmail, reason, nowMillis())
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        val wdr = snap.managedWithdrawals.firstOrNull { it.id == withdrawalId }
        if (wdr != null) syncAllAffectedSnapshots(snap, setOf(wdr.userId))
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession() && wdr != null) {
          val ord = snap.publicOrders.firstOrNull { it.withdrawalId == withdrawalId }
          val ledger = snap.walletLedger.firstOrNull { it.id == "led_rfd_$withdrawalId" }
          marketplaceRepo?.syncAdminMarketplaceArtifacts(
            withdrawals = listOf(wdr),
            orders = listOfNotNull(ord),
            ledgerEntries = listOfNotNull(ledger),
            approval = snap.adminApprovals.firstOrNull(),
            auditLog = snap.auditLogs.firstOrNull(),
            userBalanceUpdates =
              mapOf(
                wdr.userId to Pair(
                  snap.userBalances[wdr.userId] ?: 0.0,
                  snap.userReservedBalances[wdr.userId] ?: 0.0,
                )
              ),
          )
        }
        pushEngineStateToUiLocked()
        onPersistActiveUser()
      }
      res
    }

  suspend fun adminCompleteWithdrawal(withdrawalId: String, transactionId: String): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      if (!st.isReferralAdminAuthorized) {
        return@withLock EngineResult.Error("Unauthorized: Admin access required.")
      }
      val adminUid = st.activeUserId.ifBlank { "admin" }
      val adminEmail = st.adminEmail?.ifBlank { PRIMARY_ADMIN_EMAIL } ?: PRIMARY_ADMIN_EMAIL
      val res = engine.adminCompleteWithdrawal(withdrawalId, transactionId, adminUid, adminEmail, nowMillis())
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        val wdr = snap.managedWithdrawals.firstOrNull { it.id == withdrawalId }
        if (wdr != null) syncAllAffectedSnapshots(snap, setOf(wdr.userId))
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession() && wdr != null) {
          val ord = snap.publicOrders.firstOrNull { it.withdrawalId == withdrawalId }
          val ledger = snap.walletLedger.firstOrNull { it.id == "led_wdr_comp_$withdrawalId" }
          marketplaceRepo?.syncAdminMarketplaceArtifacts(
            withdrawals = listOf(wdr),
            orders = listOfNotNull(ord),
            ledgerEntries = listOfNotNull(ledger),
            approval = snap.adminApprovals.firstOrNull(),
            auditLog = snap.auditLogs.firstOrNull(),
            userBalanceUpdates =
              mapOf(
                wdr.userId to Pair(
                  snap.userBalances[wdr.userId] ?: 0.0,
                  snap.userReservedBalances[wdr.userId] ?: 0.0,
                )
              ),
          )
        }
        pushEngineStateToUiLocked()
        onPersistActiveUser()
      }
      res
    }

  suspend fun claimPublicOrder(orderId: String): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      val uid = st.activeUserId.ifBlank { st.profile.userId }
      if (uid.isBlank()) return@withLock EngineResult.Error("Sign in to claim an order.")
      val now = nowMillis()
      val res = engine.claimPublicOrder(orderId, uid, st.profile.displayName, now)
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession()) {
          val claimed = snap.publicOrders.firstOrNull { it.id == orderId }
          if (claimed != null) {
            marketplaceRepo?.claimPublicOrderAtomically(
              orderId = orderId,
              claimerUid = uid,
              claimerName = st.profile.displayName,
              claimExpiresAtEpochMs = claimed.claimExpiresAtEpochMs ?: (now + 900_000L),
              nowEpochMs = now,
            )
          }
        }
        pushEngineStateToUiLocked()
      }
      res
    }

  suspend fun submitPublicOrderPaymentProof(
    orderId: String,
    payerSubmittedUid: String,
    transactionId: String,
    screenshotRawUri: String,
  ): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      val uid = st.activeUserId.ifBlank { st.profile.userId }
      if (uid.isBlank()) return@withLock EngineResult.Error("Sign in to submit payment proof.")
      val resolvedPath = resolveScreenshotPath("ptx_$uid", screenshotRawUri)
        ?: return@withLock EngineResult.Error("Please select a valid payment screenshot.")
      val order = engine.snapshot().publicOrders.firstOrNull { it.id == orderId }
      val outcome =
        providerVerifier.verifyTransactionRecord(
          transactionId = transactionId,
          expectedAmountInr = order?.amountInr ?: 0.0,
          methodLabel = order?.method?.label ?: "UPI",
          existingApprovedOrPendingTxIds = engine.knownTransactionIds(),
        )
      val res =
        engine.submitPublicOrderPaymentProof(
          orderId = orderId,
          payerUserId = uid,
          payerUserName = st.profile.displayName,
          payerSubmittedUid = payerSubmittedUid,
          transactionId = transactionId,
          screenshotUri = resolvedPath,
          providerOutcome = outcome,
          nowMs = nowMillis(),
        )
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession()) {
          val ord = snap.publicOrders.firstOrNull { it.id == orderId }
          val wdr = ord?.let { o -> snap.managedWithdrawals.firstOrNull { it.id == o.withdrawalId } }
          val ptx = snap.orderPaymentTransactions.firstOrNull { it.id == res.referenceId }
          if (ord != null && ptx != null) {
            marketplaceRepo?.submitOrderPaymentProof(ord, wdr, ptx)
          }
        }
        pushEngineStateToUiLocked()
      }
      res
    }

  suspend fun adminVerifyPublicOrderPayment(
    paymentTxId: String,
    approve: Boolean,
    rejectionReason: String = "",
  ): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      if (!st.isReferralAdminAuthorized) {
        return@withLock EngineResult.Error("Unauthorized: Admin access required.")
      }
      val adminUid = st.activeUserId.ifBlank { "admin" }
      val adminEmail = st.adminEmail?.ifBlank { PRIMARY_ADMIN_EMAIL } ?: PRIMARY_ADMIN_EMAIL
      val ptxBefore = engine.snapshot().orderPaymentTransactions.firstOrNull { it.id == paymentTxId }
      val res =
        engine.adminVerifyPublicOrderPayment(
          paymentTxId = paymentTxId,
          approve = approve,
          adminUid = adminUid,
          adminEmail = adminEmail,
          rejectionReason = rejectionReason,
          nowMs = nowMillis(),
        )
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        val affected = ptxBefore?.let { setOf(it.receiverUserId, it.payerUserId) }.orEmpty()
        syncAllAffectedSnapshots(snap, affected)
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession() && ptxBefore != null) {
          val ptxAfter = snap.orderPaymentTransactions.firstOrNull { it.id == paymentTxId }
          val ord = snap.publicOrders.firstOrNull { it.id == ptxBefore.orderId }
          val wdr = snap.managedWithdrawals.firstOrNull { it.id == ptxBefore.withdrawalId }
          val debitLedger = snap.walletLedger.firstOrNull { it.id == "led_wdr_settle_$paymentTxId" }
          marketplaceRepo?.syncAdminMarketplaceArtifacts(
            withdrawals = listOfNotNull(wdr),
            orders = listOfNotNull(ord),
            paymentTxs = listOfNotNull(ptxAfter),
            ledgerEntries = listOfNotNull(debitLedger),
            approval = snap.adminApprovals.firstOrNull(),
            auditLog = snap.auditLogs.firstOrNull(),
            userBalanceUpdates =
              if (approve) {
                mapOf(
                  ptxBefore.receiverUserId to Pair(
                    snap.userBalances[ptxBefore.receiverUserId] ?: 0.0,
                    snap.userReservedBalances[ptxBefore.receiverUserId] ?: 0.0,
                  )
                )
              } else {
                emptyMap()
              },
          )
        }
        pushEngineStateToUiLocked()
        onPersistActiveUser()
      }
      res
    }

  suspend fun adminToggleUserFreeze(targetUserId: String, freeze: Boolean): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      if (!st.isReferralAdminAuthorized) {
        return@withLock EngineResult.Error("Unauthorized: Admin access required.")
      }
      val adminUid = st.activeUserId.ifBlank { "admin" }
      val adminEmail = st.adminEmail?.ifBlank { PRIMARY_ADMIN_EMAIL } ?: PRIMARY_ADMIN_EMAIL
      val res = engine.adminToggleUserFreeze(targetUserId, freeze, adminUid, adminEmail, nowMillis())
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        syncAllAffectedSnapshots(snap, setOf(targetUserId))
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession()) {
          marketplaceRepo?.syncAdminMarketplaceArtifacts(
            auditLog = snap.auditLogs.firstOrNull(),
            userFreezeUpdate = targetUserId to freeze,
          )
        }
        pushEngineStateToUiLocked()
      }
      res
    }

  suspend fun adminUpdateConfiguration(newConfig: AppConfiguration): EngineResult =
    opMutex.withLock {
      val st = uiState.value
      if (!st.isReferralAdminAuthorized) {
        return@withLock EngineResult.Error("Unauthorized: Admin access required.")
      }
      val adminUid = st.activeUserId.ifBlank { "admin" }
      val adminEmail = st.adminEmail?.ifBlank { PRIMARY_ADMIN_EMAIL } ?: PRIMARY_ADMIN_EMAIL
      val res = engine.adminUpdateConfiguration(newConfig, adminUid, adminEmail, nowMillis())
      if (res is EngineResult.Success) {
        val snap = engine.snapshot()
        authService.saveMarketplaceState(snap)
        if (hasFirebaseSession()) {
          marketplaceRepo?.saveAppConfig(snap.appConfiguration, snap.auditLogs.firstOrNull())
        }
        pushEngineStateToUiLocked()
      }
      res
    }

  fun pushEngineStateToUiLocked() {
    val eng = engine.snapshot()
    uiState.update { cur ->
      val uid = cur.activeUserId.ifBlank { cur.profile.userId }
      val activeAvail = eng.userBalances[uid] ?: cur.previewBalanceInr
      val activeReserved = eng.userReservedBalances[uid] ?: cur.reservedWithdrawalInr
      val activeFrozen = uid in eng.frozenUsers
      val extraMsgs = eng.notificationsByUser[uid].orEmpty()
      val mergedMsgs =
        (extraMsgs + cur.messages).distinctBy { it.id }.take(50)
      val allKnownUids =
        (eng.userNames.keys + eng.userBalances.keys + eng.depositRequests.map { it.userId } + eng.managedWithdrawals.map { it.userId })
          .filter { it.isNotBlank() }
          .distinct()
      val directory =
        allKnownUids.map { id ->
          PlatformUserDirectoryEntry(
            userId = id,
            displayName = eng.userNames[id] ?: "Member",
            mobileOrEmail = if (id == uid) (cur.adminEmail ?: cur.registeredMobile) else "",
            role = if (id == uid) cur.accountRole else AccountRole.USER,
            freezeStatus = if (id in eng.frozenUsers) AccountFreezeStatus.FROZEN else AccountFreezeStatus.ACTIVE,
            availableBalanceInr = eng.userBalances[id] ?: 0.0,
            reservedWithdrawalInr = eng.userReservedBalances[id] ?: 0.0,
            totalApprovedDepositInr =
              eng.depositRequests
                .filter { it.userId == id && it.status == DepositStatus.SUCCESS }
                .sumOf { it.amountInr },
            totalCompletedWithdrawalInr =
              eng.managedWithdrawals
                .filter { it.userId == id && it.status == ManagedWithdrawalStatus.SUCCESS }
                .sumOf { it.amountInr },
          )
        }
      val nextUsdt =
        if (kotlin.math.abs(activeAvail - cur.previewBalanceInr) < 0.005) {
          cur.previewBalanceUsdt
        } else if (kotlin.math.abs(cur.previewBalanceUsdt - convertInrToUsdt(cur.previewBalanceInr)) < 0.02) {
          convertInrToUsdt(activeAvail)
        } else {
          val deltaUsdt = convertInrToUsdt(activeAvail) - convertInrToUsdt(cur.previewBalanceInr)
          kotlin.math.round((cur.previewBalanceUsdt + deltaUsdt).coerceAtLeast(0.0) * 100.0) / 100.0
        }
      val intermediate =
        cur.copy(
          previewBalanceInr = activeAvail,
          previewBalanceUsdt = nextUsdt,
          reservedWithdrawalInr = activeReserved,
          accountFrozen = activeFrozen,
          bankAccounts = eng.bankAccounts,
          upiDetails = eng.upiDetails,
          depositRequests = eng.depositRequests,
          managedWithdrawals = eng.managedWithdrawals,
          publicOrders = eng.publicOrders,
          orderPaymentTransactions = eng.orderPaymentTransactions,
          walletLedger = eng.walletLedger,
          appConfiguration = eng.appConfiguration,
          adminApprovals = eng.adminApprovals,
          auditLogs = eng.auditLogs,
          paymentProviderEvents = eng.paymentProviderEvents,
          userDirectory = if (cur.userDirectory.isNotEmpty() && hasFirebaseSession()) cur.userDirectory else directory,
          messages = mergedMsgs,
        )
      val (resolvedWallet, resolvedAccount, resolvedUpi) =
        resolveVerifiedUserPayoutDetails(intermediate, nowMillis())
      intermediate.copy(
        profile =
          intermediate.profile.copy(
            payoutWallet = resolvedWallet,
            payoutAccount = resolvedAccount,
            payoutUpi = resolvedUpi,
          ),
      )
    }
  }

  private suspend fun syncAllAffectedSnapshots(eng: SharedMarketplaceState, userIds: Set<String>) {
    for (uid in userIds) {
      if (uid.isBlank()) continue
      val snap = authService.restoreAccountByUserId(uid) ?: continue
      val newAvail = eng.userBalances[uid] ?: snap.previewBalanceInr
      val newRes = eng.userReservedBalances[uid] ?: snap.reservedWithdrawalInr
      val isFrozen = uid in eng.frozenUsers
      authService.saveAccountSnapshot(
        snap.copy(
          previewBalanceInr = newAvail,
          previewBalanceUsdt = convertInrToUsdt(newAvail),
          reservedWithdrawalInr = newRes,
          accountFrozen = isFrozen,
        )
      )
    }
  }

  private suspend fun resolveScreenshotPath(prefix: String, rawUri: String): String? {
    val clean = rawUri.trim()
    if (clean.isEmpty()) return null
    val storage = proofImageStorage ?: return clean
    if (!clean.startsWith("content://") && !clean.startsWith("file://")) {
      return clean
    }
    return when (val saved = storage.saveProofFromUri(prefix, Uri.parse(clean), nowMillis())) {
      is ProofImageStorage.SaveProofResult.Success -> saved.filePath
      is ProofImageStorage.SaveProofResult.Error -> null
    }
  }
}
