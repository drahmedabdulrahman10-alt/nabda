package io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel

import androidx.compose.runtime.mutableStateListOf
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Goal
import io.github.drahmedabdulrahman10_alt.nabda.data.model.GoalMilestone
import io.github.drahmedabdulrahman10_alt.nabda.data.model.GoalTimeframe
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.NabdaRepository
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Date
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GoalsScreenData(
    val goals: List<Goal> = emptyList(),
    /** "goalId/stepId" -> date of the open task the step was sent to. */
    val stepDates: Map<String, Date> = emptyMap(),
    val thisWeekId: String = "",
    val totalCount: Int = 0,
    val completedCount: Int = 0,
    val averageProgress: Int = 0,
    val userSettings: UserSettings = UserSettings()
)

class GoalsViewModel(
    private val repository: NabdaRepository,
) : ViewModel() {

    // Period groups the user closed and goals the user opened, kept while visiting other tabs.
    val closedGroups = mutableStateListOf<String>()
    val openGoals = mutableStateListOf<String>()

    // A short message for the screen to show (and then clear) with the app's Notifier.
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    // Bumped by «إعادة المحاولة» to read everything again after a failed load.
    private val reload = MutableStateFlow(0)

    fun retryLoad() {
        reload.value++
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<GoalsScreenData>> = reload.flatMapLatest {
        combine(
            repository.observeGoals(),
            repository.observeTasks(),
            repository.observeUserSettings()
        ) { goals, tasks, settings ->
                val stepDates = tasks
                    .filter { !it.isCompleted && it.goalId != null && it.milestoneId != null }
                    .mapNotNull { t -> ArabicCalendarUtils.dateFromDayId(t.dayId)?.let { "${t.goalId}/${t.milestoneId}" to it } }
                    .toMap()
                val total = goals.size
                val completed = goals.count { it.effectiveIsCompleted() }
                val avg = if (total > 0) {
                    goals.sumOf { it.effectiveProgress() } / total
                } else {
                    0
                }
                UiState.Success(
                    GoalsScreenData(
                        goals = goals,
                        stepDates = stepDates,
                        thisWeekId = currentWeekId(),
                        totalCount = total,
                        completedCount = completed,
                        averageProgress = avg,
                        userSettings = settings ?: UserSettings()
                    )
                ) as UiState<GoalsScreenData>
            }
            .catch { e ->
                Log.w(TAG, "Failed observing goals", e)
                emit(UiState.Error(e.localizedMessage ?: "تعذّر تحميل الأهداف الكبرى"))
            }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun clearMessage() {
        _message.value = null
    }

    fun createGoal(
        title: String,
        description: String?,
        timeframe: GoalTimeframe,
        periodLabel: String,
        progress: Int,
        milestones: List<GoalMilestone>
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.createGoal(
                title = title.trim(),
                description = description?.trim()?.takeIf { it.isNotBlank() },
                timeframe = timeframe,
                periodLabel = periodLabel.trim(),
                progress = progress,
                milestones = milestones
            ).fold(
                onSuccess = { _message.value = "تمت إضافة الهدف" },
                onFailure = { _message.value = "تعذّر حفظ الهدف" }
            )
        }
    }

    /** Saves the goal from the edit dialog ([saved] is then shown), or puts back a deleted one. */
    fun updateGoal(goal: Goal, saved: String? = "تم حفظ الهدف") {
        if (goal.title.isBlank()) return
        viewModelScope.launch {
            repository.updateGoal(goal).fold(
                onSuccess = { if (saved != null) _message.value = saved },
                onFailure = { _message.value = "تعذّر حفظ الهدف" }
            )
        }
    }

    fun toggleGoalCompleted(goalId: String) {
        viewModelScope.launch { repository.toggleGoalCompleted(goalId) }
    }

    fun toggleGoalMilestone(goalId: String, milestoneId: String) {
        viewModelScope.launch { repository.toggleGoalMilestone(goalId, milestoneId) }
    }

    fun adjustGoalProgress(goalId: String, delta: Int) {
        viewModelScope.launch { repository.adjustGoalProgress(goalId, delta) }
    }

    fun renameMilestone(goalId: String, milestoneId: String, title: String) {
        if (title.isBlank()) return
        viewModelScope.launch { repository.renameGoalMilestone(goalId, milestoneId, title) }
    }

    fun sendMilestoneToDay(goalId: String, milestoneId: String, date: Date) {
        viewModelScope.launch {
            repository.sendMilestoneToDay(goalId, milestoneId, date).fold(
                onSuccess = { _message.value = "أُرسلت الخطوة إلى ${ArabicCalendarUtils.formatGregorianArabic(date)}" },
                onFailure = { _message.value = "تعذّر إرسال الخطوة" }
            )
        }
    }

    /** Appends proposed steps as milestones on [goalId] and schedules each on its chosen day. */
    suspend fun addAndScheduleMilestones(goalId: String, steps: List<Pair<String, Date>>): Int {
        val cleanSteps = steps.mapNotNull { (title, date) ->
            val clean = title.trim().take(200)
            if (clean.isEmpty()) null else clean to date
        }
        if (cleanSteps.isEmpty()) return 0
        val currentGoal = repository.observeGoals().first().firstOrNull { it.id == goalId } ?: return 0
        val created = cleanSteps.map { (title, date) ->
            GoalMilestone(
                id = "ms_${UUID.randomUUID().toString().take(8)}",
                title = title,
                isDone = false
            ) to date
        }
        val updated = currentGoal.copy(milestones = currentGoal.milestones + created.map { it.first })
        if (repository.updateGoal(updated).isFailure) return 0
        created.forEach { (milestone, date) ->
            repository.sendMilestoneToDay(goalId, milestone.id, date)
        }
        return created.size
    }

    fun setFocusWeek(goalId: String, weekId: String?) {
        viewModelScope.launch { repository.setGoalFocusWeek(goalId, weekId) }
    }

    fun toggleFocusThisWeek(goal: Goal) {
        val week = currentWeekId()
        setFocusWeek(goal.id, if (goal.focusWeekId == week) null else week)
    }

    private fun currentWeekId(): String =
        ArabicCalendarUtils.buildWeekId(LOCAL_USER_ID, ArabicCalendarUtils.getSaturdayOfWeek(Date()))

    fun deleteGoal(goalId: String) {
        viewModelScope.launch { repository.deleteGoal(goalId) }
    }

    companion object {
        private const val TAG = "GoalsViewModel"
    }
}
