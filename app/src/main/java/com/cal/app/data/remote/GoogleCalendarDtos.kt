package com.cal.app.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class CalendarListResponse(
    val items: List<CalendarListEntry> = emptyList(),
    val nextPageToken: String? = null
)

@Serializable
data class CalendarListEntry(
    val id: String,
    val summary: String? = null,
    val summaryOverride: String? = null,
    val backgroundColor: String? = null,
    val primary: Boolean = false,
    val selected: Boolean = true,
    val accessRole: String? = null
)

@Serializable
data class EventsListResponse(
    val items: List<GoogleEventDto> = emptyList(),
    val nextPageToken: String? = null,
    val nextSyncToken: String? = null
)

@Serializable
data class GoogleEventDto(
    val id: String,
    val status: String? = null,
    val summary: String? = null,
    val description: String? = null,
    val location: String? = null,
    val start: EventDateTimeDto? = null,
    val end: EventDateTimeDto? = null,
    val hangoutLink: String? = null,
    val conferenceData: ConferenceDataDto? = null,
    val recurrence: List<String>? = null,
    val reminders: RemindersDto? = null,
    val attendees: List<EventAttendeeDto> = emptyList()
)

@Serializable
data class EventDateTimeDto(
    val date: String? = null,
    val dateTime: String? = null,
    val timeZone: String? = null
)

@Serializable
data class EventAttendeeDto(
    val email: String? = null,
    val displayName: String? = null,
    val responseStatus: String? = null
)

@Serializable
data class ConferenceDataDto(
    val entryPoints: List<ConferenceEntryPointDto> = emptyList(),
    val createRequest: CreateConferenceRequestDto? = null
)

@Serializable
data class ConferenceEntryPointDto(
    val entryPointType: String? = null,
    val uri: String? = null
)

@Serializable
data class CreateConferenceRequestDto(
    val requestId: String,
    val conferenceSolutionKey: ConferenceSolutionKeyDto
)

@Serializable
data class ConferenceSolutionKeyDto(
    val type: String = "hangoutsMeet"
)

@Serializable
data class RemindersDto(
    val useDefault: Boolean = false,
    val overrides: List<ReminderOverrideDto> = emptyList()
)

@Serializable
data class ReminderOverrideDto(
    val method: String = "popup",
    val minutes: Int = 15
)

@Serializable
data class EventWriteRequest(
    val summary: String,
    val description: String? = null,
    val location: String? = null,
    val start: EventDateTimeDto,
    val end: EventDateTimeDto,
    val recurrence: List<String>? = null,
    val reminders: RemindersDto? = null,
    val attendees: List<EventAttendeeDto>? = null,
    val conferenceData: ConferenceDataDto? = null
)
