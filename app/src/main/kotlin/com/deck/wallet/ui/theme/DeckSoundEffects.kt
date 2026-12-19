package com.deck.wallet.ui.theme

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Subtle procedural UI sonification (zero external audio asset bloat):
 * - Soft damped mechanical scroll tick & settle thud for card stack swipes.
 * - Organic fire roar + ember crackles synchronized with card burn disintegration.
 * Automatically stays silent when the device is in Silent or Vibrate mode.
 */
object DeckSoundEffects {
  @Volatile var enabled: Boolean = false

  private const val SAMPLE_RATE = 44_100
  private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  private val sonificationAttrs: AudioAttributes by lazy {
    AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()
  }

  // Subtle 14ms damped wood/mechanical escapement tick (low gain, non-fatiguing)
  private val scrollTickPcm: ShortArray by lazy {
    val count = (SAMPLE_RATE * 0.014f).toInt()
    val rng = Random(42)
    ShortArray(count) { i ->
      val t = i / SAMPLE_RATE.toFloat()
      val env = exp(-t * 420f)
      val body = sin(2.0 * PI * 1450.0 * t).toFloat() * 0.65f +
        sin(2.0 * PI * 2750.0 * t).toFloat() * 0.25f
      val air = (rng.nextFloat() * 2f - 1f) * 0.14f * exp(-t * 950f)
      ((body + air) * env * 0.16f * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
  }

  // Soft 28ms low-mid settle thud when card snaps into front slot
  private val snapThudPcm: ShortArray by lazy {
    val count = (SAMPLE_RATE * 0.028f).toInt()
    ShortArray(count) { i ->
      val t = i / SAMPLE_RATE.toFloat()
      val env = exp(-t * 145f)
      val freq = 185.0 - 90.0 * (i / count.toFloat())
      val thump = sin(2.0 * PI * freq * t).toFloat() * 0.85f
      val click = sin(2.0 * PI * 980.0 * t).toFloat() * 0.25f * exp(-t * 520f)
      ((thump + click) * env * 0.22f * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
  }

  private fun isAudioAllowed(context: Context): Boolean =
    enabled &&
      runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        am == null || am.ringerMode == AudioManager.RINGER_MODE_NORMAL
      }.getOrDefault(true)

  fun playScrollTick(context: Context) {
    if (!isAudioAllowed(context)) return
    audioScope.launch {
      playStaticPcm(scrollTickPcm)
    }
  }

  fun playSnapThud(context: Context) {
    if (!isAudioAllowed(context)) return
    audioScope.launch {
      playStaticPcm(snapThudPcm)
    }
  }

  private fun playStaticPcm(samples: ShortArray) {
    runCatching {
      val byteCount = samples.size * 2
      val track =
        AudioTrack.Builder()
          .setAudioAttributes(sonificationAttrs)
          .setAudioFormat(
            AudioFormat.Builder()
              .setSampleRate(SAMPLE_RATE)
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setTransferMode(AudioTrack.MODE_STATIC)
          .setBufferSizeInBytes(byteCount)
          .build()
      track.write(samples, 0, samples.size)
      track.play()
      val durationMs = (samples.size * 1000L / SAMPLE_RATE) + 25L
      Thread.sleep(durationMs)
      track.stop()
      track.release()
    }
  }

  /**
   * Streams ~1.95s of subtle fire roar (low-passed warm noise) + irregular crisp ember crackles.
   * Returns a Job that cancels & releases the AudioTrack cleanly if the overlay exits early.
   */
  fun startBurnFireAudio(context: Context, durationMs: Long = 1950L, seed: Int = 7): Job? {
    if (!isAudioAllowed(context)) return null
    return audioScope.launch {
      var track: AudioTrack? = null
      try {
        val totalSamples = (SAMPLE_RATE * (durationMs / 1000f)).toInt().coerceAtLeast(SAMPLE_RATE / 2)
        val chunkSamples = 2048
        val minBuf =
          AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
          ).coerceAtLeast(chunkSamples * 4)

        track =
          AudioTrack.Builder()
            .setAudioAttributes(sonificationAttrs)
            .setAudioFormat(
              AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build(),
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(minBuf)
            .build()

        track.play()

        val rng = Random(seed)
        val buf = ShortArray(chunkSamples)
        var lp1 = 0f
        var lp2 = 0f
        var crackleTimer = (SAMPLE_RATE * 0.14f).toInt()
        var crackleEnv = 0f
        var crackleFreq = 2600f
        var cracklePhase = 0f
        var sampleIdx = 0

        while (isActive && sampleIdx < totalSamples) {
          val n = minOf(chunkSamples, totalSamples - sampleIdx)
          for (i in 0 until n) {
            val globalNorm = (sampleIdx + i) / totalSamples.toFloat()
            val fadeIn = (globalNorm / 0.14f).coerceIn(0f, 1f)
            val fadeOut = ((1f - globalNorm) / 0.24f).coerceIn(0f, 1f)
            val masterEnv = fadeIn * fadeOut

            // Warm low-passed noise bed (fire whoosh)
            val white = rng.nextFloat() * 2f - 1f
            lp1 += (white - lp1) * 0.045f
            lp2 += (lp1 - lp2) * 0.085f
            val roar = lp2 * 1.9f

            // Occasional crisp ember pop/crackle
            crackleTimer -= 1
            if (crackleTimer <= 0) {
              crackleTimer = (SAMPLE_RATE * (0.045f + rng.nextFloat() * 0.19f)).toInt()
              crackleEnv = 0.28f + rng.nextFloat() * 0.55f
              crackleFreq = 1800f + rng.nextFloat() * 2600f
            }
            var crackle = 0f
            if (crackleEnv > 0.004f) {
              cracklePhase += (2.0 * PI * crackleFreq / SAMPLE_RATE).toFloat()
              val snapNoise = (rng.nextFloat() * 2f - 1f) * 0.65f + sin(cracklePhase) * 0.35f
              crackle = snapNoise * crackleEnv
              crackleEnv *= 0.991f
            }

            val mixed = (roar * 0.55f + crackle * 0.45f) * masterEnv * 0.24f
            buf[i] =
              (mixed * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
          }
          track.write(buf, 0, n)
          sampleIdx += n
        }
        track.stop()
      } catch (_: Throwable) {
      } finally {
        runCatching { track?.release() }
      }
    }
  }
}
