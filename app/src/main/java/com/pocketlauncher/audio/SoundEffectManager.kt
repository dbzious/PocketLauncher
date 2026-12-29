package com.pocketlauncher.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import com.pocketlauncher.data.LauncherSettings
import com.pocketlauncher.data.UiSoundPack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundEffectManager {
    private const val SAMPLE_RATE = 44100
    private const val CACHE_DIR_NAME = "pocket_sfx_v2"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private enum class SfxCue { NAV_TICK, CONFIRM, BACK, MENU_OPEN }

    @Volatile
    private var appContextRef: Context? = null
    @Volatile
    private var soundPool: SoundPool? = null
    private val initialized = AtomicBoolean(false)
    private val loadedPacks = ConcurrentHashMap<UiSoundPack, Map<SfxCue, Int>>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()

    fun init(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        if (initialized.compareAndSet(false, true)) {
            val pool = SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .build()
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) loadedSoundIds += sampleId
            }
            soundPool = pool
            preloadPackAsync(appCtx, LauncherSettings.prefs.value.uiSoundPack)
        }
    }

    fun preloadPack(context: Context, pack: UiSoundPack) {
        init(context)
        preloadPackAsync(context.applicationContext, pack)
    }

    fun playNavTick() = playCue(SfxCue.NAV_TICK)
    fun playConfirm() = playCue(SfxCue.CONFIRM)
    fun playBack() = playCue(SfxCue.BACK)
    fun playMenuOpen() = playCue(SfxCue.MENU_OPEN)

    fun playPreview(context: Context, pack: UiSoundPack) {
        init(context)
        preloadPackAsync(context.applicationContext, pack)
        val vol = LauncherSettings.prefs.value.uiSoundVolume.coerceIn(0.1f, 1.0f)
        val id = loadedPacks[pack]?.get(SfxCue.CONFIRM)
        val pool = soundPool
        if (pool != null && id != null && id in loadedSoundIds) {
            pool.play(id, vol, vol, 1, 0, 1.0f)
        } else {
            playPcmFallback(synthesizeCue(pack, SfxCue.CONFIRM), vol)
        }
    }

    private fun playCue(cue: SfxCue) {
        val prefs = LauncherSettings.prefs.value
        if (!prefs.uiSoundsEnabled) return
        val pack = prefs.uiSoundPack
        val vol = prefs.uiSoundVolume.coerceIn(0.1f, 1.0f)
        val pool = soundPool
        val soundId = loadedPacks[pack]?.get(cue)
        if (pool != null && soundId != null && soundId in loadedSoundIds) {
            pool.play(soundId, vol, vol, 1, 0, 1.0f)
            return
        }
        appContextRef?.let { preloadPackAsync(it, pack) }
        playPcmFallback(synthesizeCue(pack, cue), vol)
    }

    private fun preloadPackAsync(appContext: Context, pack: UiSoundPack) {
        if (loadedPacks.containsKey(pack)) return
        scope.launch {
            if (loadedPacks.containsKey(pack)) return@launch
            val pool = soundPool ?: return@launch
            val dir = File(appContext.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
            val map = mutableMapOf<SfxCue, Int>()
            SfxCue.entries.forEach { cue ->
                val wavFile = File(dir, "${pack.name.lowercase()}_${cue.name.lowercase()}.wav")
                if (!wavFile.isFile || wavFile.length() < 64L) {
                    val pcm = synthesizeCue(pack, cue)
                    runCatching { wavFile.writeBytes(encodeWav16BitMono(pcm, SAMPLE_RATE)) }
                }
                if (wavFile.isFile) {
                    runCatching {
                        val id = pool.load(wavFile.absolutePath, 1)
                        if (id != 0) map[cue] = id
                    }
                }
            }
            if (map.isNotEmpty()) {
                loadedPacks[pack] = map
            }
        }
    }

    private fun playPcmFallback(pcm: ShortArray, volume: Float) {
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
                track.setVolume(volume)
                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / SAMPLE_RATE + 30L
                kotlinx.coroutines.delay(durationMs)
                track.stop()
                track.release()
            }
        }
    }

    internal fun encodeWav16BitMono(pcm: ShortArray, sampleRate: Int): ByteArray {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Channels = Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        val out = ByteArrayOutputStream(44 + dataSize)
        out.write(header.array())
        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in pcm) pcmBytes.putShort(sample)
        out.write(pcmBytes.array())
        return out.toByteArray()
    }

    private fun synthesizeCue(pack: UiSoundPack, cue: SfxCue): ShortArray = when (pack) {
        UiSoundPack.MODERN -> when (cue) {
            SfxCue.NAV_TICK -> synthesizeTone(760.0, 520.0, 22, 0.30f)
            SfxCue.CONFIRM -> synthesizeTwoTone(587.33, 880.0, 75, 0.32f)
            SfxCue.BACK -> synthesizeTone(520.0, 330.0, 45, 0.28f)
            SfxCue.MENU_OPEN -> synthesizeTone(440.0, 660.0, 42, 0.28f)
        }
        UiSoundPack.RETRO -> when (cue) {
            SfxCue.NAV_TICK -> synthesizeSquareTone(980.0, 720.0, 18, 0.20f)
            SfxCue.CONFIRM -> synthesizeSquareTwoTone(523.25, 1046.5, 85, 0.22f)
            SfxCue.BACK -> synthesizeSquareTone(440.0, 220.0, 52, 0.20f)
            SfxCue.MENU_OPEN -> synthesizeSquareTwoTone(392.0, 784.0, 58, 0.20f)
        }
        UiSoundPack.SOFT -> when (cue) {
            SfxCue.NAV_TICK -> synthesizeTone(420.0, 340.0, 26, 0.24f, decay = 7.0)
            SfxCue.CONFIRM -> synthesizeTwoTone(440.0, 659.25, 84, 0.26f)
            SfxCue.BACK -> synthesizeTone(360.0, 260.0, 50, 0.22f, decay = 6.5)
            SfxCue.MENU_OPEN -> synthesizeTone(330.0, 493.88, 52, 0.24f, decay = 6.0)
        }
        UiSoundPack.CRISP -> when (cue) {
            SfxCue.NAV_TICK -> synthesizeTone(1240.0, 820.0, 14, 0.28f, decay = 10.0)
            SfxCue.CONFIRM -> synthesizeTwoTone(783.99, 1174.66, 62, 0.30f)
            SfxCue.BACK -> synthesizeTone(680.0, 420.0, 34, 0.26f, decay = 8.0)
            SfxCue.MENU_OPEN -> synthesizeTone(587.33, 987.77, 36, 0.26f, decay = 7.5)
        }
    }

    private fun synthesizeTone(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        gain: Float,
        decay: Double = 5.5
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = exp(-decay * t) * (1.0 - exp(-45.0 * t))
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

    private fun synthesizeSquareTone(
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
            val wave = if (sin(phase) >= 0.0) 1.0 else -1.0
            val env = exp(-6.0 * t) * (1.0 - exp(-60.0 * t))
            val sample = (wave * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun synthesizeSquareTwoTone(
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
            val wave = if (sin(phase) >= 0.0) 1.0 else -1.0
            val env = exp(-4.5 * localT) * (1.0 - exp(-60.0 * localT))
            val sample = (wave * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }
}
