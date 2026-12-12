package com.example.model

import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.floor
import kotlin.math.round

object OrderIdGenerator {
  private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
  private const val LENGTH = 8
  private val random = SecureRandom()
  val REGEX: Regex = Regex("^[A-Z0-9]{8}$")

  fun normalize(raw: String): String = raw.trim().uppercase(Locale.US)

  fun isValidOrderCode(raw: String): Boolean = REGEX.matches(normalize(raw))

  fun generateUniqueOrderCode(existingCodes: Set<String> = emptySet()): String {
    val normalizedExisting = existingCodes.mapTo(HashSet()) { normalize(it) }
    repeat(128) {
      val sb = StringBuilder(LENGTH)
      repeat(LENGTH) {
        sb.append(ALPHABET[random.nextInt(ALPHABET.length)])
      }
      val candidate = sb.toString()
      if (candidate !in normalizedExisting) return candidate
    }
    val fallback = StringBuilder(LENGTH)
    repeat(LENGTH) {
      fallback.append(ALPHABET[random.nextInt(ALPHABET.length)])
    }
    return fallback.toString()
  }
}

object InviteCodeGenerator {
  private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
  private const val CODE_LENGTH = 6
  private val random = SecureRandom()

  fun generateUniqueInviteCode(existingCodes: Set<String> = emptySet()): String {
    val normalizedExisting =
      existingCodes.mapTo(HashSet()) { normalizeReferralCode(it) }.apply {
        add("PNP-8492-INV")
      }
    repeat(256) {
      val sb = StringBuilder(CODE_LENGTH)
      repeat(CODE_LENGTH) {
        sb.append(ALPHABET[random.nextInt(ALPHABET.length)])
      }
      val candidate = "PNP-$sb"
      if (normalizeReferralCode(candidate) !in normalizedExisting) return candidate
    }
    val fallbackSuffix = System.nanoTime().toString(36).uppercase(Locale.US).takeLast(CODE_LENGTH)
    return "PNP-$fallbackSuffix"
  }
}


data class OrderStatusHistoryEntry(
  val status: String,
  val changedAtLabel: String,
  val changedAtEpochMs: Long,
  val changedBy: String = "",
  val note: String = "",
)

data class UserUsdtWallet(
  val id: String,
  val userId: String,
  val network: UsdtNetwork,
  val walletAddress: String,
  val label: String = "",
  val createdAt: String = "",
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = createdAtEpochMs,
)

data class RewardHistoryRecord(
  val id: String,
  val rewardTxId: String,
  val userId: String,
  val userName: String = "",
  val amountInr: Double,
  val rewardDateTime: String,
  val createdAtEpochMs: Long,
  val rewardType: String,
  val status: String = "Credited",
  val note: String = "",
)

data class AdminOrderSearchResult(
  val orderCode: String,
  val userId: String,
  val userName: String,
  val amountInr: Double,
  val orderDate: String,
  val orderTime: String,
  val paymentMethod: String,
  val bankName: String = "",
  val payoutWallet: String = "",
  val payoutUpi: String = "",
  val transactionId: String = "",
  val currentStatus: String,
  val statusHistory: List<OrderStatusHistoryEntry> = emptyList(),
  val sourceKind: String = "Order",
  val createdAtEpochMs: Long = 0L,
  val updatedAtEpochMs: Long = 0L,
)

const val CASHBACK_RATE_PERCENT = 5.2
const val TEAM_B_COMMISSION_RATE_PERCENT = 2.0
const val MINIMUM_USDT_DEPOSIT = 10.0
const val MAXIMUM_USDT_DEPOSIT = 1000.0
const val MINIMUM_USDT_DEPOSIT_ERROR = "Minimum deposit amount is 10 USDT."
const val MAXIMUM_USDT_DEPOSIT_ERROR = "Maximum deposit amount is 1,000 USDT."
const val USDT_TO_INR_RATE = 114.0
const val USDT_PAYMENT_WINDOW_SECONDS = 900
const val USDT_PENDING_WINDOW_MILLIS = USDT_PAYMENT_WINDOW_SECONDS * 1000L
const val USDT_REVIEW_WINDOW_MILLIS = 2L * 60L * 60L * 1000L
const val USDT_TOTAL_TIMEOUT_MILLIS = USDT_PENDING_WINDOW_MILLIS + USDT_REVIEW_WINDOW_MILLIS
const val USDT_RATE_DISPLAY_LABEL = "1 USDT = ₹114 INR"
const val USDT_CONFIGURED_RATE_LABEL = "Configured App Rate: 1 USDT = ₹114 INR"

const val REGISTRATION_OTP_REQUIRED = false

const val CURRENT_STATS_BASELINE_VERSION = 2
const val DEPOSIT_POINTS_MULTIPLIER = 0.20
const val NEW_USER_REGISTRATION_POINTS = 1000.0
const val NEW_USER_REGISTRATION_CASHBACK_INR = 200.00
const val REGISTRATION_CASHBACK_TITLE = "Welcome Registration Bonus"
const val REGISTRATION_CASHBACK_TX_PREFIX = "tx_reg_cb_"
const val REGISTRATION_CASHBACK_WALLET_TX_PREFIX = "wtx_reg_cb_"

fun registrationCashbackTxId(userId: String): String =
  "$REGISTRATION_CASHBACK_TX_PREFIX${userId.trim()}"

fun registrationCashbackWalletTxId(userId: String): String =
  "$REGISTRATION_CASHBACK_WALLET_TX_PREFIX${userId.trim()}"

fun registrationCashbackOrderCode(userId: String): String =
  "REGCB-${userId.trim().takeLast(6).uppercase(Locale.US).ifBlank { "USER" }}"
const val PURCHASE_COINS_MULTIPLIER = 0.20
const val COIN_REDEMPTION_RATE = 0.02
const val POINTS_PER_RUPEE_REDEMPTION = 100.0
const val MIN_REDEEMABLE_POINTS = 100
const val MIN_REDEEMABLE_COINS = 1
const val MINIMUM_WITHDRAWAL_EXCLUSIVE_INR = 500.0
const val MINIMUM_WITHDRAWAL_ERROR = "Withdrawal amount must be more than ₹500."
const val WITHDRAWAL_INR_AUTO_MIN = 1000.0
const val WITHDRAWAL_INR_MANUAL_MIN = 500.0
const val FIRST_DEPOSIT_BONUS_THRESHOLD_INR = 2500.0
const val FIRST_DEPOSIT_BONUS_INR = 200.0
const val WITHDRAWAL_USDT_AUTO_MIN = 10.0
const val WITHDRAWAL_USDT_AUTO_MAX = 1000.0
const val WITHDRAWAL_USDT_MANUAL_MIN = 30.0
val LEGACY_SEEDED_TX_IDS: Set<String> = setOf("tx-1", "tx-2", "tx-3", "tx-4", "tx-5", "tx-6")

enum class AccountRole {
  USER,
  ADMIN,
  OWNER,
}

fun isValidWithdrawalAmount(amountInr: Double): Boolean =
  amountInr.isFinite() && amountInr > MINIMUM_WITHDRAWAL_EXCLUSIVE_INR

fun convertInrToUsdt(inrAmount: Double): Double =
  round((inrAmount / USDT_TO_INR_RATE) * 100.0) / 100.0

fun convertUsdtToInr(usdtAmount: Double): Double =
  round((usdtAmount * USDT_TO_INR_RATE) * 100.0) / 100.0

fun calculateCashbackReward(eligibleAmount: Double): Double =
  round((eligibleAmount * CASHBACK_RATE_PERCENT / 100.0) * 100.0) / 100.0

fun calculateTeamBCommission(eligibleAmount: Double): Double =
  round((eligibleAmount * TEAM_B_COMMISSION_RATE_PERCENT / 100.0) * 100.0) / 100.0

/** Every ₹10,000 verified deposit earns 2,000 Points (Points = Verified Deposit Amount × 0.20). */
fun calculateDepositPoints(verifiedDepositAmountInr: Double): Double {
  if (!verifiedDepositAmountInr.isFinite() || verifiedDepositAmountInr <= 0.0) return 0.0
  return round((verifiedDepositAmountInr * DEPOSIT_POINTS_MULTIPLIER) * 100.0) / 100.0
}

/** Verified successful purchases earn Coins equal to 20% of the verified purchase amount. */
fun calculatePurchaseCoins(verifiedPurchaseInr: Double): Double {
  if (!verifiedPurchaseInr.isFinite() || verifiedPurchaseInr <= 0.0) return 0.0
  return round((verifiedPurchaseInr * PURCHASE_COINS_MULTIPLIER) * 100.0) / 100.0
}

/** Coins redeem strictly at 2% rate (INR Value = Coins × 0.02). */
fun calculateCoinRedemptionInr(coinsToRedeem: Int): Double {
  if (coinsToRedeem < MIN_REDEEMABLE_COINS) return 0.0
  return round((coinsToRedeem * COIN_REDEMPTION_RATE) * 100.0) / 100.0
}

fun maxRedeemableCoins(availableCoins: Double): Int {
  if (!availableCoins.isFinite() || availableCoins < MIN_REDEEMABLE_COINS) return 0
  return floor(availableCoins).toInt().coerceAtLeast(0)
}

/** 100 Points = ₹1 (multiples of 100 only; Redeem Amount = Redeemed Points ÷ 100). */
fun calculateRedemptionInr(pointsToRedeem: Int): Double {
  if (pointsToRedeem < MIN_REDEEMABLE_POINTS || pointsToRedeem % MIN_REDEEMABLE_POINTS != 0) return 0.0
  return round((pointsToRedeem / POINTS_PER_RUPEE_REDEMPTION) * 100.0) / 100.0
}

fun maxRedeemablePoints(availablePoints: Double): Int {
  if (!availablePoints.isFinite() || availablePoints < MIN_REDEEMABLE_POINTS) return 0
  return (floor(availablePoints / MIN_REDEEMABLE_POINTS.toDouble()).toInt()) * MIN_REDEEMABLE_POINTS
}

