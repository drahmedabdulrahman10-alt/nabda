package io.github.drahmedabdulrahman10_alt.nabda.util

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class SalawatScheduleTest {

    @Test
    fun beforeWindow_picksTodayStart() {
        val now = LocalDateTime.of(2026, 11, 22, 6, 15)
        assertEquals(
            LocalDateTime.of(2026, 11, 22, 8, 0),
            nextSalawatSlot(now, startMinute = 8 * 60, endMinute = 22 * 60, intervalMinutes = 30)
        )
    }

    @Test
    fun atExactStart_advancesToNextSlot() {
        val now = LocalDateTime.of(2026, 11, 22, 8, 0)
        assertEquals(
            LocalDateTime.of(2026, 11, 22, 8, 30),
            nextSalawatSlot(now, startMinute = 8 * 60, endMinute = 22 * 60, intervalMinutes = 30)
        )
    }

    @Test
    fun midInterval_alignsToNextSlotFromStart() {
        val now = LocalDateTime.of(2026, 11, 22, 8, 17)
        assertEquals(
            LocalDateTime.of(2026, 11, 22, 8, 30),
            nextSalawatSlot(now, startMinute = 8 * 60, endMinute = 22 * 60, intervalMinutes = 30)
        )
    }

    @Test
    fun beforeEnd_canHitExactEndWhenAligned() {
        val now = LocalDateTime.of(2026, 11, 22, 21, 45)
        assertEquals(
            LocalDateTime.of(2026, 11, 22, 22, 0),
            nextSalawatSlot(now, startMinute = 8 * 60, endMinute = 22 * 60, intervalMinutes = 30)
        )
    }

    @Test
    fun atOrPastEnd_rollsToTomorrowStart() {
        assertEquals(
            LocalDateTime.of(2026, 11, 23, 8, 0),
            nextSalawatSlot(
                LocalDateTime.of(2026, 11, 22, 22, 0),
                startMinute = 8 * 60,
                endMinute = 22 * 60,
                intervalMinutes = 30
            )
        )
        assertEquals(
            LocalDateTime.of(2026, 11, 23, 8, 0),
            nextSalawatSlot(
                LocalDateTime.of(2026, 11, 22, 23, 10),
                startMinute = 8 * 60,
                endMinute = 22 * 60,
                intervalMinutes = 30
            )
        )
    }

    @Test
    fun customIntervalNotDividingWindow_skipsPastEndToTomorrow() {
        // Window 08:00..09:00 with interval 45 -> slots are 08:00, 08:45
        assertEquals(
            LocalDateTime.of(2026, 11, 22, 8, 45),
            nextSalawatSlot(
                LocalDateTime.of(2026, 11, 22, 8, 10),
                startMinute = 8 * 60,
                endMinute = 9 * 60,
                intervalMinutes = 45
            )
        )
        assertEquals(
            LocalDateTime.of(2026, 11, 23, 8, 0),
            nextSalawatSlot(
                LocalDateTime.of(2026, 11, 22, 8, 45),
                startMinute = 8 * 60,
                endMinute = 9 * 60,
                intervalMinutes = 45
            )
        )
    }
}
