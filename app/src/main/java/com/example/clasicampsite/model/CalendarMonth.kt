/**
 * Purpose: Works out the layout of month calendars for the availability calendar
 * (Availability Schedule feature, US 01.04.01): which months to show and which day goes in
 * each box of a Sunday-first month grid.
 * Outstanding issues: None.
 */
package com.example.clasicampsite.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Helpers for laying out month calendars. */
object CalendarMonth {

    /**
     * Lists every month from the first to the last of [dates], in order, with no gaps.
     *
     * @param dates dates as yyyy-MM-dd; ones that can't be read are skipped
     * @return the months to show, or an empty list if there are no dates
     */
    fun monthsCovering(dates: List<String>): List<YearMonth> {
        val parsed = dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (parsed.isEmpty()) return emptyList()
        val first = YearMonth.from(parsed.minBy { it.toEpochDay() })
        val last = YearMonth.from(parsed.maxBy { it.toEpochDay() })
        val months = mutableListOf<YearMonth>()
        var month = first
        while (!month.isAfter(last)) {
            months.add(month)
            month = month.plusMonths(1)
        }
        return months
    }

    /**
     * Lays out [month] as rows of 7 boxes, Sunday first. Boxes before the 1st and after the
     * last day are null so every row has 7 boxes.
     *
     * @param month the month to lay out
     * @return the days in calendar order, with null for empty boxes; its size is a multiple of 7
     */
    fun grid(month: YearMonth): List<LocalDate?> {
        val first = month.atDay(1)
        /** Sunday is 0, Monday 1, ... Saturday 6 */
        val blanksBefore = if (first.dayOfWeek == DayOfWeek.SUNDAY) 0 else first.dayOfWeek.value
        val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
        val cells: MutableList<LocalDate?> = MutableList(blanksBefore) { null }
        cells.addAll(days)
        while (cells.size % 7 != 0) cells.add(null)
        return cells
    }
}
