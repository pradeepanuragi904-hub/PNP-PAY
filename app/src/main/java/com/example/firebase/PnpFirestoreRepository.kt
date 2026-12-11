package com.example.firebase

import android.content.Context
import com.example.R
import com.example.data.AccountSnapshot
import com.example.model.AdminOrderSearchResult
import com.example.model.CurrencyType
import com.example.model.DemoOrder
import com.example.model.DemoTransaction
import com.example.model.InviteCodeGenerator
import com.example.model.NEW_USER_REGISTRATION_CASHBACK_INR
import com.example.model.OrderIdGenerator
import com.example.model.OrderStatus
import com.example.model.OrderStatusHistoryEntry
import com.example.model.PUBLIC_INVITATION_LINK
import com.example.model.REGISTRATION_CASHBACK_TITLE
import com.example.model.RewardHistoryRecord
import com.example.model.TransactionTab
import com.example.model.TxStatus
import com.example.model.UpiAccount
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtDepositStage
import com.example.model.UsdtNetwork
import com.example.model.UserUsdtWallet
import com.example.model.WithdrawalRecord
import com.example.model.WithdrawalStatusStage
import com.example.model.convertInrToUsdt
import com.example.model.deduplicateTransactionsByOrderCode
import com.example.model.isValidUsdtWithdrawalAddress
import com.example.model.normalizeInvitationLink
import com.example.model.normalizeReferralCode
import com.example.model.registrationCashbackOrderCode
import com.example.model.registrationCashbackTxId
import com.example.data.AuthCrypto
import com.example.data.PnpJson
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface FirestoreSyncState<out T> {
  data object Loading : FirestoreSyncState<Nothing>
  data class Success<T>(val data: T) : FirestoreSyncState<T>
  data class Error(val message: String) : FirestoreSyncState<Nothing>
}

class AccountRecoveryNotFoundException(message: String) : IllegalStateException(message)

class AccountRecoveryUnavailableException(
  message: String,
  cause: Throwable? = null,
) : IllegalStateException(message, cause)

data class LinkedSubcollectionHistory(
  val orders: List<DemoOrder> = emptyList(),
  val usdtDeposits: List<UsdtDepositRecord> = emptyList(),
  val withdrawals: List<WithdrawalRecord> = emptyList(),
  val transactions: List<DemoTransaction> = emptyList(),
  val upiAccounts: List<UpiAccount> = emptyList(),
  val usdtWallets: List<UserUsdtWallet> = emptyList(),
)

