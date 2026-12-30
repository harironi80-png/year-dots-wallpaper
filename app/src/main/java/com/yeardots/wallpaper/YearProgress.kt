package com.yeardots.wallpaper

import java.time.LocalDate
import java.time.Month
import java.time.Year
import java.time.format.TextStyle
import java.util.Locale

data class MonthSlice(
    val month: Month,
    val shortName: String,
    val startDayOfYear: Int,
    val dayCount: Int,
    val firstDayOfWeekOffset: Int // 0 = Monday .. 6 = Sunday
)

data class YearProgress(
    val date: LocalDate,
    val year: Int,
    val dayOfYear: Int,
    val totalDays: Int,
    val isLeapYear: Boolean,
    val months: List<MonthSlice>
) {
    /** Days strictly before today that have already passed. */
    val daysPassedBeforeToday: Int
        get() = (dayOfYear - 1).coerceAtLeast(0)

    /** Days remaining after today (0 on Dec 31). */
    val daysLeftAfterToday: Int
        get() = (totalDays - dayOfYear).coerceAtLeast(0)

    /** Days remaining including today (1 on Dec 31). */
    val daysLeftIncludingToday: Int
        get() = (totalDays - dayOfYear + 1).coerceAtLeast(0)

    fun daysPassed(includeTodayAsPassed: Boolean): Int {
        return if (includeTodayAsPassed) dayOfYear else daysPassedBeforeToday
    }

    fun daysLeft(includeTodayAsPassed: Boolean): Int {
        return if (includeTodayAsPassed) daysLeftAfterToday else daysLeftIncludingToday
    }

    fun percentPassed(includeTodayAsPassed: Boolean): Float {
        return (daysPassed(includeTodayAsPassed).toFloat() / totalDays.toFloat()) * 100f
    }

    fun percentLeft(includeTodayAsPassed: Boolean): Float {
        return (daysLeft(includeTodayAsPassed).toFloat() / totalDays.toFloat()) * 100f
    }

    companion object {
        fun fromDate(date: LocalDate = LocalDate.now()): YearProgress {
            val year = date.year
            val isLeap = Year.isLeap(year.toLong())
            val totalDays = if (isLeap) 366 else 365
            val dayOfYear = date.dayOfYear

            val months = Month.values().map { month ->
                val firstOfMonth = LocalDate.of(year, month, 1)
                MonthSlice(
                    month = month,
                    shortName = month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase(Locale.ENGLISH),
                    startDayOfYear = firstOfMonth.dayOfYear,
                    dayCount = month.length(isLeap),
                    firstDayOfWeekOffset = firstOfMonth.dayOfWeek.value - 1
                )
            }

            return YearProgress(
                date = date,
                year = year,
                dayOfYear = dayOfYear,
                totalDays = totalDays,
                isLeapYear = isLeap,
                months = months
            )
        }
    }
}
