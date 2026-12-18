package com.deck.wallet.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.deck.wallet.model.CardFinish
import com.deck.wallet.model.CardFormatter
import com.deck.wallet.model.ScannedCardDraft
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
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
              val visionText = recognizeVisionText(image)
              parseVisionText(visionText)
            }

          if (draft.number.isEmpty() && draft.expiry.isEmpty()) {
            Result.failure(
              IllegalStateException("Couldn't read card details from that photo. Try better light, tap NFC, or enter manually."),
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
            "Scanning took too long. Try NFC tap, another photo, or manual entry."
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
            Result.failure(IllegalStateException("Couldn't spot digits clearly. Turn on flash, hold steady, or try NFC."))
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
    useContrastPass: Boolean = false,
    onResult: (ScannedCardDraft) -> Unit,
    onError: (Throwable) -> Unit,
    onComplete: () -> Unit,
  ) {
    var croppedCardBmp: Bitmap? = null
    var processingBmp: Bitmap? = null
    try {
      val rotation = imageProxy.imageInfo.rotationDegrees
      val rawBmp = runCatching { imageProxy.toBitmap() }.getOrNull()
      if (rawBmp == null) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
          imageProxy.close()
          onComplete()
          return
        }
        val image = InputImage.fromMediaImage(mediaImage, rotation)
        recognizer.process(image)
          .addOnSuccessListener { result ->
            onResult(parseVisionText(result))
          }
          .addOnFailureListener { onError(it) }
          .addOnCompleteListener {
            imageProxy.close()
            onComplete()
          }
        return
      }

      // Close camera proxy promptly once bitmap is extracted so camera pipeline never stalls
      imageProxy.close()

      val upright = rotateBitmapIfNeeded(rawBmp, rotation)
      if (upright !== rawBmp) rawBmp.recycle()

      croppedCardBmp = cropToCenterCardAspect(upright, 1.59f)
      if (croppedCardBmp !== upright) upright.recycle()

      val inputBmp =
        if (useContrastPass) {
          processingBmp = enhanceContrastGrayscale(croppedCardBmp)
          processingBmp
        } else {
          croppedCardBmp
        }

      recognizer.process(InputImage.fromBitmap(inputBmp, 0))
        .addOnSuccessListener { result ->
          val parsed = parseVisionText(result)
          val colorBmp = croppedCardBmp
          val withFinish =
            if (!colorBmp.isRecycled && (CardFormatter.isValidLuhn(parsed.number) || parsed.number.length >= 13)) {
              parsed.copy(finishId = detectFinishFromBitmap(colorBmp, result.text).id)
            } else {
              parsed
            }
          onResult(withFinish)
        }
        .addOnFailureListener { onError(it) }
        .addOnCompleteListener {
          processingBmp?.recycle()
          croppedCardBmp.recycle()
          onComplete()
        }
    } catch (t: Throwable) {
      processingBmp?.recycle()
      croppedCardBmp?.recycle()
      runCatching { imageProxy.close() }
      onError(t)
      onComplete()
    }
  }

  private suspend fun recognizeBestOrientation(bitmap: Bitmap): ScannedCardDraft {
    val vision0 = recognizeVisionText(InputImage.fromBitmap(bitmap, 0))
    val upright = parseVisionText(vision0)
    if (CardFormatter.isValidLuhn(upright.number) || (upright.number.length >= 13 && upright.expiry.isNotEmpty())) {
      return upright.copy(finishId = detectFinishFromBitmap(bitmap, vision0.text).id)
    }

    // Second pass: contrast-stretched grayscale highlights faint metallic/embossed digits
    val enhanced = enhanceContrastGrayscale(bitmap)
    var best = upright
    var bestRaw = vision0.text
    try {
      val visionEnh = recognizeVisionText(InputImage.fromBitmap(enhanced, 0))
      val enhParsed = parseVisionText(visionEnh)
      if (CardFormatter.isValidLuhn(enhParsed.number)) {
        return enhParsed.copy(finishId = detectFinishFromBitmap(bitmap, visionEnh.text).id)
      }
      if (isBetterDraft(enhParsed, best)) {
        best = enhParsed
        bestRaw = visionEnh.text
      }
    } finally {
      enhanced.recycle()
    }

    // Third pass: sideways card photos stored without EXIF orientation tags
    for (angle in intArrayOf(90, 270)) {
      val visionRot = recognizeVisionText(InputImage.fromBitmap(bitmap, angle))
      val rotated = parseVisionText(visionRot)
      if (CardFormatter.isValidLuhn(rotated.number)) {
        return rotated.copy(finishId = detectFinishFromBitmap(bitmap, visionRot.text).id)
      }
      if (isBetterDraft(rotated, best)) {
        best = rotated
        bestRaw = visionRot.text
      }
    }
    return best.copy(finishId = detectFinishFromBitmap(bitmap, bestRaw).id)
  }

  private fun isBetterDraft(candidate: ScannedCardDraft, current: ScannedCardDraft): Boolean =
    candidate.number.length > current.number.length ||
      (current.number.isEmpty() && candidate.expiry.isNotEmpty()) ||
      (candidate.number == current.number && current.expiry.isEmpty() && candidate.expiry.isNotEmpty())

  private fun parseVisionText(visionText: Text): ScannedCardDraft {
    val spatial = reconstructSpatialText(visionText)
    val fromSpatial = CardFormatter.parseCardOcrText(spatial)
    if (CardFormatter.isValidLuhn(fromSpatial.number)) return fromSpatial
    val fromRaw = CardFormatter.parseCardOcrText(visionText.text)
    if (CardFormatter.isValidLuhn(fromRaw.number)) return fromRaw
    return if (isBetterDraft(fromSpatial, fromRaw)) fromSpatial else fromRaw
  }

  /**
   * Groups ML Kit lines visually by horizontal baseline so split blocks on glossy or
   * 2-column cards are stitched back into natural left-to-right reading lines.
   */
  private fun reconstructSpatialText(visionText: Text): String {
    val lines =
      visionText.textBlocks
        .flatMap { it.lines }
        .filter { it.boundingBox != null && it.text.isNotBlank() }
    if (lines.isEmpty()) return visionText.text

    val sorted = lines.sortedBy { it.boundingBox!!.centerY() }
    val rows = mutableListOf<MutableList<Text.Line>>()
    for (line in sorted) {
      val box = line.boundingBox!!
      val threshold = (box.height() * 0.65f).coerceAtLeast(14f)
      val matchingRow =
        rows.lastOrNull()?.takeIf { row ->
          val avgY = row.map { it.boundingBox!!.centerY() }.average()
          abs(box.centerY() - avgY) <= threshold
        }
      if (matchingRow != null) {
        matchingRow.add(line)
      } else {
        rows.add(mutableListOf(line))
      }
    }

    return rows.joinToString("\n") { row ->
      row.sortedBy { it.boundingBox!!.left }.joinToString(" ") { it.text.trim() }
    }
  }

  private fun cropToCenterCardAspect(src: Bitmap, targetAspect: Float): Bitmap {
    val w = src.width
    val h = src.height
    if (w < 64 || h < 64) return src
    val srcAspect = w.toFloat() / h.toFloat()
    val cropW: Int
    val cropH: Int
    if (srcAspect > targetAspect) {
      cropH = (h * 0.90f).toInt().coerceAtLeast(64)
      cropW = (cropH * targetAspect).toInt().coerceAtMost(w)
    } else {
      cropW = (w * 0.92f).toInt().coerceAtLeast(64)
      cropH = (cropW / targetAspect).toInt().coerceAtMost(h)
    }
    val left = ((w - cropW) / 2).coerceAtLeast(0)
    val top = ((h - cropH) / 2).coerceAtLeast(0)
    return Bitmap.createBitmap(src, left, top, cropW.coerceAtMost(w - left), cropH.coerceAtMost(h - top))
  }

  private fun rotateBitmapIfNeeded(src: Bitmap, rotationDegrees: Int): Bitmap {
    if (rotationDegrees % 360 == 0) return src
    val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
    return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
  }

  private fun enhanceContrastGrayscale(src: Bitmap): Bitmap {
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val contrast = 1.65f
    val translate = (-0.5f * contrast + 0.5f) * 255f
    val gray = ColorMatrix().apply { setSaturation(0f) }
    val boost =
      ColorMatrix(
        floatArrayOf(
          contrast, 0f, 0f, 0f, translate,
          0f, contrast, 0f, 0f, translate,
          0f, 0f, contrast, 0f, translate,
          0f, 0f, 0f, 1f, 0f,
        ),
      )
    gray.postConcat(boost)
    val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(gray) }
    canvas.drawBitmap(src, 0f, 0f, paint)
    return out
  }

  private fun detectFinishFromBitmap(bitmap: Bitmap, ocrText: String): CardFinish {
    val w = bitmap.width
    val h = bitmap.height
    if (w < 10 || h < 10) return CardFinish.NAVY_PRISM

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

  private suspend fun recognizeVisionText(image: InputImage): Text =
    suspendCancellableCoroutine { continuation ->
      recognizer.process(image)
        .addOnSuccessListener { result ->
          if (continuation.isActive) continuation.resume(result)
        }
        .addOnFailureListener { error ->
          if (continuation.isActive) continuation.resumeWithException(error)
        }
        .addOnCanceledListener {
          if (continuation.isActive) continuation.resumeWithException(CancellationException("OCR canceled"))
        }
    }
}
