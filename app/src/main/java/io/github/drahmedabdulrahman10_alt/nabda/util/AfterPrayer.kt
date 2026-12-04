package io.github.drahmedabdulrahman10_alt.nabda.util

import io.github.drahmedabdulrahman10_alt.nabda.notifications.resolveNextPrayerState
import java.time.Instant
import java.time.ZoneId

const val AFTER_PRAYER_MINUTES = 20

/**
 * Picks the next prayer after [nowMillis] and returns it with the epoch millis
 * [AFTER_PRAYER_MINUTES] minutes after its adhan.
 */
fun afterNextPrayer(
    nowMillis: Long,
    pair: DayPairPrayerTimes,
    zoneId: ZoneId = pair.zoneId
): Pair<Prayer, Long> {
    val nowLocal = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDateTime()
    val state = resolveNextPrayerState(nowLocal, pair.todayTimes, pair.tomorrowTimes, zoneId)
    val triggerAt = state.nextPrayerEpochMillis + AFTER_PRAYER_MINUTES * 60_000L
    return state.nextPrayer to triggerAt
}
