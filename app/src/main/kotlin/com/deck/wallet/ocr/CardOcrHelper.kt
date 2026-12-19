package com.deck.wallet.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageProxy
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

data class LiveScanObservation(
  val draft: ScannedCardDraft = ScannedCardDraft(),
  val panBoxes: List<RectF> = emptyList(),
  val expiryBox: RectF? = null,
  val cvvBox: RectF? = null,
  val candidateBoxes: List<RectF> = emptyList(),
  val imageWidth: Int = 1,
  val imageHeight: Int = 1,
  val isCvvLabeled: Boolean = false,
)

object CardOcrHelper {
  private val recognizer: TextRecognizer by lazy {
    TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
  }

  suspend fun recognizeFromUri(context: Context, uri: Uri): Result<ScannedCardDraft> =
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

          if (draft.number.length < 13) {
            Result.failure(IllegalStateException("Couldn't read card digits from photo"))
          } else {
            Result.success(draft)
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Throwable) {
        Result.failure(IllegalStateException(e.message ?: "Couldn't read card digits from photo", e))
      } finally {
        bitmap?.recycle()
      }
    }

  suspend fun recognizeFromCapturedImage(imageProxy: ImageProxy): Result<ScannedCardDraft> =
    withContext(Dispatchers.IO) {
      var upright: Bitmap? = null
      try {
        val rotation = imageProxy.imageInfo.rotationDegrees
        val rawBmp = runCatching { imageProxy.toBitmap() }.getOrNull()
        imageProxy.close()
        if (rawBmp == null) {
          return@withContext Result.failure(IllegalStateException("Couldn't capture frame"))
        }
        upright = rotateBitmapIfNeeded(rawBmp, rotation)
        if (upright !== rawBmp) rawBmp.recycle()
        recognizeFromBitmap(upright)
      } catch (e: CancellationException) {
        runCatching { imageProxy.close() }
        throw e
      } catch (t: Throwable) {
        runCatching { imageProxy.close() }
        Result.failure(IllegalStateException(t.message ?: "Couldn't read card digits", t))
      } finally {
        upright?.recycle()
      }
    }

  suspend fun recognizeFromBitmap(bitmap: Bitmap): Result<ScannedCardDraft> =
    withContext(Dispatchers.IO) {
      try {
        withTimeout(12_000L) {
          val draft = recognizeBestOrientation(bitmap)
          if (draft.number.length < 13) {
            Result.failure(IllegalStateException("Couldn't read card digits"))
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

  /**
   * High-speed full-frame live analyzer using InputImage.fromMediaImage directly
   * (zero Bitmap allocation/rotation per frame) and returning exact text bounding boxes
   * so the viewfinder can highlight detected numbers, expiry, and CVV in green.
   */
  @OptIn(ExperimentalGetImage::class)
  fun analyzeLiveFrameFast(
    imageProxy: ImageProxy,
    frameIndex: Int = 0,
    sampleCardFinish: Boolean,
    onResult: (LiveScanObservation) -> Unit,
    onError: (Throwable) -> Unit,
    onComplete: () -> Unit,
  ) {
    var upright: Bitmap? = null
    var contrastBmp: Bitmap? = null
    try {
      val mediaImage = imageProxy.image
      if (mediaImage == null) {
        imageProxy.close()
        onComplete()
        return
      }
      val rotation = imageProxy.imageInfo.rotationDegrees
      val isSwapped = rotation == 90 || rotation == 270
      val uprightWidth = if (isSwapped) imageProxy.height else imageProxy.width
      val uprightHeight = if (isSwapped) imageProxy.width else imageProxy.height

      // Sample card color quickly from YUV planes before closing imageProxy when requested
      val sampledFinishId =
        if (sampleCardFinish) runCatching { sampleFinishFromYuv(imageProxy)?.id }.getOrNull()
        else null

      // Every 3rd frame runs a gentle contrast/inverted grayscale pass to help metallic/dark embossed cards;
      // the remaining 2/3 of frames use zero-copy InputImage.fromMediaImage for maximum frame rate.
      val mod = frameIndex % 6
      val inputImage =
        if (mod == 2 || mod == 5) {
          val rawBmp = runCatching { imageProxy.toBitmap() }.getOrNull()
          if (rawBmp != null) {
            val rotated = rotateBitmapIfNeeded(rawBmp, rotation)
            if (rotated !== rawBmp) rawBmp.recycle()
            upright = scaleDownForLiveOcr(rotated, maxLongest = 1280)
            if (upright !== rotated) rotated.recycle()
            contrastBmp = enhanceSoftContrastGrayscale(upright, invert = (mod == 5))
            InputImage.fromBitmap(contrastBmp, 0)
          } else {
            InputImage.fromMediaImage(mediaImage, rotation)
          }
        } else {
          InputImage.fromMediaImage(mediaImage, rotation)
        }

      val effectiveWidth = contrastBmp?.width ?: uprightWidth
      val effectiveHeight = contrastBmp?.height ?: uprightHeight

      recognizer.process(inputImage)
        .addOnSuccessListener { visionText ->
          val observation =
            buildLiveObservation(
              visionText = visionText,
              imageWidth = effectiveWidth,
              imageHeight = effectiveHeight,
              finishId = sampledFinishId,
            )
          onResult(observation)
        }
        .addOnFailureListener { onError(it) }
        .addOnCompleteListener {
          contrastBmp?.recycle()
          upright?.recycle()
          imageProxy.close()
          onComplete()
        }
    } catch (t: Throwable) {
      contrastBmp?.recycle()
      upright?.recycle()
      runCatching { imageProxy.close() }
      onError(t)
      onComplete()
    }
  }

  private fun enhanceSoftContrastGrayscale(src: Bitmap, invert: Boolean): Bitmap {
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val contrast = if (invert) -1.42f else 1.42f
    val translate =
      if (invert) 255f + (0.5f * 1.42f - 0.5f) * 255f
      else (-0.5f * contrast + 0.5f) * 255f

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

  private fun buildLiveObservation(
    visionText: Text,
    imageWidth: Int,
    imageHeight: Int,
    finishId: String?,
  ): LiveScanObservation {
    val parsed = parseVisionText(visionText)
    val lines =
      visionText.textBlocks
        .flatMap { it.lines }
        .filter { it.boundingBox != null && it.text.isNotBlank() }

    val panDigits = parsed.number
    val isValidPan = panDigits.length in 13..16 && CardFormatter.isValidLuhn(panDigits)
    val panBoxes = mutableListOf<RectF>()
    val candidateBoxes = mutableListOf<RectF>()
    var expiryBox: RectF? = null
    var cvvBox: RectF? = null
    val cvvLabelRegex = Regex("""\b(CVV2?|CVC2?|CSC|CID|SECURITY\s*CODE)\b""", RegexOption.IGNORE_CASE)
    val isCvvLabeled = parsed.cvv.isNotEmpty() && cvvLabelRegex.containsMatchIn(visionText.text)

    val panChunks4 = if (isValidPan) panDigits.chunked(4).filter { it.length >= 3 } else emptyList()
    val expiryCompact = parsed.expiry.filter(Char::isDigit)

    for (line in lines) {
      val box = line.boundingBox ?: continue
      val text = line.text
      val onlyDigits = text.filter(Char::isDigit)
      val normDigits = normalizeLineForBoxMatch(text)

      // Match PAN boxes: full number inline or any 4-digit chunk belonging to the PAN
      if (isValidPan) {
        val matchesWhole = normDigits.contains(panDigits) || onlyDigits.contains(panDigits)
        val matchesChunk =
          normDigits.length in 3..16 &&
            (panDigits.contains(normDigits) || panChunks4.any { normDigits.contains(it) })
        if (matchesWhole || matchesChunk) {
          panBoxes.add(RectF(box))
        }
      } else if (onlyDigits.length >= 4 && !text.contains("/")) {
        // Subtle live indicator showing the scanner is actively reading digit clusters
        candidateBoxes.add(RectF(box))
      }

      // Match expiry box
      if (parsed.expiry.isNotEmpty() && expiryBox == null) {
        val hasSlashDate = text.contains("/") || text.contains("-")
        if (hasSlashDate && onlyDigits.contains(expiryCompact)) {
          expiryBox = RectF(box)
        }
      }

      // Match CVV box
      if (parsed.cvv.isNotEmpty() && cvvBox == null) {
        val tokenRegex = Regex("""(?<!\d)${Regex.escape(parsed.cvv)}(?!\d)""")
        if (tokenRegex.containsMatchIn(text)) {
          // Prefer line containing CVV label or compact standalone element
          val matchingElement =
            line.elements.firstOrNull { el ->
              el.boundingBox != null && el.text.filter(Char::isDigit) == parsed.cvv
            }
          cvvBox = RectF(matchingElement?.boundingBox ?: box)
        }
      }
    }

    val finalDraft =
      if (finishId != null && isValidPan) parsed.copy(finishId = finishId)
      else parsed

    return LiveScanObservation(
      draft = finalDraft,
      panBoxes = panBoxes,
      expiryBox = expiryBox,
      cvvBox = cvvBox,
      candidateBoxes = candidateBoxes,
      imageWidth = imageWidth.coerceAtLeast(1),
      imageHeight = imageHeight.coerceAtLeast(1),
      isCvvLabeled = isCvvLabeled,
    )
  }

  private fun normalizeLineForBoxMatch(text: String): String =
    buildString {
      for (ch in text) {
        when (ch) {
          in '0'..'9' -> append(ch)
          'O', 'o', 'D', 'Q' -> append('0')
          'I', 'l', 'L', '|', '!' -> append('1')
          'Z' -> append('2')
          'S', 's' -> append('5')
          'G' -> append('6')
          'T' -> append('7')
          'B' -> append('8')
          'g', 'q' -> append('9')
        }
      }
    }

  /**
   * Samples an 8x6 grid from the center region of a YUV_420_888 ImageProxy
   * without allocating a Bitmap, returning the nearest CardFinish.
   */
  private fun sampleFinishFromYuv(imageProxy: ImageProxy): CardFinish? {
    val planes = imageProxy.planes
    if (planes.size < 3) return null
    val w = imageProxy.width
    val h = imageProxy.height
    if (w < 16 || h < 16) return null

    val yPlane = planes[0]
    val uPlane = planes[1]
    val vPlane = planes[2]
    val yBuf = yPlane.buffer
    val uBuf = uPlane.buffer
    val vBuf = vPlane.buffer

    val startX = (w * 0.25f).toInt()
    val endX = (w * 0.75f).toInt().coerceAtLeast(startX + 1)
    val startY = (h * 0.25f).toInt()
    val endY = (h * 0.75f).toInt().coerceAtLeast(startY + 1)
    val stepX = ((endX - startX) / 8).coerceAtLeast(1)
    val stepY = ((endY - startY) / 6).coerceAtLeast(1)

    val rgbSamples = ArrayList<Int>(48)
    var y = startY
    while (y < endY) {
      var x = startX
      while (x < endX) {
        val yIdx = y * yPlane.rowStride + x * yPlane.pixelStride
        val uvX = x / 2
        val uvY = y / 2
        val uIdx = uvY * uPlane.rowStride + uvX * uPlane.pixelStride
        val vIdx = uvY * vPlane.rowStride + uvX * vPlane.pixelStride
        if (yIdx in 0 until yBuf.limit() && uIdx in 0 until uBuf.limit() && vIdx in 0 until vBuf.limit()) {
          val yVal = (yBuf.get(yIdx).toInt() and 0xFF)
          val uVal = (uBuf.get(uIdx).toInt() and 0xFF) - 128
          val vVal = (vBuf.get(vIdx).toInt() and 0xFF) - 128
          val r = (yVal + 1.402f * vVal).toInt().coerceIn(0, 255)
          val g = (yVal - 0.344136f * uVal - 0.714136f * vVal).toInt().coerceIn(0, 255)
          val b = (yVal + 1.772f * uVal).toInt().coerceIn(0, 255)
          rgbSamples.add((0xFF shl 24) or (r shl 16) or (g shl 8) or b)
        }
        x += stepX
      }
      y += stepY
    }
    return if (rgbSamples.isEmpty()) null else CardFormatter.matchFinishFromRgbSamples(rgbSamples)
  }

  fun analyzeLiveFrame(
    imageProxy: ImageProxy,
    passIndex: Int,
    onResult: (ScannedCardDraft) -> Unit,
    onError: (Throwable) -> Unit,
    onComplete: () -> Unit,
  ) {
    var upright: Bitmap? = null
    var processingBmp: Bitmap? = null
    try {
      val rotation = imageProxy.imageInfo.rotationDegrees
      val rawBmp = runCatching { imageProxy.toBitmap() }.getOrNull()
      imageProxy.close()
      if (rawBmp == null) {
        onComplete()
        return
      }

      val rotated = rotateBitmapIfNeeded(rawBmp, rotation)
      if (rotated !== rawBmp) rawBmp.recycle()
      upright = scaleDownForLiveOcr(rotated, maxLongest = 1440)
      if (upright !== rotated) rotated.recycle()

      val mode = passIndex % 3
      val inputBmp =
        when (mode) {
          1 -> enhanceContrastGrayscale(upright, invert = false).also { processingBmp = it }
          2 -> enhanceContrastGrayscale(upright, invert = true).also { processingBmp = it }
          else -> upright
        }

      recognizer.process(InputImage.fromBitmap(inputBmp, 0))
        .addOnSuccessListener { result ->
          val parsed = parseVisionText(result)
          val colorBmp = upright
          val withFinish =
            if (!colorBmp.isRecycled && parsed.number.length >= 13) {
              parsed.copy(finishId = detectFinishFromBitmap(colorBmp, result.text).id)
            } else {
              parsed
            }
          onResult(withFinish)
        }
        .addOnFailureListener { onError(it) }
        .addOnCompleteListener {
          processingBmp?.recycle()
          upright.recycle()
          onComplete()
        }
    } catch (t: Throwable) {
      processingBmp?.recycle()
      upright?.recycle()
      runCatching { imageProxy.close() }
      onError(t)
      onComplete()
    }
  }

  private suspend fun recognizeBestOrientation(bitmap: Bitmap): ScannedCardDraft {
    // Pass 1: Raw upright bitmap
    val vision0 = recognizeVisionText(InputImage.fromBitmap(bitmap, 0))
    var best = parseVisionText(vision0)
    var bestRaw = vision0.text
    if (CardFormatter.isValidLuhn(best.number)) {
      return best.copy(finishId = detectFinishFromBitmap(bitmap, bestRaw).id)
    }

    // Pass 2: Contrast-boosted grayscale (embossed silver / faded metallic ink)
    // Pass 3: Inverted contrast grayscale (white/silver text on dark matte cards like Infinia/SBI/Swiggy)
    for (invert in booleanArrayOf(false, true)) {
      val processed = enhanceContrastGrayscale(bitmap, invert = invert)
      try {
        val visionProc = recognizeVisionText(InputImage.fromBitmap(processed, 0))
        val parsed = parseVisionText(visionProc)
        if (CardFormatter.isValidLuhn(parsed.number)) {
          return parsed.copy(finishId = detectFinishFromBitmap(bitmap, visionProc.text).id)
        }
        if (parsed.number.length > best.number.length) {
          best = parsed
          bestRaw = visionProc.text
        }
      } finally {
        processed.recycle()
      }
    }

    // Pass 4: Rotated cards (vertical cards or sideways photos) across raw & inverted passes
    for (angle in intArrayOf(90, 270, 180)) {
      val visionRot = recognizeVisionText(InputImage.fromBitmap(bitmap, angle))
      val rotParsed = parseVisionText(visionRot)
      if (CardFormatter.isValidLuhn(rotParsed.number)) {
        return rotParsed.copy(finishId = detectFinishFromBitmap(bitmap, visionRot.text).id)
      }
      if (rotParsed.number.length > best.number.length) {
        best = rotParsed
        bestRaw = visionRot.text
      }
    }

    val inverted = enhanceContrastGrayscale(bitmap, invert = true)
    try {
      for (angle in intArrayOf(90, 270)) {
        val visionRotInv = recognizeVisionText(InputImage.fromBitmap(inverted, angle))
        val rotInvParsed = parseVisionText(visionRotInv)
        if (CardFormatter.isValidLuhn(rotInvParsed.number)) {
          return rotInvParsed.copy(finishId = detectFinishFromBitmap(bitmap, visionRotInv.text).id)
        }
        if (rotInvParsed.number.length > best.number.length) {
          best = rotInvParsed
          bestRaw = visionRotInv.text
        }
      }
    } finally {
      inverted.recycle()
    }

    return best.copy(finishId = detectFinishFromBitmap(bitmap, bestRaw).id)
  }

  private fun parseVisionText(visionText: Text): ScannedCardDraft {
    val spatial = reconstructSpatialText(visionText)
    val fromSpatial = CardFormatter.parseCardOcrText(spatial)
    if (CardFormatter.isValidLuhn(fromSpatial.number)) return fromSpatial

    val gridOrder = reconstructGridText(visionText)
    val fromGrid = CardFormatter.parseCardOcrText(gridOrder)
    if (CardFormatter.isValidLuhn(fromGrid.number)) return fromGrid

    val fromRaw = CardFormatter.parseCardOcrText(visionText.text)
    if (CardFormatter.isValidLuhn(fromRaw.number)) return fromRaw

    return listOf(fromSpatial, fromGrid, fromRaw).maxByOrNull { it.number.length } ?: ScannedCardDraft()
  }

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
      val threshold = (box.height() * 0.72f).coerceAtLeast(16f)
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

  /**
   * Orders lines left-to-right within vertical columns and top-to-bottom within rows
   * so 2x8 or 4x4 stacked Indian vertical cards join digits in the natural reading order.
   */
  private fun reconstructGridText(visionText: Text): String {
    val elements =
      visionText.textBlocks
        .flatMap { it.lines }
        .flatMap { it.elements }
        .filter { it.boundingBox != null && it.text.isNotBlank() }
    if (elements.isEmpty()) return visionText.text

    return elements
      .sortedWith(
        compareBy<Text.Element> { it.boundingBox!!.centerY() / 36 }
          .thenBy { it.boundingBox!!.left },
      )
      .joinToString(" ") { it.text.trim() }
  }

  private fun scaleDownForLiveOcr(src: Bitmap, maxLongest: Int): Bitmap {
    val longest = maxOf(src.width, src.height)
    if (longest <= maxLongest) return src
    val scale = maxLongest.toFloat() / longest.toFloat()
    val w = (src.width * scale).toInt().coerceAtLeast(64)
    val h = (src.height * scale).toInt().coerceAtLeast(64)
    return Bitmap.createScaledBitmap(src, w, h, true)
  }

  private fun rotateBitmapIfNeeded(src: Bitmap, rotationDegrees: Int): Bitmap {
    if (rotationDegrees % 360 == 0) return src
    val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
    return Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
  }

  private fun enhanceContrastGrayscale(src: Bitmap, invert: Boolean): Bitmap {
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val contrast = if (invert) -1.85f else 1.85f
    val translate =
      if (invert) 255f + (0.5f * 1.85f - 0.5f) * 255f
      else (-0.5f * contrast + 0.5f) * 255f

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
