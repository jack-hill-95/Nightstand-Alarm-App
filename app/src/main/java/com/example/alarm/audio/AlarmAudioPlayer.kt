package com.example.alarm.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AlarmAudioPlayer {

    private var mediaPlayer: MediaPlayer? = null
    private var fadeJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Main)

    fun play(
        context: Context,
        soundUriString: String? = null,
        fadeDurationSeconds: Int = 30,
        targetVolume: Float = 1.0f
    ) {
        stop()

        try {
            val uri: Uri = if (!soundUriString.isNull_or_blank()) {
                Uri.parse(soundUriString)
            } else {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = true
                setVolume(0.0f, 0.0f)
                prepare()
                start()
            }

            startFadeIn(fadeDurationSeconds, targetVolume)

        } catch (e: Exception) {
            Log.e("AlarmAudioPlayer", "Error starting sound playback from URI, falling back to default", e)
            playFallbackSound(context, fadeDurationSeconds, targetVolume)
        }
    }

    private fun playFallbackSound(context: Context, fadeDurationSeconds: Int, targetVolume: Float) {
        try {
            val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, defaultUri)
                isLooping = true
                setVolume(0.0f, 0.0f)
                prepare()
                start()
            }
            startFadeIn(fadeDurationSeconds, targetVolume)
        } catch (e: Exception) {
            Log.e("AlarmAudioPlayer", "Error playing fallback alarm sound", e)
        }
    }

    private fun startFadeIn(fadeDurationSeconds: Int, targetVolume: Float) {
        fadeJob?.cancel()
        fadeJob = scope.launch {
            val clampedTargetVolume = targetVolume.coerceIn(0.0f, 1.0f)
            if (fadeDurationSeconds <= 0) {
                mediaPlayer?.setVolume(clampedTargetVolume, clampedTargetVolume)
                return@launch
            }

            val totalSteps = (fadeDurationSeconds * 10).coerceAtLeast(1) // Every 100ms
            val volumeIncrement = clampedTargetVolume / totalSteps

            var currentVol = 0.0f
            for (step in 1..totalSteps) {
                delay(100L)
                currentVol = (step * volumeIncrement).coerceAtMost(clampedTargetVolume)
                mediaPlayer?.setVolume(currentVol, currentVol)
            }
        }
    }

    fun stop() {
        fadeJob?.cancel()
        fadeJob = null
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (e: Exception) {
            Log.e("AlarmAudioPlayer", "Error stopping MediaPlayer", e)
        } finally {
            mediaPlayer = null
        }
    }

    private fun String?.isNull_or_blank(): Boolean {
        return this == null || this.isBlank()
    }
}
