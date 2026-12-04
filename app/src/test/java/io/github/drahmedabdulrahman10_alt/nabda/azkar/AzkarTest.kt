package io.github.drahmedabdulrahman10_alt.nabda.azkar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AzkarTest {

    @Test
    fun listsFollowTheBook() {
        assertEquals(25, AzkarData.morning.size)
        assertEquals(23, AzkarData.evening.size)
        for (list in listOf(AzkarData.morning, AzkarData.evening)) {
            assertEquals(list.size, list.map { it.key }.toSet().size)
            assertTrue(list.all { it.count >= 1 && it.text.isNotBlank() && it.title.isNotBlank() && it.note.isNotBlank() })
        }
        assertEquals(listOf("kursi", "ikhlas", "falaq", "nas"), AzkarData.morning.take(4).map { it.key })
        // Said in the morning only / in the evening only.
        assertTrue(AzkarData.morning.none { it.key == "kalimat" })
        assertTrue(AzkarData.evening.none { it.key in setOf("tahlil100", "adada", "ilman") })
        // Counts from حصن المسلم.
        val counts = AzkarData.morning.associate { it.key to it.count }
        assertEquals(7, counts["hasbi"])
        assertEquals(4, counts["ushhiduk"])
        assertEquals(100, counts["subhan100"])
        assertEquals(10, counts["salah"])
    }

    @Test
    fun eveningUsesEveningWords() {
        val morning = AzkarData.morning.first { it.key == "mulk" }.text
        val evening = AzkarData.evening.first { it.key == "mulk" }.text
        assertTrue(morning.startsWith("أَصْبَحْنَا"))
        assertTrue(evening.startsWith("أَمْسَيْنَا"))
        assertTrue(AzkarData.evening.none { it.text.contains("أَصْبَحْتُ") })
    }

    @Test
    fun countingGoesCardByCardAndStopsAtTheCount() {
        val list = AzkarData.morning
        val counts = mutableMapOf<String, Int>()
        assertEquals(0, AzkarCounting.currentIndex(list, counts))
        // Tapping past a card's count stays at the count.
        repeat(5) { counts["kursi"] = AzkarCounting.tap(list[0], counts) }
        assertEquals(1, counts["kursi"])
        assertEquals(1, AzkarCounting.doneCount(list, counts))
        assertEquals(1, AzkarCounting.currentIndex(list, counts))
        list.forEach { counts[it.key] = it.count }
        assertEquals(list.size, AzkarCounting.doneCount(list, counts))
        assertEquals(-1, AzkarCounting.currentIndex(list, counts))
    }

    @Test
    fun kindsMatchTheirDailyTasksByName() {
        assertEquals(AzkarKind.MORNING, AzkarKind.forTaskTitle(" أذكار الصباح "))
        assertEquals(AzkarKind.EVENING, AzkarKind.forTaskTitle("أذكار المساء"))
        assertNull(AzkarKind.forTaskTitle("ورد القرآن"))
        assertEquals(AzkarKind.MORNING, AzkarKind.forHour(5))
        assertEquals(AzkarKind.EVENING, AzkarKind.forHour(17))
        assertEquals(AzkarKind.EVENING, AzkarKind.fromId("evening"))
    }
}
