package com.example.data

import com.example.BuildConfig
import com.example.model.ProviderVerificationStatus
import com.example.model.isValidTransactionId
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Payment provider verification bridge.
 *
 * When AUTH_API_BASE_URL is configured, queries the authorized HTTPS verification endpoint to
 * validate UTR / Transaction ID against bank / provider records. When no external provider API is
 * configured, never fabricates verification — explicitly returns [ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED]
 * so an administrator must inspect the bank statement / provider dashboard before approving.
 */
interface PaymentProviderVerifier {
  val isProviderApiConfigured: Boolean

  suspend fun verifyTransactionRecord(
    transactionId: String,
    expectedAmountInr: Double,
    methodLabel: String,
    existingApprovedOrPendingTxIds: Set<String>,
  ): ProviderVerificationOutcome
}

data class ProviderVerificationOutcome(
  val status: ProviderVerificationStatus,
  val isDuplicate: Boolean,
  val verifiedByExternalProvider: Boolean,
  val message: String,
)

class HttpPaymentProviderVerifier(
  private val baseUrl: String = BuildConfig.AUTH_API_BASE_URL,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
  private val idTokenProvider: (suspend () -> String?)? = null,
) : PaymentProviderVerifier {

  override val isProviderApiConfigured: Boolean
    get() = baseUrl.trim().startsWith("https://", ignoreCase = true)

  override suspend fun verifyTransactionRecord(
    transactionId: String,
    expectedAmountInr: Double,
    methodLabel: String,
    existingApprovedOrPendingTxIds: Set<String>,
  ): ProviderVerificationOutcome =
    withContext(ioDispatcher) {
      val cleanTx = transactionId.trim()
      if (!isValidTransactionId(cleanTx)) {
        return@withContext ProviderVerificationOutcome(
          status = ProviderVerificationStatus.REJECTED,
          isDuplicate = false,
          verifiedByExternalProvider = false,
          message = "Invalid Transaction ID / UTR format (8–64 alphanumeric characters).",
        )
      }

      if (existingApprovedOrPendingTxIds.any { it.equals(cleanTx, ignoreCase = true) }) {
        return@withContext ProviderVerificationOutcome(
          status = ProviderVerificationStatus.DUPLICATE_TRANSACTION,
          isDuplicate = true,
          verifiedByExternalProvider = false,
          message = "Duplicate Transaction ID / UTR ($cleanTx) already exists in records.",
        )
      }

      if (!isProviderApiConfigured) {
        return@withContext ProviderVerificationOutcome(
          status = ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED,
          isDuplicate = false,
          verifiedByExternalProvider = false,
          message =
            "Payment provider API not configured. Admin must verify UTR $cleanTx against bank/provider records before approval.",
        )
      }

      val bearerToken = runCatching { idTokenProvider?.invoke()?.trim()?.takeIf { it.isNotEmpty() } }.getOrNull()
      runCatching {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val url = URL("$cleanBase/payments/verify-utr")
        val conn =
          (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            if (bearerToken != null) {
              setRequestProperty("Authorization", "Bearer $bearerToken")
            }
          }
        val body =
          """{"transactionId":"${cleanTx.replace("\"", "")}","expectedAmountInr":$expectedAmountInr,"method":"${methodLabel.replace("\"", "")}"}"""
        conn.outputStream.use { it.write(body.toByteArray(StandardCharsets.UTF_8)) }
        val code = conn.responseCode
        val respText =
          (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()
            ?.use { it.readText() }
            .orEmpty()
        conn.disconnect()

        if (code in 200..299 && respText.contains("\"verified\":true", ignoreCase = true)) {
          ProviderVerificationOutcome(
            status = ProviderVerificationStatus.VERIFIED_BY_PROVIDER,
            isDuplicate = false,
            verifiedByExternalProvider = true,
            message = "Confirmed by authorized payment provider API for UTR $cleanTx.",
          )
        } else if (code in 200..299 && respText.contains("\"duplicate\":true", ignoreCase = true)) {
          ProviderVerificationOutcome(
            status = ProviderVerificationStatus.DUPLICATE_TRANSACTION,
            isDuplicate = true,
            verifiedByExternalProvider = false,
            message = "Duplicate transaction reported by payment provider for UTR $cleanTx.",
          )
        } else {
          ProviderVerificationOutcome(
            status = ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED,
            isDuplicate = false,
            verifiedByExternalProvider = false,
            message = "Provider check HTTP $code; manual bank statement verification required.",
          )
        }
      }.getOrElse { err ->
        ProviderVerificationOutcome(
          status = ProviderVerificationStatus.MANUAL_ADMIN_REQUIRED,
          isDuplicate = false,
          verifiedByExternalProvider = false,
          message =
            "Provider API unreachable (${err.localizedMessage ?: "network error"}); manual admin bank verification required.",
        )
      }
    }

  companion object {
    fun verifyWebhookHmacSha256(payload: String, signatureHex: String, secret: String): Boolean {
      if (secret.isBlank() || signatureHex.isBlank()) return false
      return runCatching {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256"))
        val digest = mac.doFinal(payload.toByteArray(StandardCharsets.UTF_8))
        val expected = digest.joinToString("") { "%02x".format(it) }
        expected.equals(signatureHex.trim(), ignoreCase = true)
      }.getOrDefault(false)
    }
  }
}
