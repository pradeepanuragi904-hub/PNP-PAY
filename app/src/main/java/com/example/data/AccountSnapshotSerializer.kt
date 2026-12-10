package com.example.data

import com.example.model.AccountRole
import com.example.model.BuyOrderRecord
import com.example.model.BuyOrderStatus
import com.example.model.CashbackCategory
import com.example.model.CashbackOffer
import com.example.model.CurrencyType
import com.example.model.DemoMessage
import com.example.model.DemoOrder
import com.example.model.DemoTransaction
import com.example.model.OrderStatus
import com.example.model.OrderStatusHistoryEntry
import com.example.model.REFERRAL_BONUS_INR
import com.example.model.REFERRAL_DEPOSIT_TARGET_INR
import com.example.model.ReferralAttributionSource
import com.example.model.ReferralBonusTransaction
import com.example.model.ReferralRecord
import com.example.model.ReferralStatus
import com.example.model.RewardHistoryRecord
import com.example.model.ScoreRecord
import com.example.model.TeamMember
import com.example.model.TeamStats
import com.example.model.TransactionTab
import com.example.model.TxStatus
import com.example.model.UpiAccount
import com.example.model.UpiProvider
import com.example.model.UpiVerificationStatus
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtNetwork
import com.example.model.UserProfile
import com.example.model.UserUsdtWallet
import com.example.model.WalletTransactionRecord
import com.example.model.WalletTxType
import com.example.model.WithdrawalMethodOption
import com.example.model.WithdrawalRecord
import com.example.model.WithdrawalStatusStage
import com.example.model.buildReferralLink
import com.example.model.normalizeInvitationLink
import com.example.model.deduplicateTransactionsByOrderCode

/**
 * Pure Kotlin JSON serializer/parser for multi-account database records and complete
 * [AccountSnapshot] payloads so serialization works identically on Android runtime and
 * plain JVM unit tests without depending on Android stubbed org.json classes.
 */
object AccountSnapshotSerializer {

  data class AccountDatabasePayload(
    val mobileToUserId: Map<String, String>,
    val accounts: Map<String, StoredAccountRecord>,
    val referralRecords: Map<String, ReferralRecord> = emptyMap(),
    val referralBonusTransactions: List<ReferralBonusTransaction> = emptyList(),
    val sharedMarketplace: SharedMarketplaceState = SharedMarketplaceState(),
  )

  fun encodeDatabase(payload: AccountDatabasePayload): String {
    val root =
      linkedMapOf<String, Any?>(
        "mobileToUserId" to payload.mobileToUserId,
        "accounts" to
          payload.accounts.entries.associate { (uid, record) ->
            uid to encodeStoredRecord(record)
          },
        "referralRecords" to
          payload.referralRecords.entries.associate { (rid, record) ->
            rid to encodeReferralRecord(record)
          },
        "referralBonusTransactions" to
          payload.referralBonusTransactions.map { encodeReferralBonusTx(it) },
        "sharedMarketplace" to MarketplaceSerializer.encodeState(payload.sharedMarketplace),
      )
    return PnpJson.encode(root)
  }

