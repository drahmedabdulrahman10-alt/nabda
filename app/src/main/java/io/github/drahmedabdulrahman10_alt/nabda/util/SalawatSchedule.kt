package io.github.drahmedabdulrahman10_alt.nabda.util

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Returns the strictly next salawat reminder slot after [now].
 * Slots are aligned from [startMinute] in steps of [intervalMinutes] up to [endMinute] inclusive;
 * if no slot remains today, returns [startMinute] on the following day.
 */
fun nextSalawatSlot(
    now: LocalDateTime,
    startMinute: Int,
    endMinute: Int,
    intervalMinutes: Int
): LocalDateTime {
    val start = startMinute.coerceIn(0, 1439)
    val end = maxOf(endMinute.coerceIn(0, 1439), start)
    val interval = intervalMinutes.coerceIn(5, 720)

    val nowMinute = now.hour * 60 + now.minute
    val nextMinuteToday = if (nowMinute < start) {
        start
    } else {
        val step = (nowMinute - start) / interval + 1
        start + step * interval
    }

    return if (nextMinuteToday <= end) {
        now.toLocalDate().atTime(nextMinuteToday / 60, nextMinuteToday % 60)
    } else {
        now.toLocalDate().plusDays(1).atTime(start / 60, start % 60)
    }
}

fun nextSalawatTriggerMillis(
    nowMillis: Long,
    startMinute: Int,
    endMinute: Int,
    intervalMinutes: Int,
    zoneId: ZoneId = ZoneId.systemDefault()
): Long {
    val now = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDateTime()
    return nextSalawatSlot(now, startMinute, endMinute, intervalMinutes)
        .atZone(zoneId)
        .toInstant()
        .toEpochMilli()
}
