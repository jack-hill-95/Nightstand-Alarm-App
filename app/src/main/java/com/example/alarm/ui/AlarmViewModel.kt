package com.example.alarm.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.alarm.data.local.AlarmDatabase
import com.example.alarm.data.model.Alarm
import com.example.alarm.data.repository.AlarmRepository
import com.example.alarm.data.repository.AlarmRepositoryImpl
import com.example.alarm.scheduler.AlarmScheduler
import com.example.alarm.scheduler.AlarmSchedulerImpl
import com.example.alarm.scheduler.AlarmTimeCalculator
import com.example.alarm.service.AlarmService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

class AlarmViewModel(
    private val appContext: Context,
    private val repository: AlarmRepository,
    private val scheduler: AlarmScheduler
) : ViewModel() {

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        run {
            val savedOrientation = loadDefaultNightstandOrientation()
            AlarmUiState(
                uiScale = prefs.getFloat(KEY_UI_SCALE, 1.0f).coerceIn(MIN_UI_SCALE, MAX_UI_SCALE),
                defaultNightstandOrientation = savedOrientation,
                isBurnInProtectionEnabled = prefs.getBoolean(KEY_BURN_IN_PROTECTION, true),
                nightstandOrientation = savedOrientation
            )
        }
    )
    val uiState: StateFlow<AlarmUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllAlarms().collect { alarms ->
                val (nextAlarm, summary) = computeNextAlarm(alarms)
                _uiState.update { current ->
                    current.copy(
                        alarms = alarms,
                        nextAlarm = nextAlarm,
                        nextAlarmSummary = summary
                    )
                }
            }
        }
    }

    fun onAddAlarmClick() {
        val now = Calendar.getInstance()
        val nextHour = (now.get(Calendar.HOUR_OF_DAY) + 1) % 24
        _uiState.update {
            it.copy(
                editingAlarm = Alarm(
                    hour = nextHour,
                    minute = 0,
                    label = "",
                    isEnabled = true
                )
            )
        }
    }

    fun onEditAlarmClick(alarm: Alarm) {
        _uiState.update { it.copy(editingAlarm = alarm) }
    }

    fun onDismissEditor() {
        _uiState.update { it.copy(editingAlarm = null) }
    }

    fun onSaveAlarm(alarm: Alarm) {
        viewModelScope.launch {
            val enabledAlarm = alarm.copy(isEnabled = true)
            val savedAlarm = if (enabledAlarm.id == 0L) {
                val insertedId = repository.insertAlarm(enabledAlarm)
                enabledAlarm.copy(id = insertedId)
            } else {
                repository.updateAlarm(enabledAlarm)
                enabledAlarm
            }

            scheduler.schedule(savedAlarm)
            val triggerMillis = AlarmTimeCalculator.calculateNextTriggerTime(savedAlarm)
            val message = AlarmTimeCalculator.getTimeUntilTriggerFormatted(triggerMillis)

            _uiState.update {
                it.copy(
                    editingAlarm = null,
                    snackbarMessage = message,
                    lastDeletedAlarm = null
                )
            }
        }
    }

    fun onToggleAlarm(alarm: Alarm, enabled: Boolean) {
        viewModelScope.launch {
            val updated = alarm.copy(isEnabled = enabled)
            repository.setAlarmEnabled(alarm.id, enabled)

            val message = if (enabled) {
                scheduler.schedule(updated)
                val triggerMillis = AlarmTimeCalculator.calculateNextTriggerTime(updated)
                AlarmTimeCalculator.getTimeUntilTriggerFormatted(triggerMillis)
            } else {
                scheduler.cancel(updated)
                null
            }

            _uiState.update {
                it.copy(
                    snackbarMessage = message ?: it.snackbarMessage,
                    lastDeletedAlarm = if (message != null) null else it.lastDeletedAlarm
                )
            }
        }
    }

    fun onDeleteAlarm(alarm: Alarm) {
        viewModelScope.launch {
            scheduler.cancel(alarm)
            repository.deleteAlarm(alarm)
            _uiState.update {
                it.copy(
                    editingAlarm = null,
                    snackbarMessage = "Alarm deleted",
                    lastDeletedAlarm = alarm
                )
            }
        }
    }

    fun onUndoDelete() {
        val deleted = _uiState.value.lastDeletedAlarm ?: return
        viewModelScope.launch {
            val insertedId = repository.insertAlarm(deleted)
            val restored = deleted.copy(id = insertedId)
            if (restored.isEnabled) {
                scheduler.schedule(restored)
            }
            _uiState.update {
                it.copy(
                    lastDeletedAlarm = null,
                    snackbarMessage = null
                )
            }
        }
    }

    fun onSelectWhiteNoiseDuration(durationMinutes: Int) {
        _uiState.update { it.copy(whiteNoiseDurationMinutes = durationMinutes) }
        if (_uiState.value.isWhiteNoisePlaying) {
            startWhiteNoiseService(durationMinutes)
        }
    }

    fun onToggleWhiteNoise() {
        val current = _uiState.value
        if (current.isWhiteNoisePlaying) {
            val stopIntent = Intent(appContext, AlarmService::class.java).apply {
                action = AlarmService.ACTION_STOP_WHITE_NOISE
            }
            appContext.startService(stopIntent)
            _uiState.update { it.copy(isWhiteNoisePlaying = false) }
        } else {
            startWhiteNoiseService(current.whiteNoiseDurationMinutes)
            _uiState.update { it.copy(isWhiteNoisePlaying = true) }
        }
    }

    private fun startWhiteNoiseService(durationMinutes: Int) {
        val startIntent = Intent(appContext, AlarmService::class.java).apply {
            action = AlarmService.ACTION_START_WHITE_NOISE
            putExtra(AlarmService.EXTRA_WHITE_NOISE_DURATION, durationMinutes)
        }
        appContext.startService(startIntent)
    }

    fun onOpenSettings() {
        _uiState.update { it.copy(isSettingsOpen = true) }
    }

    fun onDismissSettings() {
        _uiState.update { it.copy(isSettingsOpen = false) }
    }

    fun onUiScaleChange(scale: Float) {
        val clamped = scale.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)
        prefs.edit { putFloat(KEY_UI_SCALE, clamped) }
        _uiState.update { it.copy(uiScale = clamped) }
    }

    fun onDefaultNightstandOrientationChange(orientation: NightstandOrientation) {
        prefs.edit { putString(KEY_DEFAULT_NIGHTSTAND_ORIENTATION, orientation.name) }
        _uiState.update {
            it.copy(
                defaultNightstandOrientation = orientation,
                nightstandOrientation = orientation
            )
        }
    }

    fun onBurnInProtectionChange(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_BURN_IN_PROTECTION, enabled) }
        _uiState.update { it.copy(isBurnInProtectionEnabled = enabled) }
    }

    fun onEnterNightstandMode() {
        _uiState.update {
            it.copy(
                isNightstandMode = true,
                nightstandOrientation = it.defaultNightstandOrientation
            )
        }
    }

    fun onExitNightstandMode() {
        _uiState.update { it.copy(isNightstandMode = false) }
    }

    fun onCycleNightstandOrientation() {
        val next = when (_uiState.value.nightstandOrientation) {
            NightstandOrientation.AUTO -> NightstandOrientation.HORIZONTAL
            NightstandOrientation.HORIZONTAL -> NightstandOrientation.VERTICAL
            NightstandOrientation.VERTICAL -> NightstandOrientation.AUTO
        }
        _uiState.update { it.copy(nightstandOrientation = next) }
    }

    fun onNightstandBrightnessChange(brightness: Float) {
        _uiState.update { it.copy(nightstandBrightness = brightness.coerceIn(0.02f, 1.0f)) }
    }

    private fun loadDefaultNightstandOrientation(): NightstandOrientation {
        val storedName = prefs.getString(KEY_DEFAULT_NIGHTSTAND_ORIENTATION, null)
        if (storedName != null) {
            return NightstandOrientation.entries.firstOrNull { it.name == storedName }
                ?: NightstandOrientation.AUTO
        }
        // Migrate legacy boolean preference if present
        return if (prefs.getBoolean(KEY_LEGACY_NIGHTSTAND_HORIZONTAL, false)) {
            NightstandOrientation.HORIZONTAL
        } else {
            NightstandOrientation.AUTO
        }
    }

    fun onOpenTriggerScreen(alarmId: Long) {
        viewModelScope.launch {
            val alarm = repository.getAlarmById(alarmId) ?: Alarm(id = alarmId)
            _uiState.update { it.copy(activeAlarm = alarm) }
        }
    }

    fun onSnoozeActiveAlarm() {
        val alarm = _uiState.value.activeAlarm ?: return
        val intent = Intent(appContext, AlarmService::class.java).apply {
            action = AlarmService.ACTION_SNOOZE_ALARM
            putExtra(AlarmService.EXTRA_ALARM_ID, alarm.id)
        }
        appContext.startService(intent)
        _uiState.update {
            it.copy(
                activeAlarm = null,
                snackbarMessage = "Snoozed for ${alarm.snoozeDurationMinutes} min"
            )
        }
    }

    fun onDismissActiveAlarm() {
        val alarm = _uiState.value.activeAlarm ?: return
        val intent = Intent(appContext, AlarmService::class.java).apply {
            action = AlarmService.ACTION_DISMISS_ALARM
            putExtra(AlarmService.EXTRA_ALARM_ID, alarm.id)
        }
        appContext.startService(intent)
        _uiState.update { it.copy(activeAlarm = null) }
    }

    fun onConsumeSnackbar() {
        _uiState.update {
            it.copy(
                snackbarMessage = null,
                lastDeletedAlarm = null
            )
        }
    }

    private fun computeNextAlarm(alarms: List<Alarm>): Pair<Alarm?, String?> {
        val enabledAlarms = alarms.filter { it.isEnabled }
        if (enabledAlarms.isEmpty()) return null to null
        val now = System.currentTimeMillis()
        val next = enabledAlarms.minBy {
            AlarmTimeCalculator.calculateNextTriggerTime(it, now)
        }
        val soonestTrigger = AlarmTimeCalculator.calculateNextTriggerTime(next, now)
        return next to AlarmTimeCalculator.getTimeUntilTriggerFormatted(soonestTrigger, now)
    }

    companion object {
        const val MIN_UI_SCALE = 0.85f
        const val MAX_UI_SCALE = 1.25f

        private const val PREFS_NAME = "alarm_ui_prefs"
        private const val KEY_UI_SCALE = "ui_scale"
        private const val KEY_DEFAULT_NIGHTSTAND_ORIENTATION = "default_nightstand_orientation"
        private const val KEY_LEGACY_NIGHTSTAND_HORIZONTAL = "nightstand_lock_horizontal"
        private const val KEY_BURN_IN_PROTECTION = "burn_in_protection_enabled"
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContext = context.applicationContext
            val db = AlarmDatabase.getDatabase(appContext)
            val repository = AlarmRepositoryImpl(db.alarmDao())
            val scheduler = AlarmSchedulerImpl(appContext)
            return AlarmViewModel(appContext, repository, scheduler) as T
        }
    }
}
