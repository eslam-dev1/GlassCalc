package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.exp
import kotlin.math.sin

object CalculatorSoundManager {

  private const val SAMPLE_RATE = 22050
  private val executor = Executors.newSingleThreadExecutor()

  private var keyTrack: AudioTrack? = null
  private var operatorTrack: AudioTrack? = null
  private var equalsTrack: AudioTrack? = null
  private var backspaceTrack: AudioTrack? = null

  private val keyBuffer: ByteArray by lazy {
    synthesizeClick(durationMs = 12, startFreq = 1350.0, endFreq = 820.0, decay = 260.0, peak = 7200.0)
  }

  private val operatorBuffer: ByteArray by lazy {
    synthesizeClick(durationMs = 14, startFreq = 1050.0, endFreq = 680.0, decay = 230.0, peak = 7600.0)
  }

  private val equalsBuffer: ByteArray by lazy {
    synthesizeEqualsChime()
  }

  private val backspaceBuffer: ByteArray by lazy {
    synthesizeClick(durationMs = 11, startFreq = 760.0, endFreq = 460.0, decay = 280.0, peak = 6800.0)
  }

  private fun synthesizeClick(
    durationMs: Int,
    startFreq: Double,
    endFreq: Double,
    decay: Double,
    peak: Double,
  ): ByteArray {
    val numSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ByteArray(numSamples * 2)
    for (i in 0 until numSamples) {
      val t = i.toDouble() / SAMPLE_RATE
      val progress = i.toDouble() / numSamples.coerceAtLeast(1)
      val freq = startFreq + (endFreq - startFreq) * progress
      val attack = (i / 18.0).coerceAtMost(1.0)
      val envelope = attack * exp(-t * decay)
      val sample = (sin(2.0 * Math.PI * freq * t) * envelope * peak).toInt().coerceIn(-32768, 32767)
      buffer[2 * i] = (sample and 0xff).toByte()
      buffer[2 * i + 1] = ((sample ushr 8) and 0xff).toByte()
    }
    return buffer
  }

  private fun synthesizeEqualsChime(): ByteArray {
    val durationMs = 24
    val numSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ByteArray(numSamples * 2)
    for (i in 0 until numSamples) {
      val t = i.toDouble() / SAMPLE_RATE
      val attack = (i / 24.0).coerceAtMost(1.0)
      val envelope = attack * exp(-t * 165.0)
      val fundamental = sin(2.0 * Math.PI * 1046.5 * t)
      val harmonic = 0.45 * sin(2.0 * Math.PI * 1567.98 * t)
      val sample = ((fundamental + harmonic) * envelope * 6400.0).toInt().coerceIn(-32768, 32767)
      buffer[2 * i] = (sample and 0xff).toByte()
      buffer[2 * i + 1] = ((sample ushr 8) and 0xff).toByte()
    }
    return buffer
  }

  fun playClick(enabled: Boolean) {
    if (!enabled) return
    executor.execute { playBuffer(keyBuffer, ::keyTrack) { keyTrack = it } }
  }

  fun playOperator(enabled: Boolean) {
    if (!enabled) return
    executor.execute { playBuffer(operatorBuffer, ::operatorTrack) { operatorTrack = it } }
  }

  fun playEquals(enabled: Boolean) {
    if (!enabled) return
    executor.execute { playBuffer(equalsBuffer, ::equalsTrack) { equalsTrack = it } }
  }

  fun playBackspace(enabled: Boolean) {
    if (!enabled) return
    executor.execute { playBuffer(backspaceBuffer, ::backspaceTrack) { backspaceTrack = it } }
  }

  @Synchronized
  private fun playBuffer(
    pcmBytes: ByteArray,
    getter: () -> AudioTrack?,
    setter: (AudioTrack) -> Unit,
  ) {
    try {
      val track =
        getter()
          ?: AudioTrack.Builder()
            .setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            )
            .setAudioFormat(
              AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcmBytes.size)
            .build()
            .also { created ->
              if (created.state == AudioTrack.STATE_INITIALIZED) {
                created.write(pcmBytes, 0, pcmBytes.size)
                created.setVolume(0.45f)
              }
              setter(created)
            }

      if (track.state == AudioTrack.STATE_INITIALIZED) {
        if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
          track.pause()
          track.flush()
        } else {
          track.stop()
        }
        track.reloadStaticData()
        track.setPlaybackHeadPosition(0)
        track.play()
      }
    } catch (_: Exception) {
    }
  }
}
