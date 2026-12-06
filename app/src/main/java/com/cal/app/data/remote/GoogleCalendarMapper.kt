package com.cal.app.data.remote

import com.cal.app.data.local.Attendee
import com.cal.app.data.local.CalendarEntity
import com.cal.app.data.local.EventEntity
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

object GoogleCalendarMapper {

    private val paletteFallbacks = listOf("#4736D1", "#E04F33", "#5E8B00", "#D92D7A", "#2F80ED")

    fun CalendarListEntry.toEntity(index: Int = 0): CalendarEntity {
        val rawColor = backgroundColor?.takeIf { it.startsWith("#") }
            ?: paletteFallbacks[index % paletteFallbacks.size]
        val readOnly = accessRole == "reader" || accessRole == "freeBusyReader"
        return CalendarEntity(
            id = id,
            summary = summaryOverride ?: summary ?: "Calendar",
            colorHex = rawColor,
            isSelected = selected,
            isPrimary = primary,
            isReadOnly = readOnly,
            isRemote = true
        )
    }

    fun GoogleEventDto.toEntity(
        calendarId: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): EventEntity? {
        if (status == "cancelled") return null
        val startDto = start ?: return null
        val isAllDay = startDto.date != null && startDto.dateTime == null

        val startMillis = parseDateTimeMillis(startDto, zoneId) ?: return null
        val endMillis = end?.let { parseDateTimeMillis(it, zoneId) }
            ?: (startMillis + if (isAllDay) 86_400_000L else 3_600_000L)

        val videoUri = hangoutLink
            ?: conferenceData?.entryPoints?.firstOrNull { it.entryPointType == "video" }?.uri
            ?: ""

        val rrule = recurrence?.firstOrNull { it.startsWith("RRULE:") }.orEmpty()
        val alertMinutes = reminders?.overrides?.firstOrNull()?.minutes
            ?: if (reminders?.useDefault == true) 15 else null

        val attendees = attendees.mapNotNull { dto ->
            val mail = dto.email ?: return@mapNotNull null
            Attendee(
                email = mail,
                displayName = dto.displayName.orEmpty(),
                responseStatus = dto.responseStatus ?: "needsAction"
            )
        }

        return EventEntity(
            id = id,
            calendarId = calendarId,
            title = summary?.ifBlank { "(No title)" } ?: "(No title)",
            startEpochMillis = startMillis,
            endEpochMillis = maxOf(endMillis, startMillis + 60_000L),
            isAllDay = isAllDay,
            location = location.orEmpty(),
            meetingUrl = videoUri,
            description = description.orEmpty(),
            rrule = rrule,
            alertMinutesBefore = alertMinutes,
            attendeesJson = GoogleCalendarApi.json.encodeToString(attendees),
            pendingSync = false
        )
    }

    fun EventEntity.toWriteRequest(
        addGoogleMeet: Boolean = false,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): EventWriteRequest {
        val startDto: EventDateTimeDto
        val endDto: EventDateTimeDto
        if (isAllDay) {
            val startDate = Instant.ofEpochMilli(startEpochMillis).atZone(zoneId).toLocalDate()
            val endDate = Instant.ofEpochMilli(endEpochMillis).atZone(zoneId).toLocalDate()
                .let { if (!it.isAfter(startDate)) startDate.plusDays(1) else it }
            startDto = EventDateTimeDto(date = startDate.format(DateTimeFormatter.ISO_LOCAL_DATE))
            endDto = EventDateTimeDto(date = endDate.format(DateTimeFormatter.ISO_LOCAL_DATE))
        } else {
            val startIso = Instant.ofEpochMilli(startEpochMillis).atZone(zoneId).toOffsetDateTime()
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            val endIso = Instant.ofEpochMilli(endEpochMillis).atZone(zoneId).toOffsetDateTime()
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
            startDto = EventDateTimeDto(dateTime = startIso, timeZone = zoneId.id)
            endDto = EventDateTimeDto(dateTime = endIso, timeZone = zoneId.id)
        }

        val attendeesList = decodeAttendees(attendeesJson).map {
            EventAttendeeDto(email = it.email, displayName = it.displayName.ifBlank { null })
        }.ifEmpty { null }

        val remindersDto = alertMinutesBefore?.let { mins ->
            RemindersDto(
                useDefault = false,
                overrides = listOf(ReminderOverrideDto(method = "popup", minutes = mins))
            )
        }

        val conferenceDto = if (addGoogleMeet && meetingUrl.isBlank()) {
            ConferenceDataDto(
                createRequest = CreateConferenceRequestDto(
                    requestId = UUID.randomUUID().toString(),
                    conferenceSolutionKey = ConferenceSolutionKeyDto("hangoutsMeet")
                )
            )
        } else null

        return EventWriteRequest(
            summary = title,
            description = description.ifBlank { null },
            location = location.ifBlank { null },
            start = startDto,
            end = endDto,
            recurrence = rrule.takeIf { it.isNotBlank() }?.let { listOf(it) },
            reminders = remindersDto,
            attendees = attendeesList,
            conferenceData = conferenceDto
        )
    }

    fun decodeAttendees(json: String): List<Attendee> {
        return runCatching {
            GoogleCalendarApi.json.decodeFromString<List<Attendee>>(json)
        }.getOrDefault(emptyList())
    }

    private fun parseDateTimeMillis(dto: EventDateTimeDto, zoneId: ZoneId): Long? {
        dto.dateTime?.let { raw ->
            return runCatching {
                OffsetDateTime.parse(raw).toInstant().toEpochMilli()
            }.recoverCatching {
                Instant.parse(raw).toEpochMilli()
            }.getOrNull()
        }
        dto.date?.let { rawDate ->
            return runCatching {
                LocalDate.parse(rawDate).atStartOfDay(zoneId).toInstant().toEpochMilli()
            }.getOrNull()
        }
        return null
    }
}
