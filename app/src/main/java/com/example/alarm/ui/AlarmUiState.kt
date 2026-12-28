package com.example.alarm.ui

import com.example.alarm.data.model.Alarm

enum class NightstandOrientation(val shortLabel: String, val label: String, val description: String) {
    HORIZONTAL("Horizontal", "Horizontal", "Always lock landscape when opened"),
    VERTICAL("Vertical", "Vertical", "Always lock portrait when opened"),
    AUTO("Auto", "Follow phone", "Rotate freely with your device")
}

data class AlarmUiState(
    val alarms: List<Alarm> = emptyList(),
    val nextAlarm: Alarm? = null,
    val nextAlarmSummary: String? = null,
    val editingAlarm: Alarm? = null,
    val activeAlarm: Alarm? = null,
    val isSettingsOpen: Boolean = false,
    val uiScale: Float = 1.0f,
    val defaultNightstandOrientation: NightstandOrientation = NightstandOrientation.AUTO,
    val isBurnInProtectionEnabled: Boolean = true,
    val isNightstandMode: Boolean = false,
    val nightstandOrientation: NightstandOrientation = NightstandOrientation.AUTO,
    val nightstandBrightness: Float = 0.22f,
    val isWhiteNoisePlaying: Boolean = false,
    val whiteNoiseDurationMinutes: Int = 60,
    val snackbarMessage: String? = null,
    val lastDeletedAlarm: Alarm? = null
)
