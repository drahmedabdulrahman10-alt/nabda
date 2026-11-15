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
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock

/** A button showing a time; tapping it opens the system time picker. */
@Composable
fun TimeButton(
    label: String,
    hour: Int,
    minute: Int,
    modifier: Modifier = Modifier,
    wholeHours: Boolean = false,
    onPick: (hour: Int, minute: Int) -> Unit
) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            TimePickerDialog(
                context,
                { _, h, m ->
                    // Some settings keep hours only: round to the nearest hour so the button shows what is saved.
                    if (wholeHours) onPick((h + if (m >= 30) 1 else 0).coerceAtMost(23), 0) else onPick(h, m)
                },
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
