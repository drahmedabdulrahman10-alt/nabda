package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerTimes
import org.junit.Assert.assertEquals
import org.junit.Test

class PrayerWindowsTest {

    private val times = PrayerTimes(
        fajr = 4 * 60 + 50,     // 04:50 (290)
        sunrise = 6 * 60 + 20,  // 06:20 (380)
        dhuhr = 11 * 60 + 45,   // 11:45 (705)
        asr = 14 * 60 + 40,     // 14:40 (880)
        maghrib = 17 * 60 + 0,  // 17:00 (1020)
        isha = 18 * 60 + 20     // 18:20 (1100)
    )

    @Test
    fun currentWindow_matchesEveryBoundary() {
        assertEquals(PrayerWindow.BEFORE_FAJR, currentWindow(0, times))
        assertEquals(PrayerWindow.BEFORE_FAJR, currentWindow(times.fajr - 1, times))

        assertEquals(PrayerWindow.FAJR, currentWindow(times.fajr, times))
        assertEquals(PrayerWindow.FAJR, currentWindow(times.sunrise, times))
        assertEquals(PrayerWindow.FAJR, currentWindow(times.dhuhr - 1, times))

        assertEquals(PrayerWindow.DHUHR, currentWindow(times.dhuhr, times))
        assertEquals(PrayerWindow.DHUHR, currentWindow(times.asr - 1, times))

        assertEquals(PrayerWindow.ASR, currentWindow(times.asr, times))
        assertEquals(PrayerWindow.ASR, currentWindow(times.maghrib - 1, times))

        assertEquals(PrayerWindow.MAGHRIB, currentWindow(times.maghrib, times))
        assertEquals(PrayerWindow.MAGHRIB, currentWindow(times.isha - 1, times))

        assertEquals(PrayerWindow.ISHA, currentWindow(times.isha, times))
        assertEquals(PrayerWindow.ISHA, currentWindow(23 * 60 + 59, times))
    }

    @Test
    fun windowOf_noTimeReturnsAnytime() {
        val task = DailyTask(id = "1", title = "مهمة مفتوحة")
        assertEquals(PrayerWindow.ANYTIME, windowOf(task, times))
    }

    @Test
    fun windowOf_reminderPrayerMapsDirectlyAndOverridesFallbackMinute() {
        assertEquals(
            PrayerWindow.FAJR,
            windowOf(DailyTask(id = "1", reminderPrayer = Prayer.FAJR.name, reminderMinuteOfDay = 1200), times)
        )
        assertEquals(
            PrayerWindow.DHUHR,
            windowOf(DailyTask(id = "2", reminderPrayer = Prayer.DHUHR.name, reminderMinuteOfDay = 100), times)
        )
        assertEquals(
            PrayerWindow.ASR,
            windowOf(DailyTask(id = "3", reminderPrayer = "asr", reminderMinuteOfDay = 100), times)
        )
        assertEquals(
            PrayerWindow.MAGHRIB,
            windowOf(DailyTask(id = "4", reminderPrayer = Prayer.MAGHRIB.name, reminderMinuteOfDay = null), times)
        )
        assertEquals(
            PrayerWindow.ISHA,
            windowOf(DailyTask(id = "5", reminderPrayer = Prayer.ISHA.name, reminderMinuteOfDay = 300), times)
        )
    }

    @Test
    fun windowOf_minuteOfDayMapsToContainingWindow() {
        assertEquals(PrayerWindow.BEFORE_FAJR, windowOf(DailyTask(id = "1", reminderMinuteOfDay = times.fajr - 1), times))
        assertEquals(PrayerWindow.FAJR, windowOf(DailyTask(id = "2", reminderMinuteOfDay = times.fajr), times))
        assertEquals(PrayerWindow.DHUHR, windowOf(DailyTask(id = "3", reminderMinuteOfDay = times.dhuhr), times))
        assertEquals(PrayerWindow.ASR, windowOf(DailyTask(id = "4", reminderMinuteOfDay = times.asr), times))
        assertEquals(PrayerWindow.MAGHRIB, windowOf(DailyTask(id = "5", reminderMinuteOfDay = times.maghrib), times))
        assertEquals(PrayerWindow.ISHA, windowOf(DailyTask(id = "6", reminderMinuteOfDay = times.isha), times))
    }

    @Test
    fun windowOf_unknownReminderPrayerFallsBackToMinuteOrAnytime() {
        assertEquals(
            PrayerWindow.DHUHR,
            windowOf(DailyTask(id = "1", reminderPrayer = "UNKNOWN", reminderMinuteOfDay = times.dhuhr + 15), times)
        )
        assertEquals(
            PrayerWindow.ANYTIME,
            windowOf(DailyTask(id = "2", reminderPrayer = "UNKNOWN", reminderMinuteOfDay = null), times)
        )
    }

    @Test
    fun groupTasksByPrayerWindow_ordersAnytimeFirstThenDayOrderAndSkipsEmpty() {
        val ishaTask = DailyTask(id = "isha", reminderPrayer = Prayer.ISHA.name)
        val anytimeTask1 = DailyTask(id = "any1")
        val beforeFajrTask = DailyTask(id = "bf", reminderMinuteOfDay = 3 * 60)
        val anytimeTask2 = DailyTask(id = "any2")
        val asrTask = DailyTask(id = "asr", reminderMinuteOfDay = times.asr + 10)

        val groups = groupTasksByPrayerWindow(
            listOf(ishaTask, anytimeTask1, beforeFajrTask, anytimeTask2, asrTask),
            times
        )

        assertEquals(
            listOf(
                PrayerWindow.ANYTIME to listOf(anytimeTask1, anytimeTask2),
                PrayerWindow.BEFORE_FAJR to listOf(beforeFajrTask),
                PrayerWindow.ASR to listOf(asrTask),
                PrayerWindow.ISHA to listOf(ishaTask)
            ),
            groups
        )
    }
}
