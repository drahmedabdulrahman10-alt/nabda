package io.github.drahmedabdulrahman10_alt.nabda.notifications

import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerTimes
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerStatusNotificationTest {

    private val zoneId = ZoneId.of("Africa/Cairo")

    private val todayTimes = PrayerTimes(
        fajr = 4 * 60 + 51,
        sunrise = 6 * 60 + 20,
        dhuhr = 11 * 60 + 42,
        asr = 14 * 60 + 41,
        maghrib = 16 * 60 + 58,
        isha = 18 * 60 + 18
    )

    private val tomorrowTimes = PrayerTimes(
        fajr = 4 * 60 + 52,
        sunrise = 6 * 60 + 21,
        dhuhr = 11 * 60 + 42,
        asr = 14 * 60 + 41,
        maghrib = 16 * 60 + 57,
        isha = 18 * 60 + 18
    )

    @Test
    fun beforeFajr_nextIsTodayFajrAndNoCellsPassed() {
        val state = resolveNextPrayerState(
            now = LocalDateTime.of(2026, 11, 24, 4, 10),
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            zoneId = zoneId
        )

        assertEquals(Prayer.FAJR, state.nextPrayer)
        assertFalse(state.isTomorrow)
        assertEquals(todayTimes.fajr, state.nextMinuteOfDay)
        assertEquals(
            ZonedDateTime.of(2026, 11, 24, 4, 51, 0, 0, zoneId).toInstant().toEpochMilli(),
            state.nextPrayerEpochMillis
        )
        assertEquals(listOf(false, false, false, false, false, false), state.cells.map { it.isPassed })
        assertEquals(listOf(true, false, false, false, false, false), state.cells.map { it.isNext })
    }

    @Test
    fun betweenFajrAndSunrise_skipsSunriseAndPicksDhuhr() {
        val state = resolveNextPrayerState(
            now = LocalDateTime.of(2026, 11, 24, 5, 30),
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            zoneId = zoneId
        )

        assertEquals(Prayer.DHUHR, state.nextPrayer)
        assertEquals(listOf(true, false, false, false, false, false), state.cells.map { it.isPassed })
        assertEquals(listOf(false, false, true, false, false, false), state.cells.map { it.isNext })
    }

    @Test
    fun betweenDhuhrAndAsr_nextIsAsrAndEarlierThreePassed() {
        val state = resolveNextPrayerState(
            now = LocalDateTime.of(2026, 11, 24, 13, 18),
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            zoneId = zoneId
        )

        assertEquals(Prayer.ASR, state.nextPrayer)
        assertFalse(state.isTomorrow)
        assertEquals(
            ZonedDateTime.of(2026, 11, 24, 14, 41, 0, 0, zoneId).toInstant().toEpochMilli(),
            state.nextPrayerEpochMillis
        )
        assertEquals(listOf(true, true, true, false, false, false), state.cells.map { it.isPassed })
        assertEquals(listOf(false, false, false, true, false, false), state.cells.map { it.isNext })
    }

    @Test
    fun exactlyAtAsrMinute_asrIsPassedAndNextIsMaghrib() {
        val state = resolveNextPrayerState(
            now = LocalDateTime.of(2026, 11, 24, 14, 41),
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            zoneId = zoneId
        )

        assertEquals(Prayer.MAGHRIB, state.nextPrayer)
        assertFalse(state.isTomorrow)
        assertEquals(
            ZonedDateTime.of(2026, 11, 24, 16, 58, 0, 0, zoneId).toInstant().toEpochMilli(),
            state.nextPrayerEpochMillis
        )
        assertEquals(listOf(true, true, true, true, false, false), state.cells.map { it.isPassed })
        assertEquals(listOf(false, false, false, false, true, false), state.cells.map { it.isNext })
    }

    @Test
    fun afterIsha_nextIsTomorrowFajrWithTomorrowCellsAndNonePassed() {
        val state = resolveNextPrayerState(
            now = LocalDateTime.of(2026, 11, 24, 21, 15),
            todayTimes = todayTimes,
            tomorrowTimes = tomorrowTimes,
            zoneId = zoneId
        )

        assertEquals(Prayer.FAJR, state.nextPrayer)
        assertTrue(state.isTomorrow)
        assertEquals(tomorrowTimes.fajr, state.nextMinuteOfDay)
        assertEquals(
            ZonedDateTime.of(2026, 11, 25, 4, 52, 0, 0, zoneId).toInstant().toEpochMilli(),
            state.nextPrayerEpochMillis
        )
        assertEquals(
            listOf(
                tomorrowTimes.fajr,
                tomorrowTimes.sunrise,
                tomorrowTimes.dhuhr,
                tomorrowTimes.asr,
                tomorrowTimes.maghrib,
                tomorrowTimes.isha
            ),
            state.cells.map { it.minuteOfDay }
        )
        assertEquals(listOf(false, false, false, false, false, false), state.cells.map { it.isPassed })
        assertEquals(listOf(true, false, false, false, false, false), state.cells.map { it.isNext })
    }
}
