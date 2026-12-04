package io.github.drahmedabdulrahman10_alt.nabda.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import io.github.drahmedabdulrahman10_alt.nabda.data.ai.AiTaskAssistantService
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.NabdaDefaults
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import io.github.drahmedabdulrahman10_alt.nabda.util.AsrMadhab
import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerMethod
import java.util.Date
import org.json.JSONObject

/**
 * The on-device database. Column order in each table is the order the repository reads them in,
 * so new columns must be appended at the end.
 */
class NabdaDatabase(context: Context) : SQLiteOpenHelper(context, "nabda.db", null, 6) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE tasks (id TEXT PRIMARY KEY, day_id TEXT NOT NULL, title TEXT NOT NULL, " +
                "priority TEXT NOT NULL, done INTEGER NOT NULL, moved_from TEXT, " +
                "created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL, $REMIND_COLUMN, $ORDER_COLUMN, " +
                "goal_id TEXT, milestone_id TEXT, $POMO_PLANNED_COLUMN, $POMO_DONE_COLUMN, remind_prayer TEXT)"
        )
        db.execSQL(
            "CREATE TABLE fixed_tasks (id TEXT PRIMARY KEY, title TEXT NOT NULL, ord INTEGER NOT NULL, " +
                "missed_threshold INTEGER NOT NULL, active INTEGER NOT NULL, reminder_enabled INTEGER NOT NULL, " +
                "reminder_hour INTEGER NOT NULL, reminder_minute INTEGER NOT NULL, start_date INTEGER NOT NULL, " +
                "created_at INTEGER NOT NULL, $WEEK_DAYS_COLUMN, remind_prayer TEXT)"
        )
        db.execSQL(
            "CREATE TABLE fixed_task_completions (fixed_task_id TEXT NOT NULL, day_id TEXT NOT NULL, " +
                "completed_at INTEGER NOT NULL, PRIMARY KEY (fixed_task_id, day_id))"
        )
        db.execSQL(
            "CREATE TABLE contacts (id TEXT PRIMARY KEY, name TEXT NOT NULL, phone TEXT NOT NULL, " +
                "active INTEGER NOT NULL, pinned INTEGER NOT NULL, last_suggested INTEGER, " +
                "created_at INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE contact_completions (contact_id TEXT NOT NULL, day_id TEXT NOT NULL, " +
                "completed_at INTEGER NOT NULL, PRIMARY KEY (contact_id, day_id))"
        )
        db.execSQL("CREATE TABLE quotes (id TEXT PRIMARY KEY, text TEXT NOT NULL, author TEXT, created_at INTEGER NOT NULL)")
        db.execSQL(
            "CREATE TABLE goals (id TEXT PRIMARY KEY, title TEXT NOT NULL, description TEXT, " +
                "timeframe TEXT NOT NULL, period_label TEXT NOT NULL, completed INTEGER NOT NULL, " +
                "progress INTEGER NOT NULL, milestones TEXT NOT NULL, created_at INTEGER NOT NULL, focus_week TEXT)"
        )
        db.execSQL("CREATE TABLE week_reflections (week_id TEXT PRIMARY KEY, reflection TEXT NOT NULL)")
        db.execSQL("CREATE TABLE kv (k TEXT PRIMARY KEY, v TEXT NOT NULL)")
        seedDefaults(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v2: daily tasks can repeat on chosen weekdays; existing ones keep repeating every day.
        if (oldVersion < 2) addColumnIfMissing(db, "fixed_tasks", "week_days", WEEK_DAYS_DEF)
        // v3: optional reminder time on a task.
        if (oldVersion < 3) addColumnIfMissing(db, "tasks", "remind_minute", REMIND_DEF)
        // v4: tasks can be reordered by hand; existing ones keep the order they were added in.
        if (oldVersion < 4) {
            if (addColumnIfMissing(db, "tasks", "ord", ORDER_DEF)) {
                db.execSQL("UPDATE tasks SET ord = created_at")
            }
        }
        // v5: a task can come from a goal step, tasks count focus sessions, and a goal can be this week's focus.
        if (oldVersion < 5) {
            addColumnIfMissing(db, "tasks", "goal_id", "TEXT")
            addColumnIfMissing(db, "tasks", "milestone_id", "TEXT")
            addColumnIfMissing(db, "tasks", "pomo_planned", POMO_PLANNED_DEF)
            addColumnIfMissing(db, "tasks", "pomo_done", POMO_DONE_DEF)
            addColumnIfMissing(db, "goals", "focus_week", "TEXT")
        }
        // v6: task and daily-task reminders can follow a prayer time instead of a fixed clock time.
        if (oldVersion < 6) {
            addColumnIfMissing(db, "tasks", "remind_prayer", "TEXT")
            addColumnIfMissing(db, "fixed_tasks", "remind_prayer", "TEXT")
        }
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Keep all data: schema changes only append columns and queries read columns by name,
        // so extra columns from a newer build are harmless and re-upgrading later is idempotent.
    }

    /** Adds [column] to [table] only if missing; returns true when the column was just added. */
    private fun addColumnIfMissing(
        db: SQLiteDatabase,
        table: String,
        column: String,
        definition: String
    ): Boolean {
        val exists = db.rawQuery("PRAGMA table_info($table)", null).use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            var found = false
            while (cursor.moveToNext()) {
                if (nameIndex >= 0 && cursor.getString(nameIndex).equals(column, ignoreCase = true)) {
                    found = true
                    break
                }
            }
            found
        }
        if (exists) return false
        db.execSQL("ALTER TABLE $table ADD COLUMN $column $definition")
        return true
    }

    private companion object {
        const val WEEK_DAYS_DEF = "INTEGER NOT NULL DEFAULT ${FixedTask.EVERY_DAY}"
        const val REMIND_DEF = "INTEGER"
        const val ORDER_DEF = "INTEGER NOT NULL DEFAULT 0"
        const val POMO_PLANNED_DEF = "INTEGER NOT NULL DEFAULT 0"
        const val POMO_DONE_DEF = "INTEGER NOT NULL DEFAULT 0"

        const val WEEK_DAYS_COLUMN = "week_days $WEEK_DAYS_DEF"
        const val REMIND_COLUMN = "remind_minute $REMIND_DEF"
        const val ORDER_COLUMN = "ord $ORDER_DEF"
        const val POMO_PLANNED_COLUMN = "pomo_planned $POMO_PLANNED_DEF"
        const val POMO_DONE_COLUMN = "pomo_done $POMO_DONE_DEF"
    }

    private fun seedDefaults(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val today = ArabicCalendarUtils.startOfDay(Date()).time
        NabdaDefaults.defaultHabits.forEachIndexed { index, (title, hour, minute) ->
            db.insert(
                "fixed_tasks",
                null,
                ContentValues().apply {
                    put("id", "ft_default_${index + 1}")
                    put("title", title)
                    put("ord", index + 1)
                    put("missed_threshold", 5)
                    put("active", 1)
                    put("reminder_enabled", 1)
                    put("reminder_hour", hour)
                    put("reminder_minute", minute)
                    put("start_date", today)
                    put("created_at", now)
                }
            )
        }
        NabdaDefaults.defaultQuotes.forEachIndexed { index, (text, author) ->
            db.insert(
                "quotes",
                null,
                ContentValues().apply {
                    put("id", "qt_default_${index + 1}")
                    put("text", text)
                    put("author", author)
                    put("created_at", now - index)
                }
            )
        }
    }
}

