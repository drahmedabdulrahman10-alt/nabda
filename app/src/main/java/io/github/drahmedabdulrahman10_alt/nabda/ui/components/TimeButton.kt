package io.github.drahmedabdulrahman10_alt.nabda.ui.components

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale

/** "3:30 م" style time for a minute of the day. */
fun formatClock(hour: Int, minute: Int): String {
    val hour12 = if (hour % 12 == 0) 12 else hour % 12
    return "%d:%02d %s".format(Locale.US, hour12, minute, if (hour < 12) "ص" else "م")
}

/** A button showing a time; tapping it opens the system time picker. */
@Composable
fun TimeButton(
    label: String,
    hour: Int,
    minute: Int,
    modifier: Modifier = Modifier,
    onPick: (hour: Int, minute: Int) -> Unit
) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            TimePickerDialog(
                context,
                { _, h, m -> onPick(h, m) },
                hour.coerceIn(0, 23),
                minute.coerceIn(0, 59),
                DateFormat.is24HourFormat(context)
            ).show()
        },
        modifier = modifier
    ) {
        Icon(Icons.Default.Schedule, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall)
            Text(formatClock(hour, minute), style = MaterialTheme.typography.titleMedium)
        }
    }
}
