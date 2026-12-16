package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class HapticIntensity(
  val level: Int,
  val amplitudeScale: Float,
  val durationScale: Float,
) {
  LIGHT(level = 0, amplitudeScale = 0.55f, durationScale = 0.72f),
  MEDIUM(level = 1, amplitudeScale = 1.0f, durationScale = 1.0f),
  STRONG(level = 2, amplitudeScale = 1.55f, durationScale = 1.40f);

  companion object {
    fun fromLevel(level: Int): HapticIntensity =
      entries.firstOrNull { it.level == level } ?: MEDIUM
  }
}

object CalculatorHapticManager {

  private var vibrator: Vibrator? = null
  @Volatile private var currentIntensity: HapticIntensity = HapticIntensity.MEDIUM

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

  fun setIntensity(intensity: HapticIntensity) {
    currentIntensity = intensity
  }

  fun getIntensity(): HapticIntensity = currentIntensity

  fun vibrateKey(
    enabled: Boolean = true,
    intensity: HapticIntensity = currentIntensity,
  ) {
    if (!enabled) return
    vibratePulse(baseDurationMs = 11L, baseAmplitude = 95, intensity = intensity, mediumEffect = VibrationEffect.EFFECT_TICK)
  }

  fun vibrateEquals(
    enabled: Boolean = true,
    intensity: HapticIntensity = currentIntensity,
  ) {
    if (!enabled) return
    vibratePulse(baseDurationMs = 20L, baseAmplitude = 165, intensity = intensity, mediumEffect = VibrationEffect.EFFECT_HEAVY_CLICK)
  }

  fun vibrateBackspace(
    enabled: Boolean = true,
    intensity: HapticIntensity = currentIntensity,
  ) {
    if (!enabled) return
    vibratePulse(baseDurationMs = 13L, baseAmplitude = 115, intensity = intensity, mediumEffect = VibrationEffect.EFFECT_CLICK)
  }

  fun vibrateLongPress(
    enabled: Boolean = true,
    intensity: HapticIntensity = currentIntensity,
  ) {
    if (!enabled) return
    vibratePulse(baseDurationMs = 30L, baseAmplitude = 175, intensity = intensity, mediumEffect = null)
  }

  fun vibrateError(
    enabled: Boolean = true,
    intensity: HapticIntensity = currentIntensity,
  ) {
    if (!enabled) return
    try {
      val vib = vibrator ?: return
      if (!vib.hasVibrator()) return

      val duration = (16L * intensity.durationScale).roundToLong().coerceIn(8L, 36L)
      val amplitude = (125 * intensity.amplitudeScale).roundToInt().coerceIn(40, 255)

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vib.vibrate(
          VibrationEffect.createWaveform(
            longArrayOf(0, duration, 40, duration),
            intArrayOf(0, amplitude, 0, amplitude),
            -1,
          )
        )
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(longArrayOf(0, duration, 40, duration), -1)
      }
    } catch (_: Exception) {
    }
  }

  private fun vibratePulse(
    baseDurationMs: Long,
    baseAmplitude: Int,
    intensity: HapticIntensity,
    mediumEffect: Int?,
  ) {
    try {
      val vib = vibrator ?: return
      if (!vib.hasVibrator()) return

      val durationMs = (baseDurationMs * intensity.durationScale).roundToLong().coerceIn(5L, 55L)
      val amplitude = (baseAmplitude * intensity.amplitudeScale).roundToInt().coerceIn(28, 255)

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
        (intensity == HapticIntensity.MEDIUM || !vib.hasAmplitudeControl())
      ) {
        val effectId =
          when (intensity) {
            HapticIntensity.LIGHT -> VibrationEffect.EFFECT_TICK
            HapticIntensity.MEDIUM -> mediumEffect ?: VibrationEffect.EFFECT_CLICK
            HapticIntensity.STRONG -> VibrationEffect.EFFECT_HEAVY_CLICK
          }
        vib.vibrate(VibrationEffect.createPredefined(effectId))
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
      } else {
        @Suppress("DEPRECATION")
        vib.vibrate(durationMs)
      }
    } catch (_: Exception) {
    }
  }
}
