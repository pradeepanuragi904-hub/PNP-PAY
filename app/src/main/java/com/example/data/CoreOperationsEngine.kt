package com.example.data

import com.example.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.round

/**
 * Pure, deterministic, thread-safe domain engine governing Deposits, Withdrawals,
 * Automatic Withdrawals, Shared Public Orders, Order Payment Verification, Link Bank Account,
 * Wallet Ledger, Admin Approvals, Audit Logs, and App Configuration.
 *
 * All monetary transitions are idempotent and check duplicate Transaction IDs/UTRs,
 * user freeze status, ownership boundaries, and exact balance reservations.
 */
data class SharedMarketplaceState(
  val bankAccounts: List<UserBankAccount> = emptyList(),
  val upiDetails: List<UserUpiDetail> = emptyList(),
  val depositRequests: List<DepositRequest> = emptyList(),
  val managedWithdrawals: List<ManagedWithdrawalRequest> = emptyList(),
  val publicOrders: List<PublicOrder> = emptyList(),
  val orderPaymentTransactions: List<OrderPaymentTransaction> = emptyList(),
  val walletLedger: List<WalletLedgerEntry> = emptyList(),
  val adminApprovals: List<AdminApprovalRecord> = emptyList(),
  val auditLogs: List<AuditLogEntry> = emptyList(),
  val paymentProviderEvents: List<PaymentProviderEvent> = emptyList(),
  val appConfiguration: AppConfiguration = AppConfiguration(),
  val userBalances: Map<String, Double> = emptyMap(),
  val userReservedBalances: Map<String, Double> = emptyMap(),
  val frozenUsers: Set<String> = emptySet(),
  val userNames: Map<String, String> = emptyMap(),
  val notificationsByUser: Map<String, List<DemoMessage>> = emptyMap(),
)

sealed interface EngineResult {
  data class Success(val message: String, val referenceId: String = "") : EngineResult
  data class Error(val reason: String) : EngineResult
}

class CoreOperationsEngine {
  private val lock = Any()
  private val seq = AtomicInteger(100)
  private var state = SharedMarketplaceState()

  fun snapshot(): SharedMarketplaceState = synchronized(lock) { state }

  fun replaceAll(newState: SharedMarketplaceState) {
    synchronized(lock) { state = newState }
  }

  fun syncUserSnapshot(
    userId: String,
    displayName: String,
    availableBalanceInr: Double,
    reservedInr: Double,
    isFrozen: Boolean = false,
    overwriteExisting: Boolean = false,
  ) {
    if (userId.isBlank()) return
    synchronized(lock) {
      state =
        state.copy(
          userNames = state.userNames + (userId to displayName.ifBlank { "PNP Member" }),
          userBalances =
            if (!overwriteExisting && userId in state.userBalances) state.userBalances
            else state.userBalances + (userId to round2(availableBalanceInr.coerceAtLeast(0.0))),
          userReservedBalances =
            if (!overwriteExisting && userId in state.userReservedBalances) state.userReservedBalances
            else state.userReservedBalances + (userId to round2(reservedInr.coerceAtLeast(0.0))),
          frozenUsers = if (isFrozen) state.frozenUsers + userId else state.frozenUsers,
        )
    }
  }

  fun knownTransactionIds(): Set<String> =
    synchronized(lock) {
      buildSet {
        state.depositRequests
          .filter { it.status != DepositStatus.REJECTED && it.status != DepositStatus.FAILED }
          .forEach { add(it.transactionId.trim().uppercase(Locale.US)) }
        state.orderPaymentTransactions
          .filter { it.status != PaymentTransactionStatus.REJECTED }
          .forEach { add(it.transactionId.trim().uppercase(Locale.US)) }
      }
    }

