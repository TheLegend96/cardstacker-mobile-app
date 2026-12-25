package com.deck.wallet.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.exifinterface.media.ExifInterface
import com.deck.wallet.model.CardFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Target width/height (`5:3`) matching `CardFrontFace` proportions. */
const val WARPED_CARD_WIDTH = 1000
const val WARPED_CARD_HEIGHT = 600

/**
 * Dominant back-color result extracted from a warped card photo:
 * - [matchedFinishId]: nearest [com.deck.wallet.model.CardFinish] preset
 * - [dominantColorArgb]: exact cluster ARGB color when `>= 72%` (`80-90%` single-color cards) shares
 *   one dominant color; `null` for multi-color graphic cards
 */
data class CapturedCardColorAnalysis(
  val matchedFinishId: String,
  val dominantColorArgb: Long?,
  val dominantRatio: Float,
  val previewColorArgb: Long,
)

/**
 * Samples the interior of a warped card bitmap (`1000x600`), clusters nearby pixels, and determines
 * whether `>= 72%` of the card is a single dominant color vs multi-color artwork.
 */
fun analyzeCapturedCardColor(bitmap: Bitmap): CapturedCardColorAnalysis {
  val w = bitmap.width
  val h = bitmap.height
  if (w < 8 || h < 8) {
    return CapturedCardColorAnalysis("obsidian", null, 0f, 0xFF151414L)
  }

  val cols = 28
  val rows = 16
  val samples = ArrayList<Int>(cols * rows)
  for (ry in 0 until rows) {
    val y = ((0.12f + 0.76f * (ry + 0.5f) / rows) * h).toInt().coerceIn(0, h - 1)
    for (cx in 0 until cols) {
      val x = ((0.10f + 0.80f * (cx + 0.5f) / cols) * w).toInt().coerceIn(0, w - 1)
      samples.add(bitmap.getPixel(x, y))
    }
  }

  val matchedPreset = CardFormatter.matchFinishFromRgbSamples(samples)
  if (samples.isEmpty()) {
    val fallback = matchedPreset.baseColor.toArgb().toLong() and 0xFFFFFFFFL
    return CapturedCardColorAnalysis(matchedPreset.id, null, 0f, fallback)
  }

  data class ColorCluster(
    var sumR: Long = 0,
    var sumG: Long = 0,
    var sumB: Long = 0,
    var count: Int = 0,
  ) {
    fun centerR(): Float = sumR.toFloat() / count.coerceAtLeast(1)
    fun centerG(): Float = sumG.toFloat() / count.coerceAtLeast(1)
    fun centerB(): Float = sumB.toFloat() / count.coerceAtLeast(1)
  }

  val clusters = ArrayList<ColorCluster>()
  val threshold = 44f
  for (pixel in samples) {
    val r = (pixel shr 16) and 0xFF
    val g = (pixel shr 8) and 0xFF
    val b = pixel and 0xFF

    var bestCluster: ColorCluster? = null
    var bestDist = threshold
    for (c in clusters) {
      val dr = r - c.centerR()
      val dg = g - c.centerG()
      val db = b - c.centerB()
      val d = sqrt(dr * dr + dg * dg + db * db)
      if (d < bestDist) {
        bestDist = d
        bestCluster = c
      }
    }
    if (bestCluster != null) {
      bestCluster.sumR += r
      bestCluster.sumG += g
      bestCluster.sumB += b
      bestCluster.count++
    } else {
      clusters.add(ColorCluster(r.toLong(), g.toLong(), b.toLong(), 1))
    }
  }

  val top = clusters.maxByOrNull { it.count }
  val ratio = if (top != null) top.count.toFloat() / samples.size.toFloat() else 0f
  val dominantArgb =
    if (top != null) {
      val r = top.centerR().roundToInt().coerceIn(0, 255).toLong()
      val g = top.centerG().roundToInt().coerceIn(0, 255).toLong()
      val b = top.centerB().roundToInt().coerceIn(0, 255).toLong()
      0xFF000000L or (r shl 16) or (g shl 8) or b
    } else {
      0xFF151414L
    }

  val isSingleDominantColor = ratio >= 0.72f
  return CapturedCardColorAnalysis(
    matchedFinishId = matchedPreset.id,
    dominantColorArgb = if (isSingleDominantColor) dominantArgb else null,
    dominantRatio = ratio,
    previewColorArgb = dominantArgb,
  )
}

