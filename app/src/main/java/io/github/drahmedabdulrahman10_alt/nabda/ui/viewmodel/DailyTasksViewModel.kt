package io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel

import io.github.drahmedabdulrahman10_alt.nabda.util.tasksLabel
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTaskDayOrder
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.AiTaskAssistantService
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Contact
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DEFAULT_WHATSAPP_MESSAGE
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTaskCompletion
import io.github.drahmedabdulrahman10_alt.nabda.data.model.NabdaDefaults
import io.github.drahmedabdulrahman10_alt.nabda.data.model.PinnedContactCompletion
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Quote
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.NabdaRepository
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import io.github.drahmedabdulrahman10_alt.nabda.util.AsrMadhab
import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerMethod
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.calculatePrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.fallbackMinuteAfterPrayer
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FixedTaskStatusUi(
    val fixedTask: FixedTask,
    val isCompletedOnSelectedDay: Boolean,
    val currentStreakDays: Int,
    val isWarningActive: Boolean
)

data class PinnedContactStatusUi(
    val contact: Contact,
    val isCompletedOnSelectedDay: Boolean
)

/** One cell of the week strip at the top of the day screen. */
data class DayChipUi(
    val dayId: String,
    val letter: String,
    val dayOfMonth: Int,
    val isToday: Boolean,
    val isSelected: Boolean,
    val hasOpenTasks: Boolean
)

data class DailyScreenData(
    val selectedDayId: String = "",
    val weekDays: List<DayChipUi> = emptyList(),
    val isToday: Boolean = true,
    val gregorianHeader: String = "",
    val hijriHeader: String = "",
    val dailyQuote: Quote = Quote(
        text = NabdaDefaults.defaultQuotes.first().first,
        author = NabdaDefaults.defaultQuotes.first().second
    ),
    val allQuotes: List<Quote> = emptyList(),
    val rotatingSuggestedContact: Contact? = null,
    val pinnedContacts: List<PinnedContactStatusUi> = emptyList(),
    val allContacts: List<Contact> = emptyList(),
    val fixedTasks: List<FixedTaskStatusUi> = emptyList(),
    val allFixedTasks: List<FixedTask> = emptyList(),
    val tasks: List<DailyTask> = emptyList(),
    val overdueTasks: List<DailyTask> = emptyList(),
    val overallProgressFraction: Float = 0f,
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    /** Done tasks fold under one line (a setting, off by default). */
    val foldDoneTasks: Boolean = false,
    /** Group open tasks by prayer windows when a location is configured (off by default). */
    val prayerDayLayout: Boolean = false,
    /** Prayer times for the selected day when a location is set; null without a location. */
    val prayerTimes: PrayerTimes? = null,
    /** Light haptic when marking a task or daily habit done. */
    val hapticFeedback: Boolean = true,
    val whatsAppMessage: String = DEFAULT_WHATSAPP_MESSAGE
)

