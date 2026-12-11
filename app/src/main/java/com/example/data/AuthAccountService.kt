package com.example.data

import com.example.model.AccountRole
import com.example.model.AdminReferralFilter
import com.example.model.BuyOrderRecord
import com.example.model.CASHBACK_RATE_PERCENT
import com.example.model.CURRENT_STATS_BASELINE_VERSION
import com.example.model.CashbackCategory
import com.example.model.CashbackOffer
import com.example.model.CurrencyType
import com.example.model.DemoMessage
import com.example.model.DemoOrder
import com.example.model.DemoTransaction
import com.example.model.InviteCodeGenerator
import com.example.model.MINIMUM_WITHDRAWAL_ERROR
import com.example.model.MIN_REDEEMABLE_COINS
import com.example.model.MIN_REDEEMABLE_POINTS
import com.example.model.NEW_USER_REGISTRATION_CASHBACK_INR
import com.example.model.NEW_USER_REGISTRATION_POINTS
import com.example.model.OrderStatus
import com.example.model.PRIMARY_ADMIN_EMAIL
import com.example.model.PUBLIC_INVITATION_LINK
import com.example.model.REFERRAL_BONUS_INR
import com.example.model.REFERRAL_DEPOSIT_TARGET_INR
import com.example.model.REGISTRATION_CASHBACK_TITLE
import com.example.model.REGISTRATION_OTP_REQUIRED
import com.example.model.ReferralAttributionSource
import com.example.model.ReferralBonusTransaction
import com.example.model.ReferralRecord
import com.example.model.ReferralReviewHistoryEntry
import com.example.model.ReferralStatus
import com.example.model.ScoreRecord
import com.example.model.TEAM_B_COMMISSION_RATE_PERCENT
import com.example.model.TeamMember
import com.example.model.TeamStats
import com.example.model.TransactionTab
import com.example.model.TxStatus
import com.example.model.USDT_CONFIGURED_RATE_LABEL
import com.example.model.UsdtDepositRecord
import com.example.model.UsdtNetwork
import com.example.model.UserProfile
import com.example.model.WalletTransactionRecord
import com.example.model.WalletTxType
import com.example.model.WithdrawalRecord
import com.example.model.calculateCashbackReward
import com.example.model.calculateCoinRedemptionInr
import com.example.model.calculateDepositPoints
import com.example.model.calculatePurchaseCoins
import com.example.model.calculateRedemptionInr
import com.example.model.convertInrToUsdt
import com.example.model.isReferralAdminAuthorized
import com.example.model.isValidWithdrawalAmount
import com.example.model.normalizeInvitationLink
import com.example.model.normalizeReferralCode
import com.example.model.registrationCashbackOrderCode
import com.example.model.registrationCashbackTxId
import com.example.model.registrationCashbackWalletTxId
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class OtpPurpose(val apiValue: String) {
  REGISTRATION("REGISTRATION"),
  LOGIN("LOGIN"),
  PASSWORD_RESET("PASSWORD_RESET"),
}

data class AccountSnapshot(
  val userId: String,
  val normalizedMobile: String,
  val role: AccountRole = AccountRole.USER,
  val accountFrozen: Boolean = false,
  val referralCode: String = "",
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
  val statsBaselineVersion: Int = CURRENT_STATS_BASELINE_VERSION,
  val statsBaselineEpochMs: Long = 0L,
  val profile: UserProfile,
  val previewBalanceInr: Double = 0.00,
  val previewBalanceUsdt: Double = 0.00,
  val previewRewardInr: Double = 0.00,
  val actualPayableRewardInr: Double = 0.00,
  val previewPendingInr: Double = 0.00,
  val currentScore: Double = 0.00,
  val redeemedPoints: Double = 0.00,
  val coins: Double = 0.00,
  val redeemedCoins: Double = 0.00,
  val totalDepositsInr: Double = 0.00,
  val totalRedemptionsInr: Double = 0.00,
  val totalPurchasesInr: Double = 0.00,
  val registrationBonusAwarded: Boolean = false,
  val scoreTier: String = "Tier A (1 pt = ₹1.00)",
  val scoreConversionRate: Double = 1.0,
  val preferredCurrency: CurrencyType = CurrencyType.INR,
  val selectedUsdtNetwork: UsdtNetwork = UsdtNetwork.BSC_BEP20,
  val creditedTxHashes: Set<String> = emptySet(),
  val awardedDepositTxIds: Set<String> = emptySet(),
  val processedRedemptionIds: Set<String> = emptySet(),
  val awardedPurchaseCoinOrderIds: Set<String> = emptySet(),
  val reversedCoinOrderIds: Set<String> = emptySet(),
  val processedCoinRedemptionIds: Set<String> = emptySet(),
  val processedWithdrawalRequestIds: Set<String> = emptySet(),
  val reservedWithdrawalInr: Double = 0.0,
  val reservedOrderDeductions: Map<String, Double> = emptyMap(),
  val refundedOrderCodes: Set<String> = emptySet(),
  val lifetimeAddingInr: Double = 0.0,
  val dailyAddingInr: Double = 0.0,
  val claimedLifetimeRewards: Set<String> = emptySet(),
  val claimedDailyReward: Boolean = false,
  val teamStats: TeamStats = TeamStats(),
  val teamMembers: List<TeamMember> = emptyList(),
  val transactions: List<DemoTransaction> = emptyList(),
  val orders: List<DemoOrder> = emptyList(),
  val buyOrders: List<BuyOrderRecord> = emptyList(),
  val usdtDeposits: List<UsdtDepositRecord> = emptyList(),
  val scoreHistory: List<ScoreRecord> = emptyList(),
  val messages: List<DemoMessage> = emptyList(),
  val cashbackOffers: List<CashbackOffer> = emptyList(),
  val upiAccounts: List<com.example.model.UpiAccount> = emptyList(),
  val usdtWallets: List<com.example.model.UserUsdtWallet> = emptyList(),
  val walletTransactions: List<WalletTransactionRecord> = emptyList(),
  val withdrawalRequests: List<WithdrawalRecord> = emptyList(),
  val selectedPaymentOrderIds: Set<String> = emptySet(),
  val referredByUserId: String = "",
  val referredByCode: String = "",
  val processedReferralBonusIds: Set<String> = emptySet(),
  val referralBonusTransactions: List<ReferralBonusTransaction> = emptyList(),
  val rewardHistory: List<com.example.model.RewardHistoryRecord> = emptyList(),
)

/**
 * One-time safe migration resetting legacy demo statistics baseline (₹502.80, 1250 pts,
 * 28 team members, ₹456 commission, old coins/purchases) to fresh ₹0 defaults without touching
 * credentials, role, profile photo, UPI accounts, or historical financial transactions kept for auditing.
 */
fun migrateSnapshotStatsBaselineIfNeeded(
  snapshot: AccountSnapshot,
  nowEpochMs: Long = System.currentTimeMillis(),
): AccountSnapshot {
  if (snapshot.statsBaselineVersion >= CURRENT_STATS_BASELINE_VERSION) {
    return snapshot
  }
  return snapshot.copy(
    statsBaselineVersion = CURRENT_STATS_BASELINE_VERSION,
    statsBaselineEpochMs = nowEpochMs,
    previewRewardInr = 0.00,
    actualPayableRewardInr = 0.00,
    currentScore = 0.00,
    redeemedPoints = 0.00,
    coins = 0.00,
    redeemedCoins = 0.00,
    totalDepositsInr = 0.00,
    totalRedemptionsInr = 0.00,
    totalPurchasesInr = 0.00,
    teamStats = TeamStats(),
    teamMembers = emptyList(),
    scoreHistory = emptyList(),
    updatedAtEpochMs = nowEpochMs,
  )
}

data class StoredAccountRecord(
  val userId: String,
  val normalizedMobile: String,
  val passwordHash: String,
  val snapshot: AccountSnapshot,
)

sealed class DepositPointsResult {
  data class Awarded(
    val snapshot: AccountSnapshot,
    val earnedPoints: Double,
    val message: String,
  ) : DepositPointsResult()

  data class AlreadyAwarded(
    val snapshot: AccountSnapshot,
    val message: String,
  ) : DepositPointsResult()

  data class Rejected(val reason: String) : DepositPointsResult()
}

sealed class PurchaseCoinsResult {
  data class Awarded(
    val snapshot: AccountSnapshot,
    val earnedCoins: Double,
    val message: String,
  ) : PurchaseCoinsResult()

  data class AlreadyAwarded(
    val snapshot: AccountSnapshot,
    val message: String,
  ) : PurchaseCoinsResult()

  data class Rejected(val reason: String) : PurchaseCoinsResult()
}

sealed class CoinReversalResult {
  data class Reversed(
    val snapshot: AccountSnapshot,
    val reversedCoins: Double,
    val refundedInr: Double,
    val message: String,
  ) : CoinReversalResult()

  data class AlreadyReversed(
    val snapshot: AccountSnapshot,
    val message: String,
  ) : CoinReversalResult()

  data class Rejected(val reason: String) : CoinReversalResult()
}

sealed class CoinRedeemResult {
  data class Success(
    val snapshot: AccountSnapshot,
    val redeemedCoins: Int,
    val creditedInr: Double,
    val message: String,
  ) : CoinRedeemResult()

  data class DuplicateRequest(
    val snapshot: AccountSnapshot,
    val message: String,
  ) : CoinRedeemResult()

  data class Rejected(val reason: String) : CoinRedeemResult()
}

sealed class TeamResetResult {
  data class Success(
    val snapshot: AccountSnapshot,
    val message: String,
  ) : TeamResetResult()

  data class Unauthorized(val reason: String) : TeamResetResult()
  data class Rejected(val reason: String) : TeamResetResult()
}

sealed class WithdrawalReserveResult {
  data class Reserved(
    val snapshot: AccountSnapshot,
    val reservedAmountInr: Double,
  ) : WithdrawalReserveResult()

  data class DuplicateRequest(
    val snapshot: AccountSnapshot,
    val message: String,
  ) : WithdrawalReserveResult()

  data class Rejected(val reason: String) : WithdrawalReserveResult()
}

sealed class WithdrawalRefundResult {
  data class Refunded(
    val snapshot: AccountSnapshot,
    val refundedAmountInr: Double,
    val message: String,
  ) : WithdrawalRefundResult()

  data class Rejected(val reason: String) : WithdrawalRefundResult()
}

sealed class PointsRedeemResult {
  data class Success(
    val snapshot: AccountSnapshot,
    val redeemedPoints: Int,
    val creditedInr: Double,
    val message: String,
  ) : PointsRedeemResult()

  data class DuplicateRequest(
    val snapshot: AccountSnapshot,
    val message: String,
  ) : PointsRedeemResult()

  data class Rejected(val reason: String) : PointsRedeemResult()
}

sealed class OtpSendResult {
  data class Sent(
    val mobile: String,
    val purpose: OtpPurpose,
    val expiresInSeconds: Long,
    val resendCooldownSeconds: Long,
    val remainingResends: Int,
    val message: String,
  ) : OtpSendResult()

  data class RateLimited(
    val retryAfterSeconds: Long,
    val message: String,
  ) : OtpSendResult()

  data class AccountNotFound(val message: String) : OtpSendResult()

  data class AlreadyRegistered(val message: String) : OtpSendResult()

  data class NotConfigured(val providerGuidance: String) : OtpSendResult()

  data class Error(val message: String) : OtpSendResult()
}

sealed class OtpVerifyResult {
  data class Verified(
    val verificationToken: String,
    val message: String,
  ) : OtpVerifyResult()

  data class InvalidCode(
    val remainingAttempts: Int,
    val message: String,
  ) : OtpVerifyResult()

  data class Expired(val message: String) : OtpVerifyResult()

  data class TooManyAttempts(val message: String) : OtpVerifyResult()

  data class NotConfigured(val message: String) : OtpVerifyResult()

  data class Error(val message: String) : OtpVerifyResult()
}

sealed class RegisterResult {
  data class Success(
    val account: AccountSnapshot,
    val message: String,
  ) : RegisterResult()

  data class AlreadyRegistered(
    val existingMobile: String,
    val message: String,
  ) : RegisterResult()

  data class Error(val message: String) : RegisterResult()
}

sealed class LoginResult {
  data class Success(
    val account: AccountSnapshot,
    val message: String,
  ) : LoginResult()

  data class AccountNotFound(val message: String) : LoginResult()

  data class InvalidPassword(val message: String) : LoginResult()

  data class Error(val message: String) : LoginResult()
}

sealed class ResetPasswordResult {
  data class Success(val message: String) : ResetPasswordResult()

  data class AccountNotFound(val message: String) : ResetPasswordResult()

  data class InvalidOrExpiredVerification(val message: String) : ResetPasswordResult()

  data class Error(val message: String) : ResetPasswordResult()
}

interface SmsOtpGateway {
  val isConfigured: Boolean
  val providerRequirementMessage: String
  suspend fun deliverOtp(mobile: String, otpCode: String, purpose: OtpPurpose): Result<Unit>
}

class UnconfiguredSmsOtpGateway : SmsOtpGateway {
  override val isConfigured: Boolean = false
  override val providerRequirementMessage: String =
    "SMS OTP delivery is not configured. Configure a server-side SMS provider (Twilio Verify, MSG91, or Firebase Console Phone Auth) behind AUTH_API_BASE_URL to send real OTP codes."

  override suspend fun deliverOtp(mobile: String, otpCode: String, purpose: OtpPurpose): Result<Unit> {
    return Result.failure(IllegalStateException(providerRequirementMessage))
  }
}

interface AuthDatabaseBackend {
  suspend fun isMobileRegistered(normalizedMobile: String): Boolean
  suspend fun getAccountByMobile(normalizedMobile: String): StoredAccountRecord?
  suspend fun getAccountByUserId(userId: String): StoredAccountRecord?
  suspend fun createAccountAtomically(
    normalizedMobile: String,
    passwordHash: String,
    initialSnapshotFactory: (userId: String) -> AccountSnapshot,
  ): RegisterResult
  suspend fun updatePasswordHash(userId: String, newPasswordHash: String, updatedAtEpochMs: Long): Boolean
  suspend fun upsertRecoveredAccountWithPassword(
    snapshot: AccountSnapshot,
    newPasswordHash: String,
  ): Boolean = false
  suspend fun upsertRecoveredAccount(snapshot: AccountSnapshot): Boolean = false
  suspend fun updateSnapshot(snapshot: AccountSnapshot): Boolean

  suspend fun updateUserAvatarAtomically(
    userId: String,
    avatarPath: String?,
    updatedAtEpochMs: Long,
  ): AccountSnapshot?

  suspend fun awardVerifiedDepositPointsAtomically(
    userId: String,
    depositTxId: String,
    verifiedAmountInr: Double,
    referenceCode: String,
    noteTitle: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): DepositPointsResult

  suspend fun redeemPointsAtomically(
    userId: String,
    pointsToRedeem: Int,
    requestId: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): PointsRedeemResult

  suspend fun awardVerifiedPurchaseCoinsAtomically(
    userId: String,
    orderCode: String,
    verifiedPurchaseInr: Double,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): PurchaseCoinsResult

  suspend fun reversePurchaseCoinsAndRefundAtomically(
    userId: String,
    orderCode: String,
    refundInr: Double,
    reason: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): CoinReversalResult

  suspend fun redeemCoinsAtomically(
    userId: String,
    coinsToRedeem: Int,
    requestId: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): CoinRedeemResult

  suspend fun resetTeamDataAtomically(
    userId: String,
    nowEpochMs: Long,
  ): TeamResetResult

  suspend fun reserveWithdrawalAtomically(
    userId: String,
    amountInr: Double,
    requestId: String,
    nowEpochMs: Long,
    allowInclusive500: Boolean = false,
  ): WithdrawalReserveResult

  suspend fun refundFailedWithdrawalAtomically(
    userId: String,
    amountInr: Double,
    requestId: String,
    reason: String,
    nowEpochMs: Long,
    dateLabel: String,
  ): WithdrawalRefundResult

  suspend fun createAccountWithReferralAtomically(
    normalizedMobile: String,
    passwordHash: String,
    rawReferralCode: String,
    attributionSource: ReferralAttributionSource,
    apkDownloaded: Boolean,
    nowEpochMs: Long,
    dateLabel: String,
    initialSnapshotFactory: (userId: String) -> AccountSnapshot,
  ): RegisterResult

  suspend fun linkReferralOnExistingAccountAtomically(
    referredUserId: String,
    rawReferralCode: String,
    attributionSource: ReferralAttributionSource,
    apkDownloaded: Boolean,
    nowEpochMs: Long,
    dateLabel: String,
  ): ReferralLinkResult

  suspend fun processVerifiedDepositForReferralAtomically(
    referredUserId: String,
    depositTxId: String,
    verifiedAmountInr: Double,
    nowEpochMs: Long,
    dateLabel: String,
  ): ReferralDepositProgressResult

  suspend fun getReferralsForReferrer(referrerUserId: String): List<ReferralRecord>

  suspend fun getAllReferralsForAdmin(
    requesterUserId: String,
    requesterEmail: String?,
    filter: AdminReferralFilter,
    searchQuery: String,
  ): List<ReferralRecord>

  suspend fun getAllReferralBonusTransactions(
    requesterUserId: String,
    requesterEmail: String?,
  ): List<ReferralBonusTransaction>

  suspend fun reviewReferralByAdminAtomically(
    requesterUserId: String,
    requesterEmail: String?,
    referralId: String,
    approve: Boolean,
    reason: String,
    nowEpochMs: Long,
    dateLabel: String,
  ): AdminReferralReviewResult

  suspend fun flagReferralSuspiciousAtomically(
    requesterUserId: String,
    requesterEmail: String?,
    referralId: String,
    reason: String,
    nowEpochMs: Long,
  ): AdminReferralReviewResult

  suspend fun getMarketplaceState(): SharedMarketplaceState = SharedMarketplaceState()

  suspend fun saveMarketplaceState(state: SharedMarketplaceState) {}

  suspend fun listAccountSnapshots(): List<AccountSnapshot> = emptyList()
}

sealed class ReferralLinkResult {
  data class Linked(
    val referral: ReferralRecord,
    val updatedReferredSnapshot: AccountSnapshot,
    val message: String,
  ) : ReferralLinkResult()

  data class Rejected(val reason: String) : ReferralLinkResult()
}

sealed class ReferralDepositProgressResult {
  data class Progressed(
    val referral: ReferralRecord,
    val bonusCreditedNow: Boolean,
    val bonusTransaction: ReferralBonusTransaction?,
    val updatedReferrerSnapshot: AccountSnapshot?,
    val message: String,
  ) : ReferralDepositProgressResult()

