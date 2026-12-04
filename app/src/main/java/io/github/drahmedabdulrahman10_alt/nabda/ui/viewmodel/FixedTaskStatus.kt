package io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel

import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTaskCompletion
import io.github.drahmedabdulrahman10_alt.nabda.data.model.missedDaysBefore
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Calendar
import java.util.Date

/**
 * A daily task's state on [dayDate] (whose id is [selectedDayId]): done or not, its streak, and
 * whether it has been missed [habitMissedDays] of its days in a row before [now].
 * Only the task's own weekdays count: days it does not repeat on neither break a streak nor add
 * to the missed-days warning.
 */
internal fun computeFixedTaskStatus(
    habit: FixedTask,
    doneDays: Set<String>,
    dayDate: Date,
    selectedDayId: String,
    now: Date,
    habitMissedDays: Int
): FixedTaskStatusUi {
    val prefix = selectedDayId.substringBeforeLast('_') + "_"
    val doneOnSelected = selectedDayId in doneDays
    var streak = 0
    val cursor = Calendar.getInstance()
    cursor.time = dayDate
    if (!doneOnSelected) cursor.add(Calendar.DAY_OF_YEAR, -1)
    for (step in 0 until 400) {
        if (habit.isScheduledOn(cursor.time)) {
            if ((prefix + ArabicCalendarUtils.dateKey(cursor)) !in doneDays) break
            streak++
        }
        cursor.add(Calendar.DAY_OF_YEAR, -1)
    }
    return FixedTaskStatusUi(
        fixedTask = habit,
        isCompletedOnSelectedDay = doneOnSelected,
        currentStreakDays = streak,
        isWarningActive = habit.missedDaysBefore(now, doneDays, LOCAL_USER_ID) >= habitMissedDays
    )
}

/**
 * Keeps each daily task's status between screen updates. Ticking a plain task, the focus counter
 * or anything else that is not this task's completions reuses the result; it is worked out again
 * only when the task itself, its done days, the selected day, today's date or the missed-days
 * setting change.
 */
internal class FixedTaskStatusCache(
    private val compute: (FixedTask, Set<String>, Date, String, Date, Int) -> FixedTaskStatusUi = ::computeFixedTaskStatus
) {
    private class Entry(
        val habit: FixedTask,
        val doneDays: Set<String>,
        val selectedDayId: String,
        val today: String,
        val habitMissedDays: Int,
        val status: FixedTaskStatusUi
    )

    private val entries = HashMap<String, Entry>()
    private var lastCompletions: List<FixedTaskCompletion>? = null
    private var doneDaysByTask: Map<String, Set<String>> = emptyMap()

    /** Status of each of [habits], in order. */
    @Synchronized
    fun statuses(
        habits: List<FixedTask>,
        completions: List<FixedTaskCompletion>,
        dayDate: Date,
        selectedDayId: String,
        now: Date,
        habitMissedDays: Int
    ): List<FixedTaskStatusUi> {
        if (completions !== lastCompletions) {
            val byTask = HashMap<String, HashSet<String>>()
            for (completion in completions) {
                byTask.getOrPut(completion.fixedTaskId) { HashSet() }.add(completion.dayId)
            }
            doneDaysByTask = byTask
            lastCompletions = completions
        }
        val today = ArabicCalendarUtils.dateKey(Calendar.getInstance().apply { time = now })
        val result = habits.map { habit ->
            val doneDays = doneDaysByTask[habit.id] ?: emptySet()
            val old = entries[habit.id]
            if (old != null && old.habit == habit && old.selectedDayId == selectedDayId && old.today == today &&
                old.habitMissedDays == habitMissedDays && (old.doneDays === doneDays || old.doneDays == doneDays)
            ) {
                old.status
            } else {
                val status = compute(habit, doneDays, dayDate, selectedDayId, now, habitMissedDays)
                entries[habit.id] = Entry(habit, doneDays, selectedDayId, today, habitMissedDays, status)
                status
            }
        }
        if (entries.size > habits.size) {
            val ids = habits.mapTo(HashSet()) { it.id }
            entries.keys.retainAll(ids)
        }
        return result
    }
}
