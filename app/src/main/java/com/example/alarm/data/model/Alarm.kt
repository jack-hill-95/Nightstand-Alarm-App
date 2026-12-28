package com.example.alarm.data.model

data class Alarm(
    val id: Long = 0,
    val hour: Int = 7, // 0..23
    val minute: Int = 0, // 0..59
    val daysOfWeek: Set<Int> = emptySet(), // 1 = Mon, 2 = Tue, ..., 7 = Sun
    val label: String = "Alarm",
    val isEnabled: Boolean = true,
    val fadeDurationSeconds: Int = 30, // 30 to 300 seconds
    val targetVolume: Float = 1.0f, // 0.0f to 1.0f
    val soundUri: String = "",
    val whiteNoiseEnabled: Boolean = false,
    val whiteNoiseDurationMinutes: Int = 60, // 60, 120, 180, or WHITE_NOISE_UNTIL_ALARM (0)
    val isVibrateEnabled: Boolean = true,
    val snoozeDurationMinutes: Int = 10
) {
    companion object {
        const val WHITE_NOISE_UNTIL_ALARM = 0
    }
    val isRepeating: Boolean
        get() = daysOfWeek.isNotEmpty()

    val formattedTime: String
        get() {
            val displayHour = if (hour == 0 || hour == 12) 12 else hour % 12
            val displayMinute = String.format("%02d", minute)
            val amPm = if (hour < 12) "AM" else "PM"
            return "$displayHour:$displayMinute $amPm"
        }

    val daysFormatted: String
        get() {
            if (daysOfWeek.isEmpty()) return "Once"
            if (daysOfWeek.size == 7) return "Everyday"
            if (daysOfWeek == setOf(1, 2, 3, 4, 5)) return "Weekdays"
            if (daysOfWeek == setOf(6, 7)) return "Weekends"

            val dayNames = mapOf(
                1 to "Mon", 2 to "Tue", 3 to "Wed",
                4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun"
            )
            return daysOfWeek.sorted().mapNotNull { dayNames[it] }.joinToString(", ")
        }
}
