package com.deck.wallet.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Tactile haptic waveforms for card scrolling, card addition, and burn disintegration.
 * Uses OEM-calibrated predefined effects (EFFECT_TICK / EFFECT_HEAVY_CLICK) on API 29+
 * with USAGE_TOUCH attributes on API 33+ so haptics feel crisp and distinct across all devices.
 */
object DeckHaptics {
  @Volatile var enabled: Boolean = true

  private fun getVibrator(context: Context): Vibrator? =
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
    }.getOrNull()?.takeIf { it.hasVibrator() }

  private fun vibrateTouch(vib: Vibrator, effect: VibrationEffect) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val attrs = VibrationAttributes.Builder()
        .setUsage(VibrationAttributes.USAGE_TOUCH)
        .build()
      vib.vibrate(effect, attrs)
    } else {
      vib.vibrate(effect)
    }
  }

  fun playSwipeDetent(context: Context, view: View) {
    if (!enabled) return
    val vib = getVibrator(context)
    if (vib != null) {
      val played =
        runCatching {
          val effect =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            } else {
              VibrationEffect.createOneShot(18L, 165)
            }
          vibrateTouch(vib, effect)
          true
        }.getOrDefault(false)
      if (played) return
    }
    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
  }

  fun playSwipeSnapThud(context: Context, view: View) {
    if (!enabled) return
    val vib = getVibrator(context)
    if (vib != null) {
      val played =
        runCatching {
          val effect =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
              VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
            } else {
              VibrationEffect.createOneShot(32L, 235)
            }
          vibrateTouch(vib, effect)
          true
        }.getOrDefault(false)
      if (played) return
    }
    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
  }

  fun playCardAddedLift(context: Context, view: View) {
    playSwipeDetent(context, view)
  }

  fun playCardAddedTouchdown(context: Context, view: View) {
    if (!enabled) return
    val vib = getVibrator(context)
    if (vib != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val supported =
        runCatching {
          vib.areAllPrimitivesSupported(
            VibrationEffect.Composition.PRIMITIVE_THUD,
            VibrationEffect.Composition.PRIMITIVE_CLICK,
          )
        }.getOrDefault(false)
      if (supported) {
        runCatching {
          vibrateTouch(
            vib,
            VibrationEffect.startComposition()
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.90f)
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.78f, 55)
              .compose(),
          )
          return
        }
      }
    }
    if (vib != null) {
      runCatching {
        vibrateTouch(
          vib,
          VibrationEffect.createWaveform(
            longArrayOf(0L, 28L, 48L, 18L),
            intArrayOf(0, 210, 0, 165),
            -1,
          ),
        )
        return
      }
    }
    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
  }

  fun playBurnIgnite(context: Context, view: View) {
    playSwipeSnapThud(context, view)
  }

  fun playBurnCrackle(context: Context, view: View, intensity: Float) {
    if (!enabled) return
    val clamped = intensity.coerceIn(0.25f, 0.9f)
    val vib = getVibrator(context)
    if (vib != null) {
      runCatching {
        val ms = (14L + (clamped * 10f).toLong())
        val amp = (110 + (clamped * 120f).toInt()).coerceIn(90, 240)
        vibrateTouch(vib, VibrationEffect.createOneShot(ms, amp))
        return
      }
    }
    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
  }

  fun playBurnAshRelease(context: Context, view: View) {
    playSwipeDetent(context, view)
  }
}
