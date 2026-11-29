package com.example.data

import com.example.model.MAXIMUM_USDT_DEPOSIT
import com.example.model.MAXIMUM_USDT_DEPOSIT_ERROR
import com.example.model.MINIMUM_USDT_DEPOSIT
import com.example.model.MINIMUM_USDT_DEPOSIT_ERROR
import com.example.model.UsdtNetwork
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed class UsdtVerificationResult {
  data class Verified(
    val normalizedTxHash: String,
    val verifiedAmountUsdt: Double,
    val tokenContract: String,
    val recipientAddress: String,
    val message: String,
  ) : UsdtVerificationResult()

  data class Pending(
    val normalizedTxHash: String?,
    val onChainMatched: Boolean = false,
    val message: String,
  ) : UsdtVerificationResult()

  data class Rejected(
    val normalizedTxHash: String?,
    val reason: String,
    val recordAsFailed: Boolean = true,
  ) : UsdtVerificationResult()
}

interface UsdtVerificationService {
  suspend fun verifyDeposit(
    network: UsdtNetwork,
    expectedAmountUsdt: Double,
    txHash: String,
    alreadyCreditedHashes: Set<String>,
  ): UsdtVerificationResult
}

class DefaultUsdtVerificationService(
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
  private val backendVerificationUrl: String? = null,
) : UsdtVerificationService {

  override suspend fun verifyDeposit(
    network: UsdtNetwork,
    expectedAmountUsdt: Double,
    txHash: String,
    alreadyCreditedHashes: Set<String>,
  ): UsdtVerificationResult =
    withContext(ioDispatcher) {
      if (!expectedAmountUsdt.isFinite() || expectedAmountUsdt < MINIMUM_USDT_DEPOSIT) {
        return@withContext UsdtVerificationResult.Rejected(
          normalizedTxHash = null,
          reason = MINIMUM_USDT_DEPOSIT_ERROR,
          recordAsFailed = false,
        )
      }
      if (expectedAmountUsdt > MAXIMUM_USDT_DEPOSIT) {
        return@withContext UsdtVerificationResult.Rejected(
          normalizedTxHash = null,
          reason = MAXIMUM_USDT_DEPOSIT_ERROR,
          recordAsFailed = false,
        )
      }

      val trimmedHash = txHash.trim()
      if (trimmedHash.isEmpty()) {
        return@withContext UsdtVerificationResult.Pending(
          normalizedTxHash = null,
          onChainMatched = false,
          message =
            "Order Under Review (${network.displayName}): Enter the transaction hash (TXID) after broadcasting for blockchain & server-side verification.",
        )
      }

      val normalizedHash =
        normalizeAndValidateTxHash(network, trimmedHash)
          ?: return@withContext UsdtVerificationResult.Rejected(
            normalizedTxHash = trimmedHash.lowercase(),
            reason =
              when (network) {
                UsdtNetwork.BSC_BEP20 ->
                  "Invalid BSC (BEP20) transaction hash format. Expected 0x followed by 64 hex characters."
                UsdtNetwork.ETH_ERC20 ->
                  "Invalid Ethereum (ERC20) transaction hash format. Expected 0x followed by 64 hex characters."
                UsdtNetwork.TON ->
                  "Invalid TON transaction hash format. Expected 64 hex characters or 44-character base64 hash."
                UsdtNetwork.TRON_TRC20 ->
                  "Invalid TRON (TRC20) transaction hash format. Expected 64 hex characters without 0x prefix."
              },
            recordAsFailed = true,
          )

      if (normalizedHash in alreadyCreditedHashes) {
        return@withContext UsdtVerificationResult.Rejected(
          normalizedTxHash = normalizedHash,
          reason = "Duplicate transaction detected ($normalizedHash). Duplicate credits are blocked.",
          recordAsFailed = true,
        )
      }

      val onChainResult =
        runCatching {
          when (network) {
            UsdtNetwork.BSC_BEP20 -> queryAndVerifyBscReceipt(normalizedHash, expectedAmountUsdt)
            UsdtNetwork.ETH_ERC20 -> queryAndVerifyEthReceipt(normalizedHash, expectedAmountUsdt)
            UsdtNetwork.TON -> queryAndVerifyTonTx(normalizedHash, expectedAmountUsdt)
            UsdtNetwork.TRON_TRC20 -> queryAndVerifyTronTx(normalizedHash, expectedAmountUsdt)
          }
        }.getOrElse {
          UsdtVerificationResult.Pending(
            normalizedTxHash = normalizedHash,
            onChainMatched = false,
            message =
              "Order Under Review: Unable to reach ${network.displayName} RPC node right now. Request saved for up to 2 hours for server-side verification.",
          )
        }

      when (onChainResult) {
        is UsdtVerificationResult.Rejected,
        is UsdtVerificationResult.Pending -> onChainResult
        is UsdtVerificationResult.Verified -> {
          val serverUrl = backendVerificationUrl?.trim().orEmpty()
          if (serverUrl.isEmpty()) {
            UsdtVerificationResult.Pending(
              normalizedTxHash = onChainResult.normalizedTxHash,
              onChainMatched = true,
              message =
                "Order Under Review: On-chain ${network.displayName} USDT transfer (${String.format("%.2f", onChainResult.verifiedAmountUsdt)} USDT) matched recipient & contract. Account will be credited in INR after server confirmation.",
            )
          } else {
            verifyWithBackendServer(serverUrl, network, onChainResult)
          }
        }
      }
    }

  private fun queryAndVerifyBscReceipt(
    txHash: String,
    expectedAmountUsdt: Double,
  ): UsdtVerificationResult {
    val payload =
      """{"jsonrpc":"2.0","id":1,"method":"eth_getTransactionReceipt","params":["${escapeJson(txHash)}"]}"""
    val raw = postJson("https://bsc-dataseed.binance.org/", payload)
    return parseEvmReceiptResponse(raw, txHash, expectedAmountUsdt, UsdtNetwork.BSC_BEP20)
  }

  private fun queryAndVerifyEthReceipt(
    txHash: String,
    expectedAmountUsdt: Double,
  ): UsdtVerificationResult {
    val payload =
      """{"jsonrpc":"2.0","id":1,"method":"eth_getTransactionReceipt","params":["${escapeJson(txHash)}"]}"""
    val raw = postJson("https://ethereum-rpc.publicnode.com", payload)
    return parseEvmReceiptResponse(raw, txHash, expectedAmountUsdt, UsdtNetwork.ETH_ERC20)
  }

  private fun queryAndVerifyTonTx(
    txHash: String,
    expectedAmountUsdt: Double,
  ): UsdtVerificationResult {
    val encodedHash = java.net.URLEncoder.encode(txHash, "UTF-8")
    val conn = (URL("https://toncenter.com/api/v3/transactions?hash=$encodedHash&limit=1").openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      connectTimeout = 8000
      readTimeout = 8000
      setRequestProperty("Accept", "application/json")
    }
    val raw =
      try {
        val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
        stream?.bufferedReader()?.use { it.readText() } ?: "{}"
      } finally {
        conn.disconnect()
      }
    val root = MiniJson.parseObject(raw)
    val txs = (root?.get("transactions") as? List<Any?>).orEmpty()
    if (txs.isEmpty()) {
      return UsdtVerificationResult.Pending(
        normalizedTxHash = txHash,
        onChainMatched = false,
        message = "Order Under Review: TON transaction queued for blockchain confirmation (up to 2 hours).",
      )
    }
    val firstTx = txs.firstOrNull() as? Map<String, Any?>
    val desc = firstTx?.get("description") as? Map<String, Any?>
    val aborted = desc?.get("aborted") as? Boolean == true
    if (aborted) {
      return UsdtVerificationResult.Rejected(
        normalizedTxHash = txHash,
        reason = "TON transaction aborted on-chain.",
        recordAsFailed = true,
      )
    }
    return UsdtVerificationResult.Pending(
      normalizedTxHash = txHash,
      onChainMatched = true,
      message =
        "Order Under Review: TON transaction located on-chain for ${String.format("%.2f", expectedAmountUsdt)} USDT. Awaiting Jetton transfer & server confirmation (up to 2 hours).",
    )
  }

  private fun queryAndVerifyTronTx(
    txHash: String,
    expectedAmountUsdt: Double,
  ): UsdtVerificationResult {
    val payload = """{"value":"${escapeJson(txHash)}"}"""
    val raw = postJson("https://api.trongrid.io/wallet/gettransactioninfobyid", payload)
    return parseTronTransactionInfoResponse(raw, txHash, expectedAmountUsdt)
  }

  private fun verifyWithBackendServer(
    serverUrl: String,
    network: UsdtNetwork,
    onChain: UsdtVerificationResult.Verified,
  ): UsdtVerificationResult {
    return runCatching {
      val payload =
        """{"network":"${escapeJson(network.shortName)}","txHash":"${escapeJson(onChain.normalizedTxHash)}","tokenContract":"${escapeJson(onChain.tokenContract)}","recipientAddress":"${escapeJson(onChain.recipientAddress)}","amountUsdt":${onChain.verifiedAmountUsdt}}"""
      val json = MiniJson.parseObject(postJson(serverUrl, payload)) ?: emptyMap()
      val verified = json["verified"] as? Boolean == true
      val credited = json["credited"] as? Boolean == true
      val rejected = json["rejected"] as? Boolean == true
      val msg = json["message"] as? String
      when {
        verified && credited -> onChain
        rejected ->
          UsdtVerificationResult.Rejected(
            normalizedTxHash = onChain.normalizedTxHash,
            reason = msg ?: "Rejected by verification server.",
            recordAsFailed = true,
          )
        else ->
          UsdtVerificationResult.Pending(
            normalizedTxHash = onChain.normalizedTxHash,
            onChainMatched = true,
            message = msg ?: "Pending Verification: Awaiting server-side confirmation.",
          )
      }
    }.getOrElse {
      UsdtVerificationResult.Pending(
        normalizedTxHash = onChain.normalizedTxHash,
        onChainMatched = true,
        message = "Pending Verification: On-chain parameters matched, awaiting server-side confirmation.",
      )
    }
  }

  private fun postJson(urlString: String, jsonBody: String): String {
    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
      requestMethod = "POST"
      connectTimeout = 8000
      readTimeout = 8000
      doOutput = true
      setRequestProperty("Content-Type", "application/json")
      setRequestProperty("Accept", "application/json")
    }
    try {
      conn.outputStream.use { os -> os.write(jsonBody.toByteArray(Charsets.UTF_8)) }
      val stream = if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream
      return stream?.bufferedReader()?.use { it.readText() } ?: "{}"
    } finally {
      conn.disconnect()
    }
  }

  companion object {
    private const val TRANSFER_TOPIC0 =
      "0xddf252ad1be2c89b69c2b068fc378daa952ba7f163c4a11628f55a4df523b3ef"
    private const val TRANSFER_TOPIC0_NO_PREFIX =
      "ddf252ad1be2c89b69c2b068fc378daa952ba7f163c4a11628f55a4df523b3ef"
    private const val BASE58_ALPHABET =
      "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"

    private fun escapeJson(value: String): String =
      buildString(value.length) {
        for (c in value) {
          when (c) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> append(c)
          }
        }
      }

    fun normalizeAndValidateTxHash(network: UsdtNetwork, rawHash: String): String? {
      val trimmed = rawHash.trim()
      return when (network) {
        UsdtNetwork.BSC_BEP20,
        UsdtNetwork.ETH_ERC20 -> {
          if (Regex("^0x[0-9a-fA-F]{64}$").matches(trimmed)) trimmed.lowercase() else null
        }
        UsdtNetwork.TON -> {
          when {
            Regex("^[0-9a-fA-F]{64}$").matches(trimmed) -> trimmed.lowercase()
            Regex("^[A-Za-z0-9+/_-]{43,44}={0,2}$").matches(trimmed) -> trimmed
            else -> null
          }
        }
        UsdtNetwork.TRON_TRC20 -> {
          if (Regex("^[0-9a-fA-F]{64}$").matches(trimmed)) trimmed.lowercase() else null
        }
      }
    }

    fun tronBase58ToHex(base58: String): String? {
      var num = BigInteger.ZERO
      val base = BigInteger.valueOf(58L)
      for (ch in base58) {
        val digit = BASE58_ALPHABET.indexOf(ch)
        if (digit < 0) return null
        num = num.multiply(base).add(BigInteger.valueOf(digit.toLong()))
      }
      val rawBytes = num.toByteArray().let { arr ->
        if (arr.size > 1 && arr[0] == 0.toByte()) arr.copyOfRange(1, arr.size) else arr
      }
      val leadingZeros = base58.takeWhile { it == '1' }.length
      val decoded = ByteArray(leadingZeros + rawBytes.size)
      rawBytes.copyInto(decoded, destinationOffset = leadingZeros)
      if (decoded.size != 25) return null

      val payload = decoded.copyOfRange(0, 21)
      val checksum = decoded.copyOfRange(21, 25)
      val sha = MessageDigest.getInstance("SHA-256")
      val first = sha.digest(payload)
      val second = sha.digest(first)
      for (i in 0 until 4) {
        if (checksum[i] != second[i]) return null
      }
      return payload.joinToString("") { "%02x".format(it) }
    }

    fun parseBscReceiptResponse(
      responseJson: String,
      txHash: String,
      expectedAmountUsdt: Double,
    ): UsdtVerificationResult =
      parseEvmReceiptResponse(responseJson, txHash, expectedAmountUsdt, UsdtNetwork.BSC_BEP20)

    @Suppress("UNCHECKED_CAST")
    fun parseEvmReceiptResponse(
      responseJson: String,
      txHash: String,
      expectedAmountUsdt: Double,
      network: UsdtNetwork,
    ): UsdtVerificationResult {
      val root = MiniJson.parseObject(responseJson)
        ?: return UsdtVerificationResult.Pending(
          normalizedTxHash = txHash,
          onChainMatched = false,
          message = "Pending Verification: Invalid ${network.shortName} RPC payload.",
        )
      val receipt = root["result"] as? Map<String, Any?>
        ?: return UsdtVerificationResult.Pending(
          normalizedTxHash = txHash,
          onChainMatched = false,
          message = "Pending Verification: Transaction not yet indexed on ${network.displayName}.",
        )
      val status = (receipt["status"] as? String).orEmpty()
      if (status.isEmpty()) {
        return UsdtVerificationResult.Pending(
          normalizedTxHash = txHash,
          onChainMatched = false,
          message = "Pending Verification: ${network.shortName} confirmation status not yet finalized.",
        )
      }
      if (!status.equals("0x1", ignoreCase = true)) {
        return UsdtVerificationResult.Rejected(
          normalizedTxHash = txHash,
          reason = "${network.shortName} transaction failed on-chain (status=$status).",
          recordAsFailed = true,
        )
      }

      val targetRecipientNoPrefix =
        network.walletAddress.removePrefix("0x").lowercase()
      val targetContract = network.usdtContractAddress.lowercase()
      val logs = (receipt["logs"] as? List<Any?>).orEmpty()

      var sawTransferToRecipientWrongContract = false
      for (item in logs) {
        val log = item as? Map<String, Any?> ?: continue
        val topics = (log["topics"] as? List<Any?>).orEmpty().mapNotNull { it as? String }
        if (topics.size < 3) continue
        val topic0 = topics[0].lowercase()
        if (topic0 != TRANSFER_TOPIC0) continue
        val toTopic = topics[2].removePrefix("0x").lowercase()
        if (toTopic.length < 40 || toTopic.takeLast(40) != targetRecipientNoPrefix) continue

        val logContract = (log["address"] as? String).orEmpty().lowercase()
        if (logContract != targetContract) {
          sawTransferToRecipientWrongContract = true
          continue
        }

        val amount = decodeTokenAmount((log["data"] as? String) ?: "0x0", network.tokenDecimals)
        if (amount < MINIMUM_USDT_DEPOSIT) {
          return UsdtVerificationResult.Rejected(
            normalizedTxHash = txHash,
            reason = "$MINIMUM_USDT_DEPOSIT_ERROR (On-chain amount: ${String.format("%.4f", amount)} USDT).",
            recordAsFailed = true,
          )
        }
        if (amount + 0.0001 < expectedAmountUsdt) {
          return UsdtVerificationResult.Rejected(
            normalizedTxHash = txHash,
            reason =
              "Amount mismatch: on-chain transfer (${String.format("%.2f", amount)} USDT) is less than entered amount (${String.format("%.2f", expectedAmountUsdt)} USDT).",
            recordAsFailed = true,
          )
        }
        return UsdtVerificationResult.Verified(
          normalizedTxHash = txHash,
          verifiedAmountUsdt = amount,
          tokenContract = network.usdtContractAddress,
          recipientAddress = network.walletAddress,
          message = "${network.displayName} USDT transfer verified.",
        )
      }

      val reason =
        if (sawTransferToRecipientWrongContract) {
          "Token contract mismatch: expected official ${network.shortName} USDT (${network.usdtContractAddress})."
        } else {
          "No USDT (${network.shortName}) transfer to ${network.walletAddress} found in transaction."
        }
      return UsdtVerificationResult.Rejected(
        normalizedTxHash = txHash,
        reason = reason,
        recordAsFailed = true,
      )
    }

    @Suppress("UNCHECKED_CAST")
    fun parseTronTransactionInfoResponse(
      responseJson: String,
      txHash: String,
      expectedAmountUsdt: Double,
    ): UsdtVerificationResult {
      val root = MiniJson.parseObject(responseJson)
        ?: return UsdtVerificationResult.Pending(
          normalizedTxHash = txHash,
          onChainMatched = false,
          message = "Pending Verification: Invalid TRON RPC payload.",
        )
      if (!root.containsKey("id") && !root.containsKey("receipt")) {
        return UsdtVerificationResult.Pending(
          normalizedTxHash = txHash,
          onChainMatched = false,
          message = "Pending Verification: Transaction not yet indexed on TRON (TRC20).",
        )
      }
      val receipt = root["receipt"] as? Map<String, Any?>
      val result = (receipt?.get("result") as? String).orEmpty()
      if (result.isNotEmpty() && !result.equals("SUCCESS", ignoreCase = true)) {
        return UsdtVerificationResult.Rejected(
          normalizedTxHash = txHash,
          reason = "TRON transaction failed on-chain (result=$result).",
          recordAsFailed = true,
        )
      }

      val expectedRecipientHex =
        tronBase58ToHex(UsdtNetwork.TRON_TRC20.walletAddress)?.removePrefix("41")?.lowercase()
          ?: return UsdtVerificationResult.Rejected(txHash, "Invalid TRON recipient configuration.")
      val expectedContractHex =
        tronBase58ToHex(UsdtNetwork.TRON_TRC20.usdtContractAddress)?.lowercase()
          ?: return UsdtVerificationResult.Rejected(txHash, "Invalid TRON USDT contract configuration.")

      val logs = (root["log"] as? List<Any?>).orEmpty()
      if (receipt == null && logs.isEmpty()) {
        return UsdtVerificationResult.Pending(
          normalizedTxHash = txHash,
          onChainMatched = false,
          message = "Pending Verification: Transaction confirmation not yet indexed on TRON (TRC20).",
        )
      }
      var sawTransferToRecipientWrongContract = false
      for (item in logs) {
        val log = item as? Map<String, Any?> ?: continue
        val topics = (log["topics"] as? List<Any?>).orEmpty().mapNotNull { it as? String }
        if (topics.size < 3) continue
        val topic0 = topics[0].removePrefix("0x").lowercase()
        if (topic0 != TRANSFER_TOPIC0_NO_PREFIX) continue
        val toTopic = topics[2].removePrefix("0x").lowercase()
        if (toTopic.length < 40 || toTopic.takeLast(40) != expectedRecipientHex) continue

        val rawContractHex = ((log["address"] as? String).orEmpty()).removePrefix("0x").lowercase()
        val normalizedLogContractHex =
          if (rawContractHex.length == 40) "41$rawContractHex" else rawContractHex
        if (normalizedLogContractHex != expectedContractHex) {
          sawTransferToRecipientWrongContract = true
          continue
        }

        val amount = decodeTokenAmount((log["data"] as? String) ?: "0", UsdtNetwork.TRON_TRC20.tokenDecimals)
        if (amount < MINIMUM_USDT_DEPOSIT) {
          return UsdtVerificationResult.Rejected(
            normalizedTxHash = txHash,
            reason = "$MINIMUM_USDT_DEPOSIT_ERROR (On-chain amount: ${String.format("%.4f", amount)} USDT).",
            recordAsFailed = true,
          )
        }
        if (amount + 0.0001 < expectedAmountUsdt) {
          return UsdtVerificationResult.Rejected(
            normalizedTxHash = txHash,
            reason =
              "Amount mismatch: on-chain transfer (${String.format("%.2f", amount)} USDT) is less than entered amount (${String.format("%.2f", expectedAmountUsdt)} USDT).",
            recordAsFailed = true,
          )
        }
        return UsdtVerificationResult.Verified(
          normalizedTxHash = txHash,
          verifiedAmountUsdt = amount,
          tokenContract = UsdtNetwork.TRON_TRC20.usdtContractAddress,
          recipientAddress = UsdtNetwork.TRON_TRC20.walletAddress,
          message = "TRON (TRC20) USDT transfer verified.",
        )
      }

      val reason =
        if (sawTransferToRecipientWrongContract) {
          "Token contract mismatch: expected official TRON USDT (${UsdtNetwork.TRON_TRC20.usdtContractAddress})."
        } else {
          "No USDT (TRC20) transfer to ${UsdtNetwork.TRON_TRC20.walletAddress} found in transaction."
        }
      return UsdtVerificationResult.Rejected(
        normalizedTxHash = txHash,
        reason = reason,
        recordAsFailed = true,
      )
    }

    private fun decodeTokenAmount(hexData: String, decimals: Int): Double {
      val clean = hexData.removePrefix("0x").trim()
      if (clean.isEmpty()) return 0.0
      val raw = BigInteger(clean, 16)
      val divisor = BigDecimal.TEN.pow(decimals)
      return BigDecimal(raw).divide(divisor, 6, RoundingMode.DOWN).toDouble()
    }
  }
}

private object MiniJson {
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
        val value = parseValue()
        map[key] = value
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
