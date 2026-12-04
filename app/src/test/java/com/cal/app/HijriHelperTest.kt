package com.cal.app

import com.cal.app.util.HijriHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class HijriHelperTest {

    @Test
    fun monthGridRespectsWeekStartAndCoversFullMonth() {
        val dec2026 = YearMonth.of(2026, 12)
        val mondayGrid = HijriHelper.monthGridDates(dec2026, DayOfWeek.MONDAY)
        assertEquals(DayOfWeek.MONDAY, mondayGrid.first().dayOfWeek)
        assertTrue(mondayGrid.contains(LocalDate.of(2026, 12, 1)))
        assertTrue(mondayGrid.contains(LocalDate.of(2026, 12, 31)))
        assertEquals(0, mondayGrid.size % 7)

        val sundayGrid = HijriHelper.monthGridDates(dec2026, DayOfWeek.SUNDAY)
        assertEquals(DayOfWeek.SUNDAY, sundayGrid.first().dayOfWeek)
    }

    @Test
    fun hijriDayNumberIsWithinValidRange() {
        val day = HijriHelper.dayNumber(LocalDate.of(2026, 12, 4))
        assertTrue(day in 1..30)
    }
}
