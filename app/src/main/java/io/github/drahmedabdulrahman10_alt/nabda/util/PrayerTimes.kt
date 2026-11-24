package io.github.drahmedabdulrahman10_alt.nabda.util

import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

enum class PrayerMethod(
    val nameAr: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutesAfterMaghrib: Int?
) {
    EGYPT("الهيئة المصرية العامة للمساحة", 19.5, 17.5, null),
    MAKKAH("أم القرى", 18.5, null, 90),
    MWL("رابطة العالم الإسلامي", 18.0, 17.0, null),
    KARACHI("جامعة كراتشي", 18.0, 18.0, null),
    ISNA("الجمعية الإسلامية لأمريكا الشمالية", 15.0, 15.0, null);

    companion object {
        fun fromString(value: String?): PrayerMethod =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: EGYPT
    }
}

enum class AsrMadhab(val nameAr: String, val shadowFactor: Int) {
    SHAFII("الشافعي (الجمهور)", 1),
    HANAFI("الحنفي", 2);

    companion object {
        fun fromString(value: String?): AsrMadhab =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: SHAFII
    }
}

enum class Prayer(val bit: Int, val nameAr: String) {
    FAJR(0, "الفجر"),
    DHUHR(1, "الظهر"),
    ASR(2, "العصر"),
    MAGHRIB(3, "المغرب"),
    ISHA(4, "العشاء");

    val mask: Int get() = 1 shl bit

    companion object {
        const val ALL_MASK = 31

        fun fromString(value: String?): Prayer? =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}

/** Prayer times for one calendar day, each as minutes after midnight (0..1439). */
data class PrayerTimes(
    val fajr: Int,
    val sunrise: Int,
    val dhuhr: Int,
    val asr: Int,
    val maghrib: Int,
    val isha: Int
) {
    fun minuteOf(prayer: Prayer): Int = when (prayer) {
        Prayer.FAJR -> fajr
        Prayer.DHUHR -> dhuhr
        Prayer.ASR -> asr
        Prayer.MAGHRIB -> maghrib
        Prayer.ISHA -> isha
    }
}

/** DST-aware UTC offset in hours for [date] in [timeZone] (evaluated at local noon). */
fun timezoneOffsetHours(date: LocalDate, timeZone: TimeZone = TimeZone.getDefault()): Double {
    val noonEpochMs = date.atTime(12, 0).atZone(timeZone.toZoneId()).toInstant().toEpochMilli()
    return timeZone.getOffset(noonEpochMs) / 3_600_000.0
}

data class DayPairPrayerTimes(
    val today: LocalDate,
    val tomorrow: LocalDate,
    val todayTimes: PrayerTimes,
    val tomorrowTimes: PrayerTimes,
    val zoneId: ZoneId
)

/** Today's and tomorrow's prayer times from [settings], or null when location is unset. */
fun calculateDayPairPrayerTimes(
    settings: UserSettings,
    nowMillis: Long = System.currentTimeMillis(),
    zoneId: ZoneId = ZoneId.systemDefault(),
    timeZone: TimeZone = TimeZone.getDefault()
): DayPairPrayerTimes? {
    val lat = settings.prayerLat ?: return null
    val lon = settings.prayerLon ?: return null
    if (!lat.isFinite() || !lon.isFinite()) return null
    val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
    val tomorrow = today.plusDays(1)
    val method = PrayerMethod.fromString(settings.prayerMethod)
    val madhab = AsrMadhab.fromString(settings.asrMadhab)
    return DayPairPrayerTimes(
        today = today,
        tomorrow = tomorrow,
        todayTimes = calculatePrayerTimes(today, lat, lon, timeZone, method, madhab),
        tomorrowTimes = calculatePrayerTimes(tomorrow, lat, lon, timeZone, method, madhab),
        zoneId = zoneId
    )
}

fun wallClockEpochMillis(date: LocalDate, minuteOfDay: Int, zoneId: ZoneId): Long {
    val dayDelta = Math.floorDiv(minuteOfDay, 1440).toLong()
    val modMinute = Math.floorMod(minuteOfDay, 1440)
    return date.plusDays(dayDelta)
        .atTime(modMinute / 60, modMinute % 60)
        .atZone(zoneId)
        .toInstant()
        .toEpochMilli()
}

/**
 * Computes prayer times for [date] at ([latitude], [longitude]) using the standard astronomical
 * algorithm (sun declination, equation of time and hour angles).
 */
fun calculatePrayerTimes(
    date: LocalDate,
    latitude: Double,
    longitude: Double,
    timeZone: TimeZone = TimeZone.getDefault(),
    method: PrayerMethod = PrayerMethod.EGYPT,
    asrMadhab: AsrMadhab = AsrMadhab.SHAFII
): PrayerTimes = calculatePrayerTimes(
    date = date,
    latitude = latitude,
    longitude = longitude,
    timezoneOffsetHours = timezoneOffsetHours(date, timeZone),
    method = method,
    asrMadhab = asrMadhab
)

fun calculatePrayerTimes(
    date: LocalDate,
    latitude: Double,
    longitude: Double,
    timezoneOffsetHours: Double,
    method: PrayerMethod = PrayerMethod.EGYPT,
    asrMadhab: AsrMadhab = AsrMadhab.SHAFII
): PrayerTimes {
    val jDate = julianDate(date.year, date.monthValue, date.dayOfMonth) - longitude / (15.0 * 24.0)

    var fajr = 5.0 / 24.0
    var sunrise = 6.0 / 24.0
    var dhuhr = 12.0 / 24.0
    var asr = 13.0 / 24.0
    var maghrib = 18.0 / 24.0
    var isha = 18.0 / 24.0

    repeat(2) {
        val nextFajr = sunAngleTime(jDate, latitude, method.fajrAngle, fajr, ccw = true)
        val nextSunrise = sunAngleTime(jDate, latitude, SUNRISE_ANGLE, sunrise, ccw = true)
        val nextDhuhr = midDay(jDate, dhuhr)
        val nextAsr = asrTime(jDate, latitude, asrMadhab.shadowFactor, asr)
        val nextMaghrib = sunAngleTime(jDate, latitude, SUNRISE_ANGLE, maghrib, ccw = false)
        val nextIsha = method.ishaAngle?.let { angle ->
            sunAngleTime(jDate, latitude, angle, isha, ccw = false)
        } ?: (nextMaghrib + (method.ishaMinutesAfterMaghrib ?: 90) / 60.0)

        fajr = nextFajr / 24.0
        sunrise = nextSunrise / 24.0
        dhuhr = nextDhuhr / 24.0
        asr = nextAsr / 24.0
        maghrib = nextMaghrib / 24.0
        isha = nextIsha / 24.0
    }

    val tzShift = timezoneOffsetHours - longitude / 15.0
    val fajrHours = fajr * 24.0 + tzShift
    val sunriseHours = sunrise * 24.0 + tzShift
    val dhuhrHours = dhuhr * 24.0 + tzShift
    val asrHours = asr * 24.0 + tzShift
    val maghribHours = maghrib * 24.0 + tzShift
    val ishaHours = if (method.ishaMinutesAfterMaghrib != null) {
        maghribHours + method.ishaMinutesAfterMaghrib / 60.0
    } else {
        isha * 24.0 + tzShift
    }

    return PrayerTimes(
        fajr = hoursToMinuteOfDay(fajrHours),
        sunrise = hoursToMinuteOfDay(sunriseHours),
        dhuhr = hoursToMinuteOfDay(dhuhrHours),
        asr = hoursToMinuteOfDay(asrHours),
        maghrib = hoursToMinuteOfDay(maghribHours),
        isha = hoursToMinuteOfDay(ishaHours)
    )
}

private const val SUNRISE_ANGLE = 0.833

private data class SunPosition(val declination: Double, val equationOfTime: Double)

private fun julianDate(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
        y -= 1
        m += 12
    }
    val a = floor(y / 100.0)
    val b = 2.0 - a + floor(a / 4.0)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
}