  data class DuplicateOrIgnored(
    val referral: ReferralRecord?,
    val message: String,
  ) : ReferralDepositProgressResult()

  data class NoReferral(val message: String) : ReferralDepositProgressResult()
}

sealed class AdminReferralReviewResult {
  data class Updated(
    val referral: ReferralRecord,
    val bonusCreditedNow: Boolean,
    val bonusTransaction: ReferralBonusTransaction?,
    val updatedReferrerSnapshot: AccountSnapshot?,
    val message: String,
  ) : AdminReferralReviewResult()

  data class Unauthorized(val reason: String) : AdminReferralReviewResult()
  data class Rejected(val reason: String) : AdminReferralReviewResult()
}

internal fun hasMeaningfulAccountData(s: AccountSnapshot): Boolean =
  s.previewBalanceInr > 0.0 ||
    s.previewBalanceUsdt > 0.0 ||
    s.currentScore > 0.0 ||
    s.coins > 0.0 ||
    s.totalDepositsInr > 0.0 ||
    s.orders.isNotEmpty() ||
    s.transactions.isNotEmpty() ||
    s.withdrawalRequests.isNotEmpty() ||
    s.usdtDeposits.isNotEmpty() ||
    s.upiAccounts.isNotEmpty() ||
    s.usdtWallets.isNotEmpty() ||
    s.registrationBonusAwarded ||
    s.claimedDailyReward ||
    s.claimedLifetimeRewards.isNotEmpty()

internal fun isEffectivelyEmptySnapshot(s: AccountSnapshot): Boolean =
  s.previewBalanceInr <= 0.0 &&
    s.previewBalanceUsdt <= 0.0 &&
    s.currentScore <= 0.0 &&
    s.coins <= 0.0 &&
    s.totalDepositsInr <= 0.0 &&
    s.orders.isEmpty() &&
    s.transactions.isEmpty() &&
    s.withdrawalRequests.isEmpty() &&
    s.usdtDeposits.isEmpty() &&
    s.upiAccounts.isEmpty() &&
    s.usdtWallets.isEmpty() &&
    !s.registrationBonusAwarded

internal fun mergePreservedSnapshotFields(
  existing: AccountSnapshot?,
  incoming: AccountSnapshot,
  targetUid: String,
  canonicalMobile: String,
  preserveNonEmptyCollections: Boolean = true,
): AccountSnapshot {
  if (existing == null) {
    val resolvedMobile = canonicalMobile.ifBlank { incoming.normalizedMobile }
    val resolvedProfileId = incoming.profile.userId.ifBlank { targetUid }
    return incoming.copy(
      userId = targetUid,
      normalizedMobile = resolvedMobile,
      profile = incoming.profile.copy(userId = resolvedProfileId),
    )
  }
  val preservedCreated =
    when {
      existing.createdAtEpochMs > 0L && incoming.createdAtEpochMs > 0L ->
        minOf(existing.createdAtEpochMs, incoming.createdAtEpochMs)
      existing.createdAtEpochMs > 0L -> existing.createdAtEpochMs
      else -> incoming.createdAtEpochMs
    }
  val preservedMobile = canonicalMobile.ifBlank { incoming.normalizedMobile }.ifBlank { existing.normalizedMobile }
  val existingPnpId = existing.profile.userId.trim()
  val incomingPnpId = incoming.profile.userId.trim()
  val preservedProfileId =
    when {
      incomingPnpId.startsWith("PNP", ignoreCase = true) -> incomingPnpId
      existingPnpId.startsWith("PNP", ignoreCase = true) -> existingPnpId
      incomingPnpId.isNotBlank() && incomingPnpId != targetUid -> incomingPnpId
      existingPnpId.isNotBlank() && existingPnpId != targetUid -> existingPnpId
      else -> targetUid
    }
  return incoming.copy(
    userId = targetUid,
    normalizedMobile = preservedMobile,
    createdAtEpochMs = preservedCreated,
    referredByUserId = incoming.referredByUserId.ifBlank { existing.referredByUserId },
    referredByCode = incoming.referredByCode.ifBlank { existing.referredByCode },
    referralCode = incoming.referralCode.ifBlank { existing.referralCode },
    profile = incoming.profile.copy(userId = preservedProfileId),
    orders =
      if (preserveNonEmptyCollections && incoming.orders.isEmpty()) existing.orders else incoming.orders,
    transactions =
      if (preserveNonEmptyCollections && incoming.transactions.isEmpty()) existing.transactions else incoming.transactions,
    withdrawalRequests =
      if (preserveNonEmptyCollections && incoming.withdrawalRequests.isEmpty()) existing.withdrawalRequests else incoming.withdrawalRequests,
    usdtDeposits =
      if (preserveNonEmptyCollections && incoming.usdtDeposits.isEmpty()) existing.usdtDeposits else incoming.usdtDeposits,
    upiAccounts =
      if (preserveNonEmptyCollections && incoming.upiAccounts.isEmpty()) existing.upiAccounts else incoming.upiAccounts,
    usdtWallets =
      if (preserveNonEmptyCollections && incoming.usdtWallets.isEmpty()) existing.usdtWallets else incoming.usdtWallets,
  )
}

internal fun applyVerifiedDepositPointsToSnapshot(
  snapshot: AccountSnapshot,
  depositTxId: String,
  verifiedAmountInr: Double,
  referenceCode: String,
  noteTitle: String,
  nowEpochMs: Long,
  dateLabel: String,
  monthTag: String,
): DepositPointsResult {
  val cleanTxId = depositTxId.trim()
  if (cleanTxId.isEmpty()) {
    return DepositPointsResult.Rejected("Deposit transaction ID is required.")
  }
  if (!verifiedAmountInr.isFinite() || verifiedAmountInr <= 0.0) {
    return DepositPointsResult.Rejected("Verified deposit amount must be positive.")
  }
  if (cleanTxId in snapshot.awardedDepositTxIds) {
    return DepositPointsResult.AlreadyAwarded(
      snapshot = snapshot,
      message = "Points already awarded for verified deposit $cleanTxId.",
    )
  }
  val earnedPoints = calculateDepositPoints(verifiedAmountInr)
  val roundedDeposit = ((verifiedAmountInr * 100.0).roundToInt() / 100.0)
  val newScore = (((snapshot.currentScore + earnedPoints) * 100.0).roundToInt() / 100.0)
  val newTotalDeposits = (((snapshot.totalDepositsInr + roundedDeposit) * 100.0).roundToInt() / 100.0)
  val scoreEntry =
    ScoreRecord(
      id = "sc-dep-$nowEpochMs-$cleanTxId",
      title = noteTitle.ifBlank { "Verified Deposit Points (20%)" },
      date = dateLabel,
      monthTag = monthTag,
      reference = referenceCode.ifBlank { cleanTxId },
      pointsDelta = earnedPoints,
      isRollOut = false,
      createdAtEpochMs = nowEpochMs,
    )
  val updated =
    snapshot.copy(
      currentScore = newScore,
      totalDepositsInr = newTotalDeposits,
      awardedDepositTxIds = snapshot.awardedDepositTxIds + cleanTxId,
      scoreHistory = listOf(scoreEntry) + snapshot.scoreHistory,
      updatedAtEpochMs = nowEpochMs,
    )
  return DepositPointsResult.Awarded(
    snapshot = updated,
    earnedPoints = earnedPoints,
    message = "Earned ${String.format("%,.2f", earnedPoints)} points from verified deposit.",
  )
}