enum class RewardType(val apiValue: String) {
  DAILY("DAILY"),
  LIFETIME("LIFETIME"),
}

data class LifetimeRewardRule(
  val id: String,
  val amount: Double,
  val reward: Double,
  val unlockAt: Double = amount,
)

data class DailyRewardRule(
  val id: String = "daily_300",
  val amount: Double = 50000.0,
  val reward: Double = 300.0,
)

data class SpecialRewardRule(
  val id: String = "special_1500",
  val displayAt: Double = 100000.0,
  val unlockAt: Double = 200000.0,
  val reward: Double = 1500.0,
)

val LIFETIME_REWARD_RULES: List<LifetimeRewardRule> =
  listOf(
    LifetimeRewardRule(id = "life_10000", amount = 10000.0, reward = 100.0, unlockAt = 10000.0),
    LifetimeRewardRule(id = "life_20000", amount = 20000.0, reward = 150.0, unlockAt = 20000.0),
    LifetimeRewardRule(id = "life_30000", amount = 30000.0, reward = 200.0, unlockAt = 30000.0),
    LifetimeRewardRule(id = "life_50000", amount = 50000.0, reward = 500.0, unlockAt = 50000.0),
    LifetimeRewardRule(id = "life_100000", amount = 100000.0, reward = 1500.0, unlockAt = 200000.0),
  )

val DAILY_REWARD_RULE = DailyRewardRule()

val SPECIAL_REWARD_RULE = SpecialRewardRule()

data class LifetimeRewardItem(
  val id: String,
  val amount: Double,
  val reward: Double,
  val unlockAt: Double = amount,
  val unlocked: Boolean,
  val claimed: Boolean,
)

data class DailyRewardState(
  val id: String,
  val currentAmount: Double,
  val amount: Double,
  val reward: Double,
  val progress: Float,
  val unlocked: Boolean,
  val claimed: Boolean,
)

data class SpecialRewardState(
  val id: String,
  val displayAt: Double,
  val unlockAt: Double,
  val reward: Double,
  val visible: Boolean,
  val unlocked: Boolean,
  val claimed: Boolean,
)

data class TaskRewardsData(
  val daily: DailyRewardState,
  val lifetime: List<LifetimeRewardItem>,
  val special: SpecialRewardState,
)

fun getTaskRewards(
  lifetimeTotal: Double,
  dailyTotal: Double,
  claimedLifetime: Set<String> = emptySet(),
  claimedDaily: Boolean = false,
): TaskRewardsData {
  val safeLifetime = lifetimeTotal.coerceAtLeast(0.0)
  val safeDaily = dailyTotal.coerceAtLeast(0.0)

  val lifetime =
    LIFETIME_REWARD_RULES.map { rule ->
      val isClaimed =
        rule.id in claimedLifetime ||
          (rule.id == "life_100000" && SPECIAL_REWARD_RULE.id in claimedLifetime)
      LifetimeRewardItem(
        id = rule.id,
        amount = rule.amount,
        reward = rule.reward,
        unlockAt = rule.unlockAt,
        unlocked = safeLifetime >= rule.unlockAt,
        claimed = isClaimed,
      )
    }

  val special =
    SpecialRewardState(
      id = SPECIAL_REWARD_RULE.id,
      displayAt = SPECIAL_REWARD_RULE.displayAt,
      unlockAt = SPECIAL_REWARD_RULE.unlockAt,
      reward = SPECIAL_REWARD_RULE.reward,
      visible = safeLifetime >= SPECIAL_REWARD_RULE.displayAt,
      unlocked = safeLifetime >= SPECIAL_REWARD_RULE.unlockAt,
      claimed =
        SPECIAL_REWARD_RULE.id in claimedLifetime ||
          "life_100000" in claimedLifetime,
    )

  val dailyProgress = (safeDaily / DAILY_REWARD_RULE.amount).coerceIn(0.0, 1.0).toFloat()
  val daily =
    DailyRewardState(
      id = DAILY_REWARD_RULE.id,
      currentAmount = safeDaily,
      amount = DAILY_REWARD_RULE.amount,
      reward = DAILY_REWARD_RULE.reward,
      progress = dailyProgress,
      unlocked = safeDaily >= DAILY_REWARD_RULE.amount,
      claimed = claimedDaily,
    )

  return TaskRewardsData(daily = daily, lifetime = lifetime, special = special)
}

fun formatIndianRupeesWhole(amount: Double): String {
  val formatter = NumberFormat.getIntegerInstance(Locale("en", "IN"))
  return "₹${formatter.format(round(amount).toLong())}"
}

enum class MathOp(val symbol: String) {
  ADD("+"),
  SUBTRACT("−"),
  MULTIPLY("×"),
  DIVIDE("÷"),
}

data class MathPuzzle(
  val question: String,
  val answer: Int,
  val operator: MathOp,
)

fun generateEasyMathPuzzle(
  excludeQuestion: String? = null,
  preferredOp: MathOp? = null,
): MathPuzzle {
  repeat(12) {
    val op = preferredOp ?: MathOp.entries.random()
    val puzzle =
      when (op) {
        MathOp.ADD -> {
          val a = (3..24).random()
          val b = (2..19).random()
          MathPuzzle(question = "$a + $b = ?", answer = a + b, operator = op)
        }
        MathOp.SUBTRACT -> {
          val b = (2..15).random()
          val diff = (2..20).random()
          val a = b + diff
          MathPuzzle(question = "$a − $b = ?", answer = diff, operator = op)
        }
        MathOp.MULTIPLY -> {
          val a = (2..9).random()
          val b = (2..9).random()
          MathPuzzle(question = "$a × $b = ?", answer = a * b, operator = op)
        }
        MathOp.DIVIDE -> {
          val divisor = (2..9).random()
          val quotient = (2..9).random()
          val dividend = divisor * quotient
          MathPuzzle(question = "$dividend ÷ $divisor = ?", answer = quotient, operator = op)
        }
      }
    if (puzzle.question != excludeQuestion) return puzzle
  }
  return MathPuzzle(question = "6 + 4 = ?", answer = 10, operator = MathOp.ADD)
}

enum class UsdtNetwork(
  val displayName: String,
  val fullNetworkName: String,
  val shortName: String,
  val token: String,
  val walletAddress: String,
  val usdtContractAddress: String,
  val tokenDecimals: Int,
) {
  BSC_BEP20(
    displayName = "BSC (BEP20)",
    fullNetworkName = "BNB Smart Chain (BEP20)",
    shortName = "BEP20",
    token = "USDT",
    walletAddress = "0x8ca383a3c5df3a85aa57849cb96133989ce741ad",
    usdtContractAddress = "0x55d398326f99059ff775485246999027b3197955",
    tokenDecimals = 18,
  ),
  ETH_ERC20(
    displayName = "Ethereum (ERC20)",
    fullNetworkName = "Ethereum (ERC20)",
    shortName = "ERC20",
    token = "USDT",
    walletAddress = "0x8ca383a3c5df3a85aa57849cb96133989ce741ad",
    usdtContractAddress = "0xdac17f958d2ee523a2206206994597c13d831ec7",
    tokenDecimals = 6,
  ),
  TON(
    displayName = "TON Network",
    fullNetworkName = "TON Network (TON)",
    shortName = "TON",
    token = "USDT",
    walletAddress = "UQBGx-7BXTecBqc9w-7-Th_DQTVdv8KFA2KDIeBO7vfRuEBA",
    usdtContractAddress = "EQCxE6mUtQJKFnGfaROTKOt1lZbDiiX1kCixRv7Nw2Id_sDs",
    tokenDecimals = 6,
  ),
  TRON_TRC20(
    displayName = "TRON (TRC20)",
    fullNetworkName = "TRON (TRC20)",
    shortName = "TRC20",
    token = "USDT",
    walletAddress = "TELW9TTrcuUeDZLqvQahXzaFLQVEzhCk25",
    usdtContractAddress = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t",
    tokenDecimals = 6,
  ),
}

enum class UsdtDepositStage(val label: String) {
  AWAITING_PAYMENT("Awaiting Payment"),
  PENDING("Pending"),
  UNDER_REVIEW("Under Review"),
  APPROVED("Approved"),
  REJECTED("Rejected"),
  FAILED("Failed"),
}

data class UsdtDepositRecord(
  val id: String,
  val orderCode: String,
  val network: UsdtNetwork,
  val recipientAddress: String,
  val tokenContract: String,
  val requestedAmountUsdt: Double,
  val verifiedAmountUsdt: Double? = null,
  val txHash: String? = null,
  val status: TxStatus,
  val verificationMessage: String,
  val createdAt: String,
  val creditedToBalance: Boolean = false,
  val screenshotUri: String? = null,
  val isAwaitingPayment: Boolean = false,
  val paymentExpiresAtEpochMs: Long? = null,
  val reviewStartedAtEpochMs: Long? = null,
  val reviewExpiresAtEpochMs: Long? = null,
  val createdAtEpochMs: Long = 0L,
  val stage: UsdtDepositStage? = null,
  val submittedAtEpochMs: Long? = null,
  val pendingExpiresAtEpochMs: Long? = null,
  val finalizedAtEpochMs: Long? = null,
  val adminDecision: String? = null,
  val reviewedByAdminEmail: String? = null,
) {
  fun resolvedStage(): UsdtDepositStage =
    stage
      ?: when {
        creditedToBalance || status == TxStatus.SUCCESS -> UsdtDepositStage.APPROVED
        status == TxStatus.FAILED ->
          if (adminDecision.equals("REJECTED", ignoreCase = true)) {
            UsdtDepositStage.REJECTED
          } else {
            UsdtDepositStage.FAILED
          }
        isAwaitingPayment -> UsdtDepositStage.AWAITING_PAYMENT
        reviewStartedAtEpochMs != null -> UsdtDepositStage.UNDER_REVIEW
        pendingExpiresAtEpochMs != null -> UsdtDepositStage.PENDING
        !txHash.isNullOrBlank() || !screenshotUri.isNullOrBlank() -> UsdtDepositStage.UNDER_REVIEW
        else -> UsdtDepositStage.AWAITING_PAYMENT
      }

  fun isTerminal(): Boolean {
    if (creditedToBalance) return true
    if (status == TxStatus.SUCCESS || status == TxStatus.FAILED) return true
    return when (resolvedStage()) {
      UsdtDepositStage.APPROVED,
      UsdtDepositStage.REJECTED,
      UsdtDepositStage.FAILED -> true
      else -> false
    }
  }
}