  @Suppress("UNCHECKED_CAST")
  fun decodeDatabase(raw: String?): AccountDatabasePayload? {
    if (raw.isNullOrBlank()) return null
    val root = PnpJson.parseObject(raw) ?: return null
    val rawMobileMap = (root["mobileToUserId"] as? Map<String, Any?>).orEmpty()
    val mobileToUserId =
      rawMobileMap.entries.mapNotNull { (k, v) ->
        val uid = v as? String ?: return@mapNotNull null
        k to uid
      }.toMap()

    val rawAccountsMap = (root["accounts"] as? Map<String, Any?>).orEmpty()
    val accounts =
      rawAccountsMap.entries.mapNotNull { (uid, value) ->
        val map = value as? Map<String, Any?> ?: return@mapNotNull null
        val rec = decodeStoredRecord(map) ?: return@mapNotNull null
        uid to rec
      }.toMap()

    val rawReferralsMap = (root["referralRecords"] as? Map<String, Any?>).orEmpty()
    val referralRecords =
      rawReferralsMap.entries.mapNotNull { (rid, value) ->
        val map = value as? Map<String, Any?> ?: return@mapNotNull null
        val rec = decodeReferralRecord(map) ?: return@mapNotNull null
        rid to rec
      }.toMap()

    val referralBonusTransactions =
      ((root["referralBonusTransactions"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        decodeReferralBonusTx(m)
      }

    val sharedMarketplace =
      MarketplaceSerializer.decodeState(root["sharedMarketplace"] as? Map<String, Any?>)

    return AccountDatabasePayload(
      mobileToUserId = mobileToUserId,
      accounts = accounts,
      referralRecords = referralRecords,
      referralBonusTransactions = referralBonusTransactions,
      sharedMarketplace = sharedMarketplace,
    )
  }

  fun encodeStoredRecord(record: StoredAccountRecord): Map<String, Any?> =
    linkedMapOf(
      "userId" to record.userId,
      "normalizedMobile" to record.normalizedMobile,
      "passwordHash" to record.passwordHash,
      "snapshot" to encodeSnapshot(record.snapshot),
    )

  @Suppress("UNCHECKED_CAST")
  fun decodeStoredRecord(map: Map<String, Any?>): StoredAccountRecord? {
    val userId = map["userId"] as? String ?: return null
    val mobile = map["normalizedMobile"] as? String ?: return null
    val passwordHash = map["passwordHash"] as? String ?: return null
    val snapshotMap = map["snapshot"] as? Map<String, Any?> ?: return null
    val snapshot = decodeSnapshot(snapshotMap) ?: return null
    return StoredAccountRecord(
      userId = userId,
      normalizedMobile = mobile,
      passwordHash = passwordHash,
      snapshot = snapshot,
    )
  }

  fun encodeSnapshot(s: AccountSnapshot): Map<String, Any?> =
    linkedMapOf(
      "userId" to s.userId,
      "normalizedMobile" to s.normalizedMobile,
      "role" to s.role.name,
      "accountFrozen" to s.accountFrozen,
      "referralCode" to s.referralCode,
      "createdAtEpochMs" to s.createdAtEpochMs,
      "updatedAtEpochMs" to s.updatedAtEpochMs,
      "statsBaselineVersion" to s.statsBaselineVersion,
      "statsBaselineEpochMs" to s.statsBaselineEpochMs,
      "profile" to
        linkedMapOf(
          "userId" to s.profile.userId,
          "displayName" to s.profile.displayName,
          "tierLabel" to s.profile.tierLabel,
          "invitationCode" to s.profile.invitationCode,
          "invitationLink" to s.profile.invitationLink,
          "payoutWallet" to s.profile.payoutWallet,
          "payoutAccount" to s.profile.payoutAccount,
          "payoutUpi" to s.profile.payoutUpi,
          "avatarPath" to s.profile.avatarPath,
        ),
      "previewBalanceInr" to s.previewBalanceInr,
      "previewBalanceUsdt" to s.previewBalanceUsdt,
      "previewRewardInr" to s.previewRewardInr,
      "actualPayableRewardInr" to s.actualPayableRewardInr,
      "previewPendingInr" to s.previewPendingInr,
      "currentScore" to s.currentScore,
      "redeemedPoints" to s.redeemedPoints,
      "coins" to s.coins,
      "redeemedCoins" to s.redeemedCoins,
      "totalDepositsInr" to s.totalDepositsInr,
      "totalRedemptionsInr" to s.totalRedemptionsInr,
      "totalPurchasesInr" to s.totalPurchasesInr,
      "registrationBonusAwarded" to s.registrationBonusAwarded,
      "scoreTier" to s.scoreTier,
      "scoreConversionRate" to s.scoreConversionRate,
      "preferredCurrency" to s.preferredCurrency.name,
      "selectedUsdtNetwork" to s.selectedUsdtNetwork.name,
      "creditedTxHashes" to s.creditedTxHashes.toList(),
      "awardedDepositTxIds" to s.awardedDepositTxIds.toList(),
      "processedRedemptionIds" to s.processedRedemptionIds.toList(),
      "awardedPurchaseCoinOrderIds" to s.awardedPurchaseCoinOrderIds.toList(),
      "reversedCoinOrderIds" to s.reversedCoinOrderIds.toList(),
      "processedCoinRedemptionIds" to s.processedCoinRedemptionIds.toList(),
      "processedWithdrawalRequestIds" to s.processedWithdrawalRequestIds.toList(),
      "reservedWithdrawalInr" to s.reservedWithdrawalInr,
      "reservedOrderDeductions" to s.reservedOrderDeductions,
      "refundedOrderCodes" to s.refundedOrderCodes.toList(),
      "lifetimeAddingInr" to s.lifetimeAddingInr,
      "dailyAddingInr" to s.dailyAddingInr,
      "claimedLifetimeRewards" to s.claimedLifetimeRewards.toList(),
      "claimedDailyReward" to s.claimedDailyReward,
      "teamStats" to
        linkedMapOf(
          "myTotalCommissions" to s.teamStats.myTotalCommissions,
          "commissionYesterday" to s.teamStats.commissionYesterday,
          "totalTeamMembers" to s.teamStats.totalTeamMembers,
          "commissionToday" to s.teamStats.commissionToday,
          "totalTeamDeposit" to s.teamStats.totalTeamDeposit,
          "levelBCount" to s.teamStats.levelBCount,
          "levelBDeposit" to s.teamStats.levelBDeposit,
          "levelBCommission" to s.teamStats.levelBCommission,
          "levelBRatePercent" to s.teamStats.levelBRatePercent,
          "levelCCount" to s.teamStats.levelCCount,
          "levelCDeposit" to s.teamStats.levelCDeposit,
          "levelCCommission" to s.teamStats.levelCCommission,
          "levelCRatePercent" to s.teamStats.levelCRatePercent,
        ),
      "teamMembers" to
        s.teamMembers.map { tm ->
          linkedMapOf(
            "id" to tm.id,
            "name" to tm.name,
            "level" to tm.level,
            "totalDepositInr" to tm.totalDepositInr,
            "commissionEarnedInr" to tm.commissionEarnedInr,
            "joinedDate" to tm.joinedDate,
            "isActive" to tm.isActive,
          )
        },
      "transactions" to
        s.transactions.map { tx ->
          linkedMapOf(
            "id" to tx.id,
            "orderCode" to tx.orderCode,
            "title" to tx.title,
            "tab" to tx.tab.name,
            "currency" to tx.currency.name,
            "amount" to tx.amount,
            "rewardAmount" to tx.rewardAmount,
            "date" to tx.date,
            "status" to tx.status.name,
            "createdAtEpochMs" to tx.createdAtEpochMs,
            "isCashbackOrder" to tx.isCashbackOrder,
            "updatedAtEpochMs" to tx.updatedAtEpochMs,
          )
        },
      "orders" to
        s.orders.map { ord ->
          linkedMapOf(
            "orderCode" to ord.orderCode,
            "inrAmount" to ord.inrAmount,
            "rewardAmount" to ord.rewardAmount,
            "expirySecondsRemaining" to ord.expirySecondsRemaining,
            "instructions" to ord.instructions,
            "bankName" to ord.bankName,
            "payeeAccount" to ord.payeeAccount,
            "payeeName" to ord.payeeName,
            "ifscCode" to ord.ifscCode,
            "paymentType" to ord.paymentType,
            "payoutWallet" to ord.payoutWallet,
            "payoutAccount" to ord.payoutAccount,
            "payoutUpi" to ord.payoutUpi,
            "status" to ord.status.name,
            "voucherUri" to ord.voucherUri,
            "hasSampleVoucher" to ord.hasSampleVoucher,
            "createdAt" to ord.createdAt,
            "isCashbackOrder" to ord.isCashbackOrder,
            "createdAtEpochMs" to ord.createdAtEpochMs,
            "paymentExpiresAtEpochMs" to ord.paymentExpiresAtEpochMs,
            "screenshotUploaded" to ord.screenshotUploaded,
            "screenshotUploadedAtEpochMs" to ord.screenshotUploadedAtEpochMs,
          )
        },
      "buyOrders" to
        s.buyOrders.map { bo ->
          linkedMapOf(
            "id" to bo.id,
            "orderCode" to bo.orderCode,
            "paymentCode" to bo.paymentCode,
            "totalPriceInr" to bo.totalPriceInr,
            "cashbackInr" to bo.cashbackInr,
            "totalGetInr" to bo.totalGetInr,
            "status" to bo.status.name,
            "createdAtLabel" to bo.createdAtLabel,
            "createdAtEpochMs" to bo.createdAtEpochMs,
            "coinsEarned" to bo.coinsEarned,
            "coinsReversed" to bo.coinsReversed,
          )
        },
      "usdtDeposits" to
        s.usdtDeposits.map { dep ->
          linkedMapOf(
            "id" to dep.id,
            "orderCode" to dep.orderCode,
            "network" to dep.network.name,
            "recipientAddress" to dep.recipientAddress,
            "tokenContract" to dep.tokenContract,
            "requestedAmountUsdt" to dep.requestedAmountUsdt,
            "verifiedAmountUsdt" to dep.verifiedAmountUsdt,
            "txHash" to dep.txHash,
            "status" to dep.status.name,
            "verificationMessage" to dep.verificationMessage,
            "createdAt" to dep.createdAt,
            "creditedToBalance" to dep.creditedToBalance,
            "screenshotUri" to dep.screenshotUri,
            "isAwaitingPayment" to dep.isAwaitingPayment,
            "paymentExpiresAtEpochMs" to dep.paymentExpiresAtEpochMs,
            "reviewStartedAtEpochMs" to dep.reviewStartedAtEpochMs,
            "reviewExpiresAtEpochMs" to dep.reviewExpiresAtEpochMs,
            "createdAtEpochMs" to dep.createdAtEpochMs,
          )
        },
      "scoreHistory" to
        s.scoreHistory.map { sc ->
          linkedMapOf(
            "id" to sc.id,
            "title" to sc.title,
            "date" to sc.date,
            "monthTag" to sc.monthTag,
            "reference" to sc.reference,
            "pointsDelta" to sc.pointsDelta,
            "isRollOut" to sc.isRollOut,
            "createdAtEpochMs" to sc.createdAtEpochMs,
          )
        },
      "messages" to
        s.messages.map { msg ->
          linkedMapOf(
            "id" to msg.id,
            "title" to msg.title,
            "preview" to msg.preview,
            "body" to msg.body,
            "timestamp" to msg.timestamp,
            "category" to msg.category,
            "isUnread" to msg.isUnread,
          )
        },
      "cashbackOffers" to
        s.cashbackOffers.map { cb ->
          linkedMapOf(
            "id" to cb.id,
            "title" to cb.title,
            "category" to cb.category.name,
            "orderAmountInr" to cb.orderAmountInr,
            "cashbackPercent" to cb.cashbackPercent,
            "rewardInr" to cb.rewardInr,
            "maxQuantity" to cb.maxQuantity,
            "selectedQuantity" to cb.selectedQuantity,
            "isTopPick" to cb.isTopPick,
            "isClaimed" to cb.isClaimed,
          )
        },
      "upiAccounts" to
        s.upiAccounts.map { upi ->
          linkedMapOf(
            "id" to upi.id,
            "provider" to upi.provider.name,
            "upiId" to upi.upiId,
            "isVerified" to upi.isVerified,
            "isEnabled" to upi.isEnabled,
            "verificationStatus" to upi.verificationStatus.name,
            "verifiedAtEpochMs" to upi.verifiedAtEpochMs,
            "verificationExpiresAtEpochMs" to upi.verificationExpiresAtEpochMs,
            "verificationProvider" to upi.verificationProvider,
            "verificationMessage" to upi.verificationMessage,
          )
        },
      "usdtWallets" to
        s.usdtWallets.map { uw ->
          linkedMapOf(
            "id" to uw.id,
            "userId" to uw.userId,
            "network" to uw.network.name,
            "walletAddress" to uw.walletAddress,
            "label" to uw.label,
            "createdAt" to uw.createdAt,
            "createdAtEpochMs" to uw.createdAtEpochMs,
            "updatedAtEpochMs" to uw.updatedAtEpochMs,
          )
        },
      "walletTransactions" to
        s.walletTransactions.map { wtx ->
          linkedMapOf(
            "id" to wtx.id,
            "type" to wtx.type.name,
            "amount" to wtx.amount,
            "status" to wtx.status.name,
            "createdAt" to wtx.createdAt,
            "note" to wtx.note,
            "createdAtEpochMs" to wtx.createdAtEpochMs,
          )
        },
      "withdrawalRequests" to
        s.withdrawalRequests.map { wdr ->
          linkedMapOf(
            "id" to wdr.id,
            "requestId" to wdr.requestId,
            "mode" to wdr.mode.name,
            "currency" to wdr.currency.name,
            "amount" to wdr.amount,
            "amountInrEquivalent" to wdr.amountInrEquivalent,
            "destination" to wdr.destination,
            "usdtNetwork" to wdr.usdtNetwork?.name,
            "status" to wdr.status.name,
            "statusMessage" to wdr.statusMessage,
            "qualifyingBonusInr" to wdr.qualifyingBonusInr,
            "createdAt" to wdr.createdAt,
            "createdAtEpochMs" to wdr.createdAtEpochMs,
            "userId" to wdr.userId,
            "userName" to wdr.userName,
            "payoutWallet" to wdr.payoutWallet,
            "transactionId" to wdr.transactionId,
            "reviewedByAdminEmail" to wdr.reviewedByAdminEmail,
            "statusHistory" to
              wdr.statusHistory.map { sh ->
                linkedMapOf(
                  "status" to sh.status,
                  "changedAtLabel" to sh.changedAtLabel,
                  "changedAtEpochMs" to sh.changedAtEpochMs,
                  "changedBy" to sh.changedBy,
                  "note" to sh.note,
                )
              },
          )
        },
      "selectedPaymentOrderIds" to s.selectedPaymentOrderIds.toList(),
      "referredByUserId" to s.referredByUserId,
      "referredByCode" to s.referredByCode,
      "processedReferralBonusIds" to s.processedReferralBonusIds.toList(),
      "referralBonusTransactions" to s.referralBonusTransactions.map { encodeReferralBonusTx(it) },
      "rewardHistory" to
        s.rewardHistory.map { rh ->
          linkedMapOf(
            "id" to rh.id,
            "rewardTxId" to rh.rewardTxId,
            "userId" to rh.userId,
            "userName" to rh.userName,
            "amountInr" to rh.amountInr,
            "rewardDateTime" to rh.rewardDateTime,
            "createdAtEpochMs" to rh.createdAtEpochMs,
            "rewardType" to rh.rewardType,
            "status" to rh.status,
            "note" to rh.note,
          )
        },
    )

  fun encodeReferralRecord(r: ReferralRecord): Map<String, Any?> =
    linkedMapOf(
      "referralId" to r.referralId,
      "referrerUserId" to r.referrerUserId,
      "referrerCode" to r.referrerCode,
      "referrerName" to r.referrerName,
      "referrerNormalizedMobile" to r.referrerNormalizedMobile,
      "referredUserId" to r.referredUserId,
      "referredDisplayName" to r.referredDisplayName,
      "referredNormalizedMobile" to r.referredNormalizedMobile,
      "referralDate" to r.referralDate,
      "createdAtEpochMs" to r.createdAtEpochMs,
      "updatedAtEpochMs" to r.updatedAtEpochMs,
      "referralType" to r.referralType,
      "status" to r.status.name,
      "verifiedCumulativeDepositInr" to r.verifiedCumulativeDepositInr,
      "targetDepositInr" to r.targetDepositInr,
      "creditedDepositTxIds" to r.creditedDepositTxIds.toList(),
      "bonusAmountInr" to r.bonusAmountInr,
      "bonusCredited" to r.bonusCredited,
      "bonusTransactionId" to r.bonusTransactionId,
      "bonusCreditedAtEpochMs" to r.bonusCreditedAtEpochMs,
      "attributionSource" to r.attributionSource.name,
      "apkDownloaded" to r.apkDownloaded,
      "suspiciousFlag" to r.suspiciousFlag,
      "suspiciousReason" to r.suspiciousReason,
      "complianceVerified" to r.complianceVerified,
      "reviewedByAdminId" to r.reviewedByAdminId,
      "rejectionReason" to r.rejectionReason,
      "reviewHistory" to
        r.reviewHistory.map { entry ->
          linkedMapOf(
            "action" to entry.action,
            "actorEmail" to entry.actorEmail,
            "note" to entry.note,
            "timestampLabel" to entry.timestampLabel,
            "timestampEpochMs" to entry.timestampEpochMs,
          )
        },
    )

  @Suppress("UNCHECKED_CAST")
  fun decodeReferralRecord(m: Map<String, Any?>): ReferralRecord? {
    val referralId = m["referralId"] as? String ?: return null
    val referrerUserId = m["referrerUserId"] as? String ?: return null
    val referredUserId = m["referredUserId"] as? String ?: return null
    val historyList =
      ((m["reviewHistory"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val map = item as? Map<String, Any?> ?: return@mapNotNull null
        val action = map["action"] as? String ?: return@mapNotNull null
        com.example.model.ReferralReviewHistoryEntry(
          action = action,
          actorEmail = (map["actorEmail"] as? String).orEmpty(),
          note = (map["note"] as? String).orEmpty(),
          timestampLabel = (map["timestampLabel"] as? String).orEmpty(),
          timestampEpochMs = (map["timestampEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }
    return ReferralRecord(
      referralId = referralId,
      referrerUserId = referrerUserId,
      referrerCode = (m["referrerCode"] as? String).orEmpty(),
      referrerName = (m["referrerName"] as? String).orEmpty(),
      referrerNormalizedMobile = (m["referrerNormalizedMobile"] as? String).orEmpty(),
      referredUserId = referredUserId,
      referredDisplayName = (m["referredDisplayName"] as? String).orEmpty(),
      referredNormalizedMobile = (m["referredNormalizedMobile"] as? String).orEmpty(),
      referralDate = (m["referralDate"] as? String).orEmpty(),
      createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
      updatedAtEpochMs = (m["updatedAtEpochMs"] as? Number)?.toLong() ?: 0L,
      referralType =
        (m["referralType"] as? String)?.takeIf { it.isNotBlank() }
          ?: "Deposit Qualification (₹10,000 -> ₹400)",
      status = enumOrDefault(m["status"] as? String, ReferralStatus.PENDING_QUALIFICATION),
      verifiedCumulativeDepositInr =
        (m["verifiedCumulativeDepositInr"] as? Number)?.toDouble() ?: 0.0,
      targetDepositInr = (m["targetDepositInr"] as? Number)?.toDouble() ?: REFERRAL_DEPOSIT_TARGET_INR,
      creditedDepositTxIds =
        ((m["creditedDepositTxIds"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      bonusAmountInr = (m["bonusAmountInr"] as? Number)?.toDouble() ?: REFERRAL_BONUS_INR,
      bonusCredited = m["bonusCredited"] as? Boolean ?: false,
      bonusTransactionId = m["bonusTransactionId"] as? String,
      bonusCreditedAtEpochMs = (m["bonusCreditedAtEpochMs"] as? Number)?.toLong(),
      attributionSource =
        enumOrDefault(m["attributionSource"] as? String, ReferralAttributionSource.MANUAL_CODE),
      apkDownloaded = m["apkDownloaded"] as? Boolean ?: false,
      suspiciousFlag = m["suspiciousFlag"] as? Boolean ?: false,
      suspiciousReason = (m["suspiciousReason"] as? String).orEmpty(),
      complianceVerified = m["complianceVerified"] as? Boolean ?: true,
      reviewedByAdminId = m["reviewedByAdminId"] as? String,
      rejectionReason = (m["rejectionReason"] as? String).orEmpty(),
      reviewHistory = historyList,
    )
  }

  fun encodeReferralBonusTx(b: ReferralBonusTransaction): Map<String, Any?> =
    linkedMapOf(
      "bonusTxId" to b.bonusTxId,
      "referralId" to b.referralId,
      "referrerUserId" to b.referrerUserId,
      "referredUserId" to b.referredUserId,
      "amountInr" to b.amountInr,
      "amountUsdt" to b.amountUsdt,
      "walletTransactionId" to b.walletTransactionId,
      "createdAt" to b.createdAt,
      "createdAtEpochMs" to b.createdAtEpochMs,
      "status" to b.status.name,
      "note" to b.note,
    )

  fun decodeReferralBonusTx(m: Map<String, Any?>): ReferralBonusTransaction? {
    val bonusTxId = m["bonusTxId"] as? String ?: return null
    val referralId = m["referralId"] as? String ?: return null
    val referrerUserId = m["referrerUserId"] as? String ?: return null
    val referredUserId = m["referredUserId"] as? String ?: return null
    return ReferralBonusTransaction(
      bonusTxId = bonusTxId,
      referralId = referralId,
      referrerUserId = referrerUserId,
      referredUserId = referredUserId,
      amountInr = (m["amountInr"] as? Number)?.toDouble() ?: REFERRAL_BONUS_INR,
      amountUsdt = (m["amountUsdt"] as? Number)?.toDouble() ?: 0.0,
      walletTransactionId = (m["walletTransactionId"] as? String).orEmpty(),
      createdAt = (m["createdAt"] as? String).orEmpty(),
      createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
      status = enumOrDefault(m["status"] as? String, TxStatus.SUCCESS),
      note = (m["note"] as? String).orEmpty(),
    )
  }

  @Suppress("UNCHECKED_CAST")
  fun decodeSnapshot(map: Map<String, Any?>): AccountSnapshot? {
    val userId = map["userId"] as? String ?: return null
    val mobile = map["normalizedMobile"] as? String ?: return null
    val p = (map["profile"] as? Map<String, Any?>).orEmpty()
    val invCode = (p["invitationCode"] as? String) ?: "PNP-$userId"
    val rawWallet = (p["payoutWallet"] as? String).orEmpty()
    val rawPayoutAcc = (p["payoutAccount"] as? String).orEmpty()
    val rawPayoutUpi = (p["payoutUpi"] as? String).orEmpty()
    val profile =
      UserProfile(
        userId = (p["userId"] as? String) ?: userId,
        displayName = (p["displayName"] as? String) ?: "PNP Pay Member",
        tierLabel = (p["tierLabel"] as? String) ?: "Standard Member",
        invitationCode = invCode,
        invitationLink = normalizeInvitationLink(p["invitationLink"] as? String),
        payoutWallet = if (rawWallet == "PNP Non-Custodial Wallet") "" else rawWallet,
        payoutAccount = if (rawPayoutAcc.startsWith("ACCT-")) "" else rawPayoutAcc,
        payoutUpi = if (rawPayoutUpi.endsWith("@pnpupi")) "" else rawPayoutUpi,
        avatarPath = p["avatarPath"] as? String,
      )

    val tsMap = (map["teamStats"] as? Map<String, Any?>)
    val teamStats =
      if (tsMap != null) {
        TeamStats(
          myTotalCommissions = (tsMap["myTotalCommissions"] as? Number)?.toDouble() ?: 0.0,
          commissionYesterday = (tsMap["commissionYesterday"] as? Number)?.toDouble() ?: 0.0,
          totalTeamMembers = (tsMap["totalTeamMembers"] as? Number)?.toInt() ?: 0,
          commissionToday = (tsMap["commissionToday"] as? Number)?.toDouble() ?: 0.0,
          totalTeamDeposit = (tsMap["totalTeamDeposit"] as? Number)?.toDouble() ?: 0.0,
          levelBCount = (tsMap["levelBCount"] as? Number)?.toInt() ?: 0,
          levelBDeposit = (tsMap["levelBDeposit"] as? Number)?.toDouble() ?: 0.0,
          levelBCommission = (tsMap["levelBCommission"] as? Number)?.toDouble() ?: 0.0,
          levelBRatePercent = (tsMap["levelBRatePercent"] as? Number)?.toDouble() ?: 2.0,
          levelCCount = (tsMap["levelCCount"] as? Number)?.toInt() ?: 0,
          levelCDeposit = (tsMap["levelCDeposit"] as? Number)?.toDouble() ?: 0.0,
          levelCCommission = (tsMap["levelCCommission"] as? Number)?.toDouble() ?: 0.0,
          levelCRatePercent = (tsMap["levelCRatePercent"] as? Number)?.toDouble() ?: 1.5,
        )
      } else {
        TeamStats()
      }

    val teamMembers =
      ((map["teamMembers"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        TeamMember(
          id = m["id"] as? String ?: return@mapNotNull null,
          name = m["name"] as? String ?: "",
          level = m["level"] as? String ?: "Level B",
          totalDepositInr = (m["totalDepositInr"] as? Number)?.toDouble() ?: 0.0,
          commissionEarnedInr = (m["commissionEarnedInr"] as? Number)?.toDouble() ?: 0.0,
          joinedDate = m["joinedDate"] as? String ?: "",
          isActive = m["isActive"] as? Boolean ?: false,
        )
      }

    val transactions =
      deduplicateTransactionsByOrderCode(
        ((map["transactions"] as? List<Any?>).orEmpty()).mapNotNull { item ->
          val m = item as? Map<String, Any?> ?: return@mapNotNull null
          val createdMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L
          DemoTransaction(
            id = m["id"] as? String ?: return@mapNotNull null,
            orderCode = m["orderCode"] as? String ?: "",
            title = m["title"] as? String ?: "",
            tab = enumOrDefault(m["tab"] as? String, TransactionTab.RECEIVE),
            currency = enumOrDefault(m["currency"] as? String, CurrencyType.INR),
            amount = (m["amount"] as? Number)?.toDouble() ?: 0.0,
            rewardAmount = (m["rewardAmount"] as? Number)?.toDouble() ?: 0.0,
            date = m["date"] as? String ?: "",
            status = enumOrDefault(m["status"] as? String, TxStatus.PENDING),
            createdAtEpochMs = createdMs,
            isCashbackOrder = m["isCashbackOrder"] as? Boolean ?: false,
            updatedAtEpochMs = (m["updatedAtEpochMs"] as? Number)?.toLong() ?: createdMs,
          )
        }
      )

    val orders =
      ((map["orders"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
          val ordStatus = enumOrDefault(m["status"] as? String, OrderStatus.AWAITING_PAYMENT)
          val ordCreatedEpoch = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L
          val ordExpiresAt =
            (m["paymentExpiresAtEpochMs"] as? Number)?.toLong()
              ?: if (ordStatus == OrderStatus.AWAITING_PAYMENT && ordCreatedEpoch > 0L) {
                ordCreatedEpoch + 900_000L
              } else {
                null
              }
        val voucher = m["voucherUri"] as? String
        DemoOrder(
          orderCode = m["orderCode"] as? String ?: return@mapNotNull null,
          inrAmount = (m["inrAmount"] as? Number)?.toDouble() ?: 0.0,
          rewardAmount = (m["rewardAmount"] as? Number)?.toDouble() ?: 0.0,
          expirySecondsRemaining = (m["expirySecondsRemaining"] as? Number)?.toInt() ?: 0,
          instructions = m["instructions"] as? String ?: "",
          bankName = (m["bankName"] as? String).orEmpty(),
          payeeAccount = m["payeeAccount"] as? String ?: "",
          payeeName = m["payeeName"] as? String ?: "",
          ifscCode = m["ifscCode"] as? String ?: "",
          paymentType = m["paymentType"] as? String ?: "",
          payoutWallet = (m["payoutWallet"] as? String).orEmpty(),
          payoutAccount = (m["payoutAccount"] as? String).orEmpty(),
          payoutUpi = (m["payoutUpi"] as? String).orEmpty(),
          status = ordStatus,
          voucherUri = voucher,
          hasSampleVoucher = m["hasSampleVoucher"] as? Boolean ?: false,
          createdAt = m["createdAt"] as? String ?: "",
          isCashbackOrder = m["isCashbackOrder"] as? Boolean ?: false,
          createdAtEpochMs = ordCreatedEpoch,
          paymentExpiresAtEpochMs = ordExpiresAt,
          screenshotUploaded = (m["screenshotUploaded"] as? Boolean ?: false) || !voucher.isNullOrBlank(),
          screenshotUploadedAtEpochMs = (m["screenshotUploadedAtEpochMs"] as? Number)?.toLong(),
        )
      }

    val buyOrders =
      ((map["buyOrders"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        BuyOrderRecord(
          id = m["id"] as? String ?: return@mapNotNull null,
          orderCode = m["orderCode"] as? String ?: "",
          paymentCode = m["paymentCode"] as? String ?: "",
          totalPriceInr = (m["totalPriceInr"] as? Number)?.toDouble() ?: 0.0,
          cashbackInr = (m["cashbackInr"] as? Number)?.toDouble() ?: 0.0,
          totalGetInr = (m["totalGetInr"] as? Number)?.toDouble() ?: 0.0,
          status = enumOrDefault(m["status"] as? String, BuyOrderStatus.COMPLETED),
          createdAtLabel = m["createdAtLabel"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
          coinsEarned = (m["coinsEarned"] as? Number)?.toDouble() ?: 0.0,
          coinsReversed = m["coinsReversed"] as? Boolean ?: false,
        )
      }

    val usdtDeposits =
      ((map["usdtDeposits"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        UsdtDepositRecord(
          id = m["id"] as? String ?: return@mapNotNull null,
          orderCode = m["orderCode"] as? String ?: "",
          network = enumOrDefault(m["network"] as? String, UsdtNetwork.BSC_BEP20),
          recipientAddress = m["recipientAddress"] as? String ?: "",
          tokenContract = m["tokenContract"] as? String ?: "",
          requestedAmountUsdt = (m["requestedAmountUsdt"] as? Number)?.toDouble() ?: 0.0,
          verifiedAmountUsdt = (m["verifiedAmountUsdt"] as? Number)?.toDouble(),
          txHash = m["txHash"] as? String,
          status = enumOrDefault(m["status"] as? String, TxStatus.PENDING),
          verificationMessage = m["verificationMessage"] as? String ?: "",
          createdAt = m["createdAt"] as? String ?: "",
          creditedToBalance = m["creditedToBalance"] as? Boolean ?: false,
          screenshotUri = m["screenshotUri"] as? String,
          isAwaitingPayment = m["isAwaitingPayment"] as? Boolean ?: false,
          paymentExpiresAtEpochMs = (m["paymentExpiresAtEpochMs"] as? Number)?.toLong(),
          reviewStartedAtEpochMs = (m["reviewStartedAtEpochMs"] as? Number)?.toLong(),
          reviewExpiresAtEpochMs = (m["reviewExpiresAtEpochMs"] as? Number)?.toLong(),
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val scoreHistory =
      ((map["scoreHistory"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        ScoreRecord(
          id = m["id"] as? String ?: return@mapNotNull null,
          title = m["title"] as? String ?: "",
          date = m["date"] as? String ?: "",
          monthTag = m["monthTag"] as? String ?: "",
          reference = m["reference"] as? String ?: "",
          pointsDelta = (m["pointsDelta"] as? Number)?.toDouble() ?: 0.0,
          isRollOut = m["isRollOut"] as? Boolean ?: false,
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val messages =
      ((map["messages"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        DemoMessage(
          id = m["id"] as? String ?: return@mapNotNull null,
          title = m["title"] as? String ?: "",
          preview = m["preview"] as? String ?: "",
          body = m["body"] as? String ?: "",
          timestamp = m["timestamp"] as? String ?: "",
          category = m["category"] as? String ?: "System",
          isUnread = m["isUnread"] as? Boolean ?: false,
        )
      }

    val cashbackOffers =
      ((map["cashbackOffers"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        CashbackOffer(
          id = m["id"] as? String ?: return@mapNotNull null,
          title = m["title"] as? String ?: "",
          category = enumOrDefault(m["category"] as? String, CashbackCategory.FAST_PAYOUT),
          orderAmountInr = (m["orderAmountInr"] as? Number)?.toDouble() ?: 0.0,
          cashbackPercent = (m["cashbackPercent"] as? Number)?.toDouble() ?: 5.2,
          rewardInr = (m["rewardInr"] as? Number)?.toDouble() ?: 0.0,
          maxQuantity = (m["maxQuantity"] as? Number)?.toInt() ?: 1,
          selectedQuantity = (m["selectedQuantity"] as? Number)?.toInt() ?: 1,
          isTopPick = m["isTopPick"] as? Boolean ?: false,
          isClaimed = m["isClaimed"] as? Boolean ?: false,
        )
      }

    val upiAccounts =
      ((map["upiAccounts"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        val ver = m["isVerified"] as? Boolean ?: false
        val defaultStatus =
          if (ver) UpiVerificationStatus.VERIFIED else UpiVerificationStatus.NOT_VERIFIED
        UpiAccount(
          id = m["id"] as? String ?: return@mapNotNull null,
          provider = enumOrDefault(m["provider"] as? String, UpiProvider.PHONEPE),
          upiId = m["upiId"] as? String ?: return@mapNotNull null,
          isVerified = ver,
          isEnabled = m["isEnabled"] as? Boolean ?: true,
          verifiedAtEpochMs = (m["verifiedAtEpochMs"] as? Number)?.toLong(),
          verificationExpiresAtEpochMs = (m["verificationExpiresAtEpochMs"] as? Number)?.toLong(),
          verificationProvider = (m["verificationProvider"] as? String).orEmpty(),
          verificationMessage = (m["verificationMessage"] as? String).orEmpty(),
          verificationStatus = enumOrDefault(m["verificationStatus"] as? String, defaultStatus),
        )
      }

    val walletTransactions =
      ((map["walletTransactions"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        WalletTransactionRecord(
          id = m["id"] as? String ?: return@mapNotNull null,
          type = enumOrDefault(m["type"] as? String, WalletTxType.DEPOSIT),
          amount = (m["amount"] as? Number)?.toDouble() ?: 0.0,
          status = enumOrDefault(m["status"] as? String, TxStatus.PENDING),
          createdAt = m["createdAt"] as? String ?: "",
          note = m["note"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val rawReservedOrders = (map["reservedOrderDeductions"] as? Map<String, Any?>).orEmpty()
    val reservedOrderDeductions =
      rawReservedOrders.entries.mapNotNull { (k, v) ->
        val amt = (v as? Number)?.toDouble() ?: return@mapNotNull null
        k to amt
      }.toMap()

    val usdtWallets =
      ((map["usdtWallets"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        UserUsdtWallet(
          id = m["id"] as? String ?: return@mapNotNull null,
          userId = (m["userId"] as? String).orEmpty(),
          network = enumOrDefault(m["network"] as? String, UsdtNetwork.BSC_BEP20),
          walletAddress = m["walletAddress"] as? String ?: return@mapNotNull null,
          label = (m["label"] as? String).orEmpty(),
          createdAt = (m["createdAt"] as? String).orEmpty(),
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
          updatedAtEpochMs = (m["updatedAtEpochMs"] as? Number)?.toLong() ?: 0L,
        )
      }

    val withdrawalRequests =
      ((map["withdrawalRequests"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        val netRaw = m["usdtNetwork"] as? String
        val statusHistory =
          ((m["statusHistory"] as? List<Any?>).orEmpty()).mapNotNull { shItem ->
            val sh = shItem as? Map<String, Any?> ?: return@mapNotNull null
            OrderStatusHistoryEntry(
              status = (sh["status"] as? String).orEmpty(),
              changedAtLabel = (sh["changedAtLabel"] as? String).orEmpty(),
              changedAtEpochMs = (sh["changedAtEpochMs"] as? Number)?.toLong() ?: 0L,
              changedBy = (sh["changedBy"] as? String).orEmpty(),
              note = (sh["note"] as? String).orEmpty(),
            )
          }
        WithdrawalRecord(
          id = m["id"] as? String ?: return@mapNotNull null,
          requestId = m["requestId"] as? String ?: "",
          mode = enumOrDefault(m["mode"] as? String, WithdrawalMethodOption.INR_MANUAL),
          currency = enumOrDefault(m["currency"] as? String, CurrencyType.INR),
          amount = (m["amount"] as? Number)?.toDouble() ?: 0.0,
          amountInrEquivalent = (m["amountInrEquivalent"] as? Number)?.toDouble() ?: 0.0,
          destination = m["destination"] as? String ?: "",
          usdtNetwork = netRaw?.let { raw -> UsdtNetwork.entries.firstOrNull { it.name == raw } },
          status = enumOrDefault(m["status"] as? String, WithdrawalStatusStage.PENDING),
          statusMessage = m["statusMessage"] as? String ?: "",
          qualifyingBonusInr = (m["qualifyingBonusInr"] as? Number)?.toDouble() ?: 0.0,
          createdAt = m["createdAt"] as? String ?: "",
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
          userId = (m["userId"] as? String).orEmpty(),
          userName = (m["userName"] as? String).orEmpty(),
          payoutWallet = (m["payoutWallet"] as? String).orEmpty(),
          transactionId = (m["transactionId"] as? String).orEmpty(),
          reviewedByAdminEmail = m["reviewedByAdminEmail"] as? String,
          statusHistory = statusHistory,
        )
      }

    val rewardHistory =
      ((map["rewardHistory"] as? List<Any?>).orEmpty()).mapNotNull { item ->
        val m = item as? Map<String, Any?> ?: return@mapNotNull null
        RewardHistoryRecord(
          id = m["id"] as? String ?: return@mapNotNull null,
          rewardTxId = (m["rewardTxId"] as? String).orEmpty(),
          userId = (m["userId"] as? String).orEmpty(),
          userName = (m["userName"] as? String).orEmpty(),
          amountInr = (m["amountInr"] as? Number)?.toDouble() ?: 0.0,
          rewardDateTime = (m["rewardDateTime"] as? String).orEmpty(),
          createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
          rewardType = (m["rewardType"] as? String).orEmpty(),
          status = (m["status"] as? String) ?: "Credited",
          note = (m["note"] as? String).orEmpty(),
        )
      }

    return AccountSnapshot(
      userId = userId,
      normalizedMobile = mobile,
      role = enumOrDefault(map["role"] as? String, AccountRole.USER),
      accountFrozen = map["accountFrozen"] as? Boolean ?: false,
      referralCode = (map["referralCode"] as? String).orEmpty(),
      createdAtEpochMs = (map["createdAtEpochMs"] as? Number)?.toLong() ?: 0L,
      updatedAtEpochMs = (map["updatedAtEpochMs"] as? Number)?.toLong() ?: 0L,
      statsBaselineVersion = (map["statsBaselineVersion"] as? Number)?.toInt() ?: 0,
      statsBaselineEpochMs = (map["statsBaselineEpochMs"] as? Number)?.toLong() ?: 0L,
      profile = profile,
      previewBalanceInr = (map["previewBalanceInr"] as? Number)?.toDouble() ?: 0.0,
      previewBalanceUsdt = (map["previewBalanceUsdt"] as? Number)?.toDouble() ?: 0.0,
      previewRewardInr = (map["previewRewardInr"] as? Number)?.toDouble() ?: 0.0,
      actualPayableRewardInr = (map["actualPayableRewardInr"] as? Number)?.toDouble() ?: 0.0,
      previewPendingInr = (map["previewPendingInr"] as? Number)?.toDouble() ?: 0.0,
      currentScore = (map["currentScore"] as? Number)?.toDouble() ?: 0.0,
      redeemedPoints = (map["redeemedPoints"] as? Number)?.toDouble() ?: 0.0,
      coins = (map["coins"] as? Number)?.toDouble() ?: 0.0,
      redeemedCoins = (map["redeemedCoins"] as? Number)?.toDouble() ?: 0.0,
      totalDepositsInr = (map["totalDepositsInr"] as? Number)?.toDouble() ?: 0.0,
      totalRedemptionsInr = (map["totalRedemptionsInr"] as? Number)?.toDouble() ?: 0.0,
      totalPurchasesInr = (map["totalPurchasesInr"] as? Number)?.toDouble() ?: 0.0,
      registrationBonusAwarded = map["registrationBonusAwarded"] as? Boolean ?: false,
      scoreTier = (map["scoreTier"] as? String) ?: "Tier A (1 pt = ₹1.00)",
      scoreConversionRate = (map["scoreConversionRate"] as? Number)?.toDouble() ?: 1.0,
      preferredCurrency = enumOrDefault(map["preferredCurrency"] as? String, CurrencyType.INR),
      selectedUsdtNetwork = enumOrDefault(map["selectedUsdtNetwork"] as? String, UsdtNetwork.BSC_BEP20),
      creditedTxHashes =
        ((map["creditedTxHashes"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      awardedDepositTxIds =
        ((map["awardedDepositTxIds"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      processedRedemptionIds =
        ((map["processedRedemptionIds"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      awardedPurchaseCoinOrderIds =
        ((map["awardedPurchaseCoinOrderIds"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      reversedCoinOrderIds =
        ((map["reversedCoinOrderIds"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      processedCoinRedemptionIds =
        ((map["processedCoinRedemptionIds"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      processedWithdrawalRequestIds =
        ((map["processedWithdrawalRequestIds"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      reservedWithdrawalInr = (map["reservedWithdrawalInr"] as? Number)?.toDouble() ?: 0.0,
      reservedOrderDeductions = reservedOrderDeductions,
      refundedOrderCodes =
        ((map["refundedOrderCodes"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      lifetimeAddingInr = (map["lifetimeAddingInr"] as? Number)?.toDouble() ?: 0.0,
      dailyAddingInr = (map["dailyAddingInr"] as? Number)?.toDouble() ?: 0.0,
      claimedLifetimeRewards =
        ((map["claimedLifetimeRewards"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      claimedDailyReward = map["claimedDailyReward"] as? Boolean ?: false,
      teamStats = teamStats,
      teamMembers = teamMembers,
      transactions = transactions,
      orders = orders,
      buyOrders = buyOrders,
      usdtDeposits = usdtDeposits,
      scoreHistory = scoreHistory,
      messages = messages,
      cashbackOffers = cashbackOffers,
      upiAccounts = upiAccounts,
      usdtWallets = usdtWallets,
      walletTransactions = walletTransactions,
      withdrawalRequests = withdrawalRequests,
      selectedPaymentOrderIds =
        ((map["selectedPaymentOrderIds"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      referredByUserId = (map["referredByUserId"] as? String).orEmpty(),
      referredByCode = (map["referredByCode"] as? String).orEmpty(),
      processedReferralBonusIds =
        ((map["processedReferralBonusIds"] as? List<Any?>).orEmpty()).mapNotNull { it as? String }.toSet(),
      referralBonusTransactions =
        ((map["referralBonusTransactions"] as? List<Any?>).orEmpty()).mapNotNull { item ->
          val m = item as? Map<String, Any?> ?: return@mapNotNull null
          decodeReferralBonusTx(m)
        },
      rewardHistory = rewardHistory,
    )
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == raw } ?: default
}

object PnpJson {
  fun encode(value: Any?): String =
    buildString {
      writeValue(this, value)
    }

  private fun writeValue(sb: StringBuilder, value: Any?) {
    when (value) {
      null -> sb.append("null")
      is Boolean,
      is Int,
      is Long -> sb.append(value.toString())
      is Double -> {
        if (value.isFinite()) sb.append(value.toString()) else sb.append("0.0")
      }
      is Float -> {
        if (value.isFinite()) sb.append(value.toString()) else sb.append("0.0")
      }
      is String -> writeString(sb, value)
      is Map<*, *> -> {
        sb.append('{')
        var first = true
        for ((k, v) in value) {
          if (k !is String) continue
          if (!first) sb.append(',')
          first = false
          writeString(sb, k)
          sb.append(':')
          writeValue(sb, v)
        }
        sb.append('}')
      }
      is Iterable<*> -> {
        sb.append('[')
        var first = true
        for (item in value) {
          if (!first) sb.append(',')
          first = false
          writeValue(sb, item)
        }
        sb.append(']')
      }
      else -> writeString(sb, value.toString())
    }
  }

  private fun writeString(sb: StringBuilder, s: String) {
    sb.append('"')
    for (c in s) {
      when (c) {
        '"' -> sb.append("\\\"")
        '\\' -> sb.append("\\\\")
        '\b' -> sb.append("\\b")
        '\u000C' -> sb.append("\\f")
        '\n' -> sb.append("\\n")
        '\r' -> sb.append("\\r")
        '\t' -> sb.append("\\t")
        else -> {
          if (c.code < 0x20) {
            sb.append(String.format("\\u%04x", c.code))
          } else {
            sb.append(c)
          }
        }
      }
    }
    sb.append('"')
  }

  @Suppress("UNCHECKED_CAST")
  fun parseObject(input: String): Map<String, Any?>? {
    val p = Parser(input)
    p.skipWhitespace()
    return p.parseValue() as? Map<String, Any?>
  }

  private class Parser(private val src: String) {
    private var idx = 0

    fun skipWhitespace() {
      while (idx < src.length && src[idx].isWhitespace()) idx++
    }

    fun parseValue(): Any? {
      skipWhitespace()
      if (idx >= src.length) return null
      return when (src[idx]) {
        '{' -> parseObject()
        '[' -> parseArray()
        '"' -> parseString()
        't' -> if (src.startsWith("true", idx)) { idx += 4; true } else null
        'f' -> if (src.startsWith("false", idx)) { idx += 5; false } else null
        'n' -> if (src.startsWith("null", idx)) { idx += 4; null } else null
        else -> parseNumber()
      }
    }

    private fun parseObject(): Map<String, Any?> {
      val map = LinkedHashMap<String, Any?>()
      idx++ // '{'
      skipWhitespace()
      if (idx < src.length && src[idx] == '}') {
        idx++
        return map
      }
      while (idx < src.length) {
        skipWhitespace()
        if (idx >= src.length || src[idx] != '"') break
        val key = parseString()
        skipWhitespace()
        if (idx >= src.length || src[idx] != ':') break
        idx++ // ':'
        map[key] = parseValue()
        skipWhitespace()
        if (idx < src.length && src[idx] == ',') {
          idx++
        } else {
          if (idx < src.length && src[idx] == '}') idx++
          break
        }
      }
      return map
    }

    private fun parseArray(): List<Any?> {
      val list = ArrayList<Any?>()
      idx++ // '['
      skipWhitespace()
      if (idx < src.length && src[idx] == ']') {
        idx++
        return list
      }
      while (idx < src.length) {
        list.add(parseValue())
        skipWhitespace()
        if (idx < src.length && src[idx] == ',') {
          idx++
        } else {
          if (idx < src.length && src[idx] == ']') idx++
          break
        }
      }
      return list
    }

    private fun parseString(): String {
      idx++ // '"'
      val sb = StringBuilder()
      while (idx < src.length) {
        val c = src[idx++]
        if (c == '"') break
        if (c == '\\' && idx < src.length) {
          when (val esc = src[idx++]) {
            '"', '\\', '/' -> sb.append(esc)
            'b' -> sb.append('\b')
            'f' -> sb.append('\u000C')
            'n' -> sb.append('\n')
            'r' -> sb.append('\r')
            't' -> sb.append('\t')
            'u' -> {
              if (idx + 4 <= src.length) {
                sb.append(src.substring(idx, idx + 4).toInt(16).toChar())
                idx += 4
              }
            }
            else -> sb.append(esc)
          }
        } else {
          sb.append(c)
        }
      }
      return sb.toString()
    }

    private fun parseNumber(): Number? {
      val start = idx
      if (idx < src.length && src[idx] == '-') idx++
      while (idx < src.length && src[idx] in '0'..'9') idx++
      var isFloat = false
      if (idx < src.length && src[idx] == '.') {
        isFloat = true
        idx++
        while (idx < src.length && src[idx] in '0'..'9') idx++
      }
      if (idx < src.length && (src[idx] == 'e' || src[idx] == 'E')) {
        isFloat = true
        idx++
        if (idx < src.length && (src[idx] == '+' || src[idx] == '-')) idx++
        while (idx < src.length && src[idx] in '0'..'9') idx++
      }
      if (idx == start) return null
      val token = src.substring(start, idx)
      return if (isFloat) token.toDoubleOrNull() else token.toLongOrNull() ?: token.toDoubleOrNull()
    }
  }
}
