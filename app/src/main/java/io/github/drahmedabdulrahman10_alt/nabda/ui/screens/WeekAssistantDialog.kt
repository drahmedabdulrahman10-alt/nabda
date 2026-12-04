package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.AiTaskAssistantService
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.GoalSplitInput
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.StepPlan
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.WeekAssistant
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.WeekPlan
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Goal
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.NabdaRepository
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MISSING_KEY_MESSAGE =
    "محتاج مفتاح Gemini أو OpenRouter في الإعدادات ← المساعد الذكي"

private sealed interface AssistantLoadState<out T> {
    data object Loading : AssistantLoadState<Nothing>
    data object MissingKey : AssistantLoadState<Nothing>
    data class Error(val message: String) : AssistantLoadState<Nothing>
    data class Ready<T>(val data: T) : AssistantLoadState<T>
}

/**
 * Dialog for «مساعد الأسبوع»: reviews the selected week and proposes tasks for next week.
 * Nothing is written until the user taps «طبّق».
 */
@Composable
fun WeekAssistantDialog(
    weekStart: Date,
    repository: NabdaRepository,
    onDismiss: () -> Unit
) {
    val notifier = LocalNotifier.current
    val scope = rememberCoroutineScope()
    val aiService = remember { AiTaskAssistantService() }
    val dayHeaders = remember { ArabicCalendarUtils.getWeekDayColumnHeaders() }

    var state by remember { mutableStateOf<AssistantLoadState<WeekPlan>>(AssistantLoadState.Loading) }
    var retryKey by remember { mutableIntStateOf(0) }
    var isApplying by remember { mutableStateOf(false) }
    val checked = remember { mutableStateListOf<Boolean>() }

    LaunchedEffect(weekStart, retryKey) {
        state = AssistantLoadState.Loading
        val settings = repository.observeUserSettings().first() ?: UserSettings()
        if (!AiTaskAssistantService.hasApiKey(settings)) {
            state = AssistantLoadState.MissingKey
            return@LaunchedEffect
        }
        val tasks = repository.observeTasks().first()
        val fixedTasks = repository.observeFixedTasks().first()
        val completions = repository.observeFixedTaskCompletions().first()
        val goals = repository.observeGoals().first()

        val userPrompt = withContext(Dispatchers.Default) {
            val input = WeekAssistant.buildWeekPlanInput(
                tasks = tasks,
                fixedTasks = fixedTasks,
                completions = completions,
                goals = goals,
                weekStart = weekStart
            )
            WeekAssistant.buildWeekPlanUserPrompt(input)
        }

        val result = aiService.completeJson(
            settings = settings,
            systemPrompt = WeekAssistant.WEEK_PLAN_SYSTEM_PROMPT,
            userText = userPrompt
        ).fold(
            onSuccess = { raw -> WeekAssistant.parseWeekPlan(raw) },
            onFailure = { err -> Result.failure(err) }
        )

        result.fold(
            onSuccess = { plan ->
                checked.clear()
                repeat(plan.tasks.size) { checked.add(true) }
                state = AssistantLoadState.Ready(plan)
            },
            onFailure = { err ->
                state = AssistantLoadState.Error(err.message ?: "تعذّر تجهيز خطة الأسبوع.")
            }
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isApplying) onDismiss() },
        title = { Text("✨ مساعد الأسبوع") },
        text = {
            when (val current = state) {
                AssistantLoadState.MissingKey -> {
                    Text(MISSING_KEY_MESSAGE, style = MaterialTheme.typography.bodyMedium)
                }
                AssistantLoadState.Loading -> {
                    AssistantLoadingBody("جارٍ تجهيز خطة الأسبوع الجاي...")
                }
                is AssistantLoadState.Error -> {
                    Text(
                        text = current.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is AssistantLoadState.Ready -> {
                    val plan = current.data
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (plan.summary.isNotBlank()) {
                            Text(
                                text = plan.summary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        if (plan.summary.isNotBlank() && plan.tasks.isNotEmpty()) {
                            HorizontalDivider()
                        }
                        if (plan.tasks.isEmpty()) {
                            Text(
                                text = "لا توجد مهام مقترحة للأسبوع الجاي.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            plan.tasks.forEachIndexed { index, task ->
                                val isChecked = checked.getOrElse(index) { true }
                                val dayName = dayHeaders.getOrElse(task.dayIndex) { "" }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = !isApplying) {
                                            if (index in checked.indices) {
                                                checked[index] = !checked[index]
                                            }
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        enabled = !isApplying,
                                        onCheckedChange = { newValue ->
                                            if (index in checked.indices) checked[index] = newValue
                                        }
                                    )
                                    Text(
                                        text = "$dayName · ${task.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (val current = state) {
                AssistantLoadState.MissingKey -> {
                    TextButton(onClick = onDismiss) { Text("إغلاق") }
                }
                AssistantLoadState.Loading -> {}
                is AssistantLoadState.Error -> {
                    TextButton(onClick = { retryKey++ }) { Text("إعادة المحاولة") }
                }
                is AssistantLoadState.Ready -> {
                    val selectedTasks = current.data.tasks.filterIndexed { index, _ ->
                        checked.getOrElse(index) { false }
                    }
                    Button(
                        enabled = selectedTasks.isNotEmpty() && !isApplying,
                        onClick = {
                            isApplying = true
                            scope.launch {
                                val nextSaturday = ArabicCalendarUtils.addDays(
                                    ArabicCalendarUtils.getSaturdayOfWeek(weekStart),
                                    7
                                )
                                var added = 0
                                for (task in selectedTasks) {
                                    val targetDate = ArabicCalendarUtils.addDays(nextSaturday, task.dayIndex)
                                    val dayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, targetDate)
                                    if (repository.createTask(dayId, task.title, task.priority).isSuccess) {
                                        added++
                                    }
                                }
                                isApplying = false
                                onDismiss()
                                if (added > 0) {
                                    notifier.show("اتضافت $added مهمة للأسبوع الجاي")
                                }
                            }
                        }
                    ) {
                        if (isApplying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("طبّق")
                    }
                }
            }
        },
        dismissButton = {
            if (state !is AssistantLoadState.MissingKey) {
                TextButton(onClick = onDismiss, enabled = !isApplying) {
                    Text("إلغاء")
                }
            }
        }
    )
}

/**
 * Dialog for splitting a [goal] into concrete dated steps via AI.
 * Nothing is written until the user taps «طبّق».
 */
@Composable
fun GoalSplitDialog(
    goal: Goal,
    settings: UserSettings,
    onApply: suspend (List<Pair<String, Date>>) -> Int,
    onDismiss: () -> Unit
) {
    val notifier = LocalNotifier.current
    val scope = rememberCoroutineScope()
    val aiService = remember { AiTaskAssistantService() }
    val today = remember { ArabicCalendarUtils.startOfDay(Date()) }

    var state by remember { mutableStateOf<AssistantLoadState<List<StepPlan>>>(AssistantLoadState.Loading) }
    var retryKey by remember { mutableIntStateOf(0) }
    var isApplying by remember { mutableStateOf(false) }
    val checked = remember { mutableStateListOf<Boolean>() }

    LaunchedEffect(goal.id, retryKey) {
        if (!AiTaskAssistantService.hasApiKey(settings)) {
            state = AssistantLoadState.MissingKey
            return@LaunchedEffect
        }
        state = AssistantLoadState.Loading

        val userPrompt = WeekAssistant.buildGoalSplitUserPrompt(
            GoalSplitInput(
                title = goal.title,
                description = goal.description,
                existingSteps = goal.milestones.map { it.title },
                periodLabel = goal.periodLabel
            )
        )

        val result = aiService.completeJson(
            settings = settings,
            systemPrompt = WeekAssistant.GOAL_SPLIT_SYSTEM_PROMPT,
            userText = userPrompt
        ).fold(
            onSuccess = { raw -> WeekAssistant.parseGoalSteps(raw) },
            onFailure = { err -> Result.failure(err) }
        )

        result.fold(
            onSuccess = { steps ->
                checked.clear()
                repeat(steps.size) { checked.add(true) }
                state = AssistantLoadState.Ready(steps)
            },
            onFailure = { err ->
                state = AssistantLoadState.Error(err.message ?: "تعذّر تقسيم الهدف لخطوات.")
            }
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isApplying) onDismiss() },
        title = { Text("✨ قسّم لخطوات") },
        text = {
            when (val current = state) {
                AssistantLoadState.MissingKey -> {
                    Text(MISSING_KEY_MESSAGE, style = MaterialTheme.typography.bodyMedium)
                }
                AssistantLoadState.Loading -> {
                    AssistantLoadingBody("جارٍ اقتراح خطوات للهدف...")
                }
                is AssistantLoadState.Error -> {
                    Text(
                        text = current.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is AssistantLoadState.Ready -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        current.data.forEachIndexed { index, step ->
                            val isChecked = checked.getOrElse(index) { true }
                            val targetDate = ArabicCalendarUtils.addDays(today, step.dayOffset)
                            val dateLabel = ArabicCalendarUtils.formatDayAndMonthArabic(targetDate)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(enabled = !isApplying) {
                                        if (index in checked.indices) {
                                            checked[index] = !checked[index]
                                        }
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    enabled = !isApplying,
                                    onCheckedChange = { newValue ->
                                        if (index in checked.indices) checked[index] = newValue
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = dateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (val current = state) {
                AssistantLoadState.MissingKey -> {
                    TextButton(onClick = onDismiss) { Text("إغلاق") }
                }
                AssistantLoadState.Loading -> {}
                is AssistantLoadState.Error -> {
                    TextButton(onClick = { retryKey++ }) { Text("إعادة المحاولة") }
                }
                is AssistantLoadState.Ready -> {
                    val selectedSteps = current.data.filterIndexed { index, _ ->
                        checked.getOrElse(index) { false }
                    }
                    Button(
                        enabled = selectedSteps.isNotEmpty() && !isApplying,
                        onClick = {
                            isApplying = true
                            scope.launch {
                                val pairs = selectedSteps.map { step ->
                                    step.title to ArabicCalendarUtils.addDays(today, step.dayOffset)
                                }
                                val added = onApply(pairs)
                                isApplying = false
                                onDismiss()
                                if (added > 0) {
                                    notifier.show("اتضافت $added خطوة")
                                }
                            }
                        }
                    ) {
                        if (isApplying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text("طبّق")
                    }
                }
            }
        },
        dismissButton = {
            if (state !is AssistantLoadState.MissingKey) {
                TextButton(onClick = onDismiss, enabled = !isApplying) {
                    Text("إلغاء")
                }
            }
        }
    )
}

@Composable
private fun AssistantLoadingBody(label: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