/** Stores [UserSettings] as one JSON value so adding a setting needs no schema change. */
object SettingsJson {

    fun toJson(s: UserSettings): String = JSONObject().apply {
        put("themeMode", s.themeMode)
        put("colorTheme", s.colorTheme)
        put("quoteNotificationsEnabled", s.quoteNotificationsEnabled)
        put("useRandomTimeForQuotes", s.useRandomTimeForQuotes)
        put("quoteNotificationHour", s.quoteNotificationHour.coerceIn(0, 23))
        put("quoteNotificationMinute", s.quoteNotificationMinute.coerceIn(0, 59))
        put("quoteRandomStartHour", s.quoteRandomStartHour.coerceIn(0, 23))
        put("quoteRandomEndHour", s.quoteRandomEndHour.coerceIn(0, 23))
        put("contactNotificationsEnabled", s.contactNotificationsEnabled)
        put("useRandomTimeForContacts", s.useRandomTimeForContacts)
        put("rotateContactsDaily", s.rotateContactsDaily)
        put("foldDoneTasks", s.foldDoneTasks)
        put("prayerDayLayout", s.prayerDayLayout)
        put("hapticFeedback", s.hapticFeedback)
        put("weeklySummaryEnabled", s.weeklySummaryEnabled)
        put("autoCarryUnfinished", s.autoCarryUnfinished)
        put("contactNotificationHour", s.contactNotificationHour.coerceIn(0, 23))
        put("contactNotificationMinute", s.contactNotificationMinute.coerceIn(0, 59))
        put("contactRandomStartHour", s.contactRandomStartHour.coerceIn(0, 23))
        put("contactRandomEndHour", s.contactRandomEndHour.coerceIn(0, 23))
        put("habitAlertsEnabled", s.habitAlertsEnabled)
        put("habitAlertHour", s.habitAlertHour.coerceIn(0, 23))
        put("habitAlertMinute", s.habitAlertMinute.coerceIn(0, 59))
        put("habitMissedDays", s.habitMissedDays.coerceIn(1, 30))
        put("loudFocus", s.loudFocus)
        put("loudTasks", s.loudTasks)
        put("loudQuotes", s.loudQuotes)
        put("loudContacts", s.loudContacts)
        put("loudHabits", s.loudHabits)
        put("soundMode", s.soundMode)
        put("customSounds", JSONObject(s.customSounds.filterValues { it.isNotBlank() }))
        put("aiProvider", s.normalizedProvider())
        put("geminiApiKey", SecretBox.encrypt(s.geminiApiKey.trim().take(500)))
        put("openRouterApiKey", SecretBox.encrypt(s.openRouterApiKey.trim().take(500)))
        // An empty model takes the provider's own default: OpenRouter needs the "google/" prefix.
        put("aiModelName", s.aiModelName.trim().ifBlank {
            if (s.normalizedProvider() == AiTaskAssistantService.PROVIDER_OPENROUTER) AiTaskAssistantService.DEFAULT_OPENROUTER_MODEL
            else AiTaskAssistantService.DEFAULT_GEMINI_MODEL
        }.take(150))
        put("weekAssistantEnabled", s.weekAssistantEnabled)
        put("whatsAppMessage", s.whatsAppMessage.take(500))
        if (s.prayerLat != null && s.prayerLon != null && s.prayerLat.isFinite() && s.prayerLon.isFinite()) {
            put("prayerLat", s.prayerLat)
            put("prayerLon", s.prayerLon)
        }
        put("prayerPlaceName", s.prayerPlaceName.trim().take(120))
        put("prayerMethod", PrayerMethod.fromString(s.prayerMethod).name)
        put("asrMadhab", AsrMadhab.fromString(s.asrMadhab).name)
        put("prayerRemindersEnabled", s.prayerRemindersEnabled)
        put("prayerEnabledMask", s.prayerEnabledMask and Prayer.ALL_MASK)
        put("prayerLeadMinutes", s.prayerLeadMinutes.coerceIn(0, 60))
        put("loudPrayer", s.loudPrayer)
        put("fajrAdhanEnabled", s.fajrAdhanEnabled)
        put("prayerStatusNotification", s.prayerStatusNotification)
        put("salawatEnabled", s.salawatEnabled)
        put("salawatIntervalMinutes", s.salawatIntervalMinutes.coerceIn(5, 720))
        put("salawatStartMinute", s.salawatStartMinute.coerceIn(0, 1439))
        put("salawatEndMinute", s.salawatEndMinute.coerceIn(0, 1439))
        put("loudSalawat", s.loudSalawat)
        put("salawatAudibleOnSilent", s.salawatAudibleOnSilent)
        put("morningAzkarEnabled", s.morningAzkarEnabled)
        put("eveningAzkarEnabled", s.eveningAzkarEnabled)
        put("morningAzkarAfterFajrMinutes", s.morningAzkarAfterFajrMinutes.coerceIn(0, 180))
        put("eveningAzkarAfterAsrMinutes", s.eveningAzkarAfterAsrMinutes.coerceIn(0, 180))
        put("azkarAsDailyTasks", s.azkarAsDailyTasks)
        put("morningAzkarTaskId", s.morningAzkarTaskId.take(100))
        put("eveningAzkarTaskId", s.eveningAzkarTaskId.take(100))
    }.toString()

