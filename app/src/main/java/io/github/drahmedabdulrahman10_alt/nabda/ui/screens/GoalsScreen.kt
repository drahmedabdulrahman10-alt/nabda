package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import androidx.compose.material3.minimumInteractiveComponentSize
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ErrorRetry
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ShowMessages
import io.github.drahmedabdulrahman10_alt.nabda.util.goalsLabel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Goal
import io.github.drahmedabdulrahman10_alt.nabda.data.model.GoalMilestone
import io.github.drahmedabdulrahman10_alt.nabda.data.model.GoalTimeframe
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ProgressRing
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.GoalsScreenData
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.GoalsViewModel
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.UiState
import java.util.UUID
import java.util.Date
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.text.BasicTextField

@Composable
fun GoalsScreen(
    uiState: UiState<GoalsScreenData>,
    viewModel: GoalsViewModel,
    modifier: Modifier = Modifier
) {
    val notifier = io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier.current
    ShowMessages(viewModel.message, viewModel::clearMessage)

    var showAddOrEditDialog by rememberSaveable { mutableStateOf(false) }
    // Kept by id so an open edit dialog survives rotation and process death.
    var editingGoalId by rememberSaveable { mutableStateOf<String?>(null) }
    val editingGoal = editingGoalId?.let { id -> (uiState as? UiState.Success)?.data?.goals?.firstOrNull { it.id == id } }
    var sendingStep by remember { mutableStateOf<Pair<Goal, GoalMilestone>?>(null) }
    var splittingGoal by remember { mutableStateOf<Goal?>(null) }
    // Period groups the user closed, and goals the user opened.
    val closedGroups = viewModel.closedGroups
    val openGoals = viewModel.openGoals

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingGoalId = null
                    showAddOrEditDialog = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("إضافة هدف جديد", fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_goal_fab")
            )
        }
    ) { innerPadding ->
        when (uiState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    ErrorRetry(uiState.message, onRetry = viewModel::retryLoad)
                }
            }
            is UiState.Success -> {
                val data = uiState.data
                // One group per period name; month and year groups first, then other periods.
                val groups = remember(data.goals) {
                    data.goals
                        // Older goals were named "شهر نوفمبر 2026", newer ones "نوفمبر 2026": one group.
                        .groupBy { it.periodLabel.trim().removePrefix("شهر ").trim() }
                        .entries
                        .sortedWith(
                            compareBy<Map.Entry<String, List<Goal>>>(
                                { it.value.all { g -> g.effectiveIsCompleted() } },
                                { e -> e.value.minOf { it.timeframeEnum.sortOrder } }
                            )
                        )
                        .map { (label, goals) ->
                            label to goals.sortedWith(
                                compareBy<Goal>({ it.effectiveIsCompleted() }, { it.createdAt?.millis ?: 0L })
                            )
                        }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .testTag("goals_screen_list"),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("أهدافي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (data.totalCount == 0) {
                                        "حدّد أهدافك للشهر أو للسنة أو لأي فترة، وقسّمها إلى خطوات صغيرة."
                                    } else {
                                        "أنجزت ${data.completedCount} من ${data.totalCount} • متوسط التقدّم ${data.averageProgress}%"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            ProgressRing(
                                progress = data.averageProgress / 100f,
                                percentText = "${data.averageProgress}%",
                                size = 52.dp,
                                strokeWidth = 5.dp
                            )
                        }
                    }

                    if (groups.isEmpty()) {
                        item {
                            Text(
                                text = "لا توجد أهداف بعد. اضغط «إضافة هدف جديد» بالأسفل لتحديد هدف وتقسيمه إلى خطوات.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    }

                    items(groups, key = { "group_${it.first}" }) { (label, goals) ->
                        val open = label !in closedGroups
                        GoalGroupCard(
                            label = label,
                            goals = goals,
                            open = open,
                            onToggleOpen = { if (open) closedGroups += label else closedGroups -= label }
                        ) {
                            goals.forEach { goal ->
                                val goalOpen = goal.id in openGoals
                                GoalRow(
                                    goal = goal,
                                    open = goalOpen,
                                    isWeekFocus = goal.focusWeekId == data.thisWeekId,
                                    weekAssistantEnabled = data.userSettings.weekAssistantEnabled,
                                    stepDates = data.stepDates,
                                    onToggleOpen = { if (goalOpen) openGoals -= goal.id else openGoals += goal.id },
                                    onToggleGoalCompleted = { viewModel.toggleGoalCompleted(goal.id) },
                                    onToggleMilestone = { viewModel.toggleGoalMilestone(goal.id, it) },
                                    onRenameMilestone = { id, title -> viewModel.renameMilestone(goal.id, id, title) },
                                    onSendMilestone = { ms -> sendingStep = goal to ms },
                                    onSplitToSteps = { splittingGoal = goal },
                                    onAdjustProgress = { viewModel.adjustGoalProgress(goal.id, it) },
                                    onToggleWeekFocus = { viewModel.toggleFocusThisWeek(goal) },
                                    onEdit = {
                                        editingGoalId = goal.id
                                        showAddOrEditDialog = true
                                    },
                                    onDelete = {
                                        viewModel.deleteGoal(goal.id)
                                        notifier.show("تم حذف الهدف") { viewModel.updateGoal(goal, saved = null) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    sendingStep?.let { (goal, step) ->
        SendStepToDaySheet(
            stepTitle = step.title,
            onDismiss = { sendingStep = null },
            onPick = { date ->
                sendingStep = null
                viewModel.sendMilestoneToDay(goal.id, step.id, date)
            }
        )
    }

    splittingGoal?.let { goal ->
        val settings = (uiState as? UiState.Success)?.data?.userSettings ?: UserSettings()
        GoalSplitDialog(
            goal = goal,
            settings = settings,
            onApply = { steps -> viewModel.addAndScheduleMilestones(goal.id, steps) },
            onDismiss = { splittingGoal = null }
        )
    }

    if (showAddOrEditDialog && (editingGoalId == null || editingGoal != null)) {
        val periods = (uiState as? UiState.Success)?.data?.goals
            ?.filter { it.timeframeEnum == GoalTimeframe.QUARTERLY }
            ?.map { it.periodLabel.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            .orEmpty()
        AddOrEditGoalDialog(
            initialGoal = editingGoal,
            existingPeriods = periods,
            onDismiss = {
                showAddOrEditDialog = false
                editingGoalId = null
            },
            onSave = { title, description, timeframe, periodLabel, progress, milestones ->
                val existing = editingGoal
                if (existing == null) {
                    viewModel.createGoal(
                        title = title,
                        description = description,
                        timeframe = timeframe,
                        periodLabel = periodLabel,
                        progress = progress,
                        milestones = milestones
                    )
                } else {
                    viewModel.updateGoal(
                        existing.copy(
                            title = title,
                            description = description,
                            timeframe = timeframe.name,
                            periodLabel = periodLabel,
                            progress = progress,
                            milestones = milestones
                        )
                    )
                }
                showAddOrEditDialog = false
                editingGoalId = null
            }
        )
    }
}

/** A period ("الإجازة", "نوفمبر 2026") with its goals; tapping the header opens or closes it. */
@Composable
private fun GoalGroupCard(
    label: String,
    goals: List<Goal>,
    open: Boolean,
    onToggleOpen: () -> Unit,
    content: @Composable () -> Unit
) {
    val progress = if (goals.isEmpty()) 0 else goals.sumOf { it.effectiveProgress() } / goals.size
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleOpen)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
                Text(
                    text = label.ifBlank { "بدون فترة" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${goalsLabel(goals.size)} • $progress%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
            Spacer(Modifier.height(if (open) 4.dp else 12.dp))
            AnimatedVisibility(visible = open) {
                Column(modifier = Modifier.fillMaxWidth()) { content() }
            }
        }
    }
}

/** One goal inside its period: a single line when closed; steps and actions when open. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalRow(
    goal: Goal,
    open: Boolean,
    isWeekFocus: Boolean,
    weekAssistantEnabled: Boolean,
    stepDates: Map<String, Date>,
    onToggleOpen: () -> Unit,
    onToggleGoalCompleted: () -> Unit,
    onToggleMilestone: (String) -> Unit,
    onRenameMilestone: (String, String) -> Unit,
    onSendMilestone: (GoalMilestone) -> Unit,
    onSplitToSteps: () -> Unit,
    onAdjustProgress: (Int) -> Unit,
    onToggleWeekFocus: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val progress = goal.effectiveProgress()
    val isDone = goal.effectiveIsCompleted()
    var editingStepId by remember(goal.id) { mutableStateOf<String?>(null) }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("goal_card_${goal.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleOpen)
                .padding(start = 6.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleGoalCompleted, modifier = Modifier.testTag("toggle_goal_complete_${goal.id}")) {
                Icon(
                    imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = "إتمام الهدف",
                    tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }
            Text(
                text = goal.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                modifier = Modifier.weight(1f)
            )
            if (isWeekFocus) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = "تركيز الأسبوع",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(18.dp)
                )
            }
            Text(
                text = if (goal.milestones.isEmpty()) "$progress%"
                else "${goal.milestones.count { it.isDone }} من ${goal.milestones.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        AnimatedVisibility(visible = open) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!goal.description.isNullOrBlank()) {
                    Text(
                        text = goal.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                goal.milestones.forEach { step ->
                    StepRow(
                        step = step,
                        date = stepDates["${goal.id}/${step.id}"],
                        editing = editingStepId == step.id,
                        onToggle = { onToggleMilestone(step.id) },
                        onStartEdit = { editingStepId = step.id },
                        onFinishEdit = { title ->
                            editingStepId = null
                            if (title.isNotBlank() && title.trim() != step.title) onRenameMilestone(step.id, title)
                        },
                        onSend = { onSendMilestone(step) }
                    )
                }
                if (goal.milestones.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onAdjustProgress(-10) }, enabled = progress > 0) {
                            Text("−10%")
                        }
                        OutlinedButton(onClick = { onAdjustProgress(10) }, enabled = progress < 100) {
                            Text("+10%")
                        }
                    }
                }
                if (weekAssistantEnabled) {
                    TextButton(
                        onClick = onSplitToSteps,
                        modifier = Modifier.testTag("split_goal_steps_${goal.id}")
                    ) {
                        Text("✨ قسّم لخطوات")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AssistChip(
                        onClick = onEdit,
                        label = { Text("تعديل") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("edit_goal_${goal.id}")
                    )
                    FilterChip(
                        selected = isWeekFocus,
                        onClick = onToggleWeekFocus,
                        label = { Text(if (isWeekFocus) "تركيز هذا الأسبوع" else "ركّز عليه هذا الأسبوع") },
                        leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = onDelete,
                        label = { Text("حذف", color = MaterialTheme.colorScheme.error) },
                        modifier = Modifier.testTag("delete_goal_${goal.id}")
                    )
                }
            }
        }
    }
}

/** A goal step: tick it, tap its text to edit it in place, or send it to a day. */
@Composable
internal fun StepRow(
    step: GoalMilestone,
    date: Date?,
    editing: Boolean,
    onToggle: () -> Unit,
    onStartEdit: () -> Unit,
    onFinishEdit: (String) -> Unit,
    onSend: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(10.dp),
        border = if (editing) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = step.isDone, onCheckedChange = { onToggle() })
            if (editing) {
                var text by remember(step.id) { mutableStateOf(step.title) }
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                BasicTextField(
                    value = text,
                    onValueChange = { v -> if ('\n' in v) onFinishEdit(text) else text = v.take(200) },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onFinishEdit(text) }),
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 10.dp)
                        .focusRequester(focus)
                )
                IconButton(onClick = { onFinishEdit(text) }) {
                    Icon(Icons.Default.Check, contentDescription = "تم")
                }
            } else {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.bodyMedium,
                    textDecoration = if (step.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (step.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onStartEdit)
                        .padding(vertical = 10.dp)
                )
                if (!step.isDone) {
                    if (date != null) {
                        Text(
                            text = ArabicCalendarUtils.formatShortArabic(date),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onSend)
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                        )
                    } else {
                        IconButton(onClick = onSend) {
                            Icon(
                                Icons.Default.EventAvailable,
                                contentDescription = "إرسال الخطوة ليوم",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Picks a day of the coming week (or any date) for a goal step. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SendStepToDaySheet(
    stepTitle: String,
    onDismiss: () -> Unit,
    // The first day offered: today, or the start of a later week the calendar is showing.
    startFrom: Date = Date(),
    onPick: (Date) -> Unit
) {
    val context = LocalContext.current
    val today = remember { ArabicCalendarUtils.startOfDay(Date()) }
    // A week ahead starts on its own first day, which is then not labelled "today".
    val days = remember(startFrom) {
        val cal = java.util.Calendar.getInstance().apply { time = maxOf(today, ArabicCalendarUtils.startOfDay(startFrom)) }
        List(7) {
            val d = ArabicCalendarUtils.startOfDay(cal.time)
            cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
            d
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("إرسال الخطوة إلى يوم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                text = "«$stepTitle» ستظهر مهمةً في اليوم الذي تختاره، وإتمامها يُتمّ الخطوة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                days.forEach { day ->
                    val cal = java.util.Calendar.getInstance().apply { time = day }
                    OutlinedCard(
                        onClick = { onPick(day) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (day == today) "اليوم" else ArabicCalendarUtils.getArabicDayLetter(day),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                            Text(
                                text = cal.get(java.util.Calendar.DAY_OF_MONTH).toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = {
                    val start = java.util.Calendar.getInstance()
                    android.app.DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            onPick(java.util.Calendar.getInstance().apply { set(y, m, d, 0, 0, 0) }.time)
                        },
                        start.get(java.util.Calendar.YEAR),
                        start.get(java.util.Calendar.MONTH),
                        start.get(java.util.Calendar.DAY_OF_MONTH)
                    ).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("يوم آخر…")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddOrEditGoalDialog(
    initialGoal: Goal?,
    existingPeriods: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String?,
        timeframe: GoalTimeframe,
        periodLabel: String,
        progress: Int,
        milestones: List<GoalMilestone>
    ) -> Unit
) {
    val calendar = remember { java.util.Calendar.getInstance() }
    val thisMonthLabel = remember {
        "${ArabicCalendarUtils.getGregorianMonthNames()[calendar.get(java.util.Calendar.MONTH)]} ${calendar.get(java.util.Calendar.YEAR)}"
    }
    val thisYearLabel = remember { "سنة ${calendar.get(java.util.Calendar.YEAR)}" }
    fun autoLabel(tf: GoalTimeframe): String = when (tf) {
        GoalTimeframe.MONTHLY -> thisMonthLabel
        GoalTimeframe.YEARLY -> thisYearLabel
        GoalTimeframe.QUARTERLY -> ""
    }

    var title by rememberSaveable { mutableStateOf(initialGoal?.title ?: "") }
    var description by rememberSaveable { mutableStateOf(initialGoal?.description ?: "") }
    var showNote by rememberSaveable { mutableStateOf(!initialGoal?.description.isNullOrBlank()) }
    var timeframe by rememberSaveable { mutableStateOf(initialGoal?.timeframeEnum ?: GoalTimeframe.MONTHLY) }
    // A month or year goal names its period by itself; only "فترة أخرى" asks for a name.
    var customPeriod by rememberSaveable {
        mutableStateOf(
            initialGoal?.periodLabel?.takeIf { initialGoal.timeframeEnum == GoalTimeframe.QUARTERLY } ?: ""
        )
    }
    val manualProgress = initialGoal?.progress ?: 0
    val milestones = remember {
        mutableStateListOf<GoalMilestone>().apply {
            if (initialGoal != null) addAll(initialGoal.milestones)
        }
    }
    var newMilestoneTitle by rememberSaveable { mutableStateOf("") }
    val addMilestone = {
        val clean = newMilestoneTitle.trim()
        if (clean.isNotEmpty()) {
            milestones.add(GoalMilestone(id = "ms_${UUID.randomUUID().toString().take(8)}", title = clean, isDone = false))
            newMilestoneTitle = ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialGoal == null) "هدف جديد" else "تعديل الهدف",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("ما هدفك؟") },
                    placeholder = { Text("مثال: قراءة 12 كتابًا، أو حفظ جزء عمّ") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_dialog_title_input"),
                    singleLine = true
                )

                Text(
                    text = "إلى متى؟",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        GoalTimeframe.MONTHLY to "هذا الشهر",
                        GoalTimeframe.YEARLY to "هذه السنة",
                        GoalTimeframe.QUARTERLY to "فترة أخرى"
                    ).forEach { (tf, label) ->
                        FilterChip(
                            selected = timeframe == tf,
                            onClick = { timeframe = tf },
                            label = { Text(label) },
                            modifier = Modifier.testTag("goal_dialog_timeframe_${tf.name}")
                        )
                    }
                }
                if (timeframe == GoalTimeframe.QUARTERLY) {
                    OutlinedTextField(
                        value = customPeriod,
                        onValueChange = { customPeriod = it },
                        label = { Text("اسم الفترة") },
                        placeholder = { Text("مثال: الفصل الدراسي، رمضان، الإجازة") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("goal_dialog_period_input"),
                        singleLine = true
                    )
                    if (existingPeriods.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            existingPeriods.forEach { period ->
                                FilterChip(
                                    selected = customPeriod.trim() == period,
                                    onClick = { customPeriod = period },
                                    label = { Text(period) }
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = autoLabel(timeframe),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider()

                Text(
                    text = "الخطوات (اختياري)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "كل خطوة تُنجزها ترفع نسبة الإنجاز تلقائيًا.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                milestones.forEachIndexed { idx, ms ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = ms.isDone,
                            onCheckedChange = { checked -> milestones[idx] = ms.copy(isDone = checked) }
                        )
                        // Steps can be corrected in place, without deleting and retyping them.
                        BasicTextField(
                            value = ms.title,
                            onValueChange = { milestones[idx] = ms.copy(title = it.replace('\n', ' ').take(200)) },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { milestones.removeAt(idx) }) {
                            Icon(Icons.Default.Close, contentDescription = "حذف الخطوة", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newMilestoneTitle,
                        onValueChange = { newMilestoneTitle = it },
                        placeholder = { Text("أضف خطوة") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("goal_dialog_milestone_input"),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { addMilestone() })
                    )
                    FilledTonalButton(
                        onClick = addMilestone,
                        enabled = newMilestoneTitle.isNotBlank(),
                        modifier = Modifier.testTag("goal_dialog_add_milestone_btn")
                    ) {
                        Text("إضافة")
                    }
                }

                if (showNote) {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("لماذا هذا الهدف مهم لك؟") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("goal_dialog_description_input"),
                        minLines = 2,
                        maxLines = 4
                    )
                } else {
                    TextButton(onClick = { showNote = true }) {
                        Text("إضافة ملاحظة")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalMilestones = milestones.toMutableList()
                    newMilestoneTitle.trim().takeIf { it.isNotEmpty() }?.let {
                        finalMilestones.add(GoalMilestone(id = "ms_${UUID.randomUUID().toString().take(8)}", title = it, isDone = false))
                    }
                    val period = if (timeframe == GoalTimeframe.QUARTERLY) {
                        customPeriod.trim().ifBlank { "فترة" }
                    } else {
                        initialGoal?.periodLabel?.takeIf { initialGoal.timeframeEnum == timeframe } ?: autoLabel(timeframe)
                    }
                    onSave(
                        title.trim(),
                        description.trim().takeIf { it.isNotEmpty() },
                        timeframe,
                        period,
                        manualProgress,
                        finalMilestones
                    )
                },
                enabled = title.isNotBlank(),
                modifier = Modifier.testTag("goal_dialog_save_btn")
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
