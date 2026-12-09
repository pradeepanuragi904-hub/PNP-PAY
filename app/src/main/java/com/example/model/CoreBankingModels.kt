package com.example.model

import java.util.Locale
import kotlin.math.round

enum class AccountFreezeStatus(val label: String) {
  ACTIVE("Active"),
  FROZEN("Frozen"),
}

enum class BankAccountVerificationStatus(val label: String) {
  PENDING_VERIFICATION("Pending Verification"),
  VERIFIED("Verified"),
  REJECTED("Rejected"),
}

data class UserBankAccount(
  val id: String,
  val userId: String,
  val accountHolderName: String,
  val accountNumber: String,
  val ifscCode: String,
  val bankName: String,
  val verificationStatus: BankAccountVerificationStatus = BankAccountVerificationStatus.VERIFIED,
  val isPrimary: Boolean = true,
  val createdAt: String,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long = createdAtEpochMs,
) {
  val maskedAccountNumber: String
    get() = maskAccountNumber(accountNumber)
}

data class UserUpiDetail(
  val id: String,
  val userId: String,
  val upiId: String,
  val providerName: String = "UPI",
  val verificationStatus: BankAccountVerificationStatus = BankAccountVerificationStatus.PENDING_VERIFICATION,
  val isPrimary: Boolean = false,
  val isEnabled: Boolean = true,
  val verifiedAtEpochMs: Long? = null,
  val verificationExpiresAtEpochMs: Long? = null,
  val verificationProvider: String = "",
  val verificationMessage: String = "",
  val createdAt: String,
  val createdAtEpochMs: Long,
) {
  val maskedUpiId: String
    get() = maskUpiId(upiId)

  fun isExpired(nowEpochMs: Long = System.currentTimeMillis()): Boolean =
    verificationExpiresAtEpochMs != null && verificationExpiresAtEpochMs <= nowEpochMs

  fun isActiveAndVerified(nowEpochMs: Long = System.currentTimeMillis()): Boolean =
    isEnabled &&
      verificationStatus == BankAccountVerificationStatus.VERIFIED &&
      !isExpired(nowEpochMs)
}

enum class DepositStatus(val label: String) {
  PENDING("Pending"),
  UNDER_REVIEW("Under Review"),
  SUCCESS("Success"),
  REJECTED("Rejected"),
  FAILED("Failed"),
}

enum class ProviderVerificationStatus(val label: String) {
  PENDING("Pending Provider Check"),
  MANUAL_ADMIN_REQUIRED("Manual Bank Record Verification Required"),
  VERIFIED_BY_PROVIDER("Verified by Payment Provider"),
  DUPLICATE_TRANSACTION("Duplicate Transaction Blocked"),
  REJECTED("Verification Rejected"),
}

data class DepositRequest(
  val id: String,
  val depositCode: String,
  val userId: String,
  val userName: String,
  val amountInr: Double,
  val paymentMethod: String,
  val submittedUid: String,
  val transactionId: String,
  val screenshotUri: String,
  val status: DepositStatus = DepositStatus.PENDING,
  val providerVerificationStatus: ProviderVerificationStatus = ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED,
  val providerVerificationNote: String = "",
  val autoWithdrawalTriggered: Boolean = false,
  val autoWithdrawalOrderId: String? = null,
  val reviewedByAdminEmail: String? = null,
  val rejectionReason: String = "",
  val createdAt: String,
  val createdAtEpochMs: Long,
  val approvedAtEpochMs: Long? = null,
)

enum class ManualWithdrawalMethod(val label: String) {
  UPI_ID("UPI ID"),
  UPI_QR("UPI QR Code"),
  BANK_ACCOUNT("Bank Account"),
}

