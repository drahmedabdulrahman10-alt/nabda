package io.github.drahmedabdulrahman10_alt.nabda.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.ColorUtils
import io.github.drahmedabdulrahman10_alt.nabda.MainActivity
import io.github.drahmedabdulrahman10_alt.nabda.R
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.ui.theme.AppTheme
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import io.github.drahmedabdulrahman10_alt.nabda.util.Prayer
import io.github.drahmedabdulrahman10_alt.nabda.util.PrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.calculateDayPairPrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClockShort
import io.github.drahmedabdulrahman10_alt.nabda.util.wallClockEpochMillis
import io.github.drahmedabdulrahman10_alt.nabda.widget.TodayWidgetProvider
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Date
import kotlinx.coroutines.flow.first

data class PrayerCellState(
    val labelAr: String,
    val minuteOfDay: Int,
    val isPassed: Boolean,
    val isNext: Boolean
)

data class NextPrayerState(
    val nextPrayer: Prayer,
    val nextMinuteOfDay: Int,
    val nextPrayerEpochMillis: Long,
    val isTomorrow: Boolean,
    val cells: List<PrayerCellState>
)

/** Picks the next prayer after [now] (rolling to tomorrow's Fajr after Isha) and builds the 6-slot strip. */
fun resolveNextPrayerState(
    now: LocalDateTime,
    todayTimes: PrayerTimes,
    tomorrowTimes: PrayerTimes,
    zoneId: ZoneId = ZoneId.systemDefault()
): NextPrayerState {
    val nowMinute = now.hour * 60 + now.minute
    val todayNext = Prayer.entries.firstOrNull { todayTimes.minuteOf(it) > nowMinute }
    val isTomorrow = todayNext == null
    val nextPrayer = todayNext ?: Prayer.FAJR
    val displayTimes = if (isTomorrow) tomorrowTimes else todayTimes
    val targetDate = if (isTomorrow) now.toLocalDate().plusDays(1) else now.toLocalDate()
    val nextMinute = displayTimes.minuteOf(nextPrayer)
    val nextEpochMillis = wallClockEpochMillis(targetDate, nextMinute, zoneId)

    val slots = listOf(
        Triple("الفجر", displayTimes.fajr, Prayer.FAJR),
        Triple("الشروق", displayTimes.sunrise, null),
        Triple("الظهر", displayTimes.dhuhr, Prayer.DHUHR),
        Triple("العصر", displayTimes.asr, Prayer.ASR),
        Triple("المغرب", displayTimes.maghrib, Prayer.MAGHRIB),
        Triple("العشاء", displayTimes.isha, Prayer.ISHA)
    )
    val cells = slots.map { (label, minute, prayer) ->
        PrayerCellState(
            labelAr = label,
            minuteOfDay = minute,
            isPassed = !isTomorrow && minute <= nowMinute,
            isNext = prayer == nextPrayer
        )
    }
    return NextPrayerState(
        nextPrayer = nextPrayer,
        nextMinuteOfDay = nextMinute,
        nextPrayerEpochMillis = nextEpochMillis,
        isTomorrow = isTomorrow,
        cells = cells
    )
}

/** Persistent silent notification showing a system-ticked countdown to the next prayer. */
object PrayerStatusNotification {

    const val NOTIFICATION_ID = 1130
    private const val REQUEST_REFRESH = 1130
    private const val REQUEST_DISMISSED = 1131
    const val ACTION_REFRESH = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_PRAYER_STATUS_REFRESH"
    const val ACTION_DISMISSED = "io.github.drahmedabdulrahman10_alt.nabda.ACTION_PRAYER_STATUS_DISMISSED"
    const val EXTRA_TRIGGER_AT = "extra_trigger_at"

    private class CellIds(val box: Int, val name: Int, val time: Int)

    private val cellIds = listOf(
        CellIds(R.id.prayer_cell_0, R.id.prayer_cell_name_0, R.id.prayer_cell_time_0),
        CellIds(R.id.prayer_cell_1, R.id.prayer_cell_name_1, R.id.prayer_cell_time_1),
        CellIds(R.id.prayer_cell_2, R.id.prayer_cell_name_2, R.id.prayer_cell_time_2),
        CellIds(R.id.prayer_cell_3, R.id.prayer_cell_name_3, R.id.prayer_cell_time_3),
        CellIds(R.id.prayer_cell_4, R.id.prayer_cell_name_4, R.id.prayer_cell_time_4),
        CellIds(R.id.prayer_cell_5, R.id.prayer_cell_name_5, R.id.prayer_cell_time_5)
    )

