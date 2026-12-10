package com.example.data

import com.example.BuildConfig
import com.example.model.TxStatus
import com.example.model.UpiAccount
import com.example.model.UpiProvider
import com.example.model.UpiVerificationStatus
import com.example.model.WalletTransactionRecord
import com.example.model.WalletTxType
import com.example.model.isValidUpiId
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class WalletLoadResult {
  data class Loaded(
    val balanceInr: Double?,
    val upiAccounts: List<UpiAccount>?,
    val transactions: List<WalletTransactionRecord>?,
    val message: String,
  ) : WalletLoadResult()

  data class Error(val message: String) : WalletLoadResult()
}

sealed class WalletUpiMutationResult {
  data class Saved(
    val account: UpiAccount,
    val message: String,
  ) : WalletUpiMutationResult()

  data class Deleted(
    val id: String,
    val message: String,
  ) : WalletUpiMutationResult()

  data class Rejected(
    val reason: String,
    val verificationStatus: UpiVerificationStatus = UpiVerificationStatus.FAILED,
  ) : WalletUpiMutationResult()
}

sealed class WalletDepositResult {
  data class GatewayRedirect(
    val paymentUrl: String,
    val transaction: WalletTransactionRecord,
    val message: String,
  ) : WalletDepositResult()

  data class PendingVerification(
    val transaction: WalletTransactionRecord,
    val message: String,
  ) : WalletDepositResult()

  data class Rejected(val reason: String) : WalletDepositResult()
}

sealed class WalletDepositVerifyResult {
  data class Verified(
    val transaction: WalletTransactionRecord,
    val verifiedAmountInr: Double,
    val message: String,
  ) : WalletDepositVerifyResult()

  data class Pending(val message: String) : WalletDepositVerifyResult()

  data class Rejected(val reason: String) : WalletDepositVerifyResult()
}

sealed class WalletPayoutResult {
  data class Submitted(
    val transaction: WalletTransactionRecord,
    val message: String,
  ) : WalletPayoutResult()

  data class Rejected(val reason: String) : WalletPayoutResult()
}

interface WalletService {
  val isBackendConfigured: Boolean

  suspend fun fetchWallet(userId: String): WalletLoadResult

  suspend fun saveUpiAccount(
    userId: String,
    provider: UpiProvider,
    upiId: String,
    existingAccounts: List<UpiAccount>,
  ): WalletUpiMutationResult

  suspend fun deleteUpiAccount(
    userId: String,
    upiAccountId: String,
  ): WalletUpiMutationResult

  suspend fun initiateDeposit(
    userId: String,
    amountInr: Double,
  ): WalletDepositResult

  suspend fun verifyDepositStatus(
    userId: String,
    transactionId: String,
  ): WalletDepositVerifyResult

  suspend fun verifyUpiAccount(
    userId: String,
    upiAccount: UpiAccount,
  ): WalletUpiMutationResult =
    WalletUpiMutationResult.Rejected("UPI verification service is unavailable.")

  suspend fun setUpiAccountEnabled(
    userId: String,
    upiAccountId: String,
    enabled: Boolean,
  ): WalletUpiMutationResult =
    WalletUpiMutationResult.Rejected("UPI status update is unavailable.")

  suspend fun submitPayout(
    userId: String,
    amountInr: Double,
    upiAccount: UpiAccount,
    availableBalanceInr: Double,
    requestId: String = "wdr-default-${upiAccount.id}-${amountInr.toInt()}",
    allowInclusive500: Boolean = false,
  ): WalletPayoutResult
}