enum class ManagedWithdrawalStatus(val label: String) {
  PENDING("Pending"),
  APPROVED("Approved"),
  PUBLISHED("Available in Public Orders"),
  CLAIMED("Claimed"),
  PAYMENT_PENDING("Payment Pending"),
  SUCCESS("Success"),
  REJECTED("Rejected"),
  EXPIRED("Expired"),
}

data class ManagedWithdrawalRequest(
  val id: String,
  val requestId: String,
  val userId: String,
  val userName: String,
  val isAutomatic: Boolean,
  val sourceDepositId: String? = null,
  val method: ManualWithdrawalMethod,
  val amountInr: Double,
  val accountHolderName: String = "",
  val bankAccountNumber: String = "",
  val ifscCode: String = "",
  val bankName: String = "",
  val upiId: String = "",
  val qrPayload: String = "",
  val status: ManagedWithdrawalStatus = ManagedWithdrawalStatus.PENDING,
  val publicOrderId: String? = null,
  val rejectionReason: String = "",
  val reviewedByAdminEmail: String? = null,
  val createdAt: String,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long = createdAtEpochMs,
  val transactionId: String = "",
  val payoutWallet: String = "",
  val statusHistory: List<OrderStatusHistoryEntry> = emptyList(),
) {
  val maskedDestination: String
    get() =
      when (method) {
        ManualWithdrawalMethod.BANK_ACCOUNT ->
          "${bankName.ifBlank { "Bank" }} ${maskAccountNumber(bankAccountNumber)}"
        ManualWithdrawalMethod.UPI_ID -> maskUpiId(upiId)
        ManualWithdrawalMethod.UPI_QR -> "UPI QR (${maskUpiId(upiId)})"
      }
}

enum class PublicOrderStatus(val label: String) {
  PENDING("Pending"),
  APPROVED("Approved"),
  AVAILABLE("Available"),
  CLAIMED("Claimed"),
  PAYMENT_PENDING("Payment Pending"),
  SUCCESS("Success"),
  REJECTED("Rejected"),
  EXPIRED("Expired"),
}

data class PublicOrder(
  val id: String,
  val orderId: String,
  val withdrawalId: String,
  val ownerUserId: String,
  val ownerUserName: String,
  val amountInr: Double,
  val rewardInr: Double,
  val cashbackPercent: Double = CASHBACK_RATE_PERCENT,
  val isAutomatic: Boolean,
  val method: ManualWithdrawalMethod,
  val accountHolderName: String = "",
  val bankAccountNumber: String = "",
  val ifscCode: String = "",
  val bankName: String = "",
  val upiId: String = "",
  val qrPayload: String = "",
  val status: PublicOrderStatus = PublicOrderStatus.AVAILABLE,
  val claimedByUserId: String? = null,
  val claimedByUserName: String? = null,
  val claimedAtEpochMs: Long? = null,
  val claimExpiresAtEpochMs: Long? = null,
  val activePaymentTxId: String? = null,
  val createdAt: String,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long = createdAtEpochMs,
) {
  val maskedDestination: String
    get() =
      when (method) {
        ManualWithdrawalMethod.BANK_ACCOUNT ->
          "${bankName.ifBlank { "Bank" }} • ${maskAccountNumber(bankAccountNumber)}"
        ManualWithdrawalMethod.UPI_ID -> "UPI • ${maskUpiId(upiId)}"
        ManualWithdrawalMethod.UPI_QR -> "UPI QR • ${maskUpiId(upiId)}"
      }
}

enum class PaymentTransactionStatus(val label: String) {
  PAYMENT_PENDING("Payment Pending"),
  SUCCESS("Success"),
  REJECTED("Rejected"),
}

