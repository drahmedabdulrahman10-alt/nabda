package io.github.drahmedabdulrahman10_alt.nabda.notifications

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AppTheme
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.NabdaTheme
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.afterNextPrayer
import io.github.drahmedabdulrahman10_alt.nabda.util.calculateDayPairPrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import java.time.Instant
import java.util.Date
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Floating snooze picker opened by the third button on a task reminder notification.
 */
class SnoozeActivity : ComponentActivity() {

    private data class PrayerSnoozeOption(
        val prayer: Prayer,
        val triggerAt: Long,
        val clockLabel: String
    )

    private data class LoadedState(
        val task: DailyTask,
        val prayerOption: PrayerSnoozeOption?
    )

    private var loaded by mutableStateOf<LoadedState?>(null)
    private var acting by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val taskId = intent.getStringExtra(EXTRA_TASK_ID)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        if (taskId.isNullOrBlank()) {
            finish()
            return
        }

        val prefs = getSharedPreferences("nabda_prefs", Context.MODE_PRIVATE)
        val themeMode = prefs.getString("theme_mode", "SYSTEM") ?: "SYSTEM"
        val colorTheme = prefs.getString("color_theme", "NABDA") ?: "NABDA"

        lifecycleScope.launch {
            val repository = RepositoryModule.provideNabdaRepository(applicationContext)
            val task = repository.observeTasks().first().firstOrNull { it.id == taskId }
            if (task == null) {
                finish()
                return@launch
            }
            val settings = repository.observeUserSettings().first() ?: UserSettings()
            val nowMillis = System.currentTimeMillis()
            val pair = calculateDayPairPrayerTimes(settings, nowMillis)
            val prayerOption = pair?.let {
                val (prayer, triggerAt) = afterNextPrayer(nowMillis, it, it.zoneId)
                val local = Instant.ofEpochMilli(triggerAt).atZone(it.zoneId)
                PrayerSnoozeOption(
                    prayer = prayer,
                    triggerAt = triggerAt,
                    clockLabel = formatClock(local.hour * 60 + local.minute)
                )
            }
            loaded = LoadedState(task = task, prayerOption = prayerOption)
        }

        setContent {
            val dark = when (themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }
            NabdaTheme(darkTheme = dark, appTheme = AppTheme.fromId(colorTheme)) {
                val state = loaded ?: return@NabdaTheme
                AlertDialog(
                    onDismissRequest = { finish() },
                    title = {
                        Text(
                            text = state.task.title,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    text = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SnoozeOptionRow(
                                label = "بعد ساعة",
                                enabled = !acting,
                                onClick = {
                                    snoozeUntil(
                                        taskId = state.task.id,
                                        notificationId = notificationId,
                                        triggerAt = System.currentTimeMillis() + ONE_HOUR_MILLIS,
                                        toastText = "هفكّرك بعد ساعة"
                                    )
                                }
                            )
                            val prayerOption = state.prayerOption
                            if (prayerOption != null) {
                                SnoozeOptionRow(
                                    label = "بعد صلاة ${prayerOption.prayer.nameAr} (${prayerOption.clockLabel})",
                                    enabled = !acting,
                                    onClick = {
                                        snoozeUntil(
                                            taskId = state.task.id,
                                            notificationId = notificationId,
                                            triggerAt = prayerOption.triggerAt,
                                            toastText = "هفكّرك بعد صلاة ${prayerOption.prayer.nameAr}"
                                        )
                                    }
                                )
                            }
                            SnoozeOptionRow(
                                label = "بكرة",
                                enabled = !acting,
                                onClick = { moveToTomorrow(state.task, notificationId) }
                            )
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { finish() }) {
                            Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                )
            }
        }
    }

    private fun snoozeUntil(taskId: String, notificationId: Int, triggerAt: Long, toastText: String) {
        if (acting) return
        acting = true
        val app = applicationContext
        lifecycleScope.launch {
            NabdaNotificationEngine.snoozeTask(app, taskId, triggerAt)
            NotificationManagerCompat.from(app).cancel(notificationId)
            Toast.makeText(app, toastText, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun moveToTomorrow(task: DailyTask, notificationId: Int) {
        if (acting) return
        acting = true
        val app = applicationContext
        lifecycleScope.launch {
            val repository = RepositoryModule.provideNabdaRepository(app)
            val tomorrow = ArabicCalendarUtils.addDays(Date(), 1)
            val tomorrowDayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, tomorrow)
            repository.moveTaskToDay(task.id, tomorrowDayId, task.dayId)
            NotificationManagerCompat.from(app).cancel(notificationId)
            Toast.makeText(app, "اتنقلت لبكرة", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    companion object {
        const val EXTRA_TASK_ID = "extra_task_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        private const val ONE_HOUR_MILLIS = 60 * 60_000L
    }
}

@Composable
private fun SnoozeOptionRow(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
