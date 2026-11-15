package io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel

import io.github.drahmedabdulrahman10_alt.nabda.ui.components.CalendarPosition
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTaskDayOrder
import io.github.drahmedabdulrahman10_alt.nabda.util.calendarDaysLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.tasksLabel
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.BulkScheduleJsonImporter
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.ScheduleImportSummary
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.NabdaRepository
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Date
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the calendar shows: each day's tasks (ordered like Today) and each week's reflection. */
data class WeeksDashboardData(
    /** yyyyMMdd -> that day's tasks. */
    val tasksByDateKey: Map<String, List<DailyTask>> = emptyMap(),
    /** Week id -> reflection. */
    val reflections: Map<String, String> = emptyMap()
)

class WeeksDashboardViewModel(
    private val repository: NabdaRepository,
    private val currentUserId: String
) : ViewModel() {

    // Where the calendar was left; the ViewModel outlives a visit to another tab.
    val calendarPosition = CalendarPosition()

    private val _isImportingSchedule = MutableStateFlow(false)
    val isImportingSchedule: StateFlow<Boolean> = _isImportingSchedule.asStateFlow()

    private val _importError = MutableStateFlow(null as String?)
    val importError: StateFlow<String?> = _importError.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow(null as String?)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    val uiState: StateFlow<UiState<WeeksDashboardData>> = combine(
        repository.observeTasks(currentUserId),
        repository.observeWeekReflections()
    ) { tasks, reflections ->
        UiState.Success(WeeksDashboardData(tasksByDate(tasks), reflections)) as UiState<WeeksDashboardData>
    }
        .flowOn(Dispatchers.Default)
        .catch { e ->
            Log.w(TAG, "Error observing weeks dashboard", e)
            emit(UiState.Error(e.localizedMessage ?: "تعذّر تحميل الأسابيع"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    fun clearImportError() {
        _importError.value = null
    }

    fun clearStatusBanner() {
        _statusBannerMessage.value = null
    }

    fun saveWeekReflection(weekId: String, reflection: String) {
        viewModelScope.launch {
            try {
                repository.updateWeekReflection(weekId, reflection)
            } catch (e: Exception) {
                Log.w(TAG, "Failed saving reflection", e)
            }
        }
    }

    fun toggleTaskFromCalendar(task: DailyTask) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task.id, !task.isCompleted)
        }
    }

    fun addTaskForDate(targetDate: Date, title: String, priority: TaskPriority) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val dayIdRes = repository.ensureDateInitialized(targetDate)
            val dayId = dayIdRes.getOrElse {
                _statusBannerMessage.value = "تعذّر تهيئة اليوم لإضافة المهمة"
                return@launch
            }
            val createRes = repository.createTask(dayId, title.trim(), priority)
            if (createRes.isSuccess) {
                _statusBannerMessage.value =
                    "تمت إضافة «${title.trim()}» إلى ${ArabicCalendarUtils.formatGregorianArabic(targetDate)}"
            }
        }
    }

    fun openOrCreateDayForDate(targetDate: Date, onReady: (String) -> Unit) {
        val targetDayId = ArabicCalendarUtils.buildDayId(
            currentUserId,
            ArabicCalendarUtils.startOfDay(targetDate)
        )
        viewModelScope.launch {
            repository.ensureDateInitialized(targetDate)
            onReady(targetDayId)
        }
    }

    fun importBulkScheduleJson(
        rawJson: String,
        onSuccess: (ScheduleImportSummary) -> Unit = {}
    ) {
        val parseResult = BulkScheduleJsonImporter.parseScheduleJson(rawJson)
        val parsedDays = parseResult.getOrElse { err ->
            _importError.value = err.localizedMessage ?: "النص المنسوخ غير صالح."
            return
        }

        viewModelScope.launch {
            _isImportingSchedule.value = true
            _importError.value = null
            try {
                val importResult = repository.importScheduleFromJson(parsedDays)
                importResult.fold(
                    onSuccess = { summary ->
                        _statusBannerMessage.value =
                            "تم استيراد ${tasksLabel(summary.tasksCreated)} على ${calendarDaysLabel(summary.daysProcessed)}"
                        onSuccess(summary)
                    },
                    onFailure = { err ->
                        _importError.value = err.localizedMessage ?: "تعذّر حفظ الجدول في قاعدة البيانات."
                    }
                )
            } finally {
                _isImportingSchedule.value = false
            }
        }
    }

    // A task's day id ends with its yyyyMMdd date.
    private fun tasksByDate(tasks: List<DailyTask>): Map<String, List<DailyTask>> =
        tasks.groupBy { it.dayId.substringAfterLast('_') }
            .filterKeys { key -> key.length == 8 && key.all(Char::isDigit) }
            .mapValues { (_, dayTasks) -> dayTasks.sortedWith(DailyTaskDayOrder) }

    private companion object {
        const val TAG = "WeeksDashboardVM"
    }
}
