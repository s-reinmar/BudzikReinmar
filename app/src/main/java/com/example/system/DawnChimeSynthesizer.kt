package com.example.system

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure PCM harmonic chime synthesizer using Android AudioTrack.
 * Guarantees pleasant, reliable alarm audio even on emulators or devices without system ringtones.
 */
class DawnChimeSynthesizer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null
    @Volatile
    private var audioTrack: AudioTrack? = null
    @Volatile
    private var currentVolume: Float = 0.8f

    fun start(
        useMediaStream: Boolean,
        initialVolume: Float,
        loop: Boolean
    ) {
        stop()
        currentVolume = initialVolume.coerceIn(0f, 1f)

        playbackJob = scope.launch {
            val pcmLoop = generateDawnChimeLoop()
            val sampleRate = SAMPLE_RATE
            val minBufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val usage = if (useMediaStream) {
                AudioAttributes.USAGE_MEDIA
            } else {
                AudioAttributes.USAGE_ALARM
            }
            val contentType = if (useMediaStream) {
                AudioAttributes.CONTENT_TYPE_MUSIC
            } else {
                AudioAttributes.CONTENT_TYPE_SONIFICATION
            }

            val track = runCatching {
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
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufferSize * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            audioTrack = track
            runCatching {
                track.setVolume(currentVolume)
                track.play()

                val chunkSize = 2048
                do {
                    var offset = 0
                    while (isActive && offset < pcmLoop.size) {
                        val count = minOf(chunkSize, pcmLoop.size - offset)
                        track.setVolume(currentVolume)
                        val written = track.write(pcmLoop, offset, count)
                        if (written < 0) break
                        offset += count
                    }
                } while (loop && isActive)
            }

            releaseTrack(track)
        }
    }

    fun setVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
        runCatching {
            audioTrack?.setVolume(currentVolume)
        }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        val track = audioTrack
        audioTrack = null
        if (track != null) {
            releaseTrack(track)
        }
    }

    private fun releaseTrack(track: AudioTrack) {
        runCatching {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
                track.flush()
                track.stop()
            }
        }
        runCatching { track.release() }
    }

    /**
     * Synthesizes a 3.2-second warm dawn arpeggio (C5 - E5 - G5 - B5 - D6 - G5) with soft bell harmonics.
     */
    private fun generateDawnChimeLoop(): ShortArray {
        val durationSeconds = 3.2
        val totalSamples = (SAMPLE_RATE * durationSeconds).toInt()
        val buffer = FloatArray(totalSamples)

        val notes = listOf(
            NoteEvent(freqHz = 523.25, startSec = 0.00, decayRate = 3.2, amp = 0.34f), // C5
            NoteEvent(freqHz = 659.25, startSec = 0.32, decayRate = 3.0, amp = 0.32f), // E5
            NoteEvent(freqHz = 783.99, startSec = 0.64, decayRate = 2.8, amp = 0.34f), // G5
            NoteEvent(freqHz = 987.77, startSec = 0.96, decayRate = 2.6, amp = 0.28f), // B5
            NoteEvent(freqHz = 1174.66, startSec = 1.32, decayRate = 2.4, amp = 0.26f), // D6
            NoteEvent(freqHz = 783.99, startSec = 1.78, decayRate = 2.5, amp = 0.30f)  // G5
        )

        for (note in notes) {
            val startIndex = (note.startSec * SAMPLE_RATE).toInt()
            val noteLength = (1.35 * SAMPLE_RATE).toInt()
            val endIndex = minOf(totalSamples, startIndex + noteLength)
            for (i in startIndex until endIndex) {
                val t = (i - startIndex).toDouble() / SAMPLE_RATE
                val attack = (t / 0.018).coerceAtMost(1.0)
                val envelope = attack * exp(-note.decayRate * t)
                val fundamental = sin(2.0 * PI * note.freqHz * t)
                val secondHarmonic = 0.28 * sin(2.0 * PI * (note.freqHz * 2.0) * t)
                val thirdHarmonic = 0.08 * sin(2.0 * PI * (note.freqHz * 3.0) * t)
                buffer[i] += ((fundamental + secondHarmonic + thirdHarmonic) * envelope * note.amp).toFloat()
            }
        }

        val pcm = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val clamped = buffer[i].coerceIn(-0.95f, 0.95f)
            pcm[i] = (clamped * Short.MAX_VALUE).toInt().toShort()
        }
        return pcm
    }

    private data class NoteEvent(
        val freqHz: Double,
        val startSec: Double,
        val decayRate: Double,
        val amp: Float
    )

    companion object {
        private const val SAMPLE_RATE = 44_100
    }
}
