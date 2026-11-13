package io.github.drahmedabdulrahman10_alt.nabda.data.model

import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Calendar
import java.util.Date

/**
 * How many of this task's own days in a row were missed right before [day], not counting [day]
 * itself. Days the task does not repeat on are skipped, and nothing before the task started counts.
 */
fun FixedTask.missedDaysBefore(day: Date, doneDayIds: Set<String>, userId: String): Int {
    val start = startDate?.let { ArabicCalendarUtils.startOfDay(it.toDate()).time } ?: 0L
    val cursor = Calendar.getInstance().apply {
        time = ArabicCalendarUtils.startOfDay(day)
        add(Calendar.DAY_OF_YEAR, -1)
    }
    var missed = 0
    repeat(400) {
        if (missed >= 60 || cursor.timeInMillis < start) return missed
        if (isScheduledOn(cursor.time)) {
            if (ArabicCalendarUtils.buildDayId(userId, cursor.time) in doneDayIds) return missed
            missed++
        }
        cursor.add(Calendar.DAY_OF_YEAR, -1)
    }
    return missed
}

/** "يومًا" / "يومين" / "3 أيام" / "11 يومًا". */
fun daysLabel(days: Int): String = when {
    days == 1 -> "يومًا"
    days == 2 -> "يومين"
    days in 3..10 -> "$days أيام"
    else -> "$days يومًا"
}

/** Order of a day's tasks: open before done, then "مهمة" / "عادية" / "لاحقًا", then the user's own order. */
val DailyTaskDayOrder: Comparator<DailyTask> =
    compareBy<DailyTask>({ it.isCompleted }, { it.priorityEnum.sortOrder }, { it.sortKey })
