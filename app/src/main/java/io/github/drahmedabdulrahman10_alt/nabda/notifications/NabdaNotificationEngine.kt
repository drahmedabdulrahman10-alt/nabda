package io.github.drahmedabdulrahman10_alt.nabda.notifications

import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.calculateDayPairPrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.daysLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.minutesLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.nextSalawatTriggerMillis
import io.github.drahmedabdulrahman10_alt.nabda.util.resolveFixedTaskNextReminder
import io.github.drahmedabdulrahman10_alt.nabda.util.resolveTaskReminderMinute
import io.github.drahmedabdulrahman10_alt.nabda.util.wallClockEpochMillis
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.dialIntent
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.whatsAppIntent
import io.github.drahmedabdulrahman10_alt.nabda.data.model.missedDaysBefore
import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import io.github.drahmedabdulrahman10_alt.nabda.MainActivity
import io.github.drahmedabdulrahman10_alt.nabda.R
import android.os.SystemClock
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.NabdaDefaults
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.azkar.AzkarNav
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.focus.FocusTimer
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import java.util.Date
import kotlin.random.Random
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

/**
 * Local reminders. Each reminder is a one-shot alarm; when it fires, the receiver builds the
 * notification from the data as it is at that moment and then sets the next alarm. Alarms are
 * also set again at app start, after a reboot and whenever the settings or daily tasks change.
 */
object NabdaNotificationEngine {

    private const val PREFIX = "io.github.drahmedabdulrahman10_alt.nabda"
    const val ACTION_DAILY_QUOTE = "$PREFIX.ACTION_DAILY_QUOTE"
    const val ACTION_DAILY_CONTACT = "$PREFIX.ACTION_DAILY_CONTACT"
    const val ACTION_HABIT_CHECK = "$PREFIX.ACTION_HABIT_CHECK"
    const val ACTION_FIXED_TASK_REMINDER = "$PREFIX.ACTION_FIXED_TASK_REMINDER"
    const val ACTION_TASK_REMINDER = "$PREFIX.ACTION_TASK_REMINDER"
    const val ACTION_PRAYER_REMINDER = "$PREFIX.ACTION_PRAYER_REMINDER"
    const val ACTION_SALAWAT_REMINDER = "$PREFIX.ACTION_SALAWAT_REMINDER"
    const val ACTION_AZKAR_REMINDER = "$PREFIX.ACTION_AZKAR_REMINDER"
    const val ACTION_WEEKLY_SUMMARY = "$PREFIX.ACTION_WEEKLY_SUMMARY"

    val reminderActions = setOf(
        ACTION_DAILY_QUOTE,
        ACTION_DAILY_CONTACT,
        ACTION_HABIT_CHECK,
        ACTION_FIXED_TASK_REMINDER,
        ACTION_TASK_REMINDER,
        ACTION_PRAYER_REMINDER,
        ACTION_SALAWAT_REMINDER,
        ACTION_AZKAR_REMINDER,
        ACTION_WEEKLY_SUMMARY
    )

    // Buttons on the notifications themselves (handled without opening the app).
    const val ACTION_TASK_DONE = "$PREFIX.ACTION_TASK_DONE"
    const val ACTION_TASK_SNOOZE = "$PREFIX.ACTION_TASK_SNOOZE"
    const val ACTION_FIXED_DONE = "$PREFIX.ACTION_FIXED_DONE"
    const val ACTION_AZKAR_DISMISS = "$PREFIX.ACTION_AZKAR_DISMISS"
    const val ACTION_AZKAR_SNOOZE = "$PREFIX.ACTION_AZKAR_SNOOZE"
    const val ACTION_PRAYER_STOP = "$PREFIX.ACTION_PRAYER_STOP"
    val buttonActions = setOf(
        ACTION_TASK_DONE,
        ACTION_TASK_SNOOZE,
        ACTION_FIXED_DONE,
        ACTION_AZKAR_DISMISS,
        ACTION_AZKAR_SNOOZE,
        ACTION_PRAYER_STOP
    )
    private const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    private const val SNOOZE_MINUTES = 15
    private const val REQUEST_SNOOZE_BASE = 5_000_000
    private const val REQUEST_SNOOZE_PICKER_BASE = 6_000_000

    private const val EXTRA_TASK_ID = "extra_task_id"
    private const val EXTRA_SLOT = "extra_slot"
    private const val EXTRA_PRAYER = "extra_prayer"
    private const val EXTRA_AZKAR_TYPE = "extra_azkar_type"
    private const val EXTRA_TRIGGER_AT = "extra_trigger_at"
    private const val AZKAR_MORNING = "morning"
    private const val AZKAR_EVENING = "evening"

    const val REQUEST_QUOTE = 1001
    const val REQUEST_CONTACT = 1002
    const val REQUEST_HABIT_CHECK = 1003
    const val REQUEST_WEEKLY_SUMMARY = 1004
    private const val REQUEST_PRAYER_BASE = 1100
    const val REQUEST_SALAWAT = 1110
    const val REQUEST_AZKAR_MORNING = 1120
    const val REQUEST_AZKAR_EVENING = 1121
    private const val REQUEST_AZKAR_SNOOZE_MORNING = 1122
    private const val REQUEST_AZKAR_SNOOZE_EVENING = 1123
    private const val REQUEST_FIXED_BASE = 2000
    private const val REQUEST_TASK_BASE = 3_000_000

