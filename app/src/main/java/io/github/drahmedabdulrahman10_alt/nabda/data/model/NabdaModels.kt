package io.github.drahmedabdulrahman10_alt.nabda.data.model

import java.util.Date

enum class TaskPriority(val labelAr: String, val sortOrder: Int) {
    HIGH("مهمة", 0),
    MEDIUM("عادية", 1),
    LOW("لاحقًا", 2);

    companion object {
        fun fromString(value: String?): TaskPriority {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MEDIUM
        }
    }
}

data class DailyTask(
    val id: String = "",
    val dayId: String = "",
    val title: String = "",
    val priority: String = TaskPriority.MEDIUM.name,
    val isCompleted: Boolean = false,
    val movedFromDayId: String? = null,
    val userId: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    /** Optional reminder on the task's own day, as minutes after midnight (0..1439). */
    val reminderMinuteOfDay: Int? = null
,
    /** Position within its day; lower comes first. 0 means "not set yet" (falls back to creation time). */
    val order: Long = 0L,
    /** Set when the task was sent from a goal step; finishing it ticks that step. */
    val goalId: String? = null,
    val milestoneId: String? = null,
    /** Focus sessions the user planned for this task, and how many are done. */
    val pomodoroPlanned: Int = 0,
    val pomodoroDone: Int = 0,
    /** Prayer the reminder follows; the minute field keeps the last computed time as a fallback when no location is set. */
    val reminderPrayer: String? = null
) {
    val priorityEnum: TaskPriority
        get() = TaskPriority.fromString(priority)

    val sortKey: Long
        get() = if (order != 0L) order else createdAt?.millis ?: 0L
}

data class FixedTask(
    val id: String = "",
    val title: String = "",
    val order: Int = 0,
    val isActive: Boolean = true,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val startDate: Timestamp? = null,
    val userId: String = "",
    val createdAt: Timestamp? = null,
    /** Days of the week the task repeats on: bit 0 = Saturday … bit 6 = Friday. */
    val weekDays: Int = EVERY_DAY,
    /** Prayer the reminder follows; the minute fields keep the last computed time as a fallback when no location is set. */
    val reminderPrayer: String? = null
) {
    val isEveryDay: Boolean get() = weekDays and EVERY_DAY == EVERY_DAY

    fun isScheduledOn(date: Date): Boolean =
        weekDays and (1 shl weekDayIndex(date)) != 0

    companion object {
        const val EVERY_DAY = 0b1111111

        /** Index of [date] in the app's Saturday-first week (Saturday = 0 … Friday = 6). */
        fun weekDayIndex(date: Date): Int {
            val cal = java.util.Calendar.getInstance().apply { time = date }
            return cal.get(java.util.Calendar.DAY_OF_WEEK) % 7
        }
    }
}

data class FixedTaskCompletion(
    val id: String = "",
    val fixedTaskId: String = "",
    val dayId: String = "",
    val completedAt: Timestamp? = null,
    val userId: String = "",
)

data class Contact(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val isActive: Boolean = true,
    val isPinned: Boolean = false,
    val lastSuggested: Timestamp? = null,
    val userId: String = "",
    val createdAt: Timestamp? = null,
)

data class PinnedContactCompletion(
    val id: String = "",
    val contactId: String = "",
    val dayId: String = "",
    val completedAt: Timestamp? = null,
    val userId: String = "",
)

data class Quote(
    val id: String = "",
    val text: String = "",
    val author: String? = null,
    val userId: String = "",
    val createdAt: Timestamp? = null,
)

const val DEFAULT_WHATSAPP_MESSAGE =
    "السلام عليكم ورحمة الله وبركاته {الاسم}، كيف حالك؟ أحببت الاطمئنان عليك"

