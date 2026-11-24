package io.github.drahmedabdulrahman10_alt.nabda.util

import java.util.Locale

/** "3:30 م" style time. */
fun formatClock(hour: Int, minute: Int): String {
    val hour12 = if (hour % 12 == 0) 12 else hour % 12
    return "%d:%02d %s".format(Locale.US, hour12, minute, if (hour < 12) "ص" else "م")
}

/** "3:30 م" style time for a minute of the day (0..1439). */
fun formatClock(minuteOfDay: Int): String = formatClock(minuteOfDay / 60, minuteOfDay % 60)

/** "3:30" 12-hour time without ص/م for compact cells. */
fun formatClockShort(minuteOfDay: Int): String {
    val hour = Math.floorMod(minuteOfDay / 60, 24)
    val hour12 = if (hour % 12 == 0) 12 else hour % 12
    return "%d:%02d".format(Locale.US, hour12, Math.floorMod(minuteOfDay, 60))
}

/** "4:05" for a duration in milliseconds. */
fun formatCountdown(millis: Long): String =
    "%d:%02d".format(Locale.US, millis / 60_000, (millis / 1000) % 60)
