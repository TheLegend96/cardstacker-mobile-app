package com.deck.wallet.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.ScannedCardDraft
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

object CardOcrHelper {
  private val recognizer: TextRecognizer by lazy {
    TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
  }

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
        withTimeout(15_000L) {
          val decoded = decodeOrientedBitmap(context, uri)
          bitmap = decoded
          val draft =
            if (decoded != null) {
              recognizeBestOrientation(decoded)
            } else {
              val image = InputImage.fromFilePath(context, uri)
              CardFormatter.parseCardOcrText(recognizeText(image))
            }

          if (draft.number.isEmpty() && draft.expiry.isEmpty()) {
            Result.failure(
              IllegalStateException("Couldn't read card details from that photo. Try sharper lighting or enter manually."),
            )
          } else {
            Result.success(draft)
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Throwable) {
        val message =
          if (e.message?.contains("Timed out", ignoreCase = true) == true) {
            "Scanning took too long. Try another photo or enter manually."
          } else {
            e.message ?: "Couldn't read that photo."
          }
        Result.failure(IllegalStateException(message, e))
      } finally {
        bitmap?.recycle()
        cleanupFile?.delete()
      }
    }

  suspend fun recognizeFromBitmap(bitmap: Bitmap): Result<ScannedCardDraft> =
    withContext(Dispatchers.IO) {
      try {
        withTimeout(10_000L) {
          val draft = recognizeBestOrientation(bitmap)
          if (draft.number.isEmpty() && draft.expiry.isEmpty()) {
            Result.failure(IllegalStateException("No card details spotted yet. Hold the card inside the frame."))
          } else {
            Result.success(draft)
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Throwable) {
        Result.failure(e)
      }
    }

  @OptIn(ExperimentalGetImage::class)
  fun analyzeLiveFrame(
    imageProxy: ImageProxy,
    onResult: (ScannedCardDraft) -> Unit,
    onError: (Throwable) -> Unit,
    onComplete: () -> Unit,
  ) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
      imageProxy.close()
      onComplete()
      return
    }
    try {
      val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
      recognizer.process(image)
        .addOnSuccessListener { result ->
          val parsed = CardFormatter.parseCardOcrText(result.text)
          val draft =
            if (CardFormatter.isValidLuhn(parsed.number)) {
              val bmp = runCatching { imageProxy.toBitmap() }.getOrNull()
              val matchedFinish =
                if (bmp != null) {
                  try {
                    detectFinishFromBitmap(bmp, result.text)
                  } finally {
                    bmp.recycle()
                  }
                } else {
                  null
                }
              parsed.copy(finishId = matchedFinish?.id ?: parsed.finishId)
            } else {
              parsed
            }
          onResult(draft)
        }
        .addOnFailureListener { error ->
          onError(error)
        }
        .addOnCompleteListener {
          imageProxy.close()
          onComplete()
        }
    } catch (t: Throwable) {
      imageProxy.close()
      onError(t)
      onComplete()
    }
  }

  private suspend fun recognizeBestOrientation(bitmap: Bitmap): ScannedCardDraft {
    val raw0 = recognizeText(InputImage.fromBitmap(bitmap, 0))
    val upright = CardFormatter.parseCardOcrText(raw0)
    if (CardFormatter.isValidLuhn(upright.number) || (upright.number.isNotEmpty() && upright.expiry.isNotEmpty())) {
      return upright.copy(finishId = detectFinishFromBitmap(bitmap, raw0).id)
    }
    var best = upright
    var bestRaw = raw0
    for (angle in intArrayOf(90, 270)) {
      val rawRot = recognizeText(InputImage.fromBitmap(bitmap, angle))
      val rotated = CardFormatter.parseCardOcrText(rawRot)
      if (CardFormatter.isValidLuhn(rotated.number)) {
        return rotated.copy(finishId = detectFinishFromBitmap(bitmap, rawRot).id)
      }
      if (rotated.number.length > best.number.length || (best.number.isEmpty() && rotated.expiry.isNotEmpty())) {
        best = rotated
        bestRaw = rawRot
      }
    }
    return best.copy(finishId = detectFinishFromBitmap(bitmap, bestRaw).id)
  }

  private fun detectFinishFromBitmap(bitmap: Bitmap, ocrText: String): com.deck.wallet.model.CardFinish {
    val w = bitmap.width
    val h = bitmap.height
    if (w < 10 || h < 10) return com.deck.wallet.model.CardFinish.NAVY_PRISM

    // Sample interior grid (20%..80% bounds) to ignore outer surface/bezel around the physical card
    val pixels = ArrayList<Int>(96)
    val startX = (w * 0.20f).toInt()
    val endX = (w * 0.80f).toInt().coerceAtLeast(startX + 1)
    val startY = (h * 0.20f).toInt()
    val endY = (h * 0.80f).toInt().coerceAtLeast(startY + 1)
    val stepX = ((endX - startX) / 12).coerceAtLeast(1)
    val stepY = ((endY - startY) / 8).coerceAtLeast(1)

    var y = startY
    while (y < endY) {
      var x = startX
      while (x < endX) {
        pixels.add(bitmap.getPixel(x, y))
        x += stepX
      }
      y += stepY
    }
    return CardFormatter.matchFinishFromRgbSamples(pixels, ocrText)
  }

  private fun decodeOrientedBitmap(context: Context, uri: Uri): Bitmap? {
    val tempFile = File.createTempFile("ocr_src_", ".img", context.cacheDir)
    return try {
      val copied =
        context.contentResolver.openInputStream(uri)?.use { input ->
          tempFile.outputStream().use { output -> input.copyTo(output) }
          true
        } ?: false
      if (!copied || tempFile.length() == 0L) return null

      val exifOrientation =
        runCatching {
          ExifInterface(tempFile.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
          )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

      val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
      var sampleSize = 1
      while (maxDim / sampleSize > 1800) {
        sampleSize *= 2
      }

      val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = BitmapFactory.decodeFile(tempFile.absolutePath, opts) ?: return null

      val matrix = Matrix()
      when (exifOrientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
          matrix.postRotate(90f)
          matrix.preScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
          matrix.postRotate(270f)
          matrix.preScale(-1f, 1f)
        }
      }

      val longest = maxOf(decoded.width, decoded.height)
      if (longest > 1800) {
        val scale = 1800f / longest
        matrix.postScale(scale, scale)
      }

      if (matrix.isIdentity) return decoded
      val transformed = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
      if (transformed != decoded) decoded.recycle()
      transformed
    } finally {
      tempFile.delete()
    }
  }

  private suspend fun recognizeText(image: InputImage): String =
    suspendCancellableCoroutine { continuation ->
      recognizer.process(image)
        .addOnSuccessListener { result ->
          if (continuation.isActive) continuation.resume(result.text)
        }
        .addOnFailureListener { error ->
          if (continuation.isActive) continuation.resumeWithException(error)
        }
        .addOnCanceledListener {
          if (continuation.isActive) continuation.resumeWithException(CancellationException("OCR canceled"))
        }
    }
}
