package com.cal.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.cal.app.data.local.CalendarEntity
import com.cal.app.data.settings.ThemeMode
import com.cal.app.data.settings.WeekStartDay
import com.cal.app.ui.MainUiState
import com.cal.app.ui.theme.CalRadius
import com.cal.app.ui.theme.CalSpacing
import com.cal.app.ui.theme.CalType
import com.cal.app.ui.theme.LocalCalColors
import com.cal.app.ui.theme.PresetCalendarHexes
import com.cal.app.ui.theme.parseHexColor

@Composable
fun CalendarsScreen(
    state: MainUiState,
    onToggleCalendar: (String, Boolean) -> Unit,
    onCreateCalendar: (String, String) -> Unit,
    onDeleteCalendar: (String) -> Unit,
    onConnectGoogle: () -> Unit,
    onImportIcsClick: () -> Unit,
    onImportDeviceClick: () -> Unit,
    onWeekStartChange: (WeekStartDay) -> Unit,
    onShowHijriChange: (Boolean) -> Unit,
    onShowWeekNumbersChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit
) {
    val colors = LocalCalColors.current
    var isEditing by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showWeekStartDialog by remember { mutableStateOf(false) }

    val eventCounts = remember(state.allEvents) {
        state.allEvents.groupingBy { it.calendarId }.eachCount()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(
            start = CalSpacing.md,
            end = CalSpacing.md,
            top = CalSpacing.sm,
            bottom = CalSpacing.dockBottomClearance
        ),
        verticalArrangement = Arrangement.spacedBy(CalSpacing.md)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Calendars",
                    style = CalType.display,
                    color = colors.textPrimary
                )
                Surface(
                    onClick = { isEditing = !isEditing },
                    shape = RoundedCornerShape(CalRadius.full),
                    color = colors.primaryContainer
                ) {
                    Text(
                        text = if (isEditing) "Done" else "Edit",
                        style = CalType.bodyBold,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Google Calendar connection & import bar
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CalRadius.md),
                color = colors.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(CalSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.settings.isGoogleConnected) {
                                "Google Calendar connected"
                            } else {
                                "Connect Google Calendar"
                            },
                            style = CalType.bodyBold,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (state.settings.isGoogleConnected) {
                                "Tap to refresh remote calendars"
                            } else {
                                "Sync your account or import .ics / device calendars"
                            },
                            style = CalType.caption,
                            color = colors.textSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = onImportIcsClick,
                            shape = RoundedCornerShape(CalRadius.full),
                            color = colors.surfaceMuted
                        ) {
                            Text(
                                text = ".ics",
                                style = CalType.caption,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        Surface(
                            onClick = onConnectGoogle,
                            shape = RoundedCornerShape(CalRadius.full),
                            color = colors.primary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = "Sync",
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (state.settings.isGoogleConnected) "Sync" else "Connect",
                                    style = CalType.caption,
                                    color = colors.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Calendars card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CalRadius.md),
                color = colors.surface
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    state.calendars.forEachIndexed { idx, cal ->
                        CalendarListRow(
                            calendar = cal,
                            eventCount = eventCounts[cal.id] ?: 0,
                            isEditing = isEditing,
                            onToggle = { onToggleCalendar(cal.id, !cal.isSelected) },
                            onDelete = { onDeleteCalendar(cal.id) }
                        )
                        if (idx < state.calendars.lastIndex) {
                            HorizontalDivider(
                                color = colors.border,
                                modifier = Modifier.padding(horizontal = CalSpacing.md)
                            )
                        }
                    }

                    if (isEditing) {
                        HorizontalDivider(color = colors.border)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCreateDialog = true }
                                .padding(CalSpacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = colors.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Add local calendar",
                                style = CalType.bodyBold,
                                color = colors.primary
                            )
                        }
                        HorizontalDivider(color = colors.border)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onImportDeviceClick() }
                                .padding(CalSpacing.md),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = colors.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Import device calendars",
                                style = CalType.bodyBold,
                                color = colors.primary
                            )
                        }
                    }
                }
            }
        }

        // DISPLAY section header
        item {
            Text(
                text = "DISPLAY",
                style = CalType.micro,
                color = colors.textSecondary,
                modifier = Modifier.padding(start = CalSpacing.xs, top = CalSpacing.xs)
            )
        }

        // Display settings card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CalRadius.md),
                color = colors.surface
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Week starts on
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showWeekStartDialog = true }
                            .padding(horizontal = CalSpacing.md, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Week starts on",
                            style = CalType.bodyBold,
                            color = colors.textPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = state.settings.weekStartDay.label,
                                style = CalType.bodyMedium,
                                color = colors.textSecondary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textSecondary
                            )
                        }
                    }

                    HorizontalDivider(
                        color = colors.border,
                        modifier = Modifier.padding(horizontal = CalSpacing.md)
                    )

                    // Show Hijri dates
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CalSpacing.md, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Show Hijri dates",
                            style = CalType.bodyBold,
                            color = colors.textPrimary
                        )
                        Switch(
                            checked = state.settings.showHijriDates,
                            onCheckedChange = onShowHijriChange,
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

                    // Show week numbers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CalSpacing.md, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Show week numbers",
                            style = CalType.bodyBold,
                            color = colors.textPrimary
                        )
                        Switch(
                            checked = state.settings.showWeekNumbers,
                            onCheckedChange = onShowWeekNumbersChange,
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

                    // Theme segmented pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CalSpacing.md, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Theme",
                            style = CalType.bodyBold,
                            color = colors.textPrimary
                        )
                        Surface(
                            shape = RoundedCornerShape(CalRadius.full),
                            color = colors.surfaceMuted
                        ) {
                            Row(modifier = Modifier.padding(3.dp)) {
                                ThemeMode.entries.forEach { mode ->
                                    val selected = mode == state.settings.themeMode
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(CalRadius.full))
                                            .background(
                                                if (selected) colors.primary else colors.surfaceMuted
                                            )
                                            .clickable { onThemeModeChange(mode) }
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = CalType.caption,
                                            color = if (selected) colors.onPrimary else colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showWeekStartDialog) {
        AlertDialog(
            onDismissRequest = { showWeekStartDialog = false },
            title = { Text("Week starts on", style = CalType.title) },
            text = {
                Column {
                    WeekStartDay.entries.forEach { day ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onWeekStartChange(day)
                                    showWeekStartDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(day.label, style = CalType.bodyBold)
                            if (day == state.settings.weekStartDay) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWeekStartDialog = false }) { Text("Close") }
            }
        )
    }

    if (showCreateDialog) {
        var calName by remember { mutableStateOf("") }
        var pickedHex by remember { mutableStateOf(PresetCalendarHexes.first()) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New calendar", style = CalType.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = calName,
                        onValueChange = { calName = it },
                        label = { Text("Calendar name") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PresetCalendarHexes.forEach { hex ->
                            val selected = hex == pickedHex
                            Surface(
                                onClick = { pickedHex = hex },
                                modifier = Modifier.size(32.dp),
                                shape = CircleShape,
                                color = parseHexColor(hex),
                                border = if (selected) BorderStroke(3.dp, colors.textPrimary) else null
                            ) {}
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (calName.isNotBlank()) {
                            onCreateCalendar(calName, pickedHex)
                            showCreateDialog = false
                        }
                    }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CalendarListRow(
    calendar: CalendarEntity,
    eventCount: Int,
    isEditing: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalCalColors.current
    val calColor = parseHexColor(calendar.colorHex)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = CalSpacing.md, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(26.dp),
            shape = RoundedCornerShape(8.dp),
            color = if (calendar.isSelected) calColor else colors.surface,
            border = if (!calendar.isSelected) BorderStroke(2.dp, calColor) else null
        ) {
            if (calendar.isSelected) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = calendar.summary,
            style = CalType.bodyBold,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f)
        )

        if (isEditing && !calendar.isRemote && !calendar.isPrimary) {
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete calendar",
                    tint = colors.danger
                )
            }
        } else {
            Text(
                text = if (!calendar.isSelected) {
                    "Hidden"
                } else {
                    "$eventCount ${if (eventCount == 1) "event" else "events"}"
                },
                style = CalType.caption,
                color = colors.textSecondary
            )
        }
    }
}