    private const val PREFS = "nabda_reminders"
    private const val KEY_FIXED_CODES = "fixed_codes"
    private const val KEY_TASK_CODES = "task_codes"
    private const val KEY_FIXED_CODE_MAP = "fixed_code_map"
    private const val KEY_TASK_CODE_MAP = "task_code_map"
    private val codeMapLock = Any()

    fun hasNotificationPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun postNotification(
        context: Context,
        kind: NabdaChannels.Kind,
        notificationId: Int,
        title: String,
        body: String,
        actions: List<NotificationCompat.Action> = emptyList(),
        timeoutAfterMs: Long? = null,
        onlyAlertOnce: Boolean = false,
        openAzkar: String? = null
    ) {
        if (!hasNotificationPermission(context)) return

        val openApp = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (openAzkar != null) putExtra(AzkarNav.EXTRA_OPEN_AZKAR, openAzkar)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        NabdaChannels.notify(context, notificationId, kind) { channelId ->
            NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .setOnlyAlertOnce(onlyAlertOnce)
                .apply {
                    if (timeoutAfterMs != null) setTimeoutAfter(timeoutAfterMs)
                    actions.forEach(::addAction)
                }
                .build()
        }
    }

    /** Builds and shows the notification for an alarm that has just fired. */
    suspend fun deliver(context: Context, action: String, intent: Intent) {
        val repository = RepositoryModule.provideNabdaRepository(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val todayKey = ArabicCalendarUtils.formatDateKey(Date())
        val todayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, Date())
        val slot = intent.getStringExtra(EXTRA_SLOT)
        if (slot != null) prefs.edit().putString("fired_$slot", todayKey).remove("next_$slot").apply()

        when (action) {
            ACTION_DAILY_QUOTE -> {
                val quotes = repository.observeQuotes().first()
                val (text, author) = quotes.randomOrNull()?.let { it.text to it.author }
                    ?: NabdaDefaults.defaultQuotes.random()
                postNotification(
                    context,
                    NabdaChannels.Kind.QUOTES,
                    REQUEST_QUOTE,
                    "حكمة اليوم",
                    if (author.isNullOrBlank()) text else "$text — $author"
                )
            }
            ACTION_DAILY_CONTACT -> {
                val next = repository.observeContacts().first()
                    .filter { it.isActive && !it.isPinned }
                    .minByOrNull { it.lastSuggested?.millis ?: 0L }
                    ?: return
                val settings = repository.observeUserSettings().first() ?: UserSettings()
                postNotification(
                    context,
                    NabdaChannels.Kind.CONTACTS,
                    REQUEST_CONTACT,
                    "صلة الرحم",
                    "اليوم فرصة طيبة للاتصال بـ «${next.name}» والاطمئنان عليه.",
                    listOf(
                        activityAction(context, REQUEST_CONTACT, "اتصال", dialIntent(next.phone)),
                        activityAction(
                            context,
                            REQUEST_CONTACT + 1,
                            "واتساب",
                            whatsAppIntent(context, next.phone, next.name, settings.whatsAppMessage)
                        )
                    )
                )
                // With rotation on, the next reminder moves on even if this one wasn't marked.
                if (settings.rotateContactsDaily && hasNotificationPermission(context)) {
                    repository.markContactSuggestedOrContacted(next.id)
                }
            }
            ACTION_HABIT_CHECK -> {
                val limit = (repository.observeUserSettings().first() ?: UserSettings()).habitMissedDays
                val doneDaysByTask = repository.observeFixedTaskCompletions().first()
                    .groupBy({ it.fixedTaskId }, { it.dayId })
                    .mapValues { it.value.toHashSet() }
                val now = Date()
                // Only tasks still open today that were also missed on the [limit] days before it.
                val lapsed = repository.observeFixedTasks().first()
                    .filter { it.isActive && it.isScheduledOn(now) }
                    .mapNotNull { task ->
                        val done = doneDaysByTask[task.id].orEmpty()
                        if (todayId in done) return@mapNotNull null
                        val missed = task.missedDaysBefore(now, done, LOCAL_USER_ID)
                        if (missed >= limit) task to missed else null
                    }
                if (lapsed.isEmpty()) return
                val title = if (lapsed.size == 1) {
                    "انقطعت عن «${lapsed[0].first.title}» ${daysLabel(lapsed[0].second)}"
                } else {
                    "انقطعت عن ${lapsed.size} من مهامك اليومية"
                }
                postNotification(
                    context,
                    NabdaChannels.Kind.HABITS,
                    REQUEST_HABIT_CHECK,
                    title,
                    if (lapsed.size == 1) {
                        "عُد إليها اليوم ولو بالقليل."
                    } else {
                        lapsed.joinToString("، ") { it.first.title } + " — عُد إليها اليوم ولو بالقليل."
                    }
                )
            }
            ACTION_TASK_REMINDER -> {
                val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
                val task = repository.observeTasks().first()
                    .firstOrNull {
                        it.id == taskId && !it.isCompleted &&
                            (it.reminderMinuteOfDay != null || Prayer.fromString(it.reminderPrayer) != null)
                    }
                    ?: return
                val id = taskRequestCode(context, task.id)
                val snoozePickerIntent = Intent(context, SnoozeActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    putExtra(SnoozeActivity.EXTRA_TASK_ID, task.id)
                    putExtra(SnoozeActivity.EXTRA_NOTIFICATION_ID, id)
                }
                postNotification(
                    context,
                    NabdaChannels.Kind.TASKS,
                    id,
                    task.title,
                    "حان وقت «${task.title}».",
                    listOf(
                        buttonAction(context, ACTION_TASK_DONE, id, task.id, "✓ تم"),
                        buttonAction(context, ACTION_TASK_SNOOZE, id, task.id, "أجّل $SNOOZE_MINUTES د"),
                        activityAction(
                            context,
                            REQUEST_SNOOZE_PICKER_BASE + (id - REQUEST_TASK_BASE),
                            "أجّل…",
                            snoozePickerIntent
                        )
                    )
                )
            }
            ACTION_FIXED_TASK_REMINDER -> {
                val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
                val task = repository.observeFixedTasks().first()
                    .firstOrNull { it.id == taskId && it.isActive && it.reminderEnabled && it.isScheduledOn(Date()) }
                    ?: return
                val alreadyDone = repository.observeFixedTaskCompletions().first()
                    .any { it.fixedTaskId == taskId && it.dayId == todayId }
                if (alreadyDone) return
                val id = requestCodeFor(context, task)
                postNotification(
                    context,
                    NabdaChannels.Kind.FIXED_TASKS,
                    id,
                    task.title,
                    "حان وقت «${task.title}».",
                    listOf(buttonAction(context, ACTION_FIXED_DONE, id, task.id, "✓ تم"))
                )
            }
            ACTION_PRAYER_REMINDER -> {
                val prayer = Prayer.fromString(intent.getStringExtra(EXTRA_PRAYER)) ?: return
                val triggerAt = intent.getLongExtra(EXTRA_TRIGGER_AT, 0L)
                if (triggerAt > 0L) prefs.edit().putLong("fired_trigger_prayer_${prayer.name}", triggerAt).apply()
                val settings = repository.observeUserSettings().first() ?: UserSettings()
                if (!settings.prayerRemindersEnabled || (settings.prayerEnabledMask and prayer.mask) == 0) return
                val lead = settings.prayerLeadMinutes.coerceIn(0, 60)
                val body = if (lead > 0) {
                    "بقي ${minutesLabel(lead)} على صلاة ${prayer.nameAr}"
                } else {
                    "حان الآن موعد صلاة ${prayer.nameAr}"
                }
                val id = REQUEST_PRAYER_BASE + prayer.bit
                val kind = if (prayer == Prayer.FAJR && settings.fajrAdhanEnabled && BuiltInSounds.hasFajrAdhan(context)) {
                    NabdaChannels.Kind.PRAYER_FAJR
                } else {
                    NabdaChannels.Kind.PRAYER
                }
                postNotification(
                    context = context,
                    kind = kind,
                    notificationId = id,
                    title = "صلاة ${prayer.nameAr}",
                    body = body,
                    actions = listOf(buttonAction(context, ACTION_PRAYER_STOP, id, prayer.name, "إيقاف الأذان"))
                )
            }
            ACTION_SALAWAT_REMINDER -> {
                val triggerAt = intent.getLongExtra(EXTRA_TRIGGER_AT, 0L)
                if (triggerAt > 0L) prefs.edit().putLong("fired_trigger_salawat", triggerAt).apply()
                val settings = repository.observeUserSettings().first() ?: UserSettings()
                if (!settings.salawatEnabled) return
                val title = SalawatPlayerService.DEFAULT_TITLE
                val body = SalawatPlayerService.DEFAULT_BODY
                if (SalawatPlayerService.shouldUsePlayer(settings)) {
                    if (!hasNotificationPermission(context)) return
                    NabdaChannels.syncFromSettings(context, settings)
                    if (SalawatPlayerService.tryStart(context, REQUEST_SALAWAT, title, body)) {
                        return
                    }
                }
                postNotification(
                    context = context,
                    kind = NabdaChannels.Kind.SALAWAT,
                    notificationId = REQUEST_SALAWAT,
                    title = title,
                    body = body,
                    timeoutAfterMs = 60_000L,
                    onlyAlertOnce = true
                )
            }
            ACTION_AZKAR_REMINDER -> {
                val azkarType = intent.getStringExtra(EXTRA_AZKAR_TYPE) ?: return
                val isMorning = azkarType == AZKAR_MORNING
                val triggerAt = intent.getLongExtra(EXTRA_TRIGGER_AT, 0L)
                if (triggerAt > 0L) prefs.edit().putLong("fired_trigger_azkar_$azkarType", triggerAt).apply()
                val settings = repository.observeUserSettings().first() ?: UserSettings()
                if (isMorning && !settings.morningAzkarEnabled) return
                if (!isMorning && !settings.eveningAzkarEnabled) return
                val linkedTaskId = if (settings.azkarAsDailyTasks) {
                    (if (isMorning) settings.morningAzkarTaskId else settings.eveningAzkarTaskId)
                        .takeIf { it.isNotBlank() }
                } else {
                    null
                }
                if (linkedTaskId != null) {
                    val alreadyDone = repository.observeFixedTaskCompletions().first()
                        .any { it.fixedTaskId == linkedTaskId && it.dayId == todayId }
                    if (alreadyDone) return
                }
                val id = if (isMorning) REQUEST_AZKAR_MORNING else REQUEST_AZKAR_EVENING
                val title = if (isMorning) "أذكار الصباح" else "أذكار المساء"
                val body = if (isMorning) "حان وقت أذكار الصباح." else "حان وقت أذكار المساء."
                val doneButton = if (linkedTaskId != null) {
                    buttonAction(context, ACTION_FIXED_DONE, id, linkedTaskId, "✓ تم")
                } else {
                    buttonAction(context, ACTION_AZKAR_DISMISS, id, azkarType, "✓ تم")
                }
                val snoozeButton = buttonAction(context, ACTION_AZKAR_SNOOZE, id, azkarType, "أجّل $SNOOZE_MINUTES د")
                postNotification(
                    context = context,
                    kind = NabdaChannels.Kind.AZKAR,
                    notificationId = id,
                    title = title,
                    body = body,
                    actions = listOf(doneButton, snoozeButton),
                    openAzkar = azkarType
                )
            }
            ACTION_WEEKLY_SUMMARY -> {
                val triggerAt = intent.getLongExtra(EXTRA_TRIGGER_AT, 0L)
                if (triggerAt > 0L) prefs.edit().putLong("fired_trigger_weekly_summary", triggerAt).apply()
                val settings = repository.observeUserSettings().first() ?: UserSettings()
                if (!settings.weeklySummaryEnabled) return
                val summary = computeWeeklySummary(
                    tasks = repository.observeTasks().first(),
                    fixedTasks = repository.observeFixedTasks().first(),
                    fixedCompletions = repository.observeFixedTaskCompletions().first(),
                    focusMinutesPerSession = FocusTimer.settings(context).focusMinutes,
                    now = Date()
                )
                postNotification(
                    context = context,
                    kind = NabdaChannels.Kind.QUOTES,
                    notificationId = REQUEST_WEEKLY_SUMMARY,
                    title = "ملخص أسبوعك",
                    body = summary.formatBody()
                )
            }
        }
    }

