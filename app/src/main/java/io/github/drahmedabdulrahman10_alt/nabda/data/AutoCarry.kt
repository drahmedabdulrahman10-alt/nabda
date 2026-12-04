package io.github.drahmedabdulrahman10_alt.nabda.data

import android.content.Context
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Date
import kotlinx.coroutines.flow.first

/** Moves unfinished tasks from earlier days into today when the user enables auto-carry. */
object AutoCarry {

    suspend fun run(context: Context) {
        val repository = RepositoryModule.provideNabdaRepository(context.applicationContext)
        val settings = repository.observeUserSettings().first() ?: return
        if (!settings.autoCarryUnfinished) return
        val todayStart = ArabicCalendarUtils.startOfDay(Date())
        val ids = overdueIds(repository.observeTasks().first(), todayStart.time)
        if (ids.isEmpty()) return
        val todayDayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, todayStart)
        repository.moveTasksToDay(ids, todayDayId)
    }

    internal fun overdueIds(tasks: List<DailyTask>, todayStartMillis: Long): List<String> =
        tasks.mapNotNull { task ->
            if (task.isCompleted) return@mapNotNull null
            val taskDate = ArabicCalendarUtils.dateFromDayId(task.dayId) ?: return@mapNotNull null
            if (taskDate.time < todayStartMillis) task.id else null
        }
}
