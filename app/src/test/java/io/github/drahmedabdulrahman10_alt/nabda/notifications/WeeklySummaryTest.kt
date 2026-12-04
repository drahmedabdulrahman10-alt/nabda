package io.github.drahmedabdulrahman10_alt.nabda.notifications

import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTaskCompletion
import io.github.drahmedabdulrahman10_alt.nabda.data.model.NabdaDefaults
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.date
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeeklySummaryTest {

    private fun dayId(d: Date) = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, d)

    // 2026-12-03 is Thursday; its Saturday-starting week is 2026-11-28 (Sat) .. 2026-12-04 (Fri).
    private val thursday = date(2026, 12, 3)

    @Test
    fun countsOnlyCurrentWeekTasksAndFocusMinutes() {
        val prevFriday = date(2026, 11, 27)
        val saturday = date(2026, 11, 28)
        val monday = date(2026, 11, 30)
        val friday = date(2026, 12, 4)
        val nextSaturday = date(2026, 12, 5)

        val tasks = listOf(
            // Outside current week
            DailyTask(id = "old", dayId = dayId(prevFriday), title = "قديمة", isCompleted = true, pomodoroDone = 4),
            DailyTask(id = "next", dayId = dayId(nextSaturday), title = "جاية", isCompleted = true, pomodoroDone = 3),
            // Inside current week: 3 done of 5, total pomodoroDone = 2 + 1 + 0 + 3 + 0 = 6
            DailyTask(id = "t1", dayId = dayId(saturday), title = "1", isCompleted = true, pomodoroDone = 2),
            DailyTask(id = "t2", dayId = dayId(monday), title = "2", isCompleted = true, pomodoroDone = 1),
            DailyTask(id = "t3", dayId = dayId(thursday), title = "3", isCompleted = false, pomodoroDone = 0),
            DailyTask(id = "t4", dayId = dayId(thursday), title = "4", isCompleted = true, pomodoroDone = 3),
            DailyTask(id = "t5", dayId = dayId(friday), title = "5", isCompleted = false, pomodoroDone = 0)
        )

        val summary = computeWeeklySummary(
            tasks = tasks,
            fixedTasks = emptyList(),
            fixedCompletions = emptyList(),
            focusMinutesPerSession = 25,
            now = thursday
        )

        assertEquals(3, summary.completedTasks)
        assertEquals(5, summary.totalTasks)
        assertEquals(150, summary.focusMinutes)
        assertNull(summary.longestStreak)
        val body = summary.formatBody()
        assertTrue(body.contains("أنجزت 3 مهام من 5"))
        assertFalse(body.contains("أطول سلسلة"))
        assertTrue(body.contains("دقايق التركيز: 150"))
    }

    @Test
    fun picksLongestStreakOverActiveFixedTasksOnly() {
        val activeShort = FixedTask(id = "f1", title = "صلاة الضحى", isActive = true)
        val activeLong = FixedTask(id = "f2", title = "ورد القرآن", isActive = true)
        val inactiveLongest = FixedTask(id = "f3", title = "عادة متوقفة", isActive = false)

        val completions = listOf(
            // activeShort: 2 days (Wed, Thu)
            FixedTaskCompletion(fixedTaskId = "f1", dayId = dayId(date(2026, 12, 2))),
            FixedTaskCompletion(fixedTaskId = "f1", dayId = dayId(date(2026, 12, 3))),
            // activeLong: 4 days (Mon..Thu)
            FixedTaskCompletion(fixedTaskId = "f2", dayId = dayId(date(2026, 11, 30))),
            FixedTaskCompletion(fixedTaskId = "f2", dayId = dayId(date(2026, 12, 1))),
            FixedTaskCompletion(fixedTaskId = "f2", dayId = dayId(date(2026, 12, 2))),
            FixedTaskCompletion(fixedTaskId = "f2", dayId = dayId(date(2026, 12, 3))),
            // inactiveLongest: 6 days (Sat..Thu) -> must be ignored
            FixedTaskCompletion(fixedTaskId = "f3", dayId = dayId(date(2026, 11, 28))),
            FixedTaskCompletion(fixedTaskId = "f3", dayId = dayId(date(2026, 11, 29))),
            FixedTaskCompletion(fixedTaskId = "f3", dayId = dayId(date(2026, 11, 30))),
            FixedTaskCompletion(fixedTaskId = "f3", dayId = dayId(date(2026, 12, 1))),
            FixedTaskCompletion(fixedTaskId = "f3", dayId = dayId(date(2026, 12, 2))),
            FixedTaskCompletion(fixedTaskId = "f3", dayId = dayId(date(2026, 12, 3)))
        )

        val summary = computeWeeklySummary(
            tasks = emptyList(),
            fixedTasks = listOf(activeShort, activeLong, inactiveLongest),
            fixedCompletions = completions,
            focusMinutesPerSession = 25,
            now = thursday
        )

        assertEquals(WeeklyStreak("ورد القرآن", 4), summary.longestStreak)
        assertTrue(summary.formatBody().contains("أطول سلسلة: ورد القرآن 🔥 4 يوم"))
    }

    @Test
    fun usesTasksLabelForArabicPlurals() {
        val oneTask = listOf(DailyTask(id = "1", dayId = dayId(thursday), isCompleted = true))
        val twoTasks = listOf(
            DailyTask(id = "1", dayId = dayId(thursday), isCompleted = true),
            DailyTask(id = "2", dayId = dayId(thursday), isCompleted = true)
        )
        val elevenTasks = (1..11).map {
            DailyTask(id = "$it", dayId = dayId(thursday), isCompleted = true)
        }

        assertTrue(
            computeWeeklySummary(oneTask, emptyList(), emptyList(), 25, thursday)
                .formatBody().startsWith("أنجزت مهمة واحدة من 1")
        )
        assertTrue(
            computeWeeklySummary(twoTasks, emptyList(), emptyList(), 25, thursday)
                .formatBody().startsWith("أنجزت مهمتين من 2")
        )
        assertTrue(
            computeWeeklySummary(elevenTasks, emptyList(), emptyList(), 25, thursday)
                .formatBody().startsWith("أنجزت 11 مهمة من 11")
        )
    }

    @Test
    fun picksExistingQuranAyahAndRotatesByWeek() {
        val validQuran = NabdaDefaults.defaultQuotes.filter { it.first.startsWith("﴿") }.map { it.first }.toSet()
        assertTrue(validQuran.isNotEmpty())

        val week1 = computeWeeklySummary(emptyList(), emptyList(), emptyList(), 25, date(2026, 12, 3))
        val week2 = computeWeeklySummary(emptyList(), emptyList(), emptyList(), 25, date(2026, 12, 10))
        val week3 = computeWeeklySummary(emptyList(), emptyList(), emptyList(), 25, date(2026, 12, 17))

        assertTrue(week1.ayahText in validQuran)
        assertTrue(week2.ayahText in validQuran)
        assertTrue(week3.ayahText in validQuran)
        if (validQuran.size > 1) {
            assertNotEquals(week1.ayahText, week2.ayahText)
        }
        assertTrue(week1.formatBody().contains(week1.ayahText))
    }

    @Test
    fun nextWeeklySummaryTrigger_targetsNextThursdayAt2100() {
        val tz = TimeZone.getTimeZone("UTC")
        fun utcMillis(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
            Calendar.getInstance(tz).apply {
                clear()
                set(year, month - 1, day, hour, minute, 0)
            }.timeInMillis

        val expectedThu = utcMillis(2026, 12, 3, 21, 0)
        val expectedNextThu = utcMillis(2026, 12, 10, 21, 0)

        // Wednesday afternoon -> tomorrow Thursday 21:00
        assertEquals(expectedThu, nextWeeklySummaryTriggerMillis(utcMillis(2026, 12, 2, 15, 0), timeZone = tz))
        // Thursday 20:59 -> today Thursday 21:00
        assertEquals(expectedThu, nextWeeklySummaryTriggerMillis(utcMillis(2026, 12, 3, 20, 59), timeZone = tz))
        // Thursday 21:00 exactly -> next week's Thursday 21:00
        assertEquals(expectedNextThu, nextWeeklySummaryTriggerMillis(expectedThu, timeZone = tz))
        // Thursday 20:59 when this Thursday's trigger already fired -> next week's Thursday 21:00
        assertEquals(expectedNextThu, nextWeeklySummaryTriggerMillis(utcMillis(2026, 12, 3, 20, 59), lastFiredTriggerAt = expectedThu, timeZone = tz))
        // Friday morning -> next Thursday 21:00
        assertEquals(expectedNextThu, nextWeeklySummaryTriggerMillis(utcMillis(2026, 12, 4, 10, 0), timeZone = tz))
        // Saturday morning -> next Thursday 21:00
        assertEquals(expectedNextThu, nextWeeklySummaryTriggerMillis(utcMillis(2026, 12, 5, 9, 0), timeZone = tz))
    }
}
