package com.example.alarm.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.data.model.Alarm
import com.example.alarm.ui.theme.AlarmTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    uiState: AlarmUiState,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onAddAlarmClick: () -> Unit,
    onEditAlarmClick: (Alarm) -> Unit,
    onToggleAlarm: (Alarm, Boolean) -> Unit,
    onSaveAlarm: (Alarm) -> Unit,
    onDeleteAlarm: (Alarm) -> Unit,
    onDismissEditor: () -> Unit,
    onUndoDelete: () -> Unit,
    onConsumeSnackbar: () -> Unit,
    onToggleWhiteNoise: () -> Unit,
    onSelectWhiteNoiseDuration: (Int) -> Unit,
    onEnterNightstandMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissSettings: () -> Unit,
    onUiScaleChange: (Float) -> Unit,
    onDefaultNightstandOrientationChange: (NightstandOrientation) -> Unit,
    onBurnInProtectionChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    LaunchedEffect(uiState.snackbarMessage, uiState.lastDeletedAlarm) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        val actionLabel = if (uiState.lastDeletedAlarm != null) "Undo" else null
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && actionLabel != null) {
            onUndoDelete()
        } else {
            onConsumeSnackbar()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Alarms",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = uiState.nextAlarmSummary ?: "No upcoming alarms",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (uiState.nextAlarmSummary != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onEnterNightstandMode) {
                        Icon(
                            imageVector = Icons.Rounded.Bedtime,
                            contentDescription = "Nightstand mode"
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings"
                        )
                    }
                },
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddAlarmClick,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add alarm"
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!hasNotificationPermission) {
                item(key = "notification_banner") {
                    NotificationPermissionBanner(onAllowClick = onRequestNotificationPermission)
                }
            }

            if (uiState.alarms.isEmpty()) {
                item(key = "empty_state") {
                    EmptyAlarmsState(onAddAlarmClick = onAddAlarmClick)
                }
            } else {
                items(items = uiState.alarms, key = { it.id }) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        onClick = { onEditAlarmClick(alarm) },
                        onToggle = { enabled -> onToggleAlarm(alarm, enabled) }
                    )
                }
            }

            item(key = "white_noise_card") {
                Spacer(modifier = Modifier.height(4.dp))
                WhiteNoiseCard(
                    isPlaying = uiState.isWhiteNoisePlaying,
                    selectedDurationMinutes = uiState.whiteNoiseDurationMinutes,
                    onTogglePlay = onToggleWhiteNoise,
                    onSelectDuration = onSelectWhiteNoiseDuration
                )
            }
        }
    }

    val editingAlarm = uiState.editingAlarm
    if (editingAlarm != null) {
        AlarmEditorSheet(
            initialAlarm = editingAlarm,
            onDismiss = onDismissEditor,
            onSave = onSaveAlarm,
            onDelete = onDeleteAlarm
        )
    }

    if (uiState.isSettingsOpen) {
        SettingsSheet(
            uiScale = uiState.uiScale,
            defaultNightstandOrientation = uiState.defaultNightstandOrientation,
            isBurnInProtectionEnabled = uiState.isBurnInProtectionEnabled,
            onUiScaleChange = onUiScaleChange,
            onDefaultNightstandOrientationChange = onDefaultNightstandOrientationChange,
            onBurnInProtectionChange = onBurnInProtectionChange,
            onDismiss = onDismissSettings
        )
    }
}

@Composable
private fun NotificationPermissionBanner(onAllowClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Notifications are off",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    text = "Allow notifications so ringing alarms show on screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                )
            }
            TextButton(
                onClick = onAllowClick,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Text(
                    text = "Allow",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: Alarm,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (alarm.isEnabled) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "alarm_card_color"
    )
    val contentAlpha = if (alarm.isEnabled) 1f else 0.55f
    val timeParts = alarm.formattedTime.split(" ")
    val timeDigits = timeParts.firstOrNull() ?: alarm.formattedTime
    val amPm = timeParts.getOrNull(1)

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
                    .alpha(contentAlpha),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = timeDigits,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Light,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (amPm != null) {
                        Text(
                            text = amPm,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (alarm.label.isNotBlank()) {
                        Text(
                            text = alarm.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "·",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = alarm.daysFormatted,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (alarm.isEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlarmMetaChip(
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        label = formatFadeDuration(alarm.fadeDurationSeconds)
                    )
                    if (alarm.isVibrateEnabled) {
                        AlarmMetaChip(
                            icon = Icons.Rounded.Vibration,
                            label = "Vibrate"
                        )
                    }
                    if (alarm.whiteNoiseEnabled) {
                        AlarmMetaChip(
                            icon = Icons.Rounded.GraphicEq,
                            label = formatWhiteNoiseDuration(alarm.whiteNoiseDurationMinutes)
                        )
                    }
                }
            }

            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = onToggle
            )
        }
    }
}

