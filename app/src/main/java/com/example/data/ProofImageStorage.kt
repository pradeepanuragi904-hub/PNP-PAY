package com.example.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Validates and copies payment proof screenshots picked via the zero-permission Android Photo Picker
 * into app-private storage so Admin full-size review works reliably across sessions.
 */
class ProofImageStorage(
  private val context: Context,
  private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
  sealed class SaveProofResult {
    data class Success(val filePath: String) : SaveProofResult()
    data class Error(val message: String) : SaveProofResult()
  }

  private fun proofsDir(): File = File(context.filesDir, "proof_images").apply { mkdirs() }

  suspend fun saveProofFromUri(
    prefix: String,
    sourceUri: Uri,
    nowMs: Long = System.currentTimeMillis(),
  ): SaveProofResult =
    withContext(ioDispatcher) {
      val safePrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "proof" }
      runCatching {
        val rawBytes =
          if (sourceUri.scheme == "file") {
            val file = sourceUri.path?.let(::File) ?: return@withContext SaveProofResult.Error("Invalid file path.")
            if (!file.exists()) return@withContext SaveProofResult.Error("Selected image file was not found.")
            file.readBytes()
          } else {
            context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
              ?: return@withContext SaveProofResult.Error("Unable to open selected screenshot.")
          }

        if (rawBytes.isEmpty()) {
          return@withContext SaveProofResult.Error("Selected image is empty.")
        }
        if (rawBytes.size > MAX_PROOF_BYTES) {
          return@withContext SaveProofResult.Error("Screenshot exceeds 8 MB limit.")
        }
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
          return@withContext SaveProofResult.Error("Selected file is not a valid image.")
        }

        val ext =
          when {
            rawBytes.size >= 4 && rawBytes[0] == 0x89.toByte() && rawBytes[1] == 0x50.toByte() -> "png"
            rawBytes.size >= 2 && rawBytes[0] == 0xFF.toByte() && rawBytes[1] == 0xD8.toByte() -> "jpg"
            else -> "jpg"
          }
        val targetFile = File(proofsDir(), "${safePrefix}_${nowMs}.$ext")
        targetFile.writeBytes(rawBytes)
        SaveProofResult.Success(targetFile.absolutePath)
      }.getOrElse { err ->
        SaveProofResult.Error(err.localizedMessage ?: "Failed to save payment screenshot.")
      }
    }

  companion object {
    private const val MAX_PROOF_BYTES = 8 * 1024 * 1024
  }
}
