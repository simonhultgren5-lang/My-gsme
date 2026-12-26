package com.example.core

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.models.RarityTier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class CombatSfx {
    CLEAVE, CRIT, BOLT, FLAME_WAVE, DASH, BOSS_SLAM, BOSS_ENRAGE, FROST_NOVA, VOID_RIFT, BLADESTORM, LEVEL_UP, VICTORY
}

object ForgeSoundSynth {

    private const val SAMPLE_RATE = 22_050
    private const val MAX_CONCURRENT_TRACKS = 3
    private val activeTracks = AtomicInteger(0)

    suspend fun playLootCue(rarity: RarityTier) {
        if (activeTracks.get() >= MAX_CONCURRENT_TRACKS) return
        withContext(Dispatchers.Default) {
            try {
                val samples = when (rarity) {
                    RarityTier.COMMON -> synthesizeCommonClink()
                    RarityTier.MAGIC -> synthesizeMagicChime()
                    RarityTier.RARE -> synthesizeRareChord()
                    RarityTier.UNIQUE -> synthesizeAnvilStrike()
                    RarityTier.MYTHIC -> synthesizeMythicFlare()
                }
                playPcm(samples)
            } catch (_: Throwable) {
                // Gracefully ignore audio errors on headless/muted emulators
            }
        }
    }

    suspend fun playCombatSfx(sfx: CombatSfx) {
        if (activeTracks.get() >= MAX_CONCURRENT_TRACKS) return
        withContext(Dispatchers.Default) {
            try {
                val samples = synthesizeCombat(sfx)
                playPcm(samples)
            } catch (_: Throwable) {
                // Gracefully ignore audio errors on headless/muted emulators
            }
        }
    }

