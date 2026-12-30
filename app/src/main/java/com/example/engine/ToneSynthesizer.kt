package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.AlarmMelody
import com.example.model.AudioEarChannel
import com.example.model.MelodyTuningMode
import com.example.model.PulseCadence
import com.example.model.WaveformType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.tanh

data class ToneConfig(
    val frequencyHz: Int = 3250,
    val secondaryFrequencyHz: Int = 3500,
    val waveform: WaveformType = WaveformType.HARMONIC_PULSE,
    val cadence: PulseCadence = PulseCadence.RHYTHMIC,
    val melody: AlarmMelody = AlarmMelody.CLASSIC_PULSE,
    val tuningMode: MelodyTuningMode = MelodyTuningMode.MUSICAL_CENTERED,
    val highPowerBoost: Boolean = false,
    val trebleHarmonicHz: Int = 0,
    val earChannel: AudioEarChannel = AudioEarChannel.BOTH,
    val gradualRamp: Boolean = false,
    val useAlarmStream: Boolean = true,
    val maxGain: Double = 0.90
)

/**
 * Real-time stereo PCM audio synthesizer using Android AudioTrack.
 * Supports:
 *  - Exact-Hz calibrated pulses (Pure Sine, Harmonic Overtones, Modulated Sweep)
 *  - Public-domain classic & holiday melodies transposed live into the user's Hz window
 *  - Procedural FM morning birdsong anchored to the user's audible Hz band
 *  - High-Power acoustic maximizer (dynamic soft-clipping + sustained density + optional treble shimmer)
 *    tailored for moderate-to-severe hearing thresholds (65-75+ dB HL) on smartphone speakers
 *  - True stereo Left/Right ear routing for headphone audiometry tests
 */
