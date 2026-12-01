package com.funmanager.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class BillingCycleTest {
    private val nov = YearMonth.of(2026, 11)
    private val day10 = BillingCycle(10)

    @Test
    fun calendarCycleMatchesCalendarMonth() {
        val c = BillingCycle.CALENDAR
        assertEquals(LocalDate.of(2026, 11, 1), c.start(nov))
        assertEquals(LocalDate.of(2026, 11, 30), c.end(nov))
        assertEquals(nov, c.periodOf(LocalDate.of(2026, 11, 1)))
        assertEquals(nov, c.periodOf(LocalDate.of(2026, 11, 30)))
    }

    @Test
    fun periodIsNamedByItsStartMonth() {
        assertEquals(LocalDate.of(2026, 11, 10), day10.start(nov))
        assertEquals(LocalDate.of(2026, 12, 9), day10.end(nov))
    }

    @Test
    fun daysBeforeStartDayBelongToPreviousPeriod() {
        assertEquals(nov, day10.periodOf(LocalDate.of(2026, 11, 10)))
        assertEquals(nov, day10.periodOf(LocalDate.of(2026, 12, 9)))
        assertEquals(YearMonth.of(2026, 12), day10.periodOf(LocalDate.of(2026, 12, 10)))
        assertEquals(YearMonth.of(2026, 10), day10.periodOf(LocalDate.of(2026, 11, 9)))
    }

    @Test
    fun periodCrossesYearBoundary() {
        val dec = YearMonth.of(2026, 12)
        assertEquals(LocalDate.of(2027, 1, 9), day10.end(dec))
        assertEquals(dec, day10.periodOf(LocalDate.of(2027, 1, 5)))
    }

    @Test
    fun lateStartDayWorksAroundFebruary() {
        val c = BillingCycle(28)
        val jan = YearMonth.of(2027, 1)
        assertEquals(LocalDate.of(2027, 2, 27), c.end(jan))
        assertEquals(YearMonth.of(2027, 2), c.periodOf(LocalDate.of(2027, 2, 28)))
        assertEquals(LocalDate.of(2027, 3, 27), c.end(YearMonth.of(2027, 2)))
    }

    @Test
    fun containsUsesInclusiveBounds() {
        assertEquals(true, LocalDate.of(2026, 11, 10) in day10.range(nov))
        assertEquals(true, LocalDate.of(2026, 12, 9) in day10.range(nov))
        assertEquals(false, LocalDate.of(2026, 12, 10) in day10.range(nov))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsStartDayAfter28() {
        BillingCycle(29)
    }
}
