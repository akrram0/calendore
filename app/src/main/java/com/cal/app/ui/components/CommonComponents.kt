package com.cal.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cal.app.data.local.CalendarEntity
import com.cal.app.ui.theme.CalRadius
import com.cal.app.ui.theme.CalSpacing
import com.cal.app.ui.theme.CalType
import com.cal.app.ui.theme.LocalCalColors
import com.cal.app.ui.theme.calendarToneFor
import com.cal.app.util.EventOccurrence
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class MainTab(val label: String, val icon: ImageVector) {
    CALENDAR("Calendar", Icons.Outlined.CalendarToday),
    AGENDA("Agenda", Icons.Outlined.ViewAgenda),
    CALENDARS("Calendars", Icons.Outlined.Layers),
    SEARCH("Search", Icons.Outlined.Search)
}

enum class CalendarMode(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month")
}

@Composable
fun FloatingBottomDock(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCalColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = CalSpacing.md, vertical = CalSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CalSpacing.sm)
    ) {
        Surface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(CalRadius.full),
            color = colors.surfaceElevated.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, colors.border),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CalSpacing.sm, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val active = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(CalRadius.full))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(CalRadius.full))
                                .background(
                                    if (active) colors.primaryContainer else colors.surfaceElevated.copy(alpha = 0f)
                                )
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (active) colors.primary else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = CalType.micro,
                            color = if (active) colors.primary else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Surface(
            onClick = onAddClick,
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(CalRadius.fab),
            color = colors.accentLime,
            contentColor = colors.onAccentLime,
            shadowElevation = 10.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "New event",
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
fun TodayBadgeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCalColors.current
    val day = LocalDate.now().dayOfMonth.toString()
    Surface(
        onClick = onClick,
        modifier = modifier.size(40.dp),
        shape = RoundedCornerShape(CalRadius.sm),
        color = colors.accentLime,
        contentColor = colors.onAccentLime
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = day, style = CalType.bodyBold)
        }
    }
}

@Composable
fun SegmentedModeSwitcher(
    selectedMode: CalendarMode,
    onSelectMode: (CalendarMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalCalColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CalRadius.full),
        color = colors.surfaceMuted
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CalendarMode.entries.forEach { mode ->
                val selected = mode == selectedMode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(CalRadius.full))
                        .background(
                            if (selected) colors.primary else colors.surfaceMuted
                        )
                        .clickable { onSelectMode(mode) },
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

@Composable
fun EventPillCard(
    occurrence: EventOccurrence,
    calendar: CalendarEntity?,
    onClick: () -> Unit,
    trailingTime: String? = null,
    subtitleOverride: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalCalColors.current
    val tone = calendarToneFor(calendar?.colorHex ?: "#4736D1", colors.isDark)
    val calName = calendar?.summary ?: "Calendar"
    val subtitle = subtitleOverride ?: buildString {
        append(calName)
        if (occurrence.event.location.isNotBlank()) {
            append(" · ")
            append(occurrence.event.location)
        }
    }

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CalRadius.md),
        color = tone.tint
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CalSpacing.md, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(tone.base)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = occurrence.event.title,
                    style = CalType.bodyBold,
                    color = tone.onTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = CalType.caption,
                    color = tone.onTint.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailingTime != null) {
                Spacer(modifier = Modifier.width(CalSpacing.sm))
                Text(
                    text = trailingTime,
                    style = CalType.bodyBold,
                    color = tone.onTint
                )
            }
        }
    }
}

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

fun formatTimeRange(
    startMillis: Long,
    endMillis: Long,
    isAllDay: Boolean,
    zoneId: ZoneId = ZoneId.systemDefault()
): Pair<String, String> {
    if (isAllDay) return "All day" to ""
    val start = Instant.ofEpochMilli(startMillis).atZone(zoneId).toLocalTime()
    val end = Instant.ofEpochMilli(endMillis).atZone(zoneId).toLocalTime()
    return start.format(timeFormatter) to end.format(timeFormatter)
}

fun formatSingleTime(millis: Long, isAllDay: Boolean, zoneId: ZoneId = ZoneId.systemDefault()): String {
    if (isAllDay) return "All day"
    return Instant.ofEpochMilli(millis).atZone(zoneId).toLocalTime().format(timeFormatter)
}
