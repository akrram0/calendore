package com.cal.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.cal.app.ui.MainUiState
import com.cal.app.ui.components.EventPillCard
import com.cal.app.ui.components.formatSingleTime
import com.cal.app.ui.theme.CalRadius
import com.cal.app.ui.theme.CalSpacing
import com.cal.app.ui.theme.CalType
import com.cal.app.ui.theme.LocalCalColors
import com.cal.app.ui.theme.calendarToneFor
import com.cal.app.util.EventOccurrence
import com.cal.app.util.RecurrenceHelper
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun AgendaScreen(
    state: MainUiState,
    onEventClick: (EventOccurrence) -> Unit,
    onSyncClick: () -> Unit
) {
    val colors = LocalCalColors.current
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    var selectedCalendarFilter by remember { mutableStateOf<String?>(null) }

    val calendarMap = remember(state.calendars) { state.calendars.associateBy { it.id } }
    val rangeStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val rangeEnd = today.plusDays(60).atStartOfDay(zone).toInstant().toEpochMilli()

    val groupedByDate = remember(state.visibleEvents, selectedCalendarFilter, rangeStart, rangeEnd) {
        val filteredEvents = if (selectedCalendarFilter == null) {
            state.visibleEvents
        } else {
            state.visibleEvents.filter { it.calendarId == selectedCalendarFilter }
        }
        val occurrences = RecurrenceHelper.expandEvents(filteredEvents, rangeStart, rangeEnd, zone)
        occurrences.groupBy { occ ->
            Instant.ofEpochMilli(maxOf(occ.startMillis, rangeStart))
                .atZone(zone)
                .toLocalDate()
        }.toSortedMap()
    }

    val nowMillis = System.currentTimeMillis()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CalSpacing.md, vertical = CalSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Agenda",
                style = CalType.display,
                color = colors.textPrimary
            )
            Surface(
                onClick = onSyncClick,
                shape = RoundedCornerShape(CalRadius.full),
                color = colors.surfaceMuted
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = colors.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = "Sync Google Calendar",
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.settings.isGoogleConnected) "Synced" else "Sync Google",
                        style = CalType.caption,
                        color = colors.textPrimary
                    )
                }
            }
        }

        // Calendar filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = CalSpacing.md, vertical = CalSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(CalSpacing.sm)
        ) {
            val allActive = selectedCalendarFilter == null
            Surface(
                onClick = { selectedCalendarFilter = null },
                shape = RoundedCornerShape(CalRadius.full),
                color = if (allActive) colors.primary else colors.surfaceMuted
            ) {
                Text(
                    text = "All",
                    style = CalType.caption,
                    color = if (allActive) colors.onPrimary else colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            state.calendars.filter { it.isSelected }.forEach { cal ->
                val active = selectedCalendarFilter == cal.id
                val tone = calendarToneFor(cal.colorHex, colors.isDark)
                Surface(
                    onClick = {
                        selectedCalendarFilter = if (active) null else cal.id
                    },
                    shape = RoundedCornerShape(CalRadius.full),
                    color = if (active) tone.base else tone.tint
                ) {
                    Text(
                        text = cal.summary,
                        style = CalType.caption,
                        color = if (active) tone.onBase else tone.onTint,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(CalSpacing.sm))

        if (groupedByDate.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(CalSpacing.lg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No upcoming events in the next 60 days.",
                    style = CalType.bodyMedium,
                    color = colors.textSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = CalSpacing.md,
                    end = CalSpacing.md,
                    top = CalSpacing.xs,
                    bottom = CalSpacing.dockBottomClearance
                ),
                verticalArrangement = Arrangement.spacedBy(CalSpacing.md)
            ) {
                items(groupedByDate.entries.toList(), key = { it.key.toEpochDay() }) { (date, occs) ->
                    val isToday = date == today
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left date badge
                        Surface(
                            modifier = Modifier.width(52.dp),
                            shape = RoundedCornerShape(CalRadius.md),
                            color = if (isToday) colors.primary else colors.surface
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = date.dayOfWeek.getDisplayName(
                                        TextStyle.SHORT,
                                        Locale.ENGLISH
                                    ).uppercase(),
                                    style = CalType.micro,
                                    color = if (isToday) colors.onPrimary.copy(alpha = 0.85f) else colors.textSecondary
                                )
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = CalType.title,
                                    color = if (isToday) colors.onPrimary else colors.textPrimary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(CalSpacing.sm)
                        ) {
                            occs.forEach { occ ->
                                val cal = calendarMap[occ.event.calendarId]
                                val isNow = !occ.event.isAllDay &&
                                    nowMillis in occ.startMillis..occ.endMillis
                                val subtitle = buildString {
                                    append(if (isNow) "Now" else (cal?.summary ?: "Calendar"))
                                    if (occ.event.location.isNotBlank()) {
                                        append(" · ")
                                        append(occ.event.location)
                                    }
                                }
                                EventPillCard(
                                    occurrence = occ,
                                    calendar = cal,
                                    onClick = { onEventClick(occ) },
                                    trailingTime = formatSingleTime(occ.startMillis, occ.event.isAllDay, zone),
                                    subtitleOverride = subtitle
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
