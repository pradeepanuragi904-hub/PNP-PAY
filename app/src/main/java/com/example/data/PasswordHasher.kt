package com.example.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlin.io.encoding.Base64

object AuthCrypto {

  private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
  private const val PBKDF2_PREFIX = "pbkdf2_sha256"
  private const val ITERATIONS = 120_000
  private const val KEY_LENGTH_BITS = 256
  private const val SALT_BYTES = 16
  private val secureRandom = SecureRandom()
  private val urlSafeNoPadBase64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

  fun normalizeMobileNumber(rawMobile: String): String? {
    val trimmed = rawMobile.trim()
    if (trimmed.isEmpty()) return null
    val hasPlus = trimmed.startsWith("+")
    val digits = trimmed.filter { it.isDigit() }
    if (digits.length < 7 || digits.length > 15) return null

    if (hasPlus) {
      if (digits.startsWith("910") && digits.length == 13) {
        return "+91${digits.substring(3)}"
      }
      if (digits.startsWith("0") && digits.length == 11 && digits[1] in '6'..'9') {
        return "+91${digits.substring(1)}"
      }
      return "+$digits"
    }

    if (digits.startsWith("0") && digits.length == 11 && digits[1] in '6'..'9') {
      return "+91${digits.substring(1)}"
    }
    if (digits.length == 10 && digits[0] in '6'..'9') {
      return "+91$digits"
    }
    if (digits.startsWith("910") && digits.length == 13) {
      return "+91${digits.substring(3)}"
    }
    return "+$digits"
  }

  /**
   * Returns ordered candidate keys (canonical E.164 first, then historical raw/unprefixed keys)
   * so legacy accounts saved prior to strict E.164 normalization can still be matched cleanly.
   */
  fun mobileLookupCandidates(rawMobile: String): List<String> {
    val trimmed = rawMobile.trim()
    val canonical = normalizeMobileNumber(trimmed)
    val digits = trimmed.filter { it.isDigit() }
    val candidates = LinkedHashSet<String>()
    if (!canonical.isNullOrBlank()) candidates.add(canonical)
    if (trimmed.isNotEmpty()) candidates.add(trimmed)
    if (digits.length in 7..15) {
      candidates.add("+$digits")
      candidates.add(digits)
    }
    val canonDigits = canonical?.removePrefix("+").orEmpty()
    if (canonDigits.startsWith("91") && canonDigits.length == 12) {
      val local10 = canonDigits.substring(2)
      candidates.add("+91$local10")
      candidates.add("+910$local10")
      candidates.add("91$local10")
      candidates.add("+$local10")
      candidates.add("+0$local10")
      candidates.add("0$local10")
      candidates.add(local10)
    }
    return candidates.toList()
  }

  /**
   * Formats a country-code picker value (e.g. "+91") and local mobile input safely into E.164.
   * Strips leading trunk zeros (e.g. "09876543210" -> "+919876543210") and avoids duplicating
   * the country calling code when a full number was pasted into the field.
   */
  fun combineCountryCodeAndMobile(countryCode: String, rawMobileInput: String): String? {
    val codeDigits = countryCode.filter { it.isDigit() }
    val rawTrimmed = rawMobileInput.trim()
    if (rawTrimmed.startsWith("+")) {
      return normalizeMobileNumber(rawTrimmed)
    }
    var localDigits = rawTrimmed.filter { it.isDigit() }.trimStart('0')
    if (codeDigits.isNotEmpty() &&
      localDigits.startsWith(codeDigits) &&
      localDigits.length - codeDigits.length >= 7
    ) {
      localDigits = localDigits.removePrefix(codeDigits).trimStart('0')
    }
    if (codeDigits == "91" && localDigits.length != 10) {
      return null
    }
    val combined = "$codeDigits$localDigits"
    if (combined.length < 7 || combined.length > 15) return null
    return "+$combined"
  }

  fun validatePasswordStrength(password: String): String? {
    if (password.length < 8) {
      return "Password must be at least 8 characters long."
    }
    if (!password.any { it.isLetter() }) {
      return "Password must contain at least one letter."
    }
    if (!password.any { it.isDigit() }) {
      return "Password must contain at least one number."
    }
    if (password.any { it.isWhitespace() }) {
      return "Password cannot contain spaces."
    }
    return null
  }

  fun generatePermanentUserId(): String {
    val token = UUID.randomUUID().toString().replace("-", "").take(10).uppercase()
    return "PNP-$token"
  }

  fun generateOtpCode(): String {
    val number = secureRandom.nextInt(900_000) + 100_000
    return number.toString()
  }

  fun generateOpaqueToken(): String {
    val bytes = ByteArray(24)
    secureRandom.nextBytes(bytes)
    return urlSafeNoPadBase64.encode(bytes)
  }

  fun hashSecret(secret: String, customSalt: ByteArray? = null): String {
    val salt = customSalt ?: ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
    val hash = pbkdf2(secret.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
    return "$PBKDF2_PREFIX\$$ITERATIONS\$${Base64.Default.encode(salt)}\$${Base64.Default.encode(hash)}"
  }

  fun verifySecret(secret: String, storedHash: String): Boolean {
    if (storedHash.isBlank()) return false
    val parts = storedHash.split("$")
    if (parts.size == 4 && parts[0] == PBKDF2_PREFIX) {
      val iterations = parts[1].toIntOrNull() ?: return false
      if (iterations <= 0) return false
      val salt = runCatching { Base64.Default.decode(parts[2]) }.getOrNull() ?: return false
      val expected = runCatching { Base64.Default.decode(parts[3]) }.getOrNull() ?: return false
      val actual = pbkdf2(secret.toCharArray(), salt, iterations, expected.size * 8)
      return MessageDigest.isEqual(actual, expected)
    }
    return false
  }

  private fun pbkdf2(
    chars: CharArray,
    salt: ByteArray,
    iterations: Int,
    keyLengthBits: Int,
  ): ByteArray {
    val spec = PBEKeySpec(chars, salt, iterations, keyLengthBits)
    return try {
      SecretKeyFactory.getInstance(PBKDF2_ALGORITHM).generateSecret(spec).encoded
    } finally {
      spec.clearPassword()
    }
  }
}
