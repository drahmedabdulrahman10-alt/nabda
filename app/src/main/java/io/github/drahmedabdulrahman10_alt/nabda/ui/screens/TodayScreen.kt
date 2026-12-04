package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import io.github.drahmedabdulrahman10_alt.nabda.focus.FocusTimer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ReminderProblemBanner
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ErrorRetry
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.reminderProblem
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.PriorityHighAccent
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.PriorityMediumAccent
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyScreenData
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyTasksViewModel
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.UiState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress

@Composable
internal fun priorityColor(priority: TaskPriority): Color = when (priority) {
    TaskPriority.HIGH -> PriorityHighAccent
    TaskPriority.MEDIUM -> PriorityMediumAccent
    TaskPriority.LOW -> MaterialTheme.colorScheme.outline
}

@Composable
fun TodayScreen(
    uiState: UiState<DailyScreenData>,
    viewModel: DailyTasksViewModel,
    onOpenDailyManagement: () -> Unit,
    onOpenSettings: () -> Unit,
    focusQuickAddRequest: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notifier = LocalNotifier.current
    val statusMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()
    val isAiParsing by viewModel.isAiParsing.collectAsStateWithLifecycle()
    val aiDialogError by viewModel.aiDialogError.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()

    var editingTask by remember { mutableStateOf<DailyTask?>(null) }
    var showAiDialog by rememberSaveable { mutableStateOf(false) }
    var showOverdue by remember { mutableStateOf(false) }
    var reminderIssue by remember { mutableStateOf(reminderProblem(context)) }

    // Reordering: a long press lifts a task, dragging moves it, and the new order is saved on release.
    // dragOrder holds the order shown while dragging (and until the saved order comes back).
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    var draggedTaskId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dragOrder by remember { mutableStateOf<List<String>?>(null) }

    LifecycleResumeEffect(Unit) {
        viewModel.onResume()
        reminderIssue = reminderProblem(context)
        onPauseOrDispose { }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            notifier.show(it)
            viewModel.clearBannerMessage()
        }
    }

    val data = (uiState as? UiState.Success)?.data
    if (data == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (uiState is UiState.Error) {
                ErrorRetry(uiState.message, onRetry = viewModel::retryLoad)
            }
        }
        return
    }

    val taskActions = rememberTaskActions(viewModel)

    val focusState by FocusTimer.state.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        val savedIds = data.tasks.map { it.id }
        LaunchedEffect(savedIds, draggedTaskId) {
            if (draggedTaskId == null && dragOrder != null && dragOrder == savedIds) dragOrder = null
        }
        val tasksById = data.tasks.associateBy { it.id }
        val shownTasks = dragOrder
            ?.takeIf { it.toSet() == tasksById.keys }
            ?.mapNotNull { tasksById[it] }
            ?: data.tasks
        // Optional (settings): done tasks fold under one line when there are more than two.
        // Done tasks sort last and are only dragged among themselves, so the line sits above them.
        var showDone by rememberSaveable(data.selectedDayId) { mutableStateOf(false) }
        val openTasks = shownTasks.filterNot { it.isCompleted }
        val doneTasks = shownTasks.filter { it.isCompleted }
        val foldDone = data.foldDoneTasks && doneTasks.size > 2
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)
        ) {
            reminderIssue?.let { issue ->
                item(key = "reminder_health") {
                    ReminderProblemBanner(problem = issue)
                }
            }
            item(key = "header") {
                DayHeader(data = data, onJumpToToday = viewModel::selectToday)
            }
            focusState?.let { running ->
                item(key = "focus_running") {
                    FocusBanner(running)
                }
            }
            item(key = "strip") {
                WeekStrip(
                    days = data.weekDays,
                    onSelect = viewModel::selectDay,
                    onShiftWeek = { weeks -> viewModel.shiftSelectedDay(weeks * 7) }
                )
            }
            item(key = "reminders") {
                RemindersBlock(
                    quote = data.dailyQuote,
                    suggestedContact = data.rotatingSuggestedContact,
                    pinnedContacts = data.pinnedContacts,
                    whatsAppMessage = data.whatsAppMessage,
                    onContactDone = { contact ->
                        viewModel.markRotatingContactDone(contact)
                        notifier.show("تقبّل الله صلتك لـ «${contact.name}»") { viewModel.restoreContact(contact) }
                    },
                    onTogglePinned = { viewModel.togglePinnedContact(it.contact, it.isCompletedOnSelectedDay) },
                    onPinnedContacted = { viewModel.markPinnedContactedToday(it.contact) }
                )
            }
            if (data.overdueTasks.isNotEmpty()) {
                item(key = "overdue") {
                    OverdueBanner(
                        dayId = data.selectedDayId,
                        count = data.overdueTasks.size,
                        onOpen = { showOverdue = true }
                    )
                }
            }

            item(key = "tasks_title") {
                SectionTitle(
                    title = if (data.isToday) "مهام اليوم" else "مهام هذا اليوم",
                    trailing = if (data.tasks.isEmpty()) null else "${data.tasks.count { it.isCompleted }} من ${data.tasks.size}"
                )
            }
            if (data.tasks.isEmpty()) {
                item(key = "tasks_empty") {
                    Text(
                        text = "لا توجد مهام بعد. اكتب مهمتك في الشريط بالأسفل واضغط إدخال.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            } else {
                val taskItem: @Composable LazyItemScope.(DailyTask) -> Unit = { task ->
                    val isDragged = task.id == draggedTaskId
                    val currentIds by rememberUpdatedState(shownTasks.map { it.id })
                    // pointerInput keeps its first lambdas; these give it today's values.
                    val currentTask by rememberUpdatedState(task)
                    val currentTasksById by rememberUpdatedState(tasksById)
                    val endDrag by rememberUpdatedState {
                        val order = dragOrder
                        draggedTaskId = null
                        dragOffset = 0f
                        if (order != null && order != savedIds) viewModel.reorderTasks(order) else dragOrder = null
                    }
                    TaskRow(
                        task = task,
                        onToggle = { viewModel.toggleTask(task) },
                        onOpen = { editingTask = task },
                        onDelete = { taskActions.delete(task) },
                        onPostpone = { taskActions.postpone(task) },
                        onCyclePriority = {
                            val next = when (task.priorityEnum) {
                                TaskPriority.HIGH -> TaskPriority.MEDIUM
                                TaskPriority.MEDIUM -> TaskPriority.LOW
                                TaskPriority.LOW -> TaskPriority.HIGH
                            }
                            viewModel.updateTask(task.id, task.title, next, task.reminderMinuteOfDay, task.reminderPrayer)
                        },
                        hapticFeedback = data.hapticFeedback,
                        swipeEnabled = draggedTaskId == null,
                        modifier = if (isDragged) {
                            Modifier
                                .zIndex(1f)
                                .graphicsLayer {
                                    translationY = dragOffset
                                    scaleX = 1.02f
                                    scaleY = 1.02f
                                    shadowElevation = 12f
                                }
                        } else {
                            Modifier.animateItem()
                        },
                        dragModifier = Modifier.pointerInput(task.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    dragOrder = currentIds
                                    draggedTaskId = task.id
                                    dragOffset = 0f
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                    val order = dragOrder ?: return@detectDragGesturesAfterLongPress
                                    val items = listState.layoutInfo.visibleItemsInfo
                                    val current = items.firstOrNull { it.key == task.id }
                                        ?: return@detectDragGesturesAfterLongPress
                                    val center = (current.offset + dragOffset + current.size / 2f).toInt()
                                    val target = items.firstOrNull {
                                        it.key != task.id && it.key in order && center in it.offset until it.offset + it.size &&
                                            // Tasks only move among those of the same importance.
                                            currentTasksById[it.key]?.let { other ->
                                                other.isCompleted == currentTask.isCompleted && other.priorityEnum == currentTask.priorityEnum
                                            } == true
                                    }
                                    if (target != null) {
                                        val from = order.indexOf(task.id)
                                        val to = order.indexOf(target.key)
                                        dragOrder = order.toMutableList().apply { add(to, removeAt(from)) }
                                        dragOffset -= (target.offset - current.offset)
                                    }
                                },
                                onDragEnd = { endDrag() },
                                onDragCancel = { endDrag() }
                            )
                        }
                    )
                }
                items(openTasks, key = { it.id }) { taskItem(it) }
                if (foldDone) {
                    item(key = "done_fold") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showDone = !showDone }
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "المنجزة (${doneTasks.size})",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (showDone) "إخفاء" else "عرض",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                if (!foldDone || showDone) items(doneTasks, key = { it.id }) { taskItem(it) }
            }

            item(key = "daily_title") {
                SectionTitle(
                    title = "المهام اليومية",
                    trailing = if (data.fixedTasks.isEmpty()) null else
                        "${data.fixedTasks.count { it.isCompletedOnSelectedDay }} من ${data.fixedTasks.size}",
                    actionLabel = "إدارة",
                    onAction = onOpenDailyManagement
                )
            }
            item(key = "daily_chips") {
                DailyChips(
                    items = data.fixedTasks,
                    onToggle = { viewModel.toggleFixedTask(it.fixedTask, it.isCompletedOnSelectedDay) },
                    hapticFeedback = data.hapticFeedback
                )
            }
        }

        QuickAddBar(
            focusRequest = focusQuickAddRequest,
            onAdd = viewModel::addTask,
            onOpenAi = {
                viewModel.clearAiDialogError()
                showAiDialog = true
            },
            settings = userSettings,
            selectedDayId = data.selectedDayId
        )
    }

    editingTask?.let { task ->
        TaskSheetHost(task, viewModel) { editingTask = null }
    }

    if (showOverdue) {
        OverdueSheet(tasks = data.overdueTasks, viewModel = viewModel, onDismiss = { showOverdue = false })
    }

    if (showAiDialog) {
        SmartAiTaskDialog(
            isParsing = isAiParsing,
            errorMessage = aiDialogError,
            onDismiss = { showAiDialog = false },
            onOpenAiSettings = {
                showAiDialog = false
                onOpenSettings()
            },
            onAnalyzeAndAdd = { text -> viewModel.addTasksViaAi(text) { showAiDialog = false } }
        )
    }
}
