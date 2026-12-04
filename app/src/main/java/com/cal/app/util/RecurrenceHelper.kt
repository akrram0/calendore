package com.cal.app.util

import com.cal.app.data.local.EventEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

data class EventOccurrence(
    val event: EventEntity,
    val startMillis: Long,
    val endMillis: Long,
    val instanceKey: String
)

data class TimelinePlacement(
    val occurrence: EventOccurrence,
    val columnIndex: Int,
    val columnCount: Int
)

enum class RepeatPreset(val label: String, val rrule: String) {
    NONE("Does not repeat", ""),
    DAILY("Every day", "RRULE:FREQ=DAILY"),
    WEEKLY("Every week", "RRULE:FREQ=WEEKLY"),
    MONTHLY("Every month", "RRULE:FREQ=MONTHLY"),
    YEARLY("Every year", "RRULE:FREQ=YEARLY");

    companion object {
        fun fromRrule(rrule: String): RepeatPreset {
            return entries.firstOrNull { it.rrule.isNotEmpty() && rrule.contains(it.rrule) }
                ?: NONE
        }
    }
}

object RecurrenceHelper {

    fun expandEvents(
        events: List<EventEntity>,
        rangeStartMillis: Long,
        rangeEndMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<EventOccurrence> {
        val results = mutableListOf<EventOccurrence>()
        for (event in events) {
            if (event.rrule.isBlank()) {
                if (event.endEpochMillis > rangeStartMillis && event.startEpochMillis < rangeEndMillis) {
                    results += EventOccurrence(
                        event = event,
                        startMillis = event.startEpochMillis,
                        endMillis = event.endEpochMillis,
                        instanceKey = "${event.id}_${event.startEpochMillis}"
                    )
                }
                continue
            }

            val duration = (event.endEpochMillis - event.startEpochMillis).coerceAtLeast(60_000L)
            val freq = parseFreq(event.rrule)
            val interval = parseInterval(event.rrule).coerceAtLeast(1)
            val maxCount = parseCount(event.rrule) ?: 200
            val untilMillis = parseUntilMillis(event.rrule, zoneId) ?: rangeEndMillis

            var cursor = Instant.ofEpochMilli(event.startEpochMillis).atZone(zoneId)
            var index = 0
            while (index < maxCount) {
                val occStart = cursor.toInstant().toEpochMilli()
                val occEnd = occStart + duration
                if (occStart >= rangeEndMillis || occStart > untilMillis) break
                if (occEnd > rangeStartMillis) {
                    results += EventOccurrence(
                        event = event,
                        startMillis = occStart,
                        endMillis = occEnd,
                        instanceKey = "${event.id}_$occStart"
                    )
                }
                cursor = advance(cursor, freq, interval)
                index++
            }
        }
        return results.sortedBy { it.startMillis }
    }

    fun occurrencesOnDate(
        occurrences: List<EventOccurrence>,
        date: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<EventOccurrence> {
        val dayStart = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val dayEnd = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return occurrences.filter { it.endMillis > dayStart && it.startMillis < dayEnd }
    }

    fun findConflicts(
        occurrences: List<EventOccurrence>,
        startMillis: Long,
        endMillis: Long,
        excludeEventId: String? = null
    ): List<EventOccurrence> {
        return occurrences.filter { occ ->
            !occ.event.isAllDay &&
                occ.event.id != excludeEventId &&
                occ.startMillis < endMillis &&
                occ.endMillis > startMillis
        }
    }

    /** Assigns side-by-side columns to overlapping timed events on a day timeline. */
    fun computeTimelinePlacements(occurrences: List<EventOccurrence>): List<TimelinePlacement> {
        val timed = occurrences.filter { !it.event.isAllDay }.sortedBy { it.startMillis }
        if (timed.isEmpty()) return emptyList()

        val groups = mutableListOf<MutableList<EventOccurrence>>()
        var currentGroup = mutableListOf<EventOccurrence>()
        var groupMaxEnd = Long.MIN_VALUE

        for (occ in timed) {
            if (currentGroup.isEmpty() || occ.startMillis < groupMaxEnd) {
                currentGroup += occ
                groupMaxEnd = maxOf(groupMaxEnd, occ.endMillis)
            } else {
                groups += currentGroup
                currentGroup = mutableListOf(occ)
                groupMaxEnd = occ.endMillis
            }
        }
        if (currentGroup.isNotEmpty()) groups += currentGroup

        val placements = mutableListOf<TimelinePlacement>()
        for (group in groups) {
            val columnEndTimes = mutableListOf<Long>()
            val assigned = mutableListOf<Pair<EventOccurrence, Int>>()
            for (occ in group) {
                var col = columnEndTimes.indexOfFirst { it <= occ.startMillis }
                if (col == -1) {
                    col = columnEndTimes.size
                    columnEndTimes += occ.endMillis
                } else {
                    columnEndTimes[col] = occ.endMillis
                }
                assigned += occ to col
            }
            val totalCols = columnEndTimes.size.coerceAtLeast(1)
            for ((occ, col) in assigned) {
                placements += TimelinePlacement(occ, col, totalCols)
            }
        }
        return placements
    }

    private fun parseFreq(rrule: String): String {
        val match = Regex("FREQ=([A-Z]+)").find(rrule)
        return match?.groupValues?.getOrNull(1) ?: "WEEKLY"
    }

    private fun parseInterval(rrule: String): Int {
        val match = Regex("INTERVAL=(\\d+)").find(rrule)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
    }

    private fun parseCount(rrule: String): Int? {
        val match = Regex("COUNT=(\\d+)").find(rrule)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull()
    }

    private fun parseUntilMillis(rrule: String, zoneId: ZoneId): Long? {
        val raw = Regex("UNTIL=([0-9TZ]+)").find(rrule)?.groupValues?.getOrNull(1) ?: return null
        return runCatching {
            if (raw.length == 8) {
                val y = raw.substring(0, 4).toInt()
                val m = raw.substring(4, 6).toInt()
                val d = raw.substring(6, 8).toInt()
                LocalDate.of(y, m, d).plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            } else {
                Instant.parse(
                    "${raw.substring(0, 4)}-${raw.substring(4, 6)}-${raw.substring(6, 8)}T" +
                        "${raw.substring(9, 11)}:${raw.substring(11, 13)}:${raw.substring(13, 15)}Z"
                ).toEpochMilli()
            }
        }.getOrNull()
    }

    private fun advance(cursor: ZonedDateTime, freq: String, interval: Int): ZonedDateTime {
        return when (freq) {
            "DAILY" -> cursor.plusDays(interval.toLong())
            "WEEKLY" -> cursor.plusWeeks(interval.toLong())
            "MONTHLY" -> cursor.plusMonths(interval.toLong())
            "YEARLY" -> cursor.plusYears(interval.toLong())
            else -> cursor.plusWeeks(interval.toLong())
        }
    }
}
