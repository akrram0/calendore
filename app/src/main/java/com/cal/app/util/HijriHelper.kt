package com.cal.app.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.time.temporal.WeekFields
import java.util.Locale

object HijriHelper {

    private val hijriHeaderFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

    fun dayNumber(date: LocalDate): Int {
        return HijrahDate.from(date).get(ChronoField.DAY_OF_MONTH)
    }

    fun formattedHijriDate(date: LocalDate): String {
        return hijriHeaderFormatter.format(HijrahDate.from(date)) + " AH"
    }

    fun orderedDaysOfWeek(firstDayOfWeek: DayOfWeek): List<DayOfWeek> {
        return (0 until 7).map { offset -> firstDayOfWeek.plus(offset.toLong()) }
    }

    fun shortDayInitial(day: DayOfWeek): String {
        return when (day) {
            DayOfWeek.MONDAY -> "M"
            DayOfWeek.TUESDAY -> "T"
            DayOfWeek.WEDNESDAY -> "W"
            DayOfWeek.THURSDAY -> "T"
            DayOfWeek.FRIDAY -> "F"
            DayOfWeek.SATURDAY -> "S"
            DayOfWeek.SUNDAY -> "S"
        }
    }

    fun weekNumber(date: LocalDate, firstDayOfWeek: DayOfWeek): Int {
        val weekFields = WeekFields.of(firstDayOfWeek, 4)
        return date.get(weekFields.weekOfWeekBasedYear())
    }

    fun monthGridDates(yearMonth: YearMonth, firstDayOfWeek: DayOfWeek): List<LocalDate> {
        val firstOfMonth = yearMonth.atDay(1)
        val leadingDays = ((firstOfMonth.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
        val gridStart = firstOfMonth.minusDays(leadingDays.toLong())
        val lastOfMonth = yearMonth.atEndOfMonth()
        val totalDays = leadingDays + yearMonth.lengthOfMonth()
        val weeks = ((totalDays + 6) / 7).coerceAtLeast(5)
        val cellCount = weeks * 7
        return (0 until cellCount).map { gridStart.plusDays(it.toLong()) }
            .let { list ->
                if (list.last().isBefore(lastOfMonth)) {
                    (0 until (weeks + 1) * 7).map { gridStart.plusDays(it.toLong()) }
                } else list
            }
    }

    fun weekDatesContaining(date: LocalDate, firstDayOfWeek: DayOfWeek): List<LocalDate> {
        val offset = ((date.dayOfWeek.value - firstDayOfWeek.value) + 7) % 7
        val start = date.minusDays(offset.toLong())
        return (0 until 7).map { start.plusDays(it.toLong()) }
    }
}
