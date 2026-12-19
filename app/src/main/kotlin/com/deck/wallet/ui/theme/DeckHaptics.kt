package com.deck.wallet.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Tactile haptic waveforms for signature card interactions (card addition & burn disintegration),
 * using Android 11+ VibrationEffect compositions where supported and clean waveform/view fallbacks.
 */
object DeckHaptics {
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

  fun playCardAddedLift(context: Context, view: View) {
    val vib = getVibrator(context)
    if (vib != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val supported =
        runCatching {
          vib.areAllPrimitivesSupported(
            VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
            VibrationEffect.Composition.PRIMITIVE_TICK,
          )
        }.getOrDefault(false)
      if (supported) {
        runCatching {
          vib.vibrate(
            VibrationEffect.startComposition()
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.35f)
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.50f, 35)
              .compose(),
          )
          return
        }
      }
    }
    if (vib != null) {
      runCatching {
        vib.vibrate(VibrationEffect.createOneShot(14L, 95))
        return
      }
    }
    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
  }

  fun playCardAddedTouchdown(context: Context, view: View) {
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
          vib.vibrate(
            VibrationEffect.startComposition()
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.85f)
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f, 55)
              .compose(),
          )
          return
        }
      }
    }
    if (vib != null) {
      runCatching {
        vib.vibrate(
          VibrationEffect.createWaveform(
            longArrayOf(0L, 26L, 48L, 14L),
            intArrayOf(0, 175, 0, 130),
            -1,
          ),
        )
        return
      }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    } else {
      view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
  }

  fun playBurnIgnite(context: Context, view: View) {
    val vib = getVibrator(context)
    if (vib != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val supported =
        runCatching {
          vib.areAllPrimitivesSupported(
            VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
            VibrationEffect.Composition.PRIMITIVE_CLICK,
          )
        }.getOrDefault(false)
      if (supported) {
        runCatching {
          vib.vibrate(
            VibrationEffect.startComposition()
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.55f)
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.72f, 40)
              .compose(),
          )
          return
        }
      }
    }
    if (vib != null) {
      runCatching {
        vib.vibrate(VibrationEffect.createOneShot(22L, 150))
        return
      }
    }
    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
  }

  fun playBurnCrackle(context: Context, view: View, intensity: Float) {
    val clamped = intensity.coerceIn(0.2f, 0.85f)
    val vib = getVibrator(context)
    if (vib != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val supported =
        runCatching {
          vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        }.getOrDefault(false)
      if (supported) {
        runCatching {
          vib.vibrate(
            VibrationEffect.startComposition()
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, clamped)
              .compose(),
          )
          return
        }
      }
    }
    if (vib != null) {
      runCatching {
        val ms = (8L + (clamped * 8f).toLong())
        val amp = (55 + (clamped * 120f).toInt()).coerceIn(30, 220)
        vib.vibrate(VibrationEffect.createOneShot(ms, amp))
        return
      }
    }
    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
  }

  fun playSwipeDetent(context: Context, view: View) {
    val vib = getVibrator(context)
    if (vib != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val supported =
        runCatching {
          vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        }.getOrDefault(false)
      if (supported) {
        runCatching {
          vib.vibrate(
            VibrationEffect.startComposition()
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.42f)
              .compose(),
          )
          return
        }
      }
    }
    if (vib != null) {
      runCatching {
        vib.vibrate(VibrationEffect.createOneShot(9L, 75))
        return
      }
    }
    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
  }

  fun playSwipeSnapThud(context: Context, view: View) {
    val vib = getVibrator(context)
    if (vib != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val supported =
        runCatching {
          vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD)
        }.getOrDefault(false)
      if (supported) {
        runCatching {
          vib.vibrate(
            VibrationEffect.startComposition()
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.78f)
              .compose(),
          )
          return
        }
      }
    }
    if (vib != null) {
      runCatching {
        vib.vibrate(VibrationEffect.createOneShot(18L, 145))
        return
      }
    }
    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
  }

  fun playBurnAshRelease(context: Context, view: View) {
    val vib = getVibrator(context)
    if (vib != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val supported =
        runCatching {
          vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
        }.getOrDefault(false)
      if (supported) {
        runCatching {
          vib.vibrate(
            VibrationEffect.startComposition()
              .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.36f)
              .compose(),
          )
          return
        }
      }
    }
    if (vib != null) {
      runCatching {
        vib.vibrate(VibrationEffect.createOneShot(10L, 65))
        return
      }
    }
    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
  }
}
