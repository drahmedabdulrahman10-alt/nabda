package io.github.drahmedabdulrahman10_alt.nabda.azkar

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LOCAL_USER_ID
import io.github.drahmedabdulrahman10_alt.nabda.data.repository.LocalNabdaRepository
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import java.util.Date
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

enum class AzkarKind(val id: String, val titleAr: String, val taskTitle: String) {
    MORNING("morning", "أذكار الصباح", LocalNabdaRepository.AZKAR_MORNING_TITLE),
    EVENING("evening", "أذكار المساء", LocalNabdaRepository.AZKAR_EVENING_TITLE);

    companion object {
        fun fromId(id: String?): AzkarKind? = entries.firstOrNull { it.id == id }

        /** The azkar a daily task stands for, matched by its name. */
        fun forTaskTitle(title: String): AzkarKind? = entries.firstOrNull { it.taskTitle == title.trim() }

        /** Morning until 2 pm, evening after. */
        fun forHour(hour: Int): AzkarKind = if (hour < 14) MORNING else EVENING
    }
}

/** What the azkar screen shows: one of the two lists, or the free masbaha. */
enum class AzkarTab { MORNING, EVENING, MASBAHA }

fun AzkarKind.tab(): AzkarTab = if (this == AzkarKind.MORNING) AzkarTab.MORNING else AzkarTab.EVENING

/** Opens the azkar screen over the app (from «اليوم», «المزيد» or the azkar notification). */
object AzkarNav {
    const val EXTRA_OPEN_AZKAR = "open_azkar"

    /** The tab to show, or null while the screen is closed. */
    val open = MutableStateFlow<AzkarTab?>(null)

    fun open(tab: AzkarTab) {
        open.value = tab
    }
}

/** Pure counting rules, kept apart from storage so they can be tested. */
object AzkarCounting {
    /** How many of [list] are said in full. */
    fun doneCount(list: List<Zikr>, counts: Map<String, Int>): Int = list.count { (counts[it.key] ?: 0) >= it.count }

    /** The first remembrance not yet finished, or -1 when all are. */
    fun currentIndex(list: List<Zikr>, counts: Map<String, Int>): Int =
        list.indexOfFirst { (counts[it.key] ?: 0) < it.count }

    /** One tap on [zikr]: one more, never past its count. */
    fun tap(zikr: Zikr, counts: Map<String, Int>): Int = minOf((counts[zikr.key] ?: 0) + 1, zikr.count)
}

/**
 * Today's counts, kept in prefs so leaving the screen keeps the place. A new day starts from zero.
 * The masbaha's count stays until it is reset by hand.
 */
class AzkarProgress(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun today(): String = ArabicCalendarUtils.formatDateKey(Date())

    fun counts(kind: AzkarKind): Map<String, Int> {
        if (prefs.getString(KEY_DAY, null) != today()) return emptyMap()
        val prefix = kind.id + "_"
        return prefs.all.mapNotNull { (key, value) ->
            if (key.startsWith(prefix) && value is Int) key.removePrefix(prefix) to value else null
        }.toMap()
    }

    fun save(kind: AzkarKind, key: String, count: Int) {
        val day = today()
        val edit = prefs.edit()
        // The first count of a new day drops yesterday's.
        if (prefs.getString(KEY_DAY, null) != day) {
            prefs.all.keys.filter { k -> AzkarKind.entries.any { k.startsWith(it.id + "_") } }.forEach(edit::remove)
            edit.putString(KEY_DAY, day)
        }
        edit.putInt(kind.id + "_" + key, count).apply()
    }

    /** Starts [kind] over for today (to read it again). */
    fun reset(kind: AzkarKind) {
        val edit = prefs.edit()
        prefs.all.keys.filter { it.startsWith(kind.id + "_") }.forEach(edit::remove)
        edit.apply()
    }

    var masbaha: Int
        get() = prefs.getInt(KEY_MASBAHA, 0)
        set(value) = prefs.edit().putInt(KEY_MASBAHA, value).apply()

    companion object {
        const val PREFS = "nabda_azkar"
        private const val KEY_DAY = "day"
        private const val KEY_MASBAHA = "masbaha"
    }
}

/** Marks today's «أذكار الصباح» / «أذكار المساء» daily task done. Returns false if there is no such task. */
suspend fun markAzkarTaskDone(context: Context, kind: AzkarKind): Boolean {
    val repository = RepositoryModule.provideNabdaRepository(context)
    val tasks = repository.observeFixedTasks().first()
    val settings = repository.observeUserSettings().first()
    val linkedId = if (kind == AzkarKind.MORNING) settings?.morningAzkarTaskId else settings?.eveningAzkarTaskId
    val task = tasks.firstOrNull { it.id == linkedId && it.isActive }
        ?: tasks.firstOrNull { it.isActive && it.title.trim() == kind.taskTitle }
        ?: return false
    val todayId = ArabicCalendarUtils.buildDayId(LOCAL_USER_ID, Date())
    val done = repository.observeFixedTaskCompletions().first().any { it.fixedTaskId == task.id && it.dayId == todayId }
    if (!done) repository.toggleFixedTaskCompletion(task.id, todayId, currentlyCompleted = false)
    // The reminder for these azkar has nothing left to say.
    NotificationManagerCompat.from(context).cancel(
        if (kind == AzkarKind.MORNING) NabdaNotificationEngine.REQUEST_AZKAR_MORNING
        else NabdaNotificationEngine.REQUEST_AZKAR_EVENING
    )
    return true
}
