package com.example.alarm.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

class WhiteNoisePlayer {

    private var audioTrack: AudioTrack? = null
    private var timerJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    /**
     * Noise type option: PINK (soft rainfall/wind), WHITE (bright noise), BROWN (deep rumble)
     */
    enum class NoiseType {
        PINK, WHITE, BROWN
    }

    fun play(durationMinutes: Int = 60, noiseType: NoiseType = NoiseType.PINK) {
        stop()

        try {
            val sampleRate = 44100
            val bufferDurationSeconds = 3
            val numSamples = sampleRate * bufferDurationSeconds
            val pcmData = ShortArray(numSamples)

            val random = Random(System.currentTimeMillis())

            when (noiseType) {
                NoiseType.WHITE -> {
                    for (i in 0 until numSamples) {
                        pcmData[i] = (random.nextInt(-16000, 16000)).toShort()
                    }
                }
                NoiseType.PINK -> {
                    // Paul Kellet's Pink Noise filter algorithm
                    var b0 = 0.0; var b1 = 0.0; var b2 = 0.0
                    var b3 = 0.0; var b4 = 0.0; var b5 = 0.0; var b6 = 0.0
                    for (i in 0 until numSamples) {
                        val white = random.nextDouble(-1.0, 1.0)
                        b0 = 0.99886 * b0 + white * 0.0555179
                        b1 = 0.99332 * b1 + white * 0.0750759
                        b2 = 0.96900 * b2 + white * 0.1538520
                        b3 = 0.86650 * b3 + white * 0.3104856
                        b4 = 0.55000 * b4 + white * 0.5329522
                        b5 = -0.7616 * b5 - white * 0.0168980
                        val pink = b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362
                        b6 = white * 0.115926
                        val sampleVal = (pink * 2500).toInt()
                        pcmData[i] = max(-32767, min(32767, sampleVal)).toShort()
                    }
                }
                NoiseType.BROWN -> {
                    var lastOutput = 0.0
                    for (i in 0 until numSamples) {
                        val white = random.nextDouble(-1.0, 1.0)
                        lastOutput = (lastOutput + (0.02 * white)) / 1.02
                        val sampleVal = (lastOutput * 18000).toInt()
                        pcmData[i] = max(-32767, min(32767, sampleVal)).toShort()
                    }
                }
            }

            val bufferSize = numSamples * 2 // 16-bit PCM = 2 bytes per sample

            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build().apply {
                    val writeResult = write(pcmData, 0, numSamples)
                    if (writeResult > 0) {
                        setLoopPoints(0, numSamples, -1) // Infinite looping
                        play()
                    }
                }

            // Schedule auto-stop timer (durationMinutes <= 0 means play until alarm / manual stop)
            if (durationMinutes > 0) {
                timerJob = scope.launch {
                    val durationMillis = durationMinutes * 60 * 1000L
                    delay(durationMillis)
                    stop()
                }
            }

        } catch (e: Exception) {
            Log.e("WhiteNoisePlayer", "Error initializing procedural white noise player", e)
            stop()
        }
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null

        try {
            audioTrack?.let { track ->
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
                track.release()
            }
        } catch (e: Exception) {
            Log.e("WhiteNoisePlayer", "Error stopping AudioTrack", e)
        } finally {
            audioTrack = null
        }
    }
}
