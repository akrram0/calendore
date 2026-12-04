package com.cal.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cal.app.data.local.CalendarEntity
import com.cal.app.ui.MainUiState
import com.cal.app.ui.components.CalendarMode
import com.cal.app.ui.components.EventPillCard
import com.cal.app.ui.components.SegmentedModeSwitcher
import com.cal.app.ui.components.TodayBadgeButton
import com.cal.app.ui.components.formatTimeRange
import com.cal.app.ui.theme.CalRadius
import com.cal.app.ui.theme.CalSpacing
import com.cal.app.ui.theme.CalType
import com.cal.app.ui.theme.LocalCalColors
import com.cal.app.ui.theme.calendarToneFor
import com.cal.app.util.EventOccurrence
import com.cal.app.util.HijriHelper
import com.cal.app.util.RecurrenceHelper
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarScreen(
    state: MainUiState,
    onSelectMode: (CalendarMode) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onChangeMonth: (Long) -> Unit,
    onJumpToToday: () -> Unit,
    onEventClick: (EventOccurrence) -> Unit
) {
    val colors = LocalCalColors.current
    val zone = ZoneId.systemDefault()
    val calendarMap = remember(state.calendars) { state.calendars.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CalSpacing.md, vertical = CalSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                if (state.calendarMode == CalendarMode.DAY) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(CalRadius.sm))
                            .clickable { onSelectMode(CalendarMode.MONTH) }
                            .padding(vertical = 2.dp, horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Back to month",
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = state.selectedDate.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH),
                            style = CalType.bodyBold,
                            color = colors.primary
                        )
                    }
                    Text(
                        text = state.selectedDate.format(
                            DateTimeFormatter.ofPattern("EEEE, d MMM", Locale.ENGLISH)
                        ),
                        style = CalType.display,
                        color = colors.textPrimary
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = colors.textPrimary)) {
                                    append(
                                        state.visibleMonth.month.getDisplayName(
                                            TextStyle.FULL,
                                            Locale.ENGLISH
                                        )
                                    )
                                    append(" ")
                                }
                                withStyle(SpanStyle(color = colors.textSecondary)) {
                                    append(state.visibleMonth.year.toString())
                                }
                            },
                            style = CalType.display
                        )
                        IconButton(
                            onClick = { onChangeMonth(-1) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous month",
                                tint = colors.textSecondary
                            )
                        }
                        IconButton(
                            onClick = { onChangeMonth(1) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next month",
                                tint = colors.textSecondary
                            )
                        }
                    }
                }
                if (state.settings.showHijriDates) {
                    Text(
                        text = HijriHelper.formattedHijriDate(state.selectedDate),
                        style = CalType.micro,
                        color = colors.textSecondary
                    )
                }
            }

            TodayBadgeButton(onClick = onJumpToToday)
        }

        // Persistent Day | Week | Month segmented pill
        SegmentedModeSwitcher(
            selectedMode = state.calendarMode,
            onSelectMode = onSelectMode,
            modifier = Modifier.padding(horizontal = CalSpacing.md)
        )

        Spacer(modifier = Modifier.height(CalSpacing.sm))

        when (state.calendarMode) {
            CalendarMode.MONTH -> MonthContent(
                state = state,
                calendarMap = calendarMap,
                zone = zone,
                onSelectDate = onSelectDate,
                onEventClick = onEventClick
            )
            CalendarMode.DAY -> DayContent(
                state = state,
                calendarMap = calendarMap,
                zone = zone,
                onSelectDate = onSelectDate,
                onEventClick = onEventClick
            )
            CalendarMode.WEEK -> WeekContent(
                state = state,
                calendarMap = calendarMap,
                zone = zone,
                onSelectDate = {
                    onSelectDate(it)
                    onSelectMode(CalendarMode.DAY)
                },
                onEventClick = onEventClick
            )
        }
    }
}

