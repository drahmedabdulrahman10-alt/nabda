package io.github.drahmedabdulrahman10_alt.nabda.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ArabicCountTest {

    @Test
    fun followsArabicNumberRules() {
        assertEquals("مهمة واحدة", tasksLabel(1))
        assertEquals("مهمتين", tasksLabel(2))
        assertEquals("3 مهام", tasksLabel(3))
        assertEquals("10 مهام", tasksLabel(10))
        assertEquals("11 مهمة", tasksLabel(11))
        assertEquals("15 دقيقة", minutesLabel(15))
        assertEquals("5 دقائق", minutesLabel(5))
    }

    @Test
    fun clockIsTwelveHourWithLatinDigits() {
        assertEquals("12:00 ص", formatClock(0))
        assertEquals("7:05 ص", formatClock(7 * 60 + 5))
        assertEquals("12:30 م", formatClock(12, 30))
        assertEquals("11:59 م", formatClock(1439))
        assertEquals("4:05", formatCountdown(245_000))
    }
}
