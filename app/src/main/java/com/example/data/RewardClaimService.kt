package com.example.data

import com.example.model.DAILY_REWARD_RULE
import com.example.model.LIFETIME_REWARD_RULES
import com.example.model.RewardType
import com.example.model.SPECIAL_REWARD_RULE
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class RewardClaimResult {
  data class ClaimedPendingSettlement(
    val rewardId: String,
    val rewardType: RewardType,
    val rewardAmountInr: Double,
    val message: String,
  ) : RewardClaimResult()

  data class ClaimedVerified(
    val rewardId: String,
    val rewardType: RewardType,
    val rewardAmountInr: Double,
    val message: String,
  ) : RewardClaimResult()

  data class Rejected(
    val reason: String,
  ) : RewardClaimResult()
}

interface RewardClaimService {
  suspend fun claimReward(
    rewardId: String,
    rewardType: RewardType,
    lifetimeTotal: Double,
    dailyTotal: Double,
    claimedLifetime: Set<String>,
    claimedDaily: Boolean,
  ): RewardClaimResult
}

class DefaultRewardClaimService(
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
  private val backendClaimUrl: String? = null,
) : RewardClaimService {

  override suspend fun claimReward(
    rewardId: String,
    rewardType: RewardType,
    lifetimeTotal: Double,
    dailyTotal: Double,
    claimedLifetime: Set<String>,
    claimedDaily: Boolean,
  ): RewardClaimResult =
    withContext(ioDispatcher) {
      val cleanId = rewardId.trim()
      val resolvedRewardAmount: Double =
        when (rewardType) {
          RewardType.DAILY -> {
            if (cleanId != DAILY_REWARD_RULE.id) {
              return@withContext RewardClaimResult.Rejected("Unknown daily reward ID.")
            }
            if (claimedDaily) {
              return@withContext RewardClaimResult.Rejected("Daily reward already claimed.")
            }
            if (dailyTotal < DAILY_REWARD_RULE.amount) {
              return@withContext RewardClaimResult.Rejected(
                "Complete ₹50,000 daily adding target before claiming."
              )
            }
            DAILY_REWARD_RULE.reward
          }
          RewardType.LIFETIME -> {
            if (cleanId == SPECIAL_REWARD_RULE.id || cleanId == "life_100000") {
              if (cleanId in claimedLifetime || SPECIAL_REWARD_RULE.id in claimedLifetime || "life_100000" in claimedLifetime) {
                return@withContext RewardClaimResult.Rejected("₹1,500 Lifetime reward already claimed.")
              }
              if (lifetimeTotal < SPECIAL_REWARD_RULE.unlockAt) {
                return@withContext RewardClaimResult.Rejected(
                  "Unlock only after ₹2,00,000 lifetime adding."
                )
              }
              SPECIAL_REWARD_RULE.reward
            } else {
              val rule =
                LIFETIME_REWARD_RULES.firstOrNull { it.id == cleanId }
                  ?: return@withContext RewardClaimResult.Rejected("Unknown lifetime reward ID.")
              if (rule.id in claimedLifetime) {
                return@withContext RewardClaimResult.Rejected("Lifetime reward already claimed.")
              }
              if (lifetimeTotal < rule.unlockAt) {
                return@withContext RewardClaimResult.Rejected("Lifetime adding target not reached.")
              }
              rule.reward
            }
          }
        }

      val apiUrl = backendClaimUrl?.trim().orEmpty()
      if (apiUrl.isEmpty()) {
        return@withContext RewardClaimResult.ClaimedPendingSettlement(
          rewardId = cleanId,
          rewardType = rewardType,
          rewardAmountInr = resolvedRewardAmount,
          message =
            "Reward claim for ₹${resolvedRewardAmount.toInt()} recorded as Pending Verification. Balance remains unchanged until backend settlement.",
        )
      }

      runCatching {
        val payload =
          """{"rewardId":"${escapeJson(cleanId)}","rewardType":"${rewardType.apiValue}","lifetimeTotal":$lifetimeTotal,"dailyTotal":$dailyTotal}"""
        val response = postJson(apiUrl, payload)
        if (response.statusCode in 200..299) {
          RewardClaimResult.ClaimedVerified(
            rewardId = cleanId,
            rewardType = rewardType,
            rewardAmountInr = resolvedRewardAmount,
            message = "Reward ₹${resolvedRewardAmount.toInt()} claimed and verified by backend.",
          )
        } else {
          RewardClaimResult.Rejected(
            response.body.ifBlank { "Claim failed (HTTP ${response.statusCode})." }
          )
        }
      }.getOrElse {
        RewardClaimResult.ClaimedPendingSettlement(
          rewardId = cleanId,
          rewardType = rewardType,
          rewardAmountInr = resolvedRewardAmount,
          message =
            "Reward claim saved for server verification (₹${resolvedRewardAmount.toInt()}). Balance remains unchanged until backend settlement.",
        )
      }
    }

  private data class HttpResponse(val statusCode: Int, val body: String)

  private fun postJson(urlString: String, jsonBody: String): HttpResponse {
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
      val code = conn.responseCode
      val stream = if (code in 200..299) conn.inputStream else conn.errorStream
      val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
      return HttpResponse(statusCode = code, body = text)
    } finally {
      conn.disconnect()
    }
  }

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
}