/**
 * Result of analyzing a live camera Y-plane frame for a physical payment card.
 *
 * [corners] are normalized `[0f..1f]` in upright analyzed buffer space, ordered
 * `[topLeft, topRight, bottomRight, bottomLeft]`.
 */
data class DetectedCardQuad(
  val corners: List<Offset>,
  val sourceAspectRatio: Float,
  val confidence: Float,
)

/** Default 4-corner inset used when manual framing starts (e.g., gallery import). */
fun defaultCardCorners(sourceAspectRatio: Float): List<Offset> {
  val cardRatio = 5f / 3f
  var width = 0.80f
  var height = (width * sourceAspectRatio) / cardRatio
  if (height > 0.72f) {
    height = 0.72f
    width = ((height * cardRatio) / sourceAspectRatio).coerceIn(0.35f, 0.86f)
  }
  val left = (1f - width) * 0.5f
  val top = (1f - height) * 0.5f
  return listOf(
    Offset(left, top),
    Offset(left + width, top),
    Offset(left + width, top + height),
    Offset(left, top + height),
  )
}

/** Decodes a gallery/file URI with EXIF orientation applied, capped at [maxDim]. */
fun decodeOrientedBitmap(
  context: Context,
  uri: Uri,
  maxDim: Int = 2048,
): Bitmap? {
  // Single-pass platform ImageDecoder (API 28+): reads once, respects EXIF orientation, avoids
  // double-opening restricted content provider streams.
  val platformDecoded =
    runCatching {
      val source = ImageDecoder.createSource(context.contentResolver, uri)
      ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.isMutableRequired = false
        val srcW = info.size.width
        val srcH = info.size.height
        val longest = max(srcW, srcH)
        if (longest > maxDim && longest > 0) {
          val scale = maxDim.toFloat() / longest.toFloat()
          decoder.setTargetSize(
            max(1, (srcW * scale).roundToInt()),
            max(1, (srcH * scale).roundToInt()),
          )
        }
      }
    }.getOrNull()
  if (platformDecoded != null) {
    return if (platformDecoded.config == Bitmap.Config.ARGB_8888) {
      platformDecoded
    } else {
      val copy = platformDecoded.copy(Bitmap.Config.ARGB_8888, false)
      platformDecoded.recycle()
      copy
    }
  }

  return runCatching {
    val exifOrientation =
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          ExifInterface(stream).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
          )
        }
      }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { stream ->
      BitmapFactory.decodeStream(stream, null, bounds)
    } ?: return null
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    val longest = max(bounds.outWidth, bounds.outHeight)
    while (longest / sampleSize > maxDim * 2) {
      sampleSize *= 2
    }

    val decodeOpts =
      BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
    val raw =
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return null

    applyExifAndScale(raw, exifOrientation, maxDim)
  }.getOrNull()
}

/** Decodes an in-memory JPEG [ImageProxy] from CameraX `ImageCapture` with upright orientation. */
fun decodeCapturedImageProxy(
  image: ImageProxy,
  maxDim: Int = 2048,
): Bitmap? {
  val buffer = image.planes.firstOrNull()?.buffer ?: return null
  val bytes = ByteArray(buffer.remaining())
  buffer.get(bytes)

  val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
  BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
  if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

  var sampleSize = 1
  val longest = max(bounds.outWidth, bounds.outHeight)
  while (longest / sampleSize > maxDim * 2) {
    sampleSize *= 2
  }

  val raw =
    BitmapFactory.decodeByteArray(
      bytes,
      0,
      bytes.size,
      BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
      },
    ) ?: return null

  return applyRotationAndScale(raw, image.imageInfo.rotationDegrees, maxDim)
}

private fun applyExifAndScale(
  source: Bitmap,
  exifOrientation: Int,
  maxDim: Int,
): Bitmap {
  val matrix = Matrix()
  when (exifOrientation) {
    ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
    ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
    ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
    ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
    ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
    ExifInterface.ORIENTATION_TRANSPOSE -> {
      matrix.postRotate(90f)
      matrix.postScale(-1f, 1f)
    }
    ExifInterface.ORIENTATION_TRANSVERSE -> {
      matrix.postRotate(270f)
      matrix.postScale(-1f, 1f)
    }
  }
  return transformAndCap(source, matrix, maxDim)
}

