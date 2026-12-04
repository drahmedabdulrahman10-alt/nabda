package io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel

import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test

class DailyTasksMidnightTest {

    private fun timeIn(
        tz: TimeZone,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int = 0,
        millisecond: Int = 0
    ): Long = Calendar.getInstance(tz).apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, day)
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, second)
        set(Calendar.MILLISECOND, millisecond)
    }.timeInMillis

    @Test
    fun normalDay_returnsTimeUntilMidnightPlusOneSecond() {
        val utc = TimeZone.getTimeZone("UTC")
        // 14:30:00 -> 9h 30m until midnight, plus 1s margin.
        val now = timeIn(utc, 2026, 6, 15, hour = 14, minute = 30)
        val expected = (9L * 3600L + 30L * 60L + 1L) * 1_000L
        assertEquals(expected, millisUntilNextMidnight(now, utc))
    }

    @Test
    fun oneMinuteBeforeMidnight_returnsSixtyOneSeconds() {
        val cairo = TimeZone.getTimeZone("GMT+02:00")
        val now = timeIn(cairo, 2026, 11, 20, hour = 23, minute = 59)
        assertEquals(61_000L, millisUntilNextMidnight(now, cairo))
    }

    @Test
    fun exactMidnight_waitsFullDayPlusOneSecond() {
        val utc = TimeZone.getTimeZone("UTC")
        val now = timeIn(utc, 2026, 6, 15, hour = 0, minute = 0)
        assertEquals(24L * 3600L * 1_000L + 1_000L, millisUntilNextMidnight(now, utc))
    }
}
