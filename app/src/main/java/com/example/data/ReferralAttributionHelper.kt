package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.BuildConfig
import com.example.model.PendingReferralAttribution
import com.example.model.REFERRAL_APK_DOWNLOAD_URL
import com.example.model.ReferralAttributionSource
import com.example.model.normalizeInvitationLink
import com.example.model.normalizeReferralCode
import java.net.URLDecoder

object ReferralAttributionHelper {

  private const val CLIPBOARD_REF_PREFIX = "pnppay-ref:"

  fun configuredApkDownloadUrl(): String =
    BuildConfig.PNP_APK_DOWNLOAD_URL.trim().ifEmpty { REFERRAL_APK_DOWNLOAD_URL.trim() }

  fun isApkDownloadConfigured(baseUrl: String = configuredApkDownloadUrl()): Boolean {
    val clean = baseUrl.trim()
    if (clean.isEmpty()) return false
    if (!clean.startsWith("https://", ignoreCase = true)) return false
    if (clean.contains("github.com/pnppay/pnppay-android", ignoreCase = true)) return false
    return true
  }

  fun parseClipboardReferralToken(
    rawText: String?,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): PendingReferralAttribution? {
    val raw = rawText?.trim().orEmpty()
    if (raw.isEmpty()) return null
    if (raw.startsWith(CLIPBOARD_REF_PREFIX, ignoreCase = true)) {
      val code = normalizeReferralCode(raw.substring(CLIPBOARD_REF_PREFIX.length))
      if (code.length !in 3..64 || !code.all { it.isLetterOrDigit() || it == '-' || it == '_' }) {
        return null
      }
      return PendingReferralAttribution(
        referralCode = code,
        source = ReferralAttributionSource.INSTALL_REFERRER,
        capturedAtEpochMs = nowEpochMs,
        apkDownloaded = true,
        rawUri = "pnppay://invite?ref=$code&apk=1",
      )
    }
    if (raw.contains("pnp-pay.vercel.app", ignoreCase = true) ||
      raw.contains("/invite", ignoreCase = true) ||
      raw.startsWith("pnppay://", ignoreCase = true)
    ) {
      return parseReferralUri(raw, sourceHint = ReferralAttributionSource.INSTALL_REFERRER, nowEpochMs = nowEpochMs)
    }
    return null
  }

  fun parseReferralUri(
    uriString: String?,
    sourceHint: ReferralAttributionSource? = null,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): PendingReferralAttribution? {
    val raw = uriString?.trim().orEmpty()
    if (raw.isEmpty()) return null

    val lower = raw.lowercase()
    val inferredSource =
      sourceHint
        ?: when {
          lower.startsWith("pnppay://") -> ReferralAttributionSource.CUSTOM_SCHEME
          lower.contains("referrer=") -> ReferralAttributionSource.INSTALL_REFERRER
          else -> ReferralAttributionSource.APP_LINK
        }

    val queryPart = raw.substringAfter('?', "")
    val queryParams = parseQueryParams(queryPart)

    val directParam =
      queryParams["ref"]
        ?: queryParams["referral"]
        ?: queryParams["code"]
        ?: queryParams["invite"]

    val referrerBlob = queryParams["referrer"]
    val referrerCodeFromBlob =
      if (!referrerBlob.isNullOrBlank()) {
        val decodedBlob = runCatching { URLDecoder.decode(referrerBlob, "UTF-8") }.getOrDefault(referrerBlob)
        val innerParams = parseQueryParams(decodedBlob.trimStart('?'))
        innerParams["ref"]
          ?: innerParams["referral"]
          ?: innerParams["code"]
          ?: decodedBlob.takeIf { !it.contains('=') }
      } else {
        null
      }

    val pathWithoutQuery = raw.substringBefore('?').substringBefore('#')
    val pathSegmentCode =
      when {
        pathWithoutQuery.contains("/invite/", ignoreCase = true) -> {
          pathWithoutQuery.substringAfter("/invite/", "").substringBefore('/').trim()
        }
        lower.startsWith("pnppay://invite/") -> {
          pathWithoutQuery.substringAfter("pnppay://invite/", "").substringBefore('/').trim()
        }
        else -> ""
      }

    val resolvedRaw =
      listOfNotNull(directParam, referrerCodeFromBlob, pathSegmentCode.takeIf { it.isNotEmpty() })
        .firstOrNull { it.isNotBlank() }
        ?: return null

    val normalizedCode = normalizeReferralCode(resolvedRaw)
    if (normalizedCode.length < 3 || normalizedCode.length > 64) return null

    return PendingReferralAttribution(
      referralCode = normalizedCode,
      source = inferredSource,
      capturedAtEpochMs = nowEpochMs,
      apkDownloaded = queryParams["apk"] == "1" || queryParams["downloaded"] == "1",
      rawUri = raw.take(512),
    )
  }