private fun applyRotationAndScale(
  source: Bitmap,
  rotationDegrees: Int,
  maxDim: Int,
): Bitmap {
  val matrix = Matrix()
  if (rotationDegrees != 0) {
    matrix.postRotate(rotationDegrees.toFloat())
  }
  return transformAndCap(source, matrix, maxDim)
}

private fun transformAndCap(
  source: Bitmap,
  orientationMatrix: Matrix,
  maxDim: Int,
): Bitmap {
  val rotated =
    if (orientationMatrix.isIdentity) {
      source
    } else {
      val created =
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, orientationMatrix, true)
      if (created != source) source.recycle()
      created
    }

  val longest = max(rotated.width, rotated.height)
  if (longest <= maxDim && rotated.config == Bitmap.Config.ARGB_8888) {
    return rotated
  }
  val scale = min(1f, maxDim.toFloat() / longest.toFloat())
  val targetW = max(1, (rotated.width * scale).roundToInt())
  val targetH = max(1, (rotated.height * scale).roundToInt())
  val scaled = Bitmap.createScaledBitmap(rotated, targetW, targetH, true)
  if (scaled != rotated) rotated.recycle()
  return if (scaled.config == Bitmap.Config.ARGB_8888) {
    scaled
  } else {
    val copy = scaled.copy(Bitmap.Config.ARGB_8888, false)
    scaled.recycle()
    copy
  }
}

/**
 * Perspective-warps the user's 4 selected normalized corners (`[TL, TR, BR, BL]`) into a
 * straightened `1000 x 600` (`5:3`) front card bitmap using `Matrix.setPolyToPoly`.
 */
fun warpCardQuad(
  source: Bitmap,
  normalizedCorners: List<Offset>,
  outputWidth: Int = WARPED_CARD_WIDTH,
  outputHeight: Int = WARPED_CARD_HEIGHT,
): Bitmap {
  val corners =
    if (normalizedCorners.size == 4) {
      normalizedCorners
    } else {
      defaultCardCorners(source.width.toFloat() / source.height.coerceAtLeast(1).toFloat())
    }
  val w = source.width.toFloat()
  val h = source.height.toFloat()
  val src =
    floatArrayOf(
      corners[0].x.coerceIn(0f, 1f) * w,
      corners[0].y.coerceIn(0f, 1f) * h,
      corners[1].x.coerceIn(0f, 1f) * w,
      corners[1].y.coerceIn(0f, 1f) * h,
      corners[2].x.coerceIn(0f, 1f) * w,
      corners[2].y.coerceIn(0f, 1f) * h,
      corners[3].x.coerceIn(0f, 1f) * w,
      corners[3].y.coerceIn(0f, 1f) * h,
    )
  val outW = outputWidth.toFloat()
  val outH = outputHeight.toFloat()
  val dst =
    floatArrayOf(
      0f,
      0f,
      outW,
      0f,
      outW,
      outH,
      0f,
      outH,
    )

  val matrix = Matrix()
  matrix.setPolyToPoly(src, 0, dst, 0, 4)

  val out = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
  val canvas = Canvas(out)
  val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
  canvas.drawBitmap(source, matrix, paint)
  return out
}

/**
 * Lightweight on-device card rectangle / perspective quad detector operating strictly on the Y
 * luminance plane of CameraX `ImageAnalysis` frames.
 *
 * Designed for Adobe-Scan-like live edge tracking with zero network usage or native ML dependencies.
 */
class CardQuadDetector {
  private var smoothedCorners: List<Offset>? = null
  private var stableSinceMs: Long = 0L

  fun reset() {
    smoothedCorners = null
    stableSinceMs = 0L
  }

