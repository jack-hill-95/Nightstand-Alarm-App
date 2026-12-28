package com.example.alarm.scheduler

import com.example.alarm.data.model.Alarm
import java.util.Calendar

object AlarmTimeCalculator {

    /**
     * Maps ISO 8601 day of week (1=Monday .. 7=Sunday) to java.util.Calendar day constant.
     */
    fun isoDayToCalendarDay(isoDay: Int): Int {
        return when (isoDay) {
            1 -> Calendar.MONDAY
            2 -> Calendar.TUESDAY
            3 -> Calendar.WEDNESDAY
            4 -> Calendar.THURSDAY
            5 -> Calendar.FRIDAY
            6 -> Calendar.SATURDAY
            7 -> Calendar.SUNDAY
            else -> Calendar.MONDAY
        }
    }

    /**
     * Calculates the exact trigger epoch time in milliseconds for the given alarm.
     */
    fun calculateNextTriggerTime(alarm: Alarm, nowMillis: Long = System.currentTimeMillis()): Long {
        val nowCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
        }

        if (!alarm.isRepeating) {
            // One-time alarm
            val targetCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (targetCal.timeInMillis <= nowMillis) {
                targetCal.add(Calendar.DAY_OF_YEAR, 1)
            }
            return targetCal.timeInMillis
        } else {
            // Repeating alarm
            val calendarDays = alarm.daysOfWeek.map { isoDayToCalendarDay(it) }.toSet()

            for (dayOffset in 0..7) {
                val candidateCal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    add(Calendar.DAY_OF_YEAR, dayOffset)
                    set(Calendar.HOUR_OF_DAY, alarm.hour)
                    set(Calendar.MINUTE, alarm.minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                if (candidateCal.timeInMillis > nowMillis && calendarDays.contains(candidateCal.get(Calendar.DAY_OF_WEEK))) {
                    return candidateCal.timeInMillis
                }
            }

            // Fallback (e.g. 1 week from today)
            val fallbackCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            return fallbackCal.timeInMillis
        }
    }

    /**
     * Returns a human-friendly string indicating how much time remains until the alarm triggers (e.g. "Alarm set for 8 hours 15 minutes from now").
     */
    fun getTimeUntilTriggerFormatted(triggerTimeMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffMillis = triggerTimeMillis - nowMillis
        if (diffMillis <= 0) return "Alarm is set for now"

        val diffMinutes = diffMillis / (1000 * 60)
        val hours = diffMinutes / 60
        val minutes = diffMinutes % 60
        val days = hours / 24
        val remainingHours = hours % 24

        return when {
            days > 0 -> "Alarm in $days d $remainingHours h $minutes m"
            hours > 0 -> "Alarm in $hours h $minutes m"
            else -> "Alarm in $minutes m"
        }
    }
}
