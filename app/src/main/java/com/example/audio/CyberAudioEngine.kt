package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Offline procedural cyberpunk SFX & haptic feedback synthesizer.
 * Zero bundled audio files required.
 */
class CyberAudioEngine(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sampleRate = 22050

    private val vibrator: Vibrator? = run {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    @Volatile
    var audioEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    fun playMorphWhoosh() {
        pulseHaptic(durationMs = 24L, amplitude = 110)
        if (!audioEnabled) return
        scope.launch {
            playBuffer(durationSec = 0.28f) { t, dur ->
                val p = t / dur
                val freq = 180f + 560f * p * p
                val env = sin(p * PI).toFloat() * 0.22f
                val tone = sin(2.0 * PI * freq * t).toFloat()
                val shimmer = (Random.nextFloat() * 2f - 1f) * 0.14f * (1f - p)
                (tone + shimmer) * env
            }
        }
    }

    fun playGunFire() {
        pulseHaptic(durationMs = 18L, amplitude = 180)
        if (!audioEnabled) return
        scope.launch {
            playBuffer(durationSec = 0.16f) { t, dur ->
                val p = t / dur
                val freq = 1240f * exp(-p * 5.2f) + 110f
                val env = exp(-p * 6.5f) * 0.30f
                val laser = sin(2.0 * PI * freq * t).toFloat()
                val snap = (Random.nextFloat() * 2f - 1f) * exp(-p * 18f) * 0.4f
                (laser + snap) * env
            }
        }
    }

    fun playAttackStrike(heavy: Boolean = false) {
        pulseHaptic(durationMs = if (heavy) 65L else 38L, amplitude = if (heavy) 255 else 190)
        if (!audioEnabled) return
        scope.launch {
            val dur = if (heavy) 0.55f else 0.36f
            playBuffer(durationSec = dur) { t, total ->
                val p = t / total
                val startFreq = if (heavy) 160f else 320f
                val freq = startFreq * exp(-p * 3.8f) + 38f
                val env = exp(-p * (if (heavy) 3.4f else 4.8f)) * (if (heavy) 0.38f else 0.28f)
                val sub = sin(2.0 * PI * freq * t).toFloat()
                val metallic = sin(2.0 * PI * (680f + 220f * (1f - p)) * t).toFloat() * exp(-p * 8f) * 0.28f
                val slashNoise = (Random.nextFloat() * 2f - 1f) * exp(-p * 7f) * 0.32f
                (sub + metallic + slashNoise) * env
            }
        }
    }

    private fun pulseHaptic(durationMs: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        runCatching {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(durationMs)
            }
        }
    }

    private fun playBuffer(durationSec: Float, generator: (t: Float, total: Float) -> Float) {
        runCatching {
            val samples = (sampleRate * durationSec).toInt().coerceAtLeast(128)
            val pcm = ShortArray(samples)
            for (i in 0 until samples) {
                val t = i.toFloat() / sampleRate
                val s = generator(t, durationSec).coerceIn(-1f, 1f)
                pcm[i] = (s * Short.MAX_VALUE).toInt().toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((durationSec * 1000f).toLong() + 40L)
            track.stop()
            track.release()
        }
    }

    fun release() {
        scope.cancel()
    }
}