  /**
   * Analyzes [image] and returns the tracked card quad + stability progress `0f..1f`.
   */
  fun analyze(
    image: ImageProxy,
    nowMs: Long,
  ): Pair<DetectedCardQuad?, Float> {
    val yPlane = image.planes.firstOrNull() ?: return null to 0f
    val rawW = image.width
    val rawH = image.height
    val rot = ((image.imageInfo.rotationDegrees % 360) + 360) % 360
    val orientedW = if (rot == 90 || rot == 270) rawH else rawW
    val orientedH = if (rot == 90 || rot == 270) rawW else rawH
    if (orientedW <= 0 || orientedH <= 0) return null to 0f

    // Target downsampled long edge ~128px (~96x128 or ~72x128).
    val targetLong = 128
    val scale = targetLong.toFloat() / max(orientedW, orientedH).toFloat()
    val gridW = max(36, (orientedW * scale).roundToInt())
    val gridH = max(36, (orientedH * scale).roundToInt())

    val luma = sampleOrientedLuma(yPlane, rawW, rawH, rot, gridW, gridH)
    val rawQuad = detectQuadInLuma(luma, gridW, gridH)
    val sourceAspect = orientedW.toFloat() / orientedH.toFloat()

    if (rawQuad == null) {
      smoothedCorners = null
      stableSinceMs = 0L
      return null to 0f
    }

    val prev = smoothedCorners
    val next =
      if (prev == null) {
        stableSinceMs = nowMs
        rawQuad.corners
      } else {
        val alpha = 0.36f
        val blended =
          List(4) { i ->
            Offset(
              x = prev[i].x + (rawQuad.corners[i].x - prev[i].x) * alpha,
              y = prev[i].y + (rawQuad.corners[i].y - prev[i].y) * alpha,
            )
          }
        val maxDrift =
          (0..3).maxOf { i ->
            hypot(blended[i].x - prev[i].x, blended[i].y - prev[i].y)
          }
        if (maxDrift > 0.024f) {
          stableSinceMs = nowMs
        }
        blended
      }
    smoothedCorners = next
    val steadyProgress = ((nowMs - stableSinceMs).coerceAtLeast(0L) / 520f).coerceIn(0f, 1f)
    return rawQuad.copy(corners = next, sourceAspectRatio = sourceAspect) to steadyProgress
  }

  private fun sampleOrientedLuma(
    plane: ImageProxy.PlaneProxy,
    rawW: Int,
    rawH: Int,
    rot: Int,
    outW: Int,
    outH: Int,
  ): IntArray {
    val buffer = plane.buffer
    val rowStride = plane.rowStride
    val pixelStride = plane.pixelStride
    val out = IntArray(outW * outH)
    val limit = buffer.limit()

    for (oy in 0 until outH) {
      val v = (oy + 0.5f) / outH.toFloat()
      for (ox in 0 until outW) {
        val u = (ox + 0.5f) / outW.toFloat()
        val rx: Int
        val ry: Int
        when (rot) {
          90 -> {
            rx = (v * (rawW - 1)).roundToInt()
            ry = ((1f - u) * (rawH - 1)).roundToInt()
          }
          180 -> {
            rx = ((1f - u) * (rawW - 1)).roundToInt()
            ry = ((1f - v) * (rawH - 1)).roundToInt()
          }
          270 -> {
            rx = ((1f - v) * (rawW - 1)).roundToInt()
            ry = (u * (rawH - 1)).roundToInt()
          }
          else -> {
            rx = (u * (rawW - 1)).roundToInt()
            ry = (v * (rawH - 1)).roundToInt()
          }
        }
        val idx = ry * rowStride + rx * pixelStride
        out[oy * outW + ox] = if (idx in 0 until limit) buffer.get(idx).toInt() and 0xFF else 0
      }
    }
    return out
  }

