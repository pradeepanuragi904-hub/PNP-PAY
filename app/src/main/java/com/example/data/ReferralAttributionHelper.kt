package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.model.PendingReferralAttribution
import com.example.model.REFERRAL_APK_DOWNLOAD_URL
import com.example.model.ReferralAttributionSource
import com.example.model.normalizeReferralCode
import java.net.URLDecoder

object ReferralAttributionHelper {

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

  fun buildReferralShareText(invitationLink: String, invitationCode: String): String =
    "Join PNP Pay using my referral link: $invitationLink (Code: $invitationCode)"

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

  fun buildApkDownloadUrl(referralCode: String): String {
    val clean = normalizeReferralCode(referralCode)
    return if (clean.isEmpty()) REFERRAL_APK_DOWNLOAD_URL
    else "$REFERRAL_APK_DOWNLOAD_URL?ref=$clean"
  }

  fun openApkDownload(context: Context, referralCode: String): Boolean {
    val url = buildApkDownloadUrl(referralCode)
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