@Composable
private fun AlarmMetaChip(icon: ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WhiteNoiseCard(
    isPlaying: Boolean,
    selectedDurationMinutes: Int,
    onTogglePlay: () -> Unit,
    onSelectDuration: (Int) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (isPlaying) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Column {
                        Text(
                            text = "White noise",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isPlaying) {
                                if (selectedDurationMinutes == Alarm.WHITE_NOISE_UNTIL_ALARM) {
                                    "Playing · Until alarm"
                                } else {
                                    "Playing · ${formatWhiteNoiseDuration(selectedDurationMinutes)} timer"
                                }
                            } else {
                                if (selectedDurationMinutes == Alarm.WHITE_NOISE_UNTIL_ALARM) {
                                    "Sleep timer · Until alarm"
                                } else {
                                    "Sleep timer · ${formatWhiteNoiseDuration(selectedDurationMinutes)}"
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalIconButton(onClick = onTogglePlay) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Stop white noise" else "Play white noise"
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WhiteNoiseTimerOptions.forEach { minutes ->
                    FilterChip(
                        selected = selectedDurationMinutes == minutes,
                        onClick = { onSelectDuration(minutes) },
                        label = { Text(formatWhiteNoiseDuration(minutes)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyAlarmsState(onAddAlarmClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(72.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AlarmAdd,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
        }
        Text(
            text = "No alarms yet",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "Set a gentle fade-in alarm or start white noise for sleep.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Button(onClick = onAddAlarmClick) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add alarm")
        }
    }
}

@Preview(name = "Alarms List Dark")
@Composable
private fun AlarmListDarkPreview() {
    AlarmTheme(darkTheme = true) {
        AlarmListScreen(
            uiState = AlarmUiState(
                alarms = listOf(
                    Alarm(
                        id = 1,
                        hour = 6,
                        minute = 30,
                        daysOfWeek = setOf(1, 2, 3, 4, 5),
                        label = "Work",
                        isEnabled = true,
                        fadeDurationSeconds = 90,
                        whiteNoiseEnabled = true,
                        whiteNoiseDurationMinutes = 60
                    ),
                    Alarm(
                        id = 2,
                        hour = 8,
                        minute = 0,
                        daysOfWeek = setOf(6, 7),
                        label = "Weekend",
                        isEnabled = false,
                        fadeDurationSeconds = 60
                    )
                ),
                nextAlarmSummary = "Alarm in 7 h 42 m"
            ),
            hasNotificationPermission = true,
            onRequestNotificationPermission = {},
            onAddAlarmClick = {},
            onEditAlarmClick = {},
            onToggleAlarm = { _, _ -> },
            onSaveAlarm = {},
            onDeleteAlarm = {},
            onDismissEditor = {},
            onUndoDelete = {},
            onConsumeSnackbar = {},
            onToggleWhiteNoise = {},
            onSelectWhiteNoiseDuration = {},
            onEnterNightstandMode = {},
            onOpenSettings = {},
            onDismissSettings = {},
            onUiScaleChange = {},
            onDefaultNightstandOrientationChange = {},
            onBurnInProtectionChange = {}
        )
    }
}

@Preview(name = "Alarms Empty Light")
@Composable
private fun AlarmListEmptyPreview() {
    AlarmTheme(darkTheme = false) {
        AlarmListScreen(
            uiState = AlarmUiState(),
            hasNotificationPermission = false,
            onRequestNotificationPermission = {},
            onAddAlarmClick = {},
            onEditAlarmClick = {},
            onToggleAlarm = { _, _ -> },
            onSaveAlarm = {},
            onDeleteAlarm = {},
            onDismissEditor = {},
            onUndoDelete = {},
            onConsumeSnackbar = {},
            onToggleWhiteNoise = {},
            onSelectWhiteNoiseDuration = {},
            onEnterNightstandMode = {},
            onOpenSettings = {},
            onDismissSettings = {},
            onUiScaleChange = {},
            onDefaultNightstandOrientationChange = {},
            onBurnInProtectionChange = {}
        )
    }
}
