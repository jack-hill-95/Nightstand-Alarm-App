package com.example.alarm.ui

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.alarm.data.model.Alarm
import com.example.alarm.ui.theme.AlarmTheme
import kotlin.math.roundToInt

private val DayItems = listOf(
    1 to "M" to "Monday",
    2 to "T" to "Tuesday",
    3 to "W" to "Wednesday",
    4 to "T" to "Thursday",
    5 to "F" to "Friday",
    6 to "S" to "Saturday",
    7 to "S" to "Sunday"
)

private val SnoozeOptions = listOf(5, 10, 15, 20)
internal val WhiteNoiseTimerOptions = listOf(60, 120, 180, Alarm.WHITE_NOISE_UNTIL_ALARM)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorSheet(
    initialAlarm: Alarm,
    onDismiss: () -> Unit,
    onSave: (Alarm) -> Unit,
    onDelete: (Alarm) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        AlarmEditorContent(
            initialAlarm = initialAlarm,
            onCancel = onDismiss,
            onSave = onSave,
            onDelete = onDelete
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AlarmEditorContent(
    initialAlarm: Alarm,
    onCancel: () -> Unit,
    onSave: (Alarm) -> Unit,
    onDelete: (Alarm) -> Unit
) {
    val context = LocalContext.current
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    val timePickerState = rememberTimePickerState(
        initialHour = initialAlarm.hour,
        initialMinute = initialAlarm.minute,
        is24Hour = is24Hour
    )
    var useKeyboardInput by remember { mutableStateOf(false) }
    var label by remember(initialAlarm) { mutableStateOf(initialAlarm.label) }
    var selectedDays by remember(initialAlarm) { mutableStateOf(initialAlarm.daysOfWeek) }
    var fadeDurationSeconds by remember(initialAlarm) {
        mutableIntStateOf(initialAlarm.fadeDurationSeconds.coerceIn(30, 300))
    }
    var targetVolume by remember(initialAlarm) {
        mutableFloatStateOf(initialAlarm.targetVolume.coerceIn(0.1f, 1.0f))
    }
    var isVibrateEnabled by remember(initialAlarm) { mutableStateOf(initialAlarm.isVibrateEnabled) }
    var snoozeDurationMinutes by remember(initialAlarm) {
        mutableIntStateOf(initialAlarm.snoozeDurationMinutes)
    }
    var whiteNoiseEnabled by remember(initialAlarm) { mutableStateOf(initialAlarm.whiteNoiseEnabled) }
    var whiteNoiseDurationMinutes by remember(initialAlarm) {
        mutableIntStateOf(initialAlarm.whiteNoiseDurationMinutes)
    }

    val isNewAlarm = initialAlarm.id == 0L
    val daysSummary = remember(selectedDays) {
        Alarm(daysOfWeek = selectedDays).daysFormatted
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onCancel) {
                Text("Cancel")
            }
            Text(
                text = if (isNewAlarm) "New alarm" else "Edit alarm",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Button(
                onClick = {
                    onSave(
                        initialAlarm.copy(
                            hour = timePickerState.hour,
                            minute = timePickerState.minute,
                            daysOfWeek = selectedDays,
                            label = label.trim(),
                            fadeDurationSeconds = fadeDurationSeconds,
                            targetVolume = targetVolume,
                            isVibrateEnabled = isVibrateEnabled,
                            snoozeDurationMinutes = snoozeDurationMinutes,
                            whiteNoiseEnabled = whiteNoiseEnabled,
                            whiteNoiseDurationMinutes = whiteNoiseDurationMinutes
                        )
                    )
                }
            ) {
                Text("Save")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Time picker card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 12.dp, start = 12.dp, end = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (useKeyboardInput) {
                        TimeInput(state = timePickerState)
                    } else {
                        TimePicker(state = timePickerState)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedVisibility(visible = timePickerState.hour >= 12) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (timePickerState.hour < 17) {
                                            "PM alarm · afternoon"
                                        } else {
                                            "PM alarm · evening"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }

                        if (timePickerState.hour < 12) {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                            Icon(
                                imageVector = if (useKeyboardInput) Icons.Rounded.Schedule else Icons.Rounded.Keyboard,
                                contentDescription = if (useKeyboardInput) "Switch to clock dial" else "Switch to text input"
                            )
                        }
                    }
                }
            }

            // Label field
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label") },
                placeholder = { Text("Alarm") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Repeat days card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Repeat",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = daysSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        DayItems.forEach { (pair, fullName) ->
                            val (isoDay, shortLabel) = pair
                            val isSelected = selectedDays.contains(isoDay)
                            DayToggleCircle(
                                label = shortLabel,
                                contentDescription = fullName,
                                isSelected = isSelected,
                                onClick = {
                                    selectedDays = if (isSelected) {
                                        selectedDays - isoDay
                                    } else {
                                        selectedDays + isoDay
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Sound, vibration, fade & snooze card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Vibration toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Vibration",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Vibrate when alarm rings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isVibrateEnabled,
                            onCheckedChange = { isVibrateEnabled = it }
                        )
                    }

                    // Fade duration slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Gradual fade-in",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = formatFadeDuration(fadeDurationSeconds),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = fadeDurationSeconds.toFloat(),
                            onValueChange = { raw ->
                                fadeDurationSeconds = ((raw / 30f).roundToInt() * 30).coerceIn(30, 300)
                            },
                            valueRange = 30f..300f,
                            steps = 8
                        )
                    }

                    // Target volume slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Alarm volume",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${(targetVolume * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = targetVolume,
                            onValueChange = { targetVolume = it },
                            valueRange = 0.1f..1.0f
                        )
                    }

                    // Snooze duration chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Snooze duration",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SnoozeOptions.forEach { minutes ->
                                FilterChip(
                                    selected = snoozeDurationMinutes == minutes,
                                    onClick = { snoozeDurationMinutes = minutes },
                                    label = { Text("$minutes min") }
                                )
                            }
                        }
                    }
                }
            }

            // White noise card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "White noise with alarm",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Blend gentle background noise on wake",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = whiteNoiseEnabled,
                            onCheckedChange = { whiteNoiseEnabled = it }
                        )
                    }

                    AnimatedVisibility(visible = whiteNoiseEnabled) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WhiteNoiseTimerOptions.forEach { minutes ->
                                FilterChip(
                                    selected = whiteNoiseDurationMinutes == minutes,
                                    onClick = { whiteNoiseDurationMinutes = minutes },
                                    label = { Text(formatWhiteNoiseDuration(minutes)) }
                                )
                            }
                        }
                    }
                }
            }

            if (!isNewAlarm) {
                TextButton(
                    onClick = { onDelete(initialAlarm) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Delete alarm",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun DayToggleCircle(
    label: String,
    contentDescription: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .semantics {
                this.contentDescription = contentDescription
                this.selected = isSelected
            }
            .clickable(role = Role.Checkbox, onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = contentColor
        )
    }
}

internal fun formatFadeDuration(seconds: Int): String {
    val minutes = seconds / 60
    val remaining = seconds % 60
    return when {
        minutes > 0 && remaining > 0 -> "${minutes}m ${remaining}s"
        minutes > 0 -> "${minutes}m"
        else -> "${seconds}s"
    }
}

internal fun formatWhiteNoiseDuration(minutes: Int): String {
    return when {
        minutes == Alarm.WHITE_NOISE_UNTIL_ALARM -> "Until alarm"
        minutes % 60 == 0 -> "${minutes / 60}h"
        else -> "${minutes}m"
    }
}

@Preview(name = "Editor Content Light")
@Composable
private fun AlarmEditorContentPreview() {
    AlarmTheme(darkTheme = false) {
        Surface {
            AlarmEditorContent(
                initialAlarm = Alarm(
                    id = 1,
                    hour = 19,
                    minute = 30,
                    daysOfWeek = setOf(1, 2, 3, 4, 5),
                    label = "Evening run",
                    whiteNoiseEnabled = true
                ),
                onCancel = {},
                onSave = {},
                onDelete = {}
            )
        }
    }
}
