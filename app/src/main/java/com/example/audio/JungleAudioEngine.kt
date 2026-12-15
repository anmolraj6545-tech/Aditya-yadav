package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin procedural PCM audio engine generating responsive sound effects
 * and a looping tribal jungle marimba soundtrack completely offline.
 */
class JungleAudioEngine {
    private val sampleRate = 22050
    private val sfxExecutor = Executors.newFixedThreadPool(3)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) stopMusic() else if (shouldPlayMusic) startMusic()
        }

    @Volatile
    private var shouldPlayMusic: Boolean = false

    @Volatile
    private var musicPlaying: Boolean = false
    private var musicThread: Thread? = null

    private val footstepPcm: ShortArray by lazy { synthFootstep() }
    private val jumpPcm: ShortArray by lazy { synthSweep(220f, 540f, 0.16f, 0.45f) }
    private val slidePcm: ShortArray by lazy { synthSlide() }
    private val coinPcm: ShortArray by lazy { synthTonePair(987.77f, 1318.51f, 0.13f, 0.40f) }
    private val coinDoublePcm: ShortArray by lazy { synthTonePair(1174.66f, 1567.98f, 0.14f, 0.44f) }
    private val powerUpPcm: ShortArray by lazy { synthArpeggio(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.34f) }
    private val shieldBreakPcm: ShortArray by lazy { synthSweep(640f, 180f, 0.24f, 0.55f) }
    private val collisionPcm: ShortArray by lazy { synthCollision() }
    private val gameOverPcm: ShortArray by lazy { synthArpeggio(floatArrayOf(392.0f, 329.63f, 261.63f, 196.0f), 0.72f) }
    private val musicLoopPcm: ShortArray by lazy { synthJungleLoop() }

    fun playFootstep() = playSfx(footstepPcm)
    fun playJump() = playSfx(jumpPcm)
    fun playSlide() = playSfx(slidePcm)
    fun playCoin(doubleActive: Boolean) = playSfx(if (doubleActive) coinDoublePcm else coinPcm)
    fun playPowerUp() = playSfx(powerUpPcm)
    fun playShieldAbsorb() = playSfx(shieldBreakPcm)
    fun playCollision() = playSfx(collisionPcm)
    fun playGameOver() = playSfx(gameOverPcm)

    fun setMusicActive(active: Boolean) {
        shouldPlayMusic = active
        if (active && musicEnabled) startMusic() else stopMusic()
    }

    private fun startMusic() {
        if (musicPlaying) return
        musicPlaying = true
        musicThread = Thread {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                val loop = musicLoopPcm
                var offset = 0
                val chunk = 1024
                while (musicPlaying && musicEnabled && shouldPlayMusic) {
                    val count = (loop.size - offset).coerceAtMost(chunk)
                    track.write(loop, offset, count)
                    offset = (offset + count) % loop.size
                }
            } catch (_: Throwable) {
                // Ignore audio errors on headless/emulator configurations
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
                musicPlaying = false
            }
        }.apply {
            isDaemon = true
            name = "JungleMusicThread"
            start()
        }
    }

    fun stopMusic() {
        musicPlaying = false
        musicThread = null
    }

    private fun playSfx(pcm: ShortArray) {
        if (!soundEnabled) return
        sfxExecutor.execute {
            var track: AudioTrack? = null
            try {
                val byteCount = pcm.size * 2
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
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val durationMs = (pcm.size * 1000L) / sampleRate + 40L
                Thread.sleep(durationMs)
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun release() {
        stopMusic()
        sfxExecutor.shutdownNow()
    }

    private fun synthFootstep(): ShortArray {
        val n = (sampleRate * 0.055f).toInt()
        val out = ShortArray(n)
        val rng = Random(42)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 58f)
            val thud = sin(2.0 * PI * 115.0 * t).toFloat()
            val grit = (rng.nextFloat() * 2f - 1f) * 0.25f
            out[i] = ((thud * 0.65f + grit) * env * 0.24f * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthSlide(): ShortArray {
        val n = (sampleRate * 0.22f).toInt()
        val out = ShortArray(n)
        val rng = Random(99)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 9f)
            val noise = (rng.nextFloat() * 2f - 1f)
            val whoosh = sin(2.0 * PI * (300.0 - t * 650.0) * t).toFloat()
            out[i] = ((noise * 0.45f + whoosh * 0.35f) * env * 0.32f * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthSweep(f0: Float, f1: Float, durSec: Float, amp: Float): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val progress = i.toFloat() / n
            val freq = f0 + (f1 - f0) * progress
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(progress * PI).toFloat()
            out[i] = (sin(phase).toFloat() * env * amp * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthTonePair(f1: Float, f2: Float, durSec: Float, amp: Float): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        val split = n / 2
        var phase = 0.0
        for (i in 0 until n) {
            val freq = if (i < split) f1 else f2
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-(i.toFloat() / sampleRate) * 14f)
            out[i] = (sin(phase).toFloat() * env * amp * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthArpeggio(notes: FloatArray, totalSec: Float): ShortArray {
        val n = (sampleRate * totalSec).toInt()
        val out = ShortArray(n)
        val perNote = n / notes.size
        var phase = 0.0
        for (i in 0 until n) {
            val noteIdx = (i / perNote).coerceAtMost(notes.size - 1)
            val localPos = (i % perNote).toFloat() / perNote
            phase += 2.0 * PI * notes[noteIdx] / sampleRate
            val env = exp(-localPos * 4.5f)
            val wave = sin(phase).toFloat() * 0.75f + sin(phase * 2.0).toFloat() * 0.25f
            out[i] = (wave * env * 0.42f * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthCollision(): ShortArray {
        val n = (sampleRate * 0.34f).toInt()
        val out = ShortArray(n)
        val rng = Random(7)
        for (i in 0 until n) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 10f)
            val boom = sin(2.0 * PI * (95.0 * exp(-t * 4f) + 35.0) * t).toFloat()
            val crunch = (rng.nextFloat() * 2f - 1f) * 0.5f
            out[i] = ((boom * 0.7f + crunch * 0.4f) * env * 0.65f * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthJungleLoop(): ShortArray {
        // 4-second seamless tribal marimba & djembe groove in D minor pentatonic
        val loopSec = 4.0f
        val n = (sampleRate * loopSec).toInt()
        val out = ShortArray(n)
        val stepCount = 16
        val stepSamples = n / stepCount
        // D4, F4, G4, A4, C5, D5
        val melody = floatArrayOf(
            293.66f, 440.00f, 349.23f, 523.25f,
            392.00f, 440.00f, 587.33f, 440.00f,
            293.66f, 392.00f, 349.23f, 440.00f,
            523.25f, 440.00f, 392.00f, 349.23f
        )

        for (i in 0 until n) {
            val step = (i / stepSamples).coerceAtMost(stepCount - 1)
            val localT = (i % stepSamples).toFloat() / sampleRate

            // Warm wooden marimba pluck
            val mFreq = melody[step]
            val mEnv = exp(-localT * 11f)
            val marimba = (sin(2.0 * PI * mFreq * localT) * 0.65 +
                sin(2.0 * PI * mFreq * 2.0 * localT) * 0.18).toFloat() * mEnv * 0.18f

            // Tribal drum pulse on beats 0, 3, 6, 8, 10, 14
            val isKick = step == 0 || step == 6 || step == 8 || step == 14
            val isRim = step == 3 || step == 10 || step == 12
            var drum = 0f
            if (isKick) {
                val dEnv = exp(-localT * 18f)
                drum = sin(2.0 * PI * (72.0 + 45.0 * exp(-localT * 25f)) * localT).toFloat() * dEnv * 0.22f
            } else if (isRim) {
                val rEnv = exp(-localT * 30f)
                drum = sin(2.0 * PI * 185.0 * localT).toFloat() * rEnv * 0.12f
            }

            // Subtle low jungle drone pad
            val totalT = i.toFloat() / sampleRate
            val pad = sin(2.0 * PI * 73.42 * totalT).toFloat() * 0.06f

            val mixed = (marimba + drum + pad).coerceIn(-0.95f, 0.95f)
            out[i] = (mixed * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