enum class TransactionTab {
  RECEIVE,
  PURCHASE,
}

enum class CurrencyType(val symbol: String, val label: String) {
  INR("₹", "INR"),
  USDT("₮", "USDT"),
}

enum class AppLanguage(val code: String, val nativeLabel: String) {
  ENGLISH("en", "English"),
  HINDI("hi", "हिन्दी"),
}

enum class TxStatus(val label: String) {
  SUCCESS("Completed (Unverified)"),
  FAILED("Failed"),
  PENDING("Pending Verification"),
}

enum class OrderStatus(val label: String) {
  AWAITING_PAYMENT("Awaiting Receipt"),
  PENDING_REVIEW("Pending Verification"),
  COMPLETED("Completed"),
  CANCELLED("Cancelled"),
}

enum class CashbackCategory(val label: String) {
  ALL("All"),
  FAST_PAYOUT("Fast Payout"),
  VIP_TIER("VIP Tier"),
  USDT("USDT"),
}

enum class MessageTab(val label: String) {
  UNREAD("Unread"),
  ALL("All"),
}

data class UserProfile(
  val userId: String = "PNP849201",
  val displayName: String = "Arjun Sharma",
  val tierLabel: String = "Standard Member",
  val invitationCode: String = "PNP-8492-INV",
  val invitationLink: String = PUBLIC_INVITATION_LINK,
  val payoutWallet: String = "",
  val payoutAccount: String = "",
  val payoutUpi: String = "",
  val avatarPath: String? = null,
)

data class PromoBanner(
  val id: String,
  val tag: String,
  val title: String,
  val subtitle: String,
  val ctaLabel: String,
  val isPurpleTheme: Boolean,
  val targetRoute: String,
)

data class DemoTransaction(
  val id: String,
  val orderCode: String,
  val title: String,
  val tab: TransactionTab,
  val currency: CurrencyType,
  val amount: Double,
  val rewardAmount: Double,
  val date: String,
  val status: TxStatus,
  val createdAtEpochMs: Long = 0L,
  val isCashbackOrder: Boolean = false,
  val updatedAtEpochMs: Long = 0L,
)

data class DemoOrder(
  val orderCode: String,
  val inrAmount: Double,
  val rewardAmount: Double,
  val expirySecondsRemaining: Int,
  val instructions: String,
  val bankName: String = "",
  val payeeAccount: String,
  val payeeName: String,
  val ifscCode: String,
  val paymentType: String,
  val payoutWallet: String,
  val payoutAccount: String,
  val payoutUpi: String,
  val status: OrderStatus,
  val voucherUri: String? = null,
  val hasSampleVoucher: Boolean = false,
  val createdAt: String,
  val isCashbackOrder: Boolean = false,
  val createdAtEpochMs: Long = 0L,
  val paymentExpiresAtEpochMs: Long? = null,
  val screenshotUploaded: Boolean = false,
  val screenshotUploadedAtEpochMs: Long? = null,
) {
  fun isScreenshotLocked(): Boolean =
    screenshotUploaded || !voucherUri.isNullOrBlank()

  fun canEditPayoutWallet(): Boolean {
    if (isScreenshotLocked()) return false
    if (status == OrderStatus.COMPLETED || status == OrderStatus.CANCELLED) return false
    if (status == OrderStatus.AWAITING_PAYMENT && expirySecondsRemaining <= 0) return false
    return true
  }
}

fun isCashbackOrderRecord(order: DemoOrder): Boolean =
  order.isCashbackOrder ||
    order.orderCode.startsWith("CBK-", ignoreCase = true) ||
    order.instructions.contains("CASHBACK ORDER", ignoreCase = true)

fun isCashbackTransactionRecord(tx: DemoTransaction): Boolean =
  tx.isCashbackOrder ||
    tx.orderCode.startsWith("CBK-", ignoreCase = true) ||
    tx.title.contains("Cashback", ignoreCase = true)

enum class OrderHistoryTab(val label: String) {
  RECEIVED("Received"),
  PURCHASE("Purchase"),
}

enum class OrderHistoryFilter(val label: String) {
  ALL("All"),
  PENDING("Pending"),
  SUCCESS("Success"),
  FAILED("Failed"),
}

enum class OrderHistoryBadgeStatus(val pillLabel: String, val subLabel: String) {
  PENDING_NO_SCREENSHOT("Pending", "Screenshot Not Uploaded"),
  UNDER_REVIEW("Under Review", "Please Wait..."),
  SUCCESS("Success", "Completed"),
  FAILED("Failed", "No Charge");

  val filterGroup: OrderHistoryFilter
    get() =
      when (this) {
        PENDING_NO_SCREENSHOT,
        UNDER_REVIEW -> OrderHistoryFilter.PENDING
        SUCCESS -> OrderHistoryFilter.SUCCESS
        FAILED -> OrderHistoryFilter.FAILED
      }
}

data class OrderHistoryEntry(
  val id: String,
  val orderCode: String,
  val amountLabel: String,
  val amountInr: Double,
  val dateDdMmYyyy: String,
  val timeHhMm: String,
  val tab: OrderHistoryTab,
  val badgeStatus: OrderHistoryBadgeStatus,
  val hasScreenshot: Boolean,
  val isClickableOrder: Boolean,
  val createdAtEpochMs: Long,
  val currency: CurrencyType = CurrencyType.INR,
  val depositAmount: Double = amountInr,
  val paymentMethod: String = "",
  val network: UsdtNetwork? = null,
  val destinationAddress: String = "",
  val screenshotStatusLabel: String = if (hasScreenshot) "Uploaded" else "Not Uploaded",
)

enum class BuyOrderStatus(val label: String) {
  COMPLETED("Completed"),
  SUCCESS("Success"),
  FAILED("Failed"),
}

enum class BuyOrderStatusFilter(val label: String) {
  ALL("All Statuses"),
  COMPLETED("Completed"),
  SUCCESS("Success"),
  FAILED("Failed"),
}

data class BuyOrderRecord(
  val id: String,
  val orderCode: String,
  val paymentCode: String,
  val totalPriceInr: Double,
  val cashbackInr: Double,
  val totalGetInr: Double,
  val status: BuyOrderStatus,
  val createdAtLabel: String,
  val createdAtEpochMs: Long,
  val coinsEarned: Double = 0.0,
  val coinsReversed: Boolean = false,
)

data class TeamMember(
  val id: String,
  val name: String,
  val level: String,
  val totalDepositInr: Double,
  val commissionEarnedInr: Double,
  val joinedDate: String,
  val isActive: Boolean,
)

data class TeamStats(
  val myTotalCommissions: Double = 0.00,
  val commissionYesterday: Double = 0.00,
  val totalTeamMembers: Int = 0,
  val commissionToday: Double = 0.00,
  val totalTeamDeposit: Double = 0.00,
  val levelBCount: Int = 0,
  val levelBDeposit: Double = 0.00,
  val levelBCommission: Double = 0.00,
  val levelBRatePercent: Double = TEAM_B_COMMISSION_RATE_PERCENT,
  val levelCCount: Int = 0,
  val levelCDeposit: Double = 0.00,
  val levelCCommission: Double = 0.00,
  val levelCRatePercent: Double = 1.5,
)

data class CashbackOffer(
  val id: String,
  val title: String,
  val category: CashbackCategory,
  val orderAmountInr: Double,
  val cashbackPercent: Double,
  val rewardInr: Double,
  val maxQuantity: Int,
  val selectedQuantity: Int = 1,
  val isTopPick: Boolean = false,
  val isClaimed: Boolean = false,
)

data class ScoreRecord(
  val id: String,
  val title: String,
  val date: String,
  val monthTag: String,
  val reference: String,
  val pointsDelta: Double,
  val isRollOut: Boolean = false,
  val createdAtEpochMs: Long = 0L,
)

data class DemoMessage(
  val id: String,
  val title: String,
  val preview: String,
  val body: String,
  val timestamp: String,
  val category: String,
  val isUnread: Boolean,
)

data class TutorialItem(
  val id: String,
  val title: String,
  val subtitle: String,
  val date: String,
  val duration: String,
  val steps: List<String>,
)

enum class UpiProvider(
  val id: String,
  val displayName: String,
  val mark: String,
  val accentHex: Long,
  val isBusiness: Boolean = false,
) {
  PHONEPE(id = "PhonePe", displayName = "PhonePe", mark = "पे", accentHex = 0xFF5F259FL, isBusiness = false),
  NAVI(id = "Navi", displayName = "Navi", mark = "N", accentHex = 0xFF101044L, isBusiness = false),
  GOOGLE_PAY(id = "Google Pay", displayName = "Google Pay", mark = "G", accentHex = 0xFF4285F4L, isBusiness = false),
  MOBIKWIK(id = "MobiKwik", displayName = "MobiKwik", mark = "M", accentHex = 0xFF0876D1L, isBusiness = false),
  INDUSPAY(id = "IndusPay", displayName = "IndusPay", mark = "i", accentHex = 0xFFD9342BL, isBusiness = false),
  FREECHARGE(id = "Freecharge", displayName = "Freecharge", mark = "F", accentHex = 0xFFE36B1CL, isBusiness = false),
  MONEY_VIEW(id = "Money View", displayName = "Money View", mark = "MV", accentHex = 0xFF15803DL, isBusiness = false),
  PHONEPE_BUSINESS(
    id = "PhonePe Business",
    displayName = "PhonePe Business",
    mark = "पे",
    accentHex = 0xFF5F259FL,
    isBusiness = true,
  ),
  PAYTM_BUSINESS(
    id = "Paytm Business",
    displayName = "Paytm Business",
    mark = "P",
    accentHex = 0xFF002970L,
    isBusiness = true,
  ),
  GOOGLE_PAY_BUSINESS(
    id = "Google Pay Business",
    displayName = "Google Pay Business",
    mark = "G",
    accentHex = 0xFF1A73E8L,
    isBusiness = true,
  ),
}

