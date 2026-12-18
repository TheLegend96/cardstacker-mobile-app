package com.deck.wallet.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.core.content.FileProvider
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.ScannedCardDraft
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

object CardOcrHelper {
  fun createTempScanUri(context: Context): Pair<Uri, File> {
    val dir = File(context.cacheDir, "card_scans").apply { mkdirs() }
    val file = File(dir, "scan_${System.currentTimeMillis()}.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    return uri to file
  }

  suspend fun recognizeFromUri(context: Context, uri: Uri, cleanupFile: File? = null): Result<ScannedCardDraft> =
    withContext(Dispatchers.IO) {
      var bitmap: Bitmap? = null
      try {
        bitmap = decodeScaledBitmap(context, uri)
          ?: return@withContext Result.failure(IllegalArgumentException("Could not open selected image"))
        val image = InputImage.fromBitmap(bitmap, 0)
        val rawText = recognizeText(image)
        val draft = CardFormatter.parseCardOcrText(rawText)
        if (draft.number.isEmpty() && draft.expiry.isEmpty()) {
          Result.failure(IllegalStateException("No card details could be read from that photo"))
        } else {
          Result.success(draft)
        }
      } catch (e: Throwable) {
        Result.failure(e)
      } finally {
        bitmap?.recycle()
        cleanupFile?.delete()
      }
    }

  private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, bounds)
    } ?: return null
    val maxDim = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
    var sampleSize = 1
    while (maxDim / sampleSize > 1600) {
      sampleSize *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, opts)
    } ?: return null

    // If tall portrait photo, keep as-is; ML Kit handles standard orientation well.
    return if (decoded.width > 2000 || decoded.height > 2000) {
      val scale = 1600f / maxOf(decoded.width, decoded.height)
      val matrix = Matrix().apply { postScale(scale, scale) }
      val resized = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
      if (resized != decoded) decoded.recycle()
      resized
    } else {
      decoded
    }
  }

  private suspend fun recognizeText(image: InputImage): String =
    suspendCancellableCoroutine { continuation ->
      val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
      recognizer.process(image)
        .addOnSuccessListener { result ->
          recognizer.close()
          if (continuation.isActive) continuation.resume(result.text)
        }
        .addOnFailureListener { error ->
          recognizer.close()
          if (continuation.isActive) continuation.resumeWithException(error)
        }
      continuation.invokeOnCancellation {
        recognizer.close()
      }
    }
}
