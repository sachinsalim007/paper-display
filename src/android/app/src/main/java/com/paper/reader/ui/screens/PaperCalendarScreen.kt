package com.paper.reader.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paper.reader.data.CalendarGridHelper
import com.paper.reader.data.PaperCalendarEvent
import com.paper.reader.data.PaperSettings
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperModePill
import com.paper.reader.ui.components.PaperPrimaryButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperTextField
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType
import java.util.Calendar

private enum class CalendarViewMode {
    MONTH,
    AGENDA
}

@Composable
fun PaperCalendarScreen(
    settings: PaperSettings,
    events: List<PaperCalendarEvent>,
    calendarPermissionGranted: Boolean,
    onRequestCalendarSync: () -> Unit,
    onAddEvent: (title: String, location: String, dateIso: String, timeLabel: String) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onOpenControls: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val initialCal = remember { Calendar.getInstance() }
    var displayYear by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayMonth by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedDateIso by rememberSaveable { mutableStateOf(CalendarGridHelper.todayIso()) }
    var viewMode by rememberSaveable { mutableStateOf(CalendarViewMode.MONTH) }
    var showNewEventModal by rememberSaveable { mutableStateOf(false) }

    var draftTitle by rememberSaveable { mutableStateOf("") }
    var draftLocation by rememberSaveable { mutableStateOf("") }
    var draftTime by rememberSaveable { mutableStateOf("11:30 AM") }

    BackHandler(enabled = showNewEventModal) {
        showNewEventModal = false
    }

    val monthName = remember(displayYear, displayMonth) {
        CalendarGridHelper.formatMonthName(displayYear, displayMonth)
    }
    val monthCells = remember(displayYear, displayMonth) {
        CalendarGridHelper.buildMonthGrid(displayYear, displayMonth)
    }
    val eventDatesSet = remember(events) {
        events.map { it.dateIso }.toHashSet()
    }
    val selectedDayEvents = remember(events, selectedDateIso) {
        events.filter { it.dateIso == selectedDateIso }
    }

    fun shiftMonth(delta: Int) {
        val c = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayYear)
            set(Calendar.MONTH, displayMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        displayYear = c.get(Calendar.YEAR)
        displayMonth = c.get(Calendar.MONTH)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Calendar Header matching Screen 5
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .paperClickable(role = Role.Button, contentDescription = "Back to Home", onClick = onBack),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "← CALENDAR",
                            style = PaperType.microUppercase,
                            color = colors.onSurfaceVariant
                        )
                    }
                    PaperModePill(
                        paperModeEnabled = settings.paperModeEnabled,
                        onClick = onOpenControls
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = monthName,
                            style = PaperType.editorialHero,
                            color = colors.onSurface
                        )
                        Text(
                            text = displayYear.toString(),
                            style = PaperType.labelMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PaperIconButton(
                            icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            onClick = { shiftMonth(-1) }
                        )
                        PaperIconButton(
                            icon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next month",
                            onClick = { shiftMonth(1) }
                        )
                    }
                }
            }

            if (viewMode == CalendarViewMode.MONTH) {
                // Weekday Labels (M T W T F S S)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                ) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { dayLetter ->
                        Text(
                            text = dayLetter,
                            style = PaperType.microUppercase,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    thickness = 1.dp,
                    color = colors.outlineVariant
                )

                // 7-column Month Grid
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    monthCells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            week.forEach { cell ->
                                val isSelected = cell.dateIso == selectedDateIso
                                val hasEvents = cell.dateIso in eventDatesSet
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .paperClickable(
                                            role = Role.Button,
                                            contentDescription = CalendarGridHelper.formatSelectedDateHeading(cell.dateIso),
                                            onClick = {
                                                selectedDateIso = cell.dateIso
                                                displayYear = cell.year
                                                displayMonth = cell.monthZeroBased
                                            }
                                        ),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) colors.primary else colors.surface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = cell.dayOfMonth.toString(),
                                            style = PaperType.bodyMd,
                                            color = when {
                                                isSelected -> colors.onPrimary
                                                cell.inCurrentMonth -> colors.onSurface
                                                else -> colors.outlineVariant
                                            }
                                        )
                                    }
                                    Box(modifier = Modifier.height(6.dp), contentAlignment = Alignment.Center) {
                                        if (hasEvents) {
                                            Canvas(modifier = Modifier.size(3.5.dp)) {
                                                drawCircle(color = if (isSelected) colors.primary else colors.onSurface)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = colors.outline)

                // Selected Day Agenda Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = CalendarGridHelper.formatSelectedDateHeading(selectedDateIso),
                        style = PaperType.editorialTitle,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format("%02d EVENTS", selectedDayEvents.size),
                            style = PaperType.microUppercase,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = if (calendarPermissionGranted) "SYNC" else "PHONE CAL",
                            style = PaperType.microUppercase,
                            color = colors.onSurface,
                            modifier = Modifier
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(2.dp))
                                .paperClickable(role = Role.Button, onClick = onRequestCalendarSync)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 24.dp)
                ) {
                    if (selectedDayEvents.isEmpty()) {
                        item {
                            Text(
                                text = "No events scheduled for this day.",
                                style = PaperType.bodyMd,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        items(selectedDayEvents, key = { it.id }) { ev ->
                            CalendarEventRow(
                                event = ev,
                                showDate = false,
                                onDelete = if (!ev.isDeviceSynced) {
                                    { onDeleteEvent(ev.id) }
                                } else {
                                    null
                                }
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                        }
                    }
                }
            } else {
                // Full Upcoming Agenda Mode
                HorizontalDivider(thickness = 1.dp, color = colors.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Upcoming Agenda",
                        style = PaperType.editorialTitle,
                        color = colors.onSurface
                    )
                    Text(
                        text = if (calendarPermissionGranted) "SYNCED" else "CONNECT PHONE",
                        style = PaperType.microUppercase,
                        color = colors.onSurface,
                        modifier = Modifier
                            .border(1.dp, colors.outlineVariant, RoundedCornerShape(2.dp))
                            .paperClickable(role = Role.Button, onClick = onRequestCalendarSync)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 24.dp)
                ) {
                    items(events, key = { it.id }) { ev ->
                        CalendarEventRow(
                            event = ev,
                            showDate = true,
                            onDelete = if (!ev.isDeviceSynced) {
                                { onDeleteEvent(ev.id) }
                            } else {
                                null
                            }
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                    }
                }
            }

            // Bottom Calendar Bar: Month | Agenda | New event
            HorizontalDivider(thickness = 1.dp, color = colors.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CalendarBottomTab(
                    icon = Icons.Outlined.CalendarToday,
                    label = "Month",
                    selected = viewMode == CalendarViewMode.MONTH,
                    onClick = { viewMode = CalendarViewMode.MONTH },
                    modifier = Modifier.weight(1f)
                )
                CalendarBottomTab(
                    icon = Icons.AutoMirrored.Outlined.List,
                    label = "Agenda",
                    selected = viewMode == CalendarViewMode.AGENDA,
                    onClick = { viewMode = CalendarViewMode.AGENDA },
                    modifier = Modifier.weight(1f)
                )
                CalendarBottomTab(
                    icon = Icons.Outlined.Add,
                    label = "New event",
                    selected = false,
                    onClick = {
                        draftTitle = ""
                        draftLocation = ""
                        draftTime = "11:30 AM"
                        showNewEventModal = true
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // New Event Modal
        if (showNewEventModal) {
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "New event", style = PaperType.headlineSm, color = colors.onSurface)
                        PaperIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = "Cancel event",
                            onClick = { showNewEventModal = false }
                        )
                    }
                    Text(
                        text = CalendarGridHelper.formatSelectedDateHeading(selectedDateIso),
                        style = PaperType.labelMd,
                        color = colors.onSurfaceVariant
                    )
                    PaperTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        placeholder = "Event title (e.g., Library return)"
                    )
                    PaperTextField(
                        value = draftTime,
                        onValueChange = { draftTime = it },
                        placeholder = "Time (e.g., 11:30 AM)"
                    )
                    PaperTextField(
                        value = draftLocation,
                        onValueChange = { draftLocation = it },
                        placeholder = "Location (optional)"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "Cancel",
                            onClick = { showNewEventModal = false },
                            modifier = Modifier.weight(1f)
                        )
                        PaperPrimaryButton(
                            text = "Add event",
                            enabled = draftTitle.trim().isNotEmpty(),
                            onClick = {
                                onAddEvent(draftTitle, draftLocation, selectedDateIso, draftTime)
                                showNewEventModal = false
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
private fun CalendarEventRow(
    event: PaperCalendarEvent,
    showDate: Boolean,
    onDelete: (() -> Unit)?
) {
    val colors = LocalPaperColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.width(72.dp)) {
            Text(
                text = event.timeLabel,
                style = PaperType.metricMono,
                color = colors.onSurfaceVariant,
                maxLines = 1
            )
            if (showDate) {
                Text(
                    text = event.dateIso.takeLast(5),
                    style = PaperType.microUppercase,
                    color = colors.outlineVariant
                )
            }
        }

        Box(
            modifier = Modifier
                .width(1.dp)
                .height(34.dp)
                .background(colors.outlineVariant)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = event.title,
                style = PaperType.editorialTitle,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = event.location,
                style = PaperType.labelMd,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (onDelete != null) {
            PaperIconButton(
                icon = Icons.Outlined.DeleteOutline,
                contentDescription = "Delete event",
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun CalendarBottomTab(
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
