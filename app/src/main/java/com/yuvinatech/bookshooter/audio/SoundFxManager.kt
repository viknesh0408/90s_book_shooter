package com.yuvinatech.bookshooter.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.yuvinatech.bookshooter.game.SoundTheme
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundFxManager(private val context: Context) {

    private val executor = Executors.newSingleThreadExecutor()
    private val sampleRate = 22050

    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true
    var soundTheme: SoundTheme = SoundTheme.CLASSIC_NOTEBOOK

    fun playPreview(theme: SoundTheme) {
        if (!soundEnabled) return
        executor.execute {
            when (theme) {
                SoundTheme.CLASSIC_NOTEBOOK -> {
                    playPcm(generateToneSweep(440.0, 720.0, 95, 0.25f))
                }
                SoundTheme.ARCADE_8BIT -> {
                    val a = generateSquareSweep(523.0, 784.0, 70, 0.16f)
                    val b = generateSquareSweep(784.0, 1046.0, 95, 0.18f)
                    playPcm(a + b)
                }
                SoundTheme.CHALKBOARD -> {
                    val scrape = generateNoiseBurst(90, 0.18f, 3.0)
                    val bell = generateToneSweep(1180.0, 1170.0, 180, 0.22f)
                    playPcm(scrape + bell)
                }
                SoundTheme.SILENT_LIBRARY -> {
                    playPcm(generateToneSweep(660.0, 540.0, 60, 0.08f))
                }
            }
        }
    }

    fun playPageFlip() {
        vibrate(if (soundTheme == SoundTheme.SILENT_LIBRARY) 8 else 14)
        if (!soundEnabled) return
        val theme = soundTheme
        executor.execute {
            val samples = when (theme) {
                SoundTheme.CLASSIC_NOTEBOOK -> generateNoiseBurst(85, 0.22f, 4.2)
                SoundTheme.ARCADE_8BIT -> generateSquareSweep(240.0, 480.0, 55, 0.14f)
                SoundTheme.CHALKBOARD -> generateNoiseBurst(120, 0.16f, 2.2)
                SoundTheme.SILENT_LIBRARY -> generateNoiseBurst(45, 0.07f, 6.0)
            }
            playPcm(samples)
        }
    }

    fun playPenDraw() {
        vibrate(if (soundTheme == SoundTheme.SILENT_LIBRARY) 10 else 20)
        if (!soundEnabled) return
        val theme = soundTheme
        executor.execute {
            val samples = when (theme) {
                SoundTheme.CLASSIC_NOTEBOOK -> generateToneSweep(420.0, 690.0, 110, 0.25f)
                SoundTheme.ARCADE_8BIT -> {
                    generateSquareSweep(440.0, 660.0, 55, 0.15f) +
                        generateSquareSweep(660.0, 880.0, 65, 0.15f)
                }
                SoundTheme.CHALKBOARD -> {
                    generateNoiseBurst(60, 0.18f, 3.8) +
                        generateToneSweep(350.0, 520.0, 75, 0.16f)
                }
                SoundTheme.SILENT_LIBRARY -> generateToneSweep(520.0, 640.0, 65, 0.08f)
            }
            playPcm(samples)
        }
    }

    fun playNoGame() {
        vibrate(if (soundTheme == SoundTheme.SILENT_LIBRARY) 10 else 25)
        if (!soundEnabled) return
        val theme = soundTheme
        executor.execute {
            val samples = when (theme) {
                SoundTheme.CLASSIC_NOTEBOOK -> generateToneSweep(280.0, 165.0, 150, 0.22f)
                SoundTheme.ARCADE_8BIT -> generateSquareSweep(260.0, 110.0, 165, 0.16f)
                SoundTheme.CHALKBOARD -> generateToneSweep(190.0, 130.0, 140, 0.20f)
                SoundTheme.SILENT_LIBRARY -> generateToneSweep(240.0, 180.0, 85, 0.07f)
            }
            playPcm(samples)
        }
    }

    fun playGunLoaded() {
        vibrate(if (soundTheme == SoundTheme.SILENT_LIBRARY) 25 else 55)
        if (!soundEnabled) return
        val theme = soundTheme
        executor.execute {
            val gap = ShortArray((sampleRate * 0.045).toInt())
            val samples = when (theme) {
                SoundTheme.CLASSIC_NOTEBOOK -> {
                    generateToneSweep(560.0, 760.0, 70, 0.28f) +
                        gap +
                        generateToneSweep(780.0, 1040.0, 110, 0.30f)
                }
                SoundTheme.ARCADE_8BIT -> {
                    generateSquareSweep(587.0, 880.0, 70, 0.18f) +
                        generateSquareSweep(880.0, 1174.0, 105, 0.20f)
                }
                SoundTheme.CHALKBOARD -> {
                    generateToneSweep(700.0, 920.0, 60, 0.22f) +
                        gap +
                        generateToneSweep(980.0, 1240.0, 95, 0.24f)
                }
                SoundTheme.SILENT_LIBRARY -> {
                    generateToneSweep(500.0, 700.0, 60, 0.09f) +
                        gap +
                        generateToneSweep(700.0, 880.0, 65, 0.09f)
                }
            }
            playPcm(samples)
        }
    }

    fun playGunshot() {
        vibrate(if (soundTheme == SoundTheme.SILENT_LIBRARY) 35 else 95)
        if (!soundEnabled) return
        val theme = soundTheme
        executor.execute {
            val samples = when (theme) {
                SoundTheme.CLASSIC_NOTEBOOK -> generateBlast(durationSec = 0.26, startFreq = 180.0, noiseWeight = 0.75, gain = 0.55)
                SoundTheme.ARCADE_8BIT -> {
                    generateSquareSweep(960.0, 120.0, 180, 0.22f) +
                        generateBlast(durationSec = 0.14, startFreq = 140.0, noiseWeight = 0.8, gain = 0.38)
                }
                SoundTheme.CHALKBOARD -> generateBlast(durationSec = 0.16, startFreq = 260.0, noiseWeight = 0.9, gain = 0.45)
                SoundTheme.SILENT_LIBRARY -> generateBlast(durationSec = 0.11, startFreq = 150.0, noiseWeight = 0.4, gain = 0.16)
            }
            playPcm(samples)
        }
    }

    fun playVictory() {
        vibrate(if (soundTheme == SoundTheme.SILENT_LIBRARY) 50 else 140)
        if (!soundEnabled) return
        val theme = soundTheme
        executor.execute {
            val notes = when (theme) {
                SoundTheme.CLASSIC_NOTEBOOK -> listOf(523.25 to 120, 659.25 to 120, 783.99 to 120, 1046.50 to 280)
                SoundTheme.ARCADE_8BIT -> listOf(523.25 to 80, 659.25 to 80, 783.99 to 80, 1046.50 to 120, 1318.51 to 260)
                SoundTheme.CHALKBOARD -> listOf(1046.50 to 150, 987.77 to 150, 1046.50 to 300) // School bell!
                SoundTheme.SILENT_LIBRARY -> listOf(523.25 to 90, 659.25 to 140)
            }
            val chunks = notes.map { (freq, ms) ->
                when (theme) {
                    SoundTheme.ARCADE_8BIT -> generateSquareSweep(freq, freq, ms, 0.16f)
                    SoundTheme.SILENT_LIBRARY -> generateToneSweep(freq, freq, ms, 0.09f)
                    else -> generateToneSweep(freq, freq, ms, 0.25f)
                }
            }
            val total = chunks.sumOf { it.size }
            val combined = ShortArray(total)
            var pos = 0
            for (chunk in chunks) {
                chunk.copyInto(combined, pos)
                pos += chunk.size
            }
            playPcm(combined)
        }
    }

    fun release() {
        executor.shutdownNow()
    }

    private fun vibrate(ms: Long) {
        if (!hapticsEnabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.let {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    it.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    it.vibrate(ms)
                }
            }
        } catch (_: Throwable) {
            // Safe fallback
        }
    }

    private fun generateBlast(
        durationSec: Double,
        startFreq: Double,
        noiseWeight: Double,
        gain: Double
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 16.0)
            val punch = sin(2.0 * PI * (startFreq * exp(-t * 14.0) + 45.0) * t) * 0.65
            val crack = (Random.nextDouble() * 2.0 - 1.0) * noiseWeight * exp(-t * 24.0)
            val v = ((punch + crack) * env * gain).coerceIn(-1.0, 1.0)
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateNoiseBurst(durationMs: Int, gain: Float, decayRate: Double): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val p = i.toDouble() / count
            val env = sin(p * PI) * exp(-p * decayRate)
            val noise = Random.nextDouble() * 2.0 - 1.0
            out[i] = (noise * env * gain * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    private fun generateToneSweep(startHz: Double, endHz: Double, durationMs: Int, gain: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * p
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(p * PI)
            val v = sin(phase) * env * gain
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun generateSquareSweep(startHz: Double, endHz: Double, durationMs: Int, gain: Float): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val p = i.toDouble() / count
            val freq = startHz + (endHz - startHz) * p
            phase += 2.0 * PI * freq / sampleRate
            val wave = if (sin(phase) >= 0.0) 1.0 else -1.0
            val env = sin(p * PI)
            val v = wave * env * gain
            out[i] = (v * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun playPcm(samples: ShortArray) {
        if (samples.isEmpty()) return
        val byteSize = samples.size * 2
        try {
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
                .setBufferSizeInBytes(byteSize.coerceAtLeast(2048))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L) / sampleRate + 40L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Ignored when released during lifecycle stop
        }
    }
}
