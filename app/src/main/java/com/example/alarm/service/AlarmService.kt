package com.example.alarm.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.alarm.MainActivity
import com.example.alarm.audio.AlarmAudioPlayer
import com.example.alarm.audio.WhiteNoisePlayer
import com.example.alarm.data.local.AlarmDatabase
import com.example.alarm.data.model.Alarm
import com.example.alarm.data.repository.AlarmRepositoryImpl
import com.example.alarm.scheduler.AlarmSchedulerImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class AlarmService : Service() {

    companion object {
        const val ACTION_START_ALARM = "com.jack.nightstandalarm.ACTION_START_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.jack.nightstandalarm.ACTION_SNOOZE_ALARM"
        const val ACTION_DISMISS_ALARM = "com.jack.nightstandalarm.ACTION_DISMISS_ALARM"
        const val ACTION_START_WHITE_NOISE = "com.jack.nightstandalarm.ACTION_START_WHITE_NOISE"
        const val ACTION_STOP_WHITE_NOISE = "com.jack.nightstandalarm.ACTION_STOP_WHITE_NOISE"

        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_WHITE_NOISE_DURATION = "extra_white_noise_duration"

        const val CHANNEL_ID = "alarm_service_channel"
        const val NOTIFICATION_ID = 1001
    }

    private val audioPlayer = AlarmAudioPlayer()
    private val whiteNoisePlayer = WhiteNoisePlayer()
    private var wakeLock: PowerManager.WakeLock? = null
    private var vibrator: Vibrator? = null

    private val serviceScope = CoroutineScope(Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        initVibrator()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY

        when (action) {
            ACTION_START_ALARM -> {
                val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
                if (alarmId != -1L) {
                    handleStartAlarm(alarmId)
                }
            }
            ACTION_SNOOZE_ALARM -> {
                val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
                handleSnoozeAlarm(alarmId)
            }
            ACTION_DISMISS_ALARM -> {
                handleDismissAlarm()
            }
            ACTION_START_WHITE_NOISE -> {
                val durationMinutes = intent.getIntExtra(EXTRA_WHITE_NOISE_DURATION, 60)
                whiteNoisePlayer.play(durationMinutes)
            }
            ACTION_STOP_WHITE_NOISE -> {
                whiteNoisePlayer.stop()
            }
        }

        return START_STICKY
    }

    private fun handleStartAlarm(alarmId: Long) {
        acquireWakeLock()

        serviceScope.launch(Dispatchers.IO) {
            val db = AlarmDatabase.getDatabase(applicationContext)
            val repository = AlarmRepositoryImpl(db.alarmDao())
            val alarm = repository.getAlarmById(alarmId) ?: Alarm(id = alarmId)

            launch(Dispatchers.Main) {
                startForegroundNotification(alarm)

                // Play alarm sound with gradual fade-in
                audioPlayer.play(
                    context = applicationContext,
                    soundUriString = alarm.soundUri,
                    fadeDurationSeconds = alarm.fadeDurationSeconds,
                    targetVolume = alarm.targetVolume
                )

                // Start vibration if enabled
                if (alarm.isVibrateEnabled) {
                    startVibration()
                }

                // Stop any running sleep white noise when the alarm triggers
                whiteNoisePlayer.stop()

                // Start white noise if enabled
                if (alarm.whiteNoiseEnabled) {
                    whiteNoisePlayer.play(alarm.whiteNoiseDurationMinutes)
                }
            }

            // Update database & schedule next alarm
            val scheduler = AlarmSchedulerImpl(applicationContext)
            if (!alarm.isRepeating) {
                repository.setAlarmEnabled(alarm.id, false)
            } else {
                scheduler.schedule(alarm)
            }
        }
    }

    private fun handleSnoozeAlarm(alarmId: Long) {
        serviceScope.launch(Dispatchers.IO) {
            val db = AlarmDatabase.getDatabase(applicationContext)
            val repository = AlarmRepositoryImpl(db.alarmDao())
            val alarm = repository.getAlarmById(alarmId)
            val snoozeMinutes = alarm?.snoozeDurationMinutes ?: 10

            val scheduler = AlarmSchedulerImpl(applicationContext)
            scheduler.scheduleSnooze(alarmId, snoozeMinutes)

            launch(Dispatchers.Main) {
                stopAlarmMediaAndVibration()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun handleDismissAlarm() {
        stopAlarmMediaAndVibration()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startForegroundNotification(alarm: Alarm) {
        val fullScreenIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra("open_trigger_screen", true)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            alarm.id.toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_SNOOZE_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
        }
        val snoozePendingIntent = PendingIntent.getService(
            this,
            (alarm.id * 100 + 1).toInt(),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_DISMISS_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
        }
        val dismissPendingIntent = PendingIntent.getService(
            this,
            (alarm.id * 100 + 2).toInt(),
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationTitle = if (alarm.label.isNotBlank()) alarm.label else "Alarm"
        val notificationText = "Alarm sounding: ${alarm.formattedTime}"

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(notificationTitle)
            .setContentText(notificationText)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(android.R.drawable.ic_media_pause, "Snooze", snoozePendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", dismissPendingIntent)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Alarm Notification Channel"
            val descriptionText = "Channel for ringing alarm notifications"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                setBypassDnd(true)
                enableVibration(true)
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun initVibrator() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private fun startVibration() {
        try {
            vibrator?.let { vib ->
                if (vib.hasVibrator()) {
                    val pattern = longArrayOf(0, 1000, 1000) // 0ms delay, 1s vibrate, 1s pause
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
                    } else {
                        @Suppress("DEPRECATION")
                        vib.vibrate(pattern, 0)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("AlarmService", "Error starting vibration", e)
        }
    }

    private fun stopAlarmMediaAndVibration() {
        audioPlayer.stop()
        whiteNoisePlayer.stop()
        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            Log.e("AlarmService", "Error stopping vibrator", e)
        }
        releaseWakeLock()
    }

    private fun acquireWakeLock() {
        if (wakeLock == null) {
            val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "MinimalistAlarm:AlarmServiceWakeLock"
            )
        }
        wakeLock?.acquire(30 * 60 * 1000L) // 30 minutes max timeout
    }

    private fun releaseWakeLock() {
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
            }
        }
        wakeLock = null
    }

    override fun onDestroy() {
        stopAlarmMediaAndVibration()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