    private val rescheduleLock = Mutex()

    private data class TaskReminderKey(
        val id: String,
        val dayId: String,
        val reminderMinuteOfDay: Int?,
        val reminderPrayer: String?
    )

    /** What the alarms are worked out from (plain tasks count only while they have an open reminder). */
    private data class RescheduleInputs(
        val settings: UserSettings,
        val fixedTasks: List<FixedTask>,
        val reminders: Set<TaskReminderKey>
    )

    private fun inputsOf(settings: UserSettings, fixedTasks: List<FixedTask>, tasks: List<DailyTask>) =
        RescheduleInputs(
            settings,
            fixedTasks,
            tasks.filter { !it.isCompleted && (it.reminderMinuteOfDay != null || Prayer.fromString(it.reminderPrayer) != null) }
                .mapTo(HashSet()) { TaskReminderKey(it.id, it.dayId, it.reminderMinuteOfDay, it.reminderPrayer) }
        )

    @Volatile private var lastInputs: RescheduleInputs? = null
    @Volatile private var lastRunAt = 0L

    /** Sets (or cancels) every reminder alarm to match the current settings and daily tasks. */
    suspend fun rescheduleAll(context: Context) = rescheduleLock.withLock { rescheduleLocked(context) }

    /**
     * For the app's watch on the data: does nothing when a run under a minute ago already used this
     * same data. An alarm that starts the app sets the alarms itself, and the watch's first look at
     * the data right after must not do it all again. Any real change to the data still runs.
     */
    suspend fun rescheduleIfChanged(context: Context) = rescheduleLock.withLock {
        val repository = RepositoryModule.provideNabdaRepository(context)
        val inputs = inputsOf(
            repository.observeUserSettings().first() ?: UserSettings(),
            repository.observeFixedTasks().first(),
            repository.observeTasks().first()
        )
        if (inputs == lastInputs && SystemClock.elapsedRealtime() - lastRunAt < 60_000L) return@withLock
        rescheduleLocked(context)
    }