data class OrderPaymentTransaction(
  val id: String,
  val orderId: String,
  val withdrawalId: String,
  val payerUserId: String,
  val payerUserName: String,
  val payerSubmittedUid: String,
  val receiverUserId: String,
  val receiverUserName: String,
  val amountInr: Double,
  val transactionId: String,
  val screenshotUri: String,
  val paymentMethodLabel: String,
  val status: PaymentTransactionStatus = PaymentTransactionStatus.PAYMENT_PENDING,
  val providerVerificationStatus: ProviderVerificationStatus = ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED,
  val reviewedByAdminEmail: String? = null,
  val rejectionReason: String = "",
  val createdAt: String,
  val createdAtEpochMs: Long,
  val updatedAtEpochMs: Long = createdAtEpochMs,
)

enum class LedgerEntryType(val label: String) {
  DEPOSIT_CREDIT("Deposit Credit"),
  WITHDRAWAL_RESERVE("Withdrawal Reserve"),
  WITHDRAWAL_DEBIT("Withdrawal Debit"),
  WITHDRAWAL_REFUND("Withdrawal Refund"),
  CASHBACK_HOLD("Cashback Hold"),
  CASHBACK_RELEASE("Cashback Release"),
  REFERRAL_BONUS("Referral Bonus"),
  ADMIN_ADJUSTMENT("Admin Adjustment"),
}

enum class LedgerDirection(val sign: String) {
  CREDIT("+"),
  DEBIT("-"),
}

data class WalletLedgerEntry(
  val id: String,
  val userId: String,
  val referenceId: String,
  val entryType: LedgerEntryType,
  val direction: LedgerDirection,
  val amountInr: Double,
  val balanceAfterInr: Double,
  val note: String,
  val createdAt: String,
  val createdAtEpochMs: Long,
)

enum class AutoWithdrawalRuleType(val label: String) {
  FULL_ELIGIBLE_BALANCE("Full Eligible Amount"),
  FIXED_AMOUNT("Fixed Amount (₹)"),
  PERCENTAGE_OF_DEPOSIT("% of Approved Deposit"),
}

data class AppConfiguration(
  val id: String = "global_config",
  val autoWithdrawalEnabled: Boolean = true,
  val autoWithdrawalRuleType: AutoWithdrawalRuleType = AutoWithdrawalRuleType.FULL_ELIGIBLE_BALANCE,
  val autoWithdrawalFixedAmountInr: Double = 1000.0,
  val autoWithdrawalPercentage: Double = 100.0,
  val minWithdrawalInr: Double = 500.0,
  val maxWithdrawalInr: Double = 50000.0,
  val cashbackInterestRatePercent: Double = CASHBACK_RATE_PERCENT,
  val interestHoldHours: Int = 24,
  val allowManualWithdrawal: Boolean = true,
  val allowPublicOrderClaiming: Boolean = true,
  val requireAdminApprovalForDeposits: Boolean = true,
  val requireAdminApprovalForManualWithdrawals: Boolean = true,
  val orderClaimExpiryMinutes: Int = 15,
  val bankVerificationEndpointConfigured: Boolean = false,
  val updatedByAdminEmail: String = PRIMARY_ADMIN_EMAIL,
  val updatedAtEpochMs: Long = 0L,
)

data class AdminUserRecord(
  val uid: String,
  val email: String,
  val displayName: String,
  val role: AccountRole = AccountRole.ADMIN,
  val isActive: Boolean = true,
  val createdAtEpochMs: Long = 0L,
)

data class AdminApprovalRecord(
  val id: String,
  val targetType: String,
  val targetId: String,
  val userId: String,
  val decision: String,
  val amountInr: Double,
  val adminEmail: String,
  val note: String,
  val createdAt: String,
  val createdAtEpochMs: Long,
)

data class AuditLogEntry(
  val id: String,
  val actorUid: String,
  val actorEmail: String,
  val action: String,
  val entityType: String,
  val entityId: String,
  val summary: String,
  val createdAt: String,
  val createdAtEpochMs: Long,
  val orderCode: String = "",
  val oldBankName: String = "",
  val newBankName: String = "",
)