open class PnpFirestoreRepository(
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

  protected open fun currentAuthenticatedUid(): String? = auth.currentUser?.uid

  private fun requireUserId(): String {
    return currentAuthenticatedUid()
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  private fun userDocRef(uid: String) = db.collection("users").document(uid)

  private fun ordersCol(uid: String) = userDocRef(uid).collection("orders")

  private fun usdtDepositsCol(uid: String) = userDocRef(uid).collection("usdtDeposits")

  private fun withdrawalsCol(uid: String) = userDocRef(uid).collection("withdrawals")

  private fun transactionsCol(uid: String) = userDocRef(uid).collection("transactions")

  private fun upiAccountsCol(uid: String) = userDocRef(uid).collection("upiAccounts")

  private fun usdtWalletsCol(uid: String) = userDocRef(uid).collection("usdtWallets")

  private fun registrationCashbacksCol() = db.collection("registrationCashbacks")

  private fun orderIdsCol() = db.collection("orderIds")

  private fun orderRecordsCol() = db.collection("orderRecords")

  private fun rewardHistoryCol() = db.collection("rewardHistory")

  private fun customBanksCol() = db.collection("customBanks")

  private fun auditLogsCol() = db.collection("auditLogs")

  private fun identityLinksCol() = db.collection("identityLinks")

  open fun observeUserAccount(expectedUid: String): Flow<FirestoreSyncState<FirestoreUserAccount?>> = flow {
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

  open fun observeOrders(expectedUid: String): Flow<List<DemoOrder>> = flow {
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

  open fun observeUsdtDeposits(expectedUid: String): Flow<List<UsdtDepositRecord>> = flow {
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

  open fun observeWithdrawals(expectedUid: String): Flow<List<WithdrawalRecord>> = flow {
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

  open fun observeTransactions(expectedUid: String): Flow<List<DemoTransaction>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    val path = "users/$uid/transactions"
    emitAll(
      transactionsCol(uid)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snap ->
          deduplicateTransactionsByOrderCode(
            snap
              .toObjects(
                FirestoreTransaction::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
              )
              .map { it.toDomain() }
          )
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

  open fun observeUpiAccounts(expectedUid: String): Flow<List<UpiAccount>> = flow {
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

  open suspend fun fetchExistingUserAccount(expectedUid: String): Result<FirestoreUserAccount?> {
    val cleanUid = expectedUid.trim()
    if (cleanUid.isEmpty()) return Result.success(null)
    val ref = userDocRef(cleanUid)
    return try {
      val uid = requireUserId()
      require(uid == cleanUid) { "Authenticated UID mismatch" }
      val snap = ref.get().await()
      if (!snap.exists()) {
        Result.success(null)
      } else {
        Result.success(
          snap.toObject(
            FirestoreUserAccount::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        )
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, ref.path)
      Result.failure(e)
    }
  }

  open suspend fun ensureUserAccountInitialized(
    snapshot: AccountSnapshot,
    email: String?,
  ): Result<FirestoreUserAccount> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val ref = userDocRef(uid)
      val cashbackRef = registrationCashbacksCol().document(uid)
      docPath = ref.path
      val nowMs = System.currentTimeMillis()
      val dateLabel =
        java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
          .format(java.util.Date(nowMs))

      val resultAccount =
        db.runTransaction { tx ->
          val existingUserSnap = tx.get(ref)
          val existingCashbackSnap = tx.get(cashbackRef)
          val regRewardTxId = sanitizeFirestoreDocId("reward_reg_cb_$uid")
          val regRewardRef = rewardHistoryCol().document(regRewardTxId)
          val existingRegRewardSnap = tx.get(regRewardRef)
          if (existingUserSnap.exists()) {
            return@runTransaction existingUserSnap.toObject(
              FirestoreUserAccount::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: FirestoreUserAccount(uid = uid, displayName = snapshot.profile.displayName)
          }

          val eligibleForCashback = !existingCashbackSnap.exists()
          val creditInr = if (eligibleForCashback) NEW_USER_REGISTRATION_CASHBACK_INR else 0.0
          val creditUsdt = if (eligibleForCashback) convertInrToUsdt(creditInr) else 0.0
          val cashbackTxId = sanitizeFirestoreDocId(registrationCashbackTxId(uid))
          val cashbackOrderCode = registrationCashbackOrderCode(uid)

          val resolvedPnpAccountId =
            snapshot.profile.userId
              .trim()
              .takeIf { it.isNotEmpty() && it != uid && it.startsWith("PNP", ignoreCase = true) }
              ?: snapshot.userId
                .trim()
                .takeIf { it.isNotEmpty() && it != uid && it.startsWith("PNP", ignoreCase = true) }
              ?: AuthCrypto.generatePermanentUserId()

          val model =
            FirestoreUserAccount(
              uid = uid,
              displayName = snapshot.profile.displayName.trim().take(80).ifEmpty { "PNP Member" },
              email = email?.trim()?.take(160),
              mobileNumber = snapshot.normalizedMobile.trim().take(32).takeIf { it.isNotEmpty() },
              pnpAccountId = resolvedPnpAccountId.take(64),
              linkedUids = listOf(uid),
              tierLabel = snapshot.profile.tierLabel,
              invitationCode =
                snapshot.profile.invitationCode
                  .trim()
                  .takeIf { it.isNotEmpty() && !it.equals("PNP-8492-INV", ignoreCase = true) }
                  ?: InviteCodeGenerator.generateUniqueInviteCode(),
              invitationLink = normalizeInvitationLink(snapshot.profile.invitationLink),
              payoutWallet = snapshot.profile.payoutWallet,
              payoutAccount = snapshot.profile.payoutAccount,
              payoutUpi = snapshot.profile.payoutUpi,
              avatarPath = snapshot.profile.avatarPath,
              preferredCurrency = snapshot.preferredCurrency.name,
              selectedUsdtNetwork = snapshot.selectedUsdtNetwork.name,
              scoreTier = snapshot.scoreTier,
              scoreConversionRate = snapshot.scoreConversionRate.coerceAtLeast(0.01),
              balanceInr = creditInr,
              balanceUsdt = creditUsdt,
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
              registrationCashbackCredited = eligibleForCashback,
            )

          tx.set(ref, model.toCreateMap())

          if (eligibleForCashback) {
            val cbTx =
              DemoTransaction(
                id = cashbackTxId,
                orderCode = cashbackOrderCode,
                title = REGISTRATION_CASHBACK_TITLE,
                tab = TransactionTab.RECEIVE,
                currency = CurrencyType.INR,
                amount = creditInr,
                rewardAmount = 0.0,
                date = dateLabel,
                status = TxStatus.SUCCESS,
                createdAtEpochMs = nowMs,
                isCashbackOrder = false,
              )
            tx.set(transactionsCol(uid).document(cashbackTxId), FirestoreTransaction.toCreateMap(uid, cbTx))
            tx.set(
              cashbackRef,
              FirestoreRegistrationCashback.toCreateMap(
                uid = uid,
                amountInr = creditInr,
                amountUsdt = creditUsdt,
                transactionId = cashbackTxId,
                orderCode = cashbackOrderCode,
                note = "$REGISTRATION_CASHBACK_TITLE (₹200)",
              ),
            )
            if (!existingRegRewardSnap.exists()) {
              tx.set(
                regRewardRef,
                FirestoreRewardHistory.toCreateMap(
                  RewardHistoryRecord(
                    id = regRewardTxId,
                    rewardTxId = regRewardTxId,
                    userId = uid,
                    userName = model.displayName,
                    amountInr = creditInr,
                    rewardDateTime = dateLabel,
                    createdAtEpochMs = nowMs,
                    rewardType = "Registration Cashback",
                    status = "Credited",
                    note = "$REGISTRATION_CASHBACK_TITLE (₹200)",
                  )
                ),
              )
            }
          }

          snapshot.orders.forEach { order ->
            val orderId = sanitizeFirestoreDocId(order.orderCode)
            tx.set(ordersCol(uid).document(orderId), FirestoreOrder.toCreateMap(uid, order))
          }
          snapshot.transactions.forEach { item ->
            val txId = sanitizeFirestoreDocId(item.id.ifBlank { item.orderCode })
            if (!eligibleForCashback || txId != cashbackTxId) {
              tx.set(transactionsCol(uid).document(txId), FirestoreTransaction.toCreateMap(uid, item))
            }
          }
          model
        }.await()

      Result.success(resultAccount)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  protected sealed interface UserDocLookupOutcome {
    data class Found(val account: FirestoreUserAccount) : UserDocLookupOutcome
    data object NotFound : UserDocLookupOutcome
    data object PermissionDenied : UserDocLookupOutcome
    data class Unavailable(val cause: Exception) : UserDocLookupOutcome
  }

  protected sealed interface IdentityLinkLookupOutcome {
    data class Found(val link: FirestoreIdentityLink) : IdentityLinkLookupOutcome
    data object NotFound : IdentityLinkLookupOutcome
    data class Unavailable(val cause: Exception) : IdentityLinkLookupOutcome
  }

  protected sealed interface RemoteRecoverIdentityOutcome {
    data object NotConfigured : RemoteRecoverIdentityOutcome
    data object NotFound : RemoteRecoverIdentityOutcome
    data class Found(
      val primaryUid: String,
      val pnpAccountId: String? = null,
    ) : RemoteRecoverIdentityOutcome
    data class Conflict(val message: String) : RemoteRecoverIdentityOutcome
    data class Unavailable(val message: String, val cause: Throwable? = null) : RemoteRecoverIdentityOutcome
  }

  private fun isTransientFirestoreFailure(error: Exception): Boolean {
    val fsErr =
      generateSequence<Throwable>(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
        ?: return false
    return when (fsErr.code) {
      FirebaseFirestoreException.Code.UNAVAILABLE,
      FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
      FirebaseFirestoreException.Code.ABORTED,
      FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED,
      FirebaseFirestoreException.Code.INTERNAL,
      FirebaseFirestoreException.Code.UNKNOWN -> true
      else -> false
    }
  }

  private fun isPermissionDeniedFirestoreFailure(error: Exception): Boolean {
    val fsErr =
      generateSequence<Throwable>(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
        ?: return false
    return fsErr.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
  }

  protected open suspend fun fetchUserAccountDocForRecovery(targetUid: String): UserDocLookupOutcome {
    val cleanUid = targetUid.trim()
    if (cleanUid.isEmpty()) return UserDocLookupOutcome.NotFound
    return try {
      val snap = userDocRef(cleanUid).get().await()
      if (!snap.exists()) {
        UserDocLookupOutcome.NotFound
      } else {
        val parsed =
          snap.toObject(
            FirestoreUserAccount::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        if (parsed != null) {
          UserDocLookupOutcome.Found(parsed.copy(uid = parsed.uid.ifBlank { cleanUid }))
        } else {
          UserDocLookupOutcome.NotFound
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      when {
        isPermissionDeniedFirestoreFailure(e) -> UserDocLookupOutcome.PermissionDenied
        isTransientFirestoreFailure(e) -> UserDocLookupOutcome.Unavailable(e)
        else -> UserDocLookupOutcome.Unavailable(e)
      }
    }
  }

  protected open suspend fun fetchIdentityLink(
    identityType: String,
    normalizedValue: String?,
  ): FirestoreIdentityLink? {
    return when (val outcome = fetchIdentityLinkOutcome(identityType, normalizedValue)) {
      is IdentityLinkLookupOutcome.Found -> outcome.link
      else -> null
    }
  }

  protected open suspend fun fetchIdentityLinkOutcome(
    identityType: String,
    normalizedValue: String?,
  ): IdentityLinkLookupOutcome {
    val cleanVal = normalizedValue?.trim()?.takeIf { it.isNotEmpty() } ?: return IdentityLinkLookupOutcome.NotFound
    val docId = identityLinkDocId(identityType, cleanVal)
    return try {
      val snap = identityLinksCol().document(docId).get().await()
      if (!snap.exists()) {
        IdentityLinkLookupOutcome.NotFound
      } else {
        val parsed =
          snap.toObject(
            FirestoreIdentityLink::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        if (parsed != null) IdentityLinkLookupOutcome.Found(parsed) else IdentityLinkLookupOutcome.NotFound
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (isPermissionDeniedFirestoreFailure(e)) {
        IdentityLinkLookupOutcome.NotFound
      } else {
        IdentityLinkLookupOutcome.Unavailable(e)
      }
    }
  }

  private suspend fun fetchIdentityLinksForMobile(
    rawMobile: String?,
  ): Pair<List<FirestoreIdentityLink>, Exception?> {
    val rawTrimmed = rawMobile?.trim()?.takeIf { it.isNotEmpty() } ?: return emptyList<FirestoreIdentityLink>() to null
    val candidates = AuthCrypto.mobileLookupCandidates(rawTrimmed).distinct()
    val found = LinkedHashMap<String, FirestoreIdentityLink>()
    var firstTransientError: Exception? = null
    for (candidate in candidates) {
      when (val res = fetchIdentityLinkOutcome("mobile", candidate)) {
        is IdentityLinkLookupOutcome.Found -> {
          val link = res.link
          val dedupeKey =
            listOf(link.id, link.primaryUid, link.pnpAccountId, link.identityKey)
              .joinToString("|")
          found[dedupeKey] = link
        }
        is IdentityLinkLookupOutcome.Unavailable -> {
          if (firstTransientError == null) firstTransientError = res.cause
        }
        IdentityLinkLookupOutcome.NotFound -> Unit
      }
    }
    return found.values.toList() to firstTransientError
  }

  open suspend fun lookupCanonicalAccountForRecovery(
    rawMobile: String?,
    candidateUids: List<String> = emptyList(),
  ): FirestoreUserAccount? {
    val cleanRaw = rawMobile?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val canonicalMobile = AuthCrypto.normalizeMobileNumber(cleanRaw) ?: cleanRaw
    val (mobileLinks, _) = fetchIdentityLinksForMobile(cleanRaw)

    val linkMatchedUids =
      mobileLinks
        .flatMap { link -> listOf(link.primaryUid) + link.linkedUids }
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

    val orderedUids =
      (
        mobileLinks.map { it.primaryUid } +
          mobileLinks.flatMap { it.linkedUids } +
          candidateUids
      )
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()

    if (orderedUids.isEmpty()) return null

    val matchedDocs = LinkedHashMap<String, FirestoreUserAccount>()
    for (targetUid in orderedUids) {
      val outcome = fetchUserAccountDocForRecovery(targetUid)
      if (outcome is UserDocLookupOutcome.Found) {
        val doc = outcome.account
        val docNorm =
          doc.mobileNumber?.trim()?.takeIf { it.isNotEmpty() }
            ?.let { AuthCrypto.normalizeMobileNumber(it) ?: it }
        val matchesMobile = docNorm == canonicalMobile || (docNorm == null && doc.uid in linkMatchedUids)
        if (matchesMobile) {
          matchedDocs[doc.uid.ifBlank { targetUid }] = doc
        }
      }
    }

    val linkPnpIds = mobileLinks.mapNotNull { it.pnpAccountId.trim().takeIf { id -> id.isNotEmpty() } }
    val docPnpIds = matchedDocs.values.mapNotNull { it.pnpAccountId.trim().takeIf { id -> id.isNotEmpty() } }
    val distinctPnpIds = (linkPnpIds + docPnpIds).distinct()
    if (distinctPnpIds.size > 1) {
      throw IdentityConflictException(
        "Multiple PNP Pay accounts match mobile $canonicalMobile (${distinctPnpIds.joinToString()}). Auto-merge blocked."
      )
    }

    val docsList = matchedDocs.values.toList()
    if (docsList.isEmpty()) return null
    val preferredPrimaryUids = mobileLinks.mapNotNull { it.primaryUid.trim().takeIf { u -> u.isNotEmpty() } }.toSet()
    return docsList.firstOrNull { it.uid in preferredPrimaryUids } ?: docsList.first()
  }

  protected open suspend fun publishIdentityLinkForKey(
    identityType: String,
    normalizedValue: String?,
    primaryUid: String,
    pnpAccountId: String,
    linkedUid: String,
    displayName: String,
  ) {
    val cleanVal = normalizedValue?.trim()?.takeIf { it.isNotEmpty() } ?: return
    val docId = identityLinkDocId(identityType, cleanVal)
    val ref = identityLinksCol().document(docId)
    val currentUid = currentAuthenticatedUid()?.trim()?.takeIf { it.isNotEmpty() } ?: linkedUid
    runCatching {
      val existing = ref.get().await()
      if (!existing.exists()) {
        // Firestore rule 1304 requires incoming().primaryUid == request.auth.uid on create.
        ref.set(
          FirestoreIdentityLink.toCreateMap(
            identityType = identityType,
            identityKey = cleanVal,
            primaryUid = currentUid,
            pnpAccountId = pnpAccountId,
            linkedUids = listOf(currentUid, primaryUid, linkedUid).filter { it.isNotBlank() }.distinct(),
            displayName = displayName,
          )
        ).await()
      } else {
        ref.update(
          mapOf(
            "linkedUids" to FieldValue.arrayUnion(linkedUid),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
    }
  }

  protected open suspend fun updateUserIdentityMetadata(
    targetUid: String,
    updates: Map<String, Any>,
  ) {
    if (targetUid.isBlank() || updates.isEmpty()) return
    val payload = LinkedHashMap<String, Any>(updates)
    payload["updatedAt"] = FieldValue.serverTimestamp()
    runCatching { userDocRef(targetUid).update(payload).await() }
  }

  protected open suspend fun createClonedUserAccountDoc(
    targetUid: String,
    createMap: Map<String, Any>,
    sourceUid: String,
  ) {
    userDocRef(targetUid).set(createMap).await()
    if (sourceUid.isNotBlank() && sourceUid != targetUid) {
      runCatching {
        userDocRef(sourceUid).update(
          mapOf(
            "linkedUids" to FieldValue.arrayUnion(targetUid),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
    }
  }

  protected open suspend fun copySubcollectionIfMissing(
    sourceUid: String,
    targetUid: String,
    subcollectionName: String,
  ) {
    if (sourceUid == targetUid || sourceUid.isBlank() || targetUid.isBlank()) return
    val targetCol = userDocRef(targetUid).collection(subcollectionName)
    val existingTarget = runCatching { targetCol.get().await() }.getOrNull()
    val existingTargetIds = existingTarget?.documents?.mapTo(HashSet()) { it.id }.orEmpty()
    val sourceDocs = runCatching { userDocRef(sourceUid).collection(subcollectionName).get().await() }.getOrNull() ?: return
    for (doc in sourceDocs.documents) {
      if (doc.id in existingTargetIds) continue
      val data = doc.data ?: continue
      val updatedData = LinkedHashMap<String, Any>(data)
      updatedData["userId"] = targetUid
      if (updatedData["createdAt"] == null) {
        updatedData["createdAt"] = FieldValue.serverTimestamp()
      }
      updatedData["updatedAt"] = FieldValue.serverTimestamp()
      runCatching { targetCol.document(doc.id).set(updatedData).await() }
    }
  }

  open suspend fun fetchLinkedHistoricalRecords(
    linkedUids: List<String>,
  ): LinkedSubcollectionHistory {
    val cleanUids = linkedUids.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    if (cleanUids.isEmpty()) return LinkedSubcollectionHistory()

    val orders = mutableListOf<DemoOrder>()
    val deposits = mutableListOf<UsdtDepositRecord>()
    val withdrawals = mutableListOf<WithdrawalRecord>()
    val transactions = mutableListOf<DemoTransaction>()
    val upis = mutableListOf<UpiAccount>()
    val wallets = mutableListOf<UserUsdtWallet>()

    for (sourceUid in cleanUids) {
      runCatching {
        ordersCol(sourceUid).get().await()
          .toObjects(FirestoreOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .map { it.toDomain() }
      }.getOrNull()?.let { orders.addAll(it) }

      runCatching {
        usdtDepositsCol(sourceUid).get().await()
          .toObjects(FirestoreUsdtDeposit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .map { it.toDomain() }
      }.getOrNull()?.let { deposits.addAll(it) }

      runCatching {
        withdrawalsCol(sourceUid).get().await()
          .toObjects(FirestoreWithdrawal::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .map { it.toDomain() }
      }.getOrNull()?.let { withdrawals.addAll(it) }

      runCatching {
        transactionsCol(sourceUid).get().await()
          .toObjects(FirestoreTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .map { it.toDomain() }
      }.getOrNull()?.let { transactions.addAll(it) }

      runCatching {
        upiAccountsCol(sourceUid).get().await()
          .toObjects(FirestoreUpiAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .map { it.toDomain() }
      }.getOrNull()?.let { upis.addAll(it) }

      runCatching {
        usdtWalletsCol(sourceUid).get().await()
          .toObjects(FirestoreUsdtWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          .map { it.toDomain() }
      }.getOrNull()?.let { wallets.addAll(it) }
    }

    return LinkedSubcollectionHistory(
      orders = orders.distinctBy { it.orderCode.ifBlank { it.createdAtEpochMs.toString() } },
      usdtDeposits = deposits.distinctBy { it.orderCode.ifBlank { it.id } },
      withdrawals = withdrawals.distinctBy { it.requestId },
      transactions = deduplicateTransactionsByOrderCode(transactions),
      upiAccounts = upis.distinctBy { it.upiId.lowercase() },
      usdtWallets = wallets.distinctBy { "${it.network.name}:${it.walletAddress.lowercase()}" },
    )
  }

  protected open suspend fun queryRemoteIdentityRecovery(
    backendBaseUrl: String,
    idToken: String?,
    mobile: String?,
    email: String?,
  ): RemoteRecoverIdentityOutcome {
    val base = backendBaseUrl.trim().trimEnd('/')
    if (base.isEmpty()) return RemoteRecoverIdentityOutcome.NotConfigured
    val token = idToken?.trim()?.takeIf { it.isNotEmpty() }
      ?: return RemoteRecoverIdentityOutcome.Unavailable("Authentication token unavailable for remote identity recovery.")
    return withContext(Dispatchers.IO) {
      try {
        val body =
          PnpJson.encode(
            linkedMapOf<String, Any?>().apply {
              if (!mobile.isNullOrBlank()) put("mobile", mobile)
              if (!email.isNullOrBlank()) put("email", email)
            }
          )
        val conn = (URL("$base/api/auth/recover-identity").openConnection() as HttpURLConnection).apply {
          requestMethod = "POST"
          connectTimeout = 8000
          readTimeout = 8000
          doOutput = true
          setRequestProperty("Accept", "application/json")
          setRequestProperty("Content-Type", "application/json")
          setRequestProperty("Authorization", "Bearer $token")
        }
        try {
          conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
          val code = conn.responseCode
          val stream = if (code in 200..299) conn.inputStream else conn.errorStream
          val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
          val parsed = PnpJson.parseObject(text).orEmpty()
          when {
            code == 409 ->
              RemoteRecoverIdentityOutcome.Conflict(
                parsed["message"] as? String
                  ?: "Multiple PNP Pay accounts match your email/mobile. Auto-merge blocked to protect balances."
              )
            code == 404 -> RemoteRecoverIdentityOutcome.NotFound
            code in 200..299 -> {
              val primaryUid = (parsed["primaryUid"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
              val pnpAccountId = (parsed["pnpAccountId"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
              if (primaryUid != null) {
                RemoteRecoverIdentityOutcome.Found(primaryUid = primaryUid, pnpAccountId = pnpAccountId)
              } else {
                RemoteRecoverIdentityOutcome.NotFound
              }
            }
            else ->
              RemoteRecoverIdentityOutcome.Unavailable(
                parsed["message"] as? String
                  ?: "Account recovery service returned HTTP $code. Please retry."
              )
          }
        } finally {
          conn.disconnect()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        RemoteRecoverIdentityOutcome.Unavailable(
          message = "Unable to reach account recovery service. Please check your connection and retry.",
          cause = e,
        )
      }
    }
  }

  open suspend fun resolveOrRecoverUserAccount(
    snapshot: AccountSnapshot,
    email: String?,
    backendBaseUrl: String = "",
    idToken: String? = null,
    allowCreateNewAccount: Boolean = false,
    candidateUids: List<String> = emptyList(),
  ): Result<FirestoreUserAccount> {
    var docPath = "users/${currentAuthenticatedUid() ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      docPath = "users/$uid"
      val rawMobile = snapshot.normalizedMobile.trim().takeIf { it.isNotEmpty() }
      val normalizedMobile = rawMobile?.let { AuthCrypto.normalizeMobileNumber(it) ?: it }
      val normalizedEmail = email?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

      val uidOutcome = fetchUserAccountDocForRecovery(uid)
      if (uidOutcome is UserDocLookupOutcome.Unavailable) {
        return Result.failure(
          AccountRecoveryUnavailableException(
            "Unable to verify your cloud account right now. Please check your connection and retry.",
            uidOutcome.cause,
          )
        )
      }
      val uidDoc = (uidOutcome as? UserDocLookupOutcome.Found)?.account

      val (mobileLinks, mobileLinkError) = fetchIdentityLinksForMobile(rawMobile ?: normalizedMobile)
      val emailLinkOutcome = fetchIdentityLinkOutcome("email", normalizedEmail)
      val emailLink = (emailLinkOutcome as? IdentityLinkLookupOutcome.Found)?.link
      val emailLinkError = (emailLinkOutcome as? IdentityLinkLookupOutcome.Unavailable)?.cause

      val remoteOutcome =
        queryRemoteIdentityRecovery(
          backendBaseUrl = backendBaseUrl,
          idToken = idToken,
          mobile = normalizedMobile,
          email = normalizedEmail,
        )

      if (remoteOutcome is RemoteRecoverIdentityOutcome.Conflict) {
        return Result.failure(IdentityConflictException(remoteOutcome.message))
      }

      var recoveryUnavailableCause: Throwable? =
        (remoteOutcome as? RemoteRecoverIdentityOutcome.Unavailable)?.cause
          ?: mobileLinkError
          ?: emailLinkError
      var recoveryUnavailableMessage: String? =
        (remoteOutcome as? RemoteRecoverIdentityOutcome.Unavailable)?.message

      val linkMatchedUids =
        (
          mobileLinks.flatMap { listOf(it.primaryUid) + it.linkedUids } +
            listOfNotNull(emailLink?.primaryUid) +
            (emailLink?.linkedUids ?: emptyList()) +
            listOfNotNull((remoteOutcome as? RemoteRecoverIdentityOutcome.Found)?.primaryUid)
        )
          .map { it.trim() }
          .filter { it.isNotEmpty() }
          .toSet()

      val candidateSourceUids =
        (
          listOfNotNull((remoteOutcome as? RemoteRecoverIdentityOutcome.Found)?.primaryUid) +
            mobileLinks.map { it.primaryUid } +
            mobileLinks.flatMap { it.linkedUids } +
            listOfNotNull(emailLink?.primaryUid) +
            (emailLink?.linkedUids ?: emptyList()) +
            candidateUids
        )
          .map { it.trim() }
          .filter { it.isNotEmpty() && it != uid }
          .distinct()

      val verifiedCandidateDocs = LinkedHashMap<String, FirestoreUserAccount>()
      for (sourceCandidateUid in candidateSourceUids) {
        when (val res = fetchUserAccountDocForRecovery(sourceCandidateUid)) {
          is UserDocLookupOutcome.Found -> {
            val doc = res.account
            val docMobileNorm =
              doc.mobileNumber?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { AuthCrypto.normalizeMobileNumber(it) ?: it }
            val docEmailNorm = doc.email?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            val mobileMatches =
              normalizedMobile != null && docMobileNorm != null && docMobileNorm == normalizedMobile
            val emailMatches =
              normalizedEmail != null && docEmailNorm != null && docEmailNorm == normalizedEmail
            val explicitMobileMismatch =
              normalizedMobile != null && docMobileNorm != null && docMobileNorm != normalizedMobile
            val explicitEmailMismatch =
              normalizedEmail != null && docEmailNorm != null && docEmailNorm != normalizedEmail
            val inVerifiedLinks = doc.uid in linkMatchedUids || sourceCandidateUid in linkMatchedUids

            // Accept doc only if verified identity matches without contradicting the verified token identity.
            val identityVerified =
              when {
                inVerifiedLinks && !explicitMobileMismatch && !(normalizedMobile == null && explicitEmailMismatch) -> true
                mobileMatches -> true
                normalizedMobile == null && emailMatches -> true
                else -> false
              }
            if (identityVerified) {
              verifiedCandidateDocs[doc.uid] = doc
            }
          }
          is UserDocLookupOutcome.Unavailable -> {
            if (recoveryUnavailableCause == null) recoveryUnavailableCause = res.cause
            if (recoveryUnavailableMessage == null) {
              recoveryUnavailableMessage =
                "Unable to complete cloud account recovery due to a network error. Please retry."
            }
          }
          UserDocLookupOutcome.NotFound, UserDocLookupOutcome.PermissionDenied -> Unit
        }
      }

      val candidatePnpIds =
        (
          listOfNotNull(
            uidDoc?.pnpAccountId?.trim()?.takeIf { it.isNotEmpty() },
            emailLink?.pnpAccountId?.trim()?.takeIf { it.isNotEmpty() },
            (remoteOutcome as? RemoteRecoverIdentityOutcome.Found)?.pnpAccountId?.trim()?.takeIf { it.isNotEmpty() },
          ) +
            mobileLinks.mapNotNull { it.pnpAccountId.trim().takeIf { id -> id.isNotEmpty() } } +
            verifiedCandidateDocs.values.mapNotNull { it.pnpAccountId.trim().takeIf { id -> id.isNotEmpty() } }
        ).distinct()

      if (candidatePnpIds.size > 1) {
        return Result.failure(
          IdentityConflictException(
            "Identity conflict detected across multiple PNP Account IDs (${candidatePnpIds.joinToString()}). Auto-merge blocked to protect your balance and history."
          )
        )
      }

      if (uidDoc != null) {
        val updates = linkedMapOf<String, Any>()
        val finalEmail = uidDoc.email?.takeIf { it.isNotBlank() } ?: normalizedEmail
        val finalMobile = uidDoc.mobileNumber?.takeIf { it.isNotBlank() } ?: normalizedMobile
        if (uidDoc.email.isNullOrBlank() && !normalizedEmail.isNullOrBlank()) {
          updates["email"] = normalizedEmail
        }
        if (uidDoc.mobileNumber.isNullOrBlank() && !normalizedMobile.isNullOrBlank()) {
          updates["mobileNumber"] = normalizedMobile
        }
        val siblingSource = verifiedCandidateDocs.values.firstOrNull { it.uid != uid }
        val extraLinked = listOfNotNull(siblingSource?.uid, uid)
        val mergedLinkedUids = (uidDoc.linkedUids + extraLinked).distinct().take(20)
        if (mergedLinkedUids != uidDoc.linkedUids) {
          updates["linkedUids"] = mergedLinkedUids
        }
        if (updates.isNotEmpty()) {
          updateUserIdentityMetadata(uid, updates)
        }
        if (siblingSource != null) {
          listOf("orders", "usdtDeposits", "withdrawals", "transactions", "upiAccounts", "usdtWallets")
            .forEach { subCol -> copySubcollectionIfMissing(siblingSource.uid, uid, subCol) }
        }
        val effectiveAccount =
          uidDoc.copy(
            email = finalEmail,
            mobileNumber = finalMobile,
            linkedUids = mergedLinkedUids,
          )
        publishIdentityLinkForKey(
          identityType = "mobile",
          normalizedValue = finalMobile,
          primaryUid = uid,
          pnpAccountId = effectiveAccount.pnpAccountId,
          linkedUid = uid,
          displayName = effectiveAccount.displayName,
        )
        publishIdentityLinkForKey(
          identityType = "email",
          normalizedValue = finalEmail?.lowercase(),
          primaryUid = uid,
          pnpAccountId = effectiveAccount.pnpAccountId,
          linkedUid = uid,
          displayName = effectiveAccount.displayName,
        )
        return Result.success(effectiveAccount)
      }

      val sourceDoc = verifiedCandidateDocs.values.firstOrNull()
      if (sourceDoc != null) {
        val sourceUid = sourceDoc.uid
        val mergedLinkedUids = (listOf(sourceUid) + sourceDoc.linkedUids + uid).distinct().take(20)
        val clonedModel =
          sourceDoc.copy(
            uid = uid,
            email = sourceDoc.email?.takeIf { it.isNotBlank() } ?: normalizedEmail,
            mobileNumber = sourceDoc.mobileNumber?.takeIf { it.isNotBlank() } ?: normalizedMobile,
            linkedUids = mergedLinkedUids,
          )
        val createMap = clonedModel.toCreateMap().toMutableMap()
        if (sourceDoc.referredByUserId.isNotBlank()) createMap["referredByUserId"] = sourceDoc.referredByUserId
        if (sourceDoc.referredByCode.isNotBlank()) createMap["referredByCode"] = sourceDoc.referredByCode
        if (sourceDoc.role.isNotBlank()) createMap["role"] = sourceDoc.role
        createMap["accountFrozen"] = sourceDoc.accountFrozen
        createMap["reservedWithdrawalInr"] = sourceDoc.reservedWithdrawalInr
        if (!sourceDoc.lastReferralBonusId.isNullOrBlank()) {
          createMap["lastReferralBonusId"] = sourceDoc.lastReferralBonusId
        }
        if (sourceDoc.createdAt != null) createMap["createdAt"] = sourceDoc.createdAt

        createClonedUserAccountDoc(targetUid = uid, createMap = createMap, sourceUid = sourceUid)
        listOf("orders", "usdtDeposits", "withdrawals", "transactions", "upiAccounts", "usdtWallets")
          .forEach { subCol -> copySubcollectionIfMissing(sourceUid, uid, subCol) }

        val canonicalPrimaryUid =
          mobileLinks.firstOrNull()?.primaryUid?.trim()?.takeIf { it.isNotEmpty() }
            ?: emailLink?.primaryUid?.trim()?.takeIf { it.isNotEmpty() }
            ?: sourceUid
        publishIdentityLinkForKey(
          identityType = "mobile",
          normalizedValue = clonedModel.mobileNumber,
          primaryUid = canonicalPrimaryUid,
          pnpAccountId = clonedModel.pnpAccountId,
          linkedUid = uid,
          displayName = clonedModel.displayName,
        )
        publishIdentityLinkForKey(
          identityType = "email",
          normalizedValue = clonedModel.email?.lowercase(),
          primaryUid = canonicalPrimaryUid,
          pnpAccountId = clonedModel.pnpAccountId,
          linkedUid = uid,
          displayName = clonedModel.displayName,
        )
        val recoveredDoc =
          (fetchUserAccountDocForRecovery(uid) as? UserDocLookupOutcome.Found)?.account ?: clonedModel
        return Result.success(recoveredDoc)
      }

      // Re-fetch uid in case backend /api/auth/recover-identity already hydrated users/{uid}
      val postRemoteOutcome = fetchUserAccountDocForRecovery(uid)
      if (postRemoteOutcome is UserDocLookupOutcome.Found) {
        return Result.success(postRemoteOutcome.account)
      }

      // Fail closed if recovery services or Firestore experienced an availability error
      if (recoveryUnavailableMessage != null || recoveryUnavailableCause != null) {
        return Result.failure(
          AccountRecoveryUnavailableException(
            recoveryUnavailableMessage
              ?: "Unable to verify whether an existing PNP Pay account belongs to this number/email. Please retry.",
            recoveryUnavailableCause,
          )
        )
      }

      // Fail closed unless explicit new-account creation is allowed
      if (!allowCreateNewAccount) {
        return Result.failure(
          AccountRecoveryNotFoundException(
            "No existing PNP Pay account could be recovered for this mobile number or email. Please create a new account or check your sign-in method."
          )
        )
      }

      // Genuinely new account: initialize cleanly
      val initRes = ensureUserAccountInitialized(snapshot, normalizedEmail)
      val created = initRes.getOrElse { return Result.failure(it) }
      publishIdentityLinkForKey(
        identityType = "mobile",
        normalizedValue = created.mobileNumber,
        primaryUid = uid,
        pnpAccountId = created.pnpAccountId,
        linkedUid = uid,
        displayName = created.displayName,
      )
      publishIdentityLinkForKey(
        identityType = "email",
        normalizedValue = created.email?.lowercase(),
        primaryUid = uid,
        pnpAccountId = created.pnpAccountId,
        linkedUid = uid,
        displayName = created.displayName,
      )
      Result.success(created)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      runCatching { handleFirestoreError(e, OperationType.GET, docPath) }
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

  suspend fun updateUserPayoutWalletName(payoutWallet: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val cleanWallet = payoutWallet.trim().take(128)
      require(cleanWallet.isNotEmpty()) { "UPI app name cannot be empty." }
      val ref = userDocRef(uid)
      docPath = ref.path
      ref.update(
        mapOf(
          "payoutWallet" to cleanWallet,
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

  suspend fun updateOrderPayoutWalletNameAtomically(
    orderCode: String,
    payoutWallet: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/$orderCode"
    return try {
      val uid = requireUserId()
      val cleanWallet = payoutWallet.trim().take(128)
      require(cleanWallet.isNotEmpty()) { "UPI app name cannot be empty." }
      val docId = sanitizeFirestoreDocId(orderCode)
      val ref = ordersCol(uid).document(docId)
      docPath = ref.path
      db.runTransaction { tx ->
        val snap = tx.get(ref)
        if (!snap.exists()) {
          throw IllegalStateException("Order $orderCode not found.")
        }
        val status = snap.getString("status").orEmpty()
        if (status == OrderStatus.COMPLETED.name || status == OrderStatus.CANCELLED.name) {
          throw IllegalStateException("Closed orders cannot be updated.")
        }
        val alreadyUploaded =
          (snap.getBoolean("screenshotUploaded") == true) ||
            !snap.getString("voucherUri").isNullOrBlank()
        if (alreadyUploaded) {
          throw IllegalStateException("UPI app name is locked after screenshot upload.")
        }
        tx.update(
          ref,
          mapOf(
            "payoutWallet" to cleanWallet,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun uploadOrderScreenshotAtomically(
    orderCode: String,
    voucherUri: String,
    status: OrderStatus,
    expirySecondsRemaining: Int,
    uploadedAtEpochMs: Long,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/orders/$orderCode"
    return try {
      val uid = requireUserId()
      val cleanUri = voucherUri.trim().take(512)
      require(cleanUri.isNotEmpty()) { "Screenshot path is required." }
      val docId = sanitizeFirestoreDocId(orderCode)
      val ref = ordersCol(uid).document(docId)
      docPath = ref.path
      db.runTransaction { tx ->
        val snap = tx.get(ref)
        if (!snap.exists()) {
          throw IllegalStateException("Order $orderCode not found.")
        }
        val currentStatus = snap.getString("status").orEmpty()
        if (currentStatus == OrderStatus.COMPLETED.name || currentStatus == OrderStatus.CANCELLED.name) {
          throw IllegalStateException("Closed orders cannot accept screenshots.")
        }
        val alreadyUploaded =
          (snap.getBoolean("screenshotUploaded") == true) ||
            !snap.getString("voucherUri").isNullOrBlank()
        if (alreadyUploaded) {
          throw IllegalStateException("Only one screenshot upload is allowed per Order ID.")
        }
        tx.update(
          ref,
          mapOf(
            "voucherUri" to cleanUri,
            "hasSampleVoucher" to true,
            "screenshotUploaded" to true,
            "screenshotUploadedAtEpochMs" to uploadedAtEpochMs.coerceAtLeast(0L),
            "status" to status.name,
            "expirySecondsRemaining" to expirySecondsRemaining.coerceAtLeast(0),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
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
    stage: UsdtDepositStage = UsdtDepositStage.PENDING,
    submittedAtEpochMs: Long? = null,
    pendingExpiresAtEpochMs: Long? = null,
    reviewStartedAtEpochMs: Long? = null,
    reviewExpiresAtEpochMs: Long? = null,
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
          "stage" to stage.name,
          "verificationMessage" to verificationMessage.take(400),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (!txHash.isNullOrBlank()) updates["txHash"] = txHash.take(128)
      if (!screenshotUri.isNullOrBlank()) updates["screenshotUri"] = screenshotUri.take(512)
      if (submittedAtEpochMs != null && submittedAtEpochMs >= 0L) {
        updates["submittedAtEpochMs"] = submittedAtEpochMs
      }
      if (pendingExpiresAtEpochMs != null && pendingExpiresAtEpochMs >= 0L) {
        updates["pendingExpiresAtEpochMs"] = pendingExpiresAtEpochMs
      }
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

  suspend fun transitionUsdtDepositToUnderReview(
    depositId: String,
    reviewStartedAtEpochMs: Long,
    reviewExpiresAtEpochMs: Long,
    verificationMessage: String,
    targetUid: String? = null,
  ): Result<Unit> {
    var docPath = "users/${targetUid ?: auth.currentUser?.uid ?: "unauthenticated"}/usdtDeposits/$depositId"
    return try {
      val uid = targetUid?.trim()?.takeIf { it.isNotEmpty() } ?: requireUserId()
      val docId = sanitizeFirestoreDocId(depositId)
      val ref = usdtDepositsCol(uid).document(docId)
      docPath = ref.path
      ref.update(
        mapOf(
          "awaitingPayment" to false,
          "status" to TxStatus.PENDING.name,
          "stage" to UsdtDepositStage.UNDER_REVIEW.name,
          "reviewStartedAtEpochMs" to reviewStartedAtEpochMs.coerceAtLeast(0L),
          "reviewExpiresAtEpochMs" to reviewExpiresAtEpochMs.coerceAtLeast(0L),
          "verificationMessage" to verificationMessage.take(400),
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

  suspend fun completeOrFailUsdtDeposit(
    depositId: String,
    status: TxStatus,
    verifiedAmountUsdt: Double?,
    creditedToBalance: Boolean,
    verificationMessage: String,
    stage: UsdtDepositStage =
      if (status == TxStatus.SUCCESS) UsdtDepositStage.APPROVED else UsdtDepositStage.FAILED,
    finalizedAtEpochMs: Long? = null,
    adminDecision: String? = null,
    reviewedByAdminEmail: String? = null,
    targetUid: String? = null,
  ): Result<Unit> {
    var docPath = "users/${targetUid ?: auth.currentUser?.uid ?: "unauthenticated"}/usdtDeposits/$depositId"
    return try {
      val uid = targetUid?.trim()?.takeIf { it.isNotEmpty() } ?: requireUserId()
      val docId = sanitizeFirestoreDocId(depositId)
      val ref = usdtDepositsCol(uid).document(docId)
      docPath = ref.path
      val updates =
        linkedMapOf<String, Any>(
          "status" to status.name,
          "stage" to stage.name,
          "creditedToBalance" to creditedToBalance,
          "awaitingPayment" to false,
          "verificationMessage" to verificationMessage.take(400),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (verifiedAmountUsdt != null && verifiedAmountUsdt >= 0.0) {
        updates["verifiedAmountUsdt"] = verifiedAmountUsdt
      }
      if (finalizedAtEpochMs != null && finalizedAtEpochMs >= 0L) {
        updates["finalizedAtEpochMs"] = finalizedAtEpochMs
      }
      if (!adminDecision.isNullOrBlank()) {
        updates["adminDecision"] = adminDecision.trim().take(32)
      }
      if (!reviewedByAdminEmail.isNullOrBlank()) {
        updates["reviewedByAdminEmail"] = reviewedByAdminEmail.trim().take(160)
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

  suspend fun adminApproveUsdtDepositForUser(
    targetUid: String,
    depositId: String,
    verifiedAmountUsdt: Double,
    creditedInrAmount: Double,
    adminEmail: String,
    verificationMessage: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<Boolean> {
    val cleanUid = targetUid.trim()
    val docId = sanitizeFirestoreDocId(depositId)
    val depRef = usdtDepositsCol(cleanUid).document(docId)
    val userRef = userDocRef(cleanUid)
    return try {
      requireUserId()
      val approvedNow =
        db.runTransaction { tx ->
          val depSnap = tx.get(depRef)
          val userSnap = tx.get(userRef)
          if (!depSnap.exists() || !userSnap.exists()) return@runTransaction false
          val dep = depSnap.toObject(FirestoreUsdtDeposit::class.java) ?: return@runTransaction false
          if (dep.creditedToBalance || dep.status != TxStatus.PENDING.name) {
            return@runTransaction false
          }
          val currentUsdt = userSnap.getDouble("balanceUsdt") ?: 0.0
          val currentInr = userSnap.getDouble("balanceInr") ?: 0.0
          val currentTotalDeps = userSnap.getDouble("totalDepositsInr") ?: 0.0
          val currentLifetime = userSnap.getDouble("lifetimeAddingInr") ?: 0.0
          val currentDaily = userSnap.getDouble("dailyAddingInr") ?: 0.0
          tx.update(
            depRef,
            mapOf(
              "status" to TxStatus.SUCCESS.name,
              "stage" to UsdtDepositStage.APPROVED.name,
              "verifiedAmountUsdt" to verifiedAmountUsdt,
              "creditedToBalance" to true,
              "awaitingPayment" to false,
              "finalizedAtEpochMs" to nowEpochMs,
              "adminDecision" to "APPROVED",
              "reviewedByAdminEmail" to adminEmail.trim().take(160),
              "verificationMessage" to verificationMessage.take(400),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.update(
            userRef,
            mapOf(
              "balanceUsdt" to kotlin.math.round((currentUsdt + verifiedAmountUsdt) * 100.0) / 100.0,
              "balanceInr" to currentInr,
              "totalDepositsInr" to kotlin.math.round((currentTotalDeps + creditedInrAmount) * 100.0) / 100.0,
              "lifetimeAddingInr" to kotlin.math.round((currentLifetime + creditedInrAmount) * 100.0) / 100.0,
              "dailyAddingInr" to kotlin.math.round((currentDaily + creditedInrAmount) * 100.0) / 100.0,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          true
        }.await()
      Result.success(approvedNow)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, depRef.path)
      Result.failure(e)
    }
  }

  suspend fun adminRejectUsdtDepositForUser(
    targetUid: String,
    depositId: String,
    adminEmail: String,
    reason: String,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): Result<Boolean> {
    val cleanUid = targetUid.trim()
    val docId = sanitizeFirestoreDocId(depositId)
    val depRef = usdtDepositsCol(cleanUid).document(docId)
    return try {
      requireUserId()
      val rejectedNow =
        db.runTransaction { tx ->
          val depSnap = tx.get(depRef)
          if (!depSnap.exists()) return@runTransaction false
          val dep = depSnap.toObject(FirestoreUsdtDeposit::class.java) ?: return@runTransaction false
          if (dep.creditedToBalance || dep.status != TxStatus.PENDING.name) {
            return@runTransaction false
          }
          tx.update(
            depRef,
            mapOf(
              "status" to TxStatus.FAILED.name,
              "stage" to UsdtDepositStage.REJECTED.name,
              "creditedToBalance" to false,
              "awaitingPayment" to false,
              "finalizedAtEpochMs" to nowEpochMs,
              "adminDecision" to "REJECTED",
              "reviewedByAdminEmail" to adminEmail.trim().take(160),
              "verificationMessage" to reason.take(400),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          true
        }.await()
      Result.success(rejectedNow)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, depRef.path)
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
      val cleanOrderCode = tx.orderCode.trim()
      val docId =
        if (cleanOrderCode.isNotEmpty()) {
          sanitizeFirestoreDocId("tx_$cleanOrderCode")
        } else {
          sanitizeFirestoreDocId(tx.id.ifBlank { "tx_${System.currentTimeMillis()}" })
        }
      val ref = transactionsCol(uid).document(docId)
      docPath = ref.path
      db.runTransaction { txn ->
        val existingSnap = txn.get(ref)
        if (!existingSnap.exists()) {
          txn.set(ref, FirestoreTransaction.toCreateMap(uid, tx.copy(orderCode = cleanOrderCode.ifBlank { tx.orderCode })))
        } else {
          val curStatus = existingSnap.getString("status").orEmpty()
          val existingAmount = existingSnap.getDouble("amount") ?: tx.amount
          if (curStatus != TxStatus.SUCCESS.name &&
            curStatus != TxStatus.FAILED.name &&
            kotlin.math.abs(existingAmount - tx.amount) < 0.01
          ) {
            txn.update(
              ref,
              mapOf(
                "status" to tx.status.name,
                "title" to tx.title.trim().take(120).ifEmpty { "PNP Transaction" },
                "dateLabel" to tx.date.take(32),
                "rewardAmount" to tx.rewardAmount.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
      }.await()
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

  suspend fun updateUpiAccountEnabled(upiAccountId: String, enabled: Boolean): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/upiAccounts/$upiAccountId"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(upiAccountId)
      val ref = upiAccountsCol(uid).document(docId)
      docPath = ref.path
      ref.update(
        mapOf(
          "enabled" to enabled,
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

  suspend fun updateUpiAccountVerification(account: UpiAccount): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/upiAccounts/${account.id}"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(account.id.ifBlank { account.upiId })
      val ref = upiAccountsCol(uid).document(docId)
      docPath = ref.path
      val updates =
        linkedMapOf<String, Any?>(
          "verified" to account.isVerified,
          "enabled" to account.isEnabled,
          "verificationStatus" to account.resolvedVerificationStatus().name,
          "verifiedAtEpochMs" to account.verifiedAtEpochMs,
          "verificationExpiresAtEpochMs" to account.verificationExpiresAtEpochMs,
          "verificationProvider" to account.verificationProvider.take(64),
          "verificationMessage" to account.verificationMessage.take(240),
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }.mapValues { it.value!! }
      ref.update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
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

  private fun referralCodesCol() = db.collection("referralCodes")

  private fun referralsCol() = db.collection("referrals")

  private fun referralBonusLedgerCol() = db.collection("referralBonusLedger")

  suspend fun ensureReferralCodePublished(
    invitationCode: String,
    pnpAccountId: String,
    displayName: String,
  ): Result<Unit> =
    ensureUniqueReferralCodePublished(
      invitationCode = invitationCode,
      pnpAccountId = pnpAccountId,
      displayName = displayName,
    ).map { }

  open suspend fun ensureUniqueReferralCodePublished(
    invitationCode: String,
    pnpAccountId: String,
    displayName: String,
  ): Result<String> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    var candidateCode = normalizeReferralCode(invitationCode)
    if (candidateCode.isEmpty() || candidateCode == "PNP-8492-INV") {
      candidateCode = InviteCodeGenerator.generateUniqueInviteCode()
    }
    var docPath = "referralCodes/${sanitizeFirestoreDocId(candidateCode)}"
    return try {
      val seenCollisions = HashSet<String>()
      var claimedCode = candidateCode
      for (attempt in 0 until 8) {
        val docId = sanitizeFirestoreDocId(claimedCode)
        docPath = "referralCodes/$docId"
        val ref = referralCodesCol().document(docId)
        val snap = ref.get().await()
        if (!snap.exists()) {
          val claimedNow =
            db.runTransaction { tx ->
              val currentSnap = tx.get(ref)
              if (!currentSnap.exists()) {
                tx.set(
                  ref,
                  FirestoreReferralCode.toCreateMap(
                    code = claimedCode,
                    referrerUid = uid,
                    referrerPnpId = pnpAccountId,
                    referrerDisplayName = displayName,
                  ),
                )
                true
              } else {
                currentSnap.getString("referrerUid") == uid
              }
            }.await()
          if (claimedNow) break
        } else if (snap.getString("referrerUid") == uid) {
          break
        }
        seenCollisions.add(claimedCode)
        claimedCode = InviteCodeGenerator.generateUniqueInviteCode(seenCollisions)
      }

      val normPnpId = normalizeReferralCode(pnpAccountId)
      if (normPnpId.isNotEmpty() && normPnpId != claimedCode) {
        val idRef = referralCodesCol().document(sanitizeFirestoreDocId(normPnpId))
        if (!idRef.get().await().exists()) {
          idRef.set(
            FirestoreReferralCode.toCreateMap(
              code = normPnpId,
              referrerUid = uid,
              referrerPnpId = pnpAccountId,
              referrerDisplayName = displayName,
            )
          ).await()
        }
      }
      Result.success(claimedCode)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun validateReferralCode(rawReferralCode: String): Result<FirestoreReferralCode?> {
    val cleanCode = normalizeReferralCode(rawReferralCode)
    if (cleanCode.isEmpty()) return Result.success(null)
    val docId = sanitizeFirestoreDocId(cleanCode)
    val docPath = "referralCodes/$docId"
    return try {
      val snap = referralCodesCol().document(docId).get().await()
      val model = if (snap.exists()) snap.toObject(FirestoreReferralCode::class.java) else null
      Result.success(model)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docPath)
      Result.failure(e)
    }
  }

  open suspend fun linkReferralByCode(
    rawReferralCode: String,
    referredPnpId: String,
    referredDisplayName: String,
    referralDate: String,
    attributionSource: com.example.model.ReferralAttributionSource,
    apkDownloaded: Boolean,
  ): Result<com.example.model.ReferralRecord> {
    var docPath = "referrals"
    return try {
      val referredUid = requireUserId()
      val cleanCode = com.example.model.normalizeReferralCode(rawReferralCode)
      require(cleanCode.isNotEmpty()) { "Referral code is empty." }

      val codeDoc = referralCodesCol().document(sanitizeFirestoreDocId(cleanCode)).get().await()
      val codeModel =
        (if (codeDoc.exists()) codeDoc.toObject(FirestoreReferralCode::class.java) else null)
          ?: throw IllegalStateException("Referral code not found.")

      require(codeModel.referrerUid != referredUid) { "Self-referral is not permitted." }

      val refId = sanitizeFirestoreDocId("ref_$referredUid")
      val refDoc = referralsCol().document(refId)
      docPath = refDoc.path
      val created =
        db.runTransaction { tx ->
          val existing = tx.get(refDoc)
          if (existing.exists()) {
            throw IllegalStateException("Referral attribution is already registered for this account.")
          }
          val nowMs = System.currentTimeMillis()
          val initHistory =
            FirestoreReferral.reviewHistoryEntryMap(
              action = "Referral Linked",
              actorEmail = referredUid,
              note = "Linked via ${attributionSource.label} (${codeModel.code.ifBlank { cleanCode }})",
              timestampLabel = referralDate,
              timestampEpochMs = nowMs,
            )
          val map =
            FirestoreReferral.toCreateMap(
              referrerUid = codeModel.referrerUid,
              referrerPnpId = codeModel.referrerPnpId.ifBlank { codeModel.referrerUid },
              referrerCode = codeModel.code.ifBlank { cleanCode },
              referrerName = codeModel.referrerDisplayName,
              referredUid = referredUid,
              referredPnpId = referredPnpId.ifBlank { referredUid },
              referredDisplayName = referredDisplayName,
              referralDate = referralDate,
              attributionSource = attributionSource,
              apkDownloaded = apkDownloaded,
              reviewHistory = listOf(initHistory),
            )
          tx.set(refDoc, map)
          com.example.model.ReferralRecord(
            referralId = refId,
            referrerUserId = codeModel.referrerPnpId.ifBlank { codeModel.referrerUid },
            referrerCode = codeModel.code.ifBlank { cleanCode },
            referrerName = codeModel.referrerDisplayName,
            referredUserId = referredPnpId.ifBlank { referredUid },
            referredDisplayName = referredDisplayName,
            referralDate = referralDate,
            createdAtEpochMs = nowMs,
            updatedAtEpochMs = nowMs,
            status = com.example.model.ReferralStatus.PENDING_QUALIFICATION,
            attributionSource = attributionSource,
            apkDownloaded = apkDownloaded,
            reviewHistory =
              listOf(
                com.example.model.ReferralReviewHistoryEntry(
                  action = "Referral Linked",
                  actorEmail = referredUid,
                  note = "Linked via ${attributionSource.label} (${codeModel.code.ifBlank { cleanCode }})",
                  timestampLabel = referralDate,
                  timestampEpochMs = nowMs,
                )
              ),
          )
        }.await()
      Result.success(created)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun markUserReferredBy(
    referrerUid: String,
    referrerCode: String,
  ): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
    return try {
      val uid = requireUserId()
      val cleanReferrerUid = referrerUid.trim()
      val cleanCode = com.example.model.normalizeReferralCode(referrerCode)
      require(cleanReferrerUid.isNotEmpty() && cleanReferrerUid != uid) {
        "Invalid referrer UID."
      }
      val ref = userDocRef(uid)
      docPath = ref.path
      ref.update(
        mapOf(
          "referredByUserId" to cleanReferrerUid.take(128),
          "referredByCode" to cleanCode.take(64),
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

  suspend fun recordVerifiedDepositOnReferral(
    depositTxId: String,
    verifiedAmountInr: Double,
  ): Result<Unit> {
    val referredUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    return recordVerifiedDepositOnReferralForUser(referredUid, depositTxId, verifiedAmountInr)
  }

  suspend fun recordVerifiedDepositOnReferralForUser(
    referredUserId: String,
    depositTxId: String,
    depositAmountInr: Double,
    createdAtLabel: String = "",
    txStatus: TxStatus = TxStatus.SUCCESS,
  ): Result<Unit> {
    if (txStatus != TxStatus.SUCCESS) return Result.success(Unit)
    val cleanReferredUid = referredUserId.trim()
    if (cleanReferredUid.isEmpty() || depositTxId.isBlank() || !depositAmountInr.isFinite() || depositAmountInr <= 0.0) {
      return Result.success(Unit)
    }
    val refId = sanitizeFirestoreDocId("ref_$cleanReferredUid")
    val refDoc = referralsCol().document(refId)
    return try {
      val qualifiedNow =
        db.runTransaction { tx ->
          val snap = tx.get(refDoc)
          if (!snap.exists()) return@runTransaction false
          val rec = snap.toObject(FirestoreReferral::class.java) ?: return@runTransaction false
          if (rec.status == com.example.model.ReferralStatus.REJECTED.name || rec.bonusCredited) {
            return@runTransaction false
          }
          val cleanTx = depositTxId.trim()
          if (cleanTx in rec.creditedDepositTxIds) return@runTransaction false

          val nextCum = kotlin.math.round((rec.verifiedCumulativeDepositInr + depositAmountInr) * 100.0) / 100.0
          val nextIds = rec.creditedDepositTxIds + cleanTx
          val reachedGoal = nextCum + 1e-6 >= rec.targetDepositInr
          val nextStatus =
            if (reachedGoal) {
              com.example.model.ReferralStatus.QUALIFIED.name
            } else {
              com.example.model.ReferralStatus.PENDING_QUALIFICATION.name
            }
          val depositHistoryEntry =
            FirestoreReferral.reviewHistoryEntryMap(
              action = if (reachedGoal) "Target ₹10,000 Reached" else "Deposit Verified",
              actorEmail = cleanReferredUid,
              note = "+₹${String.format("%,.2f", depositAmountInr)} ($cleanTx) • Total ₹${String.format("%,.2f", nextCum)}",
              timestampLabel = createdAtLabel,
              timestampEpochMs = System.currentTimeMillis(),
            )
          tx.update(
            refDoc,
            mapOf(
              "verifiedCumulativeDepositInr" to nextCum,
              "creditedDepositTxIds" to nextIds,
              "status" to nextStatus,
              "reviewHistory" to FieldValue.arrayUnion(depositHistoryEntry),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          reachedGoal && rec.complianceVerified && !rec.suspiciousFlag
        }.await()
      if (qualifiedNow && createdAtLabel.isNotBlank()) {
        // Attempt atomic bonus settlement if current caller is Admin or Referrer; rules safely guard if called by referred user.
        runCatching {
          settleQualifiedReferralBonusAtomically(refId, createdAtLabel)
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, refDoc.path)
      Result.failure(e)
    }
  }

  suspend fun settleQualifiedReferralBonusAtomically(
    referralId: String,
    createdAtLabel: String,
  ): Result<Boolean> {
    val actorUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val refDoc = referralsCol().document(sanitizeFirestoreDocId(referralId))
    val bonusDocId = sanitizeFirestoreDocId("refbonus_$referralId")
    val bonusDoc = referralBonusLedgerCol().document(bonusDocId)
    return try {
      val creditedNow =
        db.runTransaction { tx ->
          val refSnap = tx.get(refDoc)
          if (!refSnap.exists()) return@runTransaction false
          val rec = refSnap.toObject(FirestoreReferral::class.java) ?: return@runTransaction false
          if (rec.bonusCredited ||
            rec.status == com.example.model.ReferralStatus.REJECTED.name ||
            !rec.complianceVerified ||
            rec.suspiciousFlag ||
            rec.verifiedCumulativeDepositInr + 1e-6 < rec.targetDepositInr
          ) {
            return@runTransaction false
          }
          val bonusSnap = tx.get(bonusDoc)
          if (bonusSnap.exists()) return@runTransaction false

          val referrerDoc = userDocRef(rec.referrerUid)
          val referrerSnap = tx.get(referrerDoc)
          if (!referrerSnap.exists()) return@runTransaction false
          val refRewardTxId = sanitizeFirestoreDocId("reward_ref_$referralId")
          val refRewardDoc = rewardHistoryCol().document(refRewardTxId)
          val refRewardSnap = tx.get(refRewardDoc)
          val currentInr = (referrerSnap.getDouble("balanceInr") ?: 0.0)
          val nextInr = kotlin.math.round((currentInr + com.example.model.REFERRAL_BONUS_INR) * 100.0) / 100.0
          val nextUsdt = com.example.model.convertInrToUsdt(nextInr)
          val referrerName = referrerSnap.getString("displayName").orEmpty().ifBlank { rec.referrerPnpId }

          tx.set(
            bonusDoc,
            FirestoreReferralBonus.toCreateMap(
              referralId = referralId,
              referrerUid = rec.referrerUid,
              referredUid = rec.referredUid,
              createdAtLabel = createdAtLabel,
              note = "₹400 Referral Bonus after ₹10,000 verified deposits by ${rec.referredPnpId.ifBlank { rec.referredUid }}",
            ),
          )
          val bonusHistoryEntry =
            FirestoreReferral.reviewHistoryEntryMap(
              action = "₹400 Bonus Credited",
              actorEmail = actorUid,
              note = "Credited ₹400.00 bonus ($bonusDocId)",
              timestampLabel = createdAtLabel,
              timestampEpochMs = System.currentTimeMillis(),
            )
          tx.update(
            refDoc,
            mapOf(
              "status" to com.example.model.ReferralStatus.BONUS_CREDITED.name,
              "bonusCredited" to true,
              "bonusTransactionId" to bonusDocId,
              "bonusCreditedAtEpochMs" to System.currentTimeMillis(),
              "reviewHistory" to FieldValue.arrayUnion(bonusHistoryEntry),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.update(
            referrerDoc,
            mapOf(
              "balanceInr" to nextInr,
              "balanceUsdt" to nextUsdt,
              "lastReferralBonusId" to bonusDocId,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          if (!refRewardSnap.exists()) {
            tx.set(
              refRewardDoc,
              FirestoreRewardHistory.toCreateMap(
                RewardHistoryRecord(
                  id = refRewardTxId,
                  rewardTxId = refRewardTxId,
                  userId = rec.referrerUid,
                  userName = referrerName,
                  amountInr = com.example.model.REFERRAL_BONUS_INR,
                  rewardDateTime = createdAtLabel.ifBlank {
                    java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                      .format(java.util.Date())
                  },
                  createdAtEpochMs = System.currentTimeMillis(),
                  rewardType = "Referral Bonus",
                  status = "Credited",
                  note = "₹400 Referral Bonus for ${rec.referredPnpId.ifBlank { rec.referredUid }}",
                )
              ),
            )
          }
          true
        }.await()
      val _unused = actorUid
      Result.success(creditedNow)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, refDoc.path)
      Result.failure(e)
    }
  }

  suspend fun adminReviewReferral(
    referralId: String,
    approve: Boolean,
    reason: String,
    createdAtLabel: String,
  ): Result<Unit> {
    val adminUid = requireUserId()
    val actorEmail = auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: adminUid
    val refDoc = referralsCol().document(sanitizeFirestoreDocId(referralId))
    return try {
      if (!approve) {
        val cleanReason = reason.trim().take(240).ifBlank { "Rejected by Admin" }
        val rejectEntry =
          FirestoreReferral.reviewHistoryEntryMap(
            action = "Admin Rejected",
            actorEmail = actorEmail,
            note = cleanReason,
            timestampLabel = createdAtLabel,
          )
        refDoc.update(
          mapOf(
            "status" to com.example.model.ReferralStatus.REJECTED.name,
            "complianceVerified" to false,
            "reviewedByAdminId" to actorEmail,
            "rejectionReason" to cleanReason,
            "reviewHistory" to FieldValue.arrayUnion(rejectEntry),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
        return Result.success(Unit)
      }
      val approveEntry =
        FirestoreReferral.reviewHistoryEntryMap(
          action = "Admin Approved",
          actorEmail = actorEmail,
          note = reason.trim().take(240).ifBlank { "Compliance approved by Admin" },
          timestampLabel = createdAtLabel,
        )
      refDoc.update(
        mapOf(
          "suspiciousFlag" to false,
          "suspiciousReason" to "",
          "complianceVerified" to true,
          "reviewedByAdminId" to actorEmail,
          "rejectionReason" to "",
          "reviewHistory" to FieldValue.arrayUnion(approveEntry),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      settleQualifiedReferralBonusAtomically(referralId, createdAtLabel)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, refDoc.path)
      Result.failure(e)
    }
  }

  suspend fun flagReferralSuspicious(
    referralId: String,
    reason: String,
  ): Result<Unit> {
    val adminUid = requireUserId()
    val actorEmail = auth.currentUser?.email?.takeIf { it.isNotBlank() } ?: adminUid
    val refDoc = referralsCol().document(sanitizeFirestoreDocId(referralId))
    return try {
      val cleanReason = reason.trim().take(240).ifBlank { "Flagged for admin compliance review" }
      val flagEntry =
        FirestoreReferral.reviewHistoryEntryMap(
          action = "Flagged Suspicious",
          actorEmail = actorEmail,
          note = cleanReason,
          timestampLabel = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).format(java.util.Date()),
        )
      refDoc.update(
        mapOf(
          "suspiciousFlag" to true,
          "suspiciousReason" to cleanReason,
          "complianceVerified" to false,
          "reviewedByAdminId" to actorEmail,
          "reviewHistory" to FieldValue.arrayUnion(flagEntry),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, refDoc.path)
      Result.failure(e)
    }
  }

  open fun observeMyReferrals(expectedUid: String): Flow<List<com.example.model.ReferralRecord>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    emitAll(
      referralsCol()
        .whereEqualTo("referrerUid", uid)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreReferral::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
            .sortedByDescending { it.updatedAtEpochMs }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptyList())
        }
    )
  }

  open fun observeMyReferralBonuses(
    expectedUid: String,
  ): Flow<List<com.example.model.ReferralBonusTransaction>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    emitAll(
      referralBonusLedgerCol()
        .whereEqualTo("referrerUid", uid)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreReferralBonus::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
            .sortedByDescending { it.createdAtEpochMs }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptyList())
        }
    )
  }

  fun observeAllReferralsForAdmin(): Flow<List<com.example.model.ReferralRecord>> = flow {
    requireUserId()
    emitAll(
      referralsCol()
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreReferral::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
            .sortedByDescending { it.updatedAtEpochMs }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptyList())
        }
    )
  }

  fun observeAllReferralBonusesForAdmin(): Flow<List<com.example.model.ReferralBonusTransaction>> = flow {
    requireUserId()
    emitAll(
      referralBonusLedgerCol()
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreReferralBonus::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
            .sortedByDescending { it.createdAtEpochMs }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptyList())
        }
    )
  }

  // --- USDT Wallets (/users/{uid}/usdtWallets) ---

  open fun observeUserUsdtWallets(expectedUid: String): Flow<List<UserUsdtWallet>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    val path = "users/$uid/usdtWallets"
    emitAll(
      usdtWalletsCol(uid)
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreUsdtWallet::class.java,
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
          emit(emptyList())
        }
    )
  }

  suspend fun saveUsdtWallet(wallet: UserUsdtWallet): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/usdtWallets"
    return try {
      val uid = requireUserId()
      require(isValidUsdtWithdrawalAddress(wallet.walletAddress, wallet.network)) {
        "Invalid ${wallet.network.shortName} USDT wallet address."
      }
      val docId = sanitizeFirestoreDocId(wallet.id.ifBlank { "uw_${System.currentTimeMillis()}" })
      val ref = usdtWalletsCol(uid).document(docId)
      docPath = ref.path
      db.runTransaction { tx ->
        val existing = tx.get(ref)
        if (existing.exists()) {
          tx.update(ref, FirestoreUsdtWallet.toUpdateMap(wallet))
        } else {
          tx.set(ref, FirestoreUsdtWallet.toCreateMap(uid, wallet))
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun deleteUsdtWallet(walletId: String): Result<Unit> {
    var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/usdtWallets/$walletId"
    return try {
      val uid = requireUserId()
      val docId = sanitizeFirestoreDocId(walletId)
      val ref = usdtWalletsCol(uid).document(docId)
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

  // --- Atomic Global 8-Character Order ID Reservation (/orderIds/{orderId}) ---

  suspend fun allocateUniqueOrderId(
    orderKind: String,
    localExistingCodes: Set<String> = emptySet(),
  ): String {
    val uid = auth.currentUser?.uid ?: return OrderIdGenerator.generateUniqueOrderCode(localExistingCodes)
    val tried = localExistingCodes.toMutableSet()
    repeat(12) {
      val candidate = OrderIdGenerator.generateUniqueOrderCode(tried)
      tried.add(candidate)
      val ref = orderIdsCol().document(candidate)
      val reserved =
        runCatching {
          db.runTransaction { tx ->
            if (tx.get(ref).exists()) return@runTransaction false
            tx.set(
              ref,
              mapOf(
                "orderId" to candidate,
                "ownerUid" to uid,
                "orderKind" to orderKind.take(32).ifBlank { "ORDER" },
                "createdAt" to FieldValue.serverTimestamp(),
              ),
            )
            true
          }.await()
        }.getOrNull()
      if (reserved == true) return candidate
    }
    return OrderIdGenerator.generateUniqueOrderCode(tried)
  }

  // --- Global Searchable Order Records & Status History (/orderRecords/{orderCode}) ---

  suspend fun upsertOrderRecord(summary: AdminOrderSearchResult): Result<Unit> {
    val code = summary.orderCode.trim()
    if (code.isEmpty()) return Result.success(Unit)
    val docId = sanitizeFirestoreDocId(code)
    val ref = orderRecordsCol().document(docId)
    return try {
      val uid = requireUserId()
      val ownerUid = summary.userId.ifBlank { uid }
      db.runTransaction { tx ->
        val snap = tx.get(ref)
        if (!snap.exists()) {
          tx.set(ref, FirestoreOrderRecord.toCreateMap(summary.copy(orderCode = docId, userId = ownerUid)))
        } else {
          val existingModel = snap.toObject(FirestoreOrderRecord::class.java)?.toDomain()
          val mergedHistory =
            if (summary.statusHistory.size >= (existingModel?.statusHistory?.size ?: 0)) {
              summary.statusHistory
            } else {
              existingModel?.statusHistory.orEmpty()
            }
          tx.update(
            ref,
            mapOf(
              "currentStatus" to summary.currentStatus.take(64),
              "statusHistory" to FirestoreWithdrawal.encodeStatusHistory(mergedHistory),
              "transactionId" to summary.transactionId.ifBlank { existingModel?.transactionId.orEmpty() }.take(128),
              "payoutWallet" to summary.payoutWallet.ifBlank { existingModel?.payoutWallet.orEmpty() }.take(128),
              "payoutUpi" to summary.payoutUpi.ifBlank { existingModel?.payoutUpi.orEmpty() }.take(128),
              "paymentMethod" to summary.paymentMethod.ifBlank { existingModel?.paymentMethod.orEmpty() }.take(80),
              "updatedAtEpochMs" to summary.updatedAtEpochMs.coerceAtLeast(System.currentTimeMillis()),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun searchOrderRecordByCodeForAdmin(rawCode: String): Result<AdminOrderSearchResult?> {
    val cleanCode = OrderIdGenerator.normalize(rawCode)
    if (cleanCode.isEmpty()) return Result.success(null)
    val docId = sanitizeFirestoreDocId(cleanCode)
    return try {
      requireUserId()
      val exactSnap = orderRecordsCol().document(docId).get().await()
      if (exactSnap.exists()) {
        val model = exactSnap.toObject(FirestoreOrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (model != null) return Result.success(model.toDomain())
      }
      val byField =
        orderRecordsCol().whereEqualTo("orderCode", cleanCode).limit(1).get().await()
      val matchDoc = byField.documents.firstOrNull()
      if (matchDoc != null) {
        val model = matchDoc.toObject(FirestoreOrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (model != null) return Result.success(model.toDomain())
      }
      Result.success(null)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, "orderRecords/$docId")
      Result.failure(e)
    }
  }

  fun observeAllOrderRecordsForAdmin(): Flow<List<AdminOrderSearchResult>> = flow {
    requireUserId()
    emitAll(
      orderRecordsCol()
        .orderBy("updatedAtEpochMs", Query.Direction.DESCENDING)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreOrderRecord::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptyList())
        }
    )
  }

  fun observeMyOrderRecords(expectedUid: String): Flow<List<AdminOrderSearchResult>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    emitAll(
      orderRecordsCol()
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreOrderRecord::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptyList())
        }
    )
  }

  fun observeCustomBanks(): Flow<List<com.example.model.CustomBankRecord>> = flow {
    requireUserId()
    emitAll(
      customBanksCol()
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreCustomBank::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
            .sortedBy { it.bankName.lowercase() }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptyList())
        }
    )
  }

  suspend fun adminUpdateOrderBankName(
    summary: AdminOrderSearchResult,
    oldBankName: String,
    newBankName: String,
    adminUid: String,
    adminEmail: String,
    createdAtLabel: String,
    nowEpochMs: Long,
    addAsCustomBank: Boolean,
    customBankCategory: String = com.example.model.IndianBankCategory.CUSTOM.label,
  ): Result<Unit> {
    val code = OrderIdGenerator.normalize(summary.orderCode)
    val cleanBank = newBankName.trim().take(120)
    if (code.isEmpty() || cleanBank.length < 2) {
      return Result.failure(IllegalArgumentException("Valid order code and bank name required."))
    }
    val docId = sanitizeFirestoreDocId(code)
    val recordRef = orderRecordsCol().document(docId)
    val auditId = sanitizeFirestoreDocId("bankchg_${docId}_$nowEpochMs")
    return try {
      requireUserId()
      val updatedSummary =
        summary.copy(
          orderCode = docId,
          bankName = cleanBank,
          updatedAtEpochMs = nowEpochMs,
        )
      val snap = recordRef.get().await()
      if (!snap.exists()) {
        recordRef.set(FirestoreOrderRecord.toCreateMap(updatedSummary)).await()
      } else {
        recordRef.update(
          mapOf(
            "bankName" to cleanBank,
            "updatedAtEpochMs" to nowEpochMs,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }

      val targetUid = summary.userId.trim()
      if (targetUid.isNotEmpty() && !targetUid.startsWith("PNP-")) {
        val userOrderRef = ordersCol(targetUid).document(docId)
        val userOrderSnap = runCatching { userOrderRef.get().await() }.getOrNull()
        if (userOrderSnap?.exists() == true) {
          userOrderRef.update(
            mapOf(
              "bankName" to cleanBank,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
      }

      auditLogsCol().document(auditId).set(
        mapOf(
          "id" to auditId,
          "actorUid" to adminUid.trim().take(128),
          "actorEmail" to adminEmail.trim().take(160),
          "action" to "UPDATE_ORDER_BANK",
          "entityType" to "ORDER_BANK",
          "entityId" to docId,
          "orderCode" to docId,
          "oldBankName" to oldBankName.trim().take(120),
          "newBankName" to cleanBank,
          "summary" to "Updated Bank Name for order $docId: ${oldBankName.ifBlank { "(unset)" }} -> $cleanBank",
          "createdAt" to createdAtLabel.take(32),
          "createdAtEpochMs" to nowEpochMs,
        )
      ).await()

      if (addAsCustomBank) {
        val bankSlug =
          cleanBank.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(64)
            .ifBlank { "bank_$nowEpochMs" }
        val bankDocId = sanitizeFirestoreDocId("cb_$bankSlug")
        val customRecord =
          com.example.model.CustomBankRecord(
            id = bankDocId,
            bankName = cleanBank,
            category = customBankCategory.trim().ifBlank { com.example.model.IndianBankCategory.CUSTOM.label },
            addedByUid = adminUid.trim(),
            addedByEmail = adminEmail.trim(),
            createdAtEpochMs = nowEpochMs,
          )
        customBanksCol().document(bankDocId).set(FirestoreCustomBank.toCreateMap(customRecord)).await()
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, recordRef.path)
      Result.failure(e)
    }
  }

  // --- Immutable Reward History Ledger (/rewardHistory/{rewardTxId}) ---

  suspend fun recordRewardHistoryAtomically(record: RewardHistoryRecord): Result<Boolean> {
    if (record.amountInr <= 0.0 || record.rewardTxId.isBlank()) return Result.success(false)
    val docId = sanitizeFirestoreDocId(record.rewardTxId)
    val ref = rewardHistoryCol().document(docId)
    return try {
      val uid = requireUserId()
      val ownerUid = record.userId.ifBlank { uid }
      val inserted =
        db.runTransaction { tx ->
          if (tx.get(ref).exists()) return@runTransaction false
          tx.set(
            ref,
            FirestoreRewardHistory.toCreateMap(
              record.copy(id = docId, rewardTxId = docId, userId = ownerUid)
            ),
          )
          true
        }.await()
      Result.success(inserted)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, ref.path)
      Result.failure(e)
    }
  }

  open fun observeMyRewardHistory(expectedUid: String): Flow<List<RewardHistoryRecord>> = flow {
    val uid = requireUserId()
    require(uid == expectedUid) { "Authenticated UID mismatch" }
    emitAll(
      rewardHistoryCol()
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreRewardHistory::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
            .sortedByDescending { it.createdAtEpochMs }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptyList())
        }
    )
  }

  fun observeAllRewardHistoryForAdmin(): Flow<List<RewardHistoryRecord>> = flow {
    requireUserId()
    emitAll(
      rewardHistoryCol()
        .snapshots()
        .map { snap ->
          snap
            .toObjects(
              FirestoreRewardHistory::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
            .map { it.toDomain() }
            .sortedByDescending { it.createdAtEpochMs }
        }
        .catch { error ->
          if (error is CancellationException) throw error
          emit(emptyList())
        }
    )
  }

  suspend fun adminUpdateUserWithdrawalStage(
    targetUid: String,
    withdrawalId: String,
    status: WithdrawalStatusStage,
    statusMessage: String,
    transactionId: String,
    adminEmail: String,
    statusHistory: List<OrderStatusHistoryEntry>,
  ): Result<Unit> {
    val cleanUid = targetUid.trim()
    val docId = sanitizeFirestoreDocId(withdrawalId)
    val ref = withdrawalsCol(cleanUid).document(docId)
    return try {
      requireUserId()
      ref.update(
        mapOf(
          "status" to status.name,
          "statusMessage" to statusMessage.take(300),
          "transactionId" to transactionId.trim().take(128),
          "reviewedByAdminEmail" to adminEmail.trim().take(160),
          "statusHistory" to FirestoreWithdrawal.encodeStatusHistory(statusHistory),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }
}