enum class UpiVerificationStatus(val label: String) {
  NOT_VERIFIED("Not Verified"),
  PENDING("Pending"),
  VERIFIED("Verified"),
  FAILED("Failed"),
  REVERIFICATION_REQUIRED("Re-verification Required"),
  SERVICE_UNAVAILABLE("Service Unavailable"),
}

data class UpiAccount(
  val id: String,
  val provider: UpiProvider,
  val upiId: String,
  val isVerified: Boolean = false,
  val isEnabled: Boolean = true,
  val verifiedAtEpochMs: Long? = null,
  val verificationExpiresAtEpochMs: Long? = null,
  val verificationProvider: String = "",
  val verificationMessage: String = "",
  val verificationStatus: UpiVerificationStatus =
    if (isVerified) UpiVerificationStatus.VERIFIED else UpiVerificationStatus.NOT_VERIFIED,
) {
  fun isExpired(nowEpochMs: Long = System.currentTimeMillis()): Boolean =
    verificationExpiresAtEpochMs != null &&
      verificationExpiresAtEpochMs > 0L &&
      verificationExpiresAtEpochMs <= nowEpochMs

  fun resolvedVerificationStatus(nowEpochMs: Long = System.currentTimeMillis()): UpiVerificationStatus =
    when {
      isExpired(nowEpochMs) -> UpiVerificationStatus.REVERIFICATION_REQUIRED
      isVerified -> UpiVerificationStatus.VERIFIED
      verificationStatus == UpiVerificationStatus.VERIFIED -> UpiVerificationStatus.NOT_VERIFIED
      else -> verificationStatus
    }

  fun isActiveAndVerified(nowEpochMs: Long = System.currentTimeMillis()): Boolean =
    isEnabled && isVerified && !isExpired(nowEpochMs)
}

enum class WalletTxType(val label: String) {
  DEPOSIT("Pay In"),
  PAYOUT("Payout"),
}

data class WalletTransactionRecord(
  val id: String,
  val type: WalletTxType,
  val amount: Double,
  val status: TxStatus,
  val createdAt: String,
  val note: String = "",
  val createdAtEpochMs: Long = 0L,
)

private val UPI_ID_REGEX = Regex("^[\\w.-]+@[\\w.-]+$")

fun isValidUpiId(raw: String): Boolean = UPI_ID_REGEX.matches(raw.trim())

enum class WithdrawalMethodOption(
  val title: String,
  val isUsdt: Boolean,
  val isAutomatic: Boolean,
) {
  INR_AUTO("INR Automatic Withdrawal", isUsdt = false, isAutomatic = true),
  INR_MANUAL("INR Manual Withdrawal", isUsdt = false, isAutomatic = false),
  USDT_AUTO("USDT Automatic Withdrawal", isUsdt = true, isAutomatic = true),
  USDT_MANUAL("USDT Manual Withdrawal", isUsdt = true, isAutomatic = false),
}

enum class WithdrawalStatusStage(val label: String) {
  PENDING("Pending"),
  PROCESSING("Processing"),
  COMPLETED("Completed"),
  WITHDRAWAL_RECEIVED("Withdrawal Received"),
  FAILED("Failed"),
}

data class WithdrawalRecord(
  val id: String,
  val requestId: String,
  val mode: WithdrawalMethodOption,
  val currency: CurrencyType,
  val amount: Double,
  val amountInrEquivalent: Double,
  val destination: String,
  val usdtNetwork: UsdtNetwork? = null,
  val status: WithdrawalStatusStage,
  val statusMessage: String = "",
  val qualifyingBonusInr: Double = 0.0,
  val createdAt: String,
  val createdAtEpochMs: Long,
  val userId: String = "",
  val userName: String = "",
  val payoutWallet: String = "",
  val transactionId: String = "",
  val reviewedByAdminEmail: String? = null,
  val statusHistory: List<OrderStatusHistoryEntry> = emptyList(),
)

sealed class WithdrawalValidationResult {
  data object Valid : WithdrawalValidationResult()
  data class Invalid(val reason: String) : WithdrawalValidationResult()
}

fun isFirstDepositBonusEligible(totalDepositsInr: Double): Boolean =
  totalDepositsInr.isFinite() && totalDepositsInr >= FIRST_DEPOSIT_BONUS_THRESHOLD_INR

fun computeQualifyingFirstDepositBonus(totalDepositsInr: Double): Double =
  if (isFirstDepositBonusEligible(totalDepositsInr)) FIRST_DEPOSIT_BONUS_INR else 0.0

fun isValidUsdtWithdrawalAddress(rawAddress: String, network: UsdtNetwork): Boolean {
  val clean = rawAddress.trim()
  if (clean.isEmpty()) return false
  return when (network) {
    UsdtNetwork.TRON_TRC20 -> Regex("^T[1-9A-HJ-NP-Za-km-z]{25,40}$").matches(clean)
    UsdtNetwork.BSC_BEP20,
    UsdtNetwork.ETH_ERC20 -> Regex("^0x[0-9a-fA-F]{40}$").matches(clean)
    UsdtNetwork.TON -> Regex("^[A-Za-z0-9_-]{32,68}$").matches(clean)
  }
}

fun validateWithdrawalRequest(
  mode: WithdrawalMethodOption,
  amount: Double,
  destination: String,
  usdtNetwork: UsdtNetwork,
  availableBalanceInr: Double,
  eligibleVerifiedCashbackInr: Double,
): WithdrawalValidationResult {
  if (!amount.isFinite() || amount <= 0.0) {
    return WithdrawalValidationResult.Invalid("Enter a valid positive withdrawal amount.")
  }
  val cleanDest = destination.trim()
  return when (mode) {
    WithdrawalMethodOption.INR_AUTO -> {
      if (amount < WITHDRAWAL_INR_AUTO_MIN) {
        WithdrawalValidationResult.Invalid("Minimum INR Automatic Withdrawal is ₹1,000.")
      } else if (!isValidUpiId(cleanDest)) {
        WithdrawalValidationResult.Invalid("Enter a valid UPI ID (example: name@upi).")
      } else if (eligibleVerifiedCashbackInr + 1e-6 < amount) {
        WithdrawalValidationResult.Invalid(
          "Automatic withdrawal processes eligible verified cashback (available: ${formatIndianRupeesWhole(eligibleVerifiedCashbackInr)})."
        )
      } else if (availableBalanceInr + 1e-6 < amount) {
        WithdrawalValidationResult.Invalid("Insufficient available balance for this withdrawal.")
      } else {
        WithdrawalValidationResult.Valid
      }
    }
    WithdrawalMethodOption.INR_MANUAL -> {
      // Never require an additional deposit to release a user's own deposited funds.
      if (amount < WITHDRAWAL_INR_MANUAL_MIN) {
        WithdrawalValidationResult.Invalid("Minimum INR Manual Withdrawal is ₹500.")
      } else if (!isValidUpiId(cleanDest)) {
        WithdrawalValidationResult.Invalid("Enter a valid UPI ID (example: name@upi).")
      } else if (availableBalanceInr + 1e-6 < amount) {
        WithdrawalValidationResult.Invalid("Insufficient available balance for this withdrawal.")
      } else {
        WithdrawalValidationResult.Valid
      }
    }
    WithdrawalMethodOption.USDT_AUTO -> {
      val requiredInr = convertUsdtToInr(amount)
      if (amount < WITHDRAWAL_USDT_AUTO_MIN) {
        WithdrawalValidationResult.Invalid("Minimum USDT Automatic Withdrawal is $10.")
      } else if (amount > WITHDRAWAL_USDT_AUTO_MAX) {
        WithdrawalValidationResult.Invalid("Maximum USDT Automatic Withdrawal is $1,000.")
      } else if (!isValidUsdtWithdrawalAddress(cleanDest, usdtNetwork)) {
        WithdrawalValidationResult.Invalid(
          "Enter a valid ${usdtNetwork.shortName} wallet address."
        )
      } else if (availableBalanceInr + 1e-6 < requiredInr) {
        WithdrawalValidationResult.Invalid("Insufficient available balance for $amount USDT.")
      } else {
        WithdrawalValidationResult.Valid
      }
    }
    WithdrawalMethodOption.USDT_MANUAL -> {
      val requiredInr = convertUsdtToInr(amount)
      if (amount < WITHDRAWAL_USDT_MANUAL_MIN) {
        WithdrawalValidationResult.Invalid("Minimum USDT Manual Withdrawal is $30.")
      } else if (cleanDest.isEmpty() || !isValidUsdtWithdrawalAddress(cleanDest, usdtNetwork)) {
        WithdrawalValidationResult.Invalid(
          "Valid ${usdtNetwork.shortName} wallet address is required for USDT Manual Withdrawal."
        )
      } else if (availableBalanceInr + 1e-6 < requiredInr) {
        WithdrawalValidationResult.Invalid("Insufficient available balance for $amount USDT.")
      } else {
        WithdrawalValidationResult.Valid
      }
    }
  }
}

data class RealBankAccount(
  val holderName: String,
  val accountNumber: String,
  val ifscCode: String,
  val bankName: String = resolveDefaultBankName(payeeName = holderName, ifscCode = ifscCode),
)

