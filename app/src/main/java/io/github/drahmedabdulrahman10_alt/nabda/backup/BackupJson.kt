package io.github.drahmedabdulrahman10_alt.nabda.backup

import io.github.drahmedabdulrahman10_alt.nabda.util.countLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.goalsLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.tasksLabel
import java.math.BigDecimal
import java.math.BigInteger
import org.json.JSONArray
import org.json.JSONObject

/**
 * Everything in the database at one moment. Each table is a list of rows; a row maps a column
 * name to null, a Long, a Double or a String, exactly as SQLite stored it.
 */
data class BackupData(
    val formatVersion: Int,
    val dbVersion: Int,
    val createdAt: Long,
    val tables: Map<String, List<Map<String, Any?>>>
)

/** What a backup holds, shown before restoring it. */
data class BackupSummary(
    val tasks: Int,
    val fixedTasks: Int,
    val goals: Int,
    val contacts: Int,
    val quotes: Int,
    val hasSettings: Boolean
)

/** The backup file: one JSON object, so it can be read (and checked) on any device. */
object BackupJson {

    /** Bump when the file layout changes in a way older builds cannot read. */
    const val FORMAT_VERSION = 1

    private const val APP_ID = "nabda"

    fun toJson(data: BackupData): String {
        val tables = JSONObject()
        for ((table, rows) in data.tables) {
            val array = JSONArray()
            for (row in rows) {
                val obj = JSONObject()
                for ((column, value) in row) obj.put(column, toJsonValue(value))
                array.put(obj)
            }
            tables.put(table, array)
        }
        return JSONObject().apply {
            put("app", APP_ID)
            put("format", data.formatVersion)
            put("dbVersion", data.dbVersion)
            put("createdAt", data.createdAt)
            put("tables", tables)
        }.toString()
    }

    /** Throws [IllegalArgumentException] when [text] is not a Nabda backup this build can read. */
    fun fromJson(text: String): BackupData {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("Not a JSON object", e)
        }
        require(root.optString("app") == APP_ID) { "Not a Nabda backup" }
        val format = root.optInt("format", 0)
        require(format in 1..FORMAT_VERSION) { "Unsupported backup format $format" }
        val tablesObj = root.optJSONObject("tables") ?: throw IllegalArgumentException("Backup has no tables")
        try {
            val tables = LinkedHashMap<String, List<Map<String, Any?>>>()
            for (table in tablesObj.keys()) {
                val array = tablesObj.getJSONArray(table)
                tables[table] = List(array.length()) { index ->
                    val obj = array.getJSONObject(index)
                    val row = LinkedHashMap<String, Any?>()
                    for (column in obj.keys()) row[column] = fromJsonValue(obj.get(column))
                    row
                }
            }
            return BackupData(
                formatVersion = format,
                dbVersion = root.optInt("dbVersion", 0),
                createdAt = root.optLong("createdAt", 0L),
                tables = tables
            )
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (e: Exception) {
            // org.json reports a malformed table as JSONException; callers only need one error type.
            throw IllegalArgumentException("Malformed backup tables", e)
        }
    }

    fun summary(data: BackupData): BackupSummary = BackupSummary(
        tasks = data.tables["tasks"]?.size ?: 0,
        fixedTasks = data.tables["fixed_tasks"]?.size ?: 0,
        goals = data.tables["goals"]?.size ?: 0,
        contacts = data.tables["contacts"]?.size ?: 0,
        quotes = data.tables["quotes"]?.size ?: 0,
        hasSettings = data.tables["kv"].orEmpty().any { it["k"] == SETTINGS_KEY }
    )

    /** "412 مهمة · 9 مهام يومية · 6 أهداف · 7 أقارب · 14 حكمة · الإعدادات"; empty parts are left out. */
    fun summaryLine(s: BackupSummary): String {
        val parts = buildList {
            if (s.tasks > 0) add(tasksLabel(s.tasks))
            if (s.fixedTasks > 0) add(countLabel(s.fixedTasks, "مهمة يومية واحدة", "مهمتين يوميتين", "مهام يومية", "مهمة يومية"))
            if (s.goals > 0) add(goalsLabel(s.goals))
            if (s.contacts > 0) add(countLabel(s.contacts, "قريب واحد", "قريبين", "أقارب", "قريبًا"))
            if (s.quotes > 0) add(countLabel(s.quotes, "حكمة واحدة", "حكمتين", "حكم", "حكمة"))
            if (s.hasSettings) add("الإعدادات")
        }
        return if (parts.isEmpty()) "ولا حاجة" else parts.joinToString(" · ")
    }

    /** The kv key that holds the settings JSON (same as the repository's). */
    internal const val SETTINGS_KEY = "settings"

    private fun toJsonValue(value: Any?): Any = when (value) {
        null -> JSONObject.NULL
        is String -> value
        is Long -> value
        is Int -> value.toLong()
        is Short -> value.toLong()
        is Byte -> value.toLong()
        is Boolean -> if (value) 1L else 0L
        // JSON has no NaN or infinity; SQLite REAL columns of ours never hold them anyway.
        is Double -> if (value.isFinite()) value else JSONObject.NULL
        is Float -> if (value.isFinite()) value.toDouble() else JSONObject.NULL
        else -> value.toString()
    }

    // org.json hands back Integer for small whole numbers and, depending on the platform, Double
    // or BigDecimal for fractions; the database only knows Long and Double.
    private fun fromJsonValue(value: Any?): Any? = when (value) {
        null, JSONObject.NULL -> null
        is String -> value
        is Int -> value.toLong()
        is Long -> value
        is Short -> value.toLong()
        is Byte -> value.toLong()
        is BigInteger -> value.toLong()
        is BigDecimal -> value.toDouble()
        is Double -> value
        is Float -> value.toDouble()
        is Boolean -> if (value) 1L else 0L
        else -> value.toString()
    }
}