  private fun detectQuadInLuma(
    luma: IntArray,
    w: Int,
    h: Int,
  ): DetectedCardQuad? {
    // 1. Light 3x3 box blur to dampen camera grain before gradient computation.
    val smooth = IntArray(w * h)
    for (y in 1 until h - 1) {
      val row = y * w
      for (x in 1 until w - 1) {
        val sum =
          luma[row - w + x - 1] + luma[row - w + x] + luma[row - w + x + 1] +
            luma[row + x - 1] + luma[row + x] + luma[row + x + 1] +
            luma[row + w + x - 1] + luma[row + w + x] + luma[row + w + x + 1]
        smooth[row + x] = sum / 9
      }
    }

    // 2. Sobel directional edge energy + 2D integral tables for fast rectangle edge support.
    val hEdge = FloatArray(w * h)
    val vEdge = FloatArray(w * h)
    val hPref = FloatArray(w * h)
    val vPref = FloatArray(w * h)

    for (y in 2 until h - 2) {
      val rPrev = (y - 1) * w
      val rCurr = y * w
      val rNext = (y + 1) * w
      for (x in 2 until w - 2) {
        val gx =
          abs(
            (smooth[rPrev + x + 1] + 2 * smooth[rCurr + x + 1] + smooth[rNext + x + 1]) -
              (smooth[rPrev + x - 1] + 2 * smooth[rCurr + x - 1] + smooth[rNext + x - 1]),
          ).toFloat()
        val gy =
          abs(
            (smooth[rNext + x - 1] + 2 * smooth[rNext + x] + smooth[rNext + x + 1]) -
              (smooth[rPrev + x - 1] + 2 * smooth[rPrev + x] + smooth[rPrev + x + 1]),
          ).toFloat()

        // Favor clear boundary gradients and suppress diagonal texture clutter.
        val hs = if (gy > 26f && gy > gx * 1.15f) min(gy, 220f) else 0f
        val vs = if (gx > 26f && gx > gy * 1.15f) min(gx, 220f) else 0f
        hEdge[rCurr + x] = hs
        vEdge[rCurr + x] = vs
      }
    }

    for (y in 1 until h) {
      var rowHSum = 0f
      var rowVSum = 0f
      val r = y * w
      val rPrev = (y - 1) * w
      for (x in 1 until w) {
        rowHSum += hEdge[r + x]
        rowVSum += vEdge[r + x]
        hPref[r + x] = hPref[rPrev + x] + rowHSum
        vPref[r + x] = vPref[rPrev + x] + rowVSum
      }
    }

    fun rectSum(
      pref: FloatArray,
      x0: Int,
      y0: Int,
      x1: Int,
      y1: Int,
    ): Float {
      val ax = x0.coerceIn(1, w - 2)
      val ay = y0.coerceIn(1, h - 2)
      val bx = x1.coerceIn(ax, w - 1)
      val by = y1.coerceIn(ay, h - 1)
      return pref[by * w + bx] - pref[(ay - 1) * w + bx] - pref[by * w + (ax - 1)] +
        pref[(ay - 1) * w + (ax - 1)]
    }

    // 3. Multi-scale coarse search for landscape (~1.586:1) and portrait-held cards.
    val band = 2
    var bestScore = 0f
    var bestBox = intArrayOf(0, 0, 0, 0)
    val ratios = floatArrayOf(1.586f, 1.48f, 1.70f, 1f / 1.586f)

    for (ratio in ratios) {
      val minW = (w * 0.42f).roundToInt()
      val maxW = (w * 0.90f).roundToInt()
      val stepW = max(3, (maxW - minW) / 8)
      var bw = minW
      while (bw <= maxW) {
        val bh = (bw / ratio).roundToInt()
        if (bh in (h * 0.22f).roundToInt()..(h * 0.86f).roundToInt()) {
          val xMargin = 4
          val yMargin = 4
          val stepX = max(3, (w - bw - 2 * xMargin) / 6)
          val stepY = max(3, (h - bh - 2 * yMargin) / 7)
          var x0 = xMargin
          while (x0 + bw < w - xMargin) {
            var y0 = yMargin
            while (y0 + bh < h - yMargin) {
              val x1 = x0 + bw
              val y1 = y0 + bh

              val trimX = max(2, bw / 10)
              val trimY = max(2, bh / 10)
              val topMean =
                rectSum(hPref, x0 + trimX, y0 - band, x1 - trimX, y0 + band) /
                  ((bw - 2 * trimX).coerceAtLeast(1) * (band * 2 + 1)).toFloat()
              val botMean =
                rectSum(hPref, x0 + trimX, y1 - band, x1 - trimX, y1 + band) /
                  ((bw - 2 * trimX).coerceAtLeast(1) * (band * 2 + 1)).toFloat()
              val leftMean =
                rectSum(vPref, x0 - band, y0 + trimY, x0 + band, y1 - trimY) /
                  ((bh - 2 * trimY).coerceAtLeast(1) * (band * 2 + 1)).toFloat()
              val rightMean =
                rectSum(vPref, x1 - band, y0 + trimY, x1 + band, y1 - trimY) /
                  ((bh - 2 * trimY).coerceAtLeast(1) * (band * 2 + 1)).toFloat()

              val minSide = min(min(topMean, botMean), min(leftMean, rightMean))
              if (minSide >= 5.5f) {
                val interiorArea =
                  ((bw - 4 * trimX).coerceAtLeast(1) * (bh - 4 * trimY).coerceAtLeast(1)).toFloat()
                val interiorEnergy =
                  (rectSum(hPref, x0 + 2 * trimX, y0 + 2 * trimY, x1 - 2 * trimX, y1 - 2 * trimY) +
                    rectSum(
                      vPref,
                      x0 + 2 * trimX,
                      y0 + 2 * trimY,
                      x1 - 2 * trimX,
                      y1 - 2 * trimY,
                    )) / interiorArea
                val meanPerim = (topMean + botMean + leftMean + rightMean) * 0.25f
                val areaBonus = 0.85f + 0.30f * ((bw * bh).toFloat() / (w * h).toFloat())
                val score = (meanPerim * 0.65f + minSide * 0.35f - interiorEnergy * 0.12f) * areaBonus
                if (score > bestScore) {
                  bestScore = score
                  bestBox = intArrayOf(x0, y0, x1, y1)
                }
              }
              y0 += stepY
            }
            x0 += stepX
          }
        }
        bw += stepW
      }
    }

    if (bestScore < 10f) return null

    // 4. Refine each of the 4 sides via robust median line fitting on peak gradient points.
    val bx0 = bestBox[0]
    val by0 = bestBox[1]
    val bx1 = bestBox[2]
    val by1 = bestBox[3]
    val searchSpanY = max(4, (by1 - by0) / 8)
    val searchSpanX = max(4, (bx1 - bx0) / 8)

    val topPts = collectHorizontalEdgePoints(hEdge, w, h, bx0, bx1, by0, searchSpanY)
    val botPts = collectHorizontalEdgePoints(hEdge, w, h, bx0, bx1, by1, searchSpanY)
    val leftPts = collectVerticalEdgePoints(vEdge, w, h, by0, by1, bx0, searchSpanX)
    val rightPts = collectVerticalEdgePoints(vEdge, w, h, by0, by1, bx1, searchSpanX)

    if (topPts.size < 5 || botPts.size < 5 || leftPts.size < 5 || rightPts.size < 5) {
      return null
    }

    val topLine = fitRobustLineYX(topPts) // y = a*x + b
    val botLine = fitRobustLineYX(botPts) // y = a*x + b
    val leftLine = fitRobustLineXY(leftPts) // x = c*y + d
    val rightLine = fitRobustLineXY(rightPts) // x = c*y + d

    val tl = intersectYXandXY(topLine, leftLine) ?: return null
    val tr = intersectYXandXY(topLine, rightLine) ?: return null
    val br = intersectYXandXY(botLine, rightLine) ?: return null
    val bl = intersectYXandXY(botLine, leftLine) ?: return null

    // Validate quad geometry (bounds, convexity, tilt angle, card aspect).
    val pts = listOf(tl, tr, br, bl)
    if (pts.any { it.x < 1f || it.x > w - 2f || it.y < 1f || it.y > h - 2f }) return null

    val topLen = hypot(tr.x - tl.x, tr.y - tl.y)
    val botLen = hypot(br.x - bl.x, br.y - bl.y)
    val leftLen = hypot(bl.x - tl.x, bl.y - tl.y)
    val rightLen = hypot(br.x - tr.x, br.y - tr.y)
    if (min(min(topLen, botLen), min(leftLen, rightLen)) < w * 0.22f) return null

    val topAngleDeg = abs(atan2(tr.y - tl.y, tr.x - tl.x) * 180.0 / PI)
    val leftAngleDeg = abs(atan2(bl.x - tl.x, bl.y - tl.y) * 180.0 / PI)
    if (topAngleDeg > 24.0 || leftAngleDeg > 24.0) return null

    val avgW = (topLen + botLen) * 0.5f
    val avgH = (leftLen + rightLen) * 0.5f
    val quadRatio = max(avgW, avgH) / min(avgW, avgH).coerceAtLeast(1f)
    if (quadRatio !in 1.25f..1.98f) return null

    val normalized =
      pts.map { p ->
        Offset(
          x = (p.x / w.toFloat()).coerceIn(0.02f, 0.98f),
          y = (p.y / h.toFloat()).coerceIn(0.02f, 0.98f),
        )
      }
    val conf = ((bestScore - 10f) / 28f).coerceIn(0.35f, 1f)
    return DetectedCardQuad(
      corners = normalized,
      sourceAspectRatio = w.toFloat() / h.toFloat(),
      confidence = conf,
    )
  }

