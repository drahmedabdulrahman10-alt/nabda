package io.github.drahmedabdulrahman10_alt.nabda.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import io.github.drahmedabdulrahman10_alt.nabda.MainActivity
import io.github.drahmedabdulrahman10_alt.nabda.R
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine
import io.github.drahmedabdulrahman10_alt.nabda.notifications.resolveNextPrayerState
import io.github.drahmedabdulrahman10_alt.nabda.util.calculateDayPairPrayerTimes
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import java.time.Instant
import java.time.ZoneId
import java.util.TimeZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal data class PrayerWidgetContent(
    val title: String,
    val chronometerBase: Long,
    val nextRefreshAtMillis: Long
)

internal const val PRAYER_WIDGET_ROLLOVER_DELAY_MS = 60_000L

/** Computes the next prayer title, countdown base and roll-over alarm time, or null when no location is set. */
internal fun resolvePrayerWidgetContent(
    settings: UserSettings,
    nowMillis: Long,
    elapsedRealtimeMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault(),
    timeZone: TimeZone = TimeZone.getDefault()
): PrayerWidgetContent? {
    val pair = calculateDayPairPrayerTimes(settings, nowMillis, zoneId, timeZone) ?: return null
    val nowLocal = Instant.ofEpochMilli(nowMillis).atZone(pair.zoneId).toLocalDateTime()
    val state = resolveNextPrayerState(nowLocal, pair.todayTimes, pair.tomorrowTimes, pair.zoneId)
    val remainingMillis = (state.nextPrayerEpochMillis - nowMillis).coerceAtLeast(0L)
    return PrayerWidgetContent(
        title = "${state.nextPrayer.nameAr} · ${formatClock(state.nextMinuteOfDay)}",
        chronometerBase = elapsedRealtimeMillis + remainingMillis,
        nextRefreshAtMillis = state.nextPrayerEpochMillis + PRAYER_WIDGET_ROLLOVER_DELAY_MS
    )
}

/**
 * Small home-screen widget showing the next prayer, its time and a system-ticked countdown.
 * Tapping opens the azkar for the current hour (or the app normally when no location is set).
 * Rolls over via a single exact alarm 1 minute after each adhan rather than periodic polling.
 */
class PrayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        runAsync { update(context.applicationContext) }
    }

    override fun onDisabled(context: Context) {
        cancelAlarm(context.applicationContext)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_PRAYER_WIDGET_REFRESH) {
            val appContext = context.applicationContext
            runAsync { update(appContext) }
            return
        }
        super.onReceive(context, intent)
    }

    private fun runAsync(block: suspend () -> Unit) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                block()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private const val ACTION_PRAYER_WIDGET_REFRESH =
            "io.github.drahmedabdulrahman10_alt.nabda.ACTION_PRAYER_WIDGET_REFRESH"
        private const val REQUEST_REFRESH = 4101
        private const val REQUEST_OPEN_AZKAR = 4102
        private const val REQUEST_OPEN_APP = 4103

        /** Redraws every placed prayer widget and schedules the next roll-over alarm. No-op when none is placed. */
        suspend fun update(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PrayerWidgetProvider::class.java))
            if (ids.isEmpty()) {
                cancelAlarm(context)
                return
            }

            val settings = RepositoryModule.provideNabdaRepository(context)
                .observeUserSettings().first() ?: UserSettings()
            val nowMillis = System.currentTimeMillis()
            val elapsedRealtime = SystemClock.elapsedRealtime()
            val content = resolvePrayerWidgetContent(
                settings = settings,
                nowMillis = nowMillis,
                elapsedRealtimeMillis = elapsedRealtime
            )

            val views = RemoteViews(context.packageName, R.layout.widget_prayer)
            if (content == null) {
                views.setViewVisibility(R.id.widget_prayer_title, View.GONE)
                views.setViewVisibility(R.id.widget_prayer_countdown_row, View.GONE)
                views.setViewVisibility(R.id.widget_prayer_no_location, View.VISIBLE)
                views.setChronometer(R.id.widget_prayer_countdown, elapsedRealtime, null, false)
                views.setOnClickPendingIntent(
                    R.id.widget_prayer_root,
                    openApp(context, REQUEST_OPEN_APP, action = null)
                )
                manager.updateAppWidget(ids, views)
                cancelAlarm(context)
                return
            }

            views.setViewVisibility(R.id.widget_prayer_title, View.VISIBLE)
            views.setViewVisibility(R.id.widget_prayer_countdown_row, View.VISIBLE)
            views.setViewVisibility(R.id.widget_prayer_no_location, View.GONE)
            views.setTextViewText(R.id.widget_prayer_title, content.title)
            views.setChronometer(R.id.widget_prayer_countdown, content.chronometerBase, null, true)
            views.setChronometerCountDown(R.id.widget_prayer_countdown, true)
            views.setOnClickPendingIntent(
                R.id.widget_prayer_root,
                openApp(context, REQUEST_OPEN_AZKAR, MainActivity.ACTION_AZKAR_NOW)
            )
            manager.updateAppWidget(ids, views)
            NabdaNotificationEngine.setAlarm(context, content.nextRefreshAtMillis, refreshPendingIntent(context))
        }

        private fun cancelAlarm(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(refreshPendingIntent(context))
        }

        private fun refreshPendingIntent(context: Context): PendingIntent =
            PendingIntent.getBroadcast(
                context,
                REQUEST_REFRESH,
                Intent(context, PrayerWidgetProvider::class.java).setAction(ACTION_PRAYER_WIDGET_REFRESH),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        private fun openApp(context: Context, requestCode: Int, action: String?): PendingIntent =
            PendingIntent.getActivity(
                context,
                requestCode,
                Intent(context, MainActivity::class.java).apply {
                    this.action = action
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
