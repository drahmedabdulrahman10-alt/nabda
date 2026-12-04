package io.github.drahmedabdulrahman10_alt.nabda.widget

import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.util.calculateDayPairPrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import io.github.drahmedabdulrahman10_alt.nabda.util.wallClockEpochMillis
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PrayerWidgetTest {

    private val cairoZone = ZoneId.of("Africa/Cairo")
    private val cairoTimeZone = TimeZone.getTimeZone(cairoZone)
    private val cairoSettings = UserSettings(
        prayerLat = 30.0444,
        prayerLon = 31.2357,
        prayerMethod = "EGYPT",
        asrMadhab = "SHAFII"
    )

    @Test
    fun unsetLocation_returnsNull() {
        val nowMillis = ZonedDateTime.of(2026, 12, 4, 13, 0, 0, 0, cairoZone).toInstant().toEpochMilli()
        assertNull(
            resolvePrayerWidgetContent(
                settings = UserSettings(),
                nowMillis = nowMillis,
                elapsedRealtimeMillis = 50_000L,
                zoneId = cairoZone,
                timeZone = cairoTimeZone
            )
        )
    }

    @Test
    fun midday_formatsAsrAndSchedulesOneMinuteAfterAdhan() {
        val nowMillis = ZonedDateTime.of(2026, 12, 4, 13, 0, 0, 0, cairoZone).toInstant().toEpochMilli()
        val elapsed = 123_456L
        val pair = requireNotNull(calculateDayPairPrayerTimes(cairoSettings, nowMillis, cairoZone, cairoTimeZone))
        val expectedAsrEpoch = wallClockEpochMillis(pair.today, pair.todayTimes.asr, cairoZone)

        val content = resolvePrayerWidgetContent(
            settings = cairoSettings,
            nowMillis = nowMillis,
            elapsedRealtimeMillis = elapsed,
            zoneId = cairoZone,
            timeZone = cairoTimeZone
        )

        assertNotNull(content)
        content!!
        assertEquals("العصر · ${formatClock(pair.todayTimes.asr)}", content.title)
        assertEquals(elapsed + (expectedAsrEpoch - nowMillis), content.chronometerBase)
        assertEquals(expectedAsrEpoch + PRAYER_WIDGET_ROLLOVER_DELAY_MS, content.nextRefreshAtMillis)
    }

    @Test
    fun afterIsha_rollsOverToTomorrowFajr() {
        val nowMillis = ZonedDateTime.of(2026, 12, 4, 21, 30, 0, 0, cairoZone).toInstant().toEpochMilli()
        val elapsed = 500_000L
        val pair = requireNotNull(calculateDayPairPrayerTimes(cairoSettings, nowMillis, cairoZone, cairoTimeZone))
        val expectedFajrEpoch = wallClockEpochMillis(pair.tomorrow, pair.tomorrowTimes.fajr, cairoZone)

        val content = resolvePrayerWidgetContent(
            settings = cairoSettings,
            nowMillis = nowMillis,
            elapsedRealtimeMillis = elapsed,
            zoneId = cairoZone,
            timeZone = cairoTimeZone
        )

        assertNotNull(content)
        content!!
        assertEquals("الفجر · ${formatClock(pair.tomorrowTimes.fajr)}", content.title)
        assertEquals(elapsed + (expectedFajrEpoch - nowMillis), content.chronometerBase)
        assertEquals(expectedFajrEpoch + PRAYER_WIDGET_ROLLOVER_DELAY_MS, content.nextRefreshAtMillis)
    }
}
