package io.github.drahmedabdulrahman10_alt.nabda.util

import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.notifications.resolveNextPrayerState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone

const val AFTER_PRAYER_MINUTES = 20

/** Cairo fallback coordinates used to compute a sensible minute when the user has not set a location. */
const val FALLBACK_PRAYER_LAT = 30.0444
const val FALLBACK_PRAYER_LON = 31.2357

fun minuteAfterPrayer(times: PrayerTimes, prayer: Prayer): Int =
    (times.minuteOf(prayer) + AFTER_PRAYER_MINUTES).coerceAtMost(1439)

fun reminderPrayerLabel(prayer: Prayer): String = "بعد ${prayer.nameAr}"

fun reminderPrayerLabel(prayerName: String?): String? =
    Prayer.fromString(prayerName)?.let(::reminderPrayerLabel)

fun UserSettings.hasPrayerLocation(): Boolean {
    val lat = prayerLat
    val lon = prayerLon
    return lat != null && lon != null && lat.isFinite() && lon.isFinite()
}

/**
 * Computes the minute-of-day after [prayer] on [date] using [settings]' location when present,
 * falling back to Cairo so the stored minute stays sensible without a location.
 */
fun fallbackMinuteAfterPrayer(
    prayer: Prayer,
    settings: UserSettings,
    date: LocalDate = LocalDate.now(),
    timeZone: TimeZone = TimeZone.getDefault()
): Int {
    val hasLocation = settings.hasPrayerLocation()
    val lat = if (hasLocation) settings.prayerLat!! else FALLBACK_PRAYER_LAT
    val lon = if (hasLocation) settings.prayerLon!! else FALLBACK_PRAYER_LON
    val method = PrayerMethod.fromString(settings.prayerMethod)
    val madhab = AsrMadhab.fromString(settings.asrMadhab)
    val times = calculatePrayerTimes(date, lat, lon, timeZone, method, madhab)
    return minuteAfterPrayer(times, prayer)
}

/**
 * Resolves a one-off task's reminder minute on [taskDate]: follows [reminderPrayer] when location
 * is configured, otherwise falls back to [fallbackMinuteOfDay].
 */
fun resolveTaskReminderMinute(
    reminderPrayer: String?,
    fallbackMinuteOfDay: Int?,
    taskDate: LocalDate,
    settings: UserSettings,
    timeZone: TimeZone = TimeZone.getDefault()
): Int? {
    val prayer = Prayer.fromString(reminderPrayer)
    if (prayer != null && settings.hasPrayerLocation()) {
        val times = calculatePrayerTimes(
            date = taskDate,
            latitude = settings.prayerLat!!,
            longitude = settings.prayerLon!!,
            timeZone = timeZone,
            method = PrayerMethod.fromString(settings.prayerMethod),
            asrMadhab = AsrMadhab.fromString(settings.asrMadhab)
        )
        return minuteAfterPrayer(times, prayer)
    }
    return fallbackMinuteOfDay
}

/**
 * Resolves a daily task's next reminder minute and whether it must be scheduled on tomorrow
 * (to avoid firing today if tomorrow's prayer shifts slightly later than today's).
 */
fun resolveFixedTaskNextReminder(
    reminderPrayer: String?,
    fallbackHour: Int,
    fallbackMinute: Int,
    pair: DayPairPrayerTimes?,
    nowMillis: Long,
    firedToday: Boolean
): Pair<Int, Boolean> {
    val prayer = Prayer.fromString(reminderPrayer)
    if (prayer != null && pair != null) {
        val todayMinute = minuteAfterPrayer(pair.todayTimes, prayer)
        val todayTrigger = wallClockEpochMillis(pair.today, todayMinute, pair.zoneId)
        return if (!firedToday && todayTrigger > nowMillis) {
            todayMinute to false
        } else {
            minuteAfterPrayer(pair.tomorrowTimes, prayer) to true
        }
    }
    val fallback = fallbackHour.coerceIn(0, 23) * 60 + fallbackMinute.coerceIn(0, 59)
    return fallback to false
}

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
