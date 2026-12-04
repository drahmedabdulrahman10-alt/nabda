package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import android.app.TimePickerDialog
import android.text.format.DateFormat
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import io.github.drahmedabdulrahman10_alt.nabda.util.fallbackMinuteAfterPrayer
import io.github.drahmedabdulrahman10_alt.nabda.util.hasPrayerLocation
import io.github.drahmedabdulrahman10_alt.nabda.util.reminderPrayerLabel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ReminderChoiceDialog
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyScreenData
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyTasksViewModel
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.UiState

/**
 * 4. Fixed Tasks Management (`FixedTasksScreen`)
 */
@Composable
fun FixedTasksScreen(
    uiState: UiState<DailyScreenData>,
    viewModel: DailyTasksViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notifier = LocalNotifier.current
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<FixedTask?>(null) }

    val screenData = (uiState as? UiState.Success)?.data
    val habits = screenData?.allFixedTasks ?: emptyList()
    val streakById = remember(screenData?.fixedTasks) {
        screenData?.fixedTasks?.associate { it.fixedTask.id to it.currentStreakDays }.orEmpty()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_fixed_task_fab"),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("إضافة مهمة يومية") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("fixed_tasks_management_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // The screen title is already in the top bar; keep only a one-line hint here.
                Text(
                    text = "حدّد ما تكرره كل يوم ووقت التذكير.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(habits, key = { it.id }) { habit ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manage_habit_card_${habit.id}"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                val streak = streakById[habit.id] ?: 0
                                if (streak >= 2) {
                                    Text(
                                        text = "🔥 $streak",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = repeatLabel(habit),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (habit.reminderEnabled) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    val prayerLabel = reminderPrayerLabel(habit.reminderPrayer)
                                    Text(
                                        text = if (prayerLabel != null) {
                                            "تذكير يومي $prayerLabel"
                                        } else {
                                            "تذكير يومي الساعة ${formatClock(habit.reminderHour, habit.reminderMinute)}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                        Switch(
                            checked = habit.isActive,
                            onCheckedChange = { active ->
                                viewModel.updateFixedTask(habit.copy(isActive = active))
                            }
                        )
                        IconButton(onClick = { editingHabit = habit }) {
                            Icon(Icons.Default.Edit, contentDescription = "تعديل المهمة")
                        }
                        IconButton(onClick = {
                            viewModel.deleteFixedTask(habit.id)
                            notifier.show("تم حذف «${habit.title}»") { viewModel.restoreFixedTask(habit) }
                        }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "حذف المهمة",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingHabit != null) {
        val target = editingHabit
        var title by remember(target) { mutableStateOf(target?.title.orEmpty()) }
        var reminderEnabled by remember(target) { mutableStateOf(target?.reminderEnabled ?: true) }
        var hour by remember(target) { mutableIntStateOf((target?.reminderHour ?: 7).coerceIn(0, 23)) }
        var minute by remember(target) { mutableIntStateOf((target?.reminderMinute ?: 0).coerceIn(0, 59)) }
        var reminderPrayer by remember(target) { mutableStateOf(target?.reminderPrayer) }
        var showReminderChooser by remember(target) { mutableStateOf(false) }
        var weekDays by remember(target) { mutableStateOf(target?.weekDays ?: FixedTask.EVERY_DAY) }

        if (showReminderChooser) {
            ReminderChoiceDialog(
                onPickClock = {
                    showReminderChooser = false
                    TimePickerDialog(
                        context,
                        { _, h, m ->
                            hour = h
                            minute = m
                            reminderPrayer = null
                        },
                        hour.coerceIn(0, 23),
                        minute.coerceIn(0, 59),
                        DateFormat.is24HourFormat(context)
                    ).show()
                },
                onPickPrayer = { prayer ->
                    showReminderChooser = false
                    val fallback = fallbackMinuteAfterPrayer(prayer, settings)
                    hour = fallback / 60
                    minute = fallback % 60
                    reminderPrayer = prayer.name
                },
                onDismiss = { showReminderChooser = false },
                hasLocation = settings.hasPrayerLocation()
            )
        }

        AlertDialog(
            onDismissRequest = {
                showAddDialog = false
                editingHabit = null
            },
            title = { Text(if (target == null) "إضافة مهمة يومية" else "تعديل المهمة اليومية") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("اسم المهمة اليومية") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("habit_title_input"),
                        singleLine = true
                    )
                    // Repeat days, Saturday first; at least one day stays selected.
                    Text("أيام التكرار", style = MaterialTheme.typography.labelLarge)
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WEEK_DAY_LETTERS.forEachIndexed { index, letter ->
                            val bit = 1 shl index
                            val selected = weekDays and bit != 0
                            // The circle stays small; the whole column around it takes the tap.
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val next = weekDays xor bit
                                        if (next != 0) weekDays = next
                                    }
                                    .testTag("habit_day_$index")
                            ) {
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        letter,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تفعيل التذكير اليومي")
                        Checkbox(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it }
                        )
                    }
                    if (reminderEnabled) {
                        OutlinedButton(
                            onClick = { showReminderChooser = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Schedule, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("وقت التذكير", style = MaterialTheme.typography.labelSmall)
                                Text(
                                    reminderPrayerLabel(reminderPrayer) ?: formatClock(hour, minute),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (target == null) {
                            viewModel.addFixedTask(
                                title = title,
                                reminderEnabled = reminderEnabled,
                                reminderHour = hour,
                                reminderMinute = minute,
                                nextOrder = (habits.maxOfOrNull { it.order } ?: 0) + 1, // size+1 would repeat an order after a delete
                                weekDays = weekDays,
                                reminderPrayer = reminderPrayer
                            )
                        } else {
                            viewModel.updateFixedTask(
                                target.copy(
                                    title = title.trim(),
                                    reminderEnabled = reminderEnabled,
                                    reminderHour = hour,
                                    reminderMinute = minute,
                                    weekDays = weekDays,
                                    reminderPrayer = reminderPrayer
                                )
                            )
                        }
                        showAddDialog = false
                        editingHabit = null
                    },
                    enabled = title.isNotBlank(),
                    modifier = Modifier.testTag("save_habit_button")
                ) {
                    Text("حفظ")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddDialog = false
                        editingHabit = null
                    }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }
}

private val WEEK_DAY_LETTERS = listOf("س", "ح", "ن", "ث", "ر", "خ", "ج")

private fun repeatLabel(habit: FixedTask): String =
    if (habit.isEveryDay) {
        "كل يوم"
    } else {
        ArabicCalendarUtils.getWeekDayColumnHeaders().filterIndexed { index, _ -> habit.weekDays and (1 shl index) != 0 }.joinToString("، ")
    }

