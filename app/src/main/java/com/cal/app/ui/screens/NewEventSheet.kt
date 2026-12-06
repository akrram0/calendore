package com.cal.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.cal.app.data.local.CalendarEntity
import com.cal.app.data.local.EventEntity
import com.cal.app.ui.theme.CalRadius
import com.cal.app.ui.theme.CalSpacing
import com.cal.app.ui.theme.CalType
import com.cal.app.ui.theme.LocalCalColors
import com.cal.app.ui.theme.calendarToneFor
import com.cal.app.util.EventOccurrence
import com.cal.app.util.RepeatPreset
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val alertOptions = listOf(
    null to "None",
    0 to "At time of event",
    10 to "10 min before",
    15 to "15 min before",
    30 to "30 min before",
    60 to "1 hour before"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewEventSheet(
    existingEvent: EventEntity?,
    initialDate: LocalDate,
    calendars: List<CalendarEntity>,
    isGoogleConnected: Boolean,
    onCheckConflicts: (Long, Long, String?) -> List<EventOccurrence>,
    onCancel: () -> Unit,
    onSave: (EventEntity, Boolean, Boolean) -> Unit
) {
    val colors = LocalCalColors.current
    val zone = ZoneId.systemDefault()
    val editableCalendars = remember(calendars) {
        calendars.filter { !it.isReadOnly }.ifEmpty { calendars }
    }

    val initialStart = remember(existingEvent, initialDate) {
        existingEvent?.let { Instant.ofEpochMilli(it.startEpochMillis).atZone(zone) }
            ?: initialDate.atTime(LocalTime.of(19, 0)).atZone(zone)
    }
    val initialEnd = remember(existingEvent, initialDate) {
        existingEvent?.let { Instant.ofEpochMilli(it.endEpochMillis).atZone(zone) }
            ?: initialDate.atTime(LocalTime.of(20, 30)).atZone(zone)
    }

    var title by remember { mutableStateOf(existingEvent?.title ?: "") }
    var isAllDay by remember { mutableStateOf(existingEvent?.isAllDay ?: false) }
    var startDate by remember { mutableStateOf(initialStart.toLocalDate()) }
    var startTime by remember { mutableStateOf(initialStart.toLocalTime()) }
    var endDate by remember { mutableStateOf(initialEnd.toLocalDate()) }
    var endTime by remember { mutableStateOf(initialEnd.toLocalTime()) }
    var selectedCalendarId by remember {
        mutableStateOf(
            existingEvent?.calendarId
                ?: editableCalendars.firstOrNull()?.id
                ?: "work"
        )
    }
    var repeatPreset by remember {
        mutableStateOf(RepeatPreset.fromRrule(existingEvent?.rrule.orEmpty()))
    }
    var alertMinutes by remember {
        mutableStateOf<Int?>(if (existingEvent != null) existingEvent.alertMinutesBefore else 15)
    }
    var location by remember { mutableStateOf(existingEvent?.location ?: "") }
    var meetingUrl by remember { mutableStateOf(existingEvent?.meetingUrl ?: "") }
    var addGoogleMeet by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf(existingEvent?.description ?: "") }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showRepeatDialog by remember { mutableStateOf(false) }
    var showAlertDialog by remember { mutableStateOf(false) }

    val startMillis = remember(startDate, startTime, isAllDay) {
        if (isAllDay) {
            startDate.atStartOfDay(zone).toInstant().toEpochMilli()
        } else {
            startDate.atTime(startTime).atZone(zone).toInstant().toEpochMilli()
        }
    }
    val endMillis = remember(endDate, endTime, isAllDay, startMillis) {
        val raw = if (isAllDay) {
            endDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        } else {
            endDate.atTime(endTime).atZone(zone).toInstant().toEpochMilli()
        }
        maxOf(raw, startMillis + if (isAllDay) 86_400_000L else 900_000L)
    }

    val conflicts = remember(startMillis, endMillis, isAllDay) {
        if (isAllDay) emptyList()
        else onCheckConflicts(startMillis, endMillis, existingEvent?.id)
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CalSpacing.md, vertical = CalSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onCancel) {
                Text("Cancel", style = CalType.bodyBold, color = colors.primary)
            }
            Text(
                text = if (existingEvent == null) "New event" else "Edit event",
                style = CalType.bodyBold,
                color = colors.textPrimary
            )
            Button(
                onClick = {
                    val event = EventEntity(
                        id = existingEvent?.id.orEmpty(),
                        calendarId = selectedCalendarId,
                        title = title.trim(),
                        startEpochMillis = startMillis,
                        endEpochMillis = endMillis,
                        isAllDay = isAllDay,
                        location = location.trim(),
                        meetingUrl = meetingUrl.trim(),
                        description = notes.trim(),
                        rrule = repeatPreset.rrule,
                        alertMinutesBefore = alertMinutes,
                        attendeesJson = existingEvent?.attendeesJson ?: "[]"
                    )
                    onSave(event, existingEvent == null, addGoogleMeet)
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(CalRadius.full),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                Text(if (existingEvent == null) "Add" else "Save", style = CalType.bodyBold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CalSpacing.md, vertical = CalSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(CalSpacing.md)
        ) {
            // Large title input
            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                if (title.isEmpty()) {
                    Text(
                        text = "Event title",
                        style = CalType.display,
                        color = colors.textSecondary.copy(alpha = 0.55f)
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    textStyle = CalType.display.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.primary),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Availability / conflict banner
            val isFree = conflicts.isEmpty()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CalRadius.full),
                color = if (isFree) colors.accentLime.copy(alpha = 0.55f) else colors.dangerContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(24.dp),
                        shape = CircleShape,
                        color = if (isFree) colors.accentLime else colors.danger
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFree) Icons.Rounded.Check else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (isFree) colors.onAccentLime else colors.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (isFree) {
                            if (isAllDay) "All-day slot open"
                            else "You're free ${startTime.format(timeFormatter)} – ${endTime.format(timeFormatter)}"
                        } else {
                            "Overlaps with ${conflicts.first().event.title}"
                        },
                        style = CalType.bodyBold,
                        color = if (isFree) colors.onAccentLime else colors.onDangerContainer
                    )
                }
            }

            // Date & Time card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CalRadius.md),
                color = colors.surface
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CalSpacing.md, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(CalRadius.sm))
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccessTime,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "All-day",
                            style = CalType.bodyBold,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = isAllDay,
                            onCheckedChange = { isAllDay = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.onPrimary,
                                checkedTrackColor = colors.primary
                            )
                        )
                    }

                    HorizontalDivider(
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = CalSpacing.md)
                    )

                    DateTimeRow(
                        label = "Starts",
                        dateText = startDate.format(dateFormatter),
                        timeText = if (isAllDay) null else startTime.format(timeFormatter),
                        onDateClick = { showStartDatePicker = true },
                        onTimeClick = { showStartTimePicker = true }
                    )

                    HorizontalDivider(
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = CalSpacing.md)
                    )

                    DateTimeRow(
                        label = "Ends",
                        dateText = endDate.format(dateFormatter),
                        timeText = if (isAllDay) null else endTime.format(timeFormatter),
                        onDateClick = { showEndDatePicker = true },
                        onTimeClick = { showEndTimePicker = true }
                    )
                }
            }

            // Calendar, Repeat, Alert, Location, Meeting Link, Notes card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CalRadius.md),
                color = colors.surface
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Calendar chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = CalSpacing.md, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(CalSpacing.sm)
                    ) {
                        editableCalendars.forEach { cal ->
                            val selected = cal.id == selectedCalendarId
                            val tone = calendarToneFor(cal.colorHex, colors.isDark)
                            Surface(
                                onClick = { selectedCalendarId = cal.id },
                                shape = RoundedCornerShape(CalRadius.full),
                                color = if (selected) tone.tint else colors.surfaceMuted
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(tone.base)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = cal.summary,
                                        style = CalType.bodyBold,
                                        color = if (selected) tone.onTint else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = CalSpacing.md)
                    )

                    // Repeat
                    FormPickerRow(
                        icon = Icons.Outlined.Repeat,
                        iconBg = Color(0xFFDCEBFB),
                        iconTint = Color(0xFF1E5CB3),
                        label = "Repeat",
                        value = repeatPreset.label,
                        onClick = { showRepeatDialog = true }
                    )

                    HorizontalDivider(
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = CalSpacing.md)
                    )

                    // Alert
                    val alertLabel = alertOptions.firstOrNull { it.first == alertMinutes }?.second ?: "15 min before"
                    FormPickerRow(
                        icon = Icons.Outlined.NotificationsNone,
                        iconBg = Color(0xFFFDEBC8),
                        iconTint = Color(0xFF8C5A00),
                        label = "Alert",
                        value = alertLabel,
                        onClick = { showAlertDialog = true }
                    )

                    HorizontalDivider(
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = CalSpacing.md)
                    )

                    // Location inline field
                    FormTextRow(
                        icon = Icons.Outlined.LocationOn,
                        iconBg = Color(0xFFFCE0D7),
                        iconTint = Color(0xFFB33219),
                        placeholder = "Add location",
                        value = location,
                        onValueChange = { location = it },
                        singleLine = true
                    )

                    HorizontalDivider(
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = CalSpacing.md)
                    )

                    // Google Meet / Video URL
                    if (isGoogleConnected && meetingUrl.isBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CalSpacing.md, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(CalRadius.sm))
                                    .background(colors.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Videocam,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Add Google Meet link",
                                style = CalType.bodyBold,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = addGoogleMeet,
                                onCheckedChange = { addGoogleMeet = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onPrimary,
                                    checkedTrackColor = colors.primary
                                )
                            )
                        }
                    } else {
                        FormTextRow(
                            icon = Icons.Outlined.Videocam,
                            iconBg = colors.primaryContainer,
                            iconTint = colors.primary,
                            placeholder = "Video call link (optional)",
                            value = meetingUrl,
                            onValueChange = { meetingUrl = it },
                            singleLine = true
                        )
                    }

                    HorizontalDivider(
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = CalSpacing.md)
                    )

                    // Notes field
                    FormTextRow(
                        icon = Icons.Outlined.Description,
                        iconBg = Color(0xFFE5F2C9),
                        iconTint = Color(0xFF385400),
                        placeholder = "Notes",
                        value = notes,
                        onValueChange = { notes = it },
                        singleLine = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(CalSpacing.lg))
        }
    }

    if (showStartDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = startDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        val picked = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        startDate = picked
                        if (endDate.isBefore(picked)) endDate = picked
                    }
                    showStartDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = pickerState) }
    }

    if (showEndDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = endDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        val picked = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
                        endDate = if (picked.isBefore(startDate)) startDate else picked
                    }
                    showEndDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(state = pickerState) }
    }

    if (showStartTimePicker) {
        val timeState = rememberTimePickerState(startTime.hour, startTime.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showStartTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    startTime = LocalTime.of(timeState.hour, timeState.minute)
                    if (endDate == startDate && !endTime.isAfter(startTime)) {
                        endTime = startTime.plusHours(1)
                    }
                    showStartTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = timeState) }
        )
    }

    if (showEndTimePicker) {
        val timeState = rememberTimePickerState(endTime.hour, endTime.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showEndTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    endTime = LocalTime.of(timeState.hour, timeState.minute)
                    showEndTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showEndTimePicker = false }) { Text("Cancel") }
            },
            text = { TimePicker(state = timeState) }
        )
    }

    if (showRepeatDialog) {
        AlertDialog(
            onDismissRequest = { showRepeatDialog = false },
            title = { Text("Repeat", style = CalType.title) },
            text = {
                Column {
                    RepeatPreset.entries.forEach { preset ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    repeatPreset = preset
                                    showRepeatDialog = false
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(preset.label, style = CalType.bodyBold)
                            if (preset == repeatPreset) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRepeatDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAlertDialog) {
        AlertDialog(
            onDismissRequest = { showAlertDialog = false },
            title = { Text("Alert", style = CalType.title) },
            text = {
                Column {
                    alertOptions.forEach { (mins, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    alertMinutes = mins
                                    showAlertDialog = false
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, style = CalType.bodyBold)
                            if (mins == alertMinutes) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAlertDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun DateTimeRow(
    label: String,
    dateText: String,
    timeText: String?,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit
) {
    val colors = LocalCalColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CalSpacing.md, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = CalType.bodyMedium,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f)
        )
        Surface(
            onClick = onDateClick,
            shape = RoundedCornerShape(CalRadius.sm),
            color = colors.surfaceMuted
        ) {
            Text(
                text = dateText,
                style = CalType.bodyBold,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
        if (timeText != null) {
            Spacer(modifier = Modifier.width(CalSpacing.sm))
            Surface(
                onClick = onTimeClick,
                shape = RoundedCornerShape(CalRadius.sm),
                color = colors.primaryContainer
            ) {
                Text(
                    text = timeText,
                    style = CalType.bodyBold,
                    color = colors.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun FormPickerRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val colors = LocalCalColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = CalSpacing.md, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(CalRadius.sm))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(text = label, style = CalType.bodyBold, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Text(text = value, style = CalType.bodyMedium, color = colors.textSecondary)
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textSecondary
        )
    }
}

@Composable
private fun FormTextRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    singleLine: Boolean
) {
    val colors = LocalCalColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CalSpacing.md, vertical = 14.dp),
        verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(CalRadius.sm))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(text = placeholder, style = CalType.bodyMedium, color = colors.textSecondary)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                maxLines = if (singleLine) 1 else 5,
                textStyle = CalType.bodyMedium.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
