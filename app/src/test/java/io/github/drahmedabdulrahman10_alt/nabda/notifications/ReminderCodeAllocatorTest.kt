package io.github.drahmedabdulrahman10_alt.nabda.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

class ReminderCodeAllocatorTest {

    @Test
    fun reconcile_allocatesSmallestFreeIndicesDeterministically() {
        val map = ReminderCodeAllocator.reconcile(emptyMap(), setOf("t_b", "t_a", "t_c"))
        assertEquals(mapOf("t_a" to 0, "t_b" to 1, "t_c" to 2), map)
    }

    @Test
    fun reconcile_keepsExistingIndicesAndReusesReleasedGaps() {
        val existing = mapOf("t_a" to 0, "t_b" to 1, "t_c" to 2)
        val updated = ReminderCodeAllocator.reconcile(existing, setOf("t_b", "t_d", "t_e"))

        assertEquals(1, updated["t_b"])
        assertEquals(0, updated["t_d"])
        assertEquals(2, updated["t_e"])
        assertEquals(3, updated.size)
    }

    @Test
    fun reconcile_givesHashCollidingIdsDistinctIndices() {
        // "Aa" and "BB" have the exact same String.hashCode() (2112).
        assertEquals("Aa".hashCode(), "BB".hashCode())
        val map = ReminderCodeAllocator.reconcile(emptyMap(), setOf("Aa", "BB"))
        assertNotEquals(map["Aa"], map["BB"])
        assertEquals(setOf(0, 1), map.values.toSet())
    }

    @Test
    fun reconcile_repairsInvalidOrDuplicateStoredIndices() {
        val corrupted = linkedMapOf("t_a" to 0, "t_b" to 0, "t_c" to -5)
        val repaired = ReminderCodeAllocator.reconcile(corrupted, setOf("t_a", "t_b", "t_c"))

        assertEquals(0, repaired["t_a"])
        assertEquals(setOf(0, 1, 2), repaired.values.toSet())
    }

    @Test
    fun allocate_reusesExistingIndexAndFillsLowestGapForNewId() {
        val existing = mapOf("t_a" to 0, "t_c" to 2)
        val (sameIndex, sameMap) = ReminderCodeAllocator.allocate(existing, "t_a")
        assertEquals(0, sameIndex)
        assertSame(existing, sameMap)

        val (newIndex, updated) = ReminderCodeAllocator.allocate(existing, "t_b")
        assertEquals(1, newIndex)
        assertEquals(mapOf("t_a" to 0, "t_c" to 2, "t_b" to 1), updated)
    }

    @Test
    fun parseAndEncode_roundTripsAndHandlesBrokenInput() {
        val original = mapOf("task-1" to 0, "task:2/a" to 4)
        assertEquals(original, ReminderCodeAllocator.parse(ReminderCodeAllocator.encode(original)))
        assertEquals(emptyMap<String, Int>(), ReminderCodeAllocator.parse(null))
        assertEquals(emptyMap<String, Int>(), ReminderCodeAllocator.parse(""))
        assertEquals(emptyMap<String, Int>(), ReminderCodeAllocator.parse("{broken"))
        assertEquals(
            mapOf("good" to 3),
            ReminderCodeAllocator.parse("""{"good":3,"neg":-1,"bad":"nope"}""")
        )
    }
}
