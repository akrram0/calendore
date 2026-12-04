package com.cal.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.cal.app.ui.MainUiState
import com.cal.app.ui.components.EventPillCard
import com.cal.app.ui.components.formatSingleTime
import com.cal.app.ui.theme.CalRadius
import com.cal.app.ui.theme.CalSpacing
import com.cal.app.ui.theme.CalType
import com.cal.app.ui.theme.LocalCalColors
import com.cal.app.util.EventOccurrence
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SearchScreen(
    state: MainUiState,
    onEventClick: (EventOccurrence) -> Unit
) {
    val colors = LocalCalColors.current
    val zone = ZoneId.systemDefault()
    var query by remember { mutableStateOf("") }
    val calendarMap = remember(state.calendars) { state.calendars.associateBy { it.id } }

    val results = remember(state.allEvents, query) {
        val q = query.trim().lowercase()
        val matched = if (q.isEmpty()) {
            state.allEvents.take(20)
        } else {
            state.allEvents.filter { ev ->
                ev.title.lowercase().contains(q) ||
                    ev.location.lowercase().contains(q) ||
                    ev.description.lowercase().contains(q)
            }
        }
        matched.map { ev ->
            EventOccurrence(
                event = ev,
                startMillis = ev.startEpochMillis,
                endMillis = ev.endEpochMillis,
                instanceKey = "${ev.id}_${ev.startEpochMillis}"
            )
        }
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        Text(
            text = "Search",
            style = CalType.display,
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = CalSpacing.md, vertical = CalSpacing.sm)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CalSpacing.md),
            shape = RoundedCornerShape(CalRadius.full),
            color = colors.surfaceMuted
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CalSpacing.md, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = colors.textSecondary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Search events, locations, notes",
                            style = CalType.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = CalType.bodyMedium.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { query = "" },
                        modifier = Modifier.height(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear search",
                            tint = colors.textSecondary
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(CalSpacing.md))

        if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(CalSpacing.lg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching events found.",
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
                    bottom = CalSpacing.dockBottomClearance
                ),
                verticalArrangement = Arrangement.spacedBy(CalSpacing.sm)
            ) {
                items(results, key = { it.instanceKey }) { occ ->
                    val dateLabel = Instant.ofEpochMilli(occ.startMillis)
                        .atZone(zone)
                        .toLocalDate()
                        .format(dateFormatter)
                    val timeLabel = formatSingleTime(occ.startMillis, occ.event.isAllDay, zone)
                    EventPillCard(
                        occurrence = occ,
                        calendar = calendarMap[occ.event.calendarId],
                        onClick = { onEventClick(occ) },
                        trailingTime = timeLabel,
                        subtitleOverride = buildString {
                            append(dateLabel)
                            if (occ.event.location.isNotBlank()) {
                                append(" · ")
                                append(occ.event.location)
                            }
                        }
                    )
                }
            }
        }
    }
}
