package com.mb.mylove.ui.me

import com.mb.mylove.data.db.DateEntity
import com.mb.mylove.data.db.DateType
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class CalendarOccurrencesTest {
    private fun date(day: LocalDate, yearly: Boolean = true) =
        DateEntity(type = DateType.CUSTOM, title = "x", epochDay = day.toEpochDay(), repeatsYearly = yearly)

    @Test fun `a yearly date shows in the same month of later years`() {
        val marked = occurrencesIn(YearMonth.of(2026, 12), listOf(date(LocalDate.of(1999, 12, 5))))
        assertEquals(setOf(LocalDate.of(2026, 12, 5)), marked)
    }

    @Test fun `a yearly date does not show before the year it first happened`() {
        assertEquals(emptySet<LocalDate>(), occurrencesIn(YearMonth.of(2020, 2), listOf(date(LocalDate.of(2025, 2, 14)))))
    }

    @Test fun `a one-off date shows only in its own month and year`() {
        val oneOff = listOf(date(LocalDate.of(2026, 12, 25), yearly = false))
        assertEquals(setOf(LocalDate.of(2026, 12, 25)), occurrencesIn(YearMonth.of(2026, 12), oneOff))
        assertEquals(emptySet<LocalDate>(), occurrencesIn(YearMonth.of(2027, 12), oneOff))
    }

    @Test fun `29 February shows on the 28th in a year without one`() {
        val leap = listOf(date(LocalDate.of(2024, 2, 29)))
        assertEquals(setOf(LocalDate.of(2027, 2, 28)), occurrencesIn(YearMonth.of(2027, 2), leap))
        assertEquals(setOf(LocalDate.of(2028, 2, 29)), occurrencesIn(YearMonth.of(2028, 2), leap))
    }

    @Test fun `dates in other months are not marked`() {
        assertEquals(emptySet<LocalDate>(), occurrencesIn(YearMonth.of(2026, 11), listOf(date(LocalDate.of(1999, 12, 5)))))
    }
}