    /** True when [raw] still holds an API key written before keys were encrypted. */
    fun hasPlainSecrets(raw: String): Boolean {
        val o = try {
            JSONObject(raw)
        } catch (e: Exception) {
            return false
        }
        return listOf("geminiApiKey", "openRouterApiKey").any { name ->
            val value = o.optString(name, "")
            value.isNotEmpty() && !SecretBox.isEncrypted(value)
        }
    }

    fun fromJson(raw: String): UserSettings {
        val o = try {
            JSONObject(raw)
        } catch (e: Exception) {
            JSONObject()
        }
        val d = UserSettings()
        return UserSettings(
            id = "local",
            userId = "local",
            themeMode = o.optString("themeMode", d.themeMode),
            colorTheme = o.optString("colorTheme", d.colorTheme),
            quoteNotificationsEnabled = o.optBoolean("quoteNotificationsEnabled", d.quoteNotificationsEnabled),
            useRandomTimeForQuotes = o.optBoolean("useRandomTimeForQuotes", d.useRandomTimeForQuotes),
            quoteNotificationHour = o.optInt("quoteNotificationHour", d.quoteNotificationHour),
            quoteNotificationMinute = o.optInt("quoteNotificationMinute", d.quoteNotificationMinute),
            quoteRandomStartHour = o.optInt("quoteRandomStartHour", d.quoteRandomStartHour),
            quoteRandomEndHour = o.optInt("quoteRandomEndHour", d.quoteRandomEndHour),
            contactNotificationsEnabled = o.optBoolean("contactNotificationsEnabled", d.contactNotificationsEnabled),
            useRandomTimeForContacts = o.optBoolean("useRandomTimeForContacts", d.useRandomTimeForContacts),
            rotateContactsDaily = o.optBoolean("rotateContactsDaily", d.rotateContactsDaily),
            foldDoneTasks = o.optBoolean("foldDoneTasks", d.foldDoneTasks),
            prayerDayLayout = o.optBoolean("prayerDayLayout", d.prayerDayLayout),
            hapticFeedback = o.optBoolean("hapticFeedback", d.hapticFeedback),
            weeklySummaryEnabled = o.optBoolean("weeklySummaryEnabled", d.weeklySummaryEnabled),
            autoCarryUnfinished = o.optBoolean("autoCarryUnfinished", d.autoCarryUnfinished),
            contactNotificationHour = o.optInt("contactNotificationHour", d.contactNotificationHour),
            contactNotificationMinute = o.optInt("contactNotificationMinute", d.contactNotificationMinute),
            contactRandomStartHour = o.optInt("contactRandomStartHour", d.contactRandomStartHour),
            contactRandomEndHour = o.optInt("contactRandomEndHour", d.contactRandomEndHour),
            habitAlertsEnabled = o.optBoolean("habitAlertsEnabled", d.habitAlertsEnabled),
            habitAlertHour = o.optInt("habitAlertHour", d.habitAlertHour),
            habitAlertMinute = o.optInt("habitAlertMinute", d.habitAlertMinute),
            habitMissedDays = o.optInt("habitMissedDays", d.habitMissedDays).coerceIn(1, 30),
            loudFocus = o.optBoolean("loudFocus", d.loudFocus),
            loudTasks = o.optBoolean("loudTasks", d.loudTasks),
            loudQuotes = o.optBoolean("loudQuotes", d.loudQuotes),
            loudContacts = o.optBoolean("loudContacts", d.loudContacts),
            loudHabits = o.optBoolean("loudHabits", d.loudHabits),
            soundMode = o.optString("soundMode", d.soundMode),
            customSounds = o.optJSONObject("customSounds")?.let { m -> m.keys().asSequence().associateWith { m.optString(it) } } ?: emptyMap(),
            aiProvider = o.optString("aiProvider", d.aiProvider),
            geminiApiKey = SecretBox.decrypt(o.optString("geminiApiKey", "")),
            openRouterApiKey = SecretBox.decrypt(o.optString("openRouterApiKey", "")),
            // A retired default model (no longer answered by Google) moves to the current one.
            aiModelName = o.optString("aiModelName", d.aiModelName).let { name ->
                when {
                    name !in AiTaskAssistantService.RETIRED_MODELS -> name
                    name.startsWith("google/") -> AiTaskAssistantService.DEFAULT_OPENROUTER_MODEL
                    else -> AiTaskAssistantService.DEFAULT_GEMINI_MODEL
                }
            },
            weekAssistantEnabled = o.optBoolean("weekAssistantEnabled", d.weekAssistantEnabled),
            whatsAppMessage = o.optString("whatsAppMessage", d.whatsAppMessage),
            prayerLat = if (o.has("prayerLat") && !o.isNull("prayerLat")) {
                o.optDouble("prayerLat").takeIf { it.isFinite() }
            } else {
                d.prayerLat
            },
            prayerLon = if (o.has("prayerLon") && !o.isNull("prayerLon")) {
                o.optDouble("prayerLon").takeIf { it.isFinite() }
            } else {
                d.prayerLon
            },
            prayerPlaceName = o.optString("prayerPlaceName", d.prayerPlaceName),
            prayerMethod = PrayerMethod.fromString(o.optString("prayerMethod", d.prayerMethod)).name,
            asrMadhab = AsrMadhab.fromString(o.optString("asrMadhab", d.asrMadhab)).name,
            prayerRemindersEnabled = o.optBoolean("prayerRemindersEnabled", d.prayerRemindersEnabled),
            prayerEnabledMask = o.optInt("prayerEnabledMask", d.prayerEnabledMask) and Prayer.ALL_MASK,
            prayerLeadMinutes = o.optInt("prayerLeadMinutes", d.prayerLeadMinutes).coerceIn(0, 60),
            loudPrayer = o.optBoolean("loudPrayer", d.loudPrayer),
            fajrAdhanEnabled = o.optBoolean("fajrAdhanEnabled", d.fajrAdhanEnabled),
            prayerStatusNotification = o.optBoolean("prayerStatusNotification", d.prayerStatusNotification),
            salawatEnabled = o.optBoolean("salawatEnabled", d.salawatEnabled),
            salawatIntervalMinutes = o.optInt("salawatIntervalMinutes", d.salawatIntervalMinutes).coerceIn(5, 720),
            salawatStartMinute = o.optInt("salawatStartMinute", d.salawatStartMinute).coerceIn(0, 1439),
            salawatEndMinute = o.optInt("salawatEndMinute", d.salawatEndMinute).coerceIn(0, 1439),
            loudSalawat = o.optBoolean("loudSalawat", d.loudSalawat),
            salawatAudibleOnSilent = o.optBoolean("salawatAudibleOnSilent", d.salawatAudibleOnSilent),
            morningAzkarEnabled = o.optBoolean("morningAzkarEnabled", d.morningAzkarEnabled),
            eveningAzkarEnabled = o.optBoolean("eveningAzkarEnabled", d.eveningAzkarEnabled),
            morningAzkarAfterFajrMinutes = o.optInt("morningAzkarAfterFajrMinutes", d.morningAzkarAfterFajrMinutes).coerceIn(0, 180),
            eveningAzkarAfterAsrMinutes = o.optInt("eveningAzkarAfterAsrMinutes", d.eveningAzkarAfterAsrMinutes).coerceIn(0, 180),
            azkarAsDailyTasks = o.optBoolean("azkarAsDailyTasks", d.azkarAsDailyTasks),
            morningAzkarTaskId = o.optString("morningAzkarTaskId", d.morningAzkarTaskId),
            eveningAzkarTaskId = o.optString("eveningAzkarTaskId", d.eveningAzkarTaskId)
        )
    }
}
