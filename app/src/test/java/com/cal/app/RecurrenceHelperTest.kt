package com.cal.app

import com.cal.app.data.local.EventEntity
import com.cal.app.util.RecurrenceHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class RecurrenceHelperTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun weeklyRecurrenceExpandsAcrossThreeWeeks() {
        val start = LocalDate.of(2026, 12, 4).atTime(LocalTime.of(19, 0)).atZone(zone).toInstant().toEpochMilli()
        val end = LocalDate.of(2026, 12, 4).atTime(LocalTime.of(20, 30)).atZone(zone).toInstant().toEpochMilli()
        val event = EventEntity(
            id = "e1",
            calendarId = "personal",
            title = "Football",
            startEpochMillis = start,
            endEpochMillis = end,
            rrule = "RRULE:FREQ=WEEKLY"
        )

        val rangeStart = LocalDate.of(2026, 12, 1).atStartOfDay(zone).toInstant().toEpochMilli()
        val rangeEnd = LocalDate.of(2026, 12, 20).atStartOfDay(zone).toInstant().toEpochMilli()

        val occs = RecurrenceHelper.expandEvents(listOf(event), rangeStart, rangeEnd, zone)
        assertEquals(3, occs.size)
    }

    @Test
    fun conflictDetectionIgnoresAllDayAndExcludedSelf() {
        val base = LocalDate.of(2026, 12, 4)
        val timed = EventEntity(
            id = "t1",
            calendarId = "work",
            title = "Stand-up",
            startEpochMillis = base.atTime(9, 30).atZone(zone).toInstant().toEpochMilli(),
            endEpochMillis = base.atTime(10, 15).atZone(zone).toInstant().toEpochMilli()
        )
        val allDay = EventEntity(
            id = "a1",
            calendarId = "holidays",
            title = "Holiday",
            startEpochMillis = base.atStartOfDay(zone).toInstant().toEpochMilli(),
            endEpochMillis = base.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
            isAllDay = true
        )

        val rangeStart = base.atStartOfDay(zone).toInstant().toEpochMilli()
        val rangeEnd = base.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val occs = RecurrenceHelper.expandEvents(listOf(timed, allDay), rangeStart, rangeEnd, zone)

        val checkStart = base.atTime(9, 45).atZone(zone).toInstant().toEpochMilli()
        val checkEnd = base.atTime(10, 30).atZone(zone).toInstant().toEpochMilli()

        val conflicts = RecurrenceHelper.findConflicts(occs, checkStart, checkEnd, excludeEventId = null)
        assertEquals(1, conflicts.size)
        assertEquals("t1", conflicts.first().event.id)

        val selfExcluded = RecurrenceHelper.findConflicts(occs, checkStart, checkEnd, excludeEventId = "t1")
        assertTrue(selfExcluded.isEmpty())
    }

    @Test
    fun overlappingEventsSplitIntoColumns() {
        val base = LocalDate.of(2026, 12, 4)
        val e1 = EventEntity(
            id = "1",
            calendarId = "work",
            title = "A",
            startEpochMillis = base.atTime(10, 0).atZone(zone).toInstant().toEpochMilli(),
            endEpochMillis = base.atTime(11, 0).atZone(zone).toInstant().toEpochMilli()
        )
        val e2 = EventEntity(
            id = "2",
            calendarId = "work",
            title = "B",
            startEpochMillis = base.atTime(10, 30).atZone(zone).toInstant().toEpochMilli(),
            endEpochMillis = base.atTime(11, 30).atZone(zone).toInstant().toEpochMilli()
        )
        val rangeStart = base.atStartOfDay(zone).toInstant().toEpochMilli()
        val rangeEnd = base.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val occs = RecurrenceHelper.expandEvents(listOf(e1, e2), rangeStart, rangeEnd, zone)

        val placements = RecurrenceHelper.computeTimelinePlacements(occs)
        assertEquals(2, placements.size)
        assertEquals(2, placements[0].columnCount)
        assertEquals(0, placements[0].columnIndex)
        assertEquals(1, placements[1].columnIndex)
    }
}