@Composable
private fun MonthContent(
    state: MainUiState,
    calendarMap: Map<String, CalendarEntity>,
    zone: ZoneId,
    onSelectDate: (LocalDate) -> Unit,
    onEventClick: (EventOccurrence) -> Unit
) {
    val colors = LocalCalColors.current
    val firstDay = state.settings.weekStartDay.dayOfWeek
    val gridDates = remember(state.visibleMonth, firstDay) {
        HijriHelper.monthGridDates(state.visibleMonth, firstDay)
    }
    val rangeStart = gridDates.first().atStartOfDay(zone).toInstant().toEpochMilli()
    val rangeEnd = gridDates.last().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val monthOccurrences = remember(state.visibleEvents, rangeStart, rangeEnd) {
        RecurrenceHelper.expandEvents(state.visibleEvents, rangeStart, rangeEnd, zone)
    }
    val selectedDayEvents = remember(monthOccurrences, state.selectedDate) {
        RecurrenceHelper.occurrencesOnDate(monthOccurrences, state.selectedDate, zone)
    }
    val today = LocalDate.now(zone)
    val orderedDays = remember(firstDay) { HijriHelper.orderedDaysOfWeek(firstDay) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = CalSpacing.dockBottomClearance)
    ) {
        // Weekday header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CalSpacing.md, vertical = CalSpacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.settings.showWeekNumbers) {
                    Text(
                        text = "Wk",
                        style = CalType.micro,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(26.dp)
                    )
                }
                orderedDays.forEach { day ->
                    Text(
                        text = HijriHelper.shortDayInitial(day),
                        style = CalType.micro,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Calendar grid rows
        val weeks = gridDates.chunked(7)
        items(weeks) { week ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CalSpacing.md, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.settings.showWeekNumbers) {
                    Text(
                        text = HijriHelper.weekNumber(week.first(), firstDay).toString(),
                        style = CalType.micro,
                        color = colors.textSecondary.copy(alpha = 0.75f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(26.dp)
                    )
                }
                week.forEach { date ->
                    val inMonth = date.month == state.visibleMonth.month
                    val isSelected = date == state.selectedDate
                    val isToday = date == today
                    val dayOccs = remember(monthOccurrences, date) {
                        RecurrenceHelper.occurrencesOnDate(monthOccurrences, date, zone)
                    }
                    val dotColors = dayOccs
                        .mapNotNull { calendarMap[it.event.calendarId]?.colorHex }
                        .distinct()
                        .take(3)

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (state.settings.showHijriDates) 54.dp else 48.dp)
                            .clip(RoundedCornerShape(CalRadius.sm))
                            .clickable { onSelectDate(date) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(CalRadius.sm))
                                .background(
                                    when {
                                        isSelected -> colors.primary
                                        isToday -> colors.primaryContainer
                                        else -> colors.background.copy(alpha = 0f)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = date.dayOfMonth.toString(),
                                    style = CalType.bodyBold,
                                    color = when {
                                        isSelected -> colors.onPrimary
                                        isToday -> colors.primary
                                        inMonth -> colors.textPrimary
                                        else -> colors.textSecondary.copy(alpha = 0.5f)
                                    }
                                )
                                if (state.settings.showHijriDates) {
                                    Text(
                                        text = HijriHelper.dayNumber(date).toString(),
                                        fontSize = 9.sp,
                                        lineHeight = 10.sp,
                                        color = when {
                                            isSelected -> colors.onPrimary.copy(alpha = 0.8f)
                                            inMonth -> colors.textSecondary
                                            else -> colors.textSecondary.copy(alpha = 0.45f)
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.height(5.dp)
                        ) {
                            dotColors.forEach { hex ->
                                val tone = calendarToneFor(hex, colors.isDark)
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(tone.base)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Selected day events section header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CalSpacing.md, vertical = CalSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = state.selectedDate.format(
                        DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)
                    ),
                    style = CalType.title,
                    color = colors.textPrimary
                )
                Surface(
                    shape = RoundedCornerShape(CalRadius.full),
                    color = colors.primaryContainer
                ) {
                    val count = selectedDayEvents.size
                    Text(
                        text = "$count ${if (count == 1) "event" else "events"}",
                        style = CalType.caption,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        if (selectedDayEvents.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CalSpacing.md),
                    shape = RoundedCornerShape(CalRadius.md),
                    color = colors.surface
                ) {
                    Text(
                        text = "No events scheduled for this day.",
                        style = CalType.bodyMedium,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(CalSpacing.md)
                    )
                }
            }
        } else {
            items(selectedDayEvents, key = { it.instanceKey }) { occ ->
                val (startText, endText) = formatTimeRange(
                    occ.startMillis,
                    occ.endMillis,
                    occ.event.isAllDay,
                    zone
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CalSpacing.md, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.width(52.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = startText,
                            style = CalType.caption,
                            color = colors.textPrimary
                        )
                        if (endText.isNotBlank()) {
                            Text(
                                text = endText,
                                style = CalType.micro,
                                color = colors.textSecondary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    EventPillCard(
                        occurrence = occ,
                        calendar = calendarMap[occ.event.calendarId],
                        onClick = { onEventClick(occ) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun DayContent(
    state: MainUiState,
    calendarMap: Map<String, CalendarEntity>,
    zone: ZoneId,
    onSelectDate: (LocalDate) -> Unit,
    onEventClick: (EventOccurrence) -> Unit
) {
    val colors = LocalCalColors.current
    val firstDay = state.settings.weekStartDay.dayOfWeek
    val weekDates = remember(state.selectedDate, firstDay) {
        HijriHelper.weekDatesContaining(state.selectedDate, firstDay)
    }
    val dayStart = state.selectedDate.atStartOfDay(zone).toInstant().toEpochMilli()
    val dayEnd = state.selectedDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val dayOccurrences = remember(state.visibleEvents, dayStart, dayEnd) {
        RecurrenceHelper.expandEvents(state.visibleEvents, dayStart, dayEnd, zone)
    }
    val allDayEvents = remember(dayOccurrences) { dayOccurrences.filter { it.event.isAllDay } }
    val placements = remember(dayOccurrences) { RecurrenceHelper.computeTimelinePlacements(dayOccurrences) }

    val hourHeight = 64.dp
    val topGutterPadding = 16.dp
    val scrollState = rememberScrollState()
    val density = LocalDensity.current
    LaunchedEffect(state.selectedDate) {
        // Scroll to 08:00 cleanly so top hours are never clipped
        val targetPx = with(density) { (hourHeight * 8).toPx().toInt() }
        scrollState.scrollTo(targetPx)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Week strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CalSpacing.md, vertical = CalSpacing.xs),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weekDates.forEach { date ->
                val isSelected = date == state.selectedDate
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(CalRadius.md))
                        .background(if (isSelected) colors.primary else colors.background.copy(alpha = 0f))
                        .clickable { onSelectDate(date) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = HijriHelper.shortDayInitial(date.dayOfWeek),
                        style = CalType.micro,
                        color = if (isSelected) colors.onPrimary.copy(alpha = 0.8f) else colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = CalType.bodyBold,
                        color = if (isSelected) colors.onPrimary else colors.textPrimary
                    )
                }
            }
        }

        // All-day banner if present
        if (allDayEvents.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CalSpacing.md, vertical = CalSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                allDayEvents.forEach { occ ->
                    EventPillCard(
                        occurrence = occ,
                        calendar = calendarMap[occ.event.calendarId],
                        onClick = { onEventClick(occ) },
                        trailingTime = "All day"
                    )
                }
            }
        }

        HorizontalDivider(color = colors.border)

        // Scrollable 24-hour timeline with top padding & bottom dock clearance
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = CalSpacing.dockBottomClearance)
        ) {
            val totalHeight = topGutterPadding + hourHeight * 24
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeight)
            ) {
                // 1) Hour rows and horizontal lines
                for (hour in 0..23) {
                    val yOffset = topGutterPadding + hourHeight * hour
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = yOffset)
                            .padding(horizontal = CalSpacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(Locale.ENGLISH, "%02d:00", hour),
                            style = CalType.micro,
                            color = colors.textSecondary,
                            modifier = Modifier.width(44.dp)
                        )
                        HorizontalDivider(
                            color = colors.border,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 2) Current-time indicator rendered BEFORE cards so it never slices across card text
                if (state.selectedDate == LocalDate.now(zone)) {
                    val now = LocalTime.now(zone)
                    val minutes = now.hour * 60 + now.minute
                    val nowY = topGutterPadding + hourHeight * (minutes / 60f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = nowY - 9.dp)
                            .padding(start = 6.dp, end = CalSpacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(CalRadius.full),
                            color = colors.danger
                        ) {
                            Text(
                                text = now.format(DateTimeFormatter.ofPattern("HH:mm")),
                                fontSize = 10.sp,
                                color = colors.onPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(2.dp)
                                .background(colors.danger)
                        )
                    }
                }

                // 3) Event cards with column splitting & compact short-block handling
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 60.dp, end = CalSpacing.md)
                ) {
                    val usableWidth = maxWidth
                    placements.forEach { placement ->
                        val occ = placement.occurrence
                        val startTime = Instant.ofEpochMilli(maxOf(occ.startMillis, dayStart))
                            .atZone(zone).toLocalTime()
                        val endTime = Instant.ofEpochMilli(minOf(occ.endMillis, dayEnd))
                            .atZone(zone).toLocalTime()

                        val startMin = startTime.hour * 60 + startTime.minute
                        val rawEndMin = if (endTime == LocalTime.MIDNIGHT && occ.endMillis >= dayEnd) {
                            1440
                        } else {
                            endTime.hour * 60 + endTime.minute
                        }
                        val durationMin = (rawEndMin - startMin).coerceAtLeast(15)
                        val blockY: Dp = topGutterPadding + hourHeight * (startMin / 60f)
                        val rawHeight: Dp = hourHeight * (durationMin / 60f)
                        val blockHeight: Dp = maxOf(rawHeight, 44.dp)

                        val colWidth = usableWidth / placement.columnCount
                        val colX = colWidth * placement.columnIndex

                        val tone = calendarToneFor(
                            calendarMap[occ.event.calendarId]?.colorHex ?: "#4736D1",
                            colors.isDark
                        )
                        val (sStr, eStr) = formatTimeRange(occ.startMillis, occ.endMillis, false, zone)
                        val isCompact = durationMin <= 45

                        Surface(
                            onClick = { onEventClick(occ) },
                            modifier = Modifier
                                .offset(x = colX, y = blockY)
                                .width((colWidth - 4.dp).coerceAtLeast(48.dp))
                                .height(blockHeight),
                            shape = RoundedCornerShape(CalRadius.md),
                            color = tone.tint
                        ) {
                            if (isCompact) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${occ.event.title} · $sStr–$eStr",
                                        style = CalType.caption,
                                        color = tone.onTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.Top
                                ) {
                                    Text(
                                        text = occ.event.title,
                                        style = CalType.bodyBold,
                                        color = tone.onTint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val meta = buildString {
                                        append("$sStr – $eStr")
                                        if (occ.event.location.isNotBlank()) {
                                            append(" · ")
                                            append(occ.event.location)
                                        }
                                    }
                                    Text(
                                        text = meta,
                                        style = CalType.caption,
                                        color = tone.onTint.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
private fun WeekContent(
    state: MainUiState,
    calendarMap: Map<String, CalendarEntity>,
    zone: ZoneId,
    onSelectDate: (LocalDate) -> Unit,
    onEventClick: (EventOccurrence) -> Unit
) {
    val colors = LocalCalColors.current
    val firstDay = state.settings.weekStartDay.dayOfWeek
    val weekDates = remember(state.selectedDate, firstDay) {
        HijriHelper.weekDatesContaining(state.selectedDate, firstDay)
    }
    val rangeStart = weekDates.first().atStartOfDay(zone).toInstant().toEpochMilli()
    val rangeEnd = weekDates.last().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val weekOccurrences = remember(state.visibleEvents, rangeStart, rangeEnd) {
        RecurrenceHelper.expandEvents(state.visibleEvents, rangeStart, rangeEnd, zone)
    }
    val today = LocalDate.now(zone)
    val hourHeight = 52.dp
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    LaunchedEffect(weekDates) {
        scrollState.scrollTo(with(density) { (hourHeight * 8).toPx().toInt() })
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 44.dp, end = CalSpacing.sm, top = 4.dp, bottom = 6.dp)
        ) {
            weekDates.forEach { date ->
                val isSelected = date == state.selectedDate
                val isToday = date == today
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(CalRadius.sm))
                        .background(
                            when {
                                isSelected -> colors.primary
                                isToday -> colors.primaryContainer
                                else -> colors.background.copy(alpha = 0f)
                            }
                        )
                        .clickable { onSelectDate(date) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = HijriHelper.shortDayInitial(date.dayOfWeek),
                        style = CalType.micro,
                        color = if (isSelected) colors.onPrimary else colors.textSecondary
                    )
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = CalType.caption,
                        color = if (isSelected) colors.onPrimary else colors.textPrimary
                    )
                }
            }
        }

        HorizontalDivider(color = colors.border)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = CalSpacing.dockBottomClearance)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp + hourHeight * 24)
            ) {
                for (hour in 0..23) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = 12.dp + hourHeight * hour)
                            .padding(start = CalSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = String.format(Locale.ENGLISH, "%02d", hour),
                            style = CalType.micro,
                            color = colors.textSecondary,
                            modifier = Modifier.width(34.dp)
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.weight(1f))
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 42.dp, end = CalSpacing.sm)
                ) {
                    weekDates.forEach { date ->
                        val dayStart = date.atStartOfDay(zone).toInstant().toEpochMilli()
                        val dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                        val dayTimed = RecurrenceHelper.occurrencesOnDate(weekOccurrences, date, zone)
                            .filter { !it.event.isAllDay }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(12.dp + hourHeight * 24)
                                .border(0.5.dp, colors.border.copy(alpha = 0.45f))
                        ) {
                            dayTimed.forEach { occ ->
                                val st = Instant.ofEpochMilli(maxOf(occ.startMillis, dayStart))
                                    .atZone(zone).toLocalTime()
                                val et = Instant.ofEpochMilli(minOf(occ.endMillis, dayEnd))
                                    .atZone(zone).toLocalTime()
                                val sMin = st.hour * 60 + st.minute
                                val eMin = if (et == LocalTime.MIDNIGHT && occ.endMillis >= dayEnd) 1440 else et.hour * 60 + et.minute
                                val dur = (eMin - sMin).coerceAtLeast(30)
                                val tone = calendarToneFor(
                                    calendarMap[occ.event.calendarId]?.colorHex ?: "#4736D1",
                                    colors.isDark
                                )
                                Surface(
                                    onClick = { onEventClick(occ) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp)
                                        .offset(y = 12.dp + hourHeight * (sMin / 60f))
                                        .height(maxOf(hourHeight * (dur / 60f), 26.dp)),
                                    shape = RoundedCornerShape(8.dp),
                                    color = tone.tint
                                ) {
                                    Text(
                                        text = occ.event.title,
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        color = tone.onTint,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(4.dp)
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
