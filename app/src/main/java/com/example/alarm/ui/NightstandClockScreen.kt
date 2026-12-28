package com.example.alarm.ui

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.BatteryManager
import android.text.format.DateFormat
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.BrightnessLow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenLockLandscape
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.alarm.data.model.Alarm
import com.example.alarm.ui.theme.AlarmTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private val NightstandAmber = Color(0xFFE8B482)
private val NightstandAmberMuted = Color(0xFF9C7654)
private val NightstandDivider = Color(0xFF3A2D23)
private val NightstandControlSurface = Color(0xFF1A1512)
private val NightstandButtonSurface = Color(0xFF2B211A)
private val NightstandAlertText = Color(0xFFE58C72)
private val NightstandAlertSurface = Color(0xFF2B1814)

@Composable
fun NightstandClockScreen(
    nextAlarm: Alarm?,
    nextAlarmSummary: String?,
    orientation: NightstandOrientation,
    isBurnInProtectionEnabled: Boolean,
    brightness: Float,
    isWhiteNoisePlaying: Boolean,
    whiteNoiseDurationMinutes: Int,
    onCycleOrientation: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onToggleWhiteNoise: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
    val isInPreview = LocalInspectionMode.current

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showControls by remember { mutableStateOf(true) }
    var isCharging by remember { mutableStateOf(isInPreview.not()) }
    var batteryPercent by remember { mutableIntStateOf(if (isInPreview) 42 else -1) }

    if (!isInPreview) {
        DisposableEffect(context) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                    isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
                    batteryPercent = if (level >= 0 && scale > 0) (level * 100) / scale else -1
                }
            }
            val stickyIntent = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (stickyIntent != null) {
                receiver.onReceive(context, stickyIntent)
            }
            onDispose {
                context.unregisterReceiver(receiver)
            }
        }
    }

    val dimLevel = (0.35f + brightness * 0.65f).coerceIn(0.35f, 1.0f)

    val handleExit: () -> Unit = {
        context.findActivity()?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        onExit()
    }

    BackHandler(onBack = handleExit)

    // Keep screen on, hide system bars, and apply orientation lock while in nightstand mode.
    // Avoid clearing flags or resetting orientation mid-configuration change.
    DisposableEffect(view, orientation) {
        val activity = context.findActivity()
        val window = activity?.window
        val originalBrightness =
            window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }

        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        insetsController?.let { controller ->
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }

        activity?.requestedOrientation = when (orientation) {
            NightstandOrientation.HORIZONTAL -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            NightstandOrientation.VERTICAL -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            NightstandOrientation.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }

        onDispose {
            if (activity?.isChangingConfigurations != true) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                window?.let { win ->
                    val attrs = win.attributes
                    attrs.screenBrightness = originalBrightness
                    win.attributes = attrs
                }
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                insetsController?.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(brightness) {
        val window = context.findActivity()?.window ?: return@LaunchedEffect
        val attrs = window.attributes
        attrs.screenBrightness = brightness.coerceIn(0.02f, 1.0f)
        window.attributes = attrs
    }

    // Tick at the start of every minute
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            val millisIntoMinute = nowMillis % 60_000L
            delay((60_000L - millisIntoMinute + 50L).milliseconds)
        }
    }

    // Auto-hide controls after 5 seconds so the room stays dark
    LaunchedEffect(showControls, orientation, brightness) {
        if (showControls) {
            delay(5.seconds)
            showControls = false
        }
    }

    // Smooth 8-point OLED burn-in drift cycling across the night when enabled
    val minuteStep = ((nowMillis / 60_000L) % 8L).toInt()
    val (targetDriftX, targetDriftY) = if (!isBurnInProtectionEnabled) {
        0.dp to 0.dp
    } else if (isLandscape) {
        when (minuteStep) {
            0 -> (-18).dp to (-14).dp
            1 -> 0.dp to (-16).dp
            2 -> 18.dp to (-10).dp
            3 -> 16.dp to 8.dp
            4 -> 4.dp to 14.dp
            5 -> (-14).dp to 12.dp
            6 -> (-20).dp to 2.dp
            else -> (-8).dp to (-8).dp
        }
    } else {
        when (minuteStep) {
            0 -> (-12).dp to (-22).dp
            1 -> 4.dp to (-26).dp
            2 -> 14.dp to (-14).dp
            3 -> 12.dp to 12.dp
            4 -> (-2).dp to 24.dp
            5 -> (-14).dp to 16.dp
            6 -> (-12).dp to (-4).dp
            else -> 6.dp to 4.dp
        }
    }
    val driftX by animateDpAsState(targetValue = targetDriftX, animationSpec = tween(2500), label = "drift_x")
    val driftY by animateDpAsState(targetValue = targetDriftY, animationSpec = tween(2500), label = "drift_y")

    val date = remember(nowMillis) { Date(nowMillis) }
    val timeFormat = remember(is24Hour) {
        SimpleDateFormat(if (is24Hour) "HH:mm" else "h:mm", Locale.getDefault())
    }
    val amPmFormat = remember { SimpleDateFormat("a", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    val timeText = timeFormat.format(date)
    val amPmText = if (is24Hour) null else amPmFormat.format(date)
    val dateText = dateFormat.format(date)

    val clockColor = NightstandAmber.copy(alpha = dimLevel)
    val secondaryColor = NightstandAmberMuted.copy(alpha = (dimLevel * 0.9f).coerceAtLeast(0.28f))
    val dividerColor = NightstandDivider.copy(alpha = dimLevel.coerceAtLeast(0.4f))

    val whiteNoiseLabel = if (whiteNoiseDurationMinutes == Alarm.WHITE_NOISE_UNTIL_ALARM) {
        "White noise · Until alarm"
    } else {
        "White noise · ${formatWhiteNoiseDuration(whiteNoiseDurationMinutes)}"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { showControls = !showControls }
            .systemBarsPadding()
            .displayCutoutPadding()
    ) {
        if (isLandscape) {
            HorizontalClockContent(
                timeText = timeText,
                amPmText = amPmText,
                dateText = dateText,
                nextAlarm = nextAlarm,
                nextAlarmSummary = nextAlarmSummary,
                isWhiteNoisePlaying = isWhiteNoisePlaying,
                whiteNoiseLabel = whiteNoiseLabel,
                isCharging = isCharging,
                batteryPercent = batteryPercent,
                dimLevel = dimLevel,
                clockColor = clockColor,
                secondaryColor = secondaryColor,
                dividerColor = dividerColor,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = if (showControls) 56.dp else 0.dp)
                    .offset { IntOffset(driftX.roundToPx(), driftY.roundToPx()) }
            )
        } else {
            PortraitClockContent(
                timeText = timeText,
                amPmText = amPmText,
                dateText = dateText,
                nextAlarm = nextAlarm,
                nextAlarmSummary = nextAlarmSummary,
                isWhiteNoisePlaying = isWhiteNoisePlaying,
                whiteNoiseLabel = whiteNoiseLabel,
                isCharging = isCharging,
                batteryPercent = batteryPercent,
                dimLevel = dimLevel,
                clockColor = clockColor,
                secondaryColor = secondaryColor,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset { IntOffset(driftX.roundToPx(), driftY.roundToPx()) }
            )
        }

        // Top-right action buttons: Orientation lock toggle + Exit (auto-hides on idle)
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 20.dp, vertical = if (isLandscape) 12.dp else 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onCycleOrientation,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (orientation != NightstandOrientation.AUTO) {
                            NightstandAmber.copy(alpha = 0.22f)
                        } else {
                            NightstandControlSurface
                        },
                        contentColor = NightstandAmber
                    )
                ) {
                    Icon(
                        imageVector = when (orientation) {
                            NightstandOrientation.HORIZONTAL -> Icons.Rounded.ScreenLockLandscape
                            NightstandOrientation.VERTICAL -> Icons.Rounded.ScreenLockPortrait
                            NightstandOrientation.AUTO -> Icons.Rounded.ScreenRotation
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = orientation.shortLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                IconButton(
                    onClick = handleExit,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = NightstandControlSurface,
                        contentColor = NightstandAmber
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Exit nightstand mode"
                    )
                }
            }
        }

        // Bottom controls bar (auto-hides on idle)
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    horizontal = if (isLandscape) 32.dp else 24.dp,
                    vertical = if (isLandscape) 12.dp else 28.dp
                )
        ) {
            val whiteNoiseColors = ButtonDefaults.filledTonalButtonColors(
                containerColor = NightstandButtonSurface,
                contentColor = NightstandAmber
            )
            val sliderColors = SliderDefaults.colors(
                thumbColor = NightstandAmber,
                activeTrackColor = NightstandAmber,
                inactiveTrackColor = NightstandAmberMuted.copy(alpha = 0.35f)
            )

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = NightstandControlSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BrightnessLow,
                            contentDescription = "Brightness",
                            tint = NightstandAmberMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Slider(
                            value = brightness,
                            onValueChange = onBrightnessChange,
                            valueRange = 0.02f..1.0f,
                            colors = sliderColors,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = onToggleWhiteNoise,
                            shape = RoundedCornerShape(20.dp),
                            colors = whiteNoiseColors
                        ) {
                            Icon(
                                imageVector = if (isWhiteNoisePlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isWhiteNoisePlaying) "Stop noise" else "White noise")
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BrightnessLow,
                                contentDescription = "Brightness",
                                tint = NightstandAmberMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Slider(
                                value = brightness,
                                onValueChange = onBrightnessChange,
                                valueRange = 0.02f..1.0f,
                                colors = sliderColors,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = onToggleWhiteNoise,
                                shape = RoundedCornerShape(20.dp),
                                colors = whiteNoiseColors
                            ) {
                                Icon(
                                    imageVector = if (isWhiteNoisePlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isWhiteNoisePlaying) "Stop noise" else "White noise")
                            }

                            Text(
                                text = "Tap screen to dim",
                                style = MaterialTheme.typography.labelSmall,
                                color = NightstandAmberMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HorizontalClockContent(
    timeText: String,
    amPmText: String?,
    dateText: String,
    nextAlarm: Alarm?,
    nextAlarmSummary: String?,
    isWhiteNoisePlaying: Boolean,
    whiteNoiseLabel: String,
    isCharging: Boolean,
    batteryPercent: Int,
    dimLevel: Float,
    clockColor: Color,
    secondaryColor: Color,
    dividerColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        // Left: oversized bedside clock
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 132.sp,
                    lineHeight = 136.sp,
                    fontWeight = FontWeight.Thin,
                    fontFeatureSettings = "tnum"
                ),
                color = clockColor,
                maxLines = 1
            )
            if (amPmText != null) {
                Text(
                    text = amPmText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Light
                    ),
                    color = secondaryColor,
                    modifier = Modifier.padding(bottom = 22.dp)
                )
            }
        }

        // Subtle vertical separator
        Box(
            modifier = Modifier
                .padding(horizontal = 36.dp)
                .width(1.dp)
                .height(112.dp)
                .background(dividerColor)
        )

        // Right: date, next alarm, sleep noise & charging alert
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = dateText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Light
                ),
                color = clockColor.copy(alpha = (clockColor.alpha * 0.9f).coerceAtLeast(0.3f)),
                letterSpacing = 0.5.sp,
                maxLines = 1
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Alarm,
                    contentDescription = null,
                    tint = secondaryColor,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = nextAlarm?.formattedTime ?: "No alarm set",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = secondaryColor,
                        maxLines = 1
                    )
                    if (nextAlarm != null && nextAlarmSummary != null) {
                        Text(
                            text = nextAlarmSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryColor.copy(alpha = (secondaryColor.alpha * 0.85f).coerceAtLeast(0.25f)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isWhiteNoisePlaying) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = secondaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = whiteNoiseLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryColor,
                        maxLines = 1
                    )
                }
            }

            if (!isCharging) {
                NotChargingAlertPill(batteryPercent = batteryPercent, dimLevel = dimLevel)
            }
        }
    }
}

