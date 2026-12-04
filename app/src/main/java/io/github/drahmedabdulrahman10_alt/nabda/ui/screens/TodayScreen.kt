package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.filled.Mic
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.speech.RecognizerIntent
import android.content.ActivityNotFoundException
import android.content.Intent
import io.github.drahmedabdulrahman10_alt.nabda.util.tasksLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.formatCountdown
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import androidx.compose.material.icons.filled.Timer
import io.github.drahmedabdulrahman10_alt.nabda.focus.FocusTimer
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Contact
import io.github.drahmedabdulrahman10_alt.nabda.azkar.AzkarKind
import io.github.drahmedabdulrahman10_alt.nabda.azkar.AzkarNav
import io.github.drahmedabdulrahman10_alt.nabda.azkar.tab
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Quote
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ReminderProblemBanner
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.launchPhoneDialer
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ErrorRetry
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.launchWhatsAppChat
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.reminderProblem
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AmiriFontFamily
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.PriorityHighAccent
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.PriorityMediumAccent
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyScreenData
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyTasksViewModel
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DayChipUi
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.FixedTaskStatusUi
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.PinnedContactStatusUi
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.UiState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.delay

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
                            viewModel.updateTask(task.id, task.title, next, task.reminderMinuteOfDay)
                        },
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
                    onToggle = { viewModel.toggleFixedTask(it.fixedTask, it.isCompletedOnSelectedDay) }
                )
            }
        }

        QuickAddBar(
            focusRequest = focusQuickAddRequest,
            onAdd = viewModel::addTask,
            onOpenAi = {
                viewModel.clearAiDialogError()
                showAiDialog = true
            }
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

@Composable
private fun DayHeader(data: DailyScreenData, onJumpToToday: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = data.gregorianHeader,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = data.hijriHeader,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!data.isToday) {
            TextButton(onClick = onJumpToToday) { Text("اليوم") }
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .semantics { contentDescription = "أنجزت ${data.completedCount} من ${data.totalCount}" }
        ) {
            CircularProgressIndicator(
                progress = { data.overallProgressFraction },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 4.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
            Text(
                text = "${data.completedCount}/${data.totalCount}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun WeekStrip(
    days: List<DayChipUi>,
    onSelect: (String) -> Unit,
    onShiftWeek: (Int) -> Unit
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var dragTotal by remember { mutableFloatStateOf(0f) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp)
            .pointerInput(isRtl) {
                detectHorizontalDragGestures(
                    onDragStart = { dragTotal = 0f },
                    onDragEnd = {
                        if (kotlin.math.abs(dragTotal) > 64.dp.toPx()) {
                            val forward = if (isRtl) dragTotal > 0 else dragTotal < 0
                            onShiftWeek(if (forward) 1 else -1)
                        }
                    }
                ) { _, amount -> dragTotal += amount }
            }
    ) {
        for (day in days) {
            val container = when {
                day.isSelected -> MaterialTheme.colorScheme.primary
                else -> Color.Transparent
            }
            val content = when {
                day.isSelected -> MaterialTheme.colorScheme.onPrimary
                day.isToday -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(day.dayId) }
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = day.letter,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .background(container, CircleShape)
                        .then(
                            if (day.isToday && !day.isSelected) {
                                Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (day.isSelected || day.isToday) FontWeight.Bold else FontWeight.Normal,
                        color = content
                    )
                }
                Spacer(Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(
                            if (day.hasOpenTasks) MaterialTheme.colorScheme.secondary else Color.Transparent,
                            CircleShape
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RemindersBlock(
    quote: Quote,
    suggestedContact: Contact?,
    pinnedContacts: List<PinnedContactStatusUi>,
    whatsAppMessage: String,
    onContactDone: (Contact) -> Unit,
    onTogglePinned: (PinnedContactStatusUi) -> Unit,
    onPinnedContacted: (PinnedContactStatusUi) -> Unit
) {
    val context = LocalContext.current
    val notifier = LocalNotifier.current
    var quoteExpanded by rememberSaveable(quote.id) { mutableStateOf(false) }
    // The quote stays first on the screen; relatives get their own box under it.
    Column {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.animateContentSize()) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { quoteExpanded = !quoteExpanded }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    Icons.Default.FormatQuote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = quote.text,
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily),
                        maxLines = if (quoteExpanded) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (quoteExpanded && !quote.author.isNullOrBlank()) {
                        Text(
                            text = quote.author,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
    if (suggestedContact != null || pinnedContacts.isNotEmpty()) Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.animateContentSize()) {
            if (suggestedContact != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp)
                ) {
                    Icon(
                        Icons.Default.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "صِل اليوم: ${suggestedContact.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    // Calling or messaging from here counts as keeping in touch (with "تراجع").
                    IconButton(onClick = {
                        if (launchPhoneDialer(context, suggestedContact.phone)) {
                            onContactDone(suggestedContact)
                        } else {
                            notifier.show("مفيش تطبيق اتصال على الموبايل")
                        }
                    }) {
                        Icon(Icons.Default.Call, contentDescription = "اتصال")
                    }
                    IconButton(
                        onClick = {
                            if (launchWhatsAppChat(context, suggestedContact.phone, suggestedContact.name, whatsAppMessage)) {
                                onContactDone(suggestedContact)
                            } else {
                                notifier.show("واتساب مش متسطّب")
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "رسالة واتساب")
                    }
                    IconButton(onClick = { onContactDone(suggestedContact) }) {
                        Icon(Icons.Default.Check, contentDescription = "تم التواصل")
                    }
                }
            }
            if (pinnedContacts.isNotEmpty()) {
                for ((index, item) in pinnedContacts.withIndex()) {
                    if (index > 0 || suggestedContact != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    PinnedContactRow(
                        item = item,
                        whatsAppMessage = whatsAppMessage,
                        onContacted = { onPinnedContacted(item) },
                        onToggle = { onTogglePinned(item) }
                    )
                }
            }
        }
    }
    }
}

/** A pinned relative: call and WhatsApp right here (either counts as keeping in touch today), and a ✓. */
@Composable
private fun PinnedContactRow(
    item: PinnedContactStatusUi,
    whatsAppMessage: String,
    onContacted: () -> Unit,
    onToggle: () -> Unit
) {
    val context = LocalContext.current
    val notifier = LocalNotifier.current
    val contact = item.contact
    val done = item.isCompletedOnSelectedDay
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 4.dp)
    ) {
        Icon(
            Icons.Default.PushPin,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                style = MaterialTheme.typography.bodyMedium,
                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (done) {
                Text(
                    text = "وصلته النهارده",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // Marked only when the dialer or WhatsApp actually opened.
        IconButton(onClick = {
            if (launchPhoneDialer(context, contact.phone)) onContacted()
            else notifier.show("مفيش تطبيق اتصال على الموبايل")
        }) {
            Icon(Icons.Default.Call, contentDescription = "اتصال بـ ${contact.name}", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = {
            if (launchWhatsAppChat(context, contact.phone, contact.name, whatsAppMessage)) onContacted()
            else notifier.show("واتساب مش متسطّب")
        }) {
            Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "واتساب ${contact.name}")
        }
        IconButton(onClick = onToggle) {
            if (done) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "وصلته — لمسة تلغي",
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    Icons.Outlined.Circle,
                    contentDescription = "علّم إنك وصلته",
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
private fun OverdueBanner(dayId: String, count: Int, onOpen: () -> Unit) {
    var dismissed by rememberSaveable(dayId) { mutableStateOf(false) }
    if (dismissed) return
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clickable(onClick = onOpen)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp)
        ) {
            Text(
                text = "لديك ${tasksLabel(count)} غير منجزة من الأيام السابقة",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onOpen) { Text("اعرضها") }
            IconButton(onClick = { dismissed = true }) {
                Icon(Icons.Default.Close, contentDescription = "إخفاء")
            }
        }
    }
}

@Composable
private fun SectionTitle(
    title: String,
    trailing: String?,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(top = 8.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.weight(1f))
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun TaskRow(
    task: DailyTask,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onPostpone: () -> Unit,
    onCyclePriority: () -> Unit,
    modifier: Modifier = Modifier,
    swipeEnabled: Boolean = true,
    dragModifier: Modifier = Modifier
) {
    // The swipe state keeps its first callback, so read the latest actions (and task) through these.
    val currentDelete by rememberUpdatedState(onDelete)
    val currentPostpone by rememberUpdatedState(onPostpone)
    val swipeState = rememberSwipeToDismissBoxState()
    // Kept stable: the box runs this again whenever the callback itself changes.
    val onDismiss = remember {
        { value: SwipeToDismissBoxValue ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> currentPostpone()
                SwipeToDismissBoxValue.EndToStart -> currentDelete()
                SwipeToDismissBoxValue.Settled -> Unit
            }
        }
    }
    SwipeToDismissBox(
        state = swipeState,
        enableDismissFromStartToEnd = swipeEnabled,
        enableDismissFromEndToStart = swipeEnabled,
        onDismiss = onDismiss,
        modifier = modifier.then(dragModifier).padding(vertical = 3.dp),
        backgroundContent = {
            val toEnd = swipeState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            val toStart = swipeState.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (toStart) Arrangement.End else Arrangement.Start,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        when {
                            toEnd -> MaterialTheme.colorScheme.tertiaryContainer
                            toStart -> MaterialTheme.colorScheme.errorContainer
                            else -> Color.Transparent
                        },
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 16.dp)
            ) {
                if (toEnd) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("لليوم التالي", style = MaterialTheme.typography.labelLarge)
                } else if (toStart) {
                    Text("حذف", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Default.DeleteOutline, contentDescription = null)
                }
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpen)
                    .heightIn(min = 52.dp)
                    .padding(end = 14.dp)
            ) {
                IconButton(onClick = onToggle) {
                    if (task.isCompleted) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "إلغاء الإنجاز",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        Icon(
                            Icons.Outlined.Circle,
                            contentDescription = "تمييز كمنجزة",
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (task.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                    )
                    if (task.pomodoroPlanned > 0 || task.pomodoroDone > 0) {
                        Text(
                            text = "⏱ ${task.pomodoroDone}/${maxOf(task.pomodoroPlanned, task.pomodoroDone)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val reminder = task.reminderMinuteOfDay
                if (!task.isCompleted && reminder != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Default.NotificationsNone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = formatClock(reminder),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (!task.isCompleted && task.priorityEnum != TaskPriority.MEDIUM) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (task.priorityEnum == TaskPriority.HIGH) "مهمة" else "لاحقًا",
                        style = MaterialTheme.typography.labelSmall,
                        color = priorityColor(task.priorityEnum)
                    )
                }
                if (!task.isCompleted) {
                    // Tapping the dot steps the priority: مهمة → عادية → لاحقًا → مهمة.
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClickLabel = "تغيير الأولوية", onClick = onCyclePriority)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(priorityColor(task.priorityEnum), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DailyChips(items: List<FixedTaskStatusUi>, onToggle: (FixedTaskStatusUi) -> Unit) {
    if (items.isEmpty()) {
        Text(
            text = "أضف ما تكرره كل يوم (تمرين، قراءة، وِرد) من «إدارة».",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (item in items) {
            key(item.fixedTask.id) {
                // «أذكار الصباح» / «أذكار المساء» not done yet: ▶ opens the azkar to read and count.
                val azkar = if (item.isCompletedOnSelectedDay) null else AzkarKind.forTaskTitle(item.fixedTask.title)
                FilterChip(
                    selected = item.isCompletedOnSelectedDay,
                    onClick = { if (azkar != null) AzkarNav.open(azkar.tab()) else onToggle(item) },
                    label = { Text(item.fixedTask.title) },
                    leadingIcon = if (azkar != null) {
                        {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "ابدأ",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else if (item.isCompletedOnSelectedDay) {
                        {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    } else {
                        null
                    },
                    trailingIcon = if (item.currentStreakDays > 1) {
                        {
                            Text(
                                text = item.currentStreakDays.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    } else {
                        null
                    },
                    border = if (item.isWarningActive && !item.isCompletedOnSelectedDay) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.error)
                    } else if (azkar != null) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = item.isCompletedOnSelectedDay
                        )
                    }
                )
            }
        }
    }
}

private fun TaskPriority.next(): TaskPriority = when (this) {
    TaskPriority.MEDIUM -> TaskPriority.HIGH
    TaskPriority.HIGH -> TaskPriority.LOW
    TaskPriority.LOW -> TaskPriority.MEDIUM
}

@Composable
private fun QuickAddBar(
    focusRequest: Int,
    onAdd: (String, TaskPriority, Int?) -> Unit,
    onOpenAi: () -> Unit
) {
    val context = LocalContext.current
    val notifier = LocalNotifier.current
    var text by rememberSaveable { mutableStateOf("") }
    var priority by rememberSaveable { mutableStateOf(TaskPriority.MEDIUM) }
    var reminder by rememberSaveable { mutableStateOf<Int?>(null) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(focusRequest) {
        if (focusRequest > 0) {
            delay(150)
            focusRequester.requestFocus()
            keyboard?.show()
        }
    }
    val submit = {
        if (text.isNotBlank()) {
            onAdd(text, priority, reminder)
            text = ""
            priority = TaskPriority.MEDIUM
            reminder = null
        }
    }
    // Dictation through Android's own speech screen: no permission and no AI key needed.
    val dictate = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!heard.isNullOrBlank()) text = (if (text.isBlank()) heard else "$text $heard").take(300)
    }
    // Notifications are asked for when first needed: the first reminder.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) notifier.show("الإشعارات مقفولة، فلن يرن التذكير. فعّلها من إعدادات الهاتف.")
    }
    val pickTime = {
        val start = reminder ?: (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY) + 1).coerceAtMost(23) * 60
        android.app.TimePickerDialog(
            context,
            { _, hour, minute ->
                reminder = hour * 60 + minute
                if (!NabdaNotificationEngine.hasNotificationPermission(context) && android.os.Build.VERSION.SDK_INT >= 33) {
                    askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            start / 60,
            start % 60,
            android.text.format.DateFormat.is24HourFormat(context)
        ).show()
    }
    Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)) {
            // While typing: the reminder and the priority, so the task is added complete in one go.
            if (text.isNotBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 4.dp)
                ) {
                    FilterChip(
                        selected = reminder != null,
                        onClick = { if (reminder != null) reminder = null else pickTime() },
                        label = { Text(reminder?.let { "تذكير ${formatClock(it)} ✕" } ?: "تذكير") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.NotificationsNone,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        }
                    )
                    for (option in listOf(TaskPriority.HIGH, TaskPriority.MEDIUM, TaskPriority.LOW)) {
                        FilterChip(
                            selected = priority == option,
                            onClick = { priority = option },
                            label = { Text(option.labelAr) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(priorityColor(option), CircleShape)
                                )
                            }
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextField(
                    value = text,
                    onValueChange = { text = it.take(300) },
                    placeholder = { Text("أضف مهمة…") },
                    singleLine = true,
                    shape = RoundedCornerShape(26.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    // Keep the keyboard open after adding so several tasks can be typed in a row.
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    leadingIcon = if (text.isBlank()) {
                        {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .padding(start = 6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { priority = priority.next() }
                                    .heightIn(min = 40.dp)
                                    .padding(horizontal = 8.dp)
                                    .semantics { contentDescription = "الأولوية: ${priority.labelAr}" }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(priorityColor(priority), CircleShape)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(priority.labelAr, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    } else {
                        null
                    },
                    trailingIcon = {
                        Row {
                            IconButton(onClick = {
                                try {
                                    dictate.launch(
                                        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar")
                                            .putExtra(RecognizerIntent.EXTRA_PROMPT, "قل المهمة")
                                    )
                                } catch (e: ActivityNotFoundException) {
                                    notifier.show("الإملاء الصوتي غير متاح على هذا الهاتف")
                                }
                            }) {
                                Icon(Icons.Default.Mic, contentDescription = "إملاء المهمة بالصوت")
                            }
                            IconButton(onClick = onOpenAi) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "إضافة عدة مهام من نص")
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).focusRequester(focusRequester)
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(onClick = submit, enabled = text.isNotBlank(), modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إضافة المهمة")
                }
            }
        }
    }
}

/** Shown on "اليوم" while a focus session runs; tapping it returns to the timer. */
@Composable
private fun FocusBanner(state: io.github.drahmedabdulrahman10_alt.nabda.focus.FocusState) {
    var now by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state) {
        now = System.currentTimeMillis()
        // Only a running phase counts down; paused or waiting shows a fixed time, so no ticking.
        while (state.endsAt != 0L) {
            kotlinx.coroutines.delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val remaining = state.remaining(now)
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clickable { FocusTimer.openScreen(null) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.width(8.dp))
            Text(
                text = state.title,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = when {
                    state.phase == io.github.drahmedabdulrahman10_alt.nabda.focus.FocusPhase.READY -> "الراحة انتهت"
                    else -> formatCountdown(remaining) +
                        if (state.isPaused) " • متوقف" else ""
                },
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