  private fun collectHorizontalEdgePoints(
    hEdge: FloatArray,
    w: Int,
    h: Int,
    x0: Int,
    x1: Int,
    targetY: Int,
    spanY: Int,
  ): List<Offset> {
    val margin = max(2, (x1 - x0) / 10)
    val xs = (x0 + margin)..(x1 - margin)
    val pts = ArrayList<Offset>()
    for (x in xs step max(1, (x1 - x0) / 20)) {
      var bestY = targetY
      var bestVal = 24f
      val sy0 = (targetY - spanY).coerceIn(2, h - 3)
      val sy1 = (targetY + spanY).coerceIn(2, h - 3)
      for (y in sy0..sy1) {
        val v = hEdge[y * w + x]
        if (v > bestVal) {
          bestVal = v
          bestY = y
        }
      }
      if (bestVal > 28f) {
        pts.add(Offset(x.toFloat(), bestY.toFloat()))
      }
    }
    return pts
  }

  private fun collectVerticalEdgePoints(
    vEdge: FloatArray,
    w: Int,
    h: Int,
    y0: Int,
    y1: Int,
    targetX: Int,
    spanX: Int,
  ): List<Offset> {
    val margin = max(2, (y1 - y0) / 10)
    val ys = (y0 + margin)..(y1 - margin)
    val pts = ArrayList<Offset>()
    for (y in ys step max(1, (y1 - y0) / 20)) {
      var bestX = targetX
      var bestVal = 24f
      val sx0 = (targetX - spanX).coerceIn(2, w - 3)
      val sx1 = (targetX + spanX).coerceIn(2, w - 3)
      for (x in sx0..sx1) {
        val v = vEdge[y * w + x]
        if (v > bestVal) {
          bestVal = v
          bestX = x
        }
      }
      if (bestVal > 28f) {
        pts.add(Offset(bestX.toFloat(), y.toFloat()))
      }
    }
    return pts
  }

