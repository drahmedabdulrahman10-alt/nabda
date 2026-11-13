package io.github.drahmedabdulrahman10_alt.nabda.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentResolver
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import io.github.drahmedabdulrahman10_alt.nabda.R
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings

/**
 * Notification channels, one pair per kind of notification so each has its own sound: a normal
 * one, and a "loud" one whose sound plays on the alarm stream, so it is heard even when the
 * phone's notification volume is down (not when the phone is silent or on do-not-disturb).
 */
object NabdaChannels {

    enum class Kind(val baseId: String, val nameAr: String, val soundRes: Int, val high: Boolean) {
        QUOTES("quotes", "حكمة اليوم", R.raw.sound_gentle, false),
        CONTACTS("contacts", "تذكير صلة الرحم", R.raw.sound_gentle, false),
        HABITS("habits", "الانقطاع عن المهام اليومية", R.raw.sound_gentle, false),
        FIXED_TASKS("fixed_task_reminders", "مواعيد المهام اليومية", R.raw.sound_task_bell, true),
        TASKS("task_reminders", "تذكير المهام", R.raw.sound_task_bell, true),
        FOCUS_END("focus_end", "انتهاء جلسة التركيز", R.raw.sound_focus_end, true),
        BREAK_END("break_end", "انتهاء الراحة", R.raw.sound_break_end, true)
    }

    private const val PREFS = "nabda_sound"
    private val VIBRATION = longArrayOf(0, 250, 150, 250)

    // Channels from before each kind had its own sound; Android cannot change a channel's sound.
    private val OLD_IDS = listOf("quotes", "contacts", "habits", "fixed_task_reminders", "task_reminders", "focus_alerts")

    fun channelId(kind: Kind, loud: Boolean) = kind.baseId + if (loud) "_loud" else "_v2"

    /** The channel to post on for a kind (or one of the old base ids), following the user's choice. */
    fun resolve(context: Context, kind: Kind): String = channelId(kind, isLoud(context, kind))

    fun resolve(context: Context, baseId: String): String =
        Kind.entries.firstOrNull { it.baseId == baseId }?.let { resolve(context, it) } ?: baseId

    fun isLoud(context: Context, kind: Kind): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(kind.name, defaultLoud(kind))

    private fun defaultLoud(kind: Kind) = kind.high

    /** Copies the loud choices from the settings, where the user changes them. */
    fun syncFromSettings(context: Context, s: UserSettings) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(Kind.QUOTES.name, s.loudQuotes)
            .putBoolean(Kind.CONTACTS.name, s.loudContacts)
            .putBoolean(Kind.HABITS.name, s.loudHabits)
            .putBoolean(Kind.FIXED_TASKS.name, s.loudTasks)
            .putBoolean(Kind.TASKS.name, s.loudTasks)
            .putBoolean(Kind.FOCUS_END.name, s.loudFocus)
            .putBoolean(Kind.BREAK_END.name, s.loudFocus)
            .apply()
    }

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        OLD_IDS.forEach { manager.deleteNotificationChannel(it) }
        val channels = Kind.entries.flatMap { kind ->
            listOf(false, true).map { loud ->
                val uri = Uri.parse(
                    "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${kind.soundRes}"
                )
                NotificationChannel(
                    channelId(kind, loud),
                    if (loud) "${kind.nameAr} (يرن كالمنبّه)" else kind.nameAr,
                    if (kind.high || loud) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    setSound(
                        uri,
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
        manager.createNotificationChannels(channels)
    }
}