@Composable
private fun PortraitClockContent(
    timeText: String,
    amPmText: String?,
    dateText: String,
    nextAlarm: Alarm?,
    nextAlarmSummary: String?,
    isWhiteNoisePlaying: Boolean,
    whiteNoiseLabel: String,
    isCharging: Boolean,
    batteryPercent: Int,
    dimLevel: Float,
    clockColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = dateText,
            style = MaterialTheme.typography.titleMedium,
            color = secondaryColor,
            letterSpacing = 1.sp
        )

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 88.sp,
                    lineHeight = 92.sp,
                    fontWeight = FontWeight.Thin,
                    fontFeatureSettings = "tnum"
                ),
                color = clockColor
            )
            if (amPmText != null) {
                Text(
                    text = amPmText,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Light
                    ),
                    color = secondaryColor,
                    modifier = Modifier.padding(bottom = 14.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = secondaryColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (nextAlarm != null) {
                    val suffix = if (nextAlarmSummary != null) " · $nextAlarmSummary" else ""
                    "${nextAlarm.formattedTime}$suffix"
                } else {
                    "No alarm set"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = secondaryColor
            )
        }

        if (isWhiteNoisePlaying) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = secondaryColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = whiteNoiseLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryColor
                )
            }
        }

        if (!isCharging) {
            NotChargingAlertPill(
                batteryPercent = batteryPercent,
                dimLevel = dimLevel,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun NotChargingAlertPill(
    batteryPercent: Int,
    dimLevel: Float,
    modifier: Modifier = Modifier
) {
    val alertAlpha = dimLevel.coerceAtLeast(0.45f)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = NightstandAlertSurface.copy(alpha = alertAlpha),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.BatteryAlert,
                contentDescription = null,
                tint = NightstandAlertText.copy(alpha = alertAlpha),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (batteryPercent >= 0) "Not charging · $batteryPercent%" else "Not charging",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = NightstandAlertText.copy(alpha = alertAlpha),
                maxLines = 1
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Preview(
    name = "Nightstand Horizontal",
    device = "spec:width=891dp,height=411dp,dpi=420"
)
@Composable
private fun NightstandClockHorizontalPreview() {
    AlarmTheme(darkTheme = true) {
        NightstandClockScreen(
            nextAlarm = Alarm(hour = 6, minute = 30, label = "Wake up"),
            nextAlarmSummary = "Alarm in 7 h 12 m",
            orientation = NightstandOrientation.HORIZONTAL,
            isBurnInProtectionEnabled = true,
            brightness = 0.22f,
            isWhiteNoisePlaying = true,
            whiteNoiseDurationMinutes = Alarm.WHITE_NOISE_UNTIL_ALARM,
            onCycleOrientation = {},
            onBrightnessChange = {},
            onToggleWhiteNoise = {},
            onExit = {}
        )
    }
}

@Preview(name = "Nightstand Portrait")
@Composable
private fun NightstandClockPortraitPreview() {
    AlarmTheme(darkTheme = true) {
        NightstandClockScreen(
            nextAlarm = Alarm(hour = 6, minute = 30, label = "Wake up"),
            nextAlarmSummary = "Alarm in 7 h 12 m",
            orientation = NightstandOrientation.AUTO,
            isBurnInProtectionEnabled = true,
            brightness = 0.22f,
            isWhiteNoisePlaying = true,
            whiteNoiseDurationMinutes = Alarm.WHITE_NOISE_UNTIL_ALARM,
            onCycleOrientation = {},
            onBrightnessChange = {},
            onToggleWhiteNoise = {},
            onExit = {}
        )
    }
}
