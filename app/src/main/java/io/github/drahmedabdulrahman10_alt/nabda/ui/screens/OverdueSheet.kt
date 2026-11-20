package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.Notifier
import io.github.drahmedabdulrahman10_alt.nabda.ui.viewmodel.DailyTasksViewModel
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import io.github.drahmedabdulrahman10_alt.nabda.util.tasksLabel
import java.util.Calendar
import java.util.Date

/**
 * The open tasks of earlier days, one by one: mark done, bring to today, move to any day, or
 * delete, each with "تراجع". "رحّل الكل" still moves them all at once.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun OverdueSheet(
    tasks: List<DailyTask>,
    viewModel: DailyTasksViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val appNotifier = LocalNotifier.current
    // The sheet covers the app's own messages, so "تراجع" shows inside it while it stays open.
    // The last task closes the sheet, so its message goes to the screen behind instead.
    val sheetHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val sheetNotifier = remember(sheetHost, scope) { Notifier(sheetHost, scope) }
    val notifier = if (tasks.size > 1) sheetNotifier else appNotifier
    val actions = remember(viewModel, notifier) { TaskActions(viewModel, notifier, context.applicationContext) }
    // Nothing left to decide: close by itself.
    LaunchedEffect(tasks.isEmpty()) { if (tasks.isEmpty()) onDismiss() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
      Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = "${tasksLabel(tasks.size)} من الأيام السابقة",
                style = MaterialTheme.typography.titleMedium
            )
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(tasks, key = { it.id }) { task ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text(task.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            ArabicCalendarUtils.dateFromDayId(task.dayId)?.let {
                                Text(
                                    ArabicCalendarUtils.formatGregorianArabic(it),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = {
                            viewModel.toggleTask(task)
                            // Un-ticking (not restoring) also un-ticks a linked goal step.
                            notifier.show("تم إنجاز «${task.title}»") { viewModel.toggleTask(task.copy(isCompleted = true)) }
                        }) { Icon(Icons.Default.Check, contentDescription = "تم") }
                        TextButton(
                            onClick = {
                                viewModel.moveTasksToToday(listOf(task))
                                notifier.show("تم ترحيل المهمة إلى اليوم") { viewModel.restoreTask(task) }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) { Text("لليوم") }
                        IconButton(onClick = {
                            val start = Calendar.getInstance()
                            DatePickerDialog(
                                context,
                                { _, y, m, d -> actions.moveTo(task, Calendar.getInstance().apply { set(y, m, d, 0, 0, 0) }.time) },
                                start.get(Calendar.YEAR),
                                start.get(Calendar.MONTH),
                                start.get(Calendar.DAY_OF_MONTH)
                            ).apply { datePicker.minDate = Date().time - 1000 }.show()
                        }) { Icon(Icons.Default.Event, contentDescription = "يوم آخر") }
                        IconButton(onClick = { actions.delete(task) }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "حذف",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
            Button(
                onClick = {
                    val moved = tasks
                    viewModel.moveTasksToToday(moved)
                    appNotifier.show("تم ترحيل ${tasksLabel(moved.size)} إلى اليوم") { viewModel.restoreTasks(moved) }
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) { Text("رحّل الكل لليوم") }
        }
        SnackbarHost(sheetHost, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
      }
    }
}
