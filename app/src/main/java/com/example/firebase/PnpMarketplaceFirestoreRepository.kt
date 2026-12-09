package com.example.firebase

import android.content.Context
import com.example.R
import com.example.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Firestore repository for shared marketplace, deposits, withdrawals (auto & manual),
 * bank accounts, UPI details, wallet ledger, admin approvals, audit logs, payment provider events,
 * and global AppConfiguration.
 */
class PnpMarketplaceFirestoreRepository(
  dbProvider: () -> FirebaseFirestore,
  private val authProvider: () -> FirebaseAuth = { FirebaseAuth.getInstance() },
) {

  private val db: FirebaseFirestore by lazy(dbProvider)

  constructor(db: FirebaseFirestore) : this({ db }, { FirebaseAuth.getInstance() })

  constructor(context: Context) : this(
    dbProvider = { FirebaseInitializer.getFirestore(context.applicationContext ?: context) },
    authProvider = { FirebaseInitializer.getAuth(context.applicationContext ?: context) },
  )

  private val auth: FirebaseAuth
    get() = authProvider()

  private fun requireUid(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Google Sign-In required before accessing Firestore.")

  private fun bankCol() = db.collection("userBankAccounts")
  private fun upiCol() = db.collection("userUpiDetails")
  private fun depositsCol() = db.collection("deposits")
  private fun withdrawalsCol() = db.collection("withdrawals")
  private fun publicOrdersCol() = db.collection("publicOrders")
  private fun payTxCol() = db.collection("paymentTransactions")
  private fun ledgerCol() = db.collection("walletLedger")
  private fun adminsCol() = db.collection("admins")
  private fun adminUsersCol() = db.collection("adminUsers")
  private fun approvalsCol() = db.collection("adminApprovals")
  private fun auditCol() = db.collection("auditLogs")
  private fun providerEventsCol() = db.collection("paymentProviderEvents")
  private fun configDoc() = db.collection("appConfiguration").document("global_config")

  suspend fun resolveAdminRole(uid: String): AccountRole? {
    val cleanUid = uid.trim()
    if (cleanUid.isEmpty()) return null
    val adminDoc = runCatching { adminUsersCol().document(cleanUid).get().await() }.getOrNull()
    val fallbackDoc =
      if (adminDoc?.exists() == true) null
      else runCatching { adminsCol().document(cleanUid).get().await() }.getOrNull()
    val resolvedDoc =
      when {
        adminDoc?.exists() == true -> adminDoc
        fallbackDoc?.exists() == true -> fallbackDoc
        else -> null
      } ?: return null
    if (resolvedDoc.getBoolean("isActive") == false) return null
    val rawRole = resolvedDoc.getString("role")?.trim()?.uppercase(java.util.Locale.US).orEmpty()
    return if (rawRole == AccountRole.OWNER.name) AccountRole.OWNER else AccountRole.ADMIN
  }

  suspend fun checkIsAdminRecord(uid: String): Boolean = resolveAdminRole(uid) != null

  fun observeAppConfig(): Flow<AppConfiguration> =
    flow {
      requireUid()
      emitAll(
        configDoc()
          .snapshots()
          .map { snap -> decodeAppConfig(snap) }
          .catch { err ->
            if (err is CancellationException) throw err
          }
      )
    }

  fun observeUserBankAccounts(uid: String): Flow<List<UserBankAccount>> =
    observeQueryList(
      bankCol().whereEqualTo("userId", uid),
      "userBankAccounts",
      ::decodeBankAccount,
    )

  fun observeUserUpiDetails(uid: String): Flow<List<UserUpiDetail>> =
    observeQueryList(
      upiCol().whereEqualTo("userId", uid),
      "userUpiDetails",
      ::decodeUpiDetail,
    )

  fun observeUserDeposits(uid: String): Flow<List<DepositRequest>> =
    observeQueryList(
      depositsCol().whereEqualTo("userId", uid).orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "deposits",
      ::decodeDeposit,
    )

  fun observeAllDepositsForAdmin(): Flow<List<DepositRequest>> =
    observeQueryList(
      depositsCol().orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "deposits",
      ::decodeDeposit,
    )

  fun observeUserWithdrawals(uid: String): Flow<List<ManagedWithdrawalRequest>> =
    observeQueryList(
      withdrawalsCol().whereEqualTo("userId", uid).orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "withdrawals",
      ::decodeWithdrawal,
    )

  fun observeAllWithdrawalsForAdmin(): Flow<List<ManagedWithdrawalRequest>> =
    observeQueryList(
      withdrawalsCol().orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "withdrawals",
      ::decodeWithdrawal,
    )

  fun observePublicOrders(): Flow<List<PublicOrder>> =
    observeQueryList(
      publicOrdersCol().orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "publicOrders",
      ::decodePublicOrder,
    )

  fun observeUserPaymentTransactions(uid: String): Flow<List<OrderPaymentTransaction>> =
    observeQueryList(
      payTxCol().whereEqualTo("payerUserId", uid).orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "paymentTransactions",
      ::decodePaymentTx,
    )

  fun observeAllPaymentTransactionsForAdmin(): Flow<List<OrderPaymentTransaction>> =
    observeQueryList(
      payTxCol().orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "paymentTransactions",
      ::decodePaymentTx,
    )

  fun observeUserLedger(uid: String): Flow<List<WalletLedgerEntry>> =
    observeQueryList(
      ledgerCol().whereEqualTo("userId", uid).orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "walletLedger",
      ::decodeLedgerEntry,
    )

  fun observeAllLedgerForAdmin(): Flow<List<WalletLedgerEntry>> =
    observeQueryList(
      ledgerCol().orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "walletLedger",
      ::decodeLedgerEntry,
    )

  fun observeAdminApprovals(): Flow<List<AdminApprovalRecord>> =
    observeQueryList(
      approvalsCol().orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "adminApprovals",
      ::decodeApproval,
    )

  fun observeAuditLogs(): Flow<List<AuditLogEntry>> =
    observeQueryList(
      auditCol().orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "auditLogs",
      ::decodeAudit,
    )

  fun observeProviderEvents(): Flow<List<PaymentProviderEvent>> =
    observeQueryList(
      providerEventsCol().orderBy("createdAtEpochMs", Query.Direction.DESCENDING),
      "paymentProviderEvents",
      ::decodeProviderEvent,
    )

  fun observePlatformUsersForAdmin(): Flow<List<PlatformUserDirectoryEntry>> =
    observeQueryList(
      db.collection("users"),
      "users",
    ) { doc ->
      PlatformUserDirectoryEntry(
        userId = doc.getString("uid") ?: doc.id,
        displayName = doc.getString("displayName") ?: "Member",
        mobileOrEmail = doc.getString("email").orEmpty().ifBlank { doc.getString("mobileNumber").orEmpty() },
        role = enumOr(doc.getString("role"), AccountRole.USER),
        freezeStatus =
          if (doc.getBoolean("accountFrozen") == true) AccountFreezeStatus.FROZEN
          else AccountFreezeStatus.ACTIVE,
        availableBalanceInr = doc.getDouble("balanceInr") ?: 0.0,
        reservedWithdrawalInr = doc.getDouble("reservedWithdrawalInr") ?: 0.0,
        totalApprovedDepositInr = doc.getDouble("totalDepositsInr") ?: 0.0,
        totalCompletedWithdrawalInr = doc.getDouble("totalRedemptionsInr") ?: 0.0,
      )
    }

  suspend fun upsertBankAccount(record: UserBankAccount): Result<Unit> =
    safeWrite("userBankAccounts/${record.id}") {
      bankCol().document(sanitizeFirestoreDocId(record.id)).set(encodeBankAccount(record)).await()
    }

  suspend fun upsertUpiDetail(record: UserUpiDetail): Result<Unit> =
    safeWrite("userUpiDetails/${record.id}") {
      upiCol().document(sanitizeFirestoreDocId(record.id)).set(encodeUpiDetail(record)).await()
    }

  suspend fun upsertDeposit(record: DepositRequest, providerEvent: PaymentProviderEvent? = null): Result<Unit> =
    safeWrite("deposits/${record.id}") {
      val batch = db.batch()
      batch.set(depositsCol().document(sanitizeFirestoreDocId(record.id)), encodeDeposit(record))
      if (providerEvent != null) {
        batch.set(
          providerEventsCol().document(sanitizeFirestoreDocId(providerEvent.id)),
          encodeProviderEvent(providerEvent),
        )
      }
      batch.commit().await()
    }

  suspend fun upsertWithdrawal(record: ManagedWithdrawalRequest): Result<Unit> =
    safeWrite("withdrawals/${record.id}") {
      withdrawalsCol().document(sanitizeFirestoreDocId(record.id)).set(encodeWithdrawal(record)).await()
    }

  suspend fun upsertPublicOrder(order: PublicOrder): Result<Unit> =
    safeWrite("publicOrders/${order.id}") {
      publicOrdersCol().document(sanitizeFirestoreDocId(order.id)).set(encodePublicOrder(order)).await()
    }

  suspend fun claimPublicOrderAtomically(
    orderId: String,
    claimerUid: String,
    claimerName: String,
    claimExpiresAtEpochMs: Long,
    nowEpochMs: Long,
  ): Result<Unit> =
    safeWrite("publicOrders/$orderId") {
      val orderRef = publicOrdersCol().document(sanitizeFirestoreDocId(orderId))
      db.runTransaction { tx ->
        val snap = tx.get(orderRef)
        if (!snap.exists()) throw IllegalStateException("Order not found.")
        val status = snap.getString("status").orEmpty()
        val owner = snap.getString("ownerUserId").orEmpty()
        if (owner == claimerUid) throw IllegalStateException("Cannot claim your own withdrawal order.")
        if (status != PublicOrderStatus.AVAILABLE.name) {
          throw IllegalStateException("Order is no longer available.")
        }
        val wid = snap.getString("withdrawalId").orEmpty()
        tx.update(
          orderRef,
          mapOf(
            "status" to PublicOrderStatus.CLAIMED.name,
            "claimedByUserId" to claimerUid,
            "claimedByUserName" to claimerName,
            "claimedAtEpochMs" to nowEpochMs,
            "claimExpiresAtEpochMs" to claimExpiresAtEpochMs,
            "updatedAtEpochMs" to nowEpochMs,
          ),
        )
        if (wid.isNotBlank()) {
          tx.update(
            withdrawalsCol().document(sanitizeFirestoreDocId(wid)),
            mapOf("status" to ManagedWithdrawalStatus.CLAIMED.name, "updatedAtEpochMs" to nowEpochMs),
          )
        }
      }.await()
    }

  suspend fun submitOrderPaymentProof(
    order: PublicOrder,
    withdrawal: ManagedWithdrawalRequest?,
    paymentTx: OrderPaymentTransaction,
  ): Result<Unit> =
    safeWrite("paymentTransactions/${paymentTx.id}") {
      val batch = db.batch()
      batch.set(payTxCol().document(sanitizeFirestoreDocId(paymentTx.id)), encodePaymentTx(paymentTx))
      batch.set(publicOrdersCol().document(sanitizeFirestoreDocId(order.id)), encodePublicOrder(order))
      if (withdrawal != null) {
        batch.set(
          withdrawalsCol().document(sanitizeFirestoreDocId(withdrawal.id)),
          encodeWithdrawal(withdrawal),
        )
      }
      batch.commit().await()
    }

  suspend fun syncAdminMarketplaceArtifacts(
    deposits: List<DepositRequest> = emptyList(),
    withdrawals: List<ManagedWithdrawalRequest> = emptyList(),
    orders: List<PublicOrder> = emptyList(),
    paymentTxs: List<OrderPaymentTransaction> = emptyList(),
    ledgerEntries: List<WalletLedgerEntry> = emptyList(),
    approval: AdminApprovalRecord? = null,
    auditLog: AuditLogEntry? = null,
    providerEvent: PaymentProviderEvent? = null,
    userBalanceUpdates: Map<String, Pair<Double, Double>> = emptyMap(),
    userFreezeUpdate: Pair<String, Boolean>? = null,
  ): Result<Unit> =
    safeWrite("adminSync") {
      val batch = db.batch()
      deposits.forEach { batch.set(depositsCol().document(sanitizeFirestoreDocId(it.id)), encodeDeposit(it)) }
      withdrawals.forEach { batch.set(withdrawalsCol().document(sanitizeFirestoreDocId(it.id)), encodeWithdrawal(it)) }
      orders.forEach { batch.set(publicOrdersCol().document(sanitizeFirestoreDocId(it.id)), encodePublicOrder(it)) }
      paymentTxs.forEach { batch.set(payTxCol().document(sanitizeFirestoreDocId(it.id)), encodePaymentTx(it)) }
      ledgerEntries.forEach { batch.set(ledgerCol().document(sanitizeFirestoreDocId(it.id)), encodeLedgerEntry(it)) }
      if (approval != null) {
        batch.set(approvalsCol().document(sanitizeFirestoreDocId(approval.id)), encodeApproval(approval))
      }
      if (auditLog != null) {
        batch.set(auditCol().document(sanitizeFirestoreDocId(auditLog.id)), encodeAudit(auditLog))
      }
      if (providerEvent != null) {
        batch.set(
          providerEventsCol().document(sanitizeFirestoreDocId(providerEvent.id)),
          encodeProviderEvent(providerEvent),
        )
      }
      userBalanceUpdates.forEach { (uid, pair) ->
        if (uid.isNotBlank()) {
          batch.update(
            db.collection("users").document(uid),
            mapOf(
              "balanceInr" to pair.first.coerceAtLeast(0.0),
              "balanceUsdt" to convertInrToUsdt(pair.first.coerceAtLeast(0.0)),
              "reservedWithdrawalInr" to pair.second.coerceAtLeast(0.0),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }
      if (userFreezeUpdate != null && userFreezeUpdate.first.isNotBlank()) {
        batch.update(
          db.collection("users").document(userFreezeUpdate.first),
          mapOf(
            "accountFrozen" to userFreezeUpdate.second,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
    }

  suspend fun saveAppConfig(config: AppConfiguration, auditLog: AuditLogEntry? = null): Result<Unit> =
    safeWrite("appConfiguration/global_config") {
      val batch = db.batch()
      batch.set(
        configDoc(),
        mapOf(
          "id" to config.id,
          "autoWithdrawalEnabled" to config.autoWithdrawalEnabled,
          "autoWithdrawalRuleType" to config.autoWithdrawalRuleType.name,
          "autoWithdrawalFixedAmountInr" to config.autoWithdrawalFixedAmountInr,
          "autoWithdrawalPercentage" to config.autoWithdrawalPercentage,
          "minWithdrawalInr" to config.minWithdrawalInr,
          "maxWithdrawalInr" to config.maxWithdrawalInr,
          "cashbackInterestRatePercent" to config.cashbackInterestRatePercent,
          "interestHoldHours" to config.interestHoldHours,
          "allowManualWithdrawal" to config.allowManualWithdrawal,
          "allowPublicOrderClaiming" to config.allowPublicOrderClaiming,
          "requireAdminApprovalForDeposits" to config.requireAdminApprovalForDeposits,
          "requireAdminApprovalForManualWithdrawals" to config.requireAdminApprovalForManualWithdrawals,
          "orderClaimExpiryMinutes" to config.orderClaimExpiryMinutes,
          "bankVerificationEndpointConfigured" to config.bankVerificationEndpointConfigured,
          "updatedByAdminEmail" to config.updatedByAdminEmail,
          "updatedAtEpochMs" to config.updatedAtEpochMs,
        ),
      )
      if (auditLog != null) {
        batch.set(auditCol().document(sanitizeFirestoreDocId(auditLog.id)), encodeAudit(auditLog))
      }
      batch.commit().await()
    }

  private fun <T> observeQueryList(
    query: Query,
    path: String,
    mapper: (DocumentSnapshot) -> T?,
  ): Flow<List<T>> =
    flow {
      requireUid()
      emitAll(
        query
          .snapshots()
          .map { snap -> snap.documents.mapNotNull(mapper) }
          .catch { err ->
            val firestoreErr =
              generateSequence(err) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreErr == null && err is CancellationException) throw err
            if (firestoreErr != null && auth.currentUser != null) {
              handleFirestoreError(firestoreErr, OperationType.LIST, path)
            }
          }
      )
    }

  private suspend fun safeWrite(path: String, block: suspend () -> Unit): Result<Unit> =
    try {
      requireUid()
      block()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }

  private fun encodeBankAccount(b: UserBankAccount): Map<String, Any> =
    mapOf(
      "id" to b.id,
      "userId" to b.userId,
      "accountHolderName" to b.accountHolderName,
      "accountNumber" to b.accountNumber,
      "ifscCode" to b.ifscCode,
      "bankName" to b.bankName,
      "verificationStatus" to b.verificationStatus.name,
      "isPrimary" to b.isPrimary,
      "createdAt" to b.createdAt,
      "createdAtEpochMs" to b.createdAtEpochMs,
      "updatedAtEpochMs" to b.updatedAtEpochMs,
    )

  private fun decodeBankAccount(d: DocumentSnapshot): UserBankAccount? =
    UserBankAccount(
      id = d.getString("id") ?: d.id,
      userId = d.getString("userId") ?: return null,
      accountHolderName = d.getString("accountHolderName").orEmpty(),
      accountNumber = d.getString("accountNumber").orEmpty(),
      ifscCode = d.getString("ifscCode").orEmpty(),
      bankName = d.getString("bankName").orEmpty(),
      verificationStatus =
        enumOr(d.getString("verificationStatus"), BankAccountVerificationStatus.VERIFIED),
      isPrimary = d.getBoolean("isPrimary") ?: true,
      createdAt = d.getString("createdAt").orEmpty(),
      createdAtEpochMs = d.getLong("createdAtEpochMs") ?: 0L,
      updatedAtEpochMs = d.getLong("updatedAtEpochMs") ?: 0L,
    )

  private fun encodeUpiDetail(u: UserUpiDetail): Map<String, Any> =
    buildMap {
      put("id", u.id)
      put("userId", u.userId)
      put("upiId", u.upiId)
      put("providerName", u.providerName)
      put("verificationStatus", u.verificationStatus.name)
      put("isPrimary", u.isPrimary)
      put("enabled", u.isEnabled)
      u.verifiedAtEpochMs?.let { put("verifiedAtEpochMs", it) }
      u.verificationExpiresAtEpochMs?.let { put("verificationExpiresAtEpochMs", it) }
      put("verificationProvider", u.verificationProvider)
      put("verificationMessage", u.verificationMessage)
      put("createdAt", u.createdAt)
      put("createdAtEpochMs", u.createdAtEpochMs)
    }

  private fun decodeUpiDetail(d: DocumentSnapshot): UserUpiDetail? =
    UserUpiDetail(
      id = d.getString("id") ?: d.id,
      userId = d.getString("userId") ?: return null,
      upiId = d.getString("upiId") ?: return null,
      providerName = d.getString("providerName") ?: "UPI",
      verificationStatus =
        enumOr(d.getString("verificationStatus"), BankAccountVerificationStatus.PENDING_VERIFICATION),
      isPrimary = d.getBoolean("isPrimary") ?: false,
      isEnabled = d.getBoolean("enabled") ?: true,
      verifiedAtEpochMs = d.getLong("verifiedAtEpochMs"),
      verificationExpiresAtEpochMs = d.getLong("verificationExpiresAtEpochMs"),
      verificationProvider = d.getString("verificationProvider").orEmpty(),
      verificationMessage = d.getString("verificationMessage").orEmpty(),
      createdAt = d.getString("createdAt").orEmpty(),
      createdAtEpochMs = d.getLong("createdAtEpochMs") ?: 0L,
    )

  private fun encodeDeposit(d: DepositRequest): Map<String, Any> =
    buildMap {
      put("id", d.id)
      put("depositCode", d.depositCode)
      put("userId", d.userId)
      put("userName", d.userName)
      put("amountInr", d.amountInr)
      put("paymentMethod", d.paymentMethod)
      put("submittedUid", d.submittedUid)
      put("transactionId", d.transactionId)
      put("screenshotUri", d.screenshotUri)
      put("status", d.status.name)
      put("providerVerificationStatus", d.providerVerificationStatus.name)
      put("providerVerificationNote", d.providerVerificationNote)
      put("autoWithdrawalTriggered", d.autoWithdrawalTriggered)
      d.autoWithdrawalOrderId?.let { put("autoWithdrawalOrderId", it) }
      d.reviewedByAdminEmail?.let { put("reviewedByAdminEmail", it) }
      put("rejectionReason", d.rejectionReason)
      put("createdAt", d.createdAt)
      put("createdAtEpochMs", d.createdAtEpochMs)
      d.approvedAtEpochMs?.let { put("approvedAtEpochMs", it) }
    }

  private fun decodeDeposit(d: DocumentSnapshot): DepositRequest? =
    DepositRequest(
      id = d.getString("id") ?: d.id,
      depositCode = d.getString("depositCode").orEmpty(),
      userId = d.getString("userId") ?: return null,
      userName = d.getString("userName").orEmpty(),
      amountInr = d.getDouble("amountInr") ?: 0.0,
      paymentMethod = d.getString("paymentMethod").orEmpty(),
      submittedUid = d.getString("submittedUid").orEmpty(),
      transactionId = d.getString("transactionId").orEmpty(),
      screenshotUri = d.getString("screenshotUri").orEmpty(),
      status = enumOr(d.getString("status"), DepositStatus.PENDING),
      providerVerificationStatus =
        enumOr(d.getString("providerVerificationStatus"), ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED),
      providerVerificationNote = d.getString("providerVerificationNote").orEmpty(),
      autoWithdrawalTriggered = d.getBoolean("autoWithdrawalTriggered") ?: false,
      autoWithdrawalOrderId = d.getString("autoWithdrawalOrderId"),
      reviewedByAdminEmail = d.getString("reviewedByAdminEmail"),
      rejectionReason = d.getString("rejectionReason").orEmpty(),
      createdAt = d.getString("createdAt").orEmpty(),
      createdAtEpochMs = d.getLong("createdAtEpochMs") ?: 0L,
      approvedAtEpochMs = d.getLong("approvedAtEpochMs"),
    )

  private fun encodeWithdrawal(w: ManagedWithdrawalRequest): Map<String, Any> =
    buildMap {
      put("id", w.id)
      put("requestId", w.requestId)
      put("userId", w.userId)
      put("userName", w.userName)
      put("isAutomatic", w.isAutomatic)
      w.sourceDepositId?.let { put("sourceDepositId", it) }
      put("method", w.method.name)
      put("amountInr", w.amountInr)
      put("accountHolderName", w.accountHolderName)
      put("bankAccountNumber", w.bankAccountNumber)
      put("ifscCode", w.ifscCode)
      put("bankName", w.bankName)
      put("upiId", w.upiId)
      put("qrPayload", w.qrPayload)
      put("status", w.status.name)
      w.publicOrderId?.let { put("publicOrderId", it) }
      put("rejectionReason", w.rejectionReason)
      w.reviewedByAdminEmail?.let { put("reviewedByAdminEmail", it) }
      put("createdAt", w.createdAt)
      put("createdAtEpochMs", w.createdAtEpochMs)
      put("updatedAtEpochMs", w.updatedAtEpochMs)
      put("transactionId", w.transactionId)
      put("payoutWallet", w.payoutWallet)
      put("statusHistory", FirestoreWithdrawal.encodeStatusHistory(w.statusHistory))
    }

  private fun decodeWithdrawal(d: DocumentSnapshot): ManagedWithdrawalRequest? =
    ManagedWithdrawalRequest(
      id = d.getString("id") ?: d.id,
      requestId = d.getString("requestId").orEmpty(),
      userId = d.getString("userId") ?: return null,
      userName = d.getString("userName").orEmpty(),
      isAutomatic = d.getBoolean("isAutomatic") ?: false,
      sourceDepositId = d.getString("sourceDepositId"),
      method = enumOr(d.getString("method"), ManualWithdrawalMethod.UPI_ID),
      amountInr = d.getDouble("amountInr") ?: 0.0,
      accountHolderName = d.getString("accountHolderName").orEmpty(),
      bankAccountNumber = d.getString("bankAccountNumber").orEmpty(),
      ifscCode = d.getString("ifscCode").orEmpty(),
      bankName = d.getString("bankName").orEmpty(),
      upiId = d.getString("upiId").orEmpty(),
      qrPayload = d.getString("qrPayload").orEmpty(),
      status = enumOr(d.getString("status"), ManagedWithdrawalStatus.PENDING),
      publicOrderId = d.getString("publicOrderId"),
      rejectionReason = d.getString("rejectionReason").orEmpty(),
      reviewedByAdminEmail = d.getString("reviewedByAdminEmail"),
      createdAt = d.getString("createdAt").orEmpty(),
      createdAtEpochMs = d.getLong("createdAtEpochMs") ?: 0L,
      updatedAtEpochMs = d.getLong("updatedAtEpochMs") ?: 0L,
      transactionId = d.getString("transactionId").orEmpty(),
      payoutWallet = d.getString("payoutWallet").orEmpty(),
      statusHistory =
        ((d.get("statusHistory") as? List<*>) ?: emptyList<Any>()).mapNotNull { raw ->
          val m = raw as? Map<*, *> ?: return@mapNotNull null
          OrderStatusHistoryEntry(
            status = (m["status"] as? String).orEmpty(),
            changedAtLabel = (m["changedAtLabel"] as? String).orEmpty(),
            changedAtEpochMs = (m["changedAtEpochMs"] as? Number)?.toLong() ?: 0L,
            changedBy = (m["changedBy"] as? String).orEmpty(),
            note = (m["note"] as? String).orEmpty(),
          )
        },
    )

  private fun encodePublicOrder(o: PublicOrder): Map<String, Any> =
    buildMap {
      put("id", o.id)
      put("orderId", o.orderId)
      put("withdrawalId", o.withdrawalId)
      put("ownerUserId", o.ownerUserId)
      put("ownerUserName", o.ownerUserName)
      put("amountInr", o.amountInr)
      put("rewardInr", o.rewardInr)
      put("cashbackPercent", o.cashbackPercent)
      put("isAutomatic", o.isAutomatic)
      put("method", o.method.name)
      put("accountHolderName", o.accountHolderName)
      put("bankAccountNumber", o.bankAccountNumber)
      put("ifscCode", o.ifscCode)
      put("bankName", o.bankName)
      put("upiId", o.upiId)
      put("qrPayload", o.qrPayload)
      put("status", o.status.name)
      o.claimedByUserId?.let { put("claimedByUserId", it) }
      o.claimedByUserName?.let { put("claimedByUserName", it) }
      o.claimedAtEpochMs?.let { put("claimedAtEpochMs", it) }
      o.claimExpiresAtEpochMs?.let { put("claimExpiresAtEpochMs", it) }
      o.activePaymentTxId?.let { put("activePaymentTxId", it) }
      put("createdAt", o.createdAt)
      put("createdAtEpochMs", o.createdAtEpochMs)
      put("updatedAtEpochMs", o.updatedAtEpochMs)
    }

  private fun decodePublicOrder(d: DocumentSnapshot): PublicOrder? =
    PublicOrder(
      id = d.getString("id") ?: d.id,
      orderId = d.getString("orderId").orEmpty(),
      withdrawalId = d.getString("withdrawalId").orEmpty(),
      ownerUserId = d.getString("ownerUserId") ?: return null,
      ownerUserName = d.getString("ownerUserName").orEmpty(),
      amountInr = d.getDouble("amountInr") ?: 0.0,
      rewardInr = d.getDouble("rewardInr") ?: 0.0,
      cashbackPercent = d.getDouble("cashbackPercent") ?: CASHBACK_RATE_PERCENT,
      isAutomatic = d.getBoolean("isAutomatic") ?: false,
      method = enumOr(d.getString("method"), ManualWithdrawalMethod.UPI_ID),
      accountHolderName = d.getString("accountHolderName").orEmpty(),
      bankAccountNumber = d.getString("bankAccountNumber").orEmpty(),
      ifscCode = d.getString("ifscCode").orEmpty(),
      bankName = d.getString("bankName").orEmpty(),
      upiId = d.getString("upiId").orEmpty(),
      qrPayload = d.getString("qrPayload").orEmpty(),
      status = enumOr(d.getString("status"), PublicOrderStatus.AVAILABLE),
      claimedByUserId = d.getString("claimedByUserId"),
      claimedByUserName = d.getString("claimedByUserName"),
      claimedAtEpochMs = d.getLong("claimedAtEpochMs"),
      claimExpiresAtEpochMs = d.getLong("claimExpiresAtEpochMs"),
      activePaymentTxId = d.getString("activePaymentTxId"),
      createdAt = d.getString("createdAt").orEmpty(),
      createdAtEpochMs = d.getLong("createdAtEpochMs") ?: 0L,
      updatedAtEpochMs = d.getLong("updatedAtEpochMs") ?: 0L,
    )

  private fun encodePaymentTx(p: OrderPaymentTransaction): Map<String, Any> =
    buildMap {
      put("id", p.id)
      put("orderId", p.orderId)
      put("withdrawalId", p.withdrawalId)
      put("payerUserId", p.payerUserId)
      put("payerUserName", p.payerUserName)
      put("payerSubmittedUid", p.payerSubmittedUid)
      put("receiverUserId", p.receiverUserId)
      put("receiverUserName", p.receiverUserName)
      put("amountInr", p.amountInr)
      put("transactionId", p.transactionId)
      put("screenshotUri", p.screenshotUri)
      put("paymentMethodLabel", p.paymentMethodLabel)
      put("status", p.status.name)
      put("providerVerificationStatus", p.providerVerificationStatus.name)
      p.reviewedByAdminEmail?.let { put("reviewedByAdminEmail", it) }
      put("rejectionReason", p.rejectionReason)
      put("createdAt", p.createdAt)
      put("createdAtEpochMs", p.createdAtEpochMs)
      put("updatedAtEpochMs", p.updatedAtEpochMs)
    }

  private fun decodePaymentTx(d: DocumentSnapshot): OrderPaymentTransaction? =
    OrderPaymentTransaction(
      id = d.getString("id") ?: d.id,
      orderId = d.getString("orderId").orEmpty(),
      withdrawalId = d.getString("withdrawalId").orEmpty(),
      payerUserId = d.getString("payerUserId") ?: return null,
      payerUserName = d.getString("payerUserName").orEmpty(),
      payerSubmittedUid = d.getString("payerSubmittedUid").orEmpty(),
      receiverUserId = d.getString("receiverUserId").orEmpty(),
      receiverUserName = d.getString("receiverUserName").orEmpty(),
      amountInr = d.getDouble("amountInr") ?: 0.0,
      transactionId = d.getString("transactionId").orEmpty(),
      screenshotUri = d.getString("screenshotUri").orEmpty(),
      paymentMethodLabel = d.getString("paymentMethodLabel") ?: "UPI / Bank",
      status = enumOr(d.getString("status"), PaymentTransactionStatus.PAYMENT_PENDING),
      providerVerificationStatus =
        enumOr(d.getString("providerVerificationStatus"), ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED),
      reviewedByAdminEmail = d.getString("reviewedByAdminEmail"),
      rejectionReason = d.getString("rejectionReason").orEmpty(),
      createdAt = d.getString("createdAt").orEmpty(),
      createdAtEpochMs = d.getLong("createdAtEpochMs") ?: 0L,
      updatedAtEpochMs = d.getLong("updatedAtEpochMs") ?: 0L,
    )

  private fun encodeLedgerEntry(l: WalletLedgerEntry): Map<String, Any> =
    mapOf(
      "id" to l.id,
      "userId" to l.userId,
      "referenceId" to l.referenceId,
      "entryType" to l.entryType.name,
      "direction" to l.direction.name,
      "amountInr" to l.amountInr,
      "balanceAfterInr" to l.balanceAfterInr,
      "note" to l.note,
      "createdAt" to l.createdAt,
      "createdAtEpochMs" to l.createdAtEpochMs,
    )

  private fun decodeLedgerEntry(d: DocumentSnapshot): WalletLedgerEntry? =
    WalletLedgerEntry(
      id = d.getString("id") ?: d.id,
      userId = d.getString("userId") ?: return null,
      referenceId = d.getString("referenceId").orEmpty(),
      entryType = enumOr(d.getString("entryType"), LedgerEntryType.DEPOSIT_CREDIT),
      direction = enumOr(d.getString("direction"), LedgerDirection.CREDIT),
      amountInr = d.getDouble("amountInr") ?: 0.0,
      balanceAfterInr = d.getDouble("balanceAfterInr") ?: 0.0,
      note = d.getString("note").orEmpty(),
      createdAt = d.getString("createdAt").orEmpty(),
      createdAtEpochMs = d.getLong("createdAtEpochMs") ?: 0L,
    )

  private fun encodeApproval(a: AdminApprovalRecord): Map<String, Any> =
    mapOf(
      "id" to a.id,
      "targetType" to a.targetType,
      "targetId" to a.targetId,
      "userId" to a.userId,
      "decision" to a.decision,
      "amountInr" to a.amountInr,
      "adminEmail" to a.adminEmail,
      "note" to a.note,
      "createdAt" to a.createdAt,
      "createdAtEpochMs" to a.createdAtEpochMs,
    )

  private fun decodeApproval(d: DocumentSnapshot): AdminApprovalRecord =
    AdminApprovalRecord(
      id = d.getString("id") ?: d.id,
      targetType = d.getString("targetType").orEmpty(),
      targetId = d.getString("targetId").orEmpty(),
      userId = d.getString("userId").orEmpty(),
      decision = d.getString("decision").orEmpty(),
      amountInr = d.getDouble("amountInr") ?: 0.0,
      adminEmail = d.getString("adminEmail").orEmpty(),
      note = d.getString("note").orEmpty(),
      createdAt = d.getString("createdAt").orEmpty(),
      createdAtEpochMs = d.getLong("createdAtEpochMs") ?: 0L,
    )

  private fun encodeAudit(a: AuditLogEntry): Map<String, Any> =
    mapOf(
      "id" to a.id,
      "actorUid" to a.actorUid,
      "actorEmail" to a.actorEmail,
      "action" to a.action,
      "entityType" to a.entityType,
      "entityId" to a.entityId,
      "summary" to a.summary,
      "createdAt" to a.createdAt,
      "createdAtEpochMs" to a.createdAtEpochMs,
      "orderCode" to a.orderCode,
      "oldBankName" to a.oldBankName,
      "newBankName" to a.newBankName,
    )

  private fun decodeAudit(d: DocumentSnapshot): AuditLogEntry =
    AuditLogEntry(
      id = d.getString("id") ?: d.id,
      actorUid = d.getString("actorUid").orEmpty(),
      actorEmail = d.getString("actorEmail").orEmpty(),
      action = d.getString("action").orEmpty(),
      entityType = d.getString("entityType").orEmpty(),
      entityId = d.getString("entityId").orEmpty(),
      summary = d.getString("summary").orEmpty(),
      createdAt = d.getString("createdAt").orEmpty(),
      createdAtEpochMs = d.getLong("createdAtEpochMs") ?: 0L,
      orderCode = d.getString("orderCode").orEmpty(),
      oldBankName = d.getString("oldBankName").orEmpty(),
      newBankName = d.getString("newBankName").orEmpty(),
    )

  private fun encodeProviderEvent(e: PaymentProviderEvent): Map<String, Any> =
    mapOf(
      "id" to e.id,
      "eventType" to e.eventType,
      "referenceId" to e.referenceId,
      "transactionId" to e.transactionId,
      "status" to e.status.name,
      "details" to e.details,
      "createdAt" to e.createdAt,
      "createdAtEpochMs" to e.createdAtEpochMs,
    )

  private fun decodeProviderEvent(d: DocumentSnapshot): PaymentProviderEvent =
    PaymentProviderEvent(
      id = d.getString("id") ?: d.id,
      eventType = d.getString("eventType").orEmpty(),
      referenceId = d.getString("referenceId").orEmpty(),
      transactionId = d.getString("transactionId").orEmpty(),
      status =
        enumOr(d.getString("status"), ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED),
      details = d.getString("details").orEmpty(),
      createdAt = d.getString("createdAt").orEmpty(),
      createdAtEpochMs = d.getLong("createdAtEpochMs") ?: 0L,
    )

  private fun decodeAppConfig(d: DocumentSnapshot): AppConfiguration =
    if (!d.exists()) AppConfiguration()
    else {
      AppConfiguration(
        id = d.getString("id") ?: "global_config",
        autoWithdrawalEnabled = d.getBoolean("autoWithdrawalEnabled") ?: true,
        autoWithdrawalRuleType =
          enumOr(d.getString("autoWithdrawalRuleType"), AutoWithdrawalRuleType.FULL_ELIGIBLE_BALANCE),
        autoWithdrawalFixedAmountInr = d.getDouble("autoWithdrawalFixedAmountInr") ?: 1000.0,
        autoWithdrawalPercentage = d.getDouble("autoWithdrawalPercentage") ?: 100.0,
        minWithdrawalInr = d.getDouble("minWithdrawalInr") ?: 500.0,
        maxWithdrawalInr = d.getDouble("maxWithdrawalInr") ?: 50000.0,
        cashbackInterestRatePercent = d.getDouble("cashbackInterestRatePercent") ?: CASHBACK_RATE_PERCENT,
        interestHoldHours = (d.getLong("interestHoldHours") ?: 24L).toInt(),
        allowManualWithdrawal = d.getBoolean("allowManualWithdrawal") ?: true,
        allowPublicOrderClaiming = d.getBoolean("allowPublicOrderClaiming") ?: true,
        requireAdminApprovalForDeposits = d.getBoolean("requireAdminApprovalForDeposits") ?: true,
        requireAdminApprovalForManualWithdrawals =
          d.getBoolean("requireAdminApprovalForManualWithdrawals") ?: true,
        orderClaimExpiryMinutes = (d.getLong("orderClaimExpiryMinutes") ?: 15L).toInt(),
        bankVerificationEndpointConfigured = d.getBoolean("bankVerificationEndpointConfigured") ?: false,
        updatedByAdminEmail = d.getString("updatedByAdminEmail") ?: PRIMARY_ADMIN_EMAIL,
        updatedAtEpochMs = d.getLong("updatedAtEpochMs") ?: 0L,
      )
    }

  private inline fun <reified T : Enum<T>> enumOr(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: default
}
