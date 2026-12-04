package io.github.drahmedabdulrahman10_alt.nabda.ui.components

import android.app.ActivityManager
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import io.github.drahmedabdulrahman10_alt.nabda.notifications.NabdaNotificationEngine

enum class ReminderProblem {
    NOTIFICATIONS_OFF,
    EXACT_ALARMS_OFF,
    BACKGROUND_RESTRICTED
}

/** Returns the highest-priority OS restriction currently preventing reminders from firing, or null. */
fun reminderProblem(context: Context): ReminderProblem? {
    if (!NabdaNotificationEngine.hasNotificationPermission(context) ||
        !NotificationManagerCompat.from(context).areNotificationsEnabled()
    ) {
        return ReminderProblem.NOTIFICATIONS_OFF
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
            return ReminderProblem.EXACT_ALARMS_OFF
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (activityManager?.isBackgroundRestricted == true) {
            return ReminderProblem.BACKGROUND_RESTRICTED
        }
    }
    return null
}

private fun appDetailsIntent(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))

/** Settings screen where the user can fix [problem]. */
fun settingsIntentFor(context: Context, problem: ReminderProblem): Intent = when (problem) {
    ReminderProblem.NOTIFICATIONS_OFF ->
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

    ReminderProblem.EXACT_ALARMS_OFF ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
        } else {
            appDetailsIntent(context)
        }

    ReminderProblem.BACKGROUND_RESTRICTED -> appDetailsIntent(context)
}

@Composable
fun ReminderProblemBanner(
    problem: ReminderProblem,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val (message, actionLabel) = when (problem) {
        ReminderProblem.NOTIFICATIONS_OFF ->
            "الإشعارات مقفولة، فالتذكيرات والأذان مش هيرنّوا." to "فعّلها"

        ReminderProblem.EXACT_ALARMS_OFF ->
            "المنبّهات الدقيقة مقفولة، فالتذكيرات ممكن تتأخر." to "فعّلها"

        ReminderProblem.BACKGROUND_RESTRICTED ->
            "أندرويد حاطط نَبضة في وضع النوم، فالتذكيرات ممكن ما ترنّش." to "افتح الإعدادات"
    }

    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    try {
                        context.startActivity(settingsIntentFor(context, problem))
                    } catch (_: Exception) {
                        // Some OEMs omit specific settings screens; fall back to app details.
                        try {
                            context.startActivity(appDetailsIntent(context))
                        } catch (_: Exception) {
                        }
                    }
                },
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                )
            ) {
                Text(text = actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
