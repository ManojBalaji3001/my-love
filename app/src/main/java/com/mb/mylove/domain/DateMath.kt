package com.mb.mylove.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

object DateMath {
    /** "Day 1" is the day the relationship started, so the count is inclusive. Null for a start date in the future. */
    fun daysTogether(start: LocalDate, today: LocalDate): Long? =
        if (start.isAfter(today)) null else ChronoUnit.DAYS.between(start, today) + 1

    /**
     * The next day a date falls on, counting today. A yearly date born on 29 February is
     * observed on 28 February in years that have no 29th.
     */
    fun nextOccurrence(date: LocalDate, repeatsYearly: Boolean, today: LocalDate): LocalDate? {
        if (!repeatsYearly) return if (date.isBefore(today)) null else date
        val thisYear = inYear(date, today.year)
        return if (thisYear.isBefore(today)) inYear(date, today.year + 1) else thisYear
    }

    fun daysUntil(date: LocalDate, repeatsYearly: Boolean, today: LocalDate): Long? =
        nextOccurrence(date, repeatsYearly, today)?.let { ChronoUnit.DAYS.between(today, it) }

    /** How many years a yearly date will have completed on its next occurrence; 0 for the original day. */
    fun yearsOnNextOccurrence(date: LocalDate, today: LocalDate): Int {
        val next = nextOccurrence(date, true, today) ?: return 0
        return (next.year - date.year).coerceAtLeast(0)
    }

    private fun inYear(date: LocalDate, year: Int): LocalDate {
        val day = minOf(date.dayOfMonth, date.month.length(java.time.Year.isLeap(year.toLong())))
        return LocalDate.of(year, date.month, day)
    }
}
