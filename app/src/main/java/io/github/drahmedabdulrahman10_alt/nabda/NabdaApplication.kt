package io.github.drahmedabdulrahman10_alt.nabda

import android.app.Application
import io.github.drahmedabdulrahman10_alt.nabda.backup.BackupManager
import io.github.drahmedabdulrahman10_alt.nabda.data.AutoCarry
import io.github.drahmedabdulrahman10_alt.nabda.focus.FocusTimer
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaChannels
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.widget.PrayerWidgetProvider
import io.github.drahmedabdulrahman10_alt.nabda.widget.TodayWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class NabdaApplication : Application() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // Read the focus session and warm up the prefs the first screen reads, off the main thread.
        scope.launch(Dispatchers.IO) {
            getSharedPreferences("nabda_prefs", MODE_PRIVATE)
            FocusTimer.load(this@NabdaApplication)
        }
        // Keep reminder alarms and the home-screen widget in step with the data: whenever the settings,
        // the daily tasks or the tasks change (and once at every start), set the alarms again and
        // redraw the widget.
        // Notification channels carry their sounds, so rebuild them only when a sound choice changes
        // (and once at start), not on every task change.
        scope.launch {
            RepositoryModule.provideNabdaRepository(this@NabdaApplication)
                .observeUserSettings()
                .map { it ?: UserSettings() }
                .distinctUntilChangedBy {
                    listOf(
                        it.soundMode,
                        it.customSounds,
                        it.loudFocus,
                        it.loudTasks,
                        it.loudQuotes,
                        it.loudContacts,
                        it.loudHabits,
                        it.loudPrayer,
                        it.loudSalawat,
                        it.fajrAdhanEnabled
                    )
                }
                .collect { NabdaChannels.syncFromSettings(this@NabdaApplication, it) }
        }
        val repository = RepositoryModule.provideNabdaRepository(this@NabdaApplication)
        // Alarms only depend on the settings, the daily tasks and the open tasks that have a
        // reminder, so ticking a plain task off does not set every alarm again.
        scope.launch {
            combine(
                repository.observeUserSettings(),
                repository.observeFixedTasks(),
                repository.observeTasks()
                    .map { list ->
                        list.filter { !it.isCompleted && (it.reminderMinuteOfDay != null || it.reminderPrayer != null) }
                            .map { listOf(it.id, it.dayId, it.reminderMinuteOfDay, it.reminderPrayer) }
                            .toSet()
                    }
                    .distinctUntilChanged()
            ) { _, _, _ -> }.collectLatest {
                delay(500)
                NabdaNotificationEngine.rescheduleIfChanged(this@NabdaApplication)
            }
        }
        // The widget shows today's tasks and daily tasks, and takes its colour from the settings.
        scope.launch {
            combine(
                repository.observeUserSettings(),
                repository.observeFixedTasks(),
                repository.observeFixedTaskCompletions(),
                repository.observeTasks()
            ) { _, _, _, _ -> }.collectLatest {
                delay(500)
                TodayWidgetProvider.update(this@NabdaApplication)
            }
        }
        // The prayer widget depends only on the location, calculation method and Asr madhab.
        scope.launch {
            repository.observeUserSettings()
                .map { s -> listOf(s?.prayerLat, s?.prayerLon, s?.prayerMethod, s?.asrMadhab) }
                .distinctUntilChanged()
                .collectLatest {
                    delay(500)
                    PrayerWidgetProvider.update(this@NabdaApplication)
                }
        }
        // Keep the midnight alarm armed whenever auto-carry is on, even without a placed widget.
        scope.launch {
            repository.observeUserSettings()
                .map { it?.autoCarryUnfinished == true }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) TodayWidgetProvider.scheduleMidnight(this@NabdaApplication)
                }
        }
        // Auto-carry and due automatic backup run a little after start-up so they never slow the first screen.
        scope.launch {
            delay(5_000)
            AutoCarry.run(this@NabdaApplication)
            if (repository.observeUserSettings().first()?.autoCarryUnfinished == true) {
                TodayWidgetProvider.scheduleMidnight(this@NabdaApplication)
            }
            BackupManager.armSchedule(this@NabdaApplication)
            BackupManager.runIfDue(this@NabdaApplication)
        }
    }
}
