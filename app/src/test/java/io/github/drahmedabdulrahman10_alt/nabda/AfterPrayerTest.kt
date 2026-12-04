package io.github.drahmedabdulrahman10_alt.nabda

import io.github.drahmedabdulrahman10_alt.nabda.util.AFTER_PRAYER_MINUTES
import io.github.drahmedabdulrahman10_alt.nabda.util.DayPairPrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.afterNextPrayer
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class AfterPrayerTest {

    private val zoneId = ZoneId.of("Africa/Cairo")
    private val today = LocalDate.of(2026, 11, 24)
    private val tomorrow = today.plusDays(1)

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

    private val pair = DayPairPrayerTimes(
        today = today,
        tomorrow = tomorrow,
        todayTimes = todayTimes,
        tomorrowTimes = tomorrowTimes,
        zoneId = zoneId
    )

    private fun epochMillis(date: LocalDate, hour: Int, minute: Int): Long =
        ZonedDateTime.of(date.year, date.monthValue, date.dayOfMonth, hour, minute, 0, 0, zoneId)
            .toInstant()
            .toEpochMilli()

    @Test
    fun beforeFajr_returnsTodayFajrPlusAfterPrayerMinutes() {
        val (prayer, triggerAt) = afterNextPrayer(
            nowMillis = epochMillis(today, 4, 10),
            pair = pair,
            zoneId = zoneId
        )

        assertEquals(Prayer.FAJR, prayer)
        assertEquals(epochMillis(today, 4, 51) + AFTER_PRAYER_MINUTES * 60_000L, triggerAt)
    }

    @Test
    fun betweenDhuhrAndAsr_returnsTodayAsrPlusAfterPrayerMinutes() {
        val (prayer, triggerAt) = afterNextPrayer(
            nowMillis = epochMillis(today, 13, 18),
            pair = pair,
            zoneId = zoneId
        )

        assertEquals(Prayer.ASR, prayer)
        assertEquals(epochMillis(today, 14, 41) + AFTER_PRAYER_MINUTES * 60_000L, triggerAt)
    }

    @Test
    fun afterIsha_returnsTomorrowFajrPlusAfterPrayerMinutes() {
        val (prayer, triggerAt) = afterNextPrayer(
            nowMillis = epochMillis(today, 21, 15),
            pair = pair,
            zoneId = zoneId
        )

        assertEquals(Prayer.FAJR, prayer)
        assertEquals(epochMillis(tomorrow, 4, 52) + AFTER_PRAYER_MINUTES * 60_000L, triggerAt)
    }
}