val REAL_BANK_ACCOUNTS: List<RealBankAccount> =
  listOf(
    RealBankAccount(
      holderName = "Pragesh Anuragi",
      accountNumber = "4797000100100506",
      ifscCode = "PUNB0479700",
      bankName = "Punjab National Bank",
    ),
    RealBankAccount(
      holderName = "Mr Pradeep",
      accountNumber = "95400100000649",
      ifscCode = "BARB0BUPG8X",
      bankName = "Uttar Pradesh Gramin Bank",
    ),
    RealBankAccount(
      holderName = "Prince",
      accountNumber = "251511010000445",
      ifscCode = "BKIDOARYAGB",
      bankName = "Aryavart Bank",
    ),
  )

fun getAssignedBankAccountForOrderIndex(orderIndexZeroBased: Int): RealBankAccount {
  val size = REAL_BANK_ACCOUNTS.size
  val safeIndex = ((orderIndexZeroBased % size) + size) % size
  return REAL_BANK_ACCOUNTS[safeIndex]
}

fun isLegacyDemoBankAccount(
  payeeAccount: String,
  payeeName: String,
  ifscCode: String,
): Boolean {
  val acc = payeeAccount.trim()
  val name = payeeName.trim()
  val ifsc = ifscCode.trim()
  return acc == "ESCROW-DESK-0042" ||
    acc == "CBK-DESK-0091" ||
    name == "PNP Escrow Merchant Desk" ||
    name == "PNP Cashback Desk" ||
    ifsc == "PNPP0000001" ||
    ifsc == "PNPP0000002"
}

data class PaymentSectionGroup(
  val name: String,
  val amounts: List<Double>,
)

data class PaymentSectionOrder(
  val id: String,
  val sectionName: String,
  val amount: Double,
  val quantity: Int,
  val cashback: Double,
  val finalAmount: Double,
  val orderIndex: Int = 0,
  val assignedBankAccount: RealBankAccount = getAssignedBankAccountForOrderIndex(orderIndex),
)

const val ORDER_LIST_MIN_AMOUNT_INR = 1000.0
const val ORDER_LIST_MAX_AMOUNT_INR = 3500.0
const val ORDER_LIST_COUNT = 3

val PAYMENT_SECTION_GROUPS: List<PaymentSectionGroup> =
  listOf(
    PaymentSectionGroup(
      name = "1000-3500",
      amounts = listOf(1000.0, 2000.0, 3500.0),
    ),
  )

fun getPaymentSectionOrders(tabIndex: Int): List<PaymentSectionOrder> {
  val safeIndex = tabIndex.coerceIn(0, PAYMENT_SECTION_GROUPS.lastIndex)
  val section = PAYMENT_SECTION_GROUPS[safeIndex]
  return section.amounts.take(ORDER_LIST_COUNT).mapIndexed { i, amount ->
    val cashback = calculateCashbackReward(amount)
    val finalAmount = round((amount + cashback) * 100.0) / 100.0
    PaymentSectionOrder(
      id = "$safeIndex-$i",
      sectionName = section.name,
      amount = amount,
      quantity = 10 + ((i * 7 + safeIndex * 11) % 35),
      cashback = cashback,
      finalAmount = finalAmount,
      orderIndex = i,
      assignedBankAccount = getAssignedBankAccountForOrderIndex(i),
    )
  }
}

fun getAssignedBankAccountForPaymentOrder(paymentOrder: PaymentSectionOrder): RealBankAccount {
  val parsedIndexFromId = paymentOrder.id.substringAfter('-', missingDelimiterValue = "").toIntOrNull()
  val presetAmounts = PAYMENT_SECTION_GROUPS.firstOrNull()?.amounts.orEmpty()
  val indexByAmount = presetAmounts.indexOfFirst { kotlin.math.abs(it - paymentOrder.amount) < 0.01 }
  val resolvedIndex =
    when {
      parsedIndexFromId != null && parsedIndexFromId >= 0 -> parsedIndexFromId
      paymentOrder.orderIndex >= 0 && indexByAmount < 0 -> paymentOrder.orderIndex
      indexByAmount >= 0 -> indexByAmount
      else -> paymentOrder.orderIndex.coerceAtLeast(0)
    }
  return getAssignedBankAccountForOrderIndex(resolvedIndex)
}

fun getAssignedBankAccountForOrderAmount(
  amountInr: Double,
  fallbackIndex: Int = 0,
): RealBankAccount {
  val presetAmounts = PAYMENT_SECTION_GROUPS.firstOrNull()?.amounts.orEmpty()
  val indexByAmount = presetAmounts.indexOfFirst { kotlin.math.abs(it - amountInr) < 0.01 }
  val resolvedIndex = if (indexByAmount >= 0) indexByAmount else fallbackIndex.coerceAtLeast(0)
  return getAssignedBankAccountForOrderIndex(resolvedIndex)
}

data class PnpUiState(
  val isAuthenticated: Boolean = false,
  val activeUserId: String = "",
  val accountRole: AccountRole = AccountRole.USER,
  val registeredMobile: String = "",
  val isSmsOtpConfigured: Boolean = false,
  val otpTargetMobile: String? = null,
  val otpPurpose: String? = null,
  val otpExpiresInSeconds: Long = 0L,
  val otpResendCooldownSeconds: Long = 0L,
  val otpStatusMessage: String? = null,
  val autoVerifiedOtpCode: String? = null,
  val isPhoneAutoVerified: Boolean = false,
  val forgotPasswordResetToken: String? = null,
  val forgotPasswordVerifiedMobile: String? = null,
  val loginPuzzle: MathPuzzle = generateEasyMathPuzzle(),
  val registerPuzzle: MathPuzzle = generateEasyMathPuzzle(),
  val forgotPasswordPuzzle: MathPuzzle = generateEasyMathPuzzle(),
  val profile: UserProfile = UserProfile(),
  val previewBalanceInr: Double = 0.00,
  val previewBalanceUsdt: Double = 0.00,
  val previewRewardInr: Double = 0.00,
  val actualPayableRewardInr: Double = 0.00,
  val previewPendingInr: Double = 0.00,
  val accountFrozen: Boolean = false,
  val currentScore: Double = 0.00,
  val redeemedPoints: Double = 0.00,
  val coins: Double = 0.00,
  val redeemedCoins: Double = 0.00,
  val totalDepositsInr: Double = 0.00,
  val totalRedemptionsInr: Double = 0.00,
  val totalPurchasesInr: Double = 0.00,
  val registrationBonusAwarded: Boolean = false,
  val statsBaselineEpochMs: Long = 0L,
  val scoreTier: String = "Tier A (1 pt = ₹1.00)",
  val scoreConversionRate: Double = 1.0,
  val preferredCurrency: CurrencyType = CurrencyType.INR,
  val preferredLanguage: AppLanguage = AppLanguage.ENGLISH,
  val banners: List<PromoBanner> = emptyList(),
  val transactions: List<DemoTransaction> = emptyList(),
  val orders: List<DemoOrder> = emptyList(),
  val buyOrders: List<BuyOrderRecord> = emptyList(),
  val activeOrderIndex: Int = 0,
  val teamStats: TeamStats = TeamStats(),
  val teamMembers: List<TeamMember> = emptyList(),
  val cashbackOffers: List<CashbackOffer> = emptyList(),
  val scoreHistory: List<ScoreRecord> = emptyList(),
  val messages: List<DemoMessage> = emptyList(),
  val tutorials: List<TutorialItem> = emptyList(),
  val selectedUsdtNetwork: UsdtNetwork = UsdtNetwork.BSC_BEP20,
  val selectedUsdtDepositId: String? = null,
  val usdtDeposits: List<UsdtDepositRecord> = emptyList(),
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
  val isWalletBackendConfigured: Boolean = false,
  val lifetimeAddingInr: Double = 0.0,
  val dailyAddingInr: Double = 0.0,
  val claimedLifetimeRewards: Set<String> = emptySet(),
  val claimedDailyReward: Boolean = false,
  val upiAccounts: List<UpiAccount> = emptyList(),
  val usdtWallets: List<UserUsdtWallet> = emptyList(),
  val walletTransactions: List<WalletTransactionRecord> = emptyList(),
  val withdrawalRequests: List<WithdrawalRecord> = emptyList(),
  val selectedPaymentOrderIds: Set<String> = emptySet(),
  val isLoading: Boolean = false,
  val loadingMessage: String = "",
  val referredByUserId: String = "",
  val referredByCode: String = "",
  val adminEmail: String? = null,
  val pendingReferralAttribution: PendingReferralAttribution? = null,
  val showReferralLandingOnOpen: Boolean = false,
  val referralRecords: List<ReferralRecord> = emptyList(),
  val allReferralRecordsForAdmin: List<ReferralRecord> = emptyList(),
  val referralBonusTransactions: List<ReferralBonusTransaction> = emptyList(),
  val processedReferralBonusIds: Set<String> = emptySet(),
  val rewardHistory: List<RewardHistoryRecord> = emptyList(),
  val allRewardHistoryForAdmin: List<RewardHistoryRecord> = emptyList(),
  val orderRecords: Map<String, AdminOrderSearchResult> = emptyMap(),
  val adminWithdrawalsAll: List<WithdrawalRecord> = emptyList(),
  val bankAccounts: List<UserBankAccount> = emptyList(),
  val upiDetails: List<UserUpiDetail> = emptyList(),
  val depositRequests: List<DepositRequest> = emptyList(),
  val managedWithdrawals: List<ManagedWithdrawalRequest> = emptyList(),
  val publicOrders: List<PublicOrder> = emptyList(),
  val orderPaymentTransactions: List<OrderPaymentTransaction> = emptyList(),
  val walletLedger: List<WalletLedgerEntry> = emptyList(),
  val appConfiguration: AppConfiguration = AppConfiguration(),
  val adminApprovals: List<AdminApprovalRecord> = emptyList(),
  val auditLogs: List<AuditLogEntry> = emptyList(),
  val paymentProviderEvents: List<PaymentProviderEvent> = emptyList(),
  val userDirectory: List<PlatformUserDirectoryEntry> = emptyList(),
  val customBankNames: List<String> = emptyList(),
  val isOnline: Boolean = true,
  val authLoading: Boolean = false,
  val authErrorMessage: String? = null,
  val otpSendingInProgress: Boolean = false,
) {
  val activeOrder: DemoOrder?
    get() = orders.getOrNull(activeOrderIndex) ?: orders.firstOrNull()

  val unreadMessageCount: Int
    get() = messages.count { it.isUnread }

  val taskRewards: TaskRewardsData
    get() =
      getTaskRewards(
        lifetimeTotal = lifetimeAddingInr,
        dailyTotal = dailyAddingInr,
        claimedLifetime = claimedLifetimeRewards,
        claimedDaily = claimedDailyReward,
      )

  val isReferralAdminAuthorized: Boolean
    get() = com.example.model.isReferralAdminAuthorized(accountRole, adminEmail)

  val isOwnerAdmin: Boolean
    get() = com.example.model.isOwnerAdminAuthorized(accountRole, adminEmail)
}

