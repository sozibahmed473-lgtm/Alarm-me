package com.alarmme.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alarmme.app.alarm.AlarmScheduler
import com.alarmme.app.data.AlarmPrefs
import com.alarmme.app.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onPickCustomAudio: () -> Unit
) {
    val context = LocalContext.current
    val state by AlarmPrefs.state.collectAsState()

    var selectedHours by remember { mutableIntStateOf(((state.intervalMillis / 1000L) / 3600).toInt()) }
    var selectedMinutes by remember { mutableIntStateOf((((state.intervalMillis / 1000L) % 3600) / 60).toInt()) }
    var selectedSeconds by remember { mutableIntStateOf(((state.intervalMillis / 1000L) % 60).toInt()) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    // Live countdown ticker
    var remainingMillis by remember { mutableLongStateOf(state.intervalMillis) }
    LaunchedEffect(state.isRunning, state.isPaused, state.nextTriggerAtMillis, state.remainingMillisWhenPaused, selectedHours, selectedMinutes, selectedSeconds) {
        if (!state.isRunning) {
            val total = (selectedHours * 3600L + selectedMinutes * 60L + selectedSeconds) * 1000L
            remainingMillis = total
        } else if (state.isPaused) {
            remainingMillis = state.remainingMillisWhenPaused
        } else {
            while (true) {
                val left = (state.nextTriggerAtMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                remainingMillis = left
                delay(150L)
            }
        }
    }

    val currentIntervalMs = if (state.isRunning) {
        state.intervalMillis
    } else {
        (selectedHours * 3600L + selectedMinutes * 60L + selectedSeconds) * 1000L
    }

    val progress = if (currentIntervalMs > 0L) {
        (remainingMillis.toFloat() / currentIntervalMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Scaffold(
        containerColor = AmoledBlack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Alarm me",
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (state.isRunning && !state.isPaused) "Auto-repeat loop active"
                        else if (state.isPaused) "Loop paused"
                        else "Set your repeat interval",
                        color = if (state.isRunning && !state.isPaused) EmeraldGlow else TextMuted,
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(DarkCharcoal)
                        .border(1.dp, CardBorderEmerald, CircleShape)
                        .clickable { showSettingsSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Sound & Permissions",
                        tint = EmeraldGlow
                    )
                }
            }

            // Circular Emerald Glow Countdown Ring
            Box(
                modifier = Modifier.size(265.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    // Subtle outer emerald glow halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                EmeraldPrimary.copy(alpha = if (state.isRunning && !state.isPaused) 0.22f else 0.10f),
                                Color.Transparent
                            )
                        )
                    )
                    // Track circle
                    drawArc(
                        color = DarkCharcoal,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                    // Active emerald progress arc
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(EmeraldPrimary, EmeraldGlow, EmeraldPrimary)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatDuration(remainingMillis),
                        color = TextPrimary,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    if (state.isRunning && !state.isPaused) {
                        val sdf = remember { SimpleDateFormat("hh:mm:ss a", Locale.getDefault()) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(DarkCharcoal)
                                .border(1.dp, CardBorderEmerald, RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = EmeraldGlow,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = sdf.format(Date(state.nextTriggerAtMillis)),
                                color = EmeraldGlow,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        Text(
                            text = if (state.isPaused) "PAUSED" else "REPEATS CONTINUOUSLY",
                            color = TextMuted,
                            fontSize = 12.sp,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            }

            // Quick Select Chips + Scroll Wheel Picker (Hidden or locked smoothly when running)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val quickPresets = listOf(
                    "5m" to 5 * 60L,
                    "15m" to 15 * 60L,
                    "30m" to 30 * 60L,
                    "1h" to 60 * 60L
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    quickPresets.forEach { (label, secs) ->
                        val isSelected = !state.isRunning &&
                            (selectedHours * 3600L + selectedMinutes * 60L + selectedSeconds) == secs
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clickable(enabled = !state.isRunning) {
                                    selectedHours = (secs / 3600).toInt()
                                    selectedMinutes = ((secs % 3600) / 60).toInt()
                                    selectedSeconds = (secs % 60).toInt()
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) EmeraldPrimary.copy(alpha = 0.22f) else DarkCharcoal,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) EmeraldPrimary else CardBorderEmerald
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    color = if (isSelected) EmeraldGlow else TextPrimary.copy(alpha = if (state.isRunning) 0.4f else 0.9f),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Custom Scroll Wheel Time Selector Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = DarkCharcoal,
                    border = BorderStroke(1.dp, CardBorderEmerald)
                ) {
                    if (state.isRunning) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp, horizontal = 20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Repeat Interval", color = TextMuted, fontSize = 12.sp)
                                Text(
                                    text = "Every ${formatDuration(state.intervalMillis)}",
                                    color = TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "Reset to edit",
                                color = EmeraldGlow,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WheelNumberPicker(
                                label = "HR",
                                range = 0..23,
                                selected = selectedHours,
                                onValueChange = { selectedHours = it }
                            )
                            Text(":", color = EmeraldPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            WheelNumberPicker(
                                label = "MIN",
                                range = 0..59,
                                selected = selectedMinutes,
                                onValueChange = { selectedMinutes = it }
                            )
                            Text(":", color = EmeraldPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                            WheelNumberPicker(
                                label = "SEC",
                                range = 0..59,
                                selected = selectedSeconds,
                                onValueChange = { selectedSeconds = it }
                            )
                        }
                    }
                }
            }

            // Bottom Control Bar: Reset | Large Start/Pause Pill | Sound
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Reset / Stop Loop Button
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(DarkCharcoal)
                        .border(1.dp, if (state.isRunning) SoftCoralRed.copy(alpha = 0.6f) else CardBorderEmerald, CircleShape)
                        .clickable {
                            if (state.isRunning) {
                                AlarmScheduler.stopLoop(context)
                            } else {
                                selectedHours = 0
                                selectedMinutes = 15
                                selectedSeconds = 0
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isRunning) Icons.Rounded.Stop else Icons.Rounded.Refresh,
                        contentDescription = "Reset or Stop",
                        tint = if (state.isRunning) SoftCoralRed else TextMuted
                    )
                }

                // Main Start / Pause / Resume Pill Button
                Button(
                    onClick = {
                        when {
                            !state.isRunning -> {
                                val totalMs = (selectedHours * 3600L + selectedMinutes * 60L + selectedSeconds) * 1000L
                                if (totalMs > 0L) {
                                    AlarmScheduler.startNewLoop(context, totalMs)
                                }
                            }
                            state.isPaused -> AlarmScheduler.resumeLoop(context)
                            else -> AlarmScheduler.pauseLoop(context)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                        .height(60.dp),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isRunning && !state.isPaused) DarkCharcoal else EmeraldPrimary,
                        contentColor = if (state.isRunning && !state.isPaused) EmeraldGlow else Color(0xFF002116)
                    ),
                    border = if (state.isRunning && !state.isPaused) BorderStroke(1.5.dp, EmeraldPrimary) else null
                ) {
                    Icon(
                        imageVector = if (state.isRunning && !state.isPaused) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            !state.isRunning -> "Start Loop"
                            state.isPaused -> "Resume"
                            else -> "Pause"
                        },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Quick Sound Picker Button
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(DarkCharcoal)
                        .border(1.dp, CardBorderEmerald, CircleShape)
                        .clickable { showSettingsSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = "Sound Settings",
                        tint = EmeraldGlow
                    )
                }
            }
        }
    }

    // Sound & Background Permission Bottom Sheet
    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = DarkCharcoal,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Sound & Reliability Settings",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                // Custom Ringtone Selector
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPickCustomAudio() },
                    shape = RoundedCornerShape(16.dp),
                    color = AmoledBlack,
                    border = BorderStroke(1.dp, CardBorderEmerald)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = EmeraldGlow)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Alarm Ringtone", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text(
                                    text = state.customSoundName,
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text("Change", color = EmeraldPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }

                // Vibration Toggle
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = AmoledBlack,
                    border = BorderStroke(1.dp, CardBorderEmerald)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, tint = EmeraldGlow)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Strong Vibration", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text("Vibrate continuously while ringing", color = TextMuted, fontSize = 12.sp)
                            }
                        }
                        Switch(
                            checked = state.vibrationEnabled,
                            onCheckedChange = { enabled ->
                                AlarmPrefs.update(context) { it.copy(vibrationEnabled = enabled) }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AmoledBlack,
                                checkedTrackColor = EmeraldPrimary
                            )
                        )
                    }
                }

                // One-Tap Battery Optimization Exemption
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            try {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = AmoledBlack,
                    border = BorderStroke(1.dp, CardBorderEmerald)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = EmeraldGlow)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Disable Battery Optimization", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                Text("Keep alarms exact when screen is off", color = TextMuted, fontSize = 12.sp)
                            }
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextMuted)
                    }
                }

                // Exact Alarm Permission (Android 12+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = AmoledBlack,
                        border = BorderStroke(1.dp, CardBorderEmerald)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.AlarmOn, contentDescription = null, tint = EmeraldGlow)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text("Exact Alarm Permission", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                    Text("Ensure zero delay on Android 12+", color = TextMuted, fontSize = 12.sp)
                                }
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WheelNumberPicker(
    label: String,
    range: IntRange,
    selected: Int,
    onValueChange: (Int) -> Unit
) {
    val items = remember(range) { range.toList() }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selected.coerceIn(0, items.lastIndex))
    val snapFling = rememberSnapFlingBehavior(lazyListState = listState)

    LaunchedEffect(selected) {
        if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != selected) {
            listState.scrollToItem(selected.coerceIn(0, items.lastIndex))
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (!listState.isScrollInProgress) {
            val idx = listState.firstVisibleItemIndex.coerceIn(0, items.lastIndex)
            if (items[idx] != selected) {
                onValueChange(items[idx])
            }
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(74.dp)
                .height(108.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EmeraldPrimary.copy(alpha = 0.14f))
                    .border(1.dp, EmeraldPrimary.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            )
            LazyColumn(
                state = listState,
                flingBehavior = snapFling,
                contentPadding = PaddingValues(vertical = 35.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                items(items.size) { index ->
                    val num = items[index]
                    val isCenter = index == listState.firstVisibleItemIndex
                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = String.format(Locale.US, "%02d", num),
                            fontSize = if (isCenter) 24.sp else 17.sp,
                            fontWeight = if (isCenter) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCenter) EmeraldGlow else TextMuted.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    }
}

private fun formatDuration(millis: Long): String {
    val totalSeconds = (millis + 999L) / 1000L
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}