private fun sunPosition(jd: Double): SunPosition {
    val d = jd - 2451545.0
    val g = fixAngle(357.529 + 0.98560028 * d)
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
    val e = 23.439 - 0.00000036 * d
    val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
    var eqt = q / 15.0 - fixHour(ra)
    if (eqt > 12.0) eqt -= 24.0
    if (eqt < -12.0) eqt += 24.0
    val decl = asinDeg(sinDeg(e) * sinDeg(l))
    return SunPosition(declination = decl, equationOfTime = eqt)
}

private fun midDay(jDate: Double, timeFraction: Double): Double {
    val eqt = sunPosition(jDate + timeFraction).equationOfTime
    return fixHour(12.0 - eqt)
}

private fun sunAngleTime(
    jDate: Double,
    latitude: Double,
    angle: Double,
    timeFraction: Double,
    ccw: Boolean
): Double {
    val decl = sunPosition(jDate + timeFraction).declination
    val noon = midDay(jDate, timeFraction)
    val denom = cosDeg(decl) * cosDeg(latitude)
    val cosVal = if (abs(denom) < 1e-12) {
        0.0
    } else {
        ((-sinDeg(angle) - sinDeg(decl) * sinDeg(latitude)) / denom).coerceIn(-1.0, 1.0)
    }
    val t = acosDeg(cosVal) / 15.0
    return noon + if (ccw) -t else t
}

private fun asrTime(jDate: Double, latitude: Double, shadowFactor: Int, timeFraction: Double): Double {
    val decl = sunPosition(jDate + timeFraction).declination
    val angle = -arccotDeg(shadowFactor + tanDeg(abs(latitude - decl)))
    return sunAngleTime(jDate, latitude, angle, timeFraction, ccw = false)
}

private fun hoursToMinuteOfDay(hours: Double): Int {
    val totalMinutes = (hours * 60.0).roundToInt()
    return ((totalMinutes % 1440) + 1440) % 1440
}

private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
private fun fixHour(a: Double): Double = a - 24.0 * floor(a / 24.0)
private fun toRad(d: Double): Double = d * PI / 180.0
private fun toDeg(r: Double): Double = r * 180.0 / PI
private fun sinDeg(d: Double): Double = sin(toRad(d))
private fun cosDeg(d: Double): Double = cos(toRad(d))
private fun tanDeg(d: Double): Double = tan(toRad(d))
private fun asinDeg(x: Double): Double = toDeg(asin(x.coerceIn(-1.0, 1.0)))
private fun acosDeg(x: Double): Double = toDeg(acos(x.coerceIn(-1.0, 1.0)))
private fun atan2Deg(y: Double, x: Double): Double = toDeg(atan2(y, x))
private fun arccotDeg(x: Double): Double = toDeg(atan(1.0 / x))
