package io.github.drahmedabdulrahman10_alt.nabda.data.model

import io.github.drahmedabdulrahman10_alt.nabda.date
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import io.github.drahmedabdulrahman10_alt.nabda.util.daysLabel
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Test

class FixedTaskMissedDaysTest {

    private val user = "local"
    private fun done(vararg days: Date) = days.map { ArabicCalendarUtils.buildDayId(user, it) }.toSet()

    // 2026-11-15 is a Sunday.
    private val today = date(2026, 11, 15)

    @Test
    fun everyDay_countsMissedDaysBackToTheLastDoneOne() {
        val task = FixedTask(weekDays = FixedTask.EVERY_DAY)
        assertEquals(3, task.missedDaysBefore(today, done(date(2026, 11, 11)), user))
    }

    @Test
    fun doneYesterday_isZero() {
        assertEquals(0, FixedTask().missedDaysBefore(today, done(date(2026, 11, 14)), user))
    }

    @Test
    fun todayItselfIsNotCounted() {
        assertEquals(1, FixedTask().missedDaysBefore(today, done(date(2026, 11, 13), today), user))
    }

    @Test
    fun onlyTheTasksOwnDaysCount() {
        // Saturday (bit 0) and Monday (bit 2) only.
        val task = FixedTask(weekDays = 0b0000101)
        // Before Sunday the 15th: Sat 14 missed, Mon 9 missed, Sat 7 done.
        assertEquals(2, task.missedDaysBefore(today, done(date(2026, 11, 7)), user))
    }

    @Test
    fun nothingBeforeTheStartDateCounts() {
        val task = FixedTask(startDate = Timestamp(date(2026, 11, 12)))
        assertEquals(3, task.missedDaysBefore(today, emptySet(), user))
    }

    @Test
    fun stopsAtSixty() {
        assertEquals(60, FixedTask().missedDaysBefore(today, emptySet(), user))
    }

    @Test
    fun daysLabel_arabicPlurals() {
        assertEquals("يومًا", daysLabel(1))
        assertEquals("يومين", daysLabel(2))
        assertEquals("3 أيام", daysLabel(3))
        assertEquals("10 أيام", daysLabel(10))
        assertEquals("11 يومًا", daysLabel(11))
    }
}
