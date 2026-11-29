package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Per-user app-private profile photo storage.
 * Reads URIs returned by the zero-permission Android Photo Picker (PickVisualMedia)
 * and persists validated images inside app-private storage keyed strictly by userId.
 */
class ProfilePhotoStorage(
  private val context: Context,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
  private val baseDir: File by lazy {
    File(context.filesDir, "profile_photos").apply {
      if (!exists()) mkdirs()
    }
  }

  sealed class SavePhotoResult {
    data class Success(val filePath: String) : SavePhotoResult()
    data class Error(val message: String) : SavePhotoResult()
  }

  suspend fun saveUserAvatarFromUri(
    userId: String,
    sourceUri: Uri,
    nowMs: Long = System.currentTimeMillis(),
  ): SavePhotoResult =
    withContext(ioDispatcher) {
      val safeUserId = sanitizeUserId(userId)
      if (safeUserId.isEmpty()) {
        return@withContext SavePhotoResult.Error("Sign in to upload a profile photo.")
      }

      runCatching {
        val mimeType = context.contentResolver.getType(sourceUri)
        if (mimeType != null && !mimeType.startsWith("image/", ignoreCase = true)) {
          return@withContext SavePhotoResult.Error("Selected file must be an image (JPG, PNG, or WEBP).")
        }

        val rawBytes =
          context.contentResolver.openInputStream(sourceUri)?.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var total = 0
            while (true) {
              val read = input.read(chunk)
              if (read <= 0) break
              total += read
              if (total > MAX_RAW_PHOTO_BYTES) {
                return@withContext SavePhotoResult.Error(
                  "Selected image is too large (max 8 MB)."
                )
              }
              buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
          } ?: return@withContext SavePhotoResult.Error("Unable to open selected image.")

        if (rawBytes.isEmpty()) {
          return@withContext SavePhotoResult.Error("Selected image file is empty.")
        }

        if (!isValidImageMagicBytes(rawBytes)) {
          return@withContext SavePhotoResult.Error(
            "Unsupported or corrupted image file. Please select a valid PNG, JPEG, or WEBP photo."
          )
        }

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
          return@withContext SavePhotoResult.Error("Selected file is not a valid image.")
        }

        val sampleSize = computeInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, 512, 512)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap =
          BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return@withContext SavePhotoResult.Error("Unable to decode selected photo.")

        if (!baseDir.exists()) baseDir.mkdirs()
        val canonicalBase = baseDir.canonicalPath
        val targetFile = File(baseDir, "${safeUserId}_avatar_${nowMs}.jpg")
        val canonicalTarget = targetFile.canonicalPath
        if (!canonicalTarget.startsWith(canonicalBase + File.separator)) {
          bitmap.recycle()
          return@withContext SavePhotoResult.Error("Invalid storage destination.")
        }

        targetFile.outputStream().use { out ->
          bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        bitmap.recycle()

        // Clean up only previous avatar files owned by this exact userId.
        val prefix = "${safeUserId}_avatar_"
        baseDir.listFiles()?.forEach { candidate ->
          if (
            candidate.name.startsWith(prefix) &&
              candidate.canonicalPath != canonicalTarget &&
              candidate.canonicalPath.startsWith(canonicalBase + File.separator)
          ) {
            candidate.delete()
          }
        }

        SavePhotoResult.Success(targetFile.absolutePath)
      }.getOrElse { err ->
        SavePhotoResult.Error(err.message ?: "Failed to save profile photo.")
      }
    }

  suspend fun deleteUserAvatar(userId: String): Boolean =
    withContext(ioDispatcher) {
      val safeUserId = sanitizeUserId(userId)
      if (safeUserId.isEmpty() || !baseDir.exists()) return@withContext false
      val canonicalBase = baseDir.canonicalPath
      val prefix = "${safeUserId}_avatar_"
      var deleted = false
      baseDir.listFiles()?.forEach { candidate ->
        if (
          candidate.name.startsWith(prefix) &&
            candidate.canonicalPath.startsWith(canonicalBase + File.separator)
        ) {
          if (candidate.delete()) deleted = true
        }
      }
      deleted
    }

  private fun sanitizeUserId(raw: String): String =
    raw.trim().replace(Regex("[^A-Za-z0-9_-]"), "")

  private fun isValidImageMagicBytes(bytes: ByteArray): Boolean {
    if (bytes.size >= 3 &&
      bytes[0] == 0xFF.toByte() &&
      bytes[1] == 0xD8.toByte() &&
      bytes[2] == 0xFF.toByte()
    ) {
      return true // JPEG
    }
    if (bytes.size >= 8 &&
      bytes[0] == 0x89.toByte() &&
      bytes[1] == 0x50.toByte() &&
      bytes[2] == 0x4E.toByte() &&
      bytes[3] == 0x47.toByte()
    ) {
      return true // PNG
    }
    if (bytes.size >= 12 &&
      bytes[0] == 'R'.code.toByte() &&
      bytes[1] == 'I'.code.toByte() &&
      bytes[2] == 'F'.code.toByte() &&
      bytes[3] == 'F'.code.toByte() &&
      bytes[8] == 'W'.code.toByte() &&
      bytes[9] == 'E'.code.toByte() &&
      bytes[10] == 'B'.code.toByte() &&
      bytes[11] == 'P'.code.toByte()
    ) {
      return true // WEBP
    }
    return false
  }

  private fun computeInSampleSize(width: Int, height: Int, reqW: Int, reqH: Int): Int {
    var inSample = 1
    while ((width / inSample) > reqW * 2 || (height / inSample) > reqH * 2) {
      inSample *= 2
    }
    return inSample
  }

  companion object {
    private const val MAX_RAW_PHOTO_BYTES = 8 * 1024 * 1024
  }
}