  /** Theil-Sen median line fit for `y = slope * x + intercept`. */
  private fun fitRobustLineYX(points: List<Offset>): Pair<Float, Float> {
    val slopes = ArrayList<Float>()
    for (i in points.indices) {
      for (j in i + 1 until points.size) {
        val dx = points[j].x - points[i].x
        if (abs(dx) >= 2f) {
          slopes.add((points[j].y - points[i].y) / dx)
        }
      }
    }
    slopes.sort()
    val slope = if (slopes.isNotEmpty()) slopes[slopes.size / 2].coerceIn(-0.45f, 0.45f) else 0f
    val intercepts = points.map { it.y - slope * it.x }.sorted()
    val intercept = intercepts[intercepts.size / 2]
    return slope to intercept
  }

  /** Theil-Sen median line fit for `x = slope * y + intercept`. */
  private fun fitRobustLineXY(points: List<Offset>): Pair<Float, Float> {
    val slopes = ArrayList<Float>()
    for (i in points.indices) {
      for (j in i + 1 until points.size) {
        val dy = points[j].y - points[i].y
        if (abs(dy) >= 2f) {
          slopes.add((points[j].x - points[i].x) / dy)
        }
      }
    }
    slopes.sort()
    val slope = if (slopes.isNotEmpty()) slopes[slopes.size / 2].coerceIn(-0.45f, 0.45f) else 0f
    val intercepts = points.map { it.x - slope * it.y }.sorted()
    val intercept = intercepts[intercepts.size / 2]
    return slope to intercept
  }

  private fun intersectYXandXY(
    yx: Pair<Float, Float>, // y = a*x + b
    xy: Pair<Float, Float>, // x = c*y + d
  ): Offset? {
    val (a, b) = yx
    val (c, d) = xy
    val denom = 1f - a * c
    if (abs(denom) < 0.1f) return null
    val y = (a * d + b) / denom
    val x = c * y + d
    return Offset(x, y)
  }
}