class DailyTasksViewModel(
    private val repository: NabdaRepository,
    private val aiTaskAssistantService: AiTaskAssistantService = AiTaskAssistantService()
) : ViewModel() {

    private fun dayIdOf(date: Date) = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, date)

    private val todayId = MutableStateFlow(dayIdOf(Date()))
    private val _selectedDayId = MutableStateFlow(todayId.value)

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private val _isAiParsing = MutableStateFlow(false)
    val isAiParsing: StateFlow<Boolean> = _isAiParsing.asStateFlow()

    private val _aiDialogError = MutableStateFlow<String?>(null)
    val aiDialogError: StateFlow<String?> = _aiDialogError.asStateFlow()

    private val latestSettings = MutableStateFlow(UserSettings(id = LOCAL_USER_ID, userId = LOCAL_USER_ID))

    /** Live user settings, available even on screens that do not collect [uiState]. */
    val userSettings: StateFlow<UserSettings> = repository.observeUserSettings()
        .map { it ?: UserSettings(id = LOCAL_USER_ID, userId = LOCAL_USER_ID) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserSettings(id = LOCAL_USER_ID, userId = LOCAL_USER_ID)
        )

    private data class TaskStreams(
        val tasks: List<DailyTask>,
        val fixedTasks: List<FixedTask>,
        val fixedCompletions: List<FixedTaskCompletion>
    )

    private data class PeopleStreams(
        val contacts: List<Contact>,
        val pinnedCompletions: List<PinnedContactCompletion>,
        val quotes: List<Quote>
    )

    // Bumped by «إعادة المحاولة» to read everything again after a failed load.
    private val reload = MutableStateFlow(0)

    fun retryLoad() {
        reload.value++
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<UiState<DailyScreenData>> = reload.flatMapLatest {
        combine(
            combine(
                repository.observeTasks(),
                repository.observeFixedTasks(),
                repository.observeFixedTaskCompletions(),
                ::TaskStreams
            ),
            combine(
                repository.observeContacts(),
                repository.observePinnedContactCompletions(),
                repository.observeQuotes(),
                ::PeopleStreams
            ),
            repository.observeUserSettings(),
            _selectedDayId,
            todayId
        ) { taskStreams, people, settings, dayId, today ->
            val effectiveSettings = settings ?: UserSettings(id = LOCAL_USER_ID, userId = LOCAL_USER_ID)
            latestSettings.value = effectiveSettings
            UiState.Success(buildDailyScreenData(taskStreams, people, dayId, today, effectiveSettings))
                as UiState<DailyScreenData>
        }
            .flowOn(Dispatchers.Default)
            .catch { e ->
                Log.w(TAG, "Error observing daily screen data", e)
                emit(UiState.Error(e.localizedMessage ?: "تعذّر تحميل بيانات اليوم"))
            }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        // Keep "today" rolled forward if the app stays open across local midnight.
        viewModelScope.launch {
            while (true) {
                delay(millisUntilNextMidnight(System.currentTimeMillis(), TimeZone.getDefault()))
                onResume()
            }
        }
    }

    /** Call when the screen comes back to the foreground so "today" follows the real date. */
    fun onResume() {
        val newToday = dayIdOf(Date())
        val previousToday = todayId.value
        if (newToday != previousToday) {
            if (_selectedDayId.value == previousToday) _selectedDayId.value = newToday
            todayId.value = newToday
        }
    }

    fun selectDay(dayId: String) {
        if (dayId.isNotBlank()) _selectedDayId.value = dayId
    }

    fun selectToday() {
        onResume()
        _selectedDayId.value = todayId.value
    }

    /** Moves the selection by whole days; used for week-strip swipes. */
    fun shiftSelectedDay(days: Int) {
        val current = ArabicCalendarUtils.dateFromDayId(_selectedDayId.value) ?: Date()
        _selectedDayId.value = dayIdOf(ArabicCalendarUtils.addDays(current, days))
    }

    fun clearBannerMessage() {
        _statusBannerMessage.value = null
    }

    fun clearAiDialogError() {
        _aiDialogError.value = null
    }

    // --- AI-assisted creation ---

    fun addTasksViaAi(userInput: String, onSuccessCloseDialog: (Int) -> Unit) {
        if (userInput.isBlank() || _isAiParsing.value) return
        val targetDayId = _selectedDayId.value
        val currentSettings = latestSettings.value
        viewModelScope.launch {
            _isAiParsing.value = true
            _aiDialogError.value = null
            try {
                aiTaskAssistantService.parseNaturalLanguageTasks(userInput, currentSettings).fold(
                    onSuccess = { parsedList ->
                        var addedCount = 0
                        for (item in parsedList) {
                            if (repository.createTask(targetDayId, item.title, item.priority).isSuccess) addedCount++
                        }
                        if (addedCount > 0) {
                            _statusBannerMessage.value = "تمت إضافة ${tasksLabel(addedCount)}"
                            onSuccessCloseDialog(addedCount)
                        } else {
                            _aiDialogError.value = "تعذّر حفظ المهام المستخرجة."
                        }
                    },
                    onFailure = { err ->
                        _aiDialogError.value = err.localizedMessage ?: "تعذّر تحليل النص."
                    }
                )
            } finally {
                _isAiParsing.value = false
            }
        }
    }

    // --- Tasks ---

    fun addTask(
        title: String,
        priority: TaskPriority,
        reminderMinuteOfDay: Int? = null,
        reminderPrayer: String? = null,
        dayId: String? = null
    ) {
        if (title.isBlank()) return
        val targetDayId = dayId?.takeIf { it.isNotBlank() } ?: _selectedDayId.value
        val prayer = Prayer.fromString(reminderPrayer)
        val effectiveMinute = reminderMinuteOfDay ?: prayer?.let {
            val taskDate = ArabicCalendarUtils.dateFromDayId(targetDayId)
                ?.toInstant()?.atZone(ZoneId.systemDefault())?.toLocalDate()
                ?: LocalDate.now()
            fallbackMinuteAfterPrayer(it, userSettings.value, taskDate)
        }
        viewModelScope.launch {
            val id = repository.createTask(targetDayId, title.trim(), priority).getOrElse {
                _statusBannerMessage.value = "تعذّر إضافة المهمة"
                return@launch
            }
            // A reminder picked in the quick-add bar goes on right away.
            if (effectiveMinute != null || prayer != null) {
                repository.updateTaskDetails(id, title.trim(), priority, effectiveMinute, prayer?.name)
            }
        }
    }

    fun toggleTask(task: DailyTask) {
        viewModelScope.launch { repository.toggleTaskCompleted(task.id, !task.isCompleted) }
    }

    fun updateTask(
        taskId: String,
        title: String,
        priority: TaskPriority,
        reminderMinuteOfDay: Int?,
        reminderPrayer: String? = null
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.updateTaskDetails(taskId, title, priority, reminderMinuteOfDay, reminderPrayer)
        }
    }

    fun reorderTasks(orderedIds: List<String>) {
        viewModelScope.launch { repository.reorderTasks(orderedIds) }
    }

    fun deleteTask(task: DailyTask) {
        viewModelScope.launch { repository.deleteTask(task.id) }
    }

    /** Puts a task back exactly as it was; used to undo a delete or a move. */
    fun restoreTask(task: DailyTask) {
        viewModelScope.launch { repository.restoreTask(task) }
    }

    fun moveTaskToNextDay(task: DailyTask) {
        val base = ArabicCalendarUtils.dateFromDayId(task.dayId) ?: Date()
        val nextDayId = dayIdOf(ArabicCalendarUtils.addDays(base, 1))
        viewModelScope.launch { repository.moveTaskToDay(task.id, nextDayId, task.dayId) }
    }

    fun moveTaskToDate(task: DailyTask, date: Date) {
        viewModelScope.launch { repository.moveTaskToDate(task, date) }
    }

    fun moveTasksToToday(tasks: List<DailyTask>) {
        val target = todayId.value
        viewModelScope.launch { repository.moveTasksToDay(tasks.map { it.id }, target) }
    }

    fun restoreTasks(tasks: List<DailyTask>) {
        viewModelScope.launch { tasks.forEach { repository.restoreTask(it) } }
    }

    // --- Fixed daily tasks ---

    fun toggleFixedTask(fixedTask: FixedTask, isCurrentlyCompleted: Boolean) {
        val dayId = _selectedDayId.value
        viewModelScope.launch {
            repository.toggleFixedTaskCompletion(fixedTask.id, dayId, isCurrentlyCompleted)
        }
    }

    fun addFixedTask(
        title: String,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        nextOrder: Int,
        weekDays: Int = FixedTask.EVERY_DAY,
        reminderPrayer: String? = null
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.createFixedTask(
                title = title.trim(),
                order = nextOrder,
                reminderEnabled = reminderEnabled,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                weekDays = weekDays,
                reminderPrayer = reminderPrayer
            )
        }
    }

    fun updateFixedTask(fixedTask: FixedTask) {
        viewModelScope.launch { repository.updateFixedTask(fixedTask) }
    }

    fun deleteFixedTask(fixedTaskId: String) {
        viewModelScope.launch { repository.deleteFixedTask(fixedTaskId) }
    }

    fun restoreFixedTask(fixedTask: FixedTask) {
        viewModelScope.launch { repository.restoreFixedTask(fixedTask) }
    }

    // --- Contacts ---

    fun addContact(name: String, phone: String, isPinned: Boolean) {
        if (name.isBlank() || phone.isBlank()) return
        viewModelScope.launch { repository.createContact(name.trim(), phone.trim(), isPinned) }
    }

    fun updateContact(contact: Contact) {
        viewModelScope.launch { repository.updateContact(contact) }
    }

    fun deleteContact(contactId: String) {
        viewModelScope.launch { repository.deleteContact(contactId) }
    }

    fun restoreContact(contact: Contact) {
        viewModelScope.launch { repository.restoreContact(contact) }
    }

    fun markRotatingContactDone(contact: Contact) {
        viewModelScope.launch { repository.markContactSuggestedOrContacted(contact.id) }
    }

    fun togglePinnedContact(contact: Contact, isCurrentlyCompleted: Boolean) {
        val dayId = _selectedDayId.value
        viewModelScope.launch {
            repository.togglePinnedContactCompletion(contact.id, dayId, isCurrentlyCompleted)
        }
    }

    /** Calling or messaging a pinned relative counts for today, whichever day is on screen. */
    fun markPinnedContactedToday(contact: Contact) {
        val dayId = todayId.value
        viewModelScope.launch {
            // Not done yet: insert (it replaces, so a second call the same day changes nothing).
            repository.togglePinnedContactCompletion(contact.id, dayId, currentlyCompleted = false)
        }
    }

    // --- Quotes ---

    fun addQuote(text: String, author: String?) {
        if (text.isBlank()) return
        viewModelScope.launch { repository.createQuote(text.trim(), author?.trim()) }
    }

    fun updateQuote(quoteId: String, text: String, author: String?) {
        if (text.isBlank()) return
        viewModelScope.launch { repository.updateQuote(quoteId, text.trim(), author?.trim()) }
    }

    fun deleteQuote(quoteId: String) {
        viewModelScope.launch { repository.deleteQuote(quoteId) }
    }

    fun restoreQuote(quote: Quote) {
        viewModelScope.launch { repository.restoreQuote(quote) }
    }

    private val fixedStatusCache = FixedTaskStatusCache()

    private fun buildDailyScreenData(
        streams: TaskStreams,
        people: PeopleStreams,
        selectedDayId: String,
        todayDayId: String,
        userSettings: UserSettings
    ): DailyScreenData {
        val now = Date()
        val dayDate = ArabicCalendarUtils.dateFromDayId(selectedDayId) ?: ArabicCalendarUtils.startOfDay(now)
        val prefix = selectedDayId.substringBeforeLast('_') + "_"

        // Quote of the day: stable for a given day, different between days.
        val allQuotes = people.quotes.ifEmpty {
            NabdaDefaults.defaultQuotes.mapIndexed { idx, (text, author) ->
                Quote(id = "default_$idx", text = text, author = author, userId = LOCAL_USER_ID)
            }
        }
        val dailyQuote = allQuotes[(selectedDayId.hashCode() and Int.MAX_VALUE) % allQuotes.size]

        val activeContacts = people.contacts.filter { it.isActive }
        val rotatingSuggested = activeContacts.filter { !it.isPinned }
            .minByOrNull { it.lastSuggested?.millis ?: 0L }
        val pinnedDoneIds = people.pinnedCompletions
            .filter { it.dayId == selectedDayId }
            .mapTo(HashSet()) { it.contactId }
        val pinnedStatus = activeContacts.filter { it.isPinned }.map {
            PinnedContactStatusUi(contact = it, isCompletedOnSelectedDay = it.id in pinnedDoneIds)
        }

        // Fixed daily tasks with streak and missed-day counts, kept per task between updates.
        val fixedStatus = fixedStatusCache.statuses(
            habits = streams.fixedTasks.filter { it.isActive && it.isScheduledOn(dayDate) },
            completions = streams.fixedCompletions,
            dayDate = dayDate,
            selectedDayId = selectedDayId,
            now = now,
            habitMissedDays = userSettings.habitMissedDays
        )
        val cursor = Calendar.getInstance()

        val dayTasks = streams.tasks.filter { it.dayId == selectedDayId }.sortedWith(DailyTaskDayOrder)

        // Unfinished tasks from the last week, offered for carry-over when viewing today.
        val overdue = if (selectedDayId == todayDayId) {
            cursor.time = ArabicCalendarUtils.dateFromDayId(todayDayId) ?: now
            val recentDayIds = HashSet<String>()
            repeat(7) {
                cursor.add(Calendar.DAY_OF_YEAR, -1)
                recentDayIds += prefix + ArabicCalendarUtils.dateKey(cursor)
            }
            streams.tasks.filter { !it.isCompleted && it.dayId in recentDayIds }
        } else {
            emptyList()
        }

        val openTaskDays = streams.tasks.filter { !it.isCompleted }.mapTo(HashSet()) { it.dayId }
        val weekStart = ArabicCalendarUtils.getSaturdayOfWeek(dayDate)
        cursor.time = weekStart
        val weekDays = List(7) {
            val date = cursor.time
            val id = prefix + ArabicCalendarUtils.dateKey(cursor)
            val chip = DayChipUi(
                dayId = id,
                letter = ArabicCalendarUtils.getArabicDayLetter(date),
                dayOfMonth = cursor.get(Calendar.DAY_OF_MONTH),
                isToday = id == todayDayId,
                isSelected = id == selectedDayId,
                hasOpenTasks = id in openTaskDays
            )
            cursor.add(Calendar.DAY_OF_YEAR, 1)
            chip
        }

        val total = dayTasks.size + fixedStatus.size + pinnedStatus.size
        val completed = dayTasks.count { it.isCompleted } +
            fixedStatus.count { it.isCompletedOnSelectedDay } +
            pinnedStatus.count { it.isCompletedOnSelectedDay }
        val prayerTimes = userSettings.prayerLat?.takeIf { it.isFinite() }?.let { lat ->
            userSettings.prayerLon?.takeIf { it.isFinite() }?.let { lon ->
                val selectedDate = dayDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate()
                calculatePrayerTimes(
                    date = selectedDate,
                    latitude = lat,
                    longitude = lon,
                    method = PrayerMethod.fromString(userSettings.prayerMethod),
                    asrMadhab = AsrMadhab.fromString(userSettings.asrMadhab)
                )
            }
        }

        return DailyScreenData(
            selectedDayId = selectedDayId,
            weekDays = weekDays,
            isToday = selectedDayId == todayDayId,
            gregorianHeader = ArabicCalendarUtils.formatGregorianArabic(dayDate),
            hijriHeader = ArabicCalendarUtils.formatHijriArabic(dayDate),
            dailyQuote = dailyQuote,
            allQuotes = allQuotes,
            rotatingSuggestedContact = rotatingSuggested,
            pinnedContacts = pinnedStatus,
            allContacts = people.contacts,
            fixedTasks = fixedStatus,
            allFixedTasks = streams.fixedTasks,
            tasks = dayTasks,
            overdueTasks = overdue,
            overallProgressFraction = if (total > 0) completed.toFloat() / total else 0f,
            completedCount = completed,
            totalCount = total,
            foldDoneTasks = userSettings.foldDoneTasks,
            prayerDayLayout = userSettings.prayerDayLayout,
            prayerTimes = prayerTimes,
            hapticFeedback = userSettings.hapticFeedback,
            whatsAppMessage = userSettings.whatsAppMessage
        )
    }

    private companion object {
        const val TAG = "DailyTasksVM"
    }
}

/** Milliseconds from [now] until 1 second past the next local midnight in [tz]. */
internal fun millisUntilNextMidnight(now: Long, tz: TimeZone = TimeZone.getDefault()): Long {
    val nextMidnight = Calendar.getInstance(tz).apply {
        timeInMillis = now
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        add(Calendar.DAY_OF_YEAR, 1)
    }
    return (nextMidnight.timeInMillis - now + 1_000L).coerceAtLeast(1_000L)
}
