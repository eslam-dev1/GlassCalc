package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.exp
import kotlin.math.sin

object CalculatorSoundManager {

  private var audioTrack: AudioTrack? = null
  private const val SAMPLE_RATE = 22050

  private val clickBuffer: ByteArray by lazy {
    val durationMs = 14
    val numSamples = (SAMPLE_RATE * durationMs) / 1000
    val buffer = ByteArray(numSamples * 2)
    for (i in 0 until numSamples) {
      val t = i.toDouble() / SAMPLE_RATE
      val freq = 1200.0 - (i * 35.0)
      val envelope = exp(-t * 220.0)
      val sample = (sin(2.0 * Math.PI * freq * t) * envelope * 15000.0).toInt().coerceIn(-32768, 32767)
      buffer[2 * i] = (sample and 0xff).toByte()
      buffer[2 * i + 1] = ((sample ushr 8) and 0xff).toByte()
    }
    buffer
  }

  @Synchronized
  fun playClick(enabled: Boolean) {
    if (!enabled) return
    try {
      val track =
        audioTrack
          ?: run {
            val created =
              AudioTrack.Builder()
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
                .setBufferSizeInBytes(clickBuffer.size)
                .build()

            if (created.state == AudioTrack.STATE_INITIALIZED) {
              created.write(clickBuffer, 0, clickBuffer.size)
            }
            audioTrack = created
            created
          }

      if (track.state == AudioTrack.STATE_INITIALIZED) {
        track.stop()
        track.setPlaybackHeadPosition(0)
        track.play()
      }
    } catch (_: Exception) {
    }
  }
}
