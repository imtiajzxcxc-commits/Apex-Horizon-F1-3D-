package com.example.game3d

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight real-time procedural F1 V6 turbo-hybrid audio synthesizer.
 * Zero external audio assets needed; runs on a single background daemon thread.
 */
class F1SoundEngine {
    @Volatile var enabled: Boolean = true
    @Volatile var activeInRace: Boolean = false
    @Volatile var paused: Boolean = false
    @Volatile private var targetRpmNorm: Float = 0.15f
    @Volatile private var isBraking: Boolean = false
    @Volatile private var isDrs: Boolean = false
    @Volatile private var beepFreq: Float = 0f
    @Volatile private var beepTimer: Float = 0f
    @Volatile private var impactTimer: Float = 0f
    @Volatile private var impactStrength: Float = 0f

    @Volatile private var running = false
    private var thread: Thread? = null

    fun start() {
        if (running) return
        running = true
        thread = Thread({ loop() }, "ApexAudioSynth").apply {
            isDaemon = true
            start()
        }
    }

    fun updateTelemetry(rpmNorm: Float, braking: Boolean, drs: Boolean) {
        targetRpmNorm = rpmNorm.coerceIn(0.10f, 1.0f)
        isBraking = braking
        isDrs = drs
    }

    fun playCountdownBeep(isGo: Boolean) {
        beepFreq = if (isGo) 988f else 494f
        beepTimer = if (isGo) 0.34f else 0.18f
    }

    fun playCollisionImpact(intensity: Float) {
        val clamped = intensity.coerceIn(0.2f, 1.0f)
        if (impactTimer <= 0.04f || clamped > impactStrength) {
            impactStrength = clamped
            impactTimer = 0.19f
        }
    }

    fun stop() {
        running = false
        thread?.interrupt()
        thread = null
    }

    private fun loop() {
        val sampleRate = 22050
        val bufferFrames = 512
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(bufferFrames * 4)

        val track = try {
            AudioTrack.Builder()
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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            running = false
            return
        }

        val samples = ShortArray(bufferFrames)
        var phase1 = 0.0
        var phase2 = 0.0
        var beepPhase = 0.0
        var smoothRpm = 0.15f
        val rng = Random(42)

        try {
            track.play()
            val dt = bufferFrames.toFloat() / sampleRate
            while (running) {
                val shouldPlay = enabled && activeInRace && !paused
                if (!shouldPlay) {
                    samples.fill(0)
                    track.write(samples, 0, samples.size)
                    Thread.sleep(20)
                    continue
                }

                val target = targetRpmNorm
                val b = isBraking
                val d = isDrs
                val bf = beepFreq
                var bt = beepTimer
                if (bt > 0f) {
                    beepTimer = (bt - dt).coerceAtLeast(0f)
                }
                var impT = impactTimer
                val impS = impactStrength
                if (impT > 0f) {
                    impactTimer = (impT - dt).coerceAtLeast(0f)
                }

                for (i in 0 until bufferFrames) {
                    smoothRpm += (target - smoothRpm) * 0.0028f
                    // F1 screamer base pitch (110Hz idle -> 540Hz redline + harmonic whine)
                    val baseHz = 98.0 + smoothRpm * 430.0 + if (d) 52.0 else 0.0
                    phase1 += 2.0 * PI * baseHz / sampleRate
                    phase2 += 2.0 * PI * (baseHz * 2.01) / sampleRate
                    if (phase1 > 2.0 * PI) phase1 -= 2.0 * PI
                    if (phase2 > 2.0 * PI) phase2 -= 2.0 * PI

                    val engine = sin(phase1) * 0.24 +
                        sin(phase2) * (0.14 + smoothRpm * 0.09) +
                        sin(phase1 * 3.0) * 0.05

                    var screech = 0.0
                    if (b && smoothRpm > 0.24f) {
                        screech = (rng.nextFloat() * 2f - 1f) * 0.11 * smoothRpm
                    }
                    var drsWhoosh = 0.0
                    if (d) {
                        drsWhoosh = (rng.nextFloat() * 2f - 1f) * 0.06
                    }
                    var beep = 0.0
                    if (bt > 0f) {
                        beepPhase += 2.0 * PI * bf / sampleRate
                        if (beepPhase > 2.0 * PI) beepPhase -= 2.0 * PI
                        beep = sin(beepPhase) * 0.30
                        bt -= 1f / sampleRate
                    }
                    var impact = 0.0
                    if (impT > 0f) {
                        val env = (impT / 0.19f).coerceIn(0f, 1f)
                        val thud = sin(2.0 * PI * (68.0 + env * 55.0) * (0.19 - impT)) * 0.38
                        val crunch = (rng.nextFloat() * 2f - 1f) * 0.32
                        impact = (thud + crunch) * env * impS
                        impT -= 1f / sampleRate
                    }

                    val mixed = (engine * 0.42 + screech + drsWhoosh + beep + impact).coerceIn(-0.95, 0.95)
                    samples[i] = (mixed * 16000).toInt().toShort()
                }
                track.write(samples, 0, samples.size)
            }
        } catch (_: InterruptedException) {
            // Normal stop
        } catch (_: Exception) {
            // Graceful fallback on headless/muted audio devices
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }
}
