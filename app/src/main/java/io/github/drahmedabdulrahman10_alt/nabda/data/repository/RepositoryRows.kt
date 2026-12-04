package io.github.drahmedabdulrahman10_alt.nabda.data.repository

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Contact
import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.data.model.Goal
import io.github.drahmedabdulrahman10_alt.nabda.data.model.GoalMilestone
import org.json.JSONArray
import org.json.JSONObject

// How each record is written to and read from its SQLite row.

internal fun DailyTask.toValues() = ContentValues().apply {
    put("id", id)
    put("day_id", dayId)
    put("title", title)
    put("priority", priority)
    put("done", if (isCompleted) 1 else 0)
    put("moved_from", movedFromDayId)
    put("created_at", createdAt?.millis ?: System.currentTimeMillis())
    put("updated_at", updatedAt?.millis ?: System.currentTimeMillis())
    put("remind_minute", reminderMinuteOfDay)
    put("ord", if (order != 0L) order else createdAt?.millis ?: System.currentTimeMillis())
    put("goal_id", goalId)
    put("milestone_id", milestoneId)
    put("pomo_planned", pomodoroPlanned.coerceIn(0, 20))
    put("pomo_done", pomodoroDone.coerceIn(0, 99))
    put("remind_prayer", reminderPrayer)
}

internal fun FixedTask.toValues() = ContentValues().apply {
    put("id", id)
    put("title", title.trim().take(200))
    put("ord", order.coerceIn(0, 10000))
    put("missed_threshold", 5) // No longer used; the column stays so old databases need no change.
    put("active", if (isActive) 1 else 0)
    put("reminder_enabled", if (reminderEnabled) 1 else 0)
    put("reminder_hour", reminderHour.coerceIn(0, 23))
    put("reminder_minute", reminderMinute.coerceIn(0, 59))
    put("start_date", startDate?.millis ?: System.currentTimeMillis())
    put("created_at", createdAt?.millis ?: System.currentTimeMillis())
    put("week_days", (weekDays and FixedTask.EVERY_DAY).takeIf { it != 0 } ?: FixedTask.EVERY_DAY)
    put("remind_prayer", reminderPrayer)
}

internal fun Contact.toValues() = ContentValues().apply {
    put("id", id)
    put("name", name.trim().take(150))
    put("phone", phone.trim().take(40))
    put("active", if (isActive) 1 else 0)
    put("pinned", if (isPinned) 1 else 0)
    put("last_suggested", lastSuggested?.millis)
    put("created_at", createdAt?.millis ?: System.currentTimeMillis())
}

internal fun Goal.toValues() = ContentValues().apply {
    put("id", id)
    put("title", title.trim().take(300))
    put("description", description?.trim()?.take(2000)?.takeIf { it.isNotBlank() })
    put("timeframe", timeframeEnum.name)
    put("period_label", periodLabel.trim().ifBlank { "المرحلة الحالية" }.take(120))
    put("completed", if (effectiveIsCompleted()) 1 else 0)
    put("progress", effectiveProgress())
    put("milestones", milestonesToJson(milestones))
    put("created_at", createdAt?.millis ?: System.currentTimeMillis())
    put("focus_week", focusWeekId)
}

internal fun normalizeMilestones(milestones: List<GoalMilestone>): List<GoalMilestone> =
    milestones.mapIndexed { index, ms ->
        ms.copy(id = ms.id.ifBlank { "ms_${index + 1}" }, title = ms.title.trim().take(200))
    }.filter { it.title.isNotBlank() }.take(50)

internal fun <T> SQLiteDatabase.queryAll(table: String, columns: String, read: (Cursor) -> T): List<T> =
    rawQuery("SELECT $columns FROM $table", null).use { cursor ->
        val out = ArrayList<T>(cursor.count)
        while (cursor.moveToNext()) out += read(cursor)
        out
    }

internal fun Cursor.getStringOrNull(index: Int): String? = if (isNull(index)) null else getString(index)

internal fun milestonesToJson(milestones: List<GoalMilestone>): String {
    val array = JSONArray()
    for (ms in milestones) {
        array.put(
            JSONObject().apply {
                put("id", ms.id)
                put("title", ms.title)
                put("isDone", ms.isDone)
            }
        )
    }
    return array.toString()
}

internal fun milestonesFromJson(raw: String?): List<GoalMilestone> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
        val array = JSONArray(raw)
        List(array.length()) { index ->
            val obj = array.getJSONObject(index)
            GoalMilestone(
                id = obj.optString("id"),
                title = obj.optString("title"),
                isDone = obj.optBoolean("isDone")
            )
        }
    } catch (e: Exception) {
        emptyList()
    }
}
