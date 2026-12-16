package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object CalculatorHapticManager {

  private var vibrator: Vibrator? = null

  fun init(context: Context) {
    if (vibrator != null) return
    try {
      val appCtx = context.applicationContext
      vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          vm?.defaultVibrator
        } else {
          @Suppress("DEPRECATION")
          appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
    }
  }

  fun vibrateKey(enabled: Boolean = true) {
    if (!enabled) return
    try {
      val vib = vibrator ?: return
      if (!vib.hasVibrator()) return

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vib.vibrate(VibrationEffect.createOneShot(10L, 80))
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(10L)
      }
    } catch (_: Exception) {
    }
  }

  fun vibrateEquals(enabled: Boolean = true) {
    if (!enabled) return
    try {
      val vib = vibrator ?: return
      if (!vib.hasVibrator()) return

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vib.vibrate(VibrationEffect.createOneShot(18L, 160))
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(18L)
      }
    } catch (_: Exception) {
    }
  }

  fun vibrateBackspace(enabled: Boolean = true) {
    if (!enabled) return
    try {
      val vib = vibrator ?: return
      if (!vib.hasVibrator()) return

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        vib.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vib.vibrate(VibrationEffect.createOneShot(12L, 100))
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(12L)
      }
    } catch (_: Exception) {
    }
  }

  fun vibrateLongPress(enabled: Boolean = true) {
    if (!enabled) return
    try {
      val vib = vibrator ?: return
      if (!vib.hasVibrator()) return

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vib.vibrate(VibrationEffect.createOneShot(32L, 180))
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(32L)
      }
    } catch (_: Exception) {
    }
  }

  fun vibrateError(enabled: Boolean = true) {
    if (!enabled) return
    try {
      val vib = vibrator ?: return
      if (!vib.hasVibrator()) return

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vib.vibrate(
          VibrationEffect.createWaveform(
            longArrayOf(0, 16, 40, 16),
            intArrayOf(0, 120, 0, 120),
            -1
          )
        )
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(longArrayOf(0, 16, 40, 16), -1)
      }
    } catch (_: Exception) {
    }
  }
}
