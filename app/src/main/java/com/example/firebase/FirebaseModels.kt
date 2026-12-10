package com.example.firebase

import androidx.annotation.Keep
import com.example.model.AdminOrderSearchResult
import com.example.model.BuyOrderRecord
import com.example.model.CurrencyType
import com.example.model.DemoOrder
import com.example.model.DemoTransaction
import com.example.model.OrderStatus
import com.example.model.OrderStatusHistoryEntry
import com.example.model.RewardHistoryRecord
import com.example.model.TransactionTab
import com.example.model.TxStatus
import com.example.model.UpiAccount
import com.example.model.UpiProvider
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtNetwork
import com.example.model.UserUsdtWallet
import com.example.model.WithdrawalMethodOption
import com.example.model.WithdrawalRecord
import com.example.model.WithdrawalStatusStage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

internal inline fun <reified T : Enum<T>> safeEnumValue(raw: String?, default: T): T {
  if (raw.isNullOrBlank()) return default
  return enumValues<T>().firstOrNull { it.name == raw } ?: default
}

internal fun sanitizeFirestoreDocId(raw: String): String {
  val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
  return cleaned.take(128).ifEmpty { "doc_${System.currentTimeMillis()}" }
}

@Keep
@IgnoreExtraProperties
data class FirestoreUserAccount(
  val uid: String = "",
  val displayName: String = "",
  val email: String? = null,
  val mobileNumber: String? = null,
  val pnpAccountId: String = "",
  val tierLabel: String = "Standard Member",
  val invitationCode: String = "",
  val invitationLink: String = "",
  val payoutWallet: String = "",
  val payoutAccount: String = "",
  val payoutUpi: String = "",
  val avatarPath: String? = null,
  val preferredCurrency: String = CurrencyType.INR.name,
  val selectedUsdtNetwork: String = UsdtNetwork.BSC_BEP20.name,
  val scoreTier: String = "Tier A (1 pt = ₹1.00)",
  val scoreConversionRate: Double = 1.0,
  val balanceInr: Double = 0.0,
  val balanceUsdt: Double = 0.0,
  val previewRewardInr: Double = 0.0,
  val actualPayableRewardInr: Double = 0.0,
  val previewPendingInr: Double = 0.0,
  val currentScore: Double = 0.0,
  val redeemedPoints: Double = 0.0,
  val coins: Double = 0.0,
  val redeemedCoins: Double = 0.0,
  val totalDepositsInr: Double = 0.0,
  val totalRedemptionsInr: Double = 0.0,
  val totalPurchasesInr: Double = 0.0,
  val lifetimeAddingInr: Double = 0.0,
  val dailyAddingInr: Double = 0.0,
  val claimedDailyReward: Boolean = false,
  val claimedLifetimeRewards: List<String> = emptyList(),
  val registrationCashbackCredited: Boolean = false,
  val referredByUserId: String = "",
  val referredByCode: String = "",
  val role: String = "USER",
  val accountFrozen: Boolean = false,
  val reservedWithdrawalInr: Double = 0.0,
  val lastReferralBonusId: String? = null,
  val linkedUids: List<String> = emptyList(),
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toCreateMap(): Map<String, Any> =
    linkedMapOf<String, Any?>(
      "uid" to uid,
      "displayName" to displayName.trim().take(80).ifEmpty { "PNP User" },
      "email" to email?.trim()?.take(160)?.takeIf { it.isNotEmpty() },
      "mobileNumber" to mobileNumber?.trim()?.take(32)?.takeIf { it.isNotEmpty() },
      "pnpAccountId" to pnpAccountId.trim().take(64).ifEmpty { "PNP849201" },
      "tierLabel" to tierLabel.trim().take(64),
      "invitationCode" to invitationCode.trim().take(64),
      "invitationLink" to invitationLink.trim().take(256),
      "payoutWallet" to payoutWallet.trim().take(128),
      "payoutAccount" to payoutAccount.trim().take(64),
      "payoutUpi" to payoutUpi.trim().take(128),
      "avatarPath" to avatarPath?.trim()?.take(512)?.takeIf { it.isNotEmpty() },
      "preferredCurrency" to safeEnumValue(preferredCurrency, CurrencyType.INR).name,
      "selectedUsdtNetwork" to safeEnumValue(selectedUsdtNetwork, UsdtNetwork.BSC_BEP20).name,
      "scoreTier" to scoreTier.trim().take(64),
      "scoreConversionRate" to scoreConversionRate.coerceAtLeast(0.01),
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
      "claimedLifetimeRewards" to claimedLifetimeRewards.take(20),
      "registrationCashbackCredited" to registrationCashbackCredited,
      "linkedUids" to linkedUids.distinct().take(20),
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    ).filterValues { it != null }.mapValues { it.value!! }
}

class IdentityConflictException(message: String) : IllegalStateException(message)

