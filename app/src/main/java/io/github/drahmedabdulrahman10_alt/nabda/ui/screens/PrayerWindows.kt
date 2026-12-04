package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import io.github.drahmedabdulrahman10_alt.nabda.data.model.DailyTask
import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerTimes

enum class PrayerWindow(val titleAr: String) {
    ANYTIME("في أي وقت"),
    BEFORE_FAJR("قبل الفجر"),
    FAJR("الفجر – الظهر"),
    DHUHR("الظهر – العصر"),
    ASR("العصر – المغرب"),
    MAGHRIB("المغرب – العشاء"),
    ISHA("بعد العشاء")
}

fun windowOf(task: DailyTask, times: PrayerTimes): PrayerWindow {
    Prayer.fromString(task.reminderPrayer)?.let { prayer ->
        return when (prayer) {
            Prayer.FAJR -> PrayerWindow.FAJR
            Prayer.DHUHR -> PrayerWindow.DHUHR
            Prayer.ASR -> PrayerWindow.ASR
            Prayer.MAGHRIB -> PrayerWindow.MAGHRIB
            Prayer.ISHA -> PrayerWindow.ISHA
        }
    }
    val minute = task.reminderMinuteOfDay ?: return PrayerWindow.ANYTIME
    return currentWindow(minute, times)
}

fun currentWindow(nowMinute: Int, times: PrayerTimes): PrayerWindow = when {
    nowMinute < times.fajr -> PrayerWindow.BEFORE_FAJR
    nowMinute < times.dhuhr -> PrayerWindow.FAJR
    nowMinute < times.asr -> PrayerWindow.DHUHR
    nowMinute < times.maghrib -> PrayerWindow.ASR
    nowMinute < times.isha -> PrayerWindow.MAGHRIB
    else -> PrayerWindow.ISHA
}

internal fun groupTasksByPrayerWindow(
    tasks: List<DailyTask>,
    times: PrayerTimes
): List<Pair<PrayerWindow, List<DailyTask>>> {
    if (tasks.isEmpty()) return emptyList()
    val grouped = tasks.groupBy { windowOf(it, times) }
    return PrayerWindow.entries.mapNotNull { window ->
        grouped[window]?.let { window to it }
    }
}