data class UserSettings(
    val id: String = "",
    val userId: String = "",
    /** "SYSTEM", "LIGHT" or "DARK". */
    val themeMode: String = "SYSTEM",
    /** One of [io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AppTheme] by name. */
    val colorTheme: String = "NABDA",
    val quoteNotificationsEnabled: Boolean = true,
    val useRandomTimeForQuotes: Boolean = false,
    val quoteNotificationHour: Int = 8,
    val quoteNotificationMinute: Int = 0,
    val quoteRandomStartHour: Int = 7,
    val quoteRandomEndHour: Int = 9,
    val contactNotificationsEnabled: Boolean = true,
    val useRandomTimeForContacts: Boolean = false,
    /** Off: the evening reminder names the same relative until they are marked as contacted.
     *  On: each reminder moves on to the next relative. */
    val rotateContactsDaily: Boolean = false,
    /** Today folds done tasks under "المنجزة (n)" when there are more than two. */
    val foldDoneTasks: Boolean = false,
    /** Group Today's open tasks by prayer windows when a location is configured. */
    val prayerDayLayout: Boolean = false,
    /** Light haptic when marking a task or daily habit done. */
    val hapticFeedback: Boolean = true,
    /** Weekly summary notification every Thursday at 21:00. */
    val weeklySummaryEnabled: Boolean = true,
    /** Moves unfinished tasks from earlier days into today after midnight. */
    val autoCarryUnfinished: Boolean = false,
    val contactNotificationHour: Int = 19,
    val contactNotificationMinute: Int = 0,
    val contactRandomStartHour: Int = 19,
    val contactRandomEndHour: Int = 20,
    val habitAlertsEnabled: Boolean = true,
    val habitAlertHour: Int = 20,
    val habitAlertMinute: Int = 30,
    /** Remind about a daily task once it has been missed this many of its days in a row. */
    val habitMissedDays: Int = 2,
    /** Ring on the alarm volume, so it is heard even with notification sounds turned down. */
    val loudFocus: Boolean = true,
    val loudTasks: Boolean = true,
    val loudQuotes: Boolean = false,
    val loudContacts: Boolean = false,
    val loudHabits: Boolean = false,
    /** "NABDA": a tone per kind (or the user's pick); "SYSTEM": the phone's notification sound for all. */
    val soundMode: String = "NABDA",
    /** Sounds the user picked, by NabdaChannels.Kind name; missing means Nabda's own tone. */
    val customSounds: Map<String, String> = emptyMap(),
    val aiProvider: String = "GEMINI",
    val geminiApiKey: String = "",
    val openRouterApiKey: String = "",
    val aiModelName: String = "gemini-3.8-flash",
    val weekAssistantEnabled: Boolean = true,
    val whatsAppMessage: String = DEFAULT_WHATSAPP_MESSAGE,
    val prayerLat: Double? = null,
    val prayerLon: Double? = null,
    val prayerPlaceName: String = "",
    val prayerMethod: String = "EGYPT",
    val asrMadhab: String = "SHAFII",
    val prayerRemindersEnabled: Boolean = false,
    val prayerEnabledMask: Int = 31,
    val prayerLeadMinutes: Int = 0,
    val loudPrayer: Boolean = true,
    val fajrAdhanEnabled: Boolean = true,
    val prayerStatusNotification: Boolean = true,
    val salawatEnabled: Boolean = false,
    val salawatIntervalMinutes: Int = 30,
    val salawatStartMinute: Int = 8 * 60,
    val salawatEndMinute: Int = 22 * 60,
    val loudSalawat: Boolean = true,
    val salawatAudibleOnSilent: Boolean = true,
    val morningAzkarEnabled: Boolean = false,
    val eveningAzkarEnabled: Boolean = false,
    val morningAzkarAfterFajrMinutes: Int = 20,
    val eveningAzkarAfterAsrMinutes: Int = 20,
    val azkarAsDailyTasks: Boolean = false,
    val morningAzkarTaskId: String = "",
    val eveningAzkarTaskId: String = "",
) {
    fun normalizedProvider(): String {
        return if (aiProvider.equals("OPENROUTER", ignoreCase = true)) "OPENROUTER" else "GEMINI"
    }
}

enum class GoalTimeframe(val sortOrder: Int) {
    YEARLY(0),
    QUARTERLY(1),
    MONTHLY(2);

    companion object {
        fun fromString(value: String?): GoalTimeframe {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MONTHLY
        }
    }
}

data class GoalMilestone(
    val id: String = "",
    val title: String = "",
    val isDone: Boolean = false
)

data class Goal(
    val id: String = "",
    val title: String = "",
    val description: String? = null,
    val timeframe: String = GoalTimeframe.MONTHLY.name,
    val periodLabel: String = "",
    val isCompleted: Boolean = false,
    val progress: Int = 0,
    val milestones: List<GoalMilestone> = emptyList(),
    val createdAt: Timestamp? = null,
    val userId: String = "",
    /** Week id (see ArabicCalendarUtils.buildWeekId) this goal is the focus of, if any. */
    val focusWeekId: String? = null
) {
    val timeframeEnum: GoalTimeframe
        get() = GoalTimeframe.fromString(timeframe)

    fun effectiveProgress(): Int {
        return if (milestones.isNotEmpty()) {
            val doneCount = milestones.count { it.isDone }
            ((doneCount.toFloat() / milestones.size.toFloat()) * 100f).toInt().coerceIn(0, 100)
        } else if (isCompleted) {
            100
        } else {
            progress.coerceIn(0, 100)
        }
    }

    fun effectiveIsCompleted(): Boolean {
        return if (milestones.isNotEmpty()) {
            milestones.all { it.isDone }
        } else {
            isCompleted || progress >= 100
        }
    }
}

object NabdaDefaults {
    val defaultQuotes: List<Pair<String, String>> = listOf(
        "﴿ أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ ﴾" to "سورة الرعد - آية ٢٨",
        "«أَحَبُّ الأَعْمَالِ إِلَى اللَّهِ أَدْوَمُهَا وَإِنْ قَلَّ»" to "حديث شريف - متفق عليه",
        "«مَنْ أَحَبَّ أَنْ يُبْسَطَ لَهُ فِي رِزْقِهِ، وَيُنْسَأَ لَهُ فِي أَثَرِهِ، فَلْيَصِلْ رَحِمَهُ»" to "حديث شريف - متفق عليه",
        "﴿ وَأَن لَّيْسَ لِلْإِنسَانِ إِلَّا مَا سَعَىٰ * وَأَنَّ سَعْيَهُ سَوْفَ يُرَىٰ ﴾" to "سورة النجم",
        "ما قُرِنَ شيءٌ إلى شيءٍ أحسن من حِلمٍ إلى عِلم، ومن عفوٍ إلى قُدرة." to "عمر بن عبد العزيز",
        "الوقت أنفس ما عنيت بحفظه، وأراه أسهل ما عليك يضيع." to "ابن هبيرة",
        "﴿ فَاذْكُرُونِي أَذْكُرْكُمْ وَاشْكُرُوا لِي وَلَا تَكْفُرُونِ ﴾" to "سورة البقرة - آية ١٥٢"
    )

    val defaultHabits: List<Triple<String, Int, Int>> = listOf(
        Triple("أذكار الصباح", 7, 0),
        Triple("ورد القرآن الكريم اليومي", 6, 30),
        Triple("صلاة الضحى", 9, 0),
        Triple("أذكار المساء", 17, 30),
        Triple("الوتر وقراءة الملك قبل النوم", 22, 0)
    )
}
