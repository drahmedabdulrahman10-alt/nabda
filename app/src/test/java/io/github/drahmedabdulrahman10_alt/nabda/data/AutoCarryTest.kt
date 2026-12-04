package io.github.drahmedabdulrahman10_alt.nabda.data

import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.date
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class AutoCarryTest {

    private val today = date(2026, 11, 24)
    private val todayStartMillis = today.time

    private fun task(id: String, dayId: String, done: Boolean = false) = DailyTask(
        id = id,
        dayId = dayId,
        title = id,
        isCompleted = done
    )

    @Test
    fun overdueIds_movesYesterdayAndOlderUnfinishedOnly() {
        val olderId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, date(2026, 11, 20))
        val yesterdayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, date(2026, 11, 23))
        val todayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, today)
        val tomorrowId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, date(2026, 11, 25))

        val tasks = listOf(
            task("older_open", olderId, done = false),
            task("older_done", olderId, done = true),
            task("yesterday_open", yesterdayId, done = false),
            task("yesterday_done", yesterdayId, done = true),
            task("today_open", todayId, done = false),
            task("tomorrow_open", tomorrowId, done = false),
            task("unparseable", "bad_day_id", done = false)
        )

        assertEquals(
            listOf("older_open", "yesterday_open"),
            AutoCarry.overdueIds(tasks, todayStartMillis)
        )
    }

    @Test
    fun overdueIds_completedTasksStayPut() {
        val yesterdayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, date(2026, 11, 23))
        val tasks = listOf(
            task("done_1", yesterdayId, done = true),
            task("done_2", yesterdayId, done = true)
        )

        assertEquals(emptyList<String>(), AutoCarry.overdueIds(tasks, todayStartMillis))
    }

    @Test
    fun overdueIds_todayAndFutureTasksStayPut() {
        val todayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, today)
        val futureId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, date(2026, 12, 1))
        val tasks = listOf(
            task("today_1", todayId, done = false),
            task("future_1", futureId, done = false)
        )

        assertEquals(emptyList<String>(), AutoCarry.overdueIds(tasks, todayStartMillis))
    }
}
