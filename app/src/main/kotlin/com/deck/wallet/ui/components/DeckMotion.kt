package com.deck.wallet.ui.components

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Direct port of `src/deck-motion.ts` so the Compose card stack reproduces the exact
 * continuous monotone-cubic pose interpolation and damped spring physics.
 */
object DeckMotion {
  fun clamp(value: Float, minValue: Float, maxValue: Float): Float =
    max(minValue, min(value, maxValue))

  fun wrap(index: Int, length: Int): Int {
    if (length <= 0) return 0
    return ((index % length) + length) % length
  }

  fun wrapFloat(value: Float, length: Int): Float {
    if (length <= 0) return 0f
    return ((value % length) + length) % length
  }

  fun curve(stops: FloatArray, depth: Float): Float {
    val n = clamp(depth + 1f, 0f, (stops.size - 1).toFloat())
    val i = min(kotlin.math.floor(n).toInt(), stops.size - 2)
    val t = n - i
    val a = stops[i]
    val b = stops[i + 1]
    fun slope(left: Float, right: Float): Float =
      if (left * right > 0f) 2f * left * right / (left + right) else 0f

    val m = if (i == 0) b - a else slope(a - stops[i - 1], b - a)
    val k = if (i + 2 == stops.size) b - a else slope(b - a, stops[i + 2] - b)
    return a + t * (m + t * (3f * (b - a) - 2f * m - k + t * (m + k - 2f * (b - a))))
  }

  data class SpringStep(val position: Float, val velocity: Float)

  fun springStep(
    position: Float,
    velocity: Float,
    target: Float,
    dtSeconds: Float,
  ): SpringStep {
    var pos = position
    var vel = velocity
    val steps = max(1, ceil(dtSeconds / 0.008f).toInt())
    val subDt = dtSeconds / steps
    repeat(steps) {
      vel += (380f * (target - pos) - 31.5f * vel) * subDt
      pos += vel * subDt
    }
    return SpringStep(pos, vel)
  }
}
