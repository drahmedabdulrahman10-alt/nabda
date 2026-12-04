package io.github.drahmedabdulrahman10_alt.nabda.data.repository

import io.github.drahmedabdulrahman10_alt.nabda.data.ai.ScheduleImportSummary
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.ScheduledDayDto
import io.github.drahmedabdulrahman10_alt.nabda.backup.BackupData
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Contact
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTaskCompletion
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Goal
import io.github.drahmedabdulrahman10_alt.nabda.data.model.GoalMilestone
import io.github.drahmedabdulrahman10_alt.nabda.data.model.GoalTimeframe
import io.github.drahmedabdulrahman10_alt.nabda.data.model.PinnedContactCompletion
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Quote
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Date
import kotlinx.coroutines.flow.Flow

/** The app stores everything on the device, so every record belongs to this single owner. */
const val LOCAL_USER_ID = "local"

interface NabdaRepository {
    /** Week reflections by week id (see ArabicCalendarUtils.buildWeekId). */
    fun observeWeekReflections(): Flow<Map<String, String>>
    fun observeTasks(): Flow<List<DailyTask>>
    fun observeFixedTasks(): Flow<List<FixedTask>>
    fun observeFixedTaskCompletions(): Flow<List<FixedTaskCompletion>>
    fun observeContacts(): Flow<List<Contact>>
    fun observePinnedContactCompletions(): Flow<List<PinnedContactCompletion>>
    fun observeQuotes(): Flow<List<Quote>>
    fun observeUserSettings(): Flow<UserSettings?>
    fun observeGoals(): Flow<List<Goal>>

    suspend fun updateWeekReflection(weekId: String, reflection: String)
    suspend fun importScheduleFromJson(scheduledDays: List<ScheduledDayDto>): Result<ScheduleImportSummary>

    suspend fun createTask(dayId: String, title: String, priority: TaskPriority): Result<String>
    suspend fun restoreTask(task: DailyTask): Result<Unit>
    suspend fun toggleTaskCompleted(taskId: String, isCompleted: Boolean): Result<Unit>
    suspend fun updateTaskDetails(
        taskId: String,
        title: String,
        priority: TaskPriority,
        reminderMinuteOfDay: Int? = null,
        reminderPrayer: String? = null
    ): Result<Unit>
    suspend fun moveTaskToDay(taskId: String, targetDayId: String, movedFromDayId: String?): Result<Unit>
    suspend fun moveTasksToDay(taskIds: List<String>, targetDayId: String): Result<Unit>
    suspend fun moveTaskToDate(task: DailyTask, targetDate: Date): Result<String>
    suspend fun deleteTask(taskId: String): Result<Unit>
    suspend fun reorderTasks(orderedIds: List<String>): Result<Unit>

    suspend fun createFixedTask(
        title: String,
        order: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        weekDays: Int = FixedTask.EVERY_DAY,
        reminderPrayer: String? = null
    ): Result<String>
    suspend fun updateFixedTask(fixedTask: FixedTask): Result<Unit>
    suspend fun deleteFixedTask(fixedTaskId: String): Result<Unit>
    suspend fun restoreFixedTask(fixedTask: FixedTask): Result<Unit>
    suspend fun toggleFixedTaskCompletion(fixedTaskId: String, dayId: String, currentlyCompleted: Boolean): Result<Unit>

    suspend fun createContact(name: String, phone: String, isPinned: Boolean): Result<String>
    suspend fun updateContact(contact: Contact): Result<Unit>
    suspend fun deleteContact(contactId: String): Result<Unit>
    suspend fun restoreContact(contact: Contact): Result<Unit>
    suspend fun markContactSuggestedOrContacted(contactId: String): Result<Unit>
    suspend fun togglePinnedContactCompletion(contactId: String, dayId: String, currentlyCompleted: Boolean): Result<Unit>

    suspend fun createQuote(text: String, author: String?): Result<String>
    suspend fun updateQuote(quoteId: String, text: String, author: String?): Result<Unit>
    suspend fun deleteQuote(quoteId: String): Result<Unit>
    suspend fun restoreQuote(quote: Quote): Result<Unit>

    suspend fun saveUserSettings(settings: UserSettings): Result<Unit>
    suspend fun setAzkarDailyTasks(enabled: Boolean): Result<Unit>

    suspend fun createGoal(
        title: String,
        description: String?,
        timeframe: GoalTimeframe,
        periodLabel: String,
        progress: Int = 0,
        milestones: List<GoalMilestone> = emptyList()
    ): Result<String>
    /** Saves a whole goal as given (the edit dialog, or undoing a delete). */
    suspend fun updateGoal(goal: Goal): Result<Unit>

    // The goal edits below take the goal's id and change the goal as it is stored at that moment,
    // so two quick taps never write an older copy over a newer one.
    suspend fun toggleGoalCompleted(goalId: String): Result<Unit>
    suspend fun toggleGoalMilestone(goalId: String, milestoneId: String): Result<Unit>
    suspend fun renameGoalMilestone(goalId: String, milestoneId: String, title: String): Result<Unit>
    suspend fun adjustGoalProgress(goalId: String, delta: Int): Result<Unit>
    suspend fun setGoalFocusWeek(goalId: String, weekId: String?): Result<Unit>
    suspend fun deleteGoal(goalId: String): Result<Unit>

    /** Puts a goal step on a day as a task linked to it (or moves the step's open task there). */
    suspend fun sendMilestoneToDay(goalId: String, milestoneId: String, date: Date): Result<String>
    suspend fun updateTaskPomodoro(taskId: String, planned: Int, done: Int): Result<Unit>

    /** A copy of every table, for a backup file (AI keys left out). */
    suspend fun exportBackup(): Result<BackupData>
    /** Replaces all data with [data] and refreshes every screen; keeps this phone's AI keys. */
    suspend fun restoreBackup(data: BackupData): Result<Unit>
}