const val OFFLINE_ERROR_MESSAGE = "Internet connection required. Please connect to the internet and try again."

const val REFERRAL_BONUS_INR = 400.0
const val REFERRAL_DEPOSIT_TARGET_INR = 10000.0
const val PUBLIC_INVITATION_LINK = "https://pnp-pay.vercel.app/"
const val REFERRAL_INVITE_BASE_URL = "https://pnp-pay.vercel.app"
const val REFERRAL_CUSTOM_SCHEME_BASE = "pnppay://invite"
const val REFERRAL_APK_DOWNLOAD_URL = ""
const val PRIMARY_ADMIN_EMAIL = "elonemqx01@gmail.com"

enum class ReferralStatus(val label: String) {
  LINK_OPENED("Link Opened"),
  APK_DOWNLOADED("APK Downloaded"),
  REGISTERED("Registered"),
  PENDING_QUALIFICATION("Pending Qualification"),
  QUALIFIED("Qualified"),
  BONUS_CREDITED("Bonus Credited"),
  REJECTED("Rejected"),
}

enum class ReferralAttributionSource(val label: String) {
  APP_LINK("Android App Link"),
  CUSTOM_SCHEME("Deep Link"),
  INSTALL_REFERRER("Install Referrer"),
  MANUAL_CODE("Manual Code"),
}

enum class AdminReferralFilter(val label: String) {
  ALL("All"),
  PENDING("Pending"),
  QUALIFIED("Qualified"),
  BONUS_CREDITED("Bonus Credited"),
  REJECTED("Rejected"),
  SUSPICIOUS("Suspicious"),
}

data class PendingReferralAttribution(
  val referralCode: String,
  val source: ReferralAttributionSource = ReferralAttributionSource.APP_LINK,
  val capturedAtEpochMs: Long = 0L,
  val apkDownloaded: Boolean = false,
  val rawUri: String = "",
)

data class ReferralReviewHistoryEntry(
  val action: String,
  val actorEmail: String = "",
  val note: String = "",
  val timestampLabel: String = "",
  val timestampEpochMs: Long = 0L,
)

data class ReferralRecord(
  val referralId: String,
  val referrerUserId: String,
  val referrerCode: String,
  val referrerName: String = "",
  val referrerNormalizedMobile: String = "",
  val referredUserId: String,
  val referredDisplayName: String,
  val referredNormalizedMobile: String = "",
  val referralDate: String,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long,
  val referralType: String = "Deposit Qualification (₹10,000 -> ₹400)",
  val status: ReferralStatus = ReferralStatus.PENDING_QUALIFICATION,
  val verifiedCumulativeDepositInr: Double = 0.0,
  val targetDepositInr: Double = REFERRAL_DEPOSIT_TARGET_INR,
  val creditedDepositTxIds: Set<String> = emptySet(),
  val bonusAmountInr: Double = REFERRAL_BONUS_INR,
  val bonusCredited: Boolean = false,
  val bonusTransactionId: String? = null,
  val bonusCreditedAtEpochMs: Long? = null,
  val attributionSource: ReferralAttributionSource = ReferralAttributionSource.MANUAL_CODE,
  val apkDownloaded: Boolean = false,
  val suspiciousFlag: Boolean = false,
  val suspiciousReason: String = "",
  val complianceVerified: Boolean = true,
  val reviewedByAdminId: String? = null,
  val rejectionReason: String = "",
  val reviewHistory: List<ReferralReviewHistoryEntry> = emptyList(),
) {
  val remainingDepositInr: Double
    get() = computeReferralRemainingDepositInr(verifiedCumulativeDepositInr, targetDepositInr)

  val progressFraction: Float
    get() =
      if (targetDepositInr <= 0.0) 1f
      else (verifiedCumulativeDepositInr / targetDepositInr).toFloat().coerceIn(0f, 1f)
}

data class ReferralBonusTransaction(
  val bonusTxId: String,
  val referralId: String,
  val referrerUserId: String,
  val referredUserId: String,
  val amountInr: Double = REFERRAL_BONUS_INR,
  val amountUsdt: Double = convertInrToUsdt(REFERRAL_BONUS_INR),
  val walletTransactionId: String = "",
  val createdAt: String,
  val createdAtEpochMs: Long,
  val status: TxStatus = TxStatus.SUCCESS,
  val note: String = "",
)

fun normalizeReferralCode(raw: String): String =
  raw.trim().uppercase(Locale.US).replace(Regex("\\s+"), "")

fun normalizeInvitationLink(@Suppress("UNUSED_PARAMETER") rawLink: String? = null): String =
  PUBLIC_INVITATION_LINK

fun buildReferralLink(@Suppress("UNUSED_PARAMETER") codeOrUserId: String): String =
  PUBLIC_INVITATION_LINK

fun computeReferralRemainingDepositInr(
  cumulativeVerifiedInr: Double,
  targetInr: Double = REFERRAL_DEPOSIT_TARGET_INR,
): Double {
  val safeCum = if (cumulativeVerifiedInr.isFinite()) cumulativeVerifiedInr.coerceAtLeast(0.0) else 0.0
  val remaining = (targetInr - safeCum).coerceAtLeast(0.0)
  return round(remaining * 100.0) / 100.0
}

fun isReferralAdminAuthorized(role: AccountRole, email: String?): Boolean {
  if (role == AccountRole.ADMIN || role == AccountRole.OWNER) return true
  val cleanEmail = email?.trim()?.lowercase(Locale.US).orEmpty()
  return cleanEmail.isNotEmpty() && cleanEmail == PRIMARY_ADMIN_EMAIL
}

fun isOwnerAdminAuthorized(role: AccountRole, email: String?): Boolean {
  if (role == AccountRole.OWNER) return true
  val cleanEmail = email?.trim()?.lowercase(Locale.US).orEmpty()
  return cleanEmail.isNotEmpty() && cleanEmail == PRIMARY_ADMIN_EMAIL
}

data class StatisticsTrendSeries(
  val labels: List<String>,
  val values: List<Float>,
)

fun parseRecordTimestampEpochMs(epochMs: Long, dateLabel: String): Long {
  if (epochMs > 0L) return epochMs
  val trimmed = dateLabel.trim()
  if (trimmed.isEmpty()) return 0L
  val patterns = listOf("yyyy-MM-dd HH:mm", "yyyy-MM-dd")
  for (pattern in patterns) {
    val parsed =
      runCatching {
        SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(trimmed)?.time
      }.getOrNull()
    if (parsed != null) return parsed
  }
  return 0L
}

private fun isPostBaselineSuccessTx(tx: DemoTransaction, statsBaselineEpochMs: Long): Boolean {
  if (tx.status != TxStatus.SUCCESS) return false
  if (tx.id in LEGACY_SEEDED_TX_IDS) return false
  val ts = parseRecordTimestampEpochMs(tx.createdAtEpochMs, tx.date)
  if (statsBaselineEpochMs > 0L && ts > 0L && ts < statsBaselineEpochMs) return false
  return true
}

fun computeReceiveVolumeInr(
  transactions: List<DemoTransaction>,
  statsBaselineEpochMs: Long,
): Double =
  round(
    transactions
      .filter { it.tab == TransactionTab.RECEIVE && isPostBaselineSuccessTx(it, statsBaselineEpochMs) }
      .sumOf { tx -> if (tx.currency == CurrencyType.USDT) convertUsdtToInr(tx.amount) else tx.amount } *
      100.0
  ) / 100.0

fun computePurchaseVolumeInr(
  transactions: List<DemoTransaction>,
  statsBaselineEpochMs: Long,
): Double =
  round(
    transactions
      .filter { it.tab == TransactionTab.PURCHASE && isPostBaselineSuccessTx(it, statsBaselineEpochMs) }
      .sumOf { tx -> if (tx.currency == CurrencyType.USDT) convertUsdtToInr(tx.amount) else tx.amount } *
      100.0
  ) / 100.0

