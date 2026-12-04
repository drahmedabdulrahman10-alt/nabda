package io.github.drahmedabdulrahman10_alt.nabda.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.provider.Settings
import io.github.drahmedabdulrahman10_alt.nabda.R
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Notification channels, one pair per kind of notification so each has its own sound: a normal
 * one, and a "loud" one whose sound plays on the alarm stream, so it is heard even when the
 * phone's notification volume is down (not when the phone is silent or on do-not-disturb).
 *
 * Android fixes a channel's sound when it is created, so a channel's id includes a short key of
 * its sound: picking another sound makes a new channel and the old one is deleted.
 */
object NabdaChannels {

    enum class Kind(
        val baseId: String,
        val nameAr: String,
        val soundRes: Int,
        val high: Boolean,
        val silent: Boolean = false
    ) {
        QUOTES("quotes", "حكمة اليوم", R.raw.sound_gentle, false),
        CONTACTS("contacts", "تذكير صلة الرحم", R.raw.sound_gentle, false),
        HABITS("habits", "الانقطاع عن المهام اليومية", R.raw.sound_gentle, false),
        FIXED_TASKS("fixed_task_reminders", "مواعيد المهام اليومية", R.raw.sound_task_bell, true),
        TASKS("task_reminders", "تذكير المهام", R.raw.sound_task_bell, true),
        FOCUS_END("focus_end", "انتهاء جلسة التركيز", R.raw.sound_focus_end, true),
        BREAK_END("break_end", "انتهاء الراحة", R.raw.sound_break_end, true),
        PRAYER("prayer", "الصلاة", R.raw.sound_task_bell, true),
        PRAYER_FAJR("prayer_fajr", "صلاة الفجر", R.raw.sound_task_bell, true),
        SALAWAT("salawat", "الصلاة على النبي ﷺ", R.raw.sound_gentle, false),
        AZKAR("azkar", "الأذكار", R.raw.sound_gentle, true),
        PRAYER_STATUS("prayer_status", "الصلاة القادمة", 0, false, silent = true);

        /** The kind whose sound choice this one follows (daily-task times share the task reminder sound). */
        val soundOwner: Kind get() = if (this == FIXED_TASKS) TASKS else this
    }

    /** Kinds shown in settings for choosing a sound, in display order. */
    val choosable = listOf(
        Kind.FOCUS_END,
        Kind.BREAK_END,
        Kind.TASKS,
        Kind.PRAYER,
        Kind.SALAWAT,
        Kind.HABITS,
        Kind.QUOTES,
        Kind.CONTACTS
    )

    private const val PREFS = "nabda_sound"
    private const val KEY_MODE = "mode"
    private const val KEY_CHANNELS = "channels_made"
    private const val TEST_ID_BASE = 990_000
    private val VIBRATION = longArrayOf(0, 250, 150, 250)

    // Channels from before each kind had its own sound.
    private val OLD_IDS = listOf("quotes", "contacts", "habits", "fixed_task_reminders", "task_reminders", "focus_alerts")

    fun nabdaSound(context: Context, kind: Kind): Uri {
        val resId = kind.soundOwner.soundRes
        if (resId == 0) return Uri.EMPTY
        val entryName = context.resources.getResourceEntryName(resId)
        return Uri.parse(BuiltInSounds.rawResourceUriString(context.packageName, entryName))
    }

    /** The sound a kind plays now: the phone's for all, the user's pick, or Nabda's own tone. */
    fun soundFor(context: Context, kind: Kind): Uri {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (p.getString(KEY_MODE, "NABDA") == "SYSTEM") return Settings.System.DEFAULT_NOTIFICATION_URI
        if (kind == Kind.PRAYER_FAJR) {
            return BuiltInSounds.fajrUri(context) ?: nabdaSound(context, kind)
        }
        val owner = kind.soundOwner
        val stored = p.getString("sound_${owner.name}", null)?.takeIf { it.isNotBlank() }
        val group = BuiltInSounds.groupFor(owner)
        if (group != null) {
            val available = BuiltInSounds.availableByKey(context, group)
            val builtInKey = BuiltInSounds.selectBuiltInKey(group, stored, available.keys)
            if (builtInKey != null) return available.getValue(builtInKey).uri
        }
        if (stored == null || stored == BuiltInSounds.NABDA_TONE_KEY || BuiltInSounds.isBuiltInKey(stored)) {
            return nabdaSound(context, kind)
        }
        return Uri.parse(stored)
    }

