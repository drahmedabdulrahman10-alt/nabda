package io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel

import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTaskCompletion
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Timestamp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.missedDaysBefore
import io.github.drahmedabdulrahman10_alt.nabda.date
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Calendar
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class FixedTaskStatusTest {

    private val user = "local"
    private fun id(d: Date) = ArabicCalendarUtils.buildDayId(user, d)
    private fun plus(d: Date, days: Int): Date = Calendar.getInstance().apply { time = d; add(Calendar.DAY_OF_YEAR, days) }.time
    private fun daysBack(from: Date, vararg back: Int) = back.mapTo(HashSet()) { id(plus(from, -it)) }

    /** The streak loop as it was written inline in buildDailyScreenData before it moved out. */
    private fun reference(habit: FixedTask, doneDays: Set<String>, dayDate: Date, selectedDayId: String, now: Date, limit: Int): FixedTaskStatusUi {
        val prefix = selectedDayId.substringBeforeLast('_') + "_"
        val cursor = Calendar.getInstance()
        val doneOnSelected = selectedDayId in doneDays
        var streak = 0
        cursor.time = dayDate
        if (!doneOnSelected) cursor.add(Calendar.DAY_OF_YEAR, -1)
        for (step in 0 until 400) {
            if (habit.isScheduledOn(cursor.time)) {
                if ((prefix + ArabicCalendarUtils.dateKey(cursor)) !in doneDays) break
                streak++
            }
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        return FixedTaskStatusUi(habit, doneOnSelected, streak, habit.missedDaysBefore(now, doneDays, user) >= limit)
    }

    // 2026-11-15 is a Sunday.
    private val today = date(2026, 11, 15)

    @Test
    fun sameResultAsTheOldLoop() {
        val tasks = listOf(
            FixedTask(id = "a"),
            FixedTask(id = "b", weekDays = 0b0000101),
            FixedTask(id = "c", weekDays = 0b1000000),
            FixedTask(id = "d", startDate = Timestamp(date(2026, 11, 1))),
            FixedTask(id = "e", weekDays = 0b0111110, startDate = Timestamp(date(2026, 10, 20)))
        )
        val doneSets = listOf(
            emptySet(),
            daysBack(today, 0),
            daysBack(today, 1, 2, 3),
            daysBack(today, 0, 1, 2, 4, 5),
            (0..45).mapTo(HashSet()) { id(plus(today, -it)) },
            (1..420).filter { it % 7 != 3 }.mapTo(HashSet()) { id(plus(today, -it)) },
            daysBack(today, 2, 7, 9, 14)
        )
        val selectedDays = listOf(today, plus(today, -1), plus(today, -6), plus(today, -30), plus(today, 1))
        var cases = 0
        for (task in tasks) for (done in doneSets) for (day in selectedDays) for (limit in listOf(1, 2, 5)) {
            val expected = reference(task, done, day, id(day), today, limit)
            assertEquals("${task.id} ${id(day)} $limit", expected, computeFixedTaskStatus(task, done, day, id(day), today, limit))
            cases++
        }
        assertEquals(tasks.size * doneSets.size * selectedDays.size * 3, cases)
    }

    @Test
    fun longStreaksCountEveryScheduledDay() {
        val done = (0..59).mapTo(HashSet()) { id(plus(today, -it)) }
        assertEquals(60, computeFixedTaskStatus(FixedTask(id = "a"), done, today, id(today), today, 3).currentStreakDays)
    }

    private class Counting {
        val calls = mutableListOf<String>()
        val cache = FixedTaskStatusCache { habit, done, day, sel, now, limit ->
            calls += habit.id
            computeFixedTaskStatus(habit, done, day, sel, now, limit)
        }
    }

    private fun done(task: String, vararg back: Int) = back.map { FixedTaskCompletion(fixedTaskId = task, dayId = id(plus(today, -it))) }

    @Test
    fun unchangedInputsReuseTheSameResult() {
        val c = Counting()
        val habits = listOf(FixedTask(id = "a"), FixedTask(id = "b"))
        val completions = done("a", 0, 1) + done("b", 1)
        val first = c.cache.statuses(habits, completions, today, id(today), today, 3)
        // A new but equal list (as after ticking a plain task) still reuses everything.
        val second = c.cache.statuses(habits.toList(), completions.toList(), today, id(today), today, 3)
        assertEquals(listOf("a", "b"), c.calls)
        assertSame(first[0], second[0])
        assertSame(first[1], second[1])
        assertEquals(2, first[0].currentStreakDays)
    }

    @Test
    fun onlyTheTaskWhoseCompletionsChangedIsWorkedOutAgain() {
        val c = Counting()
        val habits = listOf(FixedTask(id = "a"), FixedTask(id = "b"))
        val before = c.cache.statuses(habits, done("a", 1) + done("b", 1), today, id(today), today, 3)
        c.calls.clear()
        val after = c.cache.statuses(habits, done("a", 0, 1) + done("b", 1), today, id(today), today, 3)
        assertEquals(listOf("a"), c.calls)
        assertSame(before[1], after[1])
        assertEquals(2, after[0].currentStreakDays)
        assertEquals(true, after[0].isCompletedOnSelectedDay)
    }

    @Test
    fun selectedDayDateTaskAndSettingChangesWorkItOutAgain() {
        val c = Counting()
        val a = FixedTask(id = "a")
        val completions = done("a", 1, 2)
        val base = c.cache.statuses(listOf(a), completions, today, id(today), today, 3)[0]

        val yesterday = plus(today, -1)
        assertNotSame(base, c.cache.statuses(listOf(a), completions, yesterday, id(yesterday), today, 3)[0])
        c.cache.statuses(listOf(a), completions, today, id(today), today, 3)

        // The day rolls over: same selected day, but "now" is tomorrow.
        val tomorrow = plus(today, 1)
        c.cache.statuses(listOf(a), completions, today, id(today), tomorrow, 3)

        // The task itself changes (its weekdays).
        c.cache.statuses(listOf(a.copy(weekDays = 0b0000001)), completions, today, id(today), tomorrow, 3)

        // The missed-days setting changes.
        c.cache.statuses(listOf(a.copy(weekDays = 0b0000001)), completions, today, id(today), tomorrow, 5)

        assertEquals(listOf("a", "a", "a", "a", "a", "a"), c.calls)
    }

    @Test
    fun sameDateLaterInTheDayIsReused() {
        val c = Counting()
        val a = FixedTask(id = "a")
        c.cache.statuses(listOf(a), done("a", 1), today, id(today), today, 3)
        val later = Date(today.time + 15 * 60 * 60 * 1000L)
        c.cache.statuses(listOf(a), done("a", 1), today, id(today), later, 3)
        assertEquals(listOf("a"), c.calls)
    }
}
