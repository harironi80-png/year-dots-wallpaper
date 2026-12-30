package com.yeardots.wallpaper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class YearProgressTest {

    @Test
    fun `standard year first day has 0 passed and 365 left including today`() {
        val progress = YearProgress.fromDate(LocalDate.of(2026, 1, 1))
        assertEquals(365, progress.totalDays)
        assertFalse(progress.isLeapYear)
        assertEquals(1, progress.dayOfYear)
        assertEquals(0, progress.daysPassed(includeTodayAsPassed = false))
        assertEquals(365, progress.daysLeft(includeTodayAsPassed = false))
        assertEquals(1, progress.daysPassed(includeTodayAsPassed = true))
        assertEquals(364, progress.daysLeft(includeTodayAsPassed = true))
    }

    @Test
    fun `december 30 2026 calculates passed and remaining days accurately`() {
        val progress = YearProgress.fromDate(LocalDate.of(2026, 12, 30))
        assertEquals(365, progress.totalDays)
        assertEquals(364, progress.dayOfYear)
        assertEquals(363, progress.daysPassed(includeTodayAsPassed = false))
        assertEquals(2, progress.daysLeft(includeTodayAsPassed = false))
        assertEquals(364, progress.daysPassed(includeTodayAsPassed = true))
        assertEquals(1, progress.daysLeft(includeTodayAsPassed = true))
    }

    @Test
    fun `leap year 2024 has 366 days and 29 days in february`() {
        val progress = YearProgress.fromDate(LocalDate.of(2024, 2, 29))
        assertTrue(progress.isLeapYear)
        assertEquals(366, progress.totalDays)
        assertEquals(60, progress.dayOfYear)
        assertEquals(12, progress.months.size)
        assertEquals(29, progress.months[1].dayCount)
        assertEquals(366, progress.months.sumOf { it.dayCount })
    }

    @Test
    fun `days passed plus days left always equals total days`() {
        val dates = listOf(
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 6, 15),
            LocalDate.of(2026, 12, 31),
            LocalDate.of(2024, 12, 31)
        )
        for (d in dates) {
            val p = YearProgress.fromDate(d)
            assertEquals(
                p.totalDays,
                p.daysPassed(false) + p.daysLeft(false)
            )
            assertEquals(
                p.totalDays,
                p.daysPassed(true) + p.daysLeft(true)
            )
        }
    }
}
