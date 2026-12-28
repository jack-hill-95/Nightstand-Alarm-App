package com.example.alarm.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.alarm.data.model.Alarm

@Entity(tableName = "alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val daysOfWeek: String, // Comma-separated integers e.g. "1,2,3"
    val label: String,
    val isEnabled: Boolean,
    val fadeDurationSeconds: Int,
    val targetVolume: Float,
    val soundUri: String,
    val whiteNoiseEnabled: Boolean,
    val whiteNoiseDurationMinutes: Int,
    val isVibrateEnabled: Boolean,
    val snoozeDurationMinutes: Int
)

fun AlarmEntity.toDomainModel(): Alarm {
    val daysSet = if (daysOfWeek.isBlank()) {
        emptySet()
    } else {
        daysOfWeek.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }
    return Alarm(
        id = id,
        hour = hour,
        minute = minute,
        daysOfWeek = daysSet,
        label = label,
        isEnabled = isEnabled,
        fadeDurationSeconds = fadeDurationSeconds,
        targetVolume = targetVolume,
        soundUri = soundUri,
        whiteNoiseEnabled = whiteNoiseEnabled,
        whiteNoiseDurationMinutes = whiteNoiseDurationMinutes,
        isVibrateEnabled = isVibrateEnabled,
        snoozeDurationMinutes = snoozeDurationMinutes
    )
}

fun Alarm.toEntity(): AlarmEntity {
    return AlarmEntity(
        id = id,
        hour = hour,
        minute = minute,
        daysOfWeek = daysOfWeek.sorted().joinToString(","),
        label = label,
        isEnabled = isEnabled,
        fadeDurationSeconds = fadeDurationSeconds,
        targetVolume = targetVolume,
        soundUri = soundUri,
        whiteNoiseEnabled = whiteNoiseEnabled,
        whiteNoiseDurationMinutes = whiteNoiseDurationMinutes,
        isVibrateEnabled = isVibrateEnabled,
        snoozeDurationMinutes = snoozeDurationMinutes
    )
}
