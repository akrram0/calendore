package com.cal.app.util

import com.cal.app.data.local.EventEntity
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

object IcsImporter {

    fun parseEvents(
        icsContent: String,
        targetCalendarId: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<EventEntity> {
        val unfolded = icsContent.replace("\r\n ", "").replace("\r\n\t", "")
        val lines = unfolded.lines()
        val events = mutableListOf<EventEntity>()

        var inEvent = false
        var uid = ""
        var summary = ""
        var dtStart = ""
        var dtEnd = ""
        var location = ""
        var description = ""
        var rrule = ""

        for (rawLine in lines) {
            val line = rawLine.trim()
            when {
                line == "BEGIN:VEVENT" -> {
                    inEvent = true
                    uid = ""
                    summary = ""
                    dtStart = ""
                    dtEnd = ""
                    location = ""
                    description = ""
                    rrule = ""
                }
                line == "END:VEVENT" && inEvent -> {
                    inEvent = false
                    val (startMs, allDay) = parseIcsDateTime(dtStart, zoneId) ?: continue
                    val endMs = parseIcsDateTime(dtEnd, zoneId)?.first
                        ?: (startMs + if (allDay) 86_400_000L else 3_600_000L)
                    events += EventEntity(
                        id = uid.ifBlank { "ics_${UUID.randomUUID()}" },
                        calendarId = targetCalendarId,
                        title = summary.ifBlank { "Imported event" },
                        startEpochMillis = startMs,
                        endEpochMillis = maxOf(endMs, startMs + 60_000L),
                        isAllDay = allDay,
                        location = location,
                        description = description.replace("\\n", "\n"),
                        rrule = if (rrule.isNotBlank()) "RRULE:$rrule" else ""
                    )
                }
                inEvent -> {
                    val colonIndex = line.indexOf(':')
                    if (colonIndex <= 0) continue
                    val keyPart = line.substring(0, colonIndex).substringBefore(';').uppercase()
                    val value = line.substring(colonIndex + 1)
                    when (keyPart) {
                        "UID" -> uid = value
                        "SUMMARY" -> summary = value
                        "DTSTART" -> dtStart = value
                        "DTEND" -> dtEnd = value
                        "LOCATION" -> location = value
                        "DESCRIPTION" -> description = value
                        "RRULE" -> rrule = value
                    }
                }
            }
        }
        return events
    }

    private fun parseIcsDateTime(raw: String, zoneId: ZoneId): Pair<Long, Boolean>? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        return runCatching {
            when {
                clean.length == 8 && clean.all { it.isDigit() } -> {
                    val date = LocalDate.of(
                        clean.substring(0, 4).toInt(),
                        clean.substring(4, 6).toInt(),
                        clean.substring(6, 8).toInt()
                    )
                    date.atStartOfDay(zoneId).toInstant().toEpochMilli() to true
                }
                clean.endsWith("Z") && clean.length >= 16 -> {
                    val ldt = parseBasicDateTime(clean.removeSuffix("Z"))
                    ldt.toInstant(ZoneOffset.UTC).toEpochMilli() to false
                }
                clean.length >= 15 && clean[8] == 'T' -> {
                    val ldt = parseBasicDateTime(clean)
                    ldt.atZone(zoneId).toInstant().toEpochMilli() to false
                }
                else -> Instant.parse(clean).toEpochMilli() to false
            }
        }.getOrNull()
    }

    private fun parseBasicDateTime(s: String): LocalDateTime {
        return LocalDateTime.of(
            s.substring(0, 4).toInt(),
            s.substring(4, 6).toInt(),
            s.substring(6, 8).toInt(),
            s.substring(9, 11).toInt(),
            s.substring(11, 13).toInt(),
            s.substring(13, 15).toInt()
        )
    }
}
