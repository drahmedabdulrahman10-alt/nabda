package io.github.drahmedabdulrahman10_alt.nabda.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class BackupJsonTest {

    private fun sample() = BackupData(
        formatVersion = BackupJson.FORMAT_VERSION,
        dbVersion = 5,
        createdAt = 1_796_368_320_000L,
        tables = mapOf(
            "tasks" to listOf(
                mapOf(
                    "id" to "t_1",
                    "title" to "مراجعة «الفصل الأول» — قبل الظهر",
                    "done" to 0L,
                    "moved_from" to null,
                    "remind_minute" to 540L,
                    "created_at" to Long.MAX_VALUE - 7,
                    "ord" to 9_007_199_254_740_993L
                ),
                mapOf("id" to "t_2", "title" to "123", "done" to 1L, "moved_from" to "dy_local_20261203")
            ),
            "quotes" to listOf(mapOf("id" to "q", "text" to "الصبر مفتاح الفرج", "author" to null, "created_at" to 1L)),
            "goals" to emptyList(),
            "kv" to listOf(mapOf("k" to "settings", "v" to "{\"themeMode\":\"DARK\"}"))
        )
    )

    @Test
    fun roundTrip_keepsValuesAndTypes() {
        val original = sample()
        val back = BackupJson.fromJson(BackupJson.toJson(original))

        assertEquals(original, back)
        val task = back.tables.getValue("tasks")[0]
        assertNull(task["moved_from"])
        assertTrue(task.containsKey("moved_from"))
        assertTrue(task["done"] is Long)
        assertEquals(Long.MAX_VALUE - 7, task["created_at"])
        assertEquals(9_007_199_254_740_993L, task["ord"])
        // Text that looks like a number stays text.
        assertEquals("123", back.tables.getValue("tasks")[1]["title"])
        assertNull(back.tables.getValue("quotes")[0]["author"])
        assertEquals(emptyList<Map<String, Any?>>(), back.tables.getValue("goals"))
    }

    @Test
    fun roundTrip_keepsFractions() {
        val data = sample().copy(tables = mapOf("t" to listOf(mapOf("x" to 2.5, "n" to -3L))))
        val back = BackupJson.fromJson(BackupJson.toJson(data))
        assertEquals(2.5, back.tables.getValue("t")[0]["x"])
        assertEquals(-3L, back.tables.getValue("t")[0]["n"])
    }

    @Test
    fun json_hasHeader() {
        val json = org.json.JSONObject(BackupJson.toJson(sample()))
        assertEquals("nabda", json.getString("app"))
        assertEquals(1, json.getInt("format"))
        assertEquals(5, json.getInt("dbVersion"))
        assertEquals(1_796_368_320_000L, json.getLong("createdAt"))
    }

    @Test
    fun fromJson_rejectsForeignFiles() {
        expectRejected("{\"app\":\"other\",\"format\":1,\"tables\":{}}")
        expectRejected("{\"format\":1,\"tables\":{}}")
        expectRejected("[1,2,3]")
        expectRejected("not json at all")
        expectRejected("{\"app\":\"nabda\",\"format\":1}")
        expectRejected("{\"app\":\"nabda\",\"format\":1,\"tables\":{\"tasks\":5}}")
    }

    @Test
    fun fromJson_rejectsNewerFormat() {
        expectRejected("{\"app\":\"nabda\",\"format\":${BackupJson.FORMAT_VERSION + 1},\"dbVersion\":9,\"tables\":{}}")
    }

    @Test
    fun summary_countsRows() {
        val row = mapOf<String, Any?>("id" to "x")
        val data = sample().copy(
            tables = mapOf(
                "tasks" to List(412) { row },
                "fixed_tasks" to List(9) { row },
                "goals" to List(6) { row },
                "contacts" to List(7) { row },
                "quotes" to List(14) { row },
                "fixed_task_completions" to List(30) { row },
                "kv" to listOf(mapOf("k" to "settings", "v" to "{}"))
            )
        )
        val s = BackupJson.summary(data)
        assertEquals(BackupSummary(412, 9, 6, 7, 14, hasSettings = true), s)
        assertEquals("412 مهمة · 9 مهام يومية · 6 أهداف · 7 أقارب · 14 حكمة · الإعدادات", BackupJson.summaryLine(s))
    }

    @Test
    fun summary_withoutSettingsOrRows() {
        val s = BackupJson.summary(sample().copy(tables = mapOf("kv" to listOf(mapOf("k" to "other", "v" to "1")))))
        assertFalse(s.hasSettings)
        assertEquals(0, s.tasks)
        assertEquals("ولا حاجة", BackupJson.summaryLine(s))
    }

    private fun expectRejected(text: String) {
        try {
            BackupJson.fromJson(text)
            fail("Expected rejection of: $text")
        } catch (expected: IllegalArgumentException) {
            // ok
        }
    }
}
