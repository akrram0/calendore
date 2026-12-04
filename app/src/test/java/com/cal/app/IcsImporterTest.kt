package com.cal.app

import com.cal.app.util.IcsImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class IcsImporterTest {

    @Test
    fun parsesTimedAndAllDayVEvents() {
        val ics = """
            BEGIN:VCALENDAR
            VERSION:2.0
            BEGIN:VEVENT
            UID:ics-1
            SUMMARY:Team Sync
            DTSTART:20261204T093000Z
            DTEND:20261204T101500Z
            LOCATION:Room A
            RRULE:FREQ=WEEKLY
            END:VEVENT
            BEGIN:VEVENT
            UID:ics-2
            SUMMARY:Company Offsite
            DTSTART;VALUE=DATE:20261210
            DTEND;VALUE=DATE:20261211
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()

        val events = IcsImporter.parseEvents(ics, "work", ZoneId.of("UTC"))
        assertEquals(2, events.size)
        assertEquals("Team Sync", events[0].title)
        assertFalse(events[0].isAllDay)
        assertEquals("RRULE:FREQ=WEEKLY", events[0].rrule)

        assertEquals("Company Offsite", events[1].title)
        assertTrue(events[1].isAllDay)
    }
}
