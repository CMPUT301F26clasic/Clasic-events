/**
 * Purpose: Unit tests for laying out the availability calendar on the Pick dates screen
 * (Availability Schedule feature, US 01.04.01).
 * Outstanding issues: None known.
 */
package com.example.clasicampsite

import com.example.clasicampsite.model.CalendarMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** Tests CalendarMonth. */
class CalendarMonthTest {

    /** US 01.04.01: the calendar shows every month from the first night to the last, with no gaps */
    @Test
    fun monthsCoverTheWholeLottery() {
        val months = CalendarMonth.monthsCovering(listOf("2027-07-30", "2027-05-02", "2027-06-15"))
        assertEquals(listOf(YearMonth.of(2027, 5), YearMonth.of(2027, 6), YearMonth.of(2027, 7)), months)
    }

    /** US 01.04.01: a lottery with no nights shows no calendar */
    @Test
    fun noDatesMeansNoMonths() {
        assertTrue(CalendarMonth.monthsCovering(emptyList()).isEmpty())
        assertTrue(CalendarMonth.monthsCovering(listOf("not a date")).isEmpty())
    }

    /** US 01.04.01: the 1st lands under its weekday, with empty boxes before it */
    @Test
    fun firstDayIsUnderItsWeekday() {
        /** July 1, 2099 is a Wednesday, so Sunday to Tuesday are empty */
        val grid = CalendarMonth.grid(YearMonth.of(2099, 7))
        assertNull(grid[0])
        assertNull(grid[2])
        assertEquals(LocalDate.of(2099, 7, 1), grid[3])
    }

    /** US 01.04.01: every row has 7 boxes and every day of the month appears once */
    @Test
    fun gridHasFullWeeksAndEveryDay() {
        val grid = CalendarMonth.grid(YearMonth.of(2027, 2))
        assertEquals(0, grid.size % 7)
        assertEquals(28, grid.filterNotNull().size)
        assertEquals(LocalDate.of(2027, 2, 28), grid.filterNotNull().last())
    }

    /** US 01.04.01: a month starting on Sunday has no empty boxes before the 1st */
    @Test
    fun sundayStartHasNoBlanks() {
        /** August 1, 2027 is a Sunday */
        assertEquals(LocalDate.of(2027, 8, 1), CalendarMonth.grid(YearMonth.of(2027, 8))[0])
    }
}
