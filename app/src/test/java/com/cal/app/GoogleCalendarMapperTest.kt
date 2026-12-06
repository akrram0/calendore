package com.cal.app

import com.cal.app.data.remote.EventsListResponse
import com.cal.app.data.remote.GoogleCalendarApi
import com.cal.app.data.remote.GoogleCalendarMapper
import com.cal.app.data.remote.GoogleCalendarMapper.toEntity
import com.cal.app.data.remote.GoogleCalendarMapper.toWriteRequest
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class GoogleCalendarMapperTest {

    @Test
    fun parsesGoogleEventDtoAndMapsBackToWriteRequest() {
        val rawJson = """
            {
              "items": [
                {
                  "id": "evt_123",
                  "status": "confirmed",
                  "summary": "Sprint review",
                  "description": "Demo PDF branding",
                  "location": "Video call",
                  "hangoutLink": "https://meet.google.com/xyz-123",
                  "start": { "dateTime": "2026-12-04T14:30:00Z" },
                  "end": { "dateTime": "2026-12-04T16:00:00Z" },
                  "recurrence": ["RRULE:FREQ=WEEKLY"],
                  "reminders": { "useDefault": false, "overrides": [{"method": "popup", "minutes": 15}] },
                  "attendees": [
                    {"email": "yassine@example.com", "displayName": "Yassine", "responseStatus": "accepted"},
                    {"email": "omar@example.com", "responseStatus": "tentative"}
                  ]
                },
                {
                  "id": "evt_allday",
                  "status": "confirmed",
                  "summary": "Holiday",
                  "start": { "date": "2026-12-05" },
                  "end": { "date": "2026-12-06" }
                }
              ]
            }
        """.trimIndent()

        val decoded = GoogleCalendarApi.json.decodeFromString<EventsListResponse>(rawJson)
        assertEquals(2, decoded.items.size)

        val zone = ZoneId.of("UTC")
        val timed = decoded.items[0].toEntity("work", zone)
        assertNotNull(timed)
        requireNotNull(timed)
        assertFalse(timed.isAllDay)
        assertEquals("https://meet.google.com/xyz-123", timed.meetingUrl)
        assertEquals("RRULE:FREQ=WEEKLY", timed.rrule)
        assertEquals(15, timed.alertMinutesBefore)
        assertEquals(2, GoogleCalendarMapper.decodeAttendees(timed.attendeesJson).size)

        val writeReq = timed.toWriteRequest(addGoogleMeet = false, zoneId = zone)
        assertEquals("Sprint review", writeReq.summary)
        assertEquals(listOf("RRULE:FREQ=WEEKLY"), writeReq.recurrence)
        assertNotNull(writeReq.start.dateTime)

        val allDay = decoded.items[1].toEntity("holidays", zone)
        assertNotNull(allDay)
        assertTrue(allDay!!.isAllDay)
    }
}
