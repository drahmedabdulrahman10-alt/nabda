package io.github.drahmedabdulrahman10_alt.nabda.data.local

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import org.json.JSONObject

/** Every table the app owns, in the order they are written to a backup. */
val BACKUP_TABLES = listOf(
    "tasks",
    "fixed_tasks",
    "fixed_task_completions",
    "contacts",
    "contact_completions",
    "quotes",
    "goals",
    "week_reflections",
    "kv"
)

private const val SETTINGS_KEY = "settings"

// Encrypted with this phone's Keystore key, so they are useless elsewhere and must not leave the device.
private val SECRET_FIELDS = listOf("geminiApiKey", "openRouterApiKey")

/** Reads every row of every table, column by column, keeping SQLite's own value types. */
fun dumpAll(db: SQLiteDatabase): Map<String, List<Map<String, Any?>>> =
    BACKUP_TABLES.associateWith { table -> dumpTable(db, table) }

private fun dumpTable(db: SQLiteDatabase, table: String): List<Map<String, Any?>> =
    db.rawQuery("SELECT * FROM $table", null).use { c ->
        val names = c.columnNames
        val rows = ArrayList<Map<String, Any?>>(c.count)
        while (c.moveToNext()) {
            val row = LinkedHashMap<String, Any?>(names.size)
            for (i in names.indices) {
                row[names[i]] = when (c.getType(i)) {
                    Cursor.FIELD_TYPE_NULL -> null
                    Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                    Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                    Cursor.FIELD_TYPE_STRING -> c.getString(i)
                    else -> null // no table of ours stores blobs
                }
            }
            if (table == "kv" && row["k"] == SETTINGS_KEY) {
                row["v"] = settingsWithSecrets(row["v"] as? String, emptyMap())
            }
            rows += row
        }
        rows
    }

/**
 * Swaps the whole database for [tables] in one transaction, so a bad backup leaves the current
 * data untouched. Columns this build doesn't have are dropped, missing ones take their defaults,
 * and this phone's AI keys are carried over into the restored settings.
 */
fun replaceAll(db: SQLiteDatabase, tables: Map<String, List<Map<String, Any?>>>) {
    db.beginTransaction()
    try {
        val keptSecrets = currentSecrets(db)
        for (table in BACKUP_TABLES) db.delete(table, null, null)
        var settingsWritten = false
        for (table in BACKUP_TABLES) {
            val rows = tables[table] ?: continue
            val columns = columnsOf(db, table)
            for (row in rows) {
                val values = ContentValues()
                for ((name, value) in row) {
                    val column = columns[name.lowercase()] ?: continue
                    when (value) {
                        null -> values.putNull(column)
                        is Long -> values.put(column, value)
                        is Int -> values.put(column, value.toLong())
                        is Double -> values.put(column, value)
                        is Boolean -> values.put(column, if (value) 1L else 0L)
                        else -> values.put(column, value.toString())
                    }
                }
                if (table == "kv" && values.getAsString("k") == SETTINGS_KEY) {
                    values.put("v", settingsWithSecrets(values.getAsString("v"), keptSecrets))
                    settingsWritten = true
                }
                if (values.size() > 0) {
                    db.insertWithOnConflict(table, null, values, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }
        }
        // A backup without settings still must not wipe the keys typed on this phone.
        if (!settingsWritten && keptSecrets.values.any { it.isNotEmpty() }) {
            db.insertWithOnConflict(
                "kv",
                null,
                ContentValues().apply {
                    put("k", SETTINGS_KEY)
                    put("v", settingsWithSecrets(null, keptSecrets))
                },
                SQLiteDatabase.CONFLICT_REPLACE
            )
        }
        db.setTransactionSuccessful()
    } finally {
        db.endTransaction()
    }
}

/** Lower-case name → real name for each column of [table]. */
private fun columnsOf(db: SQLiteDatabase, table: String): Map<String, String> =
    db.rawQuery("PRAGMA table_info($table)", null).use { c ->
        val nameIndex = c.getColumnIndexOrThrow("name")
        val out = HashMap<String, String>()
        while (c.moveToNext()) {
            val name = c.getString(nameIndex)
            out[name.lowercase()] = name
        }
        out
    }

/** The stored (encrypted) AI keys of this phone, as they are in the settings JSON. */
private fun currentSecrets(db: SQLiteDatabase): Map<String, String> {
    val raw = db.rawQuery("SELECT v FROM kv WHERE k = ?", arrayOf(SETTINGS_KEY)).use { c ->
        if (c.moveToFirst() && !c.isNull(0)) c.getString(0) else null
    } ?: return emptyMap()
    val o = try {
        JSONObject(raw)
    } catch (e: Exception) {
        return emptyMap()
    }
    return SECRET_FIELDS.associateWith { o.optString(it, "") }
}

/** [raw] settings JSON with each secret set to the value in [secrets] (blank when absent). */
private fun settingsWithSecrets(raw: String?, secrets: Map<String, String>): String {
    val o = try {
        JSONObject(raw ?: "{}")
    } catch (e: Exception) {
        // Unreadable settings fall back to defaults when loaded; never pass the raw text on.
        JSONObject()
    }
    for (field in SECRET_FIELDS) o.put(field, secrets[field].orEmpty())
    return o.toString()
}
