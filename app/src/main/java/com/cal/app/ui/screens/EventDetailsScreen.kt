package com.cal.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cal.app.data.local.CalendarEntity
import com.cal.app.data.local.EventEntity
import com.cal.app.data.remote.GoogleCalendarMapper
import com.cal.app.ui.components.formatTimeRange
import com.cal.app.ui.theme.CalRadius
import com.cal.app.ui.theme.CalSpacing
import com.cal.app.ui.theme.CalType
import com.cal.app.ui.theme.LocalCalColors
import com.cal.app.ui.theme.calendarToneFor
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val avatarPalette = listOf(
    Color(0xFFF8B49B),
    Color(0xFFCEEE3A),
    Color(0xFFD1E5FE),
    Color(0xFFE0D7FF)
)

@Composable
fun EventDetailsScreen(
    event: EventEntity,
    occurrenceStartMillis: Long,
    occurrenceEndMillis: Long,
    calendar: CalendarEntity?,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalCalColors.current
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val tone = calendarToneFor(calendar?.colorHex ?: "#4736D1", colors.isDark)
    val attendees = remember(event.attendeesJson) {
        GoogleCalendarMapper.decodeAttendees(event.attendeesJson)
    }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val dateLabel = remember(occurrenceStartMillis) {
        Instant.ofEpochMilli(occurrenceStartMillis)
            .atZone(zone)
            .toLocalDate()
            .format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH))
    }
    val (sStr, eStr) = remember(occurrenceStartMillis, occurrenceEndMillis, event.isAllDay) {
        formatTimeRange(occurrenceStartMillis, occurrenceEndMillis, event.isAllDay, zone)
    }
    val timeSummary = if (event.isAllDay) "$dateLabel · All day" else "$dateLabel · $sStr – $eStr"
    val relativeBadge = remember(occurrenceStartMillis, occurrenceEndMillis) {
        val now = System.currentTimeMillis()
        when {
            now in occurrenceStartMillis..occurrenceEndMillis -> "Now"
            occurrenceStartMillis > now -> {
                val mins = Duration.ofMillis(occurrenceStartMillis - now).toMinutes()
                val h = mins / 60
                val m = mins % 60
                when {
                    h >= 24 -> "in ${h / 24}d"
                    h > 0 && m > 0 -> "in ${h}h ${m}m"
                    h > 0 -> "in ${h}h"
                    else -> "in ${m.coerceAtLeast(1)}m"
                }
            }
            else -> null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top navigation bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CalSpacing.md, vertical = CalSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBack,
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = colors.surface
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Back",
                        tint = colors.textPrimary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(CalSpacing.sm)) {
                if (calendar?.isReadOnly != true) {
                    Surface(
                        onClick = onEdit,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = colors.surface
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit event",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Box {
                    Surface(
                        onClick = { showOverflowMenu = true },
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = colors.surface
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "More options",
                                tint = colors.textPrimary
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Share event details") },
                            onClick = {
                                showOverflowMenu = false
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${event.title}\n$timeSummary\n${event.location}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(share, "Share event"))
                            }
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = CalSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CalSpacing.md)
        ) {
            // Hero Banner Card with adaptive text contrast
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CalRadius.lg),
                color = tone.base
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = tone.onBase.copy(alpha = 0.12f),
                            radius = size.width * 0.28f,
                            center = Offset(size.width * 0.85f, size.height * 0.25f)
                        )
                        drawCircle(
                            color = tone.onBase.copy(alpha = 0.08f),
                            radius = size.width * 0.22f,
                            center = Offset(size.width * 0.92f, size.height * 0.65f)
                        )
                    }

                    Column(modifier = Modifier.padding(CalSpacing.lg)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(CalSpacing.sm)) {
                            Surface(
                                shape = RoundedCornerShape(CalRadius.full),
                                color = tone.onBase.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(tone.onBase)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = calendar?.summary ?: "Calendar",
                                        style = CalType.caption,
                                        color = tone.onBase
                                    )
                                }
                            }
                            if (relativeBadge != null) {
                                Surface(
                                    shape = RoundedCornerShape(CalRadius.full),
                                    color = colors.accentLime
                                ) {
                                    Text(
                                        text = relativeBadge,
                                        style = CalType.caption,
                                        color = colors.onAccentLime,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(CalSpacing.lg))

                        Text(
                            text = event.title,
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            style = CalType.display,
                            color = tone.onBase
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = timeSummary,
                            style = CalType.bodyMedium,
                            color = tone.onBase.copy(alpha = 0.86f)
                        )
                    }
                }
            }

            // Metadata details card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(CalRadius.md),
                color = colors.surface
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (event.location.isNotBlank() || event.meetingUrl.isNotBlank()) {
                        DetailItemRow(
                            icon = if (event.meetingUrl.isNotBlank()) Icons.Outlined.Videocam else Icons.Outlined.LocationOn,
                            iconBg = colors.primaryContainer,
                            iconTint = colors.primary,
                            label = "Location",
                            value = event.location.ifBlank { event.meetingUrl }
                        )
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = CalSpacing.md))
                    }

                    DetailItemRow(
                        icon = Icons.Outlined.NotificationsNone,
                        iconBg = Color(0xFFFDEBC8),
                        iconTint = Color(0xFF8C5A00),
                        label = "Alert",
                        value = when (val m = event.alertMinutesBefore) {
                            null -> "None"
                            0 -> "At time of event"
                            60 -> "1 hour before"
                            else -> "$m minutes before"
                        }
                    )

                    HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = CalSpacing.md))

                    DetailItemRow(
                        icon = Icons.Outlined.CalendarToday,
                        iconBg = Color(0xFFDCEBFB),
                        iconTint = Color(0xFF1E5CB3),
                        label = "Calendar",
                        value = calendar?.summary ?: "Calendar"
                    )

                    if (attendees.isNotEmpty()) {
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = CalSpacing.md))
                        val acceptedCount = attendees.count { it.responseStatus == "accepted" }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CalSpacing.md, vertical = 14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(CalRadius.sm))
                                    .background(Color(0xFFFCE0D7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PeopleOutline,
                                    contentDescription = null,
                                    tint = Color(0xFFB33219),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${attendees.size} people · $acceptedCount accepted",
                                    style = CalType.caption,
                                    color = colors.textSecondary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    attendees.take(4).forEachIndexed { idx, att ->
                                        val initial = (att.displayName.ifBlank { att.email })
                                            .firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                                        Surface(
                                            modifier = Modifier
                                                .offset(x = (-6 * idx).dp)
                                                .size(32.dp),
                                            shape = CircleShape,
                                            color = avatarPalette[idx % avatarPalette.size]
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = initial,
                                                    style = CalType.bodyBold,
                                                    color = Color(0xFF18181B)
                                                )
                                            }
                                        }
                                    }
                                    if (attendees.size > 4) {
                                        Text(
                                            text = "+${attendees.size - 4}",
                                            style = CalType.bodyBold,
                                            color = colors.textSecondary,
                                            modifier = Modifier.offset(x = (-14).dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (event.description.isNotBlank()) {
                        HorizontalDivider(color = colors.border, modifier = Modifier.padding(horizontal = CalSpacing.md))
                        DetailItemRow(
                            icon = Icons.Outlined.Description,
                            iconBg = Color(0xFFE5F2C9),
                            iconTint = Color(0xFF385400),
                            label = "Notes",
                            value = event.description
                        )
                    }
                }
            }
        }

        // Bottom conditional CTA + Delete button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CalSpacing.md, vertical = CalSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(CalSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val hasMeet = event.meetingUrl.isNotBlank()
            val hasMapLoc = !hasMeet && event.location.isNotBlank()
            val primaryLabel = when {
                hasMeet -> "Join call"
                hasMapLoc -> "Open location"
                else -> "Edit event"
            }

            Button(
                onClick = {
                    when {
                        hasMeet -> runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(event.meetingUrl)))
                        }
                        hasMapLoc -> runCatching {
                            val geo = Uri.parse("geo:0,0?q=${Uri.encode(event.location)}")
                            context.startActivity(Intent(Intent.ACTION_VIEW, geo))
                        }
                        else -> onEdit()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp),
                shape = RoundedCornerShape(CalRadius.full),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            ) {
                if (hasMeet) {
                    Icon(
                        imageVector = Icons.Outlined.Videocam,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = primaryLabel, style = CalType.bodyBold)
            }

            if (calendar?.isReadOnly != true) {
                Surface(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.size(54.dp),
                    shape = RoundedCornerShape(CalRadius.md),
                    color = colors.dangerContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete event",
                            tint = colors.danger
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete event?", style = CalType.title) },
            text = { Text("\"${event.title}\" will be removed from this calendar.", style = CalType.bodyMedium) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDelete()
                }) {
                    Text("Delete", color = colors.danger, style = CalType.bodyBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DetailItemRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    value: String
) {
    val colors = LocalCalColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CalSpacing.md, vertical = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(CalRadius.sm))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = CalType.caption, color = colors.textSecondary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, style = CalType.bodyBold, color = colors.textPrimary)
        }
    }
}