    private fun synthesizeCombat(sfx: CombatSfx): ShortArray {
        val (dur, f0, f1, decay, amp) = when (sfx) {
            CombatSfx.CLEAVE -> CombatTone(0.11, 240.0, 95.0, 22.0, 0.34)
            CombatSfx.CRIT -> CombatTone(0.16, 420.0, 140.0, 16.0, 0.48)
            CombatSfx.BOLT -> CombatTone(0.14, 620.0, 340.0, 18.0, 0.30)
            CombatSfx.DASH -> CombatTone(0.12, 320.0, 120.0, 20.0, 0.28)
            CombatSfx.FLAME_WAVE -> CombatTone(0.26, 260.0, 90.0, 8.0, 0.5)
            CombatSfx.BOSS_SLAM -> CombatTone(0.32, 130.0, 42.0, 7.5, 0.62)
            CombatSfx.BOSS_ENRAGE -> CombatTone(0.45, 190.0, 88.0, 5.0, 0.58)
            CombatSfx.FROST_NOVA -> CombatTone(0.28, 980.0, 420.0, 9.0, 0.38)
            CombatSfx.VOID_RIFT -> CombatTone(0.34, 210.0, 62.0, 6.2, 0.44)
            CombatSfx.BLADESTORM -> CombatTone(0.38, 175.0, 310.0, 5.4, 0.52)
            CombatSfx.LEVEL_UP -> CombatTone(0.42, 440.0, 880.0, 5.2, 0.46)
            CombatSfx.VICTORY -> CombatTone(0.65, 523.25, 1046.5, 3.2, 0.52)
        }
        val n = (SAMPLE_RATE * dur).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / n.coerceAtLeast(1)
            val freq = f0 + (f1 - f0) * progress
            val env = exp(-t * decay) * (1.0 - exp(-t * 220.0))
            val harmonic = sin(2.0 * PI * freq * t) + 0.35 * sin(2.0 * PI * freq * 2.0 * t)
            (harmonic * env * amp * Short.MAX_VALUE)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private data class CombatTone(val dur: Double, val f0: Double, val f1: Double, val decay: Double, val amp: Double)

    private fun synthesizeCommonClink(): ShortArray {
        val durationSec = 0.14
        val n = (SAMPLE_RATE * durationSec).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 28.0)
            val s = sin(2.0 * PI * 980.0 * t) * 0.45 + sin(2.0 * PI * 1840.0 * t) * 0.25
            (s * env * 0.35 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeMagicChime(): ShortArray {
        val durationSec = 0.32
        val n = (SAMPLE_RATE * durationSec).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env1 = exp(-t * 9.0)
            val t2 = (t - 0.055).coerceAtLeast(0.0)
            val env2 = if (t >= 0.055) exp(-t2 * 9.5) else 0.0
            val s1 = sin(2.0 * PI * 784.0 * t) * env1 * 0.45
            val s2 = sin(2.0 * PI * 1174.66 * t2) * env2 * 0.42
            ((s1 + s2) * 0.52 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeRareChord(): ShortArray {
        val durationSec = 0.48
        val n = (SAMPLE_RATE * durationSec).toInt()
        val notes = listOf(587.33 to 0.0, 880.0 to 0.05, 1174.66 to 0.10)
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var acc = 0.0
            for ((freq, start) in notes) {
                if (t >= start) {
                    val lt = t - start
                    val env = exp(-lt * 6.5) * (1.0 - exp(-lt * 180.0))
                    acc += (sin(2.0 * PI * freq * lt) + 0.25 * sin(4.0 * PI * freq * lt)) * env * 0.32
                }
            }
            (acc * 0.65 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeAnvilStrike(): ShortArray {
        val durationSec = 0.68
        val n = (SAMPLE_RATE * durationSec).toInt()
        val partials = listOf(
            330.0 to 0.36,
            698.0 to 0.28,
            1142.0 to 0.26,
            1685.0 to 0.20,
            2380.0 to 0.12
        )
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var acc = 0.0
            for ((freq, amp) in partials) {
                val decay = if (freq > 1500.0) 11.0 else 4.2
                acc += sin(2.0 * PI * freq * t) * exp(-t * decay) * amp
            }
            if (t < 0.025) {
                val punch = sin(2.0 * PI * 145.0 * t) * exp(-t * 90.0) * 0.55
                acc += punch
            }
            val shimmerStart = 0.06
            if (t > shimmerStart) {
                val lt = t - shimmerStart
                acc += sin(2.0 * PI * 880.0 * lt) * exp(-lt * 3.8) * 0.22
            }
            (acc * 0.72 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeMythicFlare(): ShortArray {
        val durationSec = 0.92
        val n = (SAMPLE_RATE * durationSec).toInt()
        val bellPartials = listOf(261.63 to 0.30, 523.25 to 0.24, 783.99 to 0.22, 1046.50 to 0.18, 1567.98 to 0.12)
        val arp = listOf(523.25 to 0.05, 659.25 to 0.12, 783.99 to 0.19, 1046.50 to 0.26, 1318.51 to 0.33)
        return ShortArray(n) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            var acc = 0.0
            for ((freq, amp) in bellPartials) {
                acc += sin(2.0 * PI * freq * t) * exp(-t * 2.6) * amp
            }
            if (t < 0.04) {
                acc += sin(2.0 * PI * 110.0 * t) * exp(-t * 55.0) * 0.5
            }
            for ((freq, start) in arp) {
                if (t >= start) {
                    val lt = t - start
                    val env = exp(-lt * 4.5) * (1.0 - exp(-lt * 160.0))
                    acc += sin(2.0 * PI * freq * lt) * env * 0.18
                }
            }
            (acc * 0.68 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private suspend fun playPcm(samples: ShortArray) {
        val byteLen = samples.size * 2
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(byteLen)

        if (activeTracks.incrementAndGet() > MAX_CONCURRENT_TRACKS) {
            activeTracks.decrementAndGet()
            return
        }

        var track: AudioTrack? = null
        try {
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
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) return
            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = ((samples.size.toLong() * 1000L) / SAMPLE_RATE) + 120L
            delay(durationMs)
        } finally {
            try {
                track?.stop()
            } catch (_: Throwable) {
            }
            try {
                track?.release()
            } catch (_: Throwable) {
            }
            activeTracks.decrementAndGet()
        }
    }
}
