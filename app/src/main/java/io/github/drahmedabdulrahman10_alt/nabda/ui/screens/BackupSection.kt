package io.github.drahmedabdulrahman10_alt.nabda.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.drahmedabdulrahman10_alt.nabda.backup.BackupData
import io.github.drahmedabdulrahman10_alt.nabda.backup.BackupJson
import io.github.drahmedabdulrahman10_alt.nabda.backup.BackupManager
import io.github.drahmedabdulrahman10_alt.nabda.data.model.UserSettings
import io.github.drahmedabdulrahman10_alt.nabda.di.RepositoryModule
import io.github.drahmedabdulrahman10_alt.nabda.ui.components.LocalNotifier
import io.github.drahmedabdulrahman10_alt.nabda.util.ArabicCalendarUtils
import io.github.drahmedabdulrahman10_alt.nabda.util.formatClock
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val frequencyOptions = listOf(
    BackupManager.NEVER to "أبدًا",
    BackupManager.DAILY to "يومي",
    BackupManager.WEEKLY to "أسبوعي",
    BackupManager.MONTHLY to "شهري"
)

/** "الجمعة 4 ديسمبر، 3:12 م". */
internal fun formatBackupTime(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    val day = ArabicCalendarUtils.formatDayAndMonthArabic(Date(millis))
    return "$day، ${formatClock(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))}"
}

/** The accordion's one-line summary. */
internal fun backupSummary(lastBackupAt: Long): String =
    if (lastBackupAt <= 0L) "لسه مفيش نسخة" else "آخر نسخة: ${formatBackupTime(lastBackupAt)}"

/** "الجمعة 4 ديسمبر 2026". */
private fun formatBackupDay(millis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return "${ArabicCalendarUtils.formatDayAndMonthArabic(Date(millis))} ${cal.get(Calendar.YEAR)}"
}

/**
 * Settings → «النسخ الاحتياطي». Its state (folder, frequency, last time) is per phone and lives in
 * [BackupManager]'s prefs, not in UserSettings. [onRestored] gets the restored settings so the
 * settings screen drops its now-stale draft instead of saving it over them.
 */
@Composable
internal fun BackupSection(onRestored: (UserSettings) -> Unit) {
    val context = LocalContext.current
    val notifier = LocalNotifier.current
    val scope = rememberCoroutineScope()

    val revision by BackupManager.revision.collectAsStateWithLifecycle()
    val lastAt = remember(revision) { BackupManager.lastBackupAt(context) }
    val frequency = remember(revision) { BackupManager.frequency(context) }
    val lastError = remember(revision) { BackupManager.lastError(context) }
    val hasFolder = remember(revision) { BackupManager.folderUri(context) != null }
    val folderName by produceState<String?>(initialValue = null, revision) {
        value = withContext(Dispatchers.IO) { BackupManager.folderName(context) }
    }

    var busy by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<BackupData?>(null) }
    var backupAfterPick by rememberSaveable { mutableStateOf(false) }

    fun backupNow() {
        scope.launch {
            busy = true
            try {
                val result = BackupManager.backupNow(context)
                notifier.show(
                    result.fold(
                        onSuccess = { "تم حفظ النسخة" },
                        onFailure = { it.message ?: "مقدرناش نحفظ النسخة" }
                    )
                )
            } finally {
                busy = false
            }
        }
    }

    fun restore(data: BackupData) {
        scope.launch {
            busy = true
            try {
                val result = BackupManager.restore(context, data)
                if (result.isSuccess) {
                    RepositoryModule.provideNabdaRepository(context).observeUserSettings().first()
                        ?.let(onRestored)
                    notifier.show("تم الاسترجاع")
                } else {
                    notifier.show(result.exceptionOrNull()?.message ?: "مقدرناش نسترجع النسخة")
                }
            } finally {
                busy = false
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        val thenBackup = backupAfterPick
        backupAfterPick = false
        if (uri == null) return@rememberLauncherForActivityResult
        if (!BackupManager.setFolder(context, uri)) {
            notifier.show("مفيش صلاحية على فولدر النسخ، اختاره تاني")
            return@rememberLauncherForActivityResult
        }
        if (thenBackup) backupNow()
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busy = true
            try {
                BackupManager.readBackup(context, uri)
                    .onSuccess { pendingRestore = it }
                    .onFailure { notifier.show("الملف ده مش نسخة من نَبضة") }
            } finally {
                busy = false
            }
        }
    }

    Text(
        text = backupSummary(lastAt),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    lastError?.let {
        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

    Button(
        onClick = {
            if (hasFolder) {
                backupNow()
            } else {
                backupAfterPick = true
                folderPicker.launch(null)
            }
        },
        enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    ) { Text("احفظ نسخة الآن") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("نسخ تلقائي", style = MaterialTheme.typography.bodyMedium)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            frequencyOptions.forEachIndexed { index, (value, label) ->
                SegmentedButton(
                    selected = frequency == value,
                    onClick = { BackupManager.setFrequency(context, value) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = frequencyOptions.size),
                    enabled = !busy,
                    // Four segments are narrow; the filled colour already marks the choice.
                    icon = {}
                ) { Text(label, maxLines = 1) }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("فولدر النسخ", style = MaterialTheme.typography.bodyMedium)
        Text(
            text = when {
                folderName != null -> folderName.orEmpty()
                hasFolder -> "…"
                else -> "لسه ما اخترتش"
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (hasFolder) FontWeight.Bold else FontWeight.Normal,
            color = if (hasFolder) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = {
                backupAfterPick = false
                folderPicker.launch(null)
            },
            enabled = !busy
        ) { Text(if (hasFolder) "تغيير" else "اختار") }
    }

    Text(
        "يحتفظ بآخر ${BackupManager.KEEP_BACKUPS} نسخ",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    OutlinedButton(
        onClick = { filePicker.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*")) },
        enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    ) { Text("استرجاع من ملف…") }

    pendingRestore?.let { data ->
        val summary = BackupJson.summaryLine(BackupJson.summary(data))
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("استرجاع النسخة؟") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        buildAnnotatedString {
                            if (data.createdAt > 0L) {
                                append("نسخة يوم ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(formatBackupDay(data.createdAt)) }
                                append("\n")
                            }
                            append("فيها: $summary.")
                        }
                    )
                    Text(
                        "البيانات الحالية هتتشال وتتبدّل بالنسخة دي. هتتعمل نسخة من الحالي الأول عشان لو غيّرت رأيك.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    restore(data)
                }) { Text("استرجاع", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text("إلغاء") }
            }
        )
    }
}