    suspend fun refresh(
        context: Context,
        settings: UserSettings? = null,
        minNowMillis: Long = 0L
    ) {
        val s = settings ?: RepositoryModule.provideNabdaRepository(context)
            .observeUserSettings().first() ?: UserSettings()
        if (!s.prayerStatusNotification ||
            s.prayerLat == null ||
            s.prayerLon == null ||
            !NabdaNotificationEngine.hasNotificationPermission(context)
        ) {
            cancel(context)
            return
        }

        val sysNow = System.currentTimeMillis()
        val effectiveNow = if (minNowMillis in 1..(sysNow + 2_000L)) maxOf(sysNow, minNowMillis) else sysNow
        val pair = calculateDayPairPrayerTimes(s, effectiveNow) ?: run {
            cancel(context)
            return
        }
        val nowLocal = Instant.ofEpochMilli(effectiveNow).atZone(pair.zoneId).toLocalDateTime()
        val state = resolveNextPrayerState(nowLocal, pair.todayTimes, pair.tomorrowTimes, pair.zoneId)

        val night = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val theme = AppTheme.fromId(s.colorTheme)
        val primary = (if (night) theme.dark else theme.light).primary.toArgb()
        val nextBgTint = ColorUtils.setAlphaComponent(primary, 41)

        val chronometerBase = SystemClock.elapsedRealtime() +
            (state.nextPrayerEpochMillis - sysNow).coerceAtLeast(0L)
        val nextClock = formatClock(state.nextMinuteOfDay)

        val smallViews = RemoteViews(context.packageName, R.layout.notification_prayer_small).apply {
            setTextViewText(R.id.prayer_small_prefix, "${state.nextPrayer.nameAr} بعد")
            setChronometer(R.id.prayer_small_countdown, chronometerBase, null, true)
            setChronometerCountDown(R.id.prayer_small_countdown, true)
            setTextViewText(R.id.prayer_small_time, "· $nextClock")
        }

        val nowDate = Date(effectiveNow)
        val bigViews = RemoteViews(context.packageName, R.layout.notification_prayer_big).apply {
            setTextViewText(R.id.prayer_big_hijri, ArabicCalendarUtils.formatHijriArabic(nowDate))
            setTextViewText(R.id.prayer_big_gregorian, ArabicCalendarUtils.formatDayAndMonthArabic(nowDate))
            setTextViewText(R.id.prayer_big_next_name, state.nextPrayer.nameAr)
            setTextViewText(R.id.prayer_big_next_time, nextClock)
            setChronometer(R.id.prayer_big_countdown, chronometerBase, null, true)
            setChronometerCountDown(R.id.prayer_big_countdown, true)

            cellIds.forEachIndexed { index, ids ->
                val cell = state.cells[index]
                setTextViewText(ids.name, cell.labelAr)
                setTextViewText(ids.time, formatClockShort(cell.minuteOfDay))
                when {
                    cell.isNext -> {
                        setFloat(ids.box, "setAlpha", 1f)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            setInt(ids.box, "setBackgroundResource", R.drawable.bg_prayer_next)
                            setColorStateList(ids.box, "setBackgroundTintList", ColorStateList.valueOf(nextBgTint))
                        } else {
                            setInt(ids.box, "setBackgroundColor", nextBgTint)
                        }
                    }
                    cell.isPassed -> setFloat(ids.box, "setAlpha", 0.45f)
                    else -> setFloat(ids.box, "setAlpha", 1f)
                }
            }
        }

        val openApp = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        NabdaChannels.notify(context, NOTIFICATION_ID, NabdaChannels.Kind.PRAYER_STATUS) { channelId ->
            NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(primary)
                .setContentTitle("${state.nextPrayer.nameAr} · $nextClock")
                .setContentText("الصلاة القادمة")
                .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                .setCustomContentView(smallViews)
                .setCustomBigContentView(bigViews)
                .setShowWhen(false)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openApp)
                .setDeleteIntent(dismissPendingIntent(context))
                .build()
        }

        NabdaNotificationEngine.setAlarm(
            context,
            state.nextPrayerEpochMillis,
            refreshPendingIntent(context, state.nextPrayerEpochMillis)
        )
        TodayWidgetProvider.scheduleMidnight(context)
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        (context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager)
            ?.cancel(refreshPendingIntent(context, null))
    }

    private fun refreshPendingIntent(context: Context, triggerAt: Long?): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_REFRESH,
            Intent(context, NabdaNotificationReceiver::class.java).apply {
                action = ACTION_REFRESH
                if (triggerAt != null) putExtra(EXTRA_TRIGGER_AT, triggerAt)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun dismissPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_DISMISSED,
            Intent(context, NabdaNotificationReceiver::class.java).apply {
                action = ACTION_DISMISSED
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
}