class ToneSynthesizer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val configRef = AtomicReference(ToneConfig())
    private val activeSessionId = AtomicLong(0L)
    @Volatile
    private var playbackJob: Job? = null

    val isPlaying: Boolean
        get() = playbackJob?.isActive == true

    fun updateConfig(config: ToneConfig) {
        configRef.set(config)
    }

    fun start(config: ToneConfig) {
        configRef.set(config)
        val sessionId = activeSessionId.incrementAndGet()
        val previousJob = playbackJob
        previousJob?.cancel()

        playbackJob = scope.launch {
            try {
                previousJob?.join()
            } catch (_: Throwable) {
            }

            if (!isActive || activeSessionId.get() != sessionId) return@launch

            val sampleRate = SAMPLE_RATE
            val rawMinBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val minBufferBytes = if (rawMinBuffer > 0) rawMinBuffer.coerceAtLeast(8192) else 16384

            val usage = if (config.useAlarmStream) {
                AudioAttributes.USAGE_ALARM
            } else {
                AudioAttributes.USAGE_MEDIA
            }

            val contentType = if (config.useAlarmStream) {
                AudioAttributes.CONTENT_TYPE_SONIFICATION
            } else {
                AudioAttributes.CONTENT_TYPE_MUSIC
            }

            val audioTrack = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(usage)
                            .setContentType(contentType)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufferBytes * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }

            if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
                try {
                    audioTrack.release()
                } catch (_: Throwable) {
                }
                return@launch
            }

            val chunkFrames = 1024
            val buffer = ShortArray(chunkFrames * 2)
            var phase = 0.0
            var shimmerPhase = 0.0
            var sweepLfoPhase = 0.0
            var totalSamples = 0L
            var pulseSampleIndex = 0L

            var lastMelody: AlarmMelody = config.melody
            var seqIndex = 0
            var seqPosInStep = 0L

            try {
                audioTrack.play()

                while (isActive && activeSessionId.get() == sessionId) {
                    val cfg = configRef.get()
                    if (cfg.melody != lastMelody) {
                        lastMelody = cfg.melody
                        seqIndex = 0
                        seqPosInStep = 0L
                    }

                    val rampDurationSamples = (15.0 * sampleRate).toLong()
                    val baseFreq = cfg.frequencyHz.coerceIn(60, 10000).toDouble()
                    val altFreq = cfg.secondaryFrequencyHz.coerceIn(60, 10000).toDouble()

                    // Optional high-frequency shimmer (e.g. 6000 Hz or secondary strong clinical band)
                    val explicitShimmer = cfg.trebleHarmonicHz.takeIf { it in 1500..9000 }
                    val autoHighPowerShimmer = if (cfg.highPowerBoost && explicitShimmer == null) {
                        val candidate = if (altFreq >= 2000.0 && abs(altFreq - baseFreq) >= 400.0) {
                            altFreq
                        } else {
                            (baseFreq * 2.0).coerceAtMost(6500.0)
                        }
                        candidate.toInt()
                    } else {
                        explicitShimmer ?: 0
                    }

                    val notes = MelodyCatalog.notesFor(cfg.melody)
                    val noteSemis = notes.mapNotNull { it.semitoneOffset }
                    val minSemi = noteSemis.minOrNull() ?: 0
                    val maxSemi = noteSemis.maxOrNull() ?: 0

                    val onSamples = ((cfg.cadence.onMs / 1000.0) * sampleRate).toLong().coerceAtLeast(1L)
                    val offSamples = ((cfg.cadence.offMs / 1000.0) * sampleRate).toLong().coerceAtLeast(0L)
                    val cycleSamples = onSamples + offSamples
                    val fadeSamples = (0.015 * sampleRate).toLong().coerceAtMost(onSamples / 2L).coerceAtLeast(1L)

                    val leftGain = when (cfg.earChannel) {
                        AudioEarChannel.BOTH -> 1.0
                        AudioEarChannel.LEFT -> 1.0
                        AudioEarChannel.RIGHT -> 0.0
                    }
                    val rightGain = when (cfg.earChannel) {
                        AudioEarChannel.BOTH -> 1.0
                        AudioEarChannel.LEFT -> 0.0
                        AudioEarChannel.RIGHT -> 1.0
                    }

                    for (i in 0 until chunkFrames) {
                        val rampGain = if (cfg.gradualRamp) {
                            val progress = (totalSamples.toDouble() / rampDurationSamples.toDouble()).coerceIn(0.0, 1.0)
                            0.25 + (0.75 * progress)
                        } else {
                            1.0
                        }

                        var instantFreq = baseFreq
                        var envelope = 1.0

                        when (cfg.melody) {
                            AlarmMelody.CLASSIC_PULSE -> {
                                val posInCycle = if (offSamples == 0L) 0L else pulseSampleIndex % cycleSamples
                                envelope = when {
                                    offSamples == 0L -> 1.0
                                    posInCycle >= onSamples -> 0.0
                                    posInCycle < fadeSamples -> posInCycle.toDouble() / fadeSamples.toDouble()
                                    posInCycle > onSamples - fadeSamples ->
                                        (onSamples - posInCycle).toDouble() / fadeSamples.toDouble()
                                    else -> 1.0
                                }
                                instantFreq = if (cfg.waveform == WaveformType.MODULATED_SWEEP) {
                                    val lfo = 0.5 + 0.5 * sin(sweepLfoPhase)
                                    sweepLfoPhase += 2.0 * PI * 0.75 / sampleRate
                                    if (sweepLfoPhase > 2.0 * PI) sweepLfoPhase -= 2.0 * PI
                                    baseFreq + (altFreq - baseFreq) * lfo
                                } else {
                                    baseFreq
                                }
                                pulseSampleIndex++
                            }

                            AlarmMelody.MORNING_BIRDS -> {
                                val syllables = MelodyCatalog.morningBirds
                                if (seqIndex >= syllables.size) seqIndex = 0
                                val syl = syllables[seqIndex]
                                val stepSamples = ((syl.durationMs / 1000.0) * sampleRate).toLong().coerceAtLeast(1L)

                                if (syl.startRatio < 0.0) {
                                    envelope = 0.0
                                } else {
                                    val t = seqPosInStep.toDouble() / stepSamples.toDouble()
                                    val curvedRatio = syl.startRatio + (syl.endRatio - syl.startRatio) * sin(t * PI * 0.5)
                                    val trillMod = if (syl.trillHz > 0.0) {
                                        1.0 + syl.trillDepth * sin(2.0 * PI * syl.trillHz * (seqPosInStep.toDouble() / sampleRate))
                                    } else {
                                        1.0
                                    }
                                    instantFreq = MelodyCatalog.mapBirdRatioToHz(
                                        ratio = curvedRatio * trillMod,
                                        centerHz = baseFreq,
                                        tuningMode = cfg.tuningMode
                                    )
                                    val rawBirdEnv = MelodyCatalog.birdEnvelope(seqPosInStep, stepSamples)
                                    envelope = if (cfg.highPowerBoost) {
                                        // Lift mid-chirp loudness so birdsong projects clearly for 65-75 dB thresholds
                                        (rawBirdEnv * 1.25).coerceAtMost(1.0)
                                    } else {
                                        rawBirdEnv
                                    }
                                }

                                seqPosInStep++
                                if (seqPosInStep >= stepSamples) {
                                    seqPosInStep = 0L
                                    seqIndex = (seqIndex + 1) % syllables.size
                                }
                            }

                            else -> {
                                if (notes.isNotEmpty()) {
                                    if (seqIndex >= notes.size) seqIndex = 0
                                    val note = notes[seqIndex]
                                    val stepSamples = ((note.durationMs / 1000.0) * sampleRate).toLong().coerceAtLeast(1L)
                                    val effectiveGate = if (cfg.highPowerBoost) {
                                        (note.gateRatio + 0.08).coerceAtMost(0.95)
                                    } else {
                                        note.gateRatio
                                    }
                                    val activeSamples = (stepSamples * effectiveGate).toLong().coerceAtLeast(1L)

                                    if (note.semitoneOffset == null) {
                                        envelope = 0.0
                                    } else {
                                        val noteHz = MelodyCatalog.mapSemitoneToHz(
                                            semitone = note.semitoneOffset,
                                            minSemitone = minSemi,
                                            maxSemitone = maxSemi,
                                            centerHz = baseFreq,
                                            tuningMode = cfg.tuningMode
                                        )
                                        instantFreq = if (cfg.waveform == WaveformType.MODULATED_SWEEP) {
                                            sweepLfoPhase += 2.0 * PI * 5.2 / sampleRate
                                            if (sweepLfoPhase > 2.0 * PI) sweepLfoPhase -= 2.0 * PI
                                            noteHz * (1.0 + 0.012 * sin(sweepLfoPhase))
                                        } else {
                                            noteHz
                                        }
                                        val rawNoteEnv = MelodyCatalog.noteEnvelope(
                                            notePosSamples = seqPosInStep,
                                            activeSamples = activeSamples,
                                            sampleRate = sampleRate,
                                            isChime = cfg.melody == AlarmMelody.MUSIC_BOX_CHIMES && !cfg.highPowerBoost
                                        )
                                        envelope = if (cfg.highPowerBoost && rawNoteEnv > 0.0) {
                                            // Keep sustained body higher for strong acoustic projection
                                            (0.32 + 0.68 * rawNoteEnv).coerceAtMost(1.0)
                                        } else {
                                            rawNoteEnv
                                        }
                                    }

                                    seqPosInStep++
                                    if (seqPosInStep >= stepSamples) {
                                        seqPosInStep = 0L
                                        seqIndex = (seqIndex + 1) % notes.size
                                    }
                                }
                            }
                        }

                        phase += 2.0 * PI * instantFreq / sampleRate
                        if (phase > 2.0 * PI) phase -= 2.0 * PI

                        var rawSample = synthesizeWaveSample(
                            phase = phase,
                            waveform = cfg.waveform,
                            isBird = cfg.melody == AlarmMelody.MORNING_BIRDS,
                            isChime = cfg.melody == AlarmMelody.MUSIC_BOX_CHIMES
                        )

                        // Dual-band harmonic shimmer for clinical hearing curves (e.g. 2000-3250 Hz + 6000 Hz peak)
                        if (cfg.highPowerBoost && autoHighPowerShimmer > 0 && abs(autoHighPowerShimmer - instantFreq) > 350.0) {
                            shimmerPhase += 2.0 * PI * autoHighPowerShimmer.toDouble() / sampleRate
                            if (shimmerPhase > 2.0 * PI) shimmerPhase -= 2.0 * PI
                            rawSample = 0.80 * rawSample + 0.20 * sin(shimmerPhase)
                        }

                        // Soft-clipping dynamic maximizer for High-Power mode (+5 to +8 dB RMS density)
                        val shapedSample = if (cfg.highPowerBoost) {
                            tanh(rawSample * HIGH_POWER_DRIVE) / HIGH_POWER_NORM
                        } else {
                            rawSample
                        }

                        val effectiveMaxGain = if (cfg.highPowerBoost) {
                            cfg.maxGain.coerceAtLeast(0.96).coerceAtMost(1.0)
                        } else {
                            cfg.maxGain
                        }

                        val monoValue = shapedSample * envelope * rampGain * effectiveMaxGain * Short.MAX_VALUE
                        val leftSample = (monoValue * leftGain)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                        val rightSample = (monoValue * rightGain)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()

                        buffer[i * 2] = leftSample
                        buffer[i * 2 + 1] = rightSample

                        totalSamples++
                    }

                    val written = audioTrack.write(buffer, 0, buffer.size)
                    if (written < 0) break
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    if (audioTrack.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        audioTrack.pause()
                        audioTrack.flush()
                    }
                    audioTrack.stop()
                } catch (_: Throwable) {
                } finally {
                    try {
                        audioTrack.release()
                    } catch (_: Throwable) {
                    }
                }
            }
        }
    }

    private fun synthesizeWaveSample(
        phase: Double,
        waveform: WaveformType,
        isBird: Boolean,
        isChime: Boolean
    ): Double {
        if (isBird) {
            return when (waveform) {
                WaveformType.PURE_SINE -> sin(phase)
                WaveformType.HARMONIC_PULSE -> 0.80 * sin(phase) + 0.16 * sin(2.0 * phase) + 0.04 * sin(3.0 * phase)
                WaveformType.MODULATED_SWEEP -> 0.85 * sin(phase) + 0.15 * sin(2.0 * phase)
            }
        }
        if (isChime) {
            return when (waveform) {
                WaveformType.PURE_SINE -> 0.86 * sin(phase) + 0.14 * sin(2.0 * phase)
                WaveformType.HARMONIC_PULSE -> 0.62 * sin(phase) + 0.24 * sin(2.0 * phase) + 0.14 * sin(3.0 * phase)
                WaveformType.MODULATED_SWEEP -> 0.72 * sin(phase) + 0.28 * sin(2.0 * phase)
            }
        }
        return when (waveform) {
            WaveformType.PURE_SINE -> sin(phase)
            WaveformType.HARMONIC_PULSE -> 0.58 * sin(phase) + 0.26 * sin(2.0 * phase) + 0.16 * sin(3.0 * phase)
            WaveformType.MODULATED_SWEEP -> 0.75 * sin(phase) + 0.25 * sin(2.0 * phase)
        }
    }

    fun stop() {
        activeSessionId.incrementAndGet()
        playbackJob?.cancel()
        playbackJob = null
    }

    suspend fun stopAndJoin() {
        activeSessionId.incrementAndGet()
        playbackJob?.cancelAndJoin()
        playbackJob = null
    }

    companion object {
        private const val SAMPLE_RATE = 44100
        private const val HIGH_POWER_DRIVE = 1.95
        private val HIGH_POWER_NORM = tanh(HIGH_POWER_DRIVE)
    }
}
