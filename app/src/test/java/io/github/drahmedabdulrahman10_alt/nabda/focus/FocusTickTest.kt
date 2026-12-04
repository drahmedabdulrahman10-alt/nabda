package io.github.drahmedabdulrahman10_alt.nabda.focus

import io.github.drahmedabdulrahman10_alt.nabda.util.formatCountdown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class FocusTickTest {

    @Test
    fun waitsUntilTheShownSecondChanges() {
        assertEquals(501L, nextSecondDelay(1_500_500L))
        assertEquals(1L, nextSecondDelay(60_000L))
        assertEquals(2L, nextSecondDelay(60_001L))
        assertEquals(1000L, nextSecondDelay(59_999L))
    }

    @Test
    fun theClockChangesAfterEachWaitAndNotBefore() {
        for (left in listOf(1_500_000L, 61_234L, 60_001L, 59_999L, 1_001L, 1_000L)) {
            val wait = nextSecondDelay(left)
            assertEquals(formatCountdown(left), formatCountdown(left - wait + 1))
            assertNotEquals(formatCountdown(left), formatCountdown(left - wait))
        }
    }
}
