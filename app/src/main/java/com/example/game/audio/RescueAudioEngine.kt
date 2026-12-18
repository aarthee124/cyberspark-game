package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Procedural PCM audio synthesizer for WINGDING:
 * - Ambient: birds chirping, wind blowing, rainfall, and hospital ambulance siren
 * - SFX: eagle wing flaps, thunder, footsteps, first-aid, energy pickup, obstacle impact, fanfare
 */
class RescueAudioEngine {
  companion object {
    private const val SAMPLE_RATE = 22050
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  @Volatile var isMuted: Boolean = false
  @Volatile private var birdVolume: Float = 0f
  @Volatile private var windVolume: Float = 0f
  @Volatile private var rainVolume: Float = 0f
  @Volatile private var sirenVolume: Float = 0f
  @Volatile private var ambientActive: Boolean = false
  private var ambientJob: Job? = null

  fun startAmbientLoop() {
    if (ambientJob != null) return
    ambientActive = true
    ambientJob =
      scope.launch {
        val frameSamples = SAMPLE_RATE / 10
        val buf = ShortArray(frameSamples)
        val track = createStreamTrack(frameSamples * 2) ?: return@launch
        var sirenPhase = 0.0
        var modTime = 0.0
        var lpRain = 0.0
        var lpWind = 0.0
        val rng = Random(42)
        try {
          track.play()
          while (isActive && ambientActive) {
            val bVol = if (isMuted) 0f else birdVolume.coerceIn(0f, 0.28f)
            val wVol = if (isMuted) 0f else windVolume.coerceIn(0f, 0.34f)
            val rVol = if (isMuted) 0f else rainVolume.coerceIn(0f, 0.28f)
            val sVol = if (isMuted) 0f else sirenVolume.coerceIn(0f, 0.36f)
            if (bVol <= 0.005f && wVol <= 0.005f && rVol <= 0.005f && sVol <= 0.005f) {
              delay(80)
              continue
            }
            for (i in 0 until frameSamples) {
              modTime += 1.0 / SAMPLE_RATE
              var mix = 0.0

              if (bVol > 0.005f) {
                // Periodic cheerful bird chirps every ~1.6s
                val chirpSlot = modTime % 1.65
                if (chirpSlot < 0.26) {
                  val u = chirpSlot / 0.26
                  val chirpFreq = 2150.0 + sin(u * PI * 3.0) * 520.0
                  val env = sin(u * PI) * 0.45
                  mix += sin(2.0 * PI * chirpFreq * modTime) * env * bVol
                }
              }

              if (wVol > 0.005f) {
                // Sweeping low-pass filtered wind howl
                val white = rng.nextDouble() * 2.0 - 1.0
                lpWind = lpWind * 0.94 + white * 0.06
                val gustMod = 0.55 + 0.45 * sin(modTime * 1.4)
                mix += lpWind * wVol * gustMod * 1.25
              }

              if (rVol > 0.005f) {
                val white = rng.nextDouble() * 2.0 - 1.0
                lpRain = lpRain * 0.76 + white * 0.24
                mix += lpRain * rVol * 0.58
              }

              if (sVol > 0.005f) {
                val cycle = modTime % 0.86
                val freq = if (cycle < 0.43) 660.0 else 880.0
                sirenPhase += 2.0 * PI * freq / SAMPLE_RATE
                mix += sin(sirenPhase) * sVol * 0.58
              }

              buf[i] = (mix * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
            }
            track.write(buf, 0, frameSamples)
          }
        } catch (_: Throwable) {
          // Safe fallback in headless Robolectric tests
        } finally {
          runCatching {
            track.stop()
            track.release()
          }
        }
      }
  }

  fun setAmbientLevels(birds: Float, wind: Float, rain: Float, siren: Float) {
    birdVolume = birds.coerceIn(0f, 1f)
    windVolume = wind.coerceIn(0f, 1f)
    rainVolume = rain.coerceIn(0f, 1f)
    sirenVolume = siren.coerceIn(0f, 1f)
  }

  fun stopAmbientLoop() {
    ambientActive = false
    birdVolume = 0f
    windVolume = 0f
    rainVolume = 0f
    sirenVolume = 0f
    ambientJob?.cancel()
    ambientJob = null
  }

  fun playWingFlap() = playAsync(durationMs = 150) { t, dur ->
    val u = t / dur
    val env = sin(PI * u) * 0.16
    val freq = 145.0 - u * 55.0
    sin(2.0 * PI * freq * t) * env
  }

  fun playThunder() = playAsync(durationMs = 520) { t, dur ->
    val u = t / dur
    val env = exp(-t * 4.5) * 0.38
    val rumble = sin(2.0 * PI * (58.0 - u * 22.0) * t) + 0.55 * sin(2.0 * PI * 92.0 * t)
    rumble * env
  }

  fun playFootstep() = playAsync(durationMs = 55) { t, _ ->
    val env = exp(-t * 58.0)
    sin(2.0 * PI * 120.0 * t) * env * 0.18
  }

  fun playEnergyPickup() = playAsync(durationMs = 170) { t, _ ->
    val freq = if (t < 0.075) 880.0 else 1174.66
    val env = exp(-t * 14.0) * 0.25
    sin(2.0 * PI * freq * t) * env
  }

  fun playFirstAid() = playAsync(durationMs = 260) { t, _ ->
    val freq =
      when {
        t < 0.085 -> 523.25
        t < 0.170 -> 659.25
        else -> 783.99
      }
    val env = exp(-t * 8.0) * 0.30
    (sin(2.0 * PI * freq * t) + 0.3 * sin(2.0 * PI * freq * 2.0 * t)) * env
  }

  fun playImpact() = playAsync(durationMs = 210) { t, _ ->
    val freq = 138.0 * exp(-t * 8.0) + 52.0
    val env = exp(-t * 13.0) * 0.40
    sin(2.0 * PI * freq * t) * env
  }

  fun playMissionComplete() = playAsync(durationMs = 720) { t, _ ->
    val freq =
      when {
        t < 0.16 -> 523.25
        t < 0.32 -> 659.25
        t < 0.48 -> 783.99
        else -> 1046.50
      }
    val env = exp(-(t % 0.18) * 4.5) * 0.30
    (sin(2.0 * PI * freq * t) + 0.35 * sin(2.0 * PI * freq * 1.5 * t)) * env
  }

  fun release() {
    stopAmbientLoop()
    scope.cancel()
  }

  private inline fun playAsync(
    durationMs: Int,
    crossinline synth: (tSec: Double, durSec: Double) -> Double,
  ) {
    if (isMuted) return
    scope.launch {
      val numSamples = (SAMPLE_RATE * durationMs) / 1000
      val buf = ShortArray(numSamples)
      val durSec = durationMs / 1000.0
      for (i in 0 until numSamples) {
        val t = i.toDouble() / SAMPLE_RATE
        val s = synth(t, durSec)
        buf[i] = (s * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
      }
      val track = createStaticTrack(numSamples * 2) ?: return@launch
      try {
        track.write(buf, 0, numSamples)
        track.play()
        delay(durationMs.toLong() + 30L)
      } catch (_: Throwable) {
      } finally {
        runCatching {
          track.stop()
          track.release()
        }
      }
    }
  }

  private fun createStaticTrack(bufferBytes: Int): AudioTrack? =
    runCatching {
      AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioContentTypeCompat)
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
        .setBufferSizeInBytes(bufferBytes.coerceAtLeast(1024))
        .build()
    }.getOrNull()

  private fun createStreamTrack(bufferBytes: Int): AudioTrack? =
    runCatching {
      AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioContentTypeCompat)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(SAMPLE_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        )
        .setTransferMode(AudioTrack.MODE_STREAM)
        .setBufferSizeInBytes(bufferBytes.coerceAtLeast(2048))
        .build()
    }.getOrNull()

  private val AudioContentTypeCompat: Int
    get() = AudioAttributes.CONTENT_TYPE_SONIFICATION
}