  fun saveBankAccount(
    userId: String,
    accountHolderName: String,
    accountNumber: String,
    confirmAccountNumber: String,
    ifscCode: String,
    bankName: String,
    securityVerified: Boolean,
    allowModifyByAdmin: Boolean = false,
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      if (userId in state.frozenUsers) {
        return EngineResult.Error("Account is frozen. Contact administrator.")
      }
      val hasExisting = state.bankAccounts.any { it.userId == userId }
      if (hasExisting && !allowModifyByAdmin) {
        return EngineResult.Error(
          "Linked bank account details are locked. Only an authorized administrator can update bank details."
        )
      }
      if (hasExisting && !securityVerified) {
        return EngineResult.Error("Security verification is required before modifying saved bank details.")
      }
      val cleanHolder = accountHolderName.trim()
      val cleanAcct = accountNumber.trim()
      val cleanConfirm = confirmAccountNumber.trim()
      val cleanIfsc = ifscCode.trim().uppercase(Locale.US)
      val cleanBank = bankName.trim()

      if (cleanHolder.length < 2) {
        return EngineResult.Error("Enter a valid Account Holder Name.")
      }
      if (!isValidBankAccountNumber(cleanAcct)) {
        return EngineResult.Error("Bank Account Number must be 9–18 digits.")
      }
      if (cleanAcct != cleanConfirm) {
        return EngineResult.Error("Bank Account Number and Confirm Bank Account Number do not match.")
      }
      if (!isValidIfscCode(cleanIfsc)) {
        return EngineResult.Error("Enter a valid 11-character IFSC Code (e.g., SBIN0001234).")
      }
      if (cleanBank.length < 2) {
        return EngineResult.Error("Enter a valid Bank Name.")
      }

      val existing = state.bankAccounts.firstOrNull { it.userId == userId && it.isPrimary }
      val record =
        UserBankAccount(
          id = existing?.id ?: "bank_${userId}_${seq.getAndIncrement()}",
          userId = userId,
          accountHolderName = cleanHolder,
          accountNumber = cleanAcct,
          ifscCode = cleanIfsc,
          bankName = cleanBank,
          verificationStatus = BankAccountVerificationStatus.VERIFIED,
          isPrimary = true,
          createdAt = existing?.createdAt ?: formatTs(nowMs),
          createdAtEpochMs = existing?.createdAtEpochMs ?: nowMs,
          updatedAtEpochMs = nowMs,
        )
      val updatedList = listOf(record) + state.bankAccounts.filterNot { it.userId == userId && it.isPrimary }
      state =
        state.copy(
          bankAccounts = updatedList,
          auditLogs =
            listOf(
              AuditLogEntry(
                id = "aud_${nowMs}_${seq.getAndIncrement()}",
                actorUid = userId,
                actorEmail = "",
                action = if (hasExisting) "BANK_ACCOUNT_UPDATED" else "BANK_ACCOUNT_LINKED",
                entityType = "userBankAccounts",
                entityId = record.id,
                summary = "Linked ${record.bankName} (${record.maskedAccountNumber}, IFSC ${record.ifscCode})",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.auditLogs,
        )
      EngineResult.Success("Bank account ${record.maskedAccountNumber} linked and verified.", record.id)
    }

  fun saveUpiDetail(
    userId: String,
    upiId: String,
    providerName: String = "UPI",
    verificationStatus: BankAccountVerificationStatus = BankAccountVerificationStatus.PENDING_VERIFICATION,
    isEnabled: Boolean = true,
    verifiedAtEpochMs: Long? = null,
    verificationExpiresAtEpochMs: Long? = null,
    verificationProvider: String = "",
    verificationMessage: String = "",
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      val cleanUpi = upiId.trim()
      if (!isValidUpiId(cleanUpi)) {
        return EngineResult.Error("Enter a valid UPI ID (e.g., name@upi).")
      }
      val existing = state.upiDetails.firstOrNull { it.userId == userId && it.upiId.equals(cleanUpi, true) }
      if (existing != null) {
        val updated =
          existing.copy(
            providerName = providerName.trim().ifBlank { existing.providerName },
            verificationStatus = verificationStatus,
            isEnabled = isEnabled,
            verifiedAtEpochMs = verifiedAtEpochMs ?: existing.verifiedAtEpochMs,
            verificationExpiresAtEpochMs =
              verificationExpiresAtEpochMs ?: existing.verificationExpiresAtEpochMs,
            verificationProvider = verificationProvider.ifBlank { existing.verificationProvider },
            verificationMessage = verificationMessage.ifBlank { existing.verificationMessage },
          )
        state =
          state.copy(
            upiDetails = state.upiDetails.map { if (it.id == existing.id) updated else it }
          )
        return EngineResult.Success("UPI detail updated.", existing.id)
      }
      val rec =
        UserUpiDetail(
          id = "upi_${userId}_${seq.getAndIncrement()}",
          userId = userId,
          upiId = cleanUpi,
          providerName = providerName.trim().ifBlank { "UPI" },
          verificationStatus = verificationStatus,
          isPrimary = state.upiDetails.none { it.userId == userId },
          isEnabled = isEnabled,
          verifiedAtEpochMs = verifiedAtEpochMs,
          verificationExpiresAtEpochMs = verificationExpiresAtEpochMs,
          verificationProvider = verificationProvider,
          verificationMessage = verificationMessage,
          createdAt = formatTs(nowMs),
          createdAtEpochMs = nowMs,
        )
      state = state.copy(upiDetails = listOf(rec) + state.upiDetails)
      EngineResult.Success("UPI ID ${rec.maskedUpiId} saved.", rec.id)
    }

  fun submitDepositRequest(
    userId: String,
    userName: String,
    amountInr: Double,
    paymentMethod: String,
    submittedUid: String,
    transactionId: String,
    screenshotUri: String,
    providerOutcome: ProviderVerificationOutcome,
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      if (userId in state.frozenUsers) {
        return EngineResult.Error("Your account is currently frozen.")
      }
      if (!amountInr.isFinite() || amountInr < 100.0 || amountInr > 100000.0) {
        return EngineResult.Error("Deposit amount must be between ₹100 and ₹1,00,000.")
      }
      if (submittedUid.trim().isEmpty()) {
        return EngineResult.Error("User UID is required.")
      }
      val cleanTx = transactionId.trim()
      if (!isValidTransactionId(cleanTx)) {
        return EngineResult.Error("Enter a valid Transaction ID / UTR (8–64 alphanumeric chars).")
      }
      if (screenshotUri.trim().isEmpty()) {
        return EngineResult.Error("Payment screenshot is required as supporting evidence.")
      }
      if (providerOutcome.isDuplicate || isDuplicateTransactionIdLocked(cleanTx)) {
        val dupEvent =
          PaymentProviderEvent(
            id = "ppe_${nowMs}_${seq.getAndIncrement()}",
            eventType = "DEPOSIT_DUPLICATE_BLOCKED",
            referenceId = cleanTx,
            transactionId = cleanTx,
            status = ProviderVerificationStatus.DUPLICATE_TRANSACTION,
            details = "Blocked duplicate UTR $cleanTx submitted by $userId",
            createdAt = formatTs(nowMs),
            createdAtEpochMs = nowMs,
          )
        state = state.copy(paymentProviderEvents = listOf(dupEvent) + state.paymentProviderEvents)
        return EngineResult.Error("Duplicate Transaction ID / UTR ($cleanTx) cannot be submitted twice.")
      }

      val depositId = "dep_${nowMs}_${seq.getAndIncrement()}"
      val depositCode = "DEP-${nowMs.toString().takeLast(6)}-${seq.getAndIncrement()}"
      val roundedAmount = round2(amountInr)
      val req =
        DepositRequest(
          id = depositId,
          depositCode = depositCode,
          userId = userId,
          userName = userName.ifBlank { "PNP Member" },
          amountInr = roundedAmount,
          paymentMethod = paymentMethod.ifBlank { "UPI" },
          submittedUid = submittedUid.trim(),
          transactionId = cleanTx,
          screenshotUri = screenshotUri.trim(),
          status = DepositStatus.PENDING,
          providerVerificationStatus = providerOutcome.status,
          providerVerificationNote = providerOutcome.message,
          createdAt = formatTs(nowMs),
          createdAtEpochMs = nowMs,
        )
      val ev =
        PaymentProviderEvent(
          id = "ppe_${nowMs}_${seq.getAndIncrement()}",
          eventType = "DEPOSIT_SUBMITTED",
          referenceId = depositId,
          transactionId = cleanTx,
          status = providerOutcome.status,
          details = providerOutcome.message,
          createdAt = formatTs(nowMs),
          createdAtEpochMs = nowMs,
        )
      val msg =
        DemoMessage(
          id = "msg_dep_${nowMs}_${seq.getAndIncrement()}",
          title = "Deposit $depositCode Pending Approval",
          preview = "₹${formatAmt(roundedAmount)} ($cleanTx) awaiting admin bank verification.",
          body =
            "Your deposit request $depositCode for ₹${formatAmt(roundedAmount)} via $paymentMethod (UTR: $cleanTx) is pending admin verification. Balance will credit only after approval.",
          timestamp = formatTs(nowMs),
          category = "Deposit",
          isUnread = true,
        )
      state =
        state.copy(
          depositRequests = listOf(req) + state.depositRequests,
          paymentProviderEvents = listOf(ev) + state.paymentProviderEvents,
          userNames = state.userNames + (userId to userName.ifBlank { "PNP Member" }),
          notificationsByUser = appendNotificationLocked(userId, msg),
        )
      EngineResult.Success(
        "Deposit $depositCode submitted for Admin Verification. Balance will credit only after approval.",
        depositId,
      )
    }

  fun adminApproveDeposit(
    depositId: String,
    adminUid: String,
    adminEmail: String,
    providerOutcome: ProviderVerificationOutcome,
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      val idx = state.depositRequests.indexOfFirst { it.id == depositId }
      if (idx < 0) return EngineResult.Error("Deposit request not found.")
      val dep = state.depositRequests[idx]
      if (dep.status == DepositStatus.SUCCESS) {
        return EngineResult.Error("Deposit ${dep.depositCode} is already approved (idempotent block).")
      }
      if (dep.status == DepositStatus.REJECTED || dep.status == DepositStatus.FAILED) {
        return EngineResult.Error("Rejected or failed deposit cannot be approved.")
      }
      if (providerOutcome.isDuplicate ||
        state.depositRequests.any {
          it.id != dep.id &&
            it.status == DepositStatus.SUCCESS &&
            it.transactionId.equals(dep.transactionId, ignoreCase = true)
        }
      ) {
        return EngineResult.Error("Duplicate Transaction ID (${dep.transactionId}) detected. Approval blocked.")
      }

      val userId = dep.userId
      val currentBal = state.userBalances[userId] ?: 0.0
      val newBal = round2(currentBal + dep.amountInr)
      val ledgerId = "led_dep_${dep.id}"
      val updatedLedger =
        if (state.walletLedger.any { it.id == ledgerId }) {
          state.walletLedger
        } else {
          listOf(
            WalletLedgerEntry(
              id = ledgerId,
              userId = userId,
              referenceId = dep.depositCode,
              entryType = LedgerEntryType.DEPOSIT_CREDIT,
              direction = LedgerDirection.CREDIT,
              amountInr = dep.amountInr,
              balanceAfterInr = newBal,
              note = "Verified deposit ${dep.depositCode} (UTR ${dep.transactionId})",
              createdAt = formatTs(nowMs),
              createdAtEpochMs = nowMs,
            )
          ) + state.walletLedger
        }

      var updatedBalances = state.userBalances + (userId to newBal)
      var updatedReserved = state.userReservedBalances
      var updatedWithdrawals = state.managedWithdrawals
      var updatedPublicOrders = state.publicOrders
      var finalLedger = updatedLedger
      var autoTriggered = false
      var autoOrderId: String? = null
      var updatedNotifications =
        appendNotificationLocked(
          userId,
          DemoMessage(
            id = "msg_dep_ok_${nowMs}_${seq.getAndIncrement()}",
            title = "Deposit ${dep.depositCode} Approved",
            preview = "₹${formatAmt(dep.amountInr)} credited to your wallet.",
            body = "Admin verified UTR ${dep.transactionId}. ₹${formatAmt(dep.amountInr)} is now available in your wallet.",
            timestamp = formatTs(nowMs),
            category = "Deposit",
            isUnread = true,
          ),
        )

      // Automatic Withdrawal Order Creation Rule:
      // Only after deposit is verified & approved by admin, never duplicate per deposit,
      // uses Admin AppConfiguration rule, and uses user's verified Bank Account or UPI.
      val config = state.appConfiguration
      val alreadyHasAuto = state.managedWithdrawals.any { it.sourceDepositId == dep.id }
      if (config.autoWithdrawalEnabled && !alreadyHasAuto && userId !in state.frozenUsers) {
        val eligibleAutoAmount =
          computeAutoWithdrawalEligibleAmount(
            approvedDepositAmountInr = dep.amountInr,
            availableBalanceInr = newBal,
            config = config,
          )
        val savedBank =
          state.bankAccounts.firstOrNull {
            it.userId == userId && it.verificationStatus == BankAccountVerificationStatus.VERIFIED
          }
        val savedUpi =
          state.upiDetails.firstOrNull {
            it.userId == userId && it.verificationStatus == BankAccountVerificationStatus.VERIFIED
          }
        if (eligibleAutoAmount > 0.0 && (savedBank != null || savedUpi != null)) {
          val wdrId = OrderIdGenerator.generateUniqueOrderCode(state.managedWithdrawals.map { it.id }.toSet())
          val ordId = OrderIdGenerator.generateUniqueOrderCode(state.publicOrders.map { it.orderId }.toSet())
          val method =
            if (savedBank != null) ManualWithdrawalMethod.BANK_ACCOUNT else ManualWithdrawalMethod.UPI_ID
          val rewardInr = calculateCashbackReward(eligibleAutoAmount)
          val initialWalletName =
            if (savedBank != null) savedBank.bankName else savedUpi?.providerName.orEmpty().ifBlank { "UPI" }
          val initialHistory =
            listOf(
              OrderStatusHistoryEntry(
                status = "Approved",
                changedAtEpochMs = nowMs,
                changedAtLabel = formatTs(nowMs),
                note = "Auto-Withdrawal approved & published to Public Order List ($ordId)",
                changedBy = adminEmail,
              )
            )
          val newWdr =
            ManagedWithdrawalRequest(
              id = wdrId,
              requestId = wdrId,
              userId = userId,
              userName = dep.userName,
              isAutomatic = true,
              sourceDepositId = dep.id,
              method = method,
              amountInr = eligibleAutoAmount,
              accountHolderName = savedBank?.accountHolderName.orEmpty(),
              bankAccountNumber = savedBank?.accountNumber.orEmpty(),
              ifscCode = savedBank?.ifscCode.orEmpty(),
              bankName = savedBank?.bankName.orEmpty(),
              upiId = savedUpi?.upiId.orEmpty(),
              status = ManagedWithdrawalStatus.PUBLISHED,
              publicOrderId = ordId,
              reviewedByAdminEmail = adminEmail,
              payoutWallet = initialWalletName,
              statusHistory = initialHistory,
              createdAt = formatTs(nowMs),
              createdAtEpochMs = nowMs,
              updatedAtEpochMs = nowMs,
            )
          val newPublicOrder =
            PublicOrder(
              id = ordId,
              orderId = ordId,
              withdrawalId = wdrId,
              ownerUserId = userId,
              ownerUserName = dep.userName,
              amountInr = eligibleAutoAmount,
              rewardInr = rewardInr,
              cashbackPercent = config.cashbackInterestRatePercent,
              isAutomatic = true,
              method = method,
              accountHolderName = savedBank?.accountHolderName.orEmpty(),
              bankAccountNumber = savedBank?.accountNumber.orEmpty(),
              ifscCode = savedBank?.ifscCode.orEmpty(),
              bankName = savedBank?.bankName.orEmpty(),
              upiId = savedUpi?.upiId.orEmpty(),
              status = PublicOrderStatus.AVAILABLE,
              createdAt = formatTs(nowMs),
              createdAtEpochMs = nowMs,
              updatedAtEpochMs = nowMs,
            )

          val afterAutoAvail = round2((newBal - eligibleAutoAmount).coerceAtLeast(0.0))
          val afterAutoRes = round2((updatedReserved[userId] ?: 0.0) + eligibleAutoAmount)
          updatedBalances = updatedBalances + (userId to afterAutoAvail)
          updatedReserved = updatedReserved + (userId to afterAutoRes)
          updatedWithdrawals = listOf(newWdr) + updatedWithdrawals
          updatedPublicOrders = listOf(newPublicOrder) + updatedPublicOrders
          finalLedger =
            listOf(
              WalletLedgerEntry(
                id = "led_res_$wdrId",
                userId = userId,
                referenceId = ordId,
                entryType = LedgerEntryType.WITHDRAWAL_RESERVE,
                direction = LedgerDirection.DEBIT,
                amountInr = eligibleAutoAmount,
                balanceAfterInr = afterAutoAvail,
                note = "Auto-Withdrawal order $ordId published from ${dep.depositCode}",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + finalLedger
          autoTriggered = true
          autoOrderId = ordId
          updatedNotifications =
            updatedNotifications +
            (userId to
              (listOf(
                DemoMessage(
                  id = "msg_auto_wdr_${nowMs}_${seq.getAndIncrement()}",
                  title = "Auto Withdrawal Order $ordId Published",
                  preview = "₹${formatAmt(eligibleAutoAmount)} published to Public Order List.",
                  body = "Automatic Withdrawal generated Order $ordId for ₹${formatAmt(eligibleAutoAmount)} to your verified payout account.",
                  timestamp = formatTs(nowMs),
                  category = "Withdrawal",
                  isUnread = true,
                )
              ) + (updatedNotifications[userId].orEmpty())))
        }
      }

      val approvedDep =
        dep.copy(
          status = DepositStatus.SUCCESS,
          providerVerificationStatus =
            if (providerOutcome.verifiedByExternalProvider) ProviderVerificationStatus.VERIFIED_BY_PROVIDER
            else ProviderVerificationStatus.VERIFIED_BY_PROVIDER,
          providerVerificationNote = "Approved by $adminEmail (${providerOutcome.message})",
          autoWithdrawalTriggered = autoTriggered,
          autoWithdrawalOrderId = autoOrderId,
          reviewedByAdminEmail = adminEmail,
          approvedAtEpochMs = nowMs,
        )
      val newDeps = state.depositRequests.toMutableList().also { it[idx] = approvedDep }
      state =
        state.copy(
          depositRequests = newDeps,
          userBalances = updatedBalances,
          userReservedBalances = updatedReserved,
          managedWithdrawals = updatedWithdrawals,
          publicOrders = updatedPublicOrders,
          walletLedger = finalLedger,
          notificationsByUser = updatedNotifications,
          adminApprovals =
            listOf(
              AdminApprovalRecord(
                id = "appr_${nowMs}_${seq.getAndIncrement()}",
                targetType = "DEPOSIT",
                targetId = dep.id,
                userId = userId,
                decision = "APPROVED",
                amountInr = dep.amountInr,
                adminEmail = adminEmail,
                note = if (autoOrderId != null) "Auto-withdrawal $autoOrderId created" else "Credited to wallet",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.adminApprovals,
          auditLogs =
            listOf(
              AuditLogEntry(
                id = "aud_${nowMs}_${seq.getAndIncrement()}",
                actorUid = adminUid,
                actorEmail = adminEmail,
                action = "DEPOSIT_APPROVED",
                entityType = "deposits",
                entityId = dep.id,
                summary = "Approved ₹${formatAmt(dep.amountInr)} (${dep.depositCode}) for $userId; autoOrder=$autoOrderId",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.auditLogs,
        )
      val suffix = if (autoOrderId != null) " Auto-Withdrawal Order $autoOrderId published." else ""
      EngineResult.Success("Deposit ${dep.depositCode} approved.$suffix", dep.id)
    }

  fun adminRejectDeposit(
    depositId: String,
    adminUid: String,
    adminEmail: String,
    reason: String,
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      val idx = state.depositRequests.indexOfFirst { it.id == depositId }
      if (idx < 0) return EngineResult.Error("Deposit request not found.")
      val dep = state.depositRequests[idx]
      if (dep.status == DepositStatus.SUCCESS) {
        return EngineResult.Error("Approved deposit cannot be rejected.")
      }
      if (dep.status == DepositStatus.REJECTED) {
        return EngineResult.Error("Deposit is already rejected.")
      }
      val cleanReason = reason.trim().ifBlank { "Payment not matched in bank/provider records." }
      val rejected =
        dep.copy(
          status = DepositStatus.REJECTED,
          providerVerificationStatus = ProviderVerificationStatus.REJECTED,
          rejectionReason = cleanReason,
          reviewedByAdminEmail = adminEmail,
        )
      val newDeps = state.depositRequests.toMutableList().also { it[idx] = rejected }
      state =
        state.copy(
          depositRequests = newDeps,
          notificationsByUser =
            appendNotificationLocked(
              dep.userId,
              DemoMessage(
                id = "msg_dep_rej_${nowMs}_${seq.getAndIncrement()}",
                title = "Deposit ${dep.depositCode} Rejected",
                preview = cleanReason,
                body = "Deposit ${dep.depositCode} (₹${formatAmt(dep.amountInr)}) was rejected: $cleanReason",
                timestamp = formatTs(nowMs),
                category = "Deposit",
                isUnread = true,
              ),
            ),
          adminApprovals =
            listOf(
              AdminApprovalRecord(
                id = "appr_${nowMs}_${seq.getAndIncrement()}",
                targetType = "DEPOSIT",
                targetId = dep.id,
                userId = dep.userId,
                decision = "REJECTED",
                amountInr = dep.amountInr,
                adminEmail = adminEmail,
                note = cleanReason,
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.adminApprovals,
          auditLogs =
            listOf(
              AuditLogEntry(
                id = "aud_${nowMs}_${seq.getAndIncrement()}",
                actorUid = adminUid,
                actorEmail = adminEmail,
                action = "DEPOSIT_REJECTED",
                entityType = "deposits",
                entityId = dep.id,
                summary = "Rejected ${dep.depositCode}: $cleanReason",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.auditLogs,
        )
      EngineResult.Success("Deposit ${dep.depositCode} rejected. No wallet credit issued.", dep.id)
    }

  fun submitManualWithdrawal(
    userId: String,
    userName: String,
    amountInr: Double,
    method: ManualWithdrawalMethod,
    accountHolderName: String = "",
    bankAccountNumber: String = "",
    ifscCode: String = "",
    bankName: String = "",
    upiId: String = "",
    qrPayload: String = "",
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      if (userId in state.frozenUsers) {
        return EngineResult.Error("Account is frozen. Withdrawals are disabled.")
      }
      val config = state.appConfiguration
      if (!config.allowManualWithdrawal) {
        return EngineResult.Error("Manual withdrawals are currently paused by admin.")
      }
      if (!amountInr.isFinite() || amountInr < config.minWithdrawalInr) {
        return EngineResult.Error("Minimum withdrawal amount is ₹${formatAmt(config.minWithdrawalInr)}.")
      }
      if (amountInr > config.maxWithdrawalInr) {
        return EngineResult.Error("Maximum withdrawal amount is ₹${formatAmt(config.maxWithdrawalInr)}.")
      }
      val roundedAmount = round2(amountInr)
      val avail = state.userBalances[userId] ?: 0.0
      if (avail + 1e-6 < roundedAmount) {
        return EngineResult.Error("Insufficient available wallet balance (₹${formatAmt(avail)}).")
      }

      when (method) {
        ManualWithdrawalMethod.BANK_ACCOUNT -> {
          if (accountHolderName.isBlank() ||
            !isValidBankAccountNumber(bankAccountNumber) ||
            !isValidIfscCode(ifscCode) ||
            bankName.isBlank()
          ) {
            return EngineResult.Error("Valid bank account holder, 9–18 digit account number, IFSC, and bank name required.")
          }
        }
        ManualWithdrawalMethod.UPI_ID -> {
          if (!isValidUpiId(upiId)) {
            return EngineResult.Error("Enter a valid UPI ID.")
          }
          val matched =
            state.upiDetails.firstOrNull {
              it.userId == userId && it.upiId.equals(upiId.trim(), ignoreCase = true)
            }
          if (matched == null) {
            return EngineResult.Error("Verify and save your UPI ID (${upiId.trim()}) before withdrawing.")
          }
          if (!matched.isEnabled) {
            return EngineResult.Error("UPI ID (${matched.upiId}) is disabled. Enable it before withdrawing.")
          }
          if (matched.isExpired(nowMs)) {
            return EngineResult.Error("UPI ID (${matched.upiId}) verification has expired. Re-verify it before withdrawing.")
          }
          if (matched.verificationStatus != BankAccountVerificationStatus.VERIFIED) {
            return EngineResult.Error("UPI ID (${matched.upiId}) must be verified before withdrawing.")
          }
        }
        ManualWithdrawalMethod.UPI_QR -> {
          if (!isValidUpiId(upiId) && qrPayload.trim().length < 6) {
            return EngineResult.Error("Valid UPI ID or QR payload required for UPI QR withdrawal.")
          }
          if (upiId.isNotBlank()) {
            val matched =
              state.upiDetails.firstOrNull {
                it.userId == userId && it.upiId.equals(upiId.trim(), ignoreCase = true)
              }
            if (matched == null || !matched.isEnabled || matched.isExpired(nowMs) ||
              matched.verificationStatus != BankAccountVerificationStatus.VERIFIED
            ) {
              return EngineResult.Error("UPI ID (${upiId.trim()}) must be enabled and verified before withdrawing.")
            }
          }
        }
      }

      val existingIds = state.managedWithdrawals.flatMap { listOf(it.id, it.requestId) }.toSet()
      val wdrId = OrderIdGenerator.generateUniqueOrderCode(existingIds)
      val newAvail = round2((avail - roundedAmount).coerceAtLeast(0.0))
      val newRes = round2((state.userReservedBalances[userId] ?: 0.0) + roundedAmount)
      val resolvedWalletName =
        when (method) {
          ManualWithdrawalMethod.BANK_ACCOUNT -> bankName.trim().ifBlank { "Bank Transfer" }
          ManualWithdrawalMethod.UPI_ID,
          ManualWithdrawalMethod.UPI_QR ->
            state.upiDetails.firstOrNull {
              it.userId == userId && it.upiId.equals(upiId.trim(), ignoreCase = true)
            }?.providerName.orEmpty().ifBlank { "UPI" }
        }
      val req =
        ManagedWithdrawalRequest(
          id = wdrId,
          requestId = wdrId,
          userId = userId,
          userName = userName.ifBlank { "PNP Member" },
          isAutomatic = false,
          method = method,
          amountInr = roundedAmount,
          accountHolderName = accountHolderName.trim(),
          bankAccountNumber = bankAccountNumber.trim(),
          ifscCode = ifscCode.trim().uppercase(Locale.US),
          bankName = bankName.trim(),
          upiId = upiId.trim(),
          qrPayload = qrPayload.trim().ifBlank { if (upiId.isNotBlank()) "upi://pay?pa=${upiId.trim()}" else "" },
          status = ManagedWithdrawalStatus.PENDING,
          payoutWallet = resolvedWalletName,
          statusHistory =
            listOf(
              OrderStatusHistoryEntry(
                status = "Pending",
                changedAtEpochMs = nowMs,
                changedAtLabel = formatTs(nowMs),
                note = "Manual withdrawal (${method.label}) submitted for Admin approval",
                changedBy = userId,
              )
            ),
          createdAt = formatTs(nowMs),
          createdAtEpochMs = nowMs,
          updatedAtEpochMs = nowMs,
        )
      val reserveLedger =
        WalletLedgerEntry(
          id = "led_res_$wdrId",
          userId = userId,
          referenceId = wdrId,
          entryType = LedgerEntryType.WITHDRAWAL_RESERVE,
          direction = LedgerDirection.DEBIT,
          amountInr = roundedAmount,
          balanceAfterInr = newAvail,
          note = "Reserved ₹${formatAmt(roundedAmount)} for Manual Withdrawal ($wdrId)",
          createdAt = formatTs(nowMs),
          createdAtEpochMs = nowMs,
        )
      state =
        state.copy(
          userBalances = state.userBalances + (userId to newAvail),
          userReservedBalances = state.userReservedBalances + (userId to newRes),
          managedWithdrawals = listOf(req) + state.managedWithdrawals,
          walletLedger = listOf(reserveLedger) + state.walletLedger,
          notificationsByUser =
            appendNotificationLocked(
              userId,
              DemoMessage(
                id = "msg_mwdr_${nowMs}_${seq.getAndIncrement()}",
                title = "Manual Withdrawal Submitted",
                preview = "₹${formatAmt(roundedAmount)} awaiting admin approval.",
                body = "Manual withdrawal $wdrId for ₹${formatAmt(roundedAmount)} (${method.label}) submitted to Admin Panel.",
                timestamp = formatTs(nowMs),
                category = "Withdrawal",
                isUnread = true,
              ),
            ),
        )
      EngineResult.Success("Manual withdrawal ($wdrId) submitted for Admin approval.", wdrId)
    }

  fun adminApproveWithdrawal(
    withdrawalId: String,
    adminUid: String,
    adminEmail: String,
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      val idx = state.managedWithdrawals.indexOfFirst { it.id == withdrawalId }
      if (idx < 0) return EngineResult.Error("Withdrawal request not found.")
      val wdr = state.managedWithdrawals[idx]
      if (wdr.status != ManagedWithdrawalStatus.PENDING && wdr.status != ManagedWithdrawalStatus.APPROVED) {
        return EngineResult.Error("Withdrawal is already in ${wdr.status.label} state.")
      }
      if (wdr.publicOrderId != null && state.publicOrders.any { it.id == wdr.publicOrderId }) {
        return EngineResult.Error("Public order already exists for withdrawal ${wdr.id}.")
      }

      val ordId = OrderIdGenerator.generateUniqueOrderCode(state.publicOrders.map { it.orderId }.toSet())
      val order =
        PublicOrder(
          id = ordId,
          orderId = ordId,
          withdrawalId = wdr.id,
          ownerUserId = wdr.userId,
          ownerUserName = wdr.userName,
          amountInr = wdr.amountInr,
          rewardInr = calculateCashbackReward(wdr.amountInr),
          cashbackPercent = state.appConfiguration.cashbackInterestRatePercent,
          isAutomatic = wdr.isAutomatic,
          method = wdr.method,
          accountHolderName = wdr.accountHolderName,
          bankAccountNumber = wdr.bankAccountNumber,
          ifscCode = wdr.ifscCode,
          bankName = wdr.bankName,
          upiId = wdr.upiId,
          qrPayload = wdr.qrPayload,
          status = PublicOrderStatus.AVAILABLE,
          createdAt = formatTs(nowMs),
          createdAtEpochMs = nowMs,
          updatedAtEpochMs = nowMs,
        )
      val updatedWdr =
        wdr.copy(
          status = ManagedWithdrawalStatus.PUBLISHED,
          publicOrderId = ordId,
          reviewedByAdminEmail = adminEmail,
          statusHistory =
            wdr.statusHistory +
              OrderStatusHistoryEntry(
                status = "Approved",
                changedAtEpochMs = nowMs,
                changedAtLabel = formatTs(nowMs),
                note = "Approved and published to Public Order List ($ordId)",
                changedBy = adminEmail,
              ),
          updatedAtEpochMs = nowMs,
        )
      val newWdrs = state.managedWithdrawals.toMutableList().also { it[idx] = updatedWdr }
      state =
        state.copy(
          managedWithdrawals = newWdrs,
          publicOrders = listOf(order) + state.publicOrders,
          notificationsByUser =
            appendNotificationLocked(
              wdr.userId,
              DemoMessage(
                id = "msg_wdr_pub_${nowMs}_${seq.getAndIncrement()}",
                title = "Withdrawal Approved & Published",
                preview = "Order $ordId (₹${formatAmt(wdr.amountInr)}) is now in Public Order List.",
                body = "Your withdrawal ${wdr.id} was approved and published as Public Order $ordId.",
                timestamp = formatTs(nowMs),
                category = "Withdrawal",
                isUnread = true,
              ),
            ),
          adminApprovals =
            listOf(
              AdminApprovalRecord(
                id = "appr_${nowMs}_${seq.getAndIncrement()}",
                targetType = "WITHDRAWAL",
                targetId = wdr.id,
                userId = wdr.userId,
                decision = "APPROVED",
                amountInr = wdr.amountInr,
                adminEmail = adminEmail,
                note = "Published to Public Order List ($ordId)",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.adminApprovals,
          auditLogs =
            listOf(
              AuditLogEntry(
                id = "aud_${nowMs}_${seq.getAndIncrement()}",
                actorUid = adminUid,
                actorEmail = adminEmail,
                action = "WITHDRAWAL_APPROVED",
                entityType = "withdrawals",
                entityId = wdr.id,
                summary = "Approved withdrawal ${wdr.id} (₹${formatAmt(wdr.amountInr)}) -> Public Order $ordId",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.auditLogs,
        )
      EngineResult.Success("Withdrawal approved and published as Public Order $ordId.", ordId)
    }

  fun adminRejectWithdrawal(
    withdrawalId: String,
    adminUid: String,
    adminEmail: String,
    reason: String,
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      val idx = state.managedWithdrawals.indexOfFirst { it.id == withdrawalId }
      if (idx < 0) return EngineResult.Error("Withdrawal request not found.")
      val wdr = state.managedWithdrawals[idx]
      if (wdr.status == ManagedWithdrawalStatus.SUCCESS || wdr.status == ManagedWithdrawalStatus.REJECTED) {
        return EngineResult.Error("Withdrawal already finalized (${wdr.status.label}).")
      }
      val cleanReason = reason.trim().ifBlank { "Rejected by administrator." }
      val avail = state.userBalances[wdr.userId] ?: 0.0
      val res = state.userReservedBalances[wdr.userId] ?: 0.0
      val refundedAvail = round2(avail + wdr.amountInr)
      val refundedRes = round2((res - wdr.amountInr).coerceAtLeast(0.0))

      val updatedWdr =
        wdr.copy(
          status = ManagedWithdrawalStatus.REJECTED,
          rejectionReason = cleanReason,
          reviewedByAdminEmail = adminEmail,
          statusHistory =
            wdr.statusHistory +
              OrderStatusHistoryEntry(
                status = "Rejected",
                changedAtEpochMs = nowMs,
                changedAtLabel = formatTs(nowMs),
                note = cleanReason,
                changedBy = adminEmail,
              ),
          updatedAtEpochMs = nowMs,
        )
      val newWdrs = state.managedWithdrawals.toMutableList().also { it[idx] = updatedWdr }
      val newOrders =
        state.publicOrders.map { ord ->
          if (ord.withdrawalId == wdr.id && ord.status != PublicOrderStatus.SUCCESS) {
            ord.copy(status = PublicOrderStatus.REJECTED, updatedAtEpochMs = nowMs)
          } else ord
        }
      val refundLedger =
        WalletLedgerEntry(
          id = "led_rfd_${wdr.id}",
          userId = wdr.userId,
          referenceId = wdr.id,
          entryType = LedgerEntryType.WITHDRAWAL_REFUND,
          direction = LedgerDirection.CREDIT,
          amountInr = wdr.amountInr,
          balanceAfterInr = refundedAvail,
          note = "Refunded rejected withdrawal ${wdr.id}: $cleanReason",
          createdAt = formatTs(nowMs),
          createdAtEpochMs = nowMs,
        )
      state =
        state.copy(
          userBalances = state.userBalances + (wdr.userId to refundedAvail),
          userReservedBalances = state.userReservedBalances + (wdr.userId to refundedRes),
          managedWithdrawals = newWdrs,
          publicOrders = newOrders,
          walletLedger = listOf(refundLedger) + state.walletLedger,
          notificationsByUser =
            appendNotificationLocked(
              wdr.userId,
              DemoMessage(
                id = "msg_wdr_rej_${nowMs}_${seq.getAndIncrement()}",
                title = "Withdrawal Rejected & Refunded",
                preview = "₹${formatAmt(wdr.amountInr)} returned to your wallet.",
                body = "Withdrawal ${wdr.id} was rejected ($cleanReason). ₹${formatAmt(wdr.amountInr)} has been refunded.",
                timestamp = formatTs(nowMs),
                category = "Withdrawal",
                isUnread = true,
              ),
            ),
          adminApprovals =
            listOf(
              AdminApprovalRecord(
                id = "appr_${nowMs}_${seq.getAndIncrement()}",
                targetType = "WITHDRAWAL",
                targetId = wdr.id,
                userId = wdr.userId,
                decision = "REJECTED",
                amountInr = wdr.amountInr,
                adminEmail = adminEmail,
                note = cleanReason,
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.adminApprovals,
          auditLogs =
            listOf(
              AuditLogEntry(
                id = "aud_${nowMs}_${seq.getAndIncrement()}",
                actorUid = adminUid,
                actorEmail = adminEmail,
                action = "WITHDRAWAL_REJECTED",
                entityType = "withdrawals",
                entityId = wdr.id,
                summary = "Rejected & refunded ${wdr.id} (₹${formatAmt(wdr.amountInr)}): $cleanReason",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.auditLogs,
        )
      EngineResult.Success("Withdrawal ${wdr.id} rejected and ₹${formatAmt(wdr.amountInr)} refunded.", wdr.id)
    }

  fun adminCompleteWithdrawal(
    withdrawalId: String,
    transactionId: String,
    adminUid: String,
    adminEmail: String,
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      val idx = state.managedWithdrawals.indexOfFirst { it.id == withdrawalId }
      if (idx < 0) return EngineResult.Error("Withdrawal request not found.")
      val wdr = state.managedWithdrawals[idx]
      if (wdr.status == ManagedWithdrawalStatus.SUCCESS) {
        return EngineResult.Error("Withdrawal ${wdr.id} is already marked Completed.")
      }
      if (wdr.status == ManagedWithdrawalStatus.REJECTED) {
        return EngineResult.Error("Rejected withdrawal cannot be marked Completed.")
      }
      val cleanTx = transactionId.trim()
      if (cleanTx.length !in 6..128) {
        return EngineResult.Error("Enter a valid Transaction Confirmation ID (6–128 characters).")
      }
      if (state.managedWithdrawals.any {
          it.id != wdr.id &&
            it.status == ManagedWithdrawalStatus.SUCCESS &&
            it.transactionId.equals(cleanTx, ignoreCase = true)
        }
      ) {
        return EngineResult.Error("Duplicate Transaction ID ($cleanTx) is already used on another completed withdrawal.")
      }

      val res = state.userReservedBalances[wdr.userId] ?: 0.0
      val updatedRes = round2((res - wdr.amountInr).coerceAtLeast(0.0))
      val avail = state.userBalances[wdr.userId] ?: 0.0
      val updatedWdr =
        wdr.copy(
          status = ManagedWithdrawalStatus.SUCCESS,
          transactionId = cleanTx,
          reviewedByAdminEmail = adminEmail,
          statusHistory =
            wdr.statusHistory +
              OrderStatusHistoryEntry(
                status = "Completed",
                changedAtEpochMs = nowMs,
                changedAtLabel = formatTs(nowMs),
                note = "Completed with Transaction ID: $cleanTx",
                changedBy = adminEmail,
              ),
          updatedAtEpochMs = nowMs,
        )
      val newWdrs = state.managedWithdrawals.toMutableList().also { it[idx] = updatedWdr }
      val newOrders =
        state.publicOrders.map { ord ->
          if (ord.withdrawalId == wdr.id && ord.status != PublicOrderStatus.SUCCESS) {
            ord.copy(status = PublicOrderStatus.SUCCESS, updatedAtEpochMs = nowMs)
          } else ord
        }
      val debitLedger =
        WalletLedgerEntry(
          id = "led_wdr_comp_${wdr.id}",
          userId = wdr.userId,
          referenceId = wdr.id,
          entryType = LedgerEntryType.WITHDRAWAL_DEBIT,
          direction = LedgerDirection.DEBIT,
          amountInr = wdr.amountInr,
          balanceAfterInr = avail,
          note = "Withdrawal ${wdr.id} completed by admin (TXN: $cleanTx)",
          createdAt = formatTs(nowMs),
          createdAtEpochMs = nowMs,
        )
      state =
        state.copy(
          userReservedBalances = state.userReservedBalances + (wdr.userId to updatedRes),
          managedWithdrawals = newWdrs,
          publicOrders = newOrders,
          walletLedger = listOf(debitLedger) + state.walletLedger,
          notificationsByUser =
            appendNotificationLocked(
              wdr.userId,
              DemoMessage(
                id = "msg_wdr_comp_${nowMs}_${seq.getAndIncrement()}",
                title = "Withdrawal ${wdr.id} Completed",
                preview = "₹${formatAmt(wdr.amountInr)} completed (TXN: $cleanTx).",
                body = "Your withdrawal ${wdr.id} for ₹${formatAmt(wdr.amountInr)} has been marked Completed. Transaction ID: $cleanTx.",
                timestamp = formatTs(nowMs),
                category = "Withdrawal",
                isUnread = true,
              ),
            ),
          adminApprovals =
            listOf(
              AdminApprovalRecord(
                id = "appr_${nowMs}_${seq.getAndIncrement()}",
                targetType = "WITHDRAWAL",
                targetId = wdr.id,
                userId = wdr.userId,
                decision = "COMPLETED",
                amountInr = wdr.amountInr,
                adminEmail = adminEmail,
                note = "Completed with Transaction ID $cleanTx",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.adminApprovals,
          auditLogs =
            listOf(
              AuditLogEntry(
                id = "aud_${nowMs}_${seq.getAndIncrement()}",
                actorUid = adminUid,
                actorEmail = adminEmail,
                action = "WITHDRAWAL_COMPLETED",
                entityType = "withdrawals",
                entityId = wdr.id,
                summary = "Completed withdrawal ${wdr.id} (₹${formatAmt(wdr.amountInr)}) TXN=$cleanTx",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.auditLogs,
        )
      EngineResult.Success("Withdrawal ${wdr.id} marked Completed (TXN: $cleanTx).", wdr.id)
    }

  fun claimPublicOrder(
    orderId: String,
    claimerUserId: String,
    claimerUserName: String,
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      reconcileExpiredClaimsLocked(nowMs)
      if (!state.appConfiguration.allowPublicOrderClaiming) {
        return EngineResult.Error("Public order claiming is currently paused by admin.")
      }
      if (claimerUserId in state.frozenUsers) {
        return EngineResult.Error("Frozen accounts cannot claim public orders.")
      }
      val idx = state.publicOrders.indexOfFirst { it.id == orderId }
      if (idx < 0) return EngineResult.Error("Public order not found.")
      val ord = state.publicOrders[idx]
      if (ord.ownerUserId == claimerUserId) {
        return EngineResult.Error("You cannot claim your own withdrawal order.")
      }
      if (ord.status == PublicOrderStatus.CLAIMED && ord.claimedByUserId == claimerUserId) {
        return EngineResult.Success("Order ${ord.orderId} reserved for you.", ord.id)
      }
      if (ord.status != PublicOrderStatus.AVAILABLE) {
        return EngineResult.Error("Order ${ord.orderId} is no longer available (${ord.status.label}).")
      }
      val expiryMs = nowMs + state.appConfiguration.orderClaimExpiryMinutes.coerceIn(5, 60) * 60_000L
      val claimed =
        ord.copy(
          status = PublicOrderStatus.CLAIMED,
          claimedByUserId = claimerUserId,
          claimedByUserName = claimerUserName.ifBlank { "PNP User" },
          claimedAtEpochMs = nowMs,
          claimExpiresAtEpochMs = expiryMs,
          updatedAtEpochMs = nowMs,
        )
      val newOrders = state.publicOrders.toMutableList().also { it[idx] = claimed }
      val newWdrs =
        state.managedWithdrawals.map { w ->
          if (w.id == ord.withdrawalId) w.copy(status = ManagedWithdrawalStatus.CLAIMED, updatedAtEpochMs = nowMs) else w
        }
      state = state.copy(publicOrders = newOrders, managedWithdrawals = newWdrs)
      EngineResult.Success("Order ${ord.orderId} claimed! Complete payment and upload proof.", ord.id)
    }

  fun submitPublicOrderPaymentProof(
    orderId: String,
    payerUserId: String,
    payerUserName: String,
    payerSubmittedUid: String,
    transactionId: String,
    screenshotUri: String,
    providerOutcome: ProviderVerificationOutcome,
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      reconcileExpiredClaimsLocked(nowMs)
      if (payerUserId in state.frozenUsers) {
        return EngineResult.Error("Account is frozen.")
      }
      val idx = state.publicOrders.indexOfFirst { it.id == orderId }
      if (idx < 0) return EngineResult.Error("Order not found.")
      val ord = state.publicOrders[idx]
      if (ord.ownerUserId == payerUserId) {
        return EngineResult.Error("You cannot submit payment for your own withdrawal order.")
      }
      if (ord.status != PublicOrderStatus.CLAIMED || ord.claimedByUserId != payerUserId) {
        return EngineResult.Error("You must claim this order first before submitting payment proof.")
      }
      if (payerSubmittedUid.isBlank()) return EngineResult.Error("Payer UID is required.")
      val cleanTx = transactionId.trim()
      if (!isValidTransactionId(cleanTx)) {
        return EngineResult.Error("Enter a valid Transaction ID / UTR (8–64 characters).")
      }
      if (screenshotUri.isBlank()) {
        return EngineResult.Error("Payment screenshot is required.")
      }
      if (providerOutcome.isDuplicate || isDuplicateTransactionIdLocked(cleanTx)) {
        return EngineResult.Error("Duplicate Transaction ID / UTR ($cleanTx) rejected.")
      }

      val ptxId = "ptx_${nowMs}_${seq.getAndIncrement()}"
      val ptx =
        OrderPaymentTransaction(
          id = ptxId,
          orderId = ord.id,
          withdrawalId = ord.withdrawalId,
          payerUserId = payerUserId,
          payerUserName = payerUserName.ifBlank { "PNP Payer" },
          payerSubmittedUid = payerSubmittedUid.trim(),
          receiverUserId = ord.ownerUserId,
          receiverUserName = ord.ownerUserName,
          amountInr = ord.amountInr,
          transactionId = cleanTx,
          screenshotUri = screenshotUri.trim(),
          paymentMethodLabel = ord.method.label,
          status = PaymentTransactionStatus.PAYMENT_PENDING,
          providerVerificationStatus = providerOutcome.status,
          createdAt = formatTs(nowMs),
          createdAtEpochMs = nowMs,
          updatedAtEpochMs = nowMs,
        )
      val newOrders =
        state.publicOrders.toMutableList().also {
          it[idx] =
            ord.copy(
              status = PublicOrderStatus.PAYMENT_PENDING,
              activePaymentTxId = ptxId,
              updatedAtEpochMs = nowMs,
            )
        }
      val newWdrs =
        state.managedWithdrawals.map { w ->
          if (w.id == ord.withdrawalId) w.copy(status = ManagedWithdrawalStatus.PAYMENT_PENDING, updatedAtEpochMs = nowMs)
          else w
        }
      state =
        state.copy(
          publicOrders = newOrders,
          managedWithdrawals = newWdrs,
          orderPaymentTransactions = listOf(ptx) + state.orderPaymentTransactions,
          notificationsByUser =
            appendNotificationLocked(
              payerUserId,
              DemoMessage(
                id = "msg_ptx_sub_${nowMs}_${seq.getAndIncrement()}",
                title = "Payment Proof Submitted (${ord.orderId})",
                preview = "UTR $cleanTx awaiting admin payment verification.",
                body = "Payment proof for Public Order ${ord.orderId} (₹${formatAmt(ord.amountInr)}) submitted for admin verification.",
                timestamp = formatTs(nowMs),
                category = "Order Payment",
                isUnread = true,
              ),
            ),
        )
      EngineResult.Success("Payment proof submitted ($ptxId) to Admin Payment Verification.", ptxId)
    }

  fun adminVerifyPublicOrderPayment(
    paymentTxId: String,
    approve: Boolean,
    adminUid: String,
    adminEmail: String,
    rejectionReason: String = "",
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      val txIdx = state.orderPaymentTransactions.indexOfFirst { it.id == paymentTxId }
      if (txIdx < 0) return EngineResult.Error("Payment verification record not found.")
      val ptx = state.orderPaymentTransactions[txIdx]
      if (ptx.status != PaymentTransactionStatus.PAYMENT_PENDING) {
        return EngineResult.Error("Payment transaction is already ${ptx.status.label}.")
      }

      if (!approve) {
        val cleanReason = rejectionReason.trim().ifBlank { "UTR/payment not verified in bank records." }
        val rejectedTx =
          ptx.copy(
            status = PaymentTransactionStatus.REJECTED,
            providerVerificationStatus = ProviderVerificationStatus.REJECTED,
            reviewedByAdminEmail = adminEmail,
            rejectionReason = cleanReason,
            updatedAtEpochMs = nowMs,
          )
        val newTxs = state.orderPaymentTransactions.toMutableList().also { it[txIdx] = rejectedTx }
        val newOrders =
          state.publicOrders.map { o ->
            if (o.id == ptx.orderId && o.status == PublicOrderStatus.PAYMENT_PENDING) {
              o.copy(
                status = PublicOrderStatus.AVAILABLE,
                claimedByUserId = null,
                claimedByUserName = null,
                claimedAtEpochMs = null,
                claimExpiresAtEpochMs = null,
                activePaymentTxId = null,
                updatedAtEpochMs = nowMs,
              )
            } else o
          }
        val newWdrs =
          state.managedWithdrawals.map { w ->
            if (w.id == ptx.withdrawalId && w.status == ManagedWithdrawalStatus.PAYMENT_PENDING) {
              w.copy(
                status = ManagedWithdrawalStatus.PUBLISHED,
                statusHistory =
                  w.statusHistory +
                    OrderStatusHistoryEntry(
                      status = "Approved",
                      changedAtEpochMs = nowMs,
                      changedAtLabel = formatTs(nowMs),
                      note = "Payment proof rejected; returned to Public Order List ($cleanReason)",
                      changedBy = adminEmail,
                    ),
                updatedAtEpochMs = nowMs,
              )
            } else w
          }
        state =
          state.copy(
            orderPaymentTransactions = newTxs,
            publicOrders = newOrders,
            managedWithdrawals = newWdrs,
            notificationsByUser =
              appendNotificationLocked(
                ptx.payerUserId,
                DemoMessage(
                  id = "msg_ptx_rej_${nowMs}_${seq.getAndIncrement()}",
                  title = "Order Payment Rejected (${ptx.orderId})",
                  preview = cleanReason,
                  body = "Payment for order ${ptx.orderId} (UTR ${ptx.transactionId}) was rejected: $cleanReason",
                  timestamp = formatTs(nowMs),
                  category = "Order Payment",
                  isUnread = true,
                ),
              ),
            adminApprovals =
              listOf(
                AdminApprovalRecord(
                  id = "appr_${nowMs}_${seq.getAndIncrement()}",
                  targetType = "ORDER_PAYMENT",
                  targetId = ptx.id,
                  userId = ptx.payerUserId,
                  decision = "REJECTED",
                  amountInr = ptx.amountInr,
                  adminEmail = adminEmail,
                  note = cleanReason,
                  createdAt = formatTs(nowMs),
                  createdAtEpochMs = nowMs,
                )
              ) + state.adminApprovals,
            auditLogs =
              listOf(
                AuditLogEntry(
                  id = "aud_${nowMs}_${seq.getAndIncrement()}",
                  actorUid = adminUid,
                  actorEmail = adminEmail,
                  action = "ORDER_PAYMENT_REJECTED",
                  entityType = "paymentTransactions",
                  entityId = ptx.id,
                  summary = "Rejected payment ${ptx.id} for order ${ptx.orderId}: $cleanReason",
                  createdAt = formatTs(nowMs),
                  createdAtEpochMs = nowMs,
                )
              ) + state.auditLogs,
          )
        return EngineResult.Success("Payment rejected and order ${ptx.orderId} returned to Available.", ptx.id)
      }

      // Duplicate UTR check across other successful payments/deposits
      if (state.orderPaymentTransactions.any {
          it.id != ptx.id &&
            it.status == PaymentTransactionStatus.SUCCESS &&
            it.transactionId.equals(ptx.transactionId, ignoreCase = true)
        }
      ) {
        return EngineResult.Error("Duplicate Transaction ID (${ptx.transactionId}) blocked.")
      }

      // CRITICAL BUSINESS RULE:
      // 1. Order becomes SUCCESS and leaves active Public Order List.
      // 2. Receiver (User A)'s withdrawal becomes SUCCESS and exact approved withdrawal amount is debited from reservedWithdrawalInr.
      // 3. NEVER credit Payer (User B)'s deposit wallet for paying User A's withdrawal (no Ponzi loop!).
      val receiverReserved = state.userReservedBalances[ptx.receiverUserId] ?: 0.0
      val updatedReceiverReserved = round2((receiverReserved - ptx.amountInr).coerceAtLeast(0.0))
      val receiverAvail = state.userBalances[ptx.receiverUserId] ?: 0.0
      val debitLedger =
        WalletLedgerEntry(
          id = "led_wdr_settle_${ptx.id}",
          userId = ptx.receiverUserId,
          referenceId = ptx.orderId,
          entryType = LedgerEntryType.WITHDRAWAL_DEBIT,
          direction = LedgerDirection.DEBIT,
          amountInr = ptx.amountInr,
          balanceAfterInr = receiverAvail,
          note = "Withdrawal settled via Public Order ${ptx.orderId} (UTR ${ptx.transactionId})",
          createdAt = formatTs(nowMs),
          createdAtEpochMs = nowMs,
        )

      val approvedTx =
        ptx.copy(
          status = PaymentTransactionStatus.SUCCESS,
          providerVerificationStatus = ProviderVerificationStatus.VERIFIED_BY_PROVIDER,
          reviewedByAdminEmail = adminEmail,
          updatedAtEpochMs = nowMs,
        )
      val newTxs = state.orderPaymentTransactions.toMutableList().also { it[txIdx] = approvedTx }
      val newOrders =
        state.publicOrders.map { o ->
          if (o.id == ptx.orderId) o.copy(status = PublicOrderStatus.SUCCESS, updatedAtEpochMs = nowMs) else o
        }
      val newWdrs =
        state.managedWithdrawals.map { w ->
          if (w.id == ptx.withdrawalId) {
            w.copy(
              status = ManagedWithdrawalStatus.SUCCESS,
              transactionId = ptx.transactionId,
              reviewedByAdminEmail = adminEmail,
              statusHistory =
                w.statusHistory +
                  OrderStatusHistoryEntry(
                    status = "Completed",
                    changedAtEpochMs = nowMs,
                    changedAtLabel = formatTs(nowMs),
                    note = "Settled via Public Order ${ptx.orderId} (TXN: ${ptx.transactionId})",
                    changedBy = adminEmail,
                  ),
              updatedAtEpochMs = nowMs,
            )
          } else w
        }

      var notifMap =
        appendNotificationLocked(
          ptx.receiverUserId,
          DemoMessage(
            id = "msg_recv_ok_${nowMs}_${seq.getAndIncrement()}",
            title = "Withdrawal ${ptx.orderId} Completed",
            preview = "₹${formatAmt(ptx.amountInr)} settlement verified.",
            body = "Payment for your withdrawal order ${ptx.orderId} (₹${formatAmt(ptx.amountInr)}, UTR ${ptx.transactionId}) has been verified and marked SUCCESS.",
            timestamp = formatTs(nowMs),
            category = "Withdrawal",
            isUnread = true,
          ),
        )
      notifMap =
        notifierAppend(
          notifMap,
          ptx.payerUserId,
          DemoMessage(
            id = "msg_payer_ok_${nowMs}_${seq.getAndIncrement()}",
            title = "Order ${ptx.orderId} Payment Verified",
            preview = "Payment of ₹${formatAmt(ptx.amountInr)} marked SUCCESS.",
            body = "Your payment proof for order ${ptx.orderId} (UTR ${ptx.transactionId}) is verified and complete.",
            timestamp = formatTs(nowMs),
            category = "Order Payment",
            isUnread = true,
          ),
        )

      state =
        state.copy(
          orderPaymentTransactions = newTxs,
          publicOrders = newOrders,
          managedWithdrawals = newWdrs,
          userReservedBalances = state.userReservedBalances + (ptx.receiverUserId to updatedReceiverReserved),
          walletLedger = listOf(debitLedger) + state.walletLedger,
          notificationsByUser = notifMap,
          adminApprovals =
            listOf(
              AdminApprovalRecord(
                id = "appr_${nowMs}_${seq.getAndIncrement()}",
                targetType = "ORDER_PAYMENT",
                targetId = ptx.id,
                userId = ptx.receiverUserId,
                decision = "APPROVED",
                amountInr = ptx.amountInr,
                adminEmail = adminEmail,
                note = "Settled order ${ptx.orderId} paid by ${ptx.payerUserId}",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.adminApprovals,
          auditLogs =
            listOf(
              AuditLogEntry(
                id = "aud_${nowMs}_${seq.getAndIncrement()}",
                actorUid = adminUid,
                actorEmail = adminEmail,
                action = "ORDER_PAYMENT_APPROVED",
                entityType = "paymentTransactions",
                entityId = ptx.id,
                summary = "Verified & settled ${ptx.orderId} (₹${formatAmt(ptx.amountInr)}); debited receiver ${ptx.receiverUserId}",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.auditLogs,
        )
      EngineResult.Success("Order ${ptx.orderId} settled and marked SUCCESS.", ptx.id)
    }

  fun adminToggleUserFreeze(
    targetUserId: String,
    freeze: Boolean,
    adminUid: String,
    adminEmail: String,
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      if (targetUserId.isBlank()) return EngineResult.Error("Invalid user ID.")
      val updatedFrozen = if (freeze) state.frozenUsers + targetUserId else state.frozenUsers - targetUserId
      state =
        state.copy(
          frozenUsers = updatedFrozen,
          auditLogs =
            listOf(
              AuditLogEntry(
                id = "aud_${nowMs}_${seq.getAndIncrement()}",
                actorUid = adminUid,
                actorEmail = adminEmail,
                action = if (freeze) "USER_FROZEN" else "USER_ACTIVATED",
                entityType = "users",
                entityId = targetUserId,
                summary = "${if (freeze) "Froze" else "Activated"} user $targetUserId",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.auditLogs,
        )
      EngineResult.Success("User $targetUserId is now ${if (freeze) "Frozen" else "Active"}.", targetUserId)
    }

  fun adminUpdateConfiguration(
    newConfig: AppConfiguration,
    adminUid: String,
    adminEmail: String,
    nowMs: Long = System.currentTimeMillis(),
  ): EngineResult =
    synchronized(lock) {
      if (newConfig.minWithdrawalInr < 100.0 || newConfig.maxWithdrawalInr < newConfig.minWithdrawalInr) {
        return EngineResult.Error("Invalid min/max withdrawal range.")
      }
      val sanitized =
        newConfig.copy(
          id = "global_config",
          updatedByAdminEmail = adminEmail,
          updatedAtEpochMs = nowMs,
        )
      state =
        state.copy(
          appConfiguration = sanitized,
          auditLogs =
            listOf(
              AuditLogEntry(
                id = "aud_${nowMs}_${seq.getAndIncrement()}",
                actorUid = adminUid,
                actorEmail = adminEmail,
                action = "CONFIG_UPDATED",
                entityType = "appConfiguration",
                entityId = "global_config",
                summary =
                  "AutoWdr=${sanitized.autoWithdrawalEnabled} (${sanitized.autoWithdrawalRuleType.name}), Cashback=${sanitized.cashbackInterestRatePercent}% (${sanitized.interestHoldHours}h hold)",
                createdAt = formatTs(nowMs),
                createdAtEpochMs = nowMs,
              )
            ) + state.auditLogs,
        )
      EngineResult.Success("Platform configuration saved.", "global_config")
    }

  private fun reconcileExpiredClaimsLocked(nowMs: Long) {
    var changed = false
    val releasedOrders =
      state.publicOrders.map { ord ->
        if (ord.status == PublicOrderStatus.CLAIMED &&
          ord.claimExpiresAtEpochMs != null &&
          nowMs >= ord.claimExpiresAtEpochMs
        ) {
          changed = true
          ord.copy(
            status = PublicOrderStatus.AVAILABLE,
            claimedByUserId = null,
            claimedByUserName = null,
            claimedAtEpochMs = null,
            claimExpiresAtEpochMs = null,
            updatedAtEpochMs = nowMs,
          )
        } else ord
      }
    if (changed) {
      state = state.copy(publicOrders = releasedOrders)
    }
  }

  private fun isDuplicateTransactionIdLocked(txId: String): Boolean {
    val clean = txId.trim()
    val inDeposits =
      state.depositRequests.any {
        it.status != DepositStatus.REJECTED &&
          it.status != DepositStatus.FAILED &&
          it.transactionId.equals(clean, ignoreCase = true)
      }
    val inOrderPayments =
      state.orderPaymentTransactions.any {
        it.status != PaymentTransactionStatus.REJECTED &&
          it.transactionId.equals(clean, ignoreCase = true)
      }
    return inDeposits || inOrderPayments
  }

  private fun appendNotificationLocked(userId: String, msg: DemoMessage): Map<String, List<DemoMessage>> =
    notifierAppend(state.notificationsByUser, userId, msg)

  private fun notifierAppend(
    existing: Map<String, List<DemoMessage>>,
    userId: String,
    msg: DemoMessage,
  ): Map<String, List<DemoMessage>> {
    val current = existing[userId].orEmpty()
    return existing + (userId to (listOf(msg) + current).take(50))
  }

  private fun round2(v: Double): Double = round(v * 100.0) / 100.0

  private fun formatAmt(v: Double): String = String.format(Locale.US, "%,.2f", v)

  private fun formatTs(epochMs: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(epochMs))
}
