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
    val hasPlus = trimmed.startsWith("+")
    val digits = trimmed.filter { it.isDigit() }
    if (digits.length < 7 || digits.length > 15) return null
    return if (hasPlus) "+$digits" else "+$digits"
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
