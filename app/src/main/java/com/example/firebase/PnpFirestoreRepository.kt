package com.example.firebase

import android.content.Context
import com.example.R
import com.example.data.AccountSnapshot
import com.example.model.CurrencyType
import com.example.model.DemoOrder
import com.example.model.DemoTransaction
import com.example.model.OrderStatus
import com.example.model.TxStatus
import com.example.model.UpiAccount
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtNetwork
import com.example.model.WithdrawalRecord
import com.example.model.WithdrawalStatusStage
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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

sealed interface FirestoreSyncState<out T> {
  data object Loading : FirestoreSyncState<Nothing>
  data class Success<T>(val data: T) : FirestoreSyncState<T>
  data class Error(val message: String) : FirestoreSyncState<Nothing>
}

class PnpFirestoreRepository(private val db: FirebaseFirestore) {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val auth
    get() = Firebase.auth

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  private fun userDocRef(uid: String) = db.collection("users").document(uid)

  private fun ordersCol(uid: String) = userDocRef(uid).collection("orders")

  private fun usdtDepositsCol(uid: String) = userDocRef(uid).collection("usdtDeposits")

  private fun withdrawalsCol(uid: String) = userDocRef(uid).collection("withdrawals")

  private fun transactionsCol(uid: String) = userDocRef(uid).collection("transactions")

  private fun upiAccountsCol(uid: String) = userDocRef(uid).collection("upiAccounts")

  fun observeUserAccount(expectedUid: String): Flow<FirestoreSyncState<FirestoreUserAccount?>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    val path = "users/$uid"
    emitAll(
      userDocRef(uid)
        .snapshots()
        .map<DocumentSnapshot, FirestoreSyncState<FirestoreUserAccount?>> { snap ->
          val account =
            if (snap.exists()) {
              snap.toObject(
                FirestoreUserAccount::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
            } else {
              null
            }
          FirestoreSyncState.Success(account)
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          emit(
            FirestoreSyncState.Error(
              (firestoreError ?: error).localizedMessage ?: "Failed to sync account"
            )
          )
        }
    )
  }