class DefaultWalletService(
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
  private val backendBaseUrl: String = BuildConfig.AUTH_API_BASE_URL,
  private val nowMillis: () -> Long = { System.currentTimeMillis() },
  private val idTokenProvider: (suspend () -> String?)? = null,
) : WalletService {

  private val baseApiUrl: String
    get() = backendBaseUrl.trim().trimEnd('/')

  override val isBackendConfigured: Boolean
    get() = baseApiUrl.isNotEmpty()

  override suspend fun fetchWallet(userId: String): WalletLoadResult =
    withContext(ioDispatcher) {
      if (!isBackendConfigured) {
        return@withContext WalletLoadResult.Loaded(
          balanceInr = null,
          upiAccounts = null,
          transactions = null,
          message = "Wallet synced with saved account data.",
        )
      }
      runCatching {
        val resp = requestJson("GET", "$baseApiUrl/api/wallet?userId=${encodeQuery(userId)}", null)
        if (resp.statusCode !in 200..299) {
          return@withContext WalletLoadResult.Error(
            parseErrorMessage(resp.body) ?: "Wallet load failed (HTTP ${resp.statusCode})."
          )
        }
        val parsed = PnpJson.parseObject(resp.body)
          ?: return@withContext WalletLoadResult.Error("Invalid wallet server response.")
        val balance = (parsed["balance"] as? Number)?.toDouble()
        val upis =
          ((parsed["upiAccounts"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val providerRaw = m["provider"] as? String ?: return@mapNotNull null
            val provider =
              UpiProvider.entries.firstOrNull {
                it.id.equals(providerRaw, ignoreCase = true) ||
                  it.name.equals(providerRaw, ignoreCase = true)
              } ?: UpiProvider.PHONEPE
            val upiId = m["upiId"] as? String ?: return@mapNotNull null
            val verified = m["isVerified"] as? Boolean ?: (m["verified"] as? Boolean ?: false)
            val enabled = m["isEnabled"] as? Boolean ?: (m["enabled"] as? Boolean ?: true)
            val verifiedAt = (m["verifiedAtEpochMs"] as? Number)?.toLong()
            val expiresAt = (m["verificationExpiresAtEpochMs"] as? Number)?.toLong()
            val verProvider = (m["verificationProvider"] as? String).orEmpty()
            val verMessage = (m["verificationMessage"] as? String).orEmpty()
            val verStatus =
              parseVerificationStatus(
                raw = m["verificationStatus"] as? String,
                verified = verified,
                expiresAtEpochMs = expiresAt,
                nowEpochMs = nowMillis(),
              )
            UpiAccount(
              id = id,
              provider = provider,
              upiId = upiId,
              isVerified = verified,
              isEnabled = enabled,
              verifiedAtEpochMs = verifiedAt,
              verificationExpiresAtEpochMs = expiresAt,
              verificationProvider = verProvider,
              verificationMessage = verMessage,
              verificationStatus = verStatus,
            )
          }
        val txs =
          ((parsed["transactions"] as? List<*>) ?: emptyList<Any?>()).mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val typeRaw = (m["type"] as? String).orEmpty()
            val type =
              if (typeRaw.equals("payout", ignoreCase = true)) WalletTxType.PAYOUT
              else WalletTxType.DEPOSIT
            val amount = (m["amount"] as? Number)?.toDouble() ?: 0.0
            val statusRaw = (m["status"] as? String).orEmpty().uppercase()
            val status =
              when (statusRaw) {
                "SUCCESS" -> TxStatus.SUCCESS
                "FAILED" -> TxStatus.FAILED
                else -> TxStatus.PENDING
              }
            val createdAt = m["createdAt"] as? String ?: ""
            val createdAtEpochMs = (m["createdAtEpochMs"] as? Number)?.toLong() ?: nowMillis()
            WalletTransactionRecord(
              id = id,
              type = type,
              amount = amount,
              status = status,
              createdAt = createdAt,
              createdAtEpochMs = createdAtEpochMs,
            )
          }
        WalletLoadResult.Loaded(
          balanceInr = balance,
          upiAccounts = upis,
          transactions = txs,
          message = "Wallet refreshed from backend.",
        )
      }.getOrElse { err ->
        WalletLoadResult.Error(err.message ?: "Unable to connect to wallet backend.")
      }
    }

  override suspend fun saveUpiAccount(
    userId: String,
    provider: UpiProvider,
    upiId: String,
    existingAccounts: List<UpiAccount>,
  ): WalletUpiMutationResult =
    withContext(ioDispatcher) {
      val cleanUpi = upiId.trim()
      if (!isValidUpiId(cleanUpi)) {
        return@withContext WalletUpiMutationResult.Rejected(
          "Enter a valid UPI ID (example: name@upi)."
        )
      }
      val duplicate =
        existingAccounts.any {
          it.provider == provider && it.upiId.equals(cleanUpi, ignoreCase = true)
        }
      if (duplicate) {
        return@withContext WalletUpiMutationResult.Rejected(
          "$cleanUpi is already saved under ${provider.displayName}."
        )
      }

      if (!isBackendConfigured) {
        val created =
          UpiAccount(
            id = "upi-${nowMillis()}-${(100..999).random()}",
            provider = provider,
            upiId = cleanUpi,
            isVerified = false,
            isEnabled = true,
            verificationMessage = "Saved as Not Verified. Configure AUTH_API_BASE_URL for live UPI verification.",
            verificationStatus = UpiVerificationStatus.NOT_VERIFIED,
          )
        return@withContext WalletUpiMutationResult.Saved(
          account = created,
          message = "UPI ID saved (Not Verified). Live verification requires AUTH_API_BASE_URL.",
        )
      }

      runCatching {
        val payload =
          PnpJson.encode(
            linkedMapOf(
              "userId" to userId,
              "provider" to provider.id,
              "upiId" to cleanUpi,
            )
          )
        val resp = requestJson("POST", "$baseApiUrl/api/wallet/upi", payload)
        if (resp.statusCode !in 200..299) {
          return@withContext WalletUpiMutationResult.Rejected(
            reason = parseErrorMessage(resp.body) ?: "Failed to save UPI ID (HTTP ${resp.statusCode}).",
            verificationStatus = if (resp.statusCode == 503) UpiVerificationStatus.SERVICE_UNAVAILABLE else UpiVerificationStatus.FAILED,
          )
        }
        val parsed = PnpJson.parseObject(resp.body)
        val returnedId = (parsed?.get("id") as? String) ?: "upi-${nowMillis()}"
        val verified = parsed?.get("verified") as? Boolean ?: false
        val expiresAt = (parsed?.get("verificationExpiresAtEpochMs") as? Number)?.toLong()
        val parsedStatus =
          parseVerificationStatus(
            raw = parsed?.get("verificationStatus") as? String,
            verified = verified,
            expiresAtEpochMs = expiresAt,
            nowEpochMs = nowMillis(),
          )
        val msg = (parsed?.get("message") as? String)?.takeIf { it.isNotBlank() }
          ?: if (verified) "UPI ID saved and verified." else "UPI ID saved (Not Verified)."
        WalletUpiMutationResult.Saved(
          account =
            UpiAccount(
              id = returnedId,
              provider = provider,
              upiId = cleanUpi,
              isVerified = verified,
              isEnabled = true,
              verifiedAtEpochMs = if (verified) nowMillis() else null,
              verificationExpiresAtEpochMs = expiresAt,
              verificationProvider = (parsed?.get("verificationProvider") as? String).orEmpty(),
              verificationMessage = msg,
              verificationStatus = parsedStatus,
            ),
          message = msg,
        )
      }.getOrElse { err ->
        WalletUpiMutationResult.Rejected(err.message ?: "Failed to save UPI ID.")
      }
    }

  override suspend fun verifyUpiAccount(
    userId: String,
    upiAccount: UpiAccount,
  ): WalletUpiMutationResult =
    withContext(ioDispatcher) {
      val cleanUpi = upiAccount.upiId.trim()
      if (!isValidUpiId(cleanUpi)) {
        return@withContext WalletUpiMutationResult.Rejected(
          reason = "Invalid UPI ID format.",
          verificationStatus = UpiVerificationStatus.FAILED,
        )
      }
      if (!isBackendConfigured) {
        return@withContext WalletUpiMutationResult.Rejected(
          reason = "UPI verification service is unavailable until AUTH_API_BASE_URL and PSP credentials are configured.",
          verificationStatus = UpiVerificationStatus.SERVICE_UNAVAILABLE,
        )
      }
      runCatching {
        val payload =
          PnpJson.encode(
            linkedMapOf(
              "userId" to userId,
              "upiAccountId" to upiAccount.id,
              "provider" to upiAccount.provider.id,
              "upiId" to cleanUpi,
            )
          )
        val resp = requestJson("POST", "$baseApiUrl/api/wallet/upi/verify", payload)
        val parsed = PnpJson.parseObject(resp.body)
        val rawStatus = parsed?.get("verificationStatus") as? String
        if (resp.statusCode == 503) {
          val msg =
            parseErrorMessage(resp.body)
              ?: "UPI verification service is temporarily unavailable."
          return@withContext WalletUpiMutationResult.Rejected(
            reason = msg,
            verificationStatus = UpiVerificationStatus.SERVICE_UNAVAILABLE,
          )
        }
        if (resp.statusCode == 202) {
          val msg =
            parseErrorMessage(resp.body)
              ?: "UPI verification is pending confirmation from the banking network."
          return@withContext WalletUpiMutationResult.Rejected(
            reason = msg,
            verificationStatus = UpiVerificationStatus.PENDING,
          )
        }
        if (resp.statusCode !in 200..299) {
          val mappedStatus =
            parseVerificationStatus(
              raw = rawStatus,
              verified = false,
              expiresAtEpochMs = null,
              nowEpochMs = nowMillis(),
              fallback = UpiVerificationStatus.FAILED,
            )
          return@withContext WalletUpiMutationResult.Rejected(
            reason = parseErrorMessage(resp.body) ?: "UPI verification failed (HTTP ${resp.statusCode}).",
            verificationStatus = mappedStatus,
          )
        }
        val bodyMap =
          parsed
            ?: return@withContext WalletUpiMutationResult.Rejected(
              reason = "Invalid verification response.",
              verificationStatus = UpiVerificationStatus.SERVICE_UNAVAILABLE,
            )
        val verified = bodyMap["verified"] as? Boolean ?: false
        val expiresAt = (bodyMap["verificationExpiresAtEpochMs"] as? Number)?.toLong()
        val providerName = (bodyMap["verificationProvider"] as? String).orEmpty().ifBlank { "Payment Gateway VPA" }
        val resolvedStatus =
          parseVerificationStatus(
            raw = rawStatus,
            verified = verified,
            expiresAtEpochMs = expiresAt,
            nowEpochMs = nowMillis(),
            fallback = if (verified) UpiVerificationStatus.VERIFIED else UpiVerificationStatus.FAILED,
          )
        val msg = (bodyMap["message"] as? String)?.takeIf { it.isNotBlank() }
          ?: if (verified) "UPI ID verified by $providerName." else "UPI ID could not be verified."
        val updated =
          upiAccount.copy(
            isVerified = verified,
            verifiedAtEpochMs = if (verified) nowMillis() else null,
            verificationExpiresAtEpochMs = if (verified) expiresAt else null,
            verificationProvider = if (verified) providerName else "",
            verificationMessage = msg,
            verificationStatus = resolvedStatus,
          )
        if (verified) {
          WalletUpiMutationResult.Saved(account = updated, message = msg)
        } else {
          WalletUpiMutationResult.Rejected(reason = msg, verificationStatus = resolvedStatus)
        }
      }.getOrElse { err ->
        WalletUpiMutationResult.Rejected(
          reason = err.message ?: "Unable to connect for UPI verification.",
          verificationStatus = UpiVerificationStatus.SERVICE_UNAVAILABLE,
        )
      }
    }

  override suspend fun setUpiAccountEnabled(
    userId: String,
    upiAccountId: String,
    enabled: Boolean,
  ): WalletUpiMutationResult =
    withContext(ioDispatcher) {
      if (upiAccountId.isBlank()) {
        return@withContext WalletUpiMutationResult.Rejected("Invalid UPI account ID.")
      }
      if (!isBackendConfigured) {
        return@withContext WalletUpiMutationResult.Saved(
          account =
            UpiAccount(
              id = upiAccountId,
              provider = UpiProvider.PHONEPE,
              upiId = "",
              isEnabled = enabled,
            ),
          message = if (enabled) "UPI ID enabled." else "UPI ID disabled.",
        )
      }
      runCatching {
        val payload =
          PnpJson.encode(
            linkedMapOf(
              "userId" to userId,
              "enabled" to enabled,
            )
          )
        val resp =
          requestJson(
            "PATCH",
            "$baseApiUrl/api/wallet/upi/${encodeQuery(upiAccountId)}",
            payload,
          )
        if (resp.statusCode !in 200..299) {
          return@withContext WalletUpiMutationResult.Rejected(
            parseErrorMessage(resp.body) ?: "Unable to update UPI status (HTTP ${resp.statusCode})."
          )
        }
        WalletUpiMutationResult.Saved(
          account =
            UpiAccount(
              id = upiAccountId,
              provider = UpiProvider.PHONEPE,
              upiId = "",
              isEnabled = enabled,
            ),
          message = if (enabled) "UPI ID enabled." else "UPI ID disabled.",
        )
      }.getOrElse { err ->
        WalletUpiMutationResult.Rejected(err.message ?: "Unable to update UPI status.")
      }
    }

  override suspend fun deleteUpiAccount(
    userId: String,
    upiAccountId: String,
  ): WalletUpiMutationResult =
    withContext(ioDispatcher) {
      if (upiAccountId.isBlank()) {
        return@withContext WalletUpiMutationResult.Rejected("Invalid UPI account ID.")
      }
      if (!isBackendConfigured) {
        return@withContext WalletUpiMutationResult.Deleted(
          id = upiAccountId,
          message = "UPI ID removed.",
        )
      }
      runCatching {
        val resp =
          requestJson(
            "DELETE",
            "$baseApiUrl/api/wallet/upi/${encodeQuery(upiAccountId)}?userId=${encodeQuery(userId)}",
            null,
          )
        if (resp.statusCode !in 200..299) {
          return@withContext WalletUpiMutationResult.Rejected(
            parseErrorMessage(resp.body) ?: "Unable to delete UPI ID (HTTP ${resp.statusCode})."
          )
        }
        WalletUpiMutationResult.Deleted(
          id = upiAccountId,
          message = "UPI ID removed.",
        )
      }.getOrElse { err ->
        WalletUpiMutationResult.Rejected(err.message ?: "Unable to remove UPI ID.")
      }
    }

  override suspend fun initiateDeposit(
    userId: String,
    amountInr: Double,
  ): WalletDepositResult =
    withContext(ioDispatcher) {
      if (!amountInr.isFinite() || amountInr < 1.0) {
        return@withContext WalletDepositResult.Rejected(
          "Enter a valid amount of at least ₹1."
        )
      }

      val now = nowMillis()
      val txId = "wtx-in-$now"
      val createdAt = formatEpoch(now)

      if (!isBackendConfigured) {
        val pendingTx =
          WalletTransactionRecord(
            id = txId,
            type = WalletTxType.DEPOSIT,
            amount = amountInr,
            status = TxStatus.PENDING,
            createdAt = createdAt,
            note = "Pending payment gateway verification",
            createdAtEpochMs = now,
          )
        return@withContext WalletDepositResult.PendingVerification(
          transaction = pendingTx,
          message =
            "Pay In request for ₹${String.format("%,.2f", amountInr)} logged as Pending Verification. Live payment gateway checkout requires connecting AUTH_API_BASE_URL; balance and points remain unchanged until verified.",
        )
      }

      runCatching {
        val payload = PnpJson.encode(linkedMapOf("userId" to userId, "amount" to amountInr))
        val resp = requestJson("POST", "$baseApiUrl/api/wallet/deposit", payload)
        if (resp.statusCode !in 200..299) {
          return@withContext WalletDepositResult.Rejected(
            parseErrorMessage(resp.body) ?: "Pay In failed (HTTP ${resp.statusCode})."
          )
        }
        val parsed = PnpJson.parseObject(resp.body)
        val paymentUrl = (parsed?.get("paymentUrl") as? String)?.trim().orEmpty()
        if (!paymentUrl.startsWith("https://") && !paymentUrl.startsWith("http://")) {
          return@withContext WalletDepositResult.Rejected(
            "Payment gateway URL is unavailable or invalid."
          )
        }
        val pendingTx =
          WalletTransactionRecord(
            id = (parsed?.get("transactionId") as? String) ?: txId,
            type = WalletTxType.DEPOSIT,
            amount = amountInr,
            status = TxStatus.PENDING,
            createdAt = createdAt,
            note = "Redirected to payment gateway",
            createdAtEpochMs = now,
          )
        WalletDepositResult.GatewayRedirect(
          paymentUrl = paymentUrl,
          transaction = pendingTx,
          message = "Opening secure payment gateway...",
        )
      }.getOrElse { err ->
        WalletDepositResult.Rejected(err.message ?: "Pay In request failed.")
      }
    }

  override suspend fun verifyDepositStatus(
    userId: String,
    transactionId: String,
  ): WalletDepositVerifyResult =
    withContext(ioDispatcher) {
      val cleanTxId = transactionId.trim()
      if (cleanTxId.isEmpty()) {
        return@withContext WalletDepositVerifyResult.Rejected("Missing deposit transaction ID.")
      }
      if (!isBackendConfigured) {
        return@withContext WalletDepositVerifyResult.Pending(
          "Live gateway verification requires AUTH_API_BASE_URL. Points are awarded automatically once verified."
        )
      }
      runCatching {
        val resp =
          requestJson(
            "GET",
            "$baseApiUrl/api/wallet/deposit/verify?userId=${encodeQuery(userId)}&transactionId=${encodeQuery(cleanTxId)}",
            null,
          )
        if (resp.statusCode !in 200..299) {
          return@withContext WalletDepositVerifyResult.Rejected(
            parseErrorMessage(resp.body) ?: "Verification failed (HTTP ${resp.statusCode})."
          )
        }
        val parsed = PnpJson.parseObject(resp.body)
          ?: return@withContext WalletDepositVerifyResult.Rejected("Invalid verification response.")
        val statusRaw = (parsed["status"] as? String).orEmpty().uppercase()
        val amount = (parsed["amount"] as? Number)?.toDouble() ?: 0.0
        val now = nowMillis()
        when (statusRaw) {
          "SUCCESS", "VERIFIED" -> {
            val verifiedTx =
              WalletTransactionRecord(
                id = cleanTxId,
                type = WalletTxType.DEPOSIT,
                amount = amount,
                status = TxStatus.SUCCESS,
                createdAt = (parsed["createdAt"] as? String) ?: formatEpoch(now),
                note = "Verified deposit",
                createdAtEpochMs = now,
              )
            WalletDepositVerifyResult.Verified(
              transaction = verifiedTx,
              verifiedAmountInr = amount,
              message = "Deposit verified by backend.",
            )
          }
          "FAILED", "REJECTED" -> {
            WalletDepositVerifyResult.Rejected(
              (parsed["message"] as? String) ?: "Deposit failed verification."
            )
          }
          else -> {
            WalletDepositVerifyResult.Pending(
              (parsed["message"] as? String) ?: "Deposit is still pending verification."
            )
          }
        }
      }.getOrElse { err ->
        WalletDepositVerifyResult.Rejected(err.message ?: "Unable to verify deposit status.")
      }
    }

  override suspend fun submitPayout(
    userId: String,
    amountInr: Double,
    upiAccount: UpiAccount,
    availableBalanceInr: Double,
    requestId: String,
    allowInclusive500: Boolean,
  ): WalletPayoutResult =
    withContext(ioDispatcher) {
      val validAmount =
        if (allowInclusive500) {
          amountInr.isFinite() && amountInr >= com.example.model.WITHDRAWAL_INR_MANUAL_MIN - 1e-6
        } else {
          com.example.model.isValidWithdrawalAmount(amountInr)
        }
      if (!validAmount) {
        return@withContext WalletPayoutResult.Rejected(
          if (allowInclusive500) "Minimum withdrawal is ₹500." else com.example.model.MINIMUM_WITHDRAWAL_ERROR
        )
      }
      if (amountInr > availableBalanceInr + 1e-6) {
        return@withContext WalletPayoutResult.Rejected(
          "Insufficient wallet balance for this payout."
        )
      }

      val now = nowMillis()
      val isUsdtChannel =
        upiAccount.id.startsWith("usdt-") || upiAccount.upiId.startsWith("USDT:", ignoreCase = true)
      if (!isUsdtChannel) {
        if (!upiAccount.isEnabled) {
          return@withContext WalletPayoutResult.Rejected(
            "UPI ID ${upiAccount.upiId} is currently disabled. Enable it in My Wallet first."
          )
        }
        if (upiAccount.isExpired(now)) {
          return@withContext WalletPayoutResult.Rejected(
            "UPI ID ${upiAccount.upiId} verification expired. Re-verify it in My Wallet first."
          )
        }
        if (!upiAccount.isVerified) {
          return@withContext WalletPayoutResult.Rejected(
            "UPI ID ${upiAccount.upiId} is unverified. Complete UPI verification before withdrawing."
          )
        }
      }
      val txId = "wtx-out-$now"
      val createdAt = formatEpoch(now)

      if (!isBackendConfigured) {
        return@withContext WalletPayoutResult.Rejected(
          "Live bank payout requires an authorized backend configured via AUTH_API_BASE_URL. No funds were deducted."
        )
      }

      runCatching {
        val payload =
          PnpJson.encode(
            linkedMapOf(
              "userId" to userId,
              "amount" to amountInr,
              "upiAccountId" to upiAccount.id,
              "requestId" to requestId,
            )
          )
        val resp = requestJson("POST", "$baseApiUrl/api/wallet/payout", payload)
        if (resp.statusCode !in 200..299) {
          return@withContext WalletPayoutResult.Rejected(
            parseErrorMessage(resp.body) ?: "Payout failed (HTTP ${resp.statusCode})."
          )
        }
        val parsed = PnpJson.parseObject(resp.body)
        val msg =
          (parsed?.get("message") as? String)?.takeIf { it.isNotBlank() }
            ?: "Payout request submitted."
        val pendingTx =
          WalletTransactionRecord(
            id = (parsed?.get("transactionId") as? String) ?: txId,
            type = WalletTxType.PAYOUT,
            amount = amountInr,
            status = TxStatus.PENDING,
            createdAt = createdAt,
            note = "${upiAccount.provider.displayName} • ${upiAccount.upiId}",
            createdAtEpochMs = now,
          )
        WalletPayoutResult.Submitted(transaction = pendingTx, message = msg)
      }.getOrElse { err ->
        WalletPayoutResult.Rejected(err.message ?: "Payout failed.")
      }
    }

  private fun formatEpoch(epochMs: Long): String {
    val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
    return fmt.format(java.util.Date(epochMs))
  }

  private data class HttpResp(val statusCode: Int, val body: String)

  private suspend fun requestJson(method: String, urlString: String, jsonBody: String?): HttpResp {
    val bearerToken = runCatching { idTokenProvider?.invoke()?.trim()?.takeIf { it.isNotEmpty() } }.getOrNull()
    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
      requestMethod = method
      connectTimeout = 8000
      readTimeout = 8000
      setRequestProperty("Accept", "application/json")
      if (bearerToken != null) {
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
      return HttpResp(statusCode = code, body = text)
    } finally {
      conn.disconnect()
    }
  }

  private fun parseVerificationStatus(
    raw: String?,
    verified: Boolean,
    expiresAtEpochMs: Long?,
    nowEpochMs: Long,
    fallback: UpiVerificationStatus =
      if (verified) UpiVerificationStatus.VERIFIED else UpiVerificationStatus.NOT_VERIFIED,
  ): UpiVerificationStatus {
    if (expiresAtEpochMs != null && expiresAtEpochMs > 0L && expiresAtEpochMs <= nowEpochMs) {
      return UpiVerificationStatus.REVERIFICATION_REQUIRED
    }
    val norm = raw?.trim()?.uppercase().orEmpty()
    val matched = UpiVerificationStatus.entries.firstOrNull { it.name == norm }
    return matched ?: fallback
  }

  private fun parseErrorMessage(body: String): String? =
    PnpJson.parseObject(body)?.get("message") as? String

  private fun encodeQuery(value: String): String =
    java.net.URLEncoder.encode(value, Charsets.UTF_8.name())
}
