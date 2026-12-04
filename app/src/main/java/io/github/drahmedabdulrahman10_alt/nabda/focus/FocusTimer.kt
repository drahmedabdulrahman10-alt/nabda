package io.github.drahmedabdulrahman10_alt.nabda.focus

import io.github.drahmedabdulrahman10_alt.nabda.util.minutesLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.sessionsLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.formatCountdown
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.drahmedabdulrahman10_alt.nabda.MainActivity
import io.github.drahmedabdulrahman10_alt.nabda.R
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaChannels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class FocusPhase { FOCUS, BREAK, LONG_BREAK, READY }

data class FocusSettings(val focusMinutes: Int = 25, val breakMinutes: Int = 5, val longBreakMinutes: Int = 15)

/**
 * A running focus session for one task. [endsAt] is wall-clock time while running; while paused
 * (or [FocusPhase.READY]) [remainingMillis] holds what is left and [endsAt] is 0.
 */
data class FocusState(
    val taskId: String,
    val title: String,
    val phase: FocusPhase,
    val session: Int,
    val planned: Int,
    val endsAt: Long,
    val remainingMillis: Long,
    val phaseMillis: Long
) {
    val isPaused: Boolean get() = endsAt == 0L && phase != FocusPhase.READY
    fun remaining(now: Long = System.currentTimeMillis()): Long =
        if (endsAt == 0L) remainingMillis else (endsAt - now).coerceAtLeast(0L)
}

/**
 * Pomodoro timer: one session at a time, kept in prefs so it survives the app being closed.
 * An exact alarm ends each phase; an ongoing notification shows the countdown meanwhile.
 */
object FocusTimer {

    private const val PREFS = "nabda_focus"
    private const val CHANNEL_RUNNING = "focus_running"
    private const val NOTIFICATION_RUNNING = 9001
    private const val NOTIFICATION_ALERT = 9002
    private const val REQUEST_ALARM = 9003
    const val ACTION_PHASE_END = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_FOCUS_PHASE_END"
    const val EXTRA_OPEN_FOCUS = "open_focus"
    const val ACTION_PAUSE = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_FOCUS_PAUSE"
    const val ACTION_RESUME = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_FOCUS_RESUME"

    private val _state = MutableStateFlow<FocusState?>(null)
    val state: StateFlow<FocusState?> = _state.asStateFlow()

    /** Set when the focus screen should be in front. */
    val screenOpen = MutableStateFlow(false)

    /** The task the focus screen is for. */
    val screenTaskId = MutableStateFlow<String?>(null)

    fun openScreen(taskId: String?) {
        val id = taskId ?: _state.value?.taskId ?: return // nothing running and no task: nothing to show
        screenTaskId.value = id
        screenOpen.value = true
    }

