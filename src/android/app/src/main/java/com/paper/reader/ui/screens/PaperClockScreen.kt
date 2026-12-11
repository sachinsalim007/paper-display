package com.paper.reader.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.reader.data.ClockFormatHelper
import com.paper.reader.data.PaperAlarm
import com.paper.reader.data.PaperSettings
import com.paper.reader.data.WorldClockCity
import com.paper.reader.ui.components.PaperEditorialHeader
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperPrimaryButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperSwitch
import com.paper.reader.ui.components.PaperTextField
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class ClockTab {
    CLOCK,
    ALARM,
    STOPWATCH,
    TIMER
}

@Composable
fun PaperClockScreen(
    settings: PaperSettings,
    alarms: List<PaperAlarm>,
    worldCities: List<WorldClockCity>,
    onToggleAlarm: (String, Boolean) -> Unit,
    onAddAlarm: (hour24: Int, minute: Int, label: String, daysLabel: String) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    onSyncAlarmToSystem: (PaperAlarm) -> Unit,
    onSyncTimerToSystem: (seconds: Int, label: String) -> Unit,
    onOpenPhoneClockApp: () -> Unit,
    onOpenControls: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    var activeTab by rememberSaveable { mutableStateOf(ClockTab.CLOCK) }
    var showAddAlarmModal by rememberSaveable { mutableStateOf(false) }

    // Shared 1-second ticker for Clock tab
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    // Stopwatch state (persists while screen is active)
    var swRunning by rememberSaveable { mutableStateOf(false) }
    var swAccumulatedMs by rememberSaveable { mutableLongStateOf(0L) }
    var swStartElapsedMs by rememberSaveable { mutableLongStateOf(0L) }
    var swDisplayMs by rememberSaveable { mutableLongStateOf(0L) }
    val swLaps = remember { mutableStateListOf<Long>() }

    LaunchedEffect(swRunning) {
        if (swRunning) {
            swStartElapsedMs = System.currentTimeMillis()
            while (swRunning) {
                swDisplayMs = swAccumulatedMs + (System.currentTimeMillis() - swStartElapsedMs)
                delay(50L)
            }
        }
    }

    // Timer state
    var timerTotalSec by rememberSaveable { mutableIntStateOf(15 * 60) }
    var timerRemainingSec by rememberSaveable { mutableIntStateOf(15 * 60) }
    var timerRunning by rememberSaveable { mutableStateOf(false) }
    var timerFinishedNotice by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(timerRunning) {
        if (timerRunning) {
            while (timerRunning && timerRemainingSec > 0) {
                delay(1_000L)
                if (timerRemainingSec > 0) {
                    timerRemainingSec -= 1
                }
            }
            if (timerRemainingSec == 0 && timerRunning) {
                timerRunning = false
                timerFinishedNotice = true
                runCatching {
                    val tg = ToneGenerator(AudioManager.STREAM_ALARM, 70)
                    tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
                }
            }
        }
    }

    // Add alarm modal draft
    var draftHour24 by rememberSaveable { mutableIntStateOf(7) }
    var draftMinute by rememberSaveable { mutableIntStateOf(0) }
    var draftLabel by rememberSaveable { mutableStateOf("Morning reading") }

    BackHandler(enabled = showAddAlarmModal) {
        showAddAlarmModal = false
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            PaperEditorialHeader(
                eyebrow = when (activeTab) {
                    ClockTab.CLOCK -> "KINDLE DESK CLOCK"
                    ClockTab.ALARM -> "DAILY ALARMS"
                    ClockTab.STOPWATCH -> "PRECISION CHRONOGRAPH"
                    ClockTab.TIMER -> "FOCUS COUNTDOWN"
                },
                title = when (activeTab) {
                    ClockTab.CLOCK -> "Clock"
                    ClockTab.ALARM -> "Alarm"
                    ClockTab.STOPWATCH -> "Stopwatch"
                    ClockTab.TIMER -> "Timer"
                },
                paperModeEnabled = settings.paperModeEnabled,
                onPaperModeClick = onOpenControls,
                backLabel = "HOME",
                onBack = onBack,
                trailing = {
                    if (activeTab == ClockTab.ALARM) {
                        PaperIconButton(
                            icon = Icons.Outlined.Add,
                            contentDescription = "Add alarm",
                            onClick = { showAddAlarmModal = true }
                        )
                    } else {
                        Text(
                            text = "PHONE CLOCK",
                            style = PaperType.microUppercase,
                            color = colors.onSurface,
                            modifier = Modifier
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(2.dp))
                                .paperClickable(role = Role.Button, onClick = onOpenPhoneClockApp)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            )
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

            when (activeTab) {
                ClockTab.CLOCK -> {
                    KindleClockTabContent(
                        nowMs = nowMs,
                        worldCities = worldCities,
                        modifier = Modifier.weight(1f)
                    )
                }
                ClockTab.ALARM -> {
                    AlarmTabContent(
                        alarms = alarms,
                        onToggleAlarm = onToggleAlarm,
                        onDeleteAlarm = onDeleteAlarm,
                        onSyncAlarmToSystem = onSyncAlarmToSystem,
                        onAddAlarmClick = { showAddAlarmModal = true },
                        modifier = Modifier.weight(1f)
                    )
                }
                ClockTab.STOPWATCH -> {
                    StopwatchTabContent(
                        elapsedMs = swDisplayMs,
                        isRunning = swRunning,
                        laps = swLaps,
                        onStartPause = {
                            if (swRunning) {
                                swAccumulatedMs += (System.currentTimeMillis() - swStartElapsedMs)
                                swDisplayMs = swAccumulatedMs
                                swRunning = false
                            } else {
                                swRunning = true
                            }
                        },
                        onLap = {
                            if (swDisplayMs > 0L) {
                                swLaps.add(0, swDisplayMs)
                            }
                        },
                        onReset = {
                            swRunning = false
                            swAccumulatedMs = 0L
                            swDisplayMs = 0L
                            swLaps.clear()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                ClockTab.TIMER -> {
                    TimerTabContent(
                        totalSec = timerTotalSec,
                        remainingSec = timerRemainingSec,
                        isRunning = timerRunning,
                        finishedNotice = timerFinishedNotice,
                        onSelectPreset = { mins ->
                            timerRunning = false
                            timerFinishedNotice = false
                            timerTotalSec = mins * 60
                            timerRemainingSec = mins * 60
                        },
                        onAdjustMinutes = { deltaMin ->
                            if (!timerRunning) {
                                timerFinishedNotice = false
                                val next = (timerTotalSec + deltaMin * 60).coerceIn(60, 180 * 60)
                                timerTotalSec = next
                                timerRemainingSec = next
                            }
                        },
                        onStartPause = {
                            timerFinishedNotice = false
                            if (timerRemainingSec == 0) {
                                timerRemainingSec = timerTotalSec
                            }
                            timerRunning = !timerRunning
                        },
                        onReset = {
                            timerRunning = false
                            timerFinishedNotice = false
                            timerRemainingSec = timerTotalSec
                        },
                        onSyncToPhone = {
                            onSyncTimerToSystem(timerRemainingSec.coerceAtLeast(60), "Paper Timer")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Bottom 4-tab bar (Clock | Alarm | Stopwatch | Timer)
            HorizontalDivider(thickness = 1.dp, color = colors.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ClockBottomTab(
                    icon = Icons.Outlined.AccessTime,
                    label = "Clock",
                    selected = activeTab == ClockTab.CLOCK,
                    onClick = { activeTab = ClockTab.CLOCK },
                    modifier = Modifier.weight(1f)
                )
                ClockBottomTab(
                    icon = Icons.Outlined.AccessAlarm,
                    label = "Alarm",
                    selected = activeTab == ClockTab.ALARM,
                    onClick = { activeTab = ClockTab.ALARM },
                    modifier = Modifier.weight(1f)
                )
                ClockBottomTab(
                    icon = Icons.Outlined.Timer,
                    label = "Stopwatch",
                    selected = activeTab == ClockTab.STOPWATCH,
                    onClick = { activeTab = ClockTab.STOPWATCH },
                    modifier = Modifier.weight(1f)
                )
                ClockBottomTab(
                    icon = Icons.Outlined.HourglassEmpty,
                    label = "Timer",
                    selected = activeTab == ClockTab.TIMER,
                    onClick = { activeTab = ClockTab.TIMER },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // New Alarm Modal
        if (showAddAlarmModal) {
            val (dispTime, dispAmPm) = ClockFormatHelper.formatTime12h(draftHour24, draftMinute)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface.copy(alpha = 0.97f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceLowest)
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "New alarm", style = PaperType.headlineSm, color = colors.onSurface)
                        PaperIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = "Cancel",
                            onClick = { showAddAlarmModal = false }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.outlineVariant, RoundedCornerShape(2.dp))
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dispTime,
                            style = PaperType.lockClock.copy(fontSize = 44.sp, lineHeight = 48.sp),
                            color = colors.onSurface
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = dispAmPm,
                            style = PaperType.microUppercase,
                            color = colors.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "-1 hr",
                            onClick = { draftHour24 = (draftHour24 + 23) % 24 },
                            modifier = Modifier.weight(1f)
                        )
                        PaperSecondaryButton(
                            text = "+1 hr",
                            onClick = { draftHour24 = (draftHour24 + 1) % 24 },
                            modifier = Modifier.weight(1f)
                        )
                        PaperSecondaryButton(
                            text = "-5 min",
                            onClick = { draftMinute = (draftMinute + 55) % 60 },
                            modifier = Modifier.weight(1f)
                        )
                        PaperSecondaryButton(
                            text = "+5 min",
                            onClick = { draftMinute = (draftMinute + 5) % 60 },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    PaperTextField(
                        value = draftLabel,
                        onValueChange = { draftLabel = it },
                        placeholder = "Label (e.g., Morning reading)"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "Cancel",
                            onClick = { showAddAlarmModal = false },
                            modifier = Modifier.weight(1f)
                        )
                        PaperPrimaryButton(
                            text = "Save alarm",
                            onClick = {
                                onAddAlarm(draftHour24, draftMinute, draftLabel, "Daily")
                                showAddAlarmModal = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KindleClockTabContent(
    nowMs: Long,
    worldCities: List<WorldClockCity>,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val cal = remember(nowMs) { Calendar.getInstance().apply { timeInMillis = nowMs } }
    val year = cal.get(Calendar.YEAR)
    val monthNum = cal.get(Calendar.MONTH) + 1
    val dayNum = cal.get(Calendar.DAY_OF_MONTH)
    val hour24 = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)
    val weekdayUpper = remember(dayNum, monthNum, year) {
        SimpleDateFormat("EEEE", Locale.getDefault())
            .format(cal.time)
            .uppercase(Locale.getDefault())
    }
    val digitalStr = remember(nowMs) {
        SimpleDateFormat("h:mm:ss a", Locale.getDefault()).format(cal.time)
    }

    // Build 7-day strip starting Sunday (like Kindle reference) or Monday cleanly centered on current week
    val weekDays = remember(dayNum, monthNum, year) {
        val c = (cal.clone() as Calendar).apply {
            firstDayOfWeek = Calendar.SUNDAY
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
        }
        val labels = listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT")
        labels.map { lbl ->
            val d = c.get(Calendar.DAY_OF_MONTH)
            val m = c.get(Calendar.MONTH) + 1
            val isToday = (d == dayNum && m == monthNum)
            c.add(Calendar.DAY_OF_MONTH, 1)
            Triple(lbl, d, isToday)
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Kindle Desk Clock Split Card (Date + Quiet Companion left, 60-tick Analog Watch Dial right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceLowest)
                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = year.toString(),
                                style = PaperType.metricMono.copy(fontSize = 11.sp),
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                text = weekdayUpper,
                                style = PaperType.microUppercase,
                                color = colors.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = "$monthNum/",
                            style = PaperType.headlineSm.copy(fontSize = 22.sp),
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = dayNum.toString(),
                            style = PaperType.lockClock.copy(fontSize = 44.sp, lineHeight = 46.sp),
                            color = colors.onSurface
                        )
                    }
                    Text(
                        text = digitalStr,
                        style = PaperType.metricMono,
                        color = colors.onSurface
                    )
                }

                // Minimalist e-ink stippled desk companion silhouette (subtle nod to Kindle clock card)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.Bottom
                ) {
                    StippledDeskCatCanvas(modifier = Modifier.size(width = 76.dp, height = 46.dp))
                }
            }

            // 60-Tick Kindle Analog Clock Dial
            KindleAnalogDial(
                hour24 = hour24,
                minute = minute,
                second = second,
                modifier = Modifier
                    .size(144.dp)
                    .aspectRatio(1f)
            )
        }

        // Inverted-header 7-day Week Calendar Strip (adapted from Kindle clock-calendar view)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.primary)
                    .padding(vertical = 6.dp)
            ) {
                weekDays.forEach { (label, _, _) ->
                    Text(
                        text = label,
                        style = PaperType.microUppercase,
                        color = colors.onPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceLowest)
                    .padding(vertical = 8.dp, horizontal = 4.dp)
            ) {
                weekDays.forEach { (_, d, isToday) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                            .background(if (isToday) colors.primary else colors.surfaceLowest, RoundedCornerShape(2.dp))
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = d.toString(),
                            style = PaperType.titleMd.copy(
                                fontFamily = FontFamily.Serif,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isToday) colors.onPrimary else colors.onSurface
                        )
                    }
                }
            }
        }

        // World Clocks Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "WORLD CLOCKS",
                style = PaperType.microUppercase,
                color = colors.onSurfaceVariant
            )
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

            worldCities.forEach { wc ->
                val tz = TimeZone.getTimeZone(wc.zoneId)
                val cityFmt = SimpleDateFormat("h:mm a", Locale.getDefault()).apply { timeZone = tz }
                val dayFmt = SimpleDateFormat("EEE", Locale.getDefault()).apply { timeZone = tz }
                val nowDate = Date(nowMs)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = wc.city, style = PaperType.editorialTitle, color = colors.onSurface)
                        Text(text = dayFmt.format(nowDate), style = PaperType.labelMd, color = colors.onSurfaceVariant)
                    }
                    Text(
                        text = cityFmt.format(nowDate),
                        style = PaperType.headlineSm.copy(fontFamily = FontFamily.Serif),
                        color = colors.onSurface
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
            }
        }
    }
}

@Composable
private fun KindleAnalogDial(
    hour24: Int,
    minute: Int,
    second: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Canvas(modifier = modifier) {
        val ink = colors.onSurface
        val muted = colors.outlineVariant
        val radius = size.minDimension * 0.48f
        val center = Offset(size.width / 2f, size.height / 2f)

        // 60 tick marks around circumference matching the crisp Kindle clock ticks
        for (i in 0 until 60) {
            val angleRad = (i * 6.0 - 90.0) * (PI / 180.0)
            val isQuarter = i % 15 == 0
            val isHour = i % 5 == 0
            val tickLen = when {
                isQuarter -> radius * 0.16f
                isHour -> radius * 0.12f
                else -> radius * 0.06f
            }
            val strokeW = when {
                isQuarter -> 2.4.dp.toPx()
                isHour -> 1.8.dp.toPx()
                else -> 1.dp.toPx()
            }
            val outer = Offset(
                x = center.x + (radius * cos(angleRad)).toFloat(),
                y = center.y + (radius * sin(angleRad)).toFloat()
            )
            val inner = Offset(
                x = center.x + ((radius - tickLen) * cos(angleRad)).toFloat(),
                y = center.y + ((radius - tickLen) * sin(angleRad)).toFloat()
            )
            drawLine(
                color = if (isHour) ink else muted,
                start = inner,
                end = outer,
                strokeWidth = strokeW,
                cap = StrokeCap.Butt
            )
        }

        val (hourDeg, minDeg) = ClockFormatHelper.computeHandAngles(hour24, minute, second)
        val hourRad = (hourDeg - 90f) * (PI / 180.0)
        val minRad = (minDeg - 90f) * (PI / 180.0)

        // Hour hand
        drawLine(
            color = ink,
            start = center,
            end = Offset(
                x = center.x + (radius * 0.50f * cos(hourRad)).toFloat(),
                y = center.y + (radius * 0.50f * sin(hourRad)).toFloat()
            ),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Minute hand
        drawLine(
            color = ink,
            start = center,
            end = Offset(
                x = center.x + (radius * 0.72f * cos(minRad)).toFloat(),
                y = center.y + (radius * 0.72f * sin(minRad)).toFloat()
            ),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Subtle second hand
        val secRad = (second * 6.0 - 90.0) * (PI / 180.0)
        drawLine(
            color = muted,
            start = center,
            end = Offset(
                x = center.x + (radius * 0.76f * cos(secRad)).toFloat(),
                y = center.y + (radius * 0.76f * sin(secRad)).toFloat()
            ),
            strokeWidth = 1.dp.toPx()
        )

        drawCircle(color = ink, radius = 3.5.dp.toPx(), center = center)
    }
}

@Composable
private fun StippledDeskCatCanvas(modifier: Modifier = Modifier) {
    val colors = LocalPaperColors.current
    Canvas(modifier = modifier) {
        val ink = colors.onSurface
        val bayer = arrayOf(
            intArrayOf(0, 8, 2, 10),
            intArrayOf(12, 4, 14, 6),
            intArrayOf(3, 11, 1, 9),
            intArrayOf(15, 7, 13, 5)
        )
        val cols = 38
        val rows = 24
        val cw = size.width / cols
        val ch = size.height / rows
        val dot = Size(cw * 0.85f, ch * 0.85f)

        for (r in 0 until rows) {
            val ny = r.toFloat() / rows
            for (c in 0 until cols) {
                val nx = c.toFloat() / cols
                // Seated desk silhouette (body + head + ears + curled tail)
                val inHead = hypot((nx - 0.34f) * 1.3f, ny - 0.28f) < 0.14f
                val inLeftEar = nx in 0.23f..0.30f && ny in 0.10f..0.24f && (ny > 0.10f + (0.27f - nx) * 0.9f)
                val inRightEar = nx in 0.37f..0.44f && ny in 0.10f..0.24f && (ny > 0.10f + (nx - 0.40f) * 0.9f)
                val inBody = hypot((nx - 0.38f) * 0.9f, (ny - 0.66f) * 0.75f) < 0.23f
                val inTail = ny in 0.82f..0.93f && nx in 0.48f..0.86f
                val shade = when {
                    inHead || inLeftEar || inRightEar -> 0.72f
                    inBody -> 0.58f + (nx - 0.3f) * 0.35f
                    inTail -> 0.68f
                    else -> 0f
                }
                if (shade > (bayer[r % 4][c % 4] + 0.5f) / 16f) {
                    drawRect(color = ink, topLeft = Offset(c * cw, r * ch), size = dot)
                }
            }
        }
        drawLine(ink, Offset(0f, size.height * 0.94f), Offset(size.width, size.height * 0.94f), 1.dp.toPx())
    }
}

@Composable
private fun AlarmTabContent(
    alarms: List<PaperAlarm>,
    onToggleAlarm: (String, Boolean) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    onSyncAlarmToSystem: (PaperAlarm) -> Unit,
    onAddAlarmClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    LazyColumn(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(alarms, key = { it.id }) { alarm ->
            val (timeStr, amPm) = ClockFormatHelper.formatTime12h(alarm.hour24, alarm.minute)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceLowest)
                    .border(1.dp, if (alarm.enabled) colors.outline else colors.outlineVariant, RoundedCornerShape(2.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = timeStr,
                            style = PaperType.editorialHero.copy(fontSize = 32.sp),
                            color = if (alarm.enabled) colors.onSurface else colors.onSurfaceVariant
                        )
                        Text(
                            text = amPm,
                            style = PaperType.microUppercase,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    PaperSwitch(
                        checked = alarm.enabled,
                        label = "Toggle ${alarm.label}",
                        onCheckedChange = { onToggleAlarm(alarm.id, it) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${alarm.label} · ${alarm.daysLabel}",
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "SET ON PHONE",
                            style = PaperType.microUppercase,
                            color = colors.onSurface,
                            modifier = Modifier
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(2.dp))
                                .paperClickable(role = Role.Button, onClick = { onSyncAlarmToSystem(alarm) })
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                        PaperIconButton(
                            icon = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete alarm",
                            onClick = { onDeleteAlarm(alarm.id) },
                            size = 36.dp
                        )
                    }
                }
            }
        }

        item {
            PaperSecondaryButton(
                text = "+ Add alarm",
                onClick = onAddAlarmClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StopwatchTabContent(
    elapsedMs: Long,
    isRunning: Boolean,
    laps: List<Long>,
    onStartPause: () -> Unit,
    onLap: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceLowest)
                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                .padding(vertical = 28.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = ClockFormatHelper.formatStopwatch(elapsedMs),
                style = PaperType.lockClock.copy(fontSize = 48.sp, fontFamily = FontFamily.Monospace),
                color = colors.onSurface
            )
            Text(
                text = if (isRunning) "RUNNING" else if (elapsedMs > 0) "PAUSED" else "READY",
                style = PaperType.microUppercase,
                color = colors.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PaperPrimaryButton(
                text = if (isRunning) "Pause" else "Start",
                onClick = onStartPause,
                modifier = Modifier.weight(1f)
            )
            PaperSecondaryButton(
                text = if (isRunning) "Lap" else "Reset",
                onClick = if (isRunning) onLap else onReset,
                enabled = isRunning || elapsedMs > 0L,
                modifier = Modifier.weight(1f)
            )
        }

        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

        LazyColumn(modifier = Modifier.weight(1f)) {
            if (laps.isEmpty()) {
                item {
                    Text(
                        text = "Tap Start to begin timing, or Lap to record split intervals.",
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant
                    )
                }
            } else {
                itemsIndexed(laps) { idx, lapMs ->
                    val lapNumber = laps.size - idx
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format(Locale.US, "LAP %02d", lapNumber),
                            style = PaperType.microUppercase,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = ClockFormatHelper.formatStopwatch(lapMs),
                            style = PaperType.metricMono,
                            color = colors.onSurface
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun TimerTabContent(
    totalSec: Int,
    remainingSec: Int,
    isRunning: Boolean,
    finishedNotice: Boolean,
    onSelectPreset: (Int) -> Unit,
    onAdjustMinutes: (Int) -> Unit,
    onStartPause: () -> Unit,
    onReset: () -> Unit,
    onSyncToPhone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (finishedNotice) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.primary)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Timer complete — take a breath or turn the page.",
                    style = PaperType.bodyMd,
                    color = colors.onPrimary
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceLowest)
                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                .padding(vertical = 26.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = ClockFormatHelper.formatCountdown(remainingSec),
                style = PaperType.lockClock.copy(fontSize = 52.sp, fontFamily = FontFamily.Monospace),
                color = colors.onSurface
            )
            Text(
                text = "OF ${totalSec / 60} MIN",
                style = PaperType.microUppercase,
                color = colors.onSurfaceVariant
            )
        }

        // Quick Preset Duration Grid
        Text(text = "PRESETS", style = PaperType.microUppercase, color = colors.onSurfaceVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(5, 10, 15, 25, 45).forEach { mins ->
                val isChosen = totalSec == mins * 60
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .background(if (isChosen) colors.primary else colors.surfaceLowest, RoundedCornerShape(2.dp))
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .paperClickable(role = Role.Button, onClick = { onSelectPreset(mins) }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${mins}m",
                        style = PaperType.metricMono,
                        color = if (isChosen) colors.onPrimary else colors.onSurface
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PaperSecondaryButton(
                text = "-1 min",
                enabled = !isRunning,
                onClick = { onAdjustMinutes(-1) },
                modifier = Modifier.weight(1f)
            )
            PaperSecondaryButton(
                text = "+1 min",
                enabled = !isRunning,
                onClick = { onAdjustMinutes(1) },
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PaperPrimaryButton(
                text = if (isRunning) "Pause" else "Start",
                onClick = onStartPause,
                modifier = Modifier.weight(1f)
            )
            PaperSecondaryButton(
                text = "Reset",
                onClick = onReset,
                modifier = Modifier.weight(1f)
            )
        }

        PaperSecondaryButton(
            text = "Run in background via Phone Timer",
            onClick = onSyncToPhone,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ClockBottomTab(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .paperClickable(role = Role.Tab, contentDescription = label, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            style = PaperType.labelMd,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 2.dp)
                    .background(colors.onSurface)
            )
        }
    }
}
