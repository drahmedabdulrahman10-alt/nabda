package io.github.drahmedabdulrahman10_alt.nabda.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.drahmedabdulrahman10_alt.nabda.widget.PrayerWidgetProvider
import io.github.drahmedabdulrahman10_alt.nabda.widget.TodayWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives the reminder alarms and the system events (boot, app update, clock change) after
 * which alarms must be set again.
 */
class NabdaNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                if (action == PrayerStatusNotification.ACTION_REFRESH ||
                    action == PrayerStatusNotification.ACTION_DISMISSED
                ) {
                    val triggerAt = intent.getLongExtra(PrayerStatusNotification.EXTRA_TRIGGER_AT, 0L)
                    PrayerStatusNotification.refresh(appContext, minNowMillis = triggerAt)
                    return@launch
                }
                if (action in NabdaNotificationEngine.reminderActions) {
                    NabdaNotificationEngine.deliver(appContext, action, intent)
                } else if (action in NabdaNotificationEngine.buttonActions) {
                    // "✓ تم" / "أجّل" on a notification; the app updates itself from the change.
                    NabdaNotificationEngine.handleButton(appContext, action, intent)
                    return@launch
                }
                NabdaNotificationEngine.rescheduleAll(appContext)
                // After a boot or a clock / time zone change, "today" and the next prayer on the widgets may have moved.
                if (action !in NabdaNotificationEngine.reminderActions) {
                    TodayWidgetProvider.update(appContext)
                    PrayerWidgetProvider.update(appContext)
                }
            } catch (e: Exception) {
                android.util.Log.w("NabdaReminders", "Failed handling $action", e)
            } finally {
                pending.finish()
            }
        }
    }
}
