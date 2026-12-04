package com.cal.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "calendars")
data class CalendarEntity(
    @PrimaryKey val id: String,
    val summary: String,
    val colorHex: String,
    val isSelected: Boolean = true,
    val isPrimary: Boolean = false,
    val isReadOnly: Boolean = false,
    val isRemote: Boolean = false,
    val syncToken: String? = null
)

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey val id: String,
    val calendarId: String,
    val title: String,
    val startEpochMillis: Long,
    val endEpochMillis: Long,
    val isAllDay: Boolean = false,
    val location: String = "",
    val meetingUrl: String = "",
    val description: String = "",
    val rrule: String = "",
    val alertMinutesBefore: Int? = 15,
    val attendeesJson: String = "[]",
    val pendingSync: Boolean = false
)

@Serializable
data class Attendee(
    val email: String,
    val displayName: String = "",
    val responseStatus: String = "needsAction"
)
