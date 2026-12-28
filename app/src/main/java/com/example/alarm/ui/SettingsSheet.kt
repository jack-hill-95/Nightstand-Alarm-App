package com.example.alarm.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.alarm.ui.theme.AlarmTheme
import kotlin.math.abs
import kotlin.math.roundToInt

private val UiScalePresets = listOf(0.85f, 1.0f, 1.15f, 1.25f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    uiScale: Float,
    defaultNightstandOrientation: NightstandOrientation,
    isBurnInProtectionEnabled: Boolean,
    onUiScaleChange: (Float) -> Unit,
    onDefaultNightstandOrientationChange: (NightstandOrientation) -> Unit,
    onBurnInProtectionChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        SettingsSheetContent(
            uiScale = uiScale,
            defaultNightstandOrientation = defaultNightstandOrientation,
            isBurnInProtectionEnabled = isBurnInProtectionEnabled,
            onUiScaleChange = onUiScaleChange,
            onDefaultNightstandOrientationChange = onDefaultNightstandOrientationChange,
            onBurnInProtectionChange = onBurnInProtectionChange,
            onDone = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SettingsSheetContent(
    uiScale: Float,
    defaultNightstandOrientation: NightstandOrientation,
    isBurnInProtectionEnabled: Boolean,
    onUiScaleChange: (Float) -> Unit,
    onDefaultNightstandOrientationChange: (NightstandOrientation) -> Unit,
    onBurnInProtectionChange: (Boolean) -> Unit,
    onDone: () -> Unit
) {
    // Track slider value locally so dragging stays smooth; commit on release to avoid jitter.
    var sliderScale by remember { mutableFloatStateOf(uiScale) }
    LaunchedEffect(uiScale) {
        sliderScale = uiScale
    }

    val sliderPercent = (sliderScale * 100).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            TextButton(onClick = onDone) {
                Text("Done")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // UI scale section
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
                                text = "UI scale",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Applies when you release the slider",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (abs(uiScale - 1.0f) > 0.01f) {
                                TextButton(onClick = { onUiScaleChange(1.0f) }) {
                                    Text("Reset")
                                }
                            }
                            Text(
                                text = "$sliderPercent%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Slider(
                        value = sliderScale,
                        onValueChange = { raw ->
                            sliderScale = ((raw * 20f).roundToInt() / 20f)
                                .coerceIn(AlarmViewModel.MIN_UI_SCALE, AlarmViewModel.MAX_UI_SCALE)
                        },
                        onValueChangeFinished = {
                            onUiScaleChange(sliderScale)
                        },
                        valueRange = AlarmViewModel.MIN_UI_SCALE..AlarmViewModel.MAX_UI_SCALE,
                        steps = 7
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiScalePresets.forEach { preset ->
                            val presetPercent = (preset * 100).roundToInt()
                            FilterChip(
                                selected = abs(uiScale - preset) < 0.01f,
                                onClick = {
                                    sliderScale = preset
                                    onUiScaleChange(preset)
                                },
                                label = { Text("$presetPercent%") }
                            )
                        }
                    }
                }
            }

            // Default nightstand orientation section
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
                    Column {
                        Text(
                            text = "Default nightstand orientation",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Used whenever nightstand mode opens",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NightstandOrientation.entries.forEach { option ->
                            OrientationOptionRow(
                                option = option,
                                selected = option == defaultNightstandOrientation,
                                onClick = { onDefaultNightstandOrientationChange(option) }
                            )
                        }
                    }
                }
            }

            // Burn-in protection toggle section
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = "Burn-in protection",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Gently shifts the nightstand clock each minute to protect OLED displays",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isBurnInProtectionEnabled,
                        onCheckedChange = onBurnInProtectionChange
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun OrientationOptionRow(
    option: NightstandOrientation,
    selected: Boolean,
    onClick: () -> Unit
) {
    val icon = when (option) {
        NightstandOrientation.HORIZONTAL -> Icons.Rounded.StayCurrentLandscape
        NightstandOrientation.VERTICAL -> Icons.Rounded.StayCurrentPortrait
        NightstandOrientation.AUTO -> Icons.Rounded.ScreenRotation
    }

    val containerColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val border = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    } else {
        null
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = border,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
                Text(
                    text = option.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            RadioButton(
                selected = selected,
                onClick = null
            )
        }
    }
}

@Preview(name = "Settings Sheet Dark")
@Composable
private fun SettingsSheetDarkPreview() {
    AlarmTheme(darkTheme = true) {
        Surface {
            SettingsSheetContent(
                uiScale = 1.15f,
                defaultNightstandOrientation = NightstandOrientation.HORIZONTAL,
                isBurnInProtectionEnabled = true,
                onUiScaleChange = {},
                onDefaultNightstandOrientationChange = {},
                onBurnInProtectionChange = {},
                onDone = {}
            )
        }
    }
}