    private suspend fun rescheduleLocked(context: Context) {
        val repository = RepositoryModule.provideNabdaRepository(context)
        val settings = repository.observeUserSettings().first() ?: UserSettings()
        val fixedTasks = repository.observeFixedTasks().first()

        scheduleSlot(
            context = context,
            slot = "quote",
            enabled = settings.quoteNotificationsEnabled,
            requestCode = REQUEST_QUOTE,
            action = ACTION_DAILY_QUOTE,
            random = settings.useRandomTimeForQuotes,
            hour = settings.quoteNotificationHour,
            minute = settings.quoteNotificationMinute,
            randomStart = settings.quoteRandomStartHour,
            randomEnd = settings.quoteRandomEndHour
        )
        scheduleSlot(
            context = context,
            slot = "contact",
            enabled = settings.contactNotificationsEnabled,
            requestCode = REQUEST_CONTACT,
            action = ACTION_DAILY_CONTACT,
            random = settings.useRandomTimeForContacts,
            hour = settings.contactNotificationHour,
            minute = settings.contactNotificationMinute,
            randomStart = settings.contactRandomStartHour,
            randomEnd = settings.contactRandomEndHour
        )
        scheduleSlot(
            context = context,
            slot = "habit_check",
            enabled = settings.habitAlertsEnabled && fixedTasks.any { it.isActive },
            requestCode = REQUEST_HABIT_CHECK,
            action = ACTION_HABIT_CHECK,
            random = false,
            hour = settings.habitAlertHour,
            minute = settings.habitAlertMinute,
            randomStart = 0,
            randomEnd = 0
        )

        // Per-task reminders: remember which alarms exist so removed tasks get theirs cancelled.
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val todayKey = ArabicCalendarUtils.formatDateKey(Date(now))
        val prayerPair = calculateDayPairPrayerTimes(settings, now)
        val zoneId = prayerPair?.zoneId ?: ZoneId.systemDefault()
        val previousCodes = prefs.getStringSet(KEY_FIXED_CODES, emptySet()).orEmpty()
        val activeFixedTasks = fixedTasks.filter { it.isActive && it.reminderEnabled }
        val fixedCodeMap = reconcileCodeMap(prefs, KEY_FIXED_CODE_MAP, activeFixedTasks.mapTo(HashSet()) { it.id })
        val currentCodes = HashSet<String>()
        for (task in activeFixedTasks) {
            val code = REQUEST_FIXED_BASE + fixedCodeMap.getValue(task.id)
            currentCodes += code.toString()
            val slot = "fixed_$code"
            val firedToday = prefs.getString("fired_$slot", null) == todayKey
            val (minuteOfDay, forceTomorrow) = resolveFixedTaskNextReminder(
                reminderPrayer = task.reminderPrayer,
                fallbackHour = task.reminderHour,
                fallbackMinute = task.reminderMinute,
                pair = prayerPair,
                nowMillis = now,
                firedToday = firedToday
            )
            scheduleSlot(
                context = context,
                slot = slot,
                enabled = true,
                requestCode = code,
                action = ACTION_FIXED_TASK_REMINDER,
                random = false,
                hour = minuteOfDay / 60,
                minute = minuteOfDay % 60,
                randomStart = 0,
                randomEnd = 0,
                taskId = task.id,
                forceTomorrow = forceTomorrow
            )
        }
        for (stale in previousCodes - currentCodes) {
            val code = stale.toIntOrNull() ?: continue
            scheduleSlot(context, "fixed_$code", false, code, ACTION_FIXED_TASK_REMINDER, false, 0, 0, 0, 0)
        }
        prefs.edit().putStringSet(KEY_FIXED_CODES, currentCodes).apply()

        // One-off reminders on regular tasks: one exact alarm per unfinished task whose time is
        // still ahead. Alarms of tasks that were finished, deleted or cleared get cancelled.
        val previousTaskCodes = prefs.getStringSet(KEY_TASK_CODES, emptySet()).orEmpty()
        val currentTaskCodes = HashSet<String>()
        val allTasks = repository.observeTasks().first()
        // Keep indices allocated while a task is unfinished with a reminder so an already-posted
        // notification and its snooze button keep the same index after the trigger time passes.
        val activeTaskIds = allTasks
            .filter { !it.isCompleted && (it.reminderMinuteOfDay != null || Prayer.fromString(it.reminderPrayer) != null) }
            .mapTo(HashSet()) { it.id }
        val taskCodeMap = reconcileCodeMap(prefs, KEY_TASK_CODE_MAP, activeTaskIds)
        for (task in allTasks) {
            if (task.isCompleted) continue
            val day = ArabicCalendarUtils.dateFromDayId(task.dayId) ?: continue
            val taskDate = day.toInstant().atZone(zoneId).toLocalDate()
            val minute = resolveTaskReminderMinute(
                reminderPrayer = task.reminderPrayer,
                fallbackMinuteOfDay = task.reminderMinuteOfDay,
                taskDate = taskDate,
                settings = settings
            ) ?: continue
            val triggerAt = Calendar.getInstance().apply {
                time = day
                set(Calendar.HOUR_OF_DAY, minute / 60)
                set(Calendar.MINUTE, minute % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            if (triggerAt <= now) continue
            val code = REQUEST_TASK_BASE + taskCodeMap.getValue(task.id)
            currentTaskCodes += code.toString()
            setAlarm(context, triggerAt, taskPendingIntent(context, code, task.id))
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        for (stale in previousTaskCodes - currentTaskCodes) {
            val code = stale.toIntOrNull() ?: continue
            alarmManager?.cancel(taskPendingIntent(context, code, null))
        }
        prefs.edit().putStringSet(KEY_TASK_CODES, currentTaskCodes).apply()

        reschedulePrayersAndAzkar(context, settings, prefs, alarmManager, now)
        rescheduleSalawat(context, settings, prefs, alarmManager, now)
        rescheduleWeeklySummary(context, settings, prefs, alarmManager, now)
        PrayerStatusNotification.refresh(context, settings)
        lastInputs = inputsOf(settings, fixedTasks, allTasks)
        lastRunAt = SystemClock.elapsedRealtime()
    }

    private fun reschedulePrayersAndAzkar(
        context: Context,
        settings: UserSettings,
        prefs: android.content.SharedPreferences,
        alarmManager: AlarmManager?,
        now: Long
    ) {
        val pair = calculateDayPairPrayerTimes(settings, now)
        val hasLocation = pair != null
        val zoneId = pair?.zoneId ?: ZoneId.systemDefault()
        val today = pair?.today ?: LocalDate.now(zoneId)
        val tomorrow = pair?.tomorrow ?: today.plusDays(1)
        val todayTimes = pair?.todayTimes
        val tomorrowTimes = pair?.tomorrowTimes

        val lead = settings.prayerLeadMinutes.coerceIn(0, 60)
        for (prayer in Prayer.entries) {
            val enabled = hasLocation &&
                settings.prayerRemindersEnabled &&
                (settings.prayerEnabledMask and prayer.mask) != 0
            if (!enabled) {
                alarmManager?.cancel(prayerPendingIntent(context, prayer, null))
                continue
            }
            val lastFired = prefs.getLong("fired_trigger_prayer_${prayer.name}", 0L)
            val todayTrigger = wallClockEpochMillis(today, todayTimes!!.minuteOf(prayer) - lead, zoneId)
            val triggerAt = if (todayTrigger > now && todayTrigger != lastFired) {
                todayTrigger
            } else {
                wallClockEpochMillis(tomorrow, tomorrowTimes!!.minuteOf(prayer) - lead, zoneId)
            }
            setAlarm(context, triggerAt, prayerPendingIntent(context, prayer, triggerAt))
        }

        scheduleAzkarSlot(
            context = context,
            alarmManager = alarmManager,
            prefs = prefs,
            enabled = hasLocation && settings.morningAzkarEnabled,
            azkarType = AZKAR_MORNING,
            requestCode = REQUEST_AZKAR_MORNING,
            todayMinute = todayTimes?.let { it.fajr + settings.morningAzkarAfterFajrMinutes.coerceIn(0, 180) },
            tomorrowMinute = tomorrowTimes?.let { it.fajr + settings.morningAzkarAfterFajrMinutes.coerceIn(0, 180) },
            today = today,
            tomorrow = tomorrow,
            zoneId = zoneId,
            now = now
        )
        scheduleAzkarSlot(
            context = context,
            alarmManager = alarmManager,
            prefs = prefs,
            enabled = hasLocation && settings.eveningAzkarEnabled,
            azkarType = AZKAR_EVENING,
            requestCode = REQUEST_AZKAR_EVENING,
            todayMinute = todayTimes?.let { it.asr + settings.eveningAzkarAfterAsrMinutes.coerceIn(0, 180) },
            tomorrowMinute = tomorrowTimes?.let { it.asr + settings.eveningAzkarAfterAsrMinutes.coerceIn(0, 180) },
            today = today,
            tomorrow = tomorrow,
            zoneId = zoneId,
            now = now
        )
    }

    private fun scheduleAzkarSlot(
        context: Context,
        alarmManager: AlarmManager?,
        prefs: android.content.SharedPreferences,
        enabled: Boolean,
        azkarType: String,
        requestCode: Int,
        todayMinute: Int?,
        tomorrowMinute: Int?,
        today: LocalDate,
        tomorrow: LocalDate,
        zoneId: ZoneId,
        now: Long
    ) {
        if (!enabled || todayMinute == null || tomorrowMinute == null) {
            alarmManager?.cancel(azkarPendingIntent(context, requestCode, azkarType, null))
            return
        }
        val lastFired = prefs.getLong("fired_trigger_azkar_$azkarType", 0L)
        val todayTrigger = wallClockEpochMillis(today, todayMinute, zoneId)
        val triggerAt = if (todayTrigger > now && todayTrigger != lastFired) {
            todayTrigger
        } else {
            wallClockEpochMillis(tomorrow, tomorrowMinute, zoneId)
        }
        setAlarm(context, triggerAt, azkarPendingIntent(context, requestCode, azkarType, triggerAt))
    }

    private fun rescheduleSalawat(
        context: Context,
        settings: UserSettings,
        prefs: android.content.SharedPreferences,
        alarmManager: AlarmManager?,
        now: Long
    ) {
        if (!settings.salawatEnabled) {
            alarmManager?.cancel(salawatPendingIntent(context, null))
            return
        }
        val lastFired = prefs.getLong("fired_trigger_salawat", 0L)
        val effectiveNow = maxOf(now, lastFired)
        val triggerAt = nextSalawatTriggerMillis(
            nowMillis = effectiveNow,
            startMinute = settings.salawatStartMinute,
            endMinute = settings.salawatEndMinute,
            intervalMinutes = settings.salawatIntervalMinutes
        )
        setAlarm(context, triggerAt, salawatPendingIntent(context, triggerAt))
    }

    private fun rescheduleWeeklySummary(
        context: Context,
        settings: UserSettings,
        prefs: android.content.SharedPreferences,
        alarmManager: AlarmManager?,
        now: Long
    ) {
        if (!settings.weeklySummaryEnabled) {
            alarmManager?.cancel(weeklySummaryPendingIntent(context, null))
            return
        }
        val lastFired = prefs.getLong("fired_trigger_weekly_summary", 0L)
        val triggerAt = nextWeeklySummaryTriggerMillis(nowMillis = now, lastFiredTriggerAt = lastFired)
        setAlarm(context, triggerAt, weeklySummaryPendingIntent(context, triggerAt))
    }

    private fun weeklySummaryPendingIntent(context: Context, triggerAt: Long?): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_WEEKLY_SUMMARY,
            Intent(context, NabdaNotificationReceiver::class.java).apply {
                action = ACTION_WEEKLY_SUMMARY
                if (triggerAt != null) putExtra(EXTRA_TRIGGER_AT, triggerAt)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun prayerPendingIntent(context: Context, prayer: Prayer, triggerAt: Long?): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_PRAYER_BASE + prayer.bit,
            Intent(context, NabdaNotificationReceiver::class.java).apply {
                action = ACTION_PRAYER_REMINDER
                putExtra(EXTRA_PRAYER, prayer.name)
                if (triggerAt != null) putExtra(EXTRA_TRIGGER_AT, triggerAt)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun salawatPendingIntent(context: Context, triggerAt: Long?): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_SALAWAT,
            Intent(context, NabdaNotificationReceiver::class.java).apply {
                action = ACTION_SALAWAT_REMINDER
                if (triggerAt != null) putExtra(EXTRA_TRIGGER_AT, triggerAt)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun azkarPendingIntent(
        context: Context,
        requestCode: Int,
        azkarType: String,
        triggerAt: Long?
    ): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, NabdaNotificationReceiver::class.java).apply {
                action = ACTION_AZKAR_REMINDER
                putExtra(EXTRA_AZKAR_TYPE, azkarType)
                if (triggerAt != null) putExtra(EXTRA_TRIGGER_AT, triggerAt)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** A notification button handled by [NabdaNotificationReceiver] without opening the app. */
    private fun buttonAction(context: Context, action: String, notificationId: Int, taskId: String, label: String) =
        NotificationCompat.Action(
            0,
            label,
            PendingIntent.getBroadcast(
                context,
                notificationId,
                Intent(context, NabdaNotificationReceiver::class.java)
                    .setAction(action)
                    .putExtra(EXTRA_TASK_ID, taskId)
                    .putExtra(EXTRA_NOTIFICATION_ID, notificationId),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

    /** A notification button that opens another app (the dialer, WhatsApp). */
    private fun activityAction(context: Context, requestCode: Int, label: String, intent: Intent) =
        NotificationCompat.Action(
            0,
            label,
            PendingIntent.getActivity(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        )

    /** Does what a notification button asks, then clears that notification. */
    suspend fun handleButton(context: Context, action: String, intent: Intent) {
        val repository = RepositoryModule.provideNabdaRepository(context)
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
        when (action) {
            ACTION_TASK_DONE -> repository.toggleTaskCompleted(taskId, true)
            ACTION_TASK_SNOOZE -> snoozeTask(
                context,
                taskId,
                System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L
            )
            ACTION_FIXED_DONE -> {
                val todayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, Date())
                val done = repository.observeFixedTaskCompletions().first()
                    .any { it.fixedTaskId == taskId && it.dayId == todayId }
                if (!done) repository.toggleFixedTaskCompletion(taskId, todayId, currentlyCompleted = false)
            }
            ACTION_AZKAR_DISMISS -> Unit
            ACTION_PRAYER_STOP -> Unit
            ACTION_AZKAR_SNOOZE -> {
                val snoozeCode = if (taskId == AZKAR_MORNING) {
                    REQUEST_AZKAR_SNOOZE_MORNING
                } else {
                    REQUEST_AZKAR_SNOOZE_EVENING
                }
                setAlarm(
                    context,
                    System.currentTimeMillis() + SNOOZE_MINUTES * 60_000L,
                    azkarPendingIntent(context, snoozeCode, taskId, triggerAt = null)
                )
            }
        }
        androidx.core.app.NotificationManagerCompat.from(context)
            .cancel(intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0))
    }

    /** Schedules a one-shot snooze alarm for [taskId] at [triggerAt]. */
    internal fun snoozeTask(context: Context, taskId: String, triggerAt: Long) {
        setAlarm(
            context,
            triggerAt,
            taskPendingIntent(context, taskSnoozeRequestCode(context, taskId), taskId)
        )
    }

    private fun taskRequestCode(context: Context, taskId: String): Int =
        REQUEST_TASK_BASE + codeIndex(context, KEY_TASK_CODE_MAP, taskId)

    private fun taskSnoozeRequestCode(context: Context, taskId: String): Int =
        REQUEST_SNOOZE_BASE + codeIndex(context, KEY_TASK_CODE_MAP, taskId)

    private fun taskPendingIntent(context: Context, requestCode: Int, taskId: String?): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, NabdaNotificationReceiver::class.java).apply {
                action = ACTION_TASK_REMINDER
                if (taskId != null) putExtra(EXTRA_TASK_ID, taskId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    /** Exact when the system allows it, otherwise inexact (which Android may delay by up to an hour). */
    fun setAlarm(context: Context, triggerAt: Long, pendingIntent: PendingIntent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } catch (ignored: SecurityException) {
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } catch (alsoIgnored: SecurityException) {
            }
        }
    }

    private fun requestCodeFor(context: Context, task: FixedTask): Int =
        REQUEST_FIXED_BASE + codeIndex(context, KEY_FIXED_CODE_MAP, task.id)

    private fun codeIndex(context: Context, mapKey: String, id: String): Int = synchronized(codeMapLock) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val existing = ReminderCodeAllocator.parse(prefs.getString(mapKey, null))
        val (index, updated) = ReminderCodeAllocator.allocate(existing, id)
        if (updated !== existing) {
            prefs.edit().putString(mapKey, ReminderCodeAllocator.encode(updated)).apply()
        }
        index
    }

    private fun reconcileCodeMap(
        prefs: android.content.SharedPreferences,
        mapKey: String,
        activeIds: Set<String>
    ): Map<String, Int> = synchronized(codeMapLock) {
        val existing = ReminderCodeAllocator.parse(prefs.getString(mapKey, null))
        val updated = ReminderCodeAllocator.reconcile(existing, activeIds)
        if (updated != existing) {
            prefs.edit().putString(mapKey, ReminderCodeAllocator.encode(updated)).apply()
        }
        updated
    }

    private fun scheduleSlot(
        context: Context,
        slot: String,
        enabled: Boolean,
        requestCode: Int,
        action: String,
        random: Boolean,
        hour: Int,
        minute: Int,
        randomStart: Int,
        randomEnd: Int,
        taskId: String? = null,
        forceTomorrow: Boolean = false
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, NabdaNotificationReceiver::class.java).apply {
                this.action = action
                putExtra(EXTRA_SLOT, slot)
                if (taskId != null) putExtra(EXTRA_TASK_ID, taskId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!enabled) {
            alarmManager.cancel(pendingIntent)
            prefs.edit().remove("next_$slot").remove("sig_$slot").apply()
            return
        }

        // Reuse the time already chosen for this slot while its settings are unchanged, so a
        // random-window reminder is not rolled again (and possibly fired twice) on every start.
        val signature = "$random:$hour:$minute:$randomStart:$randomEnd:$forceTomorrow"
        val now = System.currentTimeMillis()
        val stored = prefs.getLong("next_$slot", 0L)
        val triggerAt = if (stored > now && prefs.getString("sig_$slot", null) == signature) {
            stored
        } else {
            val firedToday = prefs.getString("fired_$slot", null) == ArabicCalendarUtils.formatDateKey(Date())
            val cal = Calendar.getInstance()
            if (random) {
                val start = minOf(randomStart, randomEnd).coerceIn(0, 23)
                val end = maxOf(randomStart, randomEnd).coerceIn(0, 23)
                val minutes = Random.nextInt(start * 60, maxOf(end * 60, start * 60 + 1))
                cal.set(Calendar.HOUR_OF_DAY, minutes / 60)
                cal.set(Calendar.MINUTE, minutes % 60)
            } else {
                cal.set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
                cal.set(Calendar.MINUTE, minute.coerceIn(0, 59))
            }
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            if (firedToday || forceTomorrow || cal.timeInMillis <= now) cal.add(Calendar.DAY_OF_YEAR, 1)
            prefs.edit().putLong("next_$slot", cal.timeInMillis).putString("sig_$slot", signature).apply()
            cal.timeInMillis
        }

        setAlarm(context, triggerAt, pendingIntent)
    }
}

/**
 * Pure allocator for stable, collision-free reminder indices mapped by task id.
 * Existing ids keep their index; removed ids release their index for reuse.
 */
internal object ReminderCodeAllocator {

    fun reconcile(existing: Map<String, Int>, activeIds: Set<String>): Map<String, Int> {
        val result = LinkedHashMap<String, Int>(activeIds.size)
        val used = HashSet<Int>(activeIds.size)
        for ((id, index) in existing) {
            if (id in activeIds && index >= 0 && used.add(index)) {
                result[id] = index
            }
        }
        var next = 0
        for (id in activeIds.sorted()) {
            if (id in result) continue
            while (next in used) next++
            result[id] = next
            used.add(next)
            next++
        }
        return result
    }

    fun allocate(existing: Map<String, Int>, id: String): Pair<Int, Map<String, Int>> {
        val current = existing[id]
        if (current != null && current >= 0) return current to existing
        val used = existing.values.filterTo(HashSet()) { it >= 0 }
        var next = 0
        while (next in used) next++
        val updated = LinkedHashMap(existing)
        updated[id] = next
        return next to updated
    }

    fun parse(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val json = try {
            JSONObject(raw)
        } catch (e: Exception) {
            return emptyMap()
        }
        val result = LinkedHashMap<String, Int>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = json.optInt(key, -1)
            if (value >= 0) result[key] = value
        }
        return result
    }

    fun encode(map: Map<String, Int>): String = JSONObject().apply {
        for ((id, index) in map) {
            if (index >= 0) put(id, index)
        }
    }.toString()
}