fun buildStatisticsTrendSeries(
  transactions: List<DemoTransaction>,
  statsBaselineEpochMs: Long,
  monthly: Boolean,
  nowEpochMs: Long = System.currentTimeMillis(),
): StatisticsTrendSeries {
  val qualifying =
    transactions.mapNotNull { tx ->
      if (!isPostBaselineSuccessTx(tx, statsBaselineEpochMs)) return@mapNotNull null
      val ts = parseRecordTimestampEpochMs(tx.createdAtEpochMs, tx.date).takeIf { it > 0L } ?: return@mapNotNull null
      val inrValue = if (tx.currency == CurrencyType.USDT) convertUsdtToInr(tx.amount) else tx.amount
      ts to inrValue
    }

  if (monthly) {
    val cal = Calendar.getInstance().apply { timeInMillis = nowEpochMs }
    val monthFmt = SimpleDateFormat("MMM", Locale.US)
    val buckets = ArrayList<Pair<Int, Int>>(6)
    val labels = ArrayList<String>(6)
    cal.add(Calendar.MONTH, -5)
    repeat(6) {
      buckets.add(cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH))
      labels.add(monthFmt.format(cal.time))
      cal.add(Calendar.MONTH, 1)
    }
    val sums = FloatArray(6)
    qualifying.forEach { (ts, inrVal) ->
      val txCal = Calendar.getInstance().apply { timeInMillis = ts }
      val key = txCal.get(Calendar.YEAR) to txCal.get(Calendar.MONTH)
      val idx = buckets.indexOf(key)
      if (idx >= 0) {
        sums[idx] += inrVal.toFloat()
      }
    }
    return StatisticsTrendSeries(labels = labels, values = sums.toList())
  } else {
    val cal = Calendar.getInstance().apply { timeInMillis = nowEpochMs }
    val dayFmt = SimpleDateFormat("EEE", Locale.US)
    val buckets = ArrayList<Pair<Int, Int>>(7)
    val labels = ArrayList<String>(7)
    cal.add(Calendar.DAY_OF_YEAR, -6)
    repeat(7) {
      buckets.add(cal.get(Calendar.YEAR) to cal.get(Calendar.DAY_OF_YEAR))
      labels.add(dayFmt.format(cal.time))
      cal.add(Calendar.DAY_OF_YEAR, 1)
    }
    val sums = FloatArray(7)
    qualifying.forEach { (ts, inrVal) ->
      val txCal = Calendar.getInstance().apply { timeInMillis = ts }
      val key = txCal.get(Calendar.YEAR) to txCal.get(Calendar.DAY_OF_YEAR)
      val idx = buckets.indexOf(key)
      if (idx >= 0) {
        sums[idx] += inrVal.toFloat()
      }
    }
    return StatisticsTrendSeries(labels = labels, values = sums.toList())
  }
}

fun formatDateDdMmYyyy(epochMs: Long, rawDate: String): String {
  val ts = parseRecordTimestampEpochMs(epochMs, rawDate)
  if (ts > 0L) {
    return SimpleDateFormat("dd-MM-yyyy", Locale.US).format(java.util.Date(ts))
  }
  val clean = rawDate.trim().take(10)
  return if (clean.length == 10 && clean[4] == '-' && clean[7] == '-') {
    "${clean.substring(8, 10)}-${clean.substring(5, 7)}-${clean.substring(0, 4)}"
  } else {
    clean.ifBlank { "--" }
  }
}

fun formatTimeHhMm(epochMs: Long, rawDate: String): String {
  val ts = parseRecordTimestampEpochMs(epochMs, rawDate)
  if (ts > 0L) {
    return SimpleDateFormat("HH:mm", Locale.US).format(java.util.Date(ts))
  }
  val parts = rawDate.trim().split(" ")
  return parts.getOrNull(1)?.take(5) ?: "--:--"
}

fun buildOrderHistoryEntries(
  orders: List<DemoOrder>,
  transactions: List<DemoTransaction>,
  usdtDeposits: List<UsdtDepositRecord>,
  buyOrders: List<BuyOrderRecord> = emptyList(),
): List<OrderHistoryEntry> {
  val entries = ArrayList<OrderHistoryEntry>()
  val seenCodes = LinkedHashSet<String>()

  // 1. Live Orders (excludes Cashback orders; includes orders with NO payment screenshot uploaded)
  orders.forEach { ord ->
    if (isCashbackOrderRecord(ord)) return@forEach
    val code = ord.orderCode.trim()
    if (code.isNotEmpty()) seenCodes.add(code)
    val hasScreenshot = !ord.voucherUri.isNullOrBlank() || ord.hasSampleVoucher
    val badge =
      when (ord.status) {
        OrderStatus.AWAITING_PAYMENT ->
          if (hasScreenshot) OrderHistoryBadgeStatus.UNDER_REVIEW
          else OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT
        OrderStatus.PENDING_REVIEW -> OrderHistoryBadgeStatus.UNDER_REVIEW
        OrderStatus.COMPLETED -> OrderHistoryBadgeStatus.SUCCESS
        OrderStatus.CANCELLED -> OrderHistoryBadgeStatus.FAILED
      }
    val isOpenable =
      badge == OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT ||
        badge == OrderHistoryBadgeStatus.UNDER_REVIEW
    val tab =
      if (ord.orderCode.startsWith("RCV-", ignoreCase = true) ||
        ord.paymentType.contains("Payout Verification", ignoreCase = true)
      ) {
        OrderHistoryTab.RECEIVED
      } else {
        OrderHistoryTab.PURCHASE
      }
    val ts = parseRecordTimestampEpochMs(ord.createdAtEpochMs, ord.createdAt)
    entries.add(
      OrderHistoryEntry(
        id = "ord-$code",
        orderCode = code,
        amountLabel = formatIndianRupeesWhole(ord.inrAmount),
        amountInr = ord.inrAmount,
        dateDdMmYyyy = formatDateDdMmYyyy(ord.createdAtEpochMs, ord.createdAt),
        timeHhMm = formatTimeHhMm(ord.createdAtEpochMs, ord.createdAt),
        tab = tab,
        badgeStatus = badge,
        hasScreenshot = hasScreenshot,
        isClickableOrder = isOpenable,
        createdAtEpochMs = ts,
        currency = CurrencyType.INR,
        depositAmount = ord.inrAmount,
        paymentMethod = ord.paymentType,
        network = null,
        destinationAddress = ord.payoutUpi.ifBlank { ord.payeeAccount },
        screenshotStatusLabel = if (hasScreenshot) "Uploaded" else "Not Uploaded",
      )
    )
  }

  // 2. USDT Deposit Orders (Received History; includes unpaid/no-screenshot orders)
  usdtDeposits.forEach { dep ->
    val code = dep.orderCode.ifBlank { dep.id }
    if (code in seenCodes) return@forEach
    seenCodes.add(code)
    val hasScreenshot = !dep.screenshotUri.isNullOrBlank()
    val badge =
      when (dep.resolvedStage()) {
        UsdtDepositStage.APPROVED -> OrderHistoryBadgeStatus.SUCCESS
        UsdtDepositStage.REJECTED,
        UsdtDepositStage.FAILED -> OrderHistoryBadgeStatus.FAILED
        UsdtDepositStage.AWAITING_PAYMENT -> OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT
        UsdtDepositStage.PENDING ->
          if (hasScreenshot) OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT
          else OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT
        UsdtDepositStage.UNDER_REVIEW -> OrderHistoryBadgeStatus.UNDER_REVIEW
      }
    val isOpenableUsdt =
      badge == OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT ||
        badge == OrderHistoryBadgeStatus.UNDER_REVIEW
    val usdtDisplayAmount = dep.verifiedAmountUsdt ?: dep.requestedAmountUsdt
    val convertedInr = convertUsdtToInr(usdtDisplayAmount)
    val ts = parseRecordTimestampEpochMs(dep.createdAtEpochMs, dep.createdAt)
    val destAddr = dep.recipientAddress.ifBlank { dep.network.walletAddress }
    entries.add(
      OrderHistoryEntry(
        id = "usdt-${dep.id}",
        orderCode = code,
        amountLabel = "${formatIndianRupeesWhole(convertedInr)} (${String.format("%.2f", dep.requestedAmountUsdt)} USDT)",
        amountInr = convertedInr,
        dateDdMmYyyy = formatDateDdMmYyyy(dep.createdAtEpochMs, dep.createdAt),
        timeHhMm = formatTimeHhMm(dep.createdAtEpochMs, dep.createdAt),
        tab = OrderHistoryTab.RECEIVED,
        badgeStatus = badge,
        hasScreenshot = hasScreenshot,
        isClickableOrder = isOpenableUsdt,
        createdAtEpochMs = ts,
        currency = CurrencyType.USDT,
        depositAmount = usdtDisplayAmount,
        paymentMethod = "USDT (${dep.network.shortName})",
        network = dep.network,
        destinationAddress = destAddr,
        screenshotStatusLabel = if (hasScreenshot) "Uploaded" else "Not Uploaded",
      )
    )
  }

  // 3. Buy Orders (Purchase History; never cashback)
  buyOrders.forEach { buy ->
    val code = buy.orderCode.trim()
    if (code in seenCodes) return@forEach
    seenCodes.add(code)
    val badge =
      when (buy.status) {
        BuyOrderStatus.COMPLETED,
        BuyOrderStatus.SUCCESS -> OrderHistoryBadgeStatus.SUCCESS
        BuyOrderStatus.FAILED -> OrderHistoryBadgeStatus.FAILED
      }
    val ts = parseRecordTimestampEpochMs(buy.createdAtEpochMs, buy.createdAtLabel)
    entries.add(
      OrderHistoryEntry(
        id = "buy-${buy.id}",
        orderCode = code,
        amountLabel = formatIndianRupeesWhole(buy.totalPriceInr),
        amountInr = buy.totalPriceInr,
        dateDdMmYyyy = formatDateDdMmYyyy(buy.createdAtEpochMs, buy.createdAtLabel),
        timeHhMm = formatTimeHhMm(buy.createdAtEpochMs, buy.createdAtLabel),
        tab = OrderHistoryTab.PURCHASE,
        badgeStatus = badge,
        hasScreenshot = true,
        isClickableOrder = false,
        createdAtEpochMs = ts,
        currency = CurrencyType.INR,
        depositAmount = buy.totalPriceInr,
        paymentMethod = buy.paymentCode,
        network = null,
        destinationAddress = "",
        screenshotStatusLabel = "Uploaded",
      )
    )
  }

  // 4. Ledger Transactions (excluding cashback & duplicates)
  transactions.forEach { tx ->
    if (isCashbackTransactionRecord(tx)) return@forEach
    val code = tx.orderCode.ifBlank { tx.id }
    if (code in seenCodes) return@forEach
    seenCodes.add(code)
    val badge =
      when (tx.status) {
        TxStatus.SUCCESS -> OrderHistoryBadgeStatus.SUCCESS
        TxStatus.FAILED -> OrderHistoryBadgeStatus.FAILED
        TxStatus.PENDING ->
          if (tx.title.contains("Awaiting Receipt", ignoreCase = true) ||
            tx.title.contains("Slot Payment", ignoreCase = true)
          ) {
            OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT
          } else {
            OrderHistoryBadgeStatus.UNDER_REVIEW
          }
      }
    val inrAmt = if (tx.currency == CurrencyType.USDT) convertUsdtToInr(tx.amount) else tx.amount
    val amountLabel =
      if (tx.currency == CurrencyType.USDT) "${String.format("%.2f", tx.amount)} USDT"
      else formatIndianRupeesWhole(tx.amount)
    val ts = parseRecordTimestampEpochMs(tx.createdAtEpochMs, tx.date)
    entries.add(
      OrderHistoryEntry(
        id = "tx-${tx.id}",
        orderCode = code,
        amountLabel = amountLabel,
        amountInr = inrAmt,
        dateDdMmYyyy = formatDateDdMmYyyy(tx.createdAtEpochMs, tx.date),
        timeHhMm = formatTimeHhMm(tx.createdAtEpochMs, tx.date),
        tab = if (tx.tab == TransactionTab.RECEIVE) OrderHistoryTab.RECEIVED else OrderHistoryTab.PURCHASE,
        badgeStatus = badge,
        hasScreenshot = badge != OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT,
        isClickableOrder = false,
        createdAtEpochMs = ts,
        currency = tx.currency,
        depositAmount = tx.amount,
        paymentMethod = tx.title,
        network = null,
        destinationAddress = "",
        screenshotStatusLabel = if (badge != OrderHistoryBadgeStatus.PENDING_NO_SCREENSHOT) "Uploaded" else "Not Uploaded",
      )
    )
  }

  return entries.sortedByDescending { it.createdAtEpochMs }
}

