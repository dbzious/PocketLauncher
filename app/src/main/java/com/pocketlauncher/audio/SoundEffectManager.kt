package com.pocketlauncher.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.pocketlauncher.data.LauncherSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundEffectManager {
    private const val SAMPLE_RATE = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val navTickPcm by lazy { synthesizeTone(freqStart = 760.0, freqEnd = 520.0, durationMs = 22, gain = 0.22f) }
    private val confirmPcm by lazy { synthesizeTwoTone(f1 = 587.33, f2 = 880.0, totalMs = 75, gain = 0.24f) }
    private val backPcm by lazy { synthesizeTone(freqStart = 520.0, freqEnd = 330.0, durationMs = 45, gain = 0.20f) }
    private val menuOpenPcm by lazy { synthesizeTone(freqStart = 440.0, freqEnd = 660.0, durationMs = 42, gain = 0.20f) }

    fun playNavTick() {
        if (!LauncherSettings.prefs.value.uiSoundsEnabled) return
        playPcm(navTickPcm)
    }

    fun playConfirm() {
        if (!LauncherSettings.prefs.value.uiSoundsEnabled) return
        playPcm(confirmPcm)
    }

    fun playBack() {
        if (!LauncherSettings.prefs.value.uiSoundsEnabled) return
        playPcm(backPcm)
    }

    fun playMenuOpen() {
        if (!LauncherSettings.prefs.value.uiSoundsEnabled) return
        playPcm(menuOpenPcm)
    }

    private fun playPcm(pcm: ShortArray) {
        scope.launch {
            runCatching {
                val track = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / SAMPLE_RATE + 30L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    private fun synthesizeTone(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        gain: Float
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-5.5 * t) * (1.0 - exp(-45.0 * t))
            val sample = (sin(phase) * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun synthesizeTwoTone(
        f1: Double,
        f2: Double,
        totalMs: Int,
        gain: Float
    ): ShortArray {
        val count = (SAMPLE_RATE * totalMs) / 1000
        val out = ShortArray(count)
        val split = count / 2
        var phase = 0.0
        for (i in 0 until count) {
            val freq = if (i < split) f1 else f2
            val localT = if (i < split) i.toDouble() / split else (i - split).toDouble() / (count - split)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-4.0 * localT) * (1.0 - exp(-45.0 * localT))
            val sample = (sin(phase) * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }
}