fun identityLinkDocId(identityType: String, normalizedValue: String): String {
  val cleanType = identityType.trim().lowercase().replace(Regex("[^a-z0-9]"), "")
  val cleanVal = normalizedValue.trim().lowercase()
  val digest =
    java.security.MessageDigest.getInstance("SHA-256")
      .digest("$cleanType:$cleanVal".toByteArray(Charsets.UTF_8))
      .joinToString("") { "%02x".format(it) }
  return "${cleanType}_${digest.take(40)}"
}

@Keep
@IgnoreExtraProperties
data class FirestoreIdentityLink(
  @DocumentId val id: String = "",
  val identityType: String = "",
  val identityKey: String = "",
  val primaryUid: String = "",
  val pnpAccountId: String = "",
  val linkedUids: List<String> = emptyList(),
  val displayName: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  companion object {
    fun toCreateMap(
      identityType: String,
      identityKey: String,
      primaryUid: String,
      pnpAccountId: String,
      linkedUids: List<String>,
      displayName: String,
    ): Map<String, Any> =
      linkedMapOf(
        "identityType" to identityType.trim().lowercase().take(16),
        "identityKey" to identityKey.trim().lowercase().take(160),
        "primaryUid" to primaryUid.trim().take(128),
        "pnpAccountId" to pnpAccountId.trim().take(64),
        "linkedUids" to linkedUids.distinct().take(20),
        "displayName" to displayName.trim().take(80).ifEmpty { "PNP Member" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
  }
}

object FirestoreRegistrationCashback {
  fun toCreateMap(
    uid: String,
    amountInr: Double,
    amountUsdt: Double,
    transactionId: String,
    orderCode: String,
    note: String,
  ): Map<String, Any> =
    mapOf(
      "uid" to uid,
      "amountInr" to amountInr,
      "amountUsdt" to amountUsdt,
      "currency" to CurrencyType.INR.name,
      "transactionId" to transactionId,
      "orderCode" to orderCode,
      "status" to TxStatus.SUCCESS.name,
      "note" to note.trim().take(200),
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreOrder(
  @DocumentId val id: String = "",
  val userId: String = "",
  val orderCode: String = "",
  val inrAmount: Double = 200.0,
  val rewardAmount: Double = 0.0,
  val expirySecondsRemaining: Long = 0L,
  val instructions: String = "",
  val bankName: String = "",
  val payeeAccount: String = "",
  val payeeName: String = "",
  val ifscCode: String = "",
  val paymentType: String = "",
  val payoutWallet: String = "",
  val payoutAccount: String = "",
  val payoutUpi: String = "",
  val status: String = OrderStatus.AWAITING_PAYMENT.name,
  val voucherUri: String? = null,
  val hasSampleVoucher: Boolean = false,
  val cashbackOrder: Boolean = false,
  val createdAtLabel: String = "",
  val paymentExpiresAtEpochMs: Long? = null,
  val screenshotUploaded: Boolean = false,
  val screenshotUploadedAtEpochMs: Long? = null,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toDomain(): DemoOrder =
    DemoOrder(
      orderCode = orderCode,
      inrAmount = inrAmount,
      rewardAmount = rewardAmount,
      expirySecondsRemaining = expirySecondsRemaining.toInt().coerceAtLeast(0),
      instructions = instructions,
      bankName = bankName,
      payeeAccount = payeeAccount,
      payeeName = payeeName,
      ifscCode = ifscCode,
      paymentType = paymentType,
      payoutWallet = payoutWallet,
      payoutAccount = payoutAccount,
      payoutUpi = payoutUpi,
      status = safeEnumValue(status, OrderStatus.AWAITING_PAYMENT),
      voucherUri = voucherUri,
      hasSampleVoucher = hasSampleVoucher,
      createdAt = createdAtLabel,
      isCashbackOrder = cashbackOrder,
      createdAtEpochMs = createdAt?.toDate()?.time ?: 0L,
      paymentExpiresAtEpochMs = paymentExpiresAtEpochMs,
      screenshotUploaded = screenshotUploaded || !voucherUri.isNullOrBlank(),
      screenshotUploadedAtEpochMs = screenshotUploadedAtEpochMs,
    )

  companion object {
    fun toCreateMap(uid: String, order: DemoOrder): Map<String, Any> =
      linkedMapOf<String, Any?>(
        "userId" to uid,
        "orderCode" to order.orderCode.trim().take(64),
        "inrAmount" to order.inrAmount.coerceAtLeast(1.0),
        "rewardAmount" to order.rewardAmount.coerceAtLeast(0.0),
        "expirySecondsRemaining" to order.expirySecondsRemaining.coerceAtLeast(0),
        "instructions" to order.instructions.take(500),
        "bankName" to order.bankName.trim().take(120),
        "payeeAccount" to order.payeeAccount.take(64),
        "payeeName" to order.payeeName.take(80),
        "ifscCode" to order.ifscCode.take(32),
        "paymentType" to order.paymentType.take(64),
        "payoutWallet" to order.payoutWallet.take(128),
        "payoutAccount" to order.payoutAccount.take(64),
        "payoutUpi" to order.payoutUpi.take(128),
        "status" to order.status.name,
        "voucherUri" to order.voucherUri?.take(512)?.takeIf { it.isNotBlank() },
        "hasSampleVoucher" to order.hasSampleVoucher,
        "cashbackOrder" to order.isCashbackOrder,
        "createdAtLabel" to order.createdAt.take(32),
        "paymentExpiresAtEpochMs" to order.paymentExpiresAtEpochMs?.coerceAtLeast(0L),
        "screenshotUploaded" to order.screenshotUploaded,
        "screenshotUploadedAtEpochMs" to order.screenshotUploadedAtEpochMs?.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }.mapValues { it.value!! }
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreUsdtDeposit(
  @DocumentId val id: String = "",
  val userId: String = "",
  val orderCode: String = "",
  val network: String = UsdtNetwork.BSC_BEP20.name,
  val recipientAddress: String = "",
  val tokenContract: String = "",
  val requestedAmountUsdt: Double = 10.0,
  val verifiedAmountUsdt: Double? = null,
  val txHash: String? = null,
  val status: String = TxStatus.PENDING.name,
  val verificationMessage: String = "",
  val createdAtLabel: String = "",
  val creditedToBalance: Boolean = false,
  val screenshotUri: String? = null,
  val awaitingPayment: Boolean = true,
  val paymentExpiresAtEpochMs: Long? = null,
  val reviewStartedAtEpochMs: Long? = null,
  val reviewExpiresAtEpochMs: Long? = null,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toDomain(): UsdtDepositRecord =
    UsdtDepositRecord(
      id = id,
      orderCode = orderCode,
      network = safeEnumValue(network, UsdtNetwork.BSC_BEP20),
      recipientAddress = recipientAddress,
      tokenContract = tokenContract,
      requestedAmountUsdt = requestedAmountUsdt,
      verifiedAmountUsdt = verifiedAmountUsdt,
      txHash = txHash,
      status = safeEnumValue(status, TxStatus.PENDING),
      verificationMessage = verificationMessage,
      createdAt = createdAtLabel,
      creditedToBalance = creditedToBalance,
      screenshotUri = screenshotUri,
      isAwaitingPayment = awaitingPayment,
      paymentExpiresAtEpochMs = paymentExpiresAtEpochMs,
      reviewStartedAtEpochMs = reviewStartedAtEpochMs,
      reviewExpiresAtEpochMs = reviewExpiresAtEpochMs,
      createdAtEpochMs = createdAt?.toDate()?.time ?: 0L,
    )

  companion object {
    fun toCreateMap(uid: String, record: UsdtDepositRecord): Map<String, Any> =
      linkedMapOf<String, Any?>(
        "userId" to uid,
        "orderCode" to record.orderCode.trim().take(64).ifEmpty { record.id.take(64) },
        "network" to record.network.name,
        "recipientAddress" to record.recipientAddress.take(128).ifEmpty { record.network.walletAddress },
        "tokenContract" to record.tokenContract.take(128).ifEmpty { record.network.usdtContractAddress },
        "requestedAmountUsdt" to record.requestedAmountUsdt.coerceIn(10.0, 1000.0),
        "verifiedAmountUsdt" to record.verifiedAmountUsdt?.coerceAtLeast(0.0),
        "txHash" to record.txHash?.take(128)?.takeIf { it.isNotBlank() },
        "status" to record.status.name,
        "verificationMessage" to record.verificationMessage.take(400),
        "createdAtLabel" to record.createdAt.take(32),
        "creditedToBalance" to record.creditedToBalance,
        "screenshotUri" to record.screenshotUri?.take(512)?.takeIf { it.isNotBlank() },
        "awaitingPayment" to record.isAwaitingPayment,
        "paymentExpiresAtEpochMs" to record.paymentExpiresAtEpochMs?.coerceAtLeast(0L),
        "reviewStartedAtEpochMs" to record.reviewStartedAtEpochMs?.coerceAtLeast(0L),
        "reviewExpiresAtEpochMs" to record.reviewExpiresAtEpochMs?.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }.mapValues { it.value!! }
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreWithdrawal(
  @DocumentId val id: String = "",
  val userId: String = "",
  val requestId: String = "",
  val mode: String = WithdrawalMethodOption.INR_MANUAL.name,
  val currency: String = CurrencyType.INR.name,
  val amount: Double = 500.0,
  val amountInrEquivalent: Double = 500.0,
  val destination: String = "",
  val usdtNetwork: String? = null,
  val status: String = WithdrawalStatusStage.PENDING.name,
  val statusMessage: String = "",
  val qualifyingBonusInr: Double = 0.0,
  val createdAtLabel: String = "",
  val userName: String = "",
  val payoutWallet: String = "",
  val transactionId: String = "",
  val reviewedByAdminEmail: String? = null,
  val statusHistory: List<Map<String, Any>> = emptyList(),
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toDomain(): WithdrawalRecord =
    WithdrawalRecord(
      id = id,
      requestId = requestId,
      mode = safeEnumValue(mode, WithdrawalMethodOption.INR_MANUAL),
      currency = safeEnumValue(currency, CurrencyType.INR),
      amount = amount,
      amountInrEquivalent = amountInrEquivalent,
      destination = destination,
      usdtNetwork = usdtNetwork?.let { safeEnumValue(it, UsdtNetwork.BSC_BEP20) },
      status = safeEnumValue(status, WithdrawalStatusStage.PENDING),
      statusMessage = statusMessage,
      qualifyingBonusInr = qualifyingBonusInr,
      createdAt = createdAtLabel,
      createdAtEpochMs = createdAt?.toDate()?.time ?: 0L,
      userId = userId,
      userName = userName,
      payoutWallet = payoutWallet,
      transactionId = transactionId,
      reviewedByAdminEmail = reviewedByAdminEmail,
      statusHistory =
        statusHistory.map { m ->
          OrderStatusHistoryEntry(
            status = (m["status"] as? String).orEmpty(),
            changedAtLabel = (m["changedAtLabel"] as? String).orEmpty(),
            changedAtEpochMs = (m["changedAtEpochMs"] as? Number)?.toLong() ?: 0L,
            changedBy = (m["changedBy"] as? String).orEmpty(),
            note = (m["note"] as? String).orEmpty(),
          )
        },
    )

  companion object {
    fun encodeStatusHistory(entries: List<OrderStatusHistoryEntry>): List<Map<String, Any>> =
      entries.takeLast(30).map { sh ->
        mapOf(
          "status" to sh.status.take(64),
          "changedAtLabel" to sh.changedAtLabel.take(32),
          "changedAtEpochMs" to sh.changedAtEpochMs.coerceAtLeast(0L),
          "changedBy" to sh.changedBy.take(160),
          "note" to sh.note.take(240),
        )
      }

    fun toCreateMap(uid: String, record: WithdrawalRecord): Map<String, Any> =
      linkedMapOf<String, Any?>(
        "userId" to uid,
        "requestId" to record.requestId.trim().take(128).ifEmpty { record.id.take(128) },
        "mode" to record.mode.name,
        "currency" to record.currency.name,
        "amount" to record.amount.coerceAtLeast(0.01),
        "amountInrEquivalent" to record.amountInrEquivalent.coerceAtLeast(0.01),
        "destination" to record.destination.trim().take(128),
        "usdtNetwork" to record.usdtNetwork?.name,
        "status" to record.status.name,
        "statusMessage" to record.statusMessage.take(300),
        "qualifyingBonusInr" to record.qualifyingBonusInr.coerceAtLeast(0.0),
        "createdAtLabel" to record.createdAt.take(32),
        "userName" to record.userName.take(80),
        "payoutWallet" to record.payoutWallet.take(128),
        "transactionId" to record.transactionId.take(128),
        "reviewedByAdminEmail" to record.reviewedByAdminEmail?.take(160),
        "statusHistory" to encodeStatusHistory(record.statusHistory),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }.mapValues { it.value!! }
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreTransaction(
  @DocumentId val id: String = "",
  val userId: String = "",
  val orderCode: String = "",
  val title: String = "",
  val tab: String = TransactionTab.RECEIVE.name,
  val currency: String = CurrencyType.INR.name,
  val amount: Double = 0.0,
  val rewardAmount: Double = 0.0,
  val dateLabel: String = "",
  val status: String = TxStatus.PENDING.name,
  val cashbackOrder: Boolean = false,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toDomain(): DemoTransaction {
    val createdMs = createdAt?.toDate()?.time ?: 0L
    val updatedMs = updatedAt?.toDate()?.time ?: createdMs
    return DemoTransaction(
      id = id,
      orderCode = orderCode,
      title = title,
      tab = safeEnumValue(tab, TransactionTab.RECEIVE),
      currency = safeEnumValue(currency, CurrencyType.INR),
      amount = amount,
      rewardAmount = rewardAmount,
      date = dateLabel,
      status = safeEnumValue(status, TxStatus.PENDING),
      createdAtEpochMs = createdMs,
      isCashbackOrder = cashbackOrder,
      updatedAtEpochMs = updatedMs,
    )
  }

  companion object {
    fun toCreateMap(uid: String, tx: DemoTransaction): Map<String, Any> =
      linkedMapOf<String, Any?>(
        "userId" to uid,
        "orderCode" to tx.orderCode.trim().take(64).ifEmpty { tx.id.take(64) },
        "title" to tx.title.trim().take(120).ifEmpty { "PNP Transaction" },
        "tab" to tx.tab.name,
        "currency" to tx.currency.name,
        "amount" to tx.amount.coerceAtLeast(0.0),
        "rewardAmount" to tx.rewardAmount.coerceAtLeast(0.0),
        "dateLabel" to tx.date.take(32),
        "status" to tx.status.name,
        "cashbackOrder" to tx.isCashbackOrder,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }.mapValues { it.value!! }
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreUpiAccount(
  @DocumentId val id: String = "",
  val userId: String = "",
  val provider: String = UpiProvider.PHONEPE.displayName,
  val upiId: String = "",
  val verified: Boolean = false,
  val enabled: Boolean = true,
  val verificationStatus: String = "",
  val verifiedAtEpochMs: Long? = null,
  val verificationExpiresAtEpochMs: Long? = null,
  val verificationProvider: String = "",
  val verificationMessage: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toDomain(): UpiAccount {
    val matchedProvider =
      UpiProvider.entries.firstOrNull {
        it.displayName.equals(provider, ignoreCase = true) ||
          it.id.equals(provider, ignoreCase = true) ||
          it.name.equals(provider, ignoreCase = true)
      } ?: UpiProvider.PHONEPE
    val defaultStatus =
      if (verified) com.example.model.UpiVerificationStatus.VERIFIED
      else com.example.model.UpiVerificationStatus.NOT_VERIFIED
    val parsedStatus = safeEnumValue(verificationStatus, defaultStatus)
    return UpiAccount(
      id = id,
      provider = matchedProvider,
      upiId = upiId,
      isVerified = verified,
      isEnabled = enabled,
      verifiedAtEpochMs = verifiedAtEpochMs,
      verificationExpiresAtEpochMs = verificationExpiresAtEpochMs,
      verificationProvider = verificationProvider,
      verificationMessage = verificationMessage,
      verificationStatus = parsedStatus,
    )
  }

  companion object {
    fun toCreateMap(uid: String, account: UpiAccount): Map<String, Any> =
      linkedMapOf<String, Any?>(
        "userId" to uid,
        "provider" to account.provider.displayName.take(40),
        "upiId" to account.upiId.trim().take(100),
        "verified" to account.isVerified,
        "enabled" to account.isEnabled,
        "verificationStatus" to account.resolvedVerificationStatus().name,
        "verifiedAtEpochMs" to account.verifiedAtEpochMs,
        "verificationExpiresAtEpochMs" to account.verificationExpiresAtEpochMs,
        "verificationProvider" to account.verificationProvider.take(64),
        "verificationMessage" to account.verificationMessage.take(240),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }.mapValues { it.value!! }
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreReferralCode(
  @DocumentId val id: String = "",
  val code: String = "",
  val referrerUid: String = "",
  val referrerPnpId: String = "",
  val referrerDisplayName: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  companion object {
    fun toCreateMap(
      code: String,
      referrerUid: String,
      referrerPnpId: String,
      referrerDisplayName: String,
    ): Map<String, Any> =
      linkedMapOf(
        "code" to code.trim().take(64),
        "referrerUid" to referrerUid.trim().take(128),
        "referrerPnpId" to referrerPnpId.trim().take(64),
        "referrerDisplayName" to referrerDisplayName.trim().take(80).ifEmpty { "PNP Member" },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreReferral(
  @DocumentId val id: String = "",
  val referrerUid: String = "",
  val referrerPnpId: String = "",
  val referrerCode: String = "",
  val referrerName: String = "",
  val referrerNormalizedMobile: String = "",
  val referredUid: String = "",
  val referredPnpId: String = "",
  val referredDisplayName: String = "",
  val referredNormalizedMobile: String = "",
  val referralDate: String = "",
  val referralType: String = "Deposit Qualification (₹10,000 -> ₹400)",
  val status: String = com.example.model.ReferralStatus.PENDING_QUALIFICATION.name,
  val verifiedCumulativeDepositInr: Double = 0.0,
  val targetDepositInr: Double = com.example.model.REFERRAL_DEPOSIT_TARGET_INR,
  val creditedDepositTxIds: List<String> = emptyList(),
  val bonusAmountInr: Double = com.example.model.REFERRAL_BONUS_INR,
  val bonusCredited: Boolean = false,
  val bonusTransactionId: String? = null,
  val bonusCreditedAtEpochMs: Long? = null,
  val attributionSource: String = com.example.model.ReferralAttributionSource.MANUAL_CODE.name,
  val apkDownloaded: Boolean = false,
  val suspiciousFlag: Boolean = false,
  val suspiciousReason: String = "",
  val complianceVerified: Boolean = true,
  val reviewedByAdminId: String? = null,
  val rejectionReason: String = "",
  val reviewHistory: List<Map<String, Any>> = emptyList(),
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toDomain(): com.example.model.ReferralRecord {
    val createdMs = createdAt?.toDate()?.time ?: 0L
    val updatedMs = updatedAt?.toDate()?.time ?: createdMs
    val parsedHistory =
      reviewHistory.mapNotNull { entry ->
        val action = entry["action"] as? String ?: return@mapNotNull null
        com.example.model.ReferralReviewHistoryEntry(
          action = action,
          actorEmail = (entry["actorEmail"] as? String).orEmpty(),
          note = (entry["note"] as? String).orEmpty(),
          timestampLabel = (entry["timestampLabel"] as? String).orEmpty(),
          timestampEpochMs = (entry["timestampEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }
    return com.example.model.ReferralRecord(
      referralId = id.ifBlank { "ref_$referredUid" },
      referrerUserId = referrerPnpId.ifBlank { referrerUid },
      referrerCode = referrerCode,
      referrerName = referrerName,
      referrerNormalizedMobile = referrerNormalizedMobile,
      referredUserId = referredPnpId.ifBlank { referredUid },
      referredDisplayName = referredDisplayName,
      referredNormalizedMobile = referredNormalizedMobile,
      referralDate = referralDate,
      createdAtEpochMs = createdMs,
      updatedAtEpochMs = updatedMs,
      referralType = referralType.ifBlank { "Deposit Qualification (₹10,000 -> ₹400)" },
      status = safeEnumValue(status, com.example.model.ReferralStatus.PENDING_QUALIFICATION),
      verifiedCumulativeDepositInr = verifiedCumulativeDepositInr,
      targetDepositInr = targetDepositInr,
      creditedDepositTxIds = creditedDepositTxIds.toSet(),
      bonusAmountInr = bonusAmountInr,
      bonusCredited = bonusCredited,
      bonusTransactionId = bonusTransactionId,
      bonusCreditedAtEpochMs = bonusCreditedAtEpochMs,
      attributionSource =
        safeEnumValue(
          attributionSource,
          com.example.model.ReferralAttributionSource.MANUAL_CODE,
        ),
      apkDownloaded = apkDownloaded,
      suspiciousFlag = suspiciousFlag,
      suspiciousReason = suspiciousReason,
      complianceVerified = complianceVerified,
      reviewedByAdminId = reviewedByAdminId,
      rejectionReason = rejectionReason,
      reviewHistory = parsedHistory,
    )
  }

  companion object {
    fun reviewHistoryEntryMap(
      action: String,
      actorEmail: String,
      note: String,
      timestampLabel: String,
      timestampEpochMs: Long = System.currentTimeMillis(),
    ): Map<String, Any> =
      linkedMapOf(
        "action" to action.take(80),
        "actorEmail" to actorEmail.take(160),
        "note" to note.take(240),
        "timestampLabel" to timestampLabel.take(32),
        "timestampEpochMs" to timestampEpochMs,
      )

    fun toCreateMap(
      referrerUid: String,
      referrerPnpId: String,
      referrerCode: String,
      referrerName: String = "",
      referrerNormalizedMobile: String = "",
      referredUid: String,
      referredPnpId: String,
      referredDisplayName: String,
      referredNormalizedMobile: String = "",
      referralDate: String,
      attributionSource: com.example.model.ReferralAttributionSource,
      apkDownloaded: Boolean,
      referralType: String = "Deposit Qualification (₹10,000 -> ₹400)",
      reviewHistory: List<Map<String, Any>> = emptyList(),
    ): Map<String, Any> =
      linkedMapOf<String, Any>(
        "referrerUid" to referrerUid,
        "referrerPnpId" to referrerPnpId.take(64),
        "referrerCode" to referrerCode.take(64),
        "referrerName" to referrerName.trim().take(80),
        "referrerNormalizedMobile" to referrerNormalizedMobile.trim().take(32),
        "referredUid" to referredUid,
        "referredPnpId" to referredPnpId.take(64),
        "referredDisplayName" to referredDisplayName.trim().take(80).ifEmpty { "PNP User" },
        "referredNormalizedMobile" to referredNormalizedMobile.trim().take(32),
        "referralDate" to referralDate.take(32),
        "referralType" to referralType.take(80),
        "status" to com.example.model.ReferralStatus.PENDING_QUALIFICATION.name,
        "verifiedCumulativeDepositInr" to 0.0,
        "targetDepositInr" to com.example.model.REFERRAL_DEPOSIT_TARGET_INR,
        "creditedDepositTxIds" to emptyList<String>(),
        "bonusAmountInr" to com.example.model.REFERRAL_BONUS_INR,
        "bonusCredited" to false,
        "attributionSource" to attributionSource.name,
        "apkDownloaded" to apkDownloaded,
        "suspiciousFlag" to false,
        "suspiciousReason" to "",
        "complianceVerified" to true,
        "rejectionReason" to "",
        "reviewHistory" to reviewHistory,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreReferralBonus(
  @DocumentId val id: String = "",
  val referralId: String = "",
  val referrerUid: String = "",
  val referredUid: String = "",
  val amountInr: Double = com.example.model.REFERRAL_BONUS_INR,
  val amountUsdt: Double = com.example.model.convertInrToUsdt(com.example.model.REFERRAL_BONUS_INR),
  val status: String = TxStatus.SUCCESS.name,
  val note: String = "",
  val createdAtLabel: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toDomain(): com.example.model.ReferralBonusTransaction =
    com.example.model.ReferralBonusTransaction(
      bonusTxId = id,
      referralId = referralId,
      referrerUserId = referrerUid,
      referredUserId = referredUid,
      amountInr = amountInr,
      amountUsdt = amountUsdt,
      walletTransactionId = "wtx-$id",
      createdAt = createdAtLabel,
      createdAtEpochMs = createdAt?.toDate()?.time ?: 0L,
      status = safeEnumValue(status, TxStatus.SUCCESS),
      note = note,
    )

  companion object {
    fun toCreateMap(
      referralId: String,
      referrerUid: String,
      referredUid: String,
      createdAtLabel: String,
      note: String,
    ): Map<String, Any> =
      linkedMapOf(
        "referralId" to referralId,
        "referrerUid" to referrerUid,
        "referredUid" to referredUid,
        "amountInr" to com.example.model.REFERRAL_BONUS_INR,
        "amountUsdt" to com.example.model.convertInrToUsdt(com.example.model.REFERRAL_BONUS_INR),
        "status" to TxStatus.SUCCESS.name,
        "note" to note.take(240),
        "createdAtLabel" to createdAtLabel.take(32),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreUsdtWallet(
  @DocumentId val id: String = "",
  val userId: String = "",
  val network: String = UsdtNetwork.TRON_TRC20.name,
  val walletAddress: String = "",
  val label: String = "",
  val createdAtLabel: String = "",
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toDomain(): UserUsdtWallet {
    val createdMs = createdAt?.toDate()?.time ?: 0L
    val updatedMs = updatedAt?.toDate()?.time ?: createdMs
    return UserUsdtWallet(
      id = id,
      userId = userId,
      network = safeEnumValue(network, UsdtNetwork.TRON_TRC20),
      walletAddress = walletAddress,
      label = label,
      createdAt = createdAtLabel,
      createdAtEpochMs = createdMs,
      updatedAtEpochMs = updatedMs,
    )
  }

  companion object {
    fun toCreateMap(uid: String, wallet: UserUsdtWallet): Map<String, Any> =
      linkedMapOf<String, Any?>(
        "userId" to uid,
        "network" to wallet.network.name,
        "walletAddress" to wallet.walletAddress.trim().take(128),
        "label" to wallet.label.trim().take(64),
        "createdAtLabel" to wallet.createdAt.take(32),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      ).filterValues { it != null }.mapValues { it.value!! }

    fun toUpdateMap(wallet: UserUsdtWallet): Map<String, Any> =
      mapOf(
        "network" to wallet.network.name,
        "walletAddress" to wallet.walletAddress.trim().take(128),
        "label" to wallet.label.trim().take(64),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreOrderRecord(
  @DocumentId val id: String = "",
  val orderCode: String = "",
  val userId: String = "",
  val userName: String = "",
  val amountInr: Double = 0.0,
  val orderDate: String = "",
  val orderTime: String = "",
  val paymentMethod: String = "",
  val bankName: String = "",
  val payoutWallet: String = "",
  val payoutUpi: String = "",
  val transactionId: String = "",
  val currentStatus: String = "Pending",
  val statusHistory: List<Map<String, Any>> = emptyList(),
  val sourceKind: String = "Order",
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toDomain(): AdminOrderSearchResult =
    AdminOrderSearchResult(
      orderCode = orderCode.ifBlank { id },
      userId = userId,
      userName = userName,
      amountInr = amountInr,
      orderDate = orderDate,
      orderTime = orderTime,
      paymentMethod = paymentMethod,
      bankName = bankName,
      payoutWallet = payoutWallet,
      payoutUpi = payoutUpi,
      transactionId = transactionId,
      currentStatus = currentStatus,
      statusHistory =
        statusHistory.map { m ->
          OrderStatusHistoryEntry(
            status = (m["status"] as? String).orEmpty(),
            changedAtLabel = (m["changedAtLabel"] as? String).orEmpty(),
            changedAtEpochMs = (m["changedAtEpochMs"] as? Number)?.toLong() ?: 0L,
            changedBy = (m["changedBy"] as? String).orEmpty(),
            note = (m["note"] as? String).orEmpty(),
          )
        },
      sourceKind = sourceKind,
      createdAtEpochMs = createdAtEpochMs.takeIf { it > 0L } ?: (createdAt?.toDate()?.time ?: 0L),
      updatedAtEpochMs = updatedAtEpochMs.takeIf { it > 0L } ?: (updatedAt?.toDate()?.time ?: 0L),
    )

  companion object {
    fun toCreateMap(summary: AdminOrderSearchResult): Map<String, Any> =
      linkedMapOf<String, Any>(
        "orderCode" to summary.orderCode.trim().take(64),
        "userId" to summary.userId.trim().take(128),
        "userName" to summary.userName.trim().take(80).ifEmpty { "PNP Member" },
        "amountInr" to summary.amountInr.coerceAtLeast(0.0),
        "orderDate" to summary.orderDate.take(32),
        "orderTime" to summary.orderTime.take(32),
        "paymentMethod" to summary.paymentMethod.take(80),
        "bankName" to summary.bankName.trim().take(120),
        "payoutWallet" to summary.payoutWallet.take(128),
        "payoutUpi" to summary.payoutUpi.take(128),
        "transactionId" to summary.transactionId.take(128),
        "currentStatus" to summary.currentStatus.take(64),
        "statusHistory" to FirestoreWithdrawal.encodeStatusHistory(summary.statusHistory),
        "sourceKind" to summary.sourceKind.take(64),
        "createdAtEpochMs" to summary.createdAtEpochMs.coerceAtLeast(0L),
        "updatedAtEpochMs" to summary.updatedAtEpochMs.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreCustomBank(
  @DocumentId val docId: String = "",
  val id: String = "",
  val bankName: String = "",
  val category: String = com.example.model.IndianBankCategory.CUSTOM.label,
  val addedByUid: String = "",
  val addedByEmail: String = "",
  val createdAtEpochMs: Long = 0L,
  val createdAt: Timestamp? = null,
  val updatedAt: Timestamp? = null,
) {
  fun toDomain(): com.example.model.CustomBankRecord =
    com.example.model.CustomBankRecord(
      id = id.ifBlank { docId },
      bankName = bankName,
      category = category.ifBlank { com.example.model.IndianBankCategory.CUSTOM.label },
      addedByUid = addedByUid,
      addedByEmail = addedByEmail,
      createdAtEpochMs = createdAtEpochMs.takeIf { it > 0L } ?: (createdAt?.toDate()?.time ?: 0L),
    )

  companion object {
    fun toCreateMap(record: com.example.model.CustomBankRecord): Map<String, Any> =
      linkedMapOf(
        "id" to record.id.trim().take(128),
        "bankName" to record.bankName.trim().take(120),
        "category" to record.category.trim().take(64),
        "addedByUid" to record.addedByUid.trim().take(128),
        "addedByEmail" to record.addedByEmail.trim().take(160),
        "createdAtEpochMs" to record.createdAtEpochMs.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
  }
}

@Keep
@IgnoreExtraProperties
data class FirestoreRewardHistory(
  @DocumentId val id: String = "",
  val rewardTxId: String = "",
  val userId: String = "",
  val userName: String = "",
  val amountInr: Double = 0.0,
  val rewardDateTime: String = "",
  val createdAtEpochMs: Long = 0L,
  val rewardType: String = "",
  val status: String = "Credited",
  val note: String = "",
  val createdAt: Timestamp? = null,
) {
  fun toDomain(): RewardHistoryRecord =
    RewardHistoryRecord(
      id = id,
      rewardTxId = rewardTxId.ifBlank { id },
      userId = userId,
      userName = userName,
      amountInr = amountInr,
      rewardDateTime = rewardDateTime,
      createdAtEpochMs = createdAtEpochMs.takeIf { it > 0L } ?: (createdAt?.toDate()?.time ?: 0L),
      rewardType = rewardType,
      status = status,
      note = note,
    )

  companion object {
    fun toCreateMap(record: RewardHistoryRecord): Map<String, Any> =
      linkedMapOf<String, Any>(
        "rewardTxId" to record.rewardTxId.trim().take(128),
        "userId" to record.userId.trim().take(128),
        "userName" to record.userName.trim().take(80).ifEmpty { "PNP Member" },
        "amountInr" to record.amountInr.coerceAtLeast(0.01),
        "rewardDateTime" to record.rewardDateTime.take(32),
        "createdAtEpochMs" to record.createdAtEpochMs.coerceAtLeast(0L),
        "rewardType" to record.rewardType.take(80),
        "status" to (record.status.takeIf { it in setOf("Credited", "Pending", "Completed") } ?: "Credited"),
        "note" to record.note.take(240),
        "createdAt" to FieldValue.serverTimestamp(),
      )
  }
}