  fun observeOrders(expectedUid: String): Flow<List<DemoOrder>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    val path = "users/$uid/orders"
    emitAll(
      ordersCol(uid)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreOrder::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw (firestoreError ?: error)
        }
    )
  }

  fun observeUsdtDeposits(expectedUid: String): Flow<List<UsdtDepositRecord>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    val path = "users/$uid/usdtDeposits"
    emitAll(
      usdtDepositsCol(uid)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreUsdtDeposit::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw (firestoreError ?: error)
        }
    )
  }

  fun observeWithdrawals(expectedUid: String): Flow<List<WithdrawalRecord>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    val path = "users/$uid/withdrawals"
    emitAll(
      withdrawalsCol(uid)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreWithdrawal::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw (firestoreError ?: error)
        }
    )
  }

  fun observeTransactions(expectedUid: String): Flow<List<DemoTransaction>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    val path = "users/$uid/transactions"
    emitAll(
      transactionsCol(uid)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreTransaction::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw (firestoreError ?: error)
        }
    )
  }

  fun observeUpiAccounts(expectedUid: String): Flow<List<UpiAccount>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    val path = "users/$uid/upiAccounts"
    emitAll(
      upiAccountsCol(uid)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreUpiAccount::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw (firestoreError ?: error)
        }
    )
  }

  suspend fun ensureUserAccountInitialized(
    snapshot: AccountSnapshot,
    email: String?,
  ): Result<FirestoreUserAccount> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val ref = userDocRef(uid)
      docPath = ref.path
      val existing = ref.get().await()
      if (existing.exists()) {
        val loaded =
          existing.toObject(
            FirestoreUserAccount::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          ) ?: FirestoreUserAccount(uid = uid, displayName = snapshot.profile.displayName)
        return Result.success(loaded)
      }

      val model =
        FirestoreUserAccount(
          uid = uid,
          displayName = snapshot.profile.displayName.trim().take(80).ifEmpty { "PNP Member" },
          email = email?.trim()?.take(160),
          mobileNumber = snapshot.normalizedMobile.trim().take(32).takeIf { it.isNotEmpty() },
          pnpAccountId = snapshot.userId.trim().take(64).ifEmpty { "PNP849201" },
          tierLabel = snapshot.profile.tierLabel,
          invitationCode = snapshot.profile.invitationCode,
          invitationLink = snapshot.profile.invitationLink,
          payoutWallet = snapshot.profile.payoutWallet,
          payoutAccount = snapshot.profile.payoutAccount,
          payoutUpi = snapshot.profile.payoutUpi,
          avatarPath = snapshot.profile.avatarPath,
          preferredCurrency = snapshot.preferredCurrency.name,
          selectedUsdtNetwork = snapshot.selectedUsdtNetwork.name,
          scoreTier = snapshot.scoreTier,
          scoreConversionRate = snapshot.scoreConversionRate.coerceAtLeast(0.01),
          balanceInr = snapshot.previewBalanceInr,
          balanceUsdt = snapshot.previewBalanceUsdt,
          previewRewardInr = snapshot.previewRewardInr,
          actualPayableRewardInr = snapshot.actualPayableRewardInr,
          previewPendingInr = snapshot.previewPendingInr,
          currentScore = snapshot.currentScore,
          redeemedPoints = snapshot.redeemedPoints,
          coins = snapshot.coins,
          redeemedCoins = snapshot.redeemedCoins,
          totalDepositsInr = snapshot.totalDepositsInr,
          totalRedemptionsInr = snapshot.totalRedemptionsInr,
          totalPurchasesInr = snapshot.totalPurchasesInr,
          lifetimeAddingInr = snapshot.lifetimeAddingInr,
          dailyAddingInr = snapshot.dailyAddingInr,
          claimedDailyReward = snapshot.claimedDailyReward,
          claimedLifetimeRewards = snapshot.claimedLifetimeRewards.toList().take(20),
        )

      val batch = db.batch()
      batch.set(ref, model.toCreateMap())
      snapshot.orders.forEach { order ->
        val orderId = sanitizeFirestoreDocId(order.orderCode)
        batch.set(ordersCol(uid).document(orderId), FirestoreOrder.toCreateMap(uid, order))
      }
      snapshot.transactions.forEach { tx ->
        val txId = sanitizeFirestoreDocId(tx.id.ifBlank { tx.orderCode })
        batch.set(transactionsCol(uid).document(txId), FirestoreTransaction.toCreateMap(uid, tx))
      }
      batch.commit().await()
      Result.success(model)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateUserPreferencesAndProfile(
    preferredCurrency: CurrencyType,
    selectedUsdtNetwork: UsdtNetwork,
    scoreTier: String,
    scoreConversionRate: Double,
    avatarPath: String? = null,
    includeAvatar: Boolean = false,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val ref = userDocRef(uid)
      docPath = ref.path
      val updates =
        linkedMapOf<String, Any>(
          "preferredCurrency" to preferredCurrency.name,
          "selectedUsdtNetwork" to selectedUsdtNetwork.name,
          "scoreTier" to scoreTier.trim().take(64),
          "scoreConversionRate" to scoreConversionRate.coerceAtLeast(0.01),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (includeAvatar) {
        if (!avatarPath.isNullOrBlank()) {
          updates["avatarPath"] = avatarPath.trim().take(512)
        } else {
          updates["avatarPath"] = FieldValue.delete()
        }
      }
      ref.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun syncLedgerCounters(
    balanceInr: Double,
    balanceUsdt: Double,
    previewRewardInr: Double,
    actualPayableRewardInr: Double,
    previewPendingInr: Double,
    currentScore: Double,
    redeemedPoints: Double,
    coins: Double,
    redeemedCoins: Double,
    totalDepositsInr: Double,
    totalRedemptionsInr: Double,
    totalPurchasesInr: Double,
    lifetimeAddingInr: Double,
    dailyAddingInr: Double,
    claimedDailyReward: Boolean,
    claimedLifetimeRewards: Set<String>,
    preferredCurrency: CurrencyType,
    selectedUsdtNetwork: UsdtNetwork,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val ref = userDocRef(uid)
      docPath = ref.path
      val updates =
        mapOf<String, Any>(
          "balanceInr" to balanceInr.coerceAtLeast(0.0),
          "balanceUsdt" to balanceUsdt.coerceAtLeast(0.0),
          "previewRewardInr" to previewRewardInr.coerceAtLeast(0.0),
          "actualPayableRewardInr" to actualPayableRewardInr.coerceAtLeast(0.0),
          "previewPendingInr" to previewPendingInr.coerceAtLeast(0.0),
          "currentScore" to currentScore.coerceAtLeast(0.0),
          "redeemedPoints" to redeemedPoints.coerceAtLeast(0.0),
          "coins" to coins.coerceAtLeast(0.0),
          "redeemedCoins" to redeemedCoins.coerceAtLeast(0.0),
          "totalDepositsInr" to totalDepositsInr.coerceAtLeast(0.0),
          "totalRedemptionsInr" to totalRedemptionsInr.coerceAtLeast(0.0),
          "totalPurchasesInr" to totalPurchasesInr.coerceAtLeast(0.0),
          "lifetimeAddingInr" to lifetimeAddingInr.coerceAtLeast(0.0),
          "dailyAddingInr" to dailyAddingInr.coerceAtLeast(0.0),
          "claimedDailyReward" to claimedDailyReward,
          "claimedLifetimeRewards" to claimedLifetimeRewards.toList().take(20),
          "preferredCurrency" to preferredCurrency.name,
          "selectedUsdtNetwork" to selectedUsdtNetwork.name,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ref.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createOrder(order: DemoOrder): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(order.orderCode)
      val ref = ordersCol(uid).document(docId)
      docPath = ref.path
      ref.set(FirestoreOrder.toCreateMap(uid, order)).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateOrderReceiptAndStatus(
    orderCode: String,
    voucherUri: String?,
    hasSampleVoucher: Boolean,
    status: OrderStatus,
    expirySecondsRemaining: Int,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/$orderCode"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(orderCode)
      val ref = ordersCol(uid).document(docId)
      docPath = ref.path
      val updates =
        linkedMapOf<String, Any>(
          "hasSampleVoucher" to hasSampleVoucher,
          "status" to status.name,
          "expirySecondsRemaining" to expirySecondsRemaining.coerceAtLeast(0),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (!voucherUri.isNullOrBlank()) {
        updates["voucherUri"] = voucherUri.take(512)
      }
      ref.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateOrderPaymentDetails(
    orderCode: String,
    payeeAccount: String,
    payeeName: String,
    ifscCode: String,
    payoutWallet: String,
    payoutAccount: String,
    payoutUpi: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/$orderCode"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(orderCode)
      val ref = ordersCol(uid).document(docId)
      docPath = ref.path
      ref.update(
        mapOf(
          "payeeAccount" to payeeAccount.take(64),
          "payeeName" to payeeName.take(80),
          "ifscCode" to ifscCode.take(32),
          "payoutWallet" to payoutWallet.take(128),
          "payoutAccount" to payoutAccount.take(64),
          "payoutUpi" to payoutUpi.take(128),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun cancelOrder(orderCode: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/$orderCode"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(orderCode)
      val ref = ordersCol(uid).document(docId)
      docPath = ref.path
      ref.update(
        mapOf(
          "status" to OrderStatus.CANCELLED.name,
          "expirySecondsRemaining" to 0,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createUsdtDeposit(record: UsdtDepositRecord): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/usdtDeposits"
    return try {
      val uid = requireUserId()
      require(record.requestedAmountUsdt in 10.0..1000.0) {
        "USDT deposit must be between $10 and $1,000"
      }
      val docId = sanitizeFirestoreDocId(record.id.ifBlank { record.orderCode })
      val ref = usdtDepositsCol(uid).document(docId)
      docPath = ref.path
      ref.set(FirestoreUsdtDeposit.toCreateMap(uid, record)).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateUsdtDepositProof(
    depositId: String,
    txHash: String?,
    screenshotUri: String?,
    verificationMessage: String,
    reviewStartedAtEpochMs: Long?,
    reviewExpiresAtEpochMs: Long?,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/usdtDeposits/$depositId"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(depositId)
      val ref = usdtDepositsCol(uid).document(docId)
      docPath = ref.path
      val updates =
        linkedMapOf<String, Any>(
          "awaitingPayment" to false,
          "status" to TxStatus.PENDING.name,
          "verificationMessage" to verificationMessage.take(400),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (!txHash.isNullOrBlank()) updates["txHash"] = txHash.take(128)
      if (!screenshotUri.isNullOrBlank()) updates["screenshotUri"] = screenshotUri.take(512)
      if (reviewStartedAtEpochMs != null && reviewStartedAtEpochMs >= 0L) {
        updates["reviewStartedAtEpochMs"] = reviewStartedAtEpochMs
      }
      if (reviewExpiresAtEpochMs != null && reviewExpiresAtEpochMs >= 0L) {
        updates["reviewExpiresAtEpochMs"] = reviewExpiresAtEpochMs
      }
      ref.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun completeOrFailUsdtDeposit(
    depositId: String,
    status: TxStatus,
    verifiedAmountUsdt: Double?,
    creditedToBalance: Boolean,
    verificationMessage: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/usdtDeposits/$depositId"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(depositId)
      val ref = usdtDepositsCol(uid).document(docId)
      docPath = ref.path
      val updates =
        linkedMapOf<String, Any>(
          "status" to status.name,
          "creditedToBalance" to creditedToBalance,
          "awaitingPayment" to false,
          "verificationMessage" to verificationMessage.take(400),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (verifiedAmountUsdt != null && verifiedAmountUsdt >= 0.0) {
        updates["verifiedAmountUsdt"] = verifiedAmountUsdt
      }
      ref.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createWithdrawal(record: WithdrawalRecord): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/withdrawals"
    return try {
      val uid = requireUserId()
      require(record.amount > 0.0 && record.destination.isNotBlank()) {
        "Withdrawal amount and destination are required"
      }
      val docId = sanitizeFirestoreDocId(record.id.ifBlank { record.requestId })
      val ref = withdrawalsCol(uid).document(docId)
      docPath = ref.path
      ref.set(FirestoreWithdrawal.toCreateMap(uid, record)).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateWithdrawalStage(
    withdrawalId: String,
    status: WithdrawalStatusStage,
    statusMessage: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/withdrawals/$withdrawalId"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(withdrawalId)
      val ref = withdrawalsCol(uid).document(docId)
      docPath = ref.path
      ref.update(
        mapOf(
          "status" to status.name,
          "statusMessage" to statusMessage.take(300),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createTransaction(tx: DemoTransaction): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(tx.id.ifBlank { tx.orderCode })
      val ref = transactionsCol(uid).document(docId)
      docPath = ref.path
      ref.set(FirestoreTransaction.toCreateMap(uid, tx)).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateTransactionStatusAndTitle(
    txId: String,
    status: TxStatus,
    title: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/transactions/$txId"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(txId)
      val ref = transactionsCol(uid).document(docId)
      docPath = ref.path
      ref.update(
        mapOf(
          "status" to status.name,
          "title" to title.trim().take(120).ifEmpty { "PNP Transaction" },
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun saveUpiAccount(account: UpiAccount): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/upiAccounts"
    return try {
      val uid = requireUserId()
      require(account.upiId.trim().length in 3..100) { "UPI ID must be 3-100 characters" }
      val docId = sanitizeFirestoreDocId(account.id.ifBlank { account.upiId })
      val ref = upiAccountsCol(uid).document(docId)
      docPath = ref.path
      ref.set(FirestoreUpiAccount.toCreateMap(uid, account)).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteUpiAccount(upiAccountId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/upiAccounts/$upiAccountId"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(upiAccountId)
      val ref = upiAccountsCol(uid).document(docId)
      docPath = ref.path
      ref.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }
}