data class CustomBankRecord(
  val id: String,
  val bankName: String,
  val category: String = IndianBankCategory.CUSTOM.label,
  val addedByUid: String = "",
  val addedByEmail: String = "",
  val createdAtEpochMs: Long = 0L,
)

data class PaymentProviderEvent(
  val id: String,
  val eventType: String,
  val referenceId: String,
  val transactionId: String,
  val status: ProviderVerificationStatus,
  val details: String,
  val createdAt: String,
  val createdAtEpochMs: Long,
)

data class PlatformUserDirectoryEntry(
  val userId: String,
  val displayName: String,
  val mobileOrEmail: String,
  val role: AccountRole,
  val freezeStatus: AccountFreezeStatus,
  val availableBalanceInr: Double,
  val reservedWithdrawalInr: Double,
  val totalApprovedDepositInr: Double,
  val totalCompletedWithdrawalInr: Double,
)

private val IFSC_REGEX = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
private val ACCOUNT_NUM_REGEX = Regex("^\\d{9,18}$")
private val TX_ID_REGEX = Regex("^[A-Za-z0-9_\\-]{8,64}$")

fun isValidBankAccountNumber(raw: String): Boolean =
  ACCOUNT_NUM_REGEX.matches(raw.trim())

fun isValidIfscCode(raw: String): Boolean =
  IFSC_REGEX.matches(raw.trim().uppercase(Locale.US))

fun isValidTransactionId(raw: String): Boolean =
  TX_ID_REGEX.matches(raw.trim())

fun maskAccountNumber(raw: String): String {
  val clean = raw.trim()
  if (clean.length <= 4) return clean.ifEmpty { "****" }
  return "****${clean.takeLast(4)}"
}

fun maskUpiId(raw: String): String {
  val clean = raw.trim()
  val atIdx = clean.indexOf('@')
  if (atIdx <= 0) return if (clean.isEmpty()) "****" else "***${clean.takeLast(4)}"
  val handle = clean.substring(0, atIdx)
  val suffix = clean.substring(atIdx)
  val prefix = if (handle.length <= 2) handle else "${handle.take(2)}***"
  return "$prefix$suffix"
}

fun computeAutoWithdrawalEligibleAmount(
  approvedDepositAmountInr: Double,
  availableBalanceInr: Double,
  config: AppConfiguration,
): Double {
  if (!config.autoWithdrawalEnabled) return 0.0
  if (!approvedDepositAmountInr.isFinite() || approvedDepositAmountInr <= 0.0) return 0.0
  if (!availableBalanceInr.isFinite() || availableBalanceInr <= 0.0) return 0.0

  val configuredAmount =
    when (config.autoWithdrawalRuleType) {
      AutoWithdrawalRuleType.FULL_ELIGIBLE_BALANCE -> availableBalanceInr
      AutoWithdrawalRuleType.FIXED_AMOUNT -> config.autoWithdrawalFixedAmountInr
      AutoWithdrawalRuleType.PERCENTAGE_OF_DEPOSIT ->
        round((approvedDepositAmountInr * (config.autoWithdrawalPercentage.coerceIn(0.0, 100.0) / 100.0)) * 100.0) / 100.0
    }
  val capped = minOf(configuredAmount, availableBalanceInr, config.maxWithdrawalInr)
  val rounded = round(capped * 100.0) / 100.0
  return if (rounded >= config.minWithdrawalInr) rounded else 0.0
}

fun matchesPublicOrderRange(amountInr: Double, tabIndex: Int): Boolean =
  when (tabIndex) {
    0 -> amountInr >= 100.0 && amountInr <= 500.0
    1 -> amountInr > 500.0 && amountInr <= 1500.0
    2 -> amountInr > 1500.0 && amountInr <= 3000.0
    3 -> amountInr > 3000.0 && amountInr <= 10000.0
    4 -> amountInr > 10000.0 && amountInr <= 50000.0
    5 -> amountInr > 50000.0 && amountInr <= 100000.0
    else -> true
  }