fun resolveVerifiedUserPayoutDetails(
  state: PnpUiState,
  nowMs: Long = System.currentTimeMillis(),
): Triple<String, String, String> {
  val activeUid = state.activeUserId.ifBlank { state.profile.userId }
  val ownVerifiedBanks =
    state.bankAccounts.filter {
      activeUid.isNotBlank() &&
        it.userId == activeUid &&
        it.verificationStatus == BankAccountVerificationStatus.VERIFIED
    }
  val primaryBank = ownVerifiedBanks.firstOrNull { it.isPrimary } ?: ownVerifiedBanks.firstOrNull()
  val cleanProfileAccount =
    state.profile.payoutAccount.trim().takeIf { acc ->
      acc.isNotBlank() && !acc.startsWith("ACCT-", ignoreCase = true)
    }.orEmpty()
  val resolvedPayoutAccount =
    primaryBank?.accountNumber?.trim()?.takeIf { it.isNotEmpty() } ?: cleanProfileAccount

  val activeUpiAccount =
    state.upiAccounts.firstOrNull {
      it.isActiveAndVerified(nowMs) && sanitizeOrderUpiId(it.upiId).isNotEmpty()
    }
  val activeUpiDetail =
    state.upiDetails.firstOrNull {
      activeUid.isNotBlank() &&
        it.userId == activeUid &&
        it.isActiveAndVerified(nowMs) &&
        sanitizeOrderUpiId(it.upiId).isNotEmpty()
    }
  val hasAnyUpiRecords =
    state.upiAccounts.isNotEmpty() ||
      (activeUid.isNotBlank() && state.upiDetails.any { it.userId == activeUid })
  val cleanProfileUpi =
    state.profile.payoutUpi.trim().takeIf { upi ->
      upi.isNotBlank() && !upi.endsWith("@pnpupi", ignoreCase = true)
    }.orEmpty()
  val resolvedPayoutUpi =
    activeUpiAccount?.upiId
      ?: activeUpiDetail?.upiId
      ?: if (!hasAnyUpiRecords) cleanProfileUpi else ""

  val cleanProfileWallet =
    state.profile.payoutWallet.trim().takeIf { w ->
      w.isNotBlank() && !w.equals("PNP Non-Custodial Wallet", ignoreCase = true)
    }.orEmpty()
  val resolvedPayoutWallet =
    activeUpiAccount?.provider?.displayName
      ?: activeUpiDetail?.providerName?.takeIf { it.isNotBlank() }
      ?: primaryBank?.bankName?.takeIf { it.isNotBlank() }
      ?: cleanProfileWallet

  return Triple(resolvedPayoutWallet, resolvedPayoutAccount, resolvedPayoutUpi)
}

private fun transactionStatusPriority(status: TxStatus): Int =
  when (status) {
    TxStatus.SUCCESS,
    TxStatus.FAILED -> 2
    TxStatus.PENDING -> 1
  }

fun transactionEffectiveEpochMs(tx: DemoTransaction): Long =
  maxOf(tx.updatedAtEpochMs, parseRecordTimestampEpochMs(tx.createdAtEpochMs, tx.date))

fun deduplicateTransactionsByOrderCode(
  transactions: List<DemoTransaction>,
): List<DemoTransaction> {
  if (transactions.size <= 1) return transactions
  val bestByKey = LinkedHashMap<String, Pair<Int, DemoTransaction>>()
  transactions.forEachIndexed { index, tx ->
    val normCode = tx.orderCode.trim().uppercase(Locale.US)
    val key = if (normCode.isNotEmpty()) "ORD:$normCode" else "ID:${tx.id.trim()}"
    val existing = bestByKey[key]
    if (existing == null) {
      bestByKey[key] = index to tx
    } else {
      val prev = existing.second
      val curTs = transactionEffectiveEpochMs(tx)
      val prevTs = transactionEffectiveEpochMs(prev)
      val replace =
        when {
          curTs > prevTs -> true
          curTs < prevTs -> false
          transactionStatusPriority(tx.status) > transactionStatusPriority(prev.status) -> true
          transactionStatusPriority(tx.status) < transactionStatusPriority(prev.status) -> false
          else -> index < existing.first
        }
      if (replace) {
        bestByKey[key] = index to tx
      }
    }
  }
  return bestByKey.values
    .map { it.second }
    .sortedWith(
      compareByDescending<DemoTransaction> { transactionEffectiveEpochMs(it) }
        .thenByDescending { transactionStatusPriority(it.status) }
    )
}

fun upsertTransactionInList(
  existing: List<DemoTransaction>,
  incoming: DemoTransaction,
): List<DemoTransaction> {
  val normIncoming =
    if (incoming.updatedAtEpochMs > 0L) incoming
    else incoming.copy(updatedAtEpochMs = maxOf(incoming.createdAtEpochMs, parseRecordTimestampEpochMs(incoming.createdAtEpochMs, incoming.date)))
  return deduplicateTransactionsByOrderCode(listOf(normIncoming) + existing)
}

data class EnabledWithdrawalWallet(
  val providerName: String,
  val upiId: String,
)

data class OrderPayoutDisplay(
  val payoutWallet: String,
  val payoutAccount: String,
  val payoutUpi: String,
)

private fun sanitizeOrderWalletName(raw: String): String {
  val clean = raw.trim()
  return if (clean.isBlank() || clean.equals("PNP Non-Custodial Wallet", ignoreCase = true)) {
    ""
  } else {
    clean
  }
}

private fun sanitizeOrderUpiId(raw: String): String {
  val clean = raw.trim()
  return if (clean.isBlank() || clean.endsWith("@pnpupi", ignoreCase = true)) {
    ""
  } else {
    clean
  }
}

fun resolveEnabledWithdrawalWallet(
  state: PnpUiState,
  nowMs: Long = System.currentTimeMillis(),
): EnabledWithdrawalWallet? {
  val activeUid = state.activeUserId.ifBlank { state.profile.userId }
  val enabledUpiAccount =
    state.upiAccounts
      .filter { it.isActiveAndVerified(nowMs) && sanitizeOrderUpiId(it.upiId).isNotEmpty() }
      .firstOrNull()
  if (enabledUpiAccount != null) {
    return EnabledWithdrawalWallet(
      providerName = enabledUpiAccount.provider.displayName.trim(),
      upiId = sanitizeOrderUpiId(enabledUpiAccount.upiId),
    )
  }

  val enabledUpiDetail =
    state.upiDetails
      .filter {
        activeUid.isNotBlank() &&
          it.userId == activeUid &&
          it.isActiveAndVerified(nowMs) &&
          sanitizeOrderUpiId(it.upiId).isNotEmpty()
      }
      .firstOrNull()
  if (enabledUpiDetail != null) {
    return EnabledWithdrawalWallet(
      providerName = enabledUpiDetail.providerName.trim().ifBlank { "UPI" },
      upiId = sanitizeOrderUpiId(enabledUpiDetail.upiId),
    )
  }

  return null
}

fun resolveOrderPayoutDisplay(
  state: PnpUiState,
  order: DemoOrder,
  nowMs: Long = System.currentTimeMillis(),
): OrderPayoutDisplay {
  val enabledWallet = resolveEnabledWithdrawalWallet(state, nowMs)
  val savedOrderUpi = sanitizeOrderUpiId(order.payoutUpi)
  val savedOrderWallet = sanitizeOrderWalletName(order.payoutWallet)
  val walletName =
    savedOrderWallet
      .ifBlank { enabledWallet?.providerName.orEmpty() }
      .ifBlank { sanitizeOrderWalletName(state.profile.payoutWallet) }
  val accountName = enabledWallet?.providerName.orEmpty()
  val upiId =
    savedOrderUpi
      .ifBlank { enabledWallet?.upiId.orEmpty() }
  return OrderPayoutDisplay(
    payoutWallet = walletName,
    payoutAccount = accountName,
    payoutUpi = upiId,
  )
}


