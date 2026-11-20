package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import androidx.compose.foundation.BorderStroke
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Date
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Goal
import io.github.drahmedabdulrahman10_alt.nabda.data.model.GoalMilestone
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.GoalsScreenData
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.GoalsViewModel

/**
 * "أهداف الأسبوع" under a week in the calendar: the goals chosen as that week's focus, with
 * their open steps, which can be ticked or sent to a day from here.
 */
@Composable
fun WeekGoalsSection(
    weekId: String,
    data: GoalsScreenData,
    viewModel: GoalsViewModel,
    modifier: Modifier = Modifier
) {
    val focused = data.goals.filter { it.focusWeekId == weekId }
    var picking by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf<Pair<Goal, GoalMilestone>?>(null) }
    var editingStepId by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("أهداف الأسبوع", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (focused.isNotEmpty()) {
                    Text("${focused.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            focused.forEach { goal ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(goal.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("${goal.effectiveProgress()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        IconButton(onClick = { viewModel.setFocusWeek(goal.id, null) }) {
                            Icon(Icons.Default.Close, contentDescription = "إزالة من أهداف الأسبوع", modifier = Modifier.size(16.dp))
                        }
                    }
                    LinearProgressIndicator(
                        progress = { goal.effectiveProgress() / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50)),
                        strokeCap = StrokeCap.Round,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    goal.milestones.filter { !it.isDone }.forEach { step ->
                        StepRow(
                            step = step,
                            date = data.stepDates["${goal.id}/${step.id}"],
                            editing = editingStepId == step.id,
                            onToggle = { viewModel.toggleGoalMilestone(goal.id, step.id) },
                            onStartEdit = { editingStepId = step.id },
                            onFinishEdit = { title ->
                                editingStepId = null
                                if (title.isNotBlank() && title.trim() != step.title) viewModel.renameMilestone(goal.id, step.id, title)
                            },
                            onSend = { sending = goal to step }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { picking = true }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (focused.isEmpty()) "اختر هدفًا تركّز عليه هذا الأسبوع" else "إضافة هدف آخر",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (picking) {
        val choices = data.goals.filter { !it.effectiveIsCompleted() && it.focusWeekId != weekId }
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text("هدف للأسبوع") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (choices.isEmpty()) {
                        Text("لا توجد أهداف مفتوحة أخرى. أضف هدفًا من «المزيد ← الأهداف».")
                    }
                    choices.forEach { goal ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    viewModel.setFocusWeek(goal.id, weekId)
                                    picking = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp)
                        ) {
                            Text(goal.title, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "${goal.periodLabel} • ${goal.effectiveProgress()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { picking = false }) { Text("إغلاق") } }
        )
    }

    sending?.let { (goal, step) ->
        SendStepToDaySheet(
            stepTitle = step.title,
            onDismiss = { sending = null },
            startFrom = ArabicCalendarUtils.dateFromDayId(weekId) ?: Date(),
            onPick = { date ->
                sending = null
                viewModel.sendMilestoneToDay(goal.id, step.id, date)
            }
        )
    }
}
