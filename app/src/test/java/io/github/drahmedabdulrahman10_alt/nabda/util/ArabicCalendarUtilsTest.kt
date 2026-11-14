package io.github.drahmedabdulrahman10_alt.nabda.util

import io.github.drahmedabdulrahman10_alt.nabda.data.model.FixedTask
import io.github.drahmedabdulrahman10_alt.nabda.date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArabicCalendarUtilsTest {

    @Test
    fun weekStartsOnSaturday() {
        // 2026-11-14 is a Saturday and 2026-11-20 a Friday.
        assertEquals(date(2026, 11, 14), ArabicCalendarUtils.getSaturdayOfWeek(date(2026, 11, 14)))
        assertEquals(date(2026, 11, 14), ArabicCalendarUtils.getSaturdayOfWeek(date(2026, 11, 17)))
        assertEquals(date(2026, 11, 14), ArabicCalendarUtils.getSaturdayOfWeek(date(2026, 11, 20)))
        assertEquals(date(2026, 11, 21), ArabicCalendarUtils.getSaturdayOfWeek(date(2026, 11, 21)))
    }

    @Test
    fun weekDayIndex_saturdayIsZero() {
        assertEquals(0, FixedTask.weekDayIndex(date(2026, 11, 14)))
        assertEquals(1, FixedTask.weekDayIndex(date(2026, 11, 15)))
        assertEquals(6, FixedTask.weekDayIndex(date(2026, 11, 20)))
    }

    @Test
    fun dayAndWeekIds() {
        val d = date(2026, 3, 9)
        val id = ArabicCalendarUtils.buildDayId("local", d)
        assertEquals("dy_local_20260309", id)
        assertEquals(d, ArabicCalendarUtils.dateFromDayId(id))
        assertEquals("wk_local_20260307", ArabicCalendarUtils.buildWeekId("local", ArabicCalendarUtils.getSaturdayOfWeek(d)))
    }

    @Test
    fun dateFromDayId_rejectsBadIds() {
        assertNull(ArabicCalendarUtils.dateFromDayId("dy_local_2026"))
        assertNull(ArabicCalendarUtils.dateFromDayId("dy_local_2026ab01"))
    }
}