internal fun applyPointsRedemptionToSnapshot(
  snapshot: AccountSnapshot,
  pointsToRedeem: Int,
  requestId: String,
  nowEpochMs: Long,
  dateLabel: String,
  monthTag: String,
): PointsRedeemResult {
  val cleanReq = requestId.trim()
  if (cleanReq.isEmpty()) {
    return PointsRedeemResult.Rejected("Missing redemption request ID.")
  }
  if (cleanReq in snapshot.processedRedemptionIds) {
    return PointsRedeemResult.DuplicateRequest(
      snapshot = snapshot,
      message = "This redemption request has already been processed.",
    )
  }
  if (pointsToRedeem < MIN_REDEEMABLE_POINTS || pointsToRedeem % MIN_REDEEMABLE_POINTS != 0) {
    return PointsRedeemResult.Rejected("Enter points in multiples of 100 (minimum 100 pts).")
  }
  if (pointsToRedeem.toDouble() > snapshot.currentScore + 1e-6) {
    return PointsRedeemResult.Rejected("Insufficient available points.")
  }

  val creditInr = calculateRedemptionInr(pointsToRedeem)
  if (creditInr <= 0.0) {
    return PointsRedeemResult.Rejected("Invalid redemption amount.")
  }

  val newAvailablePoints =
    (((snapshot.currentScore - pointsToRedeem).coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0)
  val newRedeemedPoints =
    (((snapshot.redeemedPoints + pointsToRedeem) * 100.0).roundToInt() / 100.0)
  val newBalanceInr =
    (((snapshot.previewBalanceInr + creditInr) * 100.0).roundToInt() / 100.0)
  val newBalanceUsdt = convertInrToUsdt(newBalanceInr)
  val newTotalRedemptionsInr =
    (((snapshot.totalRedemptionsInr + creditInr) * 100.0).roundToInt() / 100.0)

  val walletTx =
    WalletTransactionRecord(
      id = "wtx-rdm-$nowEpochMs",
      type = WalletTxType.DEPOSIT,
      amount = creditInr,
      status = TxStatus.SUCCESS,
      createdAt = dateLabel,
      note = "Points Redeemed ($pointsToRedeem pts)",
      createdAtEpochMs = nowEpochMs,
    )
  val ledgerTx =
    DemoTransaction(
      id = "tx-rdm-$nowEpochMs-$cleanReq",
      orderCode = cleanReq,
      title = "Points Redeemed ($pointsToRedeem pts)",
      tab = TransactionTab.RECEIVE,
      currency = CurrencyType.INR,
      amount = creditInr,
      rewardAmount = 0.0,
      date = dateLabel,
      status = TxStatus.SUCCESS,
      createdAtEpochMs = nowEpochMs,
    )
  val scoreEntry =
    ScoreRecord(
      id = "sc-rdm-$nowEpochMs-$cleanReq",
      title = "Points Redeemed (₹${String.format("%,.2f", creditInr)})",
      date = dateLabel,
      monthTag = monthTag,
      reference = cleanReq,
      pointsDelta = -pointsToRedeem.toDouble(),
      isRollOut = true,
      createdAtEpochMs = nowEpochMs,
    )

  val updated =
    snapshot.copy(
      currentScore = newAvailablePoints,
      redeemedPoints = newRedeemedPoints,
      previewBalanceInr = newBalanceInr,
      previewBalanceUsdt = newBalanceUsdt,
      totalRedemptionsInr = newTotalRedemptionsInr,
      processedRedemptionIds = snapshot.processedRedemptionIds + cleanReq,
      walletTransactions = listOf(walletTx) + snapshot.walletTransactions,
      transactions = listOf(ledgerTx) + snapshot.transactions,
      scoreHistory = listOf(scoreEntry) + snapshot.scoreHistory,
      updatedAtEpochMs = nowEpochMs,
    )

  return PointsRedeemResult.Success(
    snapshot = updated,
    redeemedPoints = pointsToRedeem,
    creditedInr = creditInr,
    message = "Redeemed $pointsToRedeem pts for ₹${String.format("%,.2f", creditInr)}!",
  )
}

internal fun applyVerifiedPurchaseCoinsToSnapshot(
  snapshot: AccountSnapshot,
  orderCode: String,
  verifiedPurchaseInr: Double,
  nowEpochMs: Long,
  dateLabel: String,
  monthTag: String,
): PurchaseCoinsResult {
  val cleanOrder = orderCode.trim()
  if (cleanOrder.isEmpty()) {
    return PurchaseCoinsResult.Rejected("Order code is required for purchase coins.")
  }
  if (!verifiedPurchaseInr.isFinite() || verifiedPurchaseInr <= 0.0) {
    return PurchaseCoinsResult.Rejected("Verified purchase amount must be positive.")
  }
  if (cleanOrder in snapshot.awardedPurchaseCoinOrderIds) {
    return PurchaseCoinsResult.AlreadyAwarded(
      snapshot = snapshot,
      message = "Purchase coins already awarded for $cleanOrder.",
    )
  }
  val earnedCoins = calculatePurchaseCoins(verifiedPurchaseInr)
  val roundedPurchase = ((verifiedPurchaseInr * 100.0).roundToInt() / 100.0)
  val newCoins = (((snapshot.coins + earnedCoins) * 100.0).roundToInt() / 100.0)
  val newTotalPurchases = (((snapshot.totalPurchasesInr + roundedPurchase) * 100.0).roundToInt() / 100.0)
  val entry =
    ScoreRecord(
      id = "sc-coin-$nowEpochMs-$cleanOrder",
      title = "Purchase Coins (20% of ₹${String.format("%,.0f", roundedPurchase)})",
      date = dateLabel,
      monthTag = monthTag,
      reference = cleanOrder,
      pointsDelta = earnedCoins,
      isRollOut = false,
      createdAtEpochMs = nowEpochMs,
    )
  val updated =
    snapshot.copy(
      coins = newCoins,
      totalPurchasesInr = newTotalPurchases,
      awardedPurchaseCoinOrderIds = snapshot.awardedPurchaseCoinOrderIds + cleanOrder,
      scoreHistory = listOf(entry) + snapshot.scoreHistory,
      updatedAtEpochMs = nowEpochMs,
    )
  return PurchaseCoinsResult.Awarded(
    snapshot = updated,
    earnedCoins = earnedCoins,
    message = "Earned ${String.format("%,.0f", earnedCoins)} Coins from verified purchase $cleanOrder.",
  )
}

internal fun applyPurchaseRefundToSnapshot(
  snapshot: AccountSnapshot,
  orderCode: String,
  refundInr: Double,
  reason: String,
  nowEpochMs: Long,
  dateLabel: String,
  monthTag: String,
): CoinReversalResult {
  val cleanOrder = orderCode.trim()
  if (cleanOrder.isEmpty()) {
    return CoinReversalResult.Rejected("Missing order code for refund.")
  }
  if (cleanOrder in snapshot.reversedCoinOrderIds && cleanOrder in snapshot.refundedOrderCodes) {
    return CoinReversalResult.AlreadyReversed(
      snapshot = snapshot,
      message = "Refund and coin reversal already applied for $cleanOrder.",
    )
  }
  val buyRec = snapshot.buyOrders.firstOrNull { it.orderCode == cleanOrder }
  val coinsToReverse =
    if (cleanOrder in snapshot.awardedPurchaseCoinOrderIds && cleanOrder !in snapshot.reversedCoinOrderIds) {
      buyRec?.coinsEarned?.takeIf { it > 0.0 }
        ?: calculatePurchaseCoins(buyRec?.totalPriceInr ?: refundInr)
    } else {
      0.0
    }
  val reservedDeduction = snapshot.reservedOrderDeductions[cleanOrder] ?: refundInr.coerceAtLeast(0.0)
  val applyInrRefund =
    if (cleanOrder !in snapshot.refundedOrderCodes && reservedDeduction > 0.0) reservedDeduction else 0.0

  val nextCoins =
    (((snapshot.coins - coinsToReverse).coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0)
  val nextPurchases =
    if (coinsToReverse > 0.0 && buyRec != null) {
      (((snapshot.totalPurchasesInr - buyRec.totalPriceInr).coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0)
    } else {
      snapshot.totalPurchasesInr
    }
  val nextBalance =
    (((snapshot.previewBalanceInr + applyInrRefund) * 100.0).roundToInt() / 100.0)
  val nextBalanceUsdt = convertInrToUsdt(nextBalance)

  val nextScoreHistory =
    if (coinsToReverse > 0.0) {
      listOf(
        ScoreRecord(
          id = "sc-coin-rev-$nowEpochMs-$cleanOrder",
          title = "Purchase Coins Reversed ($reason)",
          date = dateLabel,
          monthTag = monthTag,
          reference = cleanOrder,
          pointsDelta = -coinsToReverse,
          isRollOut = true,
          createdAtEpochMs = nowEpochMs,
        )
      ) + snapshot.scoreHistory
    } else {
      snapshot.scoreHistory
    }

  val nextWalletTxs =
    if (applyInrRefund > 0.0) {
      listOf(
        WalletTransactionRecord(
          id = "wtx-rfd-$nowEpochMs-$cleanOrder",
          type = WalletTxType.DEPOSIT,
          amount = applyInrRefund,
          status = TxStatus.SUCCESS,
          createdAt = dateLabel,
          note = "Automatic Refund ($cleanOrder)",
          createdAtEpochMs = nowEpochMs,
        )
      ) + snapshot.walletTransactions
    } else {
      snapshot.walletTransactions
    }

  val updatedBuyOrders =
    snapshot.buyOrders.map { bo ->
      if (bo.orderCode == cleanOrder) {
        bo.copy(status = com.example.model.BuyOrderStatus.FAILED, coinsReversed = true)
      } else {
        bo
      }
    }

  val updated =
    snapshot.copy(
      coins = nextCoins,
      totalPurchasesInr = nextPurchases,
      previewBalanceInr = nextBalance,
      previewBalanceUsdt = nextBalanceUsdt,
      buyOrders = updatedBuyOrders,
      reversedCoinOrderIds =
        if (coinsToReverse > 0.0) snapshot.reversedCoinOrderIds + cleanOrder
        else snapshot.reversedCoinOrderIds,
      refundedOrderCodes =
        if (applyInrRefund > 0.0) snapshot.refundedOrderCodes + cleanOrder
        else snapshot.refundedOrderCodes,
      reservedOrderDeductions = snapshot.reservedOrderDeductions - cleanOrder,
      scoreHistory = nextScoreHistory,
      walletTransactions = nextWalletTxs,
      updatedAtEpochMs = nowEpochMs,
    )

  return CoinReversalResult.Reversed(
    snapshot = updated,
    reversedCoins = coinsToReverse,
    refundedInr = applyInrRefund,
    message =
      buildString {
        if (applyInrRefund > 0.0) append("Refunded ₹${String.format("%,.2f", applyInrRefund)}. ")
        if (coinsToReverse > 0.0) append("Reversed ${String.format("%,.0f", coinsToReverse)} Coins.")
      }.trim().ifBlank { "Order $cleanOrder marked failed with no charge." },
  )
}

internal fun applyCoinRedemptionToSnapshot(
  snapshot: AccountSnapshot,
  coinsToRedeem: Int,
  requestId: String,
  nowEpochMs: Long,
  dateLabel: String,
  monthTag: String,
): CoinRedeemResult {
  val cleanReq = requestId.trim()
  if (cleanReq.isEmpty()) {
    return CoinRedeemResult.Rejected("Missing coin redemption request ID.")
  }
  if (cleanReq in snapshot.processedCoinRedemptionIds) {
    return CoinRedeemResult.DuplicateRequest(
      snapshot = snapshot,
      message = "This coin redemption request has already been processed.",
    )
  }
  if (coinsToRedeem < MIN_REDEEMABLE_COINS) {
    return CoinRedeemResult.Rejected("Enter at least 1 Coin to redeem.")
  }
  if (coinsToRedeem.toDouble() > snapshot.coins + 1e-6) {
    return CoinRedeemResult.Rejected("Insufficient available Coins.")
  }
  val creditInr = calculateCoinRedemptionInr(coinsToRedeem)
  if (creditInr <= 0.0) {
    return CoinRedeemResult.Rejected("Coin redemption value is too small.")
  }
  val nextCoins =
    (((snapshot.coins - coinsToRedeem).coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0)
  val nextRedeemedCoins =
    (((snapshot.redeemedCoins + coinsToRedeem) * 100.0).roundToInt() / 100.0)
  val nextBalanceInr =
    (((snapshot.previewBalanceInr + creditInr) * 100.0).roundToInt() / 100.0)
  val nextBalanceUsdt = convertInrToUsdt(nextBalanceInr)
  val nextTotalRedemptions =
    (((snapshot.totalRedemptionsInr + creditInr) * 100.0).roundToInt() / 100.0)

  val walletTx =
    WalletTransactionRecord(
      id = "wtx-coin-rdm-$nowEpochMs",
      type = WalletTxType.DEPOSIT,
      amount = creditInr,
      status = TxStatus.SUCCESS,
      createdAt = dateLabel,
      note = "Coins Redeemed ($coinsToRedeem Coins @ 2%)",
      createdAtEpochMs = nowEpochMs,
    )
  val ledgerTx =
    DemoTransaction(
      id = "tx-coin-rdm-$nowEpochMs-$cleanReq",
      orderCode = cleanReq,
      title = "Coins Redeemed ($coinsToRedeem Coins @ 2%)",
      tab = TransactionTab.RECEIVE,
      currency = CurrencyType.INR,
      amount = creditInr,
      rewardAmount = 0.0,
      date = dateLabel,
      status = TxStatus.SUCCESS,
      createdAtEpochMs = nowEpochMs,
    )
  val scoreEntry =
    ScoreRecord(
      id = "sc-coin-rdm-$nowEpochMs-$cleanReq",
      title = "Coins Redeemed ($coinsToRedeem @ 2% = ₹${String.format("%,.2f", creditInr)})",
      date = dateLabel,
      monthTag = monthTag,
      reference = cleanReq,
      pointsDelta = -coinsToRedeem.toDouble(),
      isRollOut = true,
      createdAtEpochMs = nowEpochMs,
    )

  val updated =
    snapshot.copy(
      coins = nextCoins,
      redeemedCoins = nextRedeemedCoins,
      previewBalanceInr = nextBalanceInr,
      previewBalanceUsdt = nextBalanceUsdt,
      totalRedemptionsInr = nextTotalRedemptions,
      processedCoinRedemptionIds = snapshot.processedCoinRedemptionIds + cleanReq,
      walletTransactions = listOf(walletTx) + snapshot.walletTransactions,
      transactions = listOf(ledgerTx) + snapshot.transactions,
      scoreHistory = listOf(scoreEntry) + snapshot.scoreHistory,
      updatedAtEpochMs = nowEpochMs,
    )

  return CoinRedeemResult.Success(
    snapshot = updated,
    redeemedCoins = coinsToRedeem,
    creditedInr = creditInr,
    message = "Redeemed $coinsToRedeem Coins at 2% for ₹${String.format("%,.2f", creditInr)}!",
  )
}

internal fun applyTeamResetToSnapshot(
  snapshot: AccountSnapshot,
  nowEpochMs: Long,
): TeamResetResult {
  if (snapshot.role != AccountRole.OWNER) {
    return TeamResetResult.Unauthorized(
      "Unauthorized: Only the platform Owner can reset Team data."
    )
  }
  val updated =
    snapshot.copy(
      teamStats = TeamStats(),
      teamMembers = emptyList(),
      updatedAtEpochMs = nowEpochMs,
    )
  return TeamResetResult.Success(
    snapshot = updated,
    message = "Team commissions and member roster reset by Owner.",
  )
}

internal fun applyWithdrawalReserveToSnapshot(
  snapshot: AccountSnapshot,
  amountInr: Double,
  requestId: String,
  nowEpochMs: Long,
  allowInclusive500: Boolean = false,
): WithdrawalReserveResult {
  val cleanReq = requestId.trim()
  if (cleanReq.isEmpty()) {
    return WithdrawalReserveResult.Rejected("Missing withdrawal request ID.")
  }
  val validAmount =
    if (allowInclusive500) {
      amountInr.isFinite() && amountInr >= com.example.model.WITHDRAWAL_INR_MANUAL_MIN - 1e-6
    } else {
      isValidWithdrawalAmount(amountInr)
    }
  if (!validAmount) {
    return WithdrawalReserveResult.Rejected(
      if (allowInclusive500) "Minimum withdrawal is ₹500." else MINIMUM_WITHDRAWAL_ERROR
    )
  }
  if (cleanReq in snapshot.processedWithdrawalRequestIds) {
    return WithdrawalReserveResult.DuplicateRequest(
      snapshot = snapshot,
      message = "Duplicate withdrawal request blocked.",
    )
  }
  if (amountInr > snapshot.previewBalanceInr + 1e-6) {
    return WithdrawalReserveResult.Rejected("Insufficient wallet balance for this payout.")
  }
  val roundedAmt = ((amountInr * 100.0).roundToInt() / 100.0)
  val nextBal = (((snapshot.previewBalanceInr - roundedAmt).coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0)
  val nextUsdt = convertInrToUsdt(nextBal)
  val nextReserved = (((snapshot.reservedWithdrawalInr + roundedAmt) * 100.0).roundToInt() / 100.0)
  return WithdrawalReserveResult.Reserved(
    snapshot =
      snapshot.copy(
        previewBalanceInr = nextBal,
        previewBalanceUsdt = nextUsdt,
        reservedWithdrawalInr = nextReserved,
        processedWithdrawalRequestIds = snapshot.processedWithdrawalRequestIds + cleanReq,
        updatedAtEpochMs = nowEpochMs,
      ),
    reservedAmountInr = roundedAmt,
  )
}

internal fun applyWithdrawalRefundToSnapshot(
  snapshot: AccountSnapshot,
  amountInr: Double,
  requestId: String,
  reason: String,
  nowEpochMs: Long,
  dateLabel: String,
): WithdrawalRefundResult {
  if (!amountInr.isFinite() || amountInr <= 0.0) {
    return WithdrawalRefundResult.Rejected("Invalid withdrawal refund amount.")
  }
  val roundedAmt = ((amountInr * 100.0).roundToInt() / 100.0)
  val nextBal = (((snapshot.previewBalanceInr + roundedAmt) * 100.0).roundToInt() / 100.0)
  val nextUsdt = convertInrToUsdt(nextBal)
  val nextReserved =
    (((snapshot.reservedWithdrawalInr - roundedAmt).coerceAtLeast(0.0) * 100.0).roundToInt() / 100.0)
  val failedWalletTx =
    WalletTransactionRecord(
      id = "wtx-wdr-rfd-$nowEpochMs",
      type = WalletTxType.PAYOUT,
      amount = roundedAmt,
      status = TxStatus.FAILED,
      createdAt = dateLabel,
      note = "Auto-Refunded ($reason)",
      createdAtEpochMs = nowEpochMs,
    )
  val updated =
    snapshot.copy(
      previewBalanceInr = nextBal,
      previewBalanceUsdt = nextUsdt,
      reservedWithdrawalInr = nextReserved,
      walletTransactions = listOf(failedWalletTx) + snapshot.walletTransactions,
      updatedAtEpochMs = nowEpochMs,
    )
  return WithdrawalRefundResult.Refunded(
    snapshot = updated,
    refundedAmountInr = roundedAmt,
    message = "Withdrawal failed ($reason). ₹${String.format("%,.2f", roundedAmt)} refunded automatically.",
  )
}

internal fun resolveReferrerRecordInMap(
  accounts: Map<String, StoredAccountRecord>,
  rawCodeOrUserId: String,
): StoredAccountRecord? {
  val norm = normalizeReferralCode(rawCodeOrUserId)
  if (norm.isEmpty()) return null
  return accounts.values.firstOrNull { rec ->
    normalizeReferralCode(rec.userId) == norm ||
      normalizeReferralCode(rec.snapshot.profile.invitationCode) == norm
  }
}

internal fun linkReferralRelationInMap(
  accounts: MutableMap<String, StoredAccountRecord>,
  referrals: MutableMap<String, ReferralRecord>,
  referredUserId: String,
  rawReferralCode: String,
  attributionSource: ReferralAttributionSource,
  apkDownloaded: Boolean,
  nowEpochMs: Long,
  dateLabel: String,
): ReferralLinkResult {
  val cleanCode = normalizeReferralCode(rawReferralCode)
  if (cleanCode.isEmpty()) {
    return ReferralLinkResult.Rejected("Referral code is required.")
  }
  val referredRecord =
    accounts[referredUserId]
      ?: return ReferralLinkResult.Rejected("Referred user account not found.")

  if (referredRecord.snapshot.referredByUserId.isNotBlank() ||
    referrals.values.any { it.referredUserId == referredUserId }
  ) {
    return ReferralLinkResult.Rejected("Referral attribution is already registered for this account.")
  }

  val referrer =
    resolveReferrerRecordInMap(accounts, cleanCode)
      ?: return ReferralLinkResult.Rejected("Referral code not found.")

  if (referrer.userId == referredUserId ||
    normalizeReferralCode(referredRecord.snapshot.profile.invitationCode) == cleanCode ||
    (referrer.normalizedMobile.isNotBlank() &&
      referrer.normalizedMobile == referredRecord.normalizedMobile)
  ) {
    return ReferralLinkResult.Rejected("Self-referral is not permitted.")
  }

  if (referredRecord.normalizedMobile.isNotBlank() &&
    referrals.values.any {
      it.referredNormalizedMobile.isNotBlank() &&
        it.referredNormalizedMobile == referredRecord.normalizedMobile &&
        it.status != ReferralStatus.REJECTED
    }
  ) {
    return ReferralLinkResult.Rejected("This mobile number already has a linked referral record.")
  }

  val referralId = "ref_$referredUserId"
  val linkEntry =
    ReferralReviewHistoryEntry(
      action = "Referral Linked",
      actorEmail = referredUserId,
      note = "Linked via ${attributionSource.label} (${referrer.snapshot.profile.invitationCode})",
      timestampLabel = dateLabel,
      timestampEpochMs = nowEpochMs,
    )
  val newReferral =
    ReferralRecord(
      referralId = referralId,
      referrerUserId = referrer.userId,
      referrerCode = referrer.snapshot.profile.invitationCode,
      referrerName = referrer.snapshot.profile.displayName,
      referrerNormalizedMobile = referrer.normalizedMobile,
      referredUserId = referredUserId,
      referredDisplayName = referredRecord.snapshot.profile.displayName,
      referredNormalizedMobile = referredRecord.normalizedMobile,
      referralDate = dateLabel,
      createdAtEpochMs = nowEpochMs,
      updatedAtEpochMs = nowEpochMs,
      status = ReferralStatus.PENDING_QUALIFICATION,
      verifiedCumulativeDepositInr = 0.0,
      targetDepositInr = REFERRAL_DEPOSIT_TARGET_INR,
      creditedDepositTxIds = emptySet(),
      bonusAmountInr = REFERRAL_BONUS_INR,
      bonusCredited = false,
      attributionSource = attributionSource,
      apkDownloaded = apkDownloaded,
      suspiciousFlag = false,
      suspiciousReason = "",
      complianceVerified = true,
      reviewHistory = listOf(linkEntry),
    )
  referrals[referralId] = newReferral

  val updatedReferredSnapshot =
    referredRecord.snapshot.copy(
      referralCode = referrer.snapshot.profile.invitationCode,
      referredByUserId = referrer.userId,
      referredByCode = referrer.snapshot.profile.invitationCode,
      updatedAtEpochMs = nowEpochMs,
    )
  accounts[referredUserId] = referredRecord.copy(snapshot = updatedReferredSnapshot)

  val existingReferrer = accounts[referrer.userId]
  if (existingReferrer != null) {
    val alreadyMember =
      existingReferrer.snapshot.teamMembers.any { it.id == "tm-$referredUserId" || it.name.contains(referredUserId) }
    if (!alreadyMember) {
      val nextMember =
        TeamMember(
          id = "tm-$referredUserId",
          name = "${referredRecord.snapshot.profile.displayName} ($referredUserId)",
          level = "Level B",
          totalDepositInr = 0.0,
          commissionEarnedInr = 0.0,
          joinedDate = dateLabel.take(10),
          isActive = true,
        )
      // Preserve exact Level B (2%) and Level C (1.5%) commission rates untouched.
      val updatedStats =
        existingReferrer.snapshot.teamStats.copy(
          totalTeamMembers = existingReferrer.snapshot.teamStats.totalTeamMembers + 1,
          levelBCount = existingReferrer.snapshot.teamStats.levelBCount + 1,
        )
      accounts[referrer.userId] =
        existingReferrer.copy(
          snapshot =
            existingReferrer.snapshot.copy(
              teamStats = updatedStats,
              teamMembers = listOf(nextMember) + existingReferrer.snapshot.teamMembers,
              updatedAtEpochMs = nowEpochMs,
            )
        )
    }
  }

  return ReferralLinkResult.Linked(
    referral = newReferral,
    updatedReferredSnapshot = updatedReferredSnapshot,
    message = "Referral linked to ${referrer.userId}.",
  )
}

internal fun creditReferralBonusInMap(
  accounts: MutableMap<String, StoredAccountRecord>,
  referrals: MutableMap<String, ReferralRecord>,
  bonusLedger: MutableList<ReferralBonusTransaction>,
  referralId: String,
  nowEpochMs: Long,
  dateLabel: String,
): Triple<ReferralRecord, ReferralBonusTransaction?, AccountSnapshot?> {
  val current = referrals[referralId] ?: throw IllegalArgumentException("Referral not found")
  val bonusTxId = "refbonus_${current.referralId}"
  val referrerRec = accounts[current.referrerUserId]

  if (current.bonusCredited ||
    current.status == ReferralStatus.REJECTED ||
    current.verifiedCumulativeDepositInr + 1e-6 < current.targetDepositInr ||
    referrerRec == null ||
    bonusTxId in referrerRec.snapshot.processedReferralBonusIds ||
    bonusLedger.any { it.bonusTxId == bonusTxId || it.referralId == current.referralId }
  ) {
    return Triple(current, null, referrerRec?.snapshot)
  }

  val roundedBonus = REFERRAL_BONUS_INR
  val walletTxId = "wtx-$bonusTxId"
  val walletTx =
    WalletTransactionRecord(
      id = walletTxId,
      type = WalletTxType.DEPOSIT,
      amount = roundedBonus,
      status = TxStatus.SUCCESS,
      createdAt = dateLabel,
      note = "Referral Bonus (₹400 • Referred ${current.referredUserId})",
      createdAtEpochMs = nowEpochMs,
    )
  val ledgerTx =
    DemoTransaction(
      id = "tx-$bonusTxId",
      orderCode = bonusTxId.uppercase(),
      title = "Referral Bonus Credited (${current.referredUserId})",
      tab = TransactionTab.RECEIVE,
      currency = CurrencyType.INR,
      amount = roundedBonus,
      rewardAmount = 0.0,
      date = dateLabel,
      status = TxStatus.SUCCESS,
      createdAtEpochMs = nowEpochMs,
    )
  val bonusTx =
    ReferralBonusTransaction(
      bonusTxId = bonusTxId,
      referralId = current.referralId,
      referrerUserId = referrerRec.userId,
      referredUserId = current.referredUserId,
      amountInr = roundedBonus,
      amountUsdt = convertInrToUsdt(roundedBonus),
      walletTransactionId = walletTxId,
      createdAt = dateLabel,
      createdAtEpochMs = nowEpochMs,
      status = TxStatus.SUCCESS,
      note = "₹400 Referral Bonus after ₹10,000 verified deposits by ${current.referredUserId}",
    )

  val newBalanceInr = (((referrerRec.snapshot.previewBalanceInr + roundedBonus) * 100.0).roundToInt() / 100.0)
  val newBalanceUsdt = convertInrToUsdt(newBalanceInr)
  val updatedReferrerSnapshot =
    referrerRec.snapshot.copy(
      previewBalanceInr = newBalanceInr,
      previewBalanceUsdt = newBalanceUsdt,
      processedReferralBonusIds = referrerRec.snapshot.processedReferralBonusIds + bonusTxId,
      referralBonusTransactions = listOf(bonusTx) + referrerRec.snapshot.referralBonusTransactions,
      walletTransactions = listOf(walletTx) + referrerRec.snapshot.walletTransactions,
      transactions = listOf(ledgerTx) + referrerRec.snapshot.transactions,
      updatedAtEpochMs = nowEpochMs,
    )
  accounts[referrerRec.userId] = referrerRec.copy(snapshot = updatedReferrerSnapshot)
  bonusLedger.add(0, bonusTx)

  val bonusEntry =
    ReferralReviewHistoryEntry(
      action = "₹400 Bonus Credited",
      actorEmail = "SYSTEM",
      note = "Credited ₹400.00 bonus ($bonusTxId)",
      timestampLabel = dateLabel,
      timestampEpochMs = nowEpochMs,
    )
  val updatedReferral =
    current.copy(
      status = ReferralStatus.BONUS_CREDITED,
      bonusCredited = true,
      bonusTransactionId = bonusTxId,
      bonusCreditedAtEpochMs = nowEpochMs,
      updatedAtEpochMs = nowEpochMs,
      reviewHistory = current.reviewHistory + bonusEntry,
    )
  referrals[current.referralId] = updatedReferral

  return Triple(updatedReferral, bonusTx, updatedReferrerSnapshot)
}

internal fun processVerifiedDepositForReferralInMap(
  accounts: MutableMap<String, StoredAccountRecord>,
  referrals: MutableMap<String, ReferralRecord>,
  bonusLedger: MutableList<ReferralBonusTransaction>,
  referredUserId: String,
  depositTxId: String,
  verifiedAmountInr: Double,
  nowEpochMs: Long,
  dateLabel: String,
): ReferralDepositProgressResult {
  val cleanTxId = depositTxId.trim()
  if (cleanTxId.isEmpty() || !verifiedAmountInr.isFinite() || verifiedAmountInr <= 0.0) {
    return ReferralDepositProgressResult.DuplicateOrIgnored(null, "Invalid deposit payload for referral check.")
  }

  val referral =
    referrals.values.firstOrNull { it.referredUserId == referredUserId }
      ?: return ReferralDepositProgressResult.NoReferral("User $referredUserId has no linked referrer.")

  if (referral.status == ReferralStatus.REJECTED) {
    return ReferralDepositProgressResult.DuplicateOrIgnored(referral, "Referral was rejected.")
  }

  if (cleanTxId in referral.creditedDepositTxIds) {
    return ReferralDepositProgressResult.DuplicateOrIgnored(
      referral = referral,
      message = "Deposit $cleanTxId already counted toward referral target.",
    )
  }

  val referrer = accounts[referral.referrerUserId]
  val referred = accounts[referredUserId]
  val isSelfOrDuplicateFraud =
    referral.referrerUserId == referral.referredUserId ||
      (referrer != null &&
        referred != null &&
        referrer.normalizedMobile.isNotBlank() &&
        referrer.normalizedMobile == referred.normalizedMobile)

  if (isSelfOrDuplicateFraud) {
    val fraudEntry =
      ReferralReviewHistoryEntry(
        action = "Self-Referral Blocked",
        actorEmail = "SYSTEM",
        note = "Self-referral or duplicate mobile fraud detected.",
        timestampLabel = dateLabel,
        timestampEpochMs = nowEpochMs,
      )
    val flagged =
      referral.copy(
        status = ReferralStatus.REJECTED,
        suspiciousFlag = true,
        suspiciousReason = "Self-referral or duplicate mobile fraud detected.",
        complianceVerified = false,
        rejectionReason = "Blocked by anti-fraud verification.",
        updatedAtEpochMs = nowEpochMs,
        reviewHistory = referral.reviewHistory + fraudEntry,
      )
    referrals[flagged.referralId] = flagged
    return ReferralDepositProgressResult.DuplicateOrIgnored(flagged, "Self-referral blocked.")
  }

  val addedRounded = ((verifiedAmountInr * 100.0).roundToInt() / 100.0)
  val newCumulative =
    (((referral.verifiedCumulativeDepositInr + addedRounded) * 100.0).roundToInt() / 100.0)
  val nextTxIds = referral.creditedDepositTxIds + cleanTxId
  val targetReached = newCumulative + 1e-6 >= referral.targetDepositInr
  val depositEntry =
    ReferralReviewHistoryEntry(
      action = if (targetReached) "Target ₹10,000 Reached" else "Deposit Verified",
      actorEmail = referredUserId,
      note = "+₹${String.format("%,.2f", addedRounded)} ($cleanTxId) • Total ₹${String.format("%,.2f", newCumulative)}",
      timestampLabel = dateLabel,
      timestampEpochMs = nowEpochMs,
    )

  val updatedProgress =
    referral.copy(
      verifiedCumulativeDepositInr = newCumulative,
      creditedDepositTxIds = nextTxIds,
      status =
        when {
          referral.bonusCredited -> ReferralStatus.BONUS_CREDITED
          targetReached -> ReferralStatus.QUALIFIED
          else -> ReferralStatus.PENDING_QUALIFICATION
        },
      updatedAtEpochMs = nowEpochMs,
      reviewHistory = referral.reviewHistory + depositEntry,
    )
  referrals[updatedProgress.referralId] = updatedProgress

  if (targetReached &&
    !updatedProgress.bonusCredited &&
    !updatedProgress.suspiciousFlag &&
    updatedProgress.complianceVerified
  ) {
    val (creditedRef, bonusTx, updatedReferrerSnapshot) =
      creditReferralBonusInMap(
        accounts = accounts,
        referrals = referrals,
        bonusLedger = bonusLedger,
        referralId = updatedProgress.referralId,
        nowEpochMs = nowEpochMs,
        dateLabel = dateLabel,
      )
    val creditedNow = bonusTx != null
    return ReferralDepositProgressResult.Progressed(
      referral = creditedRef,
      bonusCreditedNow = creditedNow,
      bonusTransaction = bonusTx,
      updatedReferrerSnapshot = updatedReferrerSnapshot,
      message =
        if (creditedNow) {
          "Referral target ₹10,000 reached! ₹400.00 credited to referrer ${creditedRef.referrerUserId}."
        } else {
          "Referral qualified for ${creditedRef.referredUserId}."
        },
    )
  }

  val remaining = updatedProgress.remainingDepositInr
  return ReferralDepositProgressResult.Progressed(
    referral = updatedProgress,
    bonusCreditedNow = false,
    bonusTransaction = null,
    updatedReferrerSnapshot = referrer?.snapshot,
    message =
      if (targetReached && updatedProgress.suspiciousFlag) {
        "Referral reached ₹10,000 target and is held for Admin review."
      } else {
        "Referral deposit progress updated: ₹${String.format("%,.2f", remaining)} remaining to qualify."
      },
  )
}

internal fun isRequesterAdminInMap(
  accounts: Map<String, StoredAccountRecord>,
  requesterUserId: String,
  requesterEmail: String?,
): Boolean {
  val accountRole = accounts[requesterUserId]?.snapshot?.role ?: AccountRole.USER
  return isReferralAdminAuthorized(accountRole, requesterEmail)
}

internal fun filterReferralsForAdmin(
  allReferrals: Collection<ReferralRecord>,
  filter: AdminReferralFilter,
  searchQuery: String,
): List<ReferralRecord> {
  val q = searchQuery.trim()
  return allReferrals
    .filter { rec ->
      val matchesFilter =
        when (filter) {
          AdminReferralFilter.ALL -> true
          AdminReferralFilter.PENDING ->
            rec.status == ReferralStatus.PENDING_QUALIFICATION ||
              rec.status == ReferralStatus.REGISTERED ||
              rec.status == ReferralStatus.LINK_OPENED ||
              rec.status == ReferralStatus.APK_DOWNLOADED
          AdminReferralFilter.QUALIFIED -> rec.status == ReferralStatus.QUALIFIED
          AdminReferralFilter.BONUS_CREDITED ->
            rec.status == ReferralStatus.BONUS_CREDITED || rec.bonusCredited
          AdminReferralFilter.REJECTED -> rec.status == ReferralStatus.REJECTED
          AdminReferralFilter.SUSPICIOUS -> rec.suspiciousFlag
        }
      val matchesSearch =
        q.isEmpty() ||
          rec.referralId.contains(q, ignoreCase = true) ||
          rec.referrerUserId.contains(q, ignoreCase = true) ||
          rec.referrerName.contains(q, ignoreCase = true) ||
          rec.referrerNormalizedMobile.contains(q, ignoreCase = true) ||
          rec.referredUserId.contains(q, ignoreCase = true) ||
          rec.referrerCode.contains(q, ignoreCase = true) ||
          rec.referredDisplayName.contains(q, ignoreCase = true) ||
          rec.referredNormalizedMobile.contains(q, ignoreCase = true) ||
          (rec.bonusTransactionId?.contains(q, ignoreCase = true) == true)
      matchesFilter && matchesSearch
    }
    .sortedByDescending { it.updatedAtEpochMs }
}

internal fun reviewReferralByAdminInMap(
  accounts: MutableMap<String, StoredAccountRecord>,
  referrals: MutableMap<String, ReferralRecord>,
  bonusLedger: MutableList<ReferralBonusTransaction>,
  requesterUserId: String,
  requesterEmail: String?,
  referralId: String,
  approve: Boolean,
  reason: String,
  nowEpochMs: Long,
  dateLabel: String,
): AdminReferralReviewResult {
  if (!isRequesterAdminInMap(accounts, requesterUserId, requesterEmail)) {
    return AdminReferralReviewResult.Unauthorized("Admin authorization required.")
  }
  val existing =
    referrals[referralId]
      ?: return AdminReferralReviewResult.Rejected("Referral record $referralId not found.")
  if (existing.bonusCredited || existing.status == ReferralStatus.BONUS_CREDITED) {
    return AdminReferralReviewResult.Rejected("₹400 bonus has already been credited and locked.")
  }

  val adminTag = requesterEmail?.takeIf { it.isNotBlank() } ?: requesterUserId
  if (!approve) {
    val cleanReason = reason.trim().ifBlank { "Rejected by Admin" }
    val rejectEntry =
      ReferralReviewHistoryEntry(
        action = "Admin Rejected",
        actorEmail = adminTag,
        note = cleanReason,
        timestampLabel = dateLabel,
        timestampEpochMs = nowEpochMs,
      )
    val rejected =
      existing.copy(
        status = ReferralStatus.REJECTED,
        complianceVerified = false,
        reviewedByAdminId = adminTag,
        rejectionReason = cleanReason,
        updatedAtEpochMs = nowEpochMs,
        reviewHistory = existing.reviewHistory + rejectEntry,
      )
    referrals[referralId] = rejected
    return AdminReferralReviewResult.Updated(
      referral = rejected,
      bonusCreditedNow = false,
      bonusTransaction = null,
      updatedReferrerSnapshot = accounts[existing.referrerUserId]?.snapshot,
      message = "Referral $referralId rejected.",
    )
  }

  val approveEntry =
    ReferralReviewHistoryEntry(
      action = "Admin Approved",
      actorEmail = adminTag,
      note = reason.trim().ifBlank { "Compliance approved by Admin" },
      timestampLabel = dateLabel,
      timestampEpochMs = nowEpochMs,
    )
  val approved =
    existing.copy(
      suspiciousFlag = false,
      suspiciousReason = "",
      complianceVerified = true,
      reviewedByAdminId = adminTag,
      rejectionReason = "",
      status =
        if (existing.verifiedCumulativeDepositInr + 1e-6 >= existing.targetDepositInr) {
          ReferralStatus.QUALIFIED
        } else {
          ReferralStatus.PENDING_QUALIFICATION
        },
      updatedAtEpochMs = nowEpochMs,
      reviewHistory = existing.reviewHistory + approveEntry,
    )
  referrals[referralId] = approved

  return if (approved.status == ReferralStatus.QUALIFIED) {
    val (creditedRef, bonusTx, updatedReferrerSnapshot) =
      creditReferralBonusInMap(
        accounts = accounts,
        referrals = referrals,
        bonusLedger = bonusLedger,
        referralId = approved.referralId,
        nowEpochMs = nowEpochMs,
        dateLabel = dateLabel,
      )
    AdminReferralReviewResult.Updated(
      referral = creditedRef,
      bonusCreditedNow = bonusTx != null,
      bonusTransaction = bonusTx,
      updatedReferrerSnapshot = updatedReferrerSnapshot,
      message =
        if (bonusTx != null) "Approved & ₹400 credited to ${creditedRef.referrerUserId}."
        else "Referral approved.",
    )
  } else {
    AdminReferralReviewResult.Updated(
      referral = approved,
      bonusCreditedNow = false,
      bonusTransaction = null,
      updatedReferrerSnapshot = accounts[approved.referrerUserId]?.snapshot,
      message = "Referral compliance approved; waiting for ₹10,000 cumulative verified deposits.",
    )
  }
}

class InMemoryAuthDatabaseBackend : AuthDatabaseBackend {
  private val mutex = Mutex()
  private val mobileToUserId = mutableMapOf<String, String>()
  private val accounts = mutableMapOf<String, StoredAccountRecord>()
  private val referralRecords = mutableMapOf<String, ReferralRecord>()
  private val referralBonusLedger = mutableListOf<ReferralBonusTransaction>()
  private var marketplaceState = SharedMarketplaceState()

  private fun resolveUidByMobileLocked(normalizedMobile: String): String? {
    val canonical = AuthCrypto.normalizeMobileNumber(normalizedMobile) ?: normalizedMobile.trim()
    for (candidate in AuthCrypto.mobileLookupCandidates(canonical)) {
      val uid = mobileToUserId[candidate]
      if (uid != null && uid in accounts) {
        if (candidate != canonical && canonical !in mobileToUserId) {
          mobileToUserId[canonical] = uid
        }
        return uid
      }
    }
    val matched =
      accounts.values.firstOrNull { rec ->
        val recCanon = AuthCrypto.normalizeMobileNumber(rec.normalizedMobile) ?: rec.normalizedMobile.trim()
        recCanon == canonical || rec.normalizedMobile in AuthCrypto.mobileLookupCandidates(canonical)
      }
    if (matched != null) {
      mobileToUserId[canonical] = matched.userId
      return matched.userId
    }
    return null
  }

  override suspend fun isMobileRegistered(normalizedMobile: String): Boolean =
    mutex.withLock { resolveUidByMobileLocked(normalizedMobile) != null }

  override suspend fun getAccountByMobile(normalizedMobile: String): StoredAccountRecord? =
    mutex.withLock {
      val uid = resolveUidByMobileLocked(normalizedMobile) ?: return@withLock null
      val rec = accounts[uid] ?: return@withLock null
      val migrated = migrateSnapshotStatsBaselineIfNeeded(rec.snapshot)
      if (migrated !== rec.snapshot) {
        val next = rec.copy(snapshot = migrated)
        accounts[uid] = next
        next
      } else rec
    }

  override suspend fun getAccountByUserId(userId: String): StoredAccountRecord? =
    mutex.withLock {
      val rec = accounts[userId] ?: return@withLock null
      val migrated = migrateSnapshotStatsBaselineIfNeeded(rec.snapshot)
      if (migrated !== rec.snapshot) {
        val next = rec.copy(snapshot = migrated)
        accounts[userId] = next
        next
      } else rec
    }

  override suspend fun createAccountAtomically(
    normalizedMobile: String,
    passwordHash: String,
    initialSnapshotFactory: (userId: String) -> AccountSnapshot,
  ): RegisterResult =
    mutex.withLock {
      val canonical = AuthCrypto.normalizeMobileNumber(normalizedMobile) ?: normalizedMobile.trim()
      if (resolveUidByMobileLocked(canonical) != null) {
        return@withLock RegisterResult.AlreadyRegistered(
          existingMobile = canonical,
          message = "This mobile number is already registered. Please log in to your existing account.",
        )
      }
      var newUserId = AuthCrypto.generatePermanentUserId()
      while (newUserId in accounts) {
        newUserId = AuthCrypto.generatePermanentUserId()
      }
      val snapshot = initialSnapshotFactory(newUserId)
      val record =
        StoredAccountRecord(
          userId = newUserId,
          normalizedMobile = canonical,
          passwordHash = passwordHash,
          snapshot = snapshot,
        )
      mobileToUserId[canonical] = newUserId
      accounts[newUserId] = record
      RegisterResult.Success(
        account = snapshot,
        message = "Account created with permanent ID $newUserId.",
      )
    }

  override suspend fun updatePasswordHash(
    userId: String,
    newPasswordHash: String,
    updatedAtEpochMs: Long,
  ): Boolean =
    mutex.withLock {
      val existing = accounts[userId] ?: return@withLock false
      accounts[userId] =
        existing.copy(
          passwordHash = newPasswordHash,
          snapshot = existing.snapshot.copy(updatedAtEpochMs = updatedAtEpochMs),
        )
      true
    }

  override suspend fun upsertRecoveredAccountWithPassword(
    snapshot: AccountSnapshot,
    newPasswordHash: String,
  ): Boolean =
    mutex.withLock {
      val canonical =
        AuthCrypto.normalizeMobileNumber(snapshot.normalizedMobile) ?: snapshot.normalizedMobile.trim()
      if (canonical.isEmpty() || snapshot.userId.isBlank()) return@withLock false
      val existingUid = resolveUidByMobileLocked(canonical)
      val targetUid = existingUid ?: snapshot.userId
      val existingRec = accounts[targetUid]
      val nextSnapshot =
        (existingRec?.snapshot ?: snapshot).copy(
          userId = targetUid,
          normalizedMobile = canonical,
          updatedAtEpochMs = System.currentTimeMillis(),
        )
      accounts[targetUid] =
        StoredAccountRecord(
          userId = targetUid,
          normalizedMobile = canonical,
          passwordHash = newPasswordHash,
          snapshot = nextSnapshot,
        )
      mobileToUserId[canonical] = targetUid
      true
    }

  override suspend fun upsertRecoveredAccount(snapshot: AccountSnapshot): Boolean =
    mutex.withLock {
      val cleanUid = snapshot.userId.trim()
      if (cleanUid.isEmpty()) return@withLock false
      val canonical =
        AuthCrypto.normalizeMobileNumber(snapshot.normalizedMobile) ?: snapshot.normalizedMobile.trim()
      val existingByUid = accounts[cleanUid]
      val existingUidByMobile = if (canonical.isNotEmpty()) resolveUidByMobileLocked(canonical) else null
      val existingByMobile = existingUidByMobile?.let { accounts[it] }

      if (existingByUid == null && existingByMobile != null) {
        val existingPnp = existingByMobile.snapshot.profile.userId.trim()
        val incomingPnp = snapshot.profile.userId.trim()
        if (
          existingPnp.startsWith("PNP", ignoreCase = true) &&
            incomingPnp.startsWith("PNP", ignoreCase = true) &&
            !existingPnp.equals(incomingPnp, ignoreCase = true)
        ) {
          return@withLock false
        }
      }

      val baseExisting = existingByUid ?: existingByMobile
      val merged = mergePreservedSnapshotFields(existing = baseExisting?.snapshot, incoming = snapshot, targetUid = cleanUid, canonicalMobile = canonical)
      if (existingByUid != null && hasMeaningfulAccountData(existingByUid.snapshot) && isEffectivelyEmptySnapshot(merged)) {
        return@withLock false
      }
      if (existingUidByMobile != null && existingUidByMobile != cleanUid && baseExisting === existingByMobile) {
        accounts.remove(existingUidByMobile)
      }
      accounts[cleanUid] =
        StoredAccountRecord(
          userId = cleanUid,
          normalizedMobile = canonical.ifBlank { baseExisting?.normalizedMobile.orEmpty() },
          passwordHash = baseExisting?.passwordHash.orEmpty(),
          snapshot = merged,
        )
      val indexMobile = canonical.ifBlank { baseExisting?.normalizedMobile.orEmpty() }
      if (indexMobile.isNotEmpty()) {
        mobileToUserId[indexMobile] = cleanUid
      }
      true
    }

  override suspend fun updateSnapshot(snapshot: AccountSnapshot): Boolean =
    mutex.withLock {
      val existing = accounts[snapshot.userId] ?: return@withLock false
      if (hasMeaningfulAccountData(existing.snapshot) && isEffectivelyEmptySnapshot(snapshot)) {
        return@withLock false
      }
      val existingCanon =
        AuthCrypto.normalizeMobileNumber(existing.normalizedMobile) ?: existing.normalizedMobile.trim()
      val incomingCanon =
        AuthCrypto.normalizeMobileNumber(snapshot.normalizedMobile) ?: snapshot.normalizedMobile.trim()
      if (existingCanon.isNotEmpty() && incomingCanon.isNotEmpty() && existingCanon != incomingCanon) {
        return@withLock false
      }
      val merged =
        mergePreservedSnapshotFields(
          existing = existing.snapshot,
          incoming = snapshot,
          targetUid = existing.userId,
          canonicalMobile = incomingCanon.ifBlank { existingCanon },
          preserveNonEmptyCollections = false,
        )
      accounts[snapshot.userId] =
        existing.copy(
          normalizedMobile = merged.normalizedMobile.ifBlank { existing.normalizedMobile },
          snapshot = merged,
        )
      if (merged.normalizedMobile.isNotBlank()) {
        mobileToUserId[merged.normalizedMobile] = existing.userId
      }
      true
    }

  override suspend fun updateUserAvatarAtomically(
    userId: String,
    avatarPath: String?,
    updatedAtEpochMs: Long,
  ): AccountSnapshot? =
    mutex.withLock {
      val existing = accounts[userId] ?: return@withLock null
      val updatedSnapshot =
        existing.snapshot.copy(
          profile = existing.snapshot.profile.copy(avatarPath = avatarPath),
          updatedAtEpochMs = updatedAtEpochMs,
        )
      accounts[userId] = existing.copy(snapshot = updatedSnapshot)
      updatedSnapshot
    }

  override suspend fun awardVerifiedDepositPointsAtomically(
    userId: String,
    depositTxId: String,
    verifiedAmountInr: Double,
    referenceCode: String,
    noteTitle: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): DepositPointsResult =
    mutex.withLock {
      val existing = accounts[userId]
        ?: return@withLock DepositPointsResult.Rejected("Account not found.")
      val migrated = migrateSnapshotStatsBaselineIfNeeded(existing.snapshot, nowEpochMs)
      val result =
        applyVerifiedDepositPointsToSnapshot(
          snapshot = migrated,
          depositTxId = depositTxId,
          verifiedAmountInr = verifiedAmountInr,
          referenceCode = referenceCode,
          noteTitle = noteTitle,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
          monthTag = monthTag,
        )
      if (result is DepositPointsResult.Awarded) {
        accounts[userId] = existing.copy(snapshot = result.snapshot)
      } else if (migrated !== existing.snapshot) {
        accounts[userId] = existing.copy(snapshot = migrated)
      }
      result
    }

  override suspend fun redeemPointsAtomically(
    userId: String,
    pointsToRedeem: Int,
    requestId: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): PointsRedeemResult =
    mutex.withLock {
      val existing = accounts[userId]
        ?: return@withLock PointsRedeemResult.Rejected("Account not found.")
      val migrated = migrateSnapshotStatsBaselineIfNeeded(existing.snapshot, nowEpochMs)
      val result =
        applyPointsRedemptionToSnapshot(
          snapshot = migrated,
          pointsToRedeem = pointsToRedeem,
          requestId = requestId,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
          monthTag = monthTag,
        )
      if (result is PointsRedeemResult.Success) {
        accounts[userId] = existing.copy(snapshot = result.snapshot)
      } else if (migrated !== existing.snapshot) {
        accounts[userId] = existing.copy(snapshot = migrated)
      }
      result
    }

  override suspend fun awardVerifiedPurchaseCoinsAtomically(
    userId: String,
    orderCode: String,
    verifiedPurchaseInr: Double,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): PurchaseCoinsResult =
    mutex.withLock {
      val existing = accounts[userId]
        ?: return@withLock PurchaseCoinsResult.Rejected("Account not found.")
      val migrated = migrateSnapshotStatsBaselineIfNeeded(existing.snapshot, nowEpochMs)
      val result =
        applyVerifiedPurchaseCoinsToSnapshot(
          snapshot = migrated,
          orderCode = orderCode,
          verifiedPurchaseInr = verifiedPurchaseInr,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
          monthTag = monthTag,
        )
      if (result is PurchaseCoinsResult.Awarded) {
        accounts[userId] = existing.copy(snapshot = result.snapshot)
      } else if (migrated !== existing.snapshot) {
        accounts[userId] = existing.copy(snapshot = migrated)
      }
      result
    }

  override suspend fun reversePurchaseCoinsAndRefundAtomically(
    userId: String,
    orderCode: String,
    refundInr: Double,
    reason: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): CoinReversalResult =
    mutex.withLock {
      val existing = accounts[userId]
        ?: return@withLock CoinReversalResult.Rejected("Account not found.")
      val migrated = migrateSnapshotStatsBaselineIfNeeded(existing.snapshot, nowEpochMs)
      val result =
        applyPurchaseRefundToSnapshot(
          snapshot = migrated,
          orderCode = orderCode,
          refundInr = refundInr,
          reason = reason,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
          monthTag = monthTag,
        )
      if (result is CoinReversalResult.Reversed) {
        accounts[userId] = existing.copy(snapshot = result.snapshot)
      }
      result
    }

  override suspend fun redeemCoinsAtomically(
    userId: String,
    coinsToRedeem: Int,
    requestId: String,
    nowEpochMs: Long,
    dateLabel: String,
    monthTag: String,
  ): CoinRedeemResult =
    mutex.withLock {
      val existing = accounts[userId]
        ?: return@withLock CoinRedeemResult.Rejected("Account not found.")
      val migrated = migrateSnapshotStatsBaselineIfNeeded(existing.snapshot, nowEpochMs)
      val result =
        applyCoinRedemptionToSnapshot(
          snapshot = migrated,
          coinsToRedeem = coinsToRedeem,
          requestId = requestId,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
          monthTag = monthTag,
        )
      if (result is CoinRedeemResult.Success) {
        accounts[userId] = existing.copy(snapshot = result.snapshot)
      } else if (migrated !== existing.snapshot) {
        accounts[userId] = existing.copy(snapshot = migrated)
      }
      result
    }

  override suspend fun resetTeamDataAtomically(
    userId: String,
    nowEpochMs: Long,
  ): TeamResetResult =
    mutex.withLock {
      val existing = accounts[userId]
        ?: return@withLock TeamResetResult.Rejected("Account not found.")
      val result = applyTeamResetToSnapshot(existing.snapshot, nowEpochMs)
      if (result is TeamResetResult.Success) {
        accounts[userId] = existing.copy(snapshot = result.snapshot)
      }
      result
    }

  override suspend fun reserveWithdrawalAtomically(
    userId: String,
    amountInr: Double,
    requestId: String,
    nowEpochMs: Long,
    allowInclusive500: Boolean,
  ): WithdrawalReserveResult =
    mutex.withLock {
      val existing = accounts[userId]
        ?: return@withLock WithdrawalReserveResult.Rejected("Account not found.")
      val result =
        applyWithdrawalReserveToSnapshot(
          snapshot = existing.snapshot,
          amountInr = amountInr,
          requestId = requestId,
          nowEpochMs = nowEpochMs,
          allowInclusive500 = allowInclusive500,
        )
      if (result is WithdrawalReserveResult.Reserved) {
        accounts[userId] = existing.copy(snapshot = result.snapshot)
      }
      result
    }

  override suspend fun refundFailedWithdrawalAtomically(
    userId: String,
    amountInr: Double,
    requestId: String,
    reason: String,
    nowEpochMs: Long,
    dateLabel: String,
  ): WithdrawalRefundResult =
    mutex.withLock {
      val existing = accounts[userId]
        ?: return@withLock WithdrawalRefundResult.Rejected("Account not found.")
      val result =
        applyWithdrawalRefundToSnapshot(
          snapshot = existing.snapshot,
          amountInr = amountInr,
          requestId = requestId,
          reason = reason,
          nowEpochMs = nowEpochMs,
          dateLabel = dateLabel,
        )
      if (result is WithdrawalRefundResult.Refunded) {
        accounts[userId] = existing.copy(snapshot = result.snapshot)
      }
      result
    }

  suspend fun assignRoleForAdminBootstrap(userId: String, role: AccountRole): Boolean =
    mutex.withLock {
      val existing = accounts[userId] ?: return@withLock false
      accounts[userId] = existing.copy(snapshot = existing.snapshot.copy(role = role))
      true
    }

  suspend fun seedLegacySnapshotForTest(
    normalizedMobile: String,
    passwordHash: String,
    snapshot: AccountSnapshot,
  ) {
    mutex.withLock {
      mobileToUserId[normalizedMobile] = snapshot.userId
      accounts[snapshot.userId] =
        StoredAccountRecord(
          userId = snapshot.userId,
          normalizedMobile = normalizedMobile,
          passwordHash = passwordHash,
          snapshot = snapshot,
        )
    }
  }

  suspend fun accountCountForMobile(normalizedMobile: String): Int =
    mutex.withLock {
      accounts.values.count { it.normalizedMobile == normalizedMobile }
    }

  override suspend fun createAccountWithReferralAtomically(
    normalizedMobile: String,
    passwordHash: String,
    rawReferralCode: String,
    attributionSource: ReferralAttributionSource,
    apkDownloaded: Boolean,
    nowEpochMs: Long,
    dateLabel: String,
    initialSnapshotFactory: (userId: String) -> AccountSnapshot,
  ): RegisterResult =
    mutex.withLock {
      val canonical = AuthCrypto.normalizeMobileNumber(normalizedMobile) ?: normalizedMobile.trim()
      if (resolveUidByMobileLocked(canonical) != null) {
        return@withLock RegisterResult.AlreadyRegistered(
          existingMobile = canonical,
          message = "This mobile number is already registered. Please log in to your existing account.",
        )
      }
      var newUserId = AuthCrypto.generatePermanentUserId()
      while (newUserId in accounts) {
        newUserId = AuthCrypto.generatePermanentUserId()
      }
      val existingInviteCodes =
        accounts.values.mapTo(HashSet()) { normalizeReferralCode(it.snapshot.profile.invitationCode) }
      val rawBaseSnapshot = initialSnapshotFactory(newUserId)
      val rawInvNorm = normalizeReferralCode(rawBaseSnapshot.profile.invitationCode)
      val guaranteedInviteCode =
        if (rawInvNorm.isEmpty() || rawInvNorm == "PNP-8492-INV" || rawInvNorm in existingInviteCodes) {
          InviteCodeGenerator.generateUniqueInviteCode(existingInviteCodes)
        } else {
          rawBaseSnapshot.profile.invitationCode.trim()
        }
      val baseSnapshot =
        rawBaseSnapshot.copy(
          profile =
            rawBaseSnapshot.profile.copy(
              invitationCode = guaranteedInviteCode,
              invitationLink = normalizeInvitationLink(rawBaseSnapshot.profile.invitationLink),
            )
        )
      val cleanCode = normalizeReferralCode(rawReferralCode)
      if (cleanCode.isNotEmpty()) {
        if (cleanCode == normalizeReferralCode(baseSnapshot.profile.invitationCode)) {
          return@withLock RegisterResult.Error("Self-referral is not permitted.")
        }
        val referrer =
          resolveReferrerRecordInMap(accounts, cleanCode)
            ?: return@withLock RegisterResult.Error("Invalid referral code. Please check and try again.")
        if (referrer.userId == newUserId ||
          (referrer.normalizedMobile.isNotBlank() && referrer.normalizedMobile == normalizedMobile)
        ) {
          return@withLock RegisterResult.Error("Self-referral is not permitted.")
        }
        if (normalizedMobile.isNotBlank() &&
          referralRecords.values.any {
            it.referredNormalizedMobile.isNotBlank() &&
              it.referredNormalizedMobile == normalizedMobile &&
              it.status != ReferralStatus.REJECTED
          }
        ) {
          return@withLock RegisterResult.Error("This mobile number already has a linked referral record.")
        }
      }
      val record =
        StoredAccountRecord(
          userId = newUserId,
          normalizedMobile = normalizedMobile,
          passwordHash = passwordHash,
          snapshot = baseSnapshot,
        )
      mobileToUserId[normalizedMobile] = newUserId
      accounts[newUserId] = record

      var finalSnapshot = baseSnapshot
      if (cleanCode.isNotEmpty()) {
        val linkRes =
          linkReferralRelationInMap(
            accounts = accounts,
            referrals = referralRecords,
            referredUserId = newUserId,
            rawReferralCode = cleanCode,
            attributionSource = attributionSource,
            apkDownloaded = apkDownloaded,
            nowEpochMs = nowEpochMs,
            dateLabel = dateLabel,
          )
        if (linkRes is ReferralLinkResult.Linked) {
          finalSnapshot = linkRes.updatedReferredSnapshot
        } else if (linkRes is ReferralLinkResult.Rejected) {
          accounts.remove(newUserId)
          mobileToUserId.remove(normalizedMobile)
          return@withLock RegisterResult.Error(linkRes.reason)
        }
      }
      RegisterResult.Success(
        account = finalSnapshot,
        message = "Account created with permanent ID $newUserId.",
      )
    }

  override suspend fun linkReferralOnExistingAccountAtomically(
    referredUserId: String,
    rawReferralCode: String,
    attributionSource: ReferralAttributionSource,
    apkDownloaded: Boolean,
    nowEpochMs: Long,
    dateLabel: String,
  ): ReferralLinkResult =
    mutex.withLock {
      linkReferralRelationInMap(
        accounts = accounts,
        referrals = referralRecords,
        referredUserId = referredUserId,
        rawReferralCode = rawReferralCode,
        attributionSource = attributionSource,
        apkDownloaded = apkDownloaded,
        nowEpochMs = nowEpochMs,
        dateLabel = dateLabel,
      )
    }

  override suspend fun processVerifiedDepositForReferralAtomically(
    referredUserId: String,
    depositTxId: String,
    verifiedAmountInr: Double,
    nowEpochMs: Long,
    dateLabel: String,
  ): ReferralDepositProgressResult =
    mutex.withLock {
      processVerifiedDepositForReferralInMap(
        accounts = accounts,
        referrals = referralRecords,
        bonusLedger = referralBonusLedger,
        referredUserId = referredUserId,
        depositTxId = depositTxId,
        verifiedAmountInr = verifiedAmountInr,
        nowEpochMs = nowEpochMs,
        dateLabel = dateLabel,
      )
    }

  override suspend fun getReferralsForReferrer(referrerUserId: String): List<ReferralRecord> =
    mutex.withLock {
      referralRecords.values
        .filter { it.referrerUserId == referrerUserId }
        .sortedByDescending { it.updatedAtEpochMs }
    }

  override suspend fun getAllReferralsForAdmin(
    requesterUserId: String,
    requesterEmail: String?,
    filter: AdminReferralFilter,
    searchQuery: String,
  ): List<ReferralRecord> =
    mutex.withLock {
      if (!isRequesterAdminInMap(accounts, requesterUserId, requesterEmail)) {
        return@withLock emptyList()
      }
      filterReferralsForAdmin(referralRecords.values, filter, searchQuery)
    }

  override suspend fun getAllReferralBonusTransactions(
    requesterUserId: String,
    requesterEmail: String?,
  ): List<ReferralBonusTransaction> =
    mutex.withLock {
      if (!isRequesterAdminInMap(accounts, requesterUserId, requesterEmail)) {
        return@withLock emptyList()
      }
      referralBonusLedger.sortedByDescending { it.createdAtEpochMs }
    }

  override suspend fun reviewReferralByAdminAtomically(
    requesterUserId: String,
    requesterEmail: String?,
    referralId: String,
    approve: Boolean,
    reason: String,
    nowEpochMs: Long,
    dateLabel: String,
  ): AdminReferralReviewResult =
    mutex.withLock {
      reviewReferralByAdminInMap(
        accounts = accounts,
        referrals = referralRecords,
        bonusLedger = referralBonusLedger,
        requesterUserId = requesterUserId,
        requesterEmail = requesterEmail,
        referralId = referralId,
        approve = approve,
        reason = reason,
        nowEpochMs = nowEpochMs,
        dateLabel = dateLabel,
      )
    }

  override suspend fun flagReferralSuspiciousAtomically(
    requesterUserId: String,
    requesterEmail: String?,
    referralId: String,
    reason: String,
    nowEpochMs: Long,
  ): AdminReferralReviewResult =
    mutex.withLock {
      if (!isRequesterAdminInMap(accounts, requesterUserId, requesterEmail)) {
        return@withLock AdminReferralReviewResult.Unauthorized("Admin authorization required.")
      }
      val existing =
        referralRecords[referralId]
          ?: return@withLock AdminReferralReviewResult.Rejected("Referral record not found.")
      val cleanReason = reason.trim().ifBlank { "Flagged for compliance review" }
      val actor = requesterEmail?.takeIf { it.isNotBlank() } ?: requesterUserId
      val flagEntry =
        ReferralReviewHistoryEntry(
          action = "Flagged Suspicious",
          actorEmail = actor,
          note = cleanReason,
          timestampLabel = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(java.util.Date(nowEpochMs)),
          timestampEpochMs = nowEpochMs,
        )
      val flagged =
        existing.copy(
          suspiciousFlag = true,
          suspiciousReason = cleanReason,
          complianceVerified = false,
          reviewedByAdminId = actor,
          updatedAtEpochMs = nowEpochMs,
          reviewHistory = existing.reviewHistory + flagEntry,
        )
      referralRecords[referralId] = flagged
      AdminReferralReviewResult.Updated(
        referral = flagged,
        bonusCreditedNow = false,
        bonusTransaction = null,
        updatedReferrerSnapshot = accounts[existing.referrerUserId]?.snapshot,
        message = "Referral $referralId flagged as suspicious.",
      )
    }

  override suspend fun getMarketplaceState(): SharedMarketplaceState =
    mutex.withLock { marketplaceState }

  override suspend fun saveMarketplaceState(state: SharedMarketplaceState) {
    mutex.withLock { marketplaceState = state }
  }

  override suspend fun listAccountSnapshots(): List<AccountSnapshot> =
    mutex.withLock { accounts.values.map { it.snapshot } }
}

class OtpChallengeManager(
  private val smsGateway: SmsOtpGateway,
  private val nowMillis: () -> Long = { System.currentTimeMillis() },
  private val otpTtlMs: Long = DEFAULT_OTP_TTL_MS,
  private val resendCooldownMs: Long = DEFAULT_RESEND_COOLDOWN_MS,
  private val resendWindowMs: Long = DEFAULT_RESEND_WINDOW_MS,
  private val maxResendsPerWindow: Int = DEFAULT_MAX_RESENDS_PER_WINDOW,
  private val maxVerifyAttempts: Int = DEFAULT_MAX_VERIFY_ATTEMPTS,
  private val resetTokenTtlMs: Long = DEFAULT_RESET_TOKEN_TTL_MS,
) {
  private data class ChallengeKey(val mobile: String, val purpose: OtpPurpose)

  private data class ActiveChallenge(
    val otpHash: String,
    val expiresAtMs: Long,
    val createdAtMs: Long,
    var attempts: Int = 0,
    var consumed: Boolean = false,
  )

  private data class VerifiedTokenRecord(
    val tokenHash: String,
    val expiresAtMs: Long,
    var used: Boolean = false,
  )

  private val mutex = Mutex()
  private val challenges = mutableMapOf<ChallengeKey, ActiveChallenge>()
  private val sendTimestamps = mutableMapOf<ChallengeKey, MutableList<Long>>()
  private val verifiedTokens = mutableMapOf<ChallengeKey, VerifiedTokenRecord>()

  val isConfigured: Boolean
    get() = smsGateway.isConfigured

  suspend fun requestOtp(mobile: String, purpose: OtpPurpose): OtpSendResult {
    if (!smsGateway.isConfigured) {
      return OtpSendResult.NotConfigured(smsGateway.providerRequirementMessage)
    }

    val now = nowMillis()
    val key = ChallengeKey(mobile, purpose)
    val generatedOtp =
      mutex.withLock {
        val history = sendTimestamps.getOrPut(key) { mutableListOf() }
        history.removeAll { now - it >= resendWindowMs }
        val lastSend = history.lastOrNull()
        if (lastSend != null && now - lastSend < resendCooldownMs) {
          val waitSec = ((resendCooldownMs - (now - lastSend) + 999L) / 1000L).coerceAtLeast(1L)
          return OtpSendResult.RateLimited(
            retryAfterSeconds = waitSec,
            message = "Please wait ${waitSec}s before requesting another OTP.",
          )
        }
        if (history.size >= maxResendsPerWindow) {
          val oldest = history.first()
          val waitSec = ((resendWindowMs - (now - oldest) + 999L) / 1000L).coerceAtLeast(1L)
          return OtpSendResult.RateLimited(
            retryAfterSeconds = waitSec,
            message = "OTP resend limit reached. Try again in ${waitSec}s.",
          )
        }
        AuthCrypto.generateOtpCode()
      }

    val delivery = smsGateway.deliverOtp(mobile, generatedOtp, purpose)
    if (delivery.isFailure) {
      val errMsg = delivery.exceptionOrNull()?.message ?: "Unable to deliver SMS OTP."
      return OtpSendResult.Error(errMsg)
    }

    return mutex.withLock {
      val history = sendTimestamps.getOrPut(key) { mutableListOf() }
      history.removeAll { now - it >= resendWindowMs }
      history.add(now)
      challenges[key] =
        ActiveChallenge(
          otpHash = AuthCrypto.hashSecret(generatedOtp),
          expiresAtMs = now + otpTtlMs,
          createdAtMs = now,
        )
      verifiedTokens.remove(key)
      val remaining = (maxResendsPerWindow - history.size).coerceAtLeast(0)
      OtpSendResult.Sent(
        mobile = mobile,
        purpose = purpose,
        expiresInSeconds = otpTtlMs / 1000L,
        resendCooldownSeconds = resendCooldownMs / 1000L,
        remainingResends = remaining,
        message = "Verification OTP sent to $mobile.",
      )
    }
  }

  suspend fun verifyOtp(mobile: String, purpose: OtpPurpose, otpCode: String): OtpVerifyResult {
    if (!smsGateway.isConfigured) {
      return OtpVerifyResult.NotConfigured(smsGateway.providerRequirementMessage)
    }
    val cleanCode = otpCode.trim()
    if (cleanCode.length != 6 || !cleanCode.all { it.isDigit() }) {
      return OtpVerifyResult.Error("Enter the 6-digit OTP code.")
    }

    val now = nowMillis()
    val key = ChallengeKey(mobile, purpose)
    return mutex.withLock {
      val challenge = challenges[key]
        ?: return@withLock OtpVerifyResult.Expired("No active OTP found. Request a new OTP.")
      if (challenge.consumed) {
        return@withLock OtpVerifyResult.Expired("This OTP has already been used. Request a new OTP.")
      }
      if (now > challenge.expiresAtMs) {
        challenges.remove(key)
        return@withLock OtpVerifyResult.Expired("OTP has expired. Request a new OTP.")
      }
      if (challenge.attempts >= maxVerifyAttempts) {
        challenges.remove(key)
        return@withLock OtpVerifyResult.TooManyAttempts(
          "Too many incorrect OTP attempts. Request a new OTP."
        )
      }

      if (!AuthCrypto.verifySecret(cleanCode, challenge.otpHash)) {
        challenge.attempts += 1
        val remaining = (maxVerifyAttempts - challenge.attempts).coerceAtLeast(0)
        if (remaining == 0) {
          challenges.remove(key)
          return@withLock OtpVerifyResult.TooManyAttempts(
            "Maximum verification attempts exceeded. Please request a new OTP."
          )
        }
        return@withLock OtpVerifyResult.InvalidCode(
          remainingAttempts = remaining,
          message = "Invalid OTP code. $remaining attempt(s) remaining.",
        )
      }

      challenge.consumed = true
      challenges.remove(key)
      val token = AuthCrypto.generateOpaqueToken()
      verifiedTokens[key] =
        VerifiedTokenRecord(
          tokenHash = AuthCrypto.hashSecret(token),
          expiresAtMs = now + resetTokenTtlMs,
          used = false,
        )
      OtpVerifyResult.Verified(
        verificationToken = token,
        message = "OTP verified successfully.",
      )
    }
  }

  suspend fun consumeVerificationToken(
    mobile: String,
    purpose: OtpPurpose,
    verificationToken: String,
  ): Boolean {
    if (verificationToken.isBlank()) return false
    val now = nowMillis()
    val key = ChallengeKey(mobile, purpose)
    return mutex.withLock {
      val record = verifiedTokens[key] ?: return@withLock false
      if (record.used || now > record.expiresAtMs) {
        verifiedTokens.remove(key)
        return@withLock false
      }
      if (!AuthCrypto.verifySecret(verificationToken, record.tokenHash)) {
        return@withLock false
      }
      record.used = true
      verifiedTokens.remove(key)
      true
    }
  }

  companion object {
    const val DEFAULT_OTP_TTL_MS = 5 * 60_000L
    const val DEFAULT_RESEND_COOLDOWN_MS = 60_000L
    const val DEFAULT_RESEND_WINDOW_MS = 15 * 60_000L
    const val DEFAULT_MAX_RESENDS_PER_WINDOW = 3
    const val DEFAULT_MAX_VERIFY_ATTEMPTS = 5
    const val DEFAULT_RESET_TOKEN_TTL_MS = 10 * 60_000L
  }
}

interface AuthAccountService {
  val isSmsOtpConfigured: Boolean
  val isRemoteBackendConfigured: Boolean
  val smsConfigurationGuidance: String

  suspend fun isMobileRegistered(rawMobile: String): Boolean
  suspend fun restoreAccountByUserId(userId: String): AccountSnapshot?
  suspend fun requestOtp(rawMobile: String, purpose: OtpPurpose): OtpSendResult
  suspend fun verifyOtp(rawMobile: String, purpose: OtpPurpose, otpCode: String): OtpVerifyResult

  suspend fun registerAccount(
    fullName: String,
    rawMobile: String,
    password: String,
    confirmPassword: String,
    otpCode: String?,
    referralCode: String,
  ): RegisterResult

  suspend fun loginWithPassword(rawMobile: String, password: String): LoginResult
  suspend fun loginWithOtp(rawMobile: String, otpCode: String): LoginResult

  suspend fun resetPasswordWithToken(
    rawMobile: String,
    verificationToken: String,
    newPassword: String,
    confirmPassword: String,
  ): ResetPasswordResult

  suspend fun getAccountSnapshotByMobile(rawMobile: String): AccountSnapshot? = null

  suspend fun registerAccountAfterExternalOtpVerification(
    fullName: String,
    rawMobile: String,
    password: String,
    confirmPassword: String,
    referralCode: String,
    attributionSource: ReferralAttributionSource = ReferralAttributionSource.MANUAL_CODE,
    apkDownloaded: Boolean = false,
  ): RegisterResult =
    registerAccountWithAttribution(
      fullName = fullName,
      rawMobile = rawMobile,
      password = password,
      confirmPassword = confirmPassword,
      otpCode = null,
      referralCode = referralCode,
      attributionSource = attributionSource,
      apkDownloaded = apkDownloaded,
    )

  suspend fun resetPasswordAfterExternalOtpVerification(
    rawMobile: String,
    newPassword: String,
    confirmPassword: String,
    recoveredCloudSnapshot: AccountSnapshot? = null,
  ): ResetPasswordResult =
    ResetPasswordResult.Error("Password reset after external OTP is not supported.")

  suspend fun upsertRecoveredAccount(snapshot: AccountSnapshot): Boolean = false

  suspend fun saveAccountSnapshot(snapshot: AccountSnapshot)

  suspend fun updateUserAvatar(userId: String, avatarPath: String?): AccountSnapshot?

  suspend fun awardVerifiedDepositPoints(
    userId: String,
    depositTxId: String,
    verifiedAmountInr: Double,
    referenceCode: String,
    noteTitle: String,
  ): DepositPointsResult

  suspend fun redeemPoints(
    userId: String,
    pointsToRedeem: Int,
    requestId: String,
  ): PointsRedeemResult

  suspend fun awardVerifiedPurchaseCoins(
    userId: String,
    orderCode: String,
    verifiedPurchaseInr: Double,
  ): PurchaseCoinsResult

  suspend fun reversePurchaseCoinsAndRefund(
    userId: String,
    orderCode: String,
    refundInr: Double,
    reason: String,
  ): CoinReversalResult

  suspend fun redeemCoins(
    userId: String,
    coinsToRedeem: Int,
    requestId: String,
  ): CoinRedeemResult

  suspend fun resetTeamData(userId: String): TeamResetResult

  suspend fun reserveWithdrawal(
    userId: String,
    amountInr: Double,
    requestId: String,
    allowInclusive500: Boolean = false,
  ): WithdrawalReserveResult

  suspend fun refundFailedWithdrawal(
    userId: String,
    amountInr: Double,
    requestId: String,
    reason: String,
  ): WithdrawalRefundResult

  suspend fun registerAccountWithAttribution(
    fullName: String,
    rawMobile: String,
    password: String,
    confirmPassword: String,
    otpCode: String?,
    referralCode: String,
    attributionSource: ReferralAttributionSource = ReferralAttributionSource.MANUAL_CODE,
    apkDownloaded: Boolean = false,
    requireOtp: Boolean = REGISTRATION_OTP_REQUIRED,
  ): RegisterResult =
    registerAccount(
      fullName = fullName,
      rawMobile = rawMobile,
      password = password,
      confirmPassword = confirmPassword,
      otpCode = otpCode,
      referralCode = referralCode,
    )

  suspend fun linkReferralOnSignedInAccount(
    referredUserId: String,
    referralCode: String,
    attributionSource: ReferralAttributionSource = ReferralAttributionSource.MANUAL_CODE,
    apkDownloaded: Boolean = false,
  ): ReferralLinkResult = ReferralLinkResult.Rejected("Not supported.")

  suspend fun processVerifiedDepositForReferral(
    referredUserId: String,
    depositTxId: String,
    verifiedAmountInr: Double,
  ): ReferralDepositProgressResult = ReferralDepositProgressResult.NoReferral("Not supported.")

  suspend fun getReferralsForReferrer(referrerUserId: String): List<ReferralRecord> = emptyList()

  suspend fun getAllReferralsForAdmin(
    requesterUserId: String,
    requesterEmail: String?,
    filter: AdminReferralFilter,
    searchQuery: String,
  ): List<ReferralRecord> = emptyList()

  suspend fun getAllReferralBonusTransactions(
    requesterUserId: String,
    requesterEmail: String?,
  ): List<ReferralBonusTransaction> = emptyList()

  suspend fun reviewReferralByAdmin(
    requesterUserId: String,
    requesterEmail: String?,
    referralId: String,
    approve: Boolean,
    reason: String,
  ): AdminReferralReviewResult = AdminReferralReviewResult.Rejected("Not supported.")

  suspend fun flagReferralSuspicious(
    requesterUserId: String,
    requesterEmail: String?,
    referralId: String,
    reason: String,
  ): AdminReferralReviewResult = AdminReferralReviewResult.Rejected("Not supported.")

  suspend fun getMarketplaceState(): SharedMarketplaceState = SharedMarketplaceState()

  suspend fun saveMarketplaceState(state: SharedMarketplaceState) {}

  suspend fun listAccountSnapshots(): List<AccountSnapshot> = emptyList()
}

fun applyOneTimeRegistrationCashbackToSnapshot(
  snapshot: AccountSnapshot,
  nowEpochMs: Long = System.currentTimeMillis(),
  dateLabel: String =
    java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
      .format(java.util.Date(nowEpochMs)),
): AccountSnapshot {
  if (snapshot.userId.isBlank() || snapshot.registrationBonusAwarded) {
    return snapshot
  }
  val txId = registrationCashbackTxId(snapshot.userId)
  val wtxId = registrationCashbackWalletTxId(snapshot.userId)
  val orderCode = registrationCashbackOrderCode(snapshot.userId)
  val alreadyCredited =
    snapshot.transactions.any { it.id == txId || it.orderCode == orderCode } ||
      snapshot.walletTransactions.any { it.id == wtxId }
  if (alreadyCredited) {
    return snapshot.copy(registrationBonusAwarded = true)
  }

  val creditInr = NEW_USER_REGISTRATION_CASHBACK_INR
  val creditUsdt = convertInrToUsdt(creditInr)
  val newInr = kotlin.math.round((snapshot.previewBalanceInr + creditInr) * 100.0) / 100.0
  val newUsdt = kotlin.math.round((snapshot.previewBalanceUsdt + creditUsdt) * 100.0) / 100.0

  val ledgerTx =
    DemoTransaction(
      id = txId,
      orderCode = orderCode,
      title = REGISTRATION_CASHBACK_TITLE,
      tab = TransactionTab.RECEIVE,
      currency = CurrencyType.INR,
      amount = creditInr,
      rewardAmount = 0.0,
      date = dateLabel,
      status = TxStatus.SUCCESS,
      createdAtEpochMs = nowEpochMs,
      isCashbackOrder = false,
    )
  val walletTx =
    WalletTransactionRecord(
      id = wtxId,
      type = WalletTxType.DEPOSIT,
      amount = creditInr,
      status = TxStatus.SUCCESS,
      createdAt = dateLabel,
      note = "$REGISTRATION_CASHBACK_TITLE (₹200)",
      createdAtEpochMs = nowEpochMs,
    )
  return snapshot.copy(
    previewBalanceInr = newInr,
    previewBalanceUsdt = newUsdt,
    registrationBonusAwarded = true,
    transactions = listOf(ledgerTx) + snapshot.transactions,
    walletTransactions = listOf(walletTx) + snapshot.walletTransactions,
    updatedAtEpochMs = nowEpochMs,
  )
}

object DefaultAccountProvisioner {
  fun createNewAccountSnapshot(
    userId: String,
    displayName: String,
    normalizedMobile: String,
    referralCode: String,
    nowEpochMs: Long,
    grantRegistrationCashback: Boolean = true,
    existingInviteCodes: Set<String> = emptySet(),
  ): AccountSnapshot {
    val invitationCode = InviteCodeGenerator.generateUniqueInviteCode(existingInviteCodes)
    val profile =
      UserProfile(
        userId = userId,
        displayName = displayName,
        tierLabel = "Standard Member",
        invitationCode = invitationCode,
        invitationLink = PUBLIC_INVITATION_LINK,
        payoutWallet = "",
        payoutAccount = "",
        payoutUpi = "",
      )

    val orders = emptyList<DemoOrder>()
    val transactions = emptyList<DemoTransaction>()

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

    val dateFmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
    val monthFmt = java.text.SimpleDateFormat("MMM yyyy", java.util.Locale.US)
    val nowDate = java.util.Date(nowEpochMs)
    val formattedDate = dateFmt.format(nowDate)
    val scoreHistory =
      listOf(
        ScoreRecord(
          id = "sc-reg-$nowEpochMs",
          title = "New User Registration Bonus",
          date = formattedDate,
          monthTag = monthFmt.format(nowDate),
          reference = userId,
          pointsDelta = NEW_USER_REGISTRATION_POINTS,
          isRollOut = false,
          createdAtEpochMs = nowEpochMs,
        )
      )

    val welcomePreview =
      if (grantRegistrationCashback) {
        "₹200.00 registration cashback credited to your wallet."
      } else {
        "Your wallet balance is ₹0.00. Submit a deposit to begin."
      }
    val messages =
      listOf(
        DemoMessage(
          id = "msg-1",
          title = "Welcome to PNP Pay",
          preview = welcomePreview,
          body =
            "PNP Pay account verified ($USDT_CONFIGURED_RATE_LABEL). Link your bank account, submit a deposit with UTR & screenshot for Admin verification, or claim approved Public Orders once available. Account ID: $userId.",
          timestamp = formattedDate,
          category = "System",
          isUnread = true,
        ),
        DemoMessage(
          id = "msg-2",
          title = "Team Commission Summary",
          preview = "Level B (${TEAM_B_COMMISSION_RATE_PERCENT.toInt()}%) & C commission metrics ready.",
          body =
            "Review your Level B (${TEAM_B_COMMISSION_RATE_PERCENT.toInt()}% rate) and Level C (1.5% rate) commission breakdown in the Team screen. Payouts require verified backend settlement.",
          timestamp = formattedDate,
          category = "Team",
          isUnread = false,
        ),
      )

    val baseSnapshot =
      AccountSnapshot(
        userId = userId,
        normalizedMobile = normalizedMobile,
        role = AccountRole.USER,
        accountFrozen = false,
        referralCode = referralCode,
        createdAtEpochMs = nowEpochMs,
        updatedAtEpochMs = nowEpochMs,
        statsBaselineVersion = CURRENT_STATS_BASELINE_VERSION,
        statsBaselineEpochMs = nowEpochMs,
        profile = profile,
        previewBalanceInr = 0.00,
        previewBalanceUsdt = 0.00,
        previewRewardInr = 0.00,
        actualPayableRewardInr = 0.00,
        previewPendingInr = 0.00,
        currentScore = NEW_USER_REGISTRATION_POINTS,
        redeemedPoints = 0.00,
        coins = 0.00,
        redeemedCoins = 0.00,
        totalDepositsInr = 0.00,
        totalRedemptionsInr = 0.00,
        totalPurchasesInr = 0.00,
        registrationBonusAwarded = false,
        scoreTier = "Tier A (1 pt = ₹1.00)",
        scoreConversionRate = 1.0,
        preferredCurrency = CurrencyType.INR,
        selectedUsdtNetwork = UsdtNetwork.BSC_BEP20,
        creditedTxHashes = emptySet(),
        awardedDepositTxIds = emptySet(),
        processedRedemptionIds = emptySet(),
        lifetimeAddingInr = 0.0,
        dailyAddingInr = 0.0,
        claimedLifetimeRewards = emptySet(),
        claimedDailyReward = false,
        teamStats = TeamStats(),
        teamMembers = emptyList(),
        transactions = transactions,
        orders = orders,
        usdtDeposits = emptyList(),
        scoreHistory = scoreHistory,
        messages = messages,
        cashbackOffers = cashbackOffers,
      )
    return if (grantRegistrationCashback) {
      applyOneTimeRegistrationCashbackToSnapshot(
        snapshot = baseSnapshot,
        nowEpochMs = nowEpochMs,
        dateLabel = formattedDate,
      )
    } else {
      baseSnapshot
    }
  }
}

class DefaultAuthAccountService(
  private val database: AuthDatabaseBackend = InMemoryAuthDatabaseBackend(),
  private val smsGateway: SmsOtpGateway = UnconfiguredSmsOtpGateway(),
  private val backendBaseUrl: String = "",
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
  private val nowMillis: () -> Long = { System.currentTimeMillis() },
  otpTtlMs: Long = OtpChallengeManager.DEFAULT_OTP_TTL_MS,
  resendCooldownMs: Long = OtpChallengeManager.DEFAULT_RESEND_COOLDOWN_MS,
  maxResendsPerWindow: Int = OtpChallengeManager.DEFAULT_MAX_RESENDS_PER_WINDOW,
  maxVerifyAttempts: Int = OtpChallengeManager.DEFAULT_MAX_VERIFY_ATTEMPTS,
  private val idTokenProvider: (suspend () -> String?)? = null,
) : AuthAccountService {

  private val otpManager =
    OtpChallengeManager(
      smsGateway = smsGateway,
      nowMillis = nowMillis,
      otpTtlMs = otpTtlMs,
      resendCooldownMs = resendCooldownMs,
      maxResendsPerWindow = maxResendsPerWindow,
      maxVerifyAttempts = maxVerifyAttempts,
    )

  override val isRemoteBackendConfigured: Boolean
    get() = backendBaseUrl.trim().isNotEmpty()

  override val isSmsOtpConfigured: Boolean
    get() = isRemoteBackendConfigured || otpManager.isConfigured

  override val smsConfigurationGuidance: String
    get() =
      if (isSmsOtpConfigured) {
        "SMS OTP service active."
      } else {
        smsGateway.providerRequirementMessage
      }

  override suspend fun isMobileRegistered(rawMobile: String): Boolean {
    val mobile = AuthCrypto.normalizeMobileNumber(rawMobile) ?: return false
    if (isRemoteBackendConfigured) {
      val remoteCheck = remoteCheckMobileExists(mobile)
      if (remoteCheck != null) return remoteCheck
    }
    return database.isMobileRegistered(mobile)
  }

  override suspend fun restoreAccountByUserId(userId: String): AccountSnapshot? {
    val cleanId = userId.trim()
    if (cleanId.isEmpty()) return null
    if (isRemoteBackendConfigured) {
      val remoteSnapshot = remoteFetchAccount(cleanId)
      if (remoteSnapshot != null) return migrateSnapshotStatsBaselineIfNeeded(remoteSnapshot, nowMillis())
    }
    val snap = database.getAccountByUserId(cleanId)?.snapshot ?: return null
    return migrateSnapshotStatsBaselineIfNeeded(snap, nowMillis())
  }

  override suspend fun getAccountSnapshotByMobile(rawMobile: String): AccountSnapshot? {
    val mobile = AuthCrypto.normalizeMobileNumber(rawMobile) ?: return null
    val snap = database.getAccountByMobile(mobile)?.snapshot ?: return null
    return migrateSnapshotStatsBaselineIfNeeded(snap, nowMillis())
  }

  override suspend fun requestOtp(rawMobile: String, purpose: OtpPurpose): OtpSendResult {
    val mobile =
      AuthCrypto.normalizeMobileNumber(rawMobile)
        ?: return OtpSendResult.Error("Enter a valid mobile number with country code.")

    if (isRemoteBackendConfigured) {
      return remoteSendOtp(mobile, purpose)
    }

    if (!otpManager.isConfigured) {
      return OtpSendResult.NotConfigured(smsGateway.providerRequirementMessage)
    }

    when (purpose) {
      OtpPurpose.REGISTRATION -> {
        if (database.isMobileRegistered(mobile)) {
          return OtpSendResult.AlreadyRegistered(
            "This mobile number is already registered. Please log in to your existing account."
          )
        }
      }
      OtpPurpose.LOGIN,
      OtpPurpose.PASSWORD_RESET -> {
        if (!database.isMobileRegistered(mobile)) {
          return OtpSendResult.AccountNotFound(
            "No account found for $mobile. Please check the number or create a new account."
          )
        }
      }
    }

    return otpManager.requestOtp(mobile, purpose)
  }

  override suspend fun verifyOtp(
    rawMobile: String,
    purpose: OtpPurpose,
    otpCode: String,
  ): OtpVerifyResult {
    val mobile =
      AuthCrypto.normalizeMobileNumber(rawMobile)
        ?: return OtpVerifyResult.Error("Enter a valid mobile number.")

    if (isRemoteBackendConfigured) {
      return remoteVerifyOtp(mobile, purpose, otpCode)
    }

    if (!otpManager.isConfigured) {
      return OtpVerifyResult.NotConfigured(smsGateway.providerRequirementMessage)
    }

    return otpManager.verifyOtp(mobile, purpose, otpCode)
  }

  override suspend fun registerAccount(
    fullName: String,
    rawMobile: String,
    password: String,
    confirmPassword: String,
    otpCode: String?,
    referralCode: String,
  ): RegisterResult =
    registerAccountWithAttribution(
      fullName = fullName,
      rawMobile = rawMobile,
      password = password,
      confirmPassword = confirmPassword,
      otpCode = otpCode,
      referralCode = referralCode,
      attributionSource = ReferralAttributionSource.MANUAL_CODE,
      apkDownloaded = false,
    )

  override suspend fun registerAccountWithAttribution(
    fullName: String,
    rawMobile: String,
    password: String,
    confirmPassword: String,
    otpCode: String?,
    referralCode: String,
    attributionSource: ReferralAttributionSource,
    apkDownloaded: Boolean,
    requireOtp: Boolean,
  ): RegisterResult {
    val cleanName = fullName.trim()
    if (cleanName.length < 2) {
      return RegisterResult.Error("Enter your full name.")
    }
    val mobile =
      AuthCrypto.normalizeMobileNumber(rawMobile)
        ?: return RegisterResult.Error("Enter a valid mobile number with country code.")
    val strengthError = AuthCrypto.validatePasswordStrength(password)
    if (strengthError != null) {
      return RegisterResult.Error(strengthError)
    }
    if (password != confirmPassword) {
      return RegisterResult.Error("Passwords do not match.")
    }

    if (isRemoteBackendConfigured) {
      return remoteRegister(cleanName, mobile, password, otpCode.orEmpty(), referralCode.trim())
    }

    if (database.isMobileRegistered(mobile)) {
      return RegisterResult.AlreadyRegistered(
        existingMobile = mobile,
        message = "This mobile number is already registered. Please log in to your existing account.",
      )
    }

    if (requireOtp && otpManager.isConfigured) {
      val code = otpCode?.trim().orEmpty()
      if (code.isEmpty()) {
        return RegisterResult.Error("Please request and enter the 6-digit SMS OTP.")
      }
      when (val verifyRes = otpManager.verifyOtp(mobile, OtpPurpose.REGISTRATION, code)) {
        is OtpVerifyResult.Verified -> {
          otpManager.consumeVerificationToken(
            mobile = mobile,
            purpose = OtpPurpose.REGISTRATION,
            verificationToken = verifyRes.verificationToken,
          )
        }
        is OtpVerifyResult.InvalidCode -> return RegisterResult.Error(verifyRes.message)
        is OtpVerifyResult.Expired -> return RegisterResult.Error(verifyRes.message)
        is OtpVerifyResult.TooManyAttempts -> return RegisterResult.Error(verifyRes.message)
        is OtpVerifyResult.NotConfigured -> return RegisterResult.Error(verifyRes.message)
        is OtpVerifyResult.Error -> return RegisterResult.Error(verifyRes.message)
      }
    }

    val passwordHash = AuthCrypto.hashSecret(password)
    val now = nowMillis()
    return database.createAccountWithReferralAtomically(
      normalizedMobile = mobile,
      passwordHash = passwordHash,
      rawReferralCode = referralCode.trim(),
      attributionSource = attributionSource,
      apkDownloaded = apkDownloaded,
      nowEpochMs = now,
      dateLabel = formatEpochDateTime(now),
      initialSnapshotFactory = { uid ->
        DefaultAccountProvisioner.createNewAccountSnapshot(
          userId = uid,
          displayName = cleanName,
          normalizedMobile = mobile,
          referralCode = referralCode.trim(),
          nowEpochMs = now,
        )
      },
    )
  }

  override suspend fun loginWithPassword(rawMobile: String, password: String): LoginResult {
    val mobile =
      AuthCrypto.normalizeMobileNumber(rawMobile)
        ?: return LoginResult.Error("Enter a valid mobile number.")
    if (password.isBlank()) {
      return LoginResult.Error("Enter your password.")
    }

    if (isRemoteBackendConfigured) {
      return remoteLoginWithPassword(mobile, password)
    }

    val record =
      database.getAccountByMobile(mobile)
        ?: return LoginResult.AccountNotFound(
          "No account found for $mobile. Please check the number or create a new account."
        )

    if (!AuthCrypto.verifySecret(password, record.passwordHash)) {
      return LoginResult.InvalidPassword(
        "Incorrect password. Please try again or use Forgot Password."
      )
    }

    return LoginResult.Success(
      account = record.snapshot,
      message = "Welcome back, ${record.snapshot.profile.displayName}!",
    )
  }

  override suspend fun loginWithOtp(rawMobile: String, otpCode: String): LoginResult {
    val mobile =
      AuthCrypto.normalizeMobileNumber(rawMobile)
        ?: return LoginResult.Error("Enter a valid mobile number.")

    if (isRemoteBackendConfigured) {
      return remoteLoginWithOtp(mobile, otpCode)
    }

    if (!otpManager.isConfigured) {
      return LoginResult.Error(smsGateway.providerRequirementMessage)
    }

    val record =
      database.getAccountByMobile(mobile)
        ?: return LoginResult.AccountNotFound(
          "No account found for $mobile. Please create a new account first."
        )

    return when (val verifyRes = otpManager.verifyOtp(mobile, OtpPurpose.LOGIN, otpCode)) {
      is OtpVerifyResult.Verified -> {
        otpManager.consumeVerificationToken(
          mobile = mobile,
          purpose = OtpPurpose.LOGIN,
          verificationToken = verifyRes.verificationToken,
        )
        LoginResult.Success(
          account = record.snapshot,
          message = "OTP verified. Welcome back, ${record.snapshot.profile.displayName}!",
        )
      }
      is OtpVerifyResult.InvalidCode -> LoginResult.Error(verifyRes.message)
      is OtpVerifyResult.Expired -> LoginResult.Error(verifyRes.message)
      is OtpVerifyResult.TooManyAttempts -> LoginResult.Error(verifyRes.message)
      is OtpVerifyResult.NotConfigured -> LoginResult.Error(verifyRes.message)
      is OtpVerifyResult.Error -> LoginResult.Error(verifyRes.message)
    }
  }

  override suspend fun resetPasswordWithToken(
    rawMobile: String,
    verificationToken: String,
    newPassword: String,
    confirmPassword: String,
  ): ResetPasswordResult {
    val mobile =
      AuthCrypto.normalizeMobileNumber(rawMobile)
        ?: return ResetPasswordResult.Error("Enter a valid mobile number.")
    val strengthError = AuthCrypto.validatePasswordStrength(newPassword)
    if (strengthError != null) {
      return ResetPasswordResult.Error(strengthError)
    }
    if (newPassword != confirmPassword) {
      return ResetPasswordResult.Error("Passwords do not match.")
    }

    if (isRemoteBackendConfigured) {
      return remoteResetPassword(mobile, verificationToken, newPassword)
    }

    if (!otpManager.isConfigured) {
      return ResetPasswordResult.InvalidOrExpiredVerification(smsGateway.providerRequirementMessage)
    }

    val record =
      database.getAccountByMobile(mobile)
        ?: return ResetPasswordResult.AccountNotFound(
          "No registered account found for $mobile."
        )

    val consumed =
      otpManager.consumeVerificationToken(
        mobile = mobile,
        purpose = OtpPurpose.PASSWORD_RESET,
        verificationToken = verificationToken,
      )
    if (!consumed) {
      return ResetPasswordResult.InvalidOrExpiredVerification(
        "OTP verification is invalid or expired. Please verify a fresh OTP."
      )
    }

    val updatedHash = AuthCrypto.hashSecret(newPassword)
    val ok = database.updatePasswordHash(record.userId, updatedHash, nowMillis())
    return if (ok) {
      ResetPasswordResult.Success("Password reset successfully. Please log in with your new password.")
    } else {
      ResetPasswordResult.Error("Unable to update password. Please try again.")
    }
  }

  override suspend fun registerAccountAfterExternalOtpVerification(
    fullName: String,
    rawMobile: String,
    password: String,
    confirmPassword: String,
    referralCode: String,
    attributionSource: ReferralAttributionSource,
    apkDownloaded: Boolean,
  ): RegisterResult {
    val cleanName = fullName.trim()
    if (cleanName.length < 2) {
      return RegisterResult.Error("Enter your full name.")
    }
    val mobile =
      AuthCrypto.normalizeMobileNumber(rawMobile)
        ?: return RegisterResult.Error("Enter a valid mobile number with country code.")
    val strengthError = AuthCrypto.validatePasswordStrength(password)
    if (strengthError != null) {
      return RegisterResult.Error(strengthError)
    }
    if (password != confirmPassword) {
      return RegisterResult.Error("Passwords do not match.")
    }
    if (database.isMobileRegistered(mobile)) {
      return RegisterResult.AlreadyRegistered(
        existingMobile = mobile,
        message = "This mobile number is already registered. Please log in to your existing account.",
      )
    }
    val passwordHash = AuthCrypto.hashSecret(password)
    val now = nowMillis()
    return database.createAccountWithReferralAtomically(
      normalizedMobile = mobile,
      passwordHash = passwordHash,
      rawReferralCode = referralCode.trim(),
      attributionSource = attributionSource,
      apkDownloaded = apkDownloaded,
      nowEpochMs = now,
      dateLabel = formatEpochDateTime(now),
      initialSnapshotFactory = { uid ->
        DefaultAccountProvisioner.createNewAccountSnapshot(
          userId = uid,
          displayName = cleanName,
          normalizedMobile = mobile,
          referralCode = referralCode.trim(),
          nowEpochMs = now,
        )
      },
    )
  }

  override suspend fun resetPasswordAfterExternalOtpVerification(
    rawMobile: String,
    newPassword: String,
    confirmPassword: String,
    recoveredCloudSnapshot: AccountSnapshot?,
  ): ResetPasswordResult {
    val mobile =
      AuthCrypto.normalizeMobileNumber(rawMobile)
        ?: return ResetPasswordResult.Error("Enter a valid mobile number.")
    val strengthError = AuthCrypto.validatePasswordStrength(newPassword)
    if (strengthError != null) {
      return ResetPasswordResult.Error(strengthError)
    }
    if (newPassword != confirmPassword) {
      return ResetPasswordResult.Error("Passwords do not match.")
    }
    val updatedHash = AuthCrypto.hashSecret(newPassword)
    val record = database.getAccountByMobile(mobile)
    if (record == null) {
      if (recoveredCloudSnapshot != null) {
        val saved = database.upsertRecoveredAccountWithPassword(recoveredCloudSnapshot, updatedHash)
        return if (saved) {
          ResetPasswordResult.Success("Password reset successfully. Please log in with your new password.")
        } else {
          ResetPasswordResult.Error("Unable to restore account for password reset. Please try again.")
        }
      }
      return ResetPasswordResult.AccountNotFound(
        "No registered password account found for $mobile."
      )
    }
    val ok = database.updatePasswordHash(record.userId, updatedHash, nowMillis())
    return if (ok) {
      ResetPasswordResult.Success("Password reset successfully. Please log in with your new password.")
    } else {
      ResetPasswordResult.Error("Unable to update password. Please try again.")
    }
  }

  override suspend fun upsertRecoveredAccount(snapshot: AccountSnapshot): Boolean {
    return database.upsertRecoveredAccount(snapshot)
  }

  override suspend fun saveAccountSnapshot(snapshot: AccountSnapshot) {
    val stamped = snapshot.copy(updatedAtEpochMs = nowMillis())
    database.updateSnapshot(stamped)
    if (isRemoteBackendConfigured) {
      remotePutAccountSnapshot(stamped)
    }
  }

  override suspend fun updateUserAvatar(userId: String, avatarPath: String?): AccountSnapshot? {
    val cleanId = userId.trim()
    if (cleanId.isEmpty()) return null
    val now = nowMillis()
    val updated = database.updateUserAvatarAtomically(cleanId, avatarPath, now)
    if (isRemoteBackendConfigured) {
      remoteUpdateAvatar(cleanId, avatarPath)
    }
    return updated
  }

  override suspend fun awardVerifiedDepositPoints(
    userId: String,
    depositTxId: String,
    verifiedAmountInr: Double,
    referenceCode: String,
    noteTitle: String,
  ): DepositPointsResult {
    val cleanId = userId.trim()
    if (cleanId.isEmpty()) {
      return DepositPointsResult.Rejected("Sign in to award deposit points.")
    }
    val now = nowMillis()
    val dateLabel = formatEpochDateTime(now)
    val monthTag = formatEpochMonthTag(now)
    val localResult =
      database.awardVerifiedDepositPointsAtomically(
        userId = cleanId,
        depositTxId = depositTxId,
        verifiedAmountInr = verifiedAmountInr,
        referenceCode = referenceCode,
        noteTitle = noteTitle,
        nowEpochMs = now,
        dateLabel = dateLabel,
        monthTag = monthTag,
      )
    if (isRemoteBackendConfigured && localResult is DepositPointsResult.Awarded) {
      remoteAwardDepositPoints(cleanId, depositTxId, verifiedAmountInr, referenceCode, noteTitle)
    }
    return localResult
  }

  override suspend fun redeemPoints(
    userId: String,
    pointsToRedeem: Int,
    requestId: String,
  ): PointsRedeemResult {
    val cleanId = userId.trim()
    if (cleanId.isEmpty()) {
      return PointsRedeemResult.Rejected("Sign in to redeem points.")
    }
    val now = nowMillis()
    val dateLabel = formatEpochDateTime(now)
    val monthTag = formatEpochMonthTag(now)
    val localResult =
      database.redeemPointsAtomically(
        userId = cleanId,
        pointsToRedeem = pointsToRedeem,
        requestId = requestId,
        nowEpochMs = now,
        dateLabel = dateLabel,
        monthTag = monthTag,
      )
    if (isRemoteBackendConfigured && localResult is PointsRedeemResult.Success) {
      remoteRedeemPoints(cleanId, pointsToRedeem, requestId)
    }
    return localResult
  }

  override suspend fun awardVerifiedPurchaseCoins(
    userId: String,
    orderCode: String,
    verifiedPurchaseInr: Double,
  ): PurchaseCoinsResult {
    val cleanId = userId.trim()
    if (cleanId.isEmpty()) {
      return PurchaseCoinsResult.Rejected("Sign in to award purchase coins.")
    }
    val now = nowMillis()
    return database.awardVerifiedPurchaseCoinsAtomically(
      userId = cleanId,
      orderCode = orderCode,
      verifiedPurchaseInr = verifiedPurchaseInr,
      nowEpochMs = now,
      dateLabel = formatEpochDateTime(now),
      monthTag = formatEpochMonthTag(now),
    )
  }

  override suspend fun reversePurchaseCoinsAndRefund(
    userId: String,
    orderCode: String,
    refundInr: Double,
    reason: String,
  ): CoinReversalResult {
    val cleanId = userId.trim()
    if (cleanId.isEmpty()) {
      return CoinReversalResult.Rejected("Sign in to process refund.")
    }
    val now = nowMillis()
    return database.reversePurchaseCoinsAndRefundAtomically(
      userId = cleanId,
      orderCode = orderCode,
      refundInr = refundInr,
      reason = reason,
      nowEpochMs = now,
      dateLabel = formatEpochDateTime(now),
      monthTag = formatEpochMonthTag(now),
    )
  }

  override suspend fun redeemCoins(
    userId: String,
    coinsToRedeem: Int,
    requestId: String,
  ): CoinRedeemResult {
    val cleanId = userId.trim()
    if (cleanId.isEmpty()) {
      return CoinRedeemResult.Rejected("Sign in to redeem coins.")
    }
    val now = nowMillis()
    return database.redeemCoinsAtomically(
      userId = cleanId,
      coinsToRedeem = coinsToRedeem,
      requestId = requestId,
      nowEpochMs = now,
      dateLabel = formatEpochDateTime(now),
      monthTag = formatEpochMonthTag(now),
    )
  }

  override suspend fun resetTeamData(userId: String): TeamResetResult {
    val cleanId = userId.trim()
    if (cleanId.isEmpty()) {
      return TeamResetResult.Unauthorized("Unauthorized: Sign in as Owner to reset Team data.")
    }
    val now = nowMillis()
    val localResult = database.resetTeamDataAtomically(cleanId, now)
    if (isRemoteBackendConfigured && localResult is TeamResetResult.Success) {
      withContext(ioDispatcher) {
        runCatching {
          val base = backendBaseUrl.trim().trimEnd('/')
          val body = PnpJson.encode(mapOf("userId" to cleanId))
          httpRequest("$base/api/team/reset", "POST", body)
        }
      }
    }
    return localResult
  }

  override suspend fun reserveWithdrawal(
    userId: String,
    amountInr: Double,
    requestId: String,
    allowInclusive500: Boolean,
  ): WithdrawalReserveResult {
    val cleanId = userId.trim()
    if (cleanId.isEmpty()) {
      return WithdrawalReserveResult.Rejected("Sign in to submit a withdrawal.")
    }
    return database.reserveWithdrawalAtomically(
      userId = cleanId,
      amountInr = amountInr,
      requestId = requestId,
      nowEpochMs = nowMillis(),
      allowInclusive500 = allowInclusive500,
    )
  }

  override suspend fun refundFailedWithdrawal(
    userId: String,
    amountInr: Double,
    requestId: String,
    reason: String,
  ): WithdrawalRefundResult {
    val cleanId = userId.trim()
    if (cleanId.isEmpty()) {
      return WithdrawalRefundResult.Rejected("Account not found.")
    }
    val now = nowMillis()
    return database.refundFailedWithdrawalAtomically(
      userId = cleanId,
      amountInr = amountInr,
      requestId = requestId,
      reason = reason,
      nowEpochMs = now,
      dateLabel = formatEpochDateTime(now),
    )
  }

  override suspend fun linkReferralOnSignedInAccount(
    referredUserId: String,
    referralCode: String,
    attributionSource: ReferralAttributionSource,
    apkDownloaded: Boolean,
  ): ReferralLinkResult {
    val cleanId = referredUserId.trim()
    if (cleanId.isEmpty()) return ReferralLinkResult.Rejected("Account ID is required.")
    val now = nowMillis()
    return database.linkReferralOnExistingAccountAtomically(
      referredUserId = cleanId,
      rawReferralCode = referralCode,
      attributionSource = attributionSource,
      apkDownloaded = apkDownloaded,
      nowEpochMs = now,
      dateLabel = formatEpochDateTime(now),
    )
  }

  override suspend fun processVerifiedDepositForReferral(
    referredUserId: String,
    depositTxId: String,
    verifiedAmountInr: Double,
  ): ReferralDepositProgressResult {
    val cleanId = referredUserId.trim()
    if (cleanId.isEmpty()) return ReferralDepositProgressResult.NoReferral("User ID missing.")
    val now = nowMillis()
    return database.processVerifiedDepositForReferralAtomically(
      referredUserId = cleanId,
      depositTxId = depositTxId,
      verifiedAmountInr = verifiedAmountInr,
      nowEpochMs = now,
      dateLabel = formatEpochDateTime(now),
    )
  }

  override suspend fun getReferralsForReferrer(referrerUserId: String): List<ReferralRecord> {
    val cleanId = referrerUserId.trim()
    if (cleanId.isEmpty()) return emptyList()
    return database.getReferralsForReferrer(cleanId)
  }

  override suspend fun getAllReferralsForAdmin(
    requesterUserId: String,
    requesterEmail: String?,
    filter: AdminReferralFilter,
    searchQuery: String,
  ): List<ReferralRecord> =
    database.getAllReferralsForAdmin(
      requesterUserId = requesterUserId,
      requesterEmail = requesterEmail,
      filter = filter,
      searchQuery = searchQuery,
    )

  override suspend fun getAllReferralBonusTransactions(
    requesterUserId: String,
    requesterEmail: String?,
  ): List<ReferralBonusTransaction> =
    database.getAllReferralBonusTransactions(
      requesterUserId = requesterUserId,
      requesterEmail = requesterEmail,
    )

  override suspend fun reviewReferralByAdmin(
    requesterUserId: String,
    requesterEmail: String?,
    referralId: String,
    approve: Boolean,
    reason: String,
  ): AdminReferralReviewResult {
    val now = nowMillis()
    return database.reviewReferralByAdminAtomically(
      requesterUserId = requesterUserId,
      requesterEmail = requesterEmail,
      referralId = referralId,
      approve = approve,
      reason = reason,
      nowEpochMs = now,
      dateLabel = formatEpochDateTime(now),
    )
  }

  override suspend fun flagReferralSuspicious(
    requesterUserId: String,
    requesterEmail: String?,
    referralId: String,
    reason: String,
  ): AdminReferralReviewResult =
    database.flagReferralSuspiciousAtomically(
      requesterUserId = requesterUserId,
      requesterEmail = requesterEmail,
      referralId = referralId,
      reason = reason,
      nowEpochMs = nowMillis(),
    )

  override suspend fun getMarketplaceState(): SharedMarketplaceState = database.getMarketplaceState()

  override suspend fun saveMarketplaceState(state: SharedMarketplaceState) {
    database.saveMarketplaceState(state)
  }

  override suspend fun listAccountSnapshots(): List<AccountSnapshot> = database.listAccountSnapshots()

  private fun formatEpochDateTime(epochMs: Long): String {
    val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
    return fmt.format(java.util.Date(epochMs))
  }

  private fun formatEpochMonthTag(epochMs: Long): String {
    val fmt = java.text.SimpleDateFormat("MMM yyyy", java.util.Locale.US)
    return fmt.format(java.util.Date(epochMs))
  }

  // --- Optional HTTPS Backend Integration (when AUTH_API_BASE_URL is configured) ---

  private suspend fun remoteCheckMobileExists(mobile: String): Boolean? =
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val body = PnpJson.encode(mapOf("mobile" to mobile))
        val res = httpRequest("$base/api/auth/check-mobile", "POST", body)
        val json = PnpJson.parseObject(res.body) ?: return@runCatching null
        json["exists"] as? Boolean
      }.getOrNull()
    }

  private suspend fun remoteSendOtp(mobile: String, purpose: OtpPurpose): OtpSendResult =
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val body = PnpJson.encode(mapOf("mobile" to mobile, "purpose" to purpose.apiValue))
        val res = httpRequest("$base/api/auth/otp/send", "POST", body)
        val json = PnpJson.parseObject(res.body).orEmpty()
        val msg = json["message"] as? String ?: "Unable to send OTP."
        when (res.code) {
          in 200..299 ->
            OtpSendResult.Sent(
              mobile = mobile,
              purpose = purpose,
              expiresInSeconds = (json["expiresInSeconds"] as? Number)?.toLong() ?: 300L,
              resendCooldownSeconds = (json["resendCooldownSeconds"] as? Number)?.toLong() ?: 60L,
              remainingResends = (json["remainingResends"] as? Number)?.toInt() ?: 0,
              message = msg,
            )
          404 -> OtpSendResult.AccountNotFound(msg)
          409 -> OtpSendResult.AlreadyRegistered(msg)
          429 ->
            OtpSendResult.RateLimited(
              retryAfterSeconds = (json["retryAfterSeconds"] as? Number)?.toLong() ?: 60L,
              message = msg,
            )
          501 -> OtpSendResult.NotConfigured(msg)
          else -> OtpSendResult.Error(msg)
        }
      }.getOrElse { OtpSendResult.Error("Unable to reach authentication server.") }
    }

  private suspend fun remoteVerifyOtp(
    mobile: String,
    purpose: OtpPurpose,
    otpCode: String,
  ): OtpVerifyResult =
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val body =
          PnpJson.encode(
            mapOf("mobile" to mobile, "purpose" to purpose.apiValue, "otp" to otpCode.trim())
          )
        val res = httpRequest("$base/api/auth/otp/verify", "POST", body)
        val json = PnpJson.parseObject(res.body).orEmpty()
        val msg = json["message"] as? String ?: "OTP verification failed."
        when (res.code) {
          in 200..299 ->
            OtpVerifyResult.Verified(
              verificationToken = json["verificationToken"] as? String ?: "",
              message = msg,
            )
          410 -> OtpVerifyResult.Expired(msg)
          429 -> OtpVerifyResult.TooManyAttempts(msg)
          401, 400 ->
            OtpVerifyResult.InvalidCode(
              remainingAttempts = (json["remainingAttempts"] as? Number)?.toInt() ?: 0,
              message = msg,
            )
          else -> OtpVerifyResult.Error(msg)
        }
      }.getOrElse { OtpVerifyResult.Error("Unable to verify OTP with server.") }
    }

  @Suppress("UNCHECKED_CAST")
  private suspend fun remoteRegister(
    fullName: String,
    mobile: String,
    password: String,
    otpCode: String,
    referralCode: String,
  ): RegisterResult =
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val body =
          PnpJson.encode(
            mapOf(
              "fullName" to fullName,
              "mobile" to mobile,
              "password" to password,
              "otp" to otpCode,
              "referralCode" to referralCode,
            )
          )
        val res = httpRequest("$base/api/auth/register", "POST", body)
        val json = PnpJson.parseObject(res.body).orEmpty()
        val msg = json["message"] as? String ?: "Registration failed."
        when (res.code) {
          in 200..299 -> {
            val snapMap = json["account"] as? Map<String, Any?>
            val snapshot = snapMap?.let { AccountSnapshotSerializer.decodeSnapshot(it) }
            if (snapshot != null) {
              RegisterResult.Success(snapshot, msg)
            } else {
              RegisterResult.Error("Malformed account response from server.")
            }
          }
          409 -> RegisterResult.AlreadyRegistered(mobile, msg)
          else -> RegisterResult.Error(msg)
        }
      }.getOrElse { RegisterResult.Error("Unable to reach registration server.") }
    }

  @Suppress("UNCHECKED_CAST")
  private suspend fun remoteLoginWithPassword(mobile: String, password: String): LoginResult =
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val body = PnpJson.encode(mapOf("mobile" to mobile, "password" to password))
        val res = httpRequest("$base/api/auth/login", "POST", body)
        val json = PnpJson.parseObject(res.body).orEmpty()
        val msg = json["message"] as? String ?: "Login failed."
        when (res.code) {
          in 200..299 -> {
            val snapMap = json["account"] as? Map<String, Any?>
            val snapshot = snapMap?.let { AccountSnapshotSerializer.decodeSnapshot(it) }
            if (snapshot != null) LoginResult.Success(snapshot, msg)
            else LoginResult.Error("Malformed account response from server.")
          }
          401 ->
            LoginResult.InvalidPassword("Incorrect password. Please try again or use Forgot Password.")
          404 -> LoginResult.AccountNotFound(msg)
          else -> LoginResult.Error(msg)
        }
      }.getOrElse { LoginResult.Error("Unable to reach login server.") }
    }

  @Suppress("UNCHECKED_CAST")
  private suspend fun remoteLoginWithOtp(mobile: String, otpCode: String): LoginResult =
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val body = PnpJson.encode(mapOf("mobile" to mobile, "otp" to otpCode.trim()))
        val res = httpRequest("$base/api/auth/login-otp", "POST", body)
        val json = PnpJson.parseObject(res.body).orEmpty()
        val msg = json["message"] as? String ?: "OTP login failed."
        when (res.code) {
          in 200..299 -> {
            val snapMap = json["account"] as? Map<String, Any?>
            val snapshot = snapMap?.let { AccountSnapshotSerializer.decodeSnapshot(it) }
            if (snapshot != null) LoginResult.Success(snapshot, msg)
            else LoginResult.Error("Malformed account response from server.")
          }
          404 -> LoginResult.AccountNotFound(msg)
          else -> LoginResult.Error(msg)
        }
      }.getOrElse { LoginResult.Error("Unable to reach login server.") }
    }

  private suspend fun remoteResetPassword(
    mobile: String,
    verificationToken: String,
    newPassword: String,
  ): ResetPasswordResult =
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val body =
          PnpJson.encode(
            mapOf(
              "mobile" to mobile,
              "verificationToken" to verificationToken,
              "newPassword" to newPassword,
            )
          )
        val res = httpRequest("$base/api/auth/password/reset", "POST", body)
        val json = PnpJson.parseObject(res.body).orEmpty()
        val msg =
          json["message"] as? String
            ?: "Password reset successfully. Please log in with your new password."
        when (res.code) {
          in 200..299 -> ResetPasswordResult.Success(msg)
          404 -> ResetPasswordResult.AccountNotFound(msg)
          401, 410 -> ResetPasswordResult.InvalidOrExpiredVerification(msg)
          else -> ResetPasswordResult.Error(msg)
        }
      }.getOrElse { ResetPasswordResult.Error("Unable to reach password reset server.") }
    }

  @Suppress("UNCHECKED_CAST")
  private suspend fun remoteFetchAccount(userId: String): AccountSnapshot? =
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val res = httpRequest("$base/api/auth/account/$userId", "GET", null)
        if (res.code !in 200..299) return@runCatching null
        val json = PnpJson.parseObject(res.body) ?: return@runCatching null
        val snapMap = json["account"] as? Map<String, Any?> ?: json
        AccountSnapshotSerializer.decodeSnapshot(snapMap)
      }.getOrNull()
    }

  private suspend fun remotePutAccountSnapshot(snapshot: AccountSnapshot) {
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val body = PnpJson.encode(AccountSnapshotSerializer.encodeSnapshot(snapshot))
        httpRequest("$base/api/auth/account/${snapshot.userId}", "PUT", body)
      }
    }
  }

  private suspend fun remoteUpdateAvatar(userId: String, avatarPath: String?) {
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val body = PnpJson.encode(mapOf("userId" to userId, "avatarPath" to avatarPath))
        httpRequest("$base/api/profile/photo", "PUT", body)
      }
    }
  }

  private suspend fun remoteAwardDepositPoints(
    userId: String,
    depositTxId: String,
    verifiedAmountInr: Double,
    referenceCode: String,
    noteTitle: String,
  ) {
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val body =
          PnpJson.encode(
            mapOf(
              "userId" to userId,
              "depositTxId" to depositTxId,
              "verifiedAmountInr" to verifiedAmountInr,
              "referenceCode" to referenceCode,
              "noteTitle" to noteTitle,
            )
          )
        httpRequest("$base/api/points/verify-deposit", "POST", body)
      }
    }
  }

  private suspend fun remoteRedeemPoints(
    userId: String,
    pointsToRedeem: Int,
    requestId: String,
  ) {
    withContext(ioDispatcher) {
      runCatching {
        val base = backendBaseUrl.trim().trimEnd('/')
        val body =
          PnpJson.encode(
            mapOf(
              "userId" to userId,
              "points" to pointsToRedeem,
              "requestId" to requestId,
            )
          )
        httpRequest("$base/api/points/redeem", "POST", body)
      }
    }
  }

  private data class HttpResult(val code: Int, val body: String)

  private suspend fun resolveBearerToken(): String? =
    runCatching { idTokenProvider?.invoke()?.trim()?.takeIf { it.isNotEmpty() } }.getOrNull()

  private suspend fun httpRequest(urlString: String, method: String, jsonBody: String?): HttpResult {
    val bearerToken = resolveBearerToken()
    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
      requestMethod = method
      connectTimeout = 8000
      readTimeout = 8000
      setRequestProperty("Accept", "application/json")
      if (!bearerToken.isNullOrBlank()) {
        setRequestProperty("Authorization", "Bearer $bearerToken")
      }
      if (jsonBody != null) {
        doOutput = true
        setRequestProperty("Content-Type", "application/json")
      }
    }
    try {
      if (jsonBody != null) {
        conn.outputStream.use { os -> os.write(jsonBody.toByteArray(Charsets.UTF_8)) }
      }
      val code = conn.responseCode
      val stream = if (code in 200..299) conn.inputStream else conn.errorStream
      val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
      return HttpResult(code = code, body = text)
    } finally {
      conn.disconnect()
    }
  }
}
