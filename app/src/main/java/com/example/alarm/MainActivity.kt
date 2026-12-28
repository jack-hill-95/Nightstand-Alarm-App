package com.example.alarm

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.service.AlarmService
import com.example.alarm.ui.AlarmListScreen
import com.example.alarm.ui.AlarmRingingScreen
import com.example.alarm.ui.AlarmViewModel
import com.example.alarm.ui.NightstandClockScreen
import com.example.alarm.ui.theme.AlarmTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AlarmViewModel by viewModels {
        AlarmViewModel.Factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleTriggerIntent(intent)

        setContent {
            AlarmTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                var hasNotificationPermission by remember {
                    mutableStateOf(checkNotificationPermission())
                }
                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    hasNotificationPermission = granted
                }

                LaunchedEffect(Unit) {
                    hasNotificationPermission = checkNotificationPermission()
                }

                val baseDensity = LocalDensity.current
                val scaledDensity = remember(baseDensity, uiState.uiScale) {
                    Density(
                        density = baseDensity.density * uiState.uiScale,
                        fontScale = baseDensity.fontScale
                    )
                }

                CompositionLocalProvider(LocalDensity provides scaledDensity) {
                    val activeAlarm = uiState.activeAlarm
                    when {
                        activeAlarm != null -> {
                            AlarmRingingScreen(
                                alarm = activeAlarm,
                                onSnooze = viewModel::onSnoozeActiveAlarm,
                                onDismiss = viewModel::onDismissActiveAlarm
                            )
                        }
                        uiState.isNightstandMode -> {
                            NightstandClockScreen(
                                nextAlarm = uiState.nextAlarm,
                                nextAlarmSummary = uiState.nextAlarmSummary,
                                orientation = uiState.nightstandOrientation,
                                isBurnInProtectionEnabled = uiState.isBurnInProtectionEnabled,
                                brightness = uiState.nightstandBrightness,
                                isWhiteNoisePlaying = uiState.isWhiteNoisePlaying,
                                whiteNoiseDurationMinutes = uiState.whiteNoiseDurationMinutes,
                                onCycleOrientation = viewModel::onCycleNightstandOrientation,
                                onBrightnessChange = viewModel::onNightstandBrightnessChange,
                                onToggleWhiteNoise = viewModel::onToggleWhiteNoise,
                                onExit = viewModel::onExitNightstandMode
                            )
                        }
                        else -> {
                            AlarmListScreen(
                                uiState = uiState,
                                hasNotificationPermission = hasNotificationPermission,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onAddAlarmClick = viewModel::onAddAlarmClick,
                                onEditAlarmClick = viewModel::onEditAlarmClick,
                                onToggleAlarm = viewModel::onToggleAlarm,
                                onSaveAlarm = viewModel::onSaveAlarm,
                                onDeleteAlarm = viewModel::onDeleteAlarm,
                                onDismissEditor = viewModel::onDismissEditor,
                                onUndoDelete = viewModel::onUndoDelete,
                                onConsumeSnackbar = viewModel::onConsumeSnackbar,
                                onToggleWhiteNoise = viewModel::onToggleWhiteNoise,
                                onSelectWhiteNoiseDuration = viewModel::onSelectWhiteNoiseDuration,
                                onEnterNightstandMode = viewModel::onEnterNightstandMode,
                                onOpenSettings = viewModel::onOpenSettings,
                                onDismissSettings = viewModel::onDismissSettings,
                                onUiScaleChange = viewModel::onUiScaleChange,
                                onDefaultNightstandOrientationChange = viewModel::onDefaultNightstandOrientationChange,
                                onBurnInProtectionChange = viewModel::onBurnInProtectionChange
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleTriggerIntent(intent)
    }

    private fun handleTriggerIntent(intent: Intent?) {
        if (intent?.getBooleanExtra("open_trigger_screen", false) == true) {
            val alarmId = intent.getLongExtra(AlarmService.EXTRA_ALARM_ID, -1L)
            if (alarmId != -1L) {
                viewModel.onOpenTriggerScreen(alarmId)
            }
        }
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
