package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import androidx.compose.material3.minimumInteractiveComponentSize
import android.content.Context
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.Notifier
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import android.app.TimePickerDialog
import androidx.compose.material.icons.filled.Timer
import io.github.drahmedabdulrahman10_alt.nabda.focus.FocusTimer
import androidx.compose.material.icons.filled.Event
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Date
import android.app.DatePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.ReminderChoiceDialog
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyTasksViewModel
import io.github.drahmedabdulrahman10_alt.nabda.util.fallbackMinuteAfterPrayer
import io.github.drahmedabdulrahman10_alt.nabda.util.hasPrayerLocation
import io.github.drahmedabdulrahman10_alt.nabda.util.reminderPrayerLabel
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskEditSheet(
    task: DailyTask,
    settings: UserSettings = UserSettings(),
    // Every action gets the task as edited so far, so nothing typed is lost (it saves itself).
    onDismiss: (DailyTask) -> Unit,
    onPostpone: (DailyTask) -> Unit,
    onMoveTo: (DailyTask, Date) -> Unit,
    onFocus: (DailyTask) -> Unit,
    onDelete: (DailyTask) -> Unit
) {
    var title by remember(task.id) { mutableStateOf(task.title) }
    var priority by remember(task.id) { mutableStateOf(task.priorityEnum) }
    var reminder by remember(task.id) { mutableStateOf(task.reminderMinuteOfDay) }
    var reminderPrayer by remember(task.id) { mutableStateOf(task.reminderPrayer) }
    var showReminderChooser by remember(task.id) { mutableStateOf(false) }
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val notifier = LocalNotifier.current
    fun edited() = task.copy(
        title = title.trim().ifBlank { task.title },
        priority = priority.name,
        reminderMinuteOfDay = reminder,
        reminderPrayer = reminderPrayer
    )
    val done = { keyboard?.hide(); onDismiss(edited()) }
    // Notifications are asked for when they are first needed: the first reminder.
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) notifier.show("الإشعارات مقفولة، فلن يرن التذكير. فعّلها من إعدادات الهاتف.")
    }
    val requestNotificationPermissionIfNeeded = {
        if (!NabdaNotificationEngine.hasNotificationPermission(context) && Build.VERSION.SDK_INT >= 33) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val pickClockTime = {
        val start = reminder ?: (Calendar.getInstance().get(Calendar.HOUR_OF_DAY) + 1).coerceAtMost(23) * 60
        TimePickerDialog(
            context,
            { _, hour, minute ->
                reminder = hour * 60 + minute
                reminderPrayer = null
                requestNotificationPermissionIfNeeded()
            },
            start / 60,
            start % 60,
            DateFormat.is24HourFormat(context)
        ).show()
    }
    if (showReminderChooser) {
        ReminderChoiceDialog(
            onPickClock = {
                showReminderChooser = false
                pickClockTime()
            },
            onPickPrayer = { prayer ->
                showReminderChooser = false
                val taskDate = ArabicCalendarUtils.dateFromDayId(task.dayId)
                    ?.toInstant()?.atZone(ZoneId.systemDefault())?.toLocalDate()
                    ?: LocalDate.now()
                reminderPrayer = prayer.name
                reminder = fallbackMinuteAfterPrayer(prayer, settings, taskDate)
                requestNotificationPermissionIfNeeded()
            },
            onDismiss = { showReminderChooser = false },
            hasLocation = settings.hasPrayerLocation()
        )
    }
    ModalBottomSheet(
        onDismissRequest = done,
        sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            OutlinedTextField(
                value = title,
                // Enter saves instead of starting a new line, whatever the keyboard sends.
                onValueChange = { v -> if ('\n' in v) done() else title = v.take(300) },
                label = { Text("المهمة") },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { done() }),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            // Optional reminder at a time or after a prayer on the task's own day.
            val hasReminder = reminder != null || reminderPrayerLabel(reminderPrayer) != null
            val reminderChipLabel = reminderPrayerLabel(reminderPrayer)?.let { "تذكير $it" }
                ?: reminder?.let { "تذكير ${formatClock(it)}" }
                ?: "إضافة تذكير"
            FilterChip(
                selected = hasReminder,
                onClick = { showReminderChooser = true },
                label = { Text(reminderChipLabel) },
                leadingIcon = {
                    Icon(
                        Icons.Default.NotificationsNone,
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize)
                    )
                },
                trailingIcon = if (hasReminder) {
                    {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "إلغاء التذكير",
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable {
                                    reminder = null
                                    reminderPrayer = null
                                }
                                .size(FilterChipDefaults.IconSize)
                        )
                    }
                } else {
                    null
                }
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            Spacer(Modifier.height(16.dp))
            androidx.compose.material3.FilledTonalButton(
                onClick = { keyboard?.hide(); onFocus(edited()) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    if (task.pomodoroDone > 0) "جلسة تركيز (أنجزت ${task.pomodoroDone})" else "ابدأ جلسة تركيز"
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { keyboard?.hide(); onPostpone(edited()) }) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("لليوم التالي")
                }
                OutlinedButton(onClick = {
                    val start = Calendar.getInstance().apply {
                        time = ArabicCalendarUtils.dateFromDayId(task.dayId) ?: Date()
                        add(Calendar.DAY_OF_YEAR, 1)
                    }
                    DatePickerDialog(
                        context,
                        { _, y, m, d -> onMoveTo(edited(), Calendar.getInstance().apply { set(y, m, d, 0, 0, 0) }.time) },
                        start.get(Calendar.YEAR),
                        start.get(Calendar.MONTH),
                        start.get(Calendar.DAY_OF_MONTH)
                    ).show()
                }) {
                    Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("يوم آخر…")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { keyboard?.hide(); onDelete(edited()) }) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.weight(1f))
                // Changes save themselves; this only closes the sheet.
                androidx.compose.material3.Button(onClick = done) { Text("تم") }
            }
        }
    }
}

