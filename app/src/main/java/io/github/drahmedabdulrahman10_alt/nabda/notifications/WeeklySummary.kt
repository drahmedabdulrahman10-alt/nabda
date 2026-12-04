package io.github.drahmedabdulrahman10_alt.nabda.notifications

import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTaskCompletion
import io.github.drahmedabdulrahman10_alt.nabda.data.model.NabdaDefaults
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.computeFixedTaskStatus
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import io.github.drahmedabdulrahman10_alt.nabda.util.tasksLabel
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

internal data class WeeklyStreak(
    val title: String,
    val days: Int
)

internal data class WeeklySummary(
    val completedTasks: Int,
    val totalTasks: Int,
    val longestStreak: WeeklyStreak?,
    val focusMinutes: Int,
    val ayahText: String,
    val ayahSource: String
) {
    fun formatBody(): String = buildList {
        add("أنجزت ${tasksLabel(completedTasks)} من $totalTasks")
        longestStreak?.let { add("أطول سلسلة: ${it.title} 🔥 ${it.days} يوم") }
        add("دقايق التركيز: $focusMinutes")
        if (ayahText.isNotBlank()) {
            add(if (ayahSource.isBlank()) ayahText else "$ayahText — $ayahSource")
        }
    }.joinToString("\n")
}

/**
 * Computes the weekly summary for the Saturday-starting week containing [now].
 * Uses only existing Quran entries from [NabdaDefaults.defaultQuotes].
 */
internal fun computeWeeklySummary(
    tasks: List<DailyTask>,
    fixedTasks: List<FixedTask>,
    fixedCompletions: List<FixedTaskCompletion>,
    focusMinutesPerSession: Int,
    now: Date,
    userId: String = LOCAL_USER_ID
): WeeklySummary {
    val weekStart = ArabicCalendarUtils.getSaturdayOfWeek(now)
    val weekEnd = ArabicCalendarUtils.getFridayOfWeek(weekStart)

    val weekTasks = tasks.filter { task ->
        val day = ArabicCalendarUtils.dateFromDayId(task.dayId) ?: return@filter false
        !day.before(weekStart) && !day.after(weekEnd)
    }
    val completedTasks = weekTasks.count { it.isCompleted }
    val totalTasks = weekTasks.size
    val focusMinutes = weekTasks.sumOf { it.pomodoroDone.coerceAtLeast(0) } *
        focusMinutesPerSession.coerceAtLeast(0)

    val doneDaysByTask = fixedCompletions
        .groupBy({ it.fixedTaskId }, { it.dayId })
        .mapValues { it.value.toHashSet() }
    val today = ArabicCalendarUtils.startOfDay(now)
    val todayId = ArabicCalendarUtils.buildDayId(userId, today)
    val longestStreak = fixedTasks
        .filter { it.isActive }
        .map { habit ->
            val status = computeFixedTaskStatus(
                habit = habit,
                doneDays = doneDaysByTask[habit.id].orEmpty(),
                dayDate = today,
                selectedDayId = todayId,
                now = now,
                habitMissedDays = 1
            )
            WeeklyStreak(habit.title, status.currentStreakDays)
        }
        .filter { it.days > 0 }
        .maxByOrNull { it.days }

    val quranQuotes = NabdaDefaults.defaultQuotes.filter { it.first.startsWith("﴿") }
    val weekNumber = Calendar.getInstance().apply {
        firstDayOfWeek = Calendar.SATURDAY
        minimalDaysInFirstWeek = 1
        time = weekStart
    }.get(Calendar.WEEK_OF_YEAR)
    val ayah = quranQuotes.takeIf { it.isNotEmpty() }?.let { list ->
        list[(weekNumber and Int.MAX_VALUE) % list.size]
    }

    return WeeklySummary(
        completedTasks = completedTasks,
        totalTasks = totalTasks,
        longestStreak = longestStreak,
        focusMinutes = focusMinutes,
        ayahText = ayah?.first.orEmpty(),
        ayahSource = ayah?.second.orEmpty()
    )
}

/** Next Thursday at 21:00 local time strictly after [nowMillis] and distinct from [lastFiredTriggerAt]. */
internal fun nextWeeklySummaryTriggerMillis(
    nowMillis: Long,
    lastFiredTriggerAt: Long = 0L,
    timeZone: TimeZone = TimeZone.getDefault()
): Long {
    val cal = Calendar.getInstance(timeZone).apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 21)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        val currentDow = get(Calendar.DAY_OF_WEEK)
        val daysUntilThursday = (Calendar.THURSDAY - currentDow + 7) % 7
        add(Calendar.DAY_OF_YEAR, daysUntilThursday)
        if (timeInMillis <= nowMillis || timeInMillis == lastFiredTriggerAt) {
            add(Calendar.DAY_OF_YEAR, 7)
        }
    }
    return cal.timeInMillis
}
