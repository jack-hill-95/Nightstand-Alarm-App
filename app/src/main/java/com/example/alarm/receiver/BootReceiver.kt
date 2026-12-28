package com.example.alarm.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.alarm.data.local.AlarmDatabase
import com.example.alarm.data.repository.AlarmRepositoryImpl
import com.example.alarm.scheduler.AlarmSchedulerImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            Log.d("BootReceiver", "Re-scheduling alarms after event: $action")
            val pendingResult = goAsync()

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AlarmDatabase.getDatabase(context)
                    val repository = AlarmRepositoryImpl(db.alarmDao())
                    val scheduler = AlarmSchedulerImpl(context)

                    val enabledAlarms = repository.getEnabledAlarms()
                    enabledAlarms.forEach { alarm ->
                        scheduler.schedule(alarm)
                    }
                    Log.d("BootReceiver", "Successfully re-scheduled ${enabledAlarms.size} alarms.")
                } catch (e: Exception) {
                    Log.e("BootReceiver", "Error re-scheduling alarms", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