/** What can be done to one task from Today or the calendar, each with "تراجع". */
internal class TaskActions(
    private val viewModel: DailyTasksViewModel,
    private val notifier: Notifier,
    private val context: Context
) {
    fun delete(task: DailyTask) {
        // A running focus session for a deleted task would keep ringing for nothing.
        if (FocusTimer.state.value?.taskId == task.id) FocusTimer.stop(context)
        viewModel.deleteTask(task)
        notifier.show("تم حذف المهمة") { viewModel.restoreTask(task) }
    }

    fun postpone(task: DailyTask) {
        viewModel.moveTaskToNextDay(task)
        notifier.show("تم ترحيل المهمة لليوم التالي") { viewModel.restoreTask(task) }
    }

    fun moveTo(task: DailyTask, date: Date) {
        viewModel.moveTaskToDate(task, date)
        notifier.show("تم نقل المهمة إلى ${ArabicCalendarUtils.formatGregorianArabic(date)}") { viewModel.restoreTask(task) }
    }
}

@Composable
internal fun rememberTaskActions(viewModel: DailyTasksViewModel): TaskActions {
    val notifier = LocalNotifier.current
    val context = LocalContext.current.applicationContext
    return remember(viewModel, notifier) { TaskActions(viewModel, notifier, context) }
}

/** The task sheet with all its actions wired up, used the same way by Today and the calendar. */
@Composable
internal fun TaskSheetHost(task: DailyTask, viewModel: DailyTasksViewModel, onDismiss: () -> Unit) {
    val actions = rememberTaskActions(viewModel)
    val settings by viewModel.userSettings.collectAsStateWithLifecycle()
    // Saves what was changed in the sheet; the task as saved is what "تراجع" brings back.
    fun keep(edited: DailyTask): DailyTask {
        if (edited.title != task.title || edited.priority != task.priority ||
            edited.reminderMinuteOfDay != task.reminderMinuteOfDay ||
            edited.reminderPrayer != task.reminderPrayer
        ) {
            viewModel.updateTask(
                task.id,
                edited.title,
                edited.priorityEnum,
                edited.reminderMinuteOfDay,
                edited.reminderPrayer
            )
        }
        return edited
    }
    TaskEditSheet(
        task = task,
        settings = settings,
        onDismiss = { edited ->
            keep(edited)
            onDismiss()
        },
        onPostpone = { edited ->
            onDismiss()
            actions.postpone(keep(edited))
        },
        onFocus = { edited ->
            keep(edited)
            onDismiss()
            FocusTimer.openScreen(task.id)
        },
        onMoveTo = { edited, date ->
            onDismiss()
            actions.moveTo(keep(edited), date)
        },
        onDelete = { edited ->
            onDismiss()
            actions.delete(keep(edited))
        }
    )
}
