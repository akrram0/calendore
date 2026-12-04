package com.cal.app.util

import android.content.Context
import android.provider.CalendarContract
import com.cal.app.data.local.CalendarEntity
import com.cal.app.data.local.EventEntity

object DeviceCalendarImporter {

    fun importFromDeviceProvider(context: Context): Pair<List<CalendarEntity>, List<EventEntity>> {
        val calendars = mutableListOf<CalendarEntity>()
        val events = mutableListOf<EventEntity>()

        val calProjection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.CALENDAR_COLOR,
            CalendarContract.Calendars.VISIBLE,
            CalendarContract.Calendars.IS_PRIMARY
        )

        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            calProjection,
            null,
            null,
            null
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
            val colorIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.CALENDAR_COLOR)
            val visIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.VISIBLE)
            val primIdx = cursor.getColumnIndexOrThrow(CalendarContract.Calendars.IS_PRIMARY)

            while (cursor.moveToNext()) {
                val calId = "device_${cursor.getLong(idIdx)}"
                val name = cursor.getString(nameIdx) ?: "Device Calendar"
                val colorInt = cursor.getInt(colorIdx)
                val colorHex = String.format("#%06X", 0xFFFFFF and colorInt)
                calendars += CalendarEntity(
                    id = calId,
                    summary = name,
                    colorHex = colorHex,
                    isSelected = cursor.getInt(visIdx) == 1,
                    isPrimary = cursor.getInt(primIdx) == 1,
                    isReadOnly = true
                )
            }
        }

        if (calendars.isEmpty()) return calendars to events

        val evtProjection = arrayOf(
            CalendarContract.Events._ID,
            CalendarContract.Events.CALENDAR_ID,
            CalendarContract.Events.TITLE,
            CalendarContract.Events.DTSTART,
            CalendarContract.Events.DTEND,
            CalendarContract.Events.ALL_DAY,
            CalendarContract.Events.EVENT_LOCATION,
            CalendarContract.Events.DESCRIPTION,
            CalendarContract.Events.RRULE
        )

        context.contentResolver.query(
            CalendarContract.Events.CONTENT_URI,
            evtProjection,
            "${CalendarContract.Events.DELETED} = 0",
            null,
            "${CalendarContract.Events.DTSTART} ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events._ID)
            val calIdIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.CALENDAR_ID)
            val titleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.TITLE)
            val startIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTSTART)
            val endIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.DTEND)
            val allDayIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.ALL_DAY)
            val locIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.EVENT_LOCATION)
            val descIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.DESCRIPTION)
            val rruleIdx = cursor.getColumnIndexOrThrow(CalendarContract.Events.RRULE)

            while (cursor.moveToNext()) {
                val startMs = cursor.getLong(startIdx)
                val allDay = cursor.getInt(allDayIdx) == 1
                val rawEnd = cursor.getLong(endIdx)
                val endMs = if (rawEnd > startMs) rawEnd else startMs + 3_600_000L
                val rawRrule = cursor.getString(rruleIdx).orEmpty()
                events += EventEntity(
                    id = "device_evt_${cursor.getLong(idIdx)}",
                    calendarId = "device_${cursor.getLong(calIdIdx)}",
                    title = cursor.getString(titleIdx)?.ifBlank { "(No title)" } ?: "(No title)",
                    startEpochMillis = startMs,
                    endEpochMillis = endMs,
                    isAllDay = allDay,
                    location = cursor.getString(locIdx).orEmpty(),
                    description = cursor.getString(descIdx).orEmpty(),
                    rrule = if (rawRrule.isNotBlank() && !rawRrule.startsWith("RRULE:")) {
                        "RRULE:$rawRrule"
                    } else rawRrule
                )
            }
        }

        return calendars to events
    }
}