    @Volatile
    private var loaded = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Reads the saved session; slow on first use (a prefs file), so call it off the main thread. */
    @Synchronized
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val taskId = p.getString("task", null) ?: return
        _state.value = FocusState(
            taskId = taskId,
            title = p.getString("title", "").orEmpty(),
            phase = runCatching { FocusPhase.valueOf(p.getString("phase", "READY")!!) }.getOrDefault(FocusPhase.READY),
            session = p.getInt("session", 1),
            planned = p.getInt("planned", 1),
            endsAt = p.getLong("endsAt", 0L),
            remainingMillis = p.getLong("remaining", 0L),
            phaseMillis = p.getLong("phaseMillis", 1L)
        )
        // Alarms do not survive a restart of the phone: finish a phase whose time has passed, or set the alarm again.
        val s = _state.value ?: return
        val app = context.applicationContext
        if (s.endsAt != 0L && s.endsAt <= System.currentTimeMillis()) {
            scope.launch { onPhaseEnd(app) }
        } else {
            scheduleAlarm(app, s)
            showRunning(app, s)
        }
    }

    fun settings(context: Context): FocusSettings {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return FocusSettings(p.getInt("focusMin", 25), p.getInt("breakMin", 5), p.getInt("longMin", 15))
    }

    fun saveSettings(context: Context, s: FocusSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("focusMin", s.focusMinutes.coerceIn(1, 120))
            .putInt("breakMin", s.breakMinutes.coerceIn(1, 60))
            .putInt("longMin", s.longBreakMinutes.coerceIn(1, 60))
            .apply()
        settingsRevision.value++
    }

    /** Goes up on every settings change, so screens showing the durations read them again. */
    val settingsRevision = MutableStateFlow(0)

    /** Starts (or restarts) focus on a task, beginning after the sessions it already has. */
    fun start(context: Context, taskId: String, title: String, planned: Int, alreadyDone: Int) {
        val app = context.applicationContext
        val planned = planned.coerceIn(1, 20)
        scope.launch {
            RepositoryModule.provideNabdaRepository(app).updateTaskPomodoro(taskId, planned, alreadyDone)
        }
        val millis = settings(app).focusMinutes * 60_000L
        set(app, FocusState(taskId, title, FocusPhase.FOCUS, (alreadyDone + 1).coerceAtMost(planned), planned,
            System.currentTimeMillis() + millis, 0L, millis))
    }

    fun pause(context: Context) {
        val s = _state.value ?: return
        if (s.endsAt == 0L) return
        set(context.applicationContext, s.copy(endsAt = 0L, remainingMillis = s.remaining()))
    }

    fun resume(context: Context) {
        val s = _state.value ?: return
        if (!s.isPaused) return
        set(context.applicationContext, s.copy(endsAt = System.currentTimeMillis() + s.remainingMillis, remainingMillis = 0L))
    }

    /**
     * Focus → break without counting the session (it still uses up its place in the plan, so
     * skipping the last one ends the timer); break → the next focus session.
     */
    fun skip(context: Context) {
        val s = _state.value ?: return
        val app = context.applicationContext
        when (s.phase) {
            FocusPhase.FOCUS -> if (s.session >= s.planned) stop(app) else startBreak(app, s, counted = false)
            else -> startNextFocus(app, s)
        }
    }

    fun startNextFocus(context: Context) {
        val s = _state.value ?: return
        startNextFocus(context.applicationContext, s)
    }

    fun stop(context: Context) {
        set(context.applicationContext, null)
        screenOpen.value = false
    }

    /** Called by the alarm when the current phase is over. */
    internal suspend fun onPhaseEnd(context: Context) {
        load(context)
        val s = _state.value ?: return
        if (s.endsAt == 0L || s.endsAt > System.currentTimeMillis() + 1500) return
        when (s.phase) {
            FocusPhase.FOCUS -> {
                val repository = RepositoryModule.provideNabdaRepository(context)
                val task = repository.observeTasks().first().firstOrNull { it.id == s.taskId }
                val done = (task?.pomodoroDone ?: (s.session - 1)) + 1
                repository.updateTaskPomodoro(s.taskId, s.planned, done)
                // [FocusState.session] is the place in the plan; skipped sessions take a place too.
                if (s.session >= s.planned) {
                    alert(context, NabdaChannels.Kind.FOCUS_END, "انتهت آخر جلسة", "«${s.title}» — أنجزت ${sessionsLabel(done)}. أحسنت!")
                    set(context, null)
                } else {
                    startBreak(context, s, counted = true)
                }
            }
            FocusPhase.BREAK, FocusPhase.LONG_BREAK -> {
                alert(context, NabdaChannels.Kind.BREAK_END, "انتهت الراحة", "ابدأ الجلسة ${s.session + 1} من ${s.planned} لـ«${s.title}»")
                set(context, s.copy(phase = FocusPhase.READY, endsAt = 0L, remainingMillis = 0L))
            }
            FocusPhase.READY -> Unit
        }
    }

    private fun startBreak(context: Context, s: FocusState, counted: Boolean) {
        val settings = settings(context)
        val long = counted && s.session % 4 == 0
        val millis = (if (long) settings.longBreakMinutes else settings.breakMinutes) * 60_000L
        if (counted) alert(context, NabdaChannels.Kind.FOCUS_END, "انتهت الجلسة ${s.session} من ${s.planned}", "وقت الراحة: ${minutesLabel((millis / 60_000).toInt())}")
        set(context, s.copy(
            phase = if (long) FocusPhase.LONG_BREAK else FocusPhase.BREAK,
            endsAt = System.currentTimeMillis() + millis,
            remainingMillis = 0L,
            phaseMillis = millis
        ))
    }

    private fun startNextFocus(context: Context, s: FocusState) {
        val next = if (s.phase == FocusPhase.FOCUS) s.session else s.session + 1
        if (next > s.planned) {
            set(context, null)
            return
        }
        val millis = settings(context).focusMinutes * 60_000L
        set(context, s.copy(phase = FocusPhase.FOCUS, session = next, endsAt = System.currentTimeMillis() + millis,
            remainingMillis = 0L, phaseMillis = millis))
    }

    @Synchronized
    private fun set(context: Context, s: FocusState?) {
        // A change made before the saved session was read wins over it.
        loaded = true
        _state.value = s
        val edit = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        if (s == null) {
            edit.remove("task").apply()
        } else {
            edit.putString("task", s.taskId).putString("title", s.title).putString("phase", s.phase.name)
                .putInt("session", s.session).putInt("planned", s.planned).putLong("endsAt", s.endsAt)
                .putLong("remaining", s.remainingMillis).putLong("phaseMillis", s.phaseMillis).apply()
        }
        scheduleAlarm(context, s)
        showRunning(context, s)
    }

    private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_ALARM,
        Intent(context, FocusReceiver::class.java).setAction(ACTION_PHASE_END),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun scheduleAlarm(context: Context, s: FocusState?) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = alarmIntent(context)
        alarms.cancel(pending)
        if (s == null || s.endsAt == 0L) return
        NabdaNotificationEngine.setAlarm(context, s.endsAt, pending)
    }

    private fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_RUNNING, "مؤقت التركيز", NotificationManager.IMPORTANCE_LOW)
            )
        )
    }

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        NOTIFICATION_RUNNING,
        Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_OPEN_FOCUS, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun phaseLabel(s: FocusState) = when (s.phase) {
        FocusPhase.FOCUS -> "تركيز • جلسة ${s.session} من ${s.planned}"
        FocusPhase.BREAK -> "راحة قصيرة"
        FocusPhase.LONG_BREAK -> "راحة طويلة"
        FocusPhase.READY -> "جاهز للجلسة ${s.session + 1} من ${s.planned}"
    }

    private fun showRunning(context: Context, s: FocusState?) {
        val manager = NotificationManagerCompat.from(context)
        if (s == null) {
            manager.cancel(NOTIFICATION_RUNNING)
            return
        }
        if (!NabdaNotificationEngine.hasNotificationPermission(context)) return
        ensureChannels(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(s.title)
            .setOngoing(s.phase != FocusPhase.READY)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openApp(context))
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
        if (s.endsAt != 0L) {
            builder.setContentText(phaseLabel(s))
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(s.endsAt)
                .setShowWhen(true)
                .addAction(0, "إيقاف مؤقت", control(context, ACTION_PAUSE))
        } else {
            builder.setContentText(
                if (s.phase == FocusPhase.READY) phaseLabel(s)
                else "متوقف مؤقتًا • ${formatCountdown(s.remaining())} باقية"
            ).setShowWhen(false)
            if (s.isPaused) builder.addAction(0, "استئناف", control(context, ACTION_RESUME))
        }
        try {
            manager.notify(NOTIFICATION_RUNNING, builder.build())
        } catch (ignored: SecurityException) {
        }
    }

    /** A pause / resume button on the running notification, handled by [FocusReceiver]. */
    private fun control(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        NOTIFICATION_RUNNING,
        Intent(context, FocusReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun alert(context: Context, kind: NabdaChannels.Kind, title: String, text: String) {
        if (!NabdaNotificationEngine.hasNotificationPermission(context)) return
        NabdaChannels.notify(context, NOTIFICATION_ALERT, kind) { channelId ->
            NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(openApp(context))
                .build()
        }
    }
}

/** Receives the end of a focus or break phase. */
class FocusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext
        when (intent?.action) {
            FocusTimer.ACTION_PAUSE -> { FocusTimer.load(app); FocusTimer.pause(app); return }
            FocusTimer.ACTION_RESUME -> { FocusTimer.load(app); FocusTimer.resume(app); return }
            FocusTimer.ACTION_PHASE_END -> Unit
            else -> return
        }
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                FocusTimer.onPhaseEnd(app)
            } finally {
                pending.finish()
            }
        }
    }
}
