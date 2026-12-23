package com.example.game.audio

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
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Lightweight synthesized PCM audio & haptic feedback manager.
 * Zero external sound assets needed; safe on headless/test devices.
 */
class SoundAndHaptics(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    // Pentatonic frequencies (Hz) for rising crystal-lit chimes
    private val crystalScale = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0, 1046.5)

    fun playTap(enabled: Boolean) {
        if (!enabled) return
        playNotesAsync(listOf(Note(420.0, 0.045, 0.22, decay = 28.0)))
    }

    fun playCrystalLit(litCount: Int, enabled: Boolean) {
        if (!enabled) return
        val freq = crystalScale[(litCount - 1).coerceIn(0, crystalScale.lastIndex)]
        playNotesAsync(
            listOf(
                Note(freq, 0.16, 0.28, decay = 10.0),
                Note(freq * 1.5, 0.12, 0.12, decay = 14.0),
            )
        )
    }

    fun playHint(enabled: Boolean) {
        if (!enabled) return
        playNotesAsync(
            listOf(
                Note(659.25, 0.09, 0.20, offsetSec = 0.0, decay = 12.0),
                Note(880.0, 0.16, 0.22, offsetSec = 0.06, decay = 10.0),
            )
        )
    }

    fun playWin(enabled: Boolean) {
        if (!enabled) return
        playNotesAsync(
            listOf(
                Note(523.25, 0.18, 0.25, offsetSec = 0.00, decay = 7.0),
                Note(659.25, 0.18, 0.25, offsetSec = 0.08, decay = 7.0),
                Note(783.99, 0.22, 0.25, offsetSec = 0.16, decay = 6.5),
                Note(1046.50, 0.36, 0.28, offsetSec = 0.24, decay = 5.0),
            )
        )
    }

    fun vibrateTap(enabled: Boolean) {
        if (!enabled) return
        vibrate(durationMs = 14L, amplitude = 70)
    }

    fun vibrateCrystal(enabled: Boolean) {
        if (!enabled) return
        vibrate(durationMs = 24L, amplitude = 120)
    }

    fun vibrateWin(enabled: Boolean) {
        if (!enabled) return
        try {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 30, 50, 45, 50, 80)
                val amplitudes = intArrayOf(0, 110, 0, 150, 0, 210)
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(90L)
            }
        } catch (_: Throwable) {
            // Safe fallback if vibrator unavailable
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        try {
            val vibrator = getVibrator() ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Throwable) {
            // Safe fallback
        }
    }

    private fun getVibrator(): Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(VibratorManager::class.java)
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    private data class Note(
        val freqHz: Double,
        val durationSec: Double,
        val volume: Double,
        val offsetSec: Double = 0.0,
        val decay: Double = 10.0,
    )

    private fun playNotesAsync(notes: List<Note>) {
        scope.launch {
            var track: AudioTrack? = null
            try {
                val totalSec = notes.maxOf { it.offsetSec + it.durationSec } + 0.02
                val totalSamples = (totalSec * sampleRate).toInt().coerceAtLeast(128)
                val pcm = ShortArray(totalSamples)

                for (n in notes) {
                    val startSample = (n.offsetSec * sampleRate).toInt()
                    val lenSamples = (n.durationSec * sampleRate).toInt()
                    for (i in 0 until lenSamples) {
                        val idx = startSample + i
                        if (idx >= totalSamples) break
                        val t = i.toDouble() / sampleRate
                        val attack = if (t < 0.004) t / 0.004 else 1.0
                        val env = attack * exp(-n.decay * t)
                        val wave = sin(2.0 * PI * n.freqHz * t) + 0.2 * sin(4.0 * PI * n.freqHz * t)
                        val sample = (wave * env * n.volume * 28000.0).toInt()
                        val mixed = (pcm[idx] + sample).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        pcm[idx] = mixed.toShort()
                    }
                }

                val bufferBytes = pcm.size * 2
                track = AudioTrack.Builder()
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
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(bufferBytes)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = (totalSec * 1000).toLong() + 40L
                Thread.sleep(sleepMs)
            } catch (_: Throwable) {
                // Gracefully ignore audio failures on restricted devices/emulators
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }
}
