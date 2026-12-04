package io.github.drahmedabdulrahman10_alt.nabda.widget

import io.github.drahmedabdulrahman10_alt.nabda.backup.BackupManager
import io.github.drahmedabdulrahman10_alt.nabda.data.AutoCarry
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine
import java.util.Calendar
import io.github.drahmedabdulrahman10_alt.nabda.util.tasksLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import io.github.drahmedabdulrahman10_alt.nabda.util.reminderPrayerLabel
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StrikethroughSpan
import android.view.View
import android.widget.RemoteViews
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTaskDayOrder
import io.github.drahmedabdulrahman10_alt.nabda.MainActivity
import io.github.drahmedabdulrahman10_alt.nabda.R
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.TaskPriority
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import androidx.compose.ui.graphics.toArgb
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AppTheme
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Date
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Home-screen widget with today's tasks. Tapping a task's circle marks it done (or not done
 * again); tapping its name opens the app, so scrolling past cannot tick anything by mistake.
 * Unfinished tasks come first, then daily tasks not done yet (↻) while rows are left, then
 * finished ones struck through. The + button opens the app on the quick-add field. Plain
 * RemoteViews, so no extra library.
 */
class TodayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        runAsync { update(context.applicationContext) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_MIDNIGHT) {
            val appContext = context.applicationContext
            runAsync {
                val autoCarryOn = RepositoryModule.provideNabdaRepository(appContext)
                    .observeUserSettings().first()?.autoCarryUnfinished == true
                // update() only re-arms this alarm while a widget is placed; backups and auto-carry need it too.
                if (BackupManager.isAutoOn(appContext) || autoCarryOn) scheduleMidnight(appContext)
                AutoCarry.run(appContext)
                update(appContext)
                NabdaNotificationEngine.rescheduleAll(appContext)
                BackupManager.runIfDue(appContext)
            }
            return
        }
        if (intent.action != ACTION_TOGGLE_TASK && intent.action != ACTION_TOGGLE_FIXED) {
            super.onReceive(context, intent)
            return
        }
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
        // A ticked row moves down and the next task slides into its place, so a quick second tap
        // would tick a task the user never aimed at. Taps closer together than this are dropped.
        val now = SystemClock.elapsedRealtime()
        if (now - lastTapAt < TAP_GAP_MS) return
        lastTapAt = now
        val appContext = context.applicationContext
        runAsync {
            val repository = RepositoryModule.provideNabdaRepository(appContext)
            if (intent.action == ACTION_TOGGLE_FIXED) {
                // Daily rows only appear while open today, so quick repeated taps must only mark done.
                val todayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, Date())
                val done = repository.observeFixedTaskCompletions().first()
                    .any { it.fixedTaskId == taskId && it.dayId == todayId }
                if (!done) repository.toggleFixedTaskCompletion(taskId, todayId, currentlyCompleted = false)
            } else {
                val task = repository.observeTasks().first().firstOrNull { it.id == taskId }
                if (task != null) {
                    // Use the row's target state so two quick taps before a redraw do not undo each other.
                    val wanted = if (intent.hasExtra(EXTRA_DONE)) {
                        intent.getBooleanExtra(EXTRA_DONE, !task.isCompleted)
                    } else {
                        !task.isCompleted
                    }
                    if (task.isCompleted != wanted) repository.toggleTaskCompleted(task.id, wanted)
                }
            }
            update(appContext)
        }
    }

    private fun runAsync(block: suspend () -> Unit) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                block()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_QUICK_ADD = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_QUICK_ADD"
        private const val ACTION_TOGGLE_TASK = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_WIDGET_TOGGLE"
        private const val ACTION_TOGGLE_FIXED = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_WIDGET_TOGGLE_FIXED"
        private const val EXTRA_TASK_ID = "task_id"
        private const val EXTRA_DONE = "done"
        private const val TAP_GAP_MS = 800L
        @Volatile private var lastTapAt = 0L
        private const val ACTION_MIDNIGHT = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_WIDGET_MIDNIGHT"
        private const val REQUEST_MIDNIGHT = 4001

        /** Redraws the widget and runs due backups just after midnight, so it never shows yesterday's tasks for long. */
        internal fun scheduleMidnight(context: Context) {
            val next = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 5)
                set(Calendar.MILLISECOND, 0)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                REQUEST_MIDNIGHT,
                Intent(context, TodayWidgetProvider::class.java).setAction(ACTION_MIDNIGHT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NabdaNotificationEngine.setAlarm(context, next.timeInMillis, pending)
        }

        /** One widget line: the row, its ○ / ✓ (the only part that marks done), the text and tag/time. */
        private class Row(val row: Int, val check: Int, val text: Int, val tag: Int, val dot: Int)

        private val rows = listOf(
            Row(R.id.widget_row_1, R.id.widget_check_1, R.id.widget_task_1, R.id.widget_tag_1, R.id.widget_dot_1),
            Row(R.id.widget_row_2, R.id.widget_check_2, R.id.widget_task_2, R.id.widget_tag_2, R.id.widget_dot_2),
            Row(R.id.widget_row_3, R.id.widget_check_3, R.id.widget_task_3, R.id.widget_tag_3, R.id.widget_dot_3),
            Row(R.id.widget_row_4, R.id.widget_check_4, R.id.widget_task_4, R.id.widget_tag_4, R.id.widget_dot_4),
            Row(R.id.widget_row_5, R.id.widget_check_5, R.id.widget_task_5, R.id.widget_tag_5, R.id.widget_dot_5),
            Row(R.id.widget_row_6, R.id.widget_check_6, R.id.widget_task_6, R.id.widget_tag_6, R.id.widget_dot_6)
        )

        /** What a widget line shows: a task of today, or a daily task not done yet today (↻). */
        private sealed interface Line {
            class Task(val task: DailyTask) : Line
            class Daily(val id: String, val title: String) : Line
        }

        /** Redraws every placed widget from the current data. Cheap no-op when none is placed. */
        suspend fun update(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TodayWidgetProvider::class.java))
            if (ids.isEmpty()) return
            scheduleMidnight(context)

            val now = Date()
            val todayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, now)
            val repository = RepositoryModule.provideNabdaRepository(context)
            val tasks = repository.observeTasks().first()
                .filter { it.dayId == todayId }
                .sortedWith(DailyTaskDayOrder)
            val doneDaily = repository.observeFixedTaskCompletions().first()
                .filter { it.dayId == todayId }
                .mapTo(HashSet()) { it.fixedTaskId }
            val daily = repository.observeFixedTasks().first()
                .filter { it.isActive && it.isScheduledOn(now) }
                .sortedBy { it.order }
            val remaining = tasks.filterNot { it.isCompleted }
            val openDaily = daily.filterNot { it.id in doneDaily }
            // Progress counts the daily tasks too, like the ring in the app.
            val total = tasks.size + daily.size
            val done = (tasks.size - remaining.size) + (daily.size - openDaily.size)
            // Unfinished tasks first, then unfinished daily tasks, then finished tasks.
            val shown: List<Line> = remaining.map { Line.Task(it) } +
                openDaily.map { Line.Daily(it.id, it.title) } +
                tasks.filter { it.isCompleted }.map { Line.Task(it) }
            val unfinished = remaining.size + openDaily.size

            val views = RemoteViews(context.packageName, R.layout.widget_today)
            val date = ArabicCalendarUtils.formatGregorianArabic(now)
            views.setTextViewText(
                R.id.widget_subtitle,
                if (total == 0) date else "$date • $done من $total"
            )

            val textColor = context.getColor(R.color.widget_text)
            val secondary = context.getColor(R.color.widget_text_secondary)
            val hiddenUnfinished = unfinished - rows.size
            val open = openApp(context, requestCode = 0, action = null)
            rows.forEachIndexed { index, row ->
                val line = shown.getOrNull(index)
                when {
                    index == rows.lastIndex && hiddenUnfinished > 0 -> {
                        // More unfinished tasks than rows: the last row opens the app instead.
                        views.setTextViewText(row.check, "")
                        views.setTextViewText(row.text, "و${tasksLabel(hiddenUnfinished + 1)} أخرى…")
                        views.setTextColor(row.text, secondary)
                        views.setViewVisibility(row.tag, View.GONE)
                        views.setViewVisibility(row.dot, View.GONE)
                        views.setViewVisibility(row.row, View.VISIBLE)
                        views.setOnClickPendingIntent(row.check, open)
                        views.setOnClickPendingIntent(row.text, open)
                    }
                    line is Line.Task -> {
                        bindTask(context, views, row, line.task, textColor, secondary)
                        views.setViewVisibility(row.row, View.VISIBLE)
                        views.setOnClickPendingIntent(
                            row.check,
                            toggle(context, 100 + index, ACTION_TOGGLE_TASK, line.task.id, wantedDone = !line.task.isCompleted)
                        )
                        views.setOnClickPendingIntent(row.text, open)
                    }
                    line is Line.Daily -> {
                        views.setTextViewText(row.check, "○")
                        views.setTextColor(row.check, textColor)
                        views.setTextViewText(row.text, "↻  ${line.title}")
                        views.setTextColor(row.text, textColor)
                        views.setViewVisibility(row.tag, View.GONE)
                        views.setViewVisibility(row.dot, View.GONE)
                        views.setViewVisibility(row.row, View.VISIBLE)
                        views.setOnClickPendingIntent(
                            row.check,
                            toggle(context, 100 + index, ACTION_TOGGLE_FIXED, line.id, wantedDone = true)
                        )
                        views.setOnClickPendingIntent(row.text, open)
                    }
                    else -> views.setViewVisibility(row.row, View.GONE)
                }
            }
            views.setViewVisibility(R.id.widget_empty, if (shown.isEmpty()) View.VISIBLE else View.GONE)

            views.setOnClickPendingIntent(R.id.widget_root, openApp(context, requestCode = 0, action = null))
            views.setOnClickPendingIntent(R.id.widget_add, openApp(context, requestCode = 1, action = ACTION_QUICK_ADD))
            tintAddButton(context, views)
            manager.updateAppWidget(ids, views)
        }

        /**
         * "○ title" with the same cues the app shows: a priority dot (an image, because some launchers
         * force widget text to one colour), «مهمة» or «لاحقًا», and the reminder time.
         */
        private fun bindTask(context: Context, views: RemoteViews, row: Row, task: DailyTask, textColor: Int, secondary: Int) {
            if (task.isCompleted) {
                val line = SpannableStringBuilder(task.title)
                line.setSpan(StrikethroughSpan(), 0, line.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                views.setTextViewText(row.check, "✓")
                views.setTextColor(row.check, secondary)
                views.setTextViewText(row.text, line)
                views.setTextColor(row.text, secondary)
                views.setViewVisibility(row.tag, View.GONE)
                views.setViewVisibility(row.dot, View.GONE)
                return
            }
            views.setTextViewText(row.check, "○")
            views.setTextColor(row.check, textColor)
            views.setTextViewText(row.text, task.title)
            views.setTextColor(row.text, textColor)
            views.setImageViewResource(
                row.dot,
                when (task.priorityEnum) {
                    TaskPriority.HIGH -> R.drawable.widget_dot_high
                    TaskPriority.MEDIUM -> R.drawable.widget_dot_medium
                    TaskPriority.LOW -> R.drawable.widget_dot_low
                }
            )
            views.setViewVisibility(row.dot, View.VISIBLE)

            val label = when (task.priorityEnum) {
                TaskPriority.HIGH -> "مهمة"
                TaskPriority.LOW -> "لاحقًا"
                TaskPriority.MEDIUM -> null
            }
            val time = reminderPrayerLabel(task.reminderPrayer)
                ?: task.reminderMinuteOfDay?.let { formatClock(it) }
            val tag = listOfNotNull(label, time).joinToString(" · ")
            if (tag.isEmpty()) {
                views.setViewVisibility(row.tag, View.GONE)
                return
            }
            views.setTextViewText(row.tag, tag)
            views.setTextColor(
                row.tag,
                when (task.priorityEnum) {
                    TaskPriority.HIGH -> context.getColor(R.color.widget_high)
                    TaskPriority.LOW -> secondary
                    TaskPriority.MEDIUM -> context.getColor(R.color.widget_accent)
                }
            )
            views.setViewVisibility(row.tag, View.VISIBLE)
        }

        /** Gives the + button the accent of the theme picked in Settings (Android 12+). */
        private suspend fun tintAddButton(context: Context, views: RemoteViews) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
            val settings = RepositoryModule.provideNabdaRepository(context)
                .observeUserSettings().first()
            val night = when (settings?.themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
            }
            val theme = AppTheme.fromId(settings?.colorTheme)
            val colors = if (night) theme.dark else theme.light
            views.setColorStateList(R.id.widget_add, "setBackgroundTintList", ColorStateList.valueOf(colors.primary.toArgb()))
            views.setInt(R.id.widget_add, "setColorFilter", colors.onPrimary.toArgb())
        }

        private fun toggle(
            context: Context,
            requestCode: Int,
            action: String,
            taskId: String,
            wantedDone: Boolean
        ): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                requestCode,
                Intent(context, TodayWidgetProvider::class.java).apply {
                    this.action = action
                    putExtra(EXTRA_TASK_ID, taskId)
                    putExtra(EXTRA_DONE, wantedDone)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        private fun openApp(context: Context, requestCode: Int, action: String?): PendingIntent =
            PendingIntent.getActivity(
                context,
                requestCode,
                Intent(context, MainActivity::class.java).apply {
                    this.action = action
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