  fun extractReferralFromIntent(
    intent: Intent?,
    nowEpochMs: Long = System.currentTimeMillis(),
  ): PendingReferralAttribution? {
    if (intent == null) return null
    val dataUri = intent.dataString
    parseReferralUri(dataUri, nowEpochMs = nowEpochMs)?.let { return it }

    val extraRef =
      intent.getStringExtra("ref")
        ?: intent.getStringExtra("referral_code")
        ?: intent.getStringExtra("referrer")
    if (!extraRef.isNullOrBlank()) {
      return parseReferralUri(
        uriString = "pnppay://invite?ref=${extraRef.trim()}",
        sourceHint = ReferralAttributionSource.INSTALL_REFERRER,
        nowEpochMs = nowEpochMs,
      )
    }
    return null
  }

  fun buildReferralShareText(invitationLink: String, invitationCode: String): String {
    val cleanLink = normalizeInvitationLink(invitationLink)
    val cleanCode = normalizeReferralCode(invitationCode)
    return if (cleanCode.isNotEmpty()) {
      "Join PNP Pay using my referral link: $cleanLink (Code: $cleanCode)"
    } else {
      "Join PNP Pay: $cleanLink"
    }
  }

  fun shareInviteIntent(
    context: Context,
    invitationLink: String,
    invitationCode: String,
    channelName: String,
  ): Boolean {
    val shareText = buildReferralShareText(invitationLink, invitationCode)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Join PNP Pay")
        putExtra(Intent.EXTRA_TEXT, shareText)
        when (channelName.lowercase()) {
          "whatsapp" -> setPackage("com.whatsapp")
          "telegram" -> setPackage("org.telegram.messenger")
          "facebook" -> setPackage("com.facebook.katana")
        }
      }
    val directedOk =
      if (intent.`package` != null) {
        runCatching {
          intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          context.startActivity(intent)
          true
        }.getOrDefault(false)
      } else {
        false
      }
    if (directedOk) return true

    val chooser =
      Intent.createChooser(
        Intent(Intent.ACTION_SEND).apply {
          type = "text/plain"
          putExtra(Intent.EXTRA_SUBJECT, "Join PNP Pay")
          putExtra(Intent.EXTRA_TEXT, shareText)
        },
        "Share Referral Link",
      ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    return runCatching {
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }

  fun buildApkDownloadUrl(
    referralCode: String,
    baseUrl: String = configuredApkDownloadUrl(),
  ): String {
    if (!isApkDownloadConfigured(baseUrl)) return ""
    val cleanBase = baseUrl.trim()
    val clean = normalizeReferralCode(referralCode)
    if (clean.isEmpty()) return cleanBase
    val sep = if (cleanBase.contains('?')) '&' else '?'
    return "$cleanBase${sep}ref=$clean"
  }

  fun openApkDownload(
    context: Context,
    referralCode: String,
    baseUrl: String = configuredApkDownloadUrl(),
  ): Boolean {
    val url = buildApkDownloadUrl(referralCode, baseUrl)
    if (url.isBlank()) return false
    val viewIntent =
      Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return runCatching {
      context.startActivity(viewIntent)
      true
    }.getOrDefault(false)
  }

  private fun parseQueryParams(query: String): Map<String, String> {
    if (query.isBlank()) return emptyMap()
    val result = LinkedHashMap<String, String>()
    query.split('&').forEach { pair ->
      val eq = pair.indexOf('=')
      if (eq > 0) {
        val rawKey = pair.substring(0, eq).trim()
        val rawVal = pair.substring(eq + 1).trim()
        val key = runCatching { URLDecoder.decode(rawKey, "UTF-8") }.getOrDefault(rawKey).lowercase()
        val value = runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal)
        if (key.isNotEmpty() && value.isNotEmpty()) {
          result[key] = value
        }
      }
    }
    return result
  }
}
