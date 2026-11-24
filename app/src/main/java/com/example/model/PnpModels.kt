package com.example.model

import kotlin.math.round

const val CASHBACK_RATE_PERCENT = 5.2
const val TEAM_B_COMMISSION_RATE_PERCENT = 2.0

fun calculateCashbackReward(eligibleAmount: Double): Double =
  round((eligibleAmount * CASHBACK_RATE_PERCENT / 100.0) * 100.0) / 100.0

fun calculateTeamBCommission(eligibleAmount: Double): Double =
  round((eligibleAmount * TEAM_B_COMMISSION_RATE_PERCENT / 100.0) * 100.0) / 100.0

enum class TransactionTab {
  RECEIVE,
  PURCHASE,
}

enum class CurrencyType(val symbol: String, val label: String) {
  INR("₹", "INR"),
  USDT("₮", "USDT"),
}

enum class TxStatus(val label: String) {
  SUCCESS("Successful (Sample)"),
  FAILED("Failed (Sample)"),
  PENDING("Pending (Preview)"),
}

enum class OrderStatus(val label: String) {
  AWAITING_PAYMENT("Awaiting Receipt (Preview)"),
  PENDING_REVIEW("Pending Backend Review"),
  COMPLETED("Preview Completed"),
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
  val tierLabel: String = "Preview Member",
  val invitationCode: String = "PNP-8492-INV",
  val invitationLink: String = "https://preview.pnppay.example/invite/PNP849201",
  val payoutWallet: String = "PNP Preview Wallet • Non-Custodial",
  val payoutAccount: String = "PREVIEW-ACCT-0087",
  val payoutUpi: String = "arjun.preview@pnpupi",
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
)

data class DemoOrder(
  val orderCode: String,
  val inrAmount: Double,
  val rewardAmount: Double,
  val expirySecondsRemaining: Int,
  val instructions: String,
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
  val myTotalCommissions: Double = 456.00,
  val commissionYesterday: Double = 24.00,
  val totalTeamMembers: Int = 28,
  val commissionToday: Double = 19.50,
  val totalTeamDeposit: Double = 18400.00,
  val levelBCount: Int = 11,
  val levelBDeposit: Double = 11800.00,
  val levelBCommission: Double = calculateTeamBCommission(11800.00),
  val levelBRatePercent: Double = TEAM_B_COMMISSION_RATE_PERCENT,
  val levelCCount: Int = 17,
  val levelCDeposit: Double = 6600.00,
  val levelCCommission: Double = 220.00,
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

data class PnpUiState(
  val profile: UserProfile = UserProfile(),
  val previewBalanceInr: Double = 200.00,
  val previewBalanceUsdt: Double = 2.38,
  val previewRewardInr: Double = 46.80,
  val actualPayableRewardInr: Double = 0.00,
  val previewPendingInr: Double = 200.00,
  val currentScore: Double = 1250.00,
  val scoreTier: String = "Preview Tier A (1 pt = ₹1.00 Preview)",
  val scoreConversionRate: Double = 1.0,
  val preferredCurrency: CurrencyType = CurrencyType.INR,
  val banners: List<PromoBanner> = emptyList(),
  val transactions: List<DemoTransaction> = emptyList(),
  val orders: List<DemoOrder> = emptyList(),
  val activeOrderIndex: Int = 0,
  val teamStats: TeamStats = TeamStats(),
  val teamMembers: List<TeamMember> = emptyList(),
  val cashbackOffers: List<CashbackOffer> = emptyList(),
  val scoreHistory: List<ScoreRecord> = emptyList(),
  val messages: List<DemoMessage> = emptyList(),
  val tutorials: List<TutorialItem> = emptyList(),
  val isLoading: Boolean = false,
  val loadingMessage: String = "",
) {
  val activeOrder: DemoOrder?
    get() = orders.getOrNull(activeOrderIndex) ?: orders.firstOrNull()

  val unreadMessageCount: Int
    get() = messages.count { it.isUnread }
}