    private fun soundKey(context: Context, kind: Kind): String {
        if (kind.silent) return ""
        val sound = soundFor(context, kind)
        return if (sound == nabdaSound(context, kind)) "" else "_" + Integer.toHexString(sound.toString().hashCode())
    }

    fun channelId(context: Context, kind: Kind, loud: Boolean) =
        if (kind.silent) "${kind.baseId}_v3"
        else kind.baseId + (if (loud) "_loud4" else "_v4") + soundKey(context, kind)

    /** The channel to post on for a kind, following the user's choices. */
    fun resolve(context: Context, kind: Kind): String = channelId(context, kind, isLoud(context, kind))

    fun isLoud(context: Context, kind: Kind): Boolean {
        if (kind.silent) return false
        val defaultLoud = kind.high || kind == Kind.SALAWAT
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(kind.name, defaultLoud)
    }

    /** Copies the sound choices from the settings, where the user changes them, and updates the channels. */
    fun syncFromSettings(context: Context, s: UserSettings) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val before = prefs.all
        val edit = prefs.edit()
            .putBoolean(Kind.QUOTES.name, s.loudQuotes)
            .putBoolean(Kind.CONTACTS.name, s.loudContacts)
            .putBoolean(Kind.HABITS.name, s.loudHabits)
            .putBoolean(Kind.FIXED_TASKS.name, s.loudTasks)
            .putBoolean(Kind.TASKS.name, s.loudTasks)
            .putBoolean(Kind.FOCUS_END.name, s.loudFocus)
            .putBoolean(Kind.BREAK_END.name, s.loudFocus)
            .putBoolean(Kind.PRAYER.name, s.loudPrayer)
            .putBoolean(Kind.PRAYER_FAJR.name, s.loudPrayer)
            .putBoolean(Kind.SALAWAT.name, s.loudSalawat)
            .putBoolean(Kind.AZKAR.name, s.loudPrayer)
            .putBoolean(Kind.PRAYER_STATUS.name, false)
            .putString(KEY_MODE, s.soundMode)
        choosable.forEach { kind -> edit.putString("sound_${kind.name}", s.customSounds[kind.name].orEmpty()) }
        // Every start of the app (an alarm, a widget tap) comes through here: write only a real change.
        if (!soundPrefsMatch(before, s)) edit.commit()
        ensureCreated(context)
    }

    private fun soundPrefsMatch(stored: Map<String, *>, s: UserSettings): Boolean {
        val loud = mapOf(
            Kind.QUOTES to s.loudQuotes, Kind.CONTACTS to s.loudContacts, Kind.HABITS to s.loudHabits,
            Kind.FIXED_TASKS to s.loudTasks, Kind.TASKS to s.loudTasks, Kind.FOCUS_END to s.loudFocus,
            Kind.BREAK_END to s.loudFocus, Kind.PRAYER to s.loudPrayer, Kind.PRAYER_FAJR to s.loudPrayer,
            Kind.SALAWAT to s.loudSalawat, Kind.AZKAR to s.loudPrayer, Kind.PRAYER_STATUS to false
        )
        return loud.all { (kind, value) -> stored[kind.name] == value } &&
            stored[KEY_MODE] == s.soundMode &&
            choosable.all { kind -> stored["sound_${kind.name}"] == s.customSounds[kind.name].orEmpty() }
    }

    /**
     * Makes the channels match the sound choices. Talking to the system about ~23 channels is the
     * slow part, so it is skipped when the channels were already made from the same choices
     * (remembered as a signature in prefs) and they are still there.
     */
    fun ensureCreated(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val wanted = Kind.entries.flatMap { kind ->
            if (kind.silent) {
                listOf(
                    NotificationChannel(
                        channelId(context, kind, false),
                        kind.nameAr,
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        setSound(null, null)
                        enableVibration(false)
                        setShowBadge(false)
                    }
                )
            } else {
                listOf(false, true).map { loud ->
                    NotificationChannel(
                        channelId(context, kind, loud),
                        if (loud) "${kind.nameAr} (يرن كالمنبّه)" else kind.nameAr,
                        if (kind.high || loud) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        setSound(
                            soundFor(context, kind),
                            AudioAttributes.Builder()
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .setUsage(if (loud) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION)
                                .build()
                        )
                        enableVibration(true)
                        vibrationPattern = VIBRATION
                    }
                }
            }
        }
        val signature = wanted.joinToString(";") { c ->
            "${c.id}|${c.name}|${c.importance}|${c.sound}|${c.audioAttributes?.usage}|${c.shouldVibrate()}"
        }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_CHANNELS, null) == signature &&
            manager.getNotificationChannel(wanted.first().id) != null
        ) {
            created.set(true)
            return
        }
        val wantedIds = wanted.mapTo(HashSet()) { it.id }
        // Remove channels of an earlier sound choice (and the very first single-sound ones).
        obsoleteChannelIds(manager.notificationChannels.map { it.id }, wantedIds)
            .forEach { manager.deleteNotificationChannel(it) }
        manager.createNotificationChannels(wanted)
        prefs.edit().putString(KEY_CHANNELS, signature).apply()
        created.set(true)
    }

    /** Returns outdated channels owned by Nabda, never deleting any id in [wantedIds]. */
    internal fun obsoleteChannelIds(existingIds: Iterable<String>, wantedIds: Set<String>): List<String> =
        existingIds.filter { id ->
            id !in wantedIds && (id in OLD_IDS || Kind.entries.any { id.startsWith(it.baseId + "_") })
        }

    private val created = AtomicBoolean(false)

    /** Creates the channels once per process; later sound changes go through [syncFromSettings]. */
    fun ensureCreatedOnce(context: Context) {
        if (!created.get()) ensureCreated(context)
    }

    /**
     * Posts the notification [build] makes for [kind]'s channel. If the system refuses the sound the
     * user picked (a file the app may not read), that pick is dropped for Nabda's tone and it posts again.
     */
    fun notify(context: Context, id: Int, kind: Kind, build: (channelId: String) -> Notification) {
        ensureCreatedOnce(context)
        val manager = NotificationManagerCompat.from(context)
        try {
            manager.notify(id, build(resolve(context, kind)))
            return
        } catch (e: SecurityException) {
            if (!dropCustomSound(context, kind)) return
        }
        try {
            manager.notify(id, build(resolve(context, kind)))
        } catch (ignored: SecurityException) {
        }
    }

    /** Posts a short test notification on [kind]'s channel so the user hears its real sound and stream. */
    fun sendTest(context: Context, kind: Kind, settings: UserSettings? = null) {
        val notificationId = TEST_ID_BASE + kind.ordinal
        val title = "تجربة: ${kind.nameAr}"
        val body = "كده هيبان ويرن إشعار «${kind.nameAr}»."
        if (kind == Kind.SALAWAT &&
            settings != null &&
            SalawatPlayerService.shouldUsePlayer(settings) &&
            SalawatPlayerService.tryStart(context, notificationId, title, body)
        ) {
            return
        }
        notify(context, notificationId, kind) { channelId ->
            NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setTimeoutAfter(60_000)
                .setPriority(if (kind.high) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
                .build()
        }
    }

    /** Forgets the sound picked for [kind]; false if there was none. */
    private fun dropCustomSound(context: Context, kind: Kind): Boolean {
        if (kind.silent) return false
        val owner = kind.soundOwner
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString("sound_${owner.name}", null).isNullOrBlank()) return false
        prefs.edit().remove("sound_${owner.name}").commit()
        ensureCreated(context)
        // Forget it in the settings too, or the next settings sync would bring it back.
        CoroutineScope(Dispatchers.IO).launch {
            val repository = RepositoryModule.provideNabdaRepository(context)
            val s = repository.observeUserSettings().first() ?: return@launch
            repository.saveUserSettings(s.copy(customSounds = s.customSounds - owner.name))
        }
        return true
    }
}
