package io.github.drahmedabdulrahman10_alt.nabda.util

import java.time.LocalDate
import java.util.TimeZone
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTimesTest {

    private fun hhmm(hour: Int, minute: Int) = hour * 60 + minute

    private fun assertWithinMinutes(name: String, expected: Int, actual: Int, tolerance: Int) {
        val diff = abs(expected - actual)
        assertTrue(
            "$name expected %02d:%02d ±%dm but got %02d:%02d (diff=%dm)".format(
                expected / 60, expected % 60, tolerance, actual / 60, actual % 60, diff
            ),
            diff <= tolerance
        )
    }

    @Test
    fun cairo_2026_11_22_egyptMethod() {
        val times = calculatePrayerTimes(
            date = LocalDate.of(2026, 11, 22),
            latitude = 30.0444,
            longitude = 31.2357,
            timeZone = TimeZone.getTimeZone("Africa/Cairo"),
            method = PrayerMethod.EGYPT,
            asrMadhab = AsrMadhab.SHAFII
        )
        // Expected roughly: fajr 04:52, sunrise 06:22, dhuhr 11:41, asr 14:39, maghrib 16:59, isha 18:20
        assertWithinMinutes("fajr", hhmm(4, 52), times.fajr, 4)
        assertWithinMinutes("sunrise", hhmm(6, 22), times.sunrise, 4)
        assertWithinMinutes("dhuhr", hhmm(11, 41), times.dhuhr, 3)
        assertWithinMinutes("asr", hhmm(14, 39), times.asr, 3)
        assertWithinMinutes("maghrib", hhmm(16, 59), times.maghrib, 3)
        assertWithinMinutes("isha", hhmm(18, 20), times.isha, 3)

        // Chronological order sanity
        assertTrue(times.fajr < times.sunrise)
        assertTrue(times.sunrise < times.dhuhr)
        assertTrue(times.dhuhr < times.asr)
        assertTrue(times.asr < times.maghrib)
        assertTrue(times.maghrib < times.isha)
    }

    @Test
    fun makkah_2026_11_22_ummAlQura() {
        val times = calculatePrayerTimes(
            date = LocalDate.of(2026, 11, 22),
            latitude = 21.4225,
            longitude = 39.8262,
            timeZone = TimeZone.getTimeZone("Asia/Riyadh"),
            method = PrayerMethod.MAKKAH,
            asrMadhab = AsrMadhab.SHAFII
        )
        // Umm al-Qura sets Isha strictly 90 minutes after Maghrib
        assertEquals(times.maghrib + 90, times.isha)
        assertWithinMinutes("fajr", hhmm(5, 19), times.fajr, 4)
        assertWithinMinutes("sunrise", hhmm(6, 40), times.sunrise, 4)
        assertWithinMinutes("dhuhr", hhmm(12, 7), times.dhuhr, 3)
        assertWithinMinutes("asr", hhmm(15, 17), times.asr, 4)
        assertWithinMinutes("maghrib", hhmm(17, 36), times.maghrib, 4)
    }

    @Test
    fun hanafiAsr_isLaterThanShafiiAsr() {
        val date = LocalDate.of(2026, 11, 22)
        val shafii = calculatePrayerTimes(date, 30.0444, 31.2357, 2.0, PrayerMethod.EGYPT, AsrMadhab.SHAFII)
        val hanafi = calculatePrayerTimes(date, 30.0444, 31.2357, 2.0, PrayerMethod.EGYPT, AsrMadhab.HANAFI)
        assertTrue("Expected Hanafi Asr (${hanafi.asr}) > Shafii Asr (${shafii.asr})", hanafi.asr > shafii.asr + 20)
        assertEquals(shafii.fajr, hanafi.fajr)
        assertEquals(shafii.dhuhr, hanafi.dhuhr)
        assertEquals(shafii.maghrib, hanafi.maghrib)
    }
}
