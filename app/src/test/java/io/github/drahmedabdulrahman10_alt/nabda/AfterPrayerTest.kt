package io.github.drahmedabdulrahman10_alt.nabda

import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.util.AFTER_PRAYER_MINUTES
import io.github.drahmedabdulrahman10_alt.nabda.util.DayPairPrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.FALLBACK_PRAYER_LAT
import io.github.drahmedabdulrahman10_alt.nabda.util.FALLBACK_PRAYER_LON
import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.afterNextPrayer
import io.github.drahmedabdulrahman10_alt.nabda.util.calculatePrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.fallbackMinuteAfterPrayer
import io.github.drahmedabdulrahman10_alt.nabda.util.minuteAfterPrayer
import io.github.drahmedabdulrahman10_alt.nabda.util.reminderPrayerLabel
import io.github.drahmedabdulrahman10_alt.nabda.util.resolveFixedTaskNextReminder
import io.github.drahmedabdulrahman10_alt.nabda.util.resolveTaskReminderMinute
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun minuteAfterPrayer_addsOffsetAndClampsAtEndOfDay() {
        assertEquals(todayTimes.fajr + AFTER_PRAYER_MINUTES, minuteAfterPrayer(todayTimes, Prayer.FAJR))
        assertEquals(todayTimes.asr + AFTER_PRAYER_MINUTES, minuteAfterPrayer(todayTimes, Prayer.ASR))
        val lateIsha = todayTimes.copy(isha = 23 * 60 + 50)
        assertEquals(1439, minuteAfterPrayer(lateIsha, Prayer.ISHA))
    }

    @Test
    fun reminderPrayerLabel_formatsEveryPrayerInArabic() {
        assertEquals("بعد الفجر", reminderPrayerLabel(Prayer.FAJR))
        assertEquals("بعد الظهر", reminderPrayerLabel(Prayer.DHUHR))
        assertEquals("بعد العصر", reminderPrayerLabel(Prayer.ASR))
        assertEquals("بعد المغرب", reminderPrayerLabel(Prayer.MAGHRIB))
        assertEquals("بعد العشاء", reminderPrayerLabel(Prayer.ISHA))
        assertEquals("بعد العصر", reminderPrayerLabel("ASR"))
        assertNull(reminderPrayerLabel(null))
        assertNull(reminderPrayerLabel("UNKNOWN"))
    }

    @Test
    fun fallbackMinuteAfterPrayer_usesCairoWhenLocationIsMissing() {
        val tz = TimeZone.getTimeZone("Africa/Cairo")
        val noLocation = UserSettings(prayerLat = null, prayerLon = null)
        val expected = minuteAfterPrayer(
            calculatePrayerTimes(today, FALLBACK_PRAYER_LAT, FALLBACK_PRAYER_LON, tz),
            Prayer.MAGHRIB
        )
        assertEquals(expected, fallbackMinuteAfterPrayer(Prayer.MAGHRIB, noLocation, today, tz))
    }

    @Test
    fun resolveTaskReminderMinute_usesLocationWhenSetElseFallback() {
        val tz = TimeZone.getTimeZone("Africa/Cairo")
        val withLocation = UserSettings(prayerLat = 21.4225, prayerLon = 39.8262)
        val expectedMakkah = minuteAfterPrayer(
            calculatePrayerTimes(today, 21.4225, 39.8262, tz),
            Prayer.ASR
        )
        assertEquals(
            expectedMakkah,
            resolveTaskReminderMinute("ASR", 900, today, withLocation, tz)
        )

        val withoutLocation = UserSettings(prayerLat = null, prayerLon = null)
        assertEquals(900, resolveTaskReminderMinute("ASR", 900, today, withoutLocation, tz))
        assertEquals(900, resolveTaskReminderMinute(null, 900, today, withLocation, tz))
    }

    @Test
    fun resolveFixedTaskNextReminder_picksTodayIfAheadElseTomorrow() {
        val beforeFajrReminder = epochMillis(today, 5, 0)
        assertEquals(
            (todayTimes.fajr + AFTER_PRAYER_MINUTES) to false,
            resolveFixedTaskNextReminder("FAJR", 6, 0, pair, beforeFajrReminder, firedToday = false)
        )

        val afterFajrReminder = epochMillis(today, 5, 15)
        assertEquals(
            (tomorrowTimes.fajr + AFTER_PRAYER_MINUTES) to true,
            resolveFixedTaskNextReminder("FAJR", 6, 0, pair, afterFajrReminder, firedToday = false)
        )

        // Already fired today forces tomorrow even if clock is earlier.
        assertEquals(
            (tomorrowTimes.fajr + AFTER_PRAYER_MINUTES) to true,
            resolveFixedTaskNextReminder("FAJR", 6, 0, pair, beforeFajrReminder, firedToday = true)
        )

        // Without location (pair == null), falls back to the stored hour/minute.
        assertEquals(
            (6 * 60 + 30) to false,
            resolveFixedTaskNextReminder("FAJR", 6, 30, null, beforeFajrReminder, firedToday = false)
        )
    }
}
